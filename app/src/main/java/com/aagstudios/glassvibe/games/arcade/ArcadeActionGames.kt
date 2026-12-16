package com.aagstudios.glassvibe.games.arcade

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aagstudios.glassvibe.games.GameCompletionResult
import com.aagstudios.glassvibe.games.GameController
import com.aagstudios.glassvibe.games.GameDifficulty
import com.aagstudios.glassvibe.games.GameHapticType
import com.aagstudios.glassvibe.games.GameSoundEffect
import com.aagstudios.glassvibe.games.rememberGameThemePalette
import com.aagstudios.glassvibe.ui.components.tabular
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// ============================================================
// PURE KOTLIN ENGINE FOR PIPE CONNECT (JVM Testable)
// Bitmasks: TOP=1, RIGHT=2, BOTTOM=4, LEFT=8
// ============================================================
enum class PipeShape(val baseMask: Int) {
    STRAIGHT(1 or 4),   // Top + Bottom
    CORNER(1 or 2),     // Top + Right
    TEE(1 or 2 or 4),   // Top + Right + Bottom
    CROSS(15)           // All 4
}

data class PipeCell(
    val shape: PipeShape,
    val rotationSteps: Int = 0
) {
    fun mask(): Int {
        var m = shape.baseMask
        repeat(rotationSteps % 4) {
            var rotated = 0
            if ((m and 1) != 0) rotated = rotated or 2
            if ((m and 2) != 0) rotated = rotated or 4
            if ((m and 4) != 0) rotated = rotated or 8
            if ((m and 8) != 0) rotated = rotated or 1
            m = rotated
        }
        return m
    }

    fun rotated(): PipeCell = copy(rotationSteps = (rotationSteps + 1) % 4)
}

object PipeConnectEngine {
    const val TOP = 1
    const val RIGHT = 2
    const val BOTTOM = 4
    const val LEFT = 8

    fun generatePuzzle(size: Int, random: Random = Random.Default): List<PipeCell> {
        // Carve guaranteed path from (0,0) to (size-1,size-1) using right/down random walk
        val path = mutableListOf(0 to 0)
        var r = 0
        var c = 0
        while (r < size - 1 || c < size - 1) {
            val goRight = when {
                c == size - 1 -> false
                r == size - 1 -> true
                else -> random.nextBoolean()
            }
            if (goRight) c++ else r++
            path.add(r to c)
        }
        val pathMask = MutableList(size * size) { 0 }
        // Source enters top-left from LEFT, drain exits bottom-right to RIGHT
        pathMask[0] = pathMask[0] or LEFT
        pathMask[size * size - 1] = pathMask[size * size - 1] or RIGHT
        for (i in 0 until path.size - 1) {
            val (r1, c1) = path[i]
            val (r2, c2) = path[i + 1]
            if (r2 == r1 && c2 == c1 + 1) {
                pathMask[r1 * size + c1] = pathMask[r1 * size + c1] or RIGHT
                pathMask[r2 * size + c2] = pathMask[r2 * size + c2] or LEFT
            } else if (r2 == r1 + 1 && c2 == c1) {
                pathMask[r1 * size + c1] = pathMask[r1 * size + c1] or BOTTOM
                pathMask[r2 * size + c2] = pathMask[r2 * size + c2] or TOP
            }
        }
        val cells = (0 until size * size).map { idx ->
            val req = pathMask[idx]
            val shape = when {
                req == 0 -> listOf(PipeShape.STRAIGHT, PipeShape.CORNER, PipeShape.TEE).random(random)
                req == (TOP or BOTTOM) || req == (LEFT or RIGHT) -> PipeShape.STRAIGHT
                req.countOneBits() == 2 -> PipeShape.CORNER
                else -> PipeShape.TEE
            }
            // Scramble rotation while guaranteeing it's solvable by rotating back
            val initialRot = if (req != 0) random.nextInt(1, 4) else random.nextInt(0, 4)
            PipeCell(shape, initialRot)
        }.toMutableList()
        if (isSolved(cells, size)) {
            val idxToScramble = pathMask.indexOfFirst { it != 0 }.coerceAtLeast(0)
            cells[idxToScramble] = cells[idxToScramble].rotated()
        }
        return cells.toList()
    }

    fun computeConnectedFromSource(cells: List<PipeCell>, size: Int): Set<Int> {
        if ((cells[0].mask() and LEFT) == 0) return emptySet()
        val visited = mutableSetOf<Int>()
        val queue = ArrayDeque<Int>()
        visited.add(0)
        queue.add(0)
        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val mask = cells[idx].mask()
            val r = idx / size
            val c = idx % size
            val dirs = listOf(
                Triple(TOP, BOTTOM, r - 1 to c),
                Triple(RIGHT, LEFT, r to c + 1),
                Triple(BOTTOM, TOP, r + 1 to c),
                Triple(LEFT, RIGHT, r to c - 1)
            )
            for ((outBit, inBit, nextPos) in dirs) {
                if ((mask and outBit) == 0) continue
                val (nr, nc) = nextPos
                if (nr in 0 until size && nc in 0 until size) {
                    val ni = nr * size + nc
                    if (!visited.contains(ni) && (cells[ni].mask() and inBit) != 0) {
                        visited.add(ni)
                        queue.add(ni)
                    }
                }
            }
        }
        return visited
    }

    fun isSolved(cells: List<PipeCell>, size: Int): Boolean {
        val connected = computeConnectedFromSource(cells, size)
        val endIdx = size * size - 1
        return connected.contains(endIdx) && (cells[endIdx].mask() and RIGHT) != 0
    }
}

// ============================================================
// 9. REACTION TEST (5 rounds, true touch-down millisecond accuracy)
// ============================================================
private enum class ReactionPhase { IDLE, WAITING, READY, TOO_SOON, ROUND_DONE }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReactionTestGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    var phase by remember(controller.restartToken) { mutableStateOf(ReactionPhase.IDLE) }
    var round by remember(controller.restartToken) { mutableIntStateOf(1) }
    var resultsMs by remember(controller.restartToken) { mutableStateOf<List<Long>>(emptyList()) }
    var goTimestampNs by remember { mutableLongStateOf(0L) }
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(phase, round, controller.isPaused, controller.restartToken) {
        if (phase == ReactionPhase.WAITING && !controller.isPaused) {
            delay(Random.nextLong(1250L, 3300L))
            if (!controller.isPaused && phase == ReactionPhase.WAITING) {
                goTimestampNs = System.nanoTime()
                phase = ReactionPhase.READY
                controller.onPlaySound(GameSoundEffect.SPLASH)
            }
        }
    }

    val panelColor by animateColorAsState(
        targetValue = when (phase) {
            ReactionPhase.IDLE -> Color(0xFF8B5CF6).copy(alpha = if (palette.isDark) 0.28f else 0.86f)
            ReactionPhase.WAITING -> Color(0xFFFBBF24).copy(alpha = if (palette.isDark) 0.42f else 0.88f)
            ReactionPhase.READY -> Color(0xFF34D399).copy(alpha = if (palette.isDark) 0.62f else 0.92f)
            ReactionPhase.TOO_SOON -> Color(0xFFFB7185).copy(alpha = if (palette.isDark) 0.46f else 0.90f)
            ReactionPhase.ROUND_DONE -> Color(0xFF60A5FA).copy(alpha = if (palette.isDark) 0.34f else 0.86f)
        },
        label = "reaction_panel_color"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "reaction_press_scale"
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Round $round / 5 • Best: ${resultsMs.minOrNull()?.let { "${it}ms" } ?: "--"}",
            style = MaterialTheme.typography.titleMedium.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 14.dp)
                .scale(scale)
                .pointerInput(controller.restartToken) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        if (!controller.isPaused) {
                            when (phase) {
                                ReactionPhase.IDLE, ReactionPhase.TOO_SOON, ReactionPhase.ROUND_DONE -> {
                                    phase = ReactionPhase.WAITING
                                    controller.onHaptic(GameHapticType.LIGHT_TAP)
                                }
                                ReactionPhase.WAITING -> {
                                    phase = ReactionPhase.TOO_SOON
                                    controller.onPlaySound(GameSoundEffect.FAIL)
                                    controller.onHaptic(GameHapticType.ERROR_BUZZ)
                                }
                                ReactionPhase.READY -> {
                                    val elapsedMs = ((System.nanoTime() - goTimestampNs) / 1_000_000L).coerceAtLeast(1L)
                                    val updated = resultsMs + elapsedMs
                                    resultsMs = updated
                                    val avg = updated.average().toInt()
                                    val score = (1000 - avg).coerceAtLeast(50)
                                    controller.onScoreUpdate(score)
                                    controller.onPlaySound(GameSoundEffect.SUCCESS)
                                    controller.onHaptic(GameHapticType.SUCCESS_PULSE)
                                    if (updated.size >= 5) {
                                        phase = ReactionPhase.ROUND_DONE
                                        controller.onComplete(
                                            GameCompletionResult(score, 1, true, "Average reflex: ${avg}ms!")
                                        )
                                    } else {
                                        round = updated.size + 1
                                        phase = ReactionPhase.ROUND_DONE
                                    }
                                }
                            }
                        }
                        while (true) {
                            val ev = awaitPointerEvent()
                            if (ev.changes.none { it.pressed }) break
                        }
                        isPressed = false
                    }
                },
            shape = RoundedCornerShape(28.dp),
            color = panelColor,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.42f))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = when (phase) {
                        ReactionPhase.IDLE -> "TAP TO START"
                        ReactionPhase.WAITING -> "WAIT FOR GREEN..."
                        ReactionPhase.READY -> "TAP NOW!"
                        ReactionPhase.TOO_SOON -> "TOO SOON!"
                        ReactionPhase.ROUND_DONE -> "${resultsMs.lastOrNull() ?: 0} ms"
                    },
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when (phase) {
                        ReactionPhase.ROUND_DONE -> "Touch immediately on Round $round when green"
                        ReactionPhase.TOO_SOON -> "Hold off until green! Tap to retry Round $round"
                        ReactionPhase.WAITING -> "Keep your thumb poised — triggers on press"
                        ReactionPhase.READY -> "GO! GO! GO!"
                        ReactionPhase.IDLE -> "Measures exact touch-down reflex across 5 rounds"
                    },
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (i in 0 until 5) {
                val ms = resultsMs.getOrNull(i)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (ms != null) Color(0xFF38BDF8).copy(alpha = 0.20f) else palette.cellBg,
                    border = BorderStroke(1.dp, if (ms != null) Color(0xFF38BDF8) else palette.cellBorder)
                ) {
                    Text(
                        text = if (ms != null) "R${i + 1}: ${ms}ms" else "R${i + 1}: --",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

// ============================================================
// 10. COLOR MATCH (Stroop Speed Challenge with Difficulty & Flash Feedback)
// ============================================================
private data class StroopColor(val label: String, val darkInk: Color, val lightInk: Color)

@Composable
fun ColorMatchGame(controller: GameController) {
    val themePalette = rememberGameThemePalette()
    val colorPool = remember(controller.difficulty) {
        val base = listOf(
            StroopColor("CYAN", Color(0xFF38BDF8), Color(0xFF0EA5E9)),
            StroopColor("ROSE", Color(0xFFFB7185), Color(0xFFE11D48)),
            StroopColor("AMBER", Color(0xFFFBBF24), Color(0xFFD97706)),
            StroopColor("MINT", Color(0xFF34D399), Color(0xFF10B981)),
            StroopColor("VIOLET", Color(0xFFA78BFA), Color(0xFF7C3AED)),
            StroopColor("ORANGE", Color(0xFFFB923C), Color(0xFFEA580C))
        )
        when (controller.difficulty) {
            GameDifficulty.EASY -> base.take(4)
            GameDifficulty.MEDIUM -> base.take(5)
            GameDifficulty.HARD -> base
        }
    }
    val initialSeconds = when (controller.difficulty) {
        GameDifficulty.EASY -> 45
        GameDifficulty.MEDIUM -> 40
        GameDifficulty.HARD -> 30
    }
    val winThreshold = when (controller.difficulty) {
        GameDifficulty.EASY -> 240
        GameDifficulty.MEDIUM -> 300
        GameDifficulty.HARD -> 380
    }

    var timeLeft by remember(controller.restartToken, controller.difficulty) { mutableIntStateOf(initialSeconds) }
    var score by remember(controller.restartToken, controller.difficulty) { mutableIntStateOf(0) }
    var streak by remember(controller.restartToken, controller.difficulty) { mutableIntStateOf(0) }
    var wordChoice by remember(controller.restartToken, controller.difficulty) { mutableStateOf(colorPool[0]) }
    var inkChoice by remember(controller.restartToken, controller.difficulty) { mutableStateOf(colorPool[0]) }
    var feedbackState by remember(controller.restartToken) { mutableIntStateOf(0) } // 0 neutral, 1 hit, -1 miss
    var feedbackSeq by remember(controller.restartToken) { mutableIntStateOf(0) }

    fun nextPrompt() {
        wordChoice = colorPool.random()
        inkChoice = if (Random.nextFloat() < 0.48f) {
            wordChoice
        } else {
            colorPool.filter { it.label != wordChoice.label }.random()
        }
    }

    LaunchedEffect(controller.restartToken, controller.difficulty) {
        nextPrompt()
    }

    LaunchedEffect(feedbackSeq) {
        if (feedbackSeq > 0) {
            delay(220L)
            feedbackState = 0
        }
    }

    LaunchedEffect(timeLeft, controller.isPaused, controller.restartToken, controller.difficulty) {
        if (!controller.isPaused && timeLeft > 0) {
            delay(1000L)
            timeLeft--
            if (timeLeft == 0) {
                controller.onComplete(
                    GameCompletionResult(
                        score,
                        1,
                        score >= winThreshold,
                        "${initialSeconds}s sprint finished with $score pts!"
                    )
                )
            }
        }
    }

    fun submitAnswer(userSaysMatch: Boolean) {
        if (controller.isPaused || timeLeft <= 0) return
        val actuallyMatches = wordChoice.label == inkChoice.label
        if (userSaysMatch == actuallyMatches) {
            streak++
            score += 30 + streak * 10
            feedbackState = 1
            controller.onScoreUpdate(score)
            controller.onPlaySound(GameSoundEffect.MERGE)
            controller.onHaptic(GameHapticType.LIGHT_TAP)
        } else {
            streak = 0
            score = (score - 15).coerceAtLeast(0)
            feedbackState = -1
            controller.onScoreUpdate(score)
            controller.onPlaySound(GameSoundEffect.FAIL)
            controller.onHaptic(GameHapticType.ERROR_BUZZ)
        }
        feedbackSeq++
        nextPrompt()
    }

    val cardBorderColor by animateColorAsState(
        targetValue = when (feedbackState) {
            1 -> Color(0xFF34D399)
            -1 -> Color(0xFFFB7185)
            else -> themePalette.cellBorder
        },
        label = "colormatch_border"
    )
    val cardBgColor by animateColorAsState(
        targetValue = when (feedbackState) {
            1 -> Color(0xFF34D399).copy(alpha = if (themePalette.isDark) 0.16f else 0.14f)
            -1 -> Color(0xFFFB7185).copy(alpha = if (themePalette.isDark) 0.18f else 0.14f)
            else -> themePalette.boardBg
        },
        label = "colormatch_bg"
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Time: ${timeLeft}s",
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontWeight = FontWeight.Bold,
                color = if (timeLeft <= 6) Color(0xFFFB7185) else themePalette.textPrimary
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = themePalette.cellBg,
                border = BorderStroke(1.dp, themePalette.cellBorder)
            ) {
                Text(
                    text = "Streak ×$streak • Goal $winThreshold",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = themePalette.textPrimary
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cardBgColor,
            border = BorderStroke(2.dp, cardBorderColor),
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Does WORD match INK COLOR?",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = themePalette.textSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = wordChoice.label,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (themePalette.isDark) inkChoice.darkInk else inkChoice.lightInk
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = when (feedbackState) {
                        1 -> "+${30 + streak * 10} pts!"
                        -1 -> "Wrong match (-15)"
                        else -> "${colorPool.size} ink colors active"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = when (feedbackState) {
                        1 -> Color(0xFF34D399)
                        -1 -> Color(0xFFFB7185)
                        else -> themePalette.textSecondary
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { submitAnswer(false) },
                modifier = Modifier.weight(1f).height(60.dp).testTag("colormatch_no_btn"),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF8B5CF6),
                    contentColor = Color.White
                )
            ) {
                Text("NO (Mismatch)", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { submitAnswer(true) },
                modifier = Modifier.weight(1f).height(60.dp).testTag("colormatch_yes_btn"),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC084FC),
                    contentColor = Color.White
                )
            ) {
                Text("YES (Match)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================
// 11. BUBBLE POP (Instant Touch-Down, Clock Spheres & Pop Bursts)
// ============================================================
private enum class BubbleKind { NORMAL, GOLDEN, CLOCK }

private data class PopBubble(
    val id: Int,
    var x: Float,
    var y: Float,
    val radius: Float,
    val speed: Float,
    val color: Color,
    val kind: BubbleKind
)

private data class PopBurst(
    val id: Int,
    val x: Float,
    val y: Float,
    val color: Color,
    val life: Float // 1f down to 0f
)

@Composable
fun BubblePopGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    var timeLeft by remember(controller.restartToken) { mutableIntStateOf(35) }
    var score by remember(controller.restartToken) { mutableIntStateOf(0) }
    var combo by remember(controller.restartToken) { mutableIntStateOf(0) }
    var bubbles by remember(controller.restartToken) { mutableStateOf<List<PopBubble>>(emptyList()) }
    var bursts by remember(controller.restartToken) { mutableStateOf<List<PopBurst>>(emptyList()) }
    var lastEventBanner by remember(controller.restartToken) { mutableStateOf("Tap orbs • Gold = +50 • Clock = +3s") }
    var frameTick by remember(controller.restartToken) { mutableIntStateOf(0) }
    var nextId by remember(controller.restartToken) { mutableIntStateOf(1) }

    val latestPaused by rememberUpdatedState(controller.isPaused)
    val latestTimeLeft by rememberUpdatedState(timeLeft)

    LaunchedEffect(timeLeft, controller.isPaused, controller.restartToken) {
        if (!controller.isPaused && timeLeft > 0) {
            delay(1000L)
            timeLeft--
            if (timeLeft == 0) {
                controller.onComplete(
                    GameCompletionResult(score, 1, score >= 220, "Popped into $score pts!")
                )
            }
        }
    }

    LaunchedEffect(controller.isPaused, controller.restartToken, controller.difficulty) {
        if (controller.isPaused) return@LaunchedEffect
        val speedScale = when (controller.difficulty) {
            GameDifficulty.EASY -> 0.72f
            GameDifficulty.MEDIUM -> 1.0f
            GameDifficulty.HARD -> 1.32f
        }
        val targetCount = when (controller.difficulty) {
            GameDifficulty.EASY -> 8
            GameDifficulty.MEDIUM -> 9
            GameDifficulty.HARD -> 11
        }
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (controller.isPaused || timeLeft <= 0) {
                    lastNs = ns
                    return@withFrameNanos
                }
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.04f)
                lastNs = ns
                val moved = bubbles.map { b ->
                    b.copy(y = b.y - b.speed * speedScale * dt)
                }.filter { it.y > -0.12f }.toMutableList()
                while (moved.size < targetCount) {
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.09f -> BubbleKind.CLOCK
                        roll < 0.25f -> BubbleKind.GOLDEN
                        else -> BubbleKind.NORMAL
                    }
                    val colors = listOf(Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFFBBF24), Color(0xFFFB7185))
                    val rad = when (kind) {
                        BubbleKind.GOLDEN -> 0.068f
                        BubbleKind.CLOCK -> 0.072f
                        BubbleKind.NORMAL -> Random.nextFloat() * 0.030f + 0.070f
                    }
                    moved.add(
                        PopBubble(
                            id = nextId++,
                            x = Random.nextFloat() * (1f - 2f * (rad + 0.04f)) + (rad + 0.04f),
                            y = 1.06f + Random.nextFloat() * 0.20f,
                            radius = rad,
                            speed = Random.nextFloat() * 0.16f + 0.20f,
                            color = when (kind) {
                                BubbleKind.GOLDEN -> Color(0xFFFBBF24)
                                BubbleKind.CLOCK -> Color(0xFF38BDF8)
                                BubbleKind.NORMAL -> colors.random()
                            },
                            kind = kind
                        )
                    )
                }
                bubbles = moved
                bursts = bursts.mapNotNull { burst ->
                    val nextLife = burst.life - dt * 2.8f
                    if (nextLife > 0f) burst.copy(life = nextLife) else null
                }
                frameTick++
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Time: ${timeLeft}s",
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontWeight = FontWeight.Bold,
                color = if (timeLeft <= 6) Color(0xFFFB7185) else palette.textPrimary
            )
            Text(
                text = "Combo: ×$combo",
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = if (combo >= 3) Color(0xFFFBBF24) else palette.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = lastEventBanner,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(if (palette.isDark) Color(0xFF171126).copy(alpha = 0.78f) else Color(0xFFF1ECFA))
                .border(
                    1.dp,
                    if (palette.isDark) Color.White.copy(alpha = 0.20f) else Color(0xFF8B5CF6).copy(alpha = 0.24f),
                    RoundedCornerShape(22.dp)
                )
                .pointerInput(controller.restartToken) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        if (!latestPaused && latestTimeLeft > 0) {
                            val tap = down.position
                            // Pop topmost (last drawn) matching bubble with generous hitbox
                            val hit = bubbles.lastOrNull { b ->
                                val rPx = b.radius * size.width
                                hypot((tap.x - b.x * size.width).toDouble(), (tap.y - b.y * size.height).toDouble()) <= rPx * 1.32
                            }
                            if (hit != null) {
                                bubbles = bubbles.filterNot { it.id == hit.id }
                                bursts = (bursts + PopBurst(hit.id, hit.x, hit.y, hit.color, 1f)).takeLast(16)
                                combo++
                                when (hit.kind) {
                                    BubbleKind.GOLDEN -> {
                                        val pts = 50 + minOf(combo, 10) * 4
                                        score += pts
                                        lastEventBanner = "Gold Orb! +$pts pts (×$combo)"
                                        controller.onPlaySound(GameSoundEffect.MERGE)
                                        controller.onHaptic(GameHapticType.MEDIUM_IMPACT)
                                    }
                                    BubbleKind.CLOCK -> {
                                        timeLeft += 3
                                        score += 20
                                        lastEventBanner = "Clock Sphere! +3s & +20 pts"
                                        controller.onPlaySound(GameSoundEffect.SUCCESS)
                                        controller.onHaptic(GameHapticType.SUCCESS_PULSE)
                                    }
                                    BubbleKind.NORMAL -> {
                                        val pts = 15 + minOf(combo, 10) * 3
                                        score += pts
                                        lastEventBanner = "+$pts pts (×$combo)"
                                        controller.onPlaySound(GameSoundEffect.SPLASH)
                                        controller.onHaptic(GameHapticType.LIGHT_TAP)
                                    }
                                }
                                controller.onScoreUpdate(score)
                            } else {
                                // Only break combo on clear empty-water tap
                                bursts = (bursts + PopBurst(-Random.nextInt(1, 99999), tap.x / size.width, tap.y / size.height, Color(0xFFA78BFA), 0.7f)).takeLast(16)
                                if (combo > 0) {
                                    combo = 0
                                    lastEventBanner = "Missed! Combo reset"
                                }
                            }
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick
            bubbles.forEach { b ->
                val center = Offset(b.x * size.width, b.y * size.height)
                val r = b.radius * size.width
                drawCircle(color = b.color.copy(alpha = if (palette.isDark) 0.42f else 0.56f), radius = r, center = center)
                drawCircle(
                    color = if (palette.isDark) Color.White.copy(alpha = 0.78f) else b.color.copy(alpha = 0.95f),
                    radius = r,
                    center = center,
                    style = Stroke(if (b.kind == BubbleKind.NORMAL) 2.5f else 4f)
                )
                drawCircle(color = Color.White.copy(alpha = 0.75f), radius = r * 0.22f, center = Offset(center.x - r * 0.34f, center.y - r * 0.34f))
                if (b.kind == BubbleKind.CLOCK) {
                    // Draw crisp clock hands inside clock sphere
                    drawLine(Color.White, center, Offset(center.x, center.y - r * 0.48f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color.White, center, Offset(center.x + r * 0.36f, center.y), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                } else if (b.kind == BubbleKind.GOLDEN) {
                    drawCircle(Color.White.copy(alpha = 0.45f), radius = r * 0.55f, center = center, style = Stroke(2f))
                }
            }
            bursts.forEach { burst ->
                val center = Offset(burst.x * size.width, burst.y * size.height)
                val progress = 1f - burst.life
                val ringRadius = (18.dp.toPx() + progress * 34.dp.toPx())
                drawCircle(
                    color = burst.color.copy(alpha = burst.life.coerceIn(0f, 1f)),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(3.dp.toPx())
                )
                for (i in 0 until 6) {
                    val ang = (i / 6f) * (Math.PI * 2f).toFloat()
                    val dist = 10.dp.toPx() + progress * 26.dp.toPx()
                    drawCircle(
                        color = burst.color.copy(alpha = burst.life.coerceIn(0f, 1f)),
                        radius = 3.dp.toPx(),
                        center = Offset(center.x + cos(ang) * dist, center.y + sin(ang) * dist)
                    )
                }
            }
        }
    }
}

// ============================================================
// 12. PIPE CONNECT (Smooth 90deg Rotation + IN/OUT Conduits + 4x4/5x5/6x6)
// ============================================================
@Composable
fun PipeConnectGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    val size = when (controller.difficulty) {
        GameDifficulty.EASY -> 4
        GameDifficulty.MEDIUM -> 5
        GameDifficulty.HARD -> 6
    }
    var cells by remember(controller.restartToken, controller.level, size) {
        mutableStateOf(PipeConnectEngine.generatePuzzle(size))
    }
    var visualSpins by remember(controller.restartToken, controller.level, size) {
        mutableStateOf(cells.map { it.rotationSteps })
    }
    var moves by remember(controller.restartToken, controller.level, size) { mutableIntStateOf(0) }
    val connected = remember(cells, size) { PipeConnectEngine.computeConnectedFromSource(cells, size) }
    val solved = remember(cells, size) { PipeConnectEngine.isSolved(cells, size) }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("IN ➔ Top-Left", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
            Text("Moves: $moves", fontWeight = FontWeight.SemiBold, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium.tabular())
            Text("Bottom-Right ➔ OUT", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(palette.boardBg)
                .border(1.dp, palette.cellBorder, RoundedCornerShape(22.dp))
                .padding(8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until size) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (c in 0 until size) {
                            val idx = r * size + c
                            val cell = cells[idx]
                            val spinCount = visualSpins.getOrElse(idx) { cell.rotationSteps }
                            val animatedDeg by animateFloatAsState(
                                targetValue = spinCount * 90f,
                                animationSpec = tween(durationMillis = 150),
                                label = "pipe_spin_$idx"
                            )
                            val hasWater = connected.contains(idx)
                            val pipeColor = when {
                                solved && hasWater -> Color(0xFF34D399)
                                hasWater -> Color(0xFF34D399)
                                else -> if (palette.isDark) Color.White.copy(alpha = 0.56f) else Color(0xFF535353)
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .testTag("pipe_cell_${r}_$c")
                                    .clickable(enabled = !controller.isPaused && !solved) {
                                        val next = cells.toMutableList().also { it[idx] = cell.rotated() }
                                        cells = next
                                        visualSpins = visualSpins.toMutableList().also { it[idx] = spinCount + 1 }
                                        moves++
                                        controller.onPlaySound(GameSoundEffect.TAP)
                                        controller.onHaptic(GameHapticType.LIGHT_TAP)
                                        if (PipeConnectEngine.isSolved(next, size)) {
                                            val pts = (size * 180 - moves * 6).coerceAtLeast(150) + controller.level * 50
                                            controller.onScoreUpdate(pts)
                                            controller.onPlaySound(GameSoundEffect.SUCCESS)
                                            controller.onHaptic(GameHapticType.SUCCESS_PULSE)
                                            controller.onComplete(
                                                GameCompletionResult(pts, controller.level, true, "Flow connected in $moves taps!", canAdvanceLevel = true)
                                            )
                                        }
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = if (hasWater) Color(0xFF34D399).copy(alpha = if (palette.isDark) 0.18f else 0.16f) else palette.cellBg,
                                border = BorderStroke(
                                    width = if (r == 0 && c == 0 || r == size - 1 && c == size - 1) 1.8.dp else 1.dp,
                                    color = when {
                                        r == 0 && c == 0 -> Color(0xFF38BDF8)
                                        r == size - 1 && c == size - 1 -> Color(0xFF38BDF8)
                                        hasWater -> Color(0xFF34D399).copy(alpha = 0.65f)
                                        else -> palette.cellBorder
                                    }
                                )
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val mid = Offset(this.size.width / 2f, this.size.height / 2f)
                                    val strokeW = this.size.minDimension * 0.24f
                                    // Edge IN/OUT marker stubs on source and drain cells
                                    if (r == 0 && c == 0) {
                                        drawLine(Color(0xFF38BDF8), Offset(0f, mid.y), Offset(strokeW * 0.65f, mid.y), strokeW * 0.85f, cap = StrokeCap.Round)
                                    }
                                    if (r == size - 1 && c == size - 1) {
                                        drawLine(Color(0xFF38BDF8), Offset(this.size.width - strokeW * 0.65f, mid.y), Offset(this.size.width, mid.y), strokeW * 0.85f, cap = StrokeCap.Round)
                                    }
                                    rotate(degrees = animatedDeg, pivot = mid) {
                                        val baseMask = cell.shape.baseMask
                                        if ((baseMask and PipeConnectEngine.TOP) != 0) {
                                            drawLine(pipeColor, mid, Offset(mid.x, 0f), strokeW, cap = StrokeCap.Round)
                                        }
                                        if ((baseMask and PipeConnectEngine.RIGHT) != 0) {
                                            drawLine(pipeColor, mid, Offset(this.size.width, mid.y), strokeW, cap = StrokeCap.Round)
                                        }
                                        if ((baseMask and PipeConnectEngine.BOTTOM) != 0) {
                                            drawLine(pipeColor, mid, Offset(mid.x, this.size.height), strokeW, cap = StrokeCap.Round)
                                        }
                                        if ((baseMask and PipeConnectEngine.LEFT) != 0) {
                                            drawLine(pipeColor, mid, Offset(0f, mid.y), strokeW, cap = StrokeCap.Round)
                                        }
                                        drawCircle(pipeColor, radius = strokeW * 0.48f, center = mid)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "Tap any tile to rotate 90° • Link top-left Intake to bottom-right Drain",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
    }
}
