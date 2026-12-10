# ProGuard / R8 safety rules for Vibza (com.vibza.clips)

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,Deprecated,SourceFile,LineNumberTable
-keep class kotlin.Metadata { *; }

# Keep app classes, ViewModels, repositories, ads, config, and models
-keep class com.rafaqat.tok.** { *; }

# Firebase Firestore / Auth
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Play Install Referrer AIDL & Google Identity / Credential Manager
-keep class com.android.installreferrer.** { *; }
-dontwarn com.android.installreferrer.**
-keep class androidx.credentials.** { *; }
-dontwarn androidx.credentials.**
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**

# Moshi
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-dontwarn com.squareup.moshi.**

# Retrofit, OkHttp, Coil, DataStore
-keep class retrofit2.** { *; }
-dontwarn retrofit2.**
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-keep class coil.** { *; }
-dontwarn coil.**
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# Media3 ExoPlayer & CameraX
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# Start.io SDK & Google Mobile Ads
-keep class com.startapp.** { *; }
-dontwarn com.startapp.**
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.android.gms.ads.**
