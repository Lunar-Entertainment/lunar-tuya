# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
#
# For more information, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# FastJSON
-keep class com.alibaba.fastjson.** { *; }
-dontwarn com.alibaba.fastjson.**

# MQTT
-keep class com.thingclips.smart.mqttclient.mqttv3.** { *; }
-dontwarn com.thingclips.smart.mqttclient.mqttv3.**

# OkHttp3 & Okio
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-keep class okio.** { *; }
-dontwarn okio.**

# Tuya / ThingSmart SDK
-keep class com.thingclips.** { *; }
-dontwarn com.thingclips.**

# SoLoader
-keep class com.facebook.soloader.** { *; }
-dontwarn com.facebook.soloader.**

# Matter SDK
-keep class chip.** { *; }
-dontwarn chip.**

# Google Home APIs SDK
-keep class com.google.home.** { *; }
-dontwarn com.google.home.**
-keep class com.google.android.gms.home.** { *; }
-dontwarn com.google.android.gms.home.**
