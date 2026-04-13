package com.minimalauncher.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BlockType { PERMANENT, TIMED, SCHEDULED }

@Entity(tableName = "block_rules")
data class BlockRule(
    @PrimaryKey val packageName: String,
    val blockType: BlockType = BlockType.PERMANENT,
    /** Minutes per day allowed before blocking (TIMED mode) */
    val dailyLimitMinutes: Int = 0,
    /** Scheduled block start — minutes since midnight (SCHEDULED mode) */
    val scheduleStartMinutes: Int = 0,
    /** Scheduled block end — minutes since midnight (SCHEDULED mode) */
    val scheduleEndMinutes: Int = 0,
    /** Show intention prompt before launching */
    val intentionPromptEnabled: Boolean = false,
    /** Delay timer seconds before launching (0 = disabled) */
    val delaySeconds: Int = 0,
    /** Tagged as a distracting app — blocked during Focus Sessions */
    val isDistracting: Boolean = true,
)
