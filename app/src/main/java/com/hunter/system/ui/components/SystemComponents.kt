package com.hunter.system.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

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

// ---------------------------------------------------------------- Background & modifiers

/** Holographic grid, top aura and edge vignette drawn behind the whole screen. */
fun Modifier.holoGrid(color: Color, spacing: Dp = 28.dp): Modifier = this.drawBehind {
    if (size.minDimension <= 0f) return@drawBehind
    val step = spacing.toPx()
    val minor = color.copy(alpha = 0.045f)
    val major = color.copy(alpha = 0.09f)
    var i = 0
    var x = 0f
    while (x <= size.width) {
        drawLine(if (i % 4 == 0) major else minor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
        i++
    }
    i = 0
    var y = 0f
    while (y <= size.height) {
        drawLine(if (i % 4 == 0) major else minor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
        i++
    }
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(size.width / 2f, 0f),
            radius = size.maxDimension * 0.65f
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, SystemPalette.VoidDeep.copy(alpha = 0.75f)),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = size.maxDimension * 0.75f
        )
    )
}

/** Soft outer glow following any [shape]. */
fun Modifier.glow(color: Color, shape: Shape, radius: Dp = 8.dp): Modifier = this.drawBehind {
    if (size.minDimension <= 0f) return@drawBehind
    val outline = shape.createOutline(size, layoutDirection, this)
    val r = radius.toPx()
    for (i in 4 downTo 1) {
        drawOutline(
            outline = outline,
            color = color.copy(alpha = color.alpha * 0.07f * (5 - i)),
            style = Stroke(width = r * i / 1.6f)
        )
    }
}

/** L-shaped brackets on the two square corners plus ticks along the edges. */
fun Modifier.cornerBrackets(color: Color, length: Dp = 16.dp, thickness: Dp = 2.dp): Modifier = this.drawBehind {
    if (size.minDimension <= 0f) return@drawBehind
    val l = length.toPx()
    val t = thickness.toPx()
    val w = size.width
    val h = size.height
    // top-right
    drawLine(color, Offset(w - l, t / 2), Offset(w, t / 2), t, StrokeCap.Square)
    drawLine(color, Offset(w - t / 2, 0f), Offset(w - t / 2, l), t, StrokeCap.Square)
    // bottom-left
    drawLine(color, Offset(0f, h - t / 2), Offset(l, h - t / 2), t, StrokeCap.Square)
    drawLine(color, Offset(t / 2, h - l), Offset(t / 2, h), t, StrokeCap.Square)
    // centre ticks
    val tick = l * 0.6f
    drawLine(color.copy(alpha = 0.7f), Offset(w / 2 - tick / 2, t / 2), Offset(w / 2 + tick / 2, t / 2), t, StrokeCap.Square)
    drawLine(color.copy(alpha = 0.7f), Offset(w / 2 - tick / 2, h - t / 2), Offset(w / 2 + tick / 2, h - t / 2), t, StrokeCap.Square)
}

/** Slowly rising mana particles behind the UI. Seamless loop. */
@Composable
fun ManaParticles(color: Color, modifier: Modifier = Modifier, count: Int = 32) {
    val seeds = remember(count) {
        List(count) { i ->
            val r = Random(i * 7919 + 13)
            floatArrayOf(
                r.nextFloat(),                    // x
                r.nextFloat(),                    // y phase
                (1 + r.nextInt(3)).toFloat(),     // speed (integer => seamless loop)
                0.8f + r.nextFloat() * 2.0f,      // radius dp
                r.nextFloat()                     // sway phase
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "mana")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(36_000, easing = LinearEasing), RepeatMode.Restart),
        label = "manaTime"
    )
    Canvas(modifier) {
        if (size.minDimension <= 0f) return@Canvas
        seeds.forEach { s ->
            val speed = s[2]
            val y = (((s[1] - time * speed) % 1f) + 1f) % 1f
            val sway = 0.012f * sin((time * speed * 2f + s[4]) * 2f * PI.toFloat())
            val center = Offset((s[0] + sway) * size.width, y * size.height)
            val fade = (0.25f + 0.75f * y).coerceIn(0f, 1f)
            val r = s[3].dp.toPx()
            drawCircle(color.copy(alpha = 0.06f * fade), radius = r * 4f, center = center)
            drawCircle(color.copy(alpha = 0.45f * fade), radius = r, center = center)
        }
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
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }

    val transition = rememberInfiniteTransition(label = "panelScan")
    val scan by transition.animateFloat(
        initialValue = -0.15f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart),
        label = "scanPosition"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * 28.dp.toPx()
            }
            .glow(accent, PanelShape)
            .clip(PanelShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        SystemPalette.PanelGlass.copy(alpha = 0.94f),
                        SystemPalette.Panel.copy(alpha = 0.95f),
                        SystemPalette.VoidDeep.copy(alpha = 0.95f)
                    )
                ),
                PanelShape
            )
            .drawBehind {
                // inner top sheen
                drawRect(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.10f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.25f
                    )
                )
                // moving scanline
                val band = 46.dp.toPx()
                val yPos = scan * size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.07f), Color.Transparent),
                        startY = yPos - band,
                        endY = yPos + band
                    ),
                    topLeft = Offset(0f, yPos - band),
                    size = Size(size.width, band * 2)
                )
            }
            .border(1.dp, accent.copy(alpha = 0.9f), PanelShape)
            .cornerBrackets(accent)
            .padding(4.dp)
            .border(1.dp, accent.copy(alpha = 0.16f), PanelShape)
            .padding(contentPadding)
    ) {
        if (title != null) {
            TitlePlate(title, accent)
            Spacer(Modifier.height(14.dp))
        }
        content()
    }
}

@Composable
private fun TitlePlate(title: String, accent: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, accent)))
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .widthIn(max = 280.dp)
                .glow(accent.copy(alpha = 0.7f), ButtonShape, 5.dp)
                .background(accent.copy(alpha = 0.10f), ButtonShape)
                .border(1.dp, accent.copy(alpha = 0.85f), ButtonShape)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = SystemType.Header.copy(shadow = Shadow(accent.copy(alpha = 0.9f), Offset.Zero, 16f)),
                color = Color.White.copy(alpha = 0.95f),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(accent, Color.Transparent)))
        )
    }
}

@Composable
fun SystemHeader(text: String, color: Color = LocalSystemColors.current.accent, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = SystemType.Header.copy(shadow = Shadow(color.copy(alpha = 0.85f), Offset.Zero, 16f)),
        color = color,
        modifier = modifier
    )
}

@Composable
fun LabelValue(label: String, value: String, valueColor: Color = SystemPalette.TextPrimary, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, tween(120), label = "buttonScale")
    val fill = when {
        pressed -> 0.34f
        filled -> 0.22f
        else -> 0.07f
    }
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glow(if (enabled) color.copy(alpha = if (pressed || filled) 0.9f else 0.45f) else Color.Transparent, ButtonShape, 5.dp)
            .clip(ButtonShape)
            .background(
                Brush.verticalGradient(listOf(color.copy(alpha = fill + 0.06f), color.copy(alpha = fill * 0.5f))),
                ButtonShape
            )
            .border(1.dp, color, ButtonShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = SystemType.Button.copy(
                shadow = if (enabled) Shadow(color.copy(alpha = 0.8f), Offset.Zero, 10f) else null
            ),
            color = if (filled && enabled) Color.White.copy(alpha = 0.95f) else color,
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, tween(120), label = "iconButtonScale")
    Box(
        modifier = modifier
            .size(38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glow(if (enabled) color.copy(alpha = if (pressed) 0.9f else 0.35f) else Color.Transparent, ButtonShape, 4.dp)
            .clip(ButtonShape)
            .background(color.copy(alpha = if (pressed) 0.28f else 0.08f), ButtonShape)
            .border(1.dp, color.copy(alpha = 0.85f), ButtonShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            ),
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
                    .glow(if (isSelected) accent.copy(alpha = 0.7f) else Color.Transparent, ButtonShape, 4.dp)
                    .clip(ButtonShape)
                    .background(if (isSelected) accent.copy(alpha = 0.22f) else Color.Transparent, ButtonShape)
                    .border(1.dp, if (isSelected) accent else accent.copy(alpha = 0.35f), ButtonShape)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label(option),
                    style = SystemType.Label,
                    color = if (isSelected) Color.White.copy(alpha = 0.95f) else SystemPalette.TextMuted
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
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(accent.copy(alpha = 0.10f), ButtonShape)
                .border(1.dp, accent.copy(alpha = 0.6f), ButtonShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = SystemType.Label, color = SystemPalette.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SystemPalette.TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent.copy(alpha = 0.75f),
                checkedBorderColor = accent,
                uncheckedThumbColor = SystemPalette.TextMuted,
                uncheckedTrackColor = SystemPalette.VoidDeep,
                uncheckedBorderColor = accent.copy(alpha = 0.4f)
            )
        )
    }
}

// ---------------------------------------------------------------- Progress

/** Segmented energy bar with a travelling shimmer. */
@Composable
fun SystemProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    accent: Color = LocalSystemColors.current.accent,
    height: Dp = 10.dp
) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "progress"
    )
    val transition = rememberInfiniteTransition(label = "barShimmer")
    val shimmer by transition.animateFloat(
        initialValue = -0.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "barShimmerPos"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .glow(accent.copy(alpha = 0.25f + 0.5f * animated), BarShape, 4.dp)
            .clip(BarShape)
            .background(SystemPalette.VoidDeep.copy(alpha = 0.8f), BarShape)
            .border(1.dp, accent.copy(alpha = 0.5f), BarShape)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(animated)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.35f), accent, Color.White.copy(alpha = 0.9f))))
        )
        Canvas(Modifier.matchParentSize()) {
            if (size.minDimension <= 0f) return@Canvas
            val filled = size.width * animated
            if (filled > 0f) {
                val cx = shimmer * size.width
                val half = size.width * 0.12f
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                        startX = cx - half,
                        endX = cx + half
                    ),
                    size = Size(filled, size.height)
                )
            }
            val segments = 24
            for (i in 1 until segments) {
                val x = size.width * i / segments
                drawLine(
                    SystemPalette.VoidDeep.copy(alpha = 0.6f),
                    Offset(x, 0f),
                    Offset(x, size.height),
                    strokeWidth = 1.5f
                )
            }
        }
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
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        SystemPalette.Crimson.copy(alpha = 0.10f + 0.20f * alpha),
                        Color.Transparent
                    )
                )
            )
            .border(1.dp, SystemPalette.Crimson.copy(alpha = alpha), RectangleShape)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "[! PENALTY ZONE ACTIVE !]",
            style = SystemType.Header.copy(shadow = Shadow(SystemPalette.Crimson, Offset.Zero, 22f * alpha)),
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
            .drawBehind {
                val w = 26.dp.toPx()
                val c = SystemPalette.Crimson.copy(alpha = 0.35f * alpha)
                drawRect(Brush.verticalGradient(listOf(c, Color.Transparent), 0f, w), size = Size(size.width, w))
                drawRect(
                    Brush.verticalGradient(listOf(Color.Transparent, c), size.height - w, size.height),
                    topLeft = Offset(0f, size.height - w),
                    size = Size(size.width, w)
                )
                drawRect(Brush.horizontalGradient(listOf(c, Color.Transparent), 0f, w), size = Size(w, size.height))
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, c), size.width - w, size.width),
                    topLeft = Offset(size.width - w, 0f),
                    size = Size(w, size.height)
                )
            }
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
            focusedContainerColor = SystemPalette.VoidDeep.copy(alpha = 0.7f),
            unfocusedContainerColor = SystemPalette.VoidDeep.copy(alpha = 0.5f)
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
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.8f, animationSpec = tween(320, easing = FastOutSlowInEasing))
        ) {
            SystemPanel(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 520.dp),
                title = title,
                accent = accent,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                content = content
            )
        }
    }
}
