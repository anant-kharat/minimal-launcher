package com.minimalauncher.repository

import android.content.Context
import android.content.pm.PackageManager
import com.minimalauncher.data.*
import com.minimalauncher.model.AppInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: BlockDao,
) {
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    val pinnedApps: Flow<List<PinnedApp>> = dao.observePinnedApps()
    val blockRules: Flow<List<BlockRule>> = dao.observeAllRules()
    val activeSession: Flow<FocusSession?> = dao.observeActiveSession()
    val intentionHistory: Flow<List<IntentionLog>> = dao.observeIntentionHistory()

    init {
        scope.launch { refreshAppList() }
    }

    suspend fun refreshAppList() = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(intent, PackageManager.GET_META_DATA)
        _apps.value = resolved
            .map { ri ->
                AppInfo(
                    packageName = ri.activityInfo.packageName,
                    label = ri.loadLabel(pm).toString(),
                    icon = ri.loadIcon(pm),
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun pinApp(packageName: String) {
        val current = dao.getPinnedApps()
        val nextPos = (current.maxOfOrNull { it.position } ?: -1) + 1
        dao.pinApp(PinnedApp(packageName, nextPos))
    }

    suspend fun unpinApp(packageName: String) = dao.unpinApp(packageName)

    suspend fun upsertRule(rule: BlockRule) = dao.upsertRule(rule)

    suspend fun deleteRule(packageName: String) = dao.deleteRuleByPackage(packageName)

    suspend fun getAllRules(): List<BlockRule> = dao.getAllRules()

    suspend fun getRule(packageName: String): BlockRule? = dao.getRule(packageName)

    suspend fun logOpen(packageName: String) {
        dao.logOpen(AppOpenLog(packageName = packageName))
    }

    suspend fun getTodayOpenCount(packageName: String): Int {
        val midnight = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return dao.getOpenCount(packageName, midnight)
    }

    suspend fun getAllTodayOpenCounts(): Map<String, Int> {
        val midnight = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return dao.getAllOpenCountsSince(midnight).associate { it.packageName to it.cnt }
    }

    suspend fun logIntention(packageName: String, appLabel: String, reason: String) {
        dao.logIntention(IntentionLog(packageName = packageName, appLabel = appLabel, reason = reason))
    }

    suspend fun startFocusSession(durationMinutes: Int): FocusSession {
        dao.clearActiveSession()
        val session = FocusSession(
            endTime = System.currentTimeMillis() + durationMinutes * 60_000L,
            isActive = true,
        )
        val id = dao.insertFocusSession(session)
        return session.copy(id = id)
    }

    suspend fun endFocusSession() = dao.clearActiveSession()

    suspend fun getActiveSession(): FocusSession? = dao.getActiveSession()

    suspend fun saveBedtime(schedule: BedtimeSchedule) = dao.saveBedtime(schedule)

    fun observeBedtime() = dao.observeBedtime()

    suspend fun getBedtime(): BedtimeSchedule? = dao.getBedtime()

    fun pruneOldData() {
        scope.launch {
            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
            dao.pruneOldLogs(thirtyDaysAgo)
            dao.pruneOldIntentions(thirtyDaysAgo)
        }
    }
}
