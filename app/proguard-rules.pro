# Keep Media3 playback and audio effect classes for release builds
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Keep DataStore & Coroutines
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Preserve line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
