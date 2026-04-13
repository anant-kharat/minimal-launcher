package com.minimalauncher.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.minimalauncher.ui.BlockWallActivity
import com.minimalauncher.ui.DelayTimerActivity
import com.minimalauncher.ui.IntentionPromptActivity
import com.minimalauncher.util.AppBlockManager
import com.minimalauncher.util.BlockAction
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AppBlockingService : AccessibilityService() {

    @Inject lateinit var blockManager: AppBlockManager

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Default + job)

    /**
     * Packages we never intercept — evaluated BEFORE the BlockManager is hit.
     * Keeps the hot path fast and guarantees system features are never disrupted.
     * This mirrors [AppBlockManager.isEssential] as a first-pass guard.
     */
    private val ignoredPrefixes by lazy {
        listOf(
            packageName,          // our own launcher
            "com.android.systemui",
            "android",
            "com.android.phone",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.android.incallui",
            "com.android.emergency",
            "com.android.bluetooth",
            "com.android.wifi",
            "com.android.networkstack",
            "com.google.android.networkstack",
            "com.android.settings",
            "com.google.android.gms",
            "com.android.server",
        )
    }

    private fun shouldIgnore(pkg: String) = ignoredPrefixes.any { pkg.startsWith(it) }

    override fun onServiceConnected() {
        serviceInfo = serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.DEFAULT
            notificationTimeout = 100
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (shouldIgnore(pkg)) return
        // Fire-and-forget on Default dispatcher — never blocks the event thread
        scope.launch { evaluate(pkg) }
    }

    private suspend fun evaluate(packageName: String) {
        val decision = blockManager.getDecision(packageName)
        val intent: Intent? = when (decision.action) {
            BlockAction.HARD_BLOCK -> BlockWallActivity.createIntent(
                this, packageName, decision.openCountToday
            )
            BlockAction.INTENTION_PROMPT -> IntentionPromptActivity.createIntent(
                this, packageName, decision.openCountToday
            )
            BlockAction.DELAY_TIMER -> DelayTimerActivity.createIntent(
                this, packageName, decision.rule?.delaySeconds ?: 15, decision.openCountToday
            )
            BlockAction.ALLOW -> null
        }
        intent?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(it)
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
    }
}
