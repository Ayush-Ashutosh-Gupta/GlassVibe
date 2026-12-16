package com.aagstudios.glassvibe

import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.widgets.GlassWidgetBitmapRenderer
import com.aagstudios.glassvibe.widgets.WidgetMotionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class AlwaysOnWidgetMotionTest {

    @Test
    fun `ambient phase advances smoothly and wraps without jumps`() {
        var phase = WidgetMotionPolicy.BASE_WAVE_PHASE
        val start = phase
        for (i in 0 until 50) {
            phase = WidgetMotionPolicy.advancePhase(phase, 200L, FluidViscosity.WATER)
            assertTrue(phase >= 0f && phase < (2.0 * PI).toFloat())
        }
        assertTrue("Phase must keep moving while home screen is visible", phase != start)

        val wrapped = WidgetMotionPolicy.wrapPhase(-0.1f)
        assertEquals((2.0 * PI).toFloat() - 0.1f, wrapped, 0.001f)

        val capped = WidgetMotionPolicy.advancePhase(0f, 60_000L, FluidViscosity.WATER)
        val twoSeconds = WidgetMotionPolicy.advancePhase(0f, 2_000L, FluidViscosity.WATER)
        assertEquals("Long stalls must be capped to a short step", twoSeconds, capped, 0.0001f)
    }

    @Test
    fun `viscosity changes wave speed but every liquid kind still moves`() {
        for (viscosity in FluidViscosity.entries) {
            val next = WidgetMotionPolicy.advancePhase(0.65f, 200L, viscosity)
            assertTrue(next > 0.65f)
        }
        val waterStep = WidgetMotionPolicy.advancePhase(0f, 1000L, FluidViscosity.WATER)
        val honeyStep = WidgetMotionPolicy.advancePhase(0f, 1000L, FluidViscosity.HONEY)
        assertTrue(waterStep > honeyStep)
    }

    @Test
    fun `tilt conversion normalizes angles and smoothing follows target`() {
        assertEquals(90f, WidgetMotionPolicy.tiltDegFromGravityAngleRad((PI / 2).toFloat()), 0.01f)
        assertEquals(-90f, WidgetMotionPolicy.tiltDegFromGravityAngleRad((-PI / 2).toFloat()), 0.01f)
        assertEquals(0f, WidgetMotionPolicy.normalizeDegrees(360f), 0.001f)
        assertEquals(-170f, WidgetMotionPolicy.normalizeDegrees(190f), 0.001f)

        var smooth = 0f
        for (i in 0 until 20) {
            smooth = WidgetMotionPolicy.smoothTiltDeg(smooth, 30f)
        }
        assertTrue("Calm smoothing should approach target", smooth > 25f && smooth <= 30f)

        val fast = WidgetMotionPolicy.smoothTiltDeg(0f, 60f)
        assertTrue("Large tilt should react faster", fast > 20f)
        val acrossWrap = WidgetMotionPolicy.smoothTiltDeg(170f, -170f)
        assertTrue("Smoothing must take short path across 180 degrees", kotlin.math.abs(acrossWrap) > 170f)
    }

    @Test
    fun `manual tilt is ignored when sensor physics is enabled`() {
        assertEquals(14f, WidgetMotionPolicy.effectiveTransientTiltDeg(true, 14f), 0.001f)
        assertEquals(0f, WidgetMotionPolicy.effectiveTransientTiltDeg(false, 14f), 0.001f)
    }

    @Test
    fun `motion service runs only when a liquid widget is present`() {
        assertTrue(WidgetMotionPolicy.shouldEnsureService(hasAnyActiveWidgets = true, hasLiquidWidget = true))
        assertFalse(WidgetMotionPolicy.shouldEnsureService(hasAnyActiveWidgets = true, hasLiquidWidget = false))
        assertFalse(WidgetMotionPolicy.shouldEnsureService(hasAnyActiveWidgets = false, hasLiquidWidget = true))
        assertFalse(WidgetMotionPolicy.shouldEnsureService(hasAnyActiveWidgets = false, hasLiquidWidget = false))
    }

    @Test
    fun `liquid detection accepts liquid items and liquid category widgets`() {
        assertTrue(
            WidgetMotionPolicy.isLiquidWidget(
                WidgetItem(
                    id = "liquid_mercury_level",
                    title = "Mercury",
                    category = WidgetCategory.BATTERY,
                    description = "",
                    sizeType = WidgetSizeType.MEDIUM_4x2,
                    isLiquid = true
                )
            )
        )
        assertTrue(
            WidgetMotionPolicy.isLiquidWidget(
                WidgetItem(
                    id = "other",
                    title = "Other",
                    category = WidgetCategory.LIQUID,
                    description = "",
                    sizeType = WidgetSizeType.MEDIUM_4x2,
                    isLiquid = false
                )
            )
        )
        assertFalse(
            WidgetMotionPolicy.isLiquidWidget(
                WidgetItem(
                    id = "static",
                    title = "Static",
                    category = WidgetCategory.CLOCKS,
                    description = "",
                    sizeType = WidgetSizeType.MEDIUM_4x2,
                    isLiquid = false
                )
            )
        )
        assertFalse(WidgetMotionPolicy.isLiquidWidget(null))
    }

    @Test
    fun `config and system data refresh intervals are throttled`() {
        assertFalse(WidgetMotionPolicy.nextConfigRefreshDue(nowMs = 1_000L, lastConfigMs = 0L))
        assertTrue(WidgetMotionPolicy.nextConfigRefreshDue(nowMs = 2_000L, lastConfigMs = 0L))
        assertFalse(WidgetMotionPolicy.nextSyncDue(nowMs = 9_999L, lastSyncMs = 0L))
        assertTrue(WidgetMotionPolicy.nextSyncDue(nowMs = 10_000L, lastSyncMs = 0L))
        assertFalse(WidgetMotionPolicy.nextSyncDue(nowMs = 5_000L, lastSyncMs = 10_000L))
    }

    @Test
    fun `animated frames are capped below remote bitmap memory limit`() {
        val frameW = 300
        val frameH = 240
        val pixels = frameW * frameH
        assertTrue(
            "Animated frame cache must be capped",
            GlassWidgetBitmapRenderer.MAX_ANIMATED_BITMAP_PIXELS < GlassWidgetBitmapRenderer.MAX_REMOTE_BITMAP_PIXELS
        )
        assertTrue(GlassWidgetBitmapRenderer.MAX_ANIMATED_BITMAP_PIXELS <= 45_000)
        assertTrue(pixels > GlassWidgetBitmapRenderer.MAX_ANIMATED_BITMAP_PIXELS)
        assertTrue(WidgetMotionPolicy.TICK_INTERVAL_MS >= 150L)
    }
}
