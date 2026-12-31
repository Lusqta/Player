package com.lucas.player.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroBackdropSource
import com.lucas.auro.designsystem.motion.AuroDsNavTransitions
import com.lucas.auro.designsystem.navigation.AuroDsBottomBar
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarSpec
import com.lucas.auro.designsystem.navigation.AuroDsNavDestination
import com.lucas.auro.designsystem.player.AuroDsPlayerMotionPreset
import com.lucas.auro.designsystem.player.AuroDsPlayerSheetState
import com.lucas.auro.designsystem.player.AuroDsPlayerTransitionHost
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import com.lucas.player.R
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AuroEmptyState
import com.lucas.player.ui.components.AuroOverlay
import com.lucas.player.ui.components.AuroOverlayType
import com.lucas.player.ui.components.AuroSnackbarHost
import com.lucas.player.ui.components.AuroSnackbarState
import com.lucas.player.ui.components.EditorialFloatingNavbar
import com.lucas.player.ui.components.EditorialMiniPlayer
import com.lucas.player.ui.components.MINI_PLAYER_HEIGHT
import com.lucas.player.ui.components.NAV_BAR_HEIGHT
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.components.formatTimeMs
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

@Composable
fun AuroCrashRecoveryScreen(
    crashLog: String,
    snackbarState: AuroSnackbarState,
    onCopyLog: () -> Unit,
    onDismiss: () -> Unit
) {
    AuroTheme(accent = AuroAccent.Neutral, playing = false) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AuroOverlay(visible = true, onDismiss = onDismiss, type = AuroOverlayType.Dialog) {
                AuroDialogContainer(
                    title = stringResource(R.string.crash_dialog_title),
                    onDismiss = onDismiss,
                    actions = {
                        AuroDialogTextButton(text = stringResource(R.string.crash_dialog_copy), onClick = onCopyLog)
                        AuroDialogTextButton(text = stringResource(R.string.crash_dialog_close), onClick = onDismiss)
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
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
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
    AuroTheme(accent = accent, playing = false) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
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
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AuroColor.SurfaceCard)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExitSelection) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White)
                }
                Text(text = "$selectedCount", style = AuroType.SectionTitle)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPlayNext) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = Color.White)
                }
                IconButton(onClick = onAddToQueue) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = Color.White)
                }
                IconButton(onClick = onAddToPlaylist) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = Color.White)
                }
                IconButton(onClick = onSelectAll) {
                    Icon(Icons.Rounded.SelectAll, contentDescription = null, tint = Color.White)
                }
            }
        }
        HorizontalDivider(color = AuroColor.Separator)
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
    val unusedBackdrop = rememberGraphicsLayer()

    AuroTheme(
        accent = accent,
        playing = isPlaying,
        reduceMotionOverride = reduceMotionOverride
    ) {
        val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val miniBarAllowance = if (currentTrack != null) MINI_PLAYER_HEIGHT else 0.dp
        val activeBottomInset = NAV_BAR_HEIGHT + miniBarAllowance + navBarBottomInset

        val transitionState = remember(unusedBackdrop, isNowPlayingExpanded, initialPlayerProgress) {
            val targetProgress = initialPlayerProgress ?: if (isNowPlayingExpanded) 1f else 0f
            PlayerTransitionState(
                progressProvider = { targetProgress },
                isClosing = false,
                appBackdropLayer = unusedBackdrop,
                appBackdropOrigin = Offset.Zero,
                isAppBackdropReady = { false },
                onRequestExpand = onOpenNowPlaying,
                onRequestCollapse = onCollapseNowPlaying,
                onInteractiveDragDelta = {},
                onInteractiveDragEnd = {}
            )
        }

        CompositionLocalProvider(
            LocalAuroBottomInset provides activeBottomInset,
            LocalAuroIsPlaying provides isPlaying,
            LocalAuroPauseGifs provides pauseGifs
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (isSelectionMode) {
                        AuroSelectionTopBar(
                            selectedCount = selectedCount,
                            accentColor = Color.White,
                            onExitSelection = onExitSelection,
                            onPlayNext = onSelectionPlayNext,
                            onAddToQueue = onSelectionAddToQueue,
                            onAddToPlaylist = onSelectionAddToPlaylist,
                            onSelectAll = onSelectionSelectAll
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        screenContent(underlyingScreen)
                    }
                    if (!isNowPlayingExpanded) {
                        if (currentTrack != null) {
                            EditorialMiniPlayer(
                                track = currentTrack,
                                isPlaying = isPlaying,
                                progressMs = progressMs,
                                durationMs = durationMs,
                                coverBitmap = miniPlayerCover,
                                onOpenNowPlaying = onOpenNowPlaying,
                                onPlayPause = onPlayPause,
                                onNext = onNext,
                                onPrevious = onPrevious
                            )
                        }
                        EditorialFloatingNavbar(
                            currentScreen = underlyingScreen,
                            onHomeClick = onHomeClick,
                            onSearchClick = onSearchClick,
                            onLibraryClick = onLibraryClick,
                            onTuneClick = onTuneClick
                        )
                    }
                }

                if (isNowPlayingExpanded && nowPlayingOverlay != null) {
                    nowPlayingOverlay(transitionState)
                }

                overlays()

                AuroSnackbarHost(
                    state = snackbarState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (isNowPlayingExpanded) 16.dp else activeBottomInset + 8.dp)
                )
            }
        }
    }
}

private fun navRouteDepth(screen: NavScreen): Int = when (screen) {
    is NavScreen.Home,
    is NavScreen.Search,
    is NavScreen.LibraryRoot -> 0
    is NavScreen.CategoryList,
    is NavScreen.MostPlayed,
    is NavScreen.Equalizer,
    is NavScreen.Settings,
    is NavScreen.Queue -> 1
    is NavScreen.Drilldown,
    is NavScreen.ArtistProfile,
    is NavScreen.AlbumCollectionDetail -> 2
    is NavScreen.ArtistTracks,
    is NavScreen.ArtistDiscography -> 3
    is NavScreen.NowPlaying -> 4
}

@Composable
fun AuroDsAppScaffold(
    accent: AuroAccent,
    dsAlbumAccent: AuroDsAlbumAccent,
    isPlaying: Boolean,
    pauseGifs: Boolean,
    reduceMotion: Boolean,
    reduceMotionOverride: Boolean?,
    sheetState: AuroDsPlayerSheetState,
    underlyingScreen: NavScreen,
    currentTrack: Track?,
    progressMs: Long,
    durationMs: Long,
    isSelectionMode: Boolean,
    selectedCount: Int,
    hasFrostedSheet: Boolean,
    showLyrics: Boolean,
    lyricsDragFraction: MutableFloatState,
    homeBackdropState: AuroDsBackdropState,
    sheetBackdropState: AuroDsBackdropState,
    snackbarState: AuroSnackbarState,
    onExitSelection: () -> Unit,
    onSelectionPlayNext: () -> Unit,
    onSelectionAddToQueue: () -> Unit,
    onSelectionAddToPlaylist: () -> Unit,
    onSelectionSelectAll: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onFavoriteClick: () -> Unit,
    onPlayerMenuClick: () -> Unit,
    onLyricsClick: () -> Unit,
    onQueueClick: () -> Unit,
    onTitleClick: () -> Unit,
    onArtistClick: () -> Unit,
    onHomeClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLibraryClick: () -> Unit,
    artwork: @Composable () -> Unit,
    lyricsOverlay: @Composable () -> Unit,
    screenContent: @Composable (NavScreen) -> Unit,
    overlays: @Composable BoxScope.() -> Unit
) {
    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hideBottomChrome = underlyingScreen is NavScreen.Equalizer || underlyingScreen is NavScreen.Settings
    val activeBottomInset = when {
        hideBottomChrome -> navBarBottomInset + 16.dp
        currentTrack != null -> 156.dp + navBarBottomInset
        else -> 88.dp + navBarBottomInset
    }

    val lyricsBackdropScale = animateFloatAsState(
        targetValue = if (showLyrics && !reduceMotion) 0.95f else 1f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 1.0f, stiffness = 360f)
        },
        label = "realLyricsHostScale"
    )

    val destinations = remember {
        listOf(
            AuroDsNavDestination(
                id = "home",
                label = "Início",
                icon = Icons.Outlined.Home,
                selectedIcon = Icons.Rounded.Home
            ),
            AuroDsNavDestination(
                id = "search",
                label = "Buscar",
                icon = Icons.Rounded.Search,
                selectedIcon = Icons.Rounded.Search
            ),
            AuroDsNavDestination(
                id = "library",
                label = "Biblioteca",
                icon = Icons.Outlined.LibraryMusic,
                selectedIcon = Icons.Rounded.LibraryMusic
            )
        )
    }

    val selectedTabIndex = when (underlyingScreen) {
        is NavScreen.Home -> 0
        is NavScreen.Search -> 1
        else -> 2
    }

    val progressFraction = if (durationMs > 0L) {
        (progressMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    AuroTheme(
        accent = accent,
        playing = isPlaying,
        reduceMotionOverride = reduceMotionOverride,
        dsAlbumAccent = dsAlbumAccent
    ) {
        CompositionLocalProvider(
            LocalAuroBottomInset provides activeBottomInset,
            LocalAuroIsPlaying provides isPlaying,
            LocalAuroPauseGifs provides pauseGifs
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .auroBackdropSource(
                            state = sheetBackdropState,
                            backgroundColor = Color.Black,
                            enabled = hasFrostedSheet
                        )
                ) {
                    AuroDsPlayerTransitionHost(
                        sheetState = sheetState,
                        motionPreset = AuroDsPlayerMotionPreset.FLUID_IOS,
                        title = currentTrack?.title.orEmpty(),
                        artist = formatArtistsDisplay(
                            currentTrack?.artist.orEmpty(),
                            "Artista desconhecido"
                        ),
                        playbackProgress = progressFraction,
                        elapsedLabel = formatTimeMs(progressMs),
                        durationLabel = formatTimeMs(durationMs),
                        isPlaying = isPlaying,
                        isFavorite = (currentTrack?.rating ?: 0) > 0,
                        albumAccent = dsAlbumAccent,
                        glassSpec = AuroDsOrganicGlassSpec.Crystal,
                        buttonGlassSpec = AuroDsOrganicGlassSpec.Buttons,
                        shadowSpec = AuroDsGlassShadowSpec.Default,
                        reducedTransparency = false,
                        animateBackdrop = !reduceMotion,
                        backdropState = homeBackdropState,
                        trackKey = currentTrack?.id ?: -1L,
                        showMiniPlayer = currentTrack != null && !hideBottomChrome,
                        bottomBar = {
                            if (!hideBottomChrome) {
                                AuroDsBottomBar(
                                    destinations = destinations,
                                    selectedIndex = selectedTabIndex,
                                    onSelect = { idx ->
                                        when (idx) {
                                            0 -> onHomeClick()
                                            1 -> onSearchClick()
                                            2 -> onLibraryClick()
                                        }
                                    },
                                    backdropState = homeBackdropState,
                                    spec = AuroDsBottomBarSpec.Default,
                                    reducedTransparency = false
                                )
                            }
                        },
                        onMenuClick = onPlayerMenuClick,
                        onFavoriteClick = onFavoriteClick,
                        onSeek = onSeekFraction,
                        onPrevious = onPrevious,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onLyricsClick = onLyricsClick,
                        onQueueClick = onQueueClick,
                        onTitleClick = onTitleClick,
                        onArtistClick = onArtistClick,
                        artwork = artwork,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val base = lyricsBackdropScale.value
                                val drag = lyricsDragFraction.floatValue
                                val s = if (showLyrics) {
                                    base + (1f - base) * drag
                                } else {
                                    maxOf(base, 1f - (1f - base) * (1f - drag))
                                }
                                scaleX = s
                                scaleY = s
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                                .auroBackdropSource(homeBackdropState, Color.Black)
                        ) {
                            if (isSelectionMode) {
                                AuroSelectionTopBar(
                                    selectedCount = selectedCount,
                                    accentColor = dsAlbumAccent.vibrant,
                                    onExitSelection = onExitSelection,
                                    onPlayNext = onSelectionPlayNext,
                                    onAddToQueue = onSelectionAddToQueue,
                                    onAddToPlaylist = onSelectionAddToPlaylist,
                                    onSelectAll = onSelectionSelectAll
                                )
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                AnimatedContent(
                                    targetState = underlyingScreen,
                                    transitionSpec = {
                                        val fromDepth = navRouteDepth(initialState)
                                        val toDepth = navRouteDepth(targetState)
                                        when {
                                            fromDepth == 0 && toDepth == 0 ->
                                                fadeIn(tween(90)) togetherWith fadeOut(tween(60))
                                            toDepth >= fromDepth ->
                                                AuroDsNavTransitions.pushTransform(reduceMotion)
                                            else ->
                                                AuroDsNavTransitions.popTransform(reduceMotion)
                                        }
                                    },
                                    label = "realAppNav"
                                ) { route ->
                                    screenContent(route)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showLyrics && currentTrack != null,
                        enter = AuroDsNavTransitions.modalRiseEnter(reduceMotion),
                        exit = AuroDsNavTransitions.modalRiseExit(reduceMotion),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        lyricsOverlay()
                    }
                }

                overlays()

                AuroSnackbarHost(
                    state = snackbarState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = if (sheetState.isExpanded) 28.dp else activeBottomInset + 8.dp
                        )
                )
            }
        }
    }
}

