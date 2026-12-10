# Keep model DTOs and JSON/Coroutine metadata readable under R8
-keep class com.allbluehealth.app.model.** { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <methods>;
}
-dontwarn kotlinx.coroutines.**
