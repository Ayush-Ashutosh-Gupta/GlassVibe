package com.aagstudios.glassvibe.physics

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import com.aagstudios.glassvibe.model.FluidViscosity
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure, framework-independent screen-space gravity coordinate transformations.
 *
 * Canonical Canvas coordinate convention:
 * - +X points RIGHT across the current display.
 * - +Y points DOWN toward the bottom of the current display.
 * - gravityAngleRad = atan2(gx, gy):
 *     0 rad        => upright portrait/landscape, gravity (0, +1), liquid pools at BOTTOM.
 *     +pi/6 (+30°) => top edge tilted RIGHT (right edge lower), gravity (+0.5, +0.866), liquid pools RIGHT.
 *     -pi/6 (-30°) => top edge tilted LEFT  (left edge lower),  gravity (-0.5, +0.866), liquid pools LEFT.
 *     ±pi (±180°)  => upside down, gravity (0, -1), liquid pools at TOP.
 */
object SensorCoordinateMath {

    data class PlanarGravityResult(
        val gravityAngleRad: Float,
        val pitchDeg: Float,
        val screenGravityX: Float,
        val screenGravityY: Float,
        val planarMagnitude: Float,
        val isReliablePlanar: Boolean
    )

    /**
     * Remaps a 2D vector from Android natural device coordinates (+X right, +Y top)
     * into current display coordinates (+X screen right, +Y screen top).
     */
    fun remapToDisplay(rawX: Float, rawY: Float, displayRotation: Int): Pair<Float, Float> {
        return when (displayRotation) {
            Surface.ROTATION_90 -> -rawY to rawX
            Surface.ROTATION_180 -> -rawX to -rawY
            Surface.ROTATION_270 -> rawY to -rawX
            else -> rawX to rawY
        }
    }

    /**
     * Converts an upward sky/support vector expressed in natural device coordinates
     * (such as row 2 of SensorManager rotation matrix `(R[6], R[7], R[8])` or low-pass
     * filtered stationary accelerometer `(ax, ay, az)`) into screen-space Canvas gravity
     * and canonical gravity angle in radians.
     */
    fun computeGravityStateFromDeviceUp(
        devUpX: Float,
        devUpY: Float,
        devUpZ: Float,
        displayRotation: Int,
        previousAngleRad: Float = 0f,
        minPlanarThreshold: Float = 0.14f
    ): PlanarGravityResult {
        val norm = sqrt(devUpX * devUpX + devUpY * devUpY + devUpZ * devUpZ)
        if (norm < 1e-4f) {
            val (gx, gy) = gravityVectorFromAngleRad(previousAngleRad)
            return PlanarGravityResult(
                gravityAngleRad = previousAngleRad,
                pitchDeg = 0f,
                screenGravityX = gx,
                screenGravityY = gy,
                planarMagnitude = 0f,
                isReliablePlanar = false
            )
        }

        val ux = devUpX / norm
        val uy = devUpY / norm
        val uz = devUpZ / norm

        // Screen UP vector in (+X screen right, +Y screen top)
        val (screenUpX, screenUpY) = remapToDisplay(ux, uy, displayRotation)
        // Screen GRAVITY vector (-UP) in Canvas coords (+X right, +Y down) = (-screenUpX, +screenUpY)
        val rawScreenGravityX = -screenUpX
        val rawScreenGravityY = screenUpY
        val planarMag = sqrt(rawScreenGravityX * rawScreenGravityX + rawScreenGravityY * rawScreenGravityY)

        if (planarMag < minPlanarThreshold) {
            // Device is nearly flat on a table (face-up or face-down); keep previous planar angle
            // instead of letting sensor noise spin atan2 randomly around ±180°.
            val (gx, gy) = gravityVectorFromAngleRad(previousAngleRad)
            val flatPitch = if (uz >= 0f) 90f else -90f
            return PlanarGravityResult(
                gravityAngleRad = previousAngleRad,
                pitchDeg = flatPitch,
                screenGravityX = gx,
                screenGravityY = gy,
                planarMagnitude = planarMag,
                isReliablePlanar = false
            )
        }

        val angleRad = atan2(rawScreenGravityX, rawScreenGravityY)
        val pitchDeg = Math.toDegrees(atan2(uz.toDouble(), planarMag.toDouble())).toFloat()
        return PlanarGravityResult(
            gravityAngleRad = angleRad,
            pitchDeg = pitchDeg,
            screenGravityX = rawScreenGravityX / planarMag,
            screenGravityY = rawScreenGravityY / planarMag,
            planarMagnitude = planarMag,
            isReliablePlanar = true
        )
    }

    fun gravityVectorFromAngleRad(angleRad: Float): Pair<Float, Float> {
        return sin(angleRad) to cos(angleRad)
    }
}

/**
 * Lightweight snapshot for text telemetry badges & ViewModel state inspection.
 * Animations read directly from [LiquidPhysicsStateHolder] inside Canvas DrawScope
 * to guarantee zero Compose recomposition storms.
 */
data class LiquidPhysicsState(
    val tiltAngleDeg: Float = 0f,
    val gravityAngleRad: Float = 0f,
    val pitchAngleDeg: Float = 0f,
    val isUpsideDown: Boolean = false,
    val waveSloshAmplitude: Float = 4.5f,
    val sloshImpulse: Float = 0f,
    val gravityMagnitude: Float = 9.81f,
    val viscosity: FluidViscosity = FluidViscosity.WATER
)

/**
 * Mutable pre-allocated physics frame updated in-place every VSYNC with zero object allocations.
 */
class LiquidPhysicsFrame(nodeCount: Int = WAVE_NODE_COUNT) {
    var tiltAngleDeg: Float = 0f
    var gravityAngleRad: Float = 0f
    var pitchAngleDeg: Float = 0f
    var gravityX: Float = 0f
    var gravityY: Float = 1f
    var isUpsideDown: Boolean = false
    var sloshImpulse: Float = 0f
    var waveSloshAmplitude: Float = 4.5f
    var gravityMagnitude: Float = 9.81f
    var viscosity: FluidViscosity = FluidViscosity.WATER
    var ambientPhaseRad: Float = 0f
    val waveOffsets: FloatArray = FloatArray(nodeCount)

    companion object {
        const val WAVE_NODE_COUNT = 17
    }
}

/**
 * Observable Compose holder whose [frameTick] is read ONLY inside Canvas DrawScope.
 * Updating [frameTick] invalidates only the Canvas draw layer at 60/90/120 FPS
 * without triggering recompositions of parent screens or grids.
 */
@Stable
class LiquidPhysicsStateHolder {
    val frame = LiquidPhysicsFrame()
    var frameTick by mutableLongStateOf(0L)
        internal set

    fun publishFrame() {
        frameTick++
    }
}

/**
 * Lifecycle-aware multi-sensor fusion tracker:
 * - Prefers TYPE_ROTATION_VECTOR (drift-free 3D gravity orientation) with GAME_ROTATION_VECTOR and ACCELEROMETER fallbacks.
 * - Uses TYPE_LINEAR_ACCELERATION for crisp lateral sloshing impulses without contaminating tilt.
 * - Uses TYPE_GYROSCOPE for zero-lag rotational angular velocity feed-forward.
 * - Remaps all axes cleanly to Display.getRotation() (0°, 90°, 180°, 270°) via [SensorCoordinateMath].
 */
class LiquidSensorTracker(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationVectorSensor =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
    private val accelerometerSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val linearAccelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val gyroscopeSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val hasOrientationSensors: Boolean
        get() = rotationVectorSensor != null || accelerometerSensor != null

    private val rotationMatrix = FloatArray(9)
    private var accelFallbackX = 0f
    private var accelFallbackY = 9.81f
    private var accelFallbackZ = 0f
    private var accelInitialized = false

    // Unit-vector EMA on screen gravity to eliminate stationary sensor micro-jitter
    private var filteredGx = 0f
    private var filteredGy = 1f
    private var gravityFilterInitialized = false

    @Volatile var targetGravityAngleRad: Float = 0f
        private set

    @Volatile var targetPitchDeg: Float = 0f
        private set

    @Volatile var gravityMagnitude: Float = 9.81f
        private set

    @Volatile var lateralAccelX: Float = 0f
        private set

    @Volatile var lateralAccelY: Float = 0f
        private set

    @Volatile var angularVelZ: Float = 0f
        private set

    @Volatile var pendingImpulse: Float = 0f
        private set

    @Volatile var significantMotionHapticIntensity: Float = 0f
        private set

    private var prevAccelMag = 9.81f
    private var wasUpsideDown = false
    private var isTracking = false

    fun start() {
        if (isTracking || sensorManager == null) return
        if (rotationVectorSensor != null) {
            sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_GAME)
        } else if (accelerometerSensor != null) {
            sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_GAME)
        }
        linearAccelSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gyroscopeSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        isTracking = true
    }

    fun stop() {
        if (!isTracking) return
        sensorManager?.unregisterListener(this)
        isTracking = false
        accelInitialized = false
        gravityFilterInitialized = false
        lateralAccelX = 0f
        lateralAccelY = 0f
        angularVelZ = 0f
        pendingImpulse = 0f
    }

    fun consumePendingImpulse(): Float {
        val value = pendingImpulse
        pendingImpulse = 0f
        return value
    }

    fun consumeHapticTrigger(): Float {
        val value = significantMotionHapticIntensity
        significantMotionHapticIntensity = 0f
        return value
    }

    private fun getDisplayRotation(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display?.rotation ?: Surface.ROTATION_0
            } else {
                @Suppress("DEPRECATION")
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                @Suppress("DEPRECATION")
                wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
            }
        } catch (_: Exception) {
            Surface.ROTATION_0
        }
    }

    private fun applySmoothGravityAngle(result: SensorCoordinateMath.PlanarGravityResult) {
        targetPitchDeg = result.pitchDeg
        if (!result.isReliablePlanar) {
            return
        }
        if (!gravityFilterInitialized) {
            filteredGx = result.screenGravityX
            filteredGy = result.screenGravityY
            gravityFilterInitialized = true
            targetGravityAngleRad = result.gravityAngleRad
            return
        }

        val dot = (filteredGx * result.screenGravityX + filteredGy * result.screenGravityY).coerceIn(-1f, 1f)
        // Adaptive smoothing: crisp during real tilts, calm against stationary sensor noise
        val alpha = if (dot < 0.992f) 0.55f else 0.22f
        val nextX = filteredGx + (result.screenGravityX - filteredGx) * alpha
        val nextY = filteredGy + (result.screenGravityY - filteredGy) * alpha
        val len = hypot2D(nextX, nextY)
        if (len > 1e-4f) {
            filteredGx = nextX / len
            filteredGy = nextY / len
            val angleRad = atan2(filteredGx, filteredGy)
            targetGravityAngleRad = angleRad

            if (result.planarMagnitude >= 0.25f) {
                val cosAngle = filteredGy
                val upsideDownNow = if (wasUpsideDown) cosAngle < -0.20f else cosAngle < -0.45f
                if (upsideDownNow != wasUpsideDown) {
                    wasUpsideDown = upsideDownNow
                    significantMotionHapticIntensity = maxOf(significantMotionHapticIntensity, 0.85f)
                }
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val values = event?.values ?: return
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GAME_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
                // Row 2 of rotationMatrix = (R[6], R[7], R[8]) is World +Z (sky/up) in device coords.
                val result = SensorCoordinateMath.computeGravityStateFromDeviceUp(
                    devUpX = rotationMatrix[6],
                    devUpY = rotationMatrix[7],
                    devUpZ = rotationMatrix[8],
                    displayRotation = getDisplayRotation(),
                    previousAngleRad = targetGravityAngleRad
                )
                applySmoothGravityAngle(result)
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val ax = values[0]
                val ay = values[1]
                val az = values[2]
                val mag = sqrt(ax * ax + ay * ay + az * az)
                gravityMagnitude = mag

                if (!accelInitialized) {
                    accelFallbackX = ax
                    accelFallbackY = ay
                    accelFallbackZ = az
                    accelInitialized = true
                } else {
                    val dynAccel = abs(mag - 9.81f)
                    val alpha = if (dynAccel > 3.5f) 0.08f else 0.24f
                    accelFallbackX += (ax - accelFallbackX) * alpha
                    accelFallbackY += (ay - accelFallbackY) * alpha
                    accelFallbackZ += (az - accelFallbackZ) * alpha
                }

                val result = SensorCoordinateMath.computeGravityStateFromDeviceUp(
                    devUpX = accelFallbackX,
                    devUpY = accelFallbackY,
                    devUpZ = accelFallbackZ,
                    displayRotation = getDisplayRotation(),
                    previousAngleRad = targetGravityAngleRad
                )
                applySmoothGravityAngle(result)

                if (linearAccelSensor == null) {
                    val jerk = abs(mag - prevAccelMag)
                    prevAccelMag = mag
                    val (linX, linY) = SensorCoordinateMath.remapToDisplay(
                        ax - accelFallbackX,
                        ay - accelFallbackY,
                        getDisplayRotation()
                    )
                    lateralAccelX = linX
                    lateralAccelY = linY
                    if (jerk > 1.4f) {
                        pendingImpulse = (pendingImpulse + jerk * 0.45f).coerceAtMost(18f)
                        if (jerk > 5.5f) {
                            significantMotionHapticIntensity = maxOf(significantMotionHapticIntensity, (jerk / 12f).coerceIn(0.35f, 1f))
                        }
                    }
                }
            }

            Sensor.TYPE_LINEAR_ACCELERATION -> {
                val (linX, linY) = SensorCoordinateMath.remapToDisplay(values[0], values[1], getDisplayRotation())
                lateralAccelX = if (abs(linX) < 0.18f) 0f else linX
                lateralAccelY = if (abs(linY) < 0.18f) 0f else linY
                val linMag = hypot2D(linX, linY)
                if (linMag > 1.6f) {
                    pendingImpulse = (pendingImpulse + linMag * 0.32f).coerceAtMost(20f)
                    if (linMag > 6.5f) {
                        significantMotionHapticIntensity = maxOf(significantMotionHapticIntensity, (linMag / 14f).coerceIn(0.35f, 1f))
                    }
                }
            }

            Sensor.TYPE_GYROSCOPE -> {
                val rotX = values[0]
                val rotY = values[1]
                val rotZ = values[2]
                // Right-hand rule around +Z (out of screen): CCW rotation (negative tilt change) produces +rotZ;
                // CW rotation (positive tilt change) produces -rotZ. Suppress stationary gyro bias drift.
                angularVelZ = if (abs(rotZ) < 0.06f) 0f else -rotZ
                val rotSpeed = sqrt(rotX * rotX + rotY * rotY + rotZ * rotZ)
                if (rotSpeed > 2.4f) {
                    pendingImpulse = (pendingImpulse + rotSpeed * 0.35f).coerceAtMost(16f)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun hypot2D(x: Float, y: Float): Float = sqrt(x * x + y * y)
}

/**
 * Pure, deterministic, fixed-timestep (120Hz internal step) 2D-gravity + 1D shallow-water
 * wave fluid simulator. Safe to run in JVM unit tests and on-device VSYNC loops.
 */
class LiquidPhysicsSimulator(
    val nodeCount: Int = LiquidPhysicsFrame.WAVE_NODE_COUNT
) {
    var simulatedAngleRad: Float = 0f
        private set
    var angularVelocity: Float = 0f
        private set
    var activeSloshImpulse: Float = 0f
        private set
    var ambientPhaseRad: Float = 0f
        private set

    private val waveHeight = FloatArray(nodeCount)
    private val waveVel = FloatArray(nodeCount)
    private val waveAccel = FloatArray(nodeCount)

    private var lastUpdateNanos: Long = 0L
    private var accumulator: Float = 0f

    private val fixedDt = 1f / 120f
    private var prevTargetAngleRad = 0f
    private var prevLateralAccelX = 0f

    fun reset() {
        simulatedAngleRad = 0f
        angularVelocity = 0f
        activeSloshImpulse = 0f
        ambientPhaseRad = 0f
        lastUpdateNanos = 0L
        accumulator = 0f
        prevTargetAngleRad = 0f
        prevLateralAccelX = 0f
        waveHeight.fill(0f)
        waveVel.fill(0f)
        waveAccel.fill(0f)
    }

    fun injectSplash(magnitude: Float, normalizedX: Float = 0.5f) {
        val clampedMag = magnitude.coerceIn(-25f, 25f)
        activeSloshImpulse = (activeSloshImpulse + abs(clampedMag)).coerceAtMost(24f)
        val centerIdx = (normalizedX.coerceIn(0f, 1f) * (nodeCount - 1)).toInt()
        for (i in 0 until nodeCount) {
            val dist = abs(i - centerIdx).toFloat()
            val kernel = exp(-(dist * dist) / 4.2f)
            waveVel[i] += clampedMag * 0.14f * (kernel - 0.28f)
        }
    }

    fun stepSeconds(
        elapsedSeconds: Float,
        targetAngleRad: Float,
        lateralAccelX: Float = 0f,
        angularFeedForward: Float = 0f,
        externalImpulse: Float = 0f,
        viscosity: FluidViscosity = FluidViscosity.WATER,
        outFrame: LiquidPhysicsFrame? = null
    ): LiquidPhysicsFrame {
        val clampedElapsed = elapsedSeconds.coerceIn(0f, 0.050f)
        accumulator += clampedElapsed

        if (externalImpulse > 0.05f) {
            activeSloshImpulse = (activeSloshImpulse + externalImpulse * 0.45f).coerceAtMost(24f)
            // Inertial lag opposes container acceleration
            val dir = if (lateralAccelX >= 0f) -1f else 1f
            injectAsymmetricSlosh(externalImpulse * 0.06f * dir)
        }

        // Rate of change in lateral acceleration excites opposing inertial fluid slosh
        val lateralJerk = (lateralAccelX - prevLateralAccelX).coerceIn(-12f, 12f)
        prevLateralAccelX = lateralAccelX
        if (abs(lateralJerk) > 0.35f) {
            injectAsymmetricSlosh(-lateralJerk * 0.025f)
        }

        val omega0 = viscosity.omega0
        val zeta = viscosity.zeta
        val waveSpeedSq = 185f * viscosity.waveSpeedScale
        val waveDamping = (1.6f + (1f - viscosity.waveDamping) * 32f)

        var subSteps = 0
        while (accumulator >= fixedDt && subSteps < 6) {
            // 1. Shortest-angle spring-damper for bulk fluid gravity vector.
            // Accelerating device right (+lateralAccelX) pushes liquid momentarily left (-angle).
            val angleError = wrapAngleRad(targetAngleRad - simulatedAngleRad)
            val springAccel = angleError * (omega0 * omega0) -
                2f * zeta * omega0 * angularVelocity -
                lateralAccelX.coerceIn(-14f, 14f) * 0.24f +
                angularFeedForward.coerceIn(-8f, 8f) * 0.75f

            angularVelocity = (angularVelocity + springAccel * fixedDt).coerceIn(-18f, 18f)
            simulatedAngleRad = wrapAngleRad(simulatedAngleRad + angularVelocity * fixedDt)

            val angleDelta = wrapAngleRad(targetAngleRad - prevTargetAngleRad)
            prevTargetAngleRad = targetAngleRad
            if (abs(angleDelta) > 0.002f) {
                injectAsymmetricSlosh(-angleDelta * 1.15f)
            }

            // 2. 1D shallow-water wave integration with reflective walls
            for (i in 0 until nodeCount) {
                val left = if (i == 0) waveHeight[1] else waveHeight[i - 1]
                val right = if (i == nodeCount - 1) waveHeight[nodeCount - 2] else waveHeight[i + 1]
                val laplacian = left - 2f * waveHeight[i] + right
                waveAccel[i] = waveSpeedSq * laplacian - waveDamping * waveVel[i]
            }

            var meanH = 0f
            for (i in 0 until nodeCount) {
                waveVel[i] = (waveVel[i] + waveAccel[i] * fixedDt).coerceIn(-18f, 18f)
                waveHeight[i] = (waveHeight[i] + waveVel[i] * fixedDt).coerceIn(-0.42f, 0.42f)
                meanH += waveHeight[i]
            }
            meanH /= nodeCount
            for (i in 0 until nodeCount) {
                waveHeight[i] -= meanH
            }

            // 3. Smooth ambient capillary drift & exponential impulse decay
            ambientPhaseRad = (ambientPhaseRad + fixedDt * (1.7f * viscosity.waveSpeedScale)) % (2f * PI.toFloat())
            activeSloshImpulse *= exp(-2.2f * fixedDt)
            if (activeSloshImpulse < 0.01f) activeSloshImpulse = 0f

            accumulator -= fixedDt
            subSteps++
        }

        val frame = outFrame ?: LiquidPhysicsFrame(nodeCount)
        populateFrame(frame, viscosity)
        return frame
    }

    fun stepNanos(
        currentNanos: Long,
        targetAngleRad: Float,
        lateralAccelX: Float = 0f,
        angularFeedForward: Float = 0f,
        externalImpulse: Float = 0f,
        viscosity: FluidViscosity = FluidViscosity.WATER,
        outFrame: LiquidPhysicsFrame? = null
    ): LiquidPhysicsFrame {
        if (lastUpdateNanos == 0L) {
            lastUpdateNanos = currentNanos
            simulatedAngleRad = wrapAngleRad(targetAngleRad)
            prevTargetAngleRad = simulatedAngleRad
            val frame = outFrame ?: LiquidPhysicsFrame(nodeCount)
            populateFrame(frame, viscosity)
            return frame
        }
        val elapsed = ((currentNanos - lastUpdateNanos) / 1_000_000_000f).coerceIn(0.0005f, 0.050f)
        lastUpdateNanos = currentNanos
        return stepSeconds(
            elapsedSeconds = elapsed,
            targetAngleRad = targetAngleRad,
            lateralAccelX = lateralAccelX,
            angularFeedForward = angularFeedForward,
            externalImpulse = externalImpulse,
            viscosity = viscosity,
            outFrame = outFrame
        )
    }

    private fun injectAsymmetricSlosh(strength: Float) {
        val half = (nodeCount - 1) / 2f
        for (i in 0 until nodeCount) {
            val norm = (i - half) / half // -1 .. +1
            waveVel[i] += norm * strength
        }
    }

    private fun populateFrame(frame: LiquidPhysicsFrame, viscosity: FluidViscosity) {
        val angleDeg = Math.toDegrees(simulatedAngleRad.toDouble()).toFloat()
        frame.gravityAngleRad = simulatedAngleRad
        frame.tiltAngleDeg = angleDeg
        frame.gravityX = sin(simulatedAngleRad)
        frame.gravityY = cos(simulatedAngleRad)
        frame.isUpsideDown = cos(simulatedAngleRad) < -0.35f
        frame.sloshImpulse = activeSloshImpulse
        frame.viscosity = viscosity
        frame.ambientPhaseRad = ambientPhaseRad

        var peak = 0f
        for (i in 0 until nodeCount) {
            val h = waveHeight[i]
            frame.waveOffsets[i] = h
            val absH = abs(h)
            if (absH > peak) peak = absH
        }
        frame.waveSloshAmplitude = (3.5f + peak * 75f + activeSloshImpulse * 0.65f).coerceIn(2.5f, 28f)
    }

    fun isSettled(
        targetAngleRad: Float,
        externalImpulse: Float = 0f,
        lateralAccelX: Float = 0f,
        angularFeedForward: Float = 0f
    ): Boolean {
        if (abs(wrapAngleRad(targetAngleRad - simulatedAngleRad)) > 0.005f) return false
        if (abs(angularVelocity) > 0.015f) return false
        if (activeSloshImpulse > 0.02f || externalImpulse > 0.05f) return false
        if (abs(lateralAccelX) > 0.1f || abs(angularFeedForward) > 0.05f) return false
        for (i in 0 until nodeCount) {
            if (abs(waveHeight[i]) > 0.004f || abs(waveVel[i]) > 0.02f) return false
        }
        return true
    }

    companion object {
        fun wrapAngleRad(angleRad: Float): Float {
            return atan2(sin(angleRad), cos(angleRad))
        }
    }
}
