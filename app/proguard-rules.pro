# Keep metadata needed by Kotlin, Compose, and kotlinx.serialization
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations

# Keep Avadan data models & serializers
-keep class com.ostadweb.avadan.data.** { *; }
-keepclassmembers class com.ostadweb.avadan.data.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.ostadweb.avadan.**$$serializer { *; }
-keepclassmembers class com.ostadweb.avadan.** {
    *** Companion;
}
-keepclasseswithmembers class com.ostadweb.avadan.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp3
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Google Play Services Auth & Security Crypto
-keep class com.google.android.gms.auth.** { *; }
-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**
