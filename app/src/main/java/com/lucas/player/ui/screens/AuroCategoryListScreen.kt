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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.LibraryCategory
import com.lucas.player.model.Track
import com.lucas.player.ui.GroupItem
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.AuroAlphabetFastScroller
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.components.matchesFirstLetter
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroBottomInset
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
    customMediaVersion: Int = 0
) {
    val bottomInset = LocalAuroBottomInset.current
    val scope = rememberCoroutineScope()
    val showGroups = displayedGroups.isNotEmpty()

    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = category.name,
            canGoBack = true,
            onBackClick = onBackClick,
            rightActions = {
                if (category == LibraryCategory.PLAYLISTS) {
                    IconButton(onClick = onCreatePlaylist) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                    }
                }
                IconButton(onClick = onPlayAll) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                }
                IconButton(onClick = onShuffleAll) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White)
                }
                IconButton(onClick = onSortClick) {
                    Icon(Icons.Rounded.Sort, contentDescription = null, tint = Color.White)
                }
            }
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = bottomInset + 16.dp, end = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (showGroups) {
                    itemsIndexed(displayedGroups) { _, group ->
                        val coverTrack = coverTrackFinder(group)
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
                                customMediaPath = albumMetaMap[group.title]?.mediaPath,
                                isGif = false,
                                fallbackTrack = coverTrack,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(group.title, style = AuroType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(group.subtitle, style = AuroType.Subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        HorizontalDivider(color = AuroColor.Separator)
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
                            showFormatTag = showFileFormat
                        )
                    }
                }
            }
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
