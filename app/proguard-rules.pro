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

-dontwarn org.bouncycastle.**

-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
