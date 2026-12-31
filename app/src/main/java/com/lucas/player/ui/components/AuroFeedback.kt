package com.lucas.player.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object AuroHaptics {
    private var vibrator: Vibrator? = null

    fun init(context: Context) {
        val appContext = context.applicationContext
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun getVibrator(view: View?): Vibrator? {
        if (vibrator == null && view != null) init(view.context)
        return vibrator
    }

    private const val HAPTIC_FLAGS =
        HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING or HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING

    fun click(view: View? = null) {
        val vib = getVibrator(view)
        if (vib != null && vib.hasVibrator()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(20L)
                }
                return
            } catch (_: Exception) {}
        }
        view?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY, HAPTIC_FLAGS)
    }

    fun confirm(view: View? = null) {
        val vib = getVibrator(view)
        if (vib != null && vib.hasVibrator()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(35L)
                }
                return
            } catch (_: Exception) {}
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view?.performHapticFeedback(HapticFeedbackConstants.CONFIRM, HAPTIC_FLAGS)
        } else {
            view?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY, HAPTIC_FLAGS)
        }
    }

    fun reject(view: View? = null) {
        val vib = getVibrator(view)
        if (vib != null && vib.hasVibrator()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(longArrayOf(0, 25, 40, 30), -1)
                }
                return
            } catch (_: Exception) {}
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view?.performHapticFeedback(HapticFeedbackConstants.REJECT, HAPTIC_FLAGS)
        } else {
            view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS, HAPTIC_FLAGS)
        }
    }

    fun longPress(view: View? = null) {
        val vib = getVibrator(view)
        if (vib != null && vib.hasVibrator()) {
            try {
                @Suppress("DEPRECATION")
                vib.vibrate(45L)
                return
            } catch (_: Exception) {}
        }
        view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS, HAPTIC_FLAGS)
    }

    fun tick(view: View? = null) = sliderTick(view)

    fun sliderTick(view: View? = null) {
        val vib = getVibrator(view)
        if (vib != null && vib.hasVibrator()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(10L)
                }
                return
            } catch (_: Exception) {}
        }
        view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK, HAPTIC_FLAGS)
    }
}

@Stable
class AuroSnackbarState {
    data class SnackbarData(
        val text: String,
        val action: String? = null,
        val onAction: (() -> Unit)? = null,
        val durationMs: Long = if (action != null) 4000L else 3000L,
        val id: Long = System.currentTimeMillis()
    )

    var currentData by mutableStateOf<SnackbarData?>(null)
        private set

    private var dismissJob: Job? = null
    private var scope: CoroutineScope? = null

    fun bindScope(scope: CoroutineScope) {
        this.scope = scope
    }

    fun show(text: String, action: String? = null, onAction: (() -> Unit)? = null) {
        val data = SnackbarData(text = text, action = action, onAction = onAction)
        currentData = data
        dismissJob?.cancel()
        val s = scope ?: return
        dismissJob = s.launch {
            delay(data.durationMs)
            if (currentData?.id == data.id) {
                currentData = null
            }
        }
    }

    fun dismiss() {
        dismissJob?.cancel()
        currentData = null
    }
}

@Composable
fun rememberAuroSnackbarState(): AuroSnackbarState {
    val scope = rememberCoroutineScope()
    val state = remember { AuroSnackbarState() }
    DisposableEffect(scope) {
        state.bindScope(scope)
        onDispose { }
    }
    return state
}

@Composable
fun AuroSnackbarHost(
    state: AuroSnackbarState,
    modifier: Modifier = Modifier
) {
    val data = state.currentData
    var lastData by remember { mutableStateOf<AuroSnackbarState.SnackbarData?>(null) }
    if (data != null) lastData = data
    LaunchedEffect(data?.id) {
        if (data != null) {
            delay(data.durationMs)
            if (state.currentData?.id == data.id) state.dismiss()
        }
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = data != null,
        enter = androidx.compose.animation.slideInVertically(
            androidx.compose.animation.core.spring(dampingRatio = 0.88f, stiffness = 420f)
        ) { it } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)),
        exit = androidx.compose.animation.slideOutVertically(
            androidx.compose.animation.core.tween(140)
        ) { it / 2 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)),
        modifier = modifier.padding(horizontal = 20.dp)
    ) {
        val displayed = lastData ?: return@AnimatedVisibility
        Row(
            modifier = Modifier
                .background(
                    Color(0xEB1D1F27),
                    com.lucas.auro.designsystem.theme.AuroDs.shapes.pill
                )
                .padding(
                    start = 18.dp,
                    end = if (displayed.action != null) 8.dp else 18.dp,
                    top = 8.dp,
                    bottom = 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = displayed.text,
                style = com.lucas.auro.designsystem.theme.AuroDs.typography.label,
                color = Color.White,
                maxLines = 2,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (displayed.action != null && displayed.onAction != null) {
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = {
                    displayed.onAction.invoke()
                    state.dismiss()
                }) {
                    Text(
                        text = displayed.action,
                        style = com.lucas.auro.designsystem.theme.AuroDs.typography.label,
                        color = com.lucas.auro.designsystem.theme.AuroDs.albumAccent.vibrant
                    )
                }
            }
        }
    }
}

@Composable
fun AuroEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = com.lucas.auro.designsystem.theme.AuroDs.colors.textTertiary,
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = com.lucas.auro.designsystem.theme.AuroDs.typography.title,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = com.lucas.auro.designsystem.theme.AuroDs.typography.body,
            color = com.lucas.auro.designsystem.theme.AuroDs.colors.textSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(22.dp))
            val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .auroPressScale(interaction, pressedScale = 0.95f)
                    .height(48.dp)
                    .background(Color.White, com.lucas.auro.designsystem.theme.AuroDs.shapes.pill)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onAction
                    )
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = com.lucas.auro.designsystem.theme.AuroDs.typography.label,
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
fun AuroLoadingBar(modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier = modifier.fillMaxWidth().height(2.dp),
        color = Color.White,
        trackColor = AuroColor.Separator
    )
}

@Composable
fun AuroCoverPlaceholder(
    modifier: Modifier = Modifier,
    glass: Boolean = false,
    shape: Shape = RectangleShape
) {
    Box(
        modifier = modifier.background(Color(0xFF18181D), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.36f),
            modifier = Modifier.size(20.dp)
        )
    }
}
