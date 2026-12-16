package com.aagstudios.glassvibe

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.aagstudios.glassvibe.model.CustomizationPresets
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetCatalogAndUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `catalog has 100+ unique widgets spanning all 10 categories and 10 presets`() {
        val widgets = WidgetCatalogRepository.allWidgets
        assertTrue("Expected >= 100 distinct widgets, found ${widgets.size}", widgets.size >= 100)
        assertEquals(10, WidgetCategory.entries.size)

        val uniqueIds = widgets.map { it.id }.toSet()
        assertEquals("Every widget must have a unique ID", widgets.size, uniqueIds.size)

        for (cat in WidgetCategory.entries) {
            val count = WidgetCatalogRepository.getWidgetsByCategory(cat).size
            assertTrue("Category $cat must have at least 5 widgets (had $count)", count >= 5)
        }

        assertEquals(10, CustomizationPresets.all.size)
        assertTrue(GlassStyle.entries.size >= 6)
    }

    @Test
    fun `five tab GlassVibe shell navigates between Home, Discover, Arcade, Studio, and Profile`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                GlassVibeApp()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("installed_widgets_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("glassvibe_live_pill").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_discover").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discover_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("category_chip_clocks").performClick()
        composeTestRule.waitForIdle()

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
}
