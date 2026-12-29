package com.lucas.player.designsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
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
import com.lucas.auro.designsystem.components.AuroDsTrackRow
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassBox
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroBackdropSource
import com.lucas.auro.designsystem.glass.rememberAuroBackdropState
import com.lucas.auro.designsystem.navigation.AuroDsBottomBar
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarActiveStyle
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarMaterial
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarSpec
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarTopBorder
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarTopCurve
import com.lucas.auro.designsystem.navigation.AuroDsNavDestination
import com.lucas.auro.designsystem.player.AuroDsMiniPlayer
import com.lucas.auro.designsystem.player.AuroDsPlayerMotionPreset
import com.lucas.auro.designsystem.player.AuroDsPlayerTransitionHost
import com.lucas.auro.designsystem.player.rememberAuroPlayerSheetState
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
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

@Composable
internal fun CatalogRoot(
    initialTab: Int = 0,
    initialAlbumIndex: Int = 0,
    animateBackdrop: Boolean = true,
    initialLabMode: Int = 0,
    initialLabTarget: Int = 0,
    initialTunerSection: Int = 0,
    initialBottomBarSpec: AuroDsBottomBarSpec = AuroDsBottomBarSpec.Default,
    initialMotionPreset: AuroDsPlayerMotionPreset = AuroDsPlayerMotionPreset.FLUID_IOS,
    initialPlayerProgress: Float = 0f
) {
    val startAsPlayer = initialTab == CatalogTab.PLAYER.ordinal
    var selectedTab by remember {
        mutableIntStateOf(
            if (startAsPlayer) CatalogTab.HOME.ordinal
            else initialTab.coerceIn(0, CatalogTab.entries.lastIndex)
        )
    }
    var selectedAlbum by remember { mutableIntStateOf(initialAlbumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)) }
    var isPlaying by remember { mutableStateOf(true) }
    var isFavorite by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0.045f) }
    var tunedGlassSpec by remember { mutableStateOf(AuroDsOrganicGlassSpec.Crystal) }
    var tunedShadowSpec by remember { mutableStateOf(AuroDsGlassShadowSpec.Default) }
    var reducedTransparency by remember { mutableStateOf(false) }
    var bottomBarSpec by remember { mutableStateOf(initialBottomBarSpec) }
    var motionPreset by remember { mutableStateOf(initialMotionPreset) }

    val sheetState = rememberAuroPlayerSheetState(
        initialProgress = if (startAsPlayer) 1f else initialPlayerProgress
    )
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberSystemReduceMotion()

    BackHandler(enabled = sheetState.isExpanded) {
        scope.launch { sheetState.collapse(motionPreset, reduceMotion) }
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
    val homeBackdropState = rememberAuroBackdropState(
        backgroundColor = Color.Black
    ) {
        homeListState.firstVisibleItemIndex
        homeListState.firstVisibleItemScrollOffset
    }

    AuroDsTheme(albumAccent = currentAlbum.accent) {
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
            glassSpec = tunedGlassSpec,
            shadowSpec = tunedShadowSpec,
            reducedTransparency = reducedTransparency,
            animateBackdrop = animateBackdrop,
            backdropState = homeBackdropState,
            showMiniPlayer = tabs[selectedTab] == CatalogTab.HOME,
            bottomBar = {
                AuroDsBottomBar(
                    destinations = destinations,
                    selectedIndex = if (sheetState.isExpanded) CatalogTab.PLAYER.ordinal else selectedTab,
                    onSelect = { idx ->
                        if (tabs[idx] == CatalogTab.PLAYER) {
                            scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                        } else {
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
            },
            onMenuClick = { selectedAlbum = (selectedAlbum + 1) % SAMPLE_ALBUMS.size },
            onFavoriteClick = { isFavorite = !isFavorite },
            onSeek = { progress = it },
            onPrevious = {
                selectedAlbum = (selectedAlbum - 1 + SAMPLE_ALBUMS.size) % SAMPLE_ALBUMS.size
            },
            onPlayPause = { isPlaying = !isPlaying },
            onNext = {
                selectedAlbum = (selectedAlbum + 1) % SAMPLE_ALBUMS.size
            },
            artwork = {
                FullBleedAlbumArtwork(album = currentAlbum)
            },
            modifier = Modifier
                .fillMaxSize()
                .background(AuroDs.colors.background)
        ) {
            when (tabs[selectedTab]) {
                CatalogTab.HOME -> Etapa2HomeBalancedScreen(
                    albums = SAMPLE_ALBUMS,
                    selectedIndex = selectedAlbum,
                    listState = homeListState,
                    backdropState = homeBackdropState,
                    bottomBarSpec = bottomBarSpec,
                    motionPreset = motionPreset,
                    onBottomBarSpecChange = { bottomBarSpec = it },
                    onMotionPresetChange = { motionPreset = it },
                    onSelectAlbum = { selectedAlbum = it },
                    onOpenPlayer = {
                        scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                    }
                )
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
                        glassSpec = tunedGlassSpec,
                        shadowSpec = tunedShadowSpec,
                        reducedTransparency = reducedTransparency,
                        onGlassSpecChange = { tunedGlassSpec = it },
                        onShadowSpecChange = { tunedShadowSpec = it },
                        onReducedTransparencyChange = { reducedTransparency = it },
                        animateLab = animateBackdrop,
                        initialMode = initialLabMode,
                        initialTarget = initialLabTarget,
                        initialTunerSection = initialTunerSection,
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
    }
}

private fun formatTime(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}

@Composable
private fun Etapa2HomeBalancedScreen(
    albums: List<SampleAlbum>,
    selectedIndex: Int,
    listState: LazyListState,
    backdropState: AuroDsBackdropState,
    bottomBarSpec: AuroDsBottomBarSpec,
    motionPreset: AuroDsPlayerMotionPreset,
    onBottomBarSpecChange: (AuroDsBottomBarSpec) -> Unit,
    onMotionPresetChange: (AuroDsPlayerMotionPreset) -> Unit,
    onSelectAlbum: (Int) -> Unit,
    onOpenPlayer: () -> Unit
) {
    val spacing = AuroDs.spacing

    // Edge-to-edge scrolling feed recorded once into backdropState for BOTH Mini Player and Bottom Bar
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(AuroDs.colors.background)
            .auroBackdropSource(backdropState, AuroDs.colors.background),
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
                    "OLED puro · Cristal Orgânico · Etapa 3B",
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
                        onClick = { onSelectAlbum(actualIdx) },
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
                onClick = {
                    onSelectAlbum(idx)
                    onOpenPlayer()
                }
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
                }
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
 * - Fixed live preview stage on top (P&B loop / colorful covers, +○□ capsule / Mini Player, pause/resume).
 * - Scrollable real-time sliders below with Resetar and Copiar (clipboard export).
 */
@Composable
private fun Etapa3GlassVideoLabScreen(
    albums: List<SampleAlbum>,
    selectedIndex: Int,
    isPlaying: Boolean,
    glassSpec: AuroDsOrganicGlassSpec,
    shadowSpec: AuroDsGlassShadowSpec,
    reducedTransparency: Boolean,
    onGlassSpecChange: (AuroDsOrganicGlassSpec) -> Unit,
    onShadowSpecChange: (AuroDsGlassShadowSpec) -> Unit,
    onReducedTransparencyChange: (Boolean) -> Unit,
    animateLab: Boolean,
    initialMode: Int = 0,
    initialTarget: Int = 0,
    initialTunerSection: Int = 0,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    val active = albums[selectedIndex]
    val clipboardManager = LocalClipboardManager.current
    var mode by remember { mutableIntStateOf(initialMode.coerceIn(0, 2)) } // 0 = P&B, 1 = Capas, 2 = Claro
    var previewTarget by remember { mutableIntStateOf(initialTarget.coerceIn(0, 2)) } // 0 = +○□, 1 = Mini, 2 = Auto
    var tunerSection by remember { mutableIntStateOf(initialTunerSection.coerceIn(0, 1)) } // 0 = Vidro, 1 = Sombra
    var isLoopRunning by remember { mutableStateOf(animateLab) }
    var copiedFeedback by remember { mutableStateOf(false) }

    // Freeze-frame capable 10s loop phase read strictly in Draw phase
    val phaseState = remember { mutableFloatStateOf(0.12f) }
    LaunchedEffect(isLoopRunning) {
        if (!isLoopRunning) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = (frameNanos - lastNanos) / 1_000_000_000f
                    phaseState.floatValue = (phaseState.floatValue + dtSec / 10f) % 1f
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

    val backdropState = rememberAuroBackdropState(
        backgroundColor = Color.Black
    ) {
        phaseState.floatValue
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
                .height(340.dp)
                .background(Color.Black)
        ) {
            // Sibling 1: Live animated backdrop recorded into backdropState
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .auroBackdropSource(backdropState, Color.Black)
            ) {
                if (mode == 0) {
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
                } else if (mode == 1) {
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
                } else {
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
            }

            // Compact top control overlay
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
                    LabModePill(label = "Claro", selected = mode == 2, onClick = { mode = 2 })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LabModePill(label = "+○□", selected = previewTarget == 0, onClick = { previewTarget = 0 })
                    LabModePill(label = "Mini", selected = previewTarget == 1, onClick = { previewTarget = 1 })
                    LabModePill(label = "Auto", selected = previewTarget == 2, onClick = { previewTarget = 2 })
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
                    .padding(top = 38.dp)
                    .fillMaxWidth()
            ) {
                when (previewTarget) {
                    0 -> {
                        AuroDsOrganicGlassBox(
                            backdropState = backdropState,
                            cornerRadius = 38.dp,
                            spec = glassSpec,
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
                            glassSpec = glassSpec,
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
                    else -> {
                        val rawSpec = remember(glassSpec) { glassSpec.withoutAutoProtect() }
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
                                        text = "Padrão · Auto Sutil (darken ${"%.2f".format(Locale.US, glassSpec.adaptiveDarken)})",
                                        style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                                        color = Color.White
                                    )
                                }
                                AuroDsMiniPlayer(
                                    title = active.title,
                                    artist = active.artist,
                                    isPlaying = isPlaying,
                                    backdropState = backdropState,
                                    glassSpec = glassSpec,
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
                    }
                }
            }
        }

        HorizontalDivider(color = AuroDs.colors.border)

        // Sticky tuner header row (mode pills on left, actions on right)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(AuroDs.colors.background)
                .padding(horizontal = 12.dp, vertical = 10.dp)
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
                        previewTarget = 1
                        copiedFeedback = false
                    }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(AuroDs.shapes.pill)
                        .background(if (reducedTransparency) Color.White else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (reducedTransparency) Color.White else AuroDs.colors.border,
                            shape = AuroDs.shapes.pill
                        )
                        .clickable { onReducedTransparencyChange(!reducedTransparency) }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Sólido",
                        style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                        color = if (reducedTransparency) Color.Black else AuroDs.colors.textSecondary,
                        maxLines = 1
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(AuroDs.shapes.pill)
                        .border(1.dp, AuroDs.colors.border, AuroDs.shapes.pill)
                        .clickable {
                            copiedFeedback = false
                            if (tunerSection == 0) {
                                onGlassSpecChange(AuroDsOrganicGlassSpec.Crystal)
                            } else {
                                onShadowSpecChange(AuroDsGlassShadowSpec.Default)
                            }
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Resetar",
                        style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                        color = AuroDs.colors.textSecondary,
                        maxLines = 1
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(AuroDs.shapes.pill)
                        .background(if (copiedFeedback) AuroDs.colors.success else AuroDs.albumAccent.vibrant)
                        .clickable {
                            val summary = if (tunerSection == 0) {
                                glassSpec.toClipboardSummary()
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

        // Scrollable real-time parameter sliders
        fun updateGlass(transform: (AuroDsOrganicGlassSpec) -> AuroDsOrganicGlassSpec) {
            copiedFeedback = false
            onGlassSpecChange(transform(glassSpec))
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
                    GlassParamSlider(
                        label = "Blur",
                        value = glassSpec.blur.value,
                        range = 2f..28f,
                        valueLabel = "${"%.1f".format(Locale.US, glassSpec.blur.value)}dp",
                        onValueChange = { v -> updateGlass { it.copy(blur = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Largura Lente",
                        value = glassSpec.band.value,
                        range = 4f..26f,
                        valueLabel = "${"%.1f".format(Locale.US, glassSpec.band.value)}dp",
                        onValueChange = { v -> updateGlass { it.copy(band = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Dobra Interna",
                        value = glassSpec.bend.value,
                        range = 0f..20f,
                        valueLabel = "${"%.1f".format(Locale.US, glassSpec.bend.value)}dp",
                        onValueChange = { v -> updateGlass { it.copy(bend = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Cáustica (luz)",
                        value = glassSpec.causticStrength,
                        range = 0f..0.90f,
                        valueLabel = "%.2f".format(Locale.US, glassSpec.causticStrength),
                        onValueChange = { v -> updateGlass { it.copy(causticStrength = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Rim Base",
                        value = glassSpec.ambientRim,
                        range = 0f..0.35f,
                        valueLabel = "%.2f".format(Locale.US, glassSpec.ambientRim),
                        onValueChange = { v -> updateGlass { it.copy(ambientRim = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Espessura Rim",
                        value = glassSpec.rimWidth.value,
                        range = 0.3f..1.5f,
                        valueLabel = "${"%.2f".format(Locale.US, glassSpec.rimWidth.value)}dp",
                        onValueChange = { v -> updateGlass { it.copy(rimWidth = v.dp) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Fumê Neutro",
                        value = glassSpec.smokeAlpha,
                        range = 0f..0.55f,
                        valueLabel = "%.2f".format(Locale.US, glassSpec.smokeAlpha),
                        onValueChange = { v -> updateGlass { it.copy(smokeAlpha = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Volume Vidro",
                        value = glassSpec.glassLift,
                        range = 0f..0.14f,
                        valueLabel = "%.3f".format(Locale.US, glassSpec.glassLift),
                        onValueChange = { v -> updateGlass { it.copy(glassLift = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Saturação",
                        value = glassSpec.saturation,
                        range = 0.80f..1.50f,
                        valueLabel = "%.2f".format(Locale.US, glassSpec.saturation),
                        onValueChange = { v -> updateGlass { it.copy(saturation = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Proteção Claro",
                        value = glassSpec.adaptiveDarken,
                        range = 0f..0.75f,
                        valueLabel = "%.2f".format(Locale.US, glassSpec.adaptiveDarken),
                        onValueChange = { v -> updateGlass { it.copy(adaptiveDarken = v) } }
                    )
                }
                item {
                    GlassParamSlider(
                        label = "Limiar Claro",
                        value = glassSpec.adaptiveStartLuma,
                        range = 0.25f..0.85f,
                        valueLabel = "%.2f".format(Locale.US, glassSpec.adaptiveStartLuma),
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
