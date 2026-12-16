package com.aagstudios.glassvibe

import androidx.compose.ui.graphics.Color
import com.aagstudios.glassvibe.games.GameDifficulty
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.games.GameSection
import com.aagstudios.glassvibe.games.arcade.BlockPuzzleEngine
import com.aagstudios.glassvibe.games.arcade.BlockShape
import com.aagstudios.glassvibe.games.arcade.Direction2048
import com.aagstudios.glassvibe.games.arcade.Game2048Engine
import com.aagstudios.glassvibe.games.arcade.LetterMatch
import com.aagstudios.glassvibe.games.arcade.NumberMergeEngine
import com.aagstudios.glassvibe.games.arcade.PipeCell
import com.aagstudios.glassvibe.games.arcade.PipeConnectEngine
import com.aagstudios.glassvibe.games.arcade.PipeShape
import com.aagstudios.glassvibe.games.arcade.SlidingPuzzleEngine
import com.aagstudios.glassvibe.games.arcade.SudokuMiniEngine
import com.aagstudios.glassvibe.games.arcade.TicTacToeEngine
import com.aagstudios.glassvibe.games.arcade.WordPuzzleEngine
import com.aagstudios.glassvibe.repository.GameStatsCalculator
import com.aagstudios.glassvibe.repository.GameStatsRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ArcadeGamesUnitTest {

    @Test
    fun `game registry contains 22 unique games spanning 12 Arcade and 10 Aqua Arcade`() {
        val all = GameRegistry.allGames
        assertEquals(22, all.size)
        assertEquals(22, all.map { it.id }.toSet().size)
        assertEquals(12, GameRegistry.arcadeGames.size)
        assertEquals(10, GameRegistry.aquaGames.size)
        assertTrue(all.all { it.section == GameSection.ARCADE || it.section == GameSection.AQUA_ARCADE })
        assertNotNull(GameRegistry.findById("game_2048"))
        assertNotNull(GameRegistry.findById("aqua_water_sort"))
    }

    @Test
    fun `game stats calculator tracks bestScore, highestLevel, wins, and daily completion`() {
        val initial = GameStatsRecord("game_sudoku")
        val afterFirst = GameStatsCalculator.recordOutcome(
            current = initial,
            score = 420,
            levelReached = 2,
            won = true,
            nowMs = 1000L,
            todayDateKey = "2026-11-28",
            isDailyChallenge = true
        )
        assertEquals(420, afterFirst.bestScore)
        assertEquals(2, afterFirst.highestLevel)
        assertEquals(1, afterFirst.gamesPlayed)
        assertEquals(1, afterFirst.wins)
        assertEquals("2026-11-28", afterFirst.dailyCompletedDate)

        val afterLoss = GameStatsCalculator.recordOutcome(
            current = afterFirst,
            score = 180,
            levelReached = 1,
            won = false,
            nowMs = 2000L,
            todayDateKey = "2026-11-28",
            isDailyChallenge = false
        )
        assertEquals(420, afterLoss.bestScore)
        assertEquals(2, afterLoss.highestLevel)
        assertEquals(2, afterLoss.gamesPlayed)
        assertEquals(1, afterLoss.wins)
        assertEquals("2026-11-28", afterLoss.dailyCompletedDate)
    }

    @Test
    fun `2048 engine merges adjacent matching pairs accurately and spawns tile on valid move`() {
        val (slid, gain) = Game2048Engine.slideLineLeft(listOf(2, 2, 4, 4))
        assertEquals(listOf(4, 8, 0, 0), slid)
        assertEquals(12, gain)

        val (noDoubleMerge, gain2) = Game2048Engine.slideLineLeft(listOf(2, 2, 2, 0))
        assertEquals(listOf(4, 2, 0, 0), noDoubleMerge)
        assertEquals(4, gain2)

        val start = Game2048Engine.newBoard(4, Random(42))
        assertEquals(2, start.count { it > 0 })
        assertTrue(Game2048Engine.canMove(start, 4))

        val board = listOf(
            2, 2, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0
        )
        val (next, stepGain, moved) = Game2048Engine.step(board, 4, Direction2048.LEFT, Random(7))
        assertTrue(moved)
        assertEquals(4, stepGain)
        assertEquals(4, next[0])
        assertEquals(2, next.count { it > 0 })
    }

    @Test
    fun `sliding puzzle creates solvable boards and validates legal moves`() {
        val board3 = SlidingPuzzleEngine.createSolvableBoard(3, Random(123))
        assertTrue(SlidingPuzzleEngine.isSolvable(board3, 3))
        assertFalse(SlidingPuzzleEngine.isSolved(board3))

        val nearlySolved = listOf(1, 2, 3, 4, 5, 6, 7, 0, 8)
        assertNull(SlidingPuzzleEngine.tryMove(nearlySolved, 3, 0))
        val solved = SlidingPuzzleEngine.tryMove(nearlySolved, 3, 8)
        assertNotNull(solved)
        assertTrue(SlidingPuzzleEngine.isSolved(solved!!))
    }

    @Test
    fun `tic tac toe hard AI takes winning move and blocks opponent threats`() {
        val aiWinBoard = listOf(
            "O", "O", "",
            "X", "X", "",
            "", "", ""
        )
        assertEquals(2, TicTacToeEngine.bestAiMove(aiWinBoard, GameDifficulty.HARD, "O"))

        val blockHumanBoard = listOf(
            "X", "X", "",
            "", "O", "",
            "", "", ""
        )
        assertEquals(2, TicTacToeEngine.bestAiMove(blockHumanBoard, GameDifficulty.HARD, "O"))
        assertEquals("X", TicTacToeEngine.winner(listOf("X", "X", "X", "", "O", "", "O", "", "")))
        assertTrue(TicTacToeEngine.isDraw(listOf("X", "O", "X", "X", "O", "O", "O", "X", "X")))
    }

    @Test
    fun `sudoku mini generates valid solutions and detects row column box conflicts`() {
        val puzzle = SudokuMiniEngine.generate(size = 4, removeCount = 6, seed = 99L)
        val solvedBoard = puzzle.copy(values = puzzle.solution)
        assertTrue(SudokuMiniEngine.isValidBoard(solvedBoard))

        val badValues = puzzle.solution.toMutableList()
        badValues[1] = badValues[0]
        val conflicted = puzzle.copy(values = badValues)
        assertTrue(SudokuMiniEngine.hasConflictAt(conflicted, 1))
        assertFalse(SudokuMiniEngine.isValidBoard(conflicted))
    }

    @Test
    fun `word puzzle evaluates exact present and absent letters including duplicates`() {
        val matches = WordPuzzleEngine.evaluateGuess("GLASS", "PRISM")
        assertEquals(
            listOf(LetterMatch.ABSENT, LetterMatch.ABSENT, LetterMatch.ABSENT, LetterMatch.EXACT, LetterMatch.ABSENT),
            matches
        )
        val allExact = WordPuzzleEngine.evaluateGuess("WATER", "WATER")
        assertTrue(allExact.all { it == LetterMatch.EXACT })
    }

    @Test
    fun `block puzzle clears full rows and awards points`() {
        val board = MutableList(64) { 0 }
        for (c in 0 until 7) board[c] = 1
        val dot = BlockShape("Dot", listOf(0 to 0), Color.Cyan)
        assertTrue(BlockPuzzleEngine.canPlace(board, 8, dot, 0, 7))
        assertFalse(BlockPuzzleEngine.canPlace(board, 8, dot, 0, 0))
        val (clearedBoard, gain, linesCleared) = BlockPuzzleEngine.placeAndClear(board, 8, dot, 0, 7)
        assertEquals(1, linesCleared)
        assertTrue(gain >= 110)
        assertTrue((0 until 8).all { c -> clearedBoard[c] == 0 })
    }

    @Test
    fun `number merge finds connected cluster and cascades replacements`() {
        val board = listOf(
            2, 2, 1,
            3, 2, 4,
            1, 4, 3
        )
        val cluster = NumberMergeEngine.findCluster(board, 3, 0)
        assertEquals(setOf(0, 1, 4), cluster.toSet())
        val (next, gain, ok) = NumberMergeEngine.mergeAt(board, 3, 0, Random(5))
        assertTrue(ok)
        assertTrue(gain > 0)
        assertTrue(next.none { it <= 0 })
        assertTrue(NumberMergeEngine.hasAnyMerge(board, 3))
    }

    @Test
    fun `pipe connect verifies continuous path from intake to drain`() {
        val solvedGrid = listOf(
            PipeCell(PipeShape.STRAIGHT, 1), PipeCell(PipeShape.CORNER, 2),
            PipeCell(PipeShape.CORNER, 0), PipeCell(PipeShape.CORNER, 0)
        )
        // (0,0)=LEFT|RIGHT, (0,1)=LEFT|BOTTOM, (1,1)=TOP|RIGHT -> intake to drain connected!
        val connected = PipeConnectEngine.computeConnectedFromSource(solvedGrid, 2)
        assertTrue(connected.contains(0))
        assertTrue(connected.contains(1))
        assertTrue(connected.contains(3))
        assertTrue(PipeConnectEngine.isSolved(solvedGrid, 2))
        assertEquals(16, PipeConnectEngine.generatePuzzle(4).size)
    }

    @Test
    fun `sliding puzzle supports multi-tile line slides and ignores unaligned taps`() {
        val board = listOf(
            1, 2, 3,
            4, 5, 6,
            0, 7, 8
        )
        // Tapping 8 (index 8) in row 2 slides both 7 and 8 left toward empty slot 6
        val (shifted, steps) = SlidingPuzzleEngine.trySlideLine(board, 3, 8)!!
        assertEquals(2, steps)
        assertEquals(
            listOf(
                1, 2, 3,
                4, 5, 6,
                7, 8, 0
            ),
            shifted
        )
        assertTrue(SlidingPuzzleEngine.isSolved(shifted))
        // Tapping index 4 (center) is unaligned with empty slot at index 8 on shifted board
        assertNull(SlidingPuzzleEngine.trySlideLine(shifted, 3, 4))
    }

    @Test
    fun `tic tac toe winningLine returns exact triple and wordBank holds only valid 5-letter words`() {
        val diagWin = listOf(
            "X", "O", "",
            "", "X", "O",
            "", "", "X"
        )
        assertEquals(listOf(0, 4, 8), TicTacToeEngine.winningLine(diagWin))
        assertNull(TicTacToeEngine.winningLine(List(9) { "" }))

        assertTrue(WordPuzzleEngine.wordBank.all { w -> w.length == 5 && w.all { it in 'A'..'Z' } })
        assertFalse(WordPuzzleEngine.wordBank.contains("ZENIT"))
    }

    @Test
    fun `pipe connect puzzles across 4x4 5x5 6x6 start unsolved and 2048 respects fourSpawnChance`() {
        for (sz in listOf(4, 5, 6)) {
            val grid = PipeConnectEngine.generatePuzzle(sz, Random(sz * 31))
            assertEquals(sz * sz, grid.size)
            assertFalse(PipeConnectEngine.isSolved(grid, sz))
        }

        val board = listOf(
            2, 2, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0
        )
        val (next, _, moved) = Game2048Engine.step(board, 4, Direction2048.LEFT, Random(1), fourSpawnChance = 1.0f)
        assertTrue(moved)
        assertTrue(next.drop(1).contains(4))
    }
}
