package com.aagstudios.glassvibe.games.arcade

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.aagstudios.glassvibe.games.GameCompletionResult
import com.aagstudios.glassvibe.games.GameController
import com.aagstudios.glassvibe.games.GameDifficulty
import com.aagstudios.glassvibe.games.GameHapticType
import com.aagstudios.glassvibe.games.GameSoundEffect
import com.aagstudios.glassvibe.games.rememberGameThemePalette
import com.aagstudios.glassvibe.ui.components.tabular
import kotlin.math.roundToInt
import kotlin.random.Random

// ============================================================
// PURE KOTLIN ENGINES (JVM Testable)
// ============================================================
data class SudokuBoard(
    val size: Int,
    val boxRows: Int,
    val boxCols: Int,
    val solution: List<Int>,
    val fixedMask: List<Boolean>,
    val values: List<Int>
)

object SudokuMiniEngine {
    fun generate(size: Int = 4, removeCount: Int = 7, seed: Long = System.currentTimeMillis()): SudokuBoard {
        val random = Random(seed)
        val boxRows = 2
        val boxCols = if (size == 6) 3 else 2
        val base = if (size == 6) {
            listOf(
                1, 2, 3, 4, 5, 6,
                4, 5, 6, 1, 2, 3,
                2, 3, 1, 5, 6, 4,
                5, 6, 4, 2, 3, 1,
                3, 1, 2, 6, 4, 5,
                6, 4, 5, 3, 1, 2
            )
        } else {
            listOf(
                1, 2, 3, 4,
                3, 4, 1, 2,
                2, 1, 4, 3,
                4, 3, 2, 1
            )
        }
        val perm = (1..size).shuffled(random)
        val rowOrder = if (size == 6) {
            listOf(0, 1).shuffled(random) + listOf(2, 3).shuffled(random) + listOf(4, 5).shuffled(random)
        } else {
            listOf(0, 1).shuffled(random) + listOf(2, 3).shuffled(random)
        }
        val solution = MutableList(size * size) { 0 }
        for (r in 0 until size) {
            for (c in 0 until size) {
                val orig = base[rowOrder[r] * size + c]
                solution[r * size + c] = perm[orig - 1]
            }
        }
        val removeIndices = solution.indices.shuffled(random).take(removeCount.coerceIn(2, size * size - size))
            .toSet()
        val fixedMask = solution.indices.map { !removeIndices.contains(it) }
        val values = solution.mapIndexed { idx, v -> if (fixedMask[idx]) v else 0 }
        return SudokuBoard(size, boxRows, boxCols, solution, fixedMask, values)
    }

    fun isValidBoard(board: SudokuBoard): Boolean {
        val n = board.size
        if (board.values.any { it !in 1..n }) return false
        for (r in 0 until n) {
            val rowSet = (0 until n).map { c -> board.values[r * n + c] }.toSet()
            if (rowSet.size != n) return false
        }
        for (c in 0 until n) {
            val colSet = (0 until n).map { r -> board.values[r * n + c] }.toSet()
            if (colSet.size != n) return false
        }
        for (br in 0 until n step board.boxRows) {
            for (bc in 0 until n step board.boxCols) {
                val boxVals = mutableSetOf<Int>()
                for (dr in 0 until board.boxRows) {
                    for (dc in 0 until board.boxCols) {
                        boxVals.add(board.values[(br + dr) * n + (bc + dc)])
                    }
                }
                if (boxVals.size != n) return false
            }
        }
        return true
    }

    fun hasConflictAt(board: SudokuBoard, idx: Int): Boolean {
        val v = board.values[idx]
        if (v == 0) return false
        val n = board.size
        val r = idx / n
        val c = idx % n
        for (cc in 0 until n) {
            if (cc != c && board.values[r * n + cc] == v) return true
        }
        for (rr in 0 until n) {
            if (rr != r && board.values[rr * n + c] == v) return true
        }
        val br = (r / board.boxRows) * board.boxRows
        val bc = (c / board.boxCols) * board.boxCols
        for (dr in 0 until board.boxRows) {
            for (dc in 0 until board.boxCols) {
                val other = (br + dr) * n + (bc + dc)
                if (other != idx && board.values[other] == v) return true
            }
        }
        return false
    }
}

enum class LetterMatch { EXACT, PRESENT, ABSENT }

object WordPuzzleEngine {
    val wordBank = listOf(
        "GLASS", "FLUID", "WATER", "SPARK", "CLOUD", "PRISM", "SHINE", "CLEAR",
        "WAVES", "FROST", "PEARL", "STONE", "LIGHT", "ORBIT", "BLAZE", "PULSE",
        "DRIFT", "CORAL", "OCEAN", "BLOOM", "CROWN", "DREAM", "FLAME", "GLEAM",
        "HOVER", "LUNAR", "MAGIC", "NOBLE", "QUEST", "RIVER", "SHADE", "SOLAR",
        "TIDAL", "VAPOR", "ZESTY"
    )

    fun evaluateGuess(guess: String, target: String): List<LetterMatch> {
        val g = guess.uppercase()
        val t = target.uppercase()
        val result = MutableList(5) { LetterMatch.ABSENT }
        val remainingCounts = mutableMapOf<Char, Int>()
        for (i in 0 until 5) {
            if (g[i] == t[i]) {
                result[i] = LetterMatch.EXACT
            } else {
                remainingCounts[t[i]] = (remainingCounts[t[i]] ?: 0) + 1
            }
        }
        for (i in 0 until 5) {
            if (result[i] == LetterMatch.EXACT) continue
            val ch = g[i]
            val avail = remainingCounts[ch] ?: 0
            if (avail > 0) {
                result[i] = LetterMatch.PRESENT
                remainingCounts[ch] = avail - 1
            }
        }
        return result
    }
}

data class BlockShape(val name: String, val cells: List<Pair<Int, Int>>, val color: Color)

object BlockPuzzleEngine {
    val shapes = listOf(
        BlockShape("Dot", listOf(0 to 0), Color(0xFF9C9C9C)),
        BlockShape("Bar2", listOf(0 to 0, 0 to 1), Color(0xFFA1A1A1)),
        BlockShape("Col2", listOf(0 to 0, 1 to 0), Color(0xFFA1A1A1)),
        BlockShape("Bar3", listOf(0 to 0, 0 to 1, 0 to 2), Color(0xFF808080)),
        BlockShape("Col3", listOf(0 to 0, 1 to 0, 2 to 0), Color(0xFF808080)),
        BlockShape("Square2", listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1), Color(0xFFA0A0A0)),
        BlockShape("Corner", listOf(0 to 0, 1 to 0, 1 to 1), Color(0xFFA7A7A7)),
        BlockShape("LShape", listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1), Color(0xFF797979)),
        BlockShape("TShape", listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1), Color(0xFF757575))
    )

    fun canPlace(board: List<Int>, size: Int, shape: BlockShape, anchorR: Int, anchorC: Int): Boolean {
        return shape.cells.all { (dr, dc) ->
            val r = anchorR + dr
            val c = anchorC + dc
            r in 0 until size && c in 0 until size && board[r * size + c] == 0
        }
    }

    fun placeAndClear(
        board: List<Int>,
        size: Int,
        shape: BlockShape,
        anchorR: Int,
        anchorC: Int,
        colorTag: Int = 1
    ): Triple<List<Int>, Int, Int> {
        val next = board.toMutableList()
        shape.cells.forEach { (dr, dc) ->
            next[(anchorR + dr) * size + (anchorC + dc)] = colorTag
        }
        val fullRows = (0 until size).filter { r -> (0 until size).all { c -> next[r * size + c] != 0 } }
        val fullCols = (0 until size).filter { c -> (0 until size).all { r -> next[r * size + c] != 0 } }
        fullRows.forEach { r -> for (c in 0 until size) next[r * size + c] = 0 }
        fullCols.forEach { c -> for (r in 0 until size) next[r * size + c] = 0 }
        val clearedLines = fullRows.size + fullCols.size
        val scoreGain = shape.cells.size * 10 + clearedLines * 100 + if (clearedLines > 1) clearedLines * 40 else 0
        return Triple(next, scoreGain, clearedLines)
    }

    fun canPlaceAny(board: List<Int>, size: Int, tray: List<BlockShape?>): Boolean {
        return tray.filterNotNull().any { shape ->
            (0 until size).any { r ->
                (0 until size).any { c -> canPlace(board, size, shape, r, c) }
            }
        }
    }
}

object NumberMergeEngine {
    fun findCluster(board: List<Int>, size: Int, startIdx: Int): List<Int> {
        val target = board[startIdx]
        if (target <= 0) return emptyList()
        val visited = mutableSetOf<Int>()
        val queue = ArrayDeque<Int>()
        queue.add(startIdx)
        visited.add(startIdx)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val r = cur / size
            val c = cur % size
            val neighbors = listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
            neighbors.forEach { (nr, nc) ->
                if (nr in 0 until size && nc in 0 until size) {
                    val ni = nr * size + nc
                    if (!visited.contains(ni) && board[ni] == target) {
                        visited.add(ni)
                        queue.add(ni)
                    }
                }
            }
        }
        return visited.toList()
    }

    fun mergeAt(board: List<Int>, size: Int, tapIdx: Int, random: Random = Random.Default): Triple<List<Int>, Int, Boolean> {
        val cluster = findCluster(board, size, tapIdx)
        if (cluster.size < 2) return Triple(board, 0, false)
        val mergedValue = board[tapIdx] + 1
        val next = board.toMutableList()
        cluster.forEach { next[it] = 0 }
        next[tapIdx] = mergedValue
        // Gravity drop down
        for (c in 0 until size) {
            val colVals = (size - 1 downTo 0).map { r -> next[r * size + c] }.filter { it > 0 }.toMutableList()
            while (colVals.size < size) {
                colVals.add(random.nextInt(1, 5))
            }
            for (i in 0 until size) {
                next[(size - 1 - i) * size + c] = colVals[i]
            }
        }
        val gain = cluster.size * mergedValue * 20
        return Triple(next, gain, true)
    }

    fun hasAnyMerge(board: List<Int>, size: Int): Boolean {
        for (idx in board.indices) {
            if (findCluster(board, size, idx).size >= 2) return true
        }
        return false
    }
}

// ============================================================
// 5. SUDOKU MINI (Peer/Digit Highlight + Zero-Clip Number Pad + Light/Dark)
// ============================================================
@Composable
fun SudokuMiniGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    val size = if (controller.difficulty == GameDifficulty.HARD) 6 else 4
    val removeCount = when (controller.difficulty) {
        GameDifficulty.EASY -> 6
        GameDifficulty.MEDIUM -> 9
        GameDifficulty.HARD -> 16
    }
    val seed = remember(controller.restartToken, controller.isDailyChallenge, size) {
        if (controller.isDailyChallenge) {
            com.aagstudios.glassvibe.repository.GameProgressRepository.todayDateKey().hashCode().toLong() + size
        } else {
            System.currentTimeMillis()
        }
    }
    var board by remember(seed) { mutableStateOf(SudokuMiniEngine.generate(size, removeCount, seed)) }
    var selectedCell by remember(seed) { mutableIntStateOf(board.fixedMask.indexOfFirst { !it }) }

    val selectedVal = if (selectedCell in board.values.indices) board.values[selectedCell] else 0
    val selR = if (selectedCell >= 0) selectedCell / size else -1
    val selC = if (selectedCell >= 0) selectedCell % size else -1
    val selBoxR = if (selR >= 0) selR / board.boxRows else -1
    val selBoxC = if (selC >= 0) selC / board.boxCols else -1

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (controller.isDailyChallenge) "Daily ${size}×${size} Challenge" else "${size}×${size} Logic Grid",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.textSecondary
        )

        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.boardBg)
                .border(1.dp, palette.cellBorder, RoundedCornerShape(20.dp))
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
                            val v = board.values[idx]
                            val fixed = board.fixedMask[idx]
                            val conflict = SudokuMiniEngine.hasConflictAt(board, idx)
                            val boxShade = ((r / board.boxRows) + (c / board.boxCols)) % 2 == 0
                            val isSelected = selectedCell == idx
                            val isPeer = selectedCell >= 0 && !isSelected && (
                                r == selR || c == selC || (r / board.boxRows == selBoxR && c / board.boxCols == selBoxC)
                            )
                            val isSameDigit = selectedVal > 0 && v == selectedVal && !isSelected
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .testTag("sudoku_cell_${r}_$c")
                                    .clickable(enabled = !controller.isPaused) {
                                        selectedCell = idx
                                        controller.onPlaySound(GameSoundEffect.TAP)
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected -> Color(0xFF808080).copy(alpha = if (palette.isDark) 0.36f else 0.28f)
                                    conflict -> Color(0xFF797979).copy(alpha = 0.28f)
                                    isSameDigit -> Color(0xFF9C9C9C).copy(alpha = if (palette.isDark) 0.24f else 0.18f)
                                    isPeer -> Color(0xFF9C9C9C).copy(alpha = if (palette.isDark) 0.10f else 0.09f)
                                    fixed -> if (boxShade) palette.cellBgAlt else palette.cellBg
                                    else -> if (boxShade) palette.cellBg else palette.boardBg
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = when {
                                        isSelected -> Color(0xFF808080)
                                        conflict -> Color(0xFF797979)
                                        else -> palette.cellBorder
                                    }
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (v == 0) "" else v.toString(),
                                        fontSize = if (size == 4) 24.sp else 18.sp,
                                        fontWeight = if (fixed) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = when {
                                            conflict -> Color(0xFF5D5D5D)
                                            fixed -> palette.textPrimary
                                            else -> if (palette.isDark) Color(0xFFC3C3C3) else Color(0xFF656565)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val canEditSelected = selectedCell in board.values.indices && !board.fixedMask[selectedCell] && !controller.isPaused
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (1..size).forEach { num ->
                Button(
                    onClick = {
                        if (canEditSelected) {
                            val nextVals = board.values.toMutableList().also { it[selectedCell] = num }
                            val updated = board.copy(values = nextVals)
                            board = updated
                            controller.onPlaySound(GameSoundEffect.TAP)
                            controller.onHaptic(GameHapticType.LIGHT_TAP)
                            val filledCount = nextVals.count { it > 0 }
                            controller.onScoreUpdate(filledCount * 25)
                            if (SudokuMiniEngine.isValidBoard(updated)) {
                                val finalScore = size * 160 + (if (controller.isDailyChallenge) 250 else 0)
                                controller.onPlaySound(GameSoundEffect.SUCCESS)
                                controller.onHaptic(GameHapticType.SUCCESS_PULSE)
                                controller.onComplete(
                                    GameCompletionResult(finalScore, 1, true, "Sudoku ${size}×${size} solved!")
                                )
                            }
                        }
                    },
                    enabled = canEditSelected,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sudoku_num_$num"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(num.toString(), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
            OutlinedButton(
                onClick = {
                    if (canEditSelected) {
                        val nextVals = board.values.toMutableList().also { it[selectedCell] = 0 }
                        board = board.copy(values = nextVals)
                        controller.onPlaySound(GameSoundEffect.TAP)
                    }
                },
                enabled = canEditSelected,
                modifier = Modifier.weight(1f).height(48.dp).testTag("sudoku_erase_btn"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("⌫", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

// ============================================================
// 6. WORD PUZZLE (Responsive Tiles + 48dp Keys + Valid Dictionary)
// ============================================================
@Composable
fun WordPuzzleGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    val targetWord = remember(controller.restartToken, controller.isDailyChallenge) {
        if (controller.isDailyChallenge) {
            val idx = Math.floorMod(com.aagstudios.glassvibe.repository.GameProgressRepository.todayDateKey().hashCode(), WordPuzzleEngine.wordBank.size)
            WordPuzzleEngine.wordBank[idx]
        } else {
            WordPuzzleEngine.wordBank.random()
        }
    }
    var guesses by remember(targetWord, controller.restartToken) { mutableStateOf<List<String>>(emptyList()) }
    var currentGuess by remember(targetWord, controller.restartToken) { mutableStateOf("") }
    var message by remember(targetWord, controller.restartToken) { mutableStateOf("Guess the 5-letter glass word") }
    var warnFlash by remember(targetWord, controller.restartToken) { mutableStateOf(false) }

    val letterBestMatch = remember(guesses, targetWord) {
        val map = mutableMapOf<Char, LetterMatch>()
        guesses.forEach { g ->
            val eval = WordPuzzleEngine.evaluateGuess(g, targetWord)
            g.forEachIndexed { idx, ch ->
                val cur = map[ch]
                val next = eval[idx]
                if (cur == null || next.ordinal < cur.ordinal) map[ch] = next
            }
        }
        map
    }

    fun submitGuess() {
        if (controller.isPaused) return
        if (currentGuess.length != 5) {
            message = "Enter 5 letters first (${currentGuess.length}/5)"
            warnFlash = true
            controller.onHaptic(GameHapticType.ERROR_BUZZ)
            return
        }
        warnFlash = false
        val nextGuesses = guesses + currentGuess
        guesses = nextGuesses
        val won = currentGuess == targetWord
        currentGuess = ""
        if (won) {
            val score = (7 - nextGuesses.size) * 180 + if (controller.isDailyChallenge) 200 else 0
            controller.onScoreUpdate(score)
            controller.onPlaySound(GameSoundEffect.SUCCESS)
            controller.onHaptic(GameHapticType.SUCCESS_PULSE)
            controller.onComplete(GameCompletionResult(score, 1, true, "Solved $targetWord in ${nextGuesses.size}/6 tries!"))
        } else if (nextGuesses.size >= 6) {
            controller.onPlaySound(GameSoundEffect.FAIL)
            controller.onHaptic(GameHapticType.ERROR_BUZZ)
            controller.onComplete(GameCompletionResult(50, 1, false, "The word was $targetWord"))
        } else {
            controller.onPlaySound(GameSoundEffect.MERGE)
            controller.onHaptic(GameHapticType.LIGHT_TAP)
            message = "${6 - nextGuesses.size} tries left"
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (controller.isDailyChallenge) "Daily Word • $message" else message,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (warnFlash) Color(0xFF797979) else palette.textSecondary
        )

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val cellDp = minOf((maxWidth - 24.dp) / 5f, (maxHeight - 30.dp) / 6f, 50.dp).coerceAtLeast(32.dp)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                for (r in 0 until 6) {
                    val word = when {
                        r < guesses.size -> guesses[r]
                        r == guesses.size -> currentGuess.padEnd(5, ' ')
                        else -> "     "
                    }
                    val eval = if (r < guesses.size) WordPuzzleEngine.evaluateGuess(guesses[r], targetWord) else null
                    val isActiveRow = r == guesses.size
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (c in 0 until 5) {
                            val match = eval?.get(c)
                            val bg = when (match) {
                                LetterMatch.EXACT -> Color(0xFF666666)
                                LetterMatch.PRESENT -> Color(0xFF878787)
                                LetterMatch.ABSENT -> if (palette.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF727272)
                                null -> if (isActiveRow && word[c] != ' ') palette.cellBgAlt else palette.cellBg
                            }
                            val letterTint = if (match != null) Color.White else palette.textPrimary
                            Surface(
                                modifier = Modifier.size(cellDp),
                                shape = RoundedCornerShape(10.dp),
                                color = bg,
                                border = BorderStroke(
                                    if (isActiveRow && c == currentGuess.length) 1.8.dp else 1.dp,
                                    if (isActiveRow && c == currentGuess.length) Color(0xFF808080) else palette.cellBorder
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = word[c].toString().trim(),
                                        fontSize = (cellDp.value * 0.43f).sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = letterTint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            rows.forEachIndexed { rowIdx, keys ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (rowIdx == 2) {
                        KeyCap("GO", Color(0xFF666666), Color.White, Modifier.weight(1.5f).testTag("word_go_btn")) {
                            submitGuess()
                        }
                    }
                    keys.forEach { ch ->
                        val match = letterBestMatch[ch]
                        val bg = when (match) {
                            LetterMatch.EXACT -> Color(0xFF666666)
                            LetterMatch.PRESENT -> Color(0xFF878787)
                            LetterMatch.ABSENT -> if (palette.isDark) Color.Black.copy(alpha = 0.42f) else Color(0xFFA1A1A1)
                            null -> palette.cellBgAlt
                        }
                        val fg = if (match != null) Color.White else palette.textPrimary
                        KeyCap(ch.toString(), bg, fg, Modifier.weight(1f)) {
                            if (currentGuess.length < 5 && !controller.isPaused) {
                                warnFlash = false
                                currentGuess += ch
                                controller.onPlaySound(GameSoundEffect.TAP)
                                controller.onHaptic(GameHapticType.LIGHT_TAP)
                            }
                        }
                    }
                    if (rowIdx == 2) {
                        KeyCap("⌫", Color(0xFF5D5D5D), Color.White, Modifier.weight(1.5f).testTag("word_backspace_btn")) {
                            if (currentGuess.isNotEmpty() && !controller.isPaused) {
                                warnFlash = false
                                currentGuess = currentGuess.dropLast(1)
                                controller.onPlaySound(GameSoundEffect.TAP)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyCap(label: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(48.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = fg)
        }
    }
}

// ============================================================
// 7. BLOCK PUZZLE (8x8 — Drag & Drop + Ghost Preview + Tap Fallback)
// ============================================================
@Composable
fun BlockPuzzleGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    val size = 8
    var board by remember(controller.restartToken) { mutableStateOf(List(size * size) { 0 }) }
    var tray by remember(controller.restartToken) {
        mutableStateOf<List<BlockShape?>>(List(3) { BlockPuzzleEngine.shapes.random() })
    }
    var selectedTrayIdx by remember(controller.restartToken) { mutableIntStateOf(0) }
    var score by remember(controller.restartToken) { mutableIntStateOf(0) }

    // Drag-and-drop state
    var stageOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var boardOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var boardSizePx by remember { mutableStateOf(IntSize.Zero) }
    var draggingTrayIdx by remember(controller.restartToken) { mutableIntStateOf(-1) }
    var dragFingerInRoot by remember(controller.restartToken) { mutableStateOf(Offset.Zero) }
    val trayCoords = remember { Array<LayoutCoordinates?>(3) { null } }
    val density = LocalDensity.current
    val thumbLiftPx = with(density) { 64.dp.toPx() }

    LaunchedEffect(controller.isPaused) {
        if (controller.isPaused) {
            draggingTrayIdx = -1
        }
    }

    val draggingShape = if (draggingTrayIdx in 0..2) tray[draggingTrayIdx] else null
    val hoverAnchor: Pair<Int, Int>? = remember(draggingShape, dragFingerInRoot, boardOriginInRoot, boardSizePx) {
        if (draggingShape == null || boardSizePx.width <= 0 || boardSizePx.height <= 0) {
            null
        } else {
            val maxR = draggingShape.cells.maxOf { it.first }
            val maxC = draggingShape.cells.maxOf { it.second }
            val cellW = boardSizePx.width.toFloat() / size
            val cellH = boardSizePx.height.toFloat() / size
            // Center the piece above the thumb
            val localCenterX = dragFingerInRoot.x - boardOriginInRoot.x
            val localCenterY = (dragFingerInRoot.y - thumbLiftPx) - boardOriginInRoot.y
            val anchorC = (localCenterX / cellW - (maxC + 1) / 2f + 0.5f).roundToInt()
            val anchorR = (localCenterY / cellH - (maxR + 1) / 2f + 0.5f).roundToInt()
            if (anchorR in -2..size && anchorC in -2..size) anchorR to anchorC else null
        }
    }
    val canPlaceHover = remember(hoverAnchor, draggingShape, board) {
        hoverAnchor != null && draggingShape != null &&
            BlockPuzzleEngine.canPlace(board, size, draggingShape, hoverAnchor.first, hoverAnchor.second)
    }
    val ghostCells: Set<Pair<Int, Int>> = remember(hoverAnchor, draggingShape, canPlaceHover) {
        if (hoverAnchor != null && draggingShape != null && canPlaceHover) {
            draggingShape.cells.map { (dr, dc) -> (hoverAnchor.first + dr) to (hoverAnchor.second + dc) }.toSet()
        } else emptySet()
    }
    val clearPreviewRowsCols: Pair<Set<Int>, Set<Int>> = remember(ghostCells, board, canPlaceHover) {
        if (!canPlaceHover || ghostCells.isEmpty()) {
            emptySet<Int>() to emptySet()
        } else {
            val sim = board.toMutableList()
            ghostCells.forEach { (r, c) -> sim[r * size + c] = 1 }
            val rows = (0 until size).filter { r -> (0 until size).all { c -> sim[r * size + c] != 0 } }.toSet()
            val cols = (0 until size).filter { c -> (0 until size).all { r -> sim[r * size + c] != 0 } }.toSet()
            rows to cols
        }
    }

    fun placePiece(trayIdx: Int, anchorR: Int, anchorC: Int): Boolean {
        val shape = tray.getOrNull(trayIdx) ?: return false
        if (!BlockPuzzleEngine.canPlace(board, size, shape, anchorR, anchorC)) {
            controller.onHaptic(GameHapticType.ERROR_BUZZ)
            return false
        }
        val colorId = BlockPuzzleEngine.shapes.indexOf(shape).coerceAtLeast(0) + 1
        val (nextBoard, gain, cleared) = BlockPuzzleEngine.placeAndClear(board, size, shape, anchorR, anchorC, colorId)
        board = nextBoard
        score += gain
        controller.onScoreUpdate(score)
        controller.onPlaySound(if (cleared > 0) GameSoundEffect.MERGE else GameSoundEffect.TAP)
        controller.onHaptic(if (cleared > 0) GameHapticType.MEDIUM_IMPACT else GameHapticType.LIGHT_TAP)

        val nextTray = tray.toMutableList().also { it[trayIdx] = null }
        val refreshed = if (nextTray.all { it == null }) {
            List(3) { BlockPuzzleEngine.shapes.random() }
        } else nextTray
        tray = refreshed
        selectedTrayIdx = refreshed.indexOfFirst { it != null }.coerceAtLeast(0)

        if (!BlockPuzzleEngine.canPlaceAny(nextBoard, size, refreshed)) {
            controller.onPlaySound(GameSoundEffect.FAIL)
            controller.onComplete(
                GameCompletionResult(score, 1, score >= 350, "Board full! Final score: $score")
            )
        }
        return true
    }

    val latestHoverAnchor by rememberUpdatedState(hoverAnchor)
    val latestPlacePiece by rememberUpdatedState(::placePiece)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { stageOriginInRoot = it.positionInRoot() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Drag a block onto the grid (or select & tap a cell)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary
            )

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.boardBg)
                    .border(1.dp, palette.cellBorder, RoundedCornerShape(18.dp))
                    .padding(6.dp)
                    .onGloballyPositioned { coords ->
                        boardOriginInRoot = coords.positionInRoot()
                        boardSizePx = coords.size
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (r in 0 until size) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (c in 0 until size) {
                                val cellVal = board[r * size + c]
                                val isGhost = ghostCells.contains(r to c)
                                val willClear = clearPreviewRowsCols.first.contains(r) || clearPreviewRowsCols.second.contains(c)
                                val baseColor = when {
                                    isGhost && draggingShape != null -> draggingShape.color.copy(alpha = 0.65f)
                                    cellVal > 0 -> BlockPuzzleEngine.shapes[(cellVal - 1) % BlockPuzzleEngine.shapes.size].color.copy(
                                        alpha = if (willClear) 0.95f else 0.78f
                                    )
                                    else -> palette.cellBg
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clickable(enabled = !controller.isPaused) {
                                            placePiece(selectedTrayIdx, r, c)
                                        },
                                    shape = RoundedCornerShape(6.dp),
                                    color = baseColor,
                                    border = BorderStroke(
                                        width = if (willClear || isGhost) 1.6.dp else 0.8.dp,
                                        color = when {
                                            willClear -> Color(0xFFBFBFBF)
                                            isGhost -> Color.White
                                            else -> palette.cellBorder
                                        }
                                    )
                                ) {}
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(94.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                tray.forEachIndexed { idx, shape ->
                    val isSel = selectedTrayIdx == idx && shape != null
                    val isDraggingThis = draggingTrayIdx == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .onGloballyPositioned { trayCoords[idx] = it }
                            .pointerInput(idx, shape, controller.isPaused, controller.restartToken) {
                                if (shape == null || controller.isPaused) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        if (controller.isPaused) return@detectDragGestures
                                        selectedTrayIdx = idx
                                        draggingTrayIdx = idx
                                        val rootPos = trayCoords[idx]?.localToRoot(startOffset) ?: Offset.Zero
                                        dragFingerInRoot = rootPos
                                        controller.onHaptic(GameHapticType.LIGHT_TAP)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val rootPos = trayCoords[idx]?.localToRoot(change.position) ?: Offset.Zero
                                        dragFingerInRoot = rootPos
                                    },
                                    onDragEnd = {
                                        val anchor = latestHoverAnchor
                                        if (anchor != null && !controller.isPaused) {
                                            latestPlacePiece(idx, anchor.first, anchor.second)
                                        }
                                        draggingTrayIdx = -1
                                    },
                                    onDragCancel = { draggingTrayIdx = -1 }
                                )
                            }
                            .clickable(enabled = shape != null && !controller.isPaused) {
                                selectedTrayIdx = idx
                                controller.onPlaySound(GameSoundEffect.TAP)
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSel) (shape?.color ?: Color(0xFF7C7C7C)).copy(alpha = 0.22f) else palette.cellBg,
                        border = BorderStroke(
                            if (isSel) 2.dp else 1.dp,
                            if (isSel) (shape?.color ?: Color(0xFFA0A0A0)) else palette.cellBorder
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (shape != null && !isDraggingThis) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    for (r in 0..2) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            for (c in 0..2) {
                                                val has = shape.cells.contains(r to c)
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(if (has) shape.color else Color.Transparent)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (shape == null) {
                                Text("Placed", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Floating dragged piece preview above finger when outside/over board
        if (draggingShape != null && !canPlaceHover) {
            val maxR = draggingShape.cells.maxOf { it.first }
            val maxC = draggingShape.cells.maxOf { it.second }
            val previewCell = 26.dp
            val halfW = with(density) { (previewCell * (maxC + 1) / 2f).toPx() }
            val halfH = with(density) { (previewCell * (maxR + 1) / 2f).toPx() }
            Box(
                modifier = Modifier
                    .zIndex(10f)
                    .offset {
                        IntOffset(
                            (dragFingerInRoot.x - stageOriginInRoot.x - halfW).roundToInt(),
                            (dragFingerInRoot.y - stageOriginInRoot.y - thumbLiftPx - halfH - 56).roundToInt()
                        )
                    }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (r in 0..maxR) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (c in 0..maxC) {
                                val has = draggingShape.cells.contains(r to c)
                                Box(
                                    modifier = Modifier
                                        .size(previewCell)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (has) draggingShape.color.copy(alpha = 0.85f) else Color.Transparent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// 8. NUMBER MERGE (Cluster Cascade — Difficulty Scaling & Cluster Hints)
// ============================================================
@Composable
fun NumberMergeGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    val size = if (controller.difficulty == GameDifficulty.HARD) 6 else 5
    val maxStartNum = when (controller.difficulty) {
        GameDifficulty.EASY -> 4 // 1..3
        GameDifficulty.MEDIUM -> 5 // 1..4
        GameDifficulty.HARD -> 6 // 1..5
    }
    var board by remember(controller.restartToken, size, maxStartNum) {
        var b: List<Int>
        do {
            b = List(size * size) { Random.nextInt(1, maxStartNum) }
        } while (!NumberMergeEngine.hasAnyMerge(b, size))
        mutableStateOf(b)
    }
    var score by remember(controller.restartToken, size, maxStartNum) { mutableIntStateOf(0) }
    var hintMessage by remember(controller.restartToken, size, maxStartNum) {
        mutableStateOf("Tap any highlighted group of 2+ matching tiles")
    }

    val tileColors = remember {
        listOf(
            Color(0xFF656565), Color(0xFF808080), Color(0xFFA7A7A7),
            Color(0xFF7C7C7C), Color(0xFF828282), Color(0xFF777777),
            Color(0xFF858585), Color(0xFF878787)
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(
            text = hintMessage,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.textSecondary
        )

        Box(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(palette.boardBg)
                .border(1.dp, palette.cellBorder, RoundedCornerShape(22.dp))
                .padding(8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until size) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (c in 0 until size) {
                            val idx = r * size + c
                            val v = board[idx]
                            val tint = tileColors[(v - 1).coerceAtLeast(0) % tileColors.size]
                            val hasNeighborMatch = listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1).any { (nr, nc) ->
                                nr in 0 until size && nc in 0 until size && board[nr * size + nc] == v
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .testTag("nummerge_cell_${r}_$c")
                                    .clickable(enabled = !controller.isPaused) {
                                        val (next, gain, merged) = NumberMergeEngine.mergeAt(board, size, idx)
                                        if (merged) {
                                            board = next
                                            score += gain
                                            hintMessage = "Merged into tier ${v + 1}! (+$gain pts)"
                                            controller.onScoreUpdate(score)
                                            controller.onPlaySound(GameSoundEffect.MERGE)
                                            controller.onHaptic(GameHapticType.MEDIUM_IMPACT)
                                            if (!NumberMergeEngine.hasAnyMerge(next, size)) {
                                                val top = next.maxOrNull() ?: 1
                                                controller.onComplete(
                                                    GameCompletionResult(score, 1, score >= 400, "No pairs left! Highest tier: $top")
                                                )
                                            }
                                        } else {
                                            hintMessage = "Need 2+ adjacent matching numbers!"
                                            controller.onHaptic(GameHapticType.ERROR_BUZZ)
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = tint.copy(alpha = if (hasNeighborMatch) 0.78f else 0.42f),
                                border = BorderStroke(
                                    width = if (hasNeighborMatch) 2.dp else 1.dp,
                                    color = if (hasNeighborMatch) Color.White.copy(alpha = 0.82f) else tint.copy(alpha = 0.75f)
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = v.toString(),
                                        style = MaterialTheme.typography.titleMedium.tabular(),
                                        fontSize = if (size == 6) 19.sp else 22.sp,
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
}
