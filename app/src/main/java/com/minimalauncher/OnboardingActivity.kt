package com.minimalauncher

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import com.minimalauncher.ui.AccentGreen
import com.minimalauncher.ui.DimText
import com.minimalauncher.ui.LauncherTheme
import com.minimalauncher.util.UserPreferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class OnboardingActivity : ComponentActivity() {

    @Inject lateinit var prefs: UserPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LauncherTheme {
                OnboardingScreen(
                    onComplete = {
                        lifecycleScope.launch {
                            prefs.setOnboardingDone(true)
                            startActivity(Intent(this@OnboardingActivity, MainActivity::class.java))
                            finish()
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }

    val steps = listOf(
        OnboardingStep(
            title = "Welcome",
            description = "Minimal Launcher helps you reduce screen time by putting you back in control of which apps you open and when.",
            actionLabel = "Get started",
            action = { step++ },
        ),
        OnboardingStep(
            title = "Accessibility Access",
            description = "Required to detect which app is in the foreground so rules can be enforced.\n\nNo screen content is ever read.",
            actionLabel = "Grant access",
            isGranted = { isAccessibilityEnabled(context) },
            action = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
        ),
        OnboardingStep(
            title = "Usage Stats",
            description = "Required to track how many minutes per day you spend in each app, so daily time limits work.",
            actionLabel = "Grant access",
            isGranted = { isUsageStatsGranted(context) },
            action = {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            },
        ),
        OnboardingStep(
            title = "Display Over Other Apps",
            description = "Allows the block screen to appear on top of any app immediately.\n\nOnly used when an app is blocked.",
            actionLabel = "Grant access",
            isGranted = { Settings.canDrawOverlays(context) },
            action = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    )
                )
            },
        ),
        OnboardingStep(
            title = "All set!",
            description = "Permissions granted. Long-press any app in the drawer to set rules, or swipe up from the home screen.",
            actionLabel = "Start using Minimal Launcher",
            action = { onComplete() },
        ),
    )

    val current = steps[step]
    var granted by remember { mutableStateOf(false) }

    // Re-check permission on step change AND when returning from Settings (ON_RESUME)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, step) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = current.isGranted?.invoke() ?: true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "${step + 1} / ${steps.size}",
                fontSize = 12.sp,
                color = DimText,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                current.title,
                fontSize = 28.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                current.description,
                fontSize = 15.sp,
                color = DimText,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
            )
            Spacer(Modifier.height(48.dp))

            if (current.isGranted != null) {
                if (granted) {
                    Text("✓ Granted", color = AccentGreen, fontSize = 16.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { step++ },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Continue") }
                } else {
                    Button(
                        onClick = { current.action() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(current.actionLabel) }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { step++ }) {
                        Text("Skip for now", color = DimText, fontSize = 13.sp)
                    }
                }
            } else {
                Button(
                    onClick = current.action,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(current.actionLabel) }
            }
        }
    }
}

private data class OnboardingStep(
    val title: String,
    val description: String,
    val actionLabel: String,
    val isGranted: (() -> Boolean)? = null,
    val action: () -> Unit,
)

private fun isAccessibilityEnabled(context: Context): Boolean {
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo.serviceInfo.packageName == context.packageName }
}

private fun isUsageStatsGranted(context: Context): Boolean {
    val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ops.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName,
        )
    } else {
        @Suppress("DEPRECATION")
        ops.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName,
        )
    }
    return mode == AppOpsManager.MODE_ALLOWED
}
