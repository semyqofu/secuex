-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*

-keep class com.semyqofu.secuex.matrix.** { *; }
-keep class com.semyqofu.secuex.asr.** { *; }
-keep class com.semyqofu.secuex.ui.theme.ThemeMode { *; }
-keep class com.semyqofu.secuex.ui.theme.AccentPreset { *; }
-keep class com.semyqofu.secuex.ui.haptics.HapticStrength { *; }

-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keep class org.matrix.rustcomponents.sdk.crypto.** { *; }
-keep class uniffi.matrix_sdk_crypto.** { *; }
-keep class uniffi.matrix_sdk_common.** { *; }
-keep class com.sun.jna.** { *; }
-keepclassmembers class * extends com.sun.jna.Structure { *; }

-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

-dontwarn java.awt.**
-dontwarn com.sun.jna.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
