package com.lucas.auro.designsystem.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.components.AuroDsPrecisionSlider
import com.lucas.auro.designsystem.components.AuroDsSwitch
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroStaticCrystalSurface
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.theme.AuroDs
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val EQ_FREQ_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

private fun formatEqGain(gain: Float): String {
    if (abs(gain) < 0.05f) return "0"
    val isWhole = abs(gain - gain.roundToInt()) < 0.05f
    return if (isWhole) {
        String.format(Locale.US, "%+d", gain.roundToInt())
    } else {
        String.format(Locale.US, "%+.1f", gain)
    }
}

@Immutable
data class AuroDsEqPreset(
    val id: String,
    val name: String,
    val gains: List<Float>
)

/**
 * Etapa 5 — Equalizador DSP Hi-Fi (10 bandas + curva de resposta ao vivo + Preamp & Tone).
 * Superfícies elevadas sem bordas externas sobre OLED `#000000`, números tabulares `tnum` e controles monocromáticos.
 */
@Composable
fun AuroDsEqualizerScreen(
    eqEnabled: Boolean,
    onToggleEq: (Boolean) -> Unit,
    bandGains: List<Float>,
    onBandGainChange: (Int, Float) -> Unit,
    presets: List<AuroDsEqPreset>,
    activePresetId: String,
    onSelectPreset: (AuroDsEqPreset) -> Unit,
    preampDb: Float,
    onPreampChange: (Float) -> Unit,
    toneEnabled: Boolean,
    onToggleTone: (Boolean) -> Unit,
    bassDb: Float,
    onBassChange: (Float) -> Unit,
    trebleDb: Float,
    onTrebleChange: (Float) -> Unit,
    balance: Float,
    onBalanceChange: (Float) -> Unit,
    isMono: Boolean,
    onToggleMono: (Boolean) -> Unit,
    onSavePreset: () -> Unit,
    onResetEq: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Buttons,
    reducedTransparency: Boolean = false,
    listState: LazyListState = rememberLazyListState()
) {
    val cardShape = ContinuousRoundedCornerShape(20.dp, 0.6f)
    val chipShape = ContinuousRoundedCornerShape(12.dp, 0.6f)
    var activeDragBand by remember { mutableIntStateOf(-1) }
    // A8: A — the curve and fader caps flow toward each new gain with a firm spring (0.94 / 340);
    // the band under the finger tracks 1:1 (snap) so dragging never lags.
    val reduceMotion = rememberSystemReduceMotion()
    val motionTokens = AuroDs.motion
    val animatedGains = remember {
        List(10) { idx -> Animatable(bandGains.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)) }
    }
    for (idx in 0 until 10) {
        val target = bandGains.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
        LaunchedEffect(idx, target) {
            if (reduceMotion || activeDragBand == idx) {
                animatedGains[idx].snapTo(target)
            } else {
                animatedGains[idx].animateTo(target, motionTokens.dspCurveSpec(reduceMotion))
            }
        }
    }
    val animatedGainOf: (Int) -> Float = remember(animatedGains) {
        { idx -> animatedGains.getOrNull(idx)?.value ?: 0f }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AuroDs.colors.background)
    ) {
        // Top bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(start = 12.dp, end = 16.dp)
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .auroPressScale(backInteraction, pressedScale = 0.92f)
                    .auroStaticCrystalSurface(CircleShape, spec = glassSpec, reducedTransparency = reducedTransparency)
                    .clickable(
                        interactionSource = backInteraction,
                        indication = null,
                        onClick = onBack
                    )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Equalizador",
                style = AuroDs.typography.headline,
                color = AuroDs.colors.textPrimary,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            val saveInteraction = remember { MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .auroPressScale(saveInteraction, pressedScale = 0.92f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = saveInteraction,
                        indication = null,
                        onClick = onSavePreset
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkBorder,
                    contentDescription = "Salvar preset",
                    tint = Color.White.copy(alpha = 0.86f),
                    modifier = Modifier.size(20.dp)
                )
            }
            val resetInteraction = remember { MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .auroPressScale(resetInteraction, pressedScale = 0.92f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = resetInteraction,
                        indication = null,
                        onClick = onResetEq
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Resetar equalizador",
                    tint = Color.White.copy(alpha = 0.86f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            AuroDsSwitch(checked = eqEnabled, onCheckedChange = onToggleEq)
        }

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding()
        ) {
            // Presets
            item(key = "eq_presets", contentType = "presets") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(
                        items = presets,
                        key = { it.id },
                        contentType = { "eq_preset" }
                    ) { preset ->
                        val selected = preset.id == activePresetId
                        val chipInteraction = remember(preset.id) { MutableInteractionSource() }
                        val chipBg by animateColorAsState(
                            targetValue = if (selected) Color.White else AuroDs.colors.surface,
                            animationSpec = motionTokens.fastTintSpec(reduceMotion),
                            label = "eqPresetChipBg"
                        )
                        val chipText by animateColorAsState(
                            targetValue = if (selected) Color.Black else AuroDs.colors.textSecondary,
                            animationSpec = motionTokens.fastTintSpec(reduceMotion),
                            label = "eqPresetChipText"
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .auroPressScale(chipInteraction, pressedScale = 0.94f)
                                .clip(chipShape)
                                .background(chipBg)
                                .clickable(
                                    interactionSource = chipInteraction,
                                    indication = null,
                                    onClick = { onSelectPreset(preset) }
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = preset.name,
                                style = AuroDs.typography.label.copy(
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = chipText
                            )
                        }
                    }
                }
            }

            // Live Frequency-Response Curve Card
            item(key = "eq_curve", contentType = "curve") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(cardShape)
                        .background(AuroDs.colors.canvasElevated)
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                    ) {
                        Text(
                            text = "Curva de resposta",
                            style = AuroDs.typography.caption.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.sp
                            ),
                            color = AuroDs.colors.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (eqEnabled) "10 bandas · ±12 dB" else "Bypass",
                            style = AuroDs.typography.numeric.copy(
                                fontSize = 12.sp,
                                color = if (eqEnabled) AuroDs.colors.textSecondary else AuroDs.colors.textTertiary
                            )
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier
                                .width(26.dp)
                                .height(92.dp)
                        ) {
                            Text(
                                text = "+12",
                                style = AuroDs.typography.numeric.copy(
                                    fontSize = 11.sp,
                                    color = AuroDs.colors.textTertiary
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "0",
                                style = AuroDs.typography.numeric.copy(
                                    fontSize = 11.sp,
                                    color = AuroDs.colors.textTertiary
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "−12",
                                style = AuroDs.typography.numeric.copy(
                                    fontSize = 11.sp,
                                    color = AuroDs.colors.textTertiary
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        EqResponseCurve(
                            gainOf = animatedGainOf,
                            enabled = eqEnabled,
                            modifier = Modifier
                                .weight(1f)
                                .height(106.dp)
                        )
                    }
                }
            }

            // 10-Band Vertical Faders Card
            item(key = "eq_faders", contentType = "faders") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(cardShape)
                        .background(AuroDs.colors.canvasElevated)
                        .padding(horizontal = 6.dp, vertical = 14.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        val count = 10
                        for (idx in 0 until count) {
                            val gain = bandGains.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
                            val label = EQ_FREQ_LABELS.getOrElse(idx) { "${idx + 1}" }
                            val gainText = formatEqGain(gain)
                            val isDraggingThis = activeDragBand == idx

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(if (eqEnabled) 1f else 0.42f)
                            ) {
                                Text(
                                    text = gainText,
                                    style = AuroDs.typography.numeric.copy(
                                        fontSize = 11.sp,
                                        color = if (eqEnabled && (isDraggingThis || abs(gain) >= 0.05f)) {
                                            Color.White
                                        } else {
                                            AuroDs.colors.textTertiary
                                        }
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(8.dp))
                                VerticalEqFader(
                                    gainDb = { animatedGainOf(idx) },
                                    enabled = eqEnabled,
                                    isDragging = isDraggingThis,
                                    onDragStateChange = { dragging ->
                                        activeDragBand = if (dragging) idx else if (activeDragBand == idx) -1 else activeDragBand
                                    },
                                    onChange = { onBandGainChange(idx, it) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(134.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = label,
                                    style = AuroDs.typography.numeric.copy(
                                        fontSize = 11.sp,
                                        color = if (isDraggingThis) Color.White else AuroDs.colors.textSecondary
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Live floating readout pill shown strictly while dragging a band (zero layout shift)
                    if (eqEnabled && activeDragBand in 0 until EQ_FREQ_LABELS.size) {
                        val activeGain = bandGains.getOrElse(activeDragBand) { 0f }.coerceIn(-12f, 12f)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 0.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${EQ_FREQ_LABELS[activeDragBand]} Hz · ${formatEqGain(activeGain)} dB",
                                style = AuroDs.typography.numeric.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Preamp & Tone Card
            item(key = "eq_tone_card", contentType = "tone") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(cardShape)
                        .background(AuroDs.colors.canvasElevated)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    // Preamp
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Pré-amplificador",
                            style = AuroDs.typography.body.copy(fontWeight = FontWeight.Medium),
                            color = AuroDs.colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = String.format(Locale.US, "%+.1f dB", preampDb),
                            style = AuroDs.typography.numeric.copy(
                                fontSize = 13.sp,
                                color = if (eqEnabled) Color.White else AuroDs.colors.textTertiary
                            )
                        )
                    }
                    AuroDsPrecisionSlider(
                        value = preampDb,
                        onValueChange = onPreampChange,
                        valueRange = -12f..12f,
                        bipolarCenter = 0f,
                        enabled = eqEnabled
                    )

                    EqInnerDivider()

                    // Tone header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "Controle de Tom",
                            style = AuroDs.typography.body.copy(fontWeight = FontWeight.Medium),
                            color = AuroDs.colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        AuroDsSwitch(checked = toneEnabled, onCheckedChange = onToggleTone)
                    }
                    Spacer(Modifier.height(6.dp))
                    LabeledToneSlider(
                        label = "Graves",
                        valueText = String.format(Locale.US, "%+.1f dB", bassDb),
                        value = bassDb,
                        valueRange = -12f..12f,
                        enabled = toneEnabled,
                        onChange = onBassChange
                    )
                    Spacer(Modifier.height(6.dp))
                    LabeledToneSlider(
                        label = "Agudos",
                        valueText = String.format(Locale.US, "%+.1f dB", trebleDb),
                        value = trebleDb,
                        valueRange = -12f..12f,
                        enabled = toneEnabled,
                        onChange = onTrebleChange
                    )

                    EqInnerDivider()

                    // Balance
                    val balanceText = when {
                        abs(balance) < 0.03f -> "Centro"
                        balance < 0f -> "E ${(abs(balance) * 100f).roundToInt()}%"
                        else -> "D ${(balance * 100f).roundToInt()}%"
                    }
                    LabeledToneSlider(
                        label = "Balanço",
                        valueText = balanceText,
                        value = balance,
                        valueRange = -1f..1f,
                        enabled = true,
                        onChange = onBalanceChange
                    )

                    EqInnerDivider()

                    // Mono toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Áudio Mono",
                                style = AuroDs.typography.body.copy(fontWeight = FontWeight.Medium),
                                color = AuroDs.colors.textPrimary
                            )
                            Text(
                                text = "Combina canais esquerdo e direito",
                                style = AuroDs.typography.caption,
                                color = AuroDs.colors.textSecondary
                            )
                        }
                        AuroDsSwitch(checked = isMono, onCheckedChange = onToggleMono)
                    }
                }
            }
        }
    }
}

@Composable
private fun EqResponseCurve(
    gainOf: (Int) -> Float,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (enabled) Color.White else Color.White.copy(alpha = 0.30f)
    val fillTop = Color.White.copy(alpha = if (enabled) 0.14f else 0.04f)
    val gridColor = Color.White.copy(alpha = 0.07f)
    val zeroColor = Color.White.copy(alpha = 0.18f)
    val dotOuterColor = AuroDs.colors.canvasElevated

    Box(
        modifier = modifier.drawWithCache {
            val padH = 8.dp.toPx()
            val padV = 10.dp.toPx()
            val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
            val plotH = (size.height - padV * 2f).coerceAtLeast(1f)
            val zeroY = padV + plotH / 2f

            val points = Array(10) { Offset.Zero }
            val curvePath = Path()
            val fillPath = Path()
            val fillBrush = Brush.verticalGradient(
                0.0f to fillTop,
                0.5f to fillTop.copy(alpha = fillTop.alpha * 0.45f),
                1.0f to Color.Transparent,
                startY = padV,
                endY = size.height
            )
            val stroke = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()), 0f)
            val dotRadius = 3.dp.toPx()

            onDrawBehind {
                for (idx in 0 until 10) {
                    val g = gainOf(idx).coerceIn(-12f, 12f)
                    val x = padH + (idx / 9f) * plotW
                    val y = padV + ((12f - g) / 24f) * plotH
                    points[idx] = Offset(x, y)
                }

                // Smooth monotone cubic curve passing through all 10 band points
                curvePath.reset()
                curvePath.moveTo(points[0].x, points[0].y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    curvePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
                fillPath.reset()
                fillPath.addPath(curvePath)
                fillPath.lineTo(points.last().x, zeroY)
                fillPath.lineTo(points[0].x, zeroY)
                fillPath.close()

                // Horizontal +12 / -12 lines
                drawLine(gridColor, Offset(padH, padV), Offset(size.width - padH, padV), strokeWidth = 1f)
                drawLine(gridColor, Offset(padH, padV + plotH), Offset(size.width - padH, padV + plotH), strokeWidth = 1f)
                // Dashed 0 dB center baseline
                drawLine(
                    color = zeroColor,
                    start = Offset(padH, zeroY),
                    end = Offset(size.width - padH, zeroY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
                // Vertical ticks per band
                points.forEach { pt ->
                    drawLine(
                        color = gridColor,
                        start = Offset(pt.x, padV),
                        end = Offset(pt.x, padV + plotH),
                        strokeWidth = 1f
                    )
                }
                // Fill & stroke
                drawPath(path = fillPath, brush = fillBrush)
                drawPath(path = curvePath, color = lineColor, style = stroke)
                // Peak nodes
                points.forEach { pt ->
                    drawCircle(color = dotOuterColor, radius = dotRadius + 1.5.dp.toPx(), center = pt)
                    drawCircle(color = lineColor, radius = dotRadius, center = pt)
                }
            }
        }
    )
}

@Composable
private fun VerticalEqFader(
    gainDb: () -> Float,
    enabled: Boolean,
    isDragging: Boolean,
    onDragStateChange: (Boolean) -> Unit,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnDragStateChange by rememberUpdatedState(onDragStateChange)
    val railColor = AuroDs.colors.border
    val activeColor = if (enabled) Color.White else Color(0xFF5A5A64)
    val zeroTickColor = Color.White.copy(alpha = if (enabled) 0.34f else 0.16f)

    Box(
        modifier = modifier
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val padV = 6.dp.toPx()
                fun updateFromY(y: Float) {
                    val usable = (size.height - padV * 2f).coerceAtLeast(1f)
                    val norm = 1f - ((y - padV) / usable).coerceIn(0f, 1f)
                    val db = -12f + norm * 24f
                    val snapped = (db * 2f).roundToInt() / 2f
                    currentOnChange(snapped.coerceIn(-12f, 12f))
                }
                detectTapGestures { offset -> updateFromY(offset.y) }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val padV = 6.dp.toPx()
                fun updateFromY(y: Float) {
                    val usable = (size.height - padV * 2f).coerceAtLeast(1f)
                    val norm = 1f - ((y - padV) / usable).coerceIn(0f, 1f)
                    val db = -12f + norm * 24f
                    val snapped = (db * 2f).roundToInt() / 2f
                    currentOnChange(snapped.coerceIn(-12f, 12f))
                }
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        currentOnDragStateChange(true)
                        updateFromY(offset.y)
                    },
                    onDragEnd = { currentOnDragStateChange(false) },
                    onDragCancel = { currentOnDragStateChange(false) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        updateFromY(change.position.y)
                    }
                )
            }
            .drawWithCache {
                val railW = 3.dp.toPx()
                val padV = 6.dp.toPx()
                val usableH = (size.height - padV * 2f).coerceAtLeast(1f)
                val centerX = size.width / 2f
                val zeroY = padV + usableH / 2f
                val capW = 14.dp.toPx()
                val capH = 7.dp.toPx()
                val capRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                val railRadius = CornerRadius(railW / 2f, railW / 2f)
                val tickHalfW = 4.5.dp.toPx()
                val haloRadius = 11.dp.toPx()

                onDrawBehind {
                    // Full background rail
                    drawRoundRect(
                        color = railColor,
                        topLeft = Offset(centerX - railW / 2f, padV),
                        size = Size(railW, usableH),
                        cornerRadius = railRadius
                    )

                    // 0 dB center notch
                    drawLine(
                        color = zeroTickColor,
                        start = Offset(centerX - tickHalfW, zeroY),
                        end = Offset(centerX + tickHalfW, zeroY),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Active fill from 0 dB center toward thumb
                    val thumbY = padV + ((12f - gainDb().coerceIn(-12f, 12f)) / 24f) * usableH
                    val topY = minOf(zeroY, thumbY)
                    val botY = maxOf(zeroY, thumbY)
                    if (botY > topY) {
                        drawRoundRect(
                            color = activeColor,
                            topLeft = Offset(centerX - railW / 2f, topY),
                            size = Size(railW, botY - topY),
                            cornerRadius = railRadius
                        )
                    }

                    // Subtle halo glow while dragging
                    if (enabled && isDragging) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.22f),
                            radius = haloRadius,
                            center = Offset(centerX, thumbY)
                        )
                    }

                    // Hardware fader cap
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.55f),
                        topLeft = Offset(centerX - capW / 2f, thumbY - capH / 2f + 1.dp.toPx()),
                        size = Size(capW, capH),
                        cornerRadius = capRadius
                    )
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(centerX - capW / 2f, thumbY - capH / 2f),
                        size = Size(capW, capH),
                        cornerRadius = capRadius
                    )
                }
            }
    )
}

@Composable
private fun LabeledToneSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = AuroDs.typography.label.copy(fontSize = 14.sp),
                color = if (enabled) AuroDs.colors.textSecondary else AuroDs.colors.textTertiary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueText,
                style = AuroDs.typography.numeric.copy(
                    fontSize = 12.sp,
                    color = if (enabled) Color.White else AuroDs.colors.textTertiary
                )
            )
        }
        AuroDsPrecisionSlider(
            value = value,
            onValueChange = onChange,
            valueRange = valueRange,
            bipolarCenter = 0f,
            enabled = enabled
        )
    }
}

@Composable
private fun EqInnerDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .height(0.5.dp)
            .background(AuroDs.colors.border.copy(alpha = 0.7f))
    )
}
