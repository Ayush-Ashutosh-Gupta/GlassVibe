package com.aagstudios.glassvibe

import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.widgets.AppWidgetPinHelper
import com.aagstudios.glassvibe.widgets.BaseGlassWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassWidgetBitmapRenderer
import com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker
import com.aagstudios.glassvibe.widgets.PendingPinQueueMatcher
import com.aagstudios.glassvibe.widgets.PendingPinRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLifecycleUnitTest {

    @Test
    fun `remote bitmap pixel size strictly obeys Binder IPC memory cap for all sizes`() {
        val testDimensions = listOf(
            WidgetSizeType.SMALL_2x2 to (0 to 0),
            WidgetSizeType.MEDIUM_4x2 to (0 to 0),
            WidgetSizeType.LARGE_4x4 to (0 to 0),
            WidgetSizeType.WIDE_4x1 to (0 to 0),
            WidgetSizeType.PILL_2x1 to (0 to 0),
            WidgetSizeType.LARGE_4x4 to (420 to 420),
            WidgetSizeType.MEDIUM_4x2 to (560 to 260),
            WidgetSizeType.WIDE_4x1 to (480 to 110)
        )
        for ((sizeType, dims) in testDimensions) {
            val (pxW, pxH) = GlassWidgetBitmapRenderer.computeRenderPixelSize(sizeType, dims.first, dims.second)
            val totalPixels = pxW * pxH
            val argbBytes = totalPixels * 4
            assertTrue(
                "Bitmap ${pxW}x${pxH} (${totalPixels}px / ${argbBytes / 1024}KB) for $sizeType $dims exceeded safe cap",
                totalPixels <= GlassWidgetBitmapRenderer.MAX_REMOTE_BITMAP_PIXELS + 640
            )
            assertTrue("Single layer byte size must stay well below 400KB", argbBytes < 400_000)
            assertTrue("Combined bg+liquid IPC bytes must stay below 800KB Binder limit", argbBytes * 2 < 800_000)
        }
    }

    @Test
    fun `orientation-aware slot size resolves portrait MAX_HEIGHT and landscape MAX_WIDTH cleanly`() {
        val portrait = BaseGlassWidgetProvider.resolveSlotSizeDp(
            isLandscape = false,
            minW = 180,
            maxW = 240,
            minH = 110,
            maxH = 195
        )
        assertEquals(180 to 195, portrait)

        val landscape = BaseGlassWidgetProvider.resolveSlotSizeDp(
            isLandscape = true,
            minW = 180,
            maxW = 280,
            minH = 115,
            maxH = 195
        )
        assertEquals(280 to 115, landscape)

        val fallback = BaseGlassWidgetProvider.resolveSlotSizeDp(
            isLandscape = false,
            minW = 0,
            maxW = 0,
            minH = 0,
            maxH = 0,
            fallbackW = 250,
            fallbackH = 140
        )
        assertEquals(250 to 140, fallback)
    }

    @Test
    fun `all ten widget categories map cleanly to unique providers and picker labels`() {
        val seenProviders = mutableSetOf<Class<*>>()
        val seenLabels = mutableSetOf<String>()
        for (cat in WidgetCategory.entries) {
            val provider = AppWidgetPinHelper.getProviderClassForCategory(cat)
            assertTrue("Duplicate provider for $cat", seenProviders.add(provider))
            assertEquals(cat, AppWidgetPinHelper.getCategoryForProviderName(provider.simpleName))

            val label = AppWidgetPinHelper.getLauncherPickerLabel(cat)
            assertTrue("Label for $cat must be non-blank", label.isNotBlank())
            assertTrue("Duplicate picker label for $cat", seenLabels.add(label))
        }
        assertEquals(10, AppWidgetPinHelper.allProviderClasses.size)
    }

    @Test
    fun `pending pin queue matches by exact pinToken without colliding across instances`() {
        val now = 1_000_000L
        val c1 = WidgetCustomization(glassStyle = GlassStyle.LIQUID, tintIndex = 4, presetName = "Blue")
        val c2 = WidgetCustomization(glassStyle = GlassStyle.NEON_EDGE, tintIndex = 2, presetName = "Purple")
        val expired = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, presetName = "Expired")

        val queue = listOf(
            PendingPinRecord("tok-old", "GlassClockWidgetProvider", "clock_flip", expired, now - 300_000L),
            PendingPinRecord("tok-1", "GlassClockWidgetProvider", "clock_minimal_digital", c1, now - 5_000L),
            PendingPinRecord("tok-2", "GlassClockWidgetProvider", "clock_neon", c2, now - 1_000L)
        )

        val (matched2, afterPop2) = PendingPinQueueMatcher.popMatching(
            queue = queue,
            providerSimpleName = "GlassClockWidgetProvider",
            pinToken = "tok-2",
            nowMs = now,
            ttlMs = 180_000L
        )
        assertNotNull(matched2)
        assertEquals("clock_neon", matched2!!.widgetId)
        assertEquals("Purple", matched2.customization.presetName)
        assertEquals(1, afterPop2.size)
        assertEquals("tok-1", afterPop2.first().pinToken)

        val (matched1, afterPop1) = PendingPinQueueMatcher.popMatching(
            queue = afterPop2,
            providerSimpleName = "GlassClockWidgetProvider",
            pinToken = null,
            nowMs = now,
            ttlMs = 180_000L
        )
        assertNotNull(matched1)
        assertEquals("clock_minimal_digital", matched1!!.widgetId)
        assertEquals("Blue", matched1.customization.presetName)
        assertTrue(afterPop1.isEmpty())

        val (emptyMatch, _) = PendingPinQueueMatcher.popMatching(
            queue = afterPop1,
            providerSimpleName = "GlassClockWidgetProvider",
            pinToken = null,
            nowMs = now,
            ttlMs = 180_000L
        )
        assertNull(emptyMatch)
    }

    @Test
    fun `computeSloshBurstFrames generates 10 distinct damped frames plus resting settle frame`() {
        for (viscosity in FluidViscosity.entries) {
            val frames = GlassWidgetFlowTicker.computeSloshBurstFrames(viscosity, frameCount = 10)
            assertEquals("Expected 10 burst frames + 1 settle frame", 11, frames.size)

            val animated = frames.dropLast(1)
            val settle = frames.last()
            assertTrue("Final frame must be marked settling", settle.isSettlingFrame)
            assertEquals(0f, settle.transientTiltDeg, 0.0001f)
            assertEquals(1.0f, settle.amplitudeScale, 0.0001f)
            assertEquals(0L, settle.frameDelayMs)

            // Every animated frame must produce distinct phase progression and monotonic amplitude decay
            val uniquePhases = animated.map { it.wavePhaseRad }.toSet()
            assertEquals("All 10 burst frames must have visually distinct wave phases", 10, uniquePhases.size)
            for (i in 1 until animated.size) {
                assertTrue(
                    "Wave amplitude must smoothly decay for $viscosity at frame $i",
                    animated[i].amplitudeScale < animated[i - 1].amplitudeScale
                )
                assertFalse("Animated frames must not be marked settling", animated[i].isSettlingFrame)
                assertTrue("Frame delay must be bounded and non-zero", animated[i].frameDelayMs in 60L..200L)
            }
        }

        val mercury = GlassWidgetFlowTicker.computeSloshBurstFrames(FluidViscosity.MERCURY, 10)
        val honey = GlassWidgetFlowTicker.computeSloshBurstFrames(FluidViscosity.HONEY, 10)
        assertTrue(
            "Mercury should progress wave phase faster than high-viscosity Amber Oil",
            mercury[2].wavePhaseRad > honey[2].wavePhaseRad
        )
    }

    @Test
    fun `graphic overlay classification enables overlays only for bespoke canvas widgets`() {
        assertTrue(GlassWidgetBitmapRenderer.hasGraphicOverlay("clock_analog_glass"))
        assertTrue(GlassWidgetBitmapRenderer.hasGraphicOverlay("cal_month_grid"))
        assertTrue(GlassWidgetBitmapRenderer.hasGraphicOverlay("battery_circular"))
        assertTrue(GlassWidgetBitmapRenderer.hasGraphicOverlay("music_album_art"))
        assertTrue(GlassWidgetBitmapRenderer.hasGraphicOverlay("music_visualizer"))
        assertTrue(GlassWidgetBitmapRenderer.hasGraphicOverlay("liquid_mercury_level"))
        assertTrue(GlassWidgetBitmapRenderer.hasGraphicOverlay("deco_aurora_glass"))
        assertTrue(GlassWidgetBitmapRenderer.hasGraphicOverlay("game_widget_2048"))

        assertFalse(GlassWidgetBitmapRenderer.hasGraphicOverlay("clock_minimal_digital"))
        assertFalse(GlassWidgetBitmapRenderer.hasGraphicOverlay("weather_detailed"))
        assertFalse(GlassWidgetBitmapRenderer.hasGraphicOverlay("sys_ram"))
        assertFalse(GlassWidgetBitmapRenderer.hasGraphicOverlay("prod_todo"))
        assertFalse(GlassWidgetBitmapRenderer.hasGraphicOverlay("prod_pomodoro"))
    }
}
