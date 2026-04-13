package com.minimalauncher.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.minimalauncher.receiver.AlarmReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    companion object {
        const val ACTION_BEDTIME_START = "com.minimalauncher.ACTION_BEDTIME_START"
        const val ACTION_BEDTIME_END = "com.minimalauncher.ACTION_BEDTIME_END"
        const val ACTION_FOCUS_END = "com.minimalauncher.ACTION_FOCUS_END"
        const val ACTION_MIDNIGHT_RESET = "com.minimalauncher.ACTION_MIDNIGHT_RESET"

        private const val RC_BEDTIME_START = 1001
        private const val RC_BEDTIME_END = 1002
        private const val RC_FOCUS_END = 1003
        private const val RC_MIDNIGHT_RESET = 1004
    }

    fun scheduleBedtimeStart(startMinutes: Int) {
        val triggerAt = nextOccurrenceOf(startMinutes)
        schedule(ACTION_BEDTIME_START, RC_BEDTIME_START, triggerAt)
    }

    fun scheduleBedtimeEnd(endMinutes: Int) {
        val triggerAt = nextOccurrenceOf(endMinutes)
        schedule(ACTION_BEDTIME_END, RC_BEDTIME_END, triggerAt)
    }

    fun scheduleFocusEnd(endTimeMs: Long) {
        schedule(ACTION_FOCUS_END, RC_FOCUS_END, endTimeMs)
    }

    fun cancelFocusEnd() {
        cancel(ACTION_FOCUS_END, RC_FOCUS_END)
    }

    fun scheduleMidnightReset() {
        val midnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 1)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        schedule(ACTION_MIDNIGHT_RESET, RC_MIDNIGHT_RESET, midnight)
    }

    fun cancelBedtime() {
        cancel(ACTION_BEDTIME_START, RC_BEDTIME_START)
        cancel(ACTION_BEDTIME_END, RC_BEDTIME_END)
    }

    private fun schedule(action: String, requestCode: Int, triggerAtMs: Long) {
        val pending = pendingIntent(action, requestCode)
        try {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
        } catch (e: SecurityException) {
            // SCHEDULE_EXACT_ALARM not granted — fall back to inexact
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
        }
    }

    private fun cancel(action: String, requestCode: Int) {
        alarmManager.cancel(pendingIntent(action, requestCode))
    }

    private fun pendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Returns the next wall-clock millisecond for the given time-of-day in minutes since midnight. */
    private fun nextOccurrenceOf(minutesSinceMidnight: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minutesSinceMidnight / 60)
            set(Calendar.MINUTE, minutesSinceMidnight % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (!target.after(now)) target.add(Calendar.DAY_OF_YEAR, 1)
        return target.timeInMillis
    }
}
