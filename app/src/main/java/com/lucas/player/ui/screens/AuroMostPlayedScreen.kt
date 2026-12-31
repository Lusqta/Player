package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.MostPlayedPeriod
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.theme.LocalAuroBottomInset
import com.lucas.player.ui.theme.LocalAuroIsPlaying

@Composable
fun AuroMostPlayedScreen(
    onBack: () -> Unit,
    onTrackClick: (List<Track>, Int) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onTrackMenuClick: (Track) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    currentPlayingId: Long,
    libraryVersion: Int = 0,
    artistMediaMap: Map<String, Pair<String, Boolean>> = emptyMap(),
    albumMetaMap: Map<String, MusicDatabase.AlbumMeta> = emptyMap(),
    albumMediaVersion: Int = 0,
    customMediaMap: Map<String, MusicDatabase.CustomMedia> = emptyMap(),
    customMediaVersion: Int = 0,
    showFileFormat: Boolean = true,
    libraryRepository: LibraryRepository = LibraryRepository.getInstance(),
    onTrackSwipeQueue: ((Track) -> Unit)? = null,
    onTrackSwipeFavorite: ((Track) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    val isPlaying = LocalAuroIsPlaying.current
    val tracks = remember(libraryVersion) {
        libraryRepository.getMostPlayedTracks(MostPlayedPeriod.ALL, limit = 50).map { it.track }
    }

    Column(modifier = modifier.fillMaxSize().background(AuroDs.colors.background)) {
        AuroTopBar(
            title = "Mais tocadas",
            subtitle = "${tracks.size} ${if (tracks.size == 1) "faixa" else "faixas"}",
            canGoBack = true,
            onBackClick = onBack
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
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
                    .clickable(interactionSource = playInt, indication = null, onClick = { onPlayAll(tracks) })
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
                    .clickable(interactionSource = shufInt, indication = null, onClick = { onShuffleAll(tracks) })
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text("Aleatório", style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = bottomInset + 24.dp)) {
            itemsIndexed(tracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                AuroTrackRow(
                    track = track,
                    trackIndex = idx,
                    isPlayingThis = track.id == currentPlayingId,
                    onClick = { onTrackClick(tracks, idx) },
                    onLongClick = { onTrackLongClick(track) },
                    onMenuClick = { onTrackMenuClick(track) },
                    showFormatTag = showFileFormat,
                    showPlayCount = true,
                    isAudioPlaying = isPlaying,
                    onSwipeQueue = onTrackSwipeQueue?.let { handler -> { handler(track) } },
                    onSwipeFavorite = onTrackSwipeFavorite?.let { handler -> { handler(track) } }
                )
            }
        }
    }
}
