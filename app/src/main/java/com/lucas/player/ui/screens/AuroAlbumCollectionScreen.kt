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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.components.AuroDsAlbumGridTile
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.theme.LocalAuroBottomInset

@Composable
fun AuroAlbumCollectionScreen(
    collectionId: Long,
    onBack: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    onCollectionMutated: () -> Unit,
    onCollectionDeleted: () -> Unit,
    libraryVersion: Int = 0,
    albumCollectionsVersion: Int = 0,
    albumMetaMap: Map<String, MusicDatabase.AlbumMeta> = emptyMap(),
    albumMediaVersion: Int = 0,
    customMediaMap: Map<String, MusicDatabase.CustomMedia> = emptyMap(),
    customMediaVersion: Int = 0,
    libraryRepository: LibraryRepository = LibraryRepository.getInstance(),
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    val collection = remember(collectionId, albumCollectionsVersion) {
        libraryRepository.getAlbumCollections().firstOrNull { it.id == collectionId }
    }
    val albumKeys = remember(collectionId, albumCollectionsVersion) {
        libraryRepository.getAlbumsForCollection(collectionId)
    }
    val allTracks = remember(libraryVersion) { libraryRepository.getAllTracks() }
    val albumTracks = remember(albumKeys, allTracks) {
        val keys = albumKeys.toSet()
        allTracks.filter { keys.contains(it.album) }
    }

    Column(modifier = modifier.fillMaxSize().background(AuroDs.colors.background)) {
        AuroTopBar(
            title = collection?.name ?: "Coleção",
            subtitle = "${collection?.albumCount ?: albumKeys.size} álbuns",
            canGoBack = true,
            onBackClick = onBack,
            rightActions = {
                if (collection != null) {
                    IconButton(onClick = {
                        libraryRepository.deleteAlbumCollection(collection.id)
                        onCollectionDeleted()
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Apagar coleção", tint = AuroDs.colors.danger)
                    }
                }
            }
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
                    .clickable(interactionSource = playInt, indication = null, onClick = { onPlayAll(albumTracks) })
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
                    .clickable(interactionSource = shufInt, indication = null, onClick = { onShuffleAll(albumTracks) })
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text("Aleatório", style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            }
        }
        LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = bottomInset + 24.dp)) {
            val rows = albumKeys.chunked(2)
            itemsIndexed(rows) { _, pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 14.dp)
                ) {
                    pair.forEach { albumKey ->
                        val tracks = albumTracks.filter { it.album == albumKey }
                        Box(modifier = Modifier.weight(1f)) {
                            AuroDsAlbumGridTile(
                                title = albumKey,
                                artist = "${tracks.size} ${if (tracks.size == 1) "faixa" else "faixas"}",
                                onClick = { onAlbumClick(albumKey) },
                                onLongClick = {
                                    libraryRepository.removeAlbumFromCollection(collectionId, albumKey)
                                    onCollectionMutated()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AlbumArtworkImage(
                                    albumName = albumKey,
                                    customMediaPath = albumMetaMap[albumKey.trim().lowercase()]?.mediaPath,
                                    isGif = false,
                                    fallbackTrack = tracks.firstOrNull(),
                                    mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                                    customMedia = customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ALBUM, albumKey)],
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    if (pair.size < 2) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
