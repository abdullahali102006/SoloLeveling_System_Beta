package com.hunter.system.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hunter.system.ui.theme.LocalSystemColors
import com.hunter.system.ui.theme.SystemPalette
import com.hunter.system.ui.theme.SystemType

// ---------------------------------------------------------------- Shapes

/** Sharp sci-fi panel: top-left and bottom-right corners chamfered. Cut size is in pixels. */
fun chamferShape(cut: Float): Shape = GenericShape { size, _ ->
    val c = cut.coerceAtMost(size.minDimension / 3f)
    moveTo(c, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height - c)
    lineTo(size.width - c, size.height)
    lineTo(0f, size.height)
    lineTo(0f, c)
    close()
}

val PanelShape: Shape = chamferShape(40f)
val ButtonShape: Shape = chamferShape(22f)
val BarShape: Shape = chamferShape(14f)

// ---------------------------------------------------------------- Modifiers

/** Faint holographic grid + top glow drawn behind the screen. */
fun Modifier.holoGrid(color: Color, spacing: Dp = 28.dp): Modifier = this.drawBehind {
    if (size.minDimension <= 0f) return@drawBehind
    val step = spacing.toPx()
    val line = color.copy(alpha = 0.055f)
    var x = 0f
    while (x <= size.width) {
        drawLine(color = line, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = 0f
    while (y <= size.height) {
        drawLine(color = line, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.10f), Color.Transparent),
            center = Offset(size.width / 2f, size.height * 0.1f),
            radius = size.maxDimension * 0.75f
        )
    )
}

/** Soft outer glow following any [shape]. */
fun Modifier.glow(color: Color, shape: Shape, radius: Dp = 7.dp): Modifier = this.drawBehind {
    if (size.minDimension <= 0f) return@drawBehind
    val outline = shape.createOutline(size, layoutDirection, this)
    val r = radius.toPx()
    for (i in 3 downTo 1) {
        drawOutline(
            outline = outline,
            color = color.copy(alpha = 0.06f * (4 - i)),
            style = Stroke(width = r * i / 1.5f)
        )
    }
}

// ---------------------------------------------------------------- Panels & text

@Composable
fun SystemPanel(
    modifier: Modifier = Modifier,
    title: String? = null,
    accent: Color = LocalSystemColors.current.accent,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .glow(accent, PanelShape)
            .background(SystemPalette.Panel.copy(alpha = 0.94f), PanelShape)
            .border(1.dp, accent.copy(alpha = 0.85f), PanelShape)
            .padding(contentPadding)
    ) {
        if (title != null) {
            SystemHeader(title, accent)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.1f), Color.Transparent)))
            )
            Spacer(Modifier.height(12.dp))
        }
        content()
    }
}

@Composable
fun SystemHeader(text: String, color: Color = LocalSystemColors.current.accent, modifier: Modifier = Modifier) {
    Text(text = text, style = SystemType.Header, color = color, modifier = modifier)
}

@Composable
fun LabelValue(label: String, value: String, valueColor: Color = SystemPalette.TextPrimary, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = SystemType.Label, color = SystemPalette.TextMuted, modifier = Modifier.weight(1f))
        Text(value, style = SystemType.Label, color = valueColor)
    }
}

// ---------------------------------------------------------------- Buttons & selectors

@Composable
fun SystemButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = false,
    accent: Color = LocalSystemColors.current.accent,
    icon: ImageVector? = null
) {
    val color = if (enabled) accent else SystemPalette.TextMuted.copy(alpha = 0.45f)
    Row(
        modifier = modifier
            .clip(ButtonShape)
            .background(color.copy(alpha = if (filled) 0.22f else 0.07f), ButtonShape)
            .border(1.dp, color, ButtonShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = SystemType.Button,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SystemIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = LocalSystemColors.current.accent
) {
    val color = if (enabled) accent else SystemPalette.TextMuted.copy(alpha = 0.45f)
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(ButtonShape)
            .background(color.copy(alpha = 0.08f), ButtonShape)
            .border(1.dp, color.copy(alpha = 0.8f), ButtonShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = color, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun <T> ChipSelector(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSystemColors.current.accent
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .clip(ButtonShape)
                    .background(if (isSelected) accent.copy(alpha = 0.22f) else Color.Transparent, ButtonShape)
                    .border(1.dp, if (isSelected) accent else accent.copy(alpha = 0.35f), ButtonShape)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label(option),
                    style = SystemType.Label,
                    color = if (isSelected) accent else SystemPalette.TextMuted
                )
            }
        }
    }
}

@Composable
fun SystemSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector
) {
    val accent = LocalSystemColors.current.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = SystemType.Label, color = SystemPalette.TextPrimary)
            Text(subtitle, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = SystemPalette.TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SystemPalette.Void,
                checkedTrackColor = accent,
                checkedBorderColor = accent,
                uncheckedThumbColor = SystemPalette.TextMuted,
                uncheckedTrackColor = SystemPalette.Panel,
                uncheckedBorderColor = accent.copy(alpha = 0.4f)
            )
        )
    }
}

// ---------------------------------------------------------------- Progress

@Composable
fun SystemProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    accent: Color = LocalSystemColors.current.accent,
    height: Dp = 10.dp
) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(BarShape)
            .background(accent.copy(alpha = 0.10f), BarShape)
            .border(1.dp, accent.copy(alpha = 0.45f), BarShape)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(animated)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.45f), accent)))
        )
    }
}

// ---------------------------------------------------------------- Penalty visuals

@Composable
fun PenaltyBanner(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "penaltyBanner")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "penaltyBannerAlpha"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(SystemPalette.Crimson.copy(alpha = 0.06f + 0.14f * alpha))
            .border(1.dp, SystemPalette.Crimson.copy(alpha = alpha), RectangleShape)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "[! PENALTY ZONE ACTIVE !]",
            style = SystemType.Header,
            color = SystemPalette.Crimson.copy(alpha = 0.55f + 0.45f * alpha)
        )
    }
}

@Composable
fun PulsingWarningBorder(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "warningBorder")
    val alpha by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "warningBorderAlpha"
    )
    Box(
        modifier = modifier
            .glow(SystemPalette.Crimson.copy(alpha = alpha), RectangleShape, 10.dp)
            .border(2.dp, SystemPalette.Crimson.copy(alpha = alpha), RectangleShape)
    )
}

// ---------------------------------------------------------------- Inputs

@Composable
fun SystemTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6
) {
    val accent = LocalSystemColors.current.accent
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontFamily = FontFamily.Monospace) },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        shape = ButtonShape,
        modifier = modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accent,
            unfocusedBorderColor = accent.copy(alpha = 0.4f),
            focusedLabelColor = accent,
            unfocusedLabelColor = SystemPalette.TextMuted,
            cursorColor = accent,
            focusedTextColor = SystemPalette.TextPrimary,
            unfocusedTextColor = SystemPalette.TextPrimary,
            focusedContainerColor = SystemPalette.Void.copy(alpha = 0.6f),
            unfocusedContainerColor = SystemPalette.Void.copy(alpha = 0.4f)
        )
    )
}

// ---------------------------------------------------------------- Dialog frame

@Composable
fun SystemDialog(
    title: String,
    onDismiss: () -> Unit,
    accent: Color = LocalSystemColors.current.accent,
    dismissOnOutside: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnClickOutside = dismissOnOutside,
            dismissOnBackPress = dismissOnOutside,
            usePlatformDefaultWidth = false
        )
    ) {
        val visible = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(tween(250)) + scaleIn(initialScale = 0.85f, animationSpec = tween(300))
        ) {
            SystemPanel(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 520.dp),
                title = title,
                accent = accent,
                content = content
            )
        }
    }
}
