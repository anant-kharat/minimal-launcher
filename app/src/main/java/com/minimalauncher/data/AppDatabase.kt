package com.minimalauncher.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        BlockRule::class,
        PinnedApp::class,
        AppOpenLog::class,
        IntentionLog::class,
        FocusSession::class,
        BedtimeSchedule::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun blockDao(): BlockDao
}
