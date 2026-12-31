package com.lucas.player

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.IBinder
import android.provider.DocumentsContract
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.lucas.auro.designsystem.glass.rememberAuroBackdropState
import com.lucas.auro.designsystem.overlays.AuroDsAudioInfoSheet
import com.lucas.auro.designsystem.overlays.AuroDsMenuAction
import com.lucas.auro.designsystem.overlays.AuroDsQueueItem
import com.lucas.auro.designsystem.overlays.AuroDsQueueSheet
import com.lucas.auro.designsystem.overlays.AuroDsRepeatMode
import com.lucas.auro.designsystem.overlays.AuroDsTrackMenuSheet
import com.lucas.auro.designsystem.player.AuroDsLyricLine
import com.lucas.auro.designsystem.player.AuroDsLyricsScreen
import com.lucas.auro.designsystem.player.AuroDsPlayerMotionPreset
import com.lucas.auro.designsystem.player.rememberAuroPlayerSheetState
import com.lucas.player.data.BackupManager
import com.lucas.player.data.CoverArtLoader
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.LyricsManager
import com.lucas.player.data.MusicDatabase
import com.lucas.player.data.PreferencesManager
import com.lucas.player.model.*
import com.lucas.player.queue.QueueSection
import com.lucas.player.queue.RepeatMode
import com.lucas.player.queue.ShuffleMode
import com.lucas.player.service.PlaybackService
import com.lucas.player.ui.AuroCrashRecoveryScreen
import com.lucas.player.ui.AuroDsAppScaffold
import com.lucas.player.ui.AuroLibraryPermissionScreen
import com.lucas.player.ui.GroupItem
import com.lucas.player.ui.components.*
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.navigation.NavScreen
import com.lucas.player.ui.navigation.PlayerNavController
import com.lucas.player.ui.screens.*
import com.lucas.player.ui.theme.AuroAccent
import com.lucas.player.ui.theme.CoverGlow
import com.lucas.player.ui.theme.rememberDsAlbumAccent
import com.lucas.player.ui.theme.toAudioFileSpec
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class LibraryAccess {
    object Granted : LibraryAccess()
    object NeedsRequest : LibraryAccess()
}

private data class HomeSnapshot(
    val allTracks: List<Track> = emptyList(),
    val recentlyPlayed: List<Track> = emptyList(),
    val mostPlayed: List<Track> = emptyList(),
    val userPlaylists: List<UserPlaylist> = emptyList(),
    val playlists: List<HomePlaylist> = emptyList(),
    val albumCollections: List<AlbumCollection> = emptyList(),
    val recentLibraryItems: List<RecentLibraryItem> = emptyList(),
    val categoryCounts: Map<LibraryCategory, Int> = emptyMap(),
    val albumCoverMap: Map<String, Track?> = emptyMap()
)

class MainActivity : ComponentActivity(), PlaybackService.PlaybackListener {

    private val libraryRepo by lazy { LibraryRepository.getInstance(this) }
    private val musicDb by lazy { MusicDatabase(this) }
    private val preferencesManager by lazy { PreferencesManager(this) }
    private var playbackService: PlaybackService? = null
    private var isBound = false
    private val snackbarState = AuroSnackbarState()

    // Controlador de Navegação com Pilha de Histórico estilo Apple Music 7.0.2
    private val navController = PlayerNavController(NavScreen.Home)

    // Estados Reativos do Player
    private val currentTrackState = mutableStateOf<Track?>(null)
    private val isPlayingState = mutableStateOf(false)
    private val progressMsState = mutableLongStateOf(0L)
    private val durationMsState = mutableLongStateOf(0L)
    private val shuffleModeState = mutableStateOf(ShuffleMode.OFF)
    private val repeatModeState = mutableStateOf(RepeatMode.OFF)
    private val priorityQueueState = mutableStateOf<List<Track>>(emptyList())
    private val regularQueueState = mutableStateOf<List<Track>>(emptyList())
    private val upcomingPriorityQueueState = mutableStateOf<List<Track>>(emptyList())
    private val upcomingRegularQueueState = mutableStateOf<List<Track>>(emptyList())
    private val playbackHistoryState = mutableStateOf<List<Pair<Long, Track>>>(emptyList())

    private fun refreshQueueAndHistoryState() {
        val s = playbackService ?: return
        priorityQueueState.value = s.queueManager.getPriorityQueue()
        regularQueueState.value = s.queueManager.getTracks()
        upcomingPriorityQueueState.value = s.getUpcomingPriorityTracks()
        upcomingRegularQueueState.value = s.getUpcomingRegularTracks()
        playbackHistoryState.value = s.getPlaybackHistory(100)
    }

    // Estados da Biblioteca
    private val libraryVersionState = mutableIntStateOf(0)
    private val totalTracksCountState = mutableIntStateOf(0)
    private val libraryAccessState = mutableStateOf<LibraryAccess>(LibraryAccess.NeedsRequest)
    private val selectedFoldersState = mutableStateOf<List<String>>(emptyList())
    private val isLoadingLibraryState = mutableStateOf(false)
    private val loadingTracksCountState = mutableIntStateOf(0)
    private val errorTrackIdsState = mutableStateListOf<Long>()
    private var consecutivePlaybackErrors = 0
    private var skipJob: Job? = null
    private val currentCategoryState = mutableStateOf(LibraryCategory.ALL_SONGS)
    private val currentSortModeState = mutableStateOf(SortMode.TITLE_ASC)
    private val displayedTracksState = mutableStateOf<List<Track>>(emptyList())
    private val displayedGroupsState = mutableStateOf<List<GroupItem>>(emptyList())
    private val drilldownTracksState = mutableStateOf<List<Track>>(emptyList())

    // Busca Instantânea
    private val searchQueryState = mutableStateOf("")

    // Diálogos & Modais
    private val trackContextMenuState = mutableStateOf<Track?>(null)
    private val trackInfoDialogState = mutableStateOf<Track?>(null)
    private val showSortOrderState = mutableStateOf(false)
    private val showSleepTimerState = mutableStateOf(false)
    private val showCreatePlaylistDialogState = mutableStateOf(false)
    private val editingPlaylistState = mutableStateOf<UserPlaylist?>(null)
    private val showPlaylistTrackPickerState = mutableStateOf<UserPlaylist?>(null)
    private val deletingPlaylistState = mutableStateOf<UserPlaylist?>(null)
    private val playlistsVersionState = mutableIntStateOf(0)

    private val pickPlaylistCoverLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val pl = editingPlaylistState.value
            if (pl != null) {
                val savedPath = CoverArtLoader.savePlaylistCover(this, pl.id, uri)
                if (savedPath != null) {
                    libraryRepo.updatePlaylistCover(pl.id, savedPath)
                    editingPlaylistState.value = pl.copy(coverPath = savedPath)
                    playlistsVersionState.intValue++
                    libraryVersionState.intValue++
                    renderCurrentCategory()
                }
            }
        }
    }

    private val artistMediaVersionState = mutableIntStateOf(0)
    private val targetArtistForLogoState = mutableStateOf<String?>(null)
    private val artistStyleVersionState = mutableIntStateOf(0)

    private val pickArtistLogoLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val artist = targetArtistForLogoState.value
        if (uri != null && !artist.isNullOrBlank()) {
            lifecycleScope.launch(Dispatchers.IO) {
                val savedPath = CoverArtLoader.saveArtistLogo(this@MainActivity, artist, uri)
                if (savedPath != null) {
                    libraryRepo.upsertArtistStyle(artist, logoPath = savedPath)
                    withContext(Dispatchers.Main) {
                        artistStyleVersionState.intValue++
                        AuroHaptics.confirm(window.decorView)
                        snackbarState.show(text = getString(R.string.artist_logo_updated))
                    }
                }
            }
        }
    }

    private fun removeArtistLogo(artistName: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val existing = libraryRepo.getArtistStyle(artistName)
            if (existing != null && existing.logoPath.isNotBlank()) {
                CoverArtLoader.deleteArtistLogo(existing.logoPath)
            }
            libraryRepo.upsertArtistStyle(artistName, logoPath = "")
            withContext(Dispatchers.Main) {
                artistStyleVersionState.intValue++
                AuroHaptics.confirm(window.decorView)
                snackbarState.show(text = getString(R.string.artist_logo_removed))
            }
        }
    }

    private fun removeArtistMedia(artistName: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val media = libraryRepo.getArtistMedia(artistName)
            val custom = libraryRepo.getCustomMedia(MusicDatabase.ENTITY_ARTIST, artistName)
            if (media != null) {
                libraryRepo.removeArtistMedia(artistName)
                CoverArtLoader.deleteArtistMedia(media.first)
            }
            if (custom != null) {
                CoverArtLoader.deleteCustomFile(custom.gifPath)
                CoverArtLoader.deleteCustomFile(custom.gifFrozenFramePath)
                CoverArtLoader.deleteCustomFile(custom.staticImagePath)
                libraryRepo.deleteCustomMedia(MusicDatabase.ENTITY_ARTIST, artistName)
            }
            if (media != null || custom != null) {
                withContext(Dispatchers.Main) {
                    artistMediaVersionState.intValue++
                    customMediaVersionState.intValue++
                    AuroHaptics.confirm(window.decorView)
                    snackbarState.show(text = getString(R.string.artist_media_removed))
                }
            }
        }
    }

    private val targetAlbumForMediaState = mutableStateOf<String?>(null)
    private val albumMediaVersionState = mutableIntStateOf(0)
    private val customMediaVersionState = mutableIntStateOf(0)
    private val backupOperationState = mutableStateOf(BackupOperationState.IDLE)
    private val mediaEditorTargetState = mutableStateOf<Triple<String, String, String>?>(null)
    private val albumCollectionsVersionState = mutableIntStateOf(0)
    private val showCreateAlbumCollectionDialogState = mutableStateOf(false)
    private val addAlbumToCollectionTargetState = mutableStateOf<String?>(null)
    private val lastCrashLogState = mutableStateOf<String?>(null)
    @Volatile
    private var lastLifecycleStage: String = "init"

    private val pickAlbumMediaLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val albumName = targetAlbumForMediaState.value
        if (uri != null && !albumName.isNullOrBlank()) {
            lifecycleScope.launch(Dispatchers.IO) {
                val result = CoverArtLoader.saveAlbumMedia(this@MainActivity, albumName, uri)
                if (result != null) {
                    libraryRepo.setAlbumMedia(albumName, result.first, result.second)
                    withContext(Dispatchers.Main) {
                        albumMediaVersionState.intValue++
                        AuroHaptics.confirm(window.decorView)
                        snackbarState.show(text = getString(R.string.album_cover_updated))
                    }
                }
            }
        }
    }

    private fun removeAlbumMedia(albumName: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val meta = libraryRepo.getAlbumMeta(albumName)
            val custom = libraryRepo.getCustomMedia(MusicDatabase.ENTITY_ALBUM, albumName)
            if (meta != null && meta.mediaPath.isNotBlank()) {
                libraryRepo.removeAlbumMedia(albumName)
                CoverArtLoader.deleteAlbumMedia(meta.mediaPath)
            }
            if (custom != null) {
                CoverArtLoader.deleteCustomFile(custom.gifPath)
                CoverArtLoader.deleteCustomFile(custom.gifFrozenFramePath)
                CoverArtLoader.deleteCustomFile(custom.staticImagePath)
                libraryRepo.deleteCustomMedia(MusicDatabase.ENTITY_ALBUM, albumName)
            }
            if ((meta != null && meta.mediaPath.isNotBlank()) || custom != null) {
                withContext(Dispatchers.Main) {
                    albumMediaVersionState.intValue++
                    customMediaVersionState.intValue++
                    AuroHaptics.confirm(window.decorView)
                    snackbarState.show(text = getString(R.string.album_cover_removed))
                }
            }
        }
    }

    // Seleção Múltipla (Fase 4.3)
    private val isSelectionModeState = mutableStateOf(false)
    private val selectedTrackIdsState = mutableStateListOf<Long>()
    private val tracksToAddToPlaylistState = mutableStateOf<List<Track>>(emptyList())

    // Equalizador & Áudio
    private val eqEnabledState = mutableStateOf(true)
    private val toneEnabledState = mutableStateOf(true)
    private val preampDbState = mutableFloatStateOf(0f)
    private val bassDbState = mutableFloatStateOf(0f)
    private val trebleDbState = mutableFloatStateOf(0f)
    private val balanceState = mutableFloatStateOf(0f)
    private val isMonoState = mutableStateOf(false)
    private val bandGainsState = mutableStateListOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    private val activePresetNameState = mutableStateOf("Flat")
    private val presetsListState = mutableStateOf<List<MusicDatabase.EqPreset>>(emptyList())

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as PlaybackService.LocalBinder
            val s = binder.getService()
            playbackService = s
            isBound = true
            s.addListener(this@MainActivity)

            shuffleModeState.value = s.queueManager.shuffleMode
            repeatModeState.value = s.queueManager.repeatMode
            isPlayingState.value = s.audioEngine.isPlaying()
            syncEqualizerState()

            s.queueManager.currentTrack?.let {
                currentTrackState.value = it
                durationMsState.longValue = it.durationMs
            }

            val all = libraryRepo.getAllTracks()
            if (all.isNotEmpty()) {
                s.restoreSavedQueue(all)
            }
            refreshQueueAndHistoryState()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playbackService?.removeListener(this@MainActivity)
            playbackService = null
            isBound = false
        }
    }

    private fun evaluateLibraryAccess(): LibraryAccess {
        val configuredUris = preferencesManager.getMusicFolderUris()
        if (configuredUris.isEmpty()) {
            return LibraryAccess.NeedsRequest
        }
        val persistedPermissions = contentResolver.persistedUriPermissions
        val hasValidPermission = configuredUris.any { uriStr ->
            val uri = try { Uri.parse(uriStr) } catch (_: Exception) { null }
            uri != null && persistedPermissions.any { perm ->
                perm.uri == uri && perm.isReadPermission
            }
        }
        return if (hasValidPermission) LibraryAccess.Granted else LibraryAccess.NeedsRequest
    }

    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}

            val docId = try {
                DocumentsContract.getTreeDocumentId(uri)
            } catch (_: Exception) {
                uri.lastPathSegment ?: ""
            }

            val folderName = try {
                when {
                    docId.contains(":") -> {
                        val sub = docId.substringAfter(":")
                        if (sub.contains("/")) sub.substringAfterLast("/") else sub
                    }
                    else -> docId
                }.ifEmpty { "Música" }
            } catch (_: Exception) { "Música" }

            val folderPath = try {
                when {
                    docId.startsWith("primary:", ignoreCase = true) -> {
                        val rel = docId.substringAfter(":")
                        val base = Environment.getExternalStorageDirectory().absolutePath
                        if (rel.isEmpty()) base else "$base/$rel"
                    }
                    docId.contains(":") -> {
                        val parts = docId.split(":")
                        "/storage/${parts[0]}/${parts.getOrElse(1) { "" }}"
                    }
                    else -> docId
                }
            } catch (_: Exception) { docId }

            try {
                preferencesManager.addMusicFolderUri(uri.toString())
                preferencesManager.setSelectedMusicFolderUri(uri.toString())
                preferencesManager.setSelectedMusicFolderPath(folderPath)
                preferencesManager.setSelectedMusicFolderName(folderName)

                selectedFoldersState.value = preferencesManager.getMusicFolderUris()
                libraryAccessState.value = LibraryAccess.Granted
                loadLibrary()
                checkNotificationPermissionNonBlocking()
                snackbarState.show(getString(R.string.snackbar_folder_selected, folderName))
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "Erro ao processar pasta selecionada", e)
            }
        }
    }

    private fun removeMusicFolder(uriString: String) {
        try {
            contentResolver.releasePersistableUriPermission(
                Uri.parse(uriString),
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {}
        preferencesManager.removeMusicFolderUri(uriString)
        selectedFoldersState.value = preferencesManager.getMusicFolderUris()
        libraryAccessState.value = evaluateLibraryAccess()
        loadLibrary()
        snackbarState.show(getString(R.string.snackbar_folder_removed))
    }

    private fun checkNotificationPermissionNonBlocking() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted && !preferencesManager.hasPromptedNotificationPermission()) {
                preferencesManager.setPromptedNotificationPermission(true)
                snackbarState.show(
                    text = getString(R.string.permission_notification_denied),
                    action = getString(R.string.permission_notification_action),
                    onAction = {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        }
                        try {
                            startActivity(intent)
                        } catch (_: Exception) {}
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        selectedFoldersState.value = preferencesManager.getMusicFolderUris()
        val access = evaluateLibraryAccess()
        if (access != libraryAccessState.value) {
            libraryAccessState.value = access
            if (access is LibraryAccess.Granted) {
                if (totalTracksCountState.intValue == 0) {
                    loadLibrary()
                }
                checkNotificationPermissionNonBlocking()
            }
        }
    }

    private fun enableHighRefreshRate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            val modes = currentDisplay?.supportedModes ?: emptyArray()
            if (modes.isNotEmpty()) {
                val maxResolution = modes.maxOfOrNull { it.physicalWidth * it.physicalHeight } ?: 0
                val bestMode = modes
                    .filter { (it.physicalWidth * it.physicalHeight) == maxResolution }
                    .maxByOrNull { it.refreshRate }
                bestMode?.let { mode ->
                    window.attributes = window.attributes.apply {
                        preferredDisplayModeId = mode.modeId
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            preferredRefreshRate = mode.refreshRate
                        }
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val crashFile = File(filesDir, "last_crash.txt")
        if (crashFile.exists()) {
            val savedCrash = try { crashFile.readText().takeIf { it.isNotBlank() } } catch (_: Exception) { null }
            if (savedCrash != null) {
                lastCrashLogState.value = savedCrash
            } else {
                try { crashFile.delete() } catch (_: Exception) {}
            }
        }
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val stack = throwable.stackTraceToString().ifBlank { Log.getStackTraceString(throwable) }
                val trace = "Thread: ${thread.name}\nStage: $lastLifecycleStage\n$stack"
                crashFile.writeText(trace.take(12000))
            } catch (_: Throwable) {}
            previousHandler?.uncaughtException(thread, throwable)
        }
        lastLifecycleStage = "onCreate:edgeToEdge"
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        enableHighRefreshRate()
        AuroHaptics.init(this)
        LibraryRepository.init(this)
        libraryRepo.onStatsChangedListener = {
            runOnUiThread {
                libraryVersionState.intValue++
            }
        }

        selectedFoldersState.value = preferencesManager.getMusicFolderUris()
        libraryAccessState.value = evaluateLibraryAccess()
        if (lastCrashLogState.value == null && libraryAccessState.value is LibraryAccess.Granted) {
            lastLifecycleStage = "onCreate:loadLibrary"
            loadLibrary()
            checkNotificationPermissionNonBlocking()
        }

        lastLifecycleStage = "onCreate:startService"
        startAndBindService()

        setContent {
            val coroutineScope = rememberCoroutineScope()
            DisposableEffect(coroutineScope) {
                snackbarState.bindScope(coroutineScope)
                onDispose { }
            }

            val pendingCrash = lastCrashLogState.value
            if (pendingCrash != null) {
                AuroCrashRecoveryScreen(
                    crashLog = pendingCrash,
                    snackbarState = snackbarState,
                    onCopyLog = {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("AuroCrashLog", pendingCrash))
                        snackbarState.show(getString(R.string.crash_dialog_copied))
                    },
                    onDismiss = {
                        lastCrashLogState.value = null
                        try { crashFile.delete() } catch (_: Exception) {}
                        if (libraryAccessState.value is LibraryAccess.Granted) {
                            loadLibrary()
                            checkNotificationPermissionNonBlocking()
                        }
                    }
                )
                return@setContent
            }

            lastLifecycleStage = "setContent:main"
            val libraryAccess by libraryAccessState
            val isLoadingLibrary by isLoadingLibraryState
            val loadingTracksCount by loadingTracksCountState
            val errorTrackIds = remember { errorTrackIdsState }
            val currentScreen = navController.currentScreen
            val scrollStates = remember { mutableMapOf<String, LazyListState>() }
            fun getScrollState(key: String): LazyListState = scrollStates.getOrPut(key) { LazyListState() }
            val currentTrack by currentTrackState
            val isPlaying by isPlayingState
            val durationMs by durationMsState
            val shuffleMode by shuffleModeState
            val repeatMode by repeatModeState

            val libraryVersion by libraryVersionState
            val plVersion by playlistsVersionState
            val artistMediaVersion by artistMediaVersionState
            val albumCollectionsVersion by albumCollectionsVersionState
            var homeSectionOrder by remember { mutableStateOf(preferencesManager.getHomeSectionOrder()) }
            var hiddenHomeSections by remember { mutableStateOf(preferencesManager.getHiddenHomeSections()) }
            val homeSnapshot by produceState(
                initialValue = HomeSnapshot(),
                key1 = libraryVersion,
                key2 = plVersion,
                key3 = albumCollectionsVersion
            ) {
                value = withContext(Dispatchers.IO) {
                    try {
                        val all = libraryRepo.getAllTracks()
                        val recent = libraryRepo.getRecentlyPlayed().take(20)
                        val most = libraryRepo.getMostPlayed().take(60)
                        val userPls = libraryRepo.getUserPlaylists()
                        val homePls = userPls.map { pl ->
                            val plTracks = libraryRepo.getTracksForUserPlaylist(pl.id)
                            HomePlaylist(
                                id = pl.id,
                                name = pl.name,
                                countText = formatTracksCount(this@MainActivity, pl.trackCount),
                                coverTrack = plTracks.firstOrNull(),
                                coverPath = pl.coverPath,
                                mosaicTracks = selectPlaylistMosaicTracks(plTracks)
                            )
                        }
                        val albumCols = libraryRepo.getAlbumCollections()
                        val recentItems = libraryRepo.getRecentLibraryItems(12)
                        val counts = mapOf(
                            LibraryCategory.ALL_SONGS to all.size,
                            LibraryCategory.ALBUMS to all.map { it.album }.filter { it.isNotBlank() }.distinct().size,
                            LibraryCategory.ARTISTS to all.map { it.artist }.filter { it.isNotBlank() }.distinct().size,
                            LibraryCategory.ALBUM_ARTISTS to all.map { it.albumArtist.ifBlank { it.artist } }.filter { it.isNotBlank() }.distinct().size,
                            LibraryCategory.GENRES to all.map { it.genre }.filter { it.isNotBlank() }.distinct().size,
                            LibraryCategory.YEARS to all.map { it.year }.filter { it > 0 }.distinct().size,
                            LibraryCategory.COMPOSERS to all.map { it.composer }.filter { it.isNotBlank() }.distinct().size,
                            LibraryCategory.FOLDERS to all.map { it.folder }.filter { it.isNotBlank() }.distinct().size,
                            LibraryCategory.PLAYLISTS to userPls.size
                        )
                        val albumCovers = all.groupBy { it.album.lowercase() }.mapValues { it.value.firstOrNull() }
                        HomeSnapshot(
                            allTracks = all,
                            recentlyPlayed = recent,
                            mostPlayed = most,
                            userPlaylists = userPls,
                            playlists = homePls,
                            albumCollections = albumCols,
                            recentLibraryItems = recentItems,
                            categoryCounts = counts,
                            albumCoverMap = albumCovers
                        )
                    } catch (t: Throwable) {
                        Log.e("MainActivity", "Erro ao montar HomeSnapshot", t)
                        value
                    }
                }
            }
            val artistMediaMap by produceState<Map<String, Pair<String, Boolean>>>(
                initialValue = emptyMap(),
                key1 = artistMediaVersion
            ) {
                value = withContext(Dispatchers.IO) {
                    try {
                        libraryRepo.getAllArtistMedia()
                    } catch (_: Throwable) {
                        value
                    }
                }
            }
            val albumMediaVersion by albumMediaVersionState
            val albumMetaMap by produceState<Map<String, MusicDatabase.AlbumMeta>>(
                initialValue = emptyMap(),
                key1 = albumMediaVersion
            ) {
                value = withContext(Dispatchers.IO) {
                    try {
                        libraryRepo.getAllAlbumMeta()
                    } catch (_: Throwable) {
                        value
                    }
                }
            }
            val artistStyleVersion by artistStyleVersionState
            val artistStyleMap by produceState<Map<String, MusicDatabase.ArtistStyle>>(
                initialValue = emptyMap(),
                key1 = artistStyleVersion
            ) {
                value = withContext(Dispatchers.IO) {
                    try {
                        libraryRepo.getAllArtistStyles()
                    } catch (_: Throwable) {
                        value
                    }
                }
            }
            val customMediaVersion by customMediaVersionState
            val customMediaMap by produceState<Map<String, MusicDatabase.CustomMedia>>(
                initialValue = emptyMap(),
                key1 = customMediaVersion,
                key2 = artistMediaVersion,
                key3 = albumMediaVersion
            ) {
                value = withContext(Dispatchers.IO) {
                    try {
                        libraryRepo.getAllCustomMedia()
                    } catch (_: Throwable) {
                        value
                    }
                }
            }
            var pauseGifs by remember { mutableStateOf(preferencesManager.isPauseGifsEnabled()) }

            val totalTracksCount by totalTracksCountState
            val displayedTracks by displayedTracksState
            val displayedGroups by displayedGroupsState
            val drilldownTracks by drilldownTracksState

            val searchQuery by searchQueryState

            val trackContextMenu by trackContextMenuState
            val trackInfoDialog by trackInfoDialogState
            val showSortOrder by showSortOrderState
            val showSleepTimer by showSleepTimerState
            val showMenuSheetState = remember { mutableStateOf(false) }
            val showQueueSheetState = remember { mutableStateOf(false) }
            val showAudioInfoState = remember { mutableStateOf(false) }
            val showAboutState = remember { mutableStateOf(false) }
            val addToPlaylistDialogTrack = remember { mutableStateOf<Track?>(null) }
            val showLyricsSheetState = remember { mutableStateOf(false) }
            val showSavePresetDialogState = remember { mutableStateOf(false) }
            val deletePlaylistTargetState = remember { mutableStateOf<GroupItem?>(null) }
            val deletePresetTargetState = remember { mutableStateOf<MusicDatabase.EqPreset?>(null) }
            var queueUndoSnapshot by remember { mutableStateOf<List<Triple<QueueSection, Int, Track>>>(emptyList()) }
            var queueUndoMessage by remember { mutableStateOf("Fila limpa") }
            var cachedContextTrack by remember { mutableStateOf<Track?>(null) }
            if (trackContextMenu != null) cachedContextTrack = trackContextMenu
            val activeInfoTrack = trackInfoDialog ?: if (showAudioInfoState.value) currentTrack else null
            var cachedInfoTrack by remember { mutableStateOf<Track?>(null) }
            if (activeInfoTrack != null) cachedInfoTrack = activeInfoTrack

            val eqEnabled by eqEnabledState
            val toneEnabled by toneEnabledState
            val preampDb by preampDbState
            val bassDb by bassDbState
            val trebleDb by trebleDbState
            val balance by balanceState
            val isMono by isMonoState
            val activePresetName by activePresetNameState
            val presetsList by presetsListState

            val currentCover = rememberTrackCover(currentTrack, 350)
            val miniPlayerCover = rememberTrackCover(currentTrack, 120)

            var currentAccent by remember { mutableStateOf(AuroAccent.Neutral) }
            LaunchedEffect(currentCover) {
                currentAccent = CoverGlow.from(currentCover)
            }
            val currentDsAccent = rememberDsAlbumAccent(currentCover ?: miniPlayerCover)

            val reduceMotionOverride = when (preferencesManager.getReduceMotionMode()) {
                1 -> true
                2 -> false
                else -> null
            }
            val systemReduceMotion = remember {
                runCatching {
                    Settings.Global.getFloat(
                        contentResolver,
                        Settings.Global.ANIMATOR_DURATION_SCALE,
                        1f
                    ) == 0f
                }.getOrDefault(false)
            }
            val reduceMotion = reduceMotionOverride ?: systemReduceMotion

            val sheetState = rememberAuroPlayerSheetState(initialProgress = 0f)
            val lyricsDragFraction = remember { mutableFloatStateOf(0f) }
            LaunchedEffect(showLyricsSheetState.value) {
                if (showLyricsSheetState.value) {
                    lyricsDragFraction.floatValue = 0f
                }
            }
            LaunchedEffect(showQueueSheetState.value) {
                if (showQueueSheetState.value) {
                    refreshQueueAndHistoryState()
                }
            }

            fun openPlayer() {
                coroutineScope.launch {
                    sheetState.expand(
                        preset = AuroDsPlayerMotionPreset.FLUID_IOS,
                        reduceMotion = reduceMotion,
                        fromGesture = false
                    )
                }
            }

            fun closePlayer() {
                coroutineScope.launch {
                    sheetState.collapse(
                        preset = AuroDsPlayerMotionPreset.FLUID_IOS,
                        reduceMotion = reduceMotion,
                        fromGesture = false
                    )
                }
            }

            val swipeToQueue: (Track) -> Unit = { track ->
                playbackService?.enqueueNext(track)
                refreshQueueAndHistoryState()
                snackbarState.show(getString(R.string.snackbar_enqueued_priority))
            }
            val swipeToFavorite: (Track) -> Unit = { track ->
                val newRating = if (track.rating > 0) 0 else 5
                setTrackRating(track, newRating)
            }

            val activeListState = when (val s = navController.underlyingScreen) {
                is NavScreen.Home -> getScrollState("home")
                is NavScreen.Search -> getScrollState("search")
                is NavScreen.LibraryRoot -> getScrollState("library_root")
                is NavScreen.CategoryList -> getScrollState("category_${s.category.name}")
                is NavScreen.Drilldown -> getScrollState("drilldown_${s.category.name}_${s.title}")
                is NavScreen.Equalizer -> getScrollState("equalizer")
                is NavScreen.Queue -> getScrollState("queue")
                else -> null
            }
            val hasFrostedSheet = showQueueSheetState.value ||
                showMenuSheetState.value ||
                trackContextMenu != null ||
                showAudioInfoState.value ||
                trackInfoDialog != null
            var keepSheetBackdropAlive by remember { mutableStateOf(false) }
            LaunchedEffect(hasFrostedSheet) {
                if (hasFrostedSheet) {
                    keepSheetBackdropAlive = true
                } else {
                    delay(360L)
                    keepSheetBackdropAlive = false
                }
            }

            val homeBackdropState = rememberAuroBackdropState(backgroundColor = Color.Black) {
                navController.underlyingScreen
                currentTrack?.id
                libraryVersion
                isSelectionModeState.value
                activeListState?.firstVisibleItemIndex
                activeListState?.firstVisibleItemScrollOffset
            }
            val sheetBackdropState = rememberAuroBackdropState(backgroundColor = Color.Black) {
                keepSheetBackdropAlive
                sheetState.progress
                showLyricsSheetState.value
                navController.underlyingScreen
                currentTrack?.id
                isPlaying
                activeListState?.firstVisibleItemIndex
                activeListState?.firstVisibleItemScrollOffset
            }

            LaunchedEffect(currentScreen) {
                if (isSelectionModeState.value) {
                    isSelectionModeState.value = false
                    selectedTrackIdsState.clear()
                }
            }

            // Tratamento do Botão Físico/Gestual Voltar do Android
            BackHandler(
                enabled = isSelectionModeState.value || trackContextMenu != null || trackInfoDialog != null ||
                        showSortOrder || showSleepTimer || showMenuSheetState.value ||
                        showQueueSheetState.value ||
                        showAudioInfoState.value || showAboutState.value ||
                        showLyricsSheetState.value || showSavePresetDialogState.value ||
                        deletePlaylistTargetState.value != null || deletePresetTargetState.value != null ||
                        showCreatePlaylistDialogState.value || showCreateAlbumCollectionDialogState.value ||
                        addAlbumToCollectionTargetState.value != null ||
                        editingPlaylistState.value != null || showPlaylistTrackPickerState.value != null ||
                        deletingPlaylistState.value != null ||
                        addToPlaylistDialogTrack.value != null || tracksToAddToPlaylistState.value.isNotEmpty() ||
                        sheetState.isExpanded ||
                        navController.canNavigateUp
            ) {
                when {
                    isSelectionModeState.value -> {
                        isSelectionModeState.value = false
                        selectedTrackIdsState.clear()
                    }
                    showCreatePlaylistDialogState.value -> showCreatePlaylistDialogState.value = false
                    showCreateAlbumCollectionDialogState.value -> showCreateAlbumCollectionDialogState.value = false
                    addAlbumToCollectionTargetState.value != null -> addAlbumToCollectionTargetState.value = null
                    editingPlaylistState.value != null -> editingPlaylistState.value = null
                    showPlaylistTrackPickerState.value != null -> showPlaylistTrackPickerState.value = null
                    deletingPlaylistState.value != null -> deletingPlaylistState.value = null
                    tracksToAddToPlaylistState.value.isNotEmpty() -> tracksToAddToPlaylistState.value = emptyList()
                    showSavePresetDialogState.value -> showSavePresetDialogState.value = false
                    deletePlaylistTargetState.value != null -> deletePlaylistTargetState.value = null
                    deletePresetTargetState.value != null -> deletePresetTargetState.value = null
                    addToPlaylistDialogTrack.value != null -> addToPlaylistDialogTrack.value = null
                    trackInfoDialog != null -> trackInfoDialogState.value = null
                    showAudioInfoState.value -> showAudioInfoState.value = false
                    trackContextMenu != null -> trackContextMenuState.value = null
                    showMenuSheetState.value -> showMenuSheetState.value = false
                    showQueueSheetState.value -> showQueueSheetState.value = false
                    showSortOrder -> showSortOrderState.value = false
                    showSleepTimer -> showSleepTimerState.value = false
                    showAboutState.value -> showAboutState.value = false
                    showLyricsSheetState.value -> showLyricsSheetState.value = false
                    sheetState.isExpanded -> closePlayer()
                    navController.canNavigateUp -> navController.navigateUp()
                }
            }

            if (libraryAccess !is LibraryAccess.Granted) {
                AuroLibraryPermissionScreen(
                    accent = currentAccent,
                    snackbarState = snackbarState,
                    onGrantAccess = {
                        folderPickerLauncher.launch(null)
                    }
                )
            } else {
                lastLifecycleStage = "compose:else_granted"
                val npAlbumMeta = currentTrack?.album?.takeIf { it.isNotBlank() }?.let { albumName ->
                    albumMetaMap[albumName.trim().lowercase()]
                }
                val npCustomAlbumMedia = currentTrack?.album?.takeIf { it.isNotBlank() }?.let { albumName ->
                    customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ALBUM, albumName)]
                }

                AuroDsAppScaffold(
                    accent = currentAccent,
                    dsAlbumAccent = currentDsAccent,
                    isPlaying = isPlaying,
                    pauseGifs = pauseGifs,
                    reduceMotion = reduceMotion,
                    reduceMotionOverride = reduceMotionOverride,
                    sheetState = sheetState,
                    underlyingScreen = navController.underlyingScreen,
                    currentTrack = currentTrack,
                    progressMs = progressMsState.longValue,
                    durationMs = durationMs,
                    isSelectionMode = isSelectionModeState.value,
                    selectedCount = selectedTrackIdsState.size,
                    hasFrostedSheet = keepSheetBackdropAlive,
                    showLyrics = showLyricsSheetState.value,
                    lyricsDragFraction = lyricsDragFraction,
                    homeBackdropState = homeBackdropState,
                    sheetBackdropState = sheetBackdropState,
                    snackbarState = snackbarState,
                    onExitSelection = {
                        isSelectionModeState.value = false
                        selectedTrackIdsState.clear()
                    },
                    onSelectionPlayNext = {
                        val all = libraryRepo.getAllTracks()
                        val tracksToEnqueue = all.filter { selectedTrackIdsState.contains(it.id) }
                        tracksToEnqueue.reversed().forEach { playbackService?.enqueueNext(it) }
                        val count = tracksToEnqueue.size
                        isSelectionModeState.value = false
                        selectedTrackIdsState.clear()
                        snackbarState.show(getString(R.string.selection_added_next, count))
                    },
                    onSelectionAddToQueue = {
                        val all = libraryRepo.getAllTracks()
                        val tracksToEnqueue = all.filter { selectedTrackIdsState.contains(it.id) }
                        tracksToEnqueue.forEach { playbackService?.enqueueEnd(it) }
                        val count = tracksToEnqueue.size
                        isSelectionModeState.value = false
                        selectedTrackIdsState.clear()
                        snackbarState.show(getString(R.string.selection_added_queue, count))
                    },
                    onSelectionAddToPlaylist = {
                        val all = libraryRepo.getAllTracks()
                        val tracksToPlaylist = all.filter { selectedTrackIdsState.contains(it.id) }
                        if (tracksToPlaylist.isNotEmpty()) {
                            tracksToAddToPlaylistState.value = tracksToPlaylist
                        }
                    },
                    onSelectionSelectAll = {
                        val activeTracks = if (currentScreen is NavScreen.Drilldown) drilldownTracks else displayedTracks
                        if (selectedTrackIdsState.size == activeTracks.size && activeTracks.isNotEmpty()) {
                            selectedTrackIdsState.clear()
                        } else {
                            selectedTrackIdsState.clear()
                            selectedTrackIdsState.addAll(activeTracks.map { it.id })
                        }
                    },
                    onPlayPause = { playbackService?.togglePlayPause() },
                    onNext = { playbackService?.playNext() },
                    onPrevious = { playbackService?.playPrevious() },
                    onSeekFraction = { fraction ->
                        val dur = durationMs.coerceAtLeast(1L)
                        val target = (fraction * dur).toLong()
                        playbackService?.seekTo(target)
                        progressMsState.longValue = target
                    },
                    onFavoriteClick = {
                        currentTrack?.let { t ->
                            setTrackRating(t, if (t.rating > 0) 0 else 5)
                        }
                    },
                    onPlayerMenuClick = { showMenuSheetState.value = true },
                    onLyricsClick = { showLyricsSheetState.value = true },
                    onQueueClick = { showQueueSheetState.value = true },
                    onTitleClick = {
                        val albumName = currentTrack?.album?.takeIf { it.isNotBlank() }
                        if (albumName != null) {
                            closePlayer()
                            drillDownGroup(LibraryCategory.ALBUMS, albumName)
                            navController.navigateTo(
                                NavScreen.Drilldown(
                                    category = LibraryCategory.ALBUMS,
                                    title = albumName,
                                    subtitle = getString(R.string.group_subtitle_album)
                                )
                            )
                        }
                    },
                    onArtistClick = {
                        val artistName = currentTrack?.artist
                            ?.let { splitArtists(it).firstOrNull() }
                            ?.takeIf { it.isNotBlank() }
                        if (artistName != null) {
                            closePlayer()
                            navController.navigateTo(NavScreen.ArtistProfile(artistName))
                        }
                    },
                    onHomeClick = { navController.toggleHome() },
                    onSearchClick = { navController.toggleSearch() },
                    onLibraryClick = { navController.toggleLibrary() },
                    artwork = {
                        AlbumArtworkImage(
                            albumName = currentTrack?.album.orEmpty(),
                            customMediaPath = npAlbumMeta?.mediaPath?.takeIf { it.isNotBlank() },
                            isGif = npAlbumMeta?.isGif ?: false,
                            fallbackTrack = currentTrack,
                            mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                            targetSizeDp = 350,
                            preloadedFallbackBitmap = currentCover ?: miniPlayerCover,
                            customMedia = npCustomAlbumMedia,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    lyricsOverlay = {
                        val trackForLyrics = currentTrack
                        if (trackForLyrics != null) {
                            val loadedLyrics by produceState<LyricsManager.Lyrics?>(
                                initialValue = null,
                                key1 = trackForLyrics.id,
                                key2 = trackForLyrics.lrcUri
                            ) {
                                value = withContext(Dispatchers.IO) {
                                    LyricsManager.loadLyrics(this@MainActivity, trackForLyrics)
                                }
                            }
                            val dsLines = remember(loadedLyrics) {
                                loadedLyrics?.lines?.mapIndexed { idx, line ->
                                    AuroDsLyricLine(
                                        id = "${trackForLyrics.id}_${idx}_${line.timeMs}",
                                        timestampMs = line.timeMs,
                                        text = line.text
                                    )
                                }.orEmpty()
                            }
                            val activeLineIndex = remember(loadedLyrics, progressMsState.longValue) {
                                val l = loadedLyrics
                                when {
                                    l == null || l.lines.isEmpty() -> -1
                                    l.isSynced -> LyricsManager.findActiveLineIndex(l, progressMsState.longValue)
                                    else -> 0
                                }
                            }
                            val progressFraction = if (durationMs > 0L) {
                                (progressMsState.longValue.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            AuroDsLyricsScreen(
                                title = trackForLyrics.title,
                                artist = formatArtistsDisplay(trackForLyrics.artist, "Artista desconhecido"),
                                lines = dsLines,
                                activeLineIndex = activeLineIndex,
                                progress = progressFraction,
                                elapsedLabel = formatTimeMs(progressMsState.longValue),
                                durationLabel = formatTimeMs(durationMs),
                                isPlaying = isPlaying,
                                albumAccent = currentDsAccent,
                                animateBackdrop = !reduceMotion,
                                onLineClick = { line ->
                                    if (loadedLyrics?.isSynced == true) {
                                        playbackService?.seekTo(line.timestampMs)
                                        progressMsState.longValue = line.timestampMs
                                    }
                                },
                                onPlayPause = { playbackService?.togglePlayPause() },
                                onClose = { showLyricsSheetState.value = false },
                                onDragDismissFraction = { lyricsDragFraction.floatValue = it },
                                artwork = {
                                    AlbumArtworkImage(
                                        albumName = trackForLyrics.album,
                                        customMediaPath = npAlbumMeta?.mediaPath?.takeIf { it.isNotBlank() },
                                        isGif = npAlbumMeta?.isGif ?: false,
                                        fallbackTrack = trackForLyrics,
                                        mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                                        targetSizeDp = 350,
                                        preloadedFallbackBitmap = currentCover ?: miniPlayerCover,
                                        customMedia = npCustomAlbumMedia,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            )
                        }
                    },
                    screenContent = { activeScreen ->
                        when (activeScreen) {
                            is NavScreen.Home -> {
                                AuroHomeScreen(
                                    currentTrack = currentTrack,
                                    isPlaying = isPlaying,
                                    recentlyPlayed = homeSnapshot.recentlyPlayed,
                                    mostPlayed = homeSnapshot.mostPlayed,
                                    allTracks = homeSnapshot.allTracks,
                                    isLoading = isLoadingLibrary,
                                    loadingCount = loadingTracksCount,
                                    listState = getScrollState("home"),
                                    onTrackClick = { track ->
                                        val all = homeSnapshot.allTracks
                                        val idx = all.indexOfFirst { it.id == track.id }.takeIf { it != -1 } ?: 0
                                        playbackService?.playQueue(all, idx)
                                        openPlayer()
                                    },
                                    onPlayAll = { tracks ->
                                        if (tracks.isNotEmpty()) {
                                            playbackService?.playQueue(tracks, 0)
                                            openPlayer()
                                        }
                                    },
                                    onShuffleAll = { tracks ->
                                        if (tracks.isNotEmpty()) {
                                            playbackService?.queueManager?.setShuffleMode(ShuffleMode.ALL_TRACKS)
                                            shuffleModeState.value = ShuffleMode.ALL_TRACKS
                                            playbackService?.playQueue(tracks.shuffled(), 0)
                                            openPlayer()
                                        }
                                    },
                                    onResumePlayback = {
                                        if (currentTrack != null) {
                                            if (!isPlaying) playbackService?.play()
                                        } else {
                                            val all = homeSnapshot.allTracks
                                            if (all.isNotEmpty()) playbackService?.playQueue(all, 0)
                                        }
                                    },
                                    onOpenNowPlaying = { openPlayer() },
                                    onOpenSettings = { navController.navigateTo(NavScreen.Settings) },
                                    onOpenEqualizer = { navController.navigateTo(NavScreen.Equalizer) },
                                    onOpenLibrary = { navController.toggleLibrary() },
                                    onOpenMostPlayed = {
                                        navController.navigateTo(NavScreen.MostPlayed)
                                    },
                                    onOpenFavorites = {
                                        val title = getString(R.string.home_mix_favorites)
                                        drillDownGroup(LibraryCategory.TOP_RATED, title)
                                        navController.navigateTo(
                                            NavScreen.Drilldown(
                                                category = LibraryCategory.TOP_RATED,
                                                title = title,
                                                subtitle = getString(R.string.group_subtitle_smart_playlist)
                                            )
                                        )
                                    },
                                    onArtistClick = { artistName ->
                                        navController.navigateTo(NavScreen.ArtistProfile(artistName))
                                    },
                                    playlists = homeSnapshot.playlists,
                                    artistMediaMap = artistMediaMap,
                                    albumMetaMap = albumMetaMap,
                                    albumMediaVersion = albumMediaVersion,
                                    customMediaMap = customMediaMap,
                                    customMediaVersion = customMediaVersion,
                                    pauseGifs = pauseGifs,
                                    onTogglePauseGifs = { enabled ->
                                        pauseGifs = enabled
                                        preferencesManager.setPauseGifsEnabled(enabled)
                                    },
                                    albumCollections = homeSnapshot.albumCollections,
                                    albumCoverMap = homeSnapshot.albumCoverMap,
                                    onAlbumCollectionClick = { colId ->
                                        navController.navigateTo(NavScreen.AlbumCollectionDetail(colId))
                                    },
                                    onCreateAlbumCollection = {
                                        showCreateAlbumCollectionDialogState.value = true
                                    },
                                    homeSectionOrder = homeSectionOrder,
                                    hiddenHomeSections = hiddenHomeSections,
                                    onSaveHomeSectionOrder = { newOrder ->
                                        homeSectionOrder = newOrder
                                        preferencesManager.saveHomeSectionOrder(newOrder)
                                    },
                                    onSaveHiddenHomeSections = { newHidden ->
                                        hiddenHomeSections = newHidden
                                        preferencesManager.saveHiddenHomeSections(newHidden)
                                    },
                                    onResetHomeSections = {
                                        val defaults = HomeSectionId.entries
                                        homeSectionOrder = defaults
                                        hiddenHomeSections = emptySet()
                                        preferencesManager.saveHomeSectionOrder(defaults)
                                        preferencesManager.saveHiddenHomeSections(emptySet())
                                    },
                                    onAlbumClick = { albumName ->
                                        drillDownGroup(LibraryCategory.ALBUMS, albumName)
                                        navController.navigateTo(
                                            NavScreen.Drilldown(
                                                category = LibraryCategory.ALBUMS,
                                                title = albumName,
                                                subtitle = getString(R.string.group_subtitle_album)
                                            )
                                        )
                                    },
                                    onAlbumPlay = { album ->
                                        val tracks = libraryRepo.getTracksForAlbum(album, currentSortModeState.value)
                                        if (tracks.isNotEmpty()) {
                                            playbackService?.playQueue(tracks, 0)
                                            openPlayer()
                                        }
                                    },
                                    onPlaylistClick = { name ->
                                        drillDownGroup(LibraryCategory.PLAYLISTS, name)
                                        navController.navigateTo(
                                            NavScreen.Drilldown(
                                                category = LibraryCategory.PLAYLISTS,
                                                title = name,
                                                subtitle = getString(R.string.group_subtitle_playlist)
                                            )
                                        )
                                    },
                                    onCreatePlaylist = { showCreatePlaylistDialogState.value = true },
                                    onTrackMenuClick = { track -> trackContextMenuState.value = track },
                                    onTrackSwipeQueue = swipeToQueue,
                                    onTrackSwipeFavorite = swipeToFavorite,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.LibraryRoot -> {
                                val all = homeSnapshot.allTracks
                                val pinnedKeys = preferencesManager.getPinnedGroups()
                                val pinnedItems = displayedGroups.filter { pinnedKeys.contains(it.title) }
                                AuroLibraryRootScreen(
                                    totalTracksCount = totalTracksCount,
                                    isLoading = isLoadingLibrary,
                                    loadingCount = loadingTracksCount,
                                    categoryCounts = homeSnapshot.categoryCounts,
                                    listState = getScrollState("library_root"),
                                    pinnedGroups = pinnedKeys,
                                    pinnedItems = pinnedItems,
                                    recentLibraryItems = homeSnapshot.recentLibraryItems,
                                    customMediaMap = customMediaMap,
                                    customMediaVersion = customMediaVersion,
                                    coverTrackFinder = { group -> all.firstOrNull { it.album.equals(group.title, ignoreCase = true) || it.artist.equals(group.title, ignoreCase = true) } },
                                    onShuffleAll = {
                                        val tracks = homeSnapshot.allTracks
                                        if (tracks.isNotEmpty()) {
                                            shuffleModeState.value = ShuffleMode.ALL_TRACKS
                                            playbackService?.playQueue(tracks.shuffled(), 0)
                                        }
                                    },
                                    onResumePlayback = {
                                        if (currentTrack != null) {
                                            if (!isPlaying) playbackService?.play()
                                        } else {
                                            val tracks = homeSnapshot.allTracks
                                            if (tracks.isNotEmpty()) playbackService?.playQueue(tracks, 0)
                                        }
                                    },
                                    onSelectCategory = { cat ->
                                        if (cat == LibraryCategory.MOST_PLAYED) {
                                            navController.navigateTo(NavScreen.MostPlayed)
                                        } else {
                                            selectCategory(cat)
                                            navController.navigateTo(NavScreen.CategoryList(cat))
                                        }
                                    },
                                    onGroupClick = { group ->
                                        drillDownGroup(LibraryCategory.ALBUMS, group.title)
                                        navController.navigateTo(
                                            NavScreen.Drilldown(
                                                category = LibraryCategory.ALBUMS,
                                                title = group.title,
                                                subtitle = group.subtitle
                                            )
                                        )
                                    },
                                    onRecentItemClick = { item ->
                                        when (item) {
                                            is RecentLibraryItem.AlbumItem -> {
                                                drillDownGroup(LibraryCategory.ALBUMS, item.albumName)
                                                navController.navigateTo(
                                                    NavScreen.Drilldown(
                                                        category = LibraryCategory.ALBUMS,
                                                        title = item.albumName,
                                                        subtitle = item.subtitle.ifBlank { getString(R.string.group_subtitle_album) }
                                                    )
                                                )
                                            }
                                            is RecentLibraryItem.SingleTrackItem -> {
                                                val allTracksList = homeSnapshot.allTracks
                                                val idx = allTracksList.indexOfFirst { it.id == item.track.id }.takeIf { it != -1 } ?: 0
                                                playbackService?.playQueue(allTracksList, idx)
                                                openPlayer()
                                            }
                                            is RecentLibraryItem.PlaylistItem -> {
                                                drillDownGroup(LibraryCategory.PLAYLISTS, item.playlist.name)
                                                navController.navigateTo(
                                                    NavScreen.Drilldown(
                                                        category = LibraryCategory.PLAYLISTS,
                                                        title = item.playlist.name,
                                                        subtitle = getString(R.string.group_subtitle_playlist)
                                                    )
                                                )
                                            }
                                        }
                                    },
                                    onTrackClick = { track ->
                                        val tracks = homeSnapshot.allTracks
                                        val idx = tracks.indexOfFirst { it.id == track.id }.takeIf { it != -1 } ?: 0
                                        playbackService?.playQueue(tracks, idx)
                                        openPlayer()
                                    },
                                    onSortClick = { showSortOrderState.value = true },
                                    onRescanClick = { loadLibrary() },
                                    onSettingsClick = { navController.navigateTo(NavScreen.Settings) },
                                    selectedFolderName = preferencesManager.getSelectedMusicFolderName(),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.CategoryList -> {
                                when (activeScreen.category) {
                                    LibraryCategory.QUEUE -> {
                                        AuroQueueScreen(
                                            priorityTracks = priorityQueueState.value,
                                            regularTracks = regularQueueState.value,
                                            currentTrackId = currentTrack?.id ?: -1L,
                                            errorTrackIds = errorTrackIds.toSet(),
                                            listState = getScrollState("queue"),
                                            onBackClick = { navController.navigateUp() },
                                            onTrackClick = { _, index, isPriority ->
                                                if (isPriority) {
                                                    playbackService?.skipToPriorityIndex(index)
                                                } else {
                                                    playbackService?.skipToQueueIndex(index)
                                                }
                                                openPlayer()
                                            },
                                            onRemoveTrack = { track ->
                                                playbackService?.removeTrackFromQueue(track.id)
                                                playbackService?.let { s ->
                                                    priorityQueueState.value = s.queueManager.getPriorityQueue()
                                                    regularQueueState.value = s.queueManager.getTracks()
                                                }
                                                renderCurrentCategory()
                                            },
                                            onClearQueue = {
                                                playbackService?.clearPriorityQueue()
                                                playbackService?.let { s ->
                                                    priorityQueueState.value = s.queueManager.getPriorityQueue()
                                                    regularQueueState.value = s.queueManager.getTracks()
                                                }
                                                renderCurrentCategory()
                                                snackbarState.show(getString(R.string.snackbar_queue_cleared))
                                            },
                                            onShuffleQueue = {
                                                playbackService?.shuffleCurrentQueue()
                                                playbackService?.let { s ->
                                                    priorityQueueState.value = s.queueManager.getPriorityQueue()
                                                    regularQueueState.value = s.queueManager.getTracks()
                                                }
                                                renderCurrentCategory()
                                                snackbarState.show(getString(R.string.snackbar_queue_shuffled))
                                            },
                                            onMoveItem = { section, from, to ->
                                                playbackService?.moveQueueItem(section, from, to)
                                                playbackService?.let { s ->
                                                    priorityQueueState.value = s.queueManager.getPriorityQueue()
                                                    regularQueueState.value = s.queueManager.getTracks()
                                                }
                                                renderCurrentCategory()
                                            },
                                            showSnackbar = { msg, action, onAction ->
                                                snackbarState.show(msg, action, onAction)
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    LibraryCategory.YEARS -> {
                                        AuroYearsScreen(
                                            currentPlayingId = currentTrack?.id ?: -1L,
                                            sortMode = currentSortModeState.value,
                                            dataVersion = libraryVersion,
                                            onBackClick = { navController.navigateUp() },
                                            onSortClick = { showSortOrderState.value = true },
                                            onTrackClick = { tracks, position ->
                                                if (tracks.isNotEmpty()) {
                                                    playbackService?.playQueue(tracks, position)
                                                    openPlayer()
                                                }
                                            },
                                            onTrackLongClick = { track ->
                                                trackContextMenuState.value = track
                                            },
                                            onTrackMenuClick = { track ->
                                                trackContextMenuState.value = track
                                            },
                                            onPlayAll = { tracks ->
                                                if (tracks.isNotEmpty()) {
                                                    playbackService?.playQueue(tracks, 0)
                                                    openPlayer()
                                                }
                                            },
                                            onShuffleAll = { tracks ->
                                                if (tracks.isNotEmpty()) {
                                                    playbackService?.queueManager?.setShuffleMode(ShuffleMode.ALL_TRACKS)
                                                    shuffleModeState.value = ShuffleMode.ALL_TRACKS
                                                    playbackService?.playQueue(tracks.shuffled(), 0)
                                                    openPlayer()
                                                }
                                            },
                                            errorTrackIds = errorTrackIds.toSet(),
                                            isSelectionMode = isSelectionModeState.value,
                                            selectedTrackIds = selectedTrackIdsState.toSet(),
                                            onToggleSelectTrack = { track ->
                                                if (selectedTrackIdsState.contains(track.id)) {
                                                    selectedTrackIdsState.remove(track.id)
                                                } else {
                                                    selectedTrackIdsState.add(track.id)
                                                }
                                            },
                                            showFileFormat = preferencesManager.isShowFileFormatEnabled(),
                                            listState = getScrollState("category_YEARS"),
                                            libraryRepository = libraryRepo,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    else -> {
                                        val albumCoverMap = homeSnapshot.albumCoverMap
                                        AuroCategoryListScreen(
                                            category = activeScreen.category,
                                            listState = getScrollState("category_${activeScreen.category.name}"),
                                            displayedTracks = displayedTracks,
                                            displayedGroups = displayedGroups,
                                            currentPlayingId = currentTrack?.id ?: -1L,
                                            errorTrackIds = errorTrackIds.toSet(),
                                            isSelectionMode = isSelectionModeState.value,
                                            selectedTrackIds = selectedTrackIdsState.toSet(),
                                            onToggleSelectTrack = { track ->
                                                if (selectedTrackIdsState.contains(track.id)) {
                                                    selectedTrackIdsState.remove(track.id)
                                                } else {
                                                    selectedTrackIdsState.add(track.id)
                                                }
                                            },
                                            showFileFormat = preferencesManager.isShowFileFormatEnabled(),
                                            albumMetaMap = albumMetaMap,
                                            albumMediaVersion = albumMediaVersion,
                                            customMediaMap = customMediaMap,
                                            customMediaVersion = customMediaVersion,
                                            coverTrackFinder = { group -> albumCoverMap[group.title.lowercase()] },
                                            onBackClick = { navController.navigateUp() },
                                            onTrackClick = { _, position ->
                                                playbackService?.playQueue(displayedTracks, position)
                                                openPlayer()
                                            },
                                            onPlayTracksList = { tracks, position ->
                                                if (tracks.isNotEmpty()) {
                                                    playbackService?.playQueue(tracks, position)
                                                    openPlayer()
                                                }
                                            },
                                            onShuffleTracksList = { tracks ->
                                                if (tracks.isNotEmpty()) {
                                                    playbackService?.queueManager?.setShuffleMode(ShuffleMode.ALL_TRACKS)
                                                    shuffleModeState.value = ShuffleMode.ALL_TRACKS
                                                    playbackService?.playQueue(tracks.shuffled(), 0)
                                                    openPlayer()
                                                }
                                            },
                                            onTrackLongClick = { track ->
                                                trackContextMenuState.value = track
                                            },
                                            onTrackMenuClick = { track ->
                                                trackContextMenuState.value = track
                                            },
                                            onGroupClick = { group ->
                                                if (activeScreen.category == LibraryCategory.ARTISTS || activeScreen.category == LibraryCategory.ALBUM_ARTISTS) {
                                                    navController.navigateTo(NavScreen.ArtistProfile(group.title))
                                                } else {
                                                    drillDownGroup(activeScreen.category, group.title)
                                                    navController.navigateTo(
                                                        NavScreen.Drilldown(
                                                            category = activeScreen.category,
                                                            title = group.title,
                                                            subtitle = group.subtitle
                                                        )
                                                    )
                                                }
                                            },
                                            onGroupLongClick = { group ->
                                                if (activeScreen.category == LibraryCategory.PLAYLISTS) {
                                                    deletePlaylistTargetState.value = group
                                                }
                                            },
                                            onPlayAll = {
                                                if (displayedTracks.isNotEmpty()) {
                                                    playbackService?.playQueue(displayedTracks, 0)
                                                    openPlayer()
                                                }
                                            },
                                            onShuffleAll = {
                                                if (displayedTracks.isNotEmpty()) {
                                                    playbackService?.queueManager?.setShuffleMode(ShuffleMode.ALL_TRACKS)
                                                    shuffleModeState.value = ShuffleMode.ALL_TRACKS
                                                    playbackService?.playQueue(displayedTracks.shuffled(), 0)
                                                    openPlayer()
                                                }
                                            },
                                            onCreatePlaylist = {
                                                showCreatePlaylistDialogState.value = true
                                            },
                                            onSortClick = { showSortOrderState.value = true },
                                            onTrackSwipeQueue = swipeToQueue,
                                            onTrackSwipeFavorite = swipeToFavorite,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            is NavScreen.Drilldown -> {
                                val plVersion = playlistsVersionState.intValue
                                val groupKey = "${activeScreen.category.name}_${activeScreen.title}"
                                val isPinned = preferencesManager.isGroupPinned(groupKey)
                                val currentPlaylist = if (activeScreen.category == LibraryCategory.PLAYLISTS) {
                                    remember(plVersion, activeScreen.title) {
                                        libraryRepo.getUserPlaylists().firstOrNull { it.name.equals(activeScreen.title, ignoreCase = true) }
                                    }
                                } else null
                                val drilldownCustomMedia = when (activeScreen.category) {
                                    LibraryCategory.ALBUMS -> customMediaMap[
                                        MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ALBUM, activeScreen.title)
                                    ]
                                    LibraryCategory.PLAYLISTS -> currentPlaylist?.let {
                                        customMediaMap[
                                            MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_PLAYLIST, it.id.toString())
                                        ]
                                    }
                                    else -> null
                                }
                                AuroDrilldownScreen(
                                    category = activeScreen.category,
                                    groupTitle = activeScreen.title,
                                    listState = getScrollState("drilldown_$groupKey"),
                                    tracks = drilldownTracks,
                                    currentPlayingId = currentTrack?.id ?: -1L,
                                    errorTrackIds = errorTrackIds.toSet(),
                                    isSelectionMode = isSelectionModeState.value,
                                    selectedTrackIds = selectedTrackIdsState.toSet(),
                                    isPinned = isPinned,
                                    playlistCoverPath = currentPlaylist?.coverPath,
                                    albumMeta = if (activeScreen.category == LibraryCategory.ALBUMS) {
                                        albumMetaMap[activeScreen.title.trim().lowercase()]
                                    } else null,
                                    albumMediaVersion = albumMediaVersion,
                                    customMedia = drilldownCustomMedia,
                                    customMediaVersion = customMediaVersion,
                                    onCustomizeMedia = when {
                                        activeScreen.category == LibraryCategory.ALBUMS -> {
                                            {
                                                mediaEditorTargetState.value = Triple(
                                                    MusicDatabase.ENTITY_ALBUM,
                                                    activeScreen.title,
                                                    activeScreen.title
                                                )
                                            }
                                        }
                                        activeScreen.category == LibraryCategory.PLAYLISTS && currentPlaylist != null -> {
                                            {
                                                mediaEditorTargetState.value = Triple(
                                                    MusicDatabase.ENTITY_PLAYLIST,
                                                    currentPlaylist.id.toString(),
                                                    currentPlaylist.name
                                                )
                                            }
                                        }
                                        else -> null
                                    },
                                    onChangeAlbumCover = if (activeScreen.category == LibraryCategory.ALBUMS) {
                                        {
                                            targetAlbumForMediaState.value = activeScreen.title
                                            pickAlbumMediaLauncher.launch("image/*")
                                        }
                                    } else null,
                                    onRemoveAlbumCover = if (activeScreen.category == LibraryCategory.ALBUMS) {
                                        { removeAlbumMedia(activeScreen.title) }
                                    } else null,
                                    onSaveAlbumNotes = if (activeScreen.category == LibraryCategory.ALBUMS) {
                                        { notes ->
                                            val albumTitle = activeScreen.title
                                            lifecycleScope.launch(Dispatchers.IO) {
                                                libraryRepo.setAlbumNotes(albumTitle, notes)
                                                withContext(Dispatchers.Main) {
                                                    albumMediaVersionState.intValue++
                                                    AuroHaptics.confirm(window.decorView)
                                                    snackbarState.show(text = getString(R.string.album_notes_saved))
                                                }
                                            }
                                        }
                                    } else null,
                                    onAddAlbumToCollection = if (activeScreen.category == LibraryCategory.ALBUMS) {
                                        { addAlbumToCollectionTargetState.value = activeScreen.title }
                                    } else null,
                                    onAddTracksToPlaylist = if (activeScreen.category == LibraryCategory.PLAYLISTS && currentPlaylist != null) {
                                        { showPlaylistTrackPickerState.value = currentPlaylist }
                                    } else null,
                                    onEditPlaylist = if (activeScreen.category == LibraryCategory.PLAYLISTS && currentPlaylist != null) {
                                        { editingPlaylistState.value = currentPlaylist }
                                    } else null,
                                    onDeletePlaylist = if (activeScreen.category == LibraryCategory.PLAYLISTS && currentPlaylist != null) {
                                        { deletingPlaylistState.value = currentPlaylist }
                                    } else null,
                                    onTogglePin = {
                                        preferencesManager.togglePinnedGroup(groupKey)
                                    },
                                    onToggleSelectTrack = { track ->
                                        if (selectedTrackIdsState.contains(track.id)) {
                                            selectedTrackIdsState.remove(track.id)
                                        } else {
                                            selectedTrackIdsState.add(track.id)
                                        }
                                    },
                                    showFileFormat = preferencesManager.isShowFileFormatEnabled(),
                                    onBackToCategoryList = { navController.navigateUp() },
                                    onBackToLibraryRoot = { navController.resetToLibraryRoot() },
                                    onPlayAll = {
                                        if (drilldownTracks.isNotEmpty()) {
                                            playbackService?.playQueue(drilldownTracks, 0)
                                            openPlayer()
                                        }
                                    },
                                    onShuffleAll = {
                                        if (drilldownTracks.isNotEmpty()) {
                                            playbackService?.queueManager?.setShuffleMode(ShuffleMode.ALL_TRACKS)
                                            shuffleModeState.value = ShuffleMode.ALL_TRACKS
                                            playbackService?.playQueue(drilldownTracks.shuffled(), 0)
                                            openPlayer()
                                        }
                                    },
                                    onTrackClick = { _, position ->
                                        playbackService?.playQueue(drilldownTracks, position)
                                        openPlayer()
                                    },
                                    onTrackLongClick = { track ->
                                        trackContextMenuState.value = track
                                    },
                                    onTrackMenuClick = { track ->
                                        trackContextMenuState.value = track
                                    },
                                    onArtistClick = { rawArtist ->
                                        splitArtists(rawArtist).firstOrNull()?.takeIf { it.isNotBlank() }?.let {
                                            navController.navigateTo(NavScreen.ArtistProfile(it))
                                        }
                                    },
                                    onTrackSwipeQueue = swipeToQueue,
                                    onTrackSwipeFavorite = swipeToFavorite,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.ArtistProfile -> {
                                val artistName = activeScreen.artistName
                                val isPinned = preferencesManager.isGroupPinned("ARTISTS_$artistName")
                                val artistMedia = artistMediaMap[artistName.trim().lowercase()]
                                val artistStyle = artistStyleMap[artistName.trim().lowercase()]
                                val artistCustomMedia = customMediaMap[
                                    MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ARTIST, artistName)
                                ]
                                AuroArtistScreen(
                                    artistName = artistName,
                                    onBack = { navController.navigateUp() },
                                    onNavigateToTracks = { navController.navigateTo(NavScreen.ArtistTracks(artistName)) },
                                    onNavigateToDiscography = { navController.navigateTo(NavScreen.ArtistDiscography(artistName)) },
                                    onAlbumClick = { albumName ->
                                        drillDownGroup(LibraryCategory.ALBUMS, albumName)
                                        navController.navigateTo(
                                            NavScreen.Drilldown(
                                                category = LibraryCategory.ALBUMS,
                                                title = albumName,
                                                subtitle = getString(R.string.group_subtitle_album)
                                            )
                                        )
                                    },
                                    onTrackClick = { clickedTrack, _ ->
                                        val artistTracks = libraryRepo.getTracksForArtist(artistName)
                                            .sortedByDescending { it.playCount }
                                        if (artistTracks.isNotEmpty()) {
                                            val idx = artistTracks.indexOfFirst { it.id == clickedTrack.id }.coerceAtLeast(0)
                                            playbackService?.playQueue(artistTracks, idx)
                                            openPlayer()
                                        }
                                    },
                                    onTrackLongClick = { track ->
                                        trackContextMenuState.value = track
                                    },
                                    onTrackMenuClick = { track ->
                                        trackContextMenuState.value = track
                                    },
                                    onPlayAll = {
                                        val artistTracks = libraryRepo.getTracksForArtist(artistName)
                                            .sortedByDescending { it.playCount }
                                        if (artistTracks.isNotEmpty()) {
                                            playbackService?.playQueue(artistTracks, 0)
                                            openPlayer()
                                        }
                                    },
                                    onShuffleAll = {
                                        val artistTracks = libraryRepo.getTracksForArtist(artistName)
                                            .sortedByDescending { it.playCount }
                                        if (artistTracks.isNotEmpty()) {
                                            playbackService?.queueManager?.setShuffleMode(ShuffleMode.ALL_TRACKS)
                                            shuffleModeState.value = ShuffleMode.ALL_TRACKS
                                            playbackService?.playQueue(artistTracks.shuffled(), 0)
                                            openPlayer()
                                        }
                                    },
                                    currentPlayingId = currentTrack?.id ?: -1L,
                                    isPinned = isPinned,
                                    onTogglePin = {
                                        preferencesManager.togglePinnedGroup("ARTISTS_$artistName")
                                    },
                                    onChangeMedia = {
                                        mediaEditorTargetState.value = Triple(
                                            MusicDatabase.ENTITY_ARTIST,
                                            artistName,
                                            artistName
                                        )
                                    },
                                    onRemoveMedia = {
                                        removeArtistMedia(artistName)
                                    },
                                    customMediaPath = artistMedia?.first,
                                    isGif = artistMedia?.second ?: false,
                                    artistMediaVersion = artistMediaVersion,
                                    customMedia = artistCustomMedia,
                                    customMediaMap = customMediaMap,
                                    customMediaVersion = customMediaVersion,
                                    artistStyle = artistStyle,
                                    artistStyleVersion = artistStyleVersion,
                                    onUpdateArtistFont = { fontId ->
                                        lifecycleScope.launch(Dispatchers.IO) {
                                            libraryRepo.upsertArtistStyle(artistName, fontId = fontId)
                                            withContext(Dispatchers.Main) {
                                                artistStyleVersionState.intValue++
                                            }
                                        }
                                    },
                                    onPickArtistLogo = {
                                        targetArtistForLogoState.value = artistName
                                        pickArtistLogoLauncher.launch("image/*")
                                    },
                                    onRemoveArtistLogo = {
                                        removeArtistLogo(artistName)
                                    },
                                    onUpdateArtistColorMode = { mode, customArgb ->
                                        lifecycleScope.launch(Dispatchers.IO) {
                                            libraryRepo.upsertArtistStyle(
                                                artistName,
                                                colorMode = mode,
                                                customColorArgb = customArgb
                                            )
                                            withContext(Dispatchers.Main) {
                                                artistStyleVersionState.intValue++
                                            }
                                        }
                                    },
                                    libraryVersion = libraryVersion,
                                    albumMetaMap = albumMetaMap,
                                    albumMediaVersion = albumMediaVersion,
                                    errorTrackIds = errorTrackIds.toSet(),
                                    showFileFormat = preferencesManager.isShowFileFormatEnabled(),
                                    libraryRepository = libraryRepo,
                                    onTrackSwipeQueue = swipeToQueue,
                                    onTrackSwipeFavorite = swipeToFavorite,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.ArtistTracks -> {
                                val artistName = activeScreen.artistName
                                AuroArtistTracksScreen(
                                    artistName = artistName,
                                    onBack = { navController.navigateUp() },
                                    onTrackClick = { track, position ->
                                        val tracks = libraryRepo.getPrimaryTracksForArtist(artistName, SortMode.TITLE_ASC)
                                        val all = if (tracks.any { it.id == track.id }) tracks else (tracks + libraryRepo.getFeatTracksForArtist(artistName, SortMode.TITLE_ASC)).sortedBy { it.title.lowercase() }
                                        val idx = all.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                        playbackService?.playQueue(all, idx)
                                        openPlayer()
                                    },
                                    onTrackLongClick = { track ->
                                        trackContextMenuState.value = track
                                    },
                                    onTrackMenuClick = { track ->
                                        trackContextMenuState.value = track
                                    },
                                    onPlayAll = { tracks ->
                                        if (tracks.isNotEmpty()) {
                                            playbackService?.playQueue(tracks, 0)
                                            openPlayer()
                                        }
                                    },
                                    onShuffleAll = { tracks ->
                                        if (tracks.isNotEmpty()) {
                                            playbackService?.queueManager?.setShuffleMode(ShuffleMode.ALL_TRACKS)
                                            shuffleModeState.value = ShuffleMode.ALL_TRACKS
                                            playbackService?.playQueue(tracks.shuffled(), 0)
                                            openPlayer()
                                        }
                                    },
                                    currentPlayingId = currentTrack?.id ?: -1L,
                                    libraryVersion = libraryVersion,
                                    errorTrackIds = errorTrackIds.toSet(),
                                    showFileFormat = preferencesManager.isShowFileFormatEnabled(),
                                    libraryRepository = libraryRepo,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.ArtistDiscography -> {
                                val artistName = activeScreen.artistName
                                AuroArtistDiscographyScreen(
                                    artistName = artistName,
                                    onBack = { navController.navigateUp() },
                                    onAlbumClick = { albumName ->
                                        drillDownGroup(LibraryCategory.ALBUMS, albumName)
                                        navController.navigateTo(
                                            NavScreen.Drilldown(
                                                category = LibraryCategory.ALBUMS,
                                                title = albumName,
                                                subtitle = getString(R.string.group_subtitle_album)
                                            )
                                        )
                                    },
                                    libraryVersion = libraryVersion,
                                    albumMetaMap = albumMetaMap,
                                    albumMediaVersion = albumMediaVersion,
                                    customMediaMap = customMediaMap,
                                    customMediaVersion = customMediaVersion,
                                    libraryRepository = libraryRepo,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.NowPlaying -> Unit

                            is NavScreen.Equalizer -> {
                                AuroEqualizerScreen(
                                    listState = getScrollState("equalizer"),
                                    eqEnabled = eqEnabled,
                                    onToggleEq = { enabled ->
                                        eqEnabledState.value = enabled
                                        playbackService?.setEqualizerEnabled(enabled)
                                        preferencesManager.saveEqualizerEnabled(enabled)
                                    },
                                    toneEnabled = toneEnabled,
                                    onToggleTone = { enabled ->
                                        toneEnabledState.value = enabled
                                        playbackService?.setToneEnabled(enabled)
                                        preferencesManager.saveToneEnabled(enabled)
                                    },
                                    preampDb = preampDb,
                                    onPreampChange = { db ->
                                        preampDbState.floatValue = db
                                        playbackService?.setPreamp(db)
                                        preferencesManager.savePreamp(db)
                                    },
                                    bassDb = bassDb,
                                    onBassChange = { db ->
                                        bassDbState.floatValue = db
                                        playbackService?.setBass(db)
                                        preferencesManager.saveBass(db)
                                        if (!toneEnabled) {
                                            toneEnabledState.value = true
                                            playbackService?.setToneEnabled(true)
                                            preferencesManager.saveToneEnabled(true)
                                        }
                                    },
                                    trebleDb = trebleDb,
                                    onTrebleChange = { db ->
                                        trebleDbState.floatValue = db
                                        playbackService?.setTreble(db)
                                        preferencesManager.saveTreble(db)
                                        if (!toneEnabled) {
                                            toneEnabledState.value = true
                                            playbackService?.setToneEnabled(true)
                                            preferencesManager.saveToneEnabled(true)
                                        }
                                    },
                                    balance = balance,
                                    onBalanceChange = { bal ->
                                        balanceState.floatValue = bal
                                        playbackService?.setBalance(bal)
                                    },
                                    isMono = isMono,
                                    onToggleMono = { mono ->
                                        isMonoState.value = mono
                                        playbackService?.setMono(mono)
                                    },
                                    bandGains = bandGainsState,
                                    onBandGainChange = { band, db ->
                                        if (band in bandGainsState.indices) {
                                            bandGainsState[band] = db
                                        }
                                        playbackService?.setEqualizerBand(band, db)
                                        preferencesManager.saveEqualizerBand(band, db)
                                    },
                                    activePresetName = activePresetName,
                                    presets = presetsList,
                                    onSelectPreset = { preset -> applyFullPreset(preset) },
                                    onResetEq = { resetEqualizerToFlat() },
                                    onSavePreset = { showSavePresetDialogState.value = true },
                                    onDeletePreset = { preset -> deletePresetTargetState.value = preset },
                                    onClose = { navController.navigateUp() },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.Search -> {
                                AuroSearchScreen(
                                    listState = getScrollState("search"),
                                    searchQuery = searchQuery,
                                    onQueryChange = { q -> onSearchQueryChange(q) },
                                    allTracks = homeSnapshot.allTracks,
                                    currentPlayingId = currentTrack?.id ?: -1L,
                                    preferencesManager = preferencesManager,
                                    errorTrackIds = errorTrackIds.toSet(),
                                    onTrackClick = { track, position ->
                                        val all = homeSnapshot.allTracks
                                        val idx = all.indexOfFirst { it.id == track.id }.takeIf { it != -1 } ?: position
                                        playbackService?.playQueue(all, idx)
                                        openPlayer()
                                    },
                                    onTrackMenuClick = { track ->
                                        trackContextMenuState.value = track
                                    },
                                    onTrackLongClick = { track ->
                                        trackContextMenuState.value = track
                                    },
                                    onAlbumClick = { albumName ->
                                        drillDownGroup(LibraryCategory.ALBUMS, albumName)
                                        navController.navigateTo(
                                            NavScreen.Drilldown(
                                                category = LibraryCategory.ALBUMS,
                                                title = albumName,
                                                subtitle = getString(R.string.group_subtitle_album)
                                            )
                                        )
                                    },
                                    onArtistClick = { artistName ->
                                        navController.navigateTo(NavScreen.ArtistProfile(artistName))
                                    },
                                    onClose = { navController.navigateUp() },
                                    onTrackSwipeQueue = swipeToQueue,
                                    onTrackSwipeFavorite = swipeToFavorite,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.Queue -> {
                                AuroQueueScreen(
                                    priorityTracks = priorityQueueState.value,
                                    regularTracks = regularQueueState.value,
                                    currentTrackId = currentTrack?.id ?: -1L,
                                    errorTrackIds = errorTrackIds.toSet(),
                                    listState = getScrollState("queue"),
                                    onBackClick = { navController.navigateUp() },
                                    onTrackClick = { _, index, isPriority ->
                                        if (isPriority) {
                                            playbackService?.skipToPriorityIndex(index)
                                        } else {
                                            playbackService?.skipToQueueIndex(index)
                                        }
                                        openPlayer()
                                    },
                                    onRemoveTrack = { track ->
                                        playbackService?.removeTrackFromQueue(track.id)
                                        playbackService?.let { s ->
                                            priorityQueueState.value = s.queueManager.getPriorityQueue()
                                            regularQueueState.value = s.queueManager.getTracks()
                                        }
                                        renderCurrentCategory()
                                    },
                                    onClearQueue = {
                                        playbackService?.clearPriorityQueue()
                                        playbackService?.let { s ->
                                            priorityQueueState.value = s.queueManager.getPriorityQueue()
                                            regularQueueState.value = s.queueManager.getTracks()
                                        }
                                        renderCurrentCategory()
                                        snackbarState.show(getString(R.string.snackbar_queue_cleared))
                                    },
                                    onShuffleQueue = {
                                        playbackService?.shuffleCurrentQueue()
                                        playbackService?.let { s ->
                                            priorityQueueState.value = s.queueManager.getPriorityQueue()
                                            regularQueueState.value = s.queueManager.getTracks()
                                        }
                                        renderCurrentCategory()
                                        snackbarState.show(getString(R.string.snackbar_queue_shuffled))
                                    },
                                    onMoveItem = { section, from, to ->
                                        playbackService?.moveQueueItem(section, from, to)
                                        playbackService?.let { s ->
                                            priorityQueueState.value = s.queueManager.getPriorityQueue()
                                            regularQueueState.value = s.queueManager.getTracks()
                                        }
                                        renderCurrentCategory()
                                    },
                                    showSnackbar = { msg, action, onAction ->
                                        snackbarState.show(msg, action, onAction)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.Settings -> {
                                AuroSettingsScreen(
                                    preferencesManager = preferencesManager,
                                    onBackClick = { navController.navigateUp() },
                                    onRescanLibrary = {
                                        loadLibrary()
                                        snackbarState.show(getString(R.string.snackbar_library_updated))
                                    },
                                    selectedFolders = selectedFoldersState.value,
                                    onAddMusicFolder = {
                                        folderPickerLauncher.launch(null)
                                    },
                                    onRemoveMusicFolder = { uriStr ->
                                        removeMusicFolder(uriStr)
                                    },
                                    onSelectMusicFolder = {
                                        folderPickerLauncher.launch(null)
                                    },
                                    onClearMusicFolder = {
                                        preferencesManager.clearSelectedMusicFolder()
                                        selectedFoldersState.value = emptyList()
                                        libraryAccessState.value = evaluateLibraryAccess()
                                        loadLibrary()
                                        snackbarState.show(getString(R.string.snackbar_folder_cleared))
                                    },
                                    pauseGifs = pauseGifs,
                                    onPauseGifsChanged = { enabled ->
                                        pauseGifs = enabled
                                    },
                                    backupState = backupOperationState.value,
                                    onExportBackup = { targetUri ->
                                        if (backupOperationState.value == BackupOperationState.IDLE) {
                                            backupOperationState.value = BackupOperationState.EXPORTING
                                            lifecycleScope.launch {
                                                try {
                                                    val result = BackupManager.exportBackup(this@MainActivity, targetUri)
                                                    result.onSuccess { summary ->
                                                        AuroHaptics.confirm(window.decorView)
                                                        snackbarState.show(
                                                            getString(
                                                                R.string.settings_backup_export_success,
                                                                summary.playlistsCount,
                                                                summary.mediaFilesCount
                                                            )
                                                        )
                                                    }.onFailure { err ->
                                                        snackbarState.show(
                                                            getString(
                                                                R.string.settings_backup_error,
                                                                err.localizedMessage ?: "error"
                                                            )
                                                        )
                                                    }
                                                } finally {
                                                    backupOperationState.value = BackupOperationState.IDLE
                                                }
                                            }
                                        }
                                    },
                                    onRestoreBackup = { sourceUri ->
                                        if (backupOperationState.value == BackupOperationState.IDLE) {
                                            backupOperationState.value = BackupOperationState.RESTORING
                                            lifecycleScope.launch {
                                                try {
                                                    val result = BackupManager.importBackup(
                                                        context = this@MainActivity,
                                                        sourceUri = sourceUri,
                                                        currentTracks = homeSnapshot.allTracks
                                                    )
                                                    result.onSuccess { summary ->
                                                        CoverArtLoader.clearCache()
                                                        homeSectionOrder = preferencesManager.getHomeSectionOrder()
                                                        hiddenHomeSections = preferencesManager.getHiddenHomeSections()
                                                        pauseGifs = preferencesManager.isPauseGifsEnabled()

                                                        libraryVersionState.intValue++
                                                        playlistsVersionState.intValue++
                                                        artistMediaVersionState.intValue++
                                                        artistStyleVersionState.intValue++
                                                        albumMediaVersionState.intValue++
                                                        albumCollectionsVersionState.intValue++
                                                        customMediaVersionState.intValue++

                                                        val cur = currentTrackState.value
                                                        if (cur != null) {
                                                            libraryRepo.getAllTracks().firstOrNull { it.id == cur.id }?.let {
                                                                currentTrackState.value = it
                                                            }
                                                        }
                                                        renderCurrentCategory()
                                                        AuroHaptics.confirm(window.decorView)
                                                        snackbarState.show(
                                                            getString(
                                                                R.string.settings_backup_restore_success,
                                                                summary.playlistsCount,
                                                                summary.mediaFilesCount
                                                            )
                                                        )
                                                    }.onFailure { err ->
                                                        snackbarState.show(
                                                            getString(
                                                                R.string.settings_backup_error,
                                                                err.localizedMessage ?: "error"
                                                            )
                                                        )
                                                    }
                                                } finally {
                                                    backupOperationState.value = BackupOperationState.IDLE
                                                }
                                            }
                                        }
                                    },
                                    onSettingsChanged = {
                                        playbackService?.let { s -> s.queueManager.currentTrack?.let { s.applyEffectivePreamp(it) } }
                                        renderCurrentCategory()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.MostPlayed -> {
                                AuroMostPlayedScreen(
                                    onBack = { navController.navigateUp() },
                                    onTrackClick = { tracks, index ->
                                        if (tracks.isNotEmpty()) {
                                            playbackService?.playQueue(tracks, index)
                                            openPlayer()
                                        }
                                    },
                                    onTrackLongClick = { track ->
                                        trackContextMenuState.value = track
                                    },
                                    onTrackMenuClick = { track ->
                                        trackContextMenuState.value = track
                                    },
                                    onPlayAll = { tracks ->
                                        if (tracks.isNotEmpty()) {
                                            playbackService?.playQueue(tracks, 0)
                                            openPlayer()
                                        }
                                    },
                                    onShuffleAll = { tracks ->
                                        if (tracks.isNotEmpty()) {
                                            playbackService?.queueManager?.setShuffleMode(ShuffleMode.ALL_TRACKS)
                                            shuffleModeState.value = ShuffleMode.ALL_TRACKS
                                            playbackService?.playQueue(tracks.shuffled(), 0)
                                            openPlayer()
                                        }
                                    },
                                    onAlbumClick = { albumName ->
                                        drillDownGroup(LibraryCategory.ALBUMS, albumName)
                                        navController.navigateTo(
                                            NavScreen.Drilldown(
                                                category = LibraryCategory.ALBUMS,
                                                title = albumName,
                                                subtitle = getString(R.string.group_subtitle_album)
                                            )
                                        )
                                    },
                                    onArtistClick = { artistName ->
                                        navController.navigateTo(NavScreen.ArtistProfile(artistName))
                                    },
                                    currentPlayingId = currentTrack?.id ?: -1L,
                                    libraryVersion = libraryVersion,
                                    artistMediaMap = artistMediaMap,
                                    albumMetaMap = albumMetaMap,
                                    albumMediaVersion = albumMediaVersion,
                                    customMediaMap = customMediaMap,
                                    customMediaVersion = customMediaVersion,
                                    showFileFormat = preferencesManager.isShowFileFormatEnabled(),
                                    libraryRepository = libraryRepo,
                                    onTrackSwipeQueue = swipeToQueue,
                                    onTrackSwipeFavorite = swipeToFavorite,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            is NavScreen.AlbumCollectionDetail -> {
                                AuroAlbumCollectionScreen(
                                    collectionId = activeScreen.collectionId,
                                    onBack = { navController.navigateUp() },
                                    onAlbumClick = { albumName ->
                                        drillDownGroup(LibraryCategory.ALBUMS, albumName)
                                        navController.navigateTo(
                                            NavScreen.Drilldown(
                                                category = LibraryCategory.ALBUMS,
                                                title = albumName,
                                                subtitle = getString(R.string.group_subtitle_album)
                                            )
                                        )
                                    },
                                    onPlayAll = { tracks ->
                                        if (tracks.isNotEmpty()) {
                                            playbackService?.playQueue(tracks, 0)
                                            openPlayer()
                                        }
                                    },
                                    onShuffleAll = { tracks ->
                                        if (tracks.isNotEmpty()) {
                                            playbackService?.queueManager?.setShuffleMode(ShuffleMode.ALL_TRACKS)
                                            shuffleModeState.value = ShuffleMode.ALL_TRACKS
                                            playbackService?.playQueue(tracks.shuffled(), 0)
                                            openPlayer()
                                        }
                                    },
                                    onCollectionMutated = {
                                        albumCollectionsVersionState.intValue++
                                    },
                                    onCollectionDeleted = {
                                        albumCollectionsVersionState.intValue++
                                        navController.navigateUp()
                                        snackbarState.show(getString(R.string.album_collection_deleted))
                                    },
                                    libraryVersion = libraryVersion,
                                    albumCollectionsVersion = albumCollectionsVersion,
                                    albumMetaMap = albumMetaMap,
                                    albumMediaVersion = albumMediaVersion,
                                    customMediaMap = customMediaMap,
                                    customMediaVersion = customMediaVersion,
                                    libraryRepository = libraryRepo,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    },
                    overlays = {
                    // Menu de contexto da faixa (vidro fosco com animação de saída preservada)
                    cachedContextTrack?.let { cachedTrack ->
                        val liveTrack = homeSnapshot.allTracks.firstOrNull { it.id == cachedTrack.id } ?: cachedTrack
                        val curScreen = navController.underlyingScreen
                        val isInsidePlaylistDrilldown = curScreen is NavScreen.Drilldown && curScreen.category == LibraryCategory.PLAYLISTS
                        val playlistTitle = if (isInsidePlaylistDrilldown) (curScreen as NavScreen.Drilldown).title else null
                        val playlist = if (playlistTitle != null) {
                            homeSnapshot.userPlaylists.firstOrNull { it.name.equals(playlistTitle, ignoreCase = true) }
                        } else null
                        val ctxMeta = liveTrack.album.takeIf { it.isNotBlank() }?.let {
                            albumMetaMap[it.trim().lowercase()]
                        }
                        val ctxCustomMedia = liveTrack.album.takeIf { it.isNotBlank() }?.let {
                            customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ALBUM, it)]
                        }
                        val contextActions = remember(liveTrack.id, liveTrack.album, liveTrack.artist, playlist?.id) {
                            buildList {
                                add(AuroDsMenuAction("play_next", "Tocar a seguir", Icons.AutoMirrored.Rounded.PlaylistPlay, group = 0))
                                add(AuroDsMenuAction("add_queue", "Adicionar à fila", Icons.AutoMirrored.Rounded.QueueMusic, group = 0))
                                add(AuroDsMenuAction("add_playlist", "Adicionar à playlist", Icons.AutoMirrored.Rounded.PlaylistAdd, group = 0))
                                if (liveTrack.album.isNotBlank()) {
                                    add(AuroDsMenuAction("go_album", "Ir ao álbum", Icons.Rounded.Album, group = 1))
                                }
                                if (liveTrack.artist.isNotBlank()) {
                                    add(AuroDsMenuAction("go_artist", "Ir ao artista", Icons.Rounded.Person, group = 1))
                                }
                                add(AuroDsMenuAction("select", "Selecionar", Icons.Rounded.CheckBox, group = 2))
                                add(AuroDsMenuAction("info", "Detalhes da faixa", Icons.Rounded.Info, group = 2))
                                if (playlist != null) {
                                    add(AuroDsMenuAction("remove_playlist", "Remover da playlist", Icons.Rounded.DeleteOutline, group = 3, isDestructive = true))
                                }
                            }
                        }

                        AuroDsTrackMenuSheet(
                            visible = trackContextMenu != null,
                            title = liveTrack.title,
                            artist = formatArtistsDisplay(liveTrack.artist, "Artista desconhecido"),
                            album = liveTrack.album.ifBlank { "Desconhecido" },
                            isFavorite = liveTrack.rating > 0,
                            actions = contextActions,
                            onToggleFavorite = {
                                val nextRating = if (liveTrack.rating > 0) 0 else 5
                                setTrackRating(liveTrack, nextRating)
                                cachedContextTrack = liveTrack.copy(rating = nextRating)
                            },
                            onActionClick = { action ->
                                when (action.id) {
                                    "play_next" -> {
                                        playbackService?.enqueueNext(liveTrack)
                                        refreshQueueAndHistoryState()
                                        trackContextMenuState.value = null
                                        snackbarState.show(getString(R.string.snackbar_enqueued_priority))
                                    }
                                    "add_queue" -> {
                                        playbackService?.enqueueEnd(liveTrack)
                                        refreshQueueAndHistoryState()
                                        trackContextMenuState.value = null
                                        snackbarState.show(getString(R.string.snackbar_enqueued_end))
                                    }
                                    "add_playlist" -> {
                                        trackContextMenuState.value = null
                                        addToPlaylistDialogTrack.value = liveTrack
                                    }
                                    "go_album" -> {
                                        trackContextMenuState.value = null
                                        showQueueSheetState.value = false
                                        closePlayer()
                                        val albumName = liveTrack.album.takeIf { it.isNotBlank() }
                                        if (albumName != null) {
                                            drillDownGroup(LibraryCategory.ALBUMS, albumName)
                                            navController.navigateTo(
                                                NavScreen.Drilldown(
                                                    category = LibraryCategory.ALBUMS,
                                                    title = albumName,
                                                    subtitle = getString(R.string.group_subtitle_album)
                                                )
                                            )
                                        }
                                    }
                                    "go_artist" -> {
                                        trackContextMenuState.value = null
                                        showQueueSheetState.value = false
                                        closePlayer()
                                        val artistName = splitArtists(liveTrack.artist).firstOrNull()?.takeIf { it.isNotBlank() }
                                        if (artistName != null) {
                                            navController.navigateTo(NavScreen.ArtistProfile(artistName))
                                        }
                                    }
                                    "select" -> {
                                        trackContextMenuState.value = null
                                        isSelectionModeState.value = true
                                        selectedTrackIdsState.clear()
                                        selectedTrackIdsState.add(liveTrack.id)
                                    }
                                    "info" -> {
                                        trackContextMenuState.value = null
                                        trackInfoDialogState.value = liveTrack
                                    }
                                    "remove_playlist" -> {
                                        trackContextMenuState.value = null
                                        if (playlist != null) {
                                            libraryRepo.removeTrackFromUserPlaylist(playlist.id, liveTrack.id)
                                            playlistsVersionState.intValue++
                                            libraryVersionState.intValue++
                                            drillDownGroup(LibraryCategory.PLAYLISTS, playlist.name)
                                            renderCurrentCategory()
                                        }
                                    }
                                }
                            },
                            onDismiss = { trackContextMenuState.value = null },
                            backdropState = sheetBackdropState,
                            artwork = {
                                AlbumArtworkImage(
                                    albumName = liveTrack.album,
                                    customMediaPath = ctxMeta?.mediaPath?.takeIf { it.isNotBlank() },
                                    isGif = ctxMeta?.isGif ?: false,
                                    fallbackTrack = liveTrack,
                                    mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                                    targetSizeDp = 120,
                                    customMedia = ctxCustomMedia,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        )
                    }

                    if (tracksToAddToPlaylistState.value.isNotEmpty()) {
                        val tracks = tracksToAddToPlaylistState.value
                        AuroAddToPlaylistDialog(
                            track = tracks.first(),
                            playlists = homeSnapshot.userPlaylists,
                            onCreatePlaylist = { name ->
                                val plId = libraryRepo.createPlaylist(name)
                                if (plId > 0) {
                                    tracks.forEach { libraryRepo.addTrackToUserPlaylist(plId, it.id) }
                                    playlistsVersionState.intValue++
                                    libraryVersionState.intValue++
                                    renderCurrentCategory()
                                    snackbarState.show(getString(R.string.snackbar_added_multiple_to_playlist, name))
                                }
                                tracksToAddToPlaylistState.value = emptyList()
                                isSelectionModeState.value = false
                                selectedTrackIdsState.clear()
                            },
                            onSelectPlaylist = { pl ->
                                tracks.forEach { libraryRepo.addTrackToUserPlaylist(pl.id, it.id) }
                                playlistsVersionState.intValue++
                                libraryVersionState.intValue++
                                renderCurrentCategory()
                                snackbarState.show(getString(R.string.snackbar_added_multiple_to_playlist, pl.name))
                                tracksToAddToPlaylistState.value = emptyList()
                                isSelectionModeState.value = false
                                selectedTrackIdsState.clear()
                            },
                            onDismiss = { tracksToAddToPlaylistState.value = emptyList() }
                        )
                    }

                    if (showCreatePlaylistDialogState.value) {
                        AuroCreatePlaylistDialog(
                            onCreate = { name ->
                                val plId = libraryRepo.createPlaylist(name)
                                if (plId > 0) {
                                    playlistsVersionState.intValue++
                                    libraryVersionState.intValue++
                                    renderCurrentCategory()
                                    snackbarState.show(getString(R.string.snackbar_playlist_created))
                                    drillDownGroup(LibraryCategory.PLAYLISTS, name)
                                    navController.navigateTo(
                                        NavScreen.Drilldown(
                                            category = LibraryCategory.PLAYLISTS,
                                            title = name,
                                            subtitle = getString(R.string.group_subtitle_playlist)
                                        )
                                    )
                                }
                                showCreatePlaylistDialogState.value = false
                            },
                            onDismiss = { showCreatePlaylistDialogState.value = false }
                        )
                    }

                    if (showCreateAlbumCollectionDialogState.value) {
                        AuroCreateAlbumCollectionDialog(
                            onCreate = { name ->
                                showCreateAlbumCollectionDialogState.value = false
                                lifecycleScope.launch(Dispatchers.IO) {
                                    val newId = libraryRepo.createAlbumCollection(name)
                                    if (newId > 0) {
                                        withContext(Dispatchers.Main) {
                                            albumCollectionsVersionState.intValue++
                                            snackbarState.show(getString(R.string.album_collection_created))
                                            navController.navigateTo(NavScreen.AlbumCollectionDetail(newId))
                                        }
                                    }
                                }
                            },
                            onDismiss = { showCreateAlbumCollectionDialogState.value = false }
                        )
                    }

                    addAlbumToCollectionTargetState.value?.let { targetAlbumName ->
                        AuroAddAlbumToCollectionDialog(
                            albumName = targetAlbumName,
                            collections = homeSnapshot.albumCollections,
                            onCreateCollection = { name ->
                                addAlbumToCollectionTargetState.value = null
                                lifecycleScope.launch(Dispatchers.IO) {
                                    val newId = libraryRepo.createAlbumCollection(name)
                                    if (newId > 0) {
                                        libraryRepo.addAlbumsToCollection(newId, listOf(targetAlbumName))
                                        withContext(Dispatchers.Main) {
                                            albumCollectionsVersionState.intValue++
                                            snackbarState.show(getString(R.string.album_added_to_collection, name))
                                        }
                                    }
                                }
                            },
                            onSelectCollection = { col ->
                                addAlbumToCollectionTargetState.value = null
                                lifecycleScope.launch(Dispatchers.IO) {
                                    libraryRepo.addAlbumsToCollection(col.id, listOf(targetAlbumName))
                                    withContext(Dispatchers.Main) {
                                        albumCollectionsVersionState.intValue++
                                        snackbarState.show(getString(R.string.album_added_to_collection, col.name))
                                    }
                                }
                            },
                            onDismiss = { addAlbumToCollectionTargetState.value = null }
                        )
                    }

                    // Diálogo de Edição de Playlist (Nome e Capa)
                    editingPlaylistState.value?.let { pl ->
                        val firstTrack = drilldownTracks.firstOrNull()
                        AuroEditPlaylistDialog(
                            playlist = pl,
                            fallbackTrack = firstTrack,
                            onPickCover = {
                                pickPlaylistCoverLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemoveCover = {
                                CoverArtLoader.deletePlaylistCover(pl.coverPath)
                                libraryRepo.updatePlaylistCover(pl.id, "")
                                editingPlaylistState.value = pl.copy(coverPath = "")
                                playlistsVersionState.intValue++
                                libraryVersionState.intValue++
                                renderCurrentCategory()
                            },
                            onSave = { newName ->
                                if (newName != pl.name) {
                                    libraryRepo.renamePlaylist(pl.id, newName)
                                    val cur = navController.currentScreen
                                    if (cur is NavScreen.Drilldown && cur.category == LibraryCategory.PLAYLISTS && cur.title == pl.name) {
                                        navController.replaceCurrent(cur.copy(title = newName))
                                        drillDownGroup(LibraryCategory.PLAYLISTS, newName)
                                    }
                                }
                                editingPlaylistState.value = null
                                playlistsVersionState.intValue++
                                libraryVersionState.intValue++
                                renderCurrentCategory()
                            },
                            onDismiss = { editingPlaylistState.value = null }
                        )
                    }

                    // Bottom Sheet para Adicionar Músicas em Lote
                    showPlaylistTrackPickerState.value?.let { pl ->
                        val existingIds by produceState(
                            initialValue = emptySet<Long>(),
                            key1 = pl.id,
                            key2 = drilldownTracks
                        ) {
                            value = withContext(Dispatchers.IO) {
                                libraryRepo.getTracksForUserPlaylist(pl.id).map { it.id }.toSet()
                            }
                        }
                        AuroPlaylistTrackPickerSheet(
                            allTracks = homeSnapshot.allTracks,
                            existingTrackIds = existingIds,
                            onAddTracks = { selectedIds ->
                                libraryRepo.addTracksToPlaylist(pl.id, selectedIds)
                                showPlaylistTrackPickerState.value = null
                                playlistsVersionState.intValue++
                                libraryVersionState.intValue++
                                drillDownGroup(LibraryCategory.PLAYLISTS, pl.name)
                                renderCurrentCategory()
                                snackbarState.show(getString(R.string.snackbar_added_multiple_to_playlist, pl.name))
                            },
                            onDismiss = { showPlaylistTrackPickerState.value = null }
                        )
                    }

                    // Confirmação para Excluir Playlist
                    deletingPlaylistState.value?.let { pl ->
                        AuroConfirmDeleteDialog(
                            title = stringResource(R.string.playlist_delete_action),
                            message = stringResource(R.string.playlist_delete_confirm),
                            onConfirm = {
                                libraryRepo.deletePlaylist(pl.id)
                                deletingPlaylistState.value = null
                                playlistsVersionState.intValue++
                                libraryVersionState.intValue++
                                val cur = navController.currentScreen
                                if (cur is NavScreen.Drilldown && cur.category == LibraryCategory.PLAYLISTS) {
                                    navController.navigateUp()
                                }
                                renderCurrentCategory()
                                snackbarState.show(getString(R.string.playlist_deleted))
                            },
                            onDismiss = { deletingPlaylistState.value = null }
                        )
                    }

                    addToPlaylistDialogTrack.value?.let { track ->
                        AuroAddToPlaylistDialog(
                            track = track,
                            playlists = homeSnapshot.userPlaylists,
                            onCreatePlaylist = { name ->
                                val plId = libraryRepo.createPlaylist(name)
                                if (plId > 0) {
                                    libraryRepo.addTrackToUserPlaylist(plId, track.id)
                                    playlistsVersionState.intValue++
                                    libraryVersionState.intValue++
                                    renderCurrentCategory()
                                    snackbarState.show(getString(R.string.snackbar_playlist_created_track_added))
                                }
                                addToPlaylistDialogTrack.value = null
                            },
                            onSelectPlaylist = { pl ->
                                libraryRepo.addTrackToUserPlaylist(pl.id, track.id)
                                playlistsVersionState.intValue++
                                libraryVersionState.intValue++
                                renderCurrentCategory()
                                snackbarState.show(getString(R.string.snackbar_added_to_playlist, pl.name))
                                addToPlaylistDialogTrack.value = null
                            },
                            onDismiss = { addToPlaylistDialogTrack.value = null }
                        )
                    }

                    if (showSortOrder) {
                        AuroSortDialog(
                            currentSortMode = currentSortModeState.value,
                            onSelectSort = { onSelectSortMode(it) },
                            onDismiss = { showSortOrderState.value = false }
                        )
                    }

                    if (showSleepTimer) {
                        AuroSleepTimerDialog(
                            remainingSeconds = playbackService?.getSleepTimerRemainingSeconds() ?: 0,
                            onSetTimerMinutes = { min, stopAtEnd ->
                                playbackService?.startSleepTimer(min, stopAtEnd)
                                val msg = if (stopAtEnd) getString(R.string.snackbar_timer_set_track_end, min) else getString(R.string.snackbar_timer_set, min)
                                snackbarState.show(msg)
                            },
                            onCancelTimer = {
                                playbackService?.cancelSleepTimer()
                                snackbarState.show(getString(R.string.snackbar_timer_off))
                            },
                            onDismiss = { showSleepTimerState.value = false }
                        )
                    }

                    // Menu principal / do Player em vidro fosco
                    run {
                        val menuTrack = currentTrack
                        val menuActions = remember(menuTrack?.id, menuTrack?.album, menuTrack?.artist) {
                            buildList {
                                add(AuroDsMenuAction("queue", "Fila de reprodução", Icons.AutoMirrored.Rounded.QueueMusic, group = 0))
                                add(AuroDsMenuAction("equalizer", "Equalizador", Icons.Rounded.GraphicEq, group = 0))
                                add(AuroDsMenuAction("sleep_timer", "Timer de sono", Icons.Rounded.Bedtime, group = 0))
                                add(AuroDsMenuAction("audio_info", "Detalhes do áudio", Icons.Rounded.HighQuality, group = 0))
                                if (menuTrack != null) {
                                    add(AuroDsMenuAction("add_playlist", "Adicionar à playlist", Icons.AutoMirrored.Rounded.PlaylistAdd, group = 1))
                                    if (menuTrack.album.isNotBlank()) {
                                        add(AuroDsMenuAction("go_album", "Ir ao álbum", Icons.Rounded.Album, group = 1))
                                    }
                                    if (menuTrack.artist.isNotBlank()) {
                                        add(AuroDsMenuAction("go_artist", "Ir ao artista", Icons.Rounded.Person, group = 1))
                                    }
                                }
                                add(AuroDsMenuAction("rescan", "Reexaminar biblioteca", Icons.Rounded.Refresh, group = 2))
                                add(AuroDsMenuAction("settings", "Ajustes", Icons.Rounded.Settings, group = 2))
                                add(AuroDsMenuAction("about", "Sobre", Icons.Rounded.Info, group = 2))
                            }
                        }
                        AuroDsTrackMenuSheet(
                            visible = showMenuSheetState.value,
                            title = menuTrack?.title ?: "Aurō Player",
                            artist = menuTrack?.let { formatArtistsDisplay(it.artist, "Artista desconhecido") } ?: "Biblioteca local",
                            album = menuTrack?.album?.ifBlank { "Desconhecido" } ?: "$totalTracksCount faixas",
                            isFavorite = (menuTrack?.rating ?: 0) > 0,
                            actions = menuActions,
                            onToggleFavorite = {
                                menuTrack?.let { t ->
                                    setTrackRating(t, if (t.rating > 0) 0 else 5)
                                }
                            },
                            onActionClick = { action ->
                                showMenuSheetState.value = false
                                when (action.id) {
                                    "queue" -> showQueueSheetState.value = true
                                    "equalizer" -> {
                                        closePlayer()
                                        navController.navigateTo(NavScreen.Equalizer)
                                    }
                                    "sleep_timer" -> showSleepTimerState.value = true
                                    "audio_info" -> showAudioInfoState.value = true
                                    "add_playlist" -> if (menuTrack != null) addToPlaylistDialogTrack.value = menuTrack
                                    "go_album" -> {
                                        val albumName = menuTrack?.album?.takeIf { it.isNotBlank() }
                                        if (albumName != null) {
                                            closePlayer()
                                            drillDownGroup(LibraryCategory.ALBUMS, albumName)
                                            navController.navigateTo(
                                                NavScreen.Drilldown(
                                                    category = LibraryCategory.ALBUMS,
                                                    title = albumName,
                                                    subtitle = getString(R.string.group_subtitle_album)
                                                )
                                            )
                                        }
                                    }
                                    "go_artist" -> {
                                        val artistName = menuTrack?.artist?.let { splitArtists(it).firstOrNull() }?.takeIf { it.isNotBlank() }
                                        if (artistName != null) {
                                            closePlayer()
                                            navController.navigateTo(NavScreen.ArtistProfile(artistName))
                                        }
                                    }
                                    "rescan" -> {
                                        loadLibrary()
                                        snackbarState.show(getString(R.string.snackbar_library_updated))
                                    }
                                    "settings" -> {
                                        closePlayer()
                                        navController.navigateTo(NavScreen.Settings)
                                    }
                                    "about" -> showAboutState.value = true
                                }
                            },
                            onDismiss = { showMenuSheetState.value = false },
                            backdropState = sheetBackdropState,
                            artwork = {
                                AlbumArtworkImage(
                                    albumName = menuTrack?.album.orEmpty(),
                                    customMediaPath = npAlbumMeta?.mediaPath?.takeIf { it.isNotBlank() },
                                    isGif = npAlbumMeta?.isGif ?: false,
                                    fallbackTrack = menuTrack,
                                    mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                                    targetSizeDp = 120,
                                    preloadedFallbackBitmap = currentCover ?: miniPlayerCover,
                                    customMedia = npCustomAlbumMedia,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        )
                    }

                    // Fila de reprodução em vidro fosco tela cheia
                    run {
                        val combinedQueueEntries = remember(
                            upcomingPriorityQueueState.value,
                            upcomingRegularQueueState.value
                        ) {
                            upcomingPriorityQueueState.value.mapIndexed { idx, t ->
                                Triple(QueueSection.PRIORITY, idx, t)
                            } + upcomingRegularQueueState.value.mapIndexed { idx, t ->
                                Triple(QueueSection.QUEUE, idx, t)
                            }
                        }
                        val dsQueueItems = remember(combinedQueueEntries) {
                            combinedQueueEntries.map { (sec, secIdx, t) ->
                                AuroDsQueueItem(
                                    id = "${sec.name}_${secIdx}_${t.id}",
                                    title = t.title,
                                    artist = formatArtistsDisplay(t.artist, "Artista desconhecido"),
                                    durationLabel = formatTimeMs(t.durationMs),
                                    albumIndex = secIdx
                                )
                            }
                        }
                        val queueLookup = remember(combinedQueueEntries) {
                            combinedQueueEntries.associateBy { (sec, secIdx, t) ->
                                "${sec.name}_${secIdx}_${t.id}"
                            }
                        }
                        val dsRepeatMode = when (repeatMode) {
                            RepeatMode.OFF -> AuroDsRepeatMode.OFF
                            RepeatMode.ONE -> AuroDsRepeatMode.ONE
                            else -> AuroDsRepeatMode.ALL
                        }
                        AuroDsQueueSheet(
                            visible = showQueueSheetState.value,
                            nowPlayingTitle = currentTrack?.title.orEmpty(),
                            nowPlayingArtist = currentTrack?.let { formatArtistsDisplay(it.artist, "Artista desconhecido") }.orEmpty(),
                            nowPlayingDuration = formatTimeMs(durationMs),
                            queue = dsQueueItems,
                            onSelectItem = { item ->
                                queueLookup[item.id]?.let { (sec, secIdx, _) ->
                                    playbackService?.skipToUpcoming(sec, secIdx)
                                    refreshQueueAndHistoryState()
                                    showQueueSheetState.value = false
                                }
                            },
                            onRemoveItem = { item ->
                                queueLookup[item.id]?.let { (sec, secIdx, _) ->
                                    val removed = playbackService?.removeUpcomingQueueItem(sec, secIdx)
                                    if (removed != null) {
                                        queueUndoSnapshot = listOf(Triple(sec, secIdx, removed))
                                        queueUndoMessage = "Removida: ${removed.title}"
                                    }
                                    refreshQueueAndHistoryState()
                                }
                            },
                            onClearQueue = {
                                val backup = upcomingPriorityQueueState.value.mapIndexed { idx, t ->
                                    Triple(QueueSection.PRIORITY, idx, t)
                                }
                                if (backup.isNotEmpty()) {
                                    queueUndoSnapshot = backup
                                    queueUndoMessage = "Fila limpa"
                                }
                                playbackService?.clearManualQueueKeepingCurrent()
                                refreshQueueAndHistoryState()
                            },
                            onDismiss = { showQueueSheetState.value = false },
                            backdropState = sheetBackdropState,
                            isShuffleEnabled = shuffleMode != ShuffleMode.OFF,
                            repeatMode = dsRepeatMode,
                            onToggleShuffle = {
                                val newMode = playbackService?.toggleShuffleMode() ?: ShuffleMode.OFF
                                shuffleModeState.value = newMode
                                refreshQueueAndHistoryState()
                                snackbarState.show(newMode.displayName)
                            },
                            onCycleRepeat = {
                                val newMode = playbackService?.toggleRepeat() ?: RepeatMode.OFF
                                repeatModeState.value = newMode
                                snackbarState.show(newMode.displayName)
                            },
                            canUndoClear = queueUndoSnapshot.isNotEmpty(),
                            onUndoClear = {
                                queueUndoSnapshot.sortedBy { it.second }.forEach { (sec, secIdx, t) ->
                                    playbackService?.insertUpcomingQueueItem(sec, secIdx, t)
                                }
                                queueUndoSnapshot = emptyList()
                                refreshQueueAndHistoryState()
                            },
                            undoMessage = queueUndoMessage,
                            onMoveToNext = { item ->
                                queueLookup[item.id]?.let { (sec, secIdx, _) ->
                                    if (sec == QueueSection.PRIORITY) {
                                        if (secIdx > 0) {
                                            playbackService?.moveUpcomingQueueItem(QueueSection.PRIORITY, secIdx, 0)
                                        }
                                    } else {
                                        playbackService?.removeUpcomingQueueItem(QueueSection.QUEUE, secIdx)?.let { removed ->
                                            playbackService?.enqueueNext(removed)
                                        }
                                    }
                                    queueUndoSnapshot = emptyList()
                                    refreshQueueAndHistoryState()
                                }
                            },
                            onItemLongClick = { item ->
                                queueLookup[item.id]?.third?.let { trackContextMenuState.value = it }
                            },
                            isPlaying = isPlaying,
                            nowPlayingArtwork = {
                                AlbumArtworkImage(
                                    albumName = currentTrack?.album.orEmpty(),
                                    customMediaPath = npAlbumMeta?.mediaPath?.takeIf { it.isNotBlank() },
                                    isGif = npAlbumMeta?.isGif ?: false,
                                    fallbackTrack = currentTrack,
                                    mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                                    targetSizeDp = 120,
                                    preloadedFallbackBitmap = currentCover ?: miniPlayerCover,
                                    customMedia = npCustomAlbumMedia,
                                    modifier = Modifier.fillMaxSize()
                                )
                            },
                            itemArtwork = { item ->
                                val itemTrack = queueLookup[item.id]?.third
                                val itemMeta = itemTrack?.album?.takeIf { it.isNotBlank() }?.let {
                                    albumMetaMap[it.trim().lowercase()]
                                }
                                val itemCustomMedia = itemTrack?.album?.takeIf { it.isNotBlank() }?.let {
                                    customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ALBUM, it)]
                                }
                                AlbumArtworkImage(
                                    albumName = itemTrack?.album.orEmpty(),
                                    customMediaPath = itemMeta?.mediaPath?.takeIf { it.isNotBlank() },
                                    isGif = itemMeta?.isGif ?: false,
                                    fallbackTrack = itemTrack,
                                    mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                                    targetSizeDp = 120,
                                    customMedia = itemCustomMedia,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        )
                    }

                    // Ficha audiófila / detalhes da faixa em vidro fosco
                    cachedInfoTrack?.let { infoTrack ->
                        val engineSampleRate = playbackService?.audioEngine?.getSampleRate()?.takeIf { it > 0 }
                            ?.takeIf { infoTrack.id == currentTrack?.id }
                        val infoMeta = infoTrack.album.takeIf { it.isNotBlank() }?.let {
                            albumMetaMap[it.trim().lowercase()]
                        }
                        val infoCustomMedia = infoTrack.album.takeIf { it.isNotBlank() }?.let {
                            customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ALBUM, it)]
                        }
                        AuroDsAudioInfoSheet(
                            visible = activeInfoTrack != null,
                            spec = infoTrack.toAudioFileSpec(engineSampleRate),
                            onDismiss = {
                                trackInfoDialogState.value = null
                                showAudioInfoState.value = false
                            },
                            backdropState = sheetBackdropState,
                            artwork = {
                                AlbumArtworkImage(
                                    albumName = infoTrack.album,
                                    customMediaPath = infoMeta?.mediaPath?.takeIf { it.isNotBlank() },
                                    isGif = infoMeta?.isGif ?: false,
                                    fallbackTrack = infoTrack,
                                    mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                                    targetSizeDp = 120,
                                    customMedia = infoCustomMedia,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        )
                    }

                    if (showAudioInfoState.value && currentTrack == null) {
                        val realSampleRate = playbackService?.audioEngine?.getSampleRate()?.takeIf { it > 0 } ?: 48000
                        AuroAudioEngineDialog(
                            sampleRate = realSampleRate,
                            onDismiss = { showAudioInfoState.value = false }
                        )
                    }

                    if (showAboutState.value) {
                        AuroAboutDialog(
                            onDismiss = { showAboutState.value = false }
                        )
                    }

                    if (showSavePresetDialogState.value) {
                        AuroSavePresetDialog(
                            onSave = { name ->
                                saveCustomPreset(name)
                                showSavePresetDialogState.value = false
                            },
                            onDismiss = { showSavePresetDialogState.value = false }
                        )
                    }

                    deletePlaylistTargetState.value?.let { group ->
                        AuroConfirmDeleteDialog(
                            title = getString(R.string.confirm_delete_title),
                            message = getString(R.string.confirm_delete_playlist_message, group.title),
                            onConfirm = {
                                deleteUserPlaylist(group.title)
                                deletePlaylistTargetState.value = null
                            },
                            onDismiss = { deletePlaylistTargetState.value = null }
                        )
                    }

                    deletePresetTargetState.value?.let { preset ->
                        AuroConfirmDeleteDialog(
                            title = getString(R.string.confirm_delete_preset_title),
                            message = getString(R.string.confirm_delete_preset_message, preset.name),
                            onConfirm = {
                                deleteCustomPreset(preset)
                                deletePresetTargetState.value = null
                            },
                            onDismiss = { deletePresetTargetState.value = null }
                        )
                    }

                    mediaEditorTargetState.value?.let { (entityType, entityKey, entityTitle) ->
                        val lookupKey = MusicDatabase.customMediaLookupKey(entityType, entityKey)
                        BackHandler {
                            mediaEditorTargetState.value = null
                        }
                        AuroMediaEditorSheet(
                            entityType = entityType,
                            entityKey = entityKey,
                            entityTitle = entityTitle,
                            initialMedia = customMediaMap[lookupKey],
                            libraryRepository = libraryRepo,
                            onSaved = {
                                customMediaVersionState.intValue++
                                artistMediaVersionState.intValue++
                                albumMediaVersionState.intValue++
                                playlistsVersionState.intValue++
                                mediaEditorTargetState.value = null
                                AuroHaptics.confirm(window.decorView)
                            },
                            onDismiss = {
                                mediaEditorTargetState.value = null
                            }
                        )
                    }
                    }
                )
            }
        }
    }

    private fun resetEqualizerToFlat() {
        val service = playbackService ?: return
        activePresetNameState.value = "Flat"
        preferencesManager.saveActivePresetName("Flat")

        for (i in 0 until 10) {
            if (i < bandGainsState.size) bandGainsState[i] = 0f
            service.setEqualizerBand(i, 0f)
            preferencesManager.saveEqualizerBand(i, 0f)
        }
        bassDbState.floatValue = 0f
        service.setBass(0f)
        preferencesManager.saveBass(0f)

        trebleDbState.floatValue = 0f
        service.setTreble(0f)
        preferencesManager.saveTreble(0f)

        preampDbState.floatValue = 0f
        service.setPreamp(0f)
        preferencesManager.savePreamp(0f)

        snackbarState.show(getString(R.string.snackbar_eq_reset))
    }

    private fun saveCustomPreset(name: String) {
        musicDb.savePreset(
            name = name,
            bandGains = bandGainsState.toList(),
            bass = bassDbState.floatValue,
            treble = trebleDbState.floatValue,
            preamp = preampDbState.floatValue
        )
        presetsListState.value = musicDb.getAllPresets()
        activePresetNameState.value = name
        preferencesManager.saveActivePresetName(name)
        snackbarState.show(getString(R.string.snackbar_preset_saved, name))
    }

    private fun deleteCustomPreset(preset: MusicDatabase.EqPreset) {
        if (preset.isBuiltin) return
        musicDb.deletePreset(preset.id)
        presetsListState.value = musicDb.getAllPresets()
        if (activePresetNameState.value == preset.name) {
            activePresetNameState.value = "Flat"
            preferencesManager.saveActivePresetName("Flat")
        }
        snackbarState.show(getString(R.string.snackbar_preset_deleted, preset.name))
    }

    private fun deleteUserPlaylist(playlistName: String) {
        val pl = libraryRepo.getUserPlaylists().firstOrNull { it.name == playlistName }
        if (pl != null) {
            libraryRepo.deletePlaylist(pl.id)
            playlistsVersionState.intValue++
            libraryVersionState.intValue++
            renderCurrentCategory()
            snackbarState.show(getString(R.string.snackbar_playlist_deleted, pl.name))
        }
    }

    private fun setTrackRating(track: Track?, rating: Int) {
        if (track == null) return
        libraryRepo.setTrackRating(track.id, rating)
        if (currentTrackState.value?.id == track.id) {
            currentTrackState.value = track.copy(rating = rating)
        }
        libraryVersionState.intValue++
        renderCurrentCategory()
        snackbarState.show(if (rating > 0) getString(R.string.snackbar_rating_set, rating) else getString(R.string.snackbar_rating_removed))
    }

    private fun selectCategory(category: LibraryCategory) {
        currentCategoryState.value = category
        renderCurrentCategory()
    }

    private fun renderCurrentCategory() {
        val cat = currentCategoryState.value
        val sort = currentSortModeState.value

        when (cat) {
            LibraryCategory.ALL_SONGS -> {
                displayedTracksState.value = libraryRepo.applySorting(libraryRepo.getAllTracks(), sort)
                displayedGroupsState.value = emptyList()
            }
            LibraryCategory.FOLDERS -> {
                val folders = libraryRepo.getFolders()
                displayedGroupsState.value = folders.map {
                    GroupItem(it.name, it.path, formatTracksCount(this, it.trackCount))
                }
                displayedTracksState.value = emptyList()
            }
            LibraryCategory.ALBUMS -> {
                val albums = libraryRepo.getAlbums()
                displayedGroupsState.value = albums.map {
                    val yearStr = if (it.year > 0) " • ${it.year}" else ""
                    GroupItem(it.name, "${it.artist}$yearStr", formatTracksCount(this, it.trackCount))
                }
                displayedTracksState.value = emptyList()
            }
            LibraryCategory.ARTISTS -> {
                val artists = libraryRepo.getArtists()
                displayedGroupsState.value = artists.map {
                    GroupItem(it.name, getString(R.string.group_subtitle_artist), formatTracksCount(this, it.trackCount))
                }
                displayedTracksState.value = emptyList()
            }
            LibraryCategory.ALBUM_ARTISTS -> {
                val artists = libraryRepo.getAlbumArtists()
                displayedGroupsState.value = artists.map {
                    GroupItem(it.name, getString(R.string.group_subtitle_album_artist), formatTracksCount(this, it.trackCount))
                }
                displayedTracksState.value = emptyList()
            }
            LibraryCategory.GENRES -> {
                val genres = libraryRepo.getGenres()
                displayedGroupsState.value = genres.map {
                    GroupItem(it.name, getString(R.string.group_subtitle_genre), formatTracksCount(this, it.trackCount))
                }
                displayedTracksState.value = emptyList()
            }
            LibraryCategory.YEARS -> {
                val years = libraryRepo.getYears()
                displayedGroupsState.value = years.map {
                    GroupItem(it.year.toString(), getString(R.string.group_subtitle_year), formatTracksCount(this, it.trackCount))
                }
                displayedTracksState.value = emptyList()
            }
            LibraryCategory.COMPOSERS -> {
                val comps = libraryRepo.getComposers()
                displayedGroupsState.value = comps.map {
                    GroupItem(it.name, getString(R.string.group_subtitle_composer), formatTracksCount(this, it.trackCount))
                }
                displayedTracksState.value = emptyList()
            }
            LibraryCategory.QUEUE -> {
                val queueTracks = playbackService?.queueManager?.getPriorityQueue() ?: emptyList()
                displayedTracksState.value = queueTracks
                displayedGroupsState.value = emptyList()
            }
            LibraryCategory.PLAYLISTS -> {
                val pls = libraryRepo.getUserPlaylists()
                displayedGroupsState.value = pls.map {
                    GroupItem(it.name, getString(R.string.group_subtitle_playlist), formatTracksCount(this, it.trackCount), it.coverPath)
                }
                displayedTracksState.value = emptyList()
            }
            LibraryCategory.MOST_PLAYED -> {
                displayedTracksState.value = libraryRepo.getMostPlayed()
                displayedGroupsState.value = emptyList()
            }
            LibraryCategory.RECENTLY_ADDED -> {
                displayedTracksState.value = libraryRepo.getRecentlyAdded()
                displayedGroupsState.value = emptyList()
            }
            LibraryCategory.RECENTLY_PLAYED -> {
                displayedTracksState.value = libraryRepo.getRecentlyPlayed()
                displayedGroupsState.value = emptyList()
            }
            LibraryCategory.TOP_RATED -> {
                displayedTracksState.value = libraryRepo.getTopRated()
                displayedGroupsState.value = emptyList()
            }
        }
    }

    private fun drillDownGroup(category: LibraryCategory, groupName: String) {
        val sort = currentSortModeState.value
        val tracks = when (category) {
            LibraryCategory.ALBUMS -> libraryRepo.getTracksForAlbum(groupName, sort)
            LibraryCategory.ARTISTS -> libraryRepo.getTracksForArtist(groupName, sort)
            LibraryCategory.ALBUM_ARTISTS -> libraryRepo.getTracksForAlbumArtist(groupName, sort)
            LibraryCategory.FOLDERS -> libraryRepo.getTracksForFolder(groupName, sort)
            LibraryCategory.GENRES -> libraryRepo.getTracksForGenre(groupName, sort)
            LibraryCategory.YEARS -> groupName.toIntOrNull()?.let { libraryRepo.getTracksForYear(it, sort) } ?: emptyList()
            LibraryCategory.COMPOSERS -> libraryRepo.getTracksForComposer(groupName, sort)
            LibraryCategory.PLAYLISTS -> {
                val pl = libraryRepo.getUserPlaylists().firstOrNull { it.name.equals(groupName, ignoreCase = true) }
                if (pl != null) libraryRepo.getTracksForUserPlaylist(pl.id) else emptyList()
            }
            LibraryCategory.MOST_PLAYED -> libraryRepo.getTop50MostPlayed()
            LibraryCategory.TOP_RATED -> libraryRepo.getFavoriteTracks()
            else -> emptyList()
        }
        drilldownTracksState.value = tracks
    }

    private fun onSearchQueryChange(query: String) {
        searchQueryState.value = query
    }

    private fun onSelectSortMode(mode: SortMode) {
        currentSortModeState.value = mode
        renderCurrentCategory()
    }

    private fun syncEqualizerState() {
        val service = playbackService ?: return
        eqEnabledState.value = service.isEqualizerEnabled()
        toneEnabledState.value = service.isToneEnabled()
        preampDbState.floatValue = service.getPreamp()
        bassDbState.floatValue = service.getBass()
        trebleDbState.floatValue = service.getTreble()
        balanceState.floatValue = service.getBalance()
        isMonoState.value = service.isMono()
        activePresetNameState.value = preferencesManager.getActivePresetName()
        presetsListState.value = musicDb.getAllPresets()

        bandGainsState.clear()
        for (i in 0 until 10) {
            bandGainsState.add(service.getEqualizerBand(i))
        }
    }

    private fun applyFullPreset(preset: MusicDatabase.EqPreset) {
        val service = playbackService ?: return
        activePresetNameState.value = preset.name
        preferencesManager.saveActivePresetName(preset.name)

        eqEnabledState.value = true
        service.setEqualizerEnabled(true)
        preferencesManager.saveEqualizerEnabled(true)

        preset.bandGains.forEachIndexed { index, gainDb ->
            if (index < 10) {
                if (index < bandGainsState.size) bandGainsState[index] = gainDb
                service.setEqualizerBand(index, gainDb)
                preferencesManager.saveEqualizerBand(index, gainDb)
            }
        }

        bassDbState.floatValue = preset.bassGain
        service.setBass(preset.bassGain)
        preferencesManager.saveBass(preset.bassGain)

        trebleDbState.floatValue = preset.trebleGain
        service.setTreble(preset.trebleGain)
        preferencesManager.saveTreble(preset.trebleGain)

        preampDbState.floatValue = preset.preampGain
        service.setPreamp(preset.preampGain)
        preferencesManager.savePreamp(preset.preampGain)

        if (preset.bassGain != 0f || preset.trebleGain != 0f) {
            toneEnabledState.value = true
            service.setToneEnabled(true)
            preferencesManager.saveToneEnabled(true)
        }
    }

    // PlaybackService.PlaybackListener Callbacks
    override fun onTrackChanged(track: Track?) {
        runOnUiThread {
            currentTrackState.value = track
            isPlayingState.value = playbackService?.audioEngine?.isPlaying() ?: false
            if (track != null) {
                durationMsState.longValue = track.durationMs
            } else {
                durationMsState.longValue = 0L
            }
            libraryVersionState.intValue++
            refreshQueueAndHistoryState()
        }
    }

    override fun onPlaybackStateChanged(isPlaying: Boolean) {
        runOnUiThread {
            isPlayingState.value = isPlaying
            if (isPlaying) {
                consecutivePlaybackErrors = 0
            }
        }
    }

    override fun onPlaybackError(trackId: Long, trackTitle: String) {
        runOnUiThread {
            if (!errorTrackIdsState.contains(trackId)) {
                errorTrackIdsState.add(trackId)
            }
            consecutivePlaybackErrors++
            AuroHaptics.reject(window.decorView)

            if (consecutivePlaybackErrors < 3) {
                snackbarState.show(
                    getString(R.string.playback_error_skipping, trackTitle)
                )
                skipJob?.cancel()
                skipJob = lifecycleScope.launch {
                    delay(1200)
                    playbackService?.playNext()
                }
            } else {
                skipJob?.cancel()
                playbackService?.stop()
                snackbarState.show(
                    text = getString(R.string.playback_error_multiple),
                    action = getString(R.string.playback_retry),
                    onAction = {
                        consecutivePlaybackErrors = 0
                        playbackService?.playNext()
                    }
                )
            }
        }
    }

    override fun onProgressUpdate(currentMs: Long, durationMs: Long) {
        runOnUiThread {
            progressMsState.longValue = currentMs
            if (durationMs > 0) durationMsState.longValue = durationMs
        }
    }

    override fun onQueueUpdated(tracks: List<Track>, currentIndex: Int) {
        runOnUiThread {
            regularQueueState.value = tracks
            refreshQueueAndHistoryState()
            if (currentCategoryState.value == LibraryCategory.QUEUE) {
                displayedTracksState.value = tracks
            }
        }
    }

    private fun loadLibrary() {
        lastLifecycleStage = "loadLibrary:start"
        isLoadingLibraryState.value = true
        errorTrackIdsState.clear()
        consecutivePlaybackErrors = 0
        try {
            libraryRepo.loadTracks(this) { list ->
                runOnUiThread {
                    try {
                        lastLifecycleStage = "loadLibrary:onComplete(${list.size})"
                        totalTracksCountState.intValue = list.size
                        loadingTracksCountState.intValue = list.size
                        isLoadingLibraryState.value = false
                        libraryVersionState.intValue++
                        selectCategory(LibraryCategory.ALL_SONGS)
                        playbackService?.restoreSavedQueue(list)
                    } catch (e: Throwable) {
                        android.util.Log.e("MainActivity", "Erro ao atualizar UI com biblioteca", e)
                        isLoadingLibraryState.value = false
                    }
                }
            }
        } catch (e: Throwable) {
            android.util.Log.e("MainActivity", "Erro ao disparar carregamento de biblioteca", e)
            isLoadingLibraryState.value = false
        }
    }

    private fun startAndBindService() {
        val intent = Intent(this, PlaybackService::class.java)
        try {
            startService(intent)
        } catch (_: Exception) {}
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    override fun onDestroy() {
        super.onDestroy()
        libraryRepo.onStatsChangedListener = null
        if (isBound) {
            playbackService?.removeListener(this)
            unbindService(serviceConnection)
            isBound = false
        }
    }
}
