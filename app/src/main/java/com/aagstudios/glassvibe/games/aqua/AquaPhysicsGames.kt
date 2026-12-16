package com.aagstudios.glassvibe.games.aqua

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aagstudios.glassvibe.games.GameCompletionResult
import com.aagstudios.glassvibe.games.GameController
import com.aagstudios.glassvibe.games.GameDifficulty
import com.aagstudios.glassvibe.games.GameHapticType
import com.aagstudios.glassvibe.games.GameSoundEffect
import com.aagstudios.glassvibe.games.rememberGameThemePalette
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.physics.SensorCoordinateMath
import com.aagstudios.glassvibe.ui.components.tabular
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// ============================================================
// PURE KOTLIN PHYSICS HELPERS FOR AQUA PHYSICS GAMES (JVM Testable)
// ============================================================
data class WaterDropParticle(var x: Float, var y: Float, var vx: Float, var vy: Float)
data class SegmentNorm(val x1: Float, val y1: Float, val x2: Float, val y2: Float)

object FillGlassPhysics {
    const val DROP_RADIUS = 0.022f

    fun stepParticles(
        particles: List<WaterDropParticle>,
        drawnSegments: List<SegmentNorm>,
        obstacles: List<SegmentNorm>,
        cupX: Float,
        cupTop: Float,
        cupBottom: Float,
        cupHalfWidth: Float,
        dt: Float
    ): Pair<List<WaterDropParticle>, Int> {
        val cupLeft = cupX - cupHalfWidth
        val cupRight = cupX + cupHalfWidth
        // Model exterior cup side/bottom walls as physical colliders so drops NEVER teleport through sides
        val cupWalls = listOf(
            SegmentNorm(cupLeft, cupTop, cupLeft, cupBottom),
            SegmentNorm(cupLeft, cupBottom, cupRight, cupBottom),
            SegmentNorm(cupRight, cupTop, cupRight, cupBottom)
        )
        val allColliders = drawnSegments + obstacles + cupWalls
        val subSteps = 3
        val subDt = dt / subSteps
        var newlyCaptured = 0
        val survivors = mutableListOf<WaterDropParticle>()

        particles.forEach { startP ->
            var x = startP.x
            var y = startP.y
            var vx = startP.vx
            var vy = startP.vy
            var captured = false

            for (step in 0 until subSteps) {
                val prevX = x
                val prevY = y
                vy += 1.05f * subDt
                x += vx * subDt
                y += vy * subDt

                allColliders.forEach { s ->
                    val dx = s.x2 - s.x1
                    val dy = s.y2 - s.y1
                    val lenSq = dx * dx + dy * dy
                    if (lenSq > 0.00001f) {
                        val t = (((x - s.x1) * dx + (y - s.y1) * dy) / lenSq).coerceIn(0f, 1f)
                        val px = s.x1 + t * dx
                        val py = s.y1 + t * dy
                        val offX = x - px
                        val offY = y - py
                        val dist = hypot(offX.toDouble(), offY.toDouble()).toFloat()
                        if (dist < DROP_RADIUS) {
                            val (nx, ny) = if (dist > 0.0001f) {
                                offX / dist to offY / dist
                            } else {
                                // Fallback perpendicular normal pointing upward
                                val segLen = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                val perpX = -dy / segLen
                                val perpY = dx / segLen
                                if (perpY <= 0f) perpX to perpY else -perpX to -perpY
                            }
                            x = px + nx * (DROP_RADIUS + 0.0015f)
                            y = py + ny * (DROP_RADIUS + 0.0015f)
                            val vDotN = vx * nx + vy * ny
                            if (vDotN < 0f) {
                                val restitution = 0.22f
                                vx -= (1f + restitution) * vDotN * nx
                                vy -= (1f + restitution) * vDotN * ny
                                // Gentle tangential damping so drops roll smoothly down ramps
                                vx *= 0.985f
                                vy *= 0.985f
                            }
                        }
                    }
                }

                // Capture ONLY if drop entered cleanly through the open top interior of the cup
                val interiorLeft = cupLeft + 0.016f
                val interiorRight = cupRight - 0.016f
                if (x in interiorLeft..interiorRight && prevX in interiorLeft..interiorRight &&
                    y in (cupTop + 0.015f)..(cupBottom - 0.01f) && prevY <= cupBottom
                ) {
                    captured = true
                    break
                }
            }

            if (captured) {
                newlyCaptured++
            } else if (y < 1.03f && x in 0.01f..0.99f) {
                survivors.add(WaterDropParticle(x, y, vx, vy))
            }
        }
        return survivors to newlyCaptured
    }
}

object FloatingMazePhysics {
    fun stepBall(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        ax: Float,
        ay: Float,
        dt: Float,
        walls: List<Rect>,
        radius: Float = 0.036f
    ): FloatArray {
        var nvx = (vx + ax * 1.45f * dt) * 0.94f
        var nvy = (vy + ay * 1.45f * dt) * 0.94f

        // Axis-separated collision: X first so ball slides cleanly along horizontal walls
        var nx = (x + nvx * dt).coerceIn(radius + 0.01f, 1f - radius - 0.01f)
        walls.forEach { w ->
            if (nx + radius > w.left && nx - radius < w.right && y + radius > w.top && y - radius < w.bottom) {
                nx = if (nvx >= 0f) w.left - radius - 0.001f else w.right + radius + 0.001f
                nvx *= -0.28f
            }
        }

        // Y second so ball slides cleanly along vertical walls
        var ny = (y + nvy * dt).coerceIn(radius + 0.01f, 1f - radius - 0.01f)
        walls.forEach { w ->
            if (nx + radius > w.left && nx - radius < w.right && ny + radius > w.top && ny - radius < w.bottom) {
                ny = if (nvy >= 0f) w.top - radius - 0.001f else w.bottom + radius + 0.001f
                nvy *= -0.28f
            }
        }

        return floatArrayOf(nx, ny, nvx, nvy)
    }
}

// ============================================================
// 7. FILL THE GLASS (Draw Ramps + Gravity Water Particle Flow)
// ============================================================
@Composable
fun FillTheGlassGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    val faucetX = remember(controller.level, controller.restartToken) {
        if (controller.level % 2 == 1) 0.22f else 0.78f
    }
    val cupX = remember(controller.level, controller.restartToken) {
        if (controller.level % 2 == 1) 0.72f else 0.24f
    }
    val obstacles = remember(controller.level, controller.restartToken) {
        when ((controller.level - 1) % 4) {
            0 -> emptyList()
            1 -> listOf(SegmentNorm(0.36f, 0.44f, 0.56f, 0.40f))
            2 -> listOf(
                SegmentNorm(0.18f, 0.36f, 0.44f, 0.36f),
                SegmentNorm(0.56f, 0.56f, 0.84f, 0.56f)
            )
            else -> listOf(
                SegmentNorm(0.42f, 0.28f, 0.64f, 0.36f),
                SegmentNorm(0.30f, 0.56f, 0.54f, 0.62f)
            )
        }
    }

    var strokes by remember(controller.level, controller.restartToken) {
        mutableStateOf<List<List<SegmentNorm>>>(emptyList())
    }
    var activeStroke by remember(controller.level, controller.restartToken) {
        mutableStateOf<List<SegmentNorm>>(emptyList())
    }
    var currentStrokeStart by remember { mutableStateOf<Offset?>(null) }
    var currentFingerPos by remember { mutableStateOf<Offset?>(null) }
    var pouring by remember(controller.level, controller.restartToken) { mutableStateOf(false) }
    var drops by remember(controller.level, controller.restartToken) { mutableStateOf<List<WaterDropParticle>>(emptyList()) }
    var capturedCount by remember(controller.level, controller.restartToken) { mutableIntStateOf(0) }
    var spawnedCount by remember(controller.level, controller.restartToken) { mutableIntStateOf(0) }
    var tick by remember(controller.level, controller.restartToken) { mutableIntStateOf(0) }

    val targetCaptured = 38
    val allDrawnSegments = remember(strokes, activeStroke) { strokes.flatten() + activeStroke }
    val latestSegments by rememberUpdatedState(allDrawnSegments)

    LaunchedEffect(pouring, controller.isPaused, controller.level, controller.restartToken) {
        if (!pouring) return@LaunchedEffect
        var spawnAcc = 0f
        var lastNs = 0L
        while (pouring) {
            withFrameNanos { ns ->
                if (controller.isPaused) {
                    lastNs = ns
                    return@withFrameNanos
                }
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.032f)
                lastNs = ns
                val list = drops.toMutableList()
                spawnAcc += dt
                if (spawnedCount < 76 && spawnAcc >= 0.052f) {
                    spawnAcc = 0f
                    spawnedCount++
                    list.add(WaterDropParticle(faucetX + (Random.nextFloat() - 0.5f) * 0.024f, 0.09f, 0f, 0.08f))
                }
                val (survivors, newlyCaptured) = FillGlassPhysics.stepParticles(
                    particles = list,
                    drawnSegments = latestSegments,
                    obstacles = obstacles,
                    cupX = cupX,
                    cupTop = 0.74f,
                    cupBottom = 0.92f,
                    cupHalfWidth = 0.11f,
                    dt = dt
                )
                if (newlyCaptured > 0) {
                    capturedCount += newlyCaptured
                    controller.onScoreUpdate(capturedCount * 15)
                    controller.onPlaySound(GameSoundEffect.SPLASH)
                    controller.onHaptic(GameHapticType.LIGHT_TAP)
                }
                drops = survivors
                tick++

                if (capturedCount >= targetCaptured) {
                    pouring = false
                    val total = 420 + controller.level * 120 - latestSegments.size * 2
                    controller.onPlaySound(GameSoundEffect.SUCCESS)
                    controller.onHaptic(GameHapticType.SUCCESS_PULSE)
                    controller.onComplete(
                        GameCompletionResult(total.coerceAtLeast(200), controller.level, true, "Glass filled cleanly ($capturedCount drops)!", canAdvanceLevel = true)
                    )
                } else if (spawnedCount >= 76 && survivors.isEmpty()) {
                    pouring = false
                    controller.onPlaySound(GameSoundEffect.FAIL)
                    controller.onHaptic(GameHapticType.ERROR_BUZZ)
                    controller.onComplete(
                        GameCompletionResult(capturedCount * 10, controller.level, false, "Captured $capturedCount / $targetCaptured drops. Adjust your ramps!")
                    )
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text(
            text = "Draw frosted ramps from faucet to glass • Filled: ${(capturedCount * 100 / targetCaptured).coerceAtMost(100)}%",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(if (palette.isDark) Color(0xFF191919).copy(alpha = 0.80f) else Color(0xFFEEEEEE))
                .border(
                    1.dp,
                    if (palette.isDark) Color.White.copy(alpha = 0.22f) else Color(0xFF656565).copy(alpha = 0.24f),
                    RoundedCornerShape(22.dp)
                )
                .pointerInput(controller.isPaused, pouring, controller.level, controller.restartToken) {
                    detectDragGestures(
                        onDragStart = { start ->
                            if (!pouring && !controller.isPaused) {
                                val norm = Offset((start.x / size.width).coerceIn(0.02f, 0.98f), (start.y / size.height).coerceIn(0.10f, 0.96f))
                                currentStrokeStart = norm
                                currentFingerPos = norm
                                activeStroke = emptyList()
                            }
                        },
                        onDrag = { change, _ ->
                            val prev = currentStrokeStart ?: return@detectDragGestures
                            val cur = Offset((change.position.x / size.width).coerceIn(0.02f, 0.98f), (change.position.y / size.height).coerceIn(0.10f, 0.96f))
                            currentFingerPos = cur
                            if (hypot((cur.x - prev.x).toDouble(), (cur.y - prev.y).toDouble()) > 0.022 &&
                                (strokes.sumOf { it.size } + activeStroke.size) < 160
                            ) {
                                activeStroke = activeStroke + SegmentNorm(prev.x, prev.y, cur.x, cur.y)
                                currentStrokeStart = cur
                            }
                        },
                        onDragEnd = {
                            if (activeStroke.isNotEmpty()) {
                                strokes = (strokes + listOf(activeStroke)).takeLast(18)
                            }
                            activeStroke = emptyList()
                            currentStrokeStart = null
                            currentFingerPos = null
                        },
                        onDragCancel = {
                            activeStroke = emptyList()
                            currentStrokeStart = null
                            currentFingerPos = null
                        }
                    )
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val fx = faucetX * size.width
            // Faucet spout
            drawRoundRect(
                color = if (palette.isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF3F3F3F),
                topLeft = Offset(fx - 18.dp.toPx(), 10f),
                size = Size(36.dp.toPx(), 24.dp.toPx())
            )
            // Level obstacle stone ledges
            obstacles.forEach { o ->
                drawLine(
                    color = Color(0xFF797979).copy(alpha = 0.85f),
                    start = Offset(o.x1 * size.width, o.y1 * size.height),
                    end = Offset(o.x2 * size.width, o.y2 * size.height),
                    strokeWidth = 10.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            // Drawn glass ramps + active live preview tip
            allDrawnSegments.forEach { s ->
                drawLine(
                    color = if (palette.isDark) Color(0xFFE7E7E7) else Color(0xFF515151),
                    start = Offset(s.x1 * size.width, s.y1 * size.height),
                    end = Offset(s.x2 * size.width, s.y2 * size.height),
                    strokeWidth = 8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            val startPt = currentStrokeStart
            val curPt = currentFingerPos
            if (startPt != null && curPt != null) {
                drawLine(
                    color = Color(0xFF9C9C9C).copy(alpha = 0.65f),
                    start = Offset(startPt.x * size.width, startPt.y * size.height),
                    end = Offset(curPt.x * size.width, curPt.y * size.height),
                    strokeWidth = 7.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            // Target glass cup
            val cx = cupX * size.width
            val cupW = size.width * 0.22f
            val cupTopY = size.height * 0.74f
            val cupBotY = size.height * 0.92f
            val fillFrac = (capturedCount.toFloat() / targetCaptured).coerceIn(0f, 1f)
            val fillH = (cupBotY - cupTopY) * fillFrac
            drawRect(Color(0xFF808080).copy(alpha = 0.75f), Offset(cx - cupW / 2f, cupBotY - fillH), Size(cupW, fillH))
            val glassEdge = if (palette.isDark) Color.White else Color(0xFF171717)
            drawLine(glassEdge, Offset(cx - cupW / 2f, cupTopY), Offset(cx - cupW / 2f, cupBotY), 4.dp.toPx(), StrokeCap.Round)
            drawLine(glassEdge, Offset(cx - cupW / 2f, cupBotY), Offset(cx + cupW / 2f, cupBotY), 4.dp.toPx(), StrokeCap.Round)
            drawLine(glassEdge, Offset(cx + cupW / 2f, cupBotY), Offset(cx + cupW / 2f, cupTopY), 4.dp.toPx(), StrokeCap.Round)

            drops.forEach { p ->
                drawCircle(Color(0xFF656565), radius = 6.dp.toPx(), center = Offset(p.x * size.width, p.y * size.height))
                drawCircle(Color(0xFFBEBEBE), radius = 3.dp.toPx(), center = Offset(p.x * size.width - 1.5.dp.toPx(), p.y * size.height - 1.5.dp.toPx()))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    if (!pouring && strokes.isNotEmpty()) {
                        strokes = strokes.dropLast(1)
                        controller.onPlaySound(GameSoundEffect.TAP)
                    }
                },
                enabled = !pouring && strokes.isNotEmpty() && !controller.isPaused,
                modifier = Modifier.weight(0.9f).height(48.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) { Text("Undo Line", maxLines = 1) }
            OutlinedButton(
                onClick = {
                    strokes = emptyList(); activeStroke = emptyList(); pouring = false
                    drops = emptyList(); capturedCount = 0; spawnedCount = 0
                },
                modifier = Modifier.weight(0.8f).height(48.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) { Text("Clear", maxLines = 1) }
            Button(
                onClick = { pouring = true; controller.onPlaySound(GameSoundEffect.SPLASH) },
                enabled = !pouring && !controller.isPaused,
                modifier = Modifier.weight(1.2f).height(48.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) { Text("Pour Flow", maxLines = 1) }
        }
    }
}

// ============================================================
// 8. FLOATING BALL MAZE (Axis-Separated Sliding + Hold Pad + 4 Layouts)
// ============================================================
@Composable
fun FloatingBallMazeGame(controller: GameController, physicsState: LiquidPhysicsState) {
    val palette = rememberGameThemePalette()
    var ballX by remember(controller.level, controller.restartToken) { mutableFloatStateOf(0.14f) }
    var ballY by remember(controller.level, controller.restartToken) { mutableFloatStateOf(0.14f) }
    var touchTiltX by remember(controller.level, controller.restartToken) { mutableFloatStateOf(0f) }
    var touchTiltY by remember(controller.level, controller.restartToken) { mutableFloatStateOf(0f) }
    var useSensors by remember { mutableStateOf(true) }
    var levelCleared by remember(controller.level, controller.restartToken) { mutableStateOf(false) }
    var tick by remember(controller.level, controller.restartToken) { mutableIntStateOf(0) }

    val walls = remember(controller.level) {
        when ((controller.level - 1) % 4) {
            0 -> listOf(
                Rect(0.0f, 0.28f, 0.68f, 0.34f),
                Rect(0.32f, 0.54f, 1.0f, 0.60f),
                Rect(0.0f, 0.76f, 0.62f, 0.82f)
            )
            1 -> listOf(
                Rect(0.28f, 0.0f, 0.34f, 0.65f),
                Rect(0.58f, 0.35f, 0.64f, 1.0f),
                Rect(0.0f, 0.80f, 0.42f, 0.86f)
            )
            2 -> listOf(
                Rect(0.0f, 0.25f, 0.55f, 0.31f),
                Rect(0.45f, 0.48f, 1.0f, 0.54f),
                Rect(0.22f, 0.70f, 0.78f, 0.76f)
            )
            else -> listOf(
                Rect(0.26f, 0.22f, 0.74f, 0.28f),
                Rect(0.0f, 0.48f, 0.44f, 0.54f),
                Rect(0.56f, 0.48f, 1.0f, 0.54f),
                Rect(0.26f, 0.74f, 0.74f, 0.80f)
            )
        }
    }
    val hazards = remember(controller.level) {
        when ((controller.level - 1) % 4) {
            0 -> listOf(Offset(0.78f, 0.22f), Offset(0.22f, 0.68f))
            1 -> listOf(Offset(0.16f, 0.56f), Offset(0.46f, 0.22f), Offset(0.80f, 0.52f))
            2 -> listOf(Offset(0.76f, 0.20f), Offset(0.20f, 0.44f), Offset(0.84f, 0.84f))
            else -> listOf(Offset(0.50f, 0.39f), Offset(0.18f, 0.66f), Offset(0.82f, 0.66f))
        }
    }
    val goalPos = remember(controller.level) {
        if ((controller.level - 1) % 4 == 2) Offset(0.16f, 0.88f) else Offset(0.84f, 0.88f)
    }

    val latestPhysics by rememberUpdatedState(physicsState)
    val latestMazePaused by rememberUpdatedState(controller.isPaused)

    LaunchedEffect(controller.isPaused) {
        if (controller.isPaused) {
            touchTiltX = 0f
            touchTiltY = 0f
        }
    }

    LaunchedEffect(controller.isPaused, controller.level, controller.restartToken, useSensors) {
        if (controller.isPaused) return@LaunchedEffect
        var vx = 0f
        var vy = 0f
        var lastNs = 0L
        while (!levelCleared) {
            withFrameNanos { ns ->
                if (controller.isPaused || levelCleared) {
                    lastNs = ns
                    return@withFrameNanos
                }
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.032f)
                lastNs = ns
                val (gx, gy) = SensorCoordinateMath.gravityVectorFromAngleRad(latestPhysics.gravityAngleRad)
                val ax = if (useSensors) (gx * 0.75f + touchTiltX) else touchTiltX
                val ay = if (useSensors) ((gy - 0.55f) * 0.75f + touchTiltY) else touchTiltY
                val res = FloatingMazePhysics.stepBall(ballX, ballY, vx, vy, ax, ay, dt, walls)
                val nx = res[0]
                val ny = res[1]
                vx = res[2]
                vy = res[3]
                ballX = nx
                ballY = ny
                tick++

                if (hazards.any { h -> hypot((nx - h.x).toDouble(), (ny - h.y).toDouble()) < 0.056 }) {
                    controller.onHaptic(GameHapticType.ERROR_BUZZ)
                    controller.onPlaySound(GameSoundEffect.FAIL)
                    ballX = 0.14f
                    ballY = 0.14f
                    vx = 0f
                    vy = 0f
                } else if (hypot((nx - goalPos.x).toDouble(), (ny - goalPos.y).toDouble()) < 0.072) {
                    levelCleared = true
                    val score = 350 + controller.level * 150
                    controller.onScoreUpdate(score)
                    controller.onPlaySound(GameSoundEffect.SUCCESS)
                    controller.onHaptic(GameHapticType.SUCCESS_PULSE)
                    controller.onComplete(
                        GameCompletionResult(score, controller.level, true, "Pearl floated cleanly into the vortex!", canAdvanceLevel = true)
                    )
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (useSensors) "Tilt, drag, or hold pads" else "Touch steering active",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            OutlinedButton(
                onClick = { useSensors = !useSensors },
                modifier = Modifier.height(42.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Text(if (useSensors) "Sensor + Touch" else "Touch Only")
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(if (palette.isDark) Color(0xFF151515).copy(alpha = 0.80f) else Color(0xFF262626))
                .border(
                    1.dp,
                    Color(0xFF9C9C9C).copy(alpha = if (palette.isDark) 0.28f else 0.36f),
                    RoundedCornerShape(22.dp)
                )
                .pointerInput(controller.level, controller.restartToken) {
                    detectDragGestures(
                        onDrag = { _, amount ->
                            if (latestMazePaused) return@detectDragGestures
                            touchTiltX = (touchTiltX + amount.x * 0.0045f).coerceIn(-0.9f, 0.9f)
                            touchTiltY = (touchTiltY + amount.y * 0.0045f).coerceIn(-0.9f, 0.9f)
                        },
                        onDragEnd = { touchTiltX = 0f; touchTiltY = 0f },
                        onDragCancel = { touchTiltX = 0f; touchTiltY = 0f }
                    )
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            walls.forEach { w ->
                drawRect(
                    Color.White.copy(alpha = 0.28f),
                    Offset(w.left * size.width, w.top * size.height),
                    Size((w.right - w.left) * size.width, (w.bottom - w.top) * size.height)
                )
            }
            hazards.forEach { h ->
                drawCircle(Color(0xFF797979).copy(alpha = 0.82f), 14.dp.toPx(), Offset(h.x * size.width, h.y * size.height))
                drawCircle(Color.White.copy(alpha = 0.55f), 14.dp.toPx(), Offset(h.x * size.width, h.y * size.height), style = Stroke(2.dp.toPx()))
            }
            drawCircle(Color(0xFF9D9D9D).copy(alpha = 0.35f), 22.dp.toPx(), Offset(goalPos.x * size.width, goalPos.y * size.height))
            drawCircle(Color(0xFF9D9D9D), 22.dp.toPx(), Offset(goalPos.x * size.width, goalPos.y * size.height), style = Stroke(3.dp.toPx()))
            val ballRadiusPx = 0.036f * size.width
            drawCircle(Color(0xFFC3C3C3), ballRadiusPx, Offset(ballX * size.width, ballY * size.height))
            drawCircle(Color.White, ballRadiusPx * 0.34f, Offset(ballX * size.width - ballRadiusPx * 0.25f, ballY * size.height - ballRadiusPx * 0.25f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "←" to (-0.75f to 0f),
                "↑" to (0f to -0.75f),
                "↓" to (0f to 0.75f),
                "→" to (0.75f to 0f)
            ).forEach { (lbl, vec) ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .pointerInput(lbl, controller.level, controller.restartToken) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                if (latestMazePaused) return@awaitEachGesture
                                touchTiltX = vec.first
                                touchTiltY = vec.second
                                controller.onHaptic(GameHapticType.LIGHT_TAP)
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    if (latestMazePaused || ev.changes.none { it.pressed }) break
                                }
                                touchTiltX = 0f
                                touchTiltY = 0f
                            }
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cellBgAlt,
                    border = BorderStroke(1.dp, palette.cellBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(lbl, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                    }
                }
            }
        }
    }
}

// ============================================================
// 9. BUBBLE ESCAPE (Coral Gates + Collectible Oxygen Pearls)
// ============================================================
private data class GateObstacle(val y: Float, val gapCenterX: Float, val gapWidth: Float)
private data class OxygenPearl(val x: Float, val y: Float)

@Composable
fun BubbleEscapeGame(controller: GameController, physicsState: LiquidPhysicsState) {
    val palette = rememberGameThemePalette()
    var bubbleX by remember(controller.restartToken) { mutableFloatStateOf(0.5f) }
    var targetX by remember(controller.restartToken) { mutableFloatStateOf(0.5f) }
    var gates by remember(controller.restartToken) {
        mutableStateOf(
            listOf(
                GateObstacle(-0.1f, 0.35f, 0.28f),
                GateObstacle(-0.48f, 0.70f, 0.28f),
                GateObstacle(-0.86f, 0.45f, 0.28f)
            )
        )
    }
    var pearls by remember(controller.restartToken) {
        mutableStateOf(listOf(OxygenPearl(0.70f, -0.29f), OxygenPearl(0.45f, -0.67f)))
    }
    var crashed by remember(controller.restartToken) { mutableStateOf(false) }
    var score by remember(controller.restartToken) { mutableIntStateOf(0) }
    var tick by remember(controller.restartToken) { mutableIntStateOf(0) }

    val latestPhysics by rememberUpdatedState(physicsState)
    val latestEscapePaused by rememberUpdatedState(controller.isPaused)

    LaunchedEffect(controller.isPaused, controller.restartToken, controller.difficulty) {
        if (controller.isPaused) return@LaunchedEffect
        val speed = when (controller.difficulty) {
            GameDifficulty.EASY -> 0.25f
            GameDifficulty.MEDIUM -> 0.33f
            GameDifficulty.HARD -> 0.42f
        }
        var lastNs = 0L
        while (!crashed) {
            withFrameNanos { ns ->
                if (controller.isPaused || crashed) {
                    lastNs = ns
                    return@withFrameNanos
                }
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.032f)
                lastNs = ns
                val (gx, _) = SensorCoordinateMath.gravityVectorFromAngleRad(latestPhysics.gravityAngleRad)
                val sensorPull = (gx * 0.45f).coerceIn(-0.4f, 0.4f)
                targetX = (targetX + sensorPull * dt).coerceIn(0.08f, 0.92f)
                bubbleX += (targetX - bubbleX) * 10f * dt

                val stepSpeed = speed + score * 0.00012f
                var hitWall = false
                val nextGates = gates.map { g ->
                    val ny = g.y + stepSpeed * dt
                    if (ny in 0.755f..0.805f && abs(bubbleX - g.gapCenterX) > (g.gapWidth / 2f - 0.018f)) {
                        hitWall = true
                    }
                    if (ny > 1.06f) {
                        score += 25
                        controller.onScoreUpdate(score)
                        controller.onPlaySound(GameSoundEffect.SPLASH)
                        GateObstacle(-0.08f, Random.nextFloat() * 0.58f + 0.21f, 0.26f)
                    } else g.copy(y = ny)
                }
                gates = nextGates

                val nextPearls = pearls.map { p ->
                    val ny = p.y + stepSpeed * dt
                    if (hypot((bubbleX - p.x).toDouble(), (0.78f - ny).toDouble()) < 0.075) {
                        score += 30
                        controller.onScoreUpdate(score)
                        controller.onPlaySound(GameSoundEffect.MERGE)
                        controller.onHaptic(GameHapticType.LIGHT_TAP)
                        OxygenPearl(Random.nextFloat() * 0.72f + 0.14f, -0.18f - Random.nextFloat() * 0.22f)
                    } else if (ny > 1.06f) {
                        OxygenPearl(Random.nextFloat() * 0.72f + 0.14f, -0.14f)
                    } else {
                        p.copy(y = ny)
                    }
                }
                pearls = nextPearls
                tick++
                if (hitWall) {
                    crashed = true
                    controller.onHaptic(GameHapticType.ERROR_BUZZ)
                    controller.onPlaySound(GameSoundEffect.FAIL)
                    controller.onComplete(
                        GameCompletionResult(score, 1, score >= 150, "Escaped with $score pts!")
                    )
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text(
            text = "Drag or tilt to weave through coral gates • Grab cyan pearls (+30)!",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .background(if (palette.isDark) Color(0xFF222222).copy(alpha = 0.78f) else Color(0xFF2F2F2F))
                .border(
                    1.dp,
                    Color(0xFFA0A0A0).copy(alpha = if (palette.isDark) 0.28f else 0.36f),
                    RoundedCornerShape(24.dp)
                )
                .pointerInput(controller.restartToken) {
                    detectDragGestures { change, _ ->
                        if (!latestEscapePaused) {
                            targetX = (change.position.x / size.width).coerceIn(0.08f, 0.92f)
                        }
                    }
                }
                .pointerInput(controller.restartToken) {
                    detectTapGestures { tap ->
                        if (!latestEscapePaused) {
                            targetX = (tap.x / size.width).coerceIn(0.08f, 0.92f)
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            gates.forEach { g ->
                val yPx = g.y * size.height
                val leftEnd = (g.gapCenterX - g.gapWidth / 2f).coerceAtLeast(0f) * size.width
                val rightStart = (g.gapCenterX + g.gapWidth / 2f).coerceAtMost(1f) * size.width
                drawLine(Color(0xFF9D9D9D), Offset(0f, yPx), Offset(leftEnd, yPx), 12.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFF9D9D9D), Offset(rightStart, yPx), Offset(size.width, yPx), 12.dp.toPx(), cap = StrokeCap.Round)
            }
            pearls.forEach { p ->
                val center = Offset(p.x * size.width, p.y * size.height)
                drawCircle(Color(0xFFC3C3C3).copy(alpha = 0.35f), 14.dp.toPx(), center)
                drawCircle(Color(0xFFC3C3C3), 9.dp.toPx(), center)
                drawCircle(Color.White, 3.dp.toPx(), Offset(center.x - 2.5.dp.toPx(), center.y - 2.5.dp.toPx()))
            }
            val bx = bubbleX * size.width
            val by = size.height * 0.78f
            drawCircle(Color(0xFFA1A1A1).copy(alpha = 0.45f), 18.dp.toPx(), Offset(bx, by))
            drawCircle(Color.White, 18.dp.toPx(), Offset(bx, by), style = Stroke(3.dp.toPx()))
        }
    }
}

// ============================================================
// 10. PERFECT POUR (Hold & Release Target Meniscus + Spout Stream)
// ============================================================
@Composable
fun PerfectPourGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    var isPouring by remember(controller.level, controller.restartToken) { mutableStateOf(false) }
    var fillLevel by remember(controller.level, controller.restartToken) { mutableFloatStateOf(0.06f) }
    var phaseRad by remember(controller.level, controller.restartToken) { mutableFloatStateOf(0f) }
    var settled by remember(controller.level, controller.restartToken) { mutableStateOf(false) }

    val targetCenter = remember(controller.level, controller.restartToken) {
        0.56f + ((controller.level * 17) % 24) / 100f
    }
    val tolerance = (0.095f - controller.level * 0.005f).coerceAtLeast(0.042f)
    val speed = (0.34f + controller.level * 0.025f).coerceAtMost(0.58f)

    val latestPaused by rememberUpdatedState(controller.isPaused)
    val latestSettled by rememberUpdatedState(settled)

    LaunchedEffect(controller.isPaused) {
        if (controller.isPaused) {
            isPouring = false
        }
    }

    fun finalizePour() {
        if (!isPouring || settled) return
        isPouring = false
        settled = true
        val err = abs(fillLevel - targetCenter)
        if (err <= tolerance) {
            val accuracy = ((1f - err / tolerance) * 100f).toInt().coerceIn(50, 100)
            val pts = accuracy * 5 + controller.level * 120
            controller.onScoreUpdate(pts)
            controller.onPlaySound(GameSoundEffect.SUCCESS)
            controller.onHaptic(GameHapticType.SUCCESS_PULSE)
            controller.onComplete(
                GameCompletionResult(pts, controller.level, true, "$accuracy% Perfect Pour!", canAdvanceLevel = true)
            )
        } else {
            val status = if (fillLevel < targetCenter) "Under-filled" else "Over-filled"
            controller.onPlaySound(GameSoundEffect.FAIL)
            controller.onHaptic(GameHapticType.ERROR_BUZZ)
            controller.onComplete(
                GameCompletionResult(80, controller.level, false, "$status at ${(fillLevel * 100).toInt()}% (Target ${(targetCenter * 100).toInt()}%)")
            )
        }
    }

    // Loop 3: exit this frame loop once the pour is settled. Keys include
    // settled so releasing the press (which settles) stops the loop instead
    // of waking the phone every frame behind the result screen.
    LaunchedEffect(isPouring, settled, controller.isPaused, controller.level, controller.restartToken) {
        if (controller.isPaused || settled) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (controller.isPaused) {
                    lastNs = ns
                    return@withFrameNanos
                }
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.032f)
                lastNs = ns
                phaseRad += dt * (if (isPouring) 8.5f else 2.6f)
                if (isPouring && !settled) {
                    fillLevel += speed * dt
                    if (fillLevel >= 1.02f) {
                        fillLevel = 1.02f
                        isPouring = false
                        settled = true
                        controller.onPlaySound(GameSoundEffect.FAIL)
                        controller.onHaptic(GameHapticType.ERROR_BUZZ)
                        controller.onComplete(
                            GameCompletionResult(50, controller.level, false, "Overflow! Released too late.")
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Hold POUR, release inside the gold zone!",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Fill: ${(fillLevel * 100).toInt().coerceAtMost(100)}% • Target: ${((targetCenter - tolerance) * 100).toInt()}%–${((targetCenter + tolerance) * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = palette.textSecondary
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth(0.66f)
                .weight(1f)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp, topStart = 12.dp, topEnd = 12.dp))
                    .background(if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFEEEEEE))
            ) {
                val bandTop = size.height * (1f - (targetCenter + tolerance))
                val bandBottom = size.height * (1f - (targetCenter - tolerance))
                drawRect(
                    color = Color(0xFFBFBFBF).copy(alpha = 0.26f),
                    topLeft = Offset(0f, bandTop),
                    size = Size(size.width, bandBottom - bandTop)
                )
                drawLine(Color(0xFFA7A7A7), Offset(0f, bandTop), Offset(size.width, bandTop), 3.dp.toPx())
                drawLine(Color(0xFFA7A7A7), Offset(0f, bandBottom), Offset(size.width, bandBottom), 3.dp.toPx())

                val topY = size.height * (1f - fillLevel.coerceIn(0f, 1f))
                // Spout & active pouring stream from top
                drawRoundRect(
                    color = if (palette.isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF535353),
                    topLeft = Offset(size.width * 0.43f, 0f),
                    size = Size(size.width * 0.14f, 10.dp.toPx())
                )
                if (isPouring) {
                    val streamW = (7.dp.toPx() + sin(phaseRad * 1.5f) * 1.5.dp.toPx()).coerceAtLeast(4f)
                    drawLine(
                        color = Color(0xFF9C9C9C).copy(alpha = 0.88f),
                        start = Offset(size.width * 0.5f, 10.dp.toPx()),
                        end = Offset(size.width * 0.5f, topY + 6f),
                        strokeWidth = streamW,
                        cap = StrokeCap.Round
                    )
                }

                // Sloshing liquid path
                val path = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, topY)
                    val amp = if (isPouring) 8.dp.toPx() else 2.5.dp.toPx()
                    for (i in 0..16) {
                        val px = size.width * (i / 16f)
                        val py = topY + sin(phaseRad + i * 0.45f) * amp
                        lineTo(px, py)
                    }
                    lineTo(size.width, size.height)
                    close()
                }
                val inBand = abs(fillLevel - targetCenter) <= tolerance
                drawPath(path, if (inBand) Color(0xFF808080).copy(alpha = 0.84f) else Color(0xFF808080).copy(alpha = 0.84f))

                // Subtle vertical glass sheen & graduated measurement ticks
                drawLine(
                    color = Color.White.copy(alpha = if (palette.isDark) 0.22f else 0.45f),
                    start = Offset(10.dp.toPx(), 18.dp.toPx()),
                    end = Offset(10.dp.toPx(), size.height - 24.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                for (m in 2..8 step 2) {
                    val tickY = size.height * (1f - m / 10f)
                    drawLine(
                        color = Color.White.copy(alpha = if (palette.isDark) 0.28f else 0.48f),
                        start = Offset(size.width - 18.dp.toPx(), tickY),
                        end = Offset(size.width - 6.dp.toPx(), tickY),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Glass rim outline
                drawLine(palette.cellBorder, Offset(0f, 0f), Offset(0f, size.height), 3.dp.toPx())
                drawLine(palette.cellBorder, Offset(size.width, 0f), Offset(size.width, size.height), 3.dp.toPx())
                drawLine(palette.cellBorder, Offset(0f, size.height), Offset(size.width, size.height), 4.dp.toPx())
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .testTag("perfect_pour_hold_btn")
                .clip(RoundedCornerShape(20.dp))
                .pointerInput(controller.level, controller.restartToken) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        if (latestSettled || latestPaused) return@awaitEachGesture
                        isPouring = true
                        controller.onPlaySound(GameSoundEffect.SPLASH)
                        controller.onHaptic(GameHapticType.LIGHT_TAP)
                        while (true) {
                            val ev = awaitPointerEvent()
                            if (ev.changes.none { it.pressed }) {
                                finalizePour()
                                break
                            }
                        }
                    }
                },
            shape = RoundedCornerShape(20.dp),
            color = if (isPouring) Color(0xFF656565) else Color(0xFF808080),
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = when {
                        settled -> "ROUND COMPLETE"
                        isPouring -> "POURING... RELEASE IN GOLD!"
                        else -> "PRESS & HOLD TO POUR"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
    }
}
