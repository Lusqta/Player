package com.lucas.player.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroStaticCrystalSurface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lucas.player.R
import com.lucas.player.data.CoverArtLoader
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.*
import com.lucas.player.ui.navigation.NavScreen
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroIsPlaying
import com.lucas.player.ui.theme.LocalAuroPauseGifs
import com.lucas.player.ui.theme.rememberReduceMotion
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val hours = totalSec / 3600
    val min = (totalSec % 3600) / 60
    val sec = totalSec % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, min, sec)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", min, sec)
    }
}

fun formatArtistsDisplay(raw: String, fallback: String = ""): String = com.lucas.player.model.formatArtistsDisplay(raw, fallback)

@Composable
fun ArtistMonogram(
    name: String,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape
) {
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifEmpty { "?" }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF161618)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = AuroType.CardTitle.copy(
                color = Color.White.copy(alpha = 0.88f),
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

fun formatTracksCount(context: Context, count: Int): String {
    return if (count == 0) context.getString(R.string.tracks_count_zero)
    else context.resources.getQuantityString(R.plurals.tracks_count, count, count)
}

@Composable
fun formatTracksCount(count: Int): String {
    return if (count == 0) stringResource(R.string.tracks_count_zero)
    else pluralStringResource(R.plurals.tracks_count, count, count)
}

@Composable
fun formatAlbumsCount(count: Int): String {
    return if (count == 0) stringResource(R.string.albums_count_zero)
    else pluralStringResource(R.plurals.albums_count, count, count)
}

@Composable
private fun rememberSanitizedCustomMedia(
    customMedia: MusicDatabase.CustomMedia?,
    legacyMediaPath: String?,
    legacyIsGif: Boolean,
    mediaStamp: Long
): MusicDatabase.CustomMedia? {
    return remember(customMedia, legacyMediaPath, legacyIsGif, mediaStamp) {
        val raw = customMedia ?: if (!legacyMediaPath.isNullOrBlank()) {
            MusicDatabase.CustomMedia(
                entityType = "",
                entityKey = "",
                gifPath = if (legacyIsGif) legacyMediaPath else "",
                gifFrameIndex = 0,
                gifFrozenFramePath = "",
                staticImagePath = if (!legacyIsGif) legacyMediaPath else "",
                pausedDisplayMode = MusicDatabase.PAUSED_MODE_GIF_FRAME
            )
        } else {
            null
        }
        raw?.let { m ->
            val gifOk = m.gifPath.takeIf { it.isNotBlank() && File(it).exists() }.orEmpty()
            val frozenOk = m.gifFrozenFramePath.takeIf { it.isNotBlank() && File(it).exists() }.orEmpty()
            val staticOk = m.staticImagePath.takeIf { it.isNotBlank() && File(it).exists() }.orEmpty()
            if (gifOk.isEmpty() && staticOk.isEmpty()) null
            else m.copy(
                gifPath = gifOk,
                gifFrozenFramePath = frozenOk,
                staticImagePath = staticOk
            )
        }
    }
}

@Composable
private fun CustomMediaArtworkContent(
    contentDescription: String,
    customMedia: MusicDatabase.CustomMedia?,
    shape: Shape,
    mediaStamp: Long,
    targetSizeDp: Int,
    modifier: Modifier = Modifier,
    fallbackContent: @Composable () -> Unit
) {
    val reduceMotion = rememberReduceMotion()
    val pauseGifs = LocalAuroPauseGifs.current
    val mode = resolveCustomMediaMode(
        gifPath = customMedia?.gifPath.orEmpty(),
        staticImagePath = customMedia?.staticImagePath.orEmpty(),
        pausedDisplayMode = customMedia?.pausedDisplayMode ?: MusicDatabase.PAUSED_MODE_GIF_FRAME,
        pauseGifs = pauseGifs,
        reduceMotion = reduceMotion
    )

    when (mode) {
        ResolvedMediaMode.ANIMATED_GIF -> {
            val gifPath = customMedia?.gifPath.orEmpty()
            val gifFile = remember(gifPath, mediaStamp) {
                gifPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf(File::exists)
            }
            if (gifFile == null) {
                fallbackContent()
                return
            }
            val gifStamp = remember(gifFile.absolutePath, mediaStamp) {
                if (mediaStamp != 0L) mediaStamp else gifFile.lastModified()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                var gifDrawable by remember(gifFile.absolutePath, gifStamp) {
                    mutableStateOf<Drawable?>(null)
                }
                LaunchedEffect(gifFile.absolutePath, gifStamp) {
                    gifDrawable = withContext(Dispatchers.IO) {
                        try {
                            val source = ImageDecoder.createSource(gifFile)
                            ImageDecoder.decodeDrawable(source)
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
                val loadedDrawable = gifDrawable
                if (loadedDrawable != null) {
                    AndroidView(
                        factory = { ctx ->
                            ImageView(ctx).apply {
                                scaleType = ImageView.ScaleType.CENTER_CROP
                                setImageDrawable(loadedDrawable)
                                (loadedDrawable as? AnimatedImageDrawable)?.start()
                            }
                        },
                        update = { iv ->
                            if (iv.drawable !== loadedDrawable) {
                                iv.setImageDrawable(loadedDrawable)
                            }
                            (loadedDrawable as? AnimatedImageDrawable)?.let {
                                if (!it.isRunning) it.start()
                            }
                        },
                        modifier = modifier.clip(shape)
                    )
                    return
                }
            }
            val stillPath = customMedia?.gifFrozenFramePath?.ifBlank { gifPath } ?: gifPath
            FileBitmapOrFallback(
                filePath = stillPath,
                stamp = gifStamp,
                targetSizeDp = targetSizeDp,
                contentDescription = contentDescription,
                shape = shape,
                modifier = modifier,
                fallbackContent = fallbackContent
            )
        }

        ResolvedMediaMode.STATIC_IMAGE -> {
            val staticPath = customMedia?.staticImagePath.orEmpty()
            val stamp = remember(staticPath, mediaStamp) {
                if (mediaStamp != 0L) mediaStamp
                else staticPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf(File::exists)?.lastModified() ?: 0L
            }
            FileBitmapOrFallback(
                filePath = staticPath,
                stamp = stamp,
                targetSizeDp = targetSizeDp,
                contentDescription = contentDescription,
                shape = shape,
                modifier = modifier,
                fallbackContent = fallbackContent
            )
        }

        ResolvedMediaMode.FROZEN_GIF_FRAME -> {
            val frozenOrGifPath = customMedia?.gifFrozenFramePath?.ifBlank { customMedia.gifPath }.orEmpty()
            val stamp = remember(frozenOrGifPath, mediaStamp, customMedia?.gifFrameIndex) {
                val base = if (mediaStamp != 0L) mediaStamp
                else frozenOrGifPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf(File::exists)?.lastModified() ?: 0L
                base xor ((customMedia?.gifFrameIndex ?: 0).toLong() shl 20)
            }
            FileBitmapOrFallback(
                filePath = frozenOrGifPath,
                stamp = stamp,
                targetSizeDp = targetSizeDp,
                contentDescription = contentDescription,
                shape = shape,
                modifier = modifier,
                fallbackContent = fallbackContent
            )
        }

        ResolvedMediaMode.FALLBACK -> fallbackContent()
    }
}

@Composable
private fun FileBitmapOrFallback(
    filePath: String,
    stamp: Long,
    targetSizeDp: Int,
    contentDescription: String,
    shape: Shape,
    modifier: Modifier,
    fallbackContent: @Composable () -> Unit
) {
    if (filePath.isBlank()) {
        fallbackContent()
        return
    }
    var bmp by remember(filePath, stamp, targetSizeDp) {
        mutableStateOf(CoverArtLoader.getCachedFileBitmap(filePath))
    }
    LaunchedEffect(filePath, stamp, targetSizeDp) {
        CoverArtLoader.loadFileBitmap(filePath, targetSizeDp) { loaded ->
            bmp = loaded
        }
    }
    val resolved = bmp
    if (resolved != null) {
        Image(
            bitmap = resolved.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape)
        )
    } else {
        fallbackContent()
    }
}

@Composable
fun ArtistAvatarImage(
    artistName: String,
    customMediaPath: String?,
    isGif: Boolean,
    fallbackTrack: Track?,
    shape: Shape = RectangleShape,
    mediaStamp: Long = 0L,
    modifier: Modifier = Modifier,
    customMedia: MusicDatabase.CustomMedia? = null
) {
    val effectiveMedia = rememberSanitizedCustomMedia(
        customMedia = customMedia,
        legacyMediaPath = customMediaPath,
        legacyIsGif = isGif,
        mediaStamp = mediaStamp
    )
    CustomMediaArtworkContent(
        contentDescription = artistName,
        customMedia = effectiveMedia,
        shape = shape,
        mediaStamp = mediaStamp,
        targetSizeDp = 400,
        modifier = modifier
    ) {
        val fallbackCover = rememberTrackCover(fallbackTrack, 400)
        if (fallbackCover != null) {
            Image(
                bitmap = fallbackCover.asImageBitmap(),
                contentDescription = artistName,
                contentScale = ContentScale.Crop,
                modifier = modifier.clip(shape)
            )
        } else {
            ArtistMonogram(name = artistName, modifier = modifier, shape = shape)
        }
    }
}

@Composable
fun AlbumArtworkImage(
    albumName: String,
    customMediaPath: String?,
    isGif: Boolean,
    fallbackTrack: Track?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    mediaStamp: Long = 0L,
    targetSizeDp: Int = 300,
    preloadedFallbackBitmap: Bitmap? = null,
    customMedia: MusicDatabase.CustomMedia? = null
) {
    val effectiveMedia = rememberSanitizedCustomMedia(
        customMedia = customMedia,
        legacyMediaPath = customMediaPath,
        legacyIsGif = isGif,
        mediaStamp = mediaStamp
    )
    CustomMediaArtworkContent(
        contentDescription = albumName,
        customMedia = effectiveMedia,
        shape = shape,
        mediaStamp = mediaStamp,
        targetSizeDp = targetSizeDp,
        modifier = modifier
    ) {
        val fallbackCover = preloadedFallbackBitmap ?: rememberTrackCover(fallbackTrack, targetSizeDp)
        if (fallbackCover != null) {
            Image(
                bitmap = fallbackCover.asImageBitmap(),
                contentDescription = albumName,
                contentScale = ContentScale.Crop,
                modifier = modifier.clip(shape)
            )
        } else {
            AuroCoverPlaceholder(modifier = modifier, glass = false, shape = shape)
        }
    }
}

@Composable
private fun PlaylistMosaicTile(
    track: Track,
    targetSizeDp: Int,
    modifier: Modifier = Modifier
) {
    val bmp = rememberTrackCover(track, targetSizeDp)
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        AuroCoverPlaceholder(
            modifier = modifier,
            glass = false,
            shape = RectangleShape
        )
    }
}

@Composable
fun PlaylistArtworkImage(
    playlistName: String,
    customMedia: MusicDatabase.CustomMedia? = null,
    legacyCoverPath: String = "",
    mosaicTracks: List<Track> = emptyList(),
    fallbackTrack: Track? = null,
    shape: Shape = RectangleShape,
    mediaStamp: Long = 0L,
    targetSizeDp: Int = 240,
    useMonogramFallback: Boolean = true,
    modifier: Modifier = Modifier
) {
    val effectiveMedia = rememberSanitizedCustomMedia(
        customMedia = customMedia,
        legacyMediaPath = legacyCoverPath,
        legacyIsGif = false,
        mediaStamp = mediaStamp
    )
    CustomMediaArtworkContent(
        contentDescription = playlistName,
        customMedia = effectiveMedia,
        shape = shape,
        mediaStamp = mediaStamp,
        targetSizeDp = targetSizeDp,
        modifier = modifier
    ) {
        if (mosaicTracks.size >= 4) {
            val tileSize = (targetSizeDp / 2).coerceAtLeast(100)
            Column(modifier = modifier.clip(shape)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    PlaylistMosaicTile(
                        track = mosaicTracks[0],
                        targetSizeDp = tileSize,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    PlaylistMosaicTile(
                        track = mosaicTracks[1],
                        targetSizeDp = tileSize,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    PlaylistMosaicTile(
                        track = mosaicTracks[2],
                        targetSizeDp = tileSize,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    PlaylistMosaicTile(
                        track = mosaicTracks[3],
                        targetSizeDp = tileSize,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        } else {
            val fallbackCover = rememberTrackCover(fallbackTrack, targetSizeDp)
            if (fallbackCover != null) {
                Image(
                    bitmap = fallbackCover.asImageBitmap(),
                    contentDescription = playlistName,
                    contentScale = ContentScale.Crop,
                    modifier = modifier.clip(shape)
                )
            } else if (useMonogramFallback) {
                ArtistMonogram(name = playlistName, modifier = modifier, shape = shape)
            } else {
                AuroCoverPlaceholder(modifier = modifier, glass = false, shape = shape)
            }
        }
    }
}

@Composable
fun rememberTrackCover(track: Track?, size: Int = 300): Bitmap? {
    val context = LocalContext.current
    var bitmap by remember(track?.id, size) {
        mutableStateOf(track?.let { CoverArtLoader.getCachedCover(it, size) })
    }
    LaunchedEffect(track?.id, size) {
        if (track != null) {
            if (bitmap == null) {
                CoverArtLoader.loadCover(context, track, size) { bmp ->
                    bitmap = bmp
                }
            }
        } else {
            bitmap = null
        }
    }
    return bitmap
}

@Composable
fun rememberPlaylistCover(coverPath: String?, fallbackTrack: Track?, size: Int = 300): Bitmap? {
    val fallbackCover = rememberTrackCover(fallbackTrack, size)
    if (coverPath.isNullOrBlank()) {
        return fallbackCover
    }
    var bitmap by remember(coverPath, size) {
        mutableStateOf(CoverArtLoader.getCachedPlaylistCover(coverPath))
    }
    LaunchedEffect(coverPath, size) {
        if (!coverPath.isNullOrBlank()) {
            if (bitmap == null) {
                CoverArtLoader.loadPlaylistCover(coverPath, size) { bmp ->
                    bitmap = bmp
                }
            }
        } else {
            bitmap = null
        }
    }
    return bitmap ?: fallbackCover
}

val NAV_BAR_HEIGHT = 56.dp
val MINI_PLAYER_HEIGHT = 64.dp
val MINI_PLAYER_HORIZONTAL_MARGIN = 0.dp
val MINI_PLAYER_BOTTOM_GAP = 0.dp

@Composable
fun EditorialFloatingNavbar(
    currentScreen: NavScreen,
    onHomeClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLibraryClick: () -> Unit,
    onTuneClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOrigin: Offset = Offset.Zero,
    isBackdropReady: () -> Boolean = { true },
    transitionProgressProvider: () -> Float = { 0f },
    isClosing: Boolean = false
) {
    val homeSelected = currentScreen is NavScreen.Home
    val searchSelected = currentScreen is NavScreen.Search
    val librarySelected = !homeSelected && !searchSelected

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = AuroColor.Separator)
        Row(
            modifier = Modifier.fillMaxWidth().height(NAV_BAR_HEIGHT),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WireNavItem(
                selected = homeSelected,
                label = stringResource(R.string.tab_home),
                icon = Icons.Rounded.Home,
                onClick = onHomeClick,
                modifier = Modifier.weight(1f)
            )
            WireNavItem(
                selected = searchSelected,
                label = stringResource(R.string.tab_search),
                icon = Icons.Rounded.Search,
                onClick = onSearchClick,
                modifier = Modifier.weight(1f)
            )
            WireNavItem(
                selected = librarySelected,
                label = stringResource(R.string.tab_library),
                icon = Icons.Rounded.LibraryMusic,
                onClick = onLibraryClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WireNavItem(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) Color.White else AuroColor.TextTertiary
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(text = label, style = AuroType.MicroLabel, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun TranslucentPlayButton(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = size / 2,
    containerColor: Color = AuroColor.SurfaceElevated,
    iconTint: Color = Color.White,
    minTouchTarget: Dp = 48.dp,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = modifier.size(minTouchTarget)) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun MiniPlayerContentRow(
    track: Track,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    leadingArtworkSlotWidth: Dp = MINI_PLAYER_HEIGHT,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingArtworkSlotWidth > 0.dp) Spacer(Modifier.width(leadingArtworkSlotWidth))
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(track.title, style = AuroType.TrackTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                formatArtistsDisplay(track.artist, stringResource(R.string.unknown_artist)),
                style = AuroType.Subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onPlayPause) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                tint = Color.White
            )
        }
        IconButton(onClick = onNext) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.cd_next),
                tint = Color.White
            )
        }
    }
}

@Composable
fun EditorialMiniPlayer(
    track: Track?,
    isPlaying: Boolean,
    progressMs: Long,
    durationMs: Long,
    coverBitmap: Bitmap?,
    onOpenNowPlaying: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    backdropLayer: GraphicsLayer? = null,
    backdropOrigin: Offset = Offset.Zero,
    isBackdropReady: () -> Boolean = { true },
    modifier: Modifier = Modifier
) {
    if (track == null) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AuroColor.SurfaceCard)
            .clickable(onClick = onOpenNowPlaying)
    ) {
        HorizontalDivider(color = AuroColor.Separator)
        Box(modifier = Modifier.fillMaxWidth().height(MINI_PLAYER_HEIGHT)) {
            Box(modifier = Modifier.size(MINI_PLAYER_HEIGHT).align(Alignment.CenterStart)) {
                if (coverBitmap != null) {
                    Image(
                        bitmap = coverBitmap.asImageBitmap(),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AuroCoverPlaceholder(modifier = Modifier.fillMaxSize())
                }
            }
            MiniPlayerContentRow(
                track = track,
                isPlaying = isPlaying,
                onPlayPause = onPlayPause,
                onNext = onNext,
                leadingArtworkSlotWidth = MINI_PLAYER_HEIGHT
            )
        }
    }
}

@Composable
fun EditorialSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = com.lucas.auro.designsystem.theme.AuroDs.typography.title,
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            TextButton(onClick = onSecondaryAction) {
                Text(
                    secondaryActionLabel,
                    style = com.lucas.auro.designsystem.theme.AuroDs.typography.caption,
                    color = com.lucas.auro.designsystem.theme.AuroDs.colors.textSecondary
                )
            }
        }
        if (onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    actionLabel ?: stringResource(R.string.view_all),
                    style = com.lucas.auro.designsystem.theme.AuroDs.typography.caption,
                    color = Color.White.copy(alpha = 0.86f)
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.86f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun EditorialScrubber(
    progressMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    activeColor: Color = Color.White,
    trackColor: Color = AuroColor.ScrubberTrack,
    showTimestampsOnlyWhenDragging: Boolean = true
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    val value = (progressMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Slider(
            value = value,
            onValueChange = { onSeek((it * safeDuration).toLong()) },
            colors = SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor,
                inactiveTrackColor = trackColor
            )
        )
        if (!showTimestampsOnlyWhenDragging) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTimeMs(progressMs), style = com.lucas.auro.designsystem.theme.AuroDs.typography.numeric)
                Text(formatTimeMs(durationMs), style = com.lucas.auro.designsystem.theme.AuroDs.typography.numeric)
            }
        }
    }
}

@Composable
fun AuroEqualizerBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    com.lucas.auro.designsystem.components.AuroDsLiveEqualizerBars(
        isPlaying = isPlaying,
        color = color,
        width = 14.dp,
        height = 12.dp,
        modifier = modifier
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuroTrackRow(
    track: Track,
    trackIndex: Int,
    isPlayingThis: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasError: Boolean = false,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    showFormatTag: Boolean = true,
    showPlayCount: Boolean = false,
    showAlbumInSubtitle: Boolean = true,
    isAudioPlaying: Boolean = LocalAuroIsPlaying.current,
    onSwipeQueue: (() -> Unit)? = null,
    onSwipeFavorite: (() -> Unit)? = null
) {
    val cover = rememberTrackCover(track, 120)
    val rowBody: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(com.lucas.auro.designsystem.theme.AuroDs.spacing.trackRowHeight)
                    .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSelectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
                Box(modifier = Modifier.size(44.dp)) {
                    if (cover != null) {
                        Image(
                            bitmap = cover.asImageBitmap(),
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AuroCoverPlaceholder(modifier = Modifier.fillMaxSize())
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isPlayingThis && !hasError) {
                            com.lucas.auro.designsystem.components.AuroDsLiveEqualizerBars(
                                isPlaying = isAudioPlaying,
                                color = Color.White,
                                width = 14.dp,
                                height = 12.dp,
                                contentDescription = "Tocando",
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        Text(
                            text = track.title,
                            style = com.lucas.auro.designsystem.theme.AuroDs.typography.label.copy(
                                fontSize = 15.sp,
                                fontWeight = if (isPlayingThis) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (hasError) AuroColor.TextTertiary else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    val artist = formatArtistsDisplay(track.artist, stringResource(R.string.unknown_artist))
                    val subtitle = buildString {
                        append(artist)
                        if (showAlbumInSubtitle && track.album.isNotBlank()) append(" · ${track.album}")
                        if (showFormatTag && track.formatTag.isNotBlank()) append(" · ${track.formatTag.uppercase(Locale.US)}")
                        if (showPlayCount && track.playCount > 0) append(" · ${track.playCount}x")
                    }
                    Text(
                        text = subtitle,
                        style = com.lucas.auro.designsystem.theme.AuroDs.typography.caption,
                        color = com.lucas.auro.designsystem.theme.AuroDs.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatTimeMs(track.durationMs),
                    style = com.lucas.auro.designsystem.theme.AuroDs.typography.numeric,
                    color = if (isPlayingThis) Color.White else com.lucas.auro.designsystem.theme.AuroDs.colors.textTertiary
                )
                IconButton(onClick = onMenuClick) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = Color.White.copy(alpha = 0.62f)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 72.dp, end = 16.dp)
                    .height(0.5.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }

    if (!isSelectionMode && (onSwipeQueue != null || onSwipeFavorite != null)) {
        val isFav = track.rating > 0
        com.lucas.auro.designsystem.components.AuroDsSwipeableTrackRow(
            startAction = if (onSwipeQueue != null) {
                com.lucas.auro.designsystem.components.AuroDsRowSwipeAction(
                    label = "Fila",
                    icon = androidx.compose.material.icons.Icons.AutoMirrored.Rounded.PlaylistAdd,
                    tint = Color.White,
                    containerColor = com.lucas.auro.designsystem.theme.AuroDs.albumAccent.vibrant.copy(alpha = 0.30f)
                )
            } else null,
            onStartAction = onSwipeQueue,
            endAction = if (onSwipeFavorite != null) {
                com.lucas.auro.designsystem.components.AuroDsRowSwipeAction(
                    label = if (isFav) "Desfavoritar" else "Favoritar",
                    icon = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    tint = Color.White,
                    containerColor = com.lucas.auro.designsystem.theme.AuroDs.albumAccent.vibrant.copy(alpha = 0.28f)
                )
            } else null,
            onEndAction = onSwipeFavorite,
            modifier = modifier
        ) {
            rowBody()
        }
    } else {
        Box(modifier = modifier) {
            rowBody()
        }
    }
}

@Composable
fun AuroTopFade(modifier: Modifier = Modifier) {}

@Composable
fun AuroTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    breadcrumb: String? = null,
    isRoot: Boolean = false,
    canGoBack: Boolean = false,
    onBackClick: () -> Unit = {},
    rightActions: @Composable RowScope.() -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(start = if (canGoBack) 12.dp else 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canGoBack) {
                val backInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .auroPressScale(backInteraction, pressedScale = 0.92f)
                        .auroStaticCrystalSurface(
                            CircleShape,
                            spec = AuroDsOrganicGlassSpec.Buttons
                        )
                        .clickable(
                            interactionSource = backInteraction,
                            indication = null,
                            onClick = onBackClick
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                if (!breadcrumb.isNullOrBlank()) {
                    Text(
                        breadcrumb,
                        style = com.lucas.auro.designsystem.theme.AuroDs.typography.caption.copy(fontSize = 11.sp),
                        color = com.lucas.auro.designsystem.theme.AuroDs.colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    title,
                    style = com.lucas.auro.designsystem.theme.AuroDs.typography.headline,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        style = com.lucas.auro.designsystem.theme.AuroDs.typography.caption,
                        color = com.lucas.auro.designsystem.theme.AuroDs.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            rightActions()
        }
    }
}

@Composable
fun AuroAlphabetFastScroller(
    onLetterSelected: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val alphabet = remember { listOf('#') + ('A'..'Z').toList() }
    Column(
        modifier = modifier
            .width(24.dp)
            .fillMaxHeight()
            .pointerInput(alphabet) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val idx = ((change.position.y / size.height.coerceAtLeast(1)) * alphabet.size)
                        .toInt()
                        .coerceIn(0, alphabet.lastIndex)
                    onLetterSelected(alphabet[idx])
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        alphabet.forEach { ch ->
            Text(text = ch.toString(), style = AuroType.FastScroller, fontSize = 8.sp)
        }
    }
}

fun normalizeBaseLetter(c: Char): Char {
    val upper = c.uppercaseChar()
    return when (upper) {
        'Á', 'À', 'Â', 'Ã', 'Ä' -> 'A'
        'É', 'È', 'Ê', 'Ë' -> 'E'
        'Í', 'Ì', 'Î', 'Ï' -> 'I'
        'Ó', 'Ò', 'Ô', 'Õ', 'Ö' -> 'O'
        'Ú', 'Ù', 'Û', 'Ü' -> 'U'
        'Ç' -> 'C'
        else -> upper
    }
}

fun matchesFirstLetter(text: String, targetLetter: Char): Boolean {
    val first = text.trimStart().firstOrNull() ?: return targetLetter == '#'
    val norm = normalizeBaseLetter(first)
    return if (targetLetter == '#') !norm.isLetter() else norm == targetLetter
}

@Composable
fun AuroRatingBar(
    rating: Int,
    onRatingSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..5) {
            IconButton(onClick = { onRatingSelected(if (rating == i) 0 else i) }) {
                Icon(
                    imageVector = if (i <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "$i",
                    tint = if (i <= rating) com.lucas.auro.designsystem.theme.AuroDs.albumAccent.vibrant else AuroColor.TextTertiary
                )
            }
        }
    }
}

@Composable
fun AuroSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    com.lucas.auro.designsystem.components.AuroDsSwitch(
        checked = checked,
        onCheckedChange = { if (enabled) onCheckedChange?.invoke(it) },
        modifier = modifier
    )
}

@Composable
fun AuroSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    contentDescription: String? = null,
    stateDescription: String? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        enabled = enabled,
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.White,
            inactiveTrackColor = AuroColor.ScrubberTrack
        ),
        modifier = modifier.fillMaxWidth()
    )
}
