-keepattributes *Annotation*
-keepclassmembers class com.homeswap.app.model.** {
    *;
}
-keep class com.homeswap.app.model.** { *; }
-dontwarn kotlinx.serialization.**
