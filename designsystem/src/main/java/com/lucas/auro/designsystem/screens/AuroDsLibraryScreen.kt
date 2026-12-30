package com.lucas.auro.designsystem.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.components.AuroDsAlbumGridTile
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroStaticCrystalSurface
import com.lucas.auro.designsystem.theme.AuroDs
import java.text.NumberFormat
import java.util.Locale

@Immutable
data class AuroDsLibraryCategoryItem(
    val id: String,
    val label: String,
    val count: Int,
    val icon: ImageVector
)

@Immutable
data class AuroDsLibraryPinItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val albumIndex: Int
)

@Immutable
data class AuroDsLibraryRecentItem(
    val id: String,
    val title: String,
    val artist: String,
    val albumIndex: Int
)

/**
 * Etapa 5 — Biblioteca raiz preservando a estrutura estilo Poweramp do app,
 * estilizada com os tokens Aurō DS (OLED puro `#000000`, `Instrument Sans` + `tnum`,
 * capas quadradas `0.dp` e divisores sutis de `0.5.dp`).
 */
@Composable
fun AuroDsLibraryScreen(
    totalTracksCount: Int,
    folderSummary: String?,
    categories: List<AuroDsLibraryCategoryItem>,
    pinnedItems: List<AuroDsLibraryPinItem>,
    recentItems: List<AuroDsLibraryRecentItem>,
    onShuffleAll: () -> Unit,
    onSettingsClick: () -> Unit,
    onCategoryClick: (AuroDsLibraryCategoryItem) -> Unit,
    onPinClick: (AuroDsLibraryPinItem) -> Unit,
    onRecentClick: (AuroDsLibraryRecentItem) -> Unit,
    modifier: Modifier = Modifier,
    glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Buttons,
    reducedTransparency: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    pinArtwork: @Composable (AuroDsLibraryPinItem) -> Unit,
    recentArtwork: @Composable (AuroDsLibraryRecentItem) -> Unit
) {
    val spacing = AuroDs.spacing
    val numberFmt = NumberFormat.getIntegerInstance(Locale("pt", "BR"))
    val countLabel = "${numberFmt.format(totalTracksCount)} faixas"
    val subtitle = if (!folderSummary.isNullOrBlank()) {
        "$countLabel · $folderSummary"
    } else {
        countLabel
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 168.dp),
        modifier = modifier
            .fillMaxSize()
            .background(AuroDs.colors.background)
    ) {
        item(key = "library_header", contentType = "header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = spacing.sm,
                        bottom = 10.dp
                    )
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Biblioteca",
                        style = AuroDs.typography.display,
                        color = AuroDs.colors.textPrimary,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = AuroDs.typography.numeric.copy(
                            fontSize = 13.sp,
                            color = AuroDs.colors.textSecondary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val shuffleInteraction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .auroPressScale(shuffleInteraction, pressedScale = 0.92f)
                            .size(44.dp)
                            .auroStaticCrystalSurface(CircleShape, spec = glassSpec, reducedTransparency = reducedTransparency)
                            .clickable(
                                interactionSource = shuffleInteraction,
                                indication = null,
                                onClick = onShuffleAll
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Aleatório em tudo",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    val settingsInteraction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .auroPressScale(settingsInteraction, pressedScale = 0.92f)
                            .size(44.dp)
                            .auroStaticCrystalSurface(CircleShape, spec = glassSpec, reducedTransparency = reducedTransparency)
                            .clickable(
                                interactionSource = settingsInteraction,
                                indication = null,
                                onClick = onSettingsClick
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Configurações",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (pinnedItems.isNotEmpty()) {
            item(key = "library_pins", contentType = "pins") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = "Fixados",
                        style = AuroDs.typography.title,
                        color = AuroDs.colors.textPrimary,
                        modifier = Modifier.padding(
                            horizontal = spacing.screenHorizontal,
                            vertical = 8.dp
                        )
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(spacing.itemGap),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = pinnedItems,
                            key = { it.id },
                            contentType = { "pin_card" }
                        ) { pin ->
                            Column(
                                modifier = Modifier
                                    .width(116.dp)
                                    .clickable { onPinClick(pin) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(116.dp)
                                        .clip(AuroDs.shapes.artwork)
                                ) {
                                    pinArtwork(pin)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = pin.title,
                                    style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                    color = AuroDs.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pin.subtitle,
                                    style = AuroDs.typography.caption,
                                    color = AuroDs.colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        itemsIndexed(
            items = categories,
            key = { _, item -> item.id },
            contentType = { _, _ -> "lib_category" }
        ) { idx, category ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clickable { onCategoryClick(category) }
                        .padding(horizontal = spacing.screenHorizontal)
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.86f),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = category.label,
                        style = AuroDs.typography.body.copy(fontWeight = FontWeight.Medium),
                        color = AuroDs.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = numberFmt.format(category.count),
                        style = AuroDs.typography.numeric.copy(
                            fontSize = 13.sp,
                            color = AuroDs.colors.textSecondary
                        )
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = AuroDs.colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (idx < categories.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 52.dp, end = spacing.screenHorizontal)
                            .height(0.5.dp)
                            .background(AuroDs.colors.border.copy(alpha = 0.6f))
                    )
                }
            }
        }

        if (recentItems.isNotEmpty()) {
            item(key = "library_recent_header", contentType = "section_header") {
                Text(
                    text = "Adicionadas recentemente",
                    style = AuroDs.typography.title,
                    color = AuroDs.colors.textPrimary,
                    modifier = Modifier.padding(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = 24.dp,
                        bottom = spacing.sm
                    )
                )
            }

            val pairs = recentItems.chunked(spacing.albumGridColumns)
            itemsIndexed(
                items = pairs,
                key = { rowIdx, pair -> "recent_row_${rowIdx}_${pair.first().id}" },
                contentType = { _, _ -> "recent_grid_row" }
            ) { rowIdx, pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.itemGap),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                ) {
                    pair.forEach { item ->
                        AuroDsAlbumGridTile(
                            title = item.title,
                            artist = item.artist,
                            isSelected = false,
                            onClick = { onRecentClick(item) },
                            modifier = Modifier.weight(1f)
                        ) {
                            recentArtwork(item)
                        }
                    }
                    if (pair.size < spacing.albumGridColumns) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                if (rowIdx < pairs.lastIndex) {
                    Spacer(Modifier.height(spacing.itemGap))
                }
            }
        }
    }
}
