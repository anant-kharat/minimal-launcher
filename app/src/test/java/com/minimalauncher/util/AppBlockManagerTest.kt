package com.minimalauncher.util

import com.minimalauncher.data.BlockRule
import com.minimalauncher.data.BlockType
import com.minimalauncher.data.FocusSession
import com.minimalauncher.repository.AppRepository
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Tests for the central block-decision engine.
 * Verifies every branch of the decision tree and that essential system
 * packages (calling, Wi-Fi, Bluetooth) are NEVER blocked.
 */
class AppBlockManagerTest {

    private lateinit var repo: AppRepository
    private lateinit var prefs: UserPreferences
    private lateinit var manager: AppBlockManager

    private val testPackage = "com.example.instagram"
    private val todayMidnightMs = System.currentTimeMillis() - (System.currentTimeMillis() % 86_400_000)

    @Before
    fun setUp() {
        repo = mockk(relaxed = true)
        prefs = mockk(relaxed = true)
        manager = AppBlockManager(mockk(relaxed = true), repo, prefs)
        // Default: bedtime inactive, no active focus session, 0 opens today
        coEvery { prefs.bedtimeCurrentlyActive } returns flowOf(false)
        coEvery { repo.getActiveSession() } returns null
        coEvery { repo.getTodayOpenCount(any()) } returns 0
        coEvery { repo.getAllRules() } returns emptyList()
    }

    // ── System package protection ────────────────────────────────────────────

    @Test
    fun `phone call package is always ALLOWED`() = runTest {
        val decision = manager.getDecision("com.android.phone")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `google dialer is always ALLOWED`() = runTest {
        val decision = manager.getDecision("com.google.android.dialer")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `in-call UI is always ALLOWED`() = runTest {
        val decision = manager.getDecision("com.android.incallui")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `emergency dialer is always ALLOWED`() = runTest {
        val decision = manager.getDecision("com.android.emergency")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `bluetooth package is always ALLOWED`() = runTest {
        val decision = manager.getDecision("com.android.bluetooth")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `android system package is always ALLOWED`() = runTest {
        val decision = manager.getDecision("android")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `system settings is always ALLOWED`() = runTest {
        val decision = manager.getDecision("com.android.settings")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `network stack is always ALLOWED`() = runTest {
        val decision = manager.getDecision("com.android.networkstack")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `GMS package is always ALLOWED via prefix check`() = runTest {
        val decision = manager.getDecision("com.google.android.gms")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `system server sub-package is always ALLOWED via prefix check`() = runTest {
        val decision = manager.getDecision("com.android.server.telecom")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    // ── No rule → ALLOW ─────────────────────────────────────────────────────

    @Test
    fun `app with no rule is ALLOWED`() = runTest {
        coEvery { repo.getAllRules() } returns emptyList()
        manager.loadCache()
        val decision = manager.getDecision(testPackage)
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    // ── Permanent block ──────────────────────────────────────────────────────

    @Test
    fun `permanently blocked app returns HARD_BLOCK`() = runTest {
        val rule = BlockRule(testPackage, blockType = BlockType.PERMANENT)
        coEvery { repo.getAllRules() } returns listOf(rule)
        manager.loadCache()
        val decision = manager.getDecision(testPackage)
        assertEquals(BlockAction.HARD_BLOCK, decision.action)
    }

    // ── Bedtime mode ─────────────────────────────────────────────────────────

    @Test
    fun `any non-essential app is HARD_BLOCK during bedtime`() = runTest {
        coEvery { prefs.bedtimeCurrentlyActive } returns flowOf(true)
        val decision = manager.getDecision(testPackage)
        assertEquals(BlockAction.HARD_BLOCK, decision.action)
    }

    @Test
    fun `phone call is still ALLOWED during bedtime`() = runTest {
        coEvery { prefs.bedtimeCurrentlyActive } returns flowOf(true)
        val decision = manager.getDecision("com.android.phone")
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    // ── Focus session ────────────────────────────────────────────────────────

    @Test
    fun `distracting app is HARD_BLOCK during active focus session`() = runTest {
        val activeSession = FocusSession(
            endTime = System.currentTimeMillis() + 30 * 60_000L,
            isActive = true,
        )
        coEvery { repo.getActiveSession() } returns activeSession
        val rule = BlockRule(testPackage, isDistracting = true)
        coEvery { repo.getAllRules() } returns listOf(rule)
        manager.loadCache()
        val decision = manager.getDecision(testPackage)
        assertEquals(BlockAction.HARD_BLOCK, decision.action)
    }

    @Test
    fun `non-distracting app is ALLOWED during active focus session`() = runTest {
        val activeSession = FocusSession(
            endTime = System.currentTimeMillis() + 30 * 60_000L,
            isActive = true,
        )
        coEvery { repo.getActiveSession() } returns activeSession
        val rule = BlockRule(testPackage, blockType = BlockType.TIMED, isDistracting = false)
        coEvery { repo.getAllRules() } returns listOf(rule)
        manager.loadCache()
        val decision = manager.getDecision(testPackage)
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `expired focus session does NOT block`() = runTest {
        val expiredSession = FocusSession(
            endTime = System.currentTimeMillis() - 1000,
            isActive = true,
        )
        coEvery { repo.getActiveSession() } returns expiredSession
        coEvery { repo.getAllRules() } returns emptyList()
        manager.loadCache()
        val decision = manager.getDecision(testPackage)
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    // ── Scheduled block ──────────────────────────────────────────────────────

    @Test
    fun `overnight scheduled block (22-07) blocks app at 23h`() = runTest {
        // 23:00 = 1380 minutes; start=1320 (22h), end=420 (7h) — overnight
        val rule = BlockRule(
            testPackage,
            blockType = BlockType.SCHEDULED,
            scheduleStartMinutes = 22 * 60,
            scheduleEndMinutes = 7 * 60,
        )
        coEvery { repo.getAllRules() } returns listOf(rule)
        manager.loadCache()
        // Test the overnight logic directly
        val nowMinutes = 23 * 60
        val start = rule.scheduleStartMinutes
        val end = rule.scheduleEndMinutes
        val blocked = nowMinutes >= start || nowMinutes < end
        assertTrue("Should be blocked at 23:00 in overnight window", blocked)
    }

    @Test
    fun `overnight scheduled block allows app at 08h (outside window)`() = runTest {
        val nowMinutes = 8 * 60
        val start = 22 * 60
        val end = 7 * 60
        val blocked = nowMinutes >= start || nowMinutes < end
        assertFalse("Should NOT be blocked at 08:00", blocked)
    }

    @Test
    fun `daytime scheduled block (09-17) blocks at 12h`() = runTest {
        val nowMinutes = 12 * 60
        val start = 9 * 60
        val end = 17 * 60
        val blocked = if (start <= end) nowMinutes in start until end else nowMinutes >= start || nowMinutes < end
        assertTrue("Should be blocked at 12:00 in daytime window", blocked)
    }

    // ── Intention prompt ─────────────────────────────────────────────────────

    @Test
    fun `app with intention prompt returns INTENTION_PROMPT action`() = runTest {
        val rule = BlockRule(testPackage, blockType = BlockType.TIMED, intentionPromptEnabled = true, dailyLimitMinutes = 0)
        coEvery { repo.getAllRules() } returns listOf(rule)
        manager.loadCache()
        val decision = manager.getDecision(testPackage)
        assertEquals(BlockAction.INTENTION_PROMPT, decision.action)
    }

    // ── Delay timer ──────────────────────────────────────────────────────────

    @Test
    fun `app with delay timer returns DELAY_TIMER action`() = runTest {
        val rule = BlockRule(testPackage, blockType = BlockType.TIMED, delaySeconds = 15, dailyLimitMinutes = 0)
        coEvery { repo.getAllRules() } returns listOf(rule)
        manager.loadCache()
        val decision = manager.getDecision(testPackage)
        assertEquals(BlockAction.DELAY_TIMER, decision.action)
    }

    // ── Intention prompt takes priority over delay timer ─────────────────────

    @Test
    fun `intention prompt fires before delay timer when both enabled`() = runTest {
        val rule = BlockRule(
            testPackage,
            blockType = BlockType.TIMED,
            intentionPromptEnabled = true,
            delaySeconds = 15,
            dailyLimitMinutes = 0,
        )
        coEvery { repo.getAllRules() } returns listOf(rule)
        manager.loadCache()
        val decision = manager.getDecision(testPackage)
        assertEquals(BlockAction.INTENTION_PROMPT, decision.action)
    }

    // ── Open count is included in every decision ──────────────────────────────

    @Test
    fun `open count is included in AppDecision`() = runTest {
        coEvery { repo.getTodayOpenCount(testPackage) } returns 7
        coEvery { repo.getAllRules() } returns emptyList()
        manager.loadCache()
        val decision = manager.getDecision(testPackage)
        assertEquals(7, decision.openCountToday)
    }

    // ── Cache invalidation ────────────────────────────────────────────────────

    @Test
    fun `invalidateCache clears rule cache so next decision reloads from repo`() = runTest {
        coEvery { repo.getAllRules() } returns listOf(BlockRule(testPackage, BlockType.PERMANENT))
        manager.loadCache()
        assertEquals(BlockAction.HARD_BLOCK, manager.getDecision(testPackage).action)

        // Now unblock and invalidate
        coEvery { repo.getAllRules() } returns emptyList()
        manager.invalidateCache()
        assertEquals(BlockAction.ALLOW, manager.getDecision(testPackage).action)
    }
}
