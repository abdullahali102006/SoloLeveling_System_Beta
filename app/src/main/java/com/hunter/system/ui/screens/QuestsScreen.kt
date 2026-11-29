package com.hunter.system.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hunter.system.SystemViewModel
import com.hunter.system.data.Quest
import com.hunter.system.data.QuestCategory
import com.hunter.system.data.SaveData
import com.hunter.system.ui.components.SystemButton
import com.hunter.system.ui.components.SystemIconButton
import com.hunter.system.ui.components.SystemPanel
import com.hunter.system.ui.components.SystemProgressBar
import com.hunter.system.ui.theme.LocalSystemColors
import com.hunter.system.ui.theme.SystemPalette
import com.hunter.system.ui.theme.SystemType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

fun categoryIcon(category: QuestCategory): ImageVector = when (category) {
    QuestCategory.PHYSICAL -> Icons.Filled.FitnessCenter
    QuestCategory.MENTAL -> Icons.Filled.Psychology
    QuestCategory.CONDITIONING -> Icons.Filled.SelfImprovement
    QuestCategory.DISCIPLINE -> Icons.Filled.TaskAlt
}

/** HH:MM:SS remaining until local midnight (i.e. through 23:59:59). */
fun timeUntilMidnight(nowMillis: Long): String {
    val zone = ZoneId.systemDefault()
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    val midnight = now.toLocalDate().plusDays(1).atStartOfDay(zone)
    val seconds = ChronoUnit.SECONDS.between(now, midnight).coerceAtLeast(0)
    return "%02d:%02d:%02d".format(seconds / 3600, (seconds % 3600) / 60, seconds % 60)
}

@Composable
fun QuestsScreen(data: SaveData, now: Long, viewModel: SystemViewModel) {
    if (data.penalty.active) {
        PenaltyScreen(data = data, now = now, viewModel = viewModel)
        return
    }

    val colors = LocalSystemColors.current
    val today = LocalDate.now().toString()
    val cleared = data.lastClearDate == today
    val completed = data.quests.count { it.isComplete }
    val total = data.quests.size

    var editing by remember { mutableStateOf<Quest?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Quest?>(null) }
    var confirmGenerate by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SystemPanel(title = "[ DAILY QUEST ]", modifier = Modifier.fillMaxWidth()) {
            Text("TIME REMAINING", style = SystemType.Label, color = SystemPalette.TextMuted)
            Text(
                text = timeUntilMidnight(now),
                style = SystemType.Timer,
                color = colors.accent,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Row {
                Text("OBJECTIVES CLEARED", style = SystemType.Label, color = SystemPalette.TextMuted, modifier = Modifier.weight(1f))
                Text("$completed / $total", style = SystemType.Label, color = SystemPalette.TextPrimary)
            }
            Spacer(Modifier.height(6.dp))
            SystemProgressBar(fraction = if (total == 0) 0f else completed.toFloat() / total)
            Spacer(Modifier.height(10.dp))
            if (cleared) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SystemPalette.Success)
                    Spacer(Modifier.width(8.dp))
                    Text("DAILY QUEST CLEARED — REWARDS GRANTED", style = SystemType.Label, color = SystemPalette.Success)
                }
            } else {
                Text(
                    "Clear every objective before midnight. An unfinished day sends you to the Penalty Zone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SystemPalette.TextMuted
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SystemButton(
                text = "GENERATE QUESTS",
                icon = Icons.Filled.Refresh,
                onClick = {
                    if (data.quests.any { it.progress > 0 }) confirmGenerate = true else viewModel.generateQuests()
                },
                modifier = Modifier.weight(1f)
            )
            SystemButton(
                text = "ADD QUEST",
                icon = Icons.Filled.Add,
                onClick = { adding = true },
                modifier = Modifier.weight(1f)
            )
        }

        if (data.quests.isEmpty()) {
            SystemPanel(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "No quests assigned. Generate a daily set or add your own.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SystemPalette.TextMuted
                )
            }
        }

        data.quests.forEach { quest ->
            QuestCard(
                quest = quest,
                onIncrement = { viewModel.incrementQuest(quest.id, it) },
                onComplete = { viewModel.completeQuest(quest.id) },
                onEdit = { editing = quest },
                onDelete = { deleting = quest }
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (adding) {
        QuestEditorDialog(
            initial = null,
            onDismiss = { adding = false },
            onSave = { title, target, unit, stat, category ->
                viewModel.addQuest(title, target, unit, stat, category)
                adding = false
            }
        )
    }

    editing?.let { quest ->
        QuestEditorDialog(
            initial = quest,
            onDismiss = { editing = null },
            onSave = { title, target, unit, stat, category ->
                viewModel.editQuest(quest.id, title, target, unit, stat, category)
                editing = null
            }
        )
    }

    deleting?.let { quest ->
        ConfirmDialog(
            title = "[ DELETE QUEST ]",
            message = "Remove \"${quest.title}\" from your daily quests?",
            confirmLabel = "DELETE",
            danger = true,
            onConfirm = {
                viewModel.deleteQuest(quest.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }

    if (confirmGenerate) {
        ConfirmDialog(
            title = "[ REGENERATE QUESTS ]",
            message = "The System will replace today's generated quests with a new balanced set. Progress on them will be lost. Custom quests are kept.",
            confirmLabel = "GENERATE",
            danger = false,
            onConfirm = {
                viewModel.generateQuests()
                confirmGenerate = false
            },
            onDismiss = { confirmGenerate = false }
        )
    }
}

@Composable
private fun QuestCard(
    quest: Quest,
    onIncrement: (Int) -> Unit,
    onComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalSystemColors.current
    val accent = if (quest.isComplete) SystemPalette.Success else colors.accent
    SystemPanel(modifier = Modifier.fillMaxWidth(), accent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(categoryIcon(quest.category), contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(quest.title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif), color = SystemPalette.TextPrimary)
                Text(
                    "${quest.category.label.uppercase()} · ${quest.stat.label}" + if (quest.isCustom) " · CUSTOM" else "",
                    style = SystemType.Label,
                    color = SystemPalette.TextMuted
                )
            }
            SystemIconButton(Icons.Filled.Edit, "Edit quest", onEdit, accent = accent)
            Spacer(Modifier.width(6.dp))
            SystemIconButton(Icons.Filled.Delete, "Delete quest", onDelete, accent = SystemPalette.CrimsonSoft)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${quest.progress} / ${quest.target} ${quest.unit}",
                style = SystemType.Value,
                color = accent,
                modifier = Modifier.weight(1f)
            )
            if (quest.isComplete) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Complete", tint = SystemPalette.Success)
                Spacer(Modifier.width(4.dp))
                Text("COMPLETE", style = SystemType.Label, color = SystemPalette.Success)
            }
        }
        Spacer(Modifier.height(6.dp))
        SystemProgressBar(fraction = quest.fraction, accent = accent)
        if (!quest.isComplete) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SystemButton("+1", onClick = { onIncrement(1) }, modifier = Modifier.weight(1f))
                SystemButton("+10", onClick = { onIncrement(10) }, modifier = Modifier.weight(1f))
                SystemButton("DONE", icon = Icons.Filled.Check, filled = true, onClick = onComplete, modifier = Modifier.weight(1.3f))
            }
        }
    }
}
