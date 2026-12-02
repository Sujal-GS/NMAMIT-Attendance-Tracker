# Proguard / R8 rules for NMAMIT Attendance Tracker
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Gson generic type signatures, TypeTokens, adapters, & models (R8 full mode)
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keep class * implements com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.nmamit.attendance.data.model.** { *; }

# Keep Retrofit service interface & OkHttp internals
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep interface com.nmamit.attendance.data.remote.AttendanceApiService { *; }

-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
