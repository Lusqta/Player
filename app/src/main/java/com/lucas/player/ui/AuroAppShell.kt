package com.lucas.player.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.lucas.player.R
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AuroEmptyState
import com.lucas.player.ui.components.AuroOverlay
import com.lucas.player.ui.components.AuroOverlayType
import com.lucas.player.ui.components.AuroSnackbarHost
import com.lucas.player.ui.components.AuroSnackbarState
import com.lucas.player.ui.components.EditorialFloatingNavbar
import com.lucas.player.ui.components.EditorialMiniPlayer
import com.lucas.player.ui.components.MINI_PLAYER_BOTTOM_GAP
import com.lucas.player.ui.components.MINI_PLAYER_HEIGHT
import com.lucas.player.ui.components.NAV_BAR_HEIGHT
import com.lucas.player.ui.navigation.NavScreen
import com.lucas.player.ui.screens.AuroDialogContainer
import com.lucas.player.ui.screens.AuroDialogTextButton
import com.lucas.player.ui.theme.AuroAccent
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroTheme
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroBottomInset
import com.lucas.player.ui.theme.LocalAuroIsPlaying
import com.lucas.player.ui.theme.LocalAuroPauseGifs
import com.lucas.player.ui.theme.rememberReduceMotion
import kotlinx.coroutines.launch
import kotlin.math.abs

data class PlayerTransitionState(
    val progressProvider: () -> Float,
    val isClosing: Boolean,
    val appBackdropLayer: GraphicsLayer,
    val appBackdropOrigin: Offset,
    val isAppBackdropReady: () -> Boolean,
    val onRequestExpand: () -> Unit,
    val onRequestCollapse: () -> Unit,
    val onInteractiveDragDelta: (Float) -> Unit,
    val onInteractiveDragEnd: (Float) -> Unit
)

private fun auroScreenDepth(screen: NavScreen): Int = when (screen) {
    is NavScreen.Home -> 0
    is NavScreen.LibraryRoot -> 1
    is NavScreen.CategoryList,
    is NavScreen.MostPlayed,
    is NavScreen.Search,
    is NavScreen.Equalizer,
    is NavScreen.Queue,
    is NavScreen.Settings -> 2
    is NavScreen.Drilldown,
    is NavScreen.AlbumCollectionDetail,
    is NavScreen.ArtistProfile -> 3
    is NavScreen.ArtistTracks,
    is NavScreen.ArtistDiscography -> 4
    is NavScreen.NowPlaying -> 5
}

@Composable
fun AuroCrashRecoveryScreen(
    crashLog: String,
    snackbarState: AuroSnackbarState,
    onCopyLog: () -> Unit,
    onDismiss: () -> Unit
) {
    AuroTheme(
        accent = AuroAccent.Neutral,
        playing = false
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AuroColor.Black)
        ) {
            AuroOverlay(
                visible = true,
                onDismiss = onDismiss,
                type = AuroOverlayType.Dialog
            ) {
                AuroDialogContainer(
                    title = stringResource(R.string.crash_dialog_title),
                    onDismiss = onDismiss,
                    actions = {
                        AuroDialogTextButton(
                            text = stringResource(R.string.crash_dialog_copy),
                            onClick = onCopyLog
                        )
                        AuroDialogTextButton(
                            text = stringResource(R.string.crash_dialog_close),
                            onClick = onDismiss
                        )
                    }
                ) {
                    Text(
                        text = crashLog,
                        style = AuroType.Caption.copy(color = AuroColor.TextSecondary, fontSize = 11.sp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }

            AuroSnackbarHost(
                state = snackbarState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            )
        }
    }
}

@Composable
fun AuroLibraryPermissionScreen(
    accent: AuroAccent,
    snackbarState: AuroSnackbarState,
    onGrantAccess: () -> Unit
) {
    AuroTheme(
        accent = accent,
        playing = false
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AuroColor.Black)
                .statusBarsPadding()
        ) {
            AuroEmptyState(
                icon = Icons.Rounded.FolderOpen,
                title = stringResource(R.string.permission_library_title),
                message = stringResource(R.string.permission_library_message),
                actionLabel = stringResource(R.string.permission_action_grant),
                onAction = onGrantAccess,
                modifier = Modifier.fillMaxSize()
            )

            AuroSnackbarHost(
                state = snackbarState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            )
        }
    }
}

@Composable
fun AuroSelectionTopBar(
    selectedCount: Int,
    accentColor: Color,
    onExitSelection: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onSelectAll: () -> Unit
) {
    Surface(
        color = AuroColor.Black,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .zIndex(15f)
            .border(1.dp, AuroColor.Hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExitSelection) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.selection_exit),
                        tint = AuroColor.TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (selectedCount == 1) {
                        stringResource(R.string.selection_count_single)
                    } else {
                        stringResource(R.string.selection_count, selectedCount)
                    },
                    style = AuroType.Subtitle.copy(fontWeight = FontWeight.Bold)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPlayNext,
                    enabled = selectedCount > 0
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = stringResource(R.string.selection_play_next),
                        tint = if (selectedCount > 0) accentColor else AuroColor.TextTertiary
                    )
                }

                IconButton(
                    onClick = onAddToQueue,
                    enabled = selectedCount > 0
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = stringResource(R.string.selection_add_queue),
                        tint = if (selectedCount > 0) AuroColor.TextPrimary else AuroColor.TextTertiary
                    )
                }

                IconButton(
                    onClick = onAddToPlaylist,
                    enabled = selectedCount > 0
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = stringResource(R.string.selection_add_playlist),
                        tint = if (selectedCount > 0) AuroColor.TextPrimary else AuroColor.TextTertiary
                    )
                }

                IconButton(onClick = onSelectAll) {
                    Icon(
                        imageVector = Icons.Rounded.SelectAll,
                        contentDescription = stringResource(R.string.selection_select_all),
                        tint = AuroColor.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun AuroAppScaffold(
    accent: AuroAccent,
    isPlaying: Boolean,
    pauseGifs: Boolean,
    reduceMotionOverride: Boolean?,
    currentScreen: NavScreen,
    currentTrack: Track?,
    progressMs: Long,
    durationMs: Long,
    miniPlayerCover: Bitmap?,
    isSelectionMode: Boolean,
    selectedCount: Int,
    snackbarState: AuroSnackbarState,
    onExitSelection: () -> Unit,
    onSelectionPlayNext: () -> Unit,
    onSelectionAddToQueue: () -> Unit,
    onSelectionAddToPlaylist: () -> Unit,
    onSelectionSelectAll: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onHomeClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLibraryClick: () -> Unit,
    onTuneClick: () -> Unit = {},
    underlyingScreen: NavScreen = if (currentScreen is NavScreen.NowPlaying) NavScreen.Home else currentScreen,
    isNowPlayingExpanded: Boolean = currentScreen is NavScreen.NowPlaying,
    onCollapseNowPlaying: () -> Unit = {},
    initialPlayerProgress: Float? = null,
    nowPlayingOverlay: (@Composable (PlayerTransitionState) -> Unit)? = null,
    screenContent: @Composable (NavScreen) -> Unit,
    overlays: @Composable BoxScope.() -> Unit
) {
    val backdropLayer = rememberGraphicsLayer()
    val isBackdropRecorded = remember { booleanArrayOf(false) }
    var contentRootOffset by remember { mutableStateOf(Offset.Zero) }
    val coroutineScope = rememberCoroutineScope()

    val playerProgress = remember {
        Animatable(initialPlayerProgress ?: if (isNowPlayingExpanded) 1f else 0f)
    }
    var isClosingTransition by remember { mutableStateOf(false) }
    var isDraggingPlayer by remember { mutableStateOf(false) }
    val transitionSpring = remember {
        spring<Float>(dampingRatio = 0.86f, stiffness = 360f)
    }

    AuroTheme(
        accent = accent,
        playing = isPlaying,
        reduceMotionOverride = reduceMotionOverride
    ) {
        val reduceMotion = rememberReduceMotion()
        val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val miniBarAllowance = if (currentTrack != null) {
            MINI_PLAYER_HEIGHT + MINI_PLAYER_BOTTOM_GAP + 8.dp
        } else {
            0.dp
        }
        val activeBottomInset = NAV_BAR_HEIGHT + miniBarAllowance + navBarBottomInset

        LaunchedEffect(isNowPlayingExpanded, reduceMotion) {
            if (initialPlayerProgress != null) return@LaunchedEffect
            if (isDraggingPlayer) return@LaunchedEffect
            val target = if (isNowPlayingExpanded) 1f else 0f
            if (abs(playerProgress.value - target) > 0.001f) {
                isClosingTransition = target < playerProgress.value
                if (reduceMotion) {
                    playerProgress.snapTo(target)
                } else {
                    playerProgress.animateTo(target, transitionSpring)
                }
            }
        }

        val animateToTarget: (Float, Float) -> Unit = { target, initialVelocity ->
            isDraggingPlayer = false
            isClosingTransition = target < playerProgress.value
            if (target >= 0.5f && !isNowPlayingExpanded) {
                onOpenNowPlaying()
            } else if (target < 0.5f && isNowPlayingExpanded) {
                onCollapseNowPlaying()
            }
            coroutineScope.launch {
                if (reduceMotion) {
                    playerProgress.snapTo(target)
                } else {
                    playerProgress.animateTo(
                        targetValue = target,
                        animationSpec = transitionSpring,
                        initialVelocity = initialVelocity
                    )
                }
            }
        }

        val isBackdropReady: () -> Boolean = {
            isBackdropRecorded[0] &&
                !backdropLayer.isReleased &&
                backdropLayer.size.width > 0 &&
                backdropLayer.size.height > 0
        }

        CompositionLocalProvider(
            LocalAuroBottomInset provides activeBottomInset,
            LocalAuroIsPlaying provides isPlaying,
            LocalAuroPauseGifs provides pauseGifs
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                if (isSelectionMode && !isNowPlayingExpanded) {
                    AuroSelectionTopBar(
                        selectedCount = selectedCount,
                        accentColor = accent.a,
                        onExitSelection = onExitSelection,
                        onPlayNext = onSelectionPlayNext,
                        onAddToQueue = onSelectionAddToQueue,
                        onAddToPlaylist = onSelectionAddToPlaylist,
                        onSelectAll = onSelectionSelectAll
                    )
                }

                // IMPORTANTE: EditorialFloatingNavbar e o overlay do Mini/Expanded Player nunca devem
                // entrar dentro deste Box (que grava backdropLayer) para evitar recursão de RenderNode.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { contentRootOffset = it.positionInRoot() }
                        .drawWithContent {
                            val shouldRecord = playerProgress.value < 0.99f &&
                                !backdropLayer.isReleased &&
                                size.width > 0f &&
                                size.height > 0f
                            if (shouldRecord) {
                                val recorded = try {
                                    backdropLayer.record {
                                        drawRect(Color.Black)
                                        this@drawWithContent.drawContent()
                                    }
                                    isBackdropRecorded[0] = true
                                    drawLayer(backdropLayer)
                                    true
                                } catch (_: Throwable) {
                                    false
                                }
                                if (!recorded) {
                                    drawContent()
                                }
                            } else {
                                drawContent()
                            }
                        }
                ) {
                    AnimatedContent(
                        targetState = underlyingScreen,
                        transitionSpec = {
                            if (reduceMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                val initialDepth = auroScreenDepth(initialState)
                                val targetDepth = auroScreenDepth(targetState)
                                if (targetDepth > initialDepth) {
                                    (slideInHorizontally(spring(dampingRatio = 0.82f, stiffness = 320f)) { (it * 0.28f).toInt() } +
                                        fadeIn(tween(220, easing = FastOutSlowInEasing)))
                                        .togetherWith(
                                            slideOutHorizontally(spring(dampingRatio = 0.82f, stiffness = 320f)) { -(it * 0.12f).toInt() } +
                                                scaleOut(targetScale = 0.96f, animationSpec = spring(0.82f, 320f)) +
                                                fadeOut(tween(180))
                                        )
                                } else if (targetDepth < initialDepth) {
                                    (slideInHorizontally(spring(dampingRatio = 0.82f, stiffness = 320f)) { -(it * 0.12f).toInt() } +
                                        scaleIn(initialScale = 0.96f, animationSpec = spring(0.82f, 320f)) +
                                        fadeIn(tween(220, easing = FastOutSlowInEasing)))
                                        .togetherWith(
                                            slideOutHorizontally(spring(dampingRatio = 0.82f, stiffness = 320f)) { (it * 0.28f).toInt() } +
                                                scaleOut(targetScale = 0.96f, animationSpec = spring(0.82f, 320f)) +
                                                fadeOut(tween(180))
                                        )
                                } else {
                                    fadeIn(tween(220)).togetherWith(fadeOut(tween(140)))
                                }
                            }
                        },
                        label = "ScreenTransition",
                        modifier = Modifier.fillMaxSize()
                    ) { activeScreen ->
                        screenContent(activeScreen)
                    }
                }

                val snackbarBottomPadding = if (isNowPlayingExpanded) {
                    16.dp
                } else {
                    activeBottomInset + 16.dp
                }

                AuroSnackbarHost(
                    state = snackbarState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = snackbarBottomPadding)
                )

                // Barra de navegação inferior (3 destinos: Início, Buscar, Biblioteca) colada na base
                EditorialFloatingNavbar(
                    currentScreen = underlyingScreen,
                    onHomeClick = onHomeClick,
                    onSearchClick = onSearchClick,
                    onLibraryClick = onLibraryClick,
                    onTuneClick = onTuneClick,
                    backdropLayer = backdropLayer,
                    backdropOrigin = contentRootOffset,
                    isBackdropReady = isBackdropReady,
                    transitionProgressProvider = { playerProgress.value },
                    isClosing = isClosingTransition,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // Overlay contínuo Mini Player flutuante <-> Player expandido (irmão do Box de backdropLayer)
                if (nowPlayingOverlay != null && (currentTrack != null || isNowPlayingExpanded)) {
                    val transitionState = PlayerTransitionState(
                        progressProvider = { playerProgress.value },
                        isClosing = isClosingTransition,
                        appBackdropLayer = backdropLayer,
                        appBackdropOrigin = contentRootOffset,
                        isAppBackdropReady = isBackdropReady,
                        onRequestExpand = { animateToTarget(1f, 0f) },
                        onRequestCollapse = { animateToTarget(0f, 0f) },
                        onInteractiveDragDelta = { delta ->
                            isDraggingPlayer = true
                            if (delta != 0f) {
                                isClosingTransition = delta < 0f
                            }
                            coroutineScope.launch {
                                playerProgress.snapTo((playerProgress.value + delta).coerceIn(0f, 1f))
                            }
                        },
                        onInteractiveDragEnd = { velocityProgressPerSec ->
                            val currentP = playerProgress.value
                            val target = when {
                                velocityProgressPerSec > 1.2f -> 1f
                                velocityProgressPerSec < -1.2f -> 0f
                                isClosingTransition -> if (currentP < 0.78f) 0f else 1f
                                else -> if (currentP > 0.28f) 1f else 0f
                            }
                            animateToTarget(target, velocityProgressPerSec)
                        }
                    )
                    nowPlayingOverlay(transitionState)
                } else if (currentTrack != null && !isNowPlayingExpanded) {
                    // Fallback para testes/previews que usam AuroAppScaffold sem nowPlayingOverlay
                    EditorialMiniPlayer(
                        track = currentTrack,
                        isPlaying = isPlaying,
                        progressMs = progressMs,
                        durationMs = durationMs,
                        coverBitmap = miniPlayerCover,
                        onOpenNowPlaying = onOpenNowPlaying,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        backdropLayer = backdropLayer,
                        backdropOrigin = contentRootOffset,
                        isBackdropReady = isBackdropReady,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = NAV_BAR_HEIGHT + navBarBottomInset + MINI_PLAYER_BOTTOM_GAP)
                    )
                }

                overlays()
            }
        }
    }
}
