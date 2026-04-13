package com.minimalauncher.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalauncher.repository.AppRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class IntentionPromptActivity : ComponentActivity() {

    @Inject lateinit var repo: AppRepository

    companion object {
        private const val EXTRA_PACKAGE = "extra_package"
        private const val EXTRA_COUNT = "extra_count"

        fun createIntent(context: Context, packageName: String, openCount: Int): Intent =
            Intent(context, IntentionPromptActivity::class.java).apply {
                putExtra(EXTRA_PACKAGE, packageName)
                putExtra(EXTRA_COUNT, openCount)
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageName = intent.getStringExtra(EXTRA_PACKAGE) ?: run { finish(); return }
        val openCount = intent.getIntExtra(EXTRA_COUNT, 0)
        val appLabel = runCatching {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(packageName, 0)
            ).toString()
        }.getOrDefault(packageName)

        setContent {
            LauncherTheme {
                IntentionPromptScreen(
                    appLabel = appLabel,
                    openCount = openCount,
                    onSubmit = { reason ->
                        CoroutineScope(Dispatchers.IO).launch {
                            repo.logIntention(packageName, appLabel, reason)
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
fun IntentionPromptScreen(
    appLabel: String,
    openCount: Int,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var reason by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Before you open", fontSize = 14.sp, color = DimText)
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
                    "You've opened it $openCount time${if (openCount != 1) "s" else ""} today.",
                    fontSize = 13.sp,
                    color = DimText,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(40.dp))
            Text(
                "Why are you opening $appLabel?",
                fontSize = 16.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                placeholder = { Text("Type your reason…", color = DimText) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = DimText,
                    cursorColor = Color.White,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (reason.isNotBlank()) onSubmit(reason) }),
                minLines = 2,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { if (reason.isNotBlank()) onSubmit(reason) },
                enabled = reason.isNotBlank(),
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
