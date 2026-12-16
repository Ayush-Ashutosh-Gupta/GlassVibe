package com.aagstudios.glassvibe.widgets

import com.aagstudios.glassvibe.games.GameDifficulty
import com.aagstudios.glassvibe.games.arcade.NumberMergeEngine
import com.aagstudios.glassvibe.games.arcade.SudokuBoard
import com.aagstudios.glassvibe.games.arcade.SudokuMiniEngine
import com.aagstudios.glassvibe.games.arcade.TicTacToeEngine
import kotlin.random.Random

/**
 * Pure Kotlin state models and discrete transition logic for all 6 interactive
 * home-screen game widgets. Zero background loops; every user tap computes the
 * next state deterministically and persists per-appWidgetId via [WidgetMiniGameStore].
 */

// ------------------------------------------------------------------
// 1. TIC-TAC-TOE (3x3)
// ------------------------------------------------------------------
data class TicTacToeWidgetState(
    val cells: List<String> = List(9) { "" },
    val passAndPlay: Boolean = false,
    val currentTurn: String = "X",
    val xWins: Int = 0,
    val oWins: Int = 0,
    val draws: Int = 0,
    val winner: String? = null,
    val isDraw: Boolean = false
) {
    val isFinished: Boolean get() = winner != null || isDraw

    fun statusSummary(): String = when {
        winner != null -> "$winner Wins!"
        isDraw -> "Draw Game"
        passAndPlay -> "$currentTurn Turn • 2P"
        else -> "Your Turn (X)"
    }
}

object TicTacToeWidgetEngine {
    fun tapCell(state: TicTacToeWidgetState, index: Int): TicTacToeWidgetState {
        if (index !in 0..8 || state.isFinished || state.cells[index].isNotEmpty()) return state

        val next = state.cells.toMutableList()
        val mark = if (state.passAndPlay) state.currentTurn else "X"
        next[index] = mark

        val w1 = TicTacToeEngine.winner(next)
        if (w1 != null) {
            return state.copy(
                cells = next,
                winner = w1,
                xWins = state.xWins + if (w1 == "X") 1 else 0,
                oWins = state.oWins + if (w1 == "O") 1 else 0
            )
        }
        if (TicTacToeEngine.isDraw(next)) {
            return state.copy(cells = next, isDraw = true, draws = state.draws + 1)
        }

        if (state.passAndPlay) {
            return state.copy(
                cells = next,
                currentTurn = if (mark == "X") "O" else "X"
            )
        }

        // Smart AI move ("O")
        val aiIdx = TicTacToeEngine.bestAiMove(next, GameDifficulty.MEDIUM, "O")
        if (aiIdx in 0..8 && next[aiIdx].isEmpty()) {
            next[aiIdx] = "O"
        }
        val w2 = TicTacToeEngine.winner(next)
        if (w2 != null) {
            return state.copy(
                cells = next,
                winner = w2,
                oWins = state.oWins + if (w2 == "O") 1 else 0
            )
        }
        if (TicTacToeEngine.isDraw(next)) {
            return state.copy(cells = next, isDraw = true, draws = state.draws + 1)
        }
        return state.copy(cells = next, currentTurn = "X")
    }

    fun toggleMode(state: TicTacToeWidgetState): TicTacToeWidgetState =
        state.copy(
            cells = List(9) { "" },
            passAndPlay = !state.passAndPlay,
            currentTurn = "X",
            winner = null,
            isDraw = false
        )

    fun resetRound(state: TicTacToeWidgetState): TicTacToeWidgetState =
        state.copy(
            cells = List(9) { "" },
            currentTurn = "X",
            winner = null,
            isDraw = false
        )
}

// ------------------------------------------------------------------
// 2. MEMORY MATCH (2x4 = 8 cards, 4 pairs)
// ------------------------------------------------------------------
data class MemoryWidgetState(
    val symbols: List<String>,
    val matched: List<Boolean> = List(8) { false },
    val revealed: List<Boolean> = List(8) { false },
    val pendingMismatch: List<Int> = emptyList(),
    val moves: Int = 0,
    val bestMoves: Int = 0,
    val isWon: Boolean = false
)

object MemoryWidgetEngine {
    private val defaultPairs = listOf("◆", "★", "▲", "●", "◆", "★", "▲", "●")

    fun create(seed: Long = System.currentTimeMillis(), bestMoves: Int = 0): MemoryWidgetState {
        val deck = defaultPairs.shuffled(Random(seed))
        return MemoryWidgetState(symbols = deck, bestMoves = bestMoves)
    }

    fun tapCard(state: MemoryWidgetState, index: Int): MemoryWidgetState {
        if (index !in 0..7 || state.isWon) return state

        val curRevealed = state.revealed.toMutableList()
        if (state.pendingMismatch.isNotEmpty()) {
            state.pendingMismatch.forEach { badIdx ->
                if (badIdx in curRevealed.indices && !state.matched[badIdx]) {
                    curRevealed[badIdx] = false
                }
            }
        }

        if (state.matched[index] || curRevealed[index]) {
            return if (state.pendingMismatch.isNotEmpty()) {
                state.copy(revealed = curRevealed, pendingMismatch = emptyList())
            } else {
                state
            }
        }

        curRevealed[index] = true
        val openIndices = curRevealed.indices.filter { curRevealed[it] && !state.matched[it] }
        if (openIndices.size < 2) {
            return state.copy(revealed = curRevealed, pendingMismatch = emptyList())
        }

        val a = openIndices[0]
        val b = openIndices[1]
        val nextMoves = state.moves + 1
        return if (state.symbols[a] == state.symbols[b]) {
            val nextMatched = state.matched.toMutableList().also {
                it[a] = true
                it[b] = true
            }
            curRevealed[a] = false
            curRevealed[b] = false
            val won = nextMatched.all { it }
            val nextBest = if (won) {
                if (state.bestMoves == 0) nextMoves else minOf(state.bestMoves, nextMoves)
            } else state.bestMoves
            state.copy(
                matched = nextMatched,
                revealed = curRevealed,
                pendingMismatch = emptyList(),
                moves = nextMoves,
                bestMoves = nextBest,
                isWon = won
            )
        } else {
            state.copy(
                revealed = curRevealed,
                pendingMismatch = listOf(a, b),
                moves = nextMoves
            )
        }
    }
}

// ------------------------------------------------------------------
// 3. REACTION TEST (Start -> Go/Tap)
// ------------------------------------------------------------------
enum class ReactionWidgetPhase { IDLE, ARMED, RESULT }

data class ReactionWidgetState(
    val phase: ReactionWidgetPhase = ReactionWidgetPhase.IDLE,
    val armedAtElapsedMs: Long = 0L,
    val lastMs: Int = 0,
    val bestMs: Int = 0
)

object ReactionWidgetEngine {
    fun tapTrigger(state: ReactionWidgetState, nowElapsedMs: Long): ReactionWidgetState {
        return when (state.phase) {
            ReactionWidgetPhase.IDLE, ReactionWidgetPhase.RESULT -> {
                state.copy(
                    phase = ReactionWidgetPhase.ARMED,
                    armedAtElapsedMs = nowElapsedMs
                )
            }
            ReactionWidgetPhase.ARMED -> {
                val delta = (nowElapsedMs - state.armedAtElapsedMs).coerceIn(1L, 9999L).toInt()
                val nextBest = if (state.bestMs == 0) delta else minOf(state.bestMs, delta)
                state.copy(
                    phase = ReactionWidgetPhase.RESULT,
                    armedAtElapsedMs = 0L,
                    lastMs = delta,
                    bestMs = nextBest
                )
            }
        }
    }

    fun reset(state: ReactionWidgetState): ReactionWidgetState =
        ReactionWidgetState(phase = ReactionWidgetPhase.IDLE, bestMs = state.bestMs)
}

// ------------------------------------------------------------------
// 4. MINI 4x4 SUDOKU / DAILY PUZZLE
// ------------------------------------------------------------------
data class SudokuWidgetState(
    val solution: List<Int>,
    val fixedMask: List<Boolean>,
    val values: List<Int>,
    val selectedCell: Int = -1,
    val moves: Int = 0,
    val solvedCount: Int = 0,
    val isWon: Boolean = false,
    val dailyDateKey: String = ""
) {
    fun hasConflict(idx: Int): Boolean {
        if (idx !in 0..15 || values[idx] == 0) return false
        return SudokuMiniEngine.hasConflictAt(
            SudokuBoard(4, 2, 2, solution, fixedMask, values),
            idx
        )
    }
}

object SudokuWidgetEngine {
    fun create(
        seed: Long = System.currentTimeMillis(),
        dailyDateKey: String = "",
        solvedCount: Int = 0
    ): SudokuWidgetState {
        val board = SudokuMiniEngine.generate(size = 4, removeCount = 6, seed = seed)
        val firstEditable = board.fixedMask.indexOfFirst { !it }
        return SudokuWidgetState(
            solution = board.solution,
            fixedMask = board.fixedMask,
            values = board.values,
            selectedCell = firstEditable,
            solvedCount = solvedCount,
            dailyDateKey = dailyDateKey
        )
    }

    fun selectCell(state: SudokuWidgetState, index: Int): SudokuWidgetState {
        if (index !in 0..15 || state.isWon || state.fixedMask[index]) return state
        return state.copy(selectedCell = index)
    }

    fun enterDigit(state: SudokuWidgetState, digit: Int): SudokuWidgetState {
        val idx = state.selectedCell
        if (idx !in 0..15 || state.isWon || state.fixedMask[idx] || digit !in 1..4) return state
        val nextVals = state.values.toMutableList()
        nextVals[idx] = if (nextVals[idx] == digit) 0 else digit
        val won = SudokuMiniEngine.isValidBoard(SudokuBoard(4, 2, 2, state.solution, state.fixedMask, nextVals))
        val nextSelected = if (won) -1 else {
            val nextEmpty = nextVals.indices.firstOrNull { !state.fixedMask[it] && nextVals[it] == 0 }
            nextEmpty ?: idx
        }
        return state.copy(
            values = nextVals,
            selectedCell = nextSelected,
            moves = state.moves + 1,
            solvedCount = state.solvedCount + if (won) 1 else 0,
            isWon = won
        )
    }
}

// ------------------------------------------------------------------
// 5. NUMBER MERGE (3x3 compact cluster merge)
// ------------------------------------------------------------------
data class NumMergeWidgetState(
    val cells: List<Int>,
    val score: Int = 0,
    val bestScore: Int = 0,
    val moves: Int = 0,
    val isGameOver: Boolean = false
)

object NumMergeWidgetEngine {
    fun create(seed: Long = System.currentTimeMillis(), bestScore: Int = 0): NumMergeWidgetState {
        val rnd = Random(seed)
        var board = List(9) { rnd.nextInt(1, 5) }
        if (!NumberMergeEngine.hasAnyMerge(board, 3)) {
            board = board.toMutableList().also { it[1] = it[0] }
        }
        return NumMergeWidgetState(cells = board, bestScore = bestScore)
    }

    fun tapCell(
        state: NumMergeWidgetState,
        index: Int,
        random: Random = Random.Default
    ): NumMergeWidgetState {
        if (index !in 0..8 || state.isGameOver) return state
        val (nextBoard, gain, merged) = NumberMergeEngine.mergeAt(state.cells, 3, index, random)
        if (!merged) return state
        val nextScore = state.score + gain
        val nextBest = maxOf(state.bestScore, nextScore)
        val over = !NumberMergeEngine.hasAnyMerge(nextBoard, 3)
        return state.copy(
            cells = nextBoard,
            score = nextScore,
            bestScore = nextBest,
            moves = state.moves + 1,
            isGameOver = over
        )
    }
}

// ------------------------------------------------------------------
// 6. AQUA MINI 4-TUBE WATER SORT (capacity = 3)
// ------------------------------------------------------------------
data class AquaSortWidgetState(
    val tubes: List<List<Int>>,
    val selectedTube: Int = -1,
    val moves: Int = 0,
    val level: Int = 1,
    val isWon: Boolean = false
)

object AquaSortWidgetEngine {
    const val CAPACITY = 3

    fun create(level: Int = 1, seed: Long = level * 997L + 17L): AquaSortWidgetState {
        val rnd = Random(seed)
        val pool = listOf(0, 0, 0, 1, 1, 1, 2, 2, 2).toMutableList()
        var tubes: List<List<Int>>
        var attempts = 0
        do {
            pool.shuffle(rnd)
            tubes = listOf(
                pool.subList(0, 3).toList(),
                pool.subList(3, 6).toList(),
                pool.subList(6, 9).toList(),
                emptyList()
            )
            attempts++
        } while ((isSolved(tubes) || !hasAnyMove(tubes)) && attempts < 16)
        if (isSolved(tubes)) {
            tubes = listOf(listOf(0, 1, 2), listOf(1, 2, 0), listOf(2, 0, 1), emptyList())
        }
        return AquaSortWidgetState(tubes = tubes, level = level)
    }

    fun canPour(tubes: List<List<Int>>, fromIdx: Int, toIdx: Int): Boolean {
        if (fromIdx == toIdx || fromIdx !in tubes.indices || toIdx !in tubes.indices) return false
        val src = tubes[fromIdx]
        val dst = tubes[toIdx]
        if (src.isEmpty() || dst.size >= CAPACITY) return false
        return dst.isEmpty() || src.last() == dst.last()
    }

    fun isSolved(tubes: List<List<Int>>): Boolean =
        tubes.all { t -> t.isEmpty() || (t.size == CAPACITY && t.all { it == t[0] }) }

    fun hasAnyMove(tubes: List<List<Int>>): Boolean {
        for (i in tubes.indices) {
            for (j in tubes.indices) {
                if (canPour(tubes, i, j)) return true
            }
        }
        return false
    }

    fun tapTube(state: AquaSortWidgetState, index: Int): AquaSortWidgetState {
        if (index !in state.tubes.indices || state.isWon) return state
        val sel = state.selectedTube
        if (sel == -1) {
            if (state.tubes[index].isEmpty()) return state
            return state.copy(selectedTube = index)
        }
        if (sel == index) {
            return state.copy(selectedTube = -1)
        }
        if (!canPour(state.tubes, sel, index)) {
            return if (state.tubes[index].isNotEmpty()) state.copy(selectedTube = index)
            else state.copy(selectedTube = -1)
        }

        val src = state.tubes[sel].toMutableList()
        val dst = state.tubes[index].toMutableList()
        val topColor = src.last()
        while (src.isNotEmpty() && src.last() == topColor && dst.size < CAPACITY) {
            dst.add(src.removeAt(src.lastIndex))
        }
        val nextTubes = state.tubes.mapIndexed { i, list ->
            when (i) {
                sel -> src.toList()
                index -> dst.toList()
                else -> list
            }
        }
        val won = isSolved(nextTubes)
        return state.copy(
            tubes = nextTubes,
            selectedTube = -1,
            moves = state.moves + 1,
            isWon = won
        )
    }
}
