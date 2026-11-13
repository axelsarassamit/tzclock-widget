# Room 2.6 consumer rules retain database classes but omit their reflective constructor.
# R8 full mode must retain the no-argument constructor used by Room/WorkManager startup.
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
