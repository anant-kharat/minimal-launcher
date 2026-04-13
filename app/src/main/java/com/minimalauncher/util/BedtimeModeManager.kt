package com.minimalauncher.util

import com.minimalauncher.data.BedtimeSchedule
import com.minimalauncher.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BedtimeModeManager @Inject constructor(
    private val repo: AppRepository,
    private val alarmScheduler: AlarmScheduler,
    private val prefs: UserPreferences,
    private val blockManager: AppBlockManager,
) {
    fun observeBedtime(): Flow<BedtimeSchedule?> = repo.observeBedtime()

    suspend fun save(schedule: BedtimeSchedule) {
        repo.saveBedtime(schedule)
        if (schedule.isEnabled) {
            alarmScheduler.scheduleBedtimeStart(schedule.startMinutes)
            alarmScheduler.scheduleBedtimeEnd(schedule.endMinutes)
        } else {
            alarmScheduler.cancelBedtime()
            prefs.setBedtimeActive(false)
            blockManager.invalidateCache()
        }
    }

    suspend fun activate() {
        prefs.setBedtimeActive(true)
        blockManager.invalidateCache()
        // Re-schedule bedtime end alarm
        repo.getBedtime()?.let { alarmScheduler.scheduleBedtimeEnd(it.endMinutes) }
    }

    suspend fun deactivate() {
        prefs.setBedtimeActive(false)
        blockManager.invalidateCache()
        // Re-schedule next bedtime start
        repo.getBedtime()?.let { alarmScheduler.scheduleBedtimeStart(it.startMinutes) }
    }

    suspend fun rescheduleAll() {
        val schedule = repo.getBedtime() ?: return
        if (schedule.isEnabled) {
            alarmScheduler.scheduleBedtimeStart(schedule.startMinutes)
            alarmScheduler.scheduleBedtimeEnd(schedule.endMinutes)
        }
    }
}
