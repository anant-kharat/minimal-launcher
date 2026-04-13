package com.minimalauncher.util

import android.app.usage.UsageStatsManager
import android.content.Context
import com.minimalauncher.data.BlockRule
import com.minimalauncher.data.BlockType
import com.minimalauncher.repository.AppRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

enum class BlockAction {
    ALLOW,
    HARD_BLOCK,
    INTENTION_PROMPT,
    DELAY_TIMER,
}

data class AppDecision(
    val action: BlockAction,
    val rule: BlockRule? = null,
    val openCountToday: Int = 0,
)

@Singleton
class AppBlockManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: AppRepository,
    private val prefs: UserPreferences,
) {
    private val usageStats = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    /** In-memory cache: packageName → BlockRule */
    private val ruleCache = ConcurrentHashMap<String, BlockRule>()
    private val cacheMutex = Mutex()

    /** UsageStats cache: packageName → minutes used today (refreshed every 60s) */
    @Volatile private var usageCacheTime = 0L
    private val usageCache = ConcurrentHashMap<String, Long>()

    /**
     * Packages that are NEVER blocked — calling, Wi-Fi, Bluetooth, networking, and core system UI.
     * Any package matching these prefixes is also exempt (see [isEssential]).
     */
    private val essentialPackages = setOf(
        // Our own launcher
        context.packageName,
        // Phone & calling
        "com.android.phone",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.incallui",
        "com.android.server.telecom",
        "com.android.emergency",
        // System UI & settings
        "android",
        "com.android.systemui",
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
        "com.android.connectivity.resources",
        // Telephony / SIM
        "com.android.stk",
        "com.android.carrierconfig",
        // Package installer (needed to install/uninstall apps)
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        // Input methods (keyboard)
        "com.google.android.inputmethod.latin",
        "com.android.inputmethod.latin",
    )

    private fun isEssential(pkg: String): Boolean {
        if (pkg in essentialPackages) return true
        // Protect all sub-packages of core system services
        return pkg.startsWith("com.android.phone") ||
            pkg.startsWith("com.android.bluetooth") ||
            pkg.startsWith("com.android.systemui") ||
            pkg.startsWith("com.google.android.gms") ||
            pkg.startsWith("com.android.server")
    }

    suspend fun loadCache() = cacheMutex.withLock {
        ruleCache.clear()
        repo.getAllRules().forEach { ruleCache[it.packageName] = it }
    }

    fun invalidateCache() {
        // Called from SettingsViewModel on rule changes — will reload on next getDecision call
        ruleCache.clear()
    }

    suspend fun getDecision(packageName: String): AppDecision = withContext(Dispatchers.Default) {
        if (isEssential(packageName)) return@withContext AppDecision(BlockAction.ALLOW)

        if (ruleCache.isEmpty()) loadCache()

        val openCount = repo.getTodayOpenCount(packageName)

        // 1. Bedtime check
        val bedtimeActive = prefs.bedtimeCurrentlyActive.first()
        if (bedtimeActive) {
            return@withContext AppDecision(BlockAction.HARD_BLOCK, openCountToday = openCount)
        }

        // 2. Active focus session check
        val session = repo.getActiveSession()
        if (session != null && session.isActive && System.currentTimeMillis() < session.endTime) {
            val rule = ruleCache[packageName]
            if (rule == null || rule.isDistracting) {
                return@withContext AppDecision(BlockAction.HARD_BLOCK, rule, openCount)
            }
        }

        val rule = ruleCache[packageName]
            ?: return@withContext AppDecision(BlockAction.ALLOW, openCountToday = openCount)

        // 3. Permanent block
        if (rule.blockType == BlockType.PERMANENT) {
            return@withContext AppDecision(BlockAction.HARD_BLOCK, rule, openCount)
        }

        // 4. Usage timer block
        if (rule.blockType == BlockType.TIMED && rule.dailyLimitMinutes > 0) {
            val minutesUsed = getMinutesUsedToday(packageName)
            if (minutesUsed >= rule.dailyLimitMinutes) {
                return@withContext AppDecision(BlockAction.HARD_BLOCK, rule, openCount)
            }
        }

        // 5. Scheduled block
        if (rule.blockType == BlockType.SCHEDULED) {
            val nowMinutes = Calendar.getInstance().let {
                it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE)
            }
            val start = rule.scheduleStartMinutes
            val end = rule.scheduleEndMinutes
            val blocked = if (start <= end) {
                nowMinutes in start until end
            } else {
                // Overnight: e.g. 22:00 → 07:00
                nowMinutes >= start || nowMinutes < end
            }
            if (blocked) return@withContext AppDecision(BlockAction.HARD_BLOCK, rule, openCount)
        }

        // 6. Intention prompt
        if (rule.intentionPromptEnabled) {
            return@withContext AppDecision(BlockAction.INTENTION_PROMPT, rule, openCount)
        }

        // 7. Delay timer
        if (rule.delaySeconds > 0) {
            return@withContext AppDecision(BlockAction.DELAY_TIMER, rule, openCount)
        }

        AppDecision(BlockAction.ALLOW, rule, openCount)
    }

    private fun getMinutesUsedToday(packageName: String): Long {
        val now = System.currentTimeMillis()
        if (now - usageCacheTime > 60_000L) {
            usageCacheTime = now
            usageCache.clear()
            val midnight = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            usageStats.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, midnight, now,
            ).forEach { stat ->
                usageCache[stat.packageName] = stat.totalTimeInForeground / 60_000L
            }
        }
        return usageCache[packageName] ?: 0L
    }
}
