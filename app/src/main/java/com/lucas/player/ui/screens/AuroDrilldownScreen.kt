package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.LibraryCategory
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroBottomInset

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
    onAddAlbumToCollection: (() -> Unit)? = null
) {
    val bottomInset = LocalAuroBottomInset.current
    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = groupTitle,
            breadcrumb = category.name,
            subtitle = "${tracks.size} tracks",
            canGoBack = true,
            onBackClick = onBackToCategoryList,
            rightActions = {
                IconButton(onClick = onTogglePin) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = if (isPinned) Color.White else AuroColor.TextTertiary)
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
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = AuroColor.TextSecondary)
                    }
                }
            }
        )
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtworkImage(
                        albumName = groupTitle,
                        customMediaPath = albumMeta?.mediaPath ?: playlistCoverPath,
                        isGif = false,
                        fallbackTrack = tracks.firstOrNull(),
                        customMedia = customMedia,
                        modifier = Modifier.size(96.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Text(groupTitle, style = AuroType.SectionTitle)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onPlayAll, modifier = Modifier.weight(1f)) { Text("Play") }
                            OutlinedButton(onClick = onShuffleAll, modifier = Modifier.weight(1f)) { Text("Shuffle") }
                        }
                        if (onAddAlbumToCollection != null) {
                            OutlinedButton(onClick = onAddAlbumToCollection) { Text("Add to collection") }
                        }
                    }
                }
                HorizontalDivider(color = AuroColor.Separator)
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
                    showAlbumInSubtitle = false
                )
            }
        }
    }
}
