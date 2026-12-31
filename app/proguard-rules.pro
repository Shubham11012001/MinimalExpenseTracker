# Keep Room generated classes and Kotlinx Serialization models
-keepclassmembers class * {
    @androidx.room.* <fields>;
    @androidx.room.* <methods>;
}
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class com.minifinance.tracker.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.minifinance.tracker.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
