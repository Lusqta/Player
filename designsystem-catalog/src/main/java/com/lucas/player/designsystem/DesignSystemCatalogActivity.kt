package com.lucas.player.designsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import com.lucas.auro.designsystem.components.AuroDsAlbumGridTile
import com.lucas.auro.designsystem.components.AuroDsToastBanner
import com.lucas.auro.designsystem.components.AuroDsTrackRow
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassIcon
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsGlassText
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassBox
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroBackdropSource
import com.lucas.auro.designsystem.glass.rememberAuroBackdropState
import com.lucas.auro.designsystem.motion.AuroDsNavTransitions
import com.lucas.auro.designsystem.navigation.AuroDsBottomBar
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarActiveStyle
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarMaterial
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarSpec
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarTopBorder
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarTopCurve
import com.lucas.auro.designsystem.navigation.AuroDsNavDestination
import com.lucas.auro.designsystem.overlays.AuroDsAudioFileSpec
import com.lucas.auro.designsystem.overlays.AuroDsAudioInfoSheet
import com.lucas.auro.designsystem.overlays.AuroDsMenuAction
import com.lucas.auro.designsystem.overlays.AuroDsQueueItem
import com.lucas.auro.designsystem.overlays.AuroDsQueueSheet
import com.lucas.auro.designsystem.overlays.AuroDsRepeatMode
import com.lucas.auro.designsystem.overlays.AuroDsTrackMenuSheet
import com.lucas.auro.designsystem.player.AuroDsLyricLine
import com.lucas.auro.designsystem.player.AuroDsLyricsScreen
import com.lucas.auro.designsystem.player.AuroDsMiniPlayer
import com.lucas.auro.designsystem.player.AuroDsPlayerBackdrop
import com.lucas.auro.designsystem.player.AuroDsPlayerMotionPreset
import com.lucas.auro.designsystem.player.AuroDsPlayerTransitionHost
import com.lucas.auro.designsystem.player.rememberAuroPlayerSheetState
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
import com.lucas.auro.designsystem.screens.AuroDsAlbumScreen
import com.lucas.auro.designsystem.screens.AuroDsAlbumTrack
import com.lucas.auro.designsystem.screens.AuroDsArtistAlbumItem
import com.lucas.auro.designsystem.screens.AuroDsArtistScreen
import com.lucas.auro.designsystem.screens.AuroDsBackupState
import com.lucas.auro.designsystem.screens.AuroDsEqPreset
import com.lucas.auro.designsystem.screens.AuroDsEqualizerScreen
import com.lucas.auro.designsystem.screens.AuroDsLibraryCategoryItem
import com.lucas.auro.designsystem.screens.AuroDsLibraryPinItem
import com.lucas.auro.designsystem.screens.AuroDsLibraryRecentItem
import com.lucas.auro.designsystem.screens.AuroDsLibraryScreen
import com.lucas.auro.designsystem.screens.AuroDsSearchAlbumHit
import com.lucas.auro.designsystem.screens.AuroDsSearchArtistHit
import com.lucas.auro.designsystem.screens.AuroDsSearchFilter
import com.lucas.auro.designsystem.screens.AuroDsSearchScreen
import com.lucas.auro.designsystem.screens.AuroDsSearchTrackHit
import com.lucas.auro.designsystem.screens.AuroDsSettingsFolder
import com.lucas.auro.designsystem.screens.AuroDsSettingsScreen
import com.lucas.auro.designsystem.surface.AuroDsSurface
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import com.lucas.auro.designsystem.theme.AuroDsTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class DesignSystemCatalogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CatalogRoot()
        }
    }
}

internal enum class CatalogTab(val label: String, val icon: ImageVector) {
    HOME("Início", Icons.Rounded.Home),
    TOKENS("Tokens", Icons.Rounded.Palette),
    PLAYER("Player", Icons.Rounded.Layers),
    GLASS_LAB("Vidro", Icons.Rounded.AutoAwesome)
}

internal data class SampleAlbum(
    val title: String,
    val artist: String,
    val code: String,
    val durationSec: Int,
    val gradTop: Color,
    val gradBottom: Color,
    val accent: AuroDsAlbumAccent,
    @DrawableRes val drawableRes: Int? = null
)

internal val SAMPLE_ALBUMS = listOf(
    SampleAlbum(
        title = "Used ft. Don Toliver",
        artist = "SZA",
        code = "SOS",
        durationSec = 94,
        gradTop = Color(0xFF285272),
        gradBottom = Color(0xFF0E263F),
        accent = AuroDsAlbumAccent(
            dominant = Color(0xFF1F4E75),
            vibrant = Color(0xFF6BB5E8),
            deepBackdrop = Color(0xFF0E263F)
        ),
        drawableRes = R.drawable.sample_cover_ocean
    ),
    SampleAlbum(
        title = "Hurry Up, We're Dreaming",
        artist = "M83",
        code = "M83",
        durationSec = 243,
        gradTop = Color(0xFFB3395B),
        gradBottom = Color(0xFF2D193C),
        accent = AuroDsAlbumAccent(
            dominant = Color(0xFF8C2D4D),
            vibrant = Color(0xFFFF5C8A),
            deepBackdrop = Color(0xFF1D0C18)
        ),
        drawableRes = R.drawable.sample_cover_crimson
    ),
    SampleAlbum(
        title = "Random Access Memories",
        artist = "Daft Punk",
        code = "RAM",
        durationSec = 278,
        gradTop = Color(0xFFB8862D),
        gradBottom = Color(0xFF23190D),
        accent = AuroDsAlbumAccent(
            dominant = Color(0xFF9C7226),
            vibrant = Color(0xFFFFC857),
            deepBackdrop = Color(0xFF1A1308)
        )
    ),
    SampleAlbum(
        title = "Currents",
        artist = "Tame Impala",
        code = "TI",
        durationSec = 221,
        gradTop = Color(0xFF7B3FB8),
        gradBottom = Color(0xFF1B1433),
        accent = AuroDsAlbumAccent(
            dominant = Color(0xFF68329E),
            vibrant = Color(0xFFB97BFF),
            deepBackdrop = Color(0xFF140D24)
        )
    )
)

internal enum class CatalogHomeRoute {
    FEED,
    ALBUM,
    ARTIST,
    LIBRARY,
    SEARCH,
    EQUALIZER,
    SETTINGS,
    MOTION_LAB
}

internal enum class CatalogOverlaySheet {
    NONE,
    TRACK_MENU,
    QUEUE,
    AUDIO_INFO
}

private val SAMPLE_MENU_ACTIONS = listOf(
    AuroDsMenuAction("queue", "Adicionar à fila", Icons.AutoMirrored.Rounded.QueueMusic, group = 0),
    AuroDsMenuAction("playlist", "Adicionar à playlist", Icons.AutoMirrored.Rounded.PlaylistAdd, group = 0),
    AuroDsMenuAction("album", "Ir ao álbum", Icons.Rounded.Album, group = 1),
    AuroDsMenuAction("artist", "Ir ao artista", Icons.Rounded.Person, group = 1),
    AuroDsMenuAction("audio_info", "Detalhes da faixa e áudio", Icons.Rounded.Info, group = 2)
)

private fun sampleAlbumYear(albumIndex: Int): String = when (albumIndex) {
    0 -> "2022"
    1 -> "2011"
    2 -> "2013"
    else -> "2015"
}

private fun sampleAlbumTracks(albumIndex: Int): List<AuroDsAlbumTrack> = when (albumIndex) {
    0 -> listOf(
        AuroDsAlbumTrack("sza_1", 1, "SOS", "SZA", "1:57", isExplicit = true, albumTitle = "SOS"),
        AuroDsAlbumTrack("sza_2", 2, "Kill Bill", "SZA", "2:33", albumTitle = "SOS"),
        AuroDsAlbumTrack("sza_3", 3, "Seek & Destroy", "SZA", "3:23", isExplicit = true, albumTitle = "SOS"),
        AuroDsAlbumTrack("sza_4", 4, "Low", "SZA", "3:01", isExplicit = true, albumTitle = "SOS"),
        AuroDsAlbumTrack("sza_5", 5, "Love Language", "SZA", "3:03", albumTitle = "SOS"),
        AuroDsAlbumTrack("sza_6", 6, "Blind", "SZA", "2:30", albumTitle = "SOS"),
        AuroDsAlbumTrack("sza_7", 7, "Used ft. Don Toliver", "SZA, Don Toliver", "2:26", albumTitle = "SOS"),
        AuroDsAlbumTrack("sza_8", 8, "Snooze", "SZA", "3:21", albumTitle = "SOS")
    )
    1 -> listOf(
        AuroDsAlbumTrack("m83_1", 1, "Intro", "M83, Zola Jesus", "5:22", albumTitle = "Hurry Up, We're Dreaming"),
        AuroDsAlbumTrack("m83_2", 2, "Midnight City", "M83", "4:03", albumTitle = "Hurry Up, We're Dreaming"),
        AuroDsAlbumTrack("m83_3", 3, "Reunion", "M83", "3:55", albumTitle = "Hurry Up, We're Dreaming"),
        AuroDsAlbumTrack("m83_4", 4, "Wait", "M83", "5:43", albumTitle = "Hurry Up, We're Dreaming"),
        AuroDsAlbumTrack("m83_5", 5, "Raconte-moi une histoire", "M83", "4:04", albumTitle = "Hurry Up, We're Dreaming"),
        AuroDsAlbumTrack("m83_6", 6, "Outro", "M83", "4:07", albumTitle = "Hurry Up, We're Dreaming")
    )
    2 -> listOf(
        AuroDsAlbumTrack("dp_1", 1, "Give Life Back to Music", "Daft Punk", "4:35", albumTitle = "Random Access Memories"),
        AuroDsAlbumTrack("dp_2", 2, "Instant Crush", "Daft Punk, Julian Casablancas", "5:37", albumTitle = "Random Access Memories"),
        AuroDsAlbumTrack("dp_3", 3, "Lose Yourself to Dance", "Daft Punk, Pharrell", "5:53", albumTitle = "Random Access Memories"),
        AuroDsAlbumTrack("dp_4", 4, "Get Lucky", "Daft Punk, Pharrell", "6:09", albumTitle = "Random Access Memories"),
        AuroDsAlbumTrack("dp_5", 5, "Touch", "Daft Punk, Paul Williams", "8:18", albumTitle = "Random Access Memories"),
        AuroDsAlbumTrack("dp_6", 6, "Contact", "Daft Punk", "6:21", albumTitle = "Random Access Memories")
    )
    else -> listOf(
        AuroDsAlbumTrack("ti_1", 1, "Let It Happen", "Tame Impala", "7:46", albumTitle = "Currents"),
        AuroDsAlbumTrack("ti_2", 2, "The Moment", "Tame Impala", "4:15", albumTitle = "Currents"),
        AuroDsAlbumTrack("ti_3", 3, "Yes I'm Changing", "Tame Impala", "4:30", albumTitle = "Currents"),
        AuroDsAlbumTrack("ti_4", 4, "Eventually", "Tame Impala", "5:18", albumTitle = "Currents"),
        AuroDsAlbumTrack("ti_5", 5, "The Less I Know the Better", "Tame Impala", "3:36", albumTitle = "Currents"),
        AuroDsAlbumTrack("ti_6", 6, "New Person, Same Old Mistakes", "Tame Impala", "6:03", albumTitle = "Currents")
    )
}

private fun sampleLyricsForAlbum(albumIndex: Int): List<AuroDsLyricLine> = when (albumIndex) {
    0 -> listOf(
        AuroDsLyricLine("o0", 0L, "Maré calma sob a luz fria da janela"),
        AuroDsLyricLine("o1", 11000L, "O horizonte vira linha no silêncio"),
        AuroDsLyricLine("o2", 22000L, "Deixei o tempo escorrer na ponta do cais"),
        AuroDsLyricLine("o3", 34000L, "Cada onda guarda o eco dessa noite"),
        AuroDsLyricLine("o4", 46000L, "Respirar fundo antes do som voltar"),
        AuroDsLyricLine("o5", 58000L, "As cores mudam quando a sala escurece"),
        AuroDsLyricLine("o6", 70000L, "Nada além do pulso calmo no vidro"),
        AuroDsLyricLine("o7", 82000L, "E a música preenche o quarto inteiro")
    )
    1 -> listOf(
        AuroDsLyricLine("c0", 0L, "Luzes cortando a neblina do palco"),
        AuroDsLyricLine("c1", 32000L, "A cidade inteira acorda à meia-noite"),
        AuroDsLyricLine("c2", 68000L, "Corremos sem olhar para o relógio"),
        AuroDsLyricLine("c3", 104000L, "Ecos distantes vibrando no ar"),
        AuroDsLyricLine("c4", 148000L, "Memórias acendem em tons de carmesim"),
        AuroDsLyricLine("c5", 192000L, "Um último acorde antes do amanhecer")
    )
    else -> listOf(
        AuroDsLyricLine("g0", 0L, "O grave desenha o espaço na sala"),
        AuroDsLyricLine("g1", 35000L, "Sintetizadores giram devagar"),
        AuroDsLyricLine("g2", 72000L, "Luz suave atravessa o vidro escuro"),
        AuroDsLyricLine("g3", 116000L, "O ritmo segue sem pressa até o fim"),
        AuroDsLyricLine("g4", 164000L, "Cada detalhe respira em silêncio")
    )
}

private fun sampleAudioSpec(album: SampleAlbum, albumIndex: Int): AuroDsAudioFileSpec {
    val isFlac = albumIndex == 0 || albumIndex == 2
    val year = sampleAlbumYear(albumIndex)
    return if (isFlac) {
        AuroDsAudioFileSpec(
            title = album.title,
            artist = album.artist,
            album = if (albumIndex == 0) "SOS" else album.title,
            year = year,
            codec = "FLAC (Lossless)",
            qualityTag = "FLAC · 24-bit",
            sampleRate = "96 kHz",
            bitDepth = "24-bit",
            bitrate = "2.842 kbps",
            channels = "Estéreo (2.0)",
            fileSize = "48,6 MB",
            duration = formatTime(album.durationSec),
            filePath = if (albumIndex == 0) {
                "Music/SZA/SOS/07 - Used.flac"
            } else {
                "Music/Daft Punk/RAM/04 - Get Lucky.flac"
            }
        )
    } else {
        AuroDsAudioFileSpec(
            title = album.title,
            artist = album.artist,
            album = album.title,
            year = year,
            codec = "OPUS (VBR)",
            qualityTag = "OPUS · 320",
            sampleRate = "48 kHz",
            bitDepth = "32-bit float",
            bitrate = "320 kbps",
            channels = "Estéreo (2.0)",
            fileSize = "9,4 MB",
            duration = formatTime(album.durationSec),
            filePath = if (albumIndex == 1) {
                "Music/M83/HUWD/02 - Midnight City.opus"
            } else {
                "Music/Tame Impala/Currents/05 - Less I Know.opus"
            }
        )
    }
}

private fun initialQueueItems(): List<AuroDsQueueItem> = listOf(
    AuroDsQueueItem("q1", "Hurry Up, We're Dreaming", "M83", "4:03", albumIndex = 1),
    AuroDsQueueItem("q2", "Random Access Memories", "Daft Punk", "4:38", albumIndex = 2),
    AuroDsQueueItem("q3", "Currents", "Tame Impala", "3:41", albumIndex = 3),
    AuroDsQueueItem("q4", "Kill Bill", "SZA", "2:33", albumIndex = 0),
    AuroDsQueueItem("q5", "Midnight City", "M83", "4:03", albumIndex = 1),
    AuroDsQueueItem("q6", "Get Lucky", "Daft Punk, Pharrell", "6:09", albumIndex = 2)
)

@Composable
internal fun CatalogRoot(
    initialTab: Int = 0,
    initialAlbumIndex: Int = 0,
    animateBackdrop: Boolean = true,
    initialLabMode: Int = 0,
    initialLabTarget: Int = 0,
    initialEditTarget: Int = 0,
    initialTunerSection: Int = 0,
    initialBottomBarSpec: AuroDsBottomBarSpec = AuroDsBottomBarSpec.Default,
    initialMotionPreset: AuroDsPlayerMotionPreset = AuroDsPlayerMotionPreset.FLUID_IOS,
    initialPlayerProgress: Float = 0f,
    initialHomeRoute: CatalogHomeRoute = CatalogHomeRoute.FEED,
    initialOverlaySheet: CatalogOverlaySheet = CatalogOverlaySheet.NONE,
    initialShowLyrics: Boolean = false,
    initialSearchQuery: String = "",
    initialIsFavorite: Boolean = false,
    initialReducedTransparency: Boolean = false,
    initialEditingLibrary: Boolean = false,
    initialEnabledLibraryCategoryIds: Set<String>? = null
) {
    val startAsPlayer = initialTab == CatalogTab.PLAYER.ordinal
    var selectedTab by remember {
        mutableIntStateOf(
            if (startAsPlayer) CatalogTab.HOME.ordinal
            else initialTab.coerceIn(0, CatalogTab.entries.lastIndex)
        )
    }
    var homeRoute by remember { mutableStateOf(initialHomeRoute) }
    var activeSheet by remember { mutableStateOf(initialOverlaySheet) }
    var showLyrics by remember { mutableStateOf(initialShowLyrics) }
    var selectedAlbum by remember { mutableIntStateOf(initialAlbumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)) }
    var isPlaying by remember { mutableStateOf(true) }
    var isFavorite by remember { mutableStateOf(initialIsFavorite) }
    var progress by remember { mutableFloatStateOf(if (initialShowLyrics) 0.28f else 0.045f) }
    var queue by remember { mutableStateOf(initialQueueItems()) }
    var lastClearedQueue by remember { mutableStateOf<List<AuroDsQueueItem>?>(null) }
    var undoQueueMessage by remember { mutableStateOf("Fila limpa") }
    var favoriteTrackIds by remember { mutableStateOf(setOf("sza_2", "m83_2")) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var toastSeq by remember { mutableIntStateOf(0) }
    fun showToast(msg: String) {
        toastMessage = msg
        toastSeq++
    }
    LaunchedEffect(toastSeq) {
        if (toastSeq > 0) {
            delay(2200L)
            toastMessage = null
        }
    }
    var isShuffleEnabled by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(AuroDsRepeatMode.OFF) }
    var tunedMiniGlassSpec by remember { mutableStateOf(AuroDsOrganicGlassSpec.Crystal) }
    var tunedButtonGlassSpec by remember { mutableStateOf(AuroDsOrganicGlassSpec.Buttons) }
    var tunedShadowSpec by remember { mutableStateOf(AuroDsGlassShadowSpec.Default) }
    var reducedTransparency by remember { mutableStateOf(initialReducedTransparency) }
    var bottomBarSpec by remember { mutableStateOf(initialBottomBarSpec) }
    var motionPreset by remember { mutableStateOf(initialMotionPreset) }

    // Etapa 5 interactive state
    var libraryCategories by remember { mutableStateOf(sampleLibraryCategories()) }
    var enabledLibraryCategoryIds by remember(initialEnabledLibraryCategoryIds) {
        mutableStateOf(initialEnabledLibraryCategoryIds ?: libraryCategories.map { it.id }.toSet())
    }
    val essentialLibraryCategoryIds = remember {
        setOf("all_songs", "folders", "albums", "artists", "playlists", "top_rated")
    }
    var searchQuery by remember { mutableStateOf(initialSearchQuery) }
    var searchFilter by remember { mutableStateOf(AuroDsSearchFilter.ALL) }
    var recentQueries by remember { mutableStateOf(listOf("SZA", "Midnight City", "Daft Punk", "FLAC")) }
    val eqPresets = remember { sampleEqPresets() }
    var activePresetId by remember { mutableStateOf("studio") }
    var eqEnabled by remember { mutableStateOf(true) }
    var eqBandGains by remember { mutableStateOf(eqPresets.first { it.id == "studio" }.gains) }
    var eqPreampDb by remember { mutableFloatStateOf(1.0f) }
    var eqToneEnabled by remember { mutableStateOf(true) }
    var eqBassDb by remember { mutableFloatStateOf(2.0f) }
    var eqTrebleDb by remember { mutableFloatStateOf(1.5f) }
    var eqBalance by remember { mutableFloatStateOf(0f) }
    var eqMono by remember { mutableStateOf(false) }
    var settingsFolders by remember { mutableStateOf(sampleSettingsFolders()) }
    var gaplessEnabled by remember { mutableStateOf(true) }
    var pauseOnDisconnect by remember { mutableStateOf(true) }
    var resumeOnConnect by remember { mutableStateOf(false) }
    var showFileFormat by remember { mutableStateOf(true) }
    var pauseGifs by remember { mutableStateOf(false) }
    val backupState by remember { mutableStateOf(AuroDsBackupState.IDLE) }

    val sheetState = rememberAuroPlayerSheetState(
        initialProgress = if (startAsPlayer) 1f else initialPlayerProgress
    )
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberSystemReduceMotion()

    BackHandler(
        enabled = activeSheet != CatalogOverlaySheet.NONE ||
            showLyrics ||
            sheetState.isExpanded ||
            (tabsIndexIsHome(selectedTab) && homeRoute != CatalogHomeRoute.FEED)
    ) {
        when {
            activeSheet != CatalogOverlaySheet.NONE -> activeSheet = CatalogOverlaySheet.NONE
            showLyrics -> showLyrics = false
            sheetState.isExpanded -> scope.launch { sheetState.collapse(motionPreset, reduceMotion) }
            homeRoute != CatalogHomeRoute.FEED -> homeRoute = CatalogHomeRoute.FEED
        }
    }

    val currentAlbum = SAMPLE_ALBUMS[selectedAlbum]
    val elapsedSec = (currentAlbum.durationSec * progress).toInt()
    val tabs = CatalogTab.entries
    val destinations = remember {
        tabs.map { tab ->
            AuroDsNavDestination(id = tab.name, label = tab.label, icon = tab.icon)
        }
    }

    val homeListState = rememberLazyListState()
    val albumListState = rememberLazyListState()
    val artistListState = rememberLazyListState()
    val libraryListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val homeBackdropState = rememberAuroBackdropState(
        backgroundColor = Color.Black
    ) {
        when (homeRoute) {
            CatalogHomeRoute.FEED -> {
                homeListState.firstVisibleItemIndex
                homeListState.firstVisibleItemScrollOffset
            }
            CatalogHomeRoute.ALBUM -> {
                albumListState.firstVisibleItemIndex
                albumListState.firstVisibleItemScrollOffset
            }
            CatalogHomeRoute.ARTIST -> {
                artistListState.firstVisibleItemIndex
                artistListState.firstVisibleItemScrollOffset
            }
            CatalogHomeRoute.LIBRARY -> {
                libraryListState.firstVisibleItemIndex
                libraryListState.firstVisibleItemScrollOffset
            }
            CatalogHomeRoute.SEARCH -> {
                searchListState.firstVisibleItemIndex
                searchListState.firstVisibleItemScrollOffset
            }
            CatalogHomeRoute.EQUALIZER,
            CatalogHomeRoute.SETTINGS,
            CatalogHomeRoute.MOTION_LAB -> Unit
        }
    }
    val sheetBackdropState = rememberAuroBackdropState(
        backgroundColor = Color.Black
    ) {
        listOf(selectedAlbum, selectedTab, homeRoute, showLyrics, progress, sheetState.progress).size
    }

    val albumTracks = remember(selectedAlbum) { sampleAlbumTracks(selectedAlbum) }
    val activeTrackId = remember(selectedAlbum, albumTracks) {
        when (selectedAlbum) {
            0 -> "sza_7"
            1 -> "m83_2"
            2 -> "dp_4"
            else -> "ti_5"
        }
    }
    val lyricsLines = remember(selectedAlbum) { sampleLyricsForAlbum(selectedAlbum) }
    val activeLyricIndex = remember(lyricsLines, progress, currentAlbum.durationSec) {
        val elapsedMs = (currentAlbum.durationSec * progress * 1000f).toLong()
        val idx = lyricsLines.indexOfLast { it.timestampMs <= elapsedMs }
        if (idx >= 0) idx else 0
    }
    val audioSpec = remember(currentAlbum, selectedAlbum) { sampleAudioSpec(currentAlbum, selectedAlbum) }

    val lyricsDragFraction = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(showLyrics) {
        if (showLyrics) lyricsDragFraction.floatValue = 0f
    }
    val lyricsBackdropScale = animateFloatAsState(
        targetValue = if (showLyrics && !reduceMotion) 0.95f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 1.0f, stiffness = 360f),
        label = "lyricsHostScale"
    )

    AuroDsTheme(albumAccent = currentAlbum.accent, animateAmbient = animateBackdrop) {
        Box(modifier = Modifier.fillMaxSize().background(AuroDs.colors.background)) {
            // Live backdrop sibling recorded only while a frosted glass sheet is visible
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .auroBackdropSource(
                        state = sheetBackdropState,
                        backgroundColor = AuroDs.colors.background,
                        enabled = activeSheet != CatalogOverlaySheet.NONE
                    )
            ) {
                AuroDsPlayerTransitionHost(
                    sheetState = sheetState,
                    motionPreset = motionPreset,
                    title = currentAlbum.title,
                    artist = currentAlbum.artist,
                    playbackProgress = progress,
                    elapsedLabel = formatTime(elapsedSec),
                    durationLabel = formatTime(currentAlbum.durationSec),
                    isPlaying = isPlaying,
                    isFavorite = isFavorite,
                    albumAccent = currentAlbum.accent,
                    glassSpec = tunedMiniGlassSpec,
                    buttonGlassSpec = tunedButtonGlassSpec,
                    shadowSpec = tunedShadowSpec,
                    reducedTransparency = reducedTransparency,
                    animateBackdrop = animateBackdrop,
                    backdropState = homeBackdropState,
                    trackKey = selectedAlbum,
                    showMiniPlayer = tabs[selectedTab] == CatalogTab.HOME &&
                        homeRoute != CatalogHomeRoute.EQUALIZER &&
                        homeRoute != CatalogHomeRoute.SETTINGS &&
                        homeRoute != CatalogHomeRoute.MOTION_LAB,
                    bottomBar = {
                        if (tabs[selectedTab] != CatalogTab.HOME ||
                            (homeRoute != CatalogHomeRoute.EQUALIZER &&
                                homeRoute != CatalogHomeRoute.SETTINGS &&
                                homeRoute != CatalogHomeRoute.MOTION_LAB)
                        ) {
                            AuroDsBottomBar(
                                destinations = destinations,
                                selectedIndex = if (sheetState.isExpanded) CatalogTab.PLAYER.ordinal else selectedTab,
                                onSelect = { idx ->
                                    activeSheet = CatalogOverlaySheet.NONE
                                    showLyrics = false
                                    if (tabs[idx] == CatalogTab.PLAYER) {
                                        scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                    } else {
                                        if (tabs[idx] == CatalogTab.HOME && selectedTab == CatalogTab.HOME.ordinal) {
                                            homeRoute = CatalogHomeRoute.FEED
                                        }
                                        selectedTab = idx
                                        if (sheetState.isOverlayActive) {
                                            scope.launch { sheetState.collapse(motionPreset, reduceMotion) }
                                        }
                                    }
                                },
                                backdropState = if (tabs[selectedTab] == CatalogTab.HOME) homeBackdropState else null,
                                spec = bottomBarSpec,
                                reducedTransparency = reducedTransparency
                            )
                        }
                    },
                    onMenuClick = { activeSheet = CatalogOverlaySheet.TRACK_MENU },
                    onFavoriteClick = { isFavorite = !isFavorite },
                    onSeek = { progress = it },
                    onPrevious = {
                        selectedAlbum = (selectedAlbum - 1 + SAMPLE_ALBUMS.size) % SAMPLE_ALBUMS.size
                    },
                    onPlayPause = { isPlaying = !isPlaying },
                    onNext = {
                        selectedAlbum = (selectedAlbum + 1) % SAMPLE_ALBUMS.size
                    },
                    onLyricsClick = { showLyrics = true },
                    onQueueClick = { activeSheet = CatalogOverlaySheet.QUEUE },
                    onTitleClick = {
                        selectedTab = CatalogTab.HOME.ordinal
                        homeRoute = CatalogHomeRoute.ALBUM
                        showLyrics = false
                        scope.launch { sheetState.collapse(motionPreset, reduceMotion) }
                    },
                    onArtistClick = {
                        selectedTab = CatalogTab.HOME.ordinal
                        homeRoute = CatalogHomeRoute.ARTIST
                        showLyrics = false
                        scope.launch { sheetState.collapse(motionPreset, reduceMotion) }
                    },
                    artwork = {
                        FullBleedAlbumArtwork(album = currentAlbum)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val base = lyricsBackdropScale.value
                            val drag = lyricsDragFraction.floatValue
                            val s = if (showLyrics) {
                                base + (1f - base) * drag
                            } else {
                                maxOf(base, 1f - (1f - base) * (1f - drag))
                            }
                            scaleX = s
                            scaleY = s
                        }
                ) {
                    when (tabs[selectedTab]) {
                        CatalogTab.HOME -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(AuroDs.colors.background)
                                .auroBackdropSource(homeBackdropState, AuroDs.colors.background)
                        ) {
                            AnimatedContent(
                                targetState = homeRoute,
                                transitionSpec = {
                                    val forward = targetState != CatalogHomeRoute.FEED &&
                                        routeDepth(targetState) >= routeDepth(initialState)
                                    if (forward) {
                                        AuroDsNavTransitions.pushTransform(reduceMotion)
                                    } else {
                                        AuroDsNavTransitions.popTransform(reduceMotion)
                                    }
                                },
                                label = "homeRouteNav"
                            ) { route ->
                                when (route) {
                                CatalogHomeRoute.FEED -> Etapa2HomeBalancedScreen(
                                    albums = SAMPLE_ALBUMS,
                                    selectedIndex = selectedAlbum,
                                    isPlaying = isPlaying,
                                    listState = homeListState,
                                    bottomBarSpec = bottomBarSpec,
                                    motionPreset = motionPreset,
                                    onBottomBarSpecChange = { bottomBarSpec = it },
                                    onMotionPresetChange = { motionPreset = it },
                                    onSelectAlbum = {
                                        selectedAlbum = it
                                        homeRoute = CatalogHomeRoute.ALBUM
                                    },
                                    onOpenPlayer = {
                                        scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                    },
                                    onOpenAlbum = { homeRoute = CatalogHomeRoute.ALBUM },
                                    onOpenArtist = { homeRoute = CatalogHomeRoute.ARTIST },
                                    onOpenMenu = { activeSheet = CatalogOverlaySheet.TRACK_MENU },
                                    onOpenQueue = { activeSheet = CatalogOverlaySheet.QUEUE },
                                    onOpenLyrics = {
                                        showLyrics = true
                                        scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                    },
                                    onOpenAudioInfo = { activeSheet = CatalogOverlaySheet.AUDIO_INFO },
                                    onOpenLibrary = { homeRoute = CatalogHomeRoute.LIBRARY },
                                    onOpenSearch = { homeRoute = CatalogHomeRoute.SEARCH },
                                    onOpenEqualizer = { homeRoute = CatalogHomeRoute.EQUALIZER },
                                    onOpenSettings = { homeRoute = CatalogHomeRoute.SETTINGS },
                                    onOpenMotionLab = { homeRoute = CatalogHomeRoute.MOTION_LAB }
                                )

                                CatalogHomeRoute.LIBRARY -> AuroDsLibraryScreen(
                                    totalTracksCount = 1284,
                                    folderSummary = null,
                                    categories = libraryCategories,
                                    pinnedItems = remember { sampleLibraryPins() },
                                    recentItems = remember { sampleLibraryRecents() },
                                    glassSpec = tunedButtonGlassSpec,
                                    reducedTransparency = reducedTransparency,
                                    enabledCategoryIds = enabledLibraryCategoryIds,
                                    essentialCategoryIds = essentialLibraryCategoryIds,
                                    initialEditingCategories = initialEditingLibrary,
                                    onEnabledCategoryIdsChange = { enabledLibraryCategoryIds = it },
                                    onReorderCategories = { libraryCategories = it },
                                    listState = libraryListState,
                                    onShuffleAll = {
                                        isPlaying = true
                                        scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                    },
                                    onSettingsClick = { homeRoute = CatalogHomeRoute.SETTINGS },
                                    onCategoryClick = { cat ->
                                        when (cat.id) {
                                            "albums" -> homeRoute = CatalogHomeRoute.ALBUM
                                            "artists" -> homeRoute = CatalogHomeRoute.ARTIST
                                            else -> homeRoute = CatalogHomeRoute.ALBUM
                                        }
                                    },
                                    onPinClick = { pin ->
                                        selectedAlbum = pin.albumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)
                                        homeRoute = CatalogHomeRoute.ALBUM
                                    },
                                    onRecentClick = { recent ->
                                        selectedAlbum = recent.albumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)
                                        homeRoute = CatalogHomeRoute.ALBUM
                                    },
                                    pinArtwork = { pin ->
                                        FullBleedAlbumArtwork(album = SAMPLE_ALBUMS[pin.albumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)])
                                    },
                                    recentArtwork = { recent ->
                                        FullBleedAlbumArtwork(album = SAMPLE_ALBUMS[recent.albumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)])
                                    }
                                )

                                CatalogHomeRoute.SEARCH -> {
                                    val q = searchQuery.trim().lowercase()
                                    val allSearchArtists = remember { sampleSearchArtists() }
                                    val allSearchAlbums = remember { sampleSearchAlbums() }
                                    val allSearchTracks = remember { sampleSearchTracks() }
                                    val matchedArtists = remember(q) {
                                        if (q.isEmpty()) emptyList()
                                        else allSearchArtists.filter { it.name.lowercase().contains(q) }
                                    }
                                    val matchedAlbums = remember(q) {
                                        if (q.isEmpty()) emptyList()
                                        else allSearchAlbums.filter {
                                            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
                                        }
                                    }
                                    val matchedTracks = remember(q) {
                                        if (q.isEmpty()) emptyList()
                                        else allSearchTracks.filter {
                                            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
                                        }
                                    }
                                    AuroDsSearchScreen(
                                        query = searchQuery,
                                        onQueryChange = { searchQuery = it },
                                        selectedFilter = searchFilter,
                                        onFilterChange = { searchFilter = it },
                                        recentQueries = recentQueries,
                                        onRecentQueryClick = { searchQuery = it },
                                        onRemoveRecentQuery = { term ->
                                            recentQueries = recentQueries.filterNot { it == term }
                                        },
                                        onClearRecentQueries = { recentQueries = emptyList() },
                                        recentAlbums = allSearchAlbums,
                                        matchedArtists = matchedArtists,
                                        matchedAlbums = matchedAlbums,
                                        matchedTracks = matchedTracks,
                                        activeTrackId = activeTrackId,
                                        glassSpec = tunedButtonGlassSpec,
                                        reducedTransparency = reducedTransparency,
                                        listState = searchListState,
                                        favoriteTrackIds = favoriteTrackIds,
                                        isPlaying = isPlaying,
                                        onTrackSwipeQueue = { hit ->
                                            queue = queue + AuroDsQueueItem(
                                                id = "q_${System.nanoTime()}",
                                                title = hit.title,
                                                artist = hit.artist,
                                                durationLabel = hit.durationLabel,
                                                albumIndex = hit.albumIndex
                                            )
                                            showToast("\"${hit.title}\" adicionada à fila")
                                        },
                                        onTrackSwipeFavorite = { hit ->
                                            val added = hit.id !in favoriteTrackIds
                                            favoriteTrackIds = if (added) favoriteTrackIds + hit.id else favoriteTrackIds - hit.id
                                            showToast(if (added) "Adicionada aos favoritos" else "Removida dos favoritos")
                                        },
                                        onBack = { homeRoute = CatalogHomeRoute.FEED },
                                        onArtistClick = { hit ->
                                            selectedAlbum = hit.albumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)
                                            homeRoute = CatalogHomeRoute.ARTIST
                                        },
                                        onAlbumClick = { hit ->
                                            selectedAlbum = hit.albumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)
                                            homeRoute = CatalogHomeRoute.ALBUM
                                        },
                                        onTrackClick = { hit ->
                                            selectedAlbum = hit.albumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)
                                            isPlaying = true
                                            scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                        },
                                        onTrackMenuClick = { activeSheet = CatalogOverlaySheet.TRACK_MENU },
                                        artwork = { idx ->
                                            FullBleedAlbumArtwork(album = SAMPLE_ALBUMS[idx.coerceIn(0, SAMPLE_ALBUMS.lastIndex)])
                                        },
                                        artistArtwork = { hit ->
                                            if (hit.albumIndex == 1) {
                                                Image(
                                                    painter = painterResource(R.drawable.sample_artist_portrait),
                                                    contentDescription = hit.name,
                                                    contentScale = ContentScale.Crop,
                                                    alignment = Alignment.TopCenter,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                FullBleedAlbumArtwork(album = SAMPLE_ALBUMS[hit.albumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)])
                                            }
                                        }
                                    )
                                }

                                CatalogHomeRoute.EQUALIZER -> AuroDsEqualizerScreen(
                                    eqEnabled = eqEnabled,
                                    onToggleEq = { eqEnabled = it },
                                    bandGains = eqBandGains,
                                    onBandGainChange = { idx, gain ->
                                        activePresetId = "custom"
                                        eqBandGains = eqBandGains.toMutableList().also { it[idx] = gain }
                                    },
                                    presets = eqPresets,
                                    activePresetId = activePresetId,
                                    onSelectPreset = { preset ->
                                        activePresetId = preset.id
                                        eqBandGains = preset.gains
                                    },
                                    preampDb = eqPreampDb,
                                    onPreampChange = { eqPreampDb = it },
                                    toneEnabled = eqToneEnabled,
                                    onToggleTone = { eqToneEnabled = it },
                                    bassDb = eqBassDb,
                                    onBassChange = { eqBassDb = it },
                                    trebleDb = eqTrebleDb,
                                    onTrebleChange = { eqTrebleDb = it },
                                    balance = eqBalance,
                                    onBalanceChange = { eqBalance = it },
                                    isMono = eqMono,
                                    onToggleMono = { eqMono = it },
                                    onSavePreset = { activePresetId = "studio" },
                                    onResetEq = {
                                        activePresetId = "flat"
                                        eqBandGains = List(10) { 0f }
                                        eqPreampDb = 0f
                                        eqBassDb = 0f
                                        eqTrebleDb = 0f
                                        eqBalance = 0f
                                    },
                                    onBack = { homeRoute = CatalogHomeRoute.FEED },
                                    glassSpec = tunedButtonGlassSpec,
                                    reducedTransparency = reducedTransparency
                                )

                                CatalogHomeRoute.SETTINGS -> AuroDsSettingsScreen(
                                    folders = settingsFolders,
                                    onAddFolder = {},
                                    onRemoveFolder = { removed ->
                                        settingsFolders = settingsFolders.filterNot { it.id == removed.id }
                                    },
                                    onRescanLibrary = {},
                                    gaplessEnabled = gaplessEnabled,
                                    onGaplessChange = { gaplessEnabled = it },
                                    pauseOnDisconnect = pauseOnDisconnect,
                                    onPauseOnDisconnectChange = { pauseOnDisconnect = it },
                                    resumeOnConnect = resumeOnConnect,
                                    onResumeOnConnectChange = { resumeOnConnect = it },
                                    showFileFormat = showFileFormat,
                                    onShowFileFormatChange = { showFileFormat = it },
                                    pauseGifs = pauseGifs,
                                    onPauseGifsChange = { pauseGifs = it },
                                    backupState = backupState,
                                    onExportBackup = {},
                                    onRestoreBackup = {},
                                    onBack = { homeRoute = CatalogHomeRoute.FEED },
                                    glassSpec = tunedButtonGlassSpec,
                                    reducedTransparency = reducedTransparency
                                )

                                CatalogHomeRoute.MOTION_LAB -> MotionAuditLabScreen(
                                    albums = SAMPLE_ALBUMS,
                                    glassSpec = tunedButtonGlassSpec,
                                    reducedTransparency = reducedTransparency,
                                    onBack = { homeRoute = CatalogHomeRoute.FEED }
                                )

                                CatalogHomeRoute.ALBUM -> AuroDsAlbumScreen(
                                    title = if (selectedAlbum == 0) "SOS" else currentAlbum.title,
                                    artist = currentAlbum.artist,
                                    year = sampleAlbumYear(selectedAlbum),
                                    summaryLabel = "${albumTracks.size} faixas",
                                    footerLabel = "${albumTracks.size} faixas · 26 min · ${audioSpec.qualityTag} / ${audioSpec.sampleRate}",
                                    tracks = albumTracks,
                                    activeTrackId = activeTrackId,
                                    isFavorite = isFavorite,
                                    reducedTransparency = reducedTransparency,
                                    glassSpec = tunedButtonGlassSpec,
                                    shadowSpec = tunedShadowSpec,
                                    albumAccent = currentAlbum.accent,
                                    listState = albumListState,
                                    favoriteTrackIds = favoriteTrackIds,
                                    isPlaying = isPlaying,
                                    onTrackSwipeQueue = { track ->
                                        queue = queue + AuroDsQueueItem(
                                            id = "q_${System.nanoTime()}",
                                            title = track.title,
                                            artist = track.artist,
                                            durationLabel = track.durationLabel,
                                            albumIndex = selectedAlbum
                                        )
                                        showToast("\"${track.title}\" adicionada à fila")
                                    },
                                    onTrackSwipeFavorite = { track ->
                                        val added = track.id !in favoriteTrackIds
                                        favoriteTrackIds = if (added) favoriteTrackIds + track.id else favoriteTrackIds - track.id
                                        showToast(if (added) "Adicionada aos favoritos" else "Removida dos favoritos")
                                    },
                                    onBack = { homeRoute = CatalogHomeRoute.FEED },
                                    onArtistClick = { homeRoute = CatalogHomeRoute.ARTIST },
                                    onPlayAll = {
                                        isPlaying = true
                                        scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                    },
                                    onShuffle = {
                                        isPlaying = true
                                        scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                    },
                                    onFavoriteClick = { isFavorite = !isFavorite },
                                    onMenuClick = { activeSheet = CatalogOverlaySheet.TRACK_MENU },
                                    onTrackClick = {
                                        isPlaying = true
                                        scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                    },
                                    onTrackMenuClick = { activeSheet = CatalogOverlaySheet.TRACK_MENU }
                                ) {
                                    FullBleedAlbumArtwork(album = currentAlbum)
                                }

                                CatalogHomeRoute.ARTIST -> {
                                    val artistAlbums = remember(selectedAlbum) {
                                        listOf(selectedAlbum, (selectedAlbum + 1) % 4, (selectedAlbum + 2) % 4, (selectedAlbum + 3) % 4)
                                            .map { idx ->
                                                AuroDsArtistAlbumItem(
                                                    id = "alb_$idx",
                                                    title = if (idx == 0) "SOS" else SAMPLE_ALBUMS[idx].title,
                                                    year = sampleAlbumYear(idx),
                                                    albumIndex = idx
                                                )
                                            }
                                    }
                                    AuroDsArtistScreen(
                                        name = currentAlbum.artist,
                                        subtitle = "",
                                        popularTracks = albumTracks.take(5),
                                        albums = artistAlbums,
                                        activeTrackId = activeTrackId,
                                        isFavorite = isFavorite,
                                        reducedTransparency = reducedTransparency,
                                        glassSpec = tunedButtonGlassSpec,
                                        shadowSpec = tunedShadowSpec,
                                        albumAccent = currentAlbum.accent,
                                        listState = artistListState,
                                        favoriteTrackIds = favoriteTrackIds,
                                        onTrackSwipeQueue = { track ->
                                            queue = queue + AuroDsQueueItem(
                                                id = "q_${System.nanoTime()}",
                                                title = track.title,
                                                artist = track.artist,
                                                durationLabel = track.durationLabel,
                                                albumIndex = selectedAlbum
                                            )
                                            showToast("\"${track.title}\" adicionada à fila")
                                        },
                                        onTrackSwipeFavorite = { track ->
                                            val added = track.id !in favoriteTrackIds
                                            favoriteTrackIds = if (added) favoriteTrackIds + track.id else favoriteTrackIds - track.id
                                            showToast(if (added) "Adicionada aos favoritos" else "Removida dos favoritos")
                                        },
                                        onAlbumLongClick = { activeSheet = CatalogOverlaySheet.TRACK_MENU },
                                        isPlaying = isPlaying,
                                        onBack = { homeRoute = CatalogHomeRoute.FEED },
                                        onPlayPopular = {
                                            isPlaying = true
                                            scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                        },
                                        onShuffle = {
                                            isPlaying = true
                                            scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                        },
                                        onFavoriteClick = { isFavorite = !isFavorite },
                                        onMenuClick = { activeSheet = CatalogOverlaySheet.TRACK_MENU },
                                        onTrackClick = {
                                            isPlaying = true
                                            scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                        },
                                        onTrackMenuClick = { activeSheet = CatalogOverlaySheet.TRACK_MENU },
                                        onAlbumClick = { item ->
                                            selectedAlbum = item.albumIndex
                                            homeRoute = CatalogHomeRoute.ALBUM
                                        },
                                        heroArtwork = {
                                            Image(
                                                painter = painterResource(R.drawable.sample_artist_portrait),
                                                contentDescription = currentAlbum.artist,
                                                contentScale = ContentScale.Crop,
                                                alignment = Alignment.TopCenter,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        },
                                        trackArtwork = { FullBleedAlbumArtwork(album = currentAlbum) },
                                        albumTileArtwork = { item ->
                                            FullBleedAlbumArtwork(album = SAMPLE_ALBUMS[item.albumIndex])
                                        }
                                    )
                                }
                            }
                            }
                        }

                        CatalogTab.TOKENS -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(AuroDs.colors.background)
                                .statusBarsPadding()
                                .padding(bottom = 68.dp)
                        ) {
                            Etapa2TokensScreen(
                                albums = SAMPLE_ALBUMS,
                                selectedIndex = selectedAlbum,
                                onSelectAlbum = { selectedAlbum = it }
                            )
                        }

                        CatalogTab.GLASS_LAB -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(AuroDs.colors.background)
                                .statusBarsPadding()
                                .padding(bottom = 68.dp)
                        ) {
                            Etapa3GlassVideoLabScreen(
                                albums = SAMPLE_ALBUMS,
                                selectedIndex = selectedAlbum,
                                isPlaying = isPlaying,
                                miniGlassSpec = tunedMiniGlassSpec,
                                buttonGlassSpec = tunedButtonGlassSpec,
                                shadowSpec = tunedShadowSpec,
                                reducedTransparency = reducedTransparency,
                                onMiniGlassSpecChange = { tunedMiniGlassSpec = it },
                                onButtonGlassSpecChange = { tunedButtonGlassSpec = it },
                                onShadowSpecChange = { tunedShadowSpec = it },
                                onReducedTransparencyChange = { reducedTransparency = it },
                                animateLab = animateBackdrop,
                                initialMode = initialLabMode,
                                initialTarget = initialLabTarget,
                                initialEditTarget = initialEditTarget,
                                initialTunerSection = initialTunerSection,
                                onSelectAlbum = { selectedAlbum = it },
                                onTogglePlay = { isPlaying = !isPlaying },
                                onNext = { selectedAlbum = (selectedAlbum + 1) % SAMPLE_ALBUMS.size },
                                onOpenPlayer = {
                                    scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                                }
                            )
                        }

                        CatalogTab.PLAYER -> Unit
                    }
                }

                // Full-screen synchronized lyrics overlay (4A — A6: A vertical modal rise/exit)
                AnimatedVisibility(
                    visible = showLyrics,
                    enter = AuroDsNavTransitions.modalRiseEnter(reduceMotion),
                    exit = AuroDsNavTransitions.modalRiseExit(reduceMotion),
                    modifier = Modifier.fillMaxSize()
                ) {
                    AuroDsLyricsScreen(
                        title = currentAlbum.title,
                        artist = currentAlbum.artist,
                        lines = lyricsLines,
                        activeLineIndex = activeLyricIndex,
                        progress = progress,
                        elapsedLabel = formatTime(elapsedSec),
                        durationLabel = formatTime(currentAlbum.durationSec),
                        isPlaying = isPlaying,
                        albumAccent = currentAlbum.accent,
                        animateBackdrop = animateBackdrop,
                        reducedTransparency = reducedTransparency,
                        glassSpec = tunedButtonGlassSpec,
                        shadowSpec = tunedShadowSpec,
                        onLineClick = { line ->
                            val durationMs = (currentAlbum.durationSec * 1000f).coerceAtLeast(1f)
                            progress = (line.timestampMs / durationMs).coerceIn(0f, 1f)
                        },
                        onSeek = { progress = it },
                        onPrevious = {
                            selectedAlbum = (selectedAlbum - 1 + SAMPLE_ALBUMS.size) % SAMPLE_ALBUMS.size
                        },
                        onPlayPause = { isPlaying = !isPlaying },
                        onNext = {
                            selectedAlbum = (selectedAlbum + 1) % SAMPLE_ALBUMS.size
                        },
                        onClose = { showLyrics = false },
                        onDragDismissFraction = { lyricsDragFraction.floatValue = it },
                        artwork = { FullBleedAlbumArtwork(album = currentAlbum) }
                    )
                }
            }

            // Dark frosted glass bottom sheets (3A) blurring the live sibling behind them
            AuroDsTrackMenuSheet(
                visible = activeSheet == CatalogOverlaySheet.TRACK_MENU,
                title = currentAlbum.title,
                artist = currentAlbum.artist,
                album = if (selectedAlbum == 0) "SOS" else currentAlbum.title,
                isFavorite = isFavorite,
                actions = SAMPLE_MENU_ACTIONS,
                onToggleFavorite = { isFavorite = !isFavorite },
                onActionClick = { action ->
                    when (action.id) {
                        "queue" -> {
                            lastClearedQueue = null
                            queue = queue + AuroDsQueueItem(
                                id = "q_${System.nanoTime()}",
                                title = currentAlbum.title,
                                artist = currentAlbum.artist,
                                durationLabel = formatTime(currentAlbum.durationSec),
                                albumIndex = selectedAlbum
                            )
                            activeSheet = CatalogOverlaySheet.QUEUE
                        }
                        "album" -> {
                            activeSheet = CatalogOverlaySheet.NONE
                            showLyrics = false
                            selectedTab = CatalogTab.HOME.ordinal
                            homeRoute = CatalogHomeRoute.ALBUM
                            scope.launch { sheetState.collapse(motionPreset, reduceMotion) }
                        }
                        "artist" -> {
                            activeSheet = CatalogOverlaySheet.NONE
                            showLyrics = false
                            selectedTab = CatalogTab.HOME.ordinal
                            homeRoute = CatalogHomeRoute.ARTIST
                            scope.launch { sheetState.collapse(motionPreset, reduceMotion) }
                        }
                        "audio_info", "track_info" -> activeSheet = CatalogOverlaySheet.AUDIO_INFO
                        else -> activeSheet = CatalogOverlaySheet.NONE
                    }
                },
                onDismiss = { activeSheet = CatalogOverlaySheet.NONE },
                backdropState = sheetBackdropState,
                reducedTransparency = reducedTransparency,
                artwork = { FullBleedAlbumArtwork(album = currentAlbum) }
            )

            AuroDsQueueSheet(
                visible = activeSheet == CatalogOverlaySheet.QUEUE,
                nowPlayingTitle = currentAlbum.title,
                nowPlayingArtist = currentAlbum.artist,
                nowPlayingDuration = formatTime(currentAlbum.durationSec),
                queue = queue,
                onSelectItem = { item ->
                    lastClearedQueue = null
                    selectedAlbum = item.albumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)
                    isPlaying = true
                    activeSheet = CatalogOverlaySheet.NONE
                },
                onRemoveItem = { item ->
                    lastClearedQueue = queue
                    undoQueueMessage = "\"${item.title}\" removida da fila"
                    queue = queue.filterNot { it.id == item.id }
                },
                onMoveToNext = { item ->
                    lastClearedQueue = null
                    queue = listOf(item) + queue.filterNot { it.id == item.id }
                    showToast("\"${item.title}\" movida para tocar a seguir")
                },
                onItemLongClick = { activeSheet = CatalogOverlaySheet.TRACK_MENU },
                onClearQueue = {
                    if (queue.isNotEmpty()) {
                        lastClearedQueue = queue
                        undoQueueMessage = "Fila limpa"
                        queue = emptyList()
                    }
                },
                onDismiss = { activeSheet = CatalogOverlaySheet.NONE },
                backdropState = sheetBackdropState,
                reducedTransparency = reducedTransparency,
                glassSpec = tunedButtonGlassSpec,
                shadowSpec = tunedShadowSpec,
                isShuffleEnabled = isShuffleEnabled,
                repeatMode = repeatMode,
                onToggleShuffle = { isShuffleEnabled = !isShuffleEnabled },
                onCycleRepeat = {
                    repeatMode = when (repeatMode) {
                        AuroDsRepeatMode.OFF -> AuroDsRepeatMode.ALL
                        AuroDsRepeatMode.ALL -> AuroDsRepeatMode.ONE
                        AuroDsRepeatMode.ONE -> AuroDsRepeatMode.OFF
                    }
                },
                canUndoClear = lastClearedQueue != null,
                undoMessage = undoQueueMessage,
                onUndoClear = {
                    lastClearedQueue?.let { queue = it }
                    lastClearedQueue = null
                },
                isPlaying = isPlaying,
                nowPlayingArtwork = { FullBleedAlbumArtwork(album = currentAlbum) },
                itemArtwork = { item ->
                    FullBleedAlbumArtwork(album = SAMPLE_ALBUMS[item.albumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)])
                }
            )

            AuroDsAudioInfoSheet(
                visible = activeSheet == CatalogOverlaySheet.AUDIO_INFO,
                spec = audioSpec,
                onDismiss = { activeSheet = CatalogOverlaySheet.NONE },
                backdropState = sheetBackdropState,
                reducedTransparency = reducedTransparency,
                artwork = { FullBleedAlbumArtwork(album = currentAlbum) }
            )

            // Quick feedback pill for G1 swipe actions (Queue / Favorite — A3: A slide & fade)
            AuroDsToastBanner(
                message = toastMessage,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 152.dp)
            )
        }
    }
}

private fun tabsIndexIsHome(tabIndex: Int): Boolean = tabIndex == CatalogTab.HOME.ordinal

private fun routeDepth(route: CatalogHomeRoute): Int = when (route) {
    CatalogHomeRoute.FEED -> 0
    CatalogHomeRoute.LIBRARY,
    CatalogHomeRoute.SEARCH,
    CatalogHomeRoute.EQUALIZER,
    CatalogHomeRoute.SETTINGS,
    CatalogHomeRoute.MOTION_LAB -> 1
    CatalogHomeRoute.ALBUM,
    CatalogHomeRoute.ARTIST -> 2
}

private fun formatTime(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}

private fun sampleLibraryCategories(): List<AuroDsLibraryCategoryItem> = listOf(
    AuroDsLibraryCategoryItem("all_songs", "Todas as músicas", 1284, Icons.Outlined.MusicNote),
    AuroDsLibraryCategoryItem("folders", "Pastas", 18, Icons.Outlined.Folder),
    AuroDsLibraryCategoryItem("albums", "Álbuns", 142, Icons.Outlined.Album),
    AuroDsLibraryCategoryItem("artists", "Artistas", 86, Icons.Outlined.Person),
    AuroDsLibraryCategoryItem("album_artists", "Artistas do álbum", 74, Icons.Outlined.Group),
    AuroDsLibraryCategoryItem("genres", "Gêneros", 19, Icons.AutoMirrored.Outlined.Label),
    AuroDsLibraryCategoryItem("playlists", "Playlists", 12, Icons.AutoMirrored.Outlined.QueueMusic),
    AuroDsLibraryCategoryItem("years", "Anos", 27, Icons.Outlined.CalendarToday),
    AuroDsLibraryCategoryItem("composers", "Compositores", 43, Icons.Outlined.Piano),
    AuroDsLibraryCategoryItem("most_played", "Mais tocadas", 50, Icons.AutoMirrored.Outlined.TrendingUp),
    AuroDsLibraryCategoryItem("recently_added", "Adicionadas recentemente", 36, Icons.Outlined.Schedule),
    AuroDsLibraryCategoryItem("recently_played", "Tocadas recentemente", 24, Icons.Outlined.History),
    AuroDsLibraryCategoryItem("top_rated", "Favoritas", 68, Icons.Outlined.StarOutline)
)

private fun sampleLibraryPins(): List<AuroDsLibraryPinItem> = listOf(
    AuroDsLibraryPinItem("pin_0", "SOS", "SZA", 0),
    AuroDsLibraryPinItem("pin_1", "Hurry Up, We're Dreaming", "M83", 1),
    AuroDsLibraryPinItem("pin_2", "Random Access Memories", "Daft Punk", 2)
)

private fun sampleLibraryRecents(): List<AuroDsLibraryRecentItem> = listOf(
    AuroDsLibraryRecentItem("rec_0", "SOS", "SZA", 0),
    AuroDsLibraryRecentItem("rec_1", "Hurry Up, We're Dreaming", "M83", 1),
    AuroDsLibraryRecentItem("rec_2", "Random Access Memories", "Daft Punk", 2),
    AuroDsLibraryRecentItem("rec_3", "Currents", "Tame Impala", 3)
)

private fun sampleSearchArtists(): List<AuroDsSearchArtistHit> = listOf(
    AuroDsSearchArtistHit("sa_0", "SZA", "", 0),
    AuroDsSearchArtistHit("sa_1", "M83", "", 1),
    AuroDsSearchArtistHit("sa_2", "Daft Punk", "", 2),
    AuroDsSearchArtistHit("sa_3", "Tame Impala", "", 3)
)

private fun sampleSearchAlbums(): List<AuroDsSearchAlbumHit> = listOf(
    AuroDsSearchAlbumHit("salb_0", "SOS", "SZA", "2022", 0),
    AuroDsSearchAlbumHit("salb_1", "Hurry Up, We're Dreaming", "M83", "2011", 1),
    AuroDsSearchAlbumHit("salb_2", "Random Access Memories", "Daft Punk", "2013", 2),
    AuroDsSearchAlbumHit("salb_3", "Currents", "Tame Impala", "2015", 3)
)

private fun sampleSearchTracks(): List<AuroDsSearchTrackHit> = listOf(
    AuroDsSearchTrackHit("sza_1", "SOS", "SZA", "1:57", 0),
    AuroDsSearchTrackHit("sza_3", "Seek & Destroy", "SZA", "3:23", 0),
    AuroDsSearchTrackHit("sza_8", "Snooze", "SZA", "3:21", 0),
    AuroDsSearchTrackHit("sza_7", "Used ft. Don Toliver", "SZA, Don Toliver", "2:26", 0),
    AuroDsSearchTrackHit("m83_2", "Midnight City", "M83", "4:03", 1),
    AuroDsSearchTrackHit("m83_5", "Raconte-moi une histoire", "M83", "4:04", 1),
    AuroDsSearchTrackHit("dp_4", "Get Lucky", "Daft Punk, Pharrell", "6:09", 2),
    AuroDsSearchTrackHit("ti_5", "The Less I Know The Better", "Tame Impala", "3:36", 3)
)

private fun sampleEqPresets(): List<AuroDsEqPreset> = listOf(
    AuroDsEqPreset("flat", "Flat", List(10) { 0f }),
    AuroDsEqPreset("studio", "Estúdio", listOf(3.5f, 2.5f, 1.0f, -0.5f, 0.5f, 1.5f, 2.5f, 3.0f, 2.0f, 1.0f)),
    AuroDsEqPreset("bass", "Graves+", listOf(6.0f, 5.0f, 3.5f, 1.5f, 0.0f, -0.5f, 0.0f, 0.5f, 1.0f, 0.5f)),
    AuroDsEqPreset("vocal", "Vocal", listOf(-2.0f, -1.5f, 0.0f, 2.0f, 3.5f, 4.0f, 3.0f, 1.5f, 0.0f, -1.0f)),
    AuroDsEqPreset("rock", "Rock", listOf(4.5f, 3.5f, 2.0f, 0.0f, -1.0f, 0.5f, 2.5f, 3.5f, 4.0f, 3.0f)),
    AuroDsEqPreset("elec", "Eletrônica", listOf(5.0f, 4.0f, 1.5f, -1.0f, -1.5f, 0.5f, 2.0f, 3.5f, 4.5f, 4.0f)),
    AuroDsEqPreset("late", "Noturno", listOf(2.0f, 1.5f, 0.5f, 0.0f, 1.0f, 1.0f, 0.0f, -1.5f, -2.5f, -3.0f))
)

private fun sampleSettingsFolders(): List<AuroDsSettingsFolder> = listOf(
    AuroDsSettingsFolder("f1", "Música", "/storage/emulated/0/Music", "892 faixas"),
    AuroDsSettingsFolder("f2", "FLAC Lossless", "/storage/emulated/0/Music/FLAC", "392 faixas")
)

@Composable
private fun Etapa2HomeBalancedScreen(
    albums: List<SampleAlbum>,
    selectedIndex: Int,
    listState: LazyListState,
    isPlaying: Boolean = true,
    bottomBarSpec: AuroDsBottomBarSpec,
    motionPreset: AuroDsPlayerMotionPreset,
    onBottomBarSpecChange: (AuroDsBottomBarSpec) -> Unit,
    onMotionPresetChange: (AuroDsPlayerMotionPreset) -> Unit,
    onSelectAlbum: (Int) -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenAudioInfo: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMotionLab: () -> Unit
) {
    val spacing = AuroDs.spacing

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(AuroDs.colors.background),
        contentPadding = PaddingValues(top = 0.dp, bottom = 168.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = spacing.sm, start = spacing.screenHorizontal, end = spacing.screenHorizontal)
            ) {
                Text("Início", style = AuroDs.typography.display, color = AuroDs.colors.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(
                    "OLED puro · Cristal Orgânico · Etapa 5",
                    style = AuroDs.typography.caption,
                    color = AuroDs.colors.textSecondary
                )
                Spacer(Modifier.height(spacing.sm))

                Etapa3BControlsCard(
                    bottomBarSpec = bottomBarSpec,
                    motionPreset = motionPreset,
                    onBottomBarSpecChange = onBottomBarSpecChange,
                    onMotionPresetChange = onMotionPresetChange
                )

                Spacer(Modifier.height(spacing.xs))

                OptionChipRow(label = "Etapa 4") {
                    CompactChip(text = "Álbum", selected = false, onClick = onOpenAlbum)
                    CompactChip(text = "Artista", selected = false, onClick = onOpenArtist)
                    CompactChip(text = "Menu ⋮", selected = false, onClick = onOpenMenu)
                    CompactChip(text = "Fila", selected = false, onClick = onOpenQueue)
                    CompactChip(text = "Letras", selected = false, onClick = onOpenLyrics)
                    CompactChip(text = "Info", selected = false, onClick = onOpenAudioInfo)
                }

                Spacer(Modifier.height(spacing.xs))

                OptionChipRow(label = "Etapa 5") {
                    CompactChip(text = "Biblioteca", selected = false, onClick = onOpenLibrary)
                    CompactChip(text = "Buscar", selected = false, onClick = onOpenSearch)
                    CompactChip(text = "Equalizador", selected = false, onClick = onOpenEqualizer)
                    CompactChip(text = "Ajustes", selected = false, onClick = onOpenSettings)
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AuroDs.shapes.pill)
                        .background(Color.White)
                        .clickable(onClick = onOpenMotionLab)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "✦ Estúdio de Animações (A1–A8)",
                        style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(spacing.md))
                Text(
                    "Álbuns em destaque",
                    style = AuroDs.typography.title,
                    color = AuroDs.colors.textPrimary
                )
                Spacer(Modifier.height(spacing.sm))
            }
        }

        // 2-column balanced square album grid
        val rows = albums.chunked(spacing.albumGridColumns)
        itemsIndexed(rows) { rowIdx, pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.itemGap),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal)
            ) {
                pair.forEachIndexed { colIdx, album ->
                    val actualIdx = rowIdx * spacing.albumGridColumns + colIdx
                    AuroDsAlbumGridTile(
                        title = album.title,
                        artist = album.artist,
                        isSelected = actualIdx == selectedIndex,
                        isPlaying = isPlaying,
                        onClick = { onSelectAlbum(actualIdx) },
                        onLongClick = { onOpenMenu() },
                        modifier = Modifier.weight(1f)
                    ) {
                        FullBleedAlbumArtwork(album = album)
                    }
                }
                if (pair.size < spacing.albumGridColumns) {
                    Spacer(Modifier.weight(1f))
                }
            }
            if (rowIdx < rows.lastIndex) {
                Spacer(Modifier.height(spacing.itemGap))
            }
        }

        // Bright colorful cover strip positioned right behind Mini Player & Progressive Glass Bottom Bar
        item {
            Spacer(Modifier.height(spacing.md))
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.xs)
            ) {
                listOf(albums[1], albums[2], albums[3], albums[0]).forEach { alb ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(168.dp)
                            .clip(AuroDs.shapes.artwork)
                            .clickable { onSelectAlbum(albums.indexOf(alb)) }
                    ) {
                        FullBleedAlbumArtwork(album = alb)
                    }
                }
            }
            Spacer(Modifier.height(spacing.xs))
            Text(
                "Tocadas recentemente",
                style = AuroDs.typography.title,
                color = AuroDs.colors.textPrimary,
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal)
            )
            Spacer(Modifier.height(spacing.xs))
        }

        itemsIndexed(albums) { idx, album ->
            AuroDsTrackRow(
                title = album.title,
                artist = album.artist,
                duration = formatTime(album.durationSec),
                isActive = idx == selectedIndex,
                isPlaying = isPlaying,
                onClick = {
                    onSelectAlbum(idx)
                    onOpenPlayer()
                },
                onLongClick = { onOpenMenu() }
            ) {
                FullBleedAlbumArtwork(album = album)
            }
        }

        // Extra colorful cover strip & rows for continuous progressive blur scroll testing
        item {
            Spacer(Modifier.height(spacing.sm))
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.xs)
            ) {
                listOf(albums[0], albums[2], albums[1], albums[3]).forEach { alb ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(112.dp)
                            .clip(AuroDs.shapes.artwork)
                            .clickable { onSelectAlbum(albums.indexOf(alb)) }
                    ) {
                        FullBleedAlbumArtwork(album = alb)
                    }
                }
            }
        }

        val extraTracks = albums + albums
        itemsIndexed(extraTracks) { idx, album ->
            val actualIdx = idx % albums.size
            AuroDsTrackRow(
                title = "${album.title} (${idx + 1})",
                artist = album.artist,
                duration = formatTime(album.durationSec + idx * 11),
                isActive = false,
                onClick = {
                    onSelectAlbum(actualIdx)
                    onOpenPlayer()
                },
                onLongClick = { onOpenMenu() }
            ) {
                FullBleedAlbumArtwork(album = album)
            }
        }
    }
}

@Composable
private fun Etapa3BControlsCard(
    bottomBarSpec: AuroDsBottomBarSpec,
    motionPreset: AuroDsPlayerMotionPreset,
    onBottomBarSpecChange: (AuroDsBottomBarSpec) -> Unit,
    onMotionPresetChange: (AuroDsPlayerMotionPreset) -> Unit
) {
    AuroDsSurface(
        shape = AuroDs.shapes.medium,
        color = AuroDs.colors.canvasElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Barra & Transição",
                    style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                    color = AuroDs.colors.textPrimary
                )
                Text(
                    text = "Arraste o Mini Player ↑",
                    style = AuroDs.typography.caption,
                    color = AuroDs.albumAccent.vibrant
                )
            }

            OptionChipRow(label = "Barra") {
                AuroDsBottomBarMaterial.entries.forEach { mat ->
                    CompactChip(
                        text = mat.label,
                        selected = bottomBarSpec.material == mat,
                        onClick = { onBottomBarSpecChange(bottomBarSpec.copy(material = mat)) }
                    )
                }
            }

            OptionChipRow(label = "Topo") {
                AuroDsBottomBarTopCurve.entries.forEach { curve ->
                    CompactChip(
                        text = curve.label,
                        selected = bottomBarSpec.topCurve == curve,
                        onClick = { onBottomBarSpecChange(bottomBarSpec.copy(topCurve = curve)) }
                    )
                }
                AuroDsBottomBarTopBorder.entries.forEach { border ->
                    CompactChip(
                        text = border.label,
                        selected = bottomBarSpec.topBorder == border,
                        onClick = { onBottomBarSpecChange(bottomBarSpec.copy(topBorder = border)) }
                    )
                }
            }

            OptionChipRow(label = "Ativo") {
                AuroDsBottomBarActiveStyle.entries.forEach { style ->
                    val label = if (style == AuroDsBottomBarActiveStyle.AUTO) {
                        "Auto (${bottomBarSpec.copy(activeStyle = AuroDsBottomBarActiveStyle.AUTO).resolvedActiveStyle().label})"
                    } else {
                        style.label
                    }
                    CompactChip(
                        text = label,
                        selected = bottomBarSpec.activeStyle == style,
                        onClick = { onBottomBarSpecChange(bottomBarSpec.copy(activeStyle = style)) }
                    )
                }
            }

            OptionChipRow(label = "Motion") {
                AuroDsPlayerMotionPreset.entries.forEach { preset ->
                    CompactChip(
                        text = preset.label,
                        selected = motionPreset == preset,
                        onClick = { onMotionPresetChange(preset) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionChipRow(
    label: String,
    content: @Composable () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = AuroDs.typography.caption,
            color = AuroDs.colors.textTertiary,
            modifier = Modifier.width(44.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun CompactChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(AuroDs.shapes.pill)
            .background(if (selected) Color.White else AuroDs.colors.surfaceVariant)
            .border(
                width = 1.dp,
                color = if (selected) Color.White else AuroDs.colors.border,
                shape = AuroDs.shapes.pill
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = AuroDs.typography.caption.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) Color.Black else AuroDs.colors.textSecondary,
            maxLines = 1
        )
    }
}

/**
 * Interactive organic crystal glass tuner:
 * - Independent editing for Mini Player vs Botões (Player 3+2 deck, Album/Artist/Lyrics circles, Queue capsules).
 * - Fixed live preview stage on top (P&B / Capas / Player / Claro backdrops, pause/resume, album switcher).
 * - Scrollable real-time sliders below with Sólido, Resetar, Copiar (prefixed Mini:/Botões:), and Ver no Player.
 */
@Composable
private fun Etapa3GlassVideoLabScreen(
    albums: List<SampleAlbum>,
    selectedIndex: Int,
    isPlaying: Boolean,
    miniGlassSpec: AuroDsOrganicGlassSpec,
    buttonGlassSpec: AuroDsOrganicGlassSpec,
    shadowSpec: AuroDsGlassShadowSpec,
    reducedTransparency: Boolean,
    onMiniGlassSpecChange: (AuroDsOrganicGlassSpec) -> Unit,
    onButtonGlassSpecChange: (AuroDsOrganicGlassSpec) -> Unit,
    onShadowSpecChange: (AuroDsGlassShadowSpec) -> Unit,
    onReducedTransparencyChange: (Boolean) -> Unit,
    animateLab: Boolean,
    initialMode: Int = 0,
    initialTarget: Int = 0,
    initialEditTarget: Int = 0,
    initialTunerSection: Int = 0,
    onSelectAlbum: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    val active = albums[selectedIndex]
    val clipboardManager = LocalClipboardManager.current
    var mode by remember { mutableIntStateOf(initialMode.coerceIn(0, 3)) } // 0 = P&B, 1 = Capas, 2 = Claro, 3 = Player
    var editTarget by remember { mutableIntStateOf(initialEditTarget.coerceIn(0, 1)) } // 0 = Mini, 1 = Botões
    var previewTarget by remember { mutableIntStateOf(initialTarget.coerceIn(0, 3)) } // 0 = +○□, 1 = Mini, 2 = Auto, 3 = Botões
    var tunerSection by remember { mutableIntStateOf(initialTunerSection.coerceIn(0, 1)) } // 0 = Vidro, 1 = Sombra
    var isLoopRunning by remember { mutableStateOf(animateLab) }
    var copiedFeedback by remember { mutableStateOf(false) }

    val activeGlassSpec = if (editTarget == 0) miniGlassSpec else buttonGlassSpec
    fun setActiveGlassSpec(next: AuroDsOrganicGlassSpec) {
        if (editTarget == 0) onMiniGlassSpecChange(next) else onButtonGlassSpecChange(next)
    }

    // Freeze-frame capable 10s loop phase read strictly in Draw phase
    val phaseState = remember { mutableFloatStateOf(0.12f) }
    val labDriftState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isLoopRunning) {
        if (!isLoopRunning) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = (frameNanos - lastNanos) / 1_000_000_000f
                    val nextPhase = (phaseState.floatValue + dtSec / 10f) % 1f
                    phaseState.floatValue = nextPhase
                    labDriftState.floatValue = sin(nextPhase * 2.0 * PI).toFloat()
                }
                lastNanos = frameNanos
            }
        }
    }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(2500)
            copiedFeedback = false
        }
    }

    val stageBaseColor = if (mode == 3) active.accent.deepBackdrop else Color.Black
    val backdropState = rememberAuroBackdropState(
        backgroundColor = stageBaseColor
    ) {
        @Suppress("UNUSED_EXPRESSION")
        phaseState.floatValue + mode + selectedIndex
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AuroDs.colors.background)
    ) {
        // Top fixed live preview stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(352.dp)
                .background(stageBaseColor)
        ) {
            // Sibling 1: Live animated backdrop recorded into backdropState
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(stageBaseColor)
                    .auroBackdropSource(backdropState, stageBaseColor)
            ) {
                when (mode) {
                    0 -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val t = phaseState.floatValue * 2.0 * PI
                            val w = size.width
                            val h = size.height

                            drawRect(Color.Black)

                            val cx1 = w * (0.76f + 0.52f * cos(t).toFloat())
                            val cy1 = h * (0.34f + 0.36f * sin(t).toFloat())
                            val r1 = size.minDimension * 0.62f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0.00f to Color(0xFFDCDCDC),
                                    0.55f to Color(0xFF9C9C9C),
                                    0.84f to Color(0xFF525252),
                                    0.94f to Color(0xFF1A1A1A),
                                    1.00f to Color.Transparent,
                                    center = Offset(cx1, cy1),
                                    radius = r1
                                ),
                                radius = r1,
                                center = Offset(cx1, cy1)
                            )

                            val cx2 = w * (0.24f + 0.50f * sin(t + 1.1).toFloat())
                            val cy2 = h * (0.70f + 0.28f * cos(t + 0.6).toFloat())
                            val r2 = size.minDimension * 0.46f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0.00f to Color(0xFFE6E6E6),
                                    0.72f to Color(0xFFACACAC),
                                    0.88f to Color(0xFF686868),
                                    0.96f to Color(0xFF202020),
                                    1.00f to Color.Transparent,
                                    center = Offset(cx2, cy2),
                                    radius = r2
                                ),
                                radius = r2,
                                center = Offset(cx2, cy2)
                            )

                            val cx3 = w * (0.50f + 0.65f * sin(t - 0.5).toFloat())
                            val cy3 = h * (0.48f + 0.32f * cos(t + 2.2).toFloat())
                            val r3 = size.minDimension * 0.50f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0.00f to Color.Black,
                                    0.64f to Color.Black.copy(alpha = 0.92f),
                                    0.88f to Color.Black.copy(alpha = 0.38f),
                                    1.00f to Color.Transparent,
                                    center = Offset(cx3, cy3),
                                    radius = r3
                                ),
                                radius = r3,
                                center = Offset(cx3, cy3)
                            )
                        }
                    }

                    1 -> {
                        val drift = (sin(phaseState.floatValue * 2.0 * PI).toFloat() * 0.5f + 0.5f)
                        val shiftIdx = (drift * 2f).toInt()
                        val ordered = listOf(
                            albums[(0 + shiftIdx) % albums.size],
                            albums[(1 + shiftIdx) % albums.size],
                            albums[(2 + shiftIdx) % albums.size],
                            albums[(3 + shiftIdx) % albums.size]
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            ordered.chunked(2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                ) {
                                    pair.forEach { alb ->
                                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                            FullBleedAlbumArtwork(album = alb)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Bright white & light-silver cover stress grid (worst-case contrast test)
                        val brightTiles = listOf(
                            Triple(Color(0xFFFFFFFF), Color(0xFFECEEF3), "BRAT"),
                            Triple(Color(0xFFF7F7FA), Color(0xFFDCDFE7), "PURE"),
                            Triple(Color(0xFFECEEF3), Color(0xFFFFFFFF), "MONO"),
                            Triple(Color(0xFFE5E7EE), Color(0xFFF7F7FA), "WHITE")
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFFFFFFF))
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            brightTiles.chunked(2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                ) {
                                    pair.forEach { (top, bottom, code) ->
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .background(Brush.verticalGradient(listOf(top, bottom)))
                                        ) {
                                            Text(
                                                text = code,
                                                style = AuroDs.typography.display,
                                                color = Color(0xFF1A1C22).copy(alpha = 0.22f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        AuroDsPlayerBackdrop(
                            albumAccent = active.accent,
                            animateBackdrop = false,
                            showHeroArtwork = true,
                            reducedTransparency = reducedTransparency,
                            ambientDriftState = labDriftState,
                            artwork = { FullBleedAlbumArtwork(album = active) }
                        )
                    }
                }
            }

            // Compact top control overlay: background modes + album code (in Player mode) + play/pause
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LabModePill(label = "P&B", selected = mode == 0, onClick = { mode = 0 })
                    LabModePill(label = "Capas", selected = mode == 1, onClick = { mode = 1 })
                    LabModePill(label = "Player", selected = mode == 3, onClick = { mode = 3 })
                    LabModePill(label = "Claro", selected = mode == 2, onClick = { mode = 2 })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (mode == 3) {
                        LabModePill(
                            label = active.code,
                            selected = false,
                            onClick = { onSelectAlbum((selectedIndex + 1) % albums.size) }
                        )
                    }
                    LabModePill(
                        label = if (isLoopRunning) "❚❚" else "▶",
                        selected = !isLoopRunning,
                        onClick = { isLoopRunning = !isLoopRunning }
                    )
                }
            }

            // Active live glass sample centered over the sweeping backdrop
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 34.dp)
                    .fillMaxWidth()
            ) {
                when (previewTarget) {
                    0 -> {
                        AuroDsOrganicGlassBox(
                            backdropState = backdropState,
                            cornerRadius = 38.dp,
                            spec = activeGlassSpec,
                            reducedTransparency = reducedTransparency,
                            modifier = Modifier
                                .width(236.dp)
                                .height(76.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(26.dp),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                RefCapsuleIcons()
                            }
                        }
                    }

                    1 -> {
                        AuroDsMiniPlayer(
                            title = active.title,
                            artist = active.artist,
                            isPlaying = isPlaying,
                            backdropState = backdropState,
                            glassSpec = miniGlassSpec,
                            shadowSpec = shadowSpec,
                            reducedTransparency = reducedTransparency,
                            horizontalMargin = 16.dp,
                            onClick = onOpenPlayer,
                            onPlayPause = onTogglePlay,
                            onNext = onNext
                        ) {
                            FullBleedAlbumArtwork(album = active)
                        }
                    }

                    2 -> {
                        val rawSpec = remember(activeGlassSpec) { activeGlassSpec.withoutAutoProtect() }
                        if (editTarget == 0) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(AuroDs.shapes.pill)
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "Sem proteção (0.00)",
                                            style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                                            color = Color.White
                                        )
                                    }
                                    AuroDsMiniPlayer(
                                        title = active.title,
                                        artist = active.artist,
                                        isPlaying = isPlaying,
                                        backdropState = backdropState,
                                        glassSpec = rawSpec,
                                        shadowSpec = shadowSpec,
                                        reducedTransparency = reducedTransparency,
                                        horizontalMargin = 16.dp,
                                        onClick = onOpenPlayer,
                                        onPlayPause = onTogglePlay,
                                        onNext = onNext
                                    ) {
                                        FullBleedAlbumArtwork(album = active)
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(AuroDs.shapes.pill)
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .border(1.dp, AuroDs.albumAccent.vibrant, AuroDs.shapes.pill)
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "Padrão · Auto Sutil (darken ${"%.2f".format(Locale.US, activeGlassSpec.adaptiveDarken)})",
                                            style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                                            color = Color.White
                                        )
                                    }
                                    AuroDsMiniPlayer(
                                        title = active.title,
                                        artist = active.artist,
                                        isPlaying = isPlaying,
                                        backdropState = backdropState,
                                        glassSpec = activeGlassSpec,
                                        shadowSpec = shadowSpec,
                                        reducedTransparency = reducedTransparency,
                                        horizontalMargin = 16.dp,
                                        onClick = onOpenPlayer,
                                        onPlayPause = onTogglePlay,
                                        onNext = onNext
                                    ) {
                                        FullBleedAlbumArtwork(album = active)
                                    }
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(AuroDs.shapes.pill)
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "Botões sem proteção (0.00)",
                                            style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                                            color = Color.White
                                        )
                                    }
                                    LabTransportRow(
                                        backdropState = backdropState,
                                        spec = rawSpec,
                                        shadowSpec = shadowSpec,
                                        isPlaying = isPlaying,
                                        reducedTransparency = reducedTransparency,
                                        tileHeight = 56.dp,
                                        onTogglePlay = onTogglePlay,
                                        onNext = onNext
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(AuroDs.shapes.pill)
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .border(1.dp, AuroDs.albumAccent.vibrant, AuroDs.shapes.pill)
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "Botões · Auto Sutil (darken ${"%.2f".format(Locale.US, activeGlassSpec.adaptiveDarken)})",
                                            style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                                            color = Color.White
                                        )
                                    }
                                    LabTransportRow(
                                        backdropState = backdropState,
                                        spec = activeGlassSpec,
                                        shadowSpec = shadowSpec,
                                        isPlaying = isPlaying,
                                        reducedTransparency = reducedTransparency,
                                        tileHeight = 56.dp,
                                        onTogglePlay = onTogglePlay,
                                        onNext = onNext
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        val useGlassShadow = !reducedTransparency
                        val circleIcons = listOf(
                            Icons.AutoMirrored.Rounded.ArrowBack to "Voltar",
                            Icons.Rounded.Shuffle to "Aleatório",
                            Icons.Rounded.FavoriteBorder to "Favoritar",
                            Icons.Rounded.MoreVert to "Opções"
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            // Row 1: 4 circular crystal buttons (Album / Artist / Lyrics / Queue style)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                circleIcons.forEach { (icon, desc) ->
                                    AuroDsOrganicGlassBox(
                                        backdropState = backdropState,
                                        topStart = 22.dp,
                                        topEnd = 22.dp,
                                        bottomEnd = 22.dp,
                                        bottomStart = 22.dp,
                                        cornerSmoothing = 0f,
                                        spec = activeGlassSpec,
                                        reducedTransparency = reducedTransparency,
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        AuroDsGlassIcon(
                                            imageVector = icon,
                                            contentDescription = desc,
                                            tint = Color.White,
                                            iconSize = 20.dp,
                                            shadowSpec = shadowSpec,
                                            enableShadow = useGlassShadow,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                    }
                                }
                            }

                            // Row 2: 3 Player transport tiles
                            LabTransportRow(
                                backdropState = backdropState,
                                spec = activeGlassSpec,
                                shadowSpec = shadowSpec,
                                isPlaying = isPlaying,
                                reducedTransparency = reducedTransparency,
                                tileHeight = 76.dp,
                                onTogglePlay = onTogglePlay,
                                onNext = onNext
                            )

                            // Row 3: 2 concentric bottom deck tiles (Letras | Fila)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AuroDsOrganicGlassBox(
                                    backdropState = backdropState,
                                    topStart = 20.dp,
                                    topEnd = 20.dp,
                                    bottomEnd = 20.dp,
                                    bottomStart = 24.dp,
                                    cornerSmoothing = 0.6f,
                                    spec = activeGlassSpec,
                                    reducedTransparency = reducedTransparency,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.align(Alignment.Center)
                                    ) {
                                        AuroDsGlassIcon(
                                            imageVector = Icons.Outlined.ChatBubbleOutline,
                                            contentDescription = null,
                                            tint = Color.White,
                                            iconSize = 17.dp,
                                            shadowSpec = shadowSpec,
                                            enableShadow = useGlassShadow
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        AuroDsGlassText(
                                            text = "Letras",
                                            style = AuroDs.typography.label,
                                            color = Color.White,
                                            shadowSpec = shadowSpec,
                                            enableShadow = useGlassShadow
                                        )
                                    }
                                }
                                AuroDsOrganicGlassBox(
                                    backdropState = backdropState,
                                    topStart = 20.dp,
                                    topEnd = 20.dp,
                                    bottomEnd = 24.dp,
                                    bottomStart = 20.dp,
                                    cornerSmoothing = 0.6f,
                                    spec = activeGlassSpec,
                                    reducedTransparency = reducedTransparency,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.align(Alignment.Center)
                                    ) {
                                        AuroDsGlassIcon(
                                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                            contentDescription = null,
                                            tint = Color.White,
                                            iconSize = 19.dp,
                                            shadowSpec = shadowSpec,
                                            enableShadow = useGlassShadow
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        AuroDsGlassText(
                                            text = "Fila",
                                            style = AuroDs.typography.label,
                                            color = Color.White,
                                            shadowSpec = shadowSpec,
                                            enableShadow = useGlassShadow
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = AuroDs.colors.border)

        // Sticky tuner header: Row A (Target selector) + Row B (Section & Actions)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AuroDs.colors.background)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TunerSectionPill(
                        label = "Mini Player",
                        selected = editTarget == 0,
                        onClick = {
                            editTarget = 0
                            previewTarget = 1
                            copiedFeedback = false
                        }
                    )
                    TunerSectionPill(
                        label = "Botões",
                        selected = editTarget == 1,
                        onClick = {
                            editTarget = 1
                            previewTarget = 3
                            copiedFeedback = false
                        }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LabOutlineActionPill(
                        label = "+○□",
                        selected = previewTarget == 0,
                        onClick = {
                            previewTarget = if (previewTarget == 0) {
                                if (editTarget == 0) 1 else 3
                            } else {
                                0
                            }
                        }
                    )
                    LabOutlineActionPill(
                        label = "Auto",
                        selected = previewTarget == 2,
                        onClick = {
                            previewTarget = if (previewTarget == 2) {
                                if (editTarget == 0) 1 else 3
                            } else {
                                2
                            }
                        }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TunerSectionPill(
                        label = "Vidro",
                        selected = tunerSection == 0,
                        onClick = {
                            tunerSection = 0
                            copiedFeedback = false
                        }
                    )
                    TunerSectionPill(
                        label = "Sombra",
                        selected = tunerSection == 1,
                        onClick = {
                            tunerSection = 1
                            if (previewTarget == 0) {
                                previewTarget = if (editTarget == 0) 1 else 3
                            }
                            copiedFeedback = false
                        }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LabOutlineActionPill(
                        label = "Sólido",
                        selected = reducedTransparency,
                        onClick = { onReducedTransparencyChange(!reducedTransparency) }
                    )
                    LabOutlineActionPill(
                        label = "Resetar",
                        selected = false,
                        onClick = {
                            copiedFeedback = false
                            if (tunerSection == 0) {
                                if (editTarget == 0) {
                                    onMiniGlassSpecChange(AuroDsOrganicGlassSpec.Crystal)
                                } else {
                                    onButtonGlassSpecChange(AuroDsOrganicGlassSpec.Buttons)
                                }
                            } else {
                                onShadowSpecChange(AuroDsGlassShadowSpec.Default)
                            }
                        }
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(AuroDs.shapes.pill)
                            .background(if (copiedFeedback) AuroDs.colors.success else AuroDs.albumAccent.vibrant)
                            .clickable {
                                val summary = if (tunerSection == 0) {
                                    val prefix = if (editTarget == 0) "Mini" else "Botões"
                                    "$prefix: ${activeGlassSpec.toClipboardSummary()}"
                                } else {
                                    shadowSpec.toClipboardSummary()
                                }
                                clipboardManager.setText(AnnotatedString(summary))
                                copiedFeedback = true
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (copiedFeedback) "Copiado ✓" else "Copiar",
                            style = AuroDs.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.Black,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Scrollable real-time parameter sliders
        fun updateGlass(transform: (AuroDsOrganicGlassSpec) -> AuroDsOrganicGlassSpec) {
            copiedFeedback = false
            setActiveGlassSpec(transform(activeGlassSpec))
        }

        fun updateShadow(transform: (AuroDsGlassShadowSpec) -> AuroDsGlassShadowSpec) {
            copiedFeedback = false
            onShadowSpecChange(transform(shadowSpec))
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(AuroDs.colors.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (tunerSection == 0) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 4.dp)
                    ) {
                        Text(
                            text = if (editTarget == 0) {
                                "Mini Player · barra flutuante"
                            } else {
                                "Botões · Player, telas e Fila"
                            },
                            style = AuroDs.typography.caption,
                            color = AuroDs.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            if (editTarget == 1 && buttonGlassSpec.copy(name = "") != miniGlassSpec.copy(name = "")) {
                                LabOutlineActionPill(
                                    label = "Igualar Mini",
                                    selected = false,
                                    onClick = {
                                        copiedFeedback = false
                                        onButtonGlassSpecChange(miniGlassSpec.copy(name = "Cristal · Botões"))
                                    }
                                )
                            }
                            LabOutlineActionPill(
                                label = "Ver no Player",
                                selected = false,
                                onClick = onOpenPlayer
                            )
                        }
                    }
                }
                item {
                    GlassParamSlider(
                        label = "Blur",
                        value = activeGlassSpec.blur.value,
                        range = 0.5f..28f,
                        valueLabel = "${"%.1f".format(Locale.US, activeGlassSpec.blur.value)}dp",
                        onValueChange = { v -> updateGlass { it.copy(blur = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Largura Lente",
                        value = activeGlassSpec.band.value,
                        range = 2f..26f,
                        valueLabel = "${"%.1f".format(Locale.US, activeGlassSpec.band.value)}dp",
                        onValueChange = { v -> updateGlass { it.copy(band = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Dobra Interna",
                        value = activeGlassSpec.bend.value,
                        range = 0f..28f,
                        valueLabel = "${"%.1f".format(Locale.US, activeGlassSpec.bend.value)}dp",
                        onValueChange = { v -> updateGlass { it.copy(bend = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Cáustica (luz)",
                        value = activeGlassSpec.causticStrength,
                        range = 0f..0.90f,
                        valueLabel = "%.2f".format(Locale.US, activeGlassSpec.causticStrength),
                        onValueChange = { v -> updateGlass { it.copy(causticStrength = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Rim Base",
                        value = activeGlassSpec.ambientRim,
                        range = 0f..0.45f,
                        valueLabel = "%.2f".format(Locale.US, activeGlassSpec.ambientRim),
                        onValueChange = { v -> updateGlass { it.copy(ambientRim = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Espessura Rim",
                        value = activeGlassSpec.rimWidth.value,
                        range = 0.3f..2.0f,
                        valueLabel = "${"%.2f".format(Locale.US, activeGlassSpec.rimWidth.value)}dp",
                        onValueChange = { v -> updateGlass { it.copy(rimWidth = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Fumê Neutro",
                        value = activeGlassSpec.smokeAlpha,
                        range = 0f..0.55f,
                        valueLabel = "%.2f".format(Locale.US, activeGlassSpec.smokeAlpha),
                        onValueChange = { v -> updateGlass { it.copy(smokeAlpha = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Volume Vidro",
                        value = activeGlassSpec.glassLift,
                        range = 0f..0.22f,
                        valueLabel = "%.3f".format(Locale.US, activeGlassSpec.glassLift),
                        onValueChange = { v -> updateGlass { it.copy(glassLift = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Saturação",
                        value = activeGlassSpec.saturation,
                        range = 0.60f..1.60f,
                        valueLabel = "%.2f".format(Locale.US, activeGlassSpec.saturation),
                        onValueChange = { v -> updateGlass { it.copy(saturation = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Proteção Claro",
                        value = activeGlassSpec.adaptiveDarken,
                        range = 0f..0.75f,
                        valueLabel = "%.2f".format(Locale.US, activeGlassSpec.adaptiveDarken),
                        onValueChange = { v -> updateGlass { it.copy(adaptiveDarken = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Limiar Claro",
                        value = activeGlassSpec.adaptiveStartLuma,
                        range = 0.25f..0.85f,
                        valueLabel = "%.2f".format(Locale.US, activeGlassSpec.adaptiveStartLuma),
                        onValueChange = { v -> updateGlass { it.copy(adaptiveStartLuma = v) } }
                    )
                }
            } else {
                item {
                    GlassParamSlider(
                        label = "Contato · Força",
                        value = shadowSpec.umbraAlpha,
                        range = 0f..0.90f,
                        valueLabel = "%.2f".format(Locale.US, shadowSpec.umbraAlpha),
                        onValueChange = { v -> updateShadow { it.copy(umbraAlpha = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Contato · Desfoque",
                        value = shadowSpec.umbraBlur.value,
                        range = 0f..8f,
                        valueLabel = "${"%.1f".format(Locale.US, shadowSpec.umbraBlur.value)}dp",
                        onValueChange = { v -> updateShadow { it.copy(umbraBlur = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Contato · Distância Y",
                        value = shadowSpec.umbraOffsetY.value,
                        range = -2f..4f,
                        valueLabel = "${"%.1f".format(Locale.US, shadowSpec.umbraOffsetY.value)}dp",
                        onValueChange = { v -> updateShadow { it.copy(umbraOffsetY = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Penumbra · Força",
                        value = shadowSpec.penumbraAlpha,
                        range = 0f..0.85f,
                        valueLabel = "%.2f".format(Locale.US, shadowSpec.penumbraAlpha),
                        onValueChange = { v -> updateShadow { it.copy(penumbraAlpha = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Penumbra · Desfoque",
                        value = shadowSpec.penumbraBlur.value,
                        range = 0.5f..20f,
                        valueLabel = "${"%.1f".format(Locale.US, shadowSpec.penumbraBlur.value)}dp",
                        onValueChange = { v -> updateShadow { it.copy(penumbraBlur = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Penumbra · Distância Y",
                        value = shadowSpec.penumbraOffsetY.value,
                        range = -3f..8f,
                        valueLabel = "${"%.1f".format(Locale.US, shadowSpec.penumbraOffsetY.value)}dp",
                        onValueChange = { v -> updateShadow { it.copy(penumbraOffsetY = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Direção Lateral X",
                        value = shadowSpec.offsetX.value,
                        range = -3f..3f,
                        valueLabel = "${"%.1f".format(Locale.US, shadowSpec.offsetX.value)}dp",
                        onValueChange = { v -> updateShadow { it.copy(offsetX = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Espaçamento Letras",
                        value = shadowSpec.letterSpacingSp,
                        range = -0.5f..1.5f,
                        valueLabel = "${"%.2f".format(Locale.US, shadowSpec.letterSpacingSp)}sp",
                        onValueChange = { v -> updateShadow { it.copy(letterSpacingSp = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Espaço Título ↔ Artista",
                        value = shadowSpec.lineGap.value,
                        range = 0f..6f,
                        valueLabel = "${"%.1f".format(Locale.US, shadowSpec.lineGap.value)}dp",
                        onValueChange = { v -> updateShadow { it.copy(lineGap = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Sombra nos Ícones",
                        value = shadowSpec.iconShadowScale,
                        range = 0f..1.30f,
                        valueLabel = "${"%.2f".format(Locale.US, shadowSpec.iconShadowScale)}x",
                        onValueChange = { v -> updateShadow { it.copy(iconShadowScale = v) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun LabTransportRow(
    backdropState: AuroDsBackdropState,
    spec: AuroDsOrganicGlassSpec,
    shadowSpec: AuroDsGlassShadowSpec,
    isPlaying: Boolean,
    reducedTransparency: Boolean,
    tileHeight: androidx.compose.ui.unit.Dp,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    val useGlassShadow = !reducedTransparency
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        AuroDsOrganicGlassBox(
            backdropState = backdropState,
            cornerRadius = 20.dp,
            spec = spec,
            reducedTransparency = reducedTransparency,
            modifier = Modifier
                .weight(1f)
                .height(tileHeight)
        ) {
            AuroDsGlassIcon(
                imageVector = Icons.Rounded.FastRewind,
                contentDescription = "Anterior",
                tint = Color.White,
                iconSize = 24.dp,
                shadowSpec = shadowSpec,
                enableShadow = useGlassShadow,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        AuroDsOrganicGlassBox(
            backdropState = backdropState,
            cornerRadius = 20.dp,
            spec = spec,
            reducedTransparency = reducedTransparency,
            modifier = Modifier
                .weight(1f)
                .height(tileHeight)
                .clickable(onClick = onTogglePlay)
        ) {
            AuroDsGlassIcon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                tint = Color.White,
                iconSize = 28.dp,
                shadowSpec = shadowSpec,
                enableShadow = useGlassShadow,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        AuroDsOrganicGlassBox(
            backdropState = backdropState,
            cornerRadius = 20.dp,
            spec = spec,
            reducedTransparency = reducedTransparency,
            modifier = Modifier
                .weight(1f)
                .height(tileHeight)
                .clickable(onClick = onNext)
        ) {
            AuroDsGlassIcon(
                imageVector = Icons.Rounded.FastForward,
                contentDescription = "Próxima",
                tint = Color.White,
                iconSize = 24.dp,
                shadowSpec = shadowSpec,
                enableShadow = useGlassShadow,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun LabOutlineActionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(AuroDs.shapes.pill)
            .background(if (selected) Color.White else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) Color.White else AuroDs.colors.border,
                shape = AuroDs.shapes.pill
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = AuroDs.typography.caption.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) Color.Black else AuroDs.colors.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun TunerSectionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(AuroDs.shapes.pill)
            .background(if (selected) Color.White else AuroDs.colors.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = AuroDs.typography.caption.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = if (selected) Color.Black else AuroDs.colors.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun GlassParamSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        ) {
            Text(
                text = label,
                style = AuroDs.typography.caption,
                color = AuroDs.colors.textPrimary
            )
            Text(
                text = valueLabel,
                style = AuroDs.typography.numeric,
                color = AuroDs.albumAccent.vibrant
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AuroDs.albumAccent.vibrant,
                activeTrackColor = AuroDs.albumAccent.vibrant,
                inactiveTrackColor = AuroDs.colors.border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        )
    }
}

@Composable
private fun LabModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(AuroDs.shapes.pill)
            .background(
                if (selected) Color.White else Color.Black.copy(alpha = 0.56f)
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.24f),
                shape = AuroDs.shapes.pill
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
            color = if (selected) Color.Black else Color.White
        )
    }
}

@Composable
private fun RefCapsuleIcons() {
    val strokePx = 2.2.dp
    // +
    Canvas(modifier = Modifier.size(28.dp)) {
        val w = strokePx.toPx()
        val half = size.minDimension * 0.42f
        val c = center
        drawLine(Color.White, Offset(c.x - half, c.y), Offset(c.x + half, c.y), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(c.x, c.y - half), Offset(c.x, c.y + half), strokeWidth = w, cap = StrokeCap.Round)
    }
    // ○
    Canvas(modifier = Modifier.size(28.dp)) {
        val w = strokePx.toPx()
        drawCircle(
            color = Color.White,
            radius = size.minDimension * 0.40f,
            style = Stroke(width = w)
        )
    }
    // Rounded □
    Canvas(modifier = Modifier.size(28.dp)) {
        val w = strokePx.toPx()
        val side = size.minDimension * 0.78f
        val inset = (size.minDimension - side) * 0.5f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(inset, inset),
            size = Size(side, side),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = w)
        )
    }
}

@Composable
private fun Etapa2TokensScreen(
    albums: List<SampleAlbum>,
    selectedIndex: Int,
    onSelectAlbum: (Int) -> Unit
) {
    val active = albums[selectedIndex]
    val spacing = AuroDs.spacing
    val material = AuroDs.controlMaterial

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = spacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(spacing.itemGap)
    ) {
        item {
            Spacer(Modifier.height(spacing.md))
            Text("Aurō DS · Etapa 2", style = AuroDs.typography.display, color = AuroDs.colors.textPrimary)
            Text(
                "Instrument Sans · Cristal Orgânico · Densidade equilibrada.",
                style = AuroDs.typography.caption,
                color = AuroDs.colors.textSecondary
            )
        }

        item {
            AuroDsSurface(
                shape = AuroDs.shapes.large,
                color = AuroDs.colors.canvasElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    Text("Tipografia · Instrument Sans", style = AuroDs.typography.title)
                    Text(
                        "Álbuns, Canções, Reprodução",
                        style = AuroDs.typography.caption,
                        color = AuroDs.colors.textSecondary
                    )
                    Spacer(Modifier.height(2.dp))
                    TypeRow("Display · 30sp Bold", "Aurō Player", AuroDs.typography.display)
                    TypeRow("Headline · 22sp SemiBold", "Álbuns em destaque", AuroDs.typography.headline)
                    TypeRow("Title · 18sp SemiBold", "Used ft. Don Toliver", AuroDs.typography.title)
                    TypeRow("Body · 15sp Regular", "Canções e playlists locais", AuroDs.typography.body)
                    TypeRow("Label · 14sp Medium", "Letras · Fila · Biblioteca", AuroDs.typography.label)
                    TypeRow("Caption · 12sp Regular", "Reprodução contínua OLED", AuroDs.typography.caption)
                    TypeRow("Numeric · tnum 12sp", "00:04 / 01:34 · 128 faixas", AuroDs.typography.numeric)
                }
            }
        }

        item {
            AuroDsSurface(
                shape = AuroDs.shapes.large,
                color = AuroDs.colors.canvasElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    Text("Densidade & Material", style = AuroDs.typography.title)
                    Text(
                        "Equilibrada: ${spacing.screenHorizontal.value.toInt()}dp margem · ${spacing.itemGap.value.toInt()}dp gap · ${spacing.trackRowHeight.value.toInt()}dp linha · ${spacing.albumGridColumns} col",
                        style = AuroDs.typography.caption,
                        color = AuroDs.colors.textSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    TokenRow("control.restingFill", "alpha 0.14", material.restingFill)
                    TokenRow("control.pressedFill", "alpha 0.22", material.pressedFill)
                    TokenRow("album.dominant", active.code, AuroDs.albumAccent.dominant)
                    TokenRow("album.vibrant", active.code, AuroDs.albumAccent.vibrant)
                }
            }
        }

        item {
            Text("Toque numa capa para trocar o accent global", style = AuroDs.typography.label, color = AuroDs.colors.textSecondary)
            Spacer(Modifier.height(spacing.xs))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                itemsIndexed(albums) { idx, alb ->
                    val isSel = idx == selectedIndex
                    Column(
                        modifier = Modifier
                            .width(108.dp)
                            .clickable { onSelectAlbum(idx) }
                    ) {
                        SquareAlbumArtwork(
                            album = alb,
                            modifier = Modifier
                                .size(108.dp)
                                .then(
                                    if (isSel) Modifier.border(2.dp, alb.accent.vibrant, AuroDs.shapes.artwork)
                                    else Modifier
                                )
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            alb.title,
                            style = AuroDs.typography.label,
                            color = if (isSel) alb.accent.vibrant else AuroDs.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(alb.artist, style = AuroDs.typography.caption, color = AuroDs.colors.textSecondary, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(spacing.lg))
        }
    }
}

@Composable
private fun FullBleedAlbumArtwork(album: SampleAlbum, modifier: Modifier = Modifier) {
    if (album.drawableRes != null) {
        Image(
            painter = painterResource(album.drawableRes),
            contentDescription = album.title,
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(album.gradTop, album.gradBottom)))
        ) {
            Text(
                album.code,
                style = AuroDs.typography.display,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun SquareAlbumArtwork(album: SampleAlbum, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(AuroDs.shapes.artwork)
            .background(Brush.verticalGradient(listOf(album.gradTop, album.gradBottom)))
    ) {
        if (album.drawableRes != null) {
            Image(
                painter = painterResource(album.drawableRes),
                contentDescription = album.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(album.code, style = AuroDs.typography.title.copy(fontWeight = FontWeight.Bold), color = Color.White.copy(alpha = 0.9f))
        }
    }
}

@Composable
private fun TypeRow(token: String, sample: String, style: TextStyle) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(token, style = AuroDs.typography.caption, color = AuroDs.albumAccent.vibrant)
        Text(sample, style = style, color = AuroDs.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TokenRow(name: String, tag: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(AuroDs.shapes.small)
                .background(color)
                .border(1.dp, AuroDs.colors.border, AuroDs.shapes.small)
        )
        Spacer(Modifier.width(AuroDs.spacing.sm))
        Text(name, style = AuroDs.typography.body, modifier = Modifier.weight(1f))
        Text(tag, style = AuroDs.typography.numeric, color = AuroDs.colors.textSecondary)
    }
}
