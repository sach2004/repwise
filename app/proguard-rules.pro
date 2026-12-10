# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.repwise.app.**$$serializer { *; }
-keepclassmembers class com.repwise.app.** { *** Companion; }
-keepclasseswithmembers class com.repwise.app.** { kotlinx.serialization.KSerializer serializer(...); }

# Strip verbose logging from release builds (no health data is ever logged, this is defence in depth).
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
