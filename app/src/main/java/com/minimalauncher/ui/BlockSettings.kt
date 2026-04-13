package com.minimalauncher.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.minimalauncher.data.BedtimeSchedule
import com.minimalauncher.data.BlockRule
import com.minimalauncher.data.BlockType
import com.minimalauncher.data.IntentionLog
import com.minimalauncher.viewmodel.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun BlockSettingsScreen(
    onBack: () -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val blockRules by vm.blockRules.collectAsState()
    val bedtime by vm.bedtime.collectAsState()
    val intentionHistory by vm.intentionHistory.collectAsState()
    val delaySeconds by vm.delaySeconds.collectAsState()
    val focusPresets by vm.focusPresets.collectAsState()

    var showBedtimeEditor by remember { mutableStateOf(false) }
    var showIntentionHistory by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<BlockRule?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item {
            Spacer(Modifier.height(48.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("←", fontSize = 20.sp, color = DimText) }
                Spacer(Modifier.width(8.dp))
                Text("Settings", fontSize = 24.sp, fontWeight = FontWeight.Light, color = Color.White)
            }
            Spacer(Modifier.height(24.dp))
        }

        // ── Bedtime ──────────────────────────────────────────────────────────
        item {
            SectionHeader("Bedtime Mode")
            BedtimeCard(
                schedule = bedtime,
                onEdit = { showBedtimeEditor = true },
            )
            Spacer(Modifier.height(24.dp))
        }

        // ── Blocked apps ──────────────────────────────────────────────────────
        item { SectionHeader("Blocked Apps") }

        if (blockRules.isEmpty()) {
            item {
                Text(
                    "No rules yet. Long-press any app in the drawer to add one.",
                    color = DimText,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        } else {
            items(blockRules, key = { it.packageName }) { rule ->
                BlockRuleRow(
                    rule = rule,
                    onDelete = { vm.deleteRule(rule.packageName) },
                    onEdit = { editingRule = rule },
                )
            }
        }

        // ── Default delay ─────────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(24.dp))
            SectionHeader("Default Delay Timer")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(5, 10, 15, 20, 30).forEach { sec ->
                    FilterChip(
                        selected = delaySeconds == sec,
                        onClick = { vm.setDefaultDelay(sec) },
                        label = { Text("${sec}s") },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // ── Intention history ─────────────────────────────────────────────────
        item {
            SectionHeader("Intention History")
            TextButton(onClick = { showIntentionHistory = !showIntentionHistory }) {
                Text(
                    if (showIntentionHistory) "Hide" else "Show last 100 entries",
                    color = DimText,
                    fontSize = 13.sp,
                )
            }
        }

        if (showIntentionHistory) {
            items(intentionHistory, key = { it.id }) { log ->
                IntentionLogRow(log)
            }
        }

        // ── Change launcher ───────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(24.dp))
            SectionHeader("Default Launcher")
            TextButton(
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Change default launcher →",
                    color = DimText,
                    fontSize = 14.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    if (showBedtimeEditor) {
        BedtimeEditorDialog(
            current = bedtime,
            onDismiss = { showBedtimeEditor = false },
            onSave = { schedule ->
                vm.saveBedtime(schedule)
                showBedtimeEditor = false
            },
        )
    }

    editingRule?.let { rule ->
        BlockRuleEditorDialog(
            rule = rule,
            onDismiss = { editingRule = null },
            onSave = { vm.saveRule(it); editingRule = null },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        fontSize = 11.sp,
        color = DimText,
        letterSpacing = 1.5.sp,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}

@Composable
private fun BedtimeCard(schedule: BedtimeSchedule?, onEdit: () -> Unit) {
    Surface(
        color = Color(0xFF0A0A1A),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                if (schedule?.isEnabled == true) {
                    Text(
                        "${minutesToTime(schedule.startMinutes)} – ${minutesToTime(schedule.endMinutes)}",
                        color = Color.White,
                        fontSize = 16.sp,
                    )
                    Text("Enabled", color = AccentGreen, fontSize = 12.sp)
                } else {
                    Text("Disabled", color = DimText, fontSize = 14.sp)
                }
            }
            TextButton(onClick = onEdit) { Text("Edit", color = DimText) }
        }
    }
}

@Composable
private fun BlockRuleRow(rule: BlockRule, onDelete: () -> Unit, onEdit: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(rule.packageName.substringAfterLast('.'), color = Color.White, fontSize = 15.sp)
            Text(ruleDescription(rule), color = DimText, fontSize = 12.sp)
        }
        Row {
            TextButton(onClick = onEdit) { Text("Edit", color = DimText, fontSize = 12.sp) }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AccentRed)
            }
        }
    }
    HorizontalDivider(color = Color(0xFF1A1A1A), thickness = 0.5.dp)
}

@Composable
private fun IntentionLogRow(log: IntentionLog) {
    val fmt = remember { SimpleDateFormat("EEE HH:mm", Locale.getDefault()) }
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(log.appLabel, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(fmt.format(Date(log.timestamp)), color = DimText, fontSize = 11.sp)
        }
        Text(log.reason, color = DimText, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
    }
    HorizontalDivider(color = Color(0xFF1A1A1A), thickness = 0.5.dp)
}

@Composable
private fun BedtimeEditorDialog(
    current: BedtimeSchedule?,
    onDismiss: () -> Unit,
    onSave: (BedtimeSchedule) -> Unit,
) {
    var enabled by remember { mutableStateOf(current?.isEnabled ?: false) }
    var startH by remember { mutableIntStateOf((current?.startMinutes ?: 1320) / 60) }
    var startM by remember { mutableIntStateOf((current?.startMinutes ?: 1320) % 60) }
    var endH by remember { mutableIntStateOf((current?.endMinutes ?: 420) / 60) }
    var endM by remember { mutableIntStateOf((current?.endMinutes ?: 420) % 60) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bedtime Mode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Enable bedtime lock", color = Color.White)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                if (enabled) {
                    TimeRow("Bedtime starts", startH, startM,
                        onHour = { startH = it }, onMinute = { startM = it })
                    TimeRow("Bedtime ends", endH, endM,
                        onHour = { endH = it }, onMinute = { endM = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    BedtimeSchedule(
                        startMinutes = startH * 60 + startM,
                        endMinutes = endH * 60 + endM,
                        isEnabled = enabled,
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun TimeRow(label: String, hour: Int, minute: Int, onHour: (Int) -> Unit, onMinute: (Int) -> Unit) {
    Column {
        Text(label, color = DimText, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NumberPicker(value = hour, range = 0..23, onValueChange = onHour, label = "h")
            Text(":", color = Color.White, fontSize = 18.sp)
            NumberPicker(value = minute, range = 0..59, onValueChange = onMinute, label = "m")
        }
    }
}

@Composable
private fun NumberPicker(value: Int, range: IntRange, onValueChange: (Int) -> Unit, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { if (value > range.first) onValueChange(value - 1) }) { Text("−") }
        Text("%02d%s".format(value, label), color = Color.White, fontSize = 16.sp)
        TextButton(onClick = { if (value < range.last) onValueChange(value + 1) }) { Text("+") }
    }
}

@Composable
private fun BlockRuleEditorDialog(rule: BlockRule, onDismiss: () -> Unit, onSave: (BlockRule) -> Unit) {
    var blockType by remember { mutableStateOf(rule.blockType) }
    var dailyMinutes by remember { mutableIntStateOf(rule.dailyLimitMinutes) }
    var startMin by remember { mutableIntStateOf(rule.scheduleStartMinutes) }
    var endMin by remember { mutableIntStateOf(rule.scheduleEndMinutes) }
    var intention by remember { mutableStateOf(rule.intentionPromptEnabled) }
    var delaySeconds by remember { mutableIntStateOf(rule.delaySeconds) }
    var distracting by remember { mutableStateOf(rule.isDistracting) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(rule.packageName.substringAfterLast('.')) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Block type", color = DimText, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BlockType.entries.forEach { t ->
                        FilterChip(
                            selected = blockType == t,
                            onClick = { blockType = t },
                            label = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                if (blockType == BlockType.TIMED) {
                    Text("Daily limit (minutes)", color = DimText, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { if (dailyMinutes > 5) dailyMinutes -= 5 }) { Text("−") }
                        Text("${dailyMinutes}m", color = Color.White, modifier = Modifier.padding(horizontal = 8.dp))
                        TextButton(onClick = { dailyMinutes += 5 }) { Text("+") }
                    }
                }
                if (blockType == BlockType.SCHEDULED) {
                    TimeRow("Block from",
                        startMin / 60, startMin % 60,
                        { h -> startMin = h * 60 + startMin % 60 },
                        { m -> startMin = startMin / 60 * 60 + m },
                    )
                    TimeRow("Block until",
                        endMin / 60, endMin % 60,
                        { h -> endMin = h * 60 + endMin % 60 },
                        { m -> endMin = endMin / 60 * 60 + m },
                    )
                }
                HorizontalDivider(color = Color(0xFF2A2A2A))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Intention prompt", color = Color.White, fontSize = 14.sp)
                    Switch(checked = intention, onCheckedChange = { intention = it })
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Distracting (blocked in Focus)", color = Color.White, fontSize = 14.sp)
                    Switch(checked = distracting, onCheckedChange = { distracting = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    rule.copy(
                        blockType = blockType,
                        dailyLimitMinutes = dailyMinutes,
                        scheduleStartMinutes = startMin,
                        scheduleEndMinutes = endMin,
                        intentionPromptEnabled = intention,
                        delaySeconds = delaySeconds,
                        isDistracting = distracting,
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun ruleDescription(rule: BlockRule): String = when (rule.blockType) {
    BlockType.PERMANENT -> "Always blocked"
    BlockType.TIMED -> "Blocked after ${rule.dailyLimitMinutes}m/day"
    BlockType.SCHEDULED -> "Blocked ${minutesToTime(rule.scheduleStartMinutes)}–${minutesToTime(rule.scheduleEndMinutes)}"
}

private fun minutesToTime(min: Int): String = "%02d:%02d".format(min / 60, min % 60)
