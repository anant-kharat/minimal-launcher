package com.minimalauncher.data

import org.junit.Assert.*
import org.junit.Test

/**
 * Tests for BlockRule entity defaults and copy semantics.
 */
class BlockRuleEntityTest {

    @Test
    fun `default block type is PERMANENT`() {
        val rule = BlockRule("com.example.app")
        assertEquals(BlockType.PERMANENT, rule.blockType)
    }

    @Test
    fun `copy preserves package name when changing block type`() {
        val original = BlockRule("com.example.app", BlockType.PERMANENT)
        val updated = original.copy(blockType = BlockType.TIMED, dailyLimitMinutes = 30)
        assertEquals("com.example.app", updated.packageName)
        assertEquals(BlockType.TIMED, updated.blockType)
        assertEquals(30, updated.dailyLimitMinutes)
    }

    @Test
    fun `default isDistracting is true`() {
        val rule = BlockRule("com.example.app")
        assertTrue(rule.isDistracting)
    }

    @Test
    fun `default intentionPromptEnabled is false`() {
        val rule = BlockRule("com.example.app")
        assertFalse(rule.intentionPromptEnabled)
    }

    @Test
    fun `default delaySeconds is 0 (disabled)`() {
        val rule = BlockRule("com.example.app")
        assertEquals(0, rule.delaySeconds)
    }

    @Test
    fun `scheduled rule stores start and end minutes correctly`() {
        val rule = BlockRule(
            packageName = "com.example.app",
            blockType = BlockType.SCHEDULED,
            scheduleStartMinutes = 22 * 60,
            scheduleEndMinutes = 7 * 60,
        )
        assertEquals(1320, rule.scheduleStartMinutes)
        assertEquals(420, rule.scheduleEndMinutes)
    }
}
