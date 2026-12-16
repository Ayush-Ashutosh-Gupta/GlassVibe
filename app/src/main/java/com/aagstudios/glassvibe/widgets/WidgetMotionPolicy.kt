package com.aagstudios.glassvibe.widgets

import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetItem

/**
 * Pure timing and geometry policy for always-on home-screen liquid motion.
 * Kept side-effect free so lifecycle, phase and tilt rules are unit-testable.
 */
object WidgetMotionPolicy {
    const val TICK_INTERVAL_MS = 200L
    const val CONFIG_REFRESH_INTERVAL_MS = 2_000L
    const val SYNC_DATA_INTERVAL_MS = 10_000L
    const val BASE_WAVE_PHASE = 0.65f
    const val AMBIENT_WAVE_SPEED_RAD_PER_SEC = 1.9f
    const val SENSOR_ALPHA_CALM = 0.22f
    const val SENSOR_ALPHA_FAST = 0.55f
    const val FAST_TILT_DELTA_DEG = 23.0f
    const val NOTIFICATION_ID = 2602
    const val CHANNEL_ID = "glassvibe_widget_motion_channel"

    fun isLiquidWidget(widget: WidgetItem?): Boolean {
        if (widget == null) return false
        return widget.isLiquid || widget.category == WidgetCategory.LIQUID
    }

    fun advancePhase(currentPhase: Float, elapsedMs: Long, viscosity: FluidViscosity): Float {
        val dtSec = elapsedMs.coerceAtLeast(0L).coerceAtMost(2_000L) / 1000f
        val speed = AMBIENT_WAVE_SPEED_RAD_PER_SEC * viscosity.waveSpeedScale
        return wrapPhase(currentPhase + speed * dtSec)
    }

    fun wrapPhase(phase: Float): Float {
        val twoPi = (Math.PI * 2.0).toFloat()
        var wrapped = phase % twoPi
        if (wrapped < 0f) wrapped += twoPi
        return wrapped
    }

    fun tiltDegFromGravityAngleRad(gravityAngleRad: Float): Float {
        return normalizeDegrees(Math.toDegrees(gravityAngleRad.toDouble()).toFloat())
    }

    fun normalizeDegrees(deg: Float): Float {
        var value = deg % 360f
        if (value > 180f) value -= 360f
        if (value < -180f) value += 360f
        return value
    }

    fun smoothTiltDeg(previousDeg: Float, targetDeg: Float, alpha: Float = SENSOR_ALPHA_CALM): Float {
        val delta = normalizeDegrees(targetDeg - previousDeg)
        val adaptiveAlpha = if (kotlin.math.abs(delta) > FAST_TILT_DELTA_DEG) {
            maxOf(alpha, SENSOR_ALPHA_FAST)
        } else {
            alpha
        }.coerceIn(0.05f, 1f)
        return normalizeDegrees(previousDeg + delta * adaptiveAlpha)
    }

    fun effectiveTransientTiltDeg(
        useSensorPhysics: Boolean,
        smoothedSensorTiltDeg: Float
    ): Float = if (useSensorPhysics) smoothedSensorTiltDeg else 0f

    fun shouldEnsureService(hasAnyActiveWidgets: Boolean, hasLiquidWidget: Boolean): Boolean =
        hasAnyActiveWidgets && hasLiquidWidget

    fun nextSyncDue(nowMs: Long, lastSyncMs: Long): Boolean =
        nowMs - lastSyncMs >= SYNC_DATA_INTERVAL_MS

    fun nextConfigRefreshDue(nowMs: Long, lastConfigMs: Long): Boolean =
        nowMs - lastConfigMs >= CONFIG_REFRESH_INTERVAL_MS
}
