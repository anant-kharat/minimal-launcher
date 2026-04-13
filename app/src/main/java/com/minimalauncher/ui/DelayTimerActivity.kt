package com.minimalauncher.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalauncher.repository.AppRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class DelayTimerActivity : ComponentActivity() {

    @Inject lateinit var repo: AppRepository

    companion object {
        private const val EXTRA_PACKAGE = "extra_package"
        private const val EXTRA_DELAY = "extra_delay"
        private const val EXTRA_COUNT = "extra_count"

        fun createIntent(context: Context, packageName: String, delaySeconds: Int, openCount: Int): Intent =
            Intent(context, DelayTimerActivity::class.java).apply {
                putExtra(EXTRA_PACKAGE, packageName)
                putExtra(EXTRA_DELAY, delaySeconds)
                putExtra(EXTRA_COUNT, openCount)
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageName = intent.getStringExtra(EXTRA_PACKAGE) ?: run { finish(); return }
        val delaySeconds = intent.getIntExtra(EXTRA_DELAY, 15)
        val openCount = intent.getIntExtra(EXTRA_COUNT, 0)
        val appLabel = runCatching {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(packageName, 0)
            ).toString()
        }.getOrDefault(packageName)

        setContent {
            LauncherTheme {
                DelayTimerScreen(
                    appLabel = appLabel,
                    openCount = openCount,
                    totalSeconds = delaySeconds,
                    onLaunch = {
                        CoroutineScope(Dispatchers.IO).launch {
                            repo.logOpen(packageName)
                        }
                        val launch = packageManager.getLaunchIntentForPackage(packageName)
                        if (launch != null) startActivity(launch)
                        finish()
                    },
                    onCancel = { finish() },
                )
            }
        }
    }
}

@Composable
fun DelayTimerScreen(
    appLabel: String,
    openCount: Int,
    totalSeconds: Int,
    onLaunch: () -> Unit,
    onCancel: () -> Unit,
) {
    var remaining by remember { mutableIntStateOf(totalSeconds) }
    var done by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (remaining > 0) {
            delay(1000)
            remaining--
        }
        done = true
    }

    val progress by animateFloatAsState(
        targetValue = remaining.toFloat() / totalSeconds.toFloat(),
        label = "countdown",
    )

    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Opening", fontSize = 14.sp, color = DimText)
            Spacer(Modifier.height(8.dp))
            Text(
                appLabel,
                fontSize = 32.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
            )
            if (openCount > 0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "$openCount opens today",
                    fontSize = 13.sp,
                    color = DimText,
                )
            }
            Spacer(Modifier.height(48.dp))

            if (!done) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(120.dp),
                        color = DimText,
                        strokeWidth = 2.dp,
                        trackColor = Color(0xFF1A1A1A),
                    )
                    Text(
                        "$remaining",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Thin,
                        color = Color.White,
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    "Are you sure?",
                    fontSize = 16.sp,
                    color = DimText,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(32.dp))
                TextButton(onClick = onCancel) {
                    Text("← Cancel", color = DimText)
                }
            } else {
                Button(
                    onClick = onLaunch,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                ) {
                    Text("Open $appLabel", fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onCancel) {
                    Text("← Stay here", color = DimText)
                }
            }
        }
    }
}
