package com.lucas.player.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroBackdropSource
import com.lucas.auro.designsystem.glass.rememberAuroBackdropState
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarActiveStyle
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarMaterial
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarSpec
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarTopBorder
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarTopCurve
import com.lucas.auro.designsystem.player.AuroDsPlayerAtmosphericScrim
import com.lucas.auro.designsystem.player.AuroDsPlayerBackdrop
import com.lucas.auro.designsystem.player.AuroDsPlayerHeroMelt
import com.lucas.auro.designsystem.player.AuroDsPlayerScreen
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import com.lucas.auro.designsystem.theme.AuroDsTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [32],
    qualifiers = "pt-rBR-w412dp-h915dp-port-night-xhdpi"
)
class AuroDsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun ds_crystal_glass_lab() {
        composeRule.setContent {
            CatalogRoot(initialTab = 3, initialAlbumIndex = 0, animateBackdrop = false)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_crystal_glass_lab.png")
    }

    @Test
    fun ds_crystal_miniplayer_home() {
        composeRule.setContent {
            CatalogRoot(initialTab = 0, initialAlbumIndex = 0, animateBackdrop = false)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_crystal_miniplayer_home.png")
    }

    @Test
    fun ds_etapa2_tokens_type() {
        composeRule.setContent {
            CatalogRoot(initialTab = 1, initialAlbumIndex = 0, animateBackdrop = false)
        }
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa2_tokens_type.png")
    }

    @Test
    fun ds_player_backdrop_ocean() {
        composeRule.setContent {
            CatalogRoot(initialTab = 2, initialAlbumIndex = 0, animateBackdrop = false)
        }
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_player_backdrop_ocean.png")
    }

    @Test
    fun ds_crystal_miniplayer_bright_stress() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 3,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialLabMode = 2,
                initialLabTarget = 1,
                initialTunerSection = 1
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_crystal_miniplayer_bright_stress.png")
    }

    @Test
    fun ds_crystal_auto_compare_bright() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 3,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialLabMode = 2,
                initialLabTarget = 2,
                initialTunerSection = 0
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_crystal_auto_compare_bright.png")
    }

    @Test
    fun ds_crystal_auto_compare_dark() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 3,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialLabMode = 0,
                initialLabTarget = 2,
                initialTunerSection = 0
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_crystal_auto_compare_dark.png")
    }

    @Test
    fun ds_etapa3b_nav_glass_curved() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialBottomBarSpec = AuroDsBottomBarSpec(
                    material = AuroDsBottomBarMaterial.PROGRESSIVE_GLASS,
                    topCurve = AuroDsBottomBarTopCurve.DEVICE_CURVED,
                    topBorder = AuroDsBottomBarTopBorder.HAIRLINE,
                    activeStyle = AuroDsBottomBarActiveStyle.AUTO
                )
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa3b_nav_glass_curved.png")
    }

    @Test
    fun ds_etapa3b_nav_glass_straight_noborder() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialBottomBarSpec = AuroDsBottomBarSpec(
                    material = AuroDsBottomBarMaterial.PROGRESSIVE_GLASS,
                    topCurve = AuroDsBottomBarTopCurve.STRAIGHT,
                    topBorder = AuroDsBottomBarTopBorder.NONE,
                    activeStyle = AuroDsBottomBarActiveStyle.AUTO
                )
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa3b_nav_glass_straight_noborder.png")
    }

    @Test
    fun ds_etapa3b_nav_oled_curved_border() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialBottomBarSpec = AuroDsBottomBarSpec(
                    material = AuroDsBottomBarMaterial.SOLID_OLED,
                    topCurve = AuroDsBottomBarTopCurve.DEVICE_CURVED,
                    topBorder = AuroDsBottomBarTopBorder.HAIRLINE,
                    activeStyle = AuroDsBottomBarActiveStyle.AUTO
                )
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa3b_nav_oled_curved_border.png")
    }

    @Test
    fun ds_etapa3b_nav_oled_straight_noborder() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialBottomBarSpec = AuroDsBottomBarSpec(
                    material = AuroDsBottomBarMaterial.SOLID_OLED,
                    topCurve = AuroDsBottomBarTopCurve.STRAIGHT,
                    topBorder = AuroDsBottomBarTopBorder.NONE,
                    activeStyle = AuroDsBottomBarActiveStyle.AUTO
                )
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa3b_nav_oled_straight_noborder.png")
    }

    @Test
    fun ds_etapa3b_transition_mid() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialPlayerProgress = 0.48f
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa3b_transition_mid.png")
    }

    @Test
    fun ds_etapa4_album_ocean() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialHomeRoute = CatalogHomeRoute.ALBUM
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa4_album_ocean.png")
    }

    @Test
    fun ds_etapa4_artist_crimson() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 1,
                animateBackdrop = false,
                initialHomeRoute = CatalogHomeRoute.ARTIST
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa4_artist_crimson.png")
    }

    @Test
    fun ds_etapa4_sheet_menu() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 2,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialOverlaySheet = CatalogOverlaySheet.TRACK_MENU
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa4_sheet_menu.png")
    }

    @Test
    fun ds_etapa4_sheet_queue() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 2,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialOverlaySheet = CatalogOverlaySheet.QUEUE
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa4_sheet_queue.png")
    }

    @Test
    fun ds_etapa4_sheet_audio_info() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 2,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialOverlaySheet = CatalogOverlaySheet.AUDIO_INFO
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa4_sheet_audio_info.png")
    }

    @Test
    fun ds_etapa4_lyrics_ocean() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 2,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialShowLyrics = true
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa4_lyrics_ocean.png")
    }

    @Test
    fun ds_etapa5_library() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialHomeRoute = CatalogHomeRoute.LIBRARY
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa5_library.png")
    }

    @Test
    fun ds_etapa5_search_idle() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialHomeRoute = CatalogHomeRoute.SEARCH,
                initialSearchQuery = ""
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa5_search_idle.png")
    }

    @Test
    fun ds_etapa5_search_results() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialHomeRoute = CatalogHomeRoute.SEARCH,
                initialSearchQuery = "s"
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa5_search_results.png")
    }

    @Test
    fun ds_etapa5_equalizer() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialHomeRoute = CatalogHomeRoute.EQUALIZER
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa5_equalizer.png")
    }

    @Test
    fun ds_etapa5_settings() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialHomeRoute = CatalogHomeRoute.SETTINGS
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa5_settings.png")
    }

    @Test
    fun ds_audit_player_favorite_ocean() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 2,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialIsFavorite = true
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_audit_player_favorite_ocean.png")
    }

    @Test
    fun ds_audit_lyrics_reduced_transparency() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 2,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialShowLyrics = true,
                initialReducedTransparency = true
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_audit_lyrics_reduced_transparency.png")
    }

    @Test
    fun ds_transition_p20() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialPlayerProgress = 0.20f
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_transition_p20.png")
    }

    @Test
    fun ds_transition_p72() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialPlayerProgress = 0.72f
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_transition_p72.png")
    }

    @Test
    fun ds_crystal_glass_lab_buttons() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 3,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialLabMode = 3,
                initialLabTarget = 3,
                initialEditTarget = 1,
                initialTunerSection = 0
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_crystal_glass_lab_buttons.png")
    }

    @Test
    fun ds_crystal_glass_lab_buttons_bw() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 3,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialLabMode = 0,
                initialLabTarget = 3,
                initialEditTarget = 1,
                initialTunerSection = 0
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_crystal_glass_lab_buttons_bw.png")
    }

    @Test
    fun ds_etapa5_library_edit() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialHomeRoute = CatalogHomeRoute.LIBRARY,
                initialEditingLibrary = true
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa5_library_edit.png")
    }

    @Test
    fun ds_etapa5_library_custom6() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialHomeRoute = CatalogHomeRoute.LIBRARY,
                initialEnabledLibraryCategoryIds = setOf("all_songs", "folders", "albums", "artists", "composers", "years")
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_etapa5_library_custom6.png")
    }

    @Test
    fun ds_motion_audit_lab_top() {
        composeRule.setContent {
            CatalogRoot(
                initialTab = 0,
                initialAlbumIndex = 0,
                animateBackdrop = false,
                initialHomeRoute = CatalogHomeRoute.MOTION_LAB
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_motion_audit_lab_top.png")
    }

    @Test
    fun ds_player_fullwidth_square_check() {
        val graduationAccent = AuroDsAlbumAccent(
            dominant = Color(0xFF7B2B73),
            vibrant = Color(0xFFFF4D9E),
            deepBackdrop = Color(0xFF1A0D1C)
        )
        composeRule.setContent {
            AuroDsTheme(albumAccent = graduationAccent) {
                val density = LocalDensity.current
                val simulatedStatusPx = with(density) { 36.dp.toPx() }
                val backdropState = rememberAuroBackdropState(backgroundColor = graduationAccent.deepBackdrop)
                val syntheticCover: @androidx.compose.runtime.Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color(0xFF56398C),
                                    0.45f to Color(0xFFAC4E8C),
                                    0.78f to Color(0xFFD96F93),
                                    1.00f to Color(0xFFF5B756)
                                )
                            )
                            .border(4.dp, Color(0xFF00E5FF))
                    ) {
                        Text(
                            text = "kanYeWest GRADUATION",
                            color = Color(0xFFFF2478),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(top = 12.dp, start = 8.dp, end = 8.dp)
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(Color(0xFF1E88E5), CircleShape)
                            ) {
                                Text("L", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(110.dp)
                                        .background(Color.White.copy(alpha = 0.25f), CircleShape)
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(Color(0xFF00C853), CircleShape)
                            ) {
                                Text("R", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(0.18f)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF2962FF), Color(0xFFFFD600), Color(0xFFFF1744))
                                    )
                                )
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .auroBackdropSource(backdropState, graduationAccent.deepBackdrop)
                    ) {
                        AuroDsPlayerBackdrop(
                            albumAccent = graduationAccent,
                            animateBackdrop = false,
                            showHeroArtwork = false,
                            reducedTransparency = false,
                            isPlaying = false,
                            artwork = syntheticCover
                        )
                        AuroDsPlayerHeroMelt(
                            reducedTransparency = false,
                            topBleedPx = simulatedStatusPx,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(0.78f),
                            artwork = syntheticCover
                        )
                        AuroDsPlayerAtmosphericScrim(
                            albumAccent = graduationAccent,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    AuroDsPlayerScreen(
                        title = "Homecoming",
                        artist = "Kanye West, Chris Martin",
                        progress = 0.42f,
                        elapsedLabel = "01:25",
                        durationLabel = "03:23",
                        isPlaying = false,
                        isFavorite = false,
                        albumAccent = graduationAccent,
                        animateBackdrop = false,
                        showBackdrop = false,
                        reducedTransparency = false,
                        backdropState = backdropState,
                        glassSpec = AuroDsOrganicGlassSpec.Buttons,
                        shadowSpec = AuroDsGlassShadowSpec.Default,
                        artwork = syntheticCover
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_player_fullwidth_square_check.png")
    }
}
