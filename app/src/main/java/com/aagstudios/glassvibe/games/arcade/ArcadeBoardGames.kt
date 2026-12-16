package com.aagstudios.glassvibe.games.arcade

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlin.math.abs
import kotlin.random.Random

// ============================================================
// PURE KOTLIN ENGINES (JVM Testable)
// ============================================================
enum class Direction2048 { LEFT, RIGHT, UP, DOWN }

object Game2048Engine {
    fun newBoard(size: Int = 4, random: Random = Random.Default): List<Int> {
        val board = MutableList(size * size) { 0 }
        spawnTile(board, random)
        spawnTile(board, random)
        return board
    }

    fun slideLineLeft(line: List<Int>): Pair<List<Int>, Int> {
        val nonZero = line.filter { it > 0 }
        val merged = mutableListOf<Int>()
        var scoreGain = 0
        var i = 0
        while (i < nonZero.size) {
            if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                val sum = nonZero[i] * 2
                merged.add(sum)
                scoreGain += sum
                i += 2
            } else {
                merged.add(nonZero[i])
                i += 1
            }
        }
        while (merged.size < line.size) merged.add(0)
        return merged to scoreGain
    }

    fun step(
        board: List<Int>,
        size: Int,
        dir: Direction2048,
        random: Random = Random.Default,
        fourSpawnChance: Float = 0.1f
    ): Triple<List<Int>, Int, Boolean> {
        val next = board.toMutableList()
        var totalGain = 0
        var moved = false

        for (i in 0 until size) {
            val lineIndices = when (dir) {
                Direction2048.LEFT -> (0 until size).map { c -> i * size + c }
                Direction2048.RIGHT -> (size - 1 downTo 0).map { c -> i * size + c }
                Direction2048.UP -> (0 until size).map { r -> r * size + i }
                Direction2048.DOWN -> (size - 1 downTo 0).map { r -> r * size + i }
            }
            val line = lineIndices.map { board[it] }
            val (slid, gain) = slideLineLeft(line)
            totalGain += gain
            lineIndices.forEachIndexed { idx, boardIdx ->
                if (next[boardIdx] != slid[idx]) moved = true
                next[boardIdx] = slid[idx]
            }
        }
        if (moved) {
            spawnTile(next, random, fourSpawnChance)
        }
        return Triple(next, totalGain, moved)
    }

    private fun spawnTile(board: MutableList<Int>, random: Random, fourChance: Float = 0.1f) {
        val empties = board.indices.filter { board[it] == 0 }
        if (empties.isEmpty()) return
        val pick = empties[random.nextInt(empties.size)]
        board[pick] = if (random.nextFloat() < (1f - fourChance)) 2 else 4
    }

    fun canMove(board: List<Int>, size: Int): Boolean {
        if (board.any { it == 0 }) return true
        for (r in 0 until size) {
            for (c in 0 until size) {
                val v = board[r * size + c]
                if (r + 1 < size && board[(r + 1) * size + c] == v) return true
                if (c + 1 < size && board[r * size + (c + 1)] == v) return true
            }
        }
        return false
    }
}

object SlidingPuzzleEngine {
    fun createSolvableBoard(size: Int, random: Random = Random.Default): List<Int> {
        val list = (1 until size * size).toMutableList() + 0
        var board = list.toList()
        do {
            board = list.shuffled(random)
        } while (!isSolvable(board, size) || isSolved(board))
        return board
    }

    fun isSolvable(board: List<Int>, size: Int): Boolean {
        val tiles = board.filter { it != 0 }
        var inversions = 0
        for (i in tiles.indices) {
            for (j in i + 1 until tiles.size) {
                if (tiles[i] > tiles[j]) inversions++
            }
        }
        return if (size % 2 == 1) {
            inversions % 2 == 0
        } else {
            val emptyRowFromBottom = size - (board.indexOf(0) / size)
            (inversions + emptyRowFromBottom) % 2 == 1
        }
    }

    fun tryMove(board: List<Int>, size: Int, tileIndex: Int): List<Int>? {
        val emptyIdx = board.indexOf(0)
        val tr = tileIndex / size
        val tc = tileIndex % size
        val er = emptyIdx / size
        val ec = emptyIdx % size
        if (abs(tr - er) + abs(tc - ec) != 1) return null
        val next = board.toMutableList()
        next[emptyIdx] = next[tileIndex]
        next[tileIndex] = 0
        return next
    }

    /**
     * Slides one or multiple tiles in the same row/column as the empty space.
     * Returns updated board and number of tiles shifted, or null if invalid.
     */
    fun trySlideLine(board: List<Int>, size: Int, tileIndex: Int): Pair<List<Int>, Int>? {
        if (tileIndex !in board.indices || board[tileIndex] == 0) return null
        val emptyIdx = board.indexOf(0)
        val tr = tileIndex / size
        val tc = tileIndex % size
        val er = emptyIdx / size
        val ec = emptyIdx % size
        if (tr != er && tc != ec) return null
        val next = board.toMutableList()
        var steps = 0
        if (tr == er) {
            val step = if (tc < ec) -1 else 1
            var c = ec
            while (c != tc) {
                val srcC = c + step
                next[er * size + c] = next[er * size + srcC]
                c = srcC
                steps++
            }
        } else {
            val step = if (tr < er) -1 else 1
            var r = er
            while (r != tr) {
                val srcR = r + step
                next[r * size + ec] = next[srcR * size + ec]
                r = srcR
                steps++
            }
        }
        next[tileIndex] = 0
        return next to steps
    }

    fun isSolved(board: List<Int>): Boolean {
        for (i in 0 until board.size - 1) {
            if (board[i] != i + 1) return false
        }
        return board.last() == 0
    }
}

object TicTacToeEngine {
    private val lines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )

    fun winningLine(board: List<String>): List<Int>? {
        for (line in lines) {
            val a = board[line[0]]
            if (a.isNotEmpty() && a == board[line[1]] && a == board[line[2]]) return line
        }
        return null
    }

    fun winner(board: List<String>): String? {
        return winningLine(board)?.let { board[it[0]] }
    }

    fun isDraw(board: List<String>): Boolean = winner(board) == null && board.none { it.isEmpty() }

    fun bestAiMove(board: List<String>, difficulty: GameDifficulty, aiMark: String = "O"): Int {
        val empty = board.indices.filter { board[it].isEmpty() }
        if (empty.isEmpty()) return -1
        if (difficulty == GameDifficulty.EASY) return empty.random()
        if (difficulty == GameDifficulty.MEDIUM && Random.nextFloat() < 0.35f) return empty.random()
        val humanMark = if (aiMark == "O") "X" else "O"
        var bestScore = Int.MIN_VALUE
        var bestIdx = empty.first()
        for (idx in empty) {
            val copy = board.toMutableList().also { it[idx] = aiMark }
            val s = minimax(copy, 0, false, aiMark, humanMark)
            if (s > bestScore) {
                bestScore = s
                bestIdx = idx
            }
        }
        return bestIdx
    }

    private fun minimax(
        board: List<String>,
        depth: Int,
        isMax: Boolean,
        aiMark: String,
        humanMark: String
    ): Int {
        val w = winner(board)
        if (w == aiMark) return 10 - depth
        if (w == humanMark) return depth - 10
        if (board.none { it.isEmpty() }) return 0

        var best = if (isMax) Int.MIN_VALUE else Int.MAX_VALUE
        for (i in board.indices) {
            if (board[i].isEmpty()) {
                val copy = board.toMutableList().also { it[i] = if (isMax) aiMark else humanMark }
                val score = minimax(copy, depth + 1, !isMax, aiMark, humanMark)
                best = if (isMax) maxOf(best, score) else minOf(best, score)
            }
        }
        return best
    }
}

// ============================================================
// 1. 2048 GLASS (Immediate Swipe Recognition + Undo + Tile Pop)
// ============================================================
@Composable
fun Game2048Screen(controller: GameController) {
    val palette = rememberGameThemePalette()
    val gridSize = 4
    val targetTile = if (controller.difficulty == GameDifficulty.EASY) 1024 else 2048
    val fourChance = when (controller.difficulty) {
        GameDifficulty.EASY -> 0.05f
        GameDifficulty.MEDIUM -> 0.10f
        GameDifficulty.HARD -> 0.28f
    }
    val maxUndos = when (controller.difficulty) {
        GameDifficulty.EASY -> 3
        GameDifficulty.MEDIUM -> 1
        GameDifficulty.HARD -> 0
    }

    var board by remember(controller.restartToken, controller.difficulty) {
        mutableStateOf(Game2048Engine.newBoard(gridSize))
    }
    var score by remember(controller.restartToken, controller.difficulty) { mutableIntStateOf(0) }
    var history by remember(controller.restartToken, controller.difficulty) {
        mutableStateOf<List<Pair<List<Int>, Int>>>(emptyList())
    }
    var undosLeft by remember(controller.restartToken, controller.difficulty) { mutableIntStateOf(maxUndos) }
    var reportedWin by remember(controller.restartToken, controller.difficulty) { mutableStateOf(false) }

    fun performMove(dir: Direction2048) {
        if (controller.isPaused) return
        val (next, gain, moved) = Game2048Engine.step(board, gridSize, dir, fourSpawnChance = fourChance)
        if (!moved) {
            controller.onHaptic(GameHapticType.LIGHT_TAP)
            return
        }
        history = (history + (board to score)).takeLast(3)
        board = next
        score += gain
        controller.onScoreUpdate(score)
        controller.onPlaySound(if (gain > 0) GameSoundEffect.MERGE else GameSoundEffect.TAP)
        controller.onHaptic(if (gain > 0) GameHapticType.MEDIUM_IMPACT else GameHapticType.LIGHT_TAP)

        val maxTile = next.maxOrNull() ?: 0
        if (maxTile >= targetTile && !reportedWin) {
            reportedWin = true
            controller.onComplete(
                GameCompletionResult(score, 1, true, "Reached the $maxTile glass tile!")
            )
        } else if (!Game2048Engine.canMove(next, gridSize)) {
            controller.onComplete(
                GameCompletionResult(score, 1, false, "No moves left! Top tile: $maxTile")
            )
        }
    }

    val latestPerformMove by rememberUpdatedState(::performMove)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Swipe board • Goal: $targetTile",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            if (maxUndos > 0) {
                OutlinedButton(
                    onClick = {
                        val prev = history.lastOrNull() ?: return@OutlinedButton
                        if (undosLeft > 0 && !controller.isPaused) {
                            board = prev.first
                            score = prev.second
                            history = history.dropLast(1)
                            undosLeft--
                            controller.onScoreUpdate(score)
                            controller.onPlaySound(GameSoundEffect.TAP)
                        }
                    },
                    enabled = history.isNotEmpty() && undosLeft > 0 && !controller.isPaused,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Undo ($undosLeft)", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(palette.boardBg)
                .border(1.dp, palette.cellBorder, RoundedCornerShape(22.dp))
                .pointerInput(controller.restartToken) {
                    var dragDx = 0f
                    var dragDy = 0f
                    var triggered = false
                    val swipeThresholdPx = 28.dp.toPx()
                    detectDragGestures(
                        onDragStart = {
                            dragDx = 0f
                            dragDy = 0f
                            triggered = false
                        },
                        onDragCancel = {
                            dragDx = 0f
                            dragDy = 0f
                            triggered = false
                        },
                        onDragEnd = {
                            if (!triggered && (abs(dragDx) > swipeThresholdPx * 0.7f || abs(dragDy) > swipeThresholdPx * 0.7f)) {
                                if (abs(dragDx) > abs(dragDy)) {
                                    latestPerformMove(if (dragDx > 0) Direction2048.RIGHT else Direction2048.LEFT)
                                } else {
                                    latestPerformMove(if (dragDy > 0) Direction2048.DOWN else Direction2048.UP)
                                }
                            }
                            triggered = false
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            if (triggered) return@detectDragGestures
                            dragDx += amount.x
                            dragDy += amount.y
                            if (abs(dragDx) >= swipeThresholdPx || abs(dragDy) >= swipeThresholdPx) {
                                triggered = true
                                if (abs(dragDx) > abs(dragDy)) {
                                    latestPerformMove(if (dragDx > 0) Direction2048.RIGHT else Direction2048.LEFT)
                                } else {
                                    latestPerformMove(if (dragDy > 0) Direction2048.DOWN else Direction2048.UP)
                                }
                            }
                        }
                    )
                }
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (r in 0 until gridSize) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in 0 until gridSize) {
                            val value = board[r * gridSize + c]
                            val tileScale by animateFloatAsState(
                                targetValue = if (value > 0) 1f else 0.94f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "tile_2048_${r}_$c"
                            )
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .scale(tileScale),
                                shape = RoundedCornerShape(14.dp),
                                color = if (value == 0) palette.cellBg else tile2048Color(value),
                                border = BorderStroke(
                                    1.dp,
                                    if (value == 0) palette.cellBorder else Color.White.copy(alpha = 0.45f)
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (value > 0) {
                                        Text(
                                            text = value.toString(),
                                            fontSize = when {
                                                value >= 1024 -> 17.sp
                                                value >= 128 -> 20.sp
                                                else -> 24.sp
                                            },
                                            style = MaterialTheme.typography.titleLarge.tabular(),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tactile Direction Pad for precision / one-hand play
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(
                "←" to Direction2048.LEFT,
                "↑" to Direction2048.UP,
                "↓" to Direction2048.DOWN,
                "→" to Direction2048.RIGHT
            ).forEach { (label, dir) ->
                OutlinedButton(
                    onClick = { performMove(dir) },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun tile2048Color(v: Int): Color = when (v) {
    2 -> Color(0xFF8B5CF6).copy(alpha = 0.80f)
    4 -> Color(0xFFA78BFA).copy(alpha = 0.85f)
    8 -> Color(0xFF38BDF8).copy(alpha = 0.88f)
    16 -> Color(0xFF60A5FA).copy(alpha = 0.88f)
    32 -> Color(0xFF34D399).copy(alpha = 0.90f)
    64 -> Color(0xFF2DD4BF).copy(alpha = 0.92f)
    128 -> Color(0xFFFBBF24).copy(alpha = 0.92f)
    256 -> Color(0xFFFB923C).copy(alpha = 0.94f)
    512 -> Color(0xFFFB7185).copy(alpha = 0.95f)
    else -> Color(0xFFF472B6).copy(alpha = 0.96f)
}

// ============================================================
// 2. MEMORY MATCH (Instant 3D Flip + Zero Input Lockout)
// ============================================================
private data class MemoryCardState(
    val id: Int,
    val symbol: String,
    val tint: Color,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

@Composable
fun MemoryMatchGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    val pairCount = when (controller.difficulty) {
        GameDifficulty.EASY -> 6
        GameDifficulty.MEDIUM -> 8
        GameDifficulty.HARD -> 10
    }
    val symbols = remember {
        listOf(
            "✦" to Color(0xFFFBBF24),
            "◆" to Color(0xFF38BDF8),
            "❄" to Color(0xFF60A5FA),
            "☀" to Color(0xFFFB923C),
            "★" to Color(0xFFFBBF24),
            "☾" to Color(0xFFA78BFA),
            "❖" to Color(0xFF34D399),
            "✿" to Color(0xFFF472B6),
            "⚡" to Color(0xFFFDE047),
            "💧" to Color(0xFF38BDF8)
        )
    }

    var cards by remember(controller.restartToken, pairCount) {
        mutableStateOf(
            symbols.take(pairCount)
                .flatMapIndexed { idx, (sym, clr) ->
                    listOf(
                        MemoryCardState(idx * 2, sym, clr),
                        MemoryCardState(idx * 2 + 1, sym, clr)
                    )
                }
                .shuffled()
        )
    }
    var selectedIndices by remember(controller.restartToken, pairCount) {
        mutableStateOf<List<Int>>(emptyList())
    }
    var mismatchIndices by remember(controller.restartToken, pairCount) {
        mutableStateOf<List<Int>>(emptyList())
    }
    var moves by remember(controller.restartToken, pairCount) { mutableIntStateOf(0) }
    var streak by remember(controller.restartToken, pairCount) { mutableIntStateOf(0) }
    var score by remember(controller.restartToken, pairCount) { mutableIntStateOf(0) }

    LaunchedEffect(mismatchIndices, controller.isPaused) {
        if (mismatchIndices.size == 2 && !controller.isPaused) {
            delay(560L)
            val pair = mismatchIndices
            if (pair.size == 2) {
                cards = cards.mapIndexed { idx, c ->
                    if ((idx == pair[0] || idx == pair[1]) && !c.isMatched) c.copy(isFaceUp = false) else c
                }
                mismatchIndices = emptyList()
            }
        }
    }

    fun handleCardTap(idx: Int) {
        if (controller.isPaused) return
        val card = cards[idx]
        if (card.isMatched) return
        if (card.isFaceUp && !mismatchIndices.contains(idx)) return

        var workingCards = cards
        if (mismatchIndices.isNotEmpty()) {
            val pendingClose = mismatchIndices.toSet()
            workingCards = workingCards.mapIndexed { i, c ->
                if (i in pendingClose && !c.isMatched) c.copy(isFaceUp = false) else c
            }
            mismatchIndices = emptyList()
        }

        controller.onPlaySound(GameSoundEffect.TAP)
        controller.onHaptic(GameHapticType.LIGHT_TAP)

        workingCards = workingCards.mapIndexed { i, item ->
            if (i == idx) item.copy(isFaceUp = true) else item
        }

        val currentSel = selectedIndices
        if (currentSel.isEmpty()) {
            cards = workingCards
            selectedIndices = listOf(idx)
        } else {
            val firstIdx = currentSel[0]
            if (firstIdx == idx) return
            moves++
            if (workingCards[firstIdx].symbol == workingCards[idx].symbol) {
                streak++
                score += 100 + streak * 25
                controller.onScoreUpdate(score)
                controller.onPlaySound(GameSoundEffect.MERGE)
                controller.onHaptic(GameHapticType.MEDIUM_IMPACT)
                val matchedCards = workingCards.mapIndexed { i, c ->
                    if (i == firstIdx || i == idx) c.copy(isFaceUp = true, isMatched = true) else c
                }
                cards = matchedCards
                selectedIndices = emptyList()
                if (matchedCards.all { it.isMatched }) {
                    val efficiencyBonus = ((pairCount * 3 - moves).coerceAtLeast(0)) * 30
                    val total = score + efficiencyBonus
                    controller.onComplete(
                        GameCompletionResult(total, 1, true, "Cleared $pairCount pairs in $moves moves!")
                    )
                }
            } else {
                streak = 0
                cards = workingCards
                selectedIndices = emptyList()
                mismatchIndices = listOf(firstIdx, idx)
            }
        }
    }

    val cols = 4
    val rows = (cards.size + cols - 1) / cols

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Moves: $moves • Streak: ×$streak • Pairs: ${cards.count { it.isMatched } / 2}/$pairCount",
            style = MaterialTheme.typography.titleSmall.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (c in 0 until cols) {
                        val idx = r * cols + c
                        if (idx < cards.size) {
                            val card = cards[idx]
                            val revealed = card.isFaceUp || card.isMatched
                            val isMismatch = idx in mismatchIndices
                            val rotY by animateFloatAsState(
                                targetValue = if (revealed) 0f else 180f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioLowBouncy),
                                label = "mem_flip_$idx"
                            )
                            val popScale by animateFloatAsState(
                                targetValue = if (card.isMatched) 0.95f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "mem_scale_$idx"
                            )
                            val showFront = rotY <= 90f
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .scale(popScale)
                                    .graphicsLayer {
                                        rotationY = rotY
                                        cameraDistance = 12f * density
                                    }
                                    .clickable(enabled = !controller.isPaused && !card.isMatched) {
                                        handleCardTap(idx)
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    showFront && isMismatch -> Color(0xFFFB7185).copy(alpha = 0.25f)
                                    showFront && card.isMatched -> card.tint.copy(alpha = 0.28f)
                                    showFront -> card.tint.copy(alpha = 0.36f)
                                    else -> palette.cellBg
                                },
                                border = BorderStroke(
                                    width = if (isMismatch || card.isMatched) 2.dp else 1.2.dp,
                                    color = when {
                                        showFront && isMismatch -> Color(0xFFFB7185)
                                        showFront -> card.tint
                                        else -> palette.cellBorder
                                    }
                                )
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.graphicsLayer {
                                        if (!showFront) rotationY = 180f
                                    }
                                ) {
                                    Text(
                                        text = if (showFront) card.symbol else "✦",
                                        fontSize = if (showFront) (if (pairCount >= 10) 24.sp else 28.sp) else 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (showFront) {
                                            if (palette.isDark) Color.White else card.tint
                                        } else {
                                            palette.textSecondary.copy(alpha = 0.55f)
                                        }
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// 3. SLIDING PUZZLE (Animated Tile Glide + Line Slide + Swipe)
// ============================================================
@Composable
fun SlidingPuzzleGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    val size = when (controller.difficulty) {
        GameDifficulty.EASY -> 3
        GameDifficulty.MEDIUM -> 4
        GameDifficulty.HARD -> 5
    }
    var board by remember(controller.restartToken, size) {
        mutableStateOf(SlidingPuzzleEngine.createSolvableBoard(size))
    }
    var moves by remember(controller.restartToken, size) { mutableIntStateOf(0) }

    fun attemptSlide(tileIdx: Int) {
        if (controller.isPaused) return
        val (next, steps) = SlidingPuzzleEngine.trySlideLine(board, size, tileIdx) ?: return
        board = next
        moves += steps
        val liveScore = (size * 500 - moves * 6).coerceAtLeast(150)
        controller.onScoreUpdate(liveScore)
        controller.onPlaySound(GameSoundEffect.TAP)
        controller.onHaptic(GameHapticType.LIGHT_TAP)
        if (SlidingPuzzleEngine.isSolved(next)) {
            controller.onComplete(
                GameCompletionResult(liveScore, 1, true, "Solved ${size}×${size} in $moves moves!")
            )
        }
    }

    val latestAttemptSlide by rememberUpdatedState(::attemptSlide)

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(
            text = "${size}×${size} Sliding Glass • Moves: $moves",
            style = MaterialTheme.typography.titleMedium.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(palette.boardBg)
                .border(1.dp, palette.cellBorder, RoundedCornerShape(22.dp))
                .padding(8.dp)
        ) {
            val spacing = if (size >= 5) 6.dp else 8.dp
            val cellW = (maxWidth - spacing * (size - 1)) / size
            val cellH = (maxHeight - spacing * (size - 1)) / size

            for (slot in 0 until size * size) {
                val sr = slot / size
                val sc = slot % size
                Box(
                    modifier = Modifier
                        .offset(x = (cellW + spacing) * sc, y = (cellH + spacing) * sr)
                        .size(cellW, cellH)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.cellBg.copy(alpha = 0.25f))
                )
            }

            for (tileNum in 1 until size * size) {
                key(tileNum) {
                    val idx = board.indexOf(tileNum)
                    val r = idx / size
                    val c = idx % size
                    val correctSlot = tileNum == idx + 1
                    val animX by animateDpAsState(
                        targetValue = (cellW + spacing) * c,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
                        label = "slide_x_$tileNum"
                    )
                    val animY by animateDpAsState(
                        targetValue = (cellH + spacing) * r,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
                        label = "slide_y_$tileNum"
                    )

                    Surface(
                        modifier = Modifier
                            .offset(x = animX, y = animY)
                            .size(cellW, cellH)
                            .pointerInput(tileNum, controller.restartToken) {
                                var dx = 0f
                                var dy = 0f
                                var swiped = false
                                detectDragGestures(
                                    onDragStart = { dx = 0f; dy = 0f; swiped = false },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        if (swiped) return@detectDragGestures
                                        dx += amount.x
                                        dy += amount.y
                                        if (abs(dx) > 18f || abs(dy) > 18f) {
                                            val curIdx = board.indexOf(tileNum)
                                            val emptyIdx = board.indexOf(0)
                                            val tr = curIdx / size
                                            val tc = curIdx % size
                                            val er = emptyIdx / size
                                            val ec = emptyIdx % size
                                            val towardEmpty = if (abs(dx) > abs(dy)) {
                                                tr == er && ((dx > 0 && ec > tc) || (dx < 0 && ec < tc))
                                            } else {
                                                tc == ec && ((dy > 0 && er > tr) || (dy < 0 && er < tr))
                                            }
                                            if (towardEmpty) {
                                                swiped = true
                                                latestAttemptSlide(curIdx)
                                            }
                                        }
                                    }
                                )
                            }
                            .clickable(enabled = !controller.isPaused) {
                                attemptSlide(board.indexOf(tileNum))
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (correctSlot) Color(0xFF34D399).copy(alpha = if (palette.isDark) 0.34f else 0.85f)
                        else Color(0xFF8B5CF6).copy(alpha = if (palette.isDark) 0.30f else 0.82f),
                        border = BorderStroke(
                            1.3.dp,
                            if (correctSlot) Color(0xFF34D399) else Color.White.copy(alpha = 0.42f)
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tileNum.toString(),
                                fontSize = when (size) {
                                    3 -> 30.sp
                                    4 -> 22.sp
                                    else -> 17.sp
                                },
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Tap or swipe any aligned tile to glide row/column into place.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
    }
}

// ============================================================
// 4. TIC-TAC-TOE (Winning Line Highlight + Clean Mode Switch)
// ============================================================
@Composable
fun TicTacToeGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    var twoPlayerMode by remember { mutableStateOf(false) }
    var board by remember(controller.restartToken) { mutableStateOf(List(9) { "" }) }
    var currentTurn by remember(controller.restartToken) { mutableStateOf("X") }
    var wins by remember(controller.restartToken) { mutableIntStateOf(0) }
    var pendingResult by remember(controller.restartToken) { mutableStateOf<GameCompletionResult?>(null) }

    val winLine = remember(board) { TicTacToeEngine.winningLine(board) ?: emptyList() }

    LaunchedEffect(pendingResult, controller.isPaused) {
        val res = pendingResult ?: return@LaunchedEffect
        if (!controller.isPaused) {
            delay(420L)
            controller.onComplete(res)
        }
    }

    LaunchedEffect(board, currentTurn, twoPlayerMode, controller.isPaused, pendingResult) {
        if (pendingResult == null && !twoPlayerMode && currentTurn == "O" && !controller.isPaused &&
            TicTacToeEngine.winner(board) == null && !TicTacToeEngine.isDraw(board)
        ) {
            delay(260L)
            val move = TicTacToeEngine.bestAiMove(board, controller.difficulty, "O")
            if (move in 0..8) {
                val next = board.toMutableList().also { it[move] = "O" }
                board = next
                controller.onPlaySound(GameSoundEffect.TAP)
                val w = TicTacToeEngine.winner(next)
                if (w != null) {
                    pendingResult = GameCompletionResult(wins * 150, 1, false, "AI ($w) took the round!")
                } else if (TicTacToeEngine.isDraw(next)) {
                    val drawScore = wins * 150 + 50
                    controller.onScoreUpdate(drawScore)
                    pendingResult = GameCompletionResult(drawScore, 1, true, "Tactical Draw!")
                } else {
                    currentTurn = "X"
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    twoPlayerMode = !twoPlayerMode
                    board = List(9) { "" }
                    currentTurn = "X"
                    pendingResult = null
                },
                modifier = Modifier.height(44.dp)
            ) {
                Text(if (twoPlayerMode) "Mode: 2 Players" else "Mode: vs AI (${controller.difficulty.label})")
            }
            Text("Turn: $currentTurn", fontWeight = FontWeight.Bold, color = palette.textPrimary)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(palette.boardBg)
                .border(1.dp, palette.cellBorder, RoundedCornerShape(24.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (r in 0 until 3) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (c in 0 until 3) {
                        val idx = r * 3 + c
                        val mark = board[idx]
                        val inWinLine = idx in winLine
                        val cellBg by animateColorAsState(
                            targetValue = when {
                                inWinLine -> Color(0xFFFBBF24).copy(alpha = 0.38f)
                                mark == "X" -> Color(0xFF8B5CF6).copy(alpha = if (palette.isDark) 0.25f else 0.16f)
                                mark == "O" -> Color(0xFFF472B6).copy(alpha = if (palette.isDark) 0.25f else 0.16f)
                                else -> palette.cellBg
                            },
                            label = "ttt_bg_$idx"
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable(
                                    enabled = mark.isEmpty() && pendingResult == null && !controller.isPaused &&
                                        (twoPlayerMode || currentTurn == "X")
                                ) {
                                    val next = board.toMutableList().also { it[idx] = currentTurn }
                                    board = next
                                    controller.onPlaySound(GameSoundEffect.TAP)
                                    controller.onHaptic(GameHapticType.LIGHT_TAP)
                                    val w = TicTacToeEngine.winner(next)
                                    if (w != null) {
                                        if (w == "X" || twoPlayerMode) wins++
                                        val roundScore = wins * 150
                                        controller.onScoreUpdate(roundScore)
                                        pendingResult = GameCompletionResult(roundScore, 1, true, "Player $w wins!")
                                    } else if (TicTacToeEngine.isDraw(next)) {
                                        val drawScore = wins * 150 + 50
                                        controller.onScoreUpdate(drawScore)
                                        pendingResult = GameCompletionResult(drawScore, 1, true, "It's a Draw!")
                                    } else {
                                        currentTurn = if (currentTurn == "X") "O" else "X"
                                    }
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = cellBg,
                            border = BorderStroke(
                                if (inWinLine) 2.5.dp else 1.5.dp,
                                if (inWinLine) Color(0xFFFBBF24) else palette.cellBorder
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mark,
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (mark == "X") Color(0xFF8B5CF6) else Color(0xFFF472B6)
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                board = List(9) { "" }
                currentTurn = "X"
                pendingResult = null
            },
            modifier = Modifier.height(48.dp)
        ) {
            Text("Clear Board")
        }
    }
}
