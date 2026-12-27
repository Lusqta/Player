package com.lucas.player.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.lucas.player.data.CoverArtLoader
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.MusicDatabase
import com.lucas.player.data.PreferencesManager
import com.lucas.player.model.AlbumCollection
import com.lucas.player.model.LibraryCategory
import com.lucas.player.model.RecentLibraryItem
import com.lucas.player.model.Track
import com.lucas.player.model.UserPlaylist
import com.lucas.player.queue.RepeatMode
import com.lucas.player.queue.ShuffleMode
import com.lucas.player.ui.components.rememberAuroSnackbarState
import com.lucas.player.ui.navigation.NavScreen
import com.lucas.player.ui.screens.AuroArtistScreen
import com.lucas.player.ui.screens.AuroDrilldownScreen
import com.lucas.player.ui.screens.AuroEqualizerScreen
import com.lucas.player.ui.screens.AuroHomeScreen
import com.lucas.player.ui.screens.AuroLibraryRootScreen
import com.lucas.player.ui.screens.AuroNowPlayingScreen
import com.lucas.player.ui.screens.AuroPowerampMenuSheet
import com.lucas.player.ui.screens.AuroQueueScreen
import com.lucas.player.ui.screens.AuroSearchScreen
import com.lucas.player.ui.screens.AuroSettingsScreen
import com.lucas.player.ui.screens.HomePlaylist
import com.lucas.player.ui.theme.AuroAccent
import com.lucas.player.ui.theme.AuroTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.compose.ui.graphics.Color as ComposeColor

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [32],
    qualifiers = "pt-rBR-w412dp-h915dp-port-night-xhdpi"
)
class AuroScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var prefs: PreferencesManager
    private lateinit var repo: LibraryRepository

    private lateinit var sampleTracks: List<Track>
    private lateinit var coverArtMap: Map<Long, Bitmap>
    private lateinit var samplePlaylists: List<HomePlaylist>
    private lateinit var sampleCollections: List<AlbumCollection>
    private lateinit var sampleRecentItems: List<RecentLibraryItem>
    private lateinit var sampleCategoryCounts: Map<LibraryCategory, Int>

    private val warmAccent = AuroAccent(
        a = ComposeColor(0xFFE06C3A),
        b = ComposeColor(0xFFD94B5C),
        mesh1 = ComposeColor(0xFF4C2118),
        mesh2 = ComposeColor(0xFF1E1328),
        mesh3 = ComposeColor(0xFF381924),
        mesh4 = ComposeColor(0xFF120C14)
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        LibraryRepository.init(context)
        repo = LibraryRepository.getInstance(context)
        prefs = PreferencesManager(context).apply {
            saveCrossfadeDurationMs(4000)
            saveReplayGainMode(1)
            setShowFileFormatEnabled(true)
            setPauseOnHeadsetDisconnectEnabled(true)
            setResumePlaybackEnabled(true)
            addRecentSearch("Midnight")
            addRecentSearch("Daft Punk")
            addRecentSearch("FLAC 24-bit")
        }

        sampleTracks = listOf(
            Track(
                id = 1L,
                title = "Midnight Signals",
                artist = "M83; Susanne Sundfør",
                album = "Hurry Up, We're Dreaming",
                durationMs = 243_000L,
                uri = Uri.parse("content://media/external/audio/media/1"),
                path = "/storage/emulated/0/Music/M83/01_Midnight_Signals.flac",
                folder = "M83",
                genre = "Synthpop",
                year = 2011,
                trackNumber = 1,
                dateAddedSec = 1_735_000_000L,
                playCount = 48,
                lastPlayedTimestamp = 1_735_080_000L,
                rating = 5,
                bitrateKbps = 1042,
                sampleRateHz = 48000,
                formatTag = "FLAC"
            ),
            Track(
                id = 2L,
                title = "Instant Crush",
                artist = "Daft Punk; Julian Casablancas",
                album = "Random Access Memories",
                durationMs = 337_000L,
                uri = Uri.parse("content://media/external/audio/media/2"),
                path = "/storage/emulated/0/Music/DaftPunk/05_Instant_Crush.flac",
                folder = "DaftPunk",
                genre = "Electronic",
                year = 2013,
                trackNumber = 5,
                dateAddedSec = 1_734_900_000L,
                playCount = 39,
                lastPlayedTimestamp = 1_735_070_000L,
                rating = 5,
                bitrateKbps = 980,
                sampleRateHz = 96000,
                formatTag = "FLAC"
            ),
            Track(
                id = 3L,
                title = "Wait",
                artist = "M83",
                album = "Hurry Up, We're Dreaming",
                durationMs = 343_000L,
                uri = Uri.parse("content://media/external/audio/media/3"),
                path = "/storage/emulated/0/Music/M83/02_Wait.flac",
                folder = "M83",
                genre = "Synthpop",
                year = 2011,
                trackNumber = 2,
                dateAddedSec = 1_734_850_000L,
                playCount = 31,
                lastPlayedTimestamp = 1_735_060_000L,
                rating = 4,
                bitrateKbps = 1020,
                sampleRateHz = 48000,
                formatTag = "FLAC"
            ),
            Track(
                id = 4L,
                title = "Intro",
                artist = "M83",
                album = "Hurry Up, We're Dreaming",
                durationMs = 322_000L,
                uri = Uri.parse("content://media/external/audio/media/4"),
                path = "/storage/emulated/0/Music/M83/03_Intro.flac",
                folder = "M83",
                genre = "Synthpop",
                year = 2011,
                trackNumber = 3,
                dateAddedSec = 1_734_800_000L,
                playCount = 27,
                lastPlayedTimestamp = 1_735_050_000L,
                rating = 5,
                bitrateKbps = 995,
                sampleRateHz = 48000,
                formatTag = "FLAC"
            ),
            Track(
                id = 5L,
                title = "Let It Happen",
                artist = "Tame Impala",
                album = "Currents",
                durationMs = 467_000L,
                uri = Uri.parse("content://media/external/audio/media/5"),
                path = "/storage/emulated/0/Music/TameImpala/01_Let_It_Happen.mp3",
                folder = "TameImpala",
                genre = "Psychedelic Pop",
                year = 2015,
                trackNumber = 1,
                dateAddedSec = 1_734_700_000L,
                playCount = 34,
                lastPlayedTimestamp = 1_735_040_000L,
                rating = 5,
                bitrateKbps = 320,
                sampleRateHz = 44100,
                formatTag = "MP3"
            ),
            Track(
                id = 6L,
                title = "Nights",
                artist = "Frank Ocean",
                album = "Blonde",
                durationMs = 307_000L,
                uri = Uri.parse("content://media/external/audio/media/6"),
                path = "/storage/emulated/0/Music/FrankOcean/09_Nights.flac",
                folder = "FrankOcean",
                genre = "R&B",
                year = 2016,
                trackNumber = 9,
                dateAddedSec = 1_734_600_000L,
                playCount = 29,
                lastPlayedTimestamp = 1_735_030_000L,
                rating = 5,
                bitrateKbps = 910,
                sampleRateHz = 44100,
                formatTag = "FLAC"
            ),
            Track(
                id = 7L,
                title = "Veridis Quo",
                artist = "Daft Punk",
                album = "Discovery",
                durationMs = 345_000L,
                uri = Uri.parse("content://media/external/audio/media/7"),
                path = "/storage/emulated/0/Music/DaftPunk/11_Veridis_Quo.wav",
                folder = "DaftPunk",
                genre = "Electronic",
                year = 2001,
                trackNumber = 11,
                dateAddedSec = 1_734_500_000L,
                playCount = 22,
                lastPlayedTimestamp = 1_735_020_000L,
                rating = 4,
                bitrateKbps = 1411,
                sampleRateHz = 44100,
                formatTag = "WAV"
            ),
            Track(
                id = 8L,
                title = "Reckoner",
                artist = "Radiohead",
                album = "In Rainbows",
                durationMs = 290_000L,
                uri = Uri.parse("content://media/external/audio/media/8"),
                path = "/storage/emulated/0/Music/Radiohead/07_Reckoner.flac",
                folder = "Radiohead",
                genre = "Alternative",
                year = 2007,
                trackNumber = 7,
                dateAddedSec = 1_734_400_000L,
                playCount = 19,
                lastPlayedTimestamp = 1_735_010_000L,
                rating = 5,
                bitrateKbps = 950,
                sampleRateHz = 44100,
                formatTag = "FLAC"
            ),
            Track(
                id = 9L,
                title = "Midnight City",
                artist = "M83",
                album = "Hurry Up, We're Dreaming",
                durationMs = 244_000L,
                uri = Uri.parse("content://media/external/audio/media/9"),
                path = "/storage/emulated/0/Music/M83/04_Midnight_City.flac",
                folder = "M83",
                genre = "Synthpop",
                year = 2011,
                trackNumber = 4,
                dateAddedSec = 1_734_300_000L,
                playCount = 52,
                lastPlayedTimestamp = 1_735_090_000L,
                rating = 5,
                bitrateKbps = 1088,
                sampleRateHz = 48000,
                formatTag = "FLAC"
            )
        )

        seedRepositoryTracks(sampleTracks)

        val palettes = mapOf(
            1L to Pair(0xFF9C2E3F.toInt(), 0xFF1D1738.toInt()),
            2L to Pair(0xFFB58238.toInt(), 0xFF1B191C.toInt()),
            3L to Pair(0xFF9C2E3F.toInt(), 0xFF1D1738.toInt()),
            4L to Pair(0xFF9C2E3F.toInt(), 0xFF1D1738.toInt()),
            5L to Pair(0xFF7B3BA8.toInt(), 0xFF202235.toInt()),
            6L to Pair(0xFF2B6F56.toInt(), 0xFF141918.toInt()),
            7L to Pair(0xFF2A5B9E.toInt(), 0xFF111829.toInt()),
            8L to Pair(0xFFC24A2D.toInt(), 0xFF1F1614.toInt()),
            9L to Pair(0xFF9C2E3F.toInt(), 0xFF1D1738.toInt())
        )

        coverArtMap = palettes.mapValues { (id, colors) ->
            val label = sampleTracks.first { it.id == id }.album.take(2).uppercase()
            createEditorialCoverBitmap(colors.first, colors.second, label)
        }
        seedCoverArtCache(coverArtMap)

        samplePlaylists = listOf(
            HomePlaylist(
                id = 101L,
                name = "Noite OLED",
                countText = "24 faixas",
                coverTrack = sampleTracks[0],
                mosaicTracks = listOf(sampleTracks[0], sampleTracks[1], sampleTracks[4], sampleTracks[5])
            ),
            HomePlaylist(
                id = 102L,
                name = "Hi-Res FLAC",
                countText = "18 faixas",
                coverTrack = sampleTracks[1],
                mosaicTracks = listOf(sampleTracks[1], sampleTracks[6], sampleTracks[7], sampleTracks[8])
            )
        )

        sampleCollections = listOf(
            AlbumCollection(
                id = 201L,
                name = "Clássicos 2010s",
                albumCount = 4,
                createdMs = 1_735_000_000_000L,
                previewAlbumNames = listOf("Hurry Up, We're Dreaming", "Random Access Memories", "Currents", "Blonde")
            ),
            AlbumCollection(
                id = 202L,
                name = "Foco & Estudo",
                albumCount = 3,
                createdMs = 1_734_900_000_000L,
                previewAlbumNames = listOf("Discovery", "In Rainbows", "Blonde")
            )
        )

        sampleRecentItems = listOf(
            RecentLibraryItem.AlbumItem("Hurry Up, We're Dreaming", "M83", sampleTracks[0], 1_735_090_000L),
            RecentLibraryItem.AlbumItem("Random Access Memories", "Daft Punk", sampleTracks[1], 1_735_080_000L),
            RecentLibraryItem.AlbumItem("Currents", "Tame Impala", sampleTracks[4], 1_735_070_000L),
            RecentLibraryItem.PlaylistItem(
                playlist = UserPlaylist(101L, "Noite OLED", 24, 1_735_000_000_000L),
                coverTrack = sampleTracks[0],
                timestampSec = 1_735_060_000L,
                mosaicTracks = listOf(sampleTracks[0], sampleTracks[1], sampleTracks[4], sampleTracks[5])
            )
        )

        sampleCategoryCounts = mapOf(
            LibraryCategory.ALL_SONGS to 248,
            LibraryCategory.FOLDERS to 12,
            LibraryCategory.ALBUMS to 34,
            LibraryCategory.ARTISTS to 26,
            LibraryCategory.ALBUM_ARTISTS to 19,
            LibraryCategory.GENRES to 9,
            LibraryCategory.PLAYLISTS to 6,
            LibraryCategory.YEARS to 14,
            LibraryCategory.COMPOSERS to 11
        )
    }

    @Test
    fun capture_01_home() {
        renderAndCapture("01_home") {
            ScaffoldWrapper(NavScreen.Home) {
                AuroHomeScreen(
                    currentTrack = sampleTracks[0],
                    isPlaying = true,
                    recentlyPlayed = sampleTracks.take(5),
                    mostPlayed = sampleTracks,
                    allTracks = sampleTracks,
                    onTrackClick = {},
                    onPlayAll = {},
                    onShuffleAll = {},
                    onResumePlayback = {},
                    onOpenNowPlaying = {},
                    onOpenSettings = {},
                    playlists = samplePlaylists,
                    albumCollections = sampleCollections,
                    albumCoverMap = sampleTracks.groupBy { it.album.lowercase() }.mapValues { it.value.firstOrNull() },
                    libraryRepository = repo,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    fun capture_02_now_playing() {
        renderAndCapture("02_now_playing") {
            AuroTheme(accent = warmAccent, playing = true, reduceMotionOverride = true) {
                AuroNowPlayingScreen(
                    track = sampleTracks[0],
                    isPlaying = true,
                    progressMs = 98_000L,
                    durationMs = sampleTracks[0].durationMs,
                    coverBitmap = coverArtMap[1L],
                    albumNotes = "Produção analógica impecável. Ouvir de fone aberto à noite.",
                    shuffleMode = ShuffleMode.ALL_TRACKS,
                    repeatMode = RepeatMode.ALL,
                    priorityTracks = listOf(sampleTracks[1]),
                    regularTracks = sampleTracks.drop(2),
                    onPlayPause = {},
                    onNext = {},
                    onPrevious = {},
                    onSeek = {},
                    onToggleShuffle = {},
                    onToggleRepeat = {},
                    onCollapse = {},
                    onOpenTrackInfo = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    fun capture_03_library_root() {
        renderAndCapture("03_library_root") {
            ScaffoldWrapper(NavScreen.LibraryRoot) {
                AuroLibraryRootScreen(
                    totalTracksCount = 248,
                    categoryCounts = sampleCategoryCounts,
                    pinnedItems = listOf(
                        GroupItem("Hurry Up, We're Dreaming", "M83", "4 faixas"),
                        GroupItem("Noite OLED", "Playlist", "24 faixas")
                    ),
                    recentLibraryItems = sampleRecentItems,
                    recentlyAddedTracks = sampleTracks,
                    coverTrackFinder = { item ->
                        sampleTracks.firstOrNull { it.album == item.title } ?: sampleTracks.first()
                    },
                    onSelectCategory = {},
                    onSortClick = {},
                    onRescanClick = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    fun capture_04_album_drilldown() {
        val albumTracks = sampleTracks.filter { it.album == "Hurry Up, We're Dreaming" }
        renderAndCapture("04_album_drilldown") {
            ScaffoldWrapper(NavScreen.Drilldown(LibraryCategory.ALBUMS, "Hurry Up, We're Dreaming", "M83")) {
                AuroDrilldownScreen(
                    category = LibraryCategory.ALBUMS,
                    groupTitle = "Hurry Up, We're Dreaming",
                    tracks = albumTracks,
                    currentPlayingId = 1L,
                    onBackToCategoryList = {},
                    onBackToLibraryRoot = {},
                    onPlayAll = {},
                    onShuffleAll = {},
                    onTrackClick = { _, _ -> },
                    onTrackLongClick = {},
                    onTrackMenuClick = {},
                    isPinned = true,
                    showFileFormat = true,
                    albumMeta = MusicDatabase.AlbumMeta(
                        albumKey = "hurry up, we're dreaming",
                        mediaPath = "",
                        isGif = false,
                        notes = "Álbum duplo de 2011."
                    ),
                    onSaveAlbumNotes = {},
                    onAddAlbumToCollection = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    fun capture_05_artist_profile() {
        renderAndCapture("05_artist_profile") {
            ScaffoldWrapper(NavScreen.ArtistProfile("M83")) {
                AuroArtistScreen(
                    artistName = "M83",
                    onBack = {},
                    onNavigateToTracks = {},
                    onNavigateToDiscography = {},
                    onAlbumClick = {},
                    onTrackClick = { _, _ -> },
                    onTrackLongClick = {},
                    onTrackMenuClick = {},
                    onPlayAll = {},
                    onShuffleAll = {},
                    currentPlayingId = 1L,
                    isPinned = true,
                    libraryRepository = repo,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    fun capture_06_search_results() {
        renderAndCapture("06_search_results") {
            ScaffoldWrapper(NavScreen.Search) {
                AuroSearchScreen(
                    searchQuery = "Midnight",
                    onQueryChange = {},
                    allTracks = sampleTracks,
                    currentPlayingId = 1L,
                    preferencesManager = prefs,
                    onTrackClick = { _, _ -> },
                    onTrackMenuClick = {},
                    onAlbumClick = {},
                    onArtistClick = {},
                    onClose = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    fun capture_07_equalizer() {
        val presets = listOf(
            MusicDatabase.EqPreset(1L, "Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f, 0f, 0f, true),
            MusicDatabase.EqPreset(2L, "Warm OLED", listOf(3.5f, 2.5f, 1.0f, 0f, -0.5f, 0.5f, 1.5f, 2.5f, 3.0f, 2.0f), 2.0f, 1.5f, -1.0f, false),
            MusicDatabase.EqPreset(3L, "Vocal Clarity", listOf(-1f, -0.5f, 0f, 1.5f, 3.0f, 3.5f, 2.0f, 1.0f, 0.5f, 0f), 0f, 1.0f, 0f, true),
            MusicDatabase.EqPreset(4L, "Bass Boost", listOf(6f, 5f, 3f, 1f, 0f, 0f, 0f, 0.5f, 1f, 1f), 4f, 0f, -2f, true)
        )
        renderAndCapture("07_equalizer") {
            ScaffoldWrapper(NavScreen.Equalizer) {
                AuroEqualizerScreen(
                    eqEnabled = true,
                    onToggleEq = {},
                    toneEnabled = true,
                    onToggleTone = {},
                    preampDb = -1.0f,
                    onPreampChange = {},
                    bassDb = 2.0f,
                    onBassChange = {},
                    trebleDb = 1.5f,
                    onTrebleChange = {},
                    balance = 0.0f,
                    onBalanceChange = {},
                    isMono = false,
                    onToggleMono = {},
                    bandGains = listOf(3.5f, 2.5f, 1.0f, 0.0f, -0.5f, 0.5f, 1.5f, 2.5f, 3.0f, 2.0f),
                    onBandGainChange = { _, _ -> },
                    activePresetName = "Warm OLED",
                    presets = presets,
                    onSelectPreset = {},
                    onClose = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    fun capture_08_queue() {
        renderAndCapture("08_queue") {
            ScaffoldWrapper(NavScreen.Queue) {
                AuroQueueScreen(
                    priorityTracks = listOf(sampleTracks[1], sampleTracks[4]),
                    regularTracks = sampleTracks,
                    currentTrackId = 1L,
                    onBackClick = {},
                    onTrackClick = { _, _, _ -> },
                    onRemoveTrack = {},
                    onClearQueue = {},
                    onShuffleQueue = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    fun capture_09_settings() {
        renderAndCapture("09_settings") {
            ScaffoldWrapper(NavScreen.Settings) {
                AuroSettingsScreen(
                    preferencesManager = prefs,
                    onBackClick = {},
                    onRescanLibrary = {},
                    selectedFolders = listOf("content://com.android.externalstorage.documents/tree/primary%3AMusic"),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    fun capture_10_menu_sheet() {
        renderAndCapture("10_menu_sheet") {
            ScaffoldWrapper(
                screen = NavScreen.Home,
                overlays = {
                    AuroPowerampMenuSheet(
                        onOpenQueue = {},
                        onOpenEqualizer = {},
                        onOpenSettings = {},
                        onOpenSleepTimer = {},
                        onOpenAudioInfo = {},
                        onRescanLibrary = {},
                        onOpenAbout = {},
                        onDismiss = {}
                    )
                }
            ) {
                AuroHomeScreen(
                    currentTrack = sampleTracks[0],
                    isPlaying = true,
                    recentlyPlayed = sampleTracks.take(5),
                    mostPlayed = sampleTracks,
                    allTracks = sampleTracks,
                    onTrackClick = {},
                    onPlayAll = {},
                    onShuffleAll = {},
                    onResumePlayback = {},
                    onOpenNowPlaying = {},
                    onOpenSettings = {},
                    playlists = samplePlaylists,
                    albumCollections = sampleCollections,
                    albumCoverMap = sampleTracks.groupBy { it.album.lowercase() }.mapValues { it.value.firstOrNull() },
                    libraryRepository = repo,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    fun capture_02b_player_transition_mid() {
        renderAndCapture("02b_player_transition_mid") {
            ScaffoldWrapper(NavScreen.Home, initialPlayerProgress = 0.55f) {
                AuroHomeScreen(
                    currentTrack = sampleTracks[0],
                    isPlaying = true,
                    recentlyPlayed = sampleTracks.take(5),
                    mostPlayed = sampleTracks,
                    allTracks = sampleTracks,
                    onTrackClick = {},
                    onPlayAll = {},
                    onShuffleAll = {},
                    onResumePlayback = {},
                    onOpenNowPlaying = {},
                    onOpenSettings = {},
                    playlists = samplePlaylists,
                    albumCollections = sampleCollections,
                    albumCoverMap = sampleTracks.groupBy { it.album.lowercase() }.mapValues { it.value.firstOrNull() },
                    libraryRepository = repo,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Composable
    private fun ScaffoldWrapper(
        screen: NavScreen,
        initialPlayerProgress: Float? = null,
        overlays: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {},
        content: @Composable (NavScreen) -> Unit
    ) {
        val snackbarState = rememberAuroSnackbarState()
        AuroAppScaffold(
            accent = warmAccent,
            isPlaying = true,
            pauseGifs = false,
            reduceMotionOverride = true,
            currentScreen = screen,
            currentTrack = sampleTracks[0],
            progressMs = 98_000L,
            durationMs = sampleTracks[0].durationMs,
            miniPlayerCover = coverArtMap[1L],
            isSelectionMode = false,
            selectedCount = 0,
            snackbarState = snackbarState,
            onExitSelection = {},
            onSelectionPlayNext = {},
            onSelectionAddToQueue = {},
            onSelectionAddToPlaylist = {},
            onSelectionSelectAll = {},
            onOpenNowPlaying = {},
            onPlayPause = {},
            onNext = {},
            onPrevious = {},
            onHomeClick = {},
            onSearchClick = {},
            onLibraryClick = {},
            onTuneClick = {},
            initialPlayerProgress = initialPlayerProgress,
            nowPlayingOverlay = { transitionState ->
                AuroNowPlayingScreen(
                    track = sampleTracks[0],
                    isPlaying = true,
                    progressMs = 98_000L,
                    durationMs = sampleTracks[0].durationMs,
                    coverBitmap = coverArtMap[1L],
                    shuffleMode = ShuffleMode.ALL_TRACKS,
                    repeatMode = RepeatMode.ALL,
                    priorityTracks = listOf(sampleTracks[1]),
                    regularTracks = sampleTracks.drop(2),
                    onPlayPause = {},
                    onNext = {},
                    onPrevious = {},
                    onSeek = {},
                    onToggleShuffle = {},
                    onToggleRepeat = {},
                    onCollapse = transitionState.onRequestCollapse,
                    onOpenTrackInfo = {},
                    transitionProgressProvider = transitionState.progressProvider,
                    isClosingTransition = transitionState.isClosing,
                    appBackdropLayer = transitionState.appBackdropLayer,
                    appBackdropOrigin = transitionState.appBackdropOrigin,
                    isAppBackdropReady = transitionState.isAppBackdropReady,
                    onExpandFromMini = transitionState.onRequestExpand,
                    onInteractiveDragDelta = transitionState.onInteractiveDragDelta,
                    onInteractiveDragEnd = transitionState.onInteractiveDragEnd,
                    modifier = Modifier.fillMaxSize()
                )
            },
            screenContent = content,
            overlays = overlays
        )
    }

    private fun renderAndCapture(name: String, content: @Composable () -> Unit) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent(content)
        composeRule.mainClock.advanceTimeByFrame()
        // Allow background produceState(Dispatchers.IO) blocks to settle
        Thread.sleep(250)
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onRoot().captureRoboImage(
            filePath = "build/outputs/roborazzi/$name.png"
        )
    }

    private fun seedRepositoryTracks(tracks: List<Track>) {
        val field = LibraryRepository::class.java.getDeclaredField("sharedTracks")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val list = field.get(null) as MutableList<Track>
        synchronized(list) {
            list.clear()
            list.addAll(tracks)
        }
    }

    private fun seedCoverArtCache(bitmaps: Map<Long, Bitmap>) {
        val field = CoverArtLoader::class.java.getDeclaredField("memoryCache")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val cache = field.get(CoverArtLoader) as LruCache<String, Bitmap>
        val commonSizes = listOf(80, 100, 120, 140, 160, 200, 220, 240, 300, 350, 400, 600)
        bitmaps.forEach { (id, bmp) ->
            val thumb = Bitmap.createScaledBitmap(bmp, 160, 160, true)
            commonSizes.forEach { size ->
                cache.put("${id}_$size", thumb)
            }
        }
    }

    private fun createEditorialCoverBitmap(topColor: Int, bottomColor: Int, monogram: String): Bitmap {
        val size = 320
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                topColor, bottomColor, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(58, 255, 255, 255)
        }
        canvas.drawCircle(size * 0.72f, size * 0.28f, size * 0.26f, orbPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(85, 255, 255, 255)
        }
        canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.34f, ringPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = 72f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val yPos = size * 0.5f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(monogram, size * 0.5f, yPos, textPaint)
        return bmp
    }
}
