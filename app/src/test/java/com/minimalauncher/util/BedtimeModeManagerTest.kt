package com.minimalauncher.util

import com.minimalauncher.data.BedtimeSchedule
import com.minimalauncher.repository.AppRepository
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class BedtimeModeManagerTest {

    private lateinit var repo: AppRepository
    private lateinit var alarmScheduler: AlarmScheduler
    private lateinit var prefs: UserPreferences
    private lateinit var blockManager: AppBlockManager
    private lateinit var manager: BedtimeModeManager

    private val defaultSchedule = BedtimeSchedule(startMinutes = 22 * 60, endMinutes = 7 * 60, isEnabled = true)

    @Before
    fun setUp() {
        repo = mockk(relaxed = true)
        alarmScheduler = mockk(relaxed = true)
        prefs = mockk(relaxed = true)
        blockManager = mockk(relaxed = true)
        manager = BedtimeModeManager(repo, alarmScheduler, prefs, blockManager)
    }

    @Test
    fun `save enabled schedule persists and schedules both alarms`() = runTest {
        manager.save(defaultSchedule)

        coVerify { repo.saveBedtime(defaultSchedule) }
        verify { alarmScheduler.scheduleBedtimeStart(defaultSchedule.startMinutes) }
        verify { alarmScheduler.scheduleBedtimeEnd(defaultSchedule.endMinutes) }
    }

    @Test
    fun `save disabled schedule cancels alarms and deactivates`() = runTest {
        val disabled = defaultSchedule.copy(isEnabled = false)
        manager.save(disabled)

        coVerify { repo.saveBedtime(disabled) }
        verify { alarmScheduler.cancelBedtime() }
        coVerify { prefs.setBedtimeActive(false) }
        verify { blockManager.invalidateCache() }
    }

    @Test
    fun `activate sets bedtime active flag and invalidates cache`() = runTest {
        coEvery { repo.getBedtime() } returns defaultSchedule

        manager.activate()

        coVerify { prefs.setBedtimeActive(true) }
        verify { blockManager.invalidateCache() }
    }

    @Test
    fun `deactivate clears bedtime active flag and reschedules start alarm`() = runTest {
        coEvery { repo.getBedtime() } returns defaultSchedule

        manager.deactivate()

        coVerify { prefs.setBedtimeActive(false) }
        verify { blockManager.invalidateCache() }
        verify { alarmScheduler.scheduleBedtimeStart(defaultSchedule.startMinutes) }
    }

    @Test
    fun `rescheduleAll does nothing when no schedule saved`() = runTest {
        coEvery { repo.getBedtime() } returns null

        manager.rescheduleAll()

        verify(exactly = 0) { alarmScheduler.scheduleBedtimeStart(any()) }
        verify(exactly = 0) { alarmScheduler.scheduleBedtimeEnd(any()) }
    }

    @Test
    fun `rescheduleAll does nothing when schedule is disabled`() = runTest {
        coEvery { repo.getBedtime() } returns defaultSchedule.copy(isEnabled = false)

        manager.rescheduleAll()

        verify(exactly = 0) { alarmScheduler.scheduleBedtimeStart(any()) }
    }

    @Test
    fun `rescheduleAll schedules both alarms when enabled`() = runTest {
        coEvery { repo.getBedtime() } returns defaultSchedule

        manager.rescheduleAll()

        verify { alarmScheduler.scheduleBedtimeStart(defaultSchedule.startMinutes) }
        verify { alarmScheduler.scheduleBedtimeEnd(defaultSchedule.endMinutes) }
    }
}
