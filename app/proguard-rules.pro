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

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile


# GlassVibe release keep rules.
# Keep every class the manifest names so widgets, receivers and services survive shrinking.
-keep class com.aagstudios.glassvibe.widgets.** { *; }
-keep class com.aagstudios.glassvibe.live.** { *; }
-keep class com.aagstudios.glassvibe.ui.** { *; }
-keep class com.aagstudios.glassvibe.games.** { *; }
-keep class com.aagstudios.glassvibe.model.** { *; }
-keep class com.aagstudios.glassvibe.repository.** { *; }
-keep class com.aagstudios.glassvibe.physics.** { *; }
-keep class com.aagstudios.glassvibe.utils.** { *; }
-keep class com.aagstudios.glassvibe.MainActivity { *; }
-keep class com.aagstudios.glassvibe.widgets.WidgetConfigureActivity { *; }

# Keep enum names and values; game and widget registries match saved ids by name.
-keepclassmembers enum * { *; }

# Keep the full shape of the saved-settings models so stored values stay readable
# after shrinking. These classes are small next to Compose itself.
-keep class com.aagstudios.glassvibe.model.WidgetCustomization { *; }
-keep class com.aagstudios.glassvibe.model.CustomThemeSpec { *; }
-keep class com.aagstudios.glassvibe.model.WidgetInstanceConfig { *; }
-keep class com.aagstudios.glassvibe.model.NamedCustomizationPreset { *; }

# Optional TLS providers OkHttp looks for at run time. They are not bundled,
# so R8 must not fail the build over them.
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# Robolectric and screenshot-test classes are test-only; never ship them.
-dontwarn org.robolectric.**
-dontwarn com.github.takahirom.roborazzi.**
-keepattributes Signature, InnerClasses, EnclosingMethod
