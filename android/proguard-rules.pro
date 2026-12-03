# Created by reflection, which R8 can't see: WorkManager's Room database (via Glance) and ML Kit's components (via the QR code scanner).
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
