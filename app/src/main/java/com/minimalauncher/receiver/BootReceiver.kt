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
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var bedtimeModeManager: BedtimeModeManager
    @Inject lateinit var focusSessionManager: FocusSessionManager

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.QUICKBOOT_POWERON"
        ) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                bedtimeModeManager.rescheduleAll()
                alarmScheduler.scheduleMidnightReset()
                val session = focusSessionManager.getActive()
                if (session != null) {
                    if (focusSessionManager.isExpired(session)) {
                        focusSessionManager.end()
                    } else {
                        alarmScheduler.scheduleFocusEnd(session.endTime)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
