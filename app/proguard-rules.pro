# DotMatrix R8 / ProGuard hardening rules

# Preserve Android entry points referenced by AndroidManifest.xml and wallpaper XML metadata
-keep class com.example.MainActivity { *; }
-keep class com.example.wallpaper.DotMatrixWallpaperService { *; }

# Preserve Room generated database and entity schema classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Preserve enum valueOf/values used by JSON serialization
-keepclassmembers enum com.example.model.* {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep clean stack trace line numbers while stripping original source filenames
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
