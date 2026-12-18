# MetroTile R8 / ProGuard Configuration
# Release builds enable code shrinking, obfuscation, and optimization via
# proguard-android-optimize.txt. Keep only symbols required by Android OS entry
# points, Room/SQLite persistence, DataStore enum serialization, and reflection.

# ---------------------------------------------------------------------------
# Stack-trace readability while obfuscating file & symbol names
# ---------------------------------------------------------------------------
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# ---------------------------------------------------------------------------
# Android Manifest entry points
# ---------------------------------------------------------------------------
-keep class adrino.metro.MetroApplication {
    public <init>();
}
-keep class adrino.metro.MainActivity {
    public <init>();
}
-keep class adrino.metro.data.system.MetroNotificationListenerService {
    public <init>();
}

# ---------------------------------------------------------------------------
# Room Database, Entities, DAOs, and TypeConverters
# Keep entity fields and generated _Impl constructors intact so SQLite column
# mapping and Room.databaseBuilder reflection continue to work after obfuscation.
# ---------------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep @androidx.room.Entity class adrino.metro.data.local.** { *; }
-keep @androidx.room.Dao interface adrino.metro.data.local.** { *; }
-keep class adrino.metro.data.local.MetroDatabase_Impl {
    public <init>();
    *;
}
-keep class adrino.metro.data.local.MetroTypeConverters {
    public <init>();
    public *;
}

# ---------------------------------------------------------------------------
# Persisted Enums (Room TypeConverters & DataStore use .name / valueOf)
# ---------------------------------------------------------------------------
-keepclassmembers enum adrino.metro.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

# ---------------------------------------------------------------------------
# ViewModel factory & Compose runtime interop
# ---------------------------------------------------------------------------
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# ---------------------------------------------------------------------------
# Android DataStore Preferences
# ---------------------------------------------------------------------------
-keep class androidx.datastore.preferences.** { *; }
-dontwarn androidx.datastore.preferences.**

# ---------------------------------------------------------------------------
# Kotlin Coroutines
# ---------------------------------------------------------------------------
-dontwarn kotlinx.coroutines.**

# ---------------------------------------------------------------------------
# Android System Parcelables & Media Notification interop
# ---------------------------------------------------------------------------
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}

# ---------------------------------------------------------------------------
# Strip verbose debug/verbose logs in release builds (keeps warn/error)
# ---------------------------------------------------------------------------
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
