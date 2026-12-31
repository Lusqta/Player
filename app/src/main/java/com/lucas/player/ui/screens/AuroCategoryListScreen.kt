package com.lucas.player.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.components.AuroDsAlbumGridTile
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.LibraryCategory
import com.lucas.player.model.Track
import com.lucas.player.model.getTitleRes
import com.lucas.player.ui.GroupItem
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.AuroAlphabetFastScroller
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.components.matchesFirstLetter
import com.lucas.player.ui.theme.LocalAuroBottomInset
import com.lucas.player.ui.theme.LocalAuroIsPlaying
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuroCategoryListScreen(
    category: LibraryCategory,
    displayedTracks: List<Track>,
    displayedGroups: List<GroupItem>,
    currentPlayingId: Long,
    onBackClick: () -> Unit,
    onTrackClick: (Track, Int) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onTrackMenuClick: (Track) -> Unit,
    onGroupClick: (GroupItem) -> Unit,
    onGroupLongClick: (GroupItem) -> Unit = {},
    onPlayAll: () -> Unit = {},
    onShuffleAll: () -> Unit = {},
    onCreatePlaylist: () -> Unit = {},
    coverTrackFinder: (GroupItem) -> Track? = { null },
    onPlayTracksList: ((List<Track>, Int) -> Unit)? = null,
    onShuffleTracksList: ((List<Track>) -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    onSortClick: () -> Unit,
    errorTrackIds: Set<Long> = emptySet(),
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    selectedTrackIds: Set<Long> = emptySet(),
    onToggleSelectTrack: (Track) -> Unit = {},
    showFileFormat: Boolean = true,
    albumMetaMap: Map<String, MusicDatabase.AlbumMeta> = emptyMap(),
    albumMediaVersion: Int = 0,
    customMediaMap: Map<String, MusicDatabase.CustomMedia> = emptyMap(),
    customMediaVersion: Int = 0,
    onTrackSwipeQueue: ((Track) -> Unit)? = null,
    onTrackSwipeFavorite: ((Track) -> Unit)? = null
) {
    val bottomInset = LocalAuroBottomInset.current
    val isPlaying = LocalAuroIsPlaying.current
    val scope = rememberCoroutineScope()
    val showGroups = displayedGroups.isNotEmpty()
    val showAlbumGrid = showGroups && (category == LibraryCategory.ALBUMS || category == LibraryCategory.PLAYLISTS)
    val isArtistGroup = category == LibraryCategory.ARTISTS || category == LibraryCategory.ALBUM_ARTISTS

    Column(modifier = modifier.fillMaxSize().background(AuroDs.colors.background)) {
        AuroTopBar(
            title = stringResource(category.getTitleRes()),
            subtitle = if (showGroups) "${displayedGroups.size} itens" else "${displayedTracks.size} faixas",
            canGoBack = true,
            onBackClick = onBackClick,
            rightActions = {
                if (category == LibraryCategory.PLAYLISTS) {
                    IconButton(onClick = onCreatePlaylist) {
                        Icon(Icons.Rounded.Add, contentDescription = "Nova playlist", tint = Color.White)
                    }
                }
                if (!showGroups && displayedTracks.isNotEmpty()) {
                    IconButton(onClick = onPlayAll) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Tocar tudo", tint = Color.White)
                    }
                    IconButton(onClick = onShuffleAll) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Aleatório", tint = Color.White)
                    }
                }
                IconButton(onClick = onSortClick) {
                    Icon(Icons.Rounded.Sort, contentDescription = "Ordenar", tint = Color.White)
                }
            }
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 8.dp, bottom = bottomInset + 24.dp, end = if (showAlbumGrid) 0.dp else 20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (showAlbumGrid) {
                    val rows = displayedGroups.chunked(2)
                    itemsIndexed(rows) { _, pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 14.dp)
                        ) {
                            pair.forEach { group ->
                                val coverTrack = coverTrackFinder(group)
                                AuroDsAlbumGridTile(
                                    title = group.title,
                                    artist = group.subtitle.ifBlank { group.countText },
                                    isPlaying = isPlaying,
                                    onClick = { onGroupClick(group) },
                                    onLongClick = { onGroupLongClick(group) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AlbumArtworkImage(
                                        albumName = group.title,
                                        customMediaPath = albumMetaMap[group.title.trim().lowercase()]?.mediaPath ?: group.coverPath.takeIf { it.isNotBlank() },
                                        isGif = false,
                                        fallbackTrack = coverTrack,
                                        mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                                        customMedia = customMediaMap[MusicDatabase.customMediaLookupKey(
                                            if (category == LibraryCategory.PLAYLISTS) MusicDatabase.ENTITY_PLAYLIST else MusicDatabase.ENTITY_ALBUM,
                                            group.title
                                        )],
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            if (pair.size < 2) Spacer(Modifier.weight(1f))
                        }
                    }
                } else if (showGroups) {
                    itemsIndexed(displayedGroups) { _, group ->
                        val coverTrack = coverTrackFinder(group)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onGroupClick(group) },
                                        onLongClick = { onGroupLongClick(group) }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AlbumArtworkImage(
                                    albumName = group.title,
                                    customMediaPath = albumMetaMap[group.title.trim().lowercase()]?.mediaPath ?: group.coverPath.takeIf { it.isNotBlank() },
                                    isGif = false,
                                    fallbackTrack = coverTrack,
                                    shape = if (isArtistGroup) CircleShape else RectangleShape,
                                    mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                                    modifier = Modifier.size(46.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        group.title,
                                        style = AuroDs.typography.label,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        group.subtitle,
                                        style = AuroDs.typography.caption,
                                        color = AuroDs.colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (group.countText.isNotBlank()) {
                                    Text(
                                        group.countText,
                                        style = AuroDs.typography.numeric,
                                        color = AuroDs.colors.textTertiary
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 74.dp, end = 16.dp)
                                    .height(0.5.dp)
                                    .background(Color.White.copy(alpha = 0.08f))
                            )
                        }
                    }
                } else {
                    itemsIndexed(displayedTracks, key = { _, t -> t.id }) { idx, track ->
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
                            isAudioPlaying = isPlaying,
                            onSwipeQueue = onTrackSwipeQueue?.let { handler -> { handler(track) } },
                            onSwipeFavorite = onTrackSwipeFavorite?.let { handler -> { handler(track) } }
                        )
                    }
                }
            }
            if (!showAlbumGrid) {
                AuroAlphabetFastScroller(
                    onLetterSelected = { ch ->
                        val target = if (showGroups) {
                            displayedGroups.indexOfFirst { matchesFirstLetter(it.title, ch) }
                        } else {
                            displayedTracks.indexOfFirst { matchesFirstLetter(it.title, ch) }
                        }
                        if (target >= 0) scope.launch { listState.scrollToItem(target) }
                    },
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}
