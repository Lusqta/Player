package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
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

    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = collection?.name ?: "Collection",
            subtitle = "${collection?.albumCount ?: albumKeys.size} albums",
            canGoBack = true,
            onBackClick = onBack,
            rightActions = {
                if (collection != null) {
                    IconButton(onClick = {
                        libraryRepository.deleteAlbumCollection(collection.id)
                        onCollectionDeleted()
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = AuroColor.TextSecondary)
                    }
                }
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { onPlayAll(albumTracks) }, modifier = Modifier.weight(1f)) { Text("Play All") }
            OutlinedButton(onClick = { onShuffleAll(albumTracks) }, modifier = Modifier.weight(1f)) { Text("Shuffle") }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = bottomInset + 16.dp)) {
            items(albumKeys) { albumKey ->
                val tracks = albumTracks.filter { it.album == albumKey }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAlbumClick(albumKey) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtworkImage(
                        albumName = albumKey,
                        customMediaPath = albumMetaMap[albumKey]?.mediaPath,
                        isGif = false,
                        fallbackTrack = tracks.firstOrNull(),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(albumKey, style = AuroType.Body)
                        Text("${tracks.size} tracks", style = AuroType.Subtitle)
                    }
                    IconButton(onClick = {
                        libraryRepository.removeAlbumFromCollection(collectionId, albumKey)
                        onCollectionMutated()
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = AuroColor.TextTertiary)
                    }
                }
                HorizontalDivider(color = AuroColor.Separator)
            }
        }
    }
}
