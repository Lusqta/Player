package com.lucas.player.designsystem

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarActiveStyle
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarMaterial
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarSpec
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarTopBorder
import com.lucas.auro.designsystem.navigation.AuroDsBottomBarTopCurve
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
}
