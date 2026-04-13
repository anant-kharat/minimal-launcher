package com.minimalauncher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.minimalauncher.data.BlockRule
import com.minimalauncher.model.AppInfo
import com.minimalauncher.viewmodel.DrawerViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawer(
    onClose: () -> Unit,
    vm: DrawerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val apps by vm.filteredApps.collectAsState()
    val query by vm.query.collectAsState()
    val blockRules by vm.blockRules.collectAsState()

    var contextApp by remember { mutableStateOf<AppInfo?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 40f) onClose()
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(48.dp))

            OutlinedTextField(
                value = query,
                onValueChange = vm::setQuery,
                placeholder = { Text("Search apps…", color = DimText) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = DimText,
                    cursorColor = Color.White,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                ),
            )

            Spacer(Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(apps, key = { it.packageName }) { app ->
                    val rule = blockRules[app.packageName]
                    DrawerAppRow(
                        app = app,
                        rule = rule,
                        onLaunch = {
                            val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                            if (intent != null) context.startActivity(intent)
                        },
                        onLongPress = { contextApp = app },
                    )
                }
            }
        }
    }

    contextApp?.let { app ->
        AppContextMenu(
            app = app,
            rule = blockRules[app.packageName],
            vm = vm,
            onDismiss = { contextApp = null },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: AppInfo,
    rule: BlockRule?,
    onLaunch: () -> Unit,
    onLongPress: () -> Unit,
) {
    val isBlocked = rule != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onLaunch, onLongClick = onLongPress)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = app.label,
            fontSize = 18.sp,
            color = if (isBlocked) DimText else Color.White,
            fontWeight = FontWeight.Normal,
        )
        if (isBlocked) {
            Text("●", color = AccentRed, fontSize = 8.sp)
        }
    }
    HorizontalDivider(color = Color(0xFF1A1A1A), thickness = 0.5.dp)
}

@Composable
private fun AppContextMenu(
    app: AppInfo,
    rule: BlockRule?,
    vm: DrawerViewModel,
    onDismiss: () -> Unit,
) {
    var showDelayPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.label, fontWeight = FontWeight.Medium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ContextMenuItem("Pin to home") { vm.pinApp(app.packageName); onDismiss() }
                ContextMenuItem("Unpin from home") { vm.unpinApp(app.packageName); onDismiss() }
                HorizontalDivider(color = Color(0xFF2A2A2A))
                if (rule == null) {
                    ContextMenuItem("Block permanently", color = AccentRed) {
                        vm.blockPermanently(app.packageName); onDismiss()
                    }
                } else {
                    ContextMenuItem("Unblock", color = AccentGreen) {
                        vm.unblock(app.packageName); onDismiss()
                    }
                }
                ContextMenuItem(
                    if (rule?.intentionPromptEnabled == true) "Remove intention prompt"
                    else "Add intention prompt"
                ) {
                    vm.setIntentionPrompt(app.packageName, rule?.intentionPromptEnabled != true)
                    onDismiss()
                }
                ContextMenuItem("Set delay timer") { showDelayPicker = true }
                ContextMenuItem(
                    if (rule?.isDistracting != false) "Mark as non-distracting"
                    else "Mark as distracting"
                ) {
                    vm.tagAsDistracting(app.packageName, rule?.isDistracting == false)
                    onDismiss()
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )

    if (showDelayPicker) {
        DelayPickerDialog(
            current = rule?.delaySeconds ?: 15,
            onDismiss = { showDelayPicker = false },
            onSave = { seconds ->
                vm.setDelaySeconds(app.packageName, seconds)
                showDelayPicker = false
                onDismiss()
            },
        )
    }
}

@Composable
private fun ContextMenuItem(label: String, color: Color = Color.White, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp),
    ) {
        Text(label, color = color, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun DelayPickerDialog(current: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val options = listOf(5, 10, 15, 20, 30)
    var selected by remember { mutableIntStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delay timer") },
        text = {
            Column {
                Text("Wait before app opens:", color = DimText, fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { sec ->
                        FilterChip(
                            selected = selected == sec,
                            onClick = { selected = sec },
                            label = { Text("${sec}s") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selected) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
