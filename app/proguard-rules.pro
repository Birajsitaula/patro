# Keep data models used for Gson / local JSON serialization
-keep class np.com.patro.offline.model.** { *; }
-keepclassmembers class np.com.patro.offline.model.** { *; }

# Keep Gson annotations and TypeToken generic signatures
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Keep Panchang, Calendar, and Guna Milan engine classes cleanly
-keep class np.com.patro.offline.engine.** { *; }

# Keep Android AppWidgetProvider, BroadcastReceivers, and FileProvider components
-keep class np.com.patro.offline.widget.** { *; }
-keep class np.com.patro.offline.receiver.** { *; }
-keep public class * extends android.appwidget.AppWidgetProvider
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends androidx.core.content.FileProvider
