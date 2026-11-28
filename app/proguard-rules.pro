# Keep Shizuku API, Provider, and AIDL interfaces for R8 minification
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**
-keep class moe.shizuku.server.** { *; }
-dontwarn moe.shizuku.server.**
-keep interface moe.shizuku.server.** { *; }
-keepclassmembers class * extends android.os.IInterface {
    *;
}
