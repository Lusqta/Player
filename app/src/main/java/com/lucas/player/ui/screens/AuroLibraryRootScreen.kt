package com.lucas.player.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.lucas.auro.designsystem.screens.AuroDsLibraryCategoryItem
import com.lucas.auro.designsystem.screens.AuroDsLibraryPinItem
import com.lucas.auro.designsystem.screens.AuroDsLibraryRecentItem
import com.lucas.auro.designsystem.screens.AuroDsLibraryScreen
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.LibraryCategory
import com.lucas.player.model.RecentLibraryItem
import com.lucas.player.model.Track
import com.lucas.player.ui.GroupItem
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.PlaylistArtworkImage
import com.lucas.player.ui.components.rememberTrackCover
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.lucas.player.ui.components.AuroCoverPlaceholder

private fun LibraryCategory.dsIcon(): ImageVector = when (this) {
    LibraryCategory.ALL_SONGS -> Icons.Outlined.MusicNote
    LibraryCategory.FOLDERS -> Icons.Outlined.Folder
    LibraryCategory.ALBUMS -> Icons.Outlined.Album
    LibraryCategory.ARTISTS -> Icons.Outlined.Person
    LibraryCategory.ALBUM_ARTISTS -> Icons.Outlined.Group
    LibraryCategory.PLAYLISTS -> Icons.AutoMirrored.Outlined.QueueMusic
    LibraryCategory.GENRES -> Icons.Outlined.Label
    LibraryCategory.YEARS -> Icons.Outlined.CalendarToday
    LibraryCategory.COMPOSERS -> Icons.Outlined.Piano
    LibraryCategory.QUEUE -> Icons.AutoMirrored.Outlined.QueueMusic
    LibraryCategory.RECENTLY_ADDED -> Icons.Outlined.Schedule
    LibraryCategory.RECENTLY_PLAYED -> Icons.Outlined.History
    LibraryCategory.MOST_PLAYED -> Icons.AutoMirrored.Outlined.TrendingUp
    LibraryCategory.TOP_RATED -> Icons.Outlined.StarOutline
}

private val DEFAULT_LIBRARY_ORDER = listOf(
    LibraryCategory.ALL_SONGS,
    LibraryCategory.FOLDERS,
    LibraryCategory.ALBUMS,
    LibraryCategory.ARTISTS,
    LibraryCategory.ALBUM_ARTISTS,
    LibraryCategory.PLAYLISTS,
    LibraryCategory.GENRES,
    LibraryCategory.YEARS,
    LibraryCategory.COMPOSERS,
    LibraryCategory.MOST_PLAYED,
    LibraryCategory.TOP_RATED,
    LibraryCategory.RECENTLY_ADDED,
    LibraryCategory.RECENTLY_PLAYED
)

private val ESSENTIAL_CATEGORY_IDS = setOf(
    LibraryCategory.ALL_SONGS.name,
    LibraryCategory.FOLDERS.name,
    LibraryCategory.ALBUMS.name,
    LibraryCategory.ARTISTS.name,
    LibraryCategory.PLAYLISTS.name
)

@Composable
fun AuroLibraryRootScreen(
    totalTracksCount: Int,
    isLoading: Boolean = false,
    loadingCount: Int = 0,
    categoryCounts: Map<LibraryCategory, Int> = emptyMap(),
    pinnedGroups: Set<String> = emptySet(),
    pinnedItems: List<GroupItem> = emptyList(),
    recentLibraryItems: List<RecentLibraryItem> = emptyList(),
    recentlyAddedTracks: List<Track> = emptyList(),
    coverTrackFinder: (GroupItem) -> Track? = { null },
    onShuffleAll: () -> Unit = {},
    onResumePlayback: () -> Unit = {},
    onSelectCategory: (LibraryCategory) -> Unit,
    onGroupClick: (GroupItem) -> Unit = {},
    onRecentItemClick: (RecentLibraryItem) -> Unit = {},
    onTrackClick: (Track) -> Unit = {},
    onSortClick: () -> Unit,
    onRescanClick: () -> Unit,
    onSettingsClick: () -> Unit = {},
    selectedFolderName: String? = null,
    customMediaMap: Map<String, MusicDatabase.CustomMedia> = emptyMap(),
    customMediaVersion: Int = 0,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    var orderedCategories by remember { mutableStateOf(DEFAULT_LIBRARY_ORDER) }
    var enabledIds by remember { mutableStateOf(DEFAULT_LIBRARY_ORDER.map { it.name }.toSet()) }

    val dsCategories = remember(orderedCategories, categoryCounts) {
        orderedCategories.map { cat ->
            AuroDsLibraryCategoryItem(
                id = cat.name,
                label = cat.title,
                count = categoryCounts[cat] ?: 0,
                icon = cat.dsIcon()
            )
        }
    }
    val dsPins = remember(pinnedItems) {
        pinnedItems.mapIndexed { idx, group ->
            AuroDsLibraryPinItem(
                id = "${group.title}_$idx",
                title = group.title,
                subtitle = group.subtitle,
                albumIndex = idx
            )
        }
    }
    val dsRecents = remember(recentLibraryItems) {
        recentLibraryItems.mapIndexed { idx, item ->
            AuroDsLibraryRecentItem(
                id = item.key,
                title = item.title,
                artist = item.subtitle,
                albumIndex = idx
            )
        }
    }

    AuroDsLibraryScreen(
        totalTracksCount = totalTracksCount,
        folderSummary = selectedFolderName,
        categories = dsCategories,
        pinnedItems = dsPins,
        recentItems = dsRecents,
        enabledCategoryIds = enabledIds,
        essentialCategoryIds = ESSENTIAL_CATEGORY_IDS,
        onEnabledCategoryIdsChange = { enabledIds = it },
        onReorderCategories = { reordered ->
            orderedCategories = reordered.mapNotNull { item ->
                runCatching { LibraryCategory.valueOf(item.id) }.getOrNull()
            }
        },
        onShuffleAll = onShuffleAll,
        onSettingsClick = onSettingsClick,
        onCategoryClick = { item ->
            runCatching { LibraryCategory.valueOf(item.id) }.getOrNull()?.let(onSelectCategory)
        },
        onPinClick = { pin ->
            pinnedItems.getOrNull(pin.albumIndex)?.let(onGroupClick)
        },
        onRecentClick = { recent ->
            recentLibraryItems.firstOrNull { it.key == recent.id }?.let(onRecentItemClick)
        },
        listState = listState,
        modifier = modifier.fillMaxSize(),
        pinArtwork = { pin ->
            val group = pinnedItems.getOrNull(pin.albumIndex)
            AlbumArtworkImage(
                albumName = group?.title.orEmpty(),
                customMediaPath = group?.coverPath?.takeIf { it.isNotBlank() },
                isGif = false,
                fallbackTrack = group?.let(coverTrackFinder),
                modifier = Modifier.fillMaxSize()
            )
        },
        recentArtwork = { recent ->
            when (val item = recentLibraryItems.firstOrNull { it.key == recent.id }) {
                is RecentLibraryItem.AlbumItem -> AlbumArtworkImage(
                    albumName = item.albumName,
                    customMediaPath = null,
                    isGif = false,
                    fallbackTrack = item.coverTrack,
                    customMedia = customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ALBUM, item.albumName)],
                    mediaStamp = customMediaVersion.toLong(),
                    modifier = Modifier.fillMaxSize()
                )
                is RecentLibraryItem.PlaylistItem -> PlaylistArtworkImage(
                    playlistName = item.playlist.name,
                    legacyCoverPath = item.playlist.coverPath,
                    mosaicTracks = item.mosaicTracks,
                    fallbackTrack = item.coverTrack,
                    customMedia = customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_PLAYLIST, item.playlist.id.toString())],
                    mediaStamp = customMediaVersion.toLong(),
                    modifier = Modifier.fillMaxSize()
                )
                is RecentLibraryItem.SingleTrackItem -> {
                    val bmp = rememberTrackCover(item.track, 240)
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AuroCoverPlaceholder(modifier = Modifier.fillMaxSize())
                    }
                }
                null -> AuroCoverPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }
    )
}
