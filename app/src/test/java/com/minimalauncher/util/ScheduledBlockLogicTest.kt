package com.minimalauncher.util

import org.junit.Assert.*
import org.junit.Test

/**
 * Pure logic tests for the scheduled-block time window calculation.
 * Tests both daytime (start < end) and overnight (start > end) windows.
 */
class ScheduledBlockLogicTest {

    private fun isBlockedAt(nowMinutes: Int, startMinutes: Int, endMinutes: Int): Boolean {
        return if (startMinutes <= endMinutes) {
            nowMinutes in startMinutes until endMinutes
        } else {
            // Overnight window: e.g. 22:00 → 07:00
            nowMinutes >= startMinutes || nowMinutes < endMinutes
        }
    }

    // ── Daytime window 09:00 → 17:00 ────────────────────────────────────────

    @Test
    fun `daytime blocked at 09 00 (start boundary)`() {
        assertTrue(isBlockedAt(9 * 60, 9 * 60, 17 * 60))
    }

    @Test
    fun `daytime blocked at 12 00`() {
        assertTrue(isBlockedAt(12 * 60, 9 * 60, 17 * 60))
    }

    @Test
    fun `daytime blocked at 16 59 (just before end)`() {
        assertTrue(isBlockedAt(16 * 60 + 59, 9 * 60, 17 * 60))
    }

    @Test
    fun `daytime NOT blocked at 17 00 (end boundary - exclusive)`() {
        assertFalse(isBlockedAt(17 * 60, 9 * 60, 17 * 60))
    }

    @Test
    fun `daytime NOT blocked at 08 59`() {
        assertFalse(isBlockedAt(8 * 60 + 59, 9 * 60, 17 * 60))
    }

    @Test
    fun `daytime NOT blocked at 23 00`() {
        assertFalse(isBlockedAt(23 * 60, 9 * 60, 17 * 60))
    }

    // ── Overnight window 22:00 → 07:00 ──────────────────────────────────────

    @Test
    fun `overnight blocked at 22 00 (start boundary)`() {
        assertTrue(isBlockedAt(22 * 60, 22 * 60, 7 * 60))
    }

    @Test
    fun `overnight blocked at 23 30`() {
        assertTrue(isBlockedAt(23 * 60 + 30, 22 * 60, 7 * 60))
    }

    @Test
    fun `overnight blocked at 00 00 (midnight)`() {
        assertTrue(isBlockedAt(0, 22 * 60, 7 * 60))
    }

    @Test
    fun `overnight blocked at 03 00`() {
        assertTrue(isBlockedAt(3 * 60, 22 * 60, 7 * 60))
    }

    @Test
    fun `overnight blocked at 06 59 (just before end)`() {
        assertTrue(isBlockedAt(6 * 60 + 59, 22 * 60, 7 * 60))
    }

    @Test
    fun `overnight NOT blocked at 07 00 (end boundary - exclusive)`() {
        assertFalse(isBlockedAt(7 * 60, 22 * 60, 7 * 60))
    }

    @Test
    fun `overnight NOT blocked at 08 00`() {
        assertFalse(isBlockedAt(8 * 60, 22 * 60, 7 * 60))
    }

    @Test
    fun `overnight NOT blocked at 21 59`() {
        assertFalse(isBlockedAt(21 * 60 + 59, 22 * 60, 7 * 60))
    }
}
