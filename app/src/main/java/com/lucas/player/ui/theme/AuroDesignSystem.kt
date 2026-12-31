package com.lucas.player.ui.theme

import android.graphics.Bitmap
import android.os.Build
import android.provider.Settings
import android.view.View
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import com.lucas.auro.designsystem.theme.AuroDsFontFamily
import com.lucas.auro.designsystem.theme.AuroDsTheme
import com.lucas.player.ui.components.AuroHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Aurō Player theme backed by `:designsystem` (OLED #000000, Instrument Sans, continuous squircles,
 * and physics-based springs). Preserves public symbol names & GlowTone/CoverGlow for existing callers/tests.
 */

object AuroColor {
    val Canvas = Color(0xFF000000)
    val Black = Canvas
    val SurfaceCard = Color(0xFF161619)
    val SurfaceGrouped = Color(0xFF161619)
    val SurfaceElevated = Color(0xFF1C1C20)
    val ControlGlass = Color(0xFF26262C)
    val PillMuted = Color(0xFF1C1C20)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA8A8B3)
    val TextTertiary = Color(0xFF90909C)
    val LyricsInactive = Color(0xFF80808C)
    val ScrubberTrack = Color(0xFF2C2C34)
    val Separator = Color(0xFF2C2C34)
    val Hairline = Separator
    val IconMono = Color(0xFFFFFFFF)
    val ToggleGreen = Color(0xFFFFFFFF)
    val Danger = Color(0xFFFF453A)
    val Track = ScrubberTrack
}

val PlusJakartaFontFamily: FontFamily = AuroDsFontFamily
val ManropeFontFamily: FontFamily = AuroDsFontFamily
val AuroFontFamily: FontFamily = AuroDsFontFamily

object AuroType {
    val GreetingTitle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp,
        fontWeight = FontWeight.Bold,
        color = AuroColor.TextPrimary
    )
    val HeroName = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.7).sp,
        fontWeight = FontWeight.Bold,
        color = AuroColor.TextPrimary
    )
    val NowPlayingTitle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp,
        fontWeight = FontWeight.Bold,
        color = AuroColor.TextPrimary
    )
    val SectionTitle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp,
        fontWeight = FontWeight.SemiBold,
        color = AuroColor.TextPrimary
    )
    val LyricsActive = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Start,
        color = AuroColor.TextPrimary
    )
    val LyricsInactive = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Start,
        color = AuroColor.LyricsInactive
    )
    val CardTitle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        color = AuroColor.TextPrimary
    )
    val TrackTitle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
        color = AuroColor.TextPrimary
    )
    val Subtitle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum",
        color = AuroColor.TextSecondary
    )
    val MicroLabel = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
        color = AuroColor.TextSecondary
    )

    val LargeTitle = GreetingTitle
    val Body = TrackTitle
    val Caption = Subtitle
    val Label = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        color = AuroColor.TextPrimary
    )
    val Display = HeroName
    val Title = SectionTitle
    val FastScroller = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 9.sp,
        lineHeight = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = AuroColor.TextTertiary
    )
}

object AuroSpace {
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val TouchTarget = 48.dp
    val ScreenMargin = 16.dp
}

object AuroHeight {
    val GlassButton = 44.dp
    val TouchTarget = 48.dp
    val DialogOption = 52.dp
    val DialogInputField = 48.dp
    val Chip = 36.dp
}

object AuroRadius {
    val hero = 0.dp
    val cover = 0.dp
    val card = 16.dp
    val artist = 0.dp
    val thumbnail = 0.dp
    val pill = 22.dp
}

val AuroSquircle: Shape = ContinuousRoundedCornerShape(16.dp, 0.6f)

object AuroMotion {
    fun <T> spatialFast(): FiniteAnimationSpec<T> = spring(dampingRatio = 1.0f, stiffness = 480f)
    fun <T> spatialDefault(): FiniteAnimationSpec<T> = spring(dampingRatio = 1.0f, stiffness = 360f)
    fun <T> effectsFast(): FiniteAnimationSpec<T> = tween(durationMillis = 150)
    fun <T> effectsDefault(): FiniteAnimationSpec<T> = tween(durationMillis = 220)
    fun <T> spec(reduceMotion: Boolean, normal: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else normal

    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    const val ColorMs = 180
    fun <T> accent(): FiniteAnimationSpec<T> = tween(durationMillis = 380)
    fun <T> liquid(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.88f, stiffness = 360f)
    fun <T> press(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.96f, stiffness = Spring.StiffnessMedium)
}

// ─────────────────────── Color Math (Preserved for Unit Tests & Backend) ───────────────────────

@Immutable
data class AuroAccent(
    val a: Color,
    val b: Color,
    val mesh1: Color = Color(0xFF181818),
    val mesh2: Color = Color(0xFF121212),
    val mesh3: Color = Color(0xFF181818),
    val mesh4: Color = Color(0xFF000000)
) {
    companion object {
        val Neutral = AuroAccent(
            a = Color(0xFFFFFFFF),
            b = Color(0xFFB0B0B0),
            mesh1 = Color(0xFF181818),
            mesh2 = Color(0xFF121212),
            mesh3 = Color(0xFF181818),
            mesh4 = Color(0xFF000000)
        )
    }
}

object GlowTone {
    fun fit(argb: Int): Pair<Int, Int> {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val hsl = rgbToHsl(r, g, b)
        val h = hsl[0]; val s = hsl[1]; val l = hsl[2]

        return if (s < 0.10f) {
            0xFF0A84FF.toInt() to 0xFF0071E3.toInt()
        } else {
            val s1 = s.coerceIn(0.55f, 0.90f)
            val l1 = l.coerceIn(0.56f, 0.68f)
            val h2 = (h + 18f / 360f) % 1f
            hslToArgb(h, s1, l1) to hslToArgb(h2, (s1 - 0.05f).coerceIn(0f, 1f), (l1 + 0.04f).coerceIn(0f, 0.72f))
        }
    }

    fun fitMeshColor(argb: Int): Color {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val hsl = rgbToHsl(r, g, b)
        if (hsl[1] < 0.10f) {
            val l = hsl[2].coerceIn(0.11f, 0.20f)
            return Color(hslToArgb(0f, 0f, l))
        }
        val s = hsl[1].coerceIn(0.45f, 0.75f)
        val l = hsl[2].coerceIn(0.16f, 0.30f)
        return Color(hslToArgb(hsl[0], s, l))
    }

    fun fitVibrantPageColor(argb: Int): Color {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val hsl = rgbToHsl(r, g, b)
        if (hsl[1] < 0.10f) {
            val l = hsl[2].coerceIn(0.16f, 0.24f)
            return Color(hslToArgb(0f, 0f, l))
        }
        val s = hsl[1].coerceIn(0.60f, 0.82f)
        val l = hsl[2].coerceIn(0.22f, 0.34f)
        return Color(hslToArgb(hsl[0], s, l))
    }

    fun clampManualPageColor(argb: Int): Color {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val hsl = rgbToHsl(r, g, b)
        val l = hsl[2].coerceAtMost(0.42f)
        return Color(hslToArgb(hsl[0], hsl[1], l))
    }

    fun rgbToHsl(r: Float, g: Float, b: Float): FloatArray {
        val mx = maxOf(r, g, b); val mn = minOf(r, g, b)
        val l = (mx + mn) / 2f
        if (mx == mn) return floatArrayOf(0f, 0f, l)
        val d = mx - mn
        val s = if (l > 0.5f) d / (2f - mx - mn) else d / (mx + mn)
        val h = when (mx) {
            r -> ((g - b) / d + (if (g < b) 6f else 0f)) / 6f
            g -> ((b - r) / d + 2f) / 6f
            else -> ((r - g) / d + 4f) / 6f
        }
        return floatArrayOf(h, s, l)
    }

    private fun hue(p: Float, q: Float, tIn: Float): Float {
        var t = tIn
        if (t < 0f) t += 1f
        if (t > 1f) t -= 1f
        return when {
            t < 1f / 6f -> p + (q - p) * 6f * t
            t < 1f / 2f -> q
            t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
            else -> p
        }
    }

    fun hslToArgb(h: Float, s: Float, l: Float): Int {
        val r: Float; val g: Float; val b: Float
        if (s == 0f) { r = l; g = l; b = l } else {
            val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
            val p = 2f * l - q
            r = hue(p, q, h + 1f / 3f); g = hue(p, q, h); b = hue(p, q, h - 1f / 3f)
        }
        fun c(v: Float) = (v * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (c(r) shl 16) or (c(g) shl 8) or c(b)
    }
}

object CoverGlow {
    private val memoryCache = mutableMapOf<Int, AuroAccent>()
    private val vibrantPageCache = mutableMapOf<Int, Color>()

    suspend fun extractVibrantPageColor(cover: Bitmap?): Color = withContext(Dispatchers.Default) {
        if (cover == null) return@withContext AuroColor.Canvas
        val cacheKey = cover.hashCode()
        vibrantPageCache[cacheKey]?.let { return@withContext it }
        try {
            val swBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && cover.config == Bitmap.Config.HARDWARE) {
                cover.copy(Bitmap.Config.ARGB_8888, false) ?: return@withContext AuroColor.Canvas
            } else {
                cover
            }
            val p = Palette.from(swBitmap).maximumColorCount(24).resizeBitmapArea(96 * 96).generate()
            val swatches = listOfNotNull(
                p.vibrantSwatch, p.lightVibrantSwatch, p.darkVibrantSwatch, p.dominantSwatch, p.mutedSwatch
            )
            val seed = swatches.maxByOrNull { it.population * (0.25f + it.hsl[1]) }
            val result = GlowTone.fitVibrantPageColor(seed?.rgb ?: 0xFF28282C.toInt())
            if (vibrantPageCache.size > 100) vibrantPageCache.clear()
            vibrantPageCache[cacheKey] = result
            result
        } catch (_: Exception) {
            AuroColor.Canvas
        }
    }

    suspend fun from(cover: Bitmap?): AuroAccent = withContext(Dispatchers.Default) {
        if (cover == null) return@withContext AuroAccent.Neutral
        val cacheKey = cover.hashCode()
        memoryCache[cacheKey]?.let { return@withContext it }
        try {
            val swBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && cover.config == Bitmap.Config.HARDWARE) {
                cover.copy(Bitmap.Config.ARGB_8888, false) ?: return@withContext AuroAccent.Neutral
            } else {
                cover
            }
            val p = Palette.from(swBitmap).maximumColorCount(24).resizeBitmapArea(96 * 96).generate()
            val swatches = listOfNotNull(
                p.vibrantSwatch, p.lightVibrantSwatch, p.darkVibrantSwatch, p.dominantSwatch, p.mutedSwatch
            )
            val seed = swatches.maxByOrNull { it.population * (0.25f + it.hsl[1]) }
            val (aInt, bInt) = if (seed != null) {
                GlowTone.fit(seed.rgb)
            } else {
                0xFFFFFFFF.toInt() to 0xFFB0B0B0.toInt()
            }
            val finalAccent = AuroAccent(a = Color(aInt), b = Color(bInt))
            if (memoryCache.size > 100) memoryCache.clear()
            memoryCache[cacheKey] = finalAccent
            finalAccent
        } catch (_: Exception) {
            AuroAccent.Neutral
        }
    }
}

class AuroAccentState(
    val a: State<Color>,
    val b: State<Color>,
    val mesh1: State<Color>,
    val mesh2: State<Color>,
    val mesh3: State<Color>,
    val mesh4: State<Color>
)

val LocalAuroAccent = staticCompositionLocalOf<AuroAccentState> {
    AuroAccentState(
        object : State<Color> { override val value = AuroAccent.Neutral.a },
        object : State<Color> { override val value = AuroAccent.Neutral.b },
        object : State<Color> { override val value = AuroAccent.Neutral.mesh1 },
        object : State<Color> { override val value = AuroAccent.Neutral.mesh2 },
        object : State<Color> { override val value = AuroAccent.Neutral.mesh3 },
        object : State<Color> { override val value = AuroAccent.Neutral.mesh4 }
    )
}

val LocalReduceMotionOverride = staticCompositionLocalOf<Boolean?> { null }
val LocalAuroBottomInset = compositionLocalOf { 0.dp }
val LocalAuroIsPlaying = compositionLocalOf { false }
val LocalAuroPauseGifs = compositionLocalOf { false }

@Composable
fun rememberReduceMotion(): Boolean {
    val override = LocalReduceMotionOverride.current
    if (override != null) return override
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

private val AuroDarkColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    secondary = Color(0xFFA8A8B3),
    onSecondary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF161619),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1C1C20),
    onSurfaceVariant = Color(0xFFA8A8B3),
    outline = Color(0xFF2C2C34)
)

@Composable
fun AuroTheme(
    accent: AuroAccent,
    playing: Boolean = true,
    reduceMotionOverride: Boolean? = null,
    dsAlbumAccent: AuroDsAlbumAccent = AuroDsAlbumAccent.Neutral,
    content: @Composable () -> Unit
) {
    val stateA = remember { mutableStateOf(accent.a) }
    val stateB = remember { mutableStateOf(accent.b) }
    val stateM1 = remember { mutableStateOf(accent.mesh1) }
    val stateM2 = remember { mutableStateOf(accent.mesh2) }
    val stateM3 = remember { mutableStateOf(accent.mesh3) }
    val stateM4 = remember { mutableStateOf(accent.mesh4) }
    stateA.value = accent.a
    stateB.value = accent.b
    stateM1.value = accent.mesh1
    stateM2.value = accent.mesh2
    stateM3.value = accent.mesh3
    stateM4.value = accent.mesh4

    val accentState = remember {
        AuroAccentState(
            a = stateA,
            b = stateB,
            mesh1 = stateM1,
            mesh2 = stateM2,
            mesh3 = stateM3,
            mesh4 = stateM4
        )
    }

    val context = LocalContext.current
    val systemReduceMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val effectiveReduceMotion = reduceMotionOverride ?: systemReduceMotion

    CompositionLocalProvider(
        LocalAuroAccent provides accentState,
        LocalReduceMotionOverride provides reduceMotionOverride
    ) {
        AuroDsTheme(
            albumAccent = dsAlbumAccent,
            animateAmbient = !effectiveReduceMotion
        ) {
            MaterialTheme(colorScheme = AuroDarkColorScheme) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    content()
                }
            }
        }
    }
}

enum class AuroGlassKind { Button, Card }

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(0.dp),
    onClick: (() -> Unit)? = null,
    haptic: ((View) -> Unit)? = { AuroHaptics.click(it) },
    content: @Composable BoxScope.() -> Unit
) {
    val view = LocalView.current
    val clickModifier = if (onClick != null) {
        Modifier.clickable {
            haptic?.invoke(view)
            onClick()
        }
    } else Modifier

    Box(
        modifier = modifier
            .background(AuroColor.SurfaceCard)
            .then(clickModifier),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun AuroGlass(
    modifier: Modifier = Modifier,
    kind: AuroGlassKind = AuroGlassKind.Card,
    onClick: (() -> Unit)? = null,
    haptic: ((View) -> Unit)? = { AuroHaptics.click(it) },
    cornerRadius: Dp? = null,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassSurface(
        modifier = modifier,
        onClick = onClick,
        haptic = haptic,
        content = content
    )
}

@Composable
fun AnimatedDualColorBackground(
    color1: Color,
    color2: Color,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black))
}
