# Keep kotlinx.serialization metadata
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keep,includedescriptorclasses class com.fittrak.**$$serializer { *; }
-keepclassmembers class com.fittrak.** {
    *** Companion;
}
-keepclasseswithmembers class com.fittrak.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Hilt / Dagger
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp

# Room
-keep class androidx.room.** { *; }
-keep @androidx.room.Database class * { *; }
