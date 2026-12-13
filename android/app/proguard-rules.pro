# The Survivor release rules (Stage 6). Default optimisation rules come from
# proguard-android-optimize.txt via build.gradle.kts.

# Keep line numbers for readable stack traces in release crashes.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- Room: generated database/DAO impls and entities are used reflectively-by-name
# in places; keep the database hierarchy and entity fields intact.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.manicpanic82.survivor.data.local.SurvivorDatabase_Impl { *; }
-keep class com.manicpanic82.survivor.data.local.*Entity { *; }

# Enum names are persisted as TEXT (Room, backup JSON) and parsed back with
# valueOf(); never strip the members that make that work.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# --- kotlinx.serialization (backup DTOs in domain/backup): official keep rules.
-keepattributes Signature
-keepattributes *Annotation*
-keep @kotlinx.serialization.Serializable class com.manicpanic82.survivor.domain.backup.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.manicpanic82.survivor.domain.backup.** {
    *** Companion;
    *** SERIALIZER;
}
-keepclasseswithmembers class com.manicpanic82.survivor.domain.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.manicpanic82.survivor.domain.backup.**$$serializer { *; }
-keepclassmembers class com.manicpanic82.survivor.domain.backup.** {
    *** Companion;
}
-keepclassmembers class com.manicpanic82.survivor.domain.backup.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- WorkManager: workers are instantiated reflectively by class name with a
# (Context, WorkerParameters) constructor. Keep those constructors.
-keep public class com.manicpanic82.survivor.data.platform.ReminderWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep public class com.manicpanic82.survivor.data.resources.PackDownloadWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# CameraX ships its own consumer rules in its AARs (camera-core/camera2/lifecycle/view);
# no project rule needed beyond the defaults above. WorkManager likewise ships
# consumer rules; the explicit worker keeps above cover reflective instantiation.
