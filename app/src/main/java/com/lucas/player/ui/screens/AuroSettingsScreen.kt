package com.lucas.player.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.lucas.auro.designsystem.screens.AuroDsBackupState
import com.lucas.auro.designsystem.screens.AuroDsSettingsFolder
import com.lucas.auro.designsystem.screens.AuroDsSettingsScreen
import com.lucas.player.data.PreferencesManager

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

    val dsFolders = remember(selectedFolders) {
        selectedFolders.map { uri ->
            val name = preferencesManager.formatFolderName(uri).ifBlank { "Pasta" }
            AuroDsSettingsFolder(
                id = uri,
                name = name,
                pathLabel = Uri.decode(uri).substringAfterLast(':').ifBlank { name },
                trackCountLabel = "SAF"
            )
        }
    }
    val dsBackupState = when (backupState) {
        BackupOperationState.IDLE -> AuroDsBackupState.IDLE
        BackupOperationState.EXPORTING -> AuroDsBackupState.EXPORTING
        BackupOperationState.RESTORING -> AuroDsBackupState.RESTORING
    }

    AuroDsSettingsScreen(
        folders = dsFolders,
        onAddFolder = onAddMusicFolder,
        onRemoveFolder = { folder -> onRemoveMusicFolder(folder.id) },
        onRescanLibrary = onRescanLibrary,
        gaplessEnabled = gapless,
        onGaplessChange = {
            gapless = it
            preferencesManager.setGaplessEnabled(it)
            onSettingsChanged()
        },
        pauseOnDisconnect = pauseOnDisconnect,
        onPauseOnDisconnectChange = {
            pauseOnDisconnect = it
            preferencesManager.setPauseOnHeadsetDisconnectEnabled(it)
            onSettingsChanged()
        },
        resumeOnConnect = resumeOnConnect,
        onResumeOnConnectChange = {
            resumeOnConnect = it
            preferencesManager.setResumePlaybackEnabled(it)
            onSettingsChanged()
        },
        showFileFormat = showFileFormat,
        onShowFileFormatChange = {
            showFileFormat = it
            preferencesManager.setShowFileFormatEnabled(it)
            onSettingsChanged()
        },
        pauseGifs = pauseGifs,
        onPauseGifsChange = {
            preferencesManager.setPauseGifsEnabled(it)
            onPauseGifsChanged(it)
        },
        backupState = dsBackupState,
        onExportBackup = { exportLauncher.launch("auro-backup.zip") },
        onRestoreBackup = { restoreLauncher.launch(arrayOf("application/zip")) },
        onBack = onBackClick,
        modifier = modifier.fillMaxSize()
    )
}
