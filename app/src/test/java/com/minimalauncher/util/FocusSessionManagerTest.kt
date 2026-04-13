package com.minimalauncher.util

import com.minimalauncher.data.FocusSession
import com.minimalauncher.repository.AppRepository
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class FocusSessionManagerTest {

    private lateinit var repo: AppRepository
    private lateinit var alarmScheduler: AlarmScheduler
    private lateinit var blockManager: AppBlockManager
    private lateinit var manager: FocusSessionManager

    @Before
    fun setUp() {
        repo = mockk(relaxed = true)
        alarmScheduler = mockk(relaxed = true)
        blockManager = mockk(relaxed = true)
        manager = FocusSessionManager(repo, alarmScheduler, blockManager)
    }

    @Test
    fun `start creates a session with correct end time`() = runTest {
        val durationMinutes = 30
        val before = System.currentTimeMillis()
        val session = FocusSession(endTime = before + durationMinutes * 60_000L, isActive = true)
        coEvery { repo.startFocusSession(durationMinutes) } returns session

        val result = manager.start(durationMinutes)

        assertTrue(result.isActive)
        assertTrue(result.endTime > before)
        verify { alarmScheduler.scheduleFocusEnd(session.endTime) }
        verify { blockManager.invalidateCache() }
    }

    @Test
    fun `end clears active session and cancels alarm`() = runTest {
        manager.end()

        coVerify { repo.endFocusSession() }
        verify { alarmScheduler.cancelFocusEnd() }
        verify { blockManager.invalidateCache() }
    }

    @Test
    fun `isExpired returns true when end time has passed`() {
        val expired = FocusSession(endTime = System.currentTimeMillis() - 1000, isActive = true)
        assertTrue(manager.isExpired(expired))
    }

    @Test
    fun `isExpired returns false when end time is in the future`() {
        val active = FocusSession(endTime = System.currentTimeMillis() + 60_000, isActive = true)
        assertFalse(manager.isExpired(active))
    }

    @Test
    fun `getActive delegates to repo`() = runTest {
        val session = FocusSession(endTime = System.currentTimeMillis() + 60_000, isActive = true)
        coEvery { repo.getActiveSession() } returns session

        val result = manager.getActive()
        assertEquals(session, result)
    }

    @Test
    fun `getActive returns null when no session`() = runTest {
        coEvery { repo.getActiveSession() } returns null
        assertNull(manager.getActive())
    }
}
