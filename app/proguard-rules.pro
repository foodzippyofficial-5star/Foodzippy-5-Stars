# Add project specific ProGuard rules here.

# Keep line numbers for crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep all annotations (needed by Retrofit, Gson, Firebase etc.)
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes Exceptions
-keepattributes InnerClasses
-keepattributes EnclosingMethod

# ============================================================
# GSON / JSON Models
# ============================================================
# Keep all model classes so Gson can serialize/deserialize them
-keep class com.cscodetech.foodzippy.model.** { *; }
-keep class com.foodzippy.customer.** { *; }

# Keep SerializedName annotated fields from being stripped
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Gson TypeToken / generic types
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# ============================================================
# Retrofit 2
# ============================================================
-keep class com.cscodetech.foodzippy.retrofit.** { *; }
-keep interface com.cscodetech.foodzippy.retrofit.** { *; }

-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeVisibleParameterAnnotations

-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# ============================================================
# OkHttp / OkIO
# ============================================================
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-keep class okio.** { *; }
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# ============================================================
# Firebase
# ============================================================
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# ============================================================
# OneSignal
# ============================================================
-keep class com.onesignal.** { *; }
-dontwarn com.onesignal.**

# ============================================================
# Razorpay
# ============================================================
-keep class com.razorpay.** { *; }
-dontwarn com.razorpay.**
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# ============================================================
# Stripe
# ============================================================
-keep class com.stripe.** { *; }
-dontwarn com.stripe.**

# ============================================================
# Paystack
# ============================================================
-keep class co.paystack.** { *; }
-dontwarn co.paystack.**

# ============================================================
# Agora Voice SDK
# ============================================================
-keep class io.agora.** { *; }
-dontwarn io.agora.**

# ============================================================
# PayPal SDK
# ============================================================
-keep class com.paypal.** { *; }
-dontwarn com.paypal.**

# ============================================================
# ZXing (QR scanner)
# ============================================================
-keep class com.journeyapps.** { *; }
-keep class com.google.zxing.** { *; }
-dontwarn com.journeyapps.**
-dontwarn com.google.zxing.**

# ============================================================
# Glide
# ============================================================
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.module.AppGlideModule { *; }
-keep public enum com.bumptech.glide.load.ImageHeaderParser$** {
    **[] $VALUES;
    public *;
}
-dontwarn com.bumptech.glide.**

# ============================================================
# Google Places
# ============================================================
-keep class com.google.android.libraries.places.** { *; }
-dontwarn com.google.android.libraries.places.**

# ============================================================
# Suppress optional dependency warnings
# ============================================================
-dontwarn lombok.**
-dontwarn org.slf4j.**
-dontwarn javax.lang.model.**
-dontwarn org.bouncycastle.**
-dontwarn org.spongycastle.**