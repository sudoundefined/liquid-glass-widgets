# Keep kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.liquidglass.widgets.**$$serializer { *; }
-keepclassmembers class com.liquidglass.widgets.** {
    *** Companion;
}
