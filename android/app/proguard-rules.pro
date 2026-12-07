# Keep kotlinx.serialization & Retrofit models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt

-keep,includedescriptorclasses class com.er.forever.core.network.dto.**$$serializer { *; }
-keepclassmembers class com.er.forever.core.network.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.er.forever.core.network.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.er.forever.core.model.** { *; }
-keep,includedescriptorclasses class com.er.forever.core.ui.theme.HomeCardStyle* { *; }
-keep,includedescriptorclasses class com.er.forever.core.ui.theme.**$$serializer { *; }
-keepclassmembers class com.er.forever.core.ui.theme.** {
    *** Companion;
}
-keepclasseswithmembers class com.er.forever.core.ui.theme.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# JPush & JCore
-dontoptimize
-dontpreverify
-dontwarn cn.jpush.**
-keep class cn.jpush.** { *; }
-dontwarn cn.jiguang.**
-keep class cn.jiguang.** { *; }
-keep class com.er.forever.core.push.** { *; }

# AMap 3D Map & Search
-dontwarn com.amap.api.**
-dontwarn com.autonavi.**
-keep class com.amap.api.** { *; }
-keep class com.autonavi.** { *; }

# Retrofit / OkHttp / Room / Lunar
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keep class com.nlf.calendar.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
