package com.lucas.player.designsystem

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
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
    fun ds_glass_miniplayer_smoked() {
        composeRule.setContent {
            CatalogRoot(initialTab = 0, initialAlbumIndex = 0, initialGlassPreset = 0, animateBackdrop = false)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_glass_miniplayer_smoked.png")
    }

    @Test
    fun ds_glass_miniplayer_clear() {
        composeRule.setContent {
            CatalogRoot(initialTab = 0, initialAlbumIndex = 0, initialGlassPreset = 1, animateBackdrop = false)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_glass_miniplayer_clear.png")
    }

    @Test
    fun ds_glass_miniplayer_frosted() {
        composeRule.setContent {
            CatalogRoot(initialTab = 0, initialAlbumIndex = 0, initialGlassPreset = 2, animateBackdrop = false)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/ds_glass_miniplayer_frosted.png")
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
}
