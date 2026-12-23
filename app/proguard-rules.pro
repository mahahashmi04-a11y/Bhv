# Preserve Room database & Moshi/OkHttp/CameraX reflection entrypoints
-keepclassmembers class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class com.example.service.GhostlyAccessibilityService { *; }
-keep class com.example.service.WakeWordService { *; }
-keep class com.example.service.GhostlyOverlayService { *; }
-keep class com.example.GhostlyApplication { *; }
