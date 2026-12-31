package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lucas.player.R
import com.lucas.player.data.LyricsManager
import com.lucas.player.model.AlbumCollection
import com.lucas.player.model.SortMode
import com.lucas.player.model.Track
import com.lucas.player.model.UserPlaylist
import com.lucas.player.ui.components.AuroRatingBar
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.components.formatTimeMs
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType

@Composable
fun AuroDialogContainer(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember { com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape(22.dp, 0.6f) }
    Surface(
        color = Color(0xFF161619),
        shape = shape,
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                title,
                style = com.lucas.auro.designsystem.theme.AuroDs.typography.title,
                color = Color.White
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = com.lucas.auro.designsystem.theme.AuroDs.typography.caption,
                    color = com.lucas.auro.designsystem.theme.AuroDs.colors.textSecondary
                )
            }
            Spacer(Modifier.height(14.dp))
            content()
            if (actions != null) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    content = actions
                )
            }
        }
    }
}

@Composable
fun AuroDialogTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(
            text = text,
            style = com.lucas.auro.designsystem.theme.AuroDs.typography.label,
            color = if (isDestructive) com.lucas.auro.designsystem.theme.AuroDs.colors.danger else Color.White
        )
    }
}

@Composable
fun AuroSheetContainer(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember {
        com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape(
            topStart = 28.dp,
            topEnd = 28.dp,
            bottomEnd = 0.dp,
            bottomStart = 0.dp,
            cornerSmoothing = 0.6f
        )
    }
    Surface(color = Color(0xFF161619), shape = shape, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            if (!title.isNullOrBlank()) {
                Text(
                    title,
                    style = com.lucas.auro.designsystem.theme.AuroDs.typography.title,
                    color = Color.White
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = com.lucas.auro.designsystem.theme.AuroDs.typography.caption,
                    color = com.lucas.auro.designsystem.theme.AuroDs.colors.textSecondary
                )
            }
            if (!title.isNullOrBlank() || !subtitle.isNullOrBlank()) Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun AuroDialogOption(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    trailingText: String? = null,
    isDestructive: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (isDestructive) com.lucas.auro.designsystem.theme.AuroDs.colors.danger else Color.White.copy(alpha = 0.84f)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            title,
            style = com.lucas.auro.designsystem.theme.AuroDs.typography.body,
            color = if (isDestructive) com.lucas.auro.designsystem.theme.AuroDs.colors.danger else Color.White,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                trailingText,
                style = com.lucas.auro.designsystem.theme.AuroDs.typography.numeric,
                color = com.lucas.auro.designsystem.theme.AuroDs.colors.textSecondary
            )
        }
    }
}

@Composable
fun AuroTrackContextMenuDialog(
    track: Track,
    onPlayNext: () -> Unit,
    onEnqueueEnd: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onSetRating: (Int) -> Unit,
    onShowInfo: () -> Unit,
    onStartSelection: () -> Unit = {},
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    AuroDialogContainer(
        title = track.title,
        subtitle = formatArtistsDisplay(track.artist, ""),
        onDismiss = onDismiss,
        actions = { AuroDialogTextButton(stringResource(R.string.close), onDismiss) }
    ) {
        AuroRatingBar(rating = track.rating, onRatingSelected = onSetRating)
        HorizontalDivider(color = AuroColor.Separator)
        AuroDialogOption(Icons.Rounded.PlayArrow, "Play next", onPlayNext)
        AuroDialogOption(Icons.AutoMirrored.Rounded.QueueMusic, "Add to queue", onEnqueueEnd)
        AuroDialogOption(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to playlist", onAddToPlaylist)
        AuroDialogOption(Icons.Rounded.SelectAll, "Select", onStartSelection)
        AuroDialogOption(Icons.Rounded.Info, "Track info", onShowInfo)
        if (onRemoveFromPlaylist != null) {
            AuroDialogOption(Icons.Rounded.Delete, "Remove from playlist", onRemoveFromPlaylist, isDestructive = true)
        }
    }
}

@Composable
fun AuroSortDialog(
    currentSortMode: SortMode,
    onSelectSort: (SortMode) -> Unit,
    onDismiss: () -> Unit
) {
    AuroDialogContainer(
        title = "Sort",
        onDismiss = onDismiss,
        actions = { AuroDialogTextButton(stringResource(R.string.close), onDismiss) }
    ) {
        SortMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSort(mode); onDismiss() }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(mode.name, style = AuroType.Body.copy(fontWeight = if (mode == currentSortMode) FontWeight.Bold else FontWeight.Normal))
                if (mode == currentSortMode) Text("✓", style = AuroType.Body)
            }
        }
    }
}

@Composable
fun AuroTrackInfoDialog(track: Track, onDismiss: () -> Unit) {
    AuroDialogContainer(
        title = track.title,
        subtitle = formatArtistsDisplay(track.artist, ""),
        onDismiss = onDismiss,
        actions = { AuroDialogTextButton(stringResource(R.string.close), onDismiss) }
    ) {
        Text("Album: ${track.album}", style = AuroType.Subtitle)
        Text("Duration: ${formatTimeMs(track.durationMs)}", style = AuroType.Subtitle)
        Text("Format: ${formatTrackTechnicalFooter(track)}", style = AuroType.Subtitle)
        Text("Path: ${track.path}", style = AuroType.MicroLabel, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun AuroAddToPlaylistDialog(
    track: Track,
    playlists: List<UserPlaylist>,
    onCreatePlaylist: (String) -> Unit,
    onSelectPlaylist: (UserPlaylist) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    AuroDialogContainer(
        title = "Add to playlist",
        subtitle = track.title,
        onDismiss = onDismiss,
        actions = { AuroDialogTextButton(stringResource(R.string.close), onDismiss) }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("New playlist") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { if (name.isNotBlank()) { onCreatePlaylist(name.trim()); name = "" } }, modifier = Modifier.fillMaxWidth()) { Text("Create") }
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)) {
            items(playlists, key = { it.id }) { pl ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectPlaylist(pl) }.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(pl.name, style = AuroType.Body)
                    Text("${pl.trackCount}", style = AuroType.MicroLabel)
                }
                HorizontalDivider(color = AuroColor.Separator)
            }
        }
    }
}

@Composable
fun AuroSleepTimerDialog(
    remainingSeconds: Int = 0,
    onSetTimerMinutes: (Int, Boolean) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    AuroDialogContainer(
        title = "Sleep Timer",
        subtitle = if (remainingSeconds > 0) "${remainingSeconds / 60}m left" else null,
        onDismiss = onDismiss,
        actions = {
            if (remainingSeconds > 0) AuroDialogTextButton("Cancel timer", onCancelTimer, isDestructive = true)
            AuroDialogTextButton(stringResource(R.string.close), onDismiss)
        }
    ) {
        listOf(15, 30, 45, 60).forEach { mins ->
            AuroDialogOption(Icons.Rounded.Timer, "$mins min", { onSetTimerMinutes(mins, false); onDismiss() })
        }
    }
}

@Composable
fun AuroPowerampMenuSheet(
    onOpenQueue: () -> Unit = {},
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenSleepTimer: () -> Unit,
    onOpenAudioInfo: () -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenAbout: () -> Unit,
    onDismiss: () -> Unit
) {
    AuroSheetContainer(onDismiss = onDismiss, title = "Menu") {
        AuroDialogOption(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", onOpenQueue)
        AuroDialogOption(Icons.Rounded.GraphicEq, "Equalizer", onOpenEqualizer)
        AuroDialogOption(Icons.Rounded.Timer, "Sleep Timer", onOpenSleepTimer)
        AuroDialogOption(Icons.Rounded.Info, "Audio Engine", onOpenAudioInfo)
        AuroDialogOption(Icons.Rounded.Refresh, "Rescan Library", onRescanLibrary)
        AuroDialogOption(Icons.Rounded.Settings, "Settings", onOpenSettings)
        AuroDialogOption(Icons.Rounded.Info, "About", onOpenAbout)
    }
}

@Composable
fun AuroAudioEngineDialog(
    sampleRate: Int = 48000,
    bufferSizeFrames: Int = 192,
    onDismiss: () -> Unit
) {
    AuroDialogContainer(
        title = "Audio Engine",
        onDismiss = onDismiss,
        actions = { AuroDialogTextButton(stringResource(R.string.close), onDismiss) }
    ) {
        Text("Sample rate: $sampleRate Hz", style = AuroType.Body)
        Text("Buffer: $bufferSizeFrames frames", style = AuroType.Subtitle)
    }
}

@Composable
fun AuroLyricsSheet(
    track: Track,
    lyrics: LyricsManager.Lyrics?,
    currentProgressMs: Long,
    onSeekToMs: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AuroSheetContainer(onDismiss = onDismiss, title = "Lyrics", subtitle = track.title) {
        if (lyrics == null || lyrics.lines.isEmpty()) {
            Text(stringResource(R.string.lyrics_none_found), style = AuroType.Subtitle)
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                items(lyrics.lines) { line ->
                    Text(
                        line.text,
                        style = AuroType.Body,
                        color = if (currentProgressMs >= line.timeMs) Color.White else AuroColor.LyricsInactive,
                        modifier = Modifier.fillMaxWidth().clickable { onSeekToMs(line.timeMs) }.padding(vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AuroSavePresetDialog(onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AuroDialogContainer(
        title = "Save Preset",
        onDismiss = onDismiss,
        actions = {
            AuroDialogTextButton("Cancel", onDismiss)
            AuroDialogTextButton("Save", onClick = { if (name.isNotBlank()) onSave(name.trim()) })
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Preset name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun AuroCreatePlaylistDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AuroDialogContainer(
        title = "New Playlist",
        onDismiss = onDismiss,
        actions = {
            AuroDialogTextButton("Cancel", onDismiss)
            AuroDialogTextButton("Create", onClick = { if (name.isNotBlank()) onCreate(name.trim()) })
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun AuroEditPlaylistDialog(
    playlist: UserPlaylist,
    fallbackTrack: Track? = null,
    onPickCover: () -> Unit,
    onRemoveCover: () -> Unit,
    onSave: (newName: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(playlist.id) { mutableStateOf(playlist.name) }
    AuroDialogContainer(
        title = "Edit Playlist",
        onDismiss = onDismiss,
        actions = {
            AuroDialogTextButton("Cancel", onDismiss)
            AuroDialogTextButton("Save", onClick = { if (name.isNotBlank()) onSave(name.trim()) })
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPickCover, modifier = Modifier.weight(1f)) { Text("Pick cover") }
            OutlinedButton(onClick = onRemoveCover, modifier = Modifier.weight(1f)) { Text("Remove") }
        }
    }
}

@Composable
fun AuroPlaylistTrackPickerSheet(
    allTracks: List<Track>,
    existingTrackIds: Set<Long>,
    onAddTracks: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(setOf<Long>()) }
    AuroSheetContainer(onDismiss = onDismiss, title = "Add tracks") {
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
            items(allTracks.filterNot { existingTrackIds.contains(it.id) }, key = { it.id }) { t ->
                val isSel = selected.contains(t.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSel) AuroColor.SurfaceElevated else Color.Transparent)
                        .clickable { selected = if (isSel) selected - t.id else selected + t.id }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(if (isSel) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text(t.title, style = AuroType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            AuroDialogTextButton("Cancel", onDismiss)
            AuroDialogTextButton("Add (${selected.size})", onClick = { onAddTracks(selected.toList()) })
        }
    }
}

@Composable
fun AuroConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AuroDialogContainer(
        title = title,
        onDismiss = onDismiss,
        actions = {
            AuroDialogTextButton("Cancel", onDismiss)
            AuroDialogTextButton("Delete", onConfirm, isDestructive = true)
        }
    ) {
        Text(message, style = AuroType.Subtitle)
    }
}

@Composable
fun AuroAboutDialog(onDismiss: () -> Unit) {
    AuroDialogContainer(
        title = "Aurō Player",
        onDismiss = onDismiss,
        actions = { AuroDialogTextButton(stringResource(R.string.close), onDismiss) }
    ) {
        Text("Bare wireframe build — Design System reset.", style = AuroType.Subtitle)
    }
}

@Composable
fun AuroCreateAlbumCollectionDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AuroDialogContainer(
        title = "New Collection",
        onDismiss = onDismiss,
        actions = {
            AuroDialogTextButton("Cancel", onDismiss)
            AuroDialogTextButton("Create", onClick = { if (name.isNotBlank()) onCreate(name.trim()) })
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun AuroAddAlbumToCollectionDialog(
    albumName: String,
    collections: List<AlbumCollection>,
    onCreateCollection: (String) -> Unit,
    onSelectCollection: (AlbumCollection) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    AuroDialogContainer(
        title = "Add album to collection",
        subtitle = albumName,
        onDismiss = onDismiss,
        actions = { AuroDialogTextButton(stringResource(R.string.close), onDismiss) }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("New collection") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { if (name.isNotBlank()) { onCreateCollection(name.trim()); name = "" } }, modifier = Modifier.fillMaxWidth()) { Text("Create") }
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp)) {
            items(collections, key = { it.id }) { col ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectCollection(col) }.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(col.name, style = AuroType.Body)
                    Text("${col.albumCount}", style = AuroType.MicroLabel)
                }
                HorizontalDivider(color = AuroColor.Separator)
            }
        }
    }
}
