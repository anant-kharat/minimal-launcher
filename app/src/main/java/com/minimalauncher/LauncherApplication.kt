package com.minimalauncher

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.*
import com.minimalauncher.repository.AppRepository
import com.minimalauncher.util.AlarmScheduler
import com.minimalauncher.util.AppBlockManager
import com.minimalauncher.util.BedtimeModeManager
import com.minimalauncher.util.FocusSessionManager
import com.minimalauncher.worker.CleanupWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class LauncherApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var repo: AppRepository
    @Inject lateinit var blockManager: AppBlockManager
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var focusSessionManager: FocusSessionManager
    @Inject lateinit var bedtimeModeManager: BedtimeModeManager

    private val scope = CoroutineScope(Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            blockManager.loadCache()
            // End any stale focus sessions
            val session = focusSessionManager.getActive()
            if (session != null && focusSessionManager.isExpired(session)) {
                focusSessionManager.end()
            } else if (session != null) {
                alarmScheduler.scheduleFocusEnd(session.endTime)
            }
            // Re-schedule bedtime and midnight reset
            bedtimeModeManager.rescheduleAll()
            alarmScheduler.scheduleMidnightReset()
        }
        scheduleCleanup()
    }

    private fun scheduleCleanup() {
        val request = PeriodicWorkRequestBuilder<CleanupWorker>(7, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "cleanup",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
