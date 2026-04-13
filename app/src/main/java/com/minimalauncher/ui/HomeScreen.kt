package com.minimalauncher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.minimalauncher.data.FocusSession
import com.minimalauncher.data.PinnedApp
import com.minimalauncher.model.AppInfo
import com.minimalauncher.viewmodel.HomeViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val pinnedApps by vm.pinnedApps.collectAsState()
    val allApps by vm.allApps.collectAsState()
    val openCounts by vm.openCounts.collectAsState()
    val activeSession by vm.activeSession.collectAsState()
    val bedtimeActive by vm.bedtimeActive.collectAsState()

    var showFocusPicker by remember { mutableStateOf(false) }
    var showFocusEndConfirm by remember { mutableStateOf(false) }
    var currentTime by remember { mutableStateOf(currentTimeString()) }
    var currentDate by remember { mutableStateOf(currentDateString()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = currentTimeString()
            currentDate = currentDateString()
            vm.refreshOpenCounts()
            delay(30_000)
        }
    }

    val appMap = remember(allApps) { allApps.associateBy { it.packageName } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -40f) onOpenDrawer()
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            Spacer(Modifier.height(80.dp))

            // Clock
            Text(
                text = currentTime,
                fontSize = 72.sp,
                fontWeight = FontWeight.Thin,
                color = Color.White,
                letterSpacing = (-2).sp,
            )
            Text(
                text = currentDate,
                fontSize = 16.sp,
                color = DimText,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(Modifier.height(48.dp))

            // Bedtime mode banner
            if (bedtimeActive) {
                BedtimeBanner()
                Spacer(Modifier.height(24.dp))
            }

            // Focus session banner
            if (activeSession != null) {
                FocusSessionBanner(
                    session = activeSession!!,
                    onEnd = { showFocusEndConfirm = true },
                )
                Spacer(Modifier.height(24.dp))
            }

            // Pinned apps
            val pinned = pinnedApps.mapNotNull { pin ->
                appMap[pin.packageName]?.let { pin to it }
            }

            if (pinned.isEmpty()) {
                Text(
                    "Swipe up for all apps",
                    color = DimText,
                    fontSize = 14.sp,
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(pinned, key = { it.first.packageName }) { (pin, info) ->
                        PinnedAppRow(
                            info = info,
                            openCount = openCounts[info.packageName] ?: 0,
                            onClick = {
                                val launch = context.packageManager
                                    .getLaunchIntentForPackage(info.packageName)
                                if (launch != null) context.startActivity(launch)
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Bottom row: settings + focus button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onOpenSettings) {
                    Text("Settings", color = DimText, fontSize = 14.sp)
                }
                if (activeSession == null) {
                    TextButton(onClick = { showFocusPicker = true }) {
                        Text("Focus", color = AccentGreen, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Swipe hint
        Text(
            "↑",
            color = DimText,
            fontSize = 20.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        )
    }

    if (showFocusPicker) {
        FocusPickerDialog(
            onDismiss = { showFocusPicker = false },
            onStart = { minutes ->
                showFocusPicker = false
                vm.startFocusSession(minutes)
            },
        )
    }

    if (showFocusEndConfirm) {
        FocusEndConfirmDialog(
            onDismiss = { showFocusEndConfirm = false },
            onConfirm = {
                showFocusEndConfirm = false
                vm.endFocusSession()
            },
        )
    }
}

@Composable
private fun PinnedAppRow(info: AppInfo, openCount: Int, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = info.label,
                fontSize = 22.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White,
            )
            if (openCount > 0) {
                Text(
                    text = "$openCount opens",
                    fontSize = 12.sp,
                    color = if (openCount >= 10) AccentAmber else DimText,
                )
            }
        }
    }
}

@Composable
private fun FocusSessionBanner(session: FocusSession, onEnd: () -> Unit) {
    var remaining by remember { mutableStateOf(0L) }

    LaunchedEffect(session) {
        while (true) {
            remaining = maxOf(0L, session.endTime - System.currentTimeMillis())
            if (remaining == 0L) break
            delay(1000)
        }
    }

    val minutes = remaining / 60_000
    val seconds = (remaining % 60_000) / 1000

    Surface(
        color = Color(0xFF0D2010),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Focus session", color = AccentGreen, fontSize = 12.sp)
                Text(
                    "%02d:%02d remaining".format(minutes, seconds),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            TextButton(onClick = onEnd) {
                Text("End", color = AccentRed, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun BedtimeBanner() {
    Surface(
        color = Color(0xFF0A0A1A),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "Bedtime Mode — Good night",
            color = Color(0xFF7986CB),
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
fun FocusPickerDialog(onDismiss: () -> Unit, onStart: (Int) -> Unit) {
    var customMinutes by remember { mutableStateOf("") }
    val presets = listOf(15, 30, 45, 60)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start Focus Session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Block distracting apps for:", color = DimText, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { mins ->
                        OutlinedButton(onClick = { onStart(mins) }) {
                            Text("${mins}m")
                        }
                    }
                }
                OutlinedTextField(
                    value = customMinutes,
                    onValueChange = { customMinutes = it.filter { c -> c.isDigit() } },
                    label = { Text("Custom (min)") },
                    singleLine = true,
                )
                if (customMinutes.isNotBlank()) {
                    Button(
                        onClick = { onStart(customMinutes.toIntOrNull() ?: 30) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Start ${customMinutes}m focus") }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun FocusEndConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    var countdown by remember { mutableIntStateOf(10) }
    var canConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (countdown > 0) {
            delay(1000)
            countdown--
        }
        canConfirm = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("End focus session?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Are you sure you want to end your focus session early?", color = DimText)
                if (!canConfirm) {
                    Text(
                        "You can confirm in $countdown seconds…",
                        color = AccentAmber,
                        fontSize = 13.sp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = canConfirm) {
                Text("End session", color = if (canConfirm) AccentRed else DimText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep going") }
        },
    )
}

private fun currentTimeString(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun currentDateString(): String =
    SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
