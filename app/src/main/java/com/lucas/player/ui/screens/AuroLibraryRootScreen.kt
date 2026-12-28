package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lucas.player.R
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.LibraryCategory
import com.lucas.player.model.RecentLibraryItem
import com.lucas.player.model.Track
import com.lucas.player.ui.GroupItem
import com.lucas.player.ui.components.AuroLoadingBar
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.EditorialSectionHeader
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroBottomInset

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
    val bottomInset = LocalAuroBottomInset.current
    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = stringResource(R.string.tab_library),
            subtitle = "$totalTracksCount tracks",
            isRoot = true,
            rightActions = {
                IconButton(onClick = onShuffleAll) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White)
                }
                IconButton(onClick = onRescanClick) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White)
                }
            }
        )
        if (isLoading) AuroLoadingBar()
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(LibraryCategory.entries) { cat ->
                val count = categoryCounts[cat] ?: 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCategory(cat) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(cat.name, style = AuroType.Body)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$count", style = AuroType.Subtitle)
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = AuroColor.TextTertiary)
                    }
                }
                HorizontalDivider(color = AuroColor.Separator)
            }
            if (pinnedItems.isNotEmpty()) {
                item { EditorialSectionHeader(title = "Pinned") }
                items(pinnedItems) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onGroupClick(item) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.title, style = AuroType.Body)
                        Text(item.subtitle, style = AuroType.Subtitle)
                    }
                    HorizontalDivider(color = AuroColor.Separator)
                }
            }
            if (recentlyAddedTracks.isNotEmpty()) {
                item { EditorialSectionHeader(title = "Recently Added") }
                items(recentlyAddedTracks.take(15), key = { "added_${it.id}" }) { t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTrackClick(t) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.title, style = AuroType.TrackTitle, maxLines = 1)
                            Text(t.artist, style = AuroType.Subtitle, maxLines = 1)
                        }
                    }
                    HorizontalDivider(color = AuroColor.Separator)
                }
            }
        }
    }
}
