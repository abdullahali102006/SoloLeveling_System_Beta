package com.hunter.system.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.hunter.system.SystemViewModel
import com.hunter.system.data.PenaltyTask
import com.hunter.system.data.PenaltyType
import com.hunter.system.data.SaveData
import com.hunter.system.system.NotificationHelper
import com.hunter.system.ui.components.SystemButton
import com.hunter.system.ui.components.SystemIconButton
import com.hunter.system.ui.components.SystemPanel
import com.hunter.system.ui.components.SystemSwitchRow
import com.hunter.system.ui.components.SystemTextField
import com.hunter.system.ui.theme.LocalSystemColors
import com.hunter.system.ui.theme.SystemPalette
import com.hunter.system.ui.theme.SystemType

@Composable
fun SettingsScreen(
    data: SaveData,
    viewModel: SystemViewModel,
    onRequestNotificationPermission: () -> Unit
) {
    val colors = LocalSystemColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var name by remember(data.player.hunterName) { mutableStateOf(data.player.hunterName) }
    var importText by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<PenaltyTask?>(null) }
    var addingTask by remember { mutableStateOf(false) }
    var deletingTask by remember { mutableStateOf<PenaltyTask?>(null) }

    // Re-check notification permission whenever the screen resumes (e.g. after the system dialog).
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var notificationsAllowed by remember { mutableStateOf(NotificationHelper.canNotify(context)) }
    LaunchedEffect(lifecycleState) {
        if (lifecycleState == Lifecycle.State.RESUMED) notificationsAllowed = NotificationHelper.canNotify(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ------------------------------------------------ Profile
        SystemPanel(title = "[ HUNTER PROFILE ]", modifier = Modifier.fillMaxWidth()) {
            SystemTextField(value = name, onValueChange = { name = it.take(24) }, label = "Hunter name")
            Spacer(Modifier.height(10.dp))
            SystemButton(
                text = "SAVE NAME",
                icon = Icons.Filled.Save,
                enabled = name.isNotBlank() && name.trim() != data.player.hunterName,
                onClick = { viewModel.setHunterName(name) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // ------------------------------------------------ Toggles
        SystemPanel(title = "[ SYSTEM SETTINGS ]", modifier = Modifier.fillMaxWidth()) {
            SystemSwitchRow(
                title = "SOUND EFFECTS",
                subtitle = "Synthesised System chimes and alarms",
                checked = data.settings.soundEnabled,
                onCheckedChange = viewModel::setSound,
                icon = Icons.Filled.MusicNote
            )
            SystemSwitchRow(
                title = "HAPTICS",
                subtitle = "Vibration feedback on actions and alerts",
                checked = data.settings.hapticsEnabled,
                onCheckedChange = viewModel::setHaptics,
                icon = Icons.Filled.Vibration
            )
            SystemSwitchRow(
                title = "10:00 PM WARNING",
                subtitle = "Notify if daily quests are incomplete two hours before midnight",
                checked = data.settings.warningEnabled,
                onCheckedChange = viewModel::setWarning,
                icon = Icons.Filled.NotificationsActive
            )
            if (!notificationsAllowed) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Notifications are blocked. Warnings and Penalty alerts cannot reach you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SystemPalette.Crimson
                )
                Spacer(Modifier.height(8.dp))
                SystemButton(
                    text = "ALLOW NOTIFICATIONS",
                    icon = Icons.Filled.NotificationsActive,
                    onClick = onRequestNotificationPermission,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ------------------------------------------------ Punishment pool
        SystemPanel(title = "[ PUNISHMENT POOL ]", accent = SystemPalette.Crimson, modifier = Modifier.fillMaxWidth()) {
            Text(
                "One task is drawn at random whenever the Penalty Zone activates.",
                style = MaterialTheme.typography.bodySmall,
                color = SystemPalette.TextMuted
            )
            Spacer(Modifier.height(10.dp))
            data.penaltyPool.forEach { task ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (task.type == PenaltyType.TIMER) Icons.Filled.Timer else Icons.Filled.Warning,
                        contentDescription = null,
                        tint = SystemPalette.Crimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = SystemType.Label, color = SystemPalette.TextPrimary)
                        Text(task.description, style = MaterialTheme.typography.bodySmall, color = SystemPalette.TextMuted)
                        Text(
                            if (task.type == PenaltyType.TIMER) "SURVIVAL TIMER · ${task.target} MIN"
                            else "REPS · ${task.target} ${task.unit.uppercase()}",
                            style = SystemType.Label,
                            color = SystemPalette.CrimsonSoft
                        )
                    }
                    SystemIconButton(Icons.Filled.Edit, "Edit penalty", { editingTask = task }, accent = SystemPalette.CrimsonSoft)
                    Spacer(Modifier.width(6.dp))
                    SystemIconButton(
                        Icons.Filled.Delete,
                        "Delete penalty",
                        { deletingTask = task },
                        enabled = data.penaltyPool.size > 1,
                        accent = SystemPalette.Crimson
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            SystemButton(
                text = "ADD PENALTY TASK",
                icon = Icons.Filled.Add,
                accent = SystemPalette.Crimson,
                onClick = { addingTask = true },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // ------------------------------------------------ Backup
        SystemPanel(title = "[ BACKUP & RESTORE ]", modifier = Modifier.fillMaxWidth()) {
            SystemButton(
                text = "EXPORT SAVE TO CLIPBOARD",
                icon = Icons.Filled.ContentCopy,
                onClick = {
                    viewModel.exportJson { json ->
                        clipboard.setText(AnnotatedString(json))
                        backupStatus = "Save data copied to clipboard (${json.length} characters)."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            SystemTextField(
                value = importText,
                onValueChange = { importText = it },
                label = "Paste save JSON here",
                singleLine = false,
                minLines = 3,
                maxLines = 5
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SystemButton(
                    text = "PASTE",
                    icon = Icons.Filled.ContentPaste,
                    onClick = {
                        val text = clipboard.getText()?.text
                        if (text.isNullOrBlank()) backupStatus = "Clipboard is empty." else importText = text
                    },
                    modifier = Modifier.weight(1f)
                )
                SystemButton(
                    text = "IMPORT",
                    icon = Icons.Filled.Download,
                    enabled = importText.isNotBlank(),
                    filled = true,
                    onClick = { confirmImport = true },
                    modifier = Modifier.weight(1f)
                )
            }
            backupStatus?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = SystemType.Label, color = colors.accentSecondary)
            }
        }

        // ------------------------------------------------ Danger zone
        SystemPanel(title = "[ DANGER ZONE ]", accent = SystemPalette.Crimson, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Reset wipes level, stats, streak, quests and the punishment pool back to defaults.",
                style = MaterialTheme.typography.bodySmall,
                color = SystemPalette.TextMuted
            )
            Spacer(Modifier.height(10.dp))
            SystemButton(
                text = "RESET PLAYER",
                icon = Icons.Filled.RestartAlt,
                accent = SystemPalette.Crimson,
                onClick = { confirmReset = true },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // ------------------------------------------------ Debug
        SystemPanel(title = "[ DEBUG ]", accent = SystemPalette.Gold, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Test tools. Simulating a failure rewinds the quest day to yesterday with an incomplete quest and runs the real midnight check.",
                style = MaterialTheme.typography.bodySmall,
                color = SystemPalette.TextMuted
            )
            Spacer(Modifier.height(10.dp))
            SystemButton(
                text = "[DEBUG: SIMULATE MIDNIGHT FAILURE]",
                icon = Icons.Filled.BugReport,
                accent = SystemPalette.Gold,
                enabled = !data.penalty.active,
                onClick = { viewModel.simulateMidnightFailure() },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            SystemButton(
                text = "[DEBUG: SEND 10 PM WARNING NOW]",
                icon = Icons.Filled.NotificationsActive,
                accent = SystemPalette.Gold,
                onClick = { viewModel.testWarningNotification() },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            SystemButton(
                text = "[DEBUG: RUN BACKGROUND CHECK]",
                icon = Icons.Filled.BugReport,
                accent = SystemPalette.Gold,
                onClick = { viewModel.runBackgroundCheckNow() },
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    // ------------------------------------------------ Dialogs
    if (addingTask) {
        PenaltyTaskEditorDialog(
            initial = null,
            onDismiss = { addingTask = false },
            onSave = {
                viewModel.savePenaltyTask(it)
                addingTask = false
            }
        )
    }
    editingTask?.let { task ->
        PenaltyTaskEditorDialog(
            initial = task,
            onDismiss = { editingTask = null },
            onSave = {
                viewModel.savePenaltyTask(it)
                editingTask = null
            }
        )
    }
    deletingTask?.let { task ->
        ConfirmDialog(
            title = "[ REMOVE PENALTY ]",
            message = "Remove \"${task.title}\" from the Punishment Pool?",
            confirmLabel = "REMOVE",
            danger = true,
            onConfirm = {
                viewModel.deletePenaltyTask(task.id)
                deletingTask = null
            },
            onDismiss = { deletingTask = null }
        )
    }
    if (confirmImport) {
        ConfirmDialog(
            title = "[ IMPORT SAVE ]",
            message = "This overwrites your current progress with the pasted save data. Continue?",
            confirmLabel = "IMPORT",
            danger = true,
            onConfirm = {
                confirmImport = false
                viewModel.importJson(importText) { error ->
                    backupStatus = error ?: "Import successful. Save data restored."
                    if (error == null) importText = ""
                }
            },
            onDismiss = { confirmImport = false }
        )
    }
    if (confirmReset) {
        ConfirmDialog(
            title = "[ RESET PLAYER ]",
            message = "All progress will be permanently erased. Export a backup first if you may want it back. Reset now?",
            confirmLabel = "RESET",
            danger = true,
            onConfirm = {
                confirmReset = false
                viewModel.resetPlayer()
            },
            onDismiss = { confirmReset = false }
        )
    }
}
