package com.hunter.system.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hunter.system.SystemViewModel
import com.hunter.system.data.SaveData
import com.hunter.system.data.SystemEngine
import com.hunter.system.ui.components.PenaltyBanner
import com.hunter.system.ui.components.PulsingWarningBorder
import com.hunter.system.ui.components.SystemHeader
import com.hunter.system.ui.components.holoGrid
import com.hunter.system.ui.screens.QuestsScreen
import com.hunter.system.ui.screens.SettingsScreen
import com.hunter.system.ui.screens.StatusScreen
import com.hunter.system.ui.screens.SystemEventDialog
import com.hunter.system.ui.theme.LocalSystemColors
import com.hunter.system.ui.theme.SystemPalette
import com.hunter.system.ui.theme.SystemTheme
import com.hunter.system.ui.theme.SystemType

enum class SystemTab(val label: String, val icon: ImageVector) {
    STATUS("STATUS", Icons.Filled.Person),
    QUESTS("QUESTS", Icons.Filled.Bolt),
    SETTINGS("SYSTEM", Icons.Filled.Tune)
}

@Composable
fun SystemApp(viewModel: SystemViewModel, onRequestNotificationPermission: () -> Unit) {
    val save by viewModel.state.collectAsStateWithLifecycle()
    val now by viewModel.now.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val data = save
    val penaltyActive = data?.penalty?.active == true

    SystemTheme(penalty = penaltyActive) {
        val colors = LocalSystemColors.current
        var tab by rememberSaveable { mutableStateOf(SystemTab.STATUS) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SystemPalette.Void)
                .holoGrid(colors.accent)
        ) {
            if (data == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("[SYSTEM] INITIALIZING...", style = SystemType.Header, color = colors.accent)
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    topBar = { SystemTopBar(data) },
                    bottomBar = {
                        SystemBottomBar(selected = tab, onSelect = {
                            viewModel.feedback.click()
                            tab = it
                        })
                    }
                ) { padding ->
                    Box(
                        Modifier
                            .padding(padding)
                            .fillMaxSize()
                    ) {
                        when (tab) {
                            SystemTab.STATUS -> StatusScreen(data = data, viewModel = viewModel)
                            SystemTab.QUESTS -> QuestsScreen(data = data, now = now, viewModel = viewModel)
                            SystemTab.SETTINGS -> SettingsScreen(
                                data = data,
                                viewModel = viewModel,
                                onRequestNotificationPermission = onRequestNotificationPermission
                            )
                        }
                    }
                }
            }

            if (penaltyActive) {
                PulsingWarningBorder(Modifier.fillMaxSize())
            }
        }

        events.firstOrNull()?.let { event ->
            SystemEventDialog(event = event, onDismiss = viewModel::dismissEvent)
        }
    }
}

@Composable
private fun SystemTopBar(data: SaveData) {
    val colors = LocalSystemColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(SystemPalette.Void, SystemPalette.Void.copy(alpha = 0.6f))))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SystemHeader("[SYSTEM]", colors.accent)
                BlinkingCursor(colors.accent)
            }
            Text(
                text = "${data.player.hunterName.uppercase()}  ·  LV.${data.player.level}  ·  ${SystemEngine.rankFor(data.player.level).label}",
                style = SystemType.Label,
                color = SystemPalette.TextPrimary,
                maxLines = 1
            )
        }
        if (data.penalty.active) {
            PenaltyBanner()
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, colors.accent, Color.Transparent)))
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun BlinkingCursor(color: Color) {
    val transition = rememberInfiniteTransition(label = "cursor")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(530, easing = LinearEasing), RepeatMode.Reverse),
        label = "cursorAlpha"
    )
    Text(
        text = "_",
        style = SystemType.Header,
        color = color.copy(alpha = alpha),
        modifier = Modifier.padding(start = 2.dp)
    )
}

@Composable
private fun SystemBottomBar(selected: SystemTab, onSelect: (SystemTab) -> Unit) {
    val colors = LocalSystemColors.current
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, colors.accent, Color.Transparent)))
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(Brush.verticalGradient(listOf(colors.accent.copy(alpha = 0.12f), Color.Transparent)))
        )
        NavigationBar(containerColor = SystemPalette.VoidDeep.copy(alpha = 0.92f), tonalElevation = 0.dp) {
            SystemTab.entries.forEach { item ->
                val isSelected = item == selected
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelect(item) },
                    icon = { Icon(item.icon, contentDescription = item.label) },
                    label = {
                        Text(
                            item.label,
                            style = if (isSelected) SystemType.Header.copy(fontSize = 11.sp) else SystemType.Label
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        selectedTextColor = colors.accent,
                        indicatorColor = colors.accent.copy(alpha = 0.28f),
                        unselectedIconColor = SystemPalette.TextMuted,
                        unselectedTextColor = SystemPalette.TextMuted
                    )
                )
            }
        }
    }
}
