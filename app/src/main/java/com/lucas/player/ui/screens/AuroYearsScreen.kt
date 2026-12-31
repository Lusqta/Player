package com.lucas.player.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.player.data.LibraryRepository
import com.lucas.player.model.SortMode
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.theme.LocalAuroBottomInset
import com.lucas.player.ui.theme.LocalAuroIsPlaying

@Composable
fun AuroYearsScreen(
    currentPlayingId: Long,
    sortMode: SortMode = SortMode.TITLE_ASC,
    dataVersion: Int = 0,
    onBackClick: () -> Unit,
    onSortClick: () -> Unit,
    onTrackClick: (List<Track>, Int) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onTrackMenuClick: (Track) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    errorTrackIds: Set<Long> = emptySet(),
    isSelectionMode: Boolean = false,
    selectedTrackIds: Set<Long> = emptySet(),
    onToggleSelectTrack: (Track) -> Unit = {},
    showFileFormat: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    libraryRepository: LibraryRepository = LibraryRepository.getInstance(),
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    val isPlaying = LocalAuroIsPlaying.current
    val reduceMotion = rememberSystemReduceMotion()
    val tintSpec = AuroDs.motion.fastTintSpec(reduceMotion)
    val chipShape = remember { ContinuousRoundedCornerShape(12.dp, 0.6f) }

    val allTracks = remember(dataVersion) { libraryRepository.getAllTracks() }
    val years = remember(allTracks) {
        allTracks.map { it.year }.filter { it > 0 }.distinct().sortedDescending()
    }
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    val filtered = remember(allTracks, selectedYear) {
        if (selectedYear == null) allTracks else allTracks.filter { it.year == selectedYear }
    }

    Column(modifier = modifier.fillMaxSize().background(AuroDs.colors.background)) {
        AuroTopBar(
            title = "Anos",
            subtitle = "${filtered.size} ${if (filtered.size == 1) "faixa" else "faixas"}",
            canGoBack = true,
            onBackClick = onBackClick,
            rightActions = {
                IconButton(onClick = onSortClick) {
                    Icon(Icons.Rounded.Sort, contentDescription = "Ordenar", tint = Color.White)
                }
            }
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                YearChip("Todos", selectedYear == null, chipShape, tintSpec) { selectedYear = null }
            }
            items(years) { y ->
                YearChip("$y", selectedYear == y, chipShape, tintSpec) { selectedYear = y }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val playInt = remember { MutableInteractionSource() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .auroPressScale(playInt, pressedScale = 0.95f)
                    .clip(AuroDs.shapes.pill)
                    .background(Color.White)
                    .clickable(interactionSource = playInt, indication = null, onClick = { onPlayAll(filtered) })
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(4.dp))
                Text("Tocar tudo", style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.Black)
            }
            val shufInt = remember { MutableInteractionSource() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .auroPressScale(shufInt, pressedScale = 0.95f)
                    .clip(AuroDs.shapes.pill)
                    .background(AuroDs.colors.surfaceVariant)
                    .clickable(interactionSource = shufInt, indication = null, onClick = { onShuffleAll(filtered) })
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text("Aleatório", style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            }
        }
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = bottomInset + 24.dp)) {
            itemsIndexed(filtered, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                AuroTrackRow(
                    track = track,
                    trackIndex = idx,
                    isPlayingThis = track.id == currentPlayingId,
                    onClick = { if (isSelectionMode) onToggleSelectTrack(track) else onTrackClick(filtered, idx) },
                    onLongClick = { onTrackLongClick(track) },
                    onMenuClick = { onTrackMenuClick(track) },
                    hasError = errorTrackIds.contains(track.id),
                    isSelectionMode = isSelectionMode,
                    isSelected = selectedTrackIds.contains(track.id),
                    showFormatTag = showFileFormat,
                    isAudioPlaying = isPlaying
                )
            }
        }
    }
}

@Composable
private fun YearChip(
    label: String,
    selected: Boolean,
    shape: ContinuousRoundedCornerShape,
    tintSpec: androidx.compose.animation.core.AnimationSpec<Color>,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (selected) Color.White else AuroDs.colors.surface, animationSpec = tintSpec, label = "yearChipBg")
    val fg by animateColorAsState(if (selected) Color.Black else AuroDs.colors.textSecondary, animationSpec = tintSpec, label = "yearChipFg")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .auroPressScale(interaction, pressedScale = 0.94f)
            .defaultMinSize(minHeight = 36.dp)
            .clip(shape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = AuroDs.typography.label.copy(
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = fg
        )
    }
}
