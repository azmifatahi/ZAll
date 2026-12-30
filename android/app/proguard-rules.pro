# Keep kotlinx.serialization generated serializers + Supabase DTOs.
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.zall.app.data.** { *; }
-keepclassmembers class com.zall.app.data.** { *; }
-dontwarn kotlinx.serialization.**
-dontwarn io.ktor.**
# ZXing is reflection-free; keep its entry to be safe.
-keep class com.google.zxing.** { *; }
