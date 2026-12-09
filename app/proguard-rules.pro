# ==============================================================================
# Sundial (com.studio.sundial) — Production R8 / ProGuard Rules
# ==============================================================================

# Preserve stack trace diagnostics cleanly
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# ------------------------------------------------------------------------------
# 1. Room Database, Entities, DAOs & TypeConverters
# ------------------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.studio.sundial.data.local.** { *; }
-dontwarn androidx.room.paging.**

# ------------------------------------------------------------------------------
# 2. Hilt / Dagger Dependency Injection (@Inject, @HiltViewModel, @EntryPoint)
# ------------------------------------------------------------------------------
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * {
    @javax.inject.Inject <init>(...);
    @javax.inject.Inject <fields>;
    @javax.inject.Inject <methods>;
}
-keep @dagger.hilt.EntryPoint interface * { *; }
-keep class com.studio.sundial.widget.SundialWidgetEntryPoint { *; }

# ------------------------------------------------------------------------------
# 3. Kotlinx Serialization (@Serializable Routes, Backup DTOs & Converters)
# ------------------------------------------------------------------------------
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.studio.sundial.**$$serializer { *; }
-keepclassmembers class com.studio.sundial.** {
    *** Companion;
}
-keepclasseswithmembers class com.studio.sundial.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.studio.sundial.ui.navigation.** { *; }
-keep @kotlinx.serialization.Serializable class com.studio.sundial.domain.portability.** { *; }

# ------------------------------------------------------------------------------
# 4. Kotlin Coroutines (MainDispatcherFactory & ServiceLoader)
# ------------------------------------------------------------------------------
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# ------------------------------------------------------------------------------
# 5. Jetpack Glance Home-Screen Widgets & ActionCallbacks
# ------------------------------------------------------------------------------
-keep public class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep public class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep public class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
    public *;
}
-keep class com.studio.sundial.widget.** { *; }

# ------------------------------------------------------------------------------
# 6. Android Components (Foreground Service, Broadcast Receivers, Biometrics)
# ------------------------------------------------------------------------------
-keep public class com.studio.sundial.service.FocusTimerService { *; }
-keep public class com.studio.sundial.service.TaskReminderReceiver { *; }
-keep class androidx.biometric.** { *; }
