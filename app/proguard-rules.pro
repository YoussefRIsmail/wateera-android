# Keep Kotlinx Serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.wateera.app.**$$serializer { *; }
-keepclassmembers class com.wateera.app.** { *** Companion; }

# Room entities
-keep class com.wateera.app.core.database.** { *; }

# Tink
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.code.findbugs.**
-keepclassmembers class * extends com.google.crypto.tink.shaded.protobuf.GeneratedMessageLite {
    <fields>;
}

# Glance
-keep class com.wateera.app.widgets.** { *; }
