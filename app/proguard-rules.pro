# kotlinx.serialization keeps the generated serializers of @Serializable classes.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.bose.aienglishcoach.** {
    *** Companion;
}
-keepclasseswithmembers class com.bose.aienglishcoach.** {
    kotlinx.serialization.KSerializer serializer(...);
}
