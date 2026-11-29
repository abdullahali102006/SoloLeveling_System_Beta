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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hunter.system.SystemViewModel
import com.hunter.system.data.DefaultData
import com.hunter.system.data.PenaltyType
import com.hunter.system.data.SaveData
import com.hunter.system.data.SystemEngine
import com.hunter.system.ui.components.SystemButton
import com.hunter.system.ui.components.SystemPanel
import com.hunter.system.ui.components.SystemProgressBar
import com.hunter.system.ui.theme.SystemPalette
import com.hunter.system.ui.theme.SystemType

private fun formatRemaining(millis: Long): String {
    val total = (millis.coerceAtLeast(0) + 999) / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

@Composable
fun PenaltyScreen(data: SaveData, now: Long, viewModel: SystemViewModel) {
    val penalty = data.penalty
    val task = penalty.task ?: DefaultData.penaltyPool().first()
    val done = SystemEngine.penaltyDone(penalty, now)
    val crimson = SystemPalette.Crimson

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SystemPanel(title = "[! PENALTY QUEST !]", accent = crimson, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = crimson, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Yesterday's daily quests were not cleared. The System has assigned a mandatory penalty.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SystemPalette.TextPrimary
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(task.title.uppercase(), style = SystemType.Value, color = crimson)
            Spacer(Modifier.height(4.dp))
            Text(task.description, style = MaterialTheme.typography.bodyLarge, color = SystemPalette.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(task.type.label.uppercase(), style = SystemType.Label, color = SystemPalette.TextMuted)
            Spacer(Modifier.height(16.dp))

            when (task.type) {
                PenaltyType.REPS -> {
                    Text(
                        "${penalty.progress} / ${task.target} ${task.unit}",
                        style = SystemType.Big,
                        color = if (done) SystemPalette.Success else crimson,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    SystemProgressBar(
                        fraction = if (task.target <= 0) 1f else penalty.progress.toFloat() / task.target,
                        accent = if (done) SystemPalette.Success else crimson,
                        height = 12.dp
                    )
                    if (!done) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SystemButton("+1", onClick = { viewModel.addPenaltyReps(1) }, accent = crimson, modifier = Modifier.weight(1f))
                            SystemButton("+10", onClick = { viewModel.addPenaltyReps(10) }, accent = crimson, modifier = Modifier.weight(1f))
                            SystemButton("+25", onClick = { viewModel.addPenaltyReps(25) }, accent = crimson, modifier = Modifier.weight(1f))
                        }
                    }
                }

                PenaltyType.TIMER -> {
                    val end = penalty.timerEndMillis
                    if (end == null) {
                        Text(
                            formatRemaining(task.target * 60_000L),
                            style = SystemType.Timer,
                            color = crimson,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Once started, the Survival Timer cannot be paused, reset or skipped. Put the phone down until it reaches zero.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SystemPalette.TextMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        SystemButton(
                            text = "BEGIN SURVIVAL TIMER",
                            icon = Icons.Filled.PlayArrow,
                            filled = true,
                            accent = crimson,
                            onClick = { viewModel.startPenaltyTimer() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        val remaining = end - now
                        val totalMs = task.target * 60_000L
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = if (done) SystemPalette.Success else crimson)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (done) "SURVIVED" else "SURVIVAL TIMER RUNNING",
                                style = SystemType.Label,
                                color = if (done) SystemPalette.Success else crimson
                            )
                        }
                        Text(
                            formatRemaining(remaining),
                            style = SystemType.Timer,
                            color = if (done) SystemPalette.Success else crimson,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        SystemProgressBar(
                            fraction = if (totalMs <= 0) 1f else 1f - (remaining.coerceAtLeast(0).toFloat() / totalMs),
                            accent = if (done) SystemPalette.Success else crimson,
                            height = 12.dp
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            SystemButton(
                text = if (done) "EXIT PENALTY ZONE" else "PENALTY INCOMPLETE",
                icon = if (done) Icons.Filled.LockOpen else Icons.Filled.Lock,
                enabled = done,
                filled = done,
                accent = if (done) SystemPalette.Success else crimson,
                onClick = { viewModel.completePenalty() },
                modifier = Modifier.fillMaxWidth()
            )
        }

        SystemPanel(title = "[ RESTRICTIONS ]", accent = crimson, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = crimson, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Today's daily quests are LOCKED.", style = MaterialTheme.typography.bodyMedium, color = SystemPalette.TextPrimary)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = crimson, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Streak progression is paused.", style = MaterialTheme.typography.bodyMedium, color = SystemPalette.TextPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Complete the penalty quest to restore System access. The midnight countdown keeps running — today's quests still count once unlocked.",
                style = MaterialTheme.typography.bodySmall,
                color = SystemPalette.TextMuted
            )
            Spacer(Modifier.height(8.dp))
            Text("TIME LEFT TODAY: ${timeUntilMidnight(now)}", style = SystemType.Label, color = crimson)
        }
        Spacer(Modifier.height(8.dp))
    }
}
