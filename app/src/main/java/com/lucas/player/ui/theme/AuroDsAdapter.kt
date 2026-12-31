package com.lucas.player.ui.theme

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import com.lucas.auro.designsystem.overlays.AuroDsAudioFileSpec
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import com.lucas.player.model.Track
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.components.formatTimeMs
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val dsAccentCache = object : LinkedHashMap<String, AuroDsAlbumAccent>(64, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AuroDsAlbumAccent>?): Boolean =
        size > 100
}

/**
 * Extracts a balanced contextual [AuroDsAlbumAccent] palette from real album/artist artwork.
 * Runs off the main thread and safely converts HARDWARE bitmaps before running Palette.
 */
suspend fun extractDsAlbumAccent(cover: Bitmap?): AuroDsAlbumAccent = withContext(Dispatchers.Default) {
    if (cover == null || cover.isRecycled) return@withContext AuroDsAlbumAccent.Neutral
    val cacheKey = "${cover.hashCode()}_${cover.width}x${cover.height}_${cover.generationId}"
    synchronized(dsAccentCache) {
        dsAccentCache[cacheKey]?.let { return@withContext it }
    }
    try {
        val swBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && cover.config == Bitmap.Config.HARDWARE) {
            cover.copy(Bitmap.Config.ARGB_8888, false) ?: return@withContext AuroDsAlbumAccent.Neutral
        } else {
            cover
        }
        val palette = Palette.from(swBitmap)
            .maximumColorCount(24)
            .resizeBitmapArea(96 * 96)
            .generate()
        val swatches = listOfNotNull(
            palette.vibrantSwatch,
            palette.darkVibrantSwatch,
            palette.lightVibrantSwatch,
            palette.dominantSwatch,
            palette.mutedSwatch
        )
        val seed = swatches.maxByOrNull { it.population * (0.28f + it.hsl[1]) }
            ?: return@withContext AuroDsAlbumAccent.Neutral

        val r = ((seed.rgb shr 16) and 0xFF) / 255f
        val g = ((seed.rgb shr 8) and 0xFF) / 255f
        val b = (seed.rgb and 0xFF) / 255f
        val hsl = GlowTone.rgbToHsl(r, g, b)
        val h = hsl[0]
        val s = hsl[1]

        val accent = if (s < 0.08f) {
            AuroDsAlbumAccent(
                dominant = Color(GlowTone.hslToArgb(h, 0.08f, 0.22f)),
                vibrant = Color(0xFFDDE3EC),
                deepBackdrop = Color(GlowTone.hslToArgb(h, 0.06f, 0.08f))
            )
        } else {
            val domS = s.coerceIn(0.42f, 0.72f)
            val vibS = s.coerceIn(0.56f, 0.88f)
            val bgS = (s * 0.65f).coerceIn(0.28f, 0.56f)
            AuroDsAlbumAccent(
                dominant = Color(GlowTone.hslToArgb(h, domS, 0.22f)),
                vibrant = Color(GlowTone.hslToArgb(h, vibS, 0.66f)),
                deepBackdrop = Color(GlowTone.hslToArgb(h, bgS, 0.075f))
            )
        }
        synchronized(dsAccentCache) {
            dsAccentCache[cacheKey] = accent
        }
        accent
    } catch (_: Exception) {
        AuroDsAlbumAccent.Neutral
    }
}

@Composable
fun rememberDsAlbumAccent(cover: Bitmap?): AuroDsAlbumAccent {
    val accent by produceState(initialValue = AuroDsAlbumAccent.Neutral, key1 = cover) {
        value = extractDsAlbumAccent(cover)
    }
    return accent
}

/**
 * Formats a real library [Track] into the audiophile spec sheet model for [com.lucas.auro.designsystem.overlays.AuroDsAudioInfoSheet].
 */
fun Track.toAudioFileSpec(engineSampleRateHz: Int? = null): AuroDsAudioFileSpec {
    val ext = path.substringAfterLast('.', "").uppercase(Locale.US)
    val codec = formatTag.ifBlank { ext }.uppercase(Locale.US).ifBlank { "ÁUDIO" }
    val rateHz = engineSampleRateHz?.takeIf { it > 0 } ?: sampleRateHz
    val sampleRateLabel = if (rateHz > 0) {
        val khz = rateHz / 1000f
        if (rateHz % 1000 == 0) "${khz.toInt()} kHz" else String.format(Locale.US, "%.1f kHz", khz)
    } else {
        "—"
    }
    val isLossless = codec in setOf("FLAC", "WAV", "ALAC", "AIFF", "DSD", "DSF")
    val qualityTag = when {
        isLossless && rateHz > 48000 -> "Hi-Res"
        isLossless -> "Lossless"
        bitrateKbps >= 256 -> "Alta"
        else -> codec
    }
    val bitDepthLabel = when {
        isLossless && rateHz > 48000 -> "24-bit"
        isLossless -> "16-bit"
        else -> "—"
    }
    val bitrateLabel = when {
        bitrateKbps > 0 -> "$bitrateKbps kbps"
        isLossless -> "Lossless"
        else -> "—"
    }
    val sizeLabel = if (fileSize > 0L) {
        val mb = fileSize / (1024f * 1024f)
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        "—"
    }
    return AuroDsAudioFileSpec(
        title = title,
        artist = formatArtistsDisplay(artist, "Artista desconhecido"),
        album = album.ifBlank { "Desconhecido" },
        year = if (year > 0) year.toString() else "—",
        codec = codec,
        qualityTag = qualityTag,
        sampleRate = sampleRateLabel,
        bitDepth = bitDepthLabel,
        bitrate = bitrateLabel,
        channels = "Estéreo",
        fileSize = sizeLabel,
        duration = formatTimeMs(durationMs),
        filePath = path.ifBlank { uri.toString() }
    )
}
