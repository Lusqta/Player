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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lucas.player.R
import com.lucas.player.model.Track
import com.lucas.player.queue.QueueSection
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.EditorialSectionHeader
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.components.formatTimeMs
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroBottomInset

@Composable
fun AuroQueueScreen(
    priorityTracks: List<Track>,
    regularTracks: List<Track>,
    currentTrackId: Long,
    onBackClick: () -> Unit,
    onTrackClick: (Track, Int, Boolean) -> Unit,
    onRemoveTrack: (Track) -> Unit,
    onClearQueue: () -> Unit,
    onShuffleQueue: () -> Unit,
    onMoveItem: (section: QueueSection, from: Int, to: Int) -> Unit = { _, _, _ -> },
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier,
    errorTrackIds: Set<Long> = emptySet(),
    showSnackbar: ((message: String, actionLabel: String?, onAction: (() -> Unit)?) -> Unit)? = null
) {
    val bottomInset = LocalAuroBottomInset.current
    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = stringResource(R.string.queue_tab_label),
            subtitle = "${priorityTracks.size + regularTracks.size} tracks",
            canGoBack = true,
            onBackClick = onBackClick,
            rightActions = {
                IconButton(onClick = onShuffleQueue) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White)
                }
                IconButton(onClick = onClearQueue) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Color.White)
                }
            }
        )
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = bottomInset + 16.dp)) {
            if (priorityTracks.isNotEmpty()) {
                item { EditorialSectionHeader(title = "Up Next") }
                itemsIndexed(priorityTracks, key = { idx, t -> "prio_${t.id}_$idx" }) { idx, track ->
                    WireQueueRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        index = idx,
                        count = priorityTracks.size,
                        section = QueueSection.PRIORITY,
                        onClick = { onTrackClick(track, idx, true) },
                        onRemove = { onRemoveTrack(track) },
                        onMoveItem = onMoveItem
                    )
                }
            }
            item { EditorialSectionHeader(title = "Queue") }
            itemsIndexed(regularTracks, key = { idx, t -> "reg_${t.id}_$idx" }) { idx, track ->
                WireQueueRow(
                    track = track,
                    isCurrent = track.id == currentTrackId,
                    index = idx,
                    count = regularTracks.size,
                    section = QueueSection.QUEUE,
                    onClick = { onTrackClick(track, idx, false) },
                    onRemove = { onRemoveTrack(track) },
                    onMoveItem = onMoveItem
                )
            }
        }
    }
}

@Composable
private fun WireQueueRow(
    track: Track,
    isCurrent: Boolean,
    index: Int,
    count: Int,
    section: QueueSection,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onMoveItem: (QueueSection, Int, Int) -> Unit
) {
    val actions = mutableListOf<CustomAccessibilityAction>()
    if (index > 0) {
        actions.add(CustomAccessibilityAction("Move up") { onMoveItem(section, index, index - 1); true })
    }
    if (index < count - 1) {
        actions.add(CustomAccessibilityAction("Move down") { onMoveItem(section, index, index + 1); true })
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { customActions = actions }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = AuroType.TrackTitle.copy(fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${formatArtistsDisplay(track.artist, "")} · ${formatTimeMs(track.durationMs)}",
                    style = AuroType.Subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = AuroColor.TextTertiary)
            }
        }
        HorizontalDivider(color = AuroColor.Separator)
    }
}
