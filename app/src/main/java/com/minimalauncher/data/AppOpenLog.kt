package com.minimalauncher.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_open_log")
data class AppOpenLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val timestamp: Long = System.currentTimeMillis(),
)
