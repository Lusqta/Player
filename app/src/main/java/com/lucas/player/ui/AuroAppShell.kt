package com.lucas.player.ui

import android.graphics.Bitmap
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
