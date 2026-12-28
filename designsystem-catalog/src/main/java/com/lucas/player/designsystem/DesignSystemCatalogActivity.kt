package com.lucas.player.designsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.components.AuroDsAlbumGridTile
import com.lucas.auro.designsystem.components.AuroDsTrackRow
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroBackdropSource
import com.lucas.auro.designsystem.glass.rememberAuroBackdropState
import com.lucas.auro.designsystem.player.AuroDsMiniPlayer
import com.lucas.auro.designsystem.player.AuroDsPlayerScreen
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.shape.concentricCornerRadius
import com.lucas.auro.designsystem.shape.rememberAuroDeviceCornerRadius
import com.lucas.auro.designsystem.surface.AuroDsSurface
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import com.lucas.auro.designsystem.theme.AuroDsTheme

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
    SHAPES("Formas", Icons.Rounded.Widgets)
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
    initialGlassPreset: Int = 0,
    animateBackdrop: Boolean = true
) {
    val glassPresets = AuroDsOrganicGlassSpec.AllPresets
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, CatalogTab.entries.lastIndex)) }
    var selectedAlbum by remember { mutableIntStateOf(initialAlbumIndex.coerceIn(0, SAMPLE_ALBUMS.lastIndex)) }
    var selectedGlassPreset by remember { mutableIntStateOf(initialGlassPreset.coerceIn(0, glassPresets.lastIndex)) }
    var isPlaying by remember { mutableStateOf(true) }
    var isFavorite by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0.045f) }

    val currentAlbum = SAMPLE_ALBUMS[selectedAlbum]

    AuroDsTheme(albumAccent = currentAlbum.accent) {
        val screenRadius = rememberAuroDeviceCornerRadius()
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
                            glassPresets = glassPresets,
                            selectedGlassPreset = selectedGlassPreset,
                            isPlaying = isPlaying,
                            onSelectGlassPreset = { selectedGlassPreset = it },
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
                        CatalogTab.SHAPES -> Etapa1ShapesScreen(
                            album = currentAlbum,
                            screenRadius = screenRadius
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
    glassPresets: List<AuroDsOrganicGlassSpec>,
    selectedGlassPreset: Int,
    isPlaying: Boolean,
    onSelectGlassPreset: (Int) -> Unit,
    onSelectAlbum: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    val spacing = AuroDs.spacing
    val active = albums[selectedIndex]
    val listState = rememberLazyListState()
    val backdropState = rememberAuroBackdropState {
        listState.firstVisibleItemIndex
        listState.firstVisibleItemScrollOffset
    }
    val activeGlass = glassPresets[selectedGlassPreset]

    Box(modifier = Modifier.fillMaxSize()) {
        // Sibling 1: opaque scrolling feed recorded into backdropState for real organic glass blur
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(AuroDs.colors.background)
                .auroBackdropSource(backdropState),
            contentPadding = PaddingValues(top = spacing.sm, bottom = 96.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = spacing.screenHorizontal)) {
                    Text("Início", style = AuroDs.typography.display, color = AuroDs.colors.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Vidro orgânico neutro sobre capas em rolagem",
                        style = AuroDs.typography.caption,
                        color = AuroDs.colors.textSecondary
                    )
                    Spacer(Modifier.height(spacing.sm))

                    // Compact 3-preset glass switcher
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        itemsIndexed(glassPresets) { idx, preset ->
                            val isSel = idx == selectedGlassPreset
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(AuroDs.shapes.pill)
                                    .background(
                                        if (isSel) AuroDs.albumAccent.vibrant else AuroDs.colors.surfaceVariant
                                    )
                                    .clickable { onSelectGlassPreset(idx) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = preset.name,
                                    style = AuroDs.typography.caption,
                                    color = if (isSel) Color.Black else AuroDs.colors.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(spacing.md))
                    Text(
                        "Álbuns em destaque",
                        style = AuroDs.typography.title,
                        color = AuroDs.colors.textPrimary
                    )
                    Spacer(Modifier.height(spacing.xs))
                }
            }

            // 2-column balanced square album grid (first 2 featured + colorful second row right under Mini Player fold)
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
                Spacer(Modifier.height(spacing.md))
                Text(
                    "Tocadas recentemente",
                    style = AuroDs.typography.title,
                    color = AuroDs.colors.textPrimary,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal)
                )
                Spacer(Modifier.height(spacing.xxs))
            }

            // Colorful cover banner row positioned right at the Mini Player fold so glass refraction shines immediately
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
                                .height(86.dp)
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

            // Extra colorful cover strip & rows for smooth real-device glass scroll testing
            item {
                Spacer(Modifier.height(spacing.sm))
                Text(
                    "Teste de refração · role aqui atrás do vidro",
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

        // Sibling 2: Floating concentric organic-glass Mini Player 8.dp above Bottom Bar
        AuroDsMiniPlayer(
            title = active.title,
            artist = active.artist,
            isPlaying = isPlaying,
            backdropState = backdropState,
            glassSpec = activeGlass,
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
                "Instrument Sans · Superfície plana translúcida · Densidade equilibrada.",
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
private fun Etapa1ShapesScreen(album: SampleAlbum, screenRadius: Dp) {
    val outerPad = AuroDs.spacing.screenHorizontal
    val concentric = concentricCornerRadius(screenRadius, outerPad, 12.dp)
    val deeper = concentricCornerRadius(concentric, 12.dp, 8.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(outerPad),
        verticalArrangement = Arrangement.spacedBy(AuroDs.spacing.md)
    ) {
        Text("Geometria Concêntrica", style = AuroDs.typography.headline)
        Text(
            "Raio da tela: ${screenRadius.value.toInt()}dp → Externo: ${concentric.value.toInt()}dp → Interno: ${deeper.value.toInt()}dp",
            style = AuroDs.typography.caption,
            color = AuroDs.colors.textSecondary
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(ContinuousRoundedCornerShape(concentric, 0.6f))
                .background(AuroDs.colors.surface)
                .border(1.dp, AuroDs.colors.border, ContinuousRoundedCornerShape(concentric, 0.6f))
                .padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(ContinuousRoundedCornerShape(deeper, 0.6f))
                    .background(AuroDs.albumAccent.dominant.copy(alpha = 0.35f))
                    .border(1.dp, AuroDs.albumAccent.vibrant, ContinuousRoundedCornerShape(deeper, 0.6f))
            ) {
                Text("Squircle G2 · smoothing = 0.6", style = AuroDs.typography.label)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(AuroDs.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            SquareAlbumArtwork(album = album, modifier = Modifier.size(96.dp))
            Column {
                Text("Capas sempre quadradas", style = AuroDs.typography.label)
                Text("AuroDs.shapes.artwork = 0.dp", style = AuroDs.typography.caption, color = AuroDs.colors.textSecondary)
                Text("Controles e containers usam squircle concêntrico.", style = AuroDs.typography.caption, color = AuroDs.colors.textSecondary)
            }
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
