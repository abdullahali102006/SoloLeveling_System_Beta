package com.hunter.system.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.hunter.system.SystemViewModel
import com.hunter.system.data.SaveData
import com.hunter.system.data.StatType
import com.hunter.system.data.SystemEngine
import com.hunter.system.ui.components.ButtonShape
import com.hunter.system.ui.components.LabelValue
import com.hunter.system.ui.components.SystemIconButton
import com.hunter.system.ui.components.SystemPanel
import com.hunter.system.ui.components.SystemProgressBar
import com.hunter.system.ui.theme.LocalSystemColors
import com.hunter.system.ui.theme.SystemPalette
import com.hunter.system.ui.theme.SystemType

@Composable
fun StatusScreen(data: SaveData, viewModel: SystemViewModel) {
    val colors = LocalSystemColors.current
    val player = data.player
    val rank = SystemEngine.rankFor(player.level)
    val next = SystemEngine.nextRank(player.level)
    val xpNeeded = SystemEngine.xpToNext(player.level)
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SystemPanel(title = "[ STATUS WINDOW ]", modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("NAME", style = SystemType.Label, color = SystemPalette.TextMuted)
                    Text(player.hunterName, style = SystemType.Value, color = SystemPalette.TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text("TITLE", style = SystemType.Label, color = SystemPalette.TextMuted)
                    Text(SystemEngine.titleFor(player.level), style = SystemType.Label, color = colors.accentSecondary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("LEVEL", style = SystemType.Label, color = SystemPalette.TextMuted)
                    Text("${player.level}", style = SystemType.Big, color = colors.accent)
                }
            }
            Spacer(Modifier.height(12.dp))
            RankBadge(rank.label)
            Spacer(Modifier.height(14.dp))
            Row {
                Text("EXP", style = SystemType.Label, color = SystemPalette.TextMuted, modifier = Modifier.weight(1f))
                Text("${player.xp} / $xpNeeded", style = SystemType.Label, color = SystemPalette.TextPrimary)
            }
            Spacer(Modifier.height(6.dp))
            SystemProgressBar(fraction = player.xp.toFloat() / xpNeeded, height = 12.dp)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = SystemPalette.Gold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("DAILY STREAK", style = SystemType.Label, color = SystemPalette.TextMuted, modifier = Modifier.weight(1f))
                Text(
                    text = if (data.penalty.active) "${player.streak} (PAUSED)" else "${player.streak} DAY" + if (player.streak == 1) "" else "S",
                    style = SystemType.Value,
                    color = if (data.penalty.active) SystemPalette.Crimson else SystemPalette.Gold
                )
            }
            Spacer(Modifier.height(6.dp))
            LabelValue("BEST STREAK", "${player.bestStreak}")
            LabelValue("TOTAL DAILY CLEARS", "${player.totalClears}")
        }

        SystemPanel(title = "[ ATTRIBUTES ]", modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("AVAILABLE POINTS", style = SystemType.Label, color = SystemPalette.TextMuted, modifier = Modifier.weight(1f))
                Text(
                    "${player.statPoints}",
                    style = SystemType.Value,
                    color = if (player.statPoints > 0) SystemPalette.Gold else SystemPalette.TextMuted
                )
            }
            Spacer(Modifier.height(10.dp))
            StatType.entries.forEach { type ->
                StatRow(
                    type = type,
                    value = player.stats.get(type),
                    canAllocate = player.statPoints > 0,
                    onAllocate = {
                        if (data.settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.allocateStat(type)
                    }
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Each level grants +${SystemEngine.POINTS_PER_LEVEL} allocatable point. Every 7th consecutive Daily Clear grants +1 bonus point.",
                style = MaterialTheme.typography.bodySmall,
                color = SystemPalette.TextMuted
            )
        }

        SystemPanel(title = "[ RANK PROGRESSION ]", modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = colors.accent)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (next == null) "Maximum rank reached." else "Next: ${next.label} at Level ${next.minLevel} (${next.minLevel - player.level} to go)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SystemPalette.TextPrimary
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "E 1–9 · D 10–19 · C 20–34 · B 35–49 · A 50–74 · S 75+",
                style = SystemType.Label,
                color = SystemPalette.TextMuted
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun RankBadge(label: String) {
    val colors = LocalSystemColors.current
    Row(
        modifier = Modifier
            .background(colors.accent.copy(alpha = 0.12f), ButtonShape)
            .border(1.dp, colors.accent, ButtonShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Shield, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("HUNTER RANK: $label", style = SystemType.Button, color = colors.accent)
    }
}

@Composable
private fun StatRow(type: StatType, value: Int, canAllocate: Boolean, onAllocate: () -> Unit) {
    val colors = LocalSystemColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .border(1.dp, colors.accent.copy(alpha = 0.6f), ButtonShape)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(type.label, style = SystemType.Button, color = colors.accent)
        }
        Spacer(Modifier.width(12.dp))
        Text(type.fullName, style = MaterialTheme.typography.bodyMedium, color = SystemPalette.TextMuted, modifier = Modifier.weight(1f))
        Text("$value", style = SystemType.Value, color = SystemPalette.TextPrimary)
        Spacer(Modifier.width(12.dp))
        SystemIconButton(
            icon = Icons.Filled.Add,
            contentDescription = "Allocate point to ${type.fullName}",
            onClick = onAllocate,
            enabled = canAllocate
        )
    }
}
