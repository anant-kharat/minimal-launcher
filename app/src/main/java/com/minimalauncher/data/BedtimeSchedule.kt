package com.minimalauncher.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bedtime_schedule")
data class BedtimeSchedule(
    @PrimaryKey val id: Int = 1,
    /** Minutes since midnight when bedtime starts (e.g. 22*60 = 10pm) */
    val startMinutes: Int = 22 * 60,
    /** Minutes since midnight when bedtime ends (e.g. 7*60 = 7am) */
    val endMinutes: Int = 7 * 60,
    val isEnabled: Boolean = false,
)
