package com.aagstudios.glassvibe

import com.aagstudios.glassvibe.repository.AiRemixRequest
import com.aagstudios.glassvibe.repository.PlaceholderAiRemixRepository
import com.aagstudios.glassvibe.repository.RemixTarget
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRemixRepositoryTest {

    private val repository = PlaceholderAiRemixRepository()

    @Test
    fun sampleRemixMarksPlaceholderAndSampleNotice() = runTest {
        val result = repository.generateRemix(
            AiRemixRequest(
                prompt = "Bioluminescent Tokyo Rain",
                target = RemixTarget.FULL_VIBE
            )
        )

        assertTrue(result.isSamplePlaceholder)
        assertTrue(result.sampleNotice.contains("Sample", ignoreCase = true))
        assertTrue(result.title.contains("Sample", ignoreCase = true))
        assertFalse(result.themeSpec.isBuiltIn)
        assertTrue(result.suggestedTasks.isNotEmpty())
        result.recommendedWidgetIds.forEach { widgetId ->
            assertNotNull("Missing catalog widget $widgetId", WidgetCatalogRepository.findById(widgetId))
        }
    }

    @Test
    fun distinctPromptsYieldDistinctSamplePalettes() = runTest {
        val lightRose = repository.generateRemix(
            AiRemixRequest(prompt = "Rose Quartz Daylight", target = RemixTarget.THEME_ONLY)
        )
        val darkArcade = repository.generateRemix(
            AiRemixRequest(prompt = "Neon Arcade Pulse", target = RemixTarget.THEME_ONLY)
        )

        assertFalse(lightRose.themeSpec.isDarkTheme)
        assertTrue(darkArcade.themeSpec.isDarkTheme)
        assertNotEquals(lightRose.themeSpec.primaryAccentArgb, darkArcade.themeSpec.primaryAccentArgb)
        assertEquals(lightRose.widgetPresetName, lightRose.widgetCustomization.presetName)

        PlaceholderAiRemixRepository.quickPromptSuggestions.forEach { prompt ->
            val res = repository.generateRemix(AiRemixRequest(prompt = prompt))
            res.recommendedWidgetIds.forEach { id ->
                assertNotNull("Missing catalog widget $id for prompt $prompt", WidgetCatalogRepository.findById(id))
            }
        }
    }
}
