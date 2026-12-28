# SizeMitra ProGuard / R8 release keep rules
# Preserves stack trace line numbers safely for Play Console crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room Database entities, DAOs, and generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * {
    @androidx.room.PrimaryKey <fields>;
}

# AndroidX FileProvider & Startup components
-keep class androidx.core.content.FileProvider { *; }
