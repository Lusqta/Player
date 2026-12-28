package com.lucas.player.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lucas.player.R
import com.lucas.player.data.PreferencesManager
import com.lucas.player.ui.components.AuroSwitch
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.EditorialSectionHeader
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroBottomInset

enum class BackupOperationState {
    IDLE,
    EXPORTING,
    RESTORING
}

@Composable
fun AuroSettingsScreen(
    preferencesManager: PreferencesManager,
    onBackClick: () -> Unit,
    onRescanLibrary: () -> Unit,
    selectedFolders: List<String> = emptyList(),
    onAddMusicFolder: () -> Unit = {},
    onRemoveMusicFolder: (String) -> Unit = {},
    onSelectMusicFolder: () -> Unit = {},
    onClearMusicFolder: () -> Unit = {},
    pauseGifs: Boolean = false,
    onPauseGifsChanged: (Boolean) -> Unit = {},
    backupState: BackupOperationState = BackupOperationState.IDLE,
    onExportBackup: (Uri) -> Unit = {},
    onRestoreBackup: (Uri) -> Unit = {},
    modifier: Modifier = Modifier,
    onSettingsChanged: () -> Unit = {}
) {
    val bottomInset = LocalAuroBottomInset.current
    var showFileFormat by remember { mutableStateOf(preferencesManager.isShowFileFormatEnabled()) }
    var gapless by remember { mutableStateOf(preferencesManager.isGaplessEnabled()) }
    var pauseOnDisconnect by remember { mutableStateOf(preferencesManager.isPauseOnHeadsetDisconnectEnabled()) }
    var resumeOnConnect by remember { mutableStateOf(preferencesManager.isResumePlaybackEnabled()) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) onExportBackup(uri)
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onRestoreBackup(uri)
    }

    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(title = stringResource(R.string.settings_title), canGoBack = true, onBackClick = onBackClick)
        LazyColumn(contentPadding = PaddingValues(bottom = bottomInset + 24.dp)) {
            item { EditorialSectionHeader("Library") }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onAddMusicFolder, modifier = Modifier.weight(1f)) { Text("Add folder") }
                    OutlinedButton(onClick = onRescanLibrary, modifier = Modifier.weight(1f)) { Text("Rescan") }
                }
            }
            items(selectedFolders) { folder ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(folder, style = AuroType.Subtitle, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onRemoveMusicFolder(folder) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = AuroColor.TextTertiary)
                    }
                }
                HorizontalDivider(color = AuroColor.Separator)
            }
            item { EditorialSectionHeader("Playback & Display") }
            item {
                WireToggleRow("Show file format", showFileFormat) {
                    showFileFormat = it
                    preferencesManager.setShowFileFormatEnabled(it)
                    onSettingsChanged()
                }
                WireToggleRow("Gapless playback", gapless) {
                    gapless = it
                    preferencesManager.setGaplessEnabled(it)
                    onSettingsChanged()
                }
                WireToggleRow("Pause GIFs", pauseGifs) { onPauseGifsChanged(it) }
                WireToggleRow("Pause on disconnect", pauseOnDisconnect) {
                    pauseOnDisconnect = it
                    preferencesManager.setPauseOnHeadsetDisconnectEnabled(it)
                    onSettingsChanged()
                }
                WireToggleRow("Resume playback", resumeOnConnect) {
                    resumeOnConnect = it
                    preferencesManager.setResumePlaybackEnabled(it)
                    onSettingsChanged()
                }
            }
            item { EditorialSectionHeader("Backup") }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("auro-backup.zip") },
                        enabled = backupState == BackupOperationState.IDLE,
                        modifier = Modifier.weight(1f)
                    ) { Text(if (backupState == BackupOperationState.EXPORTING) "Exporting..." else "Export") }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/zip")) },
                        enabled = backupState == BackupOperationState.IDLE,
                        modifier = Modifier.weight(1f)
                    ) { Text(if (backupState == BackupOperationState.RESTORING) "Restoring..." else "Restore") }
                }
            }
        }
    }
}

@Composable
private fun WireToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = AuroType.Body)
            AuroSwitch(checked = checked, onCheckedChange = onChange)
        }
        HorizontalDivider(color = AuroColor.Separator)
    }
}
