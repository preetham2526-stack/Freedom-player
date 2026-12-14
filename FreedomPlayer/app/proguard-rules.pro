# FreedomPlayer ProGuard / R8 Optimization Rules

# Disable R8 bytecode optimization/class-merging pass (prevents VerifyError in merged Compose classes on AGP 8.2.2)
-dontoptimize

# Keep native JNI interfaces (MPV and NativeThumbnailer)
-keep class is.xyz.mpv.** { *; }
-keep class com.freedom.player.core.playback.NativeThumbnailer { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

# Kotlinx Serialization rules
-keepattributes *Annotation*,InnerClasses,Signature,EnclosingMethod
-keep class com.freedom.player.core.data.** { *; }
-keep class com.freedom.player.feature.browser.MediaFolder { *; }
-keep class com.freedom.player.feature.browser.ViewMode { *; }
-keep class com.freedom.player.feature.browser.LayoutMode { *; }
-keep class com.freedom.player.feature.browser.SortMode { *; }
-keep class com.freedom.player.feature.browser.QuickSettingsState { *; }
-keep class com.freedom.player.feature.networkstorage.model.** { *; }
-keep class com.freedom.player.core.network.fcast.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class * {
    companion object;
}
-keepclassmembers class * {
    *** Companion;
}
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# Compose Runtime rules
-keepclassmembers class androidx.compose.runtime.Recomposer { *; }
-dontwarn androidx.compose.**

# Baseline Profile Installer
-keep class androidx.profileinstaller.** { *; }

# SMBJ & MBassador reflection handlers and optional Java SE dependencies (not present on Android runtime)
-keep class net.engio.mbassy.** { *; }
-keep class com.hierynomus.** { *; }
-keepclassmembers class * {
    @net.engio.mbassy.listener.Handler <methods>;
}
-dontwarn javax.el.**
-dontwarn org.ietf.jgss.**

# NewPipeExtractor & Rhino JS Engine
-keep class org.schabi.newpipe.** { *; }
-keep class com.grack.nanojson.** { *; }
-dontwarn org.schabi.newpipe.**
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
-dontwarn org.jsoup.**
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**

