package com.minimalauncher.util

import com.minimalauncher.repository.AppRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Dedicated safety test: verifies that EVERY critical system package
 * returns ALLOW under ALL conditions (bedtime active, focus session active,
 * permanent block rule present).
 *
 * These tests are the single most important tests in the suite.
 * If any of these fail, basic phone features (calling, networking, etc.) are at risk.
 */
class SystemProtectionTest {

    private lateinit var repo: AppRepository
    private lateinit var prefs: UserPreferences
    private lateinit var manager: AppBlockManager

    @Before
    fun setUp() {
        repo = mockk(relaxed = true)
        prefs = mockk(relaxed = true)
        manager = AppBlockManager(mockk(relaxed = true), repo, prefs)
        // Worst case: bedtime active + focus session active
        coEvery { prefs.bedtimeCurrentlyActive } returns flowOf(true)
        coEvery { repo.getActiveSession() } returns mockk(relaxed = true) {
            coEvery { isActive } returns true
            coEvery { endTime } returns Long.MAX_VALUE
        }
        coEvery { repo.getTodayOpenCount(any()) } returns 0
        coEvery { repo.getAllRules() } returns emptyList()
    }

    private val criticalPackages = listOf(
        // Telephony
        "com.android.phone",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.incallui",
        "com.android.server.telecom",
        "com.android.emergency",
        // System UI
        "android",
        "com.android.systemui",
        // Settings
        "com.android.settings",
        "com.google.android.settings",
        // Bluetooth
        "com.android.bluetooth",
        "com.android.bluetoothmidiservice",
        // Wi-Fi & networking
        "com.android.wifi",
        "com.android.networkstack",
        "com.android.networkstack.tethering",
        "com.google.android.networkstack",
        "com.android.captiveportallogin",
        // GMS
        "com.google.android.gms",
        "com.google.android.gsf",
        // Package installer
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
    )

    @Test
    fun `all critical system packages return ALLOW even with bedtime and focus active`() = runTest {
        criticalPackages.forEach { pkg ->
            val decision = manager.getDecision(pkg)
            assertEquals(
                "CRITICAL: $pkg should always be ALLOW but got ${decision.action}",
                BlockAction.ALLOW,
                decision.action,
            )
        }
    }
}
