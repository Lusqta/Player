package com.lucas.player.designsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
            glassSpec = AuroDsOrganicGlassSpec.Crystal,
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
 * Side-by-side 10-second live optical lab matching `pin_ref.mp4`:
 * - Mode 0 ("Vídeo Ref (P&B)"): sweeping pure-white/silver organic arcs over #000000 black.
 * - Mode 1 ("Capas Coloridas"): drifting high-contrast album covers passing behind both glass pills.
 */
@Composable
private fun Etapa3GlassVideoLabScreen(
    albums: List<SampleAlbum>,
    selectedIndex: Int,
    isPlaying: Boolean,
    animateLab: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    val active = albums[selectedIndex]
    var mode by remember { mutableIntStateOf(0) }
    val phaseState: State<Float> = if (animateLab) {
        val transition = rememberInfiniteTransition(label = "glass_lab_loop")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 10_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glass_lab_phase"
        )
    } else {
        remember { mutableFloatStateOf(0.12f) }
    }

    val backdropState = rememberAuroBackdropState(
        backgroundColor = Color.Black
    ) {
        phaseState.value
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Sibling 1: Full-bleed live animated backdrop recorded for real crystal optics
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .auroBackdropSource(backdropState, Color.Black)
        ) {
            if (mode == 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val t = phaseState.value * 2.0 * PI
                    val w = size.width
                    val h = size.height

                    // Pure black base
                    drawRect(Color.Black)

                    // Sweeping curved silver-white light arc #1 (right/top sweep matching frames 00:01–00:02 & 00:06)
                    val cx1 = w * (0.78f + 0.56f * cos(t).toFloat())
                    val cy1 = h * (0.28f + 0.34f * sin(t).toFloat())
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

                    // Sharp crisp crescent edge matching the stark liquid border from frame 00:00 & 00:08
                    val cx2 = w * (0.22f + 0.52f * sin(t + 1.1).toFloat())
                    val cy2 = h * (0.62f + 0.28f * cos(t * 1.0 + 0.6).toFloat())
                    val r2 = size.minDimension * 0.44f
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

                    // Soft dark shadow mask passing over to produce the deep pure-black frame (00:03)
                    val cx3 = w * (0.50f + 0.65f * sin(t - 0.5).toFloat())
                    val cy3 = h * (0.46f + 0.30f * cos(t + 2.2).toFloat())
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
                // High-contrast drifting album cover grid for colorful crystal refraction check
                val drift = (sin(phaseState.value * 2.0 * PI).toFloat() * 0.5f + 0.5f)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    val shiftIdx = (drift * 2f).toInt()
                    val ordered = listOf(
                        albums[(0 + shiftIdx) % albums.size],
                        albums[(1 + shiftIdx) % albums.size],
                        albums[(2 + shiftIdx) % albums.size],
                        albums[(3 + shiftIdx) % albums.size]
                    )
                    ordered.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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

        // Top mode toggle & label
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = AuroDs.spacing.screenHorizontal, vertical = AuroDs.spacing.md)
        ) {
            Text(
                text = "Lab · Vidro Orgânico",
                style = AuroDs.typography.title,
                color = Color.White
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Física óptica do vídeo de referência (10s loop)",
                style = AuroDs.typography.caption,
                color = Color.White.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabModePill(
                    label = "Vídeo Ref (P&B)",
                    selected = mode == 0,
                    onClick = { mode = 0 }
                )
                LabModePill(
                    label = "Capas Coloridas",
                    selected = mode == 1,
                    onClick = { mode = 1 }
                )
            }
        }

        // Exact + ○ □ capsule from `pin_ref.mp4` centered over the sweeping light field
        AuroDsOrganicGlassBox(
            backdropState = backdropState,
            cornerRadius = 38.dp,
            spec = AuroDsOrganicGlassSpec.Crystal,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 44.dp)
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

        // Same Crystal Glass Mini Player floating underneath over the exact same light field
        AuroDsMiniPlayer(
            title = active.title,
            artist = active.artist,
            isPlaying = isPlaying,
            backdropState = backdropState,
            glassSpec = AuroDsOrganicGlassSpec.Crystal,
            horizontalMargin = AuroDs.spacing.itemGap,
            onClick = onOpenPlayer,
            onPlayPause = onTogglePlay,
            onNext = onNext,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            FullBleedAlbumArtwork(album = active)
        }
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
