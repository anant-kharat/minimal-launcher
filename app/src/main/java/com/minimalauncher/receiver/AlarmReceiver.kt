package com.minimalauncher.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.minimalauncher.util.AlarmScheduler
import com.minimalauncher.util.BedtimeModeManager
import com.minimalauncher.util.FocusSessionManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var bedtimeModeManager: BedtimeModeManager
    @Inject lateinit var focusSessionManager: FocusSessionManager
    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    AlarmScheduler.ACTION_BEDTIME_START -> {
                        bedtimeModeManager.activate()
                        bedtimeModeManager.rescheduleAll()
                    }
                    AlarmScheduler.ACTION_BEDTIME_END -> {
                        bedtimeModeManager.deactivate()
                        bedtimeModeManager.rescheduleAll()
                    }
                    AlarmScheduler.ACTION_FOCUS_END -> {
                        focusSessionManager.end()
                    }
                    AlarmScheduler.ACTION_MIDNIGHT_RESET -> {
                        // Schedule next midnight reset
                        alarmScheduler.scheduleMidnightReset()
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
