# Kadb uses reflection for the platform Conscrypt provider during pairing.
-keep class com.android.org.conscrypt.** { *; }
-keep class org.conscrypt.** { *; }
-keep class org.lsposed.hiddenapibypass.** { *; }
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
