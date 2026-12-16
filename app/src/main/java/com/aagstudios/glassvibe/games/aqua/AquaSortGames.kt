package com.aagstudios.glassvibe.games.aqua

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aagstudios.glassvibe.games.GameCompletionResult
import com.aagstudios.glassvibe.games.GameController
import com.aagstudios.glassvibe.games.GameDifficulty
import com.aagstudios.glassvibe.games.GameHapticType
import com.aagstudios.glassvibe.games.GameSoundEffect
import com.aagstudios.glassvibe.games.rememberGameThemePalette
import com.aagstudios.glassvibe.ui.components.tabular
import kotlin.math.abs
import kotlin.random.Random

// ============================================================
// PURE KOTLIN ENGINES (JVM Testable)
// ============================================================
object WaterSortEngine {
    const val TUBE_CAPACITY = 4

    fun generateLevel(level: Int, random: Random = Random(level * 1337L + 7)): List<List<Int>> {
        val colorCount = (3 + ((level - 1) / 2)).coerceIn(3, 6)
        val totalTubes = colorCount + 2
        val pool = (0 until colorCount).flatMap { c -> List(TUBE_CAPACITY) { c } }.toMutableList()
        var tubes: List<List<Int>>
        var attempts = 0
        do {
            pool.shuffle(random)
            tubes = (0 until colorCount).map { i ->
                pool.subList(i * TUBE_CAPACITY, (i + 1) * TUBE_CAPACITY).toList()
            } + listOf(emptyList(), emptyList())
            attempts++
        } while (isSolved(tubes) && attempts < 10)
        return if (tubes.size == totalTubes) tubes else tubes
    }

    fun canPour(tubes: List<List<Int>>, fromIdx: Int, toIdx: Int): Boolean {
        if (fromIdx == toIdx || fromIdx !in tubes.indices || toIdx !in tubes.indices) return false
        val src = tubes[fromIdx]
        val dst = tubes[toIdx]
        if (src.isEmpty() || dst.size >= TUBE_CAPACITY) return false
        if (dst.isEmpty()) return true
        return src.last() == dst.last()
    }

    fun pour(tubes: List<List<Int>>, fromIdx: Int, toIdx: Int): List<List<Int>>? {
        if (!canPour(tubes, fromIdx, toIdx)) return null
        val src = tubes[fromIdx].toMutableList()
        val dst = tubes[toIdx].toMutableList()
        val color = src.last()
        while (src.isNotEmpty() && src.last() == color && dst.size < TUBE_CAPACITY) {
            dst.add(src.removeAt(src.lastIndex))
        }
        return tubes.mapIndexed { idx, list ->
            when (idx) {
                fromIdx -> src.toList()
                toIdx -> dst.toList()
                else -> list
            }
        }
    }

    fun isSolved(tubes: List<List<Int>>): Boolean {
        return tubes.all { t ->
            t.isEmpty() || (t.size == TUBE_CAPACITY && t.all { it == t[0] })
        }
    }

    fun hasValidMoves(tubes: List<List<Int>>): Boolean {
        for (i in tubes.indices) {
            for (j in tubes.indices) {
                if (canPour(tubes, i, j)) return true
            }
        }
        return false
    }
}

data class LiquidPourState(
    val capacities: List<Int>,
    val amounts: List<Int>,
    val targetLiters: Int,
    val moves: Int = 0
)

object LiquidPourEngine {
    data class LevelSpec(val capacities: List<Int>, val target: Int, val title: String)

    val levels = listOf(
        LevelSpec(listOf(8, 5, 3), 4, "Measure 4 Liters"),
        LevelSpec(listOf(10, 7, 3), 5, "Measure 5 Liters"),
        LevelSpec(listOf(12, 8, 5), 6, "Measure 6 Liters"),
        LevelSpec(listOf(9, 4, 3), 2, "Measure 2 Liters"),
        LevelSpec(listOf(11, 6, 4), 7, "Measure 7 Liters"),
        LevelSpec(listOf(12, 7, 4), 9, "Measure 9 Liters"),
        LevelSpec(listOf(14, 9, 5), 8, "Measure 8 Liters"),
        LevelSpec(listOf(15, 11, 6), 10, "Measure 10 Liters")
    )

    fun startLevel(level: Int): LiquidPourState {
        val spec = levels[(level - 1).coerceAtLeast(0) % levels.size]
        return LiquidPourState(spec.capacities, listOf(spec.capacities[0], 0, 0), spec.target, 0)
    }

    fun fill(state: LiquidPourState, idx: Int): LiquidPourState {
        if (state.amounts[idx] == state.capacities[idx]) return state
        val next = state.amounts.toMutableList().also { it[idx] = state.capacities[idx] }
        return state.copy(amounts = next, moves = state.moves + 1)
    }

    fun empty(state: LiquidPourState, idx: Int): LiquidPourState {
        if (state.amounts[idx] == 0) return state
        val next = state.amounts.toMutableList().also { it[idx] = 0 }
        return state.copy(amounts = next, moves = state.moves + 1)
    }

    fun pour(state: LiquidPourState, fromIdx: Int, toIdx: Int): LiquidPourState {
        if (fromIdx == toIdx) return state
        val avail = state.amounts[fromIdx]
        val space = state.capacities[toIdx] - state.amounts[toIdx]
        val transfer = minOf(avail, space)
        if (transfer <= 0) return state
        val next = state.amounts.toMutableList()
        next[fromIdx] -= transfer
        next[toIdx] += transfer
        return state.copy(amounts = next, moves = state.moves + 1)
    }

    fun isSolved(state: LiquidPourState): Boolean =
        state.amounts.any { it == state.targetLiters }
}

private val aquaColors = listOf(
    Color(0xFF9C9C9C), // Sky
    Color(0xFF808080), // Emerald
    Color(0xFF797979), // Rose
    Color(0xFFBFBFBF), // Amber
    Color(0xFFA0A0A0), // Violet
    Color(0xFFA8A8A8)  // Tangerine
)

// ============================================================
// 1. WATER SORT CHALLENGE (Smooth Lift + Deadlock Check + Undo Sync)
// ============================================================
@Composable
fun WaterSortChallengeGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    var tubes by remember(controller.restartToken, controller.level) {
        mutableStateOf(WaterSortEngine.generateLevel(controller.level))
    }
    var history by remember(controller.restartToken, controller.level) {
        mutableStateOf<List<List<List<Int>>>>(emptyList())
    }
    var selectedTube by remember(controller.restartToken, controller.level) { mutableIntStateOf(-1) }
    var moves by remember(controller.restartToken, controller.level) { mutableIntStateOf(0) }
    val deadlocked = remember(tubes) { !WaterSortEngine.isSolved(tubes) && !WaterSortEngine.hasValidMoves(tubes) }

    fun syncScore(currentTubes: List<List<Int>>) {
        val completedTubes = currentTubes.count { t ->
            t.size == WaterSortEngine.TUBE_CAPACITY && t.all { it == t[0] }
        }
        controller.onScoreUpdate(completedTubes * 120 + controller.level * 50)
    }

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
            Column {
                Text(
                    text = "Moves: $moves",
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = if (deadlocked) "No valid pours left — tap Undo or Restart!" else "Tap a tube to pick, tap another to pour",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (deadlocked) Color(0xFF797979) else palette.textSecondary
                )
            }
            OutlinedButton(
                onClick = {
                    val prev = history.lastOrNull() ?: return@OutlinedButton
                    tubes = prev
                    history = history.dropLast(1)
                    selectedTube = -1
                    syncScore(prev)
                    controller.onPlaySound(GameSoundEffect.TAP)
                },
                enabled = history.isNotEmpty() && !controller.isPaused,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Undo")
            }
        }

        val firstRowCount = (tubes.size + 1) / 2
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf(tubes.indices.take(firstRowCount), tubes.indices.drop(firstRowCount)).forEach { rowIndices ->
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    rowIndices.forEach { idx ->
                        val tube = tubes[idx]
                        val isSel = selectedTube == idx
                        val liftDp by animateDpAsState(
                            targetValue = if (isSel) 16.dp else 0.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "tube_lift_$idx"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isSel) Color(0xFF808080) else palette.cellBorder,
                            label = "tube_border_$idx"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .testTag("water_sort_tube_$idx")
                                .padding(bottom = liftDp)
                                .clickable(enabled = !controller.isPaused) {
                                    if (selectedTube == -1) {
                                        if (tube.isNotEmpty()) {
                                            selectedTube = idx
                                            controller.onPlaySound(GameSoundEffect.TAP)
                                            controller.onHaptic(GameHapticType.LIGHT_TAP)
                                        }
                                    } else if (selectedTube == idx) {
                                        selectedTube = -1
                                    } else {
                                        val next = WaterSortEngine.pour(tubes, selectedTube, idx)
                                        if (next != null) {
                                            history = (history + listOf(tubes)).takeLast(25)
                                            tubes = next
                                            moves++
                                            selectedTube = -1
                                            controller.onPlaySound(GameSoundEffect.SPLASH)
                                            controller.onHaptic(GameHapticType.MEDIUM_IMPACT)
                                            syncScore(next)
                                            if (WaterSortEngine.isSolved(next)) {
                                                val total = (controller.level * 220 - moves * 4).coerceAtLeast(180)
                                                controller.onPlaySound(GameSoundEffect.SUCCESS)
                                                controller.onHaptic(GameHapticType.SUCCESS_PULSE)
                                                controller.onComplete(
                                                    GameCompletionResult(total, controller.level, true, "All tubes sorted in $moves pours!", canAdvanceLevel = true)
                                                )
                                            }
                                        } else {
                                            selectedTube = if (tube.isNotEmpty()) idx else -1
                                            controller.onHaptic(GameHapticType.ERROR_BUZZ)
                                        }
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(54.dp)
                                    .fillMaxHeight(0.86f)
                                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp, topStart = 8.dp, topEnd = 8.dp))
                                    .background(palette.boardBg)
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp, topStart = 8.dp, topEnd = 8.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(if (isSel) 2.5.dp else 1.5.dp, borderColor)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(3.dp),
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            val emptySlots = WaterSortEngine.TUBE_CAPACITY - tube.size
                                            repeat(emptySlots) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                            tube.asReversed().forEach { colorId ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxWidth()
                                                        .padding(vertical = 1.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(aquaColors[colorId % aquaColors.size].copy(alpha = 0.90f))
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .padding(start = 5.dp, top = 8.dp, bottom = 14.dp)
                                                .fillMaxHeight()
                                                .width(4.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.34f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// 2. LIQUID POUR (3 Measured Flasks Puzzle — Smooth Fill + Undo)
// ============================================================
@Composable
fun LiquidPourGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    val spec = LiquidPourEngine.levels[(controller.level - 1).coerceAtLeast(0) % LiquidPourEngine.levels.size]
    var state by remember(controller.restartToken, controller.level) {
        mutableStateOf(LiquidPourEngine.startLevel(controller.level))
    }
    var history by remember(controller.restartToken, controller.level) {
        mutableStateOf<List<LiquidPourState>>(emptyList())
    }
    var selectedVessel by remember(controller.restartToken, controller.level) { mutableIntStateOf(-1) }

    fun applyState(next: LiquidPourState) {
        if (next == state) return
        history = (history + state).takeLast(25)
        state = next
        controller.onPlaySound(GameSoundEffect.SPLASH)
        controller.onHaptic(GameHapticType.MEDIUM_IMPACT)
        controller.onScoreUpdate((400 - next.moves * 15).coerceAtLeast(50))
        if (LiquidPourEngine.isSolved(next)) {
            val score = (500 + controller.level * 120 - next.moves * 20).coerceAtLeast(150)
            controller.onPlaySound(GameSoundEffect.SUCCESS)
            controller.onHaptic(GameHapticType.SUCCESS_PULSE)
            controller.onComplete(
                GameCompletionResult(score, controller.level, true, "Measured ${state.targetLiters}L in ${next.moves} steps!", canAdvanceLevel = true)
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF808080).copy(alpha = if (palette.isDark) 0.18f else 0.14f),
            border = BorderStroke(1.dp, Color(0xFF808080).copy(alpha = 0.50f))
        ) {
            Text(
                text = "Goal: ${spec.title} • Moves: ${state.moves}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            state.capacities.forEachIndexed { idx, cap ->
                val cur = state.amounts[idx]
                val targetFraction = (cur.toFloat() / cap.toFloat()).coerceIn(0f, 1f)
                val animatedFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "pour_flask_$idx"
                )
                val isSelected = selectedVessel == idx
                val hitTarget = cur == state.targetLiters
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(enabled = !controller.isPaused) {
                        if (selectedVessel == -1) {
                            selectedVessel = idx
                            controller.onPlaySound(GameSoundEffect.TAP)
                            controller.onHaptic(GameHapticType.LIGHT_TAP)
                        } else if (selectedVessel == idx) {
                            selectedVessel = -1
                        } else {
                            val from = selectedVessel
                            selectedVessel = -1
                            applyState(LiquidPourEngine.pour(state, from, idx))
                        }
                    }
                ) {
                    Text(
                        text = "${cur}L / ${cap}L",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = if (hitTarget) Color(0xFF808080) else palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(78.dp)
                            .height((96 + cap * 8).coerceAtMost(210).dp)
                            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp, topStart = 8.dp, topEnd = 8.dp))
                            .background(palette.boardBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(animatedFraction)
                                .align(Alignment.BottomCenter)
                                .background(if (hitTarget) Color(0xFF808080).copy(alpha = 0.82f) else Color(0xFF808080).copy(alpha = 0.82f))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 7.dp, top = 10.dp, bottom = 14.dp)
                                .fillMaxHeight()
                                .width(5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.White.copy(alpha = if (palette.isDark) 0.18f else 0.36f))
                        )
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp, topStart = 8.dp, topEnd = 8.dp),
                            color = Color.Transparent,
                            border = BorderStroke(
                                if (isSelected) 2.5.dp else 1.5.dp,
                                if (isSelected) Color(0xFFA7A7A7) else palette.cellBorder
                            )
                        ) {}
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (selectedVessel == -1) "Tap a flask to pick source, then tap target to pour" else "Flask ${selectedVessel + 1} selected — tap target to pour, or Fill/Empty",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val prev = history.lastOrNull() ?: return@OutlinedButton
                        state = prev
                        history = history.dropLast(1)
                        selectedVessel = -1
                        controller.onPlaySound(GameSoundEffect.TAP)
                    },
                    enabled = history.isNotEmpty() && !controller.isPaused,
                    modifier = Modifier.weight(0.9f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) { Text("Undo", maxLines = 1) }
                Button(
                    onClick = {
                        val s = selectedVessel
                        selectedVessel = -1
                        applyState(LiquidPourEngine.fill(state, s))
                    },
                    enabled = selectedVessel in 0..2 && state.amounts[selectedVessel] < state.capacities[selectedVessel] && !controller.isPaused,
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) { Text(if (selectedVessel in 0..2) "Fill F${selectedVessel + 1}" else "Fill", maxLines = 1) }
                OutlinedButton(
                    onClick = {
                        val s = selectedVessel
                        selectedVessel = -1
                        applyState(LiquidPourEngine.empty(state, s))
                    },
                    enabled = selectedVessel in 0..2 && state.amounts[selectedVessel] > 0 && !controller.isPaused,
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) { Text(if (selectedVessel in 0..2) "Empty F${selectedVessel + 1}" else "Empty", maxLines = 1) }
            }
        }
    }
}

// ============================================================
// 3. AQUA SORT (Catch Falling Droplets in Matching Flasks)
// ============================================================
private data class FallingDrop(
    val id: Int,
    val lane: Int,
    val colorId: Int,
    var y: Float
)

private data class CatchSplash(
    val id: Int,
    val lane: Int,
    val color: Color,
    val success: Boolean,
    val life: Float
)

private val dropGlyphs = listOf("●", "▲", "■", "◆")
private val dropLabels = listOf("SKY", "MINT", "ROSE", "GOLD")

@Composable
fun AquaSortDropletGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    var activeLane by remember(controller.restartToken) { mutableIntStateOf(-1) }
    var flaskOrder by remember(controller.restartToken) { mutableStateOf(listOf(0, 1, 2, 3)) }
    var drops by remember(controller.restartToken) { mutableStateOf<List<FallingDrop>>(emptyList()) }
    var splashes by remember(controller.restartToken) { mutableStateOf<List<CatchSplash>>(emptyList()) }
    var score by remember(controller.restartToken) { mutableIntStateOf(0) }
    var lives by remember(controller.restartToken) { mutableIntStateOf(3) }
    var streak by remember(controller.restartToken) { mutableIntStateOf(0) }
    var statusBanner by remember(controller.restartToken) { mutableStateOf("Tap 2 flasks or swipe a flask ←/→ to swap") }
    var tick by remember(controller.restartToken) { mutableIntStateOf(0) }
    var nextDropId by remember(controller.restartToken) { mutableIntStateOf(1) }
    var spawnTimerSec by remember(controller.restartToken) { mutableFloatStateOf(0.6f) }

    fun swapFlasks(a: Int, b: Int) {
        if (a !in 0..3 || b !in 0..3 || a == b) return
        val next = flaskOrder.toMutableList()
        val tmp = next[a]
        next[a] = next[b]
        next[b] = tmp
        flaskOrder = next
        activeLane = -1
        controller.onPlaySound(GameSoundEffect.TAP)
        controller.onHaptic(GameHapticType.LIGHT_TAP)
    }

    val latestSwapFlasks by rememberUpdatedState(::swapFlasks)

    LaunchedEffect(controller.isPaused) {
        if (controller.isPaused) {
            activeLane = -1
        }
    }

    LaunchedEffect(controller.isPaused, controller.restartToken, controller.difficulty) {
        if (controller.isPaused) return@LaunchedEffect
        val baseSpeed = when (controller.difficulty) {
            GameDifficulty.EASY -> 0.23f
            GameDifficulty.MEDIUM -> 0.31f
            GameDifficulty.HARD -> 0.41f
        }
        val spawnInterval = when (controller.difficulty) {
            GameDifficulty.EASY -> 1.32f
            GameDifficulty.MEDIUM -> 1.12f
            GameDifficulty.HARD -> 0.92f
        }
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (controller.isPaused || lives <= 0) {
                    lastNs = ns
                    return@withFrameNanos
                }
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.04f)
                lastNs = ns
                spawnTimerSec += dt
                val currentList = drops.toMutableList()
                if (spawnTimerSec >= spawnInterval) {
                    spawnTimerSec = 0f
                    currentList.add(FallingDrop(nextDropId++, Random.nextInt(4), Random.nextInt(4), 0.04f))
                }
                val surviving = mutableListOf<FallingDrop>()
                val newSplashes = mutableListOf<CatchSplash>()
                currentList.forEach { d ->
                    val nextY = d.y + (baseSpeed + score * 0.00014f) * dt
                    if (nextY >= 0.93f) {
                        val caughtColor = flaskOrder[d.lane]
                        if (caughtColor == d.colorId) {
                            streak++
                            val pts = 25 + minOf(streak, 8) * 5
                            score += pts
                            statusBanner = "Caught! +$pts pts (×$streak)"
                            newSplashes.add(CatchSplash(d.id, d.lane, aquaColors[d.colorId], true, 1f))
                            controller.onScoreUpdate(score)
                            controller.onPlaySound(GameSoundEffect.SPLASH)
                            controller.onHaptic(GameHapticType.LIGHT_TAP)
                        } else {
                            streak = 0
                            lives--
                            statusBanner = "Wrong flask! ${lives.coerceAtLeast(0)} lives left"
                            newSplashes.add(CatchSplash(d.id, d.lane, Color(0xFF797979), false, 1f))
                            controller.onPlaySound(GameSoundEffect.FAIL)
                            controller.onHaptic(GameHapticType.ERROR_BUZZ)
                            if (lives <= 0) {
                                controller.onComplete(
                                    GameCompletionResult(score, 1, score >= 150, "Sorted ${score / 25}+ droplets!")
                                )
                            }
                        }
                    } else {
                        surviving.add(d.copy(y = nextY))
                    }
                }
                drops = surviving
                splashes = (splashes.mapNotNull { s ->
                    val nl = s.life - dt * 3.0f
                    if (nl > 0f) s.copy(life = nl) else null
                } + newSplashes).takeLast(12)
                tick++
            }
        }
    }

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
            Text(
                text = "Lives: ${"♥".repeat(lives.coerceAtLeast(0))}${"♡".repeat((3 - lives).coerceIn(0, 3))}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF797979)
            )
            Text(
                text = "Streak: ×$streak",
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }
        Text(
            text = statusBanner,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 8.dp, bottom = 4.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                .background(if (palette.isDark) Color(0xFF191919).copy(alpha = 0.78f) else Color(0xFFEEEEEE))
                .border(
                    1.dp,
                    if (palette.isDark) Color.White.copy(alpha = 0.20f) else Color(0xFF656565).copy(alpha = 0.25f),
                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
                )
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val laneW = size.width / 4f
            for (l in 1..3) {
                drawLine(
                    if (palette.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF656565).copy(alpha = 0.16f),
                    Offset(l * laneW, 0f),
                    Offset(l * laneW, size.height),
                    2f
                )
            }
            // Catch line right above flask mouths
            val catchY = size.height * 0.93f
            drawLine(
                if (palette.isDark) Color.White.copy(alpha = 0.18f) else Color(0xFF656565).copy(alpha = 0.25f),
                Offset(0f, catchY),
                Offset(size.width, catchY),
                2f
            )
            drops.forEach { d ->
                val cx = d.lane * laneW + laneW / 2f
                val cy = d.y * size.height
                val clr = aquaColors[d.colorId]
                val r = 18.dp.toPx()
                // Teardrop silhouette pointing down toward flasks
                val dropPath = Path().apply {
                    moveTo(cx, cy - r * 1.25f)
                    lineTo(cx + r * 0.85f, cy)
                    lineTo(cx, cy + r * 0.95f)
                    lineTo(cx - r * 0.85f, cy)
                    close()
                }
                drawPath(dropPath, clr.copy(alpha = 0.28f))
                drawCircle(clr.copy(alpha = 0.92f), radius = r * 0.92f, center = Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = 0.80f), radius = r * 0.92f, center = Offset(cx, cy), style = Stroke(2.2.dp.toPx()))
                // Distinct shape marker inside droplet for colorblind accessibility
                when (d.colorId % 4) {
                    0 -> drawCircle(Color.White, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
                    1 -> drawLine(Color.White, Offset(cx - 5.dp.toPx(), cy + 3.dp.toPx()), Offset(cx, cy - 5.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round).also {
                        drawLine(Color.White, Offset(cx, cy - 5.dp.toPx()), Offset(cx + 5.dp.toPx(), cy + 3.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round)
                    }
                    2 -> drawRect(Color.White, topLeft = Offset(cx - 4.5.dp.toPx(), cy - 4.5.dp.toPx()), size = androidx.compose.ui.geometry.Size(9.dp.toPx(), 9.dp.toPx()))
                    else -> drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(cx, cy), style = Stroke(2.2.dp.toPx()))
                }
            }
            splashes.forEach { s ->
                val cx = s.lane * laneW + laneW / 2f
                val prog = 1f - s.life
                drawCircle(
                    color = s.color.copy(alpha = s.life.coerceIn(0f, 1f)),
                    radius = (12.dp.toPx() + prog * 26.dp.toPx()),
                    center = Offset(cx, catchY),
                    style = Stroke(3.dp.toPx())
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(76.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            flaskOrder.forEachIndexed { laneIdx, colorId ->
                val isSel = activeLane == laneIdx
                val baseColor = aquaColors[colorId]
                val cardBorder by animateColorAsState(
                    targetValue = if (isSel) Color.White else baseColor,
                    label = "flask_border_$laneIdx"
                )
                var dragAccum by remember { mutableFloatStateOf(0f) }
                var swappedThisDrag by remember { mutableStateOf(false) }
                LaunchedEffect(controller.isPaused) {
                    if (controller.isPaused) {
                        dragAccum = 0f
                        swappedThisDrag = false
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .pointerInput(laneIdx, controller.isPaused, controller.restartToken) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragAccum = 0f
                                    swappedThisDrag = false
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    if (controller.isPaused || swappedThisDrag) return@detectHorizontalDragGestures
                                    dragAccum += dragAmount
                                    val thresholdPx = 24.dp.toPx()
                                    if (dragAccum > thresholdPx && laneIdx < 3) {
                                        swappedThisDrag = true
                                        latestSwapFlasks(laneIdx, laneIdx + 1)
                                    } else if (dragAccum < -thresholdPx && laneIdx > 0) {
                                        swappedThisDrag = true
                                        latestSwapFlasks(laneIdx, laneIdx - 1)
                                    }
                                },
                                onDragEnd = { dragAccum = 0f; swappedThisDrag = false },
                                onDragCancel = { dragAccum = 0f; swappedThisDrag = false }
                            )
                        }
                        .clickable(enabled = !controller.isPaused) {
                            if (activeLane !in 0..3) {
                                activeLane = laneIdx
                                controller.onPlaySound(GameSoundEffect.TAP)
                                controller.onHaptic(GameHapticType.LIGHT_TAP)
                            } else if (activeLane == laneIdx) {
                                activeLane = -1
                            } else {
                                swapFlasks(activeLane, laneIdx)
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = baseColor.copy(alpha = if (palette.isDark) 0.58f else 0.78f),
                    border = BorderStroke(if (isSel) 3.dp else 1.5.dp, cardBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = dropGlyphs[colorId % 4],
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = if (isSel) "SWAP" else dropLabels[colorId % 4],
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
