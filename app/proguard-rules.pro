# Project ProGuard / R8 rules. Release builds use proguard-android-optimize.txt plus this file.

# Keep source file names and line numbers so release crash reports stay readable
# (use the mapping.txt from the release build to deobfuscate names).
-keepattributes SourceFile,LineNumberTable,*Annotation*,InnerClasses,Signature,EnclosingMethod,AnnotationDefault

# Enum values()/valueOf() are called by name (Room type converters use SyncStatus.valueOf, etc.).
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# kotlinx.serialization: backup files (JsonBackupManager) and navigation routes (AppRoute)
# are @Serializable. Keep their generated serializers and companions so they still round-trip.
-keepclassmembers class com.thepoo7an.unimate.** {
    *** Companion;
}
-keepclasseswithmembers class com.thepoo7an.unimate.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.thepoo7an.unimate.**$$serializer { *; }

# Tesseract4Android: the native library calls back into these Java classes via JNI.
-keep class com.googlecode.tesseract.android.** { *; }
-keep class com.googlecode.leptonica.android.** { *; }
