package com.minimalauncher.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockDao {

    // ── BlockRule ────────────────────────────────────────────────────────────

    @Query("SELECT * FROM block_rules")
    fun observeAllRules(): Flow<List<BlockRule>>

    @Query("SELECT * FROM block_rules")
    suspend fun getAllRules(): List<BlockRule>

    @Query("SELECT * FROM block_rules WHERE packageName = :pkg")
    suspend fun getRule(pkg: String): BlockRule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: BlockRule)

    @Delete
    suspend fun deleteRule(rule: BlockRule)

    @Query("DELETE FROM block_rules WHERE packageName = :pkg")
    suspend fun deleteRuleByPackage(pkg: String)

    // ── PinnedApp ────────────────────────────────────────────────────────────

    @Query("SELECT * FROM pinned_apps ORDER BY position ASC")
    fun observePinnedApps(): Flow<List<PinnedApp>>

    @Query("SELECT * FROM pinned_apps ORDER BY position ASC")
    suspend fun getPinnedApps(): List<PinnedApp>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun pinApp(app: PinnedApp)

    @Query("DELETE FROM pinned_apps WHERE packageName = :pkg")
    suspend fun unpinApp(pkg: String)

    // ── AppOpenLog ───────────────────────────────────────────────────────────

    @Insert
    suspend fun logOpen(log: AppOpenLog)

    @Query("SELECT COUNT(*) FROM app_open_log WHERE packageName = :pkg AND timestamp >= :since")
    suspend fun getOpenCount(pkg: String, since: Long): Int

    @Query("SELECT packageName, COUNT(*) as cnt FROM app_open_log WHERE timestamp >= :since GROUP BY packageName")
    suspend fun getAllOpenCountsSince(since: Long): List<PackageCount>

    @Query("DELETE FROM app_open_log WHERE timestamp < :before")
    suspend fun pruneOldLogs(before: Long)

    // ── IntentionLog ─────────────────────────────────────────────────────────

    @Insert
    suspend fun logIntention(log: IntentionLog)

    @Query("SELECT * FROM intention_log ORDER BY timestamp DESC LIMIT 100")
    fun observeIntentionHistory(): Flow<List<IntentionLog>>

    @Query("DELETE FROM intention_log WHERE timestamp < :before")
    suspend fun pruneOldIntentions(before: Long)

    // ── FocusSession ─────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSession): Long

    @Query("SELECT * FROM focus_sessions WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveSession(): FocusSession?

    @Query("SELECT * FROM focus_sessions WHERE isActive = 1 LIMIT 1")
    fun observeActiveSession(): Flow<FocusSession?>

    @Query("UPDATE focus_sessions SET isActive = 0 WHERE isActive = 1")
    suspend fun clearActiveSession()

    // ── BedtimeSchedule ──────────────────────────────────────────────────────

    @Query("SELECT * FROM bedtime_schedule WHERE id = 1")
    fun observeBedtime(): Flow<BedtimeSchedule?>

    @Query("SELECT * FROM bedtime_schedule WHERE id = 1")
    suspend fun getBedtime(): BedtimeSchedule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBedtime(schedule: BedtimeSchedule)
}

data class PackageCount(val packageName: String, val cnt: Int)
