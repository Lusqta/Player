package com.lucas.player.ui.screens

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as ComposeRepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.lucas.player.R
import com.lucas.player.data.LyricsManager
import com.lucas.player.model.Track
import com.lucas.player.queue.QueueSection
import com.lucas.player.queue.RepeatMode
import com.lucas.player.queue.ShuffleMode
import com.lucas.player.ui.components.*
import com.lucas.player.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun formatTrackTechnicalFooter(track: Track): String {
    val parts = mutableListOf<String>()
    if (track.formatTag.isNotBlank()) {
        parts += track.formatTag.trim().uppercase(Locale.US)
    }
    if (track.bitrateKbps > 0) {
        parts += "${track.bitrateKbps} kbps"
    }
    if (track.sampleRateHz > 0) {
        parts += if (track.sampleRateHz % 1000 == 0) {
            "${track.sampleRateHz / 1000} kHz"
        } else {
            String.format(Locale.US, "%.1f kHz", track.sampleRateHz / 1000f)
        }
    }
    if (track.year > 0) {
        parts += track.year.toString()
    }
    if (track.replayGainTrackGain != 0f) {
        parts += String.format(Locale.US, "RG %+.2f dB", track.replayGainTrackGain)
    }
    return parts.joinToString("  ·  ")
}

enum class PlayerSheetTab {
    LYRICS,
    QUEUE
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

private fun intervalProgress(p: Float, start: Float, end: Float): Float {
    if (end <= start) return if (p >= end) 1f else 0f
    return ((p - start) / (end - start)).coerceIn(0f, 1f)
}

/**
 * Forma de recorte dinâmico em curva contínua (squircle G2, cornerSmoothing = 0.6f) avaliada
 * apenas na fase de graphicsLayer (zero recomposição por frame) para interpolar os cantos
 * do Mini Player (screenCornerRadius - horizontalMargin) até screenCornerRadius.
 */
private class MorphingRectShape(
    private val left: Float,
    private val top: Float,
    private val right: Float,
    private val bottom: Float,
    private val radius: Float,
    private val cornerSmoothing: Float = 0.6f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        return Outline.Generic(
            buildContinuousRoundedRectPath(
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                topLeft = radius,
                topRight = radius,
                bottomRight = radius,
                bottomLeft = radius,
                cornerSmoothing = cornerSmoothing
            )
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MorphingRectShape) return false
        return left == other.left &&
            top == other.top &&
            right == other.right &&
            bottom == other.bottom &&
            radius == other.radius &&
            cornerSmoothing == other.cornerSmoothing
    }

    override fun hashCode(): Int {
        var result = left.hashCode()
        result = 31 * result + top.hashCode()
        result = 31 * result + right.hashCode()
        result = 31 * result + bottom.hashCode()
        result = 31 * result + radius.hashCode()
        result = 31 * result + cornerSmoothing.hashCode()
        return result
    }
}

private data class BackdropArtKey(
    val trackId: Long,
    val bitmap: Bitmap?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuroNowPlayingScreen(
    track: Track?,
    isPlaying: Boolean,
    progressMs: Long,
    durationMs: Long,
    coverBitmap: Bitmap?,
    customAlbumMediaPath: String? = null,
    isAlbumGif: Boolean = false,
    albumMediaVersion: Int = 0,
    customAlbumMedia: com.lucas.player.data.MusicDatabase.CustomMedia? = null,
    albumNotes: String = "",
    onSaveAlbumNotes: ((String, String) -> Unit)? = null,
    shuffleMode: ShuffleMode,
    repeatMode: RepeatMode,
    priorityTracks: List<Track> = emptyList(),
    regularTracks: List<Track> = emptyList(),
    playbackHistory: List<Pair<Long, Track>> = emptyList(),
    currentTrackId: Long = track?.id ?: -1L,
    onQueueTrackClick: (Track, Int, Boolean) -> Unit = { _, _, _ -> },
    onRemoveQueueTrack: (Track) -> Unit = {},
    onClearQueue: () -> Unit = {},
    onClearManualQueue: () -> Unit = onClearQueue,
    onClearHistory: () -> Unit = {},
    onMoveUpcomingItem: (section: QueueSection, from: Int, to: Int) -> Unit = { _, _, _ -> },
    onRemoveUpcomingItem: (section: QueueSection, index: Int) -> Track? = { _, _ -> null },
    onInsertUpcomingItem: (section: QueueSection, index: Int, track: Track) -> Unit = { _, _, _ -> },
    onPlayTrack: (Track) -> Unit = { _ -> },
    onEnqueueNext: (Track) -> Unit = {},
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onBeginFastForward: () -> Unit = {},
    onEndFastForward: () -> Unit = {},
    onBeginRewind: () -> Unit = {},
    onEndRewind: () -> Unit = {},
    onRatingChanged: (Int) -> Unit = {},
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onCollapse: () -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onOpenTrackInfo: () -> Unit,
    onOpenAudioInfo: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onAddToQueue: () -> Unit = {},
    onGoToAlbum: () -> Unit = {},
    onGoToArtist: () -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    transitionProgressProvider: () -> Float = { 1f },
    isClosingTransition: Boolean = false,
    appBackdropLayer: GraphicsLayer? = null,
    appBackdropOrigin: Offset = Offset.Zero,
    isAppBackdropReady: () -> Boolean = { false },
    onExpandFromMini: () -> Unit = {},
    onInteractiveDragDelta: ((Float) -> Unit)? = null,
    onInteractiveDragEnd: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (track == null) {
        if (transitionProgressProvider() > 0.5f) {
            AuroEmptyState(
                icon = Icons.Rounded.MusicOff,
                title = stringResource(R.string.no_file_loaded),
                message = stringResource(R.string.empty_queue_message),
                actionLabel = stringResource(R.string.empty_queue_action),
                onAction = onCollapse,
                modifier = modifier
                    .fillMaxSize()
                    .background(AuroColor.Black)
            )
        }
        return
    }

    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val accentState = LocalAuroAccent.current
    val color1 = accentState.mesh1.value
    val color2 = accentState.mesh2.value
    val reduceMotion = rememberReduceMotion()
    val coroutineScope = rememberCoroutineScope()

    val expandProgress = remember { Animatable(0f) }
    var activeSheetTab by remember { mutableStateOf(PlayerSheetTab.LYRICS) }
    val snackbarState = rememberAuroSnackbarState()
    var showOptionsMenu by remember { mutableStateOf(false) }

    // Estados discretos derivados para montar/desmontar shader e habilitar gestos sem recompor por frame
    val isPlayerShaderActive by remember {
        derivedStateOf { transitionProgressProvider() > 0.002f }
    }
    val isMiniLayerVisible by remember {
        derivedStateOf { transitionProgressProvider() < 0.98f }
    }
    val isExpandedInteractive by remember {
        derivedStateOf { transitionProgressProvider() >= 0.50f }
    }

    // Garante que a sheet interna de Letras/Fila recolha quando o Player fecha
    LaunchedEffect(isPlayerShaderActive) {
        if (!isPlayerShaderActive && expandProgress.value > 0f) {
            expandProgress.snapTo(0f)
        }
    }

    var lyricsData by remember(track.id) { mutableStateOf<LyricsManager.Lyrics?>(null) }
    LaunchedEffect(track.id) {
        lyricsData = LyricsManager.loadLyrics(context, track)
    }

    val backProgress = remember { Animatable(0f) }
    PredictiveBackHandler(enabled = isExpandedInteractive) { progressFlow: Flow<BackEventCompat> ->
        try {
            progressFlow.collect { event ->
                if (!reduceMotion) backProgress.snapTo(event.progress)
            }
            if (expandProgress.value > 0.05f) {
                coroutineScope.launch {
                    expandProgress.animateTo(0f, AuroMotion.spatialDefault())
                }
            } else {
                onCollapse()
            }
        } catch (_: CancellationException) {
            if (!reduceMotion) backProgress.animateTo(0f, AuroMotion.spatialDefault())
        } finally {
            if (!reduceMotion) backProgress.snapTo(0f)
        }
    }

    val backdropLayer = rememberGraphicsLayer()
    val isBackdropReadyFlag = remember { booleanArrayOf(false) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }

    val horizontalPadding = 14.dp
    val screenCornerRadius = rememberDeviceCornerRadius()
    val deckOuterRadius = (screenCornerRadius - horizontalPadding).coerceAtLeast(8.dp)
    val miniCornerRadius = (screenCornerRadius - MINI_PLAYER_HORIZONTAL_MARGIN).coerceAtLeast(16.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOrigin = it.positionInRoot() }
    ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        val isCompactHeight = screenHeight < 780.dp
        val deckGap = 10.dp
        val tileSize = ((screenWidth - horizontalPadding * 2 - deckGap * 2) / 3f)
            .coerceIn(84.dp, if (isCompactHeight) 96.dp else 128.dp)
        // Altura >= innerRadius * 2 (ex: 54dp–64dp) para o arco concêntrico externo não achatar
        val bottomButtonHeight = maxOf(54.dp, deckOuterRadius * 2).coerceAtMost(64.dp)
        // Alinha margem inferior à margem lateral em relação à borda física da tela,
        // descontando apenas o mínimo necessário para a gesture bar sem deslocar o centro da curva
        val bottomSafePadding = when {
            navBarBottom <= 0.dp -> horizontalPadding
            navBarBottom <= 28.dp -> maxOf(horizontalPadding, navBarBottom - 6.dp)
            else -> navBarBottom + 8.dp
        }
        val gapSeekToDeck = if (isCompactHeight) 18.dp else 30.dp
        val gapTitleToSeek = if (isCompactHeight) 22.dp else 44.dp
        val bottomSectionHeight = bottomSafePadding +
            bottomButtonHeight + deckGap + tileSize +
            gapSeekToDeck + 42.dp +
            gapTitleToSeek + 48.dp
        val desiredCoverTop = statusBarInset + 50.dp
        val maxCoverTopForSpace = (screenHeight - bottomSectionHeight - screenWidth + 32.dp)
            .coerceAtLeast(statusBarInset)
        val coverTopOffset = desiredCoverTop.coerceAtMost(maxCoverTopForSpace)

        // Geometria exata do Mini Player flutuante acima da Bottom Bar
        val miniBottomSpacing = NAV_BAR_HEIGHT + navBarBottom + MINI_PLAYER_BOTTOM_GAP
        val screenWidthPx = with(density) { screenWidth.toPx() }
        val screenHeightPx = with(density) { screenHeight.toPx() }
        val miniLeftPx = with(density) { MINI_PLAYER_HORIZONTAL_MARGIN.toPx() }
        val miniHeightPx = with(density) { MINI_PLAYER_HEIGHT.toPx() }
        val miniWidthPx = (screenWidthPx - miniLeftPx * 2f).coerceAtLeast(1f)
        val miniBottomSpacingPx = with(density) { miniBottomSpacing.toPx() }
        val miniTopPx = (screenHeightPx - miniBottomSpacingPx - miniHeightPx).coerceAtLeast(0f)
        val miniRadiusPx = with(density) { miniCornerRadius.toPx() }
        val screenRadiusPx = with(density) { screenCornerRadius.toPx() }
        val coverTopPx = with(density) { coverTopOffset.toPx() }
        val coverSizePx = screenWidthPx.coerceAtLeast(1f)
        val dragDistancePx = (miniTopPx - coverTopPx).coerceAtLeast(with(density) { 260.dp.toPx() })
        val controlSlidePx = with(density) { 24.dp.toPx() }

        val progress = expandProgress.value.coerceIn(0f, 1f)
        val playerAlpha = (1f - progress * 2.2f).coerceIn(0f, 1f)
        val compactAlpha = ((progress - 0.25f) * 1.35f).coerceIn(0f, 1f)

        // Container raiz do Player: interpola recorte contínuo de (screenCornerRadius - margin) até screenCornerRadius;
        // em repouso expandido (p >= 0.999f) desativa clip para o vidro físico arredondado recortar sem vazamento.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = transitionProgressProvider().coerceIn(0f, 1f)
                    val bp = backProgress.value
                    scaleX = 1f - 0.08f * bp
                    scaleY = 1f - 0.08f * bp
                    alpha = 1f - 0.3f * bp

                    if (p < 0.999f) {
                        val containerExpandT = 1f - (1f - p) * (1f - p) * 0.72f - (1f - p) * 0.28f
                        val left = lerpFloat(miniLeftPx, 0f, containerExpandT)
                        val top = lerpFloat(miniTopPx, 0f, containerExpandT)
                        val right = lerpFloat(miniLeftPx + miniWidthPx, size.width, containerExpandT)
                        val bottom = lerpFloat(miniTopPx + miniHeightPx, size.height, containerExpandT)
                        val r = lerpFloat(miniRadiusPx, screenRadiusPx, p)
                        shape = MorphingRectShape(
                            left = left,
                            top = top,
                            right = right,
                            bottom = bottom,
                            radius = r,
                            cornerSmoothing = 0.6f
                        )
                        clip = true
                    } else if (bp > 0.001f) {
                        shape = ContinuousRoundedCornerShape(
                            size = maxOf(screenCornerRadius, (28f * bp).dp),
                            cornerSmoothing = 0.6f
                        )
                        clip = true
                    } else {
                        clip = false
                    }
                }
        ) {
            // Bloqueio de cliques no fundo APENAS quando expandido (minimizado deixa Home e BottomBar livres)
            if (isExpandedInteractive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent()
                                }
                            }
                        }
                )
            }

            // Base escura neutra para evitar flash branco durante a expansão 0f -> 1f (invisível em p == 0f)
            if (isPlayerShaderActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = transitionProgressProvider().coerceIn(0f, 1f)
                            alpha = intervalProgress(p, 0.00f, 0.28f)
                        }
                        .background(Color(0xFF06090F))
                )
            }

            // Superfície de vidro neutro fosco do Mini Player (apenas backdrop blur + vibrancy 1.20x + #000 @ 0.32)
            if (isMiniLayerVisible) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = MINI_PLAYER_HORIZONTAL_MARGIN,
                            end = MINI_PLAYER_HORIZONTAL_MARGIN,
                            bottom = miniBottomSpacing
                        )
                        .fillMaxWidth()
                        .height(MINI_PLAYER_HEIGHT)
                        .graphicsLayer {
                            val p = transitionProgressProvider().coerceIn(0f, 1f)
                            alpha = 1f - intervalProgress(p, 0.00f, 0.55f)
                        }
                ) {
                    NeutralFrostedGlassSurface(
                        backdropLayer = appBackdropLayer,
                        backdropOrigin = appBackdropOrigin,
                        isBackdropReady = isAppBackdropReady,
                        cornerRadiusDp = miniCornerRadius,
                        modifier = Modifier.matchParentSize()
                    )
                }
            }

            // ─────────── FUNDO ANIMADO DERIVADO DA CAPA (Pausado/desmontado quando progress == 0f!) ───────────
            if (isPlayerShaderActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = transitionProgressProvider().coerceIn(0f, 1f)
                            alpha = intervalProgress(p, 0.00f, 0.85f)
                        }
                        .drawWithContent {
                            if (!backdropLayer.isReleased && size.width > 0f && size.height > 0f) {
                                val recorded = try {
                                    backdropLayer.record {
                                        this@drawWithContent.drawContent()
                                    }
                                    isBackdropReadyFlag[0] = true
                                    drawLayer(backdropLayer)
                                    true
                                } catch (_: Throwable) {
                                    false
                                }
                                if (!recorded) drawContent()
                            } else {
                                drawContent()
                            }
                        }
                ) {
                    NowPlayingAnimatedBackdrop(
                        trackId = track.id,
                        coverBitmap = coverBitmap,
                        color1 = color1,
                        color2 = color2,
                        isPlaying = isPlaying,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            val isBackdropReady: () -> Boolean = {
                isPlayerShaderActive &&
                    isBackdropReadyFlag[0] &&
                    !backdropLayer.isReleased &&
                    backdropLayer.size.width > 0 &&
                    backdropLayer.size.height > 0
            }

            // ─────────── CONTEÚDO DO MINI PLAYER (Fade-out rápido 0.00 -> 0.25) ───────────
            if (isMiniLayerVisible) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = MINI_PLAYER_HORIZONTAL_MARGIN,
                            end = MINI_PLAYER_HORIZONTAL_MARGIN,
                            bottom = miniBottomSpacing
                        )
                        .fillMaxWidth()
                        .height(MINI_PLAYER_HEIGHT)
                        .graphicsLayer {
                            val p = transitionProgressProvider().coerceIn(0f, 1f)
                            alpha = 1f - intervalProgress(p, 0.00f, 0.25f)
                        }
                        .then(
                            if (!isExpandedInteractive) {
                                Modifier
                                    .pointerInput(track.id, dragDistancePx) {
                                        val velocityTracker = VelocityTracker()
                                        var dx = 0f
                                        var dy = 0f
                                        var dragAxis = 0 // 0=undecided, 1=vertical, 2=horizontal
                                        detectDragGestures(
                                            onDragStart = {
                                                dx = 0f
                                                dy = 0f
                                                dragAxis = 0
                                                velocityTracker.resetTracking()
                                            },
                                            onDragEnd = {
                                                if (dragAxis == 1) {
                                                    val vy = velocityTracker.calculateVelocity().y
                                                    if (onInteractiveDragEnd != null) {
                                                        onInteractiveDragEnd(-vy / dragDistancePx)
                                                    } else if (dy < -24f) {
                                                        AuroHaptics.click(view)
                                                        onExpandFromMini()
                                                    }
                                                } else if (dragAxis == 2 && abs(dx) > 45f) {
                                                    AuroHaptics.click(view)
                                                    if (dx < 0) onNext() else onPrevious()
                                                }
                                            },
                                            onDragCancel = {
                                                if (dragAxis == 1) {
                                                    onInteractiveDragEnd?.invoke(0f)
                                                }
                                            }
                                        ) { change, drag ->
                                            dx += drag.x
                                            dy += drag.y
                                            velocityTracker.addPointerInputChange(change)
                                            if (dragAxis == 0 && (abs(dx) > 8f || abs(dy) > 8f)) {
                                                dragAxis = if (abs(dy) >= abs(dx)) 1 else 2
                                            }
                                            if (dragAxis == 1) {
                                                change.consume()
                                                onInteractiveDragDelta?.invoke(-drag.y / dragDistancePx)
                                            } else if (dragAxis == 2) {
                                                change.consume()
                                            }
                                        }
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        AuroHaptics.click(view)
                                        onExpandFromMini()
                                    }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    MiniPlayerContentRow(
                        track = track,
                        isPlaying = isPlaying,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        leadingArtworkSlotWidth = MINI_PLAYER_HEIGHT
                    )
                }
            }

            // ─────────── CAMADA 1: PLAYER PRINCIPAL (CAPA COMPARTILHADA + CONTROLES STAGGERED) ───────────
            if (playerAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = playerAlpha
                            scaleX = 1f - 0.04f * progress
                            scaleY = 1f - 0.04f * progress
                        }
                ) {
                    // 1. Capa compartilhada única: sai do quadrado flush do Mini Player (64dp) -> 1:1 full-bleed no Player
                    NowPlayingArtworkHero(
                        track = track,
                        coverBitmap = coverBitmap,
                        customAlbumMediaPath = customAlbumMediaPath,
                        isAlbumGif = isAlbumGif,
                        albumMediaVersion = albumMediaVersion,
                        customAlbumMedia = customAlbumMedia,
                        topBleed = coverTopOffset,
                        bottomBleed = 136.dp,
                        blurMaskAlphaProvider = {
                            val p = transitionProgressProvider().coerceIn(0f, 1f)
                            if (isClosingTransition) {
                                intervalProgress(p, 0.65f, 1.00f)
                            } else {
                                intervalProgress(p, 0.50f, 1.00f)
                            }
                        },
                        gesturesEnabled = isExpandedInteractive,
                        dragDistancePx = dragDistancePx,
                        onInteractiveDragDelta = onInteractiveDragDelta,
                        onInteractiveDragEnd = onInteractiveDragEnd,
                        onSwipeNext = onNext,
                        onSwipePrevious = onPrevious,
                        onSwipeCollapse = onCollapse,
                        onSwipeExpandSheet = {
                            coroutineScope.launch {
                                expandProgress.animateTo(1f, AuroMotion.spatialDefault())
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .graphicsLayer {
                                val p = transitionProgressProvider().coerceIn(0f, 1f)
                                val posT = 1f - (1f - p) * (1f - p) * 0.72f - (1f - p) * 0.28f
                                transformOrigin = TransformOrigin(0f, 0f)
                                val curSize = lerpFloat(miniHeightPx, coverSizePx, p)
                                val s = (curSize / coverSizePx).coerceAtLeast(0.01f)
                                val baseLeft = lerpFloat(miniLeftPx, 0f, p)
                                val centeredLeft = (screenWidthPx - curSize) * 0.5f
                                val centerArc = sin(p * PI.toFloat())
                                translationX = lerpFloat(baseLeft, centeredLeft, centerArc)
                                translationY = lerpFloat(miniTopPx, coverTopPx, posT)
                                scaleX = s
                                scaleY = s
                            }
                    )

                    if (isPlayerShaderActive) {
                        // Grupo 1: Topo limpo (apenas chevron discreto à esquerda)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(start = 12.dp, top = 12.dp)
                                .size(44.dp)
                                .graphicsLayer {
                                    val p = transitionProgressProvider().coerceIn(0f, 1f)
                                    val t = if (isClosingTransition) {
                                        intervalProgress(p, 0.65f, 0.90f)
                                    } else {
                                        intervalProgress(p, 0.40f, 0.85f)
                                    }
                                    alpha = t
                                    translationY = controlSlidePx * (1f - t)
                                }
                                .then(
                                    if (isExpandedInteractive) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            AuroHaptics.click(view)
                                            onCollapse()
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.cd_collapse),
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Metade inferior: Título/Ações (Grupo 2) + Seekbar (Grupo 3) + Deck de Vidro 3+2 (Grupo 4)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(bottom = bottomSafePadding),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Grupo 2: Linha de Título e Ações em 3 colunas (⋮ | Título & Artista | ♡)
                            val isFavorite = track.rating > 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        val p = transitionProgressProvider().coerceIn(0f, 1f)
                                        val t = if (isClosingTransition) {
                                            intervalProgress(p, 0.67f, 0.94f)
                                        } else {
                                            intervalProgress(p, 0.44f, 0.90f)
                                        }
                                        alpha = t
                                        translationY = controlSlidePx * (1f - t)
                                    }
                                    .drawBehind {
                                        // Almofada difusa suave para contraste do texto branco sobre capas claras
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                0.00f to Color.Transparent,
                                                0.50f to Color.Black.copy(alpha = 0.18f),
                                                1.00f to Color.Transparent
                                            )
                                        )
                                    }
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable(
                                            enabled = isExpandedInteractive,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            AuroHaptics.click(view)
                                            showOptionsMenu = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.cd_more_options),
                                        tint = Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = track.title,
                                        style = AuroType.NowPlayingTitle.copy(
                                            fontSize = 17.sp,
                                            lineHeight = 22.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = (-0.15).sp
                                        ),
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable(
                                            enabled = isExpandedInteractive,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            AuroHaptics.click(view)
                                            onGoToAlbum()
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = formatArtistsDisplay(track.artist, stringResource(R.string.unknown_artist)),
                                        style = AuroType.Subtitle.copy(
                                            fontSize = 13.5.sp,
                                            lineHeight = 18.sp
                                        ),
                                        color = Color.White.copy(alpha = 0.68f),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable(
                                            enabled = isExpandedInteractive,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            AuroHaptics.click(view)
                                            onGoToArtist()
                                        }
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable(
                                            enabled = isExpandedInteractive,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            AuroHaptics.click(view)
                                            onRatingChanged(if (isFavorite) 0 else 5)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = stringResource(if (isFavorite) R.string.cd_unfavorite else R.string.cd_favorite),
                                        tint = if (isFavorite) Color.White else Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(gapTitleToSeek))

                            // Grupo 3: Barra de progresso minimalista + tempos tabulares (tnum)
                            NowPlayingSeekBar(
                                progressMs = progressMs,
                                durationMs = durationMs,
                                onSeek = onSeek,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 30.dp)
                                    .graphicsLayer {
                                        val p = transitionProgressProvider().coerceIn(0f, 1f)
                                        val t = if (isClosingTransition) {
                                            intervalProgress(p, 0.69f, 0.97f)
                                        } else {
                                            intervalProgress(p, 0.49f, 0.95f)
                                        }
                                        alpha = t
                                        translationY = controlSlidePx * (1f - t)
                                    }
                            )

                            Spacer(modifier = Modifier.height(gapSeekToDeck))

                            // Grupo 4: Deck Inferior de Vidro Orgânico (Grade 3 + 2, zero borda desenhada)
                            val innerCornerRadius = 14.dp
                            val topTileShape = remember {
                                ContinuousRoundedCornerShape(size = innerCornerRadius, cornerSmoothing = 0.6f)
                            }
                            val lyricsTileShape = remember(deckOuterRadius) {
                                ContinuousRoundedCornerShape(
                                    topStart = innerCornerRadius,
                                    topEnd = innerCornerRadius,
                                    bottomEnd = innerCornerRadius,
                                    bottomStart = deckOuterRadius,
                                    cornerSmoothing = 0.6f
                                )
                            }
                            val queueTileShape = remember(deckOuterRadius) {
                                ContinuousRoundedCornerShape(
                                    topStart = innerCornerRadius,
                                    topEnd = innerCornerRadius,
                                    bottomEnd = deckOuterRadius,
                                    bottomStart = innerCornerRadius,
                                    cornerSmoothing = 0.6f
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = horizontalPadding)
                                    .graphicsLayer {
                                        val p = transitionProgressProvider().coerceIn(0f, 1f)
                                        val t = if (isClosingTransition) {
                                            intervalProgress(p, 0.72f, 1.00f)
                                        } else {
                                            intervalProgress(p, 0.54f, 1.00f)
                                        }
                                        alpha = t
                                        translationY = controlSlidePx * (1f - t)
                                    },
                                verticalArrangement = Arrangement.spacedBy(deckGap)
                            ) {
                                // Linha superior: 3 blocos quadrados 1:1 iguais (Anterior, Play/Pause, Próxima)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(deckGap)
                                ) {
                                    NowPlayingGlassBlock(
                                        shape = topTileShape,
                                        topStartRadius = innerCornerRadius,
                                        topEndRadius = innerCornerRadius,
                                        bottomEndRadius = innerCornerRadius,
                                        bottomStartRadius = innerCornerRadius,
                                        backdropLayer = backdropLayer,
                                        backdropOrigin = rootOrigin,
                                        isBackdropReady = isBackdropReady,
                                        onTap = onPrevious,
                                        onHoldStart = onBeginRewind,
                                        onHoldEnd = onEndRewind,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(tileSize)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FastRewind,
                                            contentDescription = stringResource(R.string.cd_previous),
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    NowPlayingGlassBlock(
                                        shape = topTileShape,
                                        topStartRadius = innerCornerRadius,
                                        topEndRadius = innerCornerRadius,
                                        bottomEndRadius = innerCornerRadius,
                                        bottomStartRadius = innerCornerRadius,
                                        backdropLayer = backdropLayer,
                                        backdropOrigin = rootOrigin,
                                        isBackdropReady = isBackdropReady,
                                        onTap = onPlayPause,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(tileSize)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }

                                    NowPlayingGlassBlock(
                                        shape = topTileShape,
                                        topStartRadius = innerCornerRadius,
                                        topEndRadius = innerCornerRadius,
                                        bottomEndRadius = innerCornerRadius,
                                        bottomStartRadius = innerCornerRadius,
                                        backdropLayer = backdropLayer,
                                        backdropOrigin = rootOrigin,
                                        isBackdropReady = isBackdropReady,
                                        onTap = onNext,
                                        onHoldStart = onBeginFastForward,
                                        onHoldEnd = onEndFastForward,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(tileSize)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FastForward,
                                            contentDescription = stringResource(R.string.cd_next),
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                // Linha inferior: 2 botões squircle concêntricos (Letras | Fila), nunca pílula
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(deckGap)
                                ) {
                                    NowPlayingGlassBlock(
                                        shape = lyricsTileShape,
                                        topStartRadius = innerCornerRadius,
                                        topEndRadius = innerCornerRadius,
                                        bottomEndRadius = innerCornerRadius,
                                        bottomStartRadius = deckOuterRadius,
                                        backdropLayer = backdropLayer,
                                        backdropOrigin = rootOrigin,
                                        isBackdropReady = isBackdropReady,
                                        onTap = {
                                            activeSheetTab = PlayerSheetTab.LYRICS
                                            coroutineScope.launch {
                                                expandProgress.animateTo(1f, AuroMotion.spatialDefault())
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(bottomButtonHeight)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lyrics,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.90f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(7.dp))
                                            Text(
                                                text = stringResource(R.string.lyrics_tab_label),
                                                style = TextStyle(
                                                    fontFamily = AuroFontFamily,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = Color.White.copy(alpha = 0.94f)
                                            )
                                        }
                                    }

                                    NowPlayingGlassBlock(
                                        shape = queueTileShape,
                                        topStartRadius = innerCornerRadius,
                                        topEndRadius = innerCornerRadius,
                                        bottomEndRadius = deckOuterRadius,
                                        bottomStartRadius = innerCornerRadius,
                                        backdropLayer = backdropLayer,
                                        backdropOrigin = rootOrigin,
                                        isBackdropReady = isBackdropReady,
                                        onTap = {
                                            activeSheetTab = PlayerSheetTab.QUEUE
                                            coroutineScope.launch {
                                                expandProgress.animateTo(1f, AuroMotion.spatialDefault())
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(bottomButtonHeight)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.90f),
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(7.dp))
                                            Text(
                                                text = stringResource(R.string.queue_tab_label),
                                                style = TextStyle(
                                                    fontFamily = AuroFontFamily,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = Color.White.copy(alpha = 0.94f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ─────────── CAMADA 2: TOPO COMPACTO + SHEET EXPANSÍVEL DE LETRAS E FILA ───────────
            val expandedTop = statusBarInset + 114.dp
            if (isExpandedInteractive && compactAlpha > 0f) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = AuroSpace.ScreenMargin, vertical = 10.dp)
                        .graphicsLayer {
                            alpha = compactAlpha
                            translationY = (-12.dp * (1f - progress)).toPx()
                        }
                        .pointerInput(screenHeight) {
                            val totalDist = (screenHeight - expandedTop).toPx().coerceAtLeast(1f)
                            detectDragGestures(
                                onDragEnd = {
                                    val target = if (expandProgress.value < 0.78f) 0f else 1f
                                    coroutineScope.launch {
                                        expandProgress.animateTo(target, AuroMotion.spatialDefault())
                                    }
                                }
                            ) { change, drag ->
                                change.consume()
                                val delta = -drag.y / totalDist
                                coroutineScope.launch {
                                    expandProgress.snapTo((expandProgress.value + delta).coerceIn(0f, 1f))
                                }
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = AuroType.NowPlayingTitle.copy(fontSize = 18.sp),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatArtistsDisplay(track.artist, stringResource(R.string.unknown_artist)),
                                style = AuroType.Subtitle.copy(fontSize = 13.sp),
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        val playCornerRadiusSmall by animateDpAsState(
                            targetValue = if (isPlaying) 12.dp else 19.dp,
                            animationSpec = AuroMotion.spec(reduceMotion, AuroMotion.spatialFast()),
                            label = "playMorphRadiusSmall"
                        )
                        TranslucentPlayButton(
                            isPlaying = isPlaying,
                            size = 38.dp,
                            cornerRadius = playCornerRadiusSmall,
                            onClick = onPlayPause
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    NowPlayingSeekBar(
                        progressMs = progressMs,
                        durationMs = durationMs,
                        onSeek = onSeek,
                        showTimestamps = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (progress > 0.01f) {
                val sheetTop = lerp(screenHeight, expandedTop, progress)
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = sheetTop)
                        .height((screenHeight - sheetTop).coerceAtLeast(0.dp))
                        .clip(sheetShape)
                        .background(Color(0xFF0E0E10).copy(alpha = 0.78f))
                        .background(color1.copy(alpha = 0.22f))
                        .border(
                            width = 0.75.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.20f),
                                    Color.White.copy(alpha = 0.04f)
                                )
                            ),
                            shape = sheetShape
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                            .size(width = 36.dp, height = 3.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.28f))
                    )
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .pointerInput(screenHeight) {
                                    val totalDist = (screenHeight - expandedTop).toPx().coerceAtLeast(1f)
                                    detectDragGestures(
                                        onDragEnd = {
                                            val target = if (expandProgress.value > 0.75f) 1f else 0f
                                            coroutineScope.launch {
                                                expandProgress.animateTo(target, AuroMotion.spatialDefault())
                                            }
                                        }
                                    ) { change, drag ->
                                        change.consume()
                                        val delta = -drag.y / totalDist
                                        coroutineScope.launch {
                                            expandProgress.snapTo((expandProgress.value + delta).coerceIn(0f, 1f))
                                        }
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isLyricsActive = activeSheetTab == PlayerSheetTab.LYRICS
                            val lyricsColor = if (isLyricsActive) Color.White else Color.White.copy(alpha = 0.45f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        AuroHaptics.click(view)
                                        if (isLyricsActive) {
                                            coroutineScope.launch { expandProgress.animateTo(0f, AuroMotion.spatialDefault()) }
                                        } else {
                                            activeSheetTab = PlayerSheetTab.LYRICS
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lyrics,
                                        contentDescription = null,
                                        tint = lyricsColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.lyrics_tab_label),
                                        style = TextStyle(
                                            fontFamily = AuroFontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = lyricsColor
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .width(0.5.dp)
                                    .height(24.dp)
                                    .background(Color.White.copy(alpha = 0.14f))
                            )

                            val isQueueActive = activeSheetTab == PlayerSheetTab.QUEUE
                            val queueColor = if (isQueueActive) Color.White else Color.White.copy(alpha = 0.45f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        AuroHaptics.click(view)
                                        if (isQueueActive) {
                                            coroutineScope.launch { expandProgress.animateTo(0f, AuroMotion.spatialDefault()) }
                                        } else {
                                            activeSheetTab = PlayerSheetTab.QUEUE
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = queueColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.queue_tab_label),
                                        style = TextStyle(
                                            fontFamily = AuroFontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = queueColor
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .navigationBarsPadding()
                                .graphicsLayer { alpha = ((progress - 0.12f) * 1.25f).coerceIn(0f, 1f) }
                        ) {
                            if (activeSheetTab == PlayerSheetTab.LYRICS) {
                                LyricsContentView(
                                    lyrics = lyricsData,
                                    progressMs = progressMs,
                                    durationMs = durationMs,
                                    onSeek = onSeek,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 24.dp)
                                )
                            } else {
                                ExpandedQueueSheetView(
                                    currentTrack = track,
                                    isPlaying = isPlaying,
                                    shouldScrollToAnchor = progress > 0.25f,
                                    priorityTracks = priorityTracks,
                                    regularTracks = regularTracks,
                                    historyList = playbackHistory,
                                    currentTrackId = currentTrackId,
                                    shuffleMode = shuffleMode,
                                    repeatMode = repeatMode,
                                    onToggleShuffle = onToggleShuffle,
                                    onToggleRepeat = onToggleRepeat,
                                    onClearManualQueue = onClearManualQueue,
                                    onClearHistory = onClearHistory,
                                    onMoveUpcomingItem = onMoveUpcomingItem,
                                    onRemoveUpcomingItem = onRemoveUpcomingItem,
                                    onInsertUpcomingItem = onInsertUpcomingItem,
                                    onTrackClick = onQueueTrackClick,
                                    onPlayTrack = onPlayTrack,
                                    onEnqueueNext = onEnqueueNext,
                                    showSnackbar = { msg, act, onAct ->
                                        snackbarState.show(msg, act, onAct)
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Snackbar do Player (apenas quando expandido)
            if (isExpandedInteractive) {
                AuroSnackbarHost(
                    state = snackbarState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 72.dp, start = 16.dp, end = 16.dp)
                )
            }
        }
    }

    // ─────────── Bottom Sheet: Menu ⋮ ───────────
    if (showOptionsMenu) {
        ModalBottomSheet(
            onDismissRequest = { showOptionsMenu = false },
            containerColor = AuroColor.SurfaceGrouped,
            scrimColor = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QuickMenuItem(Icons.Rounded.Info, stringResource(R.string.context_track_info)) {
                    showOptionsMenu = false
                    onOpenTrackInfo()
                }
                QuickMenuItem(Icons.Rounded.GraphicEq, stringResource(R.string.player_menu_audio_file_info)) {
                    showOptionsMenu = false
                    onOpenAudioInfo()
                }
                QuickMenuItem(Icons.AutoMirrored.Outlined.PlaylistAdd, stringResource(R.string.selection_add_playlist)) {
                    showOptionsMenu = false
                    onAddToPlaylist()
                }
                QuickMenuItem(Icons.AutoMirrored.Outlined.QueueMusic, stringResource(R.string.selection_add_queue)) {
                    showOptionsMenu = false
                    onAddToQueue()
                }
                if (track.album.isNotBlank()) {
                    QuickMenuItem(Icons.Rounded.Album, stringResource(R.string.player_menu_go_to_album)) {
                        showOptionsMenu = false
                        onGoToAlbum()
                    }
                }
                if (track.artist.isNotBlank()) {
                    QuickMenuItem(Icons.Rounded.Person, stringResource(R.string.player_menu_go_to_artist)) {
                        showOptionsMenu = false
                        onGoToArtist()
                    }
                }
            }
        }
    }
}

// ─────────────────────── Fundo Animado Derivado da Capa ───────────────────────

@Composable
private fun NowPlayingAnimatedBackdrop(
    trackId: Long,
    coverBitmap: Bitmap?,
    color1: Color,
    color2: Color,
    isPlaying: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val shouldAnimate = isPlaying && !reduceMotion
    val infiniteTransition = rememberInfiniteTransition(label = "npBackdropMotion")
    val slowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36_000, easing = LinearEasing),
            repeatMode = ComposeRepeatMode.Restart
        ),
        label = "npSlowPhase"
    )
    val counterPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 52_000, easing = LinearEasing),
            repeatMode = ComposeRepeatMode.Restart
        ),
        label = "npCounterPhase"
    )

    val t1 = if (shouldAnimate) slowPhase else 0f
    val t2 = if (shouldAnimate) counterPhase else 0f
    val saturationFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.48f) })
    }

    Box(
        modifier = modifier.background(Color(0xFF06090F))
    ) {
        Crossfade(
            targetState = BackdropArtKey(trackId, coverBitmap),
            animationSpec = tween(durationMillis = if (reduceMotion) 0 else 700),
            label = "npBackdropCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { key ->
            val bmp = key.bitmap
            Box(modifier = Modifier.fillMaxSize()) {
                // Base atmosférica com as cores extraídas da capa
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val w = size.width
                            val h = size.height
                            val rad = (t1 * 2f * PI).toFloat()
                            drawRect(
                                Brush.verticalGradient(
                                    0.0f to color1.copy(alpha = 0.85f),
                                    0.55f to color2.copy(alpha = 0.92f),
                                    1.0f to Color(0xFF05080E)
                                )
                            )
                            drawRect(
                                Brush.radialGradient(
                                    colors = listOf(color1.copy(alpha = 0.65f), Color.Transparent),
                                    center = Offset(w * (0.3f + 0.25f * cos(rad)), h * (0.28f + 0.14f * sin(rad))),
                                    radius = maxOf(w, h) * 0.9f
                                )
                            )
                        }
                )

                // Camadas da capa em escalas diferentes rotacionando/orbitando com blur intenso e boost de saturação
                if (bmp != null) {
                    val imageBitmap = remember(bmp) {
                        val prepared = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                            Bitmap.createScaledBitmap(bmp, 48, 48, true)
                        } else {
                            bmp
                        }
                        prepared.asImageBitmap()
                    }
                    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(56.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    } else {
                        Modifier
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(blurModifier)
                    ) {
                        // Camada 1: escala 1.85x, rotação horária lenta
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = saturationFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val rad = (t1 * 2f * PI).toFloat()
                                    scaleX = 1.85f + 0.08f * sin(rad)
                                    scaleY = 1.85f + 0.08f * cos(rad)
                                    rotationZ = t1 * 360f
                                    translationX = size.width * 0.08f * cos(rad)
                                    translationY = size.height * 0.06f * sin(rad)
                                    alpha = 0.86f
                                }
                        )

                        // Camada 2: escala 2.25x, contra-rotação e órbita deslocada
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = saturationFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val rad = (t2 * 2f * PI).toFloat()
                                    scaleX = 2.25f + 0.10f * cos(rad)
                                    scaleY = 2.25f + 0.10f * sin(rad)
                                    rotationZ = -t2 * 360f + 42f
                                    translationX = -size.width * 0.12f * sin(rad)
                                    translationY = size.height * 0.10f * cos(rad)
                                    alpha = 0.62f
                                }
                        )

                        // Camada 3: escala 2.65x, distorção suave de profundidade na base
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = saturationFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val rad = ((t1 + t2) * PI).toFloat()
                                    scaleX = 2.65f
                                    scaleY = 2.45f + 0.12f * sin(rad)
                                    rotationZ = (t1 * 180f) + 125f
                                    translationX = size.width * 0.10f * sin(rad * 0.7f)
                                    translationY = size.height * 0.16f
                                    alpha = 0.46f
                                }
                        )
                    }
                }

                // Distorção orgânica suave via AGSL em API 33+
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val shader = remember { RuntimeShader(NOW_PLAYING_AMBIENT_VEIL_AGSL) }
                    val brush = remember(shader) { ShaderBrush(shader) }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                shader.setFloatUniform("uSize", size.width, size.height)
                                shader.setFloatUniform("uTime", (t1 * 2f * PI).toFloat())
                                shader.setFloatUniform("uColor1", color1.red, color1.green, color1.blue)
                                shader.setFloatUniform("uColor2", color2.red, color2.green, color2.blue)
                                drawRect(brush)
                            }
                    )
                }

                // Scrim escuro graduado orgânico preservando cor viva no vidro e contraste no texto branco
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.00f to Color.Black.copy(alpha = 0.10f),
                                0.48f to Color.Black.copy(alpha = 0.18f),
                                0.72f to Color.Black.copy(alpha = 0.34f),
                                1.00f to Color.Black.copy(alpha = 0.46f)
                            )
                        )
                )
            }
        }
    }
}

private const val NOW_PLAYING_AMBIENT_VEIL_AGSL = """
uniform float2 uSize;
uniform float  uTime;
uniform float3 uColor1;
uniform float3 uColor2;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uSize, float2(1.0));
    float wave1 = sin(uv.x * 3.2 + uTime) * cos(uv.y * 2.6 - uTime * 0.7);
    float wave2 = cos(uv.x * 2.1 - uTime * 0.8 + uv.y * 3.4);
    float blend = clamp(0.5 + 0.5 * (wave1 * 0.6 + wave2 * 0.4), 0.0, 1.0);
    float3 tint = mix(uColor1, uColor2, blend);
    float alpha = 0.16 * (0.45 + 0.55 * uv.y);
    return half4(half3(tint), half(alpha));
}
"""

// ─────────────────────── Capa 1:1 com Progressive Blur + Degradê Não Linear ───────────────────────

@Composable
private fun NowPlayingArtworkHero(
    track: Track,
    coverBitmap: Bitmap?,
    customAlbumMediaPath: String?,
    isAlbumGif: Boolean,
    albumMediaVersion: Int,
    customAlbumMedia: com.lucas.player.data.MusicDatabase.CustomMedia?,
    topBleed: Dp,
    bottomBleed: Dp = 136.dp,
    blurMaskAlphaProvider: () -> Float,
    gesturesEnabled: Boolean,
    dragDistancePx: Float,
    onInteractiveDragDelta: ((Float) -> Unit)?,
    onInteractiveDragEnd: ((Float) -> Unit)?,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit,
    onSwipeCollapse: () -> Unit,
    onSwipeExpandSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val coverLayer = rememberGraphicsLayer()
    val extendedCoverLayer = rememberGraphicsLayer()
    val isCoverRecorded = remember { booleanArrayOf(false) }
    val isExtendedRecorded = remember { booleanArrayOf(false) }
    val topBleedPx = with(density) { topBleed.toPx().coerceAtLeast(0f) }
    val topOverlapPx = with(density) { 28.dp.toPx() }
    val bottomBleedPx = with(density) { bottomBleed.toPx().coerceAtLeast(0f) }

    val gestureMod = if (gesturesEnabled) {
        Modifier.pointerInput(track.id, dragDistancePx) {
            val velocityTracker = VelocityTracker()
            var dx = 0f
            var dy = 0f
            var dragMode = 0 // 0=undecided, 1=down-collapse, 2=up-sheet, 3=horizontal
            detectDragGestures(
                onDragStart = {
                    dx = 0f
                    dy = 0f
                    dragMode = 0
                    velocityTracker.resetTracking()
                },
                onDragEnd = {
                    when (dragMode) {
                        1 -> {
                            val vy = velocityTracker.calculateVelocity().y
                            if (onInteractiveDragEnd != null) {
                                onInteractiveDragEnd(-vy / dragDistancePx)
                            } else if (dy > 55f) {
                                AuroHaptics.click(view)
                                onSwipeCollapse()
                            }
                        }
                        2 -> {
                            if (dy < -45f) {
                                AuroHaptics.click(view)
                                onSwipeExpandSheet()
                            }
                        }
                        3 -> {
                            if (abs(dx) > 45f) {
                                AuroHaptics.click(view)
                                if (dx < 0) onSwipeNext() else onSwipePrevious()
                            }
                        }
                    }
                },
                onDragCancel = {
                    if (dragMode == 1) {
                        onInteractiveDragEnd?.invoke(0f)
                    }
                }
            ) { change, drag ->
                dx += drag.x
                dy += drag.y
                velocityTracker.addPointerInputChange(change)
                if (dragMode == 0 && (abs(dx) > 10f || abs(dy) > 10f)) {
                    dragMode = when {
                        abs(dy) >= abs(dx) && dy > 0f -> 1
                        abs(dy) >= abs(dx) && dy < 0f -> 2
                        else -> 3
                    }
                }
                when (dragMode) {
                    1 -> {
                        change.consume()
                        onInteractiveDragDelta?.invoke(-drag.y / dragDistancePx)
                    }
                    2, 3 -> {
                        change.consume()
                    }
                }
            }
        }
    } else {
        Modifier
    }

    // Capa quadrada 1:1 compartilhada (100% opaca e sem bleed no Mini Player; melt orgânico topo/base quando expandida)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .then(gestureMod)
    ) {
        // A. Extensão atmosférica superior (espelhada C0 com blur 32dp, sem linha de corte sob a status bar)
        if (topBleedPx > 0.5f && coverBitmap != null) {
            val topBlurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(32.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
            } else {
                Modifier
            }
            val topImageBitmap = remember(coverBitmap) {
                val prepared = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    Bitmap.createScaledBitmap(coverBitmap, 48, 48, true)
                } else {
                    coverBitmap
                }
                prepared.asImageBitmap()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val w = constraints.maxWidth.coerceAtLeast(1)
                        val bleedH = topBleedPx.roundToInt()
                        val totalH = (topBleedPx + topOverlapPx).roundToInt().coerceAtLeast(1)
                        val placeable = measurable.measure(Constraints.fixed(w, totalH))
                        layout(w, 0) {
                            placeable.place(0, -bleedH)
                        }
                    }
                    .graphicsLayer {
                        alpha = blurMaskAlphaProvider().coerceIn(0f, 1f)
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        if (blurMaskAlphaProvider() <= 0.001f) return@drawWithContent
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.00f to Color.Black.copy(alpha = 0.55f),
                                0.55f to Color.Black.copy(alpha = 0.92f),
                                0.85f to Color.Black.copy(alpha = 0.96f),
                                1.00f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                Image(
                    bitmap = topImageBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleY = -1f
                        }
                        .then(topBlurMod)
                )
            }
        }

        // B. Camada base da capa 1:1 gravada em coverLayer e mascarada com pluma estreita no topo e curva S na base
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    val maskAlpha = blurMaskAlphaProvider().coerceIn(0f, 1f)
                    if (maskAlpha > 0.001f && !coverLayer.isReleased && size.width > 0f && size.height > 0f) {
                        val recorded = try {
                            coverLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            isCoverRecorded[0] = true
                            drawLayer(coverLayer)
                            true
                        } catch (_: Throwable) {
                            false
                        }
                        if (!recorded) drawContent()
                    } else {
                        drawContent()
                    }
                    // Máscara alfa não linear: topo mantém arte/título 100% nítidos; base faz curva S suave
                    if (maskAlpha > 0.001f) {
                        fun m(targetAlpha: Float): Color =
                            Color.Black.copy(alpha = lerpFloat(1f, targetAlpha, maskAlpha))

                        drawRect(
                            brush = Brush.verticalGradient(
                                0.00f to m(0.00f),
                                0.02f to m(0.55f),
                                0.055f to Color.Black,
                                0.66f to Color.Black,
                                0.73f to m(0.86f),
                                0.80f to m(0.48f),
                                0.86f to m(0.14f),
                                0.91f to m(0.00f),
                                1.00f to m(0.00f)
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                }
        ) {
            AlbumArtworkImage(
                albumName = track.album,
                customMediaPath = customAlbumMediaPath,
                isGif = isAlbumGif,
                fallbackTrack = track,
                shape = RectangleShape,
                mediaStamp = albumMediaVersion.toLong(),
                targetSizeDp = 600,
                preloadedFallbackBitmap = coverBitmap,
                customMedia = customAlbumMedia,
                modifier = Modifier.fillMaxSize()
            )
        }

        // C. Melt progressivo inferior estendido (+136dp abaixo da capa 1:1, zero degrau horizontal acima do título)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val w = constraints.maxWidth.coerceAtLeast(1)
                    val totalH = (w + bottomBleedPx).roundToInt().coerceAtLeast(w)
                    val placeable = measurable.measure(Constraints.fixed(w, totalH))
                    layout(w, 0) {
                        placeable.place(0, 0)
                    }
                }
                .graphicsLayer {
                    alpha = blurMaskAlphaProvider().coerceIn(0f, 1f)
                }
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val isExtendedReady: () -> Boolean = {
                    blurMaskAlphaProvider() > 0.001f &&
                        isExtendedRecorded[0] &&
                        !extendedCoverLayer.isReleased &&
                        extendedCoverLayer.size.width > 0 &&
                        extendedCoverLayer.size.height > 0
                }

                // Grava capa estendida [0..S] + faixa inferior espelhada [S..S+bottomBleed] para blurs sem halo escuro
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithContent {
                            val maskAlpha = blurMaskAlphaProvider().coerceIn(0f, 1f)
                            if (
                                maskAlpha > 0.001f &&
                                isCoverRecorded[0] &&
                                !coverLayer.isReleased &&
                                coverLayer.size.width > 0 &&
                                coverLayer.size.height > 0 &&
                                !extendedCoverLayer.isReleased &&
                                size.width > 0f &&
                                size.height > 0f
                            ) {
                                val coverH = size.width.coerceAtMost(size.height)
                                try {
                                    extendedCoverLayer.record {
                                        drawLayer(coverLayer)
                                        if (size.height > coverH) {
                                            clipRect(0f, coverH, size.width, size.height) {
                                                scale(
                                                    scaleX = 1f,
                                                    scaleY = -1f,
                                                    pivot = Offset(size.width * 0.5f, coverH)
                                                ) {
                                                    drawLayer(coverLayer)
                                                }
                                            }
                                        }
                                    }
                                    isExtendedRecorded[0] = true
                                } catch (_: Throwable) {}
                            }
                        }
                )

                // Tier 1 (6.dp): início orgânico acompanhando a curva S da capa nítida
                CoverProgressiveBlurTier(
                    coverLayer = extendedCoverLayer,
                    isReady = isExtendedReady,
                    alphaProvider = blurMaskAlphaProvider,
                    blurRadiusPx = with(density) { 6.dp.toPx() },
                    maskBrush = Brush.verticalGradient(
                        0.48f to Color.Transparent,
                        0.56f to Color.Black.copy(alpha = 0.55f),
                        0.65f to Color.Black.copy(alpha = 0.45f),
                        0.73f to Color.Transparent
                    )
                )
                // Tier 2 (14.dp): transição intermediária
                CoverProgressiveBlurTier(
                    coverLayer = extendedCoverLayer,
                    isReady = isExtendedReady,
                    alphaProvider = blurMaskAlphaProvider,
                    blurRadiusPx = with(density) { 14.dp.toPx() },
                    maskBrush = Brush.verticalGradient(
                        0.53f to Color.Transparent,
                        0.62f to Color.Black.copy(alpha = 0.68f),
                        0.71f to Color.Black.copy(alpha = 0.48f),
                        0.80f to Color.Transparent
                    )
                )
                // Tier 3 (26.dp): blur suave atravessando a antiga linha inferior da capa
                CoverProgressiveBlurTier(
                    coverLayer = extendedCoverLayer,
                    isReady = isExtendedReady,
                    alphaProvider = blurMaskAlphaProvider,
                    blurRadiusPx = with(density) { 26.dp.toPx() },
                    maskBrush = Brush.verticalGradient(
                        0.58f to Color.Transparent,
                        0.68f to Color.Black.copy(alpha = 0.72f),
                        0.78f to Color.Black.copy(alpha = 0.44f),
                        0.88f to Color.Transparent
                    )
                )
                // Tier 4 (42.dp): névoa densa sobre a região do título
                CoverProgressiveBlurTier(
                    coverLayer = extendedCoverLayer,
                    isReady = isExtendedReady,
                    alphaProvider = blurMaskAlphaProvider,
                    blurRadiusPx = with(density) { 42.dp.toPx() },
                    maskBrush = Brush.verticalGradient(
                        0.63f to Color.Transparent,
                        0.74f to Color.Black.copy(alpha = 0.65f),
                        0.85f to Color.Black.copy(alpha = 0.32f),
                        0.95f to Color.Transparent
                    )
                )
                // Tier 5 (60.dp): dissolução atmosférica completa atrás de título e artista
                CoverProgressiveBlurTier(
                    coverLayer = extendedCoverLayer,
                    isReady = isExtendedReady,
                    alphaProvider = blurMaskAlphaProvider,
                    blurRadiusPx = with(density) { 60.dp.toPx() },
                    maskBrush = Brush.verticalGradient(
                        0.68f to Color.Transparent,
                        0.80f to Color.Black.copy(alpha = 0.48f),
                        0.91f to Color.Black.copy(alpha = 0.16f),
                        1.00f to Color.Transparent
                    )
                )
            } else if (coverBitmap != null) {
                // Fallback suave API < 31 usando bitmap em baixa resolução
                val softBitmap = remember(coverBitmap) {
                    Bitmap.createScaledBitmap(coverBitmap, 32, 32, true).asImageBitmap()
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            if (blurMaskAlphaProvider() <= 0.001f) return@drawWithContent
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.48f to Color.Transparent,
                                    0.68f to Color.Black.copy(alpha = 0.65f),
                                    0.84f to Color.Black.copy(alpha = 0.30f),
                                    1.00f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                ) {
                    Image(
                        bitmap = softBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.CoverProgressiveBlurTier(
    coverLayer: GraphicsLayer,
    isReady: () -> Boolean,
    alphaProvider: () -> Float,
    blurRadiusPx: Float,
    maskBrush: Brush
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    Box(
        modifier = Modifier
            .matchParentSize()
            .clipToBounds()
            .graphicsLayer {
                alpha = alphaProvider().coerceIn(0f, 1f)
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                if (alphaProvider() <= 0.001f) return@drawWithContent
                drawContent()
                drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
            }
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    renderEffect = BlurEffect(
                        radiusX = blurRadiusPx,
                        radiusY = blurRadiusPx,
                        edgeTreatment = TileMode.Clamp
                    )
                }
                .drawBehind {
                    if (!isReady()) return@drawBehind
                    try {
                        drawLayer(coverLayer)
                    } catch (_: Throwable) {}
                }
        )
    }
}

// ─────────────────────── Barra de Progresso Minimalista + Tempos tnum ───────────────────────

@Composable
private fun NowPlayingSeekBar(
    progressMs: Long,
    durationMs: Long,
    onSeek: (Float) -> Unit,
    showTimestamps: Boolean = true,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val reduceMotion = rememberReduceMotion()
    var isDragging by remember { mutableStateOf(false) }
    var draggingFraction by remember { mutableFloatStateOf(-1f) }

    val safeDuration = durationMs.coerceAtLeast(0L)
    val currentFraction = if (safeDuration > 0L) {
        (progressMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val displayFraction = (if (draggingFraction >= 0f) draggingFraction else currentFraction).coerceIn(0f, 1f)
    val displayMs = if (draggingFraction >= 0f && safeDuration > 0L) {
        (draggingFraction * safeDuration).toLong()
    } else {
        progressMs.coerceIn(0L, safeDuration.coerceAtLeast(progressMs))
    }

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.32f else 1f,
        animationSpec = AuroMotion.spec(reduceMotion, AuroMotion.spatialFast()),
        label = "npSeekThumbScale"
    )

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .pointerInput(safeDuration) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            draggingFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            AuroHaptics.sliderTick(view)
                        },
                        onDragEnd = {
                            if (draggingFraction >= 0f) onSeek(draggingFraction)
                            draggingFraction = -1f
                            isDragging = false
                            AuroHaptics.click(view)
                        },
                        onDragCancel = {
                            draggingFraction = -1f
                            isDragging = false
                        }
                    ) { change, _ ->
                        change.consume()
                        draggingFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    }
                }
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeek(frac)
                        AuroHaptics.sliderTick(view)
                    }
                }
        ) {
            val baseThumbR = 4.6.dp.toPx()
            val padX = baseThumbR * 1.1f
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val activeX = padX + usableW * displayFraction
            val cy = size.height / 2f
            val strokeW = 2.2.dp.toPx()

            // Trilho inativo
            drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = Offset(padX, cy),
                end = Offset(size.width - padX, cy),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            // Trilho ativo branco
            if (activeX > padX) {
                drawLine(
                    color = Color.White,
                    start = Offset(padX, cy),
                    end = Offset(activeX, cy),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
            // Indicador circular discreto
            drawCircle(
                color = Color.White,
                radius = baseThumbR * thumbScale,
                center = Offset(activeX, cy)
            )
        }

        if (showTimestamps) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val timeStyle = AuroType.MicroLabel.copy(
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.62f),
                    fontFeatureSettings = "tnum"
                )
                Text(text = formatTimeMs(displayMs), style = timeStyle)
                Text(text = formatTimeMs(safeDuration), style = timeStyle)
            }
        }
    }
}

// ─────────────────────── Bloco de Vidro Translúcido (Deck 3 + 2) ───────────────────────

@Composable
private fun NowPlayingGlassBlock(
    shape: Shape,
    topStartRadius: Dp,
    topEndRadius: Dp,
    bottomEndRadius: Dp,
    bottomStartRadius: Dp,
    backdropLayer: GraphicsLayer,
    backdropOrigin: Offset,
    isBackdropReady: () -> Boolean,
    onTap: () -> Unit,
    onHoldStart: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()
    var isHoldingOrPressed by remember { mutableStateOf(false) }

    val interactionSource = remember { MutableInteractionSource() }
    val pressedByClick by interactionSource.collectIsPressedAsState()
    val isPressed = isHoldingOrPressed || pressedByClick
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = AuroMotion.spec(reduceMotion, AuroMotion.spatialFast()),
        label = "glassBlockScale"
    )
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = AuroMotion.spec(reduceMotion, AuroMotion.spatialFast()),
        label = "glassBlockPress"
    )

    val gestureModifier = if (onHoldStart != null && onHoldEnd != null) {
        Modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    isHoldingOrPressed = true
                    var isHold = false
                    val job = coroutineScope.launch {
                        delay(350L)
                        isHold = true
                        AuroHaptics.sliderTick(view)
                        onHoldStart()
                    }
                    try {
                        val released = tryAwaitRelease()
                        job.cancel()
                        if (!isHold && released) {
                            AuroHaptics.click(view)
                            onTap()
                        }
                    } finally {
                        job.cancel()
                        isHoldingOrPressed = false
                        if (isHold) onHoldEnd()
                    }
                }
            )
        }
    } else {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null
        ) {
            AuroHaptics.click(view)
            onTap()
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        // Textura óptica orgânica fiel à referência (blur 32dp + refração/dispersão AGSL + grão fosco, SEM borda)
        AuroOrganicGlassSurface(
            backdropLayer = backdropLayer,
            backdropOrigin = backdropOrigin,
            isBackdropReady = isBackdropReady,
            topStartRadius = topStartRadius,
            topEndRadius = topEndRadius,
            bottomEndRadius = bottomEndRadius,
            bottomStartRadius = bottomStartRadius,
            isDarkCanvas = false,
            pressAmount = pressProgress,
            modifier = Modifier.matchParentSize()
        )

        content()
    }
}

@Composable
private fun QuickMenuItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                AuroHaptics.click(view)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = AuroType.Body.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
        )
    }
}

// ─────────────────────── Componente de Letras Centralizadas (LyricsContentView) ───────────────────────

@Composable
private fun LyricsContentView(
    lyrics: LyricsManager.Lyrics?,
    progressMs: Long,
    durationMs: Long,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    if (lyrics == null || lyrics.lines.isEmpty()) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.lyrics_none_found),
                    style = AuroType.SectionTitle.copy(color = AuroColor.TextSecondary),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.lyrics_lrc_hint),
                    style = AuroType.Caption.copy(color = AuroColor.TextTertiary),
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        val activeLineIndex = remember(progressMs, lyrics) {
            val idx = lyrics.lines.indexOfLast { it.timeMs <= progressMs }
            if (idx >= 0) idx else 0
        }

        LaunchedEffect(activeLineIndex) {
            if (lyrics.isSynced && activeLineIndex >= 0) {
                listState.animateScrollToItem(activeLineIndex.coerceAtLeast(0))
            }
        }

        LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = PaddingValues(vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            itemsIndexed(lyrics.lines) { index, line ->
                val isLineActive = index == activeLineIndex && lyrics.isSynced

                Text(
                    text = line.text,
                    style = if (isLineActive) {
                        AuroType.LyricsActive.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        AuroType.LyricsInactive.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.28f),
                            textAlign = TextAlign.Center
                        )
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (durationMs > 0) {
                                val targetFrac = (line.timeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                onSeek(targetFrac)
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// ─────────────────────── Componente de Fila Expandida (ExpandedQueueSheetView) ───────────────────────

@Composable
private fun ExpandedQueueSheetView(
    currentTrack: Track,
    isPlaying: Boolean,
    shouldScrollToAnchor: Boolean,
    priorityTracks: List<Track>,
    regularTracks: List<Track>,
    historyList: List<Pair<Long, Track>>,
    currentTrackId: Long,
    shuffleMode: ShuffleMode,
    repeatMode: RepeatMode,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onClearManualQueue: () -> Unit,
    onClearHistory: () -> Unit,
    onMoveUpcomingItem: (section: QueueSection, from: Int, to: Int) -> Unit,
    onRemoveUpcomingItem: (section: QueueSection, index: Int) -> Track?,
    onInsertUpcomingItem: (section: QueueSection, index: Int, track: Track) -> Unit,
    onTrackClick: (Track, Int, Boolean) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onEnqueueNext: (Track) -> Unit,
    showSnackbar: (message: String, actionLabel: String?, onAction: (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current

    var localPriorityTracks by remember(priorityTracks) { mutableStateOf(priorityTracks) }
    var localRegularTracks by remember(regularTracks) { mutableStateOf(regularTracks) }

    var draggingSection by remember { mutableStateOf<QueueSection?>(null) }
    var draggingInitialIndex by remember { mutableStateOf<Int?>(null) }
    var draggingCurrentIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dragPointerY by remember { mutableFloatStateOf(0f) }
    val queueListState = rememberLazyListState()

    val chronologicalHistory = remember(historyList) { historyList.reversed() }
    val anchorIndex = if (chronologicalHistory.isNotEmpty()) 1 + chronologicalHistory.size else 0

    LaunchedEffect(shouldScrollToAnchor) {
        if (shouldScrollToAnchor) {
            queueListState.scrollToItem(anchorIndex)
        }
    }

    // Rolagem automática suave de 60fps perto das bordas superior e inferior
    LaunchedEffect(draggingSection) {
        if (draggingSection == null) return@LaunchedEffect
        while (isActive && draggingSection != null) {
            val viewportH = queueListState.layoutInfo.viewportSize.height
            if (viewportH > 0) {
                val edgeThreshold = with(density) { 70.dp.toPx() }
                if (dragPointerY > 0 && dragPointerY < edgeThreshold) {
                    val factor = ((edgeThreshold - dragPointerY) / edgeThreshold).coerceIn(0.2f, 1f)
                    queueListState.scrollBy(-18f * factor)
                } else if (dragPointerY > viewportH - edgeThreshold) {
                    val factor = ((dragPointerY - (viewportH - edgeThreshold)) / edgeThreshold).coerceIn(0.2f, 1f)
                    queueListState.scrollBy(18f * factor)
                }
            }
            delay(16)
        }
    }

    val priorityKeys = remember(localPriorityTracks) {
        val counts = mutableMapOf<Long, Int>()
        localPriorityTracks.map { track ->
            val occ = counts.getOrDefault(track.id, 0)
            counts[track.id] = occ + 1
            "p_${track.id}_$occ"
        }
    }

    val regularKeys = remember(localRegularTracks) {
        val counts = mutableMapOf<Long, Int>()
        localRegularTracks.map { track ->
            val occ = counts.getOrDefault(track.id, 0)
            counts[track.id] = occ + 1
            "r_${track.id}_$occ"
        }
    }

    val itemHeightPx = with(density) { 62.dp.toPx() }

    Column(modifier = modifier) {
        // 1. Linha Superior: 3 Pílulas Rápidas (Aleatório, Repetir, Limpar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Aleatório
            val isShuffleActive = shuffleMode != ShuffleMode.OFF
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(if (isShuffleActive) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f))
                    .border(
                        1.dp,
                        if (isShuffleActive) Color.White.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.12f),
                        CircleShape
                    )
                    .clickable {
                        AuroHaptics.click(view)
                        onToggleShuffle()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = if (isShuffleActive) Color.White else AuroColor.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.cd_shuffle),
                    style = AuroType.Caption.copy(
                        color = if (isShuffleActive) Color.White else AuroColor.TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            // Repetir
            val isRepeatActive = repeatMode != RepeatMode.OFF
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(if (isRepeatActive) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f))
                    .border(
                        1.dp,
                        if (isRepeatActive) Color.White.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.12f),
                        CircleShape
                    )
                    .clickable {
                        AuroHaptics.click(view)
                        onToggleRepeat()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = null,
                    tint = if (isRepeatActive) Color.White else AuroColor.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.cd_repeat),
                    style = AuroType.Caption.copy(
                        color = if (isRepeatActive) Color.White else AuroColor.TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            // Limpar Fila Prioritária/Manual
            val isClearEnabled = localPriorityTracks.isNotEmpty()
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (isClearEnabled) 0.08f else 0.04f))
                    .border(1.dp, Color.White.copy(alpha = if (isClearEnabled) 0.12f else 0.06f), CircleShape)
                    .clickable(enabled = isClearEnabled) {
                        AuroHaptics.click(view)
                        onClearManualQueue()
                        showSnackbar(context.getString(R.string.queue_manual_cleared), null, null)
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = AuroColor.TextSecondary.copy(alpha = if (isClearEnabled) 1f else 0.40f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.search_recent_clear),
                    style = AuroType.Caption.copy(
                        color = AuroColor.TextSecondary.copy(alpha = if (isClearEnabled) 1f else 0.40f),
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. Lista Contínua Unificada: Histórico (acima) -> Faixa Atual (âncora) -> A Seguir -> Continuando
        LazyColumn(
            state = queueListState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Histórico (acima da âncora em ordem cronológica)
            if (chronologicalHistory.isNotEmpty()) {
                item(key = "header_history") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.queue_mode_history),
                            style = AuroType.Caption.copy(
                                color = AuroColor.TextTertiary,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                        Text(
                            text = stringResource(R.string.history_clear),
                            style = AuroType.Caption.copy(
                                color = AuroColor.TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    AuroHaptics.click(view)
                                    onClearHistory()
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                itemsIndexed(chronologicalHistory, key = { idx, pair -> "h_${pair.first}_$idx" }) { _, (_, hTrack) ->
                    HistoryTrackRow(
                        track = hTrack,
                        isPlaying = hTrack.id == currentTrackId,
                        onClick = {
                            AuroHaptics.click(view)
                            onPlayTrack(hTrack)
                        },
                        onAddToNext = {
                            AuroHaptics.click(view)
                            onEnqueueNext(hTrack)
                            showSnackbar(
                                context.getString(R.string.history_added_next),
                                null,
                                null
                            )
                        }
                    )
                }
            }

            // Âncora da Faixa Atual (meio)
            item(key = "current_track_anchor") {
                val anchorCover = rememberTrackCover(currentTrack, 120)
                val anchorShape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(anchorShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.18f), anchorShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RectangleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (anchorCover != null) {
                            Image(
                                bitmap = anchorCover.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AuroCoverPlaceholder(
                                modifier = Modifier.fillMaxSize(),
                                glass = false,
                                shape = RectangleShape
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentTrack.title,
                            style = AuroType.Body.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatArtistsDisplay(currentTrack.artist, stringResource(R.string.unknown_artist)),
                            style = AuroType.Subtitle.copy(
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.72f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    AuroEqualizerBars(
                        isPlaying = isPlaying,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = formatTimeMs(currentTrack.durationMs),
                        style = AuroType.Caption.copy(
                            color = Color.White.copy(alpha = 0.75f),
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            // Seção A Seguir (Fila Prioritária)
            if (localPriorityTracks.isNotEmpty()) {
                item(key = "header_priority") {
                    Text(
                        text = stringResource(R.string.queue_mode_up_next),
                        style = AuroType.Caption.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }

                itemsIndexed(localPriorityTracks, key = { index, _ -> priorityKeys.getOrElse(index) { "p_fallback_$index" } }) { index, track ->
                    val itemKey = priorityKeys.getOrElse(index) { "p_fallback_$index" }
                    val isThisDragging = draggingSection == QueueSection.PRIORITY && draggingCurrentIndex == index
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .zIndex(if (isThisDragging) 2f else 0f)
                            .graphicsLayer {
                                if (isThisDragging) {
                                    translationY = dragOffsetY
                                    scaleX = 1.03f
                                    scaleY = 1.03f
                                }
                            }
                    ) {
                        UpcomingTrackRow(
                            track = track,
                            index = index,
                            section = QueueSection.PRIORITY,
                            isPlaying = track.id == currentTrackId,
                            isDragging = isThisDragging,
                            onClick = { onTrackClick(track, index, true) },
                            onSwipeDelete = {
                                val removed = onRemoveUpcomingItem(QueueSection.PRIORITY, index)
                                if (removed != null) {
                                    showSnackbar(
                                        context.getString(R.string.queue_item_removed),
                                        context.getString(R.string.undo)
                                    ) {
                                        onInsertUpcomingItem(QueueSection.PRIORITY, index, removed)
                                    }
                                }
                            },
                            dragHandleModifier = Modifier.pointerInput(localPriorityTracks.size) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        AuroHaptics.sliderTick(view)
                                        draggingSection = QueueSection.PRIORITY
                                        draggingInitialIndex = index
                                        draggingCurrentIndex = index
                                        dragOffsetY = 0f
                                        dragPointerY = queueListState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.key == itemKey }
                                            ?.offset?.toFloat() ?: 0f
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount
                                        dragPointerY += dragAmount

                                        val slotsShifted = (dragOffsetY / itemHeightPx).roundToInt()
                                        val currentIdx = draggingCurrentIndex ?: index
                                        val targetIdx = (currentIdx + slotsShifted).coerceIn(0, localPriorityTracks.size - 1)

                                        if (targetIdx != currentIdx) {
                                            AuroHaptics.sliderTick(view)
                                            val list = localPriorityTracks.toMutableList()
                                            val item = list.removeAt(currentIdx)
                                            list.add(targetIdx, item)
                                            localPriorityTracks = list
                                            dragOffsetY -= (targetIdx - currentIdx) * itemHeightPx
                                            draggingCurrentIndex = targetIdx
                                        }
                                    },
                                    onDragEnd = {
                                        val initial = draggingInitialIndex
                                        val target = draggingCurrentIndex
                                        if (initial != null && target != null && initial != target) {
                                            onMoveUpcomingItem(QueueSection.PRIORITY, initial, target)
                                        }
                                        draggingSection = null
                                        draggingInitialIndex = null
                                        draggingCurrentIndex = null
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingSection = null
                                        draggingInitialIndex = null
                                        draggingCurrentIndex = null
                                        dragOffsetY = 0f
                                        localPriorityTracks = priorityTracks
                                    }
                                )
                            }
                        )
                    }
                }
            }

            // Seção Continuando (Fila Regular)
            if (localRegularTracks.isNotEmpty()) {
                item(key = "header_regular") {
                    Text(
                        text = stringResource(R.string.queue_section_continuing),
                        style = AuroType.Caption.copy(
                            color = AuroColor.TextTertiary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }

                itemsIndexed(localRegularTracks, key = { index, _ -> regularKeys.getOrElse(index) { "r_fallback_$index" } }) { index, track ->
                    val itemKey = regularKeys.getOrElse(index) { "r_fallback_$index" }
                    val isThisDragging = draggingSection == QueueSection.QUEUE && draggingCurrentIndex == index
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .zIndex(if (isThisDragging) 2f else 0f)
                            .graphicsLayer {
                                if (isThisDragging) {
                                    translationY = dragOffsetY
                                    scaleX = 1.03f
                                    scaleY = 1.03f
                                }
                            }
                    ) {
                        UpcomingTrackRow(
                            track = track,
                            index = index,
                            section = QueueSection.QUEUE,
                            isPlaying = track.id == currentTrackId,
                            isDragging = isThisDragging,
                            onClick = { onTrackClick(track, index, false) },
                            onSwipeDelete = {
                                val removed = onRemoveUpcomingItem(QueueSection.QUEUE, index)
                                if (removed != null) {
                                    showSnackbar(
                                        context.getString(R.string.queue_item_removed),
                                        context.getString(R.string.undo)
                                    ) {
                                        onInsertUpcomingItem(QueueSection.QUEUE, index, removed)
                                    }
                                }
                            },
                            dragHandleModifier = Modifier.pointerInput(localRegularTracks.size) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        AuroHaptics.sliderTick(view)
                                        draggingSection = QueueSection.QUEUE
                                        draggingInitialIndex = index
                                        draggingCurrentIndex = index
                                        dragOffsetY = 0f
                                        dragPointerY = queueListState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.key == itemKey }
                                            ?.offset?.toFloat() ?: 0f
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount
                                        dragPointerY += dragAmount

                                        val slotsShifted = (dragOffsetY / itemHeightPx).roundToInt()
                                        val currentIdx = draggingCurrentIndex ?: index
                                        val targetIdx = (currentIdx + slotsShifted).coerceIn(0, localRegularTracks.size - 1)

                                        if (targetIdx != currentIdx) {
                                            AuroHaptics.sliderTick(view)
                                            val list = localRegularTracks.toMutableList()
                                            val item = list.removeAt(currentIdx)
                                            list.add(targetIdx, item)
                                            localRegularTracks = list
                                            dragOffsetY -= (targetIdx - currentIdx) * itemHeightPx
                                            draggingCurrentIndex = targetIdx
                                        }
                                    },
                                    onDragEnd = {
                                        val initial = draggingInitialIndex
                                        val target = draggingCurrentIndex
                                        if (initial != null && target != null && initial != target) {
                                            onMoveUpcomingItem(QueueSection.QUEUE, initial, target)
                                        }
                                        draggingSection = null
                                        draggingInitialIndex = null
                                        draggingCurrentIndex = null
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingSection = null
                                        draggingInitialIndex = null
                                        draggingCurrentIndex = null
                                        dragOffsetY = 0f
                                        localRegularTracks = regularTracks
                                    }
                                )
                            }
                        )
                    }
                }
            }

            if (localPriorityTracks.isEmpty() && localRegularTracks.isEmpty()) {
                item(key = "empty_upcoming") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.end_of_queue),
                            style = AuroType.Subtitle.copy(color = AuroColor.TextSecondary),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────── Componente de Linha de Faixa Futura com Swipe e Drag ───────────────────────

@Composable
private fun UpcomingTrackRow(
    track: Track,
    index: Int,
    section: QueueSection,
    isPlaying: Boolean,
    isDragging: Boolean,
    onClick: () -> Unit,
    onSwipeDelete: () -> Unit,
    dragHandleModifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val coverBitmap = rememberTrackCover(track, 100)

    val swipeOffsetX = remember(track.id, index) { Animatable(0f) }
    val swipeThreshold = with(density) { 90.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AuroRadius.card))
    ) {
        // Fundo vermelho revelado no swipe para esquerda
        if (swipeOffsetX.value < -2f) {
            val progress = ((-swipeOffsetX.value) / swipeThreshold).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFFE53935).copy(alpha = progress * 0.9f))
                    .padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_remove_item),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Conteúdo da Linha com Deslocamento Horizontal
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(swipeOffsetX.value.roundToInt(), 0) }
                .clip(RoundedCornerShape(AuroRadius.card))
                .background(if (isDragging) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                .clickable { onClick() }
                .pointerInput(track.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            coroutineScope.launch {
                                if (swipeOffsetX.value < -swipeThreshold) {
                                    AuroHaptics.confirm(view)
                                    swipeOffsetX.animateTo(-with(density) { 400.dp.toPx() }, AuroMotion.spatialDefault())
                                    onSwipeDelete()
                                    swipeOffsetX.snapTo(0f)
                                } else {
                                    swipeOffsetX.animateTo(0f, AuroMotion.spatialDefault())
                                }
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch { swipeOffsetX.animateTo(0f, AuroMotion.spatialDefault()) }
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        coroutineScope.launch {
                            val newOffset = (swipeOffsetX.value + dragAmount).coerceAtMost(0f)
                            swipeOffsetX.snapTo(newOffset)
                        }
                    }
                }
                .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RectangleShape),
                contentAlignment = Alignment.Center
            ) {
                if (coverBitmap != null) {
                    Image(
                        bitmap = coverBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AuroCoverPlaceholder(
                        modifier = Modifier.fillMaxSize(),
                        glass = false,
                        shape = RectangleShape
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = AuroType.Body.copy(
                        fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isPlaying) Color.White else AuroColor.TextPrimary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatArtistsDisplay(track.artist, stringResource(R.string.unknown_artist)),
                    style = AuroType.Subtitle.copy(fontSize = 12.sp, color = AuroColor.TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = formatTimeMs(track.durationMs),
                style = AuroType.Caption.copy(
                    color = AuroColor.TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
            )

            // Alça de 3 Barras para Arrasto Imediato (Touch Target de 44x44dp)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .then(dragHandleModifier),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Reorder,
                    contentDescription = stringResource(R.string.queue_reorder_handle),
                    tint = AuroColor.TextTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ─────────────────────── Componente de Linha de Histórico ───────────────────────

@Composable
private fun HistoryTrackRow(
    track: Track,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onAddToNext: () -> Unit
) {
    val coverBitmap = rememberTrackCover(track, 100)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = 0.55f }
            .clip(RoundedCornerShape(AuroRadius.card))
            .background(Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RectangleShape),
            contentAlignment = Alignment.Center
        ) {
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AuroCoverPlaceholder(
                    modifier = Modifier.fillMaxSize(),
                    glass = false,
                    shape = RectangleShape
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = AuroType.Body.copy(
                    fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isPlaying) Color.White else AuroColor.TextPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatArtistsDisplay(track.artist, stringResource(R.string.unknown_artist)),
                style = AuroType.Subtitle.copy(fontSize = 12.sp, color = AuroColor.TextSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = formatTimeMs(track.durationMs),
            style = AuroType.Caption.copy(
                color = AuroColor.TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum"
            )
        )

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(
            onClick = onAddToNext,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.QueueMusic,
                contentDescription = stringResource(R.string.selection_play_next),
                tint = AuroColor.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
