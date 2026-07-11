# Keep kotlinx.serialization metadata
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keep,includedescriptorclasses class com.healthcon.**$$serializer { *; }
-keepclassmembers class com.healthcon.** {
    *** Companion;
}
-keepclasseswithmembers class com.healthcon.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Hilt / Dagger
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp

# Room
-keep class androidx.room.** { *; }
-keep @androidx.room.Database class * { *; }
