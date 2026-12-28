package com.lucas.player.designsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import java.util.Locale
import com.lucas.auro.designsystem.components.AuroDsAlbumGridTile
import com.lucas.auro.designsystem.components.AuroDsTrackRow
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassBox
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroBackdropSource
import com.lucas.auro.designsystem.glass.rememberAuroBackdropState
import com.lucas.auro.designsystem.player.AuroDsMiniPlayer
import com.lucas.auro.designsystem.player.AuroDsPlayerScreen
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
    animateBackdrop: Boolean = true
) {
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, CatalogTab.entries.lastIndex)) }
    var selectedAlbum by remember { mutableIntStateOf(initialAlbumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)) }
    var isPlaying by remember { mutableStateOf(true) }
    var isFavorite by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0.045f) }
    var tunedGlassSpec by remember { mutableStateOf(AuroDsOrganicGlassSpec.Crystal) }

    val currentAlbum = SAMPLE_ALBUMS[selectedAlbum]

    AuroDsTheme(albumAccent = currentAlbum.accent) {
        val tabs = CatalogTab.entries

        if (tabs[selectedTab] == CatalogTab.PLAYER) {
            val elapsedSec = (currentAlbum.durationSec * progress).toInt()
            AuroDsPlayerScreen(
                title = currentAlbum.title,
                artist = currentAlbum.artist,
                progress = progress,
                elapsedLabel = formatTime(elapsedSec),
                durationLabel = formatTime(currentAlbum.durationSec),
                isPlaying = isPlaying,
                isFavorite = isFavorite,
                albumAccent = currentAlbum.accent,
                animateBackdrop = animateBackdrop,
                onCollapse = { selectedTab = CatalogTab.HOME.ordinal },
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
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AuroDs.colors.background)
                    .statusBarsPadding()
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (tabs[selectedTab]) {
                        CatalogTab.HOME -> Etapa2HomeBalancedScreen(
                            albums = SAMPLE_ALBUMS,
                            selectedIndex = selectedAlbum,
                            isPlaying = isPlaying,
                            glassSpec = tunedGlassSpec,
                            onSelectAlbum = { selectedAlbum = it },
                            onTogglePlay = { isPlaying = !isPlaying },
                            onNext = { selectedAlbum = (selectedAlbum + 1) % SAMPLE_ALBUMS.size },
                            onOpenPlayer = { selectedTab = CatalogTab.PLAYER.ordinal }
                        )
                        CatalogTab.TOKENS -> Etapa2TokensScreen(
                            albums = SAMPLE_ALBUMS,
                            selectedIndex = selectedAlbum,
                            onSelectAlbum = { selectedAlbum = it }
                        )
                        CatalogTab.GLASS_LAB -> Etapa3GlassVideoLabScreen(
                            albums = SAMPLE_ALBUMS,
                            selectedIndex = selectedAlbum,
                            isPlaying = isPlaying,
                            glassSpec = tunedGlassSpec,
                            onGlassSpecChange = { tunedGlassSpec = it },
                            animateLab = animateBackdrop,
                            onTogglePlay = { isPlaying = !isPlaying },
                            onNext = { selectedAlbum = (selectedAlbum + 1) % SAMPLE_ALBUMS.size },
                            onOpenPlayer = { selectedTab = CatalogTab.PLAYER.ordinal }
                        )
                        CatalogTab.PLAYER -> Unit
                    }
                }

                HorizontalDivider(color = AuroDs.colors.border)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AuroDs.colors.background)
                        .navigationBarsPadding()
                        .height(58.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val active = idx == selectedTab
                        val tint = if (active) AuroDs.albumAccent.vibrant else AuroDs.colors.textTertiary
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 6.dp)
                        ) {
                            Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(22.dp))
                            Text(tab.label, style = AuroDs.typography.caption, color = tint, maxLines = 1)
                        }
                    }
                }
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
    isPlaying: Boolean,
    glassSpec: AuroDsOrganicGlassSpec,
    onSelectAlbum: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    val spacing = AuroDs.spacing
    val active = albums[selectedIndex]
    val listState = rememberLazyListState()
    val backdropState = rememberAuroBackdropState(
        backgroundColor = AuroDs.colors.background
    ) {
        listState.firstVisibleItemIndex
        listState.firstVisibleItemScrollOffset
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Sibling 1: opaque scrolling feed recorded into backdropState for real crystal optics
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(AuroDs.colors.background)
                .auroBackdropSource(backdropState),
            contentPadding = PaddingValues(top = spacing.md, bottom = 96.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = spacing.screenHorizontal)) {
                    Text("Início", style = AuroDs.typography.display, color = AuroDs.colors.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "OLED puro · Cristal Orgânico · Instrument Sans",
                        style = AuroDs.typography.caption,
                        color = AuroDs.colors.textSecondary
                    )
                    Spacer(Modifier.height(spacing.sectionGap))
                    Text(
                        "Álbuns em destaque",
                        style = AuroDs.typography.title,
                        color = AuroDs.colors.textPrimary
                    )
                    Spacer(Modifier.height(spacing.itemGap))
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

            item {
                Spacer(Modifier.height(spacing.sectionGap))
                Text(
                    "Tocadas recentemente",
                    style = AuroDs.typography.title,
                    color = AuroDs.colors.textPrimary,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal)
                )
                Spacer(Modifier.height(spacing.xs))
            }

            // Colorful cover strip visible at the bottom fold behind the Mini Player
            item {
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
                                .height(92.dp)
                                .clip(AuroDs.shapes.artwork)
                                .clickable { onSelectAlbum(albums.indexOf(alb)) }
                        ) {
                            FullBleedAlbumArtwork(album = alb)
                        }
                    }
                }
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

            // Extra colorful cover strip & rows for continuous crystal refraction scroll testing
            item {
                Spacer(Modifier.height(spacing.sm))
                Text(
                    "Role atrás do Mini Player para testar a cáustica",
                    style = AuroDs.typography.caption,
                    color = AuroDs.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.xs)
                )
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
                                .height(104.dp)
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

        // Sibling 2: Floating concentric organic-crystal Mini Player 8.dp above Bottom Bar
        AuroDsMiniPlayer(
            title = active.title,
            artist = active.artist,
            isPlaying = isPlaying,
            backdropState = backdropState,
            glassSpec = glassSpec,
            horizontalMargin = spacing.itemGap,
            onClick = onOpenPlayer,
            onPlayPause = onTogglePlay,
            onNext = onNext,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        ) {
            FullBleedAlbumArtwork(album = active)
        }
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
    onGlassSpecChange: (AuroDsOrganicGlassSpec) -> Unit,
    animateLab: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    val active = albums[selectedIndex]
    val clipboardManager = LocalClipboardManager.current
    var mode by remember { mutableIntStateOf(0) } // 0 = P&B, 1 = Capas
    var previewTarget by remember { mutableIntStateOf(0) } // 0 = +○□, 1 = Mini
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
                } else {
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
            }

            // Compact top control overlay
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LabModePill(label = "P&B", selected = mode == 0, onClick = { mode = 0 })
                    LabModePill(label = "Capas", selected = mode == 1, onClick = { mode = 1 })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LabModePill(label = "+○□", selected = previewTarget == 0, onClick = { previewTarget = 0 })
                    LabModePill(label = "Mini", selected = previewTarget == 1, onClick = { previewTarget = 1 })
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
                if (previewTarget == 0) {
                    AuroDsOrganicGlassBox(
                        backdropState = backdropState,
                        cornerRadius = 38.dp,
                        spec = glassSpec,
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
                } else {
                    AuroDsMiniPlayer(
                        title = active.title,
                        artist = active.artist,
                        isPlaying = isPlaying,
                        backdropState = backdropState,
                        glassSpec = glassSpec,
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

        HorizontalDivider(color = AuroDs.colors.border)

        // Sticky tuner header row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(AuroDs.colors.background)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Calibrar Vidro",
                style = AuroDs.typography.title,
                color = AuroDs.colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(AuroDs.shapes.pill)
                    .border(1.dp, AuroDs.colors.border, AuroDs.shapes.pill)
                    .clickable {
                        copiedFeedback = false
                        onGlassSpecChange(AuroDsOrganicGlassSpec.Crystal)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Resetar",
                    style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                    color = AuroDs.colors.textSecondary
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(AuroDs.shapes.pill)
                    .background(if (copiedFeedback) AuroDs.colors.success else AuroDs.albumAccent.vibrant)
                    .clickable {
                        clipboardManager.setText(AnnotatedString(glassSpec.toClipboardSummary()))
                        copiedFeedback = true
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (copiedFeedback) "Copiado ✓" else "Copiar",
                    style = AuroDs.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.Black
                )
            }
        }

        // Scrollable real-time optical parameter sliders
        fun update(transform: (AuroDsOrganicGlassSpec) -> AuroDsOrganicGlassSpec) {
            copiedFeedback = false
            onGlassSpecChange(transform(glassSpec))
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(AuroDs.colors.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item {
                GlassParamSlider(
                    label = "Pre-Blur",
                    value = glassSpec.preBlur.value,
                    range = 0.5f..16f,
                    valueLabel = "${"%.1f".format(Locale.US, glassSpec.preBlur.value)}dp",
                    onValueChange = { v -> update { it.copy(preBlur = v.dp) } }
                )
            }
            item {
                GlassParamSlider(
                    label = "Blur Miolo",
                    value = glassSpec.coreBlur.value,
                    range = 0f..24f,
                    valueLabel = "${"%.1f".format(Locale.US, glassSpec.coreBlur.value)}dp",
                    onValueChange = { v -> update { it.copy(coreBlur = v.dp) } }
                )
            }
            item {
                GlassParamSlider(
                    label = "Largura Borda",
                    value = glassSpec.band.value,
                    range = 4f..28f,
                    valueLabel = "${"%.1f".format(Locale.US, glassSpec.band.value)}dp",
                    onValueChange = { v -> update { it.copy(band = v.dp) } }
                )
            }
            item {
                GlassParamSlider(
                    label = "Dobra (Snell)",
                    value = glassSpec.bend.value,
                    range = 0f..36f,
                    valueLabel = "${"%.1f".format(Locale.US, glassSpec.bend.value)}dp",
                    onValueChange = { v -> update { it.copy(bend = v.dp) } }
                )
            }
            item {
                GlassParamSlider(
                    label = "Cáustica (luz)",
                    value = glassSpec.causticStrength,
                    range = 0f..1.40f,
                    valueLabel = "%.2f".format(Locale.US, glassSpec.causticStrength),
                    onValueChange = { v -> update { it.copy(causticStrength = v) } }
                )
            }
            item {
                GlassParamSlider(
                    label = "Rim no Preto",
                    value = glassSpec.ambientRim,
                    range = 0f..0.45f,
                    valueLabel = "%.2f".format(Locale.US, glassSpec.ambientRim),
                    onValueChange = { v -> update { it.copy(ambientRim = v) } }
                )
            }
            item {
                GlassParamSlider(
                    label = "Espessura Rim",
                    value = glassSpec.rimWidth.value,
                    range = 0.4f..3.0f,
                    valueLabel = "${"%.1f".format(Locale.US, glassSpec.rimWidth.value)}dp",
                    onValueChange = { v -> update { it.copy(rimWidth = v.dp) } }
                )
            }
            item {
                GlassParamSlider(
                    label = "Fumê Neutro",
                    value = glassSpec.smokeAlpha,
                    range = 0f..0.65f,
                    valueLabel = "%.2f".format(Locale.US, glassSpec.smokeAlpha),
                    onValueChange = { v -> update { it.copy(smokeAlpha = v) } }
                )
            }
            item {
                GlassParamSlider(
                    label = "Vinco Interno",
                    value = glassSpec.creaseStrength,
                    range = 0f..0.55f,
                    valueLabel = "%.2f".format(Locale.US, glassSpec.creaseStrength),
                    onValueChange = { v -> update { it.copy(creaseStrength = v) } }
                )
            }
            item {
                GlassParamSlider(
                    label = "Saturação",
                    value = glassSpec.saturation,
                    range = 0.80f..1.60f,
                    valueLabel = "%.2f".format(Locale.US, glassSpec.saturation),
                    onValueChange = { v -> update { it.copy(saturation = v) } }
                )
            }
            item {
                GlassParamSlider(
                    label = "Proteção Claro",
                    value = glassSpec.adaptiveDarken,
                    range = 0f..0.55f,
                    valueLabel = "%.2f".format(Locale.US, glassSpec.adaptiveDarken),
                    onValueChange = { v -> update { it.copy(adaptiveDarken = v) } }
                )
            }
        }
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
                color = if (selected) Color.White else Color.White.copy(alpha = 0.24f),
                shape = AuroDs.shapes.pill
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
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
