package com.lucas.player.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lucas.player.R
import com.lucas.player.data.LyricsManager
import com.lucas.player.model.Track
import com.lucas.player.queue.QueueSection
import com.lucas.player.queue.RepeatMode
import com.lucas.player.queue.ShuffleMode
import com.lucas.player.ui.components.AuroCoverPlaceholder
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.components.formatTimeMs
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import java.util.Locale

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
    if (track == null) return

    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf<PlayerSheetTab?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var loadedLyrics by remember(track.id) { mutableStateOf<LyricsManager.Lyrics?>(null) }

    LaunchedEffect(track.id, activeTab) {
        if (activeTab == PlayerSheetTab.LYRICS) {
            loadedLyrics = LyricsManager.loadLyrics(context, track)
        }
    }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val progressFrac = if (isDragging) dragFraction else (progressMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val isFavorite = track.rating > 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onCollapse) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.cd_collapse), tint = Color.White)
            }
            Text("Now Playing", style = AuroType.Subtitle, color = AuroColor.TextSecondary)
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more_options), tint = Color.White)
            }
        }

        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(AuroColor.SurfaceCard),
            contentAlignment = Alignment.Center
        ) {
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap.asImageBitmap(),
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AuroCoverPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = AuroType.NowPlayingTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onGoToAlbum)
                )
                Text(
                    text = formatArtistsDisplay(track.artist, stringResource(R.string.unknown_artist)),
                    style = AuroType.Subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onGoToArtist)
                )
            }
            IconButton(onClick = { onRatingChanged(if (isFavorite) 0 else 5) }) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.cd_unfavorite else R.string.cd_favorite),
                    tint = Color.White
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Slider(
            value = progressFrac,
            onValueChange = {
                isDragging = true
                dragFraction = it
            },
            onValueChangeFinished = {
                onSeek(dragFraction)
                isDragging = false
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = AuroColor.ScrubberTrack
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val shownMs = if (isDragging) (dragFraction * safeDuration).toLong() else progressMs
            Text(formatTimeMs(shownMs), style = AuroType.MicroLabel)
            Text(formatTimeMs(durationMs), style = AuroType.MicroLabel)
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = if (shuffleMode != ShuffleMode.OFF) Color.White else AuroColor.TextTertiary
                )
            }
            IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.cd_previous), tint = Color.White, modifier = Modifier.size(32.dp))
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.size(64.dp).background(AuroColor.SurfaceElevated)) {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.cd_next), tint = Color.White, modifier = Modifier.size(32.dp))
            }
            IconButton(onClick = onToggleRepeat) {
                Icon(
                    if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = null,
                    tint = if (repeatMode != RepeatMode.OFF) Color.White else AuroColor.TextTertiary
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { activeTab = PlayerSheetTab.LYRICS },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Lyrics, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.lyrics_tab_label))
            }
            OutlinedButton(
                onClick = { activeTab = PlayerSheetTab.QUEUE },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.queue_tab_label))
            }
        }
    }

    if (showMenu) {
        AlertDialog(
            onDismissRequest = { showMenu = false },
            title = { Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column {
                    TextButton(onClick = { showMenu = false; onOpenTrackInfo() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Track info", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    }
                    TextButton(onClick = { showMenu = false; onOpenAudioInfo() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.player_menu_audio_file_info), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    }
                    TextButton(onClick = { showMenu = false; onAddToPlaylist() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Add to playlist", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    }
                    TextButton(onClick = { showMenu = false; onAddToQueue() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Add to queue", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    }
                    TextButton(onClick = { showMenu = false; onGoToAlbum() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.player_menu_go_to_album), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    }
                    TextButton(onClick = { showMenu = false; onGoToArtist() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.player_menu_go_to_artist), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMenu = false }) { Text(stringResource(R.string.close)) }
            }
        )
    }

    if (activeTab == PlayerSheetTab.LYRICS) {
        AlertDialog(
            onDismissRequest = { activeTab = null },
            title = { Text(stringResource(R.string.lyrics_tab_label)) },
            text = {
                val lyrics = loadedLyrics
                if (lyrics == null || lyrics.lines.isEmpty()) {
                    Text(stringResource(R.string.lyrics_none_found), style = AuroType.Subtitle)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                        itemsIndexed(lyrics.lines) { _, line ->
                            val isActive = progressMs >= line.timeMs
                            Text(
                                text = line.text,
                                style = if (isActive) AuroType.Body.copy(fontWeight = FontWeight.SemiBold) else AuroType.Subtitle,
                                color = if (isActive) Color.White else AuroColor.LyricsInactive,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (lyrics.isSynced && safeDuration > 0L) {
                                            onSeek((line.timeMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f))
                                        }
                                    }
                                    .padding(vertical = 6.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeTab = null }) { Text(stringResource(R.string.close)) }
            }
        )
    }

    if (activeTab == PlayerSheetTab.QUEUE) {
        AlertDialog(
            onDismissRequest = { activeTab = null },
            title = { Text(stringResource(R.string.queue_tab_label)) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    if (priorityTracks.isNotEmpty()) {
                        item { Text("Up next", style = AuroType.MicroLabel, modifier = Modifier.padding(vertical = 4.dp)) }
                        itemsIndexed(priorityTracks) { idx, t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onQueueTrackClick(t, idx, true) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = AuroType.TrackTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatArtistsDisplay(t.artist, ""), style = AuroType.Subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(formatTimeMs(t.durationMs), style = AuroType.MicroLabel)
                            }
                            HorizontalDivider(color = AuroColor.Separator)
                        }
                    }
                    itemsIndexed(regularTracks) { idx, t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onQueueTrackClick(t, idx, false) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    t.title,
                                    style = AuroType.TrackTitle.copy(fontWeight = if (t.id == currentTrackId) FontWeight.Bold else FontWeight.Normal),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(formatArtistsDisplay(t.artist, ""), style = AuroType.Subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(formatTimeMs(t.durationMs), style = AuroType.MicroLabel)
                        }
                        HorizontalDivider(color = AuroColor.Separator)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onClearManualQueue) { Text("Clear") }
            },
            confirmButton = {
                TextButton(onClick = { activeTab = null }) { Text(stringResource(R.string.close)) }
            }
        )
    }
}
