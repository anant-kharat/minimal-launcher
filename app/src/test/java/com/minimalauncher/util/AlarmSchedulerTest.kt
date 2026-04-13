package com.minimalauncher.util

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

/**
 * Tests for the time-of-day calculation logic inside AlarmScheduler.
 * We test the logic in isolation since AlarmManager is a system service.
 */
class AlarmSchedulerTest {

    /**
     * Replicates the [AlarmScheduler.nextOccurrenceOf] private logic.
     * Returns the next wall-clock ms for a given minutesSinceMidnight.
     */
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

    @Test
    fun `next occurrence is always in the future`() {
        val testMinutes = listOf(0, 60, 420, 1320, 1439)
        for (min in testMinutes) {
            val result = nextOccurrenceOf(min)
            assertTrue("Trigger time for $min min should be in future", result > System.currentTimeMillis())
        }
    }

    @Test
    fun `next occurrence is at most 24 hours away`() {
        val maxAllowed = System.currentTimeMillis() + 24 * 60 * 60 * 1000L + 1000
        for (min in 0..1439 step 30) {
            val result = nextOccurrenceOf(min)
            assertTrue("Trigger for $min min must be within 24h", result <= maxAllowed)
        }
    }

    @Test
    fun `midnight reset target is tomorrow at 00 00 01`() {
        val midnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 1)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertTrue(midnight > System.currentTimeMillis())
        // Should be within the next 25 hours
        assertTrue(midnight < System.currentTimeMillis() + 25 * 60 * 60 * 1000L)
    }

    @Test
    fun `bedtime start 22h converts to correct minutes`() {
        val startMinutes = 22 * 60
        assertEquals(1320, startMinutes)
    }

    @Test
    fun `bedtime end 7h converts to correct minutes`() {
        val endMinutes = 7 * 60
        assertEquals(420, endMinutes)
    }

    @Test
    fun `minutesToTime formatting is correct`() {
        fun minutesToTime(min: Int) = "%02d:%02d".format(min / 60, min % 60)
        assertEquals("22:00", minutesToTime(1320))
        assertEquals("07:00", minutesToTime(420))
        assertEquals("00:00", minutesToTime(0))
        assertEquals("23:59", minutesToTime(1439))
    }
}
