# Consumer rules for library publication.

# Keep Room entities and DAOs
-keep class com.example.myapplication.data.** { *; }

# Keep Kotlin metadata
-keepattributes *Annotation*, InnerClasses, Signature
-keepattributes RuntimeVisibleAnnotations
