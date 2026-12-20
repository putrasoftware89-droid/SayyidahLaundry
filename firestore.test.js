const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_sayyidah_01";
const OWNER_EMAIL = "putrasoftware89@gmail.com";
const ALICE_UID = "alice_customer_01";
const BOB_UID = "bob_customer_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validOrderPayload(userId, now, overrides = {}) {
  return {
    userId,
    customerEmail: "customer@example.com",
    orderCode: "SLY-261219-A1B2",
    serviceType: "CUCI_KOMPLIT",
    serviceName: "Cuci Komplit",
    unitLabel: "kg",
    unitPrice: 8000,
    quantity: 4,
    pickupDistanceKm: 2,
    deliveryFee: 5000,
    totalPrice: 37000,
    fragrance: "OCEAN_BREEZE",
    status: "MENUNGGU_JEMPUT",
    customerName: "Aisyah Putri",
    phoneNumber: "081234567890",
    pickupAddress: "Jl. Melati No. 8, Bandung",
    pickupDate: "Hari Ini",
    pickupSlot: "08:00 - 10:00",
    deliveryDate: "Besok",
    deliverySlot: "16:00 - 18:00",
    courierName: "SIDDIQ",
    washerName: "AYU",
    notes: "Pisahkan gamis hitam",
    staffNote: "",
    paymentMethod: "COD",
    paymentStatus: "BELUM_BAYAR",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validStoreConfigPayload(now, overrides = {}) {
  return {
    outletName: "SayyidahLaundry Pusat",
    whatsappNumber: "081234567899",
    openHours: "07:00 - 21:00",
    storeOpen: true,
    deliveryFee: 5000,
    freeDeliveryMinKg: 5,
    announcement: "Gratis antar jemput min. 5 kg!",
    updatedAt: now,
    ...overrides,
  };
}

function ownerDb() {
  return testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
}

function spoofedOwnerDb() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write /orders or /store_config", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("orders").doc("ord_1").set(validOrderPayload(ALICE_UID, now)));
  await assertFails(unauthDb.collection("store_config").doc("main").get());
});

test("Customer creates order, sees only own orders, and cannot spoof payment or jump status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(aliceDb.collection("orders").doc("ord_alice").set(validOrderPayload(ALICE_UID, now)));
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());

  // Unfiltered list query MUST fail for customers
  await assertFails(aliceDb.collection("orders").get());

  // Cross-user isolation: Bob cannot read or modify Alice's order
  await assertFails(bobDb.collection("orders").doc("ord_alice").get());
  await assertFails(bobDb.collection("orders").where("userId", "==", ALICE_UID).get());

  // Customer cannot create order already marked LUNAS or PROSES_CUCI
  await assertFails(
    aliceDb.collection("orders").doc("ord_cheat").set(validOrderPayload(ALICE_UID, now, { paymentStatus: "LUNAS" }))
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_cheat2").set(validOrderPayload(ALICE_UID, now, { status: "SIAP_DIANTAR" }))
  );

  // Customer cannot update paymentStatus, staffNote, or totalPrice
  await assertFails(
    aliceDb.collection("orders").doc("ord_alice").update({
      paymentStatus: "LUNAS",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_alice").update({
      status: "DIJEMPUT",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer CAN update pickup details while MENUNGGU_JEMPUT
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_alice").update({
      pickupSlot: "10:00 - 12:00",
      notes: "Ketuk pagar biru",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer CANNOT delete active order
  await assertFails(aliceDb.collection("orders").doc("ord_alice").delete());
});

test("Verified owner manages all customer orders; unverified spoofed email is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 5000);
  await assertSucceeds(aliceDb.collection("orders").doc("ord_alice").set(validOrderPayload(ALICE_UID, now)));

  // Spoofed unverified owner email MUST be rejected
  await assertFails(spoofedOwnerDb().collection("orders").get());
  await assertFails(spoofedOwnerDb().collection("orders").doc("ord_alice").update({
    status: "DIJEMPUT",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Verified owner lists ALL orders and advances workflow + adjusts weight & payment
  const oDb = ownerDb();
  await assertSucceeds(oDb.collection("orders").get());
  await assertSucceeds(
    oDb.collection("orders").doc("ord_alice").update({
      status: "DIJEMPUT",
      courierName: "SIDDIQ",
      washerName: "AYU",
      pickupDistanceKm: 2,
      quantity: 5,
      deliveryFee: 5000,
      totalPrice: 45000,
      staffNote: "Jarak 2 km ongkos penjemputan Rp 5.000",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    oDb.collection("orders").doc("ord_alice").update({
      status: "DIANTAR",
      paymentStatus: "LUNAS",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Customer confirms receipt when DIANTAR -> SELESAI
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_alice").update({
      status: "SELESAI",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once SELESAI, customer can delete own terminal order
  await assertSucceeds(aliceDb.collection("orders").doc("ord_alice").delete());
});

test("Store config is readable by customers and writable only by verified owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const oDb = ownerDb();
  const now = new Date(Date.now() - 2000);

  await assertFails(aliceDb.collection("store_config").doc("main").set(validStoreConfigPayload(now)));
  await assertSucceeds(oDb.collection("store_config").doc("main").set(validStoreConfigPayload(now)));
  await assertSucceeds(aliceDb.collection("store_config").doc("main").get());
  await assertFails(aliceDb.collection("store_config").doc("main").update({
    storeOpen: false,
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertSucceeds(oDb.collection("store_config").doc("main").update({
    storeOpen: false,
    announcement: "Sementara tutup, buka kembali pukul 07:00",
    updatedAt: new Date(Date.now() - 500),
  }));
});
