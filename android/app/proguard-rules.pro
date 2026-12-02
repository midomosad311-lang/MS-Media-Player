# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# NewPipeExtractor
-keep class org.schabi.newpipe.extractor.** { *; }
-keep class com.github.TeamNewPipe.** { *; }
-dontwarn org.schabi.newpipe.extractor.**
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.msmedia.player.**$$serializer { *; }
-keepclassmembers class com.msmedia.player.** {
    *** Companion;
}
-keepclasseswithmembers class com.msmedia.player.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Jsoup / Rhino used by the YouTube extractor
-dontwarn org.jsoup.**
-dontwarn org.mozilla.javascript.**
-dontwarn com.github.TeamNewPipe.nanojson.**
-dontwarn javax.annotation.**
