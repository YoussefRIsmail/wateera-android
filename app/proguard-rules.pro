# Keep Kotlinx Serialization classes
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.wateera.app.**$$serializer { *; }
-keepclassmembers class com.wateera.app.** { *** Companion; }

# Room entities & DAOs
-keep class com.wateera.app.core.database.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Hilt / Dagger
-keep class dagger.hilt.** { *; }
-keep class com.wateera.app.di.** { *; }

# Tink
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.code.findbugs.**
-keepclassmembers class * extends com.google.crypto.tink.shaded.protobuf.GeneratedMessageLite {
    <fields>;
}

# Glance
-keep class com.wateera.app.widgets.** { *; }

# Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.google.android.gms.auth.** { *; }

# AppAuth
-keep class net.openid.appauth.** { *; }
-dontwarn net.openid.appauth.**

# Firebase Cloud Messaging (optional conditional activation)
-keep class com.wateera.app.core.push.WateeraMessagingService { *; }
-dontwarn com.google.firebase.**

# Per-app locale storage (Android 8–12)
-keep class androidx.appcompat.app.AppLocalesMetadataHolderService { *; }

# R8 Full Mode + Hilt WorkManager & Alarms
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class com.wateera.app.core.alarms.** { *; }
