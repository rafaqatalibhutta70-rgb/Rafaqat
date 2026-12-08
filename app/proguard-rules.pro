# ProGuard rules for Rafaqat Tok

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep all data models for Firestore / Moshi / JSON serialization
-keep class com.rafaqat.tok.data.model.** { *; }

# Firebase Firestore / Auth
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Moshi
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-dontwarn com.squareup.moshi.**

# Retrofit & OkHttp
-keep class retrofit2.** { *; }
-dontwarn retrofit2.**
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**

# Media3 ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# Start.io SDK & Google Mobile Ads
-keep class com.startapp.** { *; }
-dontwarn com.startapp.**
-keepattributes Exceptions,InnerClasses,Signature,Deprecated,SourceFile,LineNumberTable,*Annotation*,EnclosingMethod
-dontwarn com.google.android.gms.ads.**
