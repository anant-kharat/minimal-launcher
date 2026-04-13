package com.minimalauncher.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BlockWallActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_PACKAGE = "extra_package"
        private const val EXTRA_COUNT = "extra_count"

        fun createIntent(context: Context, packageName: String, openCount: Int): Intent =
            Intent(context, BlockWallActivity::class.java).apply {
                putExtra(EXTRA_PACKAGE, packageName)
                putExtra(EXTRA_COUNT, openCount)
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageName = intent.getStringExtra(EXTRA_PACKAGE) ?: ""
        val openCount = intent.getIntExtra(EXTRA_COUNT, 0)
        val appLabel = runCatching {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(packageName, 0)
            ).toString()
        }.getOrDefault(packageName)

        setContent {
            LauncherTheme {
                BlockWallScreen(
                    appLabel = appLabel,
                    openCount = openCount,
                    onGoBack = { finish() },
                )
            }
        }
    }
}

@Composable
fun BlockWallScreen(appLabel: String, openCount: Int, onGoBack: () -> Unit) {
    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("✕", fontSize = 48.sp, color = AccentRed)
            Spacer(Modifier.height(24.dp))
            Text(
                appLabel,
                fontSize = 28.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "This app is blocked.",
                fontSize = 16.sp,
                color = DimText,
                textAlign = TextAlign.Center,
            )
            if (openCount > 0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "You've opened $appLabel $openCount time${if (openCount != 1) "s" else ""} today.",
                    fontSize = 14.sp,
                    color = DimText,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(48.dp))
            TextButton(onClick = onGoBack) {
                Text("← Go back", color = DimText, fontSize = 16.sp)
            }
        }
    }
}
