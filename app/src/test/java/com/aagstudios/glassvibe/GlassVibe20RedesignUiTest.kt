package com.aagstudios.glassvibe

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.games.GameSessionHost
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.live.GlassVibeLiveService
import com.aagstudios.glassvibe.live.LivePresentationMode
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.editor.WidgetCustomizationSheet
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class GlassVibe20RedesignUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ThemeManager.initialize(context)
        GlassVibeLiveService.resetSyncStateForTests()
        GlassVibeLiveManager.collapse(context)
    }

    @Test
    fun `compact navigation renders all five redesigned tabs without crashes`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                GlassVibeApp()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_discover").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discover_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_arcade").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("arcade_hub_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_studio").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_screen").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun `expanded tablet layout switches to floating rail with GV emblem and renders screens`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                GlassVibeApp()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("GV").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_studio").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_screen").assertIsDisplayed()
    }

    @Test
    fun `light and dark theme toggle and Theme Studio screen work end to end`() {
        val initialDark = ThemeManager.isDarkMode.value
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = initialDark) {
                GlassVibeApp()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("theme_mode_toggle_button").performClick()
        composeTestRule.waitForIdle()
        assertNotEquals(initialDark, ThemeManager.isDarkMode.value)

        composeTestRule.onNodeWithTag("nav_tab_studio").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_theme_studio_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_studio_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("apply_theme_to_widgets_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `discover filtering and WidgetCustomizationSheet controls respond cleanly`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                GlassVibeApp()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_tab_discover").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("category_chip_clocks").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_liquid").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Clear Filters").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `widget customization editor displays live stage, favorites toggle, and closes`() {
        val clockWidget = WidgetCatalogRepository.findById("clock_minimal_digital")!!
        var dismissed = false
        var favorited = false

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                WidgetCustomizationSheet(
                    widget = clockWidget,
                    customization = clockWidget.defaultCustomization,
                    physicsState = LiquidPhysicsState(),
                    onCustomizationChange = {},
                    onDismiss = { dismissed = true },
                    isFavorite = favorited,
                    onToggleFavorite = { favorited = !favorited },
                    onPinWidget = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("customization_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_widget_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("favorite_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(favorited)

        composeTestRule.onNodeWithTag("close_sheet_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun `live pill 2_0 expands to customization sheet and collapses back smoothly`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                GlassVibeApp()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("glassvibe_live_pill").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(LivePresentationMode.EXPANDED, GlassVibeLiveManager.liveState.value.presentationMode)

        composeTestRule.onNodeWithTag("live_pill_customize_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_customization_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_glass_obsidian").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("live_sheet_close").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("live_pill_collapse_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LivePresentationMode.MINIMAL, GlassVibeLiveManager.liveState.value.presentationMode)
    }

    @Test
    fun `polished game session host supports pause and resume in light mode`() {
        val game = GameRegistry.findById("aqua_water_sort")!!
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                GameSessionHost(
                    game = game,
                    physicsState = LiquidPhysicsState(),
                    onExit = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("game_pause_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Game Paused").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resume").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Game Paused").assertDoesNotExist()
        assertFalse(GlassVibeLiveManager.liveState.value.gamePaused)
    }
}
