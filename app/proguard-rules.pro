# ProGuard / R8 rules for Pro Tube

# Keep Rhino (used by NewPipeExtractor for YouTube JS deciphering)
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.** { *; }
-dontwarn org.mozilla.javascript.**
-dontwarn org.mozilla.classfile.**

# Keep jsoup (used by NewPipeExtractor)
-keep class org.jsoup.** { *; }
-dontwarn org.jsoup.**

# Keep NewPipeExtractor models and extractors
-keep class org.schabi.newpipe.extractor.** { *; }
-dontwarn org.schabi.newpipe.extractor.**

# Keep Protobuf & Jackson / serialization used inside NewPipeExtractor
-keep class com.grack.nanojson.** { *; }
-dontwarn com.grack.nanojson.**
-dontwarn javax.annotation.**
-dontwarn org.w3c.dom.**

# Keep Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.shanto.protube.**$$serializer { *; }
-keepclassmembers class com.shanto.protube.** {
    *** Companion;
}
-keepclasseswithmembers class com.shanto.protube.** {
    kotlinx.serialization.KSerializer serializer(...);
}
