package com.aagstudios.glassvibe

import com.aagstudios.glassvibe.model.CustomizationPresets
import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.GlassTintPalettes
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetCatalogUnitTest {

    @Test
    fun `expanded catalog has 100+ unique widgets across all 10 categories`() {
        val widgets = WidgetCatalogRepository.allWidgets
        assertTrue("Expected >= 100 distinct widgets, got ${widgets.size}", widgets.size >= 100)
        assertEquals(10, WidgetCategory.entries.size)

        val ids = widgets.map { it.id }.toSet()
        assertEquals("Widget IDs must be unique", widgets.size, ids.size)

        for (cat in WidgetCategory.entries) {
            val catWidgets = WidgetCatalogRepository.getWidgetsByCategory(cat)
            assertTrue("Category $cat should have >= 6 widgets (found ${catWidgets.size})", catWidgets.size >= 6)
        }
    }

    @Test
    fun `search and lookup return expected widgets and all presets are valid`() {
        assertNotNull(WidgetCatalogRepository.findById("battery_liquid"))
        assertNotNull(WidgetCatalogRepository.findById("clock_minimal_digital"))
        assertNotNull(WidgetCatalogRepository.findById("weather_uv_aqi"))
        assertNotNull(WidgetCatalogRepository.findById("music_now_playing"))
        assertNotNull(WidgetCatalogRepository.findById("liquid_mercury_level"))
        assertNotNull(WidgetCatalogRepository.findById("deco_aurora_glass"))
        assertNotNull(WidgetCatalogRepository.findById("game_widget_2048"))

        val tttWidget = WidgetCatalogRepository.findById("game_widget_tictactoe")
        val mergeWidget = WidgetCatalogRepository.findById("game_widget_nummerge")
        assertNotNull(tttWidget)
        assertNotNull(mergeWidget)
        assertEquals(WidgetCategory.GAMES, tttWidget!!.category)
        assertEquals(WidgetCategory.GAMES, mergeWidget!!.category)

        val searchResults = WidgetCatalogRepository.searchWidgets("liquid")
        assertTrue(searchResults.isNotEmpty())
        assertTrue(WidgetCatalogRepository.getPopularWidgets().isNotEmpty())
        assertTrue(WidgetCatalogRepository.getLiquidWidgets().size >= 10)
        assertTrue(WidgetCatalogRepository.getNewReleases().isNotEmpty())

        assertEquals(10, CustomizationPresets.all.size)
        assertEquals(10, ThemeManager.builtInThemes.size)
        assertEquals(10, ThemeManager.builtInThemes.map { it.id }.toSet().size)
        assertTrue(GlassStyle.entries.size >= 6)
        assertTrue(FluidViscosity.entries.size >= 4)
        assertTrue(GlassTintPalettes.tints.size >= 10)
    }
}
