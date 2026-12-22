# Keep Kotlinx Serialization generated serializers & metadata
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class app.lumen.widgets.data.model.**$$serializer { *; }
-keepclassmembers class app.lumen.widgets.data.model.** { *** Companion; }
-keepclasseswithmembers class app.lumen.widgets.data.model.** { kotlinx.serialization.KSerializer serializer(...); }

# Keep Glance widgets & WorkManager workers
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver
-keep class * extends androidx.glance.appwidget.GlanceAppWidget
-keep class * implements androidx.glance.appwidget.action.ActionCallback
-keep class * extends androidx.work.ListenableWorker

# OkHttp optional warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
