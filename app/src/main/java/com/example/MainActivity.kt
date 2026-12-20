package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.deleteAccountAndData
import com.example.auth.signOut
import com.example.data.AppRole
import com.example.data.AppTab
import com.example.data.LaundryRepository
import com.example.data.OrderStatus
import com.example.data.StoreConfig
import com.example.data.StoreOwnerConfig
import com.example.data.UiState
import com.example.ui.AntarScreen
import com.example.ui.CreateOrderSheet
import com.example.ui.HomeScreen
import com.example.ui.JemputScreen
import com.example.ui.LaundryViewModel
import com.example.ui.OrderDetailSheet
import com.example.ui.OrderScreen
import com.example.ui.SettingScreen
import com.example.ui.theme.KlinExpressTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SayyidahLaundryRoot()
        }
    }
}

private data class NavTabItem(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
)

@Composable
private fun SayyidahLaundryRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        KlinExpressTheme(darkTheme = false) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val isOwnerAccount = StoreOwnerConfig.isOwnerAccount(user.email, user.isEmailVerified)
        key(user.uid) {
            val viewModel: LaundryViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        LaundryViewModel(
                            repository = LaundryRepository(db),
                            currentUserId = user.uid,
                            userDisplayName = user.displayName.orEmpty(),
                            userEmail = user.email.orEmpty(),
                            isOwnerAccount = isOwnerAccount,
                        )
                    }
                }
            )
            MainLaundryShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun MainLaundryShell(viewModel: LaundryViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val storeConfigState by viewModel.storeConfigState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val addressesState by viewModel.addressesState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val showCreateOrderSheet by viewModel.showCreateOrderSheet.collectAsStateWithLifecycle()
    val preselectedService by viewModel.preselectedService.collectAsStateWithLifecycle()
    val selectedOrderForDetail by viewModel.selectedOrderForDetail.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    val isOwnerView = viewModel.isOwnerAccount && activeRole == AppRole.OWNER
    val storeConfig = (storeConfigState as? UiState.Success)?.data ?: StoreConfig()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val addresses = (addressesState as? UiState.Success)?.data.orEmpty()
    val settings = (settingsState as? UiState.Success)?.data
    val darkTheme = settings?.darkModeEnabled ?: false

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = selectedTab != AppTab.HOME && !showCreateOrderSheet && selectedOrderForDetail == null) {
        viewModel.selectTab(AppTab.HOME)
    }

    val pickupBadge = orders.count { it.parsedStatus == OrderStatus.MENUNGGU_JEMPUT }
    val deliveryBadge = orders.count {
        it.parsedStatus == OrderStatus.SIAP_DIANTAR || it.parsedStatus == OrderStatus.DIANTAR
    }

    // Exact requested tab order (left to right): Home, Order, Antar, Jemput, Setting
    val navItems = remember(pickupBadge, deliveryBadge) {
        listOf(
            NavTabItem(AppTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
            NavTabItem(AppTab.ORDER, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
            NavTabItem(AppTab.ANTAR, Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping, deliveryBadge),
            NavTabItem(AppTab.JEMPUT, Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, pickupBadge),
            NavTabItem(AppTab.SETTING, Icons.Rounded.Settings, Icons.Outlined.Settings),
        )
    }

    KlinExpressTheme(darkTheme = darkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp,
                            modifier = Modifier.testTag("bottom_navigation_bar"),
                        ) {
                            navItems.forEach { item ->
                                val selected = selectedTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = { TabIconWithBadge(item = item, selected = selected) },
                                    label = {
                                        Text(
                                            text = item.tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${item.tab.route}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.testTag("side_navigation_rail"),
                        ) {
                            navItems.forEach { item ->
                                val selected = selectedTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = { TabIconWithBadge(item = item, selected = selected) },
                                    label = { Text(item.tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("rail_tab_${item.tab.route}"),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp),
                        ) {
                            when (selectedTab) {
                                AppTab.HOME -> HomeScreen(
                                    isOwnerAccount = viewModel.isOwnerAccount,
                                    activeRole = activeRole,
                                    storeConfig = storeConfig,
                                    ordersState = ordersState,
                                    addresses = addresses,
                                    settings = settings,
                                    userDisplayName = viewModel.userDisplayName,
                                    onSwitchRole = viewModel::switchRole,
                                    onToggleStoreOpen = { open ->
                                        viewModel.saveStoreConfig(
                                            outletName = storeConfig.outletName,
                                            whatsappNumber = storeConfig.whatsappNumber,
                                            openHours = storeConfig.openHours,
                                            storeOpen = open,
                                            deliveryFee = storeConfig.deliveryFee.toInt(),
                                            freeDeliveryMinKg = storeConfig.freeDeliveryMinKg.toInt(),
                                            announcement = storeConfig.announcement,
                                            showToast = true,
                                        )
                                    },
                                    onSelectTab = viewModel::selectTab,
                                    onStartOrder = viewModel::openCreateOrder,
                                    onOpenOrderDetail = viewModel::openOrderDetail,
                                    onAdvanceOrderByOwner = { order, next ->
                                        viewModel.advanceOrderStatusByOwner(order, next)
                                    },
                                )

                                AppTab.ORDER -> OrderScreen(
                                    isOwnerView = isOwnerView,
                                    ordersState = ordersState,
                                    onCreateOrder = viewModel::openCreateOrder,
                                    onOpenOrderDetail = viewModel::openOrderDetail,
                                    onAdvanceByOwner = { order, next ->
                                        viewModel.advanceOrderStatusByOwner(order, next)
                                    },
                                    onConfirmReceivedByCustomer = { order ->
                                        viewModel.customerConfirmReceived(order)
                                    },
                                )

                                AppTab.ANTAR -> AntarScreen(
                                    isOwnerView = isOwnerView,
                                    ordersState = ordersState,
                                    onOpenOrderDetail = viewModel::openOrderDetail,
                                    onAdvanceByOwner = { order, next ->
                                        viewModel.advanceOrderStatusByOwner(order, next)
                                    },
                                    onConfirmReceivedByCustomer = { order ->
                                        viewModel.customerConfirmReceived(order)
                                    },
                                    onGoToOrderTab = { viewModel.selectTab(AppTab.ORDER) },
                                )

                                AppTab.JEMPUT -> JemputScreen(
                                    isOwnerView = isOwnerView,
                                    ordersState = ordersState,
                                    onSchedulePickup = { viewModel.openCreateOrder() },
                                    onOpenOrderDetail = viewModel::openOrderDetail,
                                    onAdvanceByOwner = { order, next ->
                                        viewModel.advanceOrderStatusByOwner(order, next)
                                    },
                                    onUpdatePickupDetails = viewModel::updatePickupDetails,
                                )

                                AppTab.SETTING -> SettingScreen(
                                    isOwnerAccount = viewModel.isOwnerAccount,
                                    activeRole = activeRole,
                                    storeConfig = storeConfig,
                                    userDisplayName = viewModel.userDisplayName,
                                    userEmail = viewModel.userEmail,
                                    addresses = addresses,
                                    settings = settings,
                                    isMutating = isMutating,
                                    onSwitchRole = viewModel::switchRole,
                                    onSaveStoreConfig = viewModel::saveStoreConfig,
                                    onSaveAddress = viewModel::saveAddress,
                                    onSetPrimaryAddress = viewModel::setPrimaryAddress,
                                    onDeleteAddress = viewModel::deleteAddress,
                                    onSaveSettings = viewModel::saveSettings,
                                    onSignOut = {
                                        signOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                        )
                                    },
                                    onDeleteAccount = {
                                        deleteAccountAndData(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onDeletePersonalData = viewModel::deleteAccountPersonalData,
                                            onSuccess = {},
                                            onError = { msg -> viewModel.showMessage(msg) },
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (showCreateOrderSheet) {
                CreateOrderSheet(
                    initialService = preselectedService,
                    storeConfig = storeConfig,
                    savedAddresses = addresses,
                    settings = settings,
                    defaultCustomerName = viewModel.userDisplayName,
                    isSubmitting = isMutating,
                    onDismiss = viewModel::closeCreateOrder,
                    onSubmit = viewModel::createOrder,
                )
            }

            selectedOrderForDetail?.let { order ->
                OrderDetailSheet(
                    order = order,
                    isOwnerView = isOwnerView,
                    storeConfig = storeConfig,
                    isMutating = isMutating,
                    onDismiss = viewModel::closeOrderDetail,
                    onOwnerSave = { newStatus, qty, distanceKm, courier, washer, payStatus, delDate, delSlot, staffNote ->
                        viewModel.updateOrderByOwner(
                            order = order,
                            newStatus = newStatus,
                            quantity = qty,
                            pickupDistanceKm = distanceKm,
                            courierName = courier,
                            washerName = washer,
                            paymentStatus = payStatus,
                            deliveryDate = delDate,
                            deliverySlot = delSlot,
                            staffNote = staffNote,
                        )
                    },
                    onCustomerCancel = { viewModel.customerCancelOrder(order) },
                    onCustomerConfirmReceived = { viewModel.customerConfirmReceived(order) },
                    onDeleteOrder = { viewModel.deleteOrder(order) },
                )
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    item: NavTabItem,
    selected: Boolean,
) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    if (item.badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (item.badgeCount > 9) "9+" else item.badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = item.tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = item.tab.label)
    }
}
