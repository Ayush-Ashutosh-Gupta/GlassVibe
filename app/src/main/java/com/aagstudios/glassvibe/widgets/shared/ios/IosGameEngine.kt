package com.aagstudios.glassvibe.widgets.shared.ios

import java.util.Collections
import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private fun floorMod(a: Int, b: Int): Int = ((a % b) + b) % b
private fun floorMod(a: Long, b: Int): Long = ((a % b) + b) % b
private fun floorMod(a: Long, b: Long): Long = ((a % b) + b) % b

/** One tappable choice shown by a game widget (root tap = choice 0, overlay buttons = 1..3). */
data class GameChoice(val label: String, val correct: Boolean = false)

/**
 * Pure Kotlin rules for all 22 Phase 6 game widgets. No Android imports so the logic can be
 * unit tested directly and stays deterministic from a seed (state survives redraws and reboots
 * through [encode] / [decode]).
 */
data class IosGameState(
    val gameId: String,
    val widgetId: String,
    val started: Boolean = false,
    val status: Int = 0, // 0 playing, 1 won, 2 lost
    val score: Int = 0,
    val best: Int = 0,
    val moves: Int = 0,
    val seed: Long = 0L,
    val cells: List<Int> = emptyList(),
    val cursor: Int = 0,
    val target: Int = 0,
    val aux: Int = 0,
    val startedAtMs: Long = 0L
)

object IosGameEngine {

    const val STATUS_PLAYING = 0
    const val STATUS_WON = 1
    const val STATUS_LOST = 2

    val GAME_KEY_BY_WIDGET: Map<String, String> = linkedMapOf(
        "game_widget_2048" to "game_2048",
        "game_widget_tictactoe" to "game_tictactoe",
        "game_widget_nummerge" to "game_nummerge",
        "game_widget_sudoku" to "game_sudoku",
        "game_widget_memory" to "game_memory",
        "game_widget_water_sort" to "aqua_water_sort",
        "game_widget_bubble_pop" to "game_bubblepop",
        "game_widget_reaction" to "game_reaction",
        "game_widget_daily_puzzle" to "game_word",
        "game_widget_perfect_pour" to "aqua_perfect_pour",
        "game_widget_sliding" to "game_sliding",
        "game_widget_color_match" to "game_colormatch",
        "game_widget_blocks" to "game_blocks",
        "game_widget_pipes" to "game_pipes",
        "game_widget_liquid_pour" to "aqua_liquid_pour",
        "game_widget_fill_glass" to "aqua_fill_glass",
        "game_widget_color_mix" to "aqua_color_mix",
        "game_widget_water_ripple" to "aqua_water_ripple",
        "game_widget_ball_maze" to "aqua_ball_maze",
        "game_widget_liquid_balance" to "aqua_liquid_balance",
        "game_widget_bubble_escape" to "aqua_bubble_escape",
        "game_widget_sort_layers" to "aqua_sort_layers"
    )

    val TITLE_BY_GAME: Map<String, String> = linkedMapOf(
        "game_2048" to "2048",
        "game_tictactoe" to "TIC TAC TOE",
        "game_nummerge" to "NUM MERGE",
        "game_sudoku" to "SUDOKU",
        "game_memory" to "MEMORY",
        "aqua_water_sort" to "WATER SORT",
        "game_bubblepop" to "BUBBLE POP",
        "game_reaction" to "REACTION",
        "game_word" to "WORD",
        "aqua_perfect_pour" to "PERFECT POUR",
        "game_sliding" to "SLIDING",
        "game_colormatch" to "COLOR MATCH",
        "game_blocks" to "BLOCKS",
        "game_pipes" to "PIPES",
        "aqua_liquid_pour" to "LIQUID POUR",
        "aqua_fill_glass" to "FILL GLASS",
        "aqua_color_mix" to "COLOR MIX",
        "aqua_water_ripple" to "RIPPLE",
        "aqua_ball_maze" to "BALL MAZE",
        "aqua_liquid_balance" to "BALANCE",
        "aqua_bubble_escape" to "ESCAPE",
        "aqua_sort_layers" to "SORT LAYERS"
    )

    val WORD_LIST: List<String> = listOf("GLASS", "VIBES", "LIGHT", "WATER", "CLOUD", "DREAM", "SPARK", "STONE")
    val COLOR_WORDS: List<String> = listOf("RED", "GREEN", "BLUE", "YELLOW")
    val SUDOKU_SOLUTION: List<Int> = listOf(1, 2, 3, 4, 3, 4, 1, 2, 2, 1, 4, 3, 4, 3, 2, 1)
    val SUDOKU_EMPTIES: List<Int> = listOf(1, 6, 8, 11, 13)

    fun gameIdFor(widgetId: String): String = GAME_KEY_BY_WIDGET[widgetId] ?: "game_2048"

    fun titleFor(gameId: String): String = TITLE_BY_GAME[gameId] ?: gameId.uppercase(Locale.US)

    fun seedFor(widgetId: String, nowMs: Long): Long =
        nowMs / 1000L + abs(widgetId.hashCode().toLong()) * 31L

    fun idle(widgetId: String): IosGameState =
        IosGameState(gameId = gameIdFor(widgetId), widgetId = widgetId)

    fun start(widgetId: String, seed: Long, nowMs: Long, best: Int = 0): IosGameState {
        val gameId = gameIdFor(widgetId)
        val base = IosGameState(
            gameId = gameId,
            widgetId = widgetId,
            started = true,
            status = STATUS_PLAYING,
            score = 0,
            best = best,
            moves = 0,
            seed = seed,
            startedAtMs = nowMs
        )
        return when (gameId) {
            "game_2048" -> init2048(base)
            "game_tictactoe" -> base.copy(cells = List(9) { 0 }, cursor = 4)
            "game_nummerge" -> base.copy(cells = List(9) { 0 })
            "game_sudoku" -> {
                val cells = SUDOKU_SOLUTION.toMutableList()
                for (i in SUDOKU_EMPTIES) cells[i] = 0
                base.copy(cells = cells, cursor = 0, target = 0)
            }
            "game_memory" -> initMemory(base)
            "aqua_water_sort" -> base.copy(
                cells = listOf(1, 1, 2, 2, 2, 1, 0, 0, 0, 0, 0, 0),
                cursor = 0
            )
            "game_bubblepop" -> initBubblePop(base)
            "game_reaction" -> base.copy(
                target = 1000 + Random(seed).nextInt(1000)
            )
            "game_word" -> refreshWord(base.copy(cursor = 0, aux = 0))
            "aqua_perfect_pour" -> base.copy(
                target = 1200 + Random(seed).nextInt(1000)
            )
            "game_sliding" -> initSliding(base)
            "game_colormatch" -> refreshColorMatch(base.copy(moves = 0, aux = 0))
            "game_blocks" -> base.copy(cells = List(9) { 0 })
            "game_pipes" -> initPipes(base)
            "aqua_liquid_pour" -> {
                val cells = List(16) { if (it < 8) 1 else 0 }
                base.copy(cells = cells)
            }
            "aqua_fill_glass" -> base.copy(
                target = 1200 + Random(seed).nextInt(1000)
            )
            "aqua_color_mix" -> base.copy(
                target = 3 + Random(seed).nextInt(5),
                aux = 0
            )
            "aqua_water_ripple" -> base.copy(
                target = 1500 + Random(seed).nextInt(500)
            )
            "aqua_ball_maze" -> base.copy(
                cells = listOf(0, 9, 0, 0, 9, 0, 0, 0, 8),
                cursor = 0,
                aux = 0
            )
            "aqua_liquid_balance" -> initBalance(base)
            "aqua_bubble_escape" -> initBubbleEscape(base)
            "aqua_sort_layers" -> initSortLayers(base)
            else -> base
        }
    }

    fun choices(state: IosGameState): List<GameChoice> {
        if (!state.started || state.status != STATUS_PLAYING) return emptyList()
        return when (state.gameId) {
            "game_2048" -> listOf(
                GameChoice("←"), GameChoice("→"), GameChoice("↑"), GameChoice("↓")
            )
            "game_tictactoe" -> listOf(
                GameChoice("Place X"), GameChoice("◀"), GameChoice("▶")
            )
            "game_nummerge" -> listOf(GameChoice("2"), GameChoice("4"))
            "game_sudoku" -> listOf(
                GameChoice("Next"), GameChoice("Check")
            )
            "game_memory" -> listOf(
                GameChoice("Flip"), GameChoice("◀"), GameChoice("▶")
            )
            "aqua_water_sort" -> validWaterPours(state.cells).map { GameChoice("${it.first}→${it.second}") }
            "game_bubblepop" -> listOf(
                GameChoice("Pop"), GameChoice("◀"), GameChoice("▶")
            )
            "game_reaction" -> listOf(GameChoice("Tap!"))
            "game_word" -> state.cells.map { GameChoice(WORD_LIST.getOrElse(it) { "?" }) }
            "aqua_perfect_pour" -> listOf(GameChoice("Pour!"))
            "game_sliding" -> slidingNeighbors(state.cells, state.cursor).map { GameChoice(it.toString()) }
            "game_colormatch" -> state.cells.drop(4).map { GameChoice(COLOR_WORDS.getOrElse(it) { "?" }) }
            "game_blocks" -> (0..2).filter { state.cells[it * 3 + 2] == 0 }.map { GameChoice("Col ${it + 1}") }
            "game_pipes" -> listOf(
                GameChoice("Rotate"), GameChoice("Next"), GameChoice("Check")
            )
            "aqua_liquid_pour" -> liquidPourChoices(state.cells).map { GameChoice("${it.first}→${it.second}") }
            "aqua_fill_glass" -> listOf(GameChoice("Stop"))
            "aqua_color_mix" -> listOf(GameChoice("Red"), GameChoice("Green"), GameChoice("Blue"))
            "aqua_water_ripple" -> listOf(GameChoice("Stop"))
            "aqua_ball_maze" -> listOf(
                GameChoice("↓"), GameChoice("↑"), GameChoice("←"), GameChoice("→")
            )
            "aqua_liquid_balance" -> listOf(GameChoice("←"), GameChoice("→"))
            "aqua_bubble_escape" -> listOf(
                GameChoice("Step"), GameChoice("◀"), GameChoice("▶")
            )
            "aqua_sort_layers" -> listOf(
                GameChoice("1↔2"), GameChoice("2↔3"), GameChoice("3↔4")
            )
            else -> emptyList()
        }
    }

    fun tap(state: IosGameState, actionIndex: Int, nowMs: Long): IosGameState {
        if (!state.started) {
            val seed = if (state.seed != 0L) state.seed else seedFor(state.widgetId, nowMs)
            return start(state.widgetId, seed, nowMs, state.best)
        }
        if (state.status != STATUS_PLAYING) {
            val best = max(state.best, state.score)
            return start(state.widgetId, state.seed + 1, nowMs, best)
        }
        val list = choices(state)
        if (list.isEmpty()) return state
        val eff = if (actionIndex < 0) 0 else actionIndex + 1
        if (eff >= list.size) return state
        val next = when (state.gameId) {
            "game_2048" -> play2048(state, eff)
            "game_tictactoe" -> playTicTacToe(state, eff)
            "game_nummerge" -> playNumMerge(state, eff)
            "game_sudoku" -> playSudoku(state, eff)
            "game_memory" -> playMemory(state, eff)
            "aqua_water_sort" -> playWaterSort(state, eff)
            "game_bubblepop" -> playBubblePop(state, eff)
            "game_reaction" -> playReaction(state, nowMs)
            "game_word" -> playWord(state, eff)
            "aqua_perfect_pour" -> playPerfectPour(state, nowMs)
            "game_sliding" -> playSliding(state, eff)
            "game_colormatch" -> playColorMatch(state, eff)
            "game_blocks" -> playBlocks(state, eff)
            "game_pipes" -> playPipes(state, eff)
            "aqua_liquid_pour" -> playLiquidPour(state, eff)
            "aqua_fill_glass" -> playFillGlass(state, nowMs)
            "aqua_color_mix" -> playColorMix(state, eff)
            "aqua_water_ripple" -> playWaterRipple(state, nowMs)
            "aqua_ball_maze" -> playBallMaze(state, eff)
            "aqua_liquid_balance" -> playBalance(state, eff)
            "aqua_bubble_escape" -> playBubbleEscape(state, eff)
            "aqua_sort_layers" -> playSortLayers(state, eff)
            else -> state
        }
        return next.copy(best = max(next.best, next.score))
    }

    fun encode(state: IosGameState): String = listOf(
        "v1",
        state.gameId,
        state.widgetId,
        if (state.started) "1" else "0",
        state.status.toString(),
        state.score.toString(),
        state.best.toString(),
        state.moves.toString(),
        state.seed.toString(),
        state.cursor.toString(),
        state.target.toString(),
        state.aux.toString(),
        state.startedAtMs.toString(),
        state.cells.joinToString(",")
    ).joinToString("|")

    fun decode(raw: String?): IosGameState? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val p = raw.split("|", limit = 14)
            if (p.size != 14 || p[0] != "v1") return null
            val cells = if (p[13].isBlank()) emptyList() else p[13].split(",").map { it.toInt() }
            IosGameState(
                gameId = p[1],
                widgetId = p[2],
                started = p[3] == "1",
                status = p[4].toInt(),
                score = p[5].toInt(),
                best = p[6].toInt(),
                moves = p[7].toInt(),
                seed = p[8].toLong(),
                cursor = p[9].toInt(),
                target = p[10].toInt(),
                aux = p[11].toInt(),
                startedAtMs = p[12].toLong(),
                cells = cells
            )
        }.getOrNull()
    }

    // ---------------------------------------------------------------- 2048

    private fun init2048(base: IosGameState): IosGameState {
        val cells = MutableList(16) { 0 }
        val rng = Random(base.seed * 31L + 7)
        spawn2048(cells, rng)
        spawn2048(cells, rng)
        return base.copy(cells = cells)
    }

    private fun spawn2048(cells: MutableList<Int>, rng: Random) {
        val empty = cells.indices.filter { cells[it] == 0 }
        if (empty.isEmpty()) return
        val idx = empty[rng.nextInt(empty.size)]
        cells[idx] = if (rng.nextInt(10) == 0) 4 else 2
    }

    private fun play2048(state: IosGameState, dir: Int): IosGameState {
        val cells = state.cells.toMutableList()
        val before = cells.toList()
        var gained = 0
        for (line in 0 until 4) {
            val idx = IntArray(4)
            for (k in 0 until 4) {
                idx[k] = when (dir) {
                    0, 1 -> line * 4 + k
                    2, 3 -> k * 4 + line
                    else -> line * 4 + k
                }
            }
            // Read order is left-to-right or top-to-bottom; reverse right/down so merges
            // happen towards the pressed edge.
            val order = if (dir == 1 || dir == 3) idx.reversedArray() else idx
            val vals = order.map { cells[it] }.filter { it != 0 }.toMutableList()
            val merged = ArrayList<Int>(4)
            var i = 0
            while (i < vals.size) {
                if (i + 1 < vals.size && vals[i] == vals[i + 1]) {
                    val v = vals[i] * 2
                    merged.add(v)
                    gained += v
                    i += 2
                } else {
                    merged.add(vals[i])
                    i++
                }
            }
            while (merged.size < 4) merged.add(0)
            for (k in 0 until 4) cells[order[k]] = merged[k]
        }
        if (cells == before) return state
        var next = state.copy(cells = cells, score = state.score + gained, moves = state.moves + 1)
        if (cells.any { it >= 2048 }) {
            return next.copy(status = STATUS_WON)
        }
        if (!has2048Moves(cells)) {
            return next.copy(status = STATUS_LOST)
        }
        val rng = Random(next.seed * 31L + next.moves * 7L + next.score)
        spawn2048(cells, rng)
        next = next.copy(cells = cells)
        if (cells.any { it >= 2048 }) next = next.copy(status = STATUS_WON)
        else if (!has2048Moves(cells)) next = next.copy(status = STATUS_LOST)
        return next
    }

    private fun has2048Moves(cells: List<Int>): Boolean {
        if (cells.any { it == 0 }) return true
        for (r in 0 until 4) for (c in 0 until 4) {
            val v = cells[r * 4 + c]
            if (c < 3 && cells[r * 4 + c + 1] == v) return true
            if (r < 3 && cells[(r + 1) * 4 + c] == v) return true
        }
        return false
    }

    // ---------------------------------------------------------------- tic tac toe

    private val TTT_LINES = arrayOf(
        intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
        intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
        intArrayOf(0, 4, 8), intArrayOf(2, 4, 6)
    )

    private fun tttWinner(cells: List<Int>): Int {
        for (l in TTT_LINES) {
            val a = cells[l[0]]
            if (a != 0 && a == cells[l[1]] && a == cells[l[2]]) return a
        }
        return 0
    }

    private fun nextEmptyCell(cells: List<Int>, from: Int): Int {
        for (step in 1..9) {
            val i = (from + step) % 9
            if (cells[i] == 0) return i
        }
        return from
    }

    private fun playTicTacToe(state: IosGameState, eff: Int): IosGameState {
        val cells = state.cells.toMutableList()
        if (eff == 1) {
            for (step in 1..9) {
                val i = floorMod(state.cursor - step, 9)
                if (cells[i] == 0) return state.copy(cursor = i)
            }
            return state
        }
        if (eff == 2) {
            for (step in 1..9) {
                val i = (state.cursor + step) % 9
                if (cells[i] == 0) return state.copy(cursor = i)
            }
            return state
        }
        if (cells[state.cursor] != 0) return state
        cells[state.cursor] = 1
        var next = state.copy(cells = cells, score = state.score + 10, moves = state.moves + 1)
        if (tttWinner(cells) == 1) {
            return next.copy(status = STATUS_WON, score = next.score + 100)
        }
        if (cells.none { it == 0 }) return next.copy(status = STATUS_LOST)
        // AI O: win, block, center, corner, first empty.
        var move = -1
        for (l in TTT_LINES) {
            val vals = l.map { cells[it] }
            if (vals.count { it == 2 } == 2 && vals.contains(0)) {
                move = l[vals.indexOf(0)]; break
            }
        }
        if (move == -1) {
            for (l in TTT_LINES) {
                val vals = l.map { cells[it] }
                if (vals.count { it == 1 } == 2 && vals.contains(0)) {
                    move = l[vals.indexOf(0)]; break
                }
            }
        }
        if (move == -1 && cells[4] == 0) move = 4
        if (move == -1) {
            for (c in intArrayOf(0, 2, 6, 8)) if (cells[c] == 0) { move = c; break }
        }
        if (move == -1) move = cells.indexOfFirst { it == 0 }
        if (move >= 0) cells[move] = 2
        next = next.copy(cells = cells)
        if (tttWinner(cells) == 2) return next.copy(status = STATUS_LOST)
        if (cells.none { it == 0 }) return next.copy(status = STATUS_LOST)
        return next.copy(cursor = nextEmptyCell(cells, state.cursor))
    }

    // ---------------------------------------------------------------- number merge

    private fun playNumMerge(state: IosGameState, eff: Int): IosGameState {
        val cells = state.cells.toMutableList()
        var aux = state.aux
        val value = if (eff == 0) 2 else 4
        val slot = (0 until 9).firstOrNull { cells[it] == 0 && (aux and (1 shl it)) == 0 }
            ?: return state.copy(status = STATUS_LOST)
        cells[slot] = value
        var next = state.copy(
            cells = List(9) { i -> cells[i] },
            score = state.score + value,
            moves = state.moves + 1,
            aux = aux
        )
        for (row in 0..2) {
            val a = row * 3
            if (cells[a] != 0 && cells[a + 1] != 0 && cells[a + 2] != 0 &&
                (aux and (1 shl a)) == 0 && (aux and (1 shl (a + 1))) == 0 && (aux and (1 shl (a + 2))) == 0
            ) {
                val sum = cells[a] + cells[a + 1] + cells[a + 2]
                cells[a] = sum
                cells[a + 1] = 0
                cells[a + 2] = 0
                aux = aux or (7 shl a)
                next = next.copy(cells = List(9) { i -> cells[i] }, aux = aux, score = next.score + sum)
                if (sum >= 12) return next.copy(status = STATUS_WON)
                if (sum >= 12) return next
            }
        }
        val playable = (0 until 9).any { cells[it] == 0 && (aux and (1 shl it)) == 0 }
        if (!playable) return next.copy(status = STATUS_LOST)
        return next
    }

    // ---------------------------------------------------------------- sudoku

    private fun playSudoku(state: IosGameState, eff: Int): IosGameState {
        if (state.cursor >= SUDOKU_EMPTIES.size) return state
        if (eff == 0) {
            return state.copy(target = (state.target + 1) % 5)
        }
        if (state.target == 0) return state
        val cellIndex = SUDOKU_EMPTIES[state.cursor]
        if (state.target == SUDOKU_SOLUTION[cellIndex]) {
            val cells = state.cells.toMutableList()
            cells[cellIndex] = state.target
            val nextCursor = state.cursor + 1
            var next = state.copy(
                cells = cells,
                cursor = nextCursor,
                target = 0,
                score = state.score + 20,
                moves = state.moves + 1
            )
            if (nextCursor >= SUDOKU_EMPTIES.size) {
                next = next.copy(status = STATUS_WON, score = next.score + 40)
            }
            return next
        }
        val strikes = state.aux + 1
        return state.copy(
            aux = strikes,
            target = 0,
            moves = state.moves + 1,
            status = if (strikes >= 2) STATUS_LOST else STATUS_PLAYING
        )
    }

    // ---------------------------------------------------------------- memory

    private fun initMemory(base: IosGameState): IosGameState {
        val deck = mutableListOf(1, 1, 2, 2)
        Collections.shuffle(deck, Random(base.seed))
        return base.copy(cells = deck, cursor = 0, target = -1, aux = 0)
    }

    private fun memoryNextUnmatched(cells: List<Int>, mask: Int, from: Int): Int {
        for (step in 1..4) {
            val i = (from + step) % 4
            if ((mask and (1 shl i)) == 0) return i
        }
        return from
    }

    private fun playMemory(state: IosGameState, eff: Int): IosGameState {
        val mask = state.aux and 0xF
        var mismatches = state.aux shr 4
        if (eff == 1) {
            for (step in 1..4) {
                val i = floorMod(state.cursor - step, 4)
                if ((mask and (1 shl i)) == 0) return state.copy(cursor = i)
            }
            return state
        }
        if (eff == 2) return state.copy(cursor = memoryNextUnmatched(state.cells, mask, state.cursor))
        // Flip
        if (state.target == -1) {
            if ((mask and (1 shl state.cursor)) != 0) return state
            return state.copy(target = state.cursor)
        }
        if (state.cursor == state.target) return state
        if ((mask and (1 shl state.cursor)) != 0) return state
        val first = state.target
        if (state.cells.getOrElse(state.cursor) { 0 } == state.cells.getOrElse(first) { -1 }) {
            val newMask = mask or (1 shl first) or (1 shl state.cursor)
            val next = state.copy(
                target = -1,
                aux = (mismatches shl 4) or newMask,
                score = state.score + 20,
                moves = state.moves + 1,
                cursor = memoryNextUnmatched(state.cells, newMask, state.cursor)
            )
            return if (newMask == 0xF) next.copy(status = STATUS_WON) else next
        }
        mismatches++
        val next = state.copy(
            target = -1,
            aux = (mismatches shl 4) or mask,
            moves = state.moves + 1,
            status = if (mismatches >= 3) STATUS_LOST else STATUS_PLAYING,
            cursor = memoryNextUnmatched(state.cells, mask, state.cursor)
        )
        return next
    }

    // ---------------------------------------------------------------- water sort

    private fun validWaterPours(cells: List<Int>): List<Pair<Int, Int>> {
        val pours = ArrayList<Pair<Int, Int>>()
        for (a in 0 until 4) {
            val topA = (2 downTo 0).firstOrNull { cells[a * 3 + it] != 0 } ?: continue
            val color = cells[a * 3 + topA]
            for (b in 0 until 4) {
                if (a == b) continue
                val topB = (2 downTo 0).firstOrNull { cells[b * 3 + it] != 0 }
                val destColor = if (topB == null) 0 else cells[b * 3 + topB]
                if (topB == 2) continue
                if (destColor != 0 && destColor != color) continue
                pours.add(a to b)
            }
        }
        return pours.sortedWith(compareBy({ it.first }, { it.second }))
    }

    private fun tubeDone(cells: List<Int>, tube: Int): Boolean {
        val a = cells[tube * 3]
        val b = cells[tube * 3 + 1]
        val c = cells[tube * 3 + 2]
        return (a == 0 && b == 0 && c == 0) || (a != 0 && a == b && b == c)
    }

    private fun playWaterSort(state: IosGameState, eff: Int): IosGameState {
        val pours = validWaterPours(state.cells)
        val (a, b) = pours.getOrNull(eff) ?: return state
        val cells = state.cells.toMutableList()
        val topA = (2 downTo 0).first { cells[a * 3 + it] != 0 }
        val color = cells[a * 3 + topA]
        var topB = (2 downTo 0).firstOrNull { cells[b * 3 + it] != 0 } ?: -1
        var moved = 0
        for (slot in topA downTo 0) {
            if (cells[a * 3 + slot] != color) break
            if (topB >= 2) break
            cells[a * 3 + slot] = 0
            topB++
            cells[b * 3 + topB] = color
            moved++
        }
        if (moved == 0) return state
        val won = (0 until 4).all { tubeDone(cells, it) }
        val next = state.copy(cells = cells, score = state.score + 15, moves = state.moves + 1)
        return when {
            won -> next.copy(status = STATUS_WON)
            next.moves >= 25 -> next.copy(status = STATUS_LOST)
            else -> next
        }
    }

    // ---------------------------------------------------------------- bubble pop

    private fun initBubblePop(base: IosGameState): IosGameState {
        val deck = mutableListOf(1, 1, 1, 1, 2, 2)
        Collections.shuffle(deck, Random(base.seed))
        return base.copy(cells = deck, cursor = 0, aux = 0)
    }

    private fun bubbleNext(cells: List<Int>, from: Int): Int {
        for (step in 1..cells.size) {
            val i = (from + step) % cells.size
            if (cells[i] != 0) return i
        }
        return from
    }

    private fun playBubblePop(state: IosGameState, eff: Int): IosGameState {
        val cells = state.cells.toMutableList()
        if (eff == 1) {
            for (step in 1..cells.size) {
                val i = floorMod(state.cursor - step, cells.size)
                if (cells[i] != 0) return state.copy(cursor = i)
            }
            return state
        }
        if (eff == 2) return state.copy(cursor = bubbleNext(cells, state.cursor))
        val here = cells.getOrNull(state.cursor) ?: 0
        if (here == 0) return state
        cells[state.cursor] = 0
        var next = state.copy(cells = cells, moves = state.moves + 1)
        if (here == 1) {
            next = next.copy(score = next.score + 10)
            if (cells.none { it == 1 }) {
                return next.copy(status = STATUS_WON, score = next.score + 30)
            }
        } else {
            val hits = state.aux + 1
            next = next.copy(aux = hits)
            if (hits >= 2) return next.copy(status = STATUS_LOST)
        }
        if (cells.none { it != 0 }) return next.copy(status = STATUS_LOST)
        return next.copy(cursor = bubbleNext(cells, state.cursor))
    }

    // ---------------------------------------------------------------- reaction / timing

    private fun playReaction(state: IosGameState, nowMs: Long): IosGameState {
        val elapsed = nowMs - state.startedAtMs
        val targetMs = state.target.toLong()
        return if (elapsed in targetMs..(targetMs + 700)) {
            val score = max(100, 1000 - (elapsed - targetMs).toInt())
            state.copy(status = STATUS_WON, score = score, moves = state.moves + 1)
        } else {
            state.copy(status = STATUS_LOST, moves = state.moves + 1)
        }
    }

    private fun playPerfectPour(state: IosGameState, nowMs: Long): IosGameState {
        val elapsed = (nowMs - state.startedAtMs).toDouble()
        val ratio = elapsed / state.target.toDouble()
        return if (ratio in 0.86..1.14) {
            val score = max(20, (100.0 - abs(1.0 - ratio) * 300.0).toInt())
            state.copy(status = STATUS_WON, score = score, moves = state.moves + 1)
        } else {
            state.copy(status = STATUS_LOST, moves = state.moves + 1)
        }
    }

    private fun playFillGlass(state: IosGameState, nowMs: Long): IosGameState {
        val elapsed = (nowMs - state.startedAtMs).toDouble()
        val ratio = elapsed / state.target.toDouble()
        return if (ratio in 0.85..1.0) {
            val score = max(20, (100.0 - abs(1.0 - ratio) * 200.0).toInt())
            state.copy(status = STATUS_WON, score = score, moves = state.moves + 1)
        } else {
            state.copy(status = STATUS_LOST, moves = state.moves + 1)
        }
    }

    private fun playWaterRipple(state: IosGameState, nowMs: Long): IosGameState {
        val elapsed = nowMs - state.startedAtMs
        val targetMs = state.target.toLong()
        val phase = floorMod(elapsed, targetMs)
        return if (phase >= targetMs - 400) {
            val score = max(40, (100 - (targetMs - phase) / 4).toInt())
            state.copy(status = STATUS_WON, score = score, moves = state.moves + 1)
        } else {
            state.copy(status = STATUS_LOST, moves = state.moves + 1)
        }
    }

    // ---------------------------------------------------------------- word

    private fun wordOptions(seed: Long, cursor: Int, strikes: Int): List<Int> {
        val correct = floorMod(cursor, WORD_LIST.size)
        val opts = mutableListOf(
            correct,
            (cursor + 1) % WORD_LIST.size,
            (cursor + 2) % WORD_LIST.size,
            (cursor + 3) % WORD_LIST.size
        )
        Collections.shuffle(opts, Random(seed * 131L + cursor * 17L + strikes * 5L))
        return opts
    }

    private fun refreshWord(state: IosGameState): IosGameState {
        val opts = wordOptions(state.seed, state.cursor, state.aux)
        return state.copy(cells = opts, target = opts.indexOf(floorMod(state.cursor, WORD_LIST.size)))
    }

    private fun playWord(state: IosGameState, eff: Int): IosGameState {
        val picked = state.cells.getOrNull(eff) ?: return state
        val correctWord = floorMod(state.cursor, WORD_LIST.size)
        if (picked == correctWord) {
            val nextCursor = state.cursor + 1
            var next = state.copy(
                cursor = nextCursor,
                score = state.score + 10,
                moves = state.moves + 1
            )
            if (nextCursor >= WORD_LIST.size) {
                return next.copy(status = STATUS_WON, score = next.score + 20)
            }
            return refreshWord(next)
        }
        val strikes = state.aux + 1
        val next = state.copy(aux = strikes, moves = state.moves + 1)
        if (strikes >= 2) return next.copy(status = STATUS_LOST)
        return refreshWord(next)
    }

    // ---------------------------------------------------------------- sliding puzzle

    private fun isSolvedSliding(cells: List<Int>): Boolean =
        cells == listOf(1, 2, 3, 4, 5, 6, 7, 8, 0)

    private fun slidingMoves(cells: List<Int>, blank: Int): List<Int> {
        val col = blank % 3
        val out = ArrayList<Int>(4)
        if (blank >= 3) out.add(blank - 3)
        if (blank < 6) out.add(blank + 3)
        if (col > 0) out.add(blank - 1)
        if (col < 2) out.add(blank + 1)
        return out
    }

    private fun slidingNeighbors(cells: List<Int>, blank: Int): List<Int> =
        slidingMoves(cells, blank).map { cells[it] }

    private fun initSliding(base: IosGameState): IosGameState {
        val cells = MutableList(9) { if (it == 8) 0 else it + 1 }
        val rng = Random(base.seed)
        var blank = 8
        repeat(12) {
            val moves = slidingMoves(cells, blank)
            val pick = moves[rng.nextInt(moves.size)]
            cells[blank] = cells[pick]
            cells[pick] = 0
            blank = pick
        }
        if (isSolvedSliding(cells)) {
            val moves = slidingMoves(cells, blank)
            val pick = moves[rng.nextInt(moves.size)]
            cells[blank] = cells[pick]
            cells[pick] = 0
            blank = pick
        }
        return base.copy(cells = cells, cursor = blank)
    }

    private fun playSliding(state: IosGameState, eff: Int): IosGameState {
        val neighbors = slidingMoves(state.cells, state.cursor)
        val dest = neighbors.getOrNull(eff) ?: return state
        val cells = state.cells.toMutableList()
        cells[state.cursor] = cells[dest]
        cells[dest] = 0
        var next = state.copy(
            cells = cells,
            cursor = dest,
            moves = state.moves + 1,
            score = state.score + 10
        )
        if (isSolvedSliding(cells)) {
            return next.copy(status = STATUS_WON, score = next.score + max(20, 100 - next.moves * 2))
        }
        if (next.moves >= 60) return next.copy(status = STATUS_LOST)
        return next
    }

    // ---------------------------------------------------------------- color match

    private fun refreshColorMatch(state: IosGameState): IosGameState {
        val roundRng = Random(state.seed * 101L + state.moves * 101L + state.aux * 17L)
        val word = roundRng.nextInt(4)
        val ink = (word + 1 + roundRng.nextInt(3)) % 4
        val decoys = (0..3).filter { it != ink && it != word }.toMutableList()
        val opts = mutableListOf(ink)
        opts.addAll(decoys)
        opts.add(opts.removeAt(0)) // keep ink as first then shuffle
        Collections.shuffle(opts, Random(state.seed * 131L + state.moves * 31L + state.aux * 7L + 3))
        val cells = listOf(word, ink, state.aux, state.moves) + opts
        return state.copy(cells = cells, target = opts.indexOf(ink))
    }

    private fun playColorMatch(state: IosGameState, eff: Int): IosGameState {
        val ink = state.cells.getOrElse(1) { 0 }
        val option = state.cells.getOrNull(4 + eff) ?: return state
        if (option == ink) {
            var next = state.copy(
                score = state.score + 15,
                moves = state.moves + 1
            )
            if (next.moves >= 4) return next.copy(status = STATUS_WON)
            next = refreshColorMatch(next)
            return next
        }
        val wrong = state.aux + 1
        if (wrong >= 2) {
            return state.copy(aux = wrong, moves = state.moves + 1, status = STATUS_LOST)
        }
        return refreshColorMatch(state.copy(aux = wrong, moves = state.moves + 1))
    }

    // ---------------------------------------------------------------- blocks

    private fun playBlocks(state: IosGameState, eff: Int): IosGameState {
        val openCols = (0..2).filter { state.cells[it * 3 + 2] == 0 }
        val col = openCols.getOrNull(eff) ?: return state
        val cells = state.cells.toMutableList()
        val row = (0..2).first { cells[col * 3 + it] == 0 }
        val color = 1 + floorMod(state.seed + state.moves, 3).toInt()
        cells[col * 3 + row] = color
        var next = state.copy(cells = cells, score = state.score + 5, moves = state.moves + 1)
        var cleared = true
        while (cleared) {
            cleared = false
            for (r in 0..2) {
                val c0 = cells[r]
                val c1 = cells[3 + r]
                val c2 = cells[6 + r]
                if (c0 != 0 && c0 == c1 && c1 == c2) {
                    cells[r] = 0
                    cells[3 + r] = 0
                    cells[6 + r] = 0
                    cleared = true
                    next = next.copy(score = next.score + 30)
                }
            }
            if (cleared) {
                for (c in 0..2) {
                    val items = (0..2).map { cells[c * 3 + it] }.filter { it != 0 }
                    for (r in 0..2) cells[c * 3 + r] = if (r < items.size) items[r] else 0
                }
            }
        }
        next = next.copy(cells = cells)
        if (next.score >= 60) return next.copy(status = STATUS_WON)
        if (cells.none { it == 0 }) return next.copy(status = STATUS_LOST)
        return next
    }

    // ---------------------------------------------------------------- pipes

    private fun initPipes(base: IosGameState): IosGameState {
        val cells = MutableList(5) { Random(base.seed * 37L + it * 101).nextInt(4) }
        if (cells.all { it == 0 }) cells[0] = 1
        return base.copy(cells = cells, cursor = 0, aux = 0)
    }

    private fun playPipes(state: IosGameState, eff: Int): IosGameState {
        val cells = state.cells.toMutableList()
        return when (eff) {
            0 -> {
                cells[state.cursor] = (cells[state.cursor] + 1) % 4
                state.copy(cells = cells, score = state.score + 5, moves = state.moves + 1)
            }
            1 -> state.copy(cursor = (state.cursor + 1) % 5)
            else -> {
                if (cells.all { it == 0 }) {
                    state.copy(
                        status = STATUS_WON,
                        score = state.score + max(30, 150 - state.moves * 5),
                        moves = state.moves + 1
                    )
                } else {
                    val strikes = state.aux + 1
                    state.copy(
                        aux = strikes,
                        moves = state.moves + 1,
                        status = if (strikes >= 2) STATUS_LOST else STATUS_PLAYING
                    )
                }
            }
        }
    }

    // ---------------------------------------------------------------- liquid pour

    private val POUR_CAPS = intArrayOf(8, 5, 3)
    private val POUR_OFFSETS = intArrayOf(0, 8, 13)

    private fun pourAmounts(cells: List<Int>): IntArray {
        val amounts = IntArray(3)
        for (j in 0..2) {
            var count = 0
            for (slot in 0 until POUR_CAPS[j]) {
                if (cells.getOrElse(POUR_OFFSETS[j] + slot) { 0 } == 1) count++
            }
            amounts[j] = count
        }
        return amounts
    }

    private fun pourCells(amounts: IntArray): List<Int> {
        val cells = MutableList(16) { 0 }
        for (j in 0..2) {
            for (slot in 0 until amounts[j].coerceAtMost(POUR_CAPS[j])) {
                cells[POUR_OFFSETS[j] + slot] = 1
            }
        }
        return cells
    }

    private fun pourTransitions(a: IntArray): List<Pair<IntArray, Pair<Int, Int>>> {
        val out = ArrayList<Pair<IntArray, Pair<Int, Int>>>()
        for (from in 0..2) {
            if (a[from] == 0) continue
            for (to in 0..2) {
                if (from == to) continue
                val space = POUR_CAPS[to] - a[to]
                if (space <= 0) continue
                val move = min(a[from], space)
                if (move <= 0) continue
                val b = a.copyOf()
                b[from] -= move
                b[to] += move
                out.add(b to (from to to))
            }
        }
        return out
    }

    private fun pourGoalDistance(start: IntArray): Int {
        if (start.any { it == 4 }) return 0
        val seen = HashSet<String>()
        var frontier = ArrayDeque<IntArray>()
        frontier.add(start)
        seen.add(start.joinToString(","))
        var dist = 0
        while (frontier.isNotEmpty() && dist < 20) {
            val nextFrontier = ArrayDeque<IntArray>()
            for (cur in frontier) {
                for ((nxt, _) in pourTransitions(cur)) {
                    if (nxt.any { it == 4 }) return dist + 1
                    val key = nxt.joinToString(",")
                    if (seen.add(key)) nextFrontier.add(nxt)
                }
            }
            frontier = nextFrontier
            dist++
        }
        return 99
    }

    private fun liquidPourChoices(cells: List<Int>): List<Pair<Int, Int>> {
        val amounts = pourAmounts(cells)
        val options = ArrayList<Triple<Int, Int, Int>>()
        for ((nxt, pair) in pourTransitions(amounts)) {
            options.add(Triple(pourGoalDistance(nxt), pair.first, pair.second))
        }
        return options.sortedWith(compareBy({ it.first }, { it.second }, { it.third }))
            .map { it.second to it.third }
    }

    private fun playLiquidPour(state: IosGameState, eff: Int): IosGameState {
        val choices = liquidPourChoices(state.cells)
        val (from, to) = choices.getOrNull(eff) ?: return state
        val amounts = pourAmounts(state.cells)
        val move = min(amounts[from], POUR_CAPS[to] - amounts[to])
        if (move <= 0) return state
        amounts[from] -= move
        amounts[to] += move
        val cells = pourCells(amounts)
        val won = amounts.any { it == 4 }
        val next = state.copy(cells = cells, score = state.score + 10, moves = state.moves + 1)
        return when {
            won -> next.copy(status = STATUS_WON, score = next.score + max(60, 300 - next.moves * 20))
            next.moves >= 12 -> next.copy(status = STATUS_LOST)
            else -> next
        }
    }

    // ---------------------------------------------------------------- color mix

    private fun playColorMix(state: IosGameState, eff: Int): IosGameState {
        val strikes = state.aux shr 3
        val mix = state.aux and 0x7
        val bit = 1 shl eff
        val bad = (mix and bit) != 0 || (state.target and bit) == 0
        if (bad) {
            val nextStrikes = strikes + 1
            val next = state.copy(aux = (nextStrikes shl 3) or mix, moves = state.moves + 1)
            return if (nextStrikes >= 2) next.copy(status = STATUS_LOST) else next
        }
        val nextMix = mix or bit
        var next = state.copy(aux = (strikes shl 3) or nextMix, score = state.score + 15, moves = state.moves + 1)
        if (nextMix == state.target) next = next.copy(status = STATUS_WON, score = next.score + 30)
        return next
    }

    // ---------------------------------------------------------------- ball maze

    private fun playBallMaze(state: IosGameState, eff: Int): IosGameState {
        val cells = state.cells
        val pos = state.cursor
        val row = pos / 3
        val col = pos % 3
        val dest = when (eff) {
            0 -> if (row < 2) pos + 3 else -1
            1 -> if (row > 0) pos - 3 else -1
            2 -> if (col > 0) pos - 1 else -1
            else -> if (col < 2) pos + 1 else -1
        }
        if (dest < 0 || cells.getOrElse(dest) { 9 } == 9) {
            val bumps = state.aux + 1
            return state.copy(
                aux = bumps,
                moves = state.moves + 1,
                status = if (bumps >= 3) STATUS_LOST else STATUS_PLAYING
            )
        }
        var next = state.copy(cursor = dest, score = state.score + 5, moves = state.moves + 1)
        if (cells[dest] == 8) {
            next = next.copy(status = STATUS_WON, score = next.score + 50)
        }
        return next
    }

    // ---------------------------------------------------------------- liquid balance

    private fun initBalance(base: IosGameState): IosGameState {
        val mag = 1 + Random(base.seed).nextInt(3)
        val sign = if (Random(base.seed * 7 + 3).nextBoolean()) 1 else -1
        return base.copy(cells = listOf(mag * sign), aux = 0)
    }

    private fun playBalance(state: IosGameState, eff: Int): IosGameState {
        val tilt = (state.cells.firstOrNull() ?: 0) + if (eff == 0) -1 else 1
        val moves = state.moves + 1
        val next = state.copy(cells = listOf(tilt), moves = moves)
        return when {
            tilt == 0 -> next.copy(status = STATUS_WON, score = max(10, 50 - moves * 5))
            abs(tilt) >= 5 -> next.copy(status = STATUS_LOST)
            else -> next.copy(score = state.score + 1)
        }
    }

    // ---------------------------------------------------------------- bubble escape

    private fun initBubbleEscape(base: IosGameState): IosGameState {
        val rng = Random(base.seed)
        return base.copy(
            cells = List(6) { rng.nextInt(3) },
            cursor = 1,
            aux = 0
        )
    }

    private fun playBubbleEscape(state: IosGameState, eff: Int): IosGameState {
        if (eff == 1 || eff == 2) {
            val lane = (state.cursor + if (eff == 1) -1 else 1).coerceIn(0, 2)
            val moves = state.moves + 1
            val next = state.copy(cursor = lane, moves = moves)
            return if (moves >= 12) next.copy(status = STATUS_LOST) else next
        }
        val step = state.aux
        val lane = state.cursor
        if (state.cells.getOrElse(step) { -1 } == lane) {
            return state.copy(status = STATUS_LOST, moves = state.moves + 1)
        }
        val nextStep = step + 1
        val moves = state.moves + 1
        var next = state.copy(aux = nextStep, moves = moves, score = state.score + 5)
        if (nextStep >= 6) {
            next = next.copy(status = STATUS_WON, score = next.score + 50)
        } else if (moves >= 12) {
            next = next.copy(status = STATUS_LOST)
        }
        return next
    }

    // ---------------------------------------------------------------- sort layers

    private fun initSortLayers(base: IosGameState): IosGameState {
        val cells = mutableListOf(1, 2, 3, 4)
        Collections.shuffle(cells, Random(base.seed))
        if (cells == listOf(1, 2, 3, 4)) {
            cells[0] = 2
            cells[1] = 1
        }
        return base.copy(cells = cells)
    }

    private fun playSortLayers(state: IosGameState, eff: Int): IosGameState {
        val cells = state.cells.toMutableList()
        if (eff !in 0..2 || eff + 1 >= cells.size) return state
        val tmp = cells[eff]
        cells[eff] = cells[eff + 1]
        cells[eff + 1] = tmp
        val moves = state.moves + 1
        val correct = cells.indices.count { cells[it] == it + 1 }
        var next = state.copy(cells = cells, moves = moves, score = correct * 10)
        if (correct == cells.size) {
            return next.copy(status = STATUS_WON, score = next.score + max(10, 40 - moves * 4))
        }
        if (moves >= 9) return next.copy(status = STATUS_LOST)
        return next
    }
}
