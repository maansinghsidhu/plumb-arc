# R8 / ProGuard keep rules for PlumbArc (io.appfactory.plumbarc)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn kotlin.annotations.jvm.**
-dontwarn javax.annotation.**

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.appfactory.plumbarc.**.**$$serializer { *; }
-keepclassmembers class io.appfactory.plumbarc.**.** {
    *** Companion;
}
-keepclasseswithmembers class io.appfactory.plumbarc.**.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Room entities, DAOs & generated database implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class io.appfactory.plumbarc.data.local.db.** { *; }

# Glance AppWidget, Quick Settings Tile & Android entrypoints
-keep class io.appfactory.plumbarc.platform.PlumbArcGlanceWidgetReceiver { *; }
-keep class io.appfactory.plumbarc.platform.PlumbArcGlanceWidget { *; }
-keep class io.appfactory.plumbarc.platform.InstantLevelTileService { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }

# Domain & UI enums / state models used via valueOf()
-keepclassmembers enum io.appfactory.plumbarc.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Coroutines & DataStore
-dontwarn kotlinx.coroutines.debug.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# Play-flavor optional Firebase / Credential Manager safety (no-op in FOSS)
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn androidx.credentials.**
