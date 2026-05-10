# ProGuard rules for MyApplication

# Keep Room entities and DAOs
-keep class com.example.myapplication.data.** { *; }

# Keep generic signatures for Room and Kotlin
-keepattributes Signature
-keepattributes RuntimeVisibleAnnotations

# Keep R8 from stripping line number information (needed for crash reports)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep error prone annotations (required by Tink)
-dontwarn com.google.errorprone.annotations.**
