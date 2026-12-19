# Keep Firestore data models and enums intact for reflection-based deserialization
-keepclassmembers class com.mumtaziawildan.mehrava.data.model.** {
    *;
}
-keep class com.mumtaziawildan.mehrava.data.model.** { *; }

# Keep Kotlin metadata for reflection / serialization
-keep class kotlin.Metadata { *; }

# Firebase Auth & Firestore
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

# OkHttp (Supabase Storage REST)
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
