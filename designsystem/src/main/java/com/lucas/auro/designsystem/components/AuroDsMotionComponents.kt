package com.lucas.auro.designsystem.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.glass.AuroDsGlassIcon
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import com.lucas.auro.designsystem.theme.LocalAuroDsAnimateAmbient

/**
 * Liquid color dissolve across album-derived contextual surfaces (A4: B).
 * Uses tween durations aligned with the blur-masked artwork crossfade so hues never hard-cut.
 */
@Composable
fun rememberAnimatedAlbumAccent(target: AuroDsAlbumAccent): AuroDsAlbumAccent {
    val reduceMotion = rememberSystemReduceMotion()
    val dominant by animateColorAsState(
        targetValue = target.dominant,
        animationSpec = AuroDs.motion.liquidColorSpec(reduceMotion),
        label = "auro_accent_dominant"
    )
    val vibrant by animateColorAsState(
        targetValue = target.vibrant,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 360),
        label = "auro_accent_vibrant"
    )
    val deepBackdrop by animateColorAsState(
        targetValue = target.deepBackdrop,
        animationSpec = AuroDs.motion.deepColorSpec(reduceMotion),
        label = "auro_accent_deep"
    )
    return remember(dominant, vibrant, deepBackdrop) {
        AuroDsAlbumAccent(
            dominant = dominant,
            vibrant = vibrant,
            deepBackdrop = deepBackdrop
        )
    }
}

private class KeyedContent(
    val key: Any,
    val content: @Composable () -> Unit
) {
    override fun equals(other: Any?): Boolean = other is KeyedContent && other.key == key
    override fun hashCode(): Int = key.hashCode()
}

/**
 * Soft blur-masked crossfade (A4: B) that avoids double-exposure when changing tracks.
 * Stays strictly at 0.dp blur on initial composition so screenshots and idle covers stay razor sharp.
 */
@Composable
fun AuroDsBlurCrossfade(
    targetKey: Any,
    modifier: Modifier = Modifier,
    blurPeak: Dp = 5.dp,
    externalBlur: Dp = 0.dp,
    reducedTransparency: Boolean = false,
    content: @Composable () -> Unit
) {
    val reduceMotion = rememberSystemReduceMotion()
    var lastKey by remember { mutableStateOf(targetKey) }
    val pulseBlur = remember { Animatable(0f) }

    LaunchedEffect(targetKey, reduceMotion, reducedTransparency) {
        if (targetKey != lastKey) {
            lastKey = targetKey
            if (!reduceMotion && !reducedTransparency && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                pulseBlur.snapTo(blurPeak.value)
                pulseBlur.animateTo(0f, tween(durationMillis = 240))
            } else {
                pulseBlur.snapTo(0f)
            }
        }
    }

    val totalBlurDp = if (reduceMotion || reducedTransparency) 0f else (pulseBlur.value + externalBlur.value).coerceAtLeast(0f)
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && totalBlurDp > 0.1f) {
        Modifier.blur(totalBlurDp.dp, BlurredEdgeTreatment.Rectangle)
    } else {
        Modifier
    }

    val keyed = remember(targetKey) { KeyedContent(targetKey, content) }
    Box(modifier = modifier.then(blurModifier)) {
        if (reduceMotion) {
            keyed.content()
        } else {
            Crossfade(
                targetState = keyed,
                animationSpec = tween(durationMillis = 220),
                label = "auro_blur_crossfade"
            ) { item ->
                item.content()
            }
        }
    }
}

/**
 * Optical Play/Pause icon swap (A7: A):
 * - Smooth scale (0.82 -> 1.0) + opacity crossfade with unclipped glass shadow bounds.
 * - Optical horizontal right-shift on the Play triangle so it feels visually centered.
 */
@Composable
fun AuroDsAnimatedPlayPauseIcon(
    isPlaying: Boolean,
    tint: Color,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    shadowSpec: AuroDsGlassShadowSpec? = null,
    enableShadow: Boolean = false
) {
    val reduceMotion = rememberSystemReduceMotion()
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            if (reduceMotion) {
                (fadeIn(tween(100)) togetherWith fadeOut(tween(80)))
                    .using(SizeTransform(clip = false))
            } else {
                ((scaleIn(initialScale = 0.82f, animationSpec = spring(dampingRatio = 1.0f, stiffness = 460f)) + fadeIn(tween(140))) togetherWith
                    (scaleOut(targetScale = 0.82f, animationSpec = tween(100)) + fadeOut(tween(100))))
                    .using(SizeTransform(clip = false))
            }
        },
        modifier = modifier,
        label = "auro_play_pause_swap"
    ) { nowPlaying ->
        val opticalOffsetX = if (!nowPlaying) {
            if (iconSize >= 24.dp) 1.5.dp else 1.2.dp
        } else {
            0.dp
        }
        val iconVector = if (nowPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
        val desc = if (nowPlaying) "Pausar" else "Reproduzir"
        if (shadowSpec != null) {
            AuroDsGlassIcon(
                imageVector = iconVector,
                contentDescription = desc,
                tint = tint,
                iconSize = iconSize,
                shadowSpec = shadowSpec,
                enableShadow = enableShadow,
                modifier = Modifier.offset(x = opticalOffsetX)
            )
        } else {
            Icon(
                imageVector = iconVector,
                contentDescription = desc,
                tint = tint,
                modifier = Modifier
                    .size(iconSize)
                    .offset(x = opticalOffsetX)
            )
        }
    }
}

/**
 * Single tactile heartbeat scale (1.0 -> 1.24 -> 1.0) paired with same-frame haptic feedback
 * when toggling a track to favorite (A7: A). Keyed on [itemKey] so changing tracks never pulses falsely.
 */
@Composable
fun rememberAuroFavoritePulse(
    isFavorite: Boolean,
    itemKey: Any = Unit
): State<Float> {
    val reduceMotion = rememberSystemReduceMotion()
    val haptic = LocalHapticFeedback.current
    val pulse = remember { Animatable(1f) }
    var lastKey by remember { mutableStateOf(itemKey) }
    var wasFavorite by remember { mutableStateOf(isFavorite) }

    LaunchedEffect(itemKey, isFavorite, reduceMotion) {
        if (itemKey != lastKey) {
            lastKey = itemKey
            wasFavorite = isFavorite
            pulse.snapTo(1f)
            return@LaunchedEffect
        }
        if (isFavorite && !wasFavorite) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (!reduceMotion) {
                pulse.snapTo(1f)
                pulse.animateTo(1.24f, spring(dampingRatio = 0.58f, stiffness = 780f))
                pulse.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 420f))
            }
        }
        wasFavorite = isFavorite
    }
    return pulse.asState()
}

/**
 * Live 3-bar active track indicator drawn strictly inside Canvas (A7: A).
 * Calms smoothly down to a resting baseline when paused, and never runs an InfiniteTransition
 * when Reduce Motion is enabled or [LocalAuroDsAnimateAmbient] is false (e.g. Roborazzi tests).
 */
@Composable
fun AuroDsLiveEqualizerBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    width: Dp = 15.dp,
    height: Dp = 13.dp,
    contentDescription: String? = null
) {
    val reduceMotion = rememberSystemReduceMotion()
    val animateAmbient = LocalAuroDsAnimateAmbient.current
    val liveFactor by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 240),
        label = "auro_eq_live_factor"
    )

    val useInfinite = isPlaying && !reduceMotion && animateAmbient
    val bars: Triple<State<Float>, State<Float>, State<Float>> = if (useInfinite) {
        val transition = rememberInfiniteTransition(label = "auro_eq_bars")
        Triple(
            transition.animateFloat(0.28f, 0.96f, infiniteRepeatable(tween(460), RepeatMode.Reverse), label = "eq_b1"),
            transition.animateFloat(0.92f, 0.24f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "eq_b2"),
            transition.animateFloat(0.42f, 0.88f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "eq_b3")
        )
    } else {
        remember {
            Triple(
                mutableStateOf(0.46f),
                mutableStateOf(0.92f),
                mutableStateOf(0.62f)
            )
        }
    }

    val semanticsMod = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .then(semanticsMod)
            .size(width = width, height = height)
    ) {
        val barW = 2.6.dp.toPx().coerceAtMost(size.width / 4f)
        val gap = ((size.width - barW * 3f) / 2f).coerceAtLeast(1f)
        val corner = CornerRadius(barW / 2f, barW / 2f)
        val restH = 0.24f
        val h1 = restH + (bars.first.value - restH) * liveFactor
        val h2 = restH + (bars.second.value - restH) * liveFactor
        val h3 = restH + (bars.third.value - restH) * liveFactor

        val heights = floatArrayOf(h1, h2, h3)
        for (i in 0..2) {
            val bh = (size.height * heights[i]).coerceAtLeast(barW)
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barW + gap), size.height - bh),
                size = Size(barW, bh),
                cornerRadius = corner
            )
        }
    }
}

/**
 * Interruptible slide-and-fade confirmation pill banner (A3: A).
 * Remembers the last non-null text while exiting so the banner never flashes empty mid-flight.
 */
@Composable
fun AuroDsToastBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    val reduceMotion = rememberSystemReduceMotion()
    var lastMessage by remember { mutableStateOf("") }
    if (!message.isNullOrEmpty()) {
        lastMessage = message
    }

    AnimatedVisibility(
        visible = !message.isNullOrEmpty(),
        enter = if (reduceMotion) {
            fadeIn(tween(120))
        } else {
            slideInVertically(spring(dampingRatio = 0.88f, stiffness = 420f)) { it } + fadeIn(tween(180))
        },
        exit = if (reduceMotion) {
            fadeOut(tween(100))
        } else {
            slideOutVertically(tween(140)) { it / 2 } + fadeOut(tween(140))
        },
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(AuroDs.shapes.pill)
                .background(Color(0xEB1D1F27))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = lastMessage,
                style = AuroDs.typography.label,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
