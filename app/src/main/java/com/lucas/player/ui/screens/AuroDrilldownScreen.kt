package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.screens.AuroDsAlbumScreen
import com.lucas.auro.designsystem.screens.AuroDsAlbumTrack
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.LibraryCategory
import com.lucas.player.model.Track
import com.lucas.player.model.getTitleRes
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.components.formatTimeMs
import com.lucas.player.ui.components.rememberTrackCover
import com.lucas.player.ui.theme.LocalAuroBottomInset
import com.lucas.player.ui.theme.LocalAuroIsPlaying
import com.lucas.player.ui.theme.rememberDsAlbumAccent

@Composable
fun AuroDrilldownScreen(
    category: LibraryCategory,
    groupTitle: String,
    tracks: List<Track>,
    currentPlayingId: Long,
    onBackToCategoryList: () -> Unit,
    onBackToLibraryRoot: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onTrackClick: (Track, Int) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onTrackMenuClick: (Track) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    errorTrackIds: Set<Long> = emptySet(),
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    selectedTrackIds: Set<Long> = emptySet(),
    onToggleSelectTrack: (Track) -> Unit = {},
    showFileFormat: Boolean = true,
    playlistCoverPath: String? = null,
    albumMeta: MusicDatabase.AlbumMeta? = null,
    albumMediaVersion: Int = 0,
    customMedia: MusicDatabase.CustomMedia? = null,
    customMediaVersion: Int = 0,
    onCustomizeMedia: (() -> Unit)? = null,
    onAddTracksToPlaylist: (() -> Unit)? = null,
    onEditPlaylist: (() -> Unit)? = null,
    onDeletePlaylist: (() -> Unit)? = null,
    onChangeAlbumCover: (() -> Unit)? = null,
    onRemoveAlbumCover: (() -> Unit)? = null,
    onSaveAlbumNotes: ((String) -> Unit)? = null,
    onAddAlbumToCollection: (() -> Unit)? = null,
    onArtistClick: (String) -> Unit = {},
    onTrackSwipeQueue: ((Track) -> Unit)? = null,
    onTrackSwipeFavorite: ((Track) -> Unit)? = null
) {
    val isPlaying = LocalAuroIsPlaying.current

    // Contextual Album experience backed directly by AuroDsAlbumScreen
    if (category == LibraryCategory.ALBUMS && !isSelectionMode) {
        val sampleTrack = tracks.firstOrNull()
        val coverBmp = rememberTrackCover(sampleTrack, 300)
        val albumAccent = rememberDsAlbumAccent(coverBmp)
        val albumArtist = remember(sampleTrack) {
            formatArtistsDisplay(sampleTrack?.albumArtist?.ifBlank { sampleTrack.artist }.orEmpty(), "Artista")
        }
        val yearLabel = remember(tracks) {
            tracks.firstOrNull { it.year > 0 }?.year?.toString().orEmpty()
        }
        val totalMinutes = remember(tracks) {
            (tracks.sumOf { it.durationMs } / 60_000L).coerceAtLeast(1L)
        }
        val dsTracks = remember(tracks) {
            tracks.mapIndexed { idx, track ->
                AuroDsAlbumTrack(
                    id = track.id.toString(),
                    trackNumber = if (track.trackNumber > 0) track.trackNumber else idx + 1,
                    title = track.title,
                    artist = formatArtistsDisplay(track.artist, "Artista"),
                    durationLabel = formatTimeMs(track.durationMs)
                )
            }
        }
        val favoriteTrackIds = remember(tracks) {
            tracks.filter { it.rating > 0 }.map { it.id.toString() }.toSet()
        }
        val trackById = remember(tracks) {
            tracks.mapIndexed { idx, t -> t.id.toString() to (t to idx) }.toMap()
        }
        val formatSummary = remember(sampleTrack) {
            sampleTrack?.formatTag?.takeIf { it.isNotBlank() }?.uppercase()?.let { " · $it" }.orEmpty()
        }

        AuroDsAlbumScreen(
            title = groupTitle,
            artist = albumArtist,
            year = yearLabel.ifBlank { "Álbum" },
            summaryLabel = "${tracks.size} ${if (tracks.size == 1) "faixa" else "faixas"}",
            footerLabel = "${tracks.size} ${if (tracks.size == 1) "faixa" else "faixas"} · $totalMinutes min$formatSummary",
            tracks = dsTracks,
            activeTrackId = currentPlayingId.takeIf { it > 0 }?.toString(),
            isFavorite = isPinned,
            albumAccent = albumAccent,
            isPlaying = isPlaying,
            listState = listState,
            favoriteTrackIds = favoriteTrackIds,
            onBack = onBackToCategoryList,
            onArtistClick = { onArtistClick(sampleTrack?.artist.orEmpty()) },
            onPlayAll = onPlayAll,
            onShuffle = onShuffleAll,
            onFavoriteClick = onTogglePin,
            onMenuClick = { onAddAlbumToCollection?.invoke() ?: onCustomizeMedia?.invoke() },
            onTrackClick = { item ->
                trackById[item.id]?.let { (t, idx) -> onTrackClick(t, idx) }
            },
            onTrackMenuClick = { item ->
                trackById[item.id]?.let { (t, _) -> onTrackMenuClick(t) }
            },
            onTrackSwipeQueue = onTrackSwipeQueue?.let { handler ->
                { item -> trackById[item.id]?.let { (t, _) -> handler(t) } }
            },
            onTrackSwipeFavorite = onTrackSwipeFavorite?.let { handler ->
                { item -> trackById[item.id]?.let { (t, _) -> handler(t) } }
            },
            modifier = modifier.fillMaxSize(),
            artwork = {
                AlbumArtworkImage(
                    albumName = groupTitle,
                    customMediaPath = albumMeta?.mediaPath ?: playlistCoverPath,
                    isGif = albumMeta?.isGif ?: false,
                    fallbackTrack = sampleTrack,
                    mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                    customMedia = customMedia,
                    modifier = Modifier.fillMaxSize()
                )
            }
        )
        return
    }

    val bottomInset = LocalAuroBottomInset.current
    Column(modifier = modifier.fillMaxSize().background(AuroDs.colors.background)) {
        AuroTopBar(
            title = groupTitle,
            breadcrumb = stringResource(category.getTitleRes()),
            subtitle = "${tracks.size} ${if (tracks.size == 1) "faixa" else "faixas"}",
            canGoBack = true,
            onBackClick = onBackToCategoryList,
            rightActions = {
                IconButton(onClick = onTogglePin) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = if (isPinned) AuroDs.albumAccent.vibrant else Color.White.copy(alpha = 0.62f)
                    )
                }
                if (onAddTracksToPlaylist != null) {
                    IconButton(onClick = onAddTracksToPlaylist) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                    }
                }
                if (onEditPlaylist != null) {
                    IconButton(onClick = onEditPlaylist) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White)
                    }
                }
                if (onDeletePlaylist != null) {
                    IconButton(onClick = onDeletePlaylist) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = AuroDs.colors.danger)
                    }
                }
            }
        )
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = bottomInset + 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtworkImage(
                        albumName = groupTitle,
                        customMediaPath = albumMeta?.mediaPath ?: playlistCoverPath,
                        isGif = albumMeta?.isGif ?: false,
                        fallbackTrack = tracks.firstOrNull(),
                        customMedia = customMedia,
                        mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                        modifier = Modifier.size(92.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            groupTitle,
                            style = AuroDs.typography.title,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val playInt = remember { MutableInteractionSource() }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .auroPressScale(playInt, pressedScale = 0.95f)
                                    .clip(AuroDs.shapes.pill)
                                    .background(Color.White)
                                    .clickable(interactionSource = playInt, indication = null, onClick = onPlayAll)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tocar", style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.Black)
                            }
                            val shufInt = remember { MutableInteractionSource() }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .auroPressScale(shufInt, pressedScale = 0.95f)
                                    .clip(AuroDs.shapes.pill)
                                    .background(AuroDs.colors.surfaceVariant)
                                    .clickable(interactionSource = shufInt, indication = null, onClick = onShuffleAll)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Aleatório", style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                            }
                        }
                    }
                }
            }
            itemsIndexed(tracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                AuroTrackRow(
                    track = track,
                    trackIndex = idx,
                    isPlayingThis = track.id == currentPlayingId,
                    onClick = { if (isSelectionMode) onToggleSelectTrack(track) else onTrackClick(track, idx) },
                    onLongClick = { onTrackLongClick(track) },
                    onMenuClick = { onTrackMenuClick(track) },
                    hasError = errorTrackIds.contains(track.id),
                    isSelectionMode = isSelectionMode,
                    isSelected = selectedTrackIds.contains(track.id),
                    showFormatTag = showFileFormat,
                    showAlbumInSubtitle = false,
                    isAudioPlaying = isPlaying,
                    onSwipeQueue = onTrackSwipeQueue?.let { handler -> { handler(track) } },
                    onSwipeFavorite = onTrackSwipeFavorite?.let { handler -> { handler(track) } }
                )
            }
        }
    }
}
