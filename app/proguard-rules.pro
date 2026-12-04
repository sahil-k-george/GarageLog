# Keep Room entities & constructors if needed
-keepattributes *Annotation*
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
