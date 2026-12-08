# AttendPro ProGuard / R8 Rules
-keep class com.attendpro.data.remote.dto.** { *; }
-keepclassmembers class com.attendpro.data.remote.dto.** { *; }
-dontwarn okhttp3.**
-dontwarn retrofit2.**
