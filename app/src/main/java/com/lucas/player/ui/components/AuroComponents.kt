package com.lucas.player.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import android.widget.ImageView
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.unit.Dp
import kotlin.math.abs
import kotlin.math.sin
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.player.R
import com.lucas.player.data.CoverArtLoader
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.*
import com.lucas.player.ui.navigation.NavScreen
import com.lucas.player.ui.theme.*
import java.util.Locale

/**
 * AURŌ DESIGN SYSTEM v2 - COMPONENTES
 * Todos os objetos de vidro leem a luz global e são fundidos sobre o preto absoluto (#000000).
 */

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

/**
 * EDITORIAL FLOATING NAVBAR (Editorial Dark OLED)
 * 4 abas minimalistas com apenas ícones: Início, Buscar, Biblioteca, Ajustes/Áudio.
 * Blur gradiente progressivo (API 31+): suave/ralo no topo até intenso/forçado embaixo.
 */
val NAV_BAR_HEIGHT = 56.dp
val MINI_PLAYER_HEIGHT = 64.dp
val MINI_PLAYER_HORIZONTAL_MARGIN = 14.dp
val MINI_PLAYER_BOTTOM_GAP = 8.dp

/**
 * Lê o raio físico real dos cantos inferiores da tela via WindowInsets (API 31+, px -> dp),
 * com atualização reativa após layout/insets e fallback de 38.dp para telas curvas
 * (como o Moto Edge 60 Fusion, onde o framework pode reportar ~27.dp conservador).
 */
@Composable
fun rememberDeviceCornerRadius(fallback: Dp = 38.dp): Dp {
    val view = LocalView.current
    val density = LocalDensity.current

    fun readRadius(): Dp {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return fallback
        val insets = view.rootWindowInsets ?: return fallback
        val leftPx = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0
        val rightPx = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius ?: 0
        val rawPx = maxOf(leftPx, rightPx)
        if (rawPx <= 0) return fallback
        val rawDp = with(density) { rawPx.toDp() }
        return if (rawDp >= 20.dp) maxOf(rawDp, 38.dp) else rawDp
    }

    var cornerRadiusDp by remember(view, density, fallback) { mutableStateOf(readRadius()) }

    DisposableEffect(view, density, fallback) {
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val updated = readRadius()
            if (updated != cornerRadiusDp) {
                cornerRadiusDp = updated
            }
        }
        view.addOnLayoutChangeListener(listener)
        val immediate = readRadius()
        if (immediate != cornerRadiusDp) {
            cornerRadiusDp = immediate
        }
        onDispose {
            view.removeOnLayoutChangeListener(listener)
        }
    }

    return cornerRadiusDp
}

/**
 * Constrói um Path com cantos de curva contínua (squircle estilo iOS / G2) dentro do retângulo dado.
 * Passa exatamente pelo ápice concêntrico de 45° do raio `r` enquanto suaviza a transição reta -> curva
 * segundo `cornerSmoothing` (padrão 0.6f).
 */
fun buildContinuousRoundedRectPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    topLeft: Float,
    topRight: Float,
    bottomRight: Float,
    bottomLeft: Float,
    cornerSmoothing: Float = 0.6f
): Path {
    val w = (right - left).coerceAtLeast(0f)
    val h = (bottom - top).coerceAtLeast(0f)
    if (w <= 0f || h <= 0f) return Path()

    val s = cornerSmoothing.coerceIn(0f, 1f)
    val maxCorner = minOf(w, h)
    var tl = topLeft.coerceIn(0f, maxCorner)
    var tr = topRight.coerceIn(0f, maxCorner)
    var br = bottomRight.coerceIn(0f, maxCorner)
    var bl = bottomLeft.coerceIn(0f, maxCorner)

    // Garante que pares adjacentes nunca excedam a aresta compartilhada
    if (tl + tr > w && (tl + tr) > 0f) {
        val f = w / (tl + tr)
        tl *= f; tr *= f
    }
    if (bl + br > w && (bl + br) > 0f) {
        val f = w / (bl + br)
        bl *= f; br *= f
    }
    if (tl + bl > h && (tl + bl) > 0f) {
        val f = h / (tl + bl)
        tl *= f; bl *= f
    }
    if (tr + br > h && (tr + br) > 0f) {
        val f = h / (tr + br)
        tr *= f; br *= f
    }

    val extFactor = 1f + 0.45f * s
    var tlExtX = tl * extFactor
    var trExtX = tr * extFactor
    var blExtX = bl * extFactor
    var brExtX = br * extFactor
    var tlExtY = tl * extFactor
    var blExtY = bl * extFactor
    var trExtY = tr * extFactor
    var brExtY = br * extFactor

    if (tlExtX + trExtX > w && (tlExtX + trExtX) > 0f) {
        val f = w / (tlExtX + trExtX)
        tlExtX *= f; trExtX *= f
    }
    if (blExtX + brExtX > w && (blExtX + brExtX) > 0f) {
        val f = w / (blExtX + brExtX)
        blExtX *= f; brExtX *= f
    }
    if (tlExtY + blExtY > h && (tlExtY + blExtY) > 0f) {
        val f = h / (tlExtY + blExtY)
        tlExtY *= f; blExtY *= f
    }
    if (trExtY + brExtY > h && (trExtY + brExtY) > 0f) {
        val f = h / (trExtY + brExtY)
        trExtY *= f; brExtY *= f
    }

    // Constantes do arco de 45° para manter distância concêntrica exata no ápice diagonal
    val apexFactor = 0.29289322f   // 1 - cos(45°)
    val handleFactor = 0.26521649f // (4/3) * tan(pi/16)
    val straightPull = 0.42f

    return Path().apply {
        moveTo(left + tlExtX, top)

        // Aresta superior -> Canto superior direito
        lineTo(right - trExtX, top)
        if (tr > 0.01f) {
            val d = apexFactor * tr
            val t = handleFactor * tr
            val c1x = right - (trExtX - straightPull * (trExtX - d))
            val c4y = top + (trExtY - straightPull * (trExtY - d))
            cubicTo(c1x, top, right - d - t, top + d - t, right - d, top + d)
            cubicTo(right - d + t, top + d + t, right, c4y, right, top + trExtY)
        }

        // Aresta direita -> Canto inferior direito
        lineTo(right, bottom - brExtY)
        if (br > 0.01f) {
            val d = apexFactor * br
            val t = handleFactor * br
            val c1y = bottom - (brExtY - straightPull * (brExtY - d))
            val c4x = right - (brExtX - straightPull * (brExtX - d))
            cubicTo(right, c1y, right - d + t, bottom - d - t, right - d, bottom - d)
            cubicTo(right - d - t, bottom - d + t, c4x, bottom, right - brExtX, bottom)
        }

        // Aresta inferior -> Canto inferior esquerdo
        lineTo(left + blExtX, bottom)
        if (bl > 0.01f) {
            val d = apexFactor * bl
            val t = handleFactor * bl
            val c1x = left + (blExtX - straightPull * (blExtX - d))
            val c4y = bottom - (blExtY - straightPull * (blExtY - d))
            cubicTo(c1x, bottom, left + d + t, bottom - d + t, left + d, bottom - d)
            cubicTo(left + d - t, bottom - d - t, left, c4y, left, bottom - blExtY)
        }

        // Aresta esquerda -> Canto superior esquerdo
        lineTo(left, top + tlExtY)
        if (tl > 0.01f) {
            val d = apexFactor * tl
            val t = handleFactor * tl
            val c1y = top + (tlExtY - straightPull * (tlExtY - d))
            val c4x = left + (tlExtX - straightPull * (tlExtX - d))
            cubicTo(left, c1y, left + d - t, top + d + t, left + d, top + d)
            cubicTo(left + d + t, top + d - t, c4x, top, left + tlExtX, top)
        }

        close()
    }
}

/**
 * Shape com cantos de curva contínua (squircle estilo iOS com cornerSmoothing = 0.6f),
 * acompanhando a transição orgânica de reta para curva do vidro físico do aparelho.
 */
class ContinuousRoundedCornerShape(
    private val topStart: Dp = 0.dp,
    private val topEnd: Dp = 0.dp,
    private val bottomEnd: Dp = 0.dp,
    private val bottomStart: Dp = 0.dp,
    private val cornerSmoothing: Float = 0.6f
) : Shape {
    constructor(size: Dp, cornerSmoothing: Float = 0.6f) : this(
        topStart = size,
        topEnd = size,
        bottomEnd = size,
        bottomStart = size,
        cornerSmoothing = cornerSmoothing
    )

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        if (size.width <= 0f || size.height <= 0f) {
            return Outline.Rectangle(androidx.compose.ui.geometry.Rect.Zero)
        }
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val tl = with(density) { (if (isRtl) topEnd else topStart).toPx() }
        val tr = with(density) { (if (isRtl) topStart else topEnd).toPx() }
        val br = with(density) { (if (isRtl) bottomStart else bottomEnd).toPx() }
        val bl = with(density) { (if (isRtl) bottomEnd else bottomStart).toPx() }
        return Outline.Generic(
            buildContinuousRoundedRectPath(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeft = tl,
                topRight = tr,
                bottomRight = br,
                bottomLeft = bl,
                cornerSmoothing = cornerSmoothing
            )
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ContinuousRoundedCornerShape) return false
        return topStart == other.topStart &&
            topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd &&
            bottomStart == other.bottomStart &&
            cornerSmoothing == other.cornerSmoothing
    }

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        result = 31 * result + cornerSmoothing.hashCode()
        return result
    }
}

private const val ORGANIC_FROSTED_GLASS_AGSL = """
uniform shader uContent;
uniform float2 uSize;
uniform float4 uRadii;
uniform float  uPress;
uniform float  uIsDarkCanvas;

float sdRoundBox(float2 p, float2 b, float4 r) {
    float2 s = (p.x > 0.0) ? float2(r.y, r.z) : float2(r.x, r.w);
    float rad = (p.y > 0.0) ? s.y : s.x;
    rad = min(rad, min(b.x, b.y));
    float2 q = abs(p) - b + float2(rad);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;
}

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(2.0));
    float2 halfSize = safeSize * 0.5;
    float2 p = fragCoord - halfSize;
    float dist = sdRoundBox(p, halfSize, uRadii);

    // Gradiente do SDF (normal externa) para refração óptica suave nas margens — sem linha pintada
    float eps = 1.0;
    float gx = sdRoundBox(p + float2(eps, 0.0), halfSize, uRadii) - sdRoundBox(p - float2(eps, 0.0), halfSize, uRadii);
    float gy = sdRoundBox(p + float2(0.0, eps), halfSize, uRadii) - sdRoundBox(p - float2(0.0, eps), halfSize, uRadii);
    float2 normal = float2(gx, gy) / max(length(float2(gx, gy)), 0.0001);

    // Refração óptica espessa + micro-dispersão cromática orgânica apenas na zona curva externa
    float refractZone = smoothstep(-24.0, 0.0, dist);
    float rPow = refractZone * refractZone;
    float bend = rPow * 8.0;
    float disp = rPow * 1.6;
    float2 maxCoord = max(safeSize - float2(1.0), float2(1.0));
    float2 sampleBase = clamp(fragCoord - normal * bend, float2(1.0), maxCoord);
    float2 posR = clamp(sampleBase - normal * disp, float2(1.0), maxCoord);
    float2 posB = clamp(sampleBase + normal * disp, float2(1.0), maxCoord);

    half4 cG = uContent.eval(sampleBase);
    half4 cR = uContent.eval(posR);
    half4 cB = uContent.eval(posB);

    float3 bg = float3(float(cR.r), float(cG.g), float(cB.b));
    float alphaG = float(cG.a);
    if (alphaG > 0.01) {
        bg = float3(
            float(cR.r) / max(float(cR.a), 0.01),
            float(cG.g) / alphaG,
            float(cB.b) / max(float(cB.a), 0.01)
        );
    } else {
        bg = float3(0.05, 0.05, 0.055);
    }

    // Vibrancy neutra no backdrop desfocado (saturação 1.22x)
    float luma = dot(bg, float3(0.2126, 0.7152, 0.0722));
    float3 vivid = clamp(mix(float3(luma), bg, 1.22), float3(0.0), float3(1.0));

    // Transferência óptica fiel à textura fosca fumê da referência (sem borda e sem tint artificial)
    float3 glass;
    if (uIsDarkCanvas > 0.5) {
        // Mini Player sobre #000000: mantém corpo fosco real mesmo sobre preto puro
        glass = vivid * 0.78 + float3(0.145, 0.148, 0.156);
    } else {
        // Blocos 3+2 do Player sobre fundo colorido: deixa cor vazar com profundidade fumê orgânica
        glass = (vivid / (1.0 + 0.16 * luma)) * 0.76 + float3(0.095, 0.098, 0.104);
    }

    // Brilho volumétrico sedoso diagonal (iluminação ambiente difusa vinda do topo-centro-esquerda)
    float2 uv = fragCoord / safeSize;
    float2 dSheen = uv - float2(0.36, 0.10);
    float sheen = exp(-dot(dSheen, dSheen) * 2.8);
    float diag = smoothstep(0.0, 1.0, 1.0 - uv.y * 0.75 - uv.x * 0.25);
    glass += float3(0.095, 0.100, 0.108) * sheen + float3(0.032, 0.034, 0.038) * diag;
    glass -= float3(0.025) * (1.0 - diag);

    // Difusão subsuperficial larga e macia de vidro curvo — zero linha de contorno/borda
    float softDepth = smoothstep(-28.0, -1.5, dist) * (1.0 - smoothstep(-2.0, 0.0, dist));
    float litDir = dot(normal, normalize(float2(-0.30, -0.95)));
    glass += float3(litDir * softDepth * 0.028);

    // Micro-grão fosco/jateado acetinado (elimina banding preservando textura sedosa da referência)
    float grain = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5;
    glass += float3(grain * 0.008);

    // Feedback sutil de pressão
    glass += float3(0.055 * uPress);

    return half4(half3(clamp(glass, float3(0.0), float3(1.0))), half(1.0));
}
"""

private var cachedFrostedGrainBitmap: Bitmap? = null

@Composable
private fun rememberFrostedGrainBrush(): ShaderBrush {
    return remember {
        val bmp = cachedFrostedGrainBitmap ?: run {
            val size = 96
            val pixels = IntArray(size * size)
            var state = 0x9E3779B9.toInt()
            for (i in pixels.indices) {
                state = state xor (state shl 13)
                state = state xor (state ushr 17)
                state = state xor (state shl 5)
                val v = state and 0xFF
                val isLight = (v and 1) == 0
                val alpha = 2 + (v ushr 6) // alpha 2..5 — acabamento acetinado ultra fino sem areia
                val rgb = if (isLight) 0xFFFFFF else 0x000000
                pixels[i] = (alpha shl 24) or rgb
            }
            Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).also {
                cachedFrostedGrainBitmap = it
            }
        }
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}

/**
 * Superfície unificada de vidro fosco fumê orgânico inspirada na textura óptica da referência:
 * blur de hardware oversampled (32.dp) + refração/dispersão AGSL (API 33+) + brilho volumétrico
 * diagonal + micro-grão jateado fino. Zero borda desenhada, zero tint artificial e zero bloco interno.
 */
@Composable
fun AuroOrganicGlassSurface(
    backdropLayer: GraphicsLayer?,
    backdropOrigin: Offset,
    isBackdropReady: () -> Boolean,
    topStartRadius: Dp,
    topEndRadius: Dp,
    bottomEndRadius: Dp,
    bottomStartRadius: Dp,
    isDarkCanvas: Boolean,
    pressAmount: Float = 0f,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var surfaceOrigin by remember { mutableStateOf(Offset.Zero) }
    var surfaceSize by remember { mutableStateOf(Size.Zero) }
    val blurPx = remember(density) { with(density) { 32.dp.toPx() } }
    val tlPx = remember(density, topStartRadius) { with(density) { topStartRadius.toPx() } }
    val trPx = remember(density, topEndRadius) { with(density) { topEndRadius.toPx() } }
    val brPx = remember(density, bottomEndRadius) { with(density) { bottomEndRadius.toPx() } }
    val blPx = remember(density, bottomStartRadius) { with(density) { bottomStartRadius.toPx() } }
    val grainBrush = rememberFrostedGrainBrush()

    val agslEffect = remember(surfaceSize, tlPx, trPx, brPx, blPx, pressAmount, isDarkCanvas) {
        if (
            backdropLayer != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            surfaceSize.width > 2f &&
            surfaceSize.height > 2f
        ) {
            try {
                val shader = RuntimeShader(ORGANIC_FROSTED_GLASS_AGSL).apply {
                    setFloatUniform("uSize", surfaceSize.width, surfaceSize.height)
                    setFloatUniform("uRadii", tlPx, trPx, brPx, blPx)
                    setFloatUniform("uPress", pressAmount.coerceIn(0f, 1f))
                    setFloatUniform("uIsDarkCanvas", if (isDarkCanvas) 1f else 0f)
                }
                AndroidRenderEffect.createRuntimeShaderEffect(shader, "uContent")
                    .asComposeRenderEffect()
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onGloballyPositioned { coords ->
                surfaceOrigin = coords.positionInRoot()
                surfaceSize = Size(
                    coords.size.width.toFloat(),
                    coords.size.height.toFloat()
                )
            }
    ) {
        // Camada óptica: blur de hardware oversampled (32.dp) envolvido pelo shader AGSL (API 33+)
        val hasHardwareBlur = backdropLayer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        if (hasHardwareBlur && backdropLayer != null) {
            val outerOpticsModifier = if (agslEffect != null) {
                Modifier
                    .matchParentSize()
                    .graphicsLayer { renderEffect = agslEffect }
            } else {
                Modifier.matchParentSize()
            }

            Box(modifier = outerOpticsModifier) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .layout { measurable, constraints ->
                            val padPx = blurPx.toInt()
                            val w = constraints.maxWidth.coerceAtLeast(1)
                            val h = constraints.maxHeight.coerceAtLeast(1)
                            val placeable = measurable.measure(
                                androidx.compose.ui.unit.Constraints.fixed(w + padPx * 2, h + padPx * 2)
                            )
                            layout(w, h) {
                                placeable.place(-padPx, -padPx)
                            }
                        }
                        .graphicsLayer {
                            renderEffect = BlurEffect(
                                radiusX = blurPx,
                                radiusY = blurPx,
                                edgeTreatment = TileMode.Clamp
                            )
                        }
                        .drawBehind {
                            if (!isBackdropReady()) return@drawBehind
                            if (backdropLayer.size.width <= 0 || backdropLayer.size.height <= 0) return@drawBehind
                            val padPx = blurPx.toInt().toFloat()
                            val dx = (surfaceOrigin.x - padPx) - backdropOrigin.x
                            val dy = (surfaceOrigin.y - padPx) - backdropOrigin.y
                            try {
                                clipRect(0f, 0f, size.width, size.height) {
                                    translate(left = -dx, top = -dy) {
                                        drawLayer(backdropLayer)
                                    }
                                }
                            } catch (_: Throwable) {}
                        }
                )
            }
        }

        // Fallback óptico rico para API 31–32 / <31 (zero borda desenhada)
        if (agslEffect == null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        // Base fosca fumê neutra (mantém presença física real sobre preto puro)
                        val baseColor = when {
                            !hasHardwareBlur && isDarkCanvas -> Color(0xFF222428).copy(alpha = 0.78f)
                            !hasHardwareBlur -> Color(0xFF1A1B20).copy(alpha = 0.56f)
                            isDarkCanvas -> Color(0xFF222428).copy(alpha = 0.44f)
                            else -> Color(0xFF1A1B20).copy(alpha = 0.30f)
                        }
                        drawRect(color = baseColor)

                        // Brilho volumétrico sedoso vindo do topo-centro-esquerda
                        val sheenAlpha = if (isDarkCanvas) 0.11f else 0.13f
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = sheenAlpha),
                                    Color.White.copy(alpha = sheenAlpha * 0.35f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.36f, size.height * 0.10f),
                                radius = maxOf(size.width, size.height) * 0.95f
                            )
                        )

                        // Profundidade fumê sutil no lado oposto (diagonal)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.035f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.16f)
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            )
                        )

                        // Micro-grão fosco/jateado fino
                        drawRect(brush = grainBrush)

                        if (pressAmount > 0.001f) {
                            drawRect(color = Color.White.copy(alpha = 0.06f * pressAmount.coerceIn(0f, 1f)))
                        }
                    }
            )
        }
    }
}

/**
 * Wrapper fino de compatibilidade para o Mini Player sobre fundo escuro OLED (#000000).
 */
@Composable
fun NeutralFrostedGlassSurface(
    backdropLayer: GraphicsLayer?,
    backdropOrigin: Offset,
    isBackdropReady: () -> Boolean,
    cornerRadiusDp: Dp,
    modifier: Modifier = Modifier
) {
    AuroOrganicGlassSurface(
        backdropLayer = backdropLayer,
        backdropOrigin = backdropOrigin,
        isBackdropReady = isBackdropReady,
        topStartRadius = cornerRadiusDp,
        topEndRadius = cornerRadiusDp,
        bottomEndRadius = cornerRadiusDp,
        bottomStartRadius = cornerRadiusDp,
        isDarkCanvas = true,
        pressAmount = 0f,
        modifier = modifier
    )
}

/**
 * Barra de navegação inferior colada na base da tela (edge-to-edge com navigationBarsPadding()),
 * com exatamente os 3 destinos: Início, Buscar e Biblioteca. Sem linha divisória rígida no topo.
 */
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
    val density = LocalDensity.current
    var navPosition by remember { mutableStateOf(Offset.Zero) }
    val blurLightPx = remember(density) { with(density) { 6.dp.toPx() } }
    val blurMidPx = remember(density) { with(density) { 16.dp.toPx() } }
    val blurStrongPx = remember(density) { with(density) { 32.dp.toPx() } }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = transitionProgressProvider().coerceIn(0f, 1f)
                val end = if (isClosing) 0.30f else 0.25f
                val t = (p / end).coerceIn(0f, 1f)
                translationY = size.height * t
                alpha = 1f - t
            }
            .onGloballyPositioned { navPosition = it.positionInRoot() }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Main)
                        if (transitionProgressProvider() <= 0.02f) {
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .clipToBounds()
    ) {
        val hasRealBlur = backdropLayer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        if (hasRealBlur && backdropLayer != null) {
            ProgressiveBlurTier(
                backdropLayer = backdropLayer,
                backdropOrigin = backdropOrigin,
                navPosition = navPosition,
                isBackdropReady = isBackdropReady,
                blurRadiusPx = blurLightPx,
                maxBlurPx = blurStrongPx,
                maskBrush = remember {
                    Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.22f),
                        0.32f to Color.Black.copy(alpha = 0.85f),
                        0.65f to Color.Black,
                        1.00f to Color.Black
                    )
                }
            )
            ProgressiveBlurTier(
                backdropLayer = backdropLayer,
                backdropOrigin = backdropOrigin,
                navPosition = navPosition,
                isBackdropReady = isBackdropReady,
                blurRadiusPx = blurMidPx,
                maxBlurPx = blurStrongPx,
                maskBrush = remember {
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.18f to Color.Black.copy(alpha = 0.28f),
                        0.55f to Color.Black.copy(alpha = 0.90f),
                        1.00f to Color.Black
                    )
                }
            )
            ProgressiveBlurTier(
                backdropLayer = backdropLayer,
                backdropOrigin = backdropOrigin,
                navPosition = navPosition,
                isBackdropReady = isBackdropReady,
                blurRadiusPx = blurStrongPx,
                maxBlurPx = blurStrongPx,
                maskBrush = remember {
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.36f to Color.Transparent,
                        0.72f to Color.Black.copy(alpha = 0.78f),
                        1.00f to Color.Black
                    )
                }
            )
        }

        // Gradiente escuro translúcido suave (sem linha divisória rígida no topo)
        val tintGradient = remember(hasRealBlur) {
            if (hasRealBlur) {
                Brush.verticalGradient(
                    0.00f to Color(0x00000000),
                    0.35f to Color(0x66050507),
                    0.75f to Color(0xCC030305),
                    1.00f to Color(0xEB000000)
                )
            } else {
                Brush.verticalGradient(
                    0.00f to Color(0x24000000),
                    0.42f to Color(0xB8050507),
                    1.00f to Color(0xF5000000)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(tintGradient)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NAV_BAR_HEIGHT)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorialNavItem(
                    activeIcon = Icons.Rounded.Home,
                    inactiveIcon = Icons.Outlined.Home,
                    label = stringResource(R.string.tab_home),
                    isActive = currentScreen is NavScreen.Home,
                    onClick = onHomeClick,
                    modifier = Modifier.weight(1f)
                )
                EditorialNavItem(
                    activeIcon = Icons.Rounded.Search,
                    inactiveIcon = Icons.Outlined.Search,
                    label = stringResource(R.string.tab_search),
                    isActive = currentScreen is NavScreen.Search,
                    onClick = onSearchClick,
                    modifier = Modifier.weight(1f)
                )
                EditorialNavItem(
                    activeIcon = Icons.Rounded.LibraryMusic,
                    inactiveIcon = Icons.Outlined.LibraryMusic,
                    label = stringResource(R.string.tab_library),
                    isActive = currentScreen is NavScreen.LibraryRoot ||
                        currentScreen is NavScreen.CategoryList ||
                        currentScreen is NavScreen.Drilldown ||
                        currentScreen is NavScreen.MostPlayed ||
                        currentScreen is NavScreen.ArtistProfile ||
                        currentScreen is NavScreen.ArtistTracks ||
                        currentScreen is NavScreen.ArtistDiscography ||
                        currentScreen is NavScreen.AlbumCollectionDetail,
                    onClick = onLibraryClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BoxScope.ProgressiveBlurTier(
    backdropLayer: GraphicsLayer,
    backdropOrigin: Offset,
    navPosition: Offset,
    isBackdropReady: () -> Boolean,
    blurRadiusPx: Float,
    maxBlurPx: Float,
    maskBrush: Brush
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    Box(
        modifier = Modifier
            .matchParentSize()
            .clipToBounds()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = maskBrush,
                    blendMode = BlendMode.DstIn
                )
            }
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    renderEffect = BlurEffect(
                        radiusX = blurRadiusPx,
                        radiusY = blurRadiusPx,
                        edgeTreatment = TileMode.Clamp
                    )
                }
                .drawBehind {
                    if (!isBackdropReady()) return@drawBehind
                    if (backdropLayer.size.width <= 0 || backdropLayer.size.height <= 0) return@drawBehind
                    val dx = navPosition.x - backdropOrigin.x
                    val dy = navPosition.y - backdropOrigin.y
                    try {
                        clipRect(
                            left = 0f,
                            top = -maxBlurPx,
                            right = size.width,
                            bottom = size.height
                        ) {
                            translate(left = -dx, top = -dy) {
                                drawLayer(backdropLayer)
                            }
                        }
                    } catch (_: Throwable) {}
                }
        )
    }
}

@Composable
private fun EditorialNavItem(
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = AuroMotion.press(),
        label = "nav_icon_scale"
    )

    val tint by animateColorAsState(
        targetValue = if (isActive) Color.White else Color.White.copy(alpha = 0.50f),
        animationSpec = AuroMotion.effectsFast(),
        label = "nav_icon_tint"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    AuroHaptics.tick(view)
                    onClick()
                }
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isActive) activeIcon else inactiveIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = AuroType.MicroLabel.copy(
                fontSize = 10.5.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * TRANSLUCENT PLAY BUTTON (Editorial Dark OLED)
 * Botão circular translúcido (#FFFFFF @ 22%) com ícone branco e escala interativa.
 */
@Composable
fun TranslucentPlayButton(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = size / 2,
    containerColor: Color = AuroColor.ControlGlass,
    iconTint: Color = Color.White,
    minTouchTarget: Dp = 48.dp,
    onClick: () -> Unit
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = AuroMotion.press(),
        label = "translucent_play_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = minTouchTarget, minHeight = minTouchTarget)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    AuroHaptics.click(view)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .scale(scale)
                .clip(shape)
                .background(containerColor)
                .border(0.5.dp, Color.White.copy(alpha = 0.18f), shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                tint = iconTint,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

/**
 * Conteúdo textual e controles limpos do Mini Player flutuante (sem capa embutida quando a capa
 * é compartilhada pela animação contínua 0f..1f, ou com espaço reservado à esquerda).
 */
@Composable
fun MiniPlayerContentRow(
    track: Track,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    leadingArtworkSlotWidth: Dp = MINI_PLAYER_HEIGHT,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    Row(
        modifier = modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingArtworkSlotWidth > 0.dp) {
            Spacer(modifier = Modifier.width(leadingArtworkSlotWidth))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 4.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = track.title,
                style = AuroType.TrackTitle.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatArtistsDisplay(track.artist, stringResource(R.string.unknown_artist)),
                style = AuroType.Subtitle.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp
                ),
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Apenas 2 ícones limpos sem círculo ao redor: Play/Pause e Próxima faixa (alvo >= 44.dp)
        Box(
            modifier = Modifier
                .size(44.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    AuroHaptics.click(view)
                    onPlayPause()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    AuroHaptics.click(view)
                    onNext()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.cd_next),
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))
    }
}

/**
 * MINI PLAYER FLUTUANTE (Vidro neutro fosco + capa 1:1 flush + geometria concêntrica).
 * Uso standalone quando não controlado pelo overlay de transição contínua.
 */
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

    val view = LocalView.current
    val screenCornerRadius = rememberDeviceCornerRadius()
    val miniCardRadius = (screenCornerRadius - MINI_PLAYER_HORIZONTAL_MARGIN).coerceAtLeast(16.dp)
    val cardShape = remember(miniCardRadius) {
        ContinuousRoundedCornerShape(size = miniCardRadius, cornerSmoothing = 0.6f)
    }

    var totalDragX by remember { mutableFloatStateOf(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MINI_PLAYER_HORIZONTAL_MARGIN)
            .height(MINI_PLAYER_HEIGHT)
            .clip(cardShape)
            .pointerInput(track.id) {
                detectDragGestures(
                    onDragStart = {
                        totalDragX = 0f
                        totalDragY = 0f
                    },
                    onDragEnd = {
                        if (abs(totalDragY) > abs(totalDragX) && totalDragY < -20f) {
                            AuroHaptics.click(view)
                            onOpenNowPlaying()
                        } else if (abs(totalDragX) > 30f) {
                            AuroHaptics.click(view)
                            if (totalDragX < 0) onNext() else onPrevious()
                        }
                    }
                ) { change, dragAmount ->
                    change.consume()
                    totalDragX += dragAmount.x
                    totalDragY += dragAmount.y
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenNowPlaying
            )
    ) {
        NeutralFrostedGlassSurface(
            backdropLayer = backdropLayer,
            backdropOrigin = backdropOrigin,
            isBackdropReady = isBackdropReady,
            cornerRadiusDp = miniCardRadius,
            modifier = Modifier.matchParentSize()
        )

        // Capa 1:1 colada (flush) ocupando 100% da altura sem padding nas bordas esquerda/topo/base
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(MINI_PLAYER_HEIGHT)
        ) {
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_album_cover),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AuroCoverPlaceholder(
                    modifier = Modifier.fillMaxSize(),
                    glass = false,
                    shape = RectangleShape
                )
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

/**
 * EDITORIAL SECTION HEADER (Editorial Dark OLED)
 * Título de seção com chevron discreto `>` quando clicável para abrir lista completa,
 * e suporte opcional a ações em pílula quando `actionLabel` explícito for fornecido.
 */
@Composable
fun EditorialSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    val viewAllLabel = stringResource(R.string.view_all)
    val useChevronHeader = onAction != null && (actionLabel == null || actionLabel == viewAllLabel)
    val view = LocalView.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (useChevronHeader && onAction != null) {
                    Modifier.clickable {
                        AuroHaptics.click(view)
                        onAction()
                    }
                } else Modifier
            )
            .padding(horizontal = AuroSpace.ScreenMargin, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = AuroType.SectionTitle,
                color = AuroColor.TextPrimary
            )
            if (useChevronHeader) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AuroColor.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .clip(CircleShape)
                        .background(AuroColor.PillMuted)
                        .clickable(onClick = onSecondaryAction)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = secondaryActionLabel,
                        style = AuroType.MicroLabel.copy(
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    )
                }
            }
            if (!useChevronHeader && actionLabel != null && onAction != null) {
                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .clip(CircleShape)
                        .background(AuroColor.PillMuted)
                        .clickable(onClick = onAction)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        style = AuroType.MicroLabel.copy(
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    )
                }
            }
        }
    }
}

/**
 * EDITORIAL SCRUBBER (Editorial Dark OLED)
 * Canvas preciso, bolinha perfeitamente circular de 0% a 100%, e onda sutil em reprodução.
 */
@Composable
fun EditorialScrubber(
    progressMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    activeColor: Color = Color.White,
    trackColor: Color = Color.White.copy(alpha = 0.24f),
    showTimestampsOnlyWhenDragging: Boolean = true
) {
    val reduceMotion = rememberReduceMotion()
    var isDragging by remember { mutableStateOf(false) }
    var draggingFraction by remember { mutableFloatStateOf(-1f) }
    val view = LocalView.current

    val currentFraction = if (durationMs > 0) (progressMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val displayFraction = (if (draggingFraction >= 0f) draggingFraction else currentFraction).coerceIn(0f, 1f)

    val showWave = isPlaying && !isDragging && !reduceMotion
    val waveFactor by animateFloatAsState(
        targetValue = if (showWave) 1f else 0f,
        animationSpec = AuroMotion.spec(reduceMotion, AuroMotion.effectsFast()),
        label = "scrubberWaveAmp"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.25f else 1f,
        animationSpec = AuroMotion.spec(reduceMotion, AuroMotion.spatialFast()),
        label = "scrubberThumbScale"
    )

    val wavePhase = if (showWave) {
        val inf = rememberInfiniteTransition(label = "scrubberWave")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
            label = "wavePhase"
        ).value
    } else 0f

    Column(modifier = modifier.fillMaxWidth()) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .pointerInput(durationMs) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            draggingFraction = (offset.x / size.width).coerceIn(0f, 1f)
                            AuroHaptics.sliderTick(view)
                        },
                        onDragEnd = {
                            if (draggingFraction >= 0f) onSeek((draggingFraction * durationMs).toLong())
                            draggingFraction = -1f
                            isDragging = false
                            AuroHaptics.click(view)
                        },
                        onDragCancel = {
                            draggingFraction = -1f
                            isDragging = false
                        }
                    ) { change, _ ->
                        change.consume()
                        draggingFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                }
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width).coerceIn(0f, 1f)
                        onSeek((f * durationMs).toLong())
                        AuroHaptics.sliderTick(view)
                    }
                }
        ) {
            val baseThumbR = 6.dp.toPx()
            val padX = baseThumbR * 1.25f
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val activeX = padX + usableW * displayFraction
            val cy = size.height / 2f
            val strokeW = 2.8.dp.toPx()

            // Trilho inativo (reto)
            drawLine(
                color = trackColor,
                start = Offset(activeX, cy),
                end = Offset(size.width - padX, cy),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )

            // Trilho ativo (ondulado suave quando tocando, reto quando pausado)
            val activeLen = activeX - padX
            if (activeLen > 1f) {
                if (waveFactor > 0.02f && activeLen > 8f) {
                    val path = Path()
                    val wavelength = 22.dp.toPx()
                    val maxAmp = 2.2.dp.toPx() * waveFactor
                    val step = 3f
                    var x = padX
                    var first = true
                    while (x <= activeX) {
                        val distEnd = ((activeX - x) / (wavelength * 0.5f)).coerceIn(0f, 1f)
                        val distStart = ((x - padX) / (wavelength * 0.35f)).coerceIn(0f, 1f)
                        val env = distEnd * distStart
                        val y = cy + sin((x / wavelength) * 2f * Math.PI.toFloat() - wavePhase) * maxAmp * env
                        if (first) { path.moveTo(x, y); first = false } else path.lineTo(x, y)
                        x += step
                    }
                    path.lineTo(activeX, cy)
                    drawPath(path, color = activeColor, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                } else {
                    drawLine(
                        color = activeColor,
                        start = Offset(padX, cy),
                        end = Offset(activeX, cy),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Bolinha perfeitamente circular em qualquer posição (0% a 100%)
            drawCircle(
                color = Color.White,
                radius = baseThumbR * thumbScale,
                center = Offset(activeX, cy)
            )
        }

        AnimatedVisibility(
            visible = !showTimestampsOnlyWhenDragging || isDragging,
            enter = fadeIn(AuroMotion.effectsFast()),
            exit = fadeOut(AuroMotion.effectsFast())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val elapsed = if (draggingFraction >= 0f) (draggingFraction * durationMs).toLong() else progressMs
                val remaining = (durationMs - elapsed).coerceAtLeast(0)
                Text(
                    text = formatTimeMs(elapsed),
                    style = AuroType.MicroLabel.copy(fontFamily = FontFamily.Monospace, fontFeatureSettings = "tnum"),
                    color = AuroColor.TextSecondary
                )
                Text(
                    text = "-${formatTimeMs(remaining)}",
                    style = AuroType.MicroLabel.copy(fontFamily = FontFamily.Monospace, fontFeatureSettings = "tnum"),
                    color = AuroColor.TextSecondary
                )
            }
        }
    }
}

/**
 * Três barras animadas de equalizador sobre a miniatura da faixa tocando.
 * Param quando pausado ou quando reduce motion estiver ativo.
 */
@Composable
fun AuroEqualizerBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val reduceMotion = rememberReduceMotion()
    val shouldAnimate = isPlaying && !reduceMotion

    val infiniteTransition = rememberInfiniteTransition(label = "auro_eq_bars")

    val height1 by if (shouldAnimate) {
        infiniteTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.90f,
            animationSpec = infiniteRepeatable(
                animation = tween(460, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar1"
        )
    } else {
        remember { mutableFloatStateOf(0.35f) }
    }

    val height2 by if (shouldAnimate) {
        infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(620, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar2"
        )
    } else {
        remember { mutableFloatStateOf(0.70f) }
    }

    val height3 by if (shouldAnimate) {
        infiniteTransition.animateFloat(
            initialValue = 0.20f,
            targetValue = 0.80f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar3"
        )
    } else {
        remember { mutableFloatStateOf(0.45f) }
    }

    Row(
        modifier = modifier.size(width = 18.dp, height = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight(height1)
                .clip(RoundedCornerShape(1.5.dp))
                .background(color)
        )
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight(height2)
                .clip(RoundedCornerShape(1.5.dp))
                .background(color)
        )
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight(height3)
                .clip(RoundedCornerShape(1.5.dp))
                .background(color)
        )
    }
}

/**
 * 4. LINHA DE FAIXA NA LISTA (AURŌ / EDITORIAL TRACK ROW)
 * Specs: Altura 52dp, miniatura 36dp (raio 8dp), título TrackTitle (13.5sp), artista Subtitle (12sp),
 * sem divisores na lista, menu com três pontos horizontais (•••).
 */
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
    isAudioPlaying: Boolean = LocalAuroIsPlaying.current
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = AuroMotion.press(),
        label = "track_press_scale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    AuroHaptics.click(view)
                    onClick()
                },
                onLongClick = {
                    if (!isSelectionMode) {
                        AuroHaptics.longPress(view)
                        onLongClick()
                    }
                }
            )
            .padding(horizontal = AuroSpace.ScreenMargin),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Indicador de Seleção Múltipla: 22dp à esquerda
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .border(
                        width = if (isSelected) 0.dp else 1.5.dp,
                        color = if (isSelected) Color.Transparent else Color.White.copy(alpha = 0.30f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
        }

        val coverBitmap = rememberTrackCover(track, 100)

        if (coverBitmap != null) {
            // Com capa: miniatura de 36dp com raio 8dp
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(AuroRadius.thumbnail)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = coverBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isPlayingThis) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AuroEqualizerBars(
                            isPlaying = isAudioPlaying,
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            // Sem capa
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isPlayingThis) {
                    AuroEqualizerBars(
                        isPlaying = isAudioPlaying,
                        color = Color.White
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Título e Artista
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasError) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = stringResource(R.string.cd_error_indicator),
                        tint = AuroColor.Danger,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = track.title,
                    style = AuroType.TrackTitle.copy(
                        color = if (hasError) AuroColor.Danger else AuroColor.TextPrimary,
                        fontWeight = if (isPlayingThis) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(1.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                val displayArtist = formatArtistsDisplay(track.artist, stringResource(R.string.unknown_artist))
                val subtitleText = if (showAlbumInSubtitle && track.album.isNotBlank() && !track.album.equals("<unknown>", ignoreCase = true) && !track.album.equals("Álbum desconhecido", ignoreCase = true)) {
                    "$displayArtist — ${track.album}"
                } else {
                    displayArtist
                }
                Text(
                    text = subtitleText,
                    style = AuroType.Subtitle,
                    color = AuroColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (track.rating > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "★ ${track.rating}",
                        style = AuroType.MicroLabel.copy(
                            color = Color.White.copy(alpha = 0.65f),
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Tag de formato de áudio (FLAC, MP3, etc.)
        if (showFormatTag && track.formatTag.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(3.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = track.formatTag,
                    style = AuroType.FastScroller.copy(
                        color = AuroColor.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        if (showPlayCount && track.playCount > 0) {
            Text(
                text = "${track.playCount}×",
                style = AuroType.MicroLabel.copy(
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        // Duração da faixa
        Text(
            text = formatTimeMs(track.durationMs),
            style = AuroType.MicroLabel.copy(
                color = AuroColor.TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum"
            )
        )

        if (!isSelectionMode) {
            Spacer(modifier = Modifier.width(2.dp))

            // Menu da faixa: três pontos horizontais (•••) com alvo de toque 48dp
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = AuroColor.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Gradiente sutil de 16dp de preto para transparente no topo das listas roláveis,
 * garantindo transição suave sob a AuroTopBar sem necessidade de borda inferior.
 */
@Composable
fun AuroTopFade(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(AuroColor.Black, Color.Transparent)
                )
            )
    )
}

/**
 * 5. CABEÇALHO DO AURŌ PLAYER (AURŌ TOP BAR)
 * Substitui AuroBreadcrumbHeader:
 * - Raiz: título Display, subtítulo Label (contagens), à direita botão de vidro ⋮ de 40dp
 * - Telas internas: botão voltar de vidro 40dp, título Subtitle, subtítulo Label. Com profundidade >= 2, breadcrumb acima.
 * - Sem borda inferior.
 */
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
    val view = LocalView.current
    Surface(
        color = AuroColor.Black,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AuroSpace.ScreenMargin, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canGoBack) {
                AuroGlass(
                    kind = AuroGlassKind.Button,
                    cornerRadius = 20.dp,
                    modifier = Modifier.size(AuroHeight.GlassButton), // 40.dp
                    onClick = {
                        AuroHaptics.click(view)
                        onBackClick()
                    }
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = AuroColor.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                if (!breadcrumb.isNullOrEmpty()) {
                    Text(
                        text = breadcrumb,
                        style = AuroType.Label.copy(color = AuroColor.TextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = title,
                    style = if (isRoot) AuroType.Display else AuroType.Subtitle,
                    color = AuroColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = AuroType.Label.copy(color = AuroColor.TextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = rightActions
            )
        }
    }
}

/**
 * 6. INDEXADOR ALFABÉTICO RÁPIDO (A-Z SCROLLER)
 */
@Composable
fun AuroAlphabetFastScroller(
    onLetterSelected: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val alphabet = remember { listOf('#') + ('A'..'Z').toList() }
    var selectedLetter by remember { mutableStateOf<Char?>(null) }

    Box(
        modifier = modifier
            .width(28.dp)
            .fillMaxHeight(),
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 12.dp)
                .pointerInput(alphabet) {
                    detectTapGestures { offset ->
                        val itemHeight = size.height / alphabet.size.toFloat()
                        val index = (offset.y / itemHeight).toInt().coerceIn(0, alphabet.size - 1)
                        val letter = alphabet[index]
                        if (letter != selectedLetter) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedLetter = letter
                            onLetterSelected(letter)
                        } else {
                            onLetterSelected(letter)
                        }
                    }
                }
                .pointerInput(alphabet) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val itemHeight = size.height / alphabet.size.toFloat()
                            val index = (offset.y / itemHeight).toInt().coerceIn(0, alphabet.size - 1)
                            val letter = alphabet[index]
                            if (letter != selectedLetter) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedLetter = letter
                                onLetterSelected(letter)
                            }
                        },
                        onDragEnd = { selectedLetter = null },
                        onDragCancel = { selectedLetter = null }
                    ) { change, _ ->
                        change.consume()
                        val itemHeight = size.height / alphabet.size.toFloat()
                        val index = (change.position.y / itemHeight).toInt().coerceIn(0, alphabet.size - 1)
                        val letter = alphabet[index]
                        if (letter != selectedLetter) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedLetter = letter
                            onLetterSelected(letter)
                        }
                    }
                },
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            alphabet.forEach { letter ->
                Text(
                    text = letter.toString(),
                    style = AuroType.FastScroller.copy(
                        color = if (letter == selectedLetter) AuroColor.TextPrimary else AuroColor.TextTertiary,
                        fontWeight = if (letter == selectedLetter) FontWeight.Bold else FontWeight.Normal
                    )
                )
            }
        }

        // Balão popup flutuante em vidro preto
        selectedLetter?.let { letter ->
            Box(
                modifier = Modifier
                    .padding(end = 36.dp)
                    .align(Alignment.Center)
            ) {
                AuroGlass(
                    modifier = Modifier.size(48.dp),
                    kind = AuroGlassKind.Card
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = letter.toString(),
                            style = AuroType.Title.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Utilitário de normalização para o AuroAlphabetFastScroller.
 * Trata caracteres acentuados (Á, É, Í, Ó, Ú, etc.) mapeando para a letra base sem acento.
 */
fun normalizeBaseLetter(c: Char): Char {
    val normalized = java.text.Normalizer.normalize(c.toString(), java.text.Normalizer.Form.NFD)
    val base = normalized.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' } ?: c
    return base.uppercaseChar()
}

fun matchesFirstLetter(text: String, targetLetter: Char): Boolean {
    val firstChar = text.trimStart().firstOrNull() ?: return false
    if (targetLetter == '#') {
        return !firstChar.isLetter()
    }
    return normalizeBaseLetter(firstChar) == targetLetter.uppercaseChar()
}

/**
 * 7. CLASSIFICAÇÃO DE 5 ESTRELAS
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuroRatingBar(
    rating: Int,
    onRatingSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..5) {
            val isFilled = i <= rating
            IconButton(
                onClick = {
                    val newRating = if (rating == i) 0 else i
                    onRatingSelected(newRating)
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = if (isFilled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = pluralStringResource(R.plurals.star_rating_desc, i, i),
                    tint = if (isFilled) Color.White else AuroColor.TextTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (rating > 0) {
            Text(
                text = "$rating/5",
                style = AuroType.Caption.copy(
                    color = AuroColor.TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

/**
 * AURŌ SWITCH (Fase 4.2)
 * Pílula 48×28dp preta com contorno de 1dp em branco 15% e bolinha branca de 20dp.
 * Ligado: bolinha à direita e contorno em Accent A a 60%.
 */
@Composable
fun AuroSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val view = LocalView.current
    val reduceMotion = com.lucas.player.ui.theme.rememberReduceMotion()

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = if (reduceMotion) tween(0) else com.lucas.player.ui.theme.AuroMotion.liquid(),
        label = "switchThumb"
    )

    val trackColor by animateColorAsState(
        targetValue = if (checked) AuroColor.ToggleGreen else Color.White.copy(alpha = 0.16f),
        animationSpec = if (reduceMotion) tween(0) else com.lucas.player.ui.theme.AuroMotion.liquid(),
        label = "switchTrack"
    )

    val toggleModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = {
                AuroHaptics.click(view)
                onCheckedChange(it)
            }
        )
    } else Modifier

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(trackColor)
            .then(toggleModifier),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * AURŌ SLIDER (Fase 4.2)
 * Slider minimalista alinhado à barra de progresso, com suporte completo a acessibilidade (semantics)
 * e resposta tátil com tick a cada passagem de degrau.
 */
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
    val view = LocalView.current
    var lastTickValue by remember { mutableFloatStateOf(value) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .semantics(mergeDescendants = true) {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
                if (stateDescription != null) {
                    this.stateDescription = stateDescription
                }
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value,
                    range = valueRange,
                    steps = steps
                )
                setProgress { target ->
                    val clamped = target.coerceIn(valueRange.start, valueRange.endInclusive)
                    onValueChange(clamped)
                    true
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val rangeSpan = valueRange.endInclusive - valueRange.start
                    if (rangeSpan > 0f && size.width > 0) {
                        val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                        val newValue = valueRange.start + fraction * rangeSpan
                        AuroHaptics.sliderTick(view)
                        onValueChange(newValue)
                        onValueChangeFinished?.invoke()
                    }
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        val rangeSpan = valueRange.endInclusive - valueRange.start
                        if (rangeSpan > 0f && size.width > 0) {
                            val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                            val newValue = valueRange.start + fraction * rangeSpan
                            AuroHaptics.sliderTick(view)
                            onValueChange(newValue)
                        }
                    },
                    onDragEnd = {
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        onValueChangeFinished?.invoke()
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val rangeSpan = valueRange.endInclusive - valueRange.start
                        if (rangeSpan > 0f && size.width > 0) {
                            val fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                            val newValue = valueRange.start + fraction * rangeSpan
                            val tickThreshold = if (steps > 0) rangeSpan / (steps + 1) else (rangeSpan / 20f).coerceAtLeast(0.05f)
                            if (kotlin.math.abs(newValue - lastTickValue) >= tickThreshold) {
                                AuroHaptics.sliderTick(view)
                                lastTickValue = newValue
                            }
                            onValueChange(newValue)
                        }
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidth = maxWidth
        val rangeSpan = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
        val fraction = ((value - valueRange.start) / rangeSpan).coerceIn(0f, 1f)

        // Linha de fundo (trilho inativo)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.15f))
        )

        // Trilho ativo em branco puro
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White)
        )

        // Bolinha / Indicador (Thumb)
        val thumbRadius = 8.dp
        val thumbOffset = ((totalWidth - thumbRadius * 2) * fraction).coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbRadius * 2)
                .clip(CircleShape)
                .background(Color.White)
                .border(0.5.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
        )
    }
}
