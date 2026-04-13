package com.minimalauncher.util

import com.minimalauncher.data.FocusSession
import com.minimalauncher.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FocusSessionManager @Inject constructor(
    private val repo: AppRepository,
    private val alarmScheduler: AlarmScheduler,
    private val blockManager: AppBlockManager,
) {
    fun observeActiveSession(): Flow<FocusSession?> = repo.activeSession

    suspend fun start(durationMinutes: Int): FocusSession {
        val session = repo.startFocusSession(durationMinutes)
        alarmScheduler.scheduleFocusEnd(session.endTime)
        blockManager.invalidateCache()
        return session
    }

    suspend fun end() {
        repo.endFocusSession()
        alarmScheduler.cancelFocusEnd()
        blockManager.invalidateCache()
    }

    suspend fun getActive(): FocusSession? = repo.getActiveSession()

    fun isExpired(session: FocusSession): Boolean =
        System.currentTimeMillis() >= session.endTime
}
