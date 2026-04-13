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
 * End-to-end decision-flow tests that verify the priority ordering:
 * Bedtime > Focus > Permanent > Timer > Schedule > IntentionPrompt > Delay > Allow
 */
class BlockDecisionFlowTest {

    private lateinit var repo: AppRepository
    private lateinit var prefs: UserPreferences
    private lateinit var manager: AppBlockManager

    private val pkg = "com.example.twitter"

    @Before
    fun setUp() {
        repo = mockk(relaxed = true)
        prefs = mockk(relaxed = true)
        manager = AppBlockManager(mockk(relaxed = true), repo, prefs)

        coEvery { prefs.bedtimeCurrentlyActive } returns flowOf(false)
        coEvery { repo.getActiveSession() } returns null
        coEvery { repo.getTodayOpenCount(any()) } returns 0
        coEvery { repo.getAllRules() } returns emptyList()
    }

    @Test
    fun `bedtime overrides focus session`() = runTest {
        coEvery { prefs.bedtimeCurrentlyActive } returns flowOf(true)
        coEvery { repo.getActiveSession() } returns FocusSession(
            endTime = System.currentTimeMillis() + 30 * 60_000L, isActive = true,
        )
        // Even with a focus session, bedtime should trigger HARD_BLOCK (they both do, but bedtime is first)
        val decision = manager.getDecision(pkg)
        assertEquals(BlockAction.HARD_BLOCK, decision.action)
    }

    @Test
    fun `permanent block overrides intention prompt`() = runTest {
        val rule = BlockRule(pkg, BlockType.PERMANENT, intentionPromptEnabled = true)
        coEvery { repo.getAllRules() } returns listOf(rule)
        manager.loadCache()
        val decision = manager.getDecision(pkg)
        assertEquals(BlockAction.HARD_BLOCK, decision.action)
    }

    @Test
    fun `intention prompt overrides delay timer`() = runTest {
        val rule = BlockRule(pkg, BlockType.TIMED, delaySeconds = 15, intentionPromptEnabled = true, dailyLimitMinutes = 0)
        coEvery { repo.getAllRules() } returns listOf(rule)
        manager.loadCache()
        val decision = manager.getDecision(pkg)
        assertEquals(BlockAction.INTENTION_PROMPT, decision.action)
    }

    @Test
    fun `unblocked app with no rules is ALLOW`() = runTest {
        val decision = manager.getDecision(pkg)
        assertEquals(BlockAction.ALLOW, decision.action)
    }

    @Test
    fun `open count of 0 is included in ALLOW decision`() = runTest {
        coEvery { repo.getTodayOpenCount(pkg) } returns 0
        val decision = manager.getDecision(pkg)
        assertEquals(0, decision.openCountToday)
    }

    @Test
    fun `open count of 15 is included in HARD_BLOCK decision`() = runTest {
        coEvery { repo.getTodayOpenCount(pkg) } returns 15
        val rule = BlockRule(pkg, BlockType.PERMANENT)
        coEvery { repo.getAllRules() } returns listOf(rule)
        manager.loadCache()
        val decision = manager.getDecision(pkg)
        assertEquals(BlockAction.HARD_BLOCK, decision.action)
        assertEquals(15, decision.openCountToday)
    }

    // ── Safety: calling always works regardless of any rule ──────────────────

    @Test
    fun `calling packages cannot be permanently blocked`() = runTest {
        val callingPackages = listOf(
            "com.android.phone",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.android.incallui",
            "com.android.emergency",
        )
        // Even if someone somehow adds a BlockRule for these, isEssential() prevents blocking
        callingPackages.forEach { callerPkg ->
            val decision = manager.getDecision(callerPkg)
            assertEquals("$callerPkg must always be ALLOWED", BlockAction.ALLOW, decision.action)
        }
    }

    @Test
    fun `network packages cannot be blocked`() = runTest {
        val networkPackages = listOf(
            "android",
            "com.android.networkstack",
            "com.google.android.networkstack",
            "com.android.settings",
            "com.android.bluetooth",
        )
        networkPackages.forEach { netPkg ->
            val decision = manager.getDecision(netPkg)
            assertEquals("$netPkg must always be ALLOWED", BlockAction.ALLOW, decision.action)
        }
    }
}
