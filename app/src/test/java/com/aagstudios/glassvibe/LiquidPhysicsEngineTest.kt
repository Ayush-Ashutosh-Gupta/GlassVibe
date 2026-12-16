package com.aagstudios.glassvibe

import android.view.Surface
import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.physics.LiquidPhysicsFrame
import com.aagstudios.glassvibe.physics.LiquidPhysicsSimulator
import com.aagstudios.glassvibe.physics.SensorCoordinateMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class LiquidPhysicsEngineTest {

    @Test
    fun `upright device settles liquid at physical bottom`() {
        val res = SensorCoordinateMath.computeGravityStateFromDeviceUp(
            devUpX = 0f,
            devUpY = 1f,
            devUpZ = 0f,
            displayRotation = Surface.ROTATION_0
        )
        assertTrue(res.isReliablePlanar)
        assertEquals(0f, res.gravityAngleRad, 1e-4f)
        assertEquals(0f, res.screenGravityX, 1e-4f)
        assertEquals(1f, res.screenGravityY, 1e-4f)

        val sim = LiquidPhysicsSimulator()
        val frame = LiquidPhysicsFrame()
        sim.stepSeconds(1f / 60f, res.gravityAngleRad, outFrame = frame)
        assertEquals(0f, frame.tiltAngleDeg, 0.1f)
        assertFalse(frame.isUpsideDown)
        assertTrue("Gravity Y must point toward bottom (+Y)", frame.gravityY > 0.99f)
    }

    @Test
    fun `tilting top edge right and left moves gravity and surface height to physically lower side`() {
        // Tilt top edge RIGHT by 30 deg -> sky/up vector tilts LEFT (-sin30, +cos30)
        val tiltRad = Math.toRadians(30.0).toFloat()
        val rightRes = SensorCoordinateMath.computeGravityStateFromDeviceUp(
            devUpX = -sin(tiltRad),
            devUpY = cos(tiltRad),
            devUpZ = 0f,
            displayRotation = Surface.ROTATION_0
        )
        assertEquals(tiltRad, rightRes.gravityAngleRad, 1e-4f)
        assertTrue("Gravity X must point right (>0) when right side is lower", rightRes.screenGravityX > 0.45f)
        assertTrue("Gravity Y must point down (>0)", rightRes.screenGravityY > 0.8f)

        // Verify Canvas surface Y at right wall is higher up (smaller Y) than at left wall
        val gx = rightRes.screenGravityX
        val gy = rightRes.screenGravityY
        val tx = gy
        val ty = -gx
        val leftY = 200f + (-100f) * ty
        val rightY = 200f + (+100f) * ty
        assertTrue("Liquid must pool deeper/higher on lowered right side (rightY=$rightY < leftY=$leftY)", rightY < leftY)

        // Tilt top edge LEFT by 30 deg -> sky/up vector tilts RIGHT (+sin30, +cos30)
        val leftRes = SensorCoordinateMath.computeGravityStateFromDeviceUp(
            devUpX = sin(tiltRad),
            devUpY = cos(tiltRad),
            devUpZ = 0f,
            displayRotation = Surface.ROTATION_0
        )
        assertEquals(-tiltRad, leftRes.gravityAngleRad, 1e-4f)
        assertTrue("Gravity X must point left (<0) when left side is lower", leftRes.screenGravityX < -0.45f)
        // Must match manual tilt sign convention (+right, -left)
        assertTrue(rightRes.gravityAngleRad > 0f && leftRes.gravityAngleRad < 0f)
    }

    @Test
    fun `all four display rotations map upright and tilted gravity accurately`() {
        val tilt = Math.toRadians(25.0).toFloat()

        // ROTATION_90: device rotated 90 deg CCW -> screen top is +X_dev, screen right is -Y_dev
        val rot90Upright = SensorCoordinateMath.computeGravityStateFromDeviceUp(
            devUpX = 1f, devUpY = 0f, devUpZ = 0f, displayRotation = Surface.ROTATION_90
        )
        assertEquals(0f, rot90Upright.gravityAngleRad, 1e-4f)
        assertEquals(1f, rot90Upright.screenGravityY, 1e-4f)

        // Tilt screen top toward screen right (-Y_dev) -> up leans toward screen left (+Y_dev)
        val rot90TiltRight = SensorCoordinateMath.computeGravityStateFromDeviceUp(
            devUpX = cos(tilt), devUpY = sin(tilt), devUpZ = 0f, displayRotation = Surface.ROTATION_90
        )
        assertEquals(tilt, rot90TiltRight.gravityAngleRad, 1e-4f)

        // ROTATION_180: device rotated 180 deg -> screen top is -Y_dev
        val rot180Upright = SensorCoordinateMath.computeGravityStateFromDeviceUp(
            devUpX = 0f, devUpY = -1f, devUpZ = 0f, displayRotation = Surface.ROTATION_180
        )
        assertEquals(0f, rot180Upright.gravityAngleRad, 1e-4f)
        assertEquals(1f, rot180Upright.screenGravityY, 1e-4f)

        // ROTATION_270: device rotated 90 deg CW -> screen top is -X_dev, screen right is +Y_dev
        val rot270Upright = SensorCoordinateMath.computeGravityStateFromDeviceUp(
            devUpX = -1f, devUpY = 0f, devUpZ = 0f, displayRotation = Surface.ROTATION_270
        )
        assertEquals(0f, rot270Upright.gravityAngleRad, 1e-4f)
        assertEquals(1f, rot270Upright.screenGravityY, 1e-4f)

        // Tilt screen top toward screen right (+Y_dev) -> up leans toward screen left (-Y_dev)
        val rot270TiltRight = SensorCoordinateMath.computeGravityStateFromDeviceUp(
            devUpX = -cos(tilt), devUpY = -sin(tilt), devUpZ = 0f, displayRotation = Surface.ROTATION_270
        )
        assertEquals(tilt, rot270TiltRight.gravityAngleRad, 1e-4f)
    }

    @Test
    fun `flat stationary device suppresses jitter and preserves angle`() {
        val heldAngle = 0.42f
        val res = SensorCoordinateMath.computeGravityStateFromDeviceUp(
            devUpX = 0.02f,
            devUpY = -0.03f,
            devUpZ = 0.999f,
            displayRotation = Surface.ROTATION_0,
            previousAngleRad = heldAngle
        )
        assertFalse("Flat device must ignore tiny planar noise", res.isReliablePlanar)
        assertEquals(heldAngle, res.gravityAngleRad, 1e-4f)
    }

    @Test
    fun `fixed timestep simulation stays finite and stable across 60Hz 90Hz and 120Hz frame rates`() {
        val frameRates = listOf(1f / 60f, 1f / 90f, 1f / 120f)
        for (dt in frameRates) {
            val sim = LiquidPhysicsSimulator()
            val frame = LiquidPhysicsFrame()
            sim.injectSplash(14f, 0.35f)
            val steps = (2.0f / dt).toInt()
            for (s in 0 until steps) {
                sim.stepSeconds(
                    elapsedSeconds = dt,
                    targetAngleRad = (PI / 5.0).toFloat(),
                    lateralAccelX = if (s < 10) 4.2f else 0f,
                    viscosity = FluidViscosity.WATER,
                    outFrame = frame
                )
                assertFalse("tiltAngleDeg must remain finite at dt=$dt", frame.tiltAngleDeg.isNaN())
                assertFalse("waveSloshAmplitude must remain finite at dt=$dt", frame.waveSloshAmplitude.isNaN())
                for (w in frame.waveOffsets) {
                    assertFalse("wave node must remain finite", w.isNaN())
                    assertTrue("wave node amplitude bounded", abs(w) <= 0.45f)
                }
            }
            assertTrue(
                "Horizon should converge toward target tilt (was ${frame.tiltAngleDeg})",
                abs(frame.tiltAngleDeg - 36f) < 5f
            )
        }
    }

    @Test
    fun `device inversion triggers upside down state and return upright settles to zero`() {
        val sim = LiquidPhysicsSimulator()
        val frame = LiquidPhysicsFrame()

        for (i in 0 until 180) {
            sim.stepSeconds(
                elapsedSeconds = 1f / 60f,
                targetAngleRad = PI.toFloat(),
                viscosity = FluidViscosity.WATER,
                outFrame = frame
            )
        }
        assertTrue("Expected isUpsideDown=true when flipped 180 degrees", frame.isUpsideDown)
        assertTrue("Gravity Y should point toward top of screen when inverted", frame.gravityY < -0.7f)

        // Return upright
        for (i in 0 until 180) {
            sim.stepSeconds(
                elapsedSeconds = 1f / 60f,
                targetAngleRad = 0f,
                viscosity = FluidViscosity.WATER,
                outFrame = frame
            )
        }
        assertFalse("Expected isUpsideDown=false when returned upright", frame.isUpsideDown)
        assertTrue("Should settle near 0 deg (was ${frame.tiltAngleDeg})", abs(frame.tiltAngleDeg) < 3f)
        assertTrue("Gravity Y should return toward +1", frame.gravityY > 0.95f)
    }

    @Test
    fun `lateral acceleration and shake impulses push liquid inertially without exploding`() {
        val sim = LiquidPhysicsSimulator()
        val frame = LiquidPhysicsFrame()

        // Accelerating device right (+6 m/s^2) while upright -> fluid lags left (-angle)
        for (i in 0 until 10) {
            sim.stepSeconds(
                elapsedSeconds = 1f / 60f,
                targetAngleRad = 0f,
                lateralAccelX = 6f,
                viscosity = FluidViscosity.WATER,
                outFrame = frame
            )
        }
        assertTrue("Rightward accel must tilt liquid left (<0), got ${frame.tiltAngleDeg}", frame.tiltAngleDeg < -0.5f)

        // Heavy shake sequence
        for (i in 0 until 60) {
            val accel = if (i % 6 < 3) 14f else -14f
            sim.stepSeconds(
                elapsedSeconds = 1f / 60f,
                targetAngleRad = 0f,
                lateralAccelX = accel,
                externalImpulse = 16f,
                viscosity = FluidViscosity.WATER,
                outFrame = frame
            )
            assertFalse("Must stay finite during heavy shake", frame.tiltAngleDeg.isNaN())
            assertFalse("Must not falsely flip upside down from lateral shake", frame.isUpsideDown)
        }
    }

    @Test
    fun `splash impulse energy decays naturally over time and preserves wave volume`() {
        val sim = LiquidPhysicsSimulator()
        val frame = LiquidPhysicsFrame()

        sim.injectSplash(18f, 0.5f)
        val initialImpulse = sim.activeSloshImpulse
        assertTrue(initialImpulse > 10f)

        sim.stepSeconds(1f / 60f, 0f, viscosity = FluidViscosity.WATER, outFrame = frame)
        val meanOffset = frame.waveOffsets.average()
        assertEquals("Shallow-water wave height must conserve mean volume", 0.0, meanOffset, 1e-4)

        for (i in 0 until 180) {
            sim.stepSeconds(1f / 60f, 0f, viscosity = FluidViscosity.WATER, outFrame = frame)
        }
        assertTrue("Slosh impulse should decay after settling", sim.activeSloshImpulse < initialImpulse * 0.1f)
    }

    @Test
    fun `high viscosity amber oil damps faster and moves slower than water`() {
        val waterSim = LiquidPhysicsSimulator()
        val honeySim = LiquidPhysicsSimulator()
        val waterFrame = LiquidPhysicsFrame()
        val honeyFrame = LiquidPhysicsFrame()

        val target = (PI / 3.0).toFloat()
        for (i in 0 until 12) {
            waterSim.stepSeconds(1f / 60f, target, viscosity = FluidViscosity.WATER, outFrame = waterFrame)
            honeySim.stepSeconds(1f / 60f, target, viscosity = FluidViscosity.HONEY, outFrame = honeyFrame)
        }
        assertTrue(
            "Water (${waterFrame.tiltAngleDeg}°) should respond faster than viscous Amber Oil (${honeyFrame.tiltAngleDeg}°)",
            abs(waterFrame.tiltAngleDeg) > abs(honeyFrame.tiltAngleDeg)
        )
    }
}
