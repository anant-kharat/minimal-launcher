package com.minimalauncher.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "intention_log")
data class IntentionLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appLabel: String,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis(),
)
