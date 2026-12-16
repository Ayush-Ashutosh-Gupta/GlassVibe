package com.aagstudios.glassvibe.physics

import android.app.Application
import android.view.Choreographer
import androidx.lifecycle.AndroidViewModel
import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.PerformanceMode
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.HapticHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Single lifecycle-aware physics & sensor-fusion coordinator shared across the entire app
 * (Dashboard, Liquid Lab, and Customization Studio) — preventing competing sensor loops.
 *
 * Updates [stateHolder] capped at 60 FPS (or 30 FPS / Reduced Motion via [PerformanceMode])
 * without recomposing parent Composables, and emits throttled [physicsState] snapshots.
 */
class LiquidViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val sensorTracker = LiquidSensorTracker(appContext)
    private val simulator = LiquidPhysicsSimulator()

    val stateHolder = LiquidPhysicsStateHolder()

    private val _physicsState = MutableStateFlow(LiquidPhysicsState())
    val physicsState: StateFlow<LiquidPhysicsState> = _physicsState.asStateFlow()

    private val _useSensor = MutableStateFlow(true)
    val useSensor: StateFlow<Boolean> = _useSensor.asStateFlow()

    private val _manualTiltDeg = MutableStateFlow(0f)
    val manualTiltDeg: StateFlow<Float> = _manualTiltDeg.asStateFlow()

    private val _viscosity = MutableStateFlow(FluidViscosity.WATER)
    val viscosity: StateFlow<FluidViscosity> = _viscosity.asStateFlow()

    private var isForeground = false
    private var isLoopRunning = false
    private var lastStepNanos = 0L
    private var lastTelemetryEmitNanos = 0L

    private val choreographerCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isForeground) {
                isLoopRunning = false
                return
            }

            val perfMode = ThemeManager.performanceMode.value
            if (lastStepNanos != 0L && (frameTimeNanos - lastStepNanos) < perfMode.targetFrameIntervalNs) {
                Choreographer.getInstance().postFrameCallback(this)
                return
            }
            lastStepNanos = frameTimeNanos

            val sensorEnabled = _useSensor.value
            val currentViscosity = _viscosity.value

            val targetAngleRad: Float
            val pitchDeg: Float
            val latAccelX: Float
            val angularFf: Float
            val extImpulse: Float
            val gravMag: Float

            if (perfMode == PerformanceMode.REDUCED_MOTION) {
                targetAngleRad = 0f
                pitchDeg = 0f
                latAccelX = 0f
                angularFf = 0f
                extImpulse = 0f
                gravMag = 9.81f
                if (sensorEnabled) {
                    sensorTracker.consumePendingImpulse()
                    sensorTracker.consumeHapticTrigger()
                }
            } else if (sensorEnabled) {
                targetAngleRad = sensorTracker.targetGravityAngleRad
                pitchDeg = sensorTracker.targetPitchDeg
                latAccelX = sensorTracker.lateralAccelX
                angularFf = sensorTracker.angularVelZ
                extImpulse = sensorTracker.consumePendingImpulse()
                gravMag = sensorTracker.gravityMagnitude

                val hapticIntensity = sensorTracker.consumeHapticTrigger()
                if (hapticIntensity > 0f) {
                    HapticHelper.onSignificantMotion(appContext, hapticIntensity)
                }
            } else {
                targetAngleRad = Math.toRadians(_manualTiltDeg.value.toDouble()).toFloat()
                pitchDeg = 0f
                latAccelX = 0f
                angularFf = 0f
                extImpulse = 0f
                gravMag = 9.81f
            }

            simulator.stepNanos(
                currentNanos = frameTimeNanos,
                targetAngleRad = targetAngleRad,
                lateralAccelX = latAccelX,
                angularFeedForward = angularFf,
                externalImpulse = extImpulse,
                viscosity = currentViscosity,
                outFrame = stateHolder.frame
            )
            stateHolder.frame.pitchAngleDeg = pitchDeg
            stateHolder.frame.gravityMagnitude = gravMag
            stateHolder.publishFrame()

            // Throttle StateFlow updates for UI text labels (~12 Hz or state flip) to avoid recomposition churn
            val current = _physicsState.value
            val f = stateHolder.frame
            val sinceLastMs = (frameTimeNanos - lastTelemetryEmitNanos) / 1_000_000L
            val needsLabelUpdate =
                f.isUpsideDown != current.isUpsideDown ||
                    f.viscosity != current.viscosity ||
                    (sinceLastMs >= 80L && (
                        abs(f.tiltAngleDeg - current.tiltAngleDeg) > 0.6f ||
                            abs(f.sloshImpulse - current.sloshImpulse) > 0.25f ||
                            abs(f.waveSloshAmplitude - current.waveSloshAmplitude) > 0.8f
                        ))

            if (needsLabelUpdate) {
                lastTelemetryEmitNanos = frameTimeNanos
                _physicsState.value = LiquidPhysicsState(
                    tiltAngleDeg = f.tiltAngleDeg,
                    gravityAngleRad = f.gravityAngleRad,
                    pitchAngleDeg = f.pitchAngleDeg,
                    isUpsideDown = f.isUpsideDown,
                    waveSloshAmplitude = f.waveSloshAmplitude,
                    sloshImpulse = f.sloshImpulse,
                    gravityMagnitude = f.gravityMagnitude,
                    viscosity = f.viscosity
                )
            }

            val shouldSleep =
                (perfMode == PerformanceMode.REDUCED_MOTION &&
                    simulator.isSettled(0f, 0f, 0f, 0f)) ||
                    ((!sensorEnabled || !sensorTracker.hasOrientationSensors) &&
                        simulator.isSettled(targetAngleRad, extImpulse, latAccelX, angularFf))

            if (shouldSleep) {
                isLoopRunning = false
                lastStepNanos = 0L
            } else {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    fun onAppForegroundChanged(foreground: Boolean) {
        if (isForeground == foreground) return
        isForeground = foreground
        if (foreground) {
            if (_useSensor.value) {
                sensorTracker.start()
            }
            startChoreographerLoop()
        } else {
            stopChoreographerLoop()
            sensorTracker.stop()
        }
    }

    fun setSensorPhysicsEnabled(enabled: Boolean) {
        _useSensor.value = enabled
        if (enabled && isForeground) {
            sensorTracker.start()
        } else {
            sensorTracker.stop()
        }
        wakeChoreographerLoop()
    }

    fun setManualTilt(angleDeg: Float) {
        val wrapped = ((angleDeg + 180f).mod(360f)) - 180f
        _manualTiltDeg.value = if (angleDeg >= 180f) 180f else if (angleDeg <= -180f) -180f else wrapped
        wakeChoreographerLoop()
    }

    fun setViscosity(viscosity: FluidViscosity) {
        _viscosity.value = viscosity
        wakeChoreographerLoop()
    }

    fun injectSplash(magnitude: Float = 16f, normalizedX: Float = 0.5f) {
        simulator.injectSplash(magnitude, normalizedX)
        wakeChoreographerLoop()
    }

    fun injectDragDelta(deltaTiltDeg: Float, dragVelocityX: Float, normalizedX: Float) {
        if (!_useSensor.value) {
            _manualTiltDeg.value = (_manualTiltDeg.value + deltaTiltDeg).coerceIn(-180f, 180f)
        }
        val impulse = (dragVelocityX * 0.018f).coerceIn(-18f, 18f)
        if (abs(impulse) > 0.2f) {
            simulator.injectSplash(impulse, normalizedX)
        }
        wakeChoreographerLoop()
    }

    fun resetEquilibrium() {
        _manualTiltDeg.value = 0f
        simulator.reset()
        stateHolder.publishFrame()
        wakeChoreographerLoop()
    }

    private fun wakeChoreographerLoop() {
        if (isForeground) {
            startChoreographerLoop()
        }
    }

    private fun startChoreographerLoop() {
        if (isLoopRunning) return
        isLoopRunning = true
        lastStepNanos = 0L
        try {
            Choreographer.getInstance().postFrameCallback(choreographerCallback)
        } catch (_: Exception) {
            isLoopRunning = false
        }
    }

    private fun stopChoreographerLoop() {
        isLoopRunning = false
        lastStepNanos = 0L
        try {
            Choreographer.getInstance().removeFrameCallback(choreographerCallback)
        } catch (_: Exception) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        isForeground = false
        stopChoreographerLoop()
        sensorTracker.stop()
    }
}
