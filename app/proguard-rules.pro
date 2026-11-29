# kotlinx.serialization (only relevant if you enable minify for release builds)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.hunter.system.**$$serializer { *; }
-keepclassmembers class com.hunter.system.** { *** Companion; }
-keepclasseswithmembers class com.hunter.system.** { kotlinx.serialization.KSerializer serializer(...); }
