package com.aagstudios.glassvibe

import com.aagstudios.glassvibe.widgets.AquaSortWidgetEngine
import com.aagstudios.glassvibe.widgets.AquaSortWidgetState
import com.aagstudios.glassvibe.widgets.MemoryWidgetEngine
import com.aagstudios.glassvibe.widgets.MemoryWidgetState
import com.aagstudios.glassvibe.widgets.NumMergeWidgetEngine
import com.aagstudios.glassvibe.widgets.NumMergeWidgetState
import com.aagstudios.glassvibe.widgets.ReactionWidgetEngine
import com.aagstudios.glassvibe.widgets.ReactionWidgetPhase
import com.aagstudios.glassvibe.widgets.ReactionWidgetState
import com.aagstudios.glassvibe.widgets.SudokuWidgetEngine
import com.aagstudios.glassvibe.widgets.TicTacToeWidgetEngine
import com.aagstudios.glassvibe.widgets.TicTacToeWidgetState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WidgetMiniGameEngineTest {

    @Test
    fun `tic tac toe handles AI response, 2P mode, win, draw, and reset`() {
        val aiStart = TicTacToeWidgetState()
        val afterFirstMove = TicTacToeWidgetEngine.tapCell(aiStart, 4)
        assertEquals("X", afterFirstMove.cells[4])
        assertEquals(1, afterFirstMove.cells.count { it == "O" })
        assertFalse(afterFirstMove.isFinished)

        val twoPlayer = TicTacToeWidgetEngine.toggleMode(afterFirstMove)
        assertTrue(twoPlayer.passAndPlay)
        assertTrue(twoPlayer.cells.all { it.isEmpty() })

        // X wins top row in 2P mode: X(0), O(3), X(1), O(4), X(2)
        var state = twoPlayer
        state = TicTacToeWidgetEngine.tapCell(state, 0)
        state = TicTacToeWidgetEngine.tapCell(state, 3)
        state = TicTacToeWidgetEngine.tapCell(state, 1)
        state = TicTacToeWidgetEngine.tapCell(state, 4)
        state = TicTacToeWidgetEngine.tapCell(state, 2)
        assertTrue(state.isFinished)
        assertEquals("X", state.winner)
        assertEquals(1, state.xWins)

        val reset = TicTacToeWidgetEngine.resetRound(state)
        assertFalse(reset.isFinished)
        assertNull(reset.winner)
        assertEquals(1, reset.xWins)

        // Draw detection on almost-full board
        val preDraw = TicTacToeWidgetState(
            cells = listOf("X", "O", "X", "X", "O", "O", "O", "X", ""),
            passAndPlay = true,
            currentTurn = "X"
        )
        val drawState = TicTacToeWidgetEngine.tapCell(preDraw, 8)
        assertTrue(drawState.isDraw)
        assertTrue(drawState.isFinished)
        assertEquals(1, drawState.draws)
    }

    @Test
    fun `memory match reveals cards, hides mismatch on next tap, and tracks win plus bestMoves`() {
        val deterministicDeck = listOf("◆", "◆", "★", "★", "▲", "▲", "●", "●")
        var state = MemoryWidgetState(symbols = deterministicDeck)

        // Mismatch: 0 ("◆") and 2 ("★")
        state = MemoryWidgetEngine.tapCard(state, 0)
        assertTrue(state.revealed[0])
        state = MemoryWidgetEngine.tapCard(state, 2)
        assertEquals(1, state.moves)
        assertEquals(listOf(0, 2), state.pendingMismatch)

        // Next tap clears mismatch and reveals 0 ("◆"), then match with 1 ("◆")
        state = MemoryWidgetEngine.tapCard(state, 0)
        assertFalse(state.revealed[2])
        assertTrue(state.revealed[0])
        assertTrue(state.pendingMismatch.isEmpty())

        state = MemoryWidgetEngine.tapCard(state, 1)
        assertTrue(state.matched[0] && state.matched[1])
        assertEquals(2, state.moves)

        // Match remaining 3 pairs
        for (idx in 2..7) {
            state = MemoryWidgetEngine.tapCard(state, idx)
        }
        assertTrue(state.isWon)
        assertEquals(5, state.moves)
        assertEquals(5, state.bestMoves)
    }

    @Test
    fun `reaction test cycles IDLE to ARMED to RESULT and keeps fastest bestMs`() {
        val s0 = ReactionWidgetState()
        val s1 = ReactionWidgetEngine.tapTrigger(s0, nowElapsedMs = 1_000L)
        assertEquals(ReactionWidgetPhase.ARMED, s1.phase)

        val s2 = ReactionWidgetEngine.tapTrigger(s1, nowElapsedMs = 1_285L)
        assertEquals(ReactionWidgetPhase.RESULT, s2.phase)
        assertEquals(285, s2.lastMs)
        assertEquals(285, s2.bestMs)

        // Second faster attempt updates bestMs
        val s3 = ReactionWidgetEngine.tapTrigger(s2, nowElapsedMs = 2_000L)
        val s4 = ReactionWidgetEngine.tapTrigger(s3, nowElapsedMs = 2_190L)
        assertEquals(190, s4.lastMs)
        assertEquals(190, s4.bestMs)

        val reset = ReactionWidgetEngine.reset(s4)
        assertEquals(ReactionWidgetPhase.IDLE, reset.phase)
        assertEquals(190, reset.bestMs)
    }

    @Test
    fun `mini 4x4 sudoku protects fixed cells, detects conflicts, and marks completion`() {
        var state = SudokuWidgetEngine.create(seed = 42L, dailyDateKey = "2026-11-28")
        val fixedIdx = state.fixedMask.indexOfFirst { it }
        assertTrue(fixedIdx >= 0)

        // Selecting a fixed cell must be ignored
        val beforeSel = state.selectedCell
        val afterFixedTap = SudokuWidgetEngine.selectCell(state, fixedIdx)
        assertEquals(beforeSel, afterFixedTap.selectedCell)

        // Entering a duplicate value creates a conflict
        val editableIdx = state.fixedMask.indexOfFirst { !it }
        val row = editableIdx / 4
        val sameRowFixedVal = (0 until 4)
            .map { row * 4 + it }
            .first { state.fixedMask[it] }
            .let { state.values[it] }
        state = SudokuWidgetEngine.selectCell(state, editableIdx)
        val conflictState = SudokuWidgetEngine.enterDigit(state, sameRowFixedVal)
        assertTrue(conflictState.hasConflict(editableIdx))

        // Solve every editable cell cleanly from solution
        var solving = SudokuWidgetEngine.create(seed = 42L, dailyDateKey = "2026-11-28")
        for (i in 0..15) {
            if (!solving.fixedMask[i]) {
                solving = SudokuWidgetEngine.selectCell(solving, i)
                solving = SudokuWidgetEngine.enterDigit(solving, solving.solution[i])
            }
        }
        assertTrue(solving.isWon)
        assertEquals(1, solving.solvedCount)
    }

    @Test
    fun `number merge merges adjacent clusters and updates score plus bestScore`() {
        val state = NumMergeWidgetState(
            cells = listOf(
                2, 2, 1,
                3, 4, 2,
                1, 3, 4
            ),
            score = 0,
            bestScore = 0
        )
        val merged = NumMergeWidgetEngine.tapCell(state, index = 0, random = Random(99L))
        assertTrue(merged.score > 0)
        assertEquals(merged.score, merged.bestScore)
        assertEquals(1, merged.moves)
        assertEquals(3, merged.cells[0])
    }

    @Test
    fun `aqua 4-tube sort enforces pour rules and detects solved board`() {
        val initial = AquaSortWidgetState(
            tubes = listOf(
                listOf(0, 0),
                listOf(0),
                listOf(1, 1, 1),
                listOf(2, 2, 2)
            ),
            level = 2
        )
        assertTrue(AquaSortWidgetEngine.canPour(initial.tubes, 0, 1))
        assertFalse(AquaSortWidgetEngine.canPour(initial.tubes, 0, 2))
        assertFalse(AquaSortWidgetEngine.canPour(initial.tubes, 2, 3))

        val selected = AquaSortWidgetEngine.tapTube(initial, 0)
        assertEquals(0, selected.selectedTube)

        val won = AquaSortWidgetEngine.tapTube(selected, 1)
        assertTrue(won.isWon)
        assertEquals(1, won.moves)
        assertTrue(won.tubes[0].isEmpty())
        assertEquals(listOf(0, 0, 0), won.tubes[1])
    }
}
