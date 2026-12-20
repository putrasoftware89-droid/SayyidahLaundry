# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# Hide the original source file name while keeping line numbers for crash reports.
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*

# Preserve Firestore data models used via reflection (toObject / toObjects)
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}

