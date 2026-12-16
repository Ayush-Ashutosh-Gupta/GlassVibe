package com.aagstudios.glassvibe

import androidx.compose.ui.geometry.Rect
import com.aagstudios.glassvibe.games.aqua.ColorMixEngine
import com.aagstudios.glassvibe.games.aqua.FillGlassPhysics
import com.aagstudios.glassvibe.games.aqua.FloatingMazePhysics
import com.aagstudios.glassvibe.games.aqua.LiquidBalanceEngine
import com.aagstudios.glassvibe.games.aqua.LiquidPourEngine
import com.aagstudios.glassvibe.games.aqua.RippleGeometry
import com.aagstudios.glassvibe.games.aqua.SegmentNorm
import com.aagstudios.glassvibe.games.aqua.WaterDropParticle
import com.aagstudios.glassvibe.games.aqua.WaterSortEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AquaGamesUnitTest {

    @Test
    fun `water sort validates color matching rules, pours whole top layer, detects deadlock and solved tubes`() {
        val tubes = listOf(
            listOf(0, 0, 1, 1),
            listOf(2, 2, 1, 1),
            listOf(2, 2, 0, 0),
            emptyList(),
            emptyList()
        )
        assertTrue(WaterSortEngine.canPour(tubes, 0, 3))
        assertFalse(WaterSortEngine.canPour(tubes, 0, 2))
        assertTrue(WaterSortEngine.hasValidMoves(tubes))

        val deadlocked = listOf(
            listOf(0, 1, 0, 1),
            listOf(1, 0, 1, 0)
        )
        assertFalse(WaterSortEngine.isSolved(deadlocked))
        assertFalse(WaterSortEngine.hasValidMoves(deadlocked))

        val afterPourToEmpty = WaterSortEngine.pour(tubes, 0, 3)
        assertNotNull(afterPourToEmpty)
        assertEquals(listOf(0, 0), afterPourToEmpty!![0])
        assertEquals(listOf(1, 1), afterPourToEmpty[3])

        val afterPourMatching = WaterSortEngine.pour(afterPourToEmpty, 1, 3)
        assertNotNull(afterPourMatching)
        assertEquals(listOf(1, 1, 1, 1), afterPourMatching!![3])

        val solvedTubes = listOf(
            listOf(0, 0, 0, 0),
            listOf(1, 1, 1, 1),
            emptyList()
        )
        assertTrue(WaterSortEngine.isSolved(solvedTubes))
        assertFalse(WaterSortEngine.isSolved(tubes))

        val generated = WaterSortEngine.generateLevel(1)
        assertEquals(5, generated.size)
        assertFalse(WaterSortEngine.isSolved(generated))
    }

    @Test
    fun `liquid pour classic 8-5-3 water jug riddle reaches exact 4L target`() {
        var state = LiquidPourEngine.startLevel(1) // capacities [8,5,3], amounts [8,0,0], target 4
        assertFalse(LiquidPourEngine.isSolved(state))
        state = LiquidPourEngine.pour(state, 0, 1) // [3,5,0]
        state = LiquidPourEngine.pour(state, 1, 2) // [3,2,3]
        state = LiquidPourEngine.pour(state, 2, 0) // [6,2,0]
        state = LiquidPourEngine.pour(state, 1, 2) // [6,0,2]
        state = LiquidPourEngine.pour(state, 0, 1) // [1,5,2]
        state = LiquidPourEngine.pour(state, 1, 2) // [1,4,3]
        assertTrue(LiquidPourEngine.isSolved(state))
        assertEquals(6, state.moves)
    }

    @Test
    fun `color mix engine scores exact dye blend at 100 percent similarity`() {
        val target = ColorMixEngine.generateTarget(2)
        val targetRgb = ColorMixEngine.mixRgb(target.cyan, target.magenta, target.yellow, target.white)
        val exactMatch = ColorMixEngine.mixRgb(target.cyan, target.magenta, target.yellow, target.white)
        assertEquals(100, ColorMixEngine.similarityPercent(exactMatch, targetRgb))

        val mismatch = ColorMixEngine.similarityPercent(Triple(255, 255, 255), Triple(0, 0, 0))
        assertEquals(0, mismatch)
    }

    @Test
    fun `liquid balance equalizes adjacent columns into equilibrium across levels`() {
        var tanks = LiquidBalanceEngine.createPuzzle(1) // [80, 20, 70, 30] -> sum 200, target ~50 each
        assertFalse(LiquidBalanceEngine.isBalanced(tanks))
        tanks = LiquidBalanceEngine.equalizeValve(tanks, 0) // [50, 50, 70, 30]
        tanks = LiquidBalanceEngine.equalizeValve(tanks, 2) // [50, 50, 50, 50]
        assertEquals(listOf(50, 50, 50, 50), tanks)
        assertTrue(LiquidBalanceEngine.isBalanced(tanks))

        val level5 = LiquidBalanceEngine.createPuzzle(5)
        assertEquals(4, level5.size)
        assertFalse(LiquidBalanceEngine.isBalanced(level5))
    }

    @Test
    fun `fill glass physics deflects off ramps, blocks outer cup side walls, and captures top-rim entries`() {
        // 1. Drop entering cleanly through open top rim is captured
        val topDrop = listOf(WaterDropParticle(0.72f, 0.72f, 0f, 0.5f))
        val (_, capturedTop) = FillGlassPhysics.stepParticles(
            particles = topDrop,
            drawnSegments = emptyList(),
            obstacles = emptyList(),
            cupX = 0.72f,
            cupTop = 0.74f,
            cupBottom = 0.92f,
            cupHalfWidth = 0.11f,
            dt = 0.08f
        )
        assertEquals(1, capturedTop)

        // 2. Drop hitting outside left wall of cup horizontally must NOT teleport inside
        val sideDrop = listOf(WaterDropParticle(0.595f, 0.82f, 0.45f, 0f))
        val (afterSide, capturedSide) = FillGlassPhysics.stepParticles(
            particles = sideDrop,
            drawnSegments = emptyList(),
            obstacles = emptyList(),
            cupX = 0.72f,
            cupTop = 0.74f,
            cupBottom = 0.92f,
            cupHalfWidth = 0.11f,
            dt = 0.032f
        )
        assertEquals(0, capturedSide)
        assertTrue(afterSide.isNotEmpty() && afterSide[0].x <= 0.61f)

        // 3. Drop falling onto flat drawn ramp is pushed above it
        val ramp = listOf(SegmentNorm(0.2f, 0.5f, 0.6f, 0.5f))
        val (afterRamp, _) = FillGlassPhysics.stepParticles(
            particles = listOf(WaterDropParticle(0.4f, 0.48f, 0f, 0.5f)),
            drawnSegments = ramp,
            obstacles = emptyList(),
            cupX = 0.8f,
            cupTop = 0.74f,
            cupBottom = 0.92f,
            cupHalfWidth = 0.11f,
            dt = 0.032f
        )
        assertTrue(afterRamp.isNotEmpty() && afterRamp[0].y < 0.50f)
    }

    @Test
    fun `floating maze slides along X when Y is blocked and ripple distance respects aspect ratio`() {
        val wall = listOf(Rect(0.0f, 0.30f, 0.80f, 0.36f))
        // Ball resting just above wall at y=0.26, moving down-right (ax=0.8, ay=0.8)
        val res = FloatingMazePhysics.stepBall(
            x = 0.25f,
            y = 0.26f,
            vx = 0.20f,
            vy = 0.20f,
            ax = 0.8f,
            ay = 0.8f,
            dt = 0.032f,
            walls = wall
        )
        // Must still make positive horizontal progress along the wall without sticking
        assertTrue("Ball should slide horizontally along wall", res[0] > 0.25f)

        // Portrait canvas 1000x2000: dx=0.10 -> 100px / 1000 = 0.10; dy=0.05 -> 100px / 1000 = 0.10
        val horiz = RippleGeometry.rippleDistRatio(0.5f, 0.5f, 0.6f, 0.5f, 1000f, 2000f)
        val vert = RippleGeometry.rippleDistRatio(0.5f, 0.5f, 0.5f, 0.55f, 1000f, 2000f)
        assertEquals(0.10f, horiz, 0.001f)
        assertEquals(0.10f, vert, 0.001f)
    }
}
