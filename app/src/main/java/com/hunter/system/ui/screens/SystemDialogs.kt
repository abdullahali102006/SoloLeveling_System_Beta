package com.hunter.system.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hunter.system.SystemEvent
import com.hunter.system.data.DailyReward
import com.hunter.system.data.PenaltyTask
import com.hunter.system.data.PenaltyType
import com.hunter.system.data.Quest
import com.hunter.system.data.QuestCategory
import com.hunter.system.data.StatType
import com.hunter.system.data.SystemEngine
import com.hunter.system.data.newId
import com.hunter.system.ui.components.ChipSelector
import com.hunter.system.ui.components.SystemButton
import com.hunter.system.ui.components.SystemDialog
import com.hunter.system.ui.components.SystemTextField
import com.hunter.system.ui.theme.LocalSystemColors
import com.hunter.system.ui.theme.SystemPalette
import com.hunter.system.ui.theme.SystemType

// ---------------------------------------------------------------- Generic confirm

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    danger: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = if (danger) SystemPalette.Crimson else LocalSystemColors.current.accent
    SystemDialog(title = title, onDismiss = onDismiss, accent = accent) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = SystemPalette.TextPrimary)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SystemButton("CANCEL", onClick = onDismiss, accent = SystemPalette.TextMuted, modifier = Modifier.weight(1f))
            SystemButton(confirmLabel, onClick = onConfirm, accent = accent, filled = true, modifier = Modifier.weight(1f))
        }
    }
}

// ---------------------------------------------------------------- Quest editor

@Composable
fun QuestEditorDialog(
    initial: Quest?,
    onDismiss: () -> Unit,
    onSave: (title: String, target: Int, unit: String, stat: StatType, category: QuestCategory) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var target by remember { mutableStateOf(initial?.target?.toString() ?: "10") }
    var unit by remember { mutableStateOf(initial?.unit ?: "reps") }
    var stat by remember { mutableStateOf(initial?.stat ?: StatType.STR) }
    var category by remember { mutableStateOf(initial?.category ?: QuestCategory.PHYSICAL) }
    var error by remember { mutableStateOf<String?>(null) }

    SystemDialog(
        title = if (initial == null) "[ NEW QUEST ]" else "[ EDIT QUEST ]",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SystemTextField(value = title, onValueChange = { title = it.take(60) }, label = "Quest title")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SystemTextField(
                    value = target,
                    onValueChange = { v -> target = v.filter { it.isDigit() }.take(6) },
                    label = "Target",
                    numeric = true,
                    modifier = Modifier.weight(1f)
                )
                SystemTextField(
                    value = unit,
                    onValueChange = { unit = it.take(16) },
                    label = "Unit",
                    modifier = Modifier.weight(1f)
                )
            }
            Text("CATEGORY", style = SystemType.Label, color = SystemPalette.TextMuted)
            ChipSelector(
                options = QuestCategory.entries.toList(),
                selected = category,
                label = { it.label },
                onSelect = { category = it }
            )
            Text("LINKED STAT", style = SystemType.Label, color = SystemPalette.TextMuted)
            ChipSelector(
                options = StatType.entries.toList(),
                selected = stat,
                label = { it.label },
                onSelect = { stat = it }
            )
            error?.let { Text(it, style = SystemType.Label, color = SystemPalette.Crimson) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SystemButton("CANCEL", onClick = onDismiss, accent = SystemPalette.TextMuted, modifier = Modifier.weight(1f))
                SystemButton(
                    text = "SAVE",
                    filled = true,
                    onClick = {
                        val parsed = target.toIntOrNull()
                        when {
                            title.isBlank() -> error = "Title is required."
                            parsed == null || parsed < 1 -> error = "Target must be at least 1."
                            else -> onSave(title, parsed, unit, stat, category)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Penalty task editor

@Composable
fun PenaltyTaskEditorDialog(
    initial: PenaltyTask?,
    onDismiss: () -> Unit,
    onSave: (PenaltyTask) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: PenaltyType.REPS) }
    var target by remember { mutableStateOf(initial?.target?.toString() ?: "50") }
    var unit by remember { mutableStateOf(initial?.unit ?: "reps") }
    var error by remember { mutableStateOf<String?>(null) }

    SystemDialog(
        title = if (initial == null) "[ NEW PENALTY ]" else "[ EDIT PENALTY ]",
        onDismiss = onDismiss,
        accent = SystemPalette.Crimson
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SystemTextField(value = title, onValueChange = { title = it.take(40) }, label = "Penalty title")
            SystemTextField(
                value = description,
                onValueChange = { description = it.take(140) },
                label = "Description",
                singleLine = false,
                minLines = 2
            )
            Text("TYPE", style = SystemType.Label, color = SystemPalette.TextMuted)
            ChipSelector(
                options = PenaltyType.entries.toList(),
                selected = type,
                label = { it.label },
                onSelect = { type = it }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SystemTextField(
                    value = target,
                    onValueChange = { v -> target = v.filter { it.isDigit() }.take(4) },
                    label = if (type == PenaltyType.TIMER) "Minutes" else "Reps",
                    numeric = true,
                    modifier = Modifier.weight(1f)
                )
                if (type == PenaltyType.REPS) {
                    SystemTextField(
                        value = unit,
                        onValueChange = { unit = it.take(16) },
                        label = "Unit",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            error?.let { Text(it, style = SystemType.Label, color = SystemPalette.Crimson) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SystemButton("CANCEL", onClick = onDismiss, accent = SystemPalette.TextMuted, modifier = Modifier.weight(1f))
                SystemButton(
                    text = "SAVE",
                    filled = true,
                    accent = SystemPalette.Crimson,
                    onClick = {
                        val parsed = target.toIntOrNull()
                        when {
                            title.isBlank() -> error = "Title is required."
                            parsed == null || parsed < 1 -> error = "Target must be at least 1."
                            type == PenaltyType.TIMER && parsed > 600 -> error = "Timer is capped at 600 minutes."
                            else -> onSave(
                                PenaltyTask(
                                    id = initial?.id ?: newId(),
                                    title = title.trim(),
                                    description = description.trim().ifBlank { title.trim() },
                                    type = type,
                                    target = parsed,
                                    unit = if (type == PenaltyType.TIMER) "min" else unit.trim().ifBlank { "reps" }
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ---------------------------------------------------------------- System events

@Composable
fun SystemEventDialog(event: SystemEvent, onDismiss: () -> Unit) {
    when (event) {
        is SystemEvent.Reward -> RewardDialog(event.reward, onDismiss)
        is SystemEvent.LevelUp -> SystemDialog(title = "[ LEVEL UP ]", onDismiss = onDismiss) {
            EventIcon(Icons.AutoMirrored.Filled.TrendingUp, LocalSystemColors.current.accent)
            Text(
                "LEVEL ${event.level}",
                style = SystemType.Big,
                color = LocalSystemColors.current.accent,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "+${event.points} allocatable stat point" + (if (event.points == 1) "" else "s") + ". Hunter rank: ${SystemEngine.rankFor(event.level).label}.",
                style = MaterialTheme.typography.bodyMedium,
                color = SystemPalette.TextPrimary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            SystemButton("ACKNOWLEDGE", onClick = onDismiss, filled = true, modifier = Modifier.fillMaxWidth())
        }

        is SystemEvent.PenaltyTriggered -> SystemDialog(
            title = "[! PENALTY QUEST INITIATED !]",
            onDismiss = onDismiss,
            accent = SystemPalette.Crimson,
            dismissOnOutside = false
        ) {
            EventIcon(Icons.Filled.Warning, SystemPalette.Crimson)
            Text(
                "The previous day closed with incomplete daily quests. You have been moved to the Penalty Zone.",
                style = MaterialTheme.typography.bodyMedium,
                color = SystemPalette.TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "ASSIGNED: ${event.taskTitle.uppercase()}",
                style = SystemType.Header,
                color = SystemPalette.Crimson,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            SystemButton(
                "ACCEPT PENALTY",
                onClick = onDismiss,
                filled = true,
                accent = SystemPalette.Crimson,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SystemEvent.PenaltyCleared -> SystemDialog(title = "[ PENALTY CLEARED ]", onDismiss = onDismiss, accent = SystemPalette.Success) {
            EventIcon(Icons.Filled.AutoAwesome, SystemPalette.Success)
            Text(
                "You survived the Penalty Zone. System Blue restored — today's daily quests are unlocked.",
                style = MaterialTheme.typography.bodyMedium,
                color = SystemPalette.TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            SystemButton("RETURN", onClick = onDismiss, filled = true, accent = SystemPalette.Success, modifier = Modifier.fillMaxWidth())
        }

        is SystemEvent.Message -> SystemDialog(title = event.title, onDismiss = onDismiss) {
            Text(event.body, style = MaterialTheme.typography.bodyMedium, color = SystemPalette.TextPrimary)
            Spacer(Modifier.height(16.dp))
            SystemButton("OK", onClick = onDismiss, filled = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun EventIcon(icon: ImageVector, tint: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(44.dp))
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun RewardDialog(reward: DailyReward, onDismiss: () -> Unit) {
    val accent = LocalSystemColors.current.accent
    SystemDialog(title = "[ DAILY QUEST CLEARED ]", onDismiss = onDismiss, dismissOnOutside = false) {
        EventIcon(Icons.Filled.AutoAwesome, SystemPalette.Gold)
        Text(
            "All objectives complete. Rewards have been distributed.",
            style = MaterialTheme.typography.bodyMedium,
            color = SystemPalette.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        RewardLine("EXPERIENCE", "+${reward.xp} XP", accent)
        if (reward.statPoints > 0) {
            RewardLine("7-DAY STREAK BONUS", "+${reward.statPoints} STAT POINT", SystemPalette.Gold)
        }
        reward.statGains.forEach { (type, amount) ->
            RewardLine("${type.label} (${type.fullName})", "+$amount", accent)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = SystemPalette.Gold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "STREAK: ${reward.streak} DAY" + if (reward.streak == 1) "" else "S",
                style = SystemType.Header,
                color = SystemPalette.Gold
            )
        }
        if (reward.levelsGained > 0) {
            Spacer(Modifier.height(10.dp))
            Text(
                "LEVEL UP! → LV.${reward.newLevel}  (+${reward.levelsGained * SystemEngine.POINTS_PER_LEVEL} points)",
                style = SystemType.Header,
                color = accent
            )
        }
        Spacer(Modifier.height(18.dp))
        SystemButton("CLAIM REWARDS", onClick = onDismiss, filled = true, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun RewardLine(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 26.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = SystemType.Label, color = SystemPalette.TextMuted, modifier = Modifier.weight(1f))
        Text(value, style = SystemType.Value, color = color)
    }
}
