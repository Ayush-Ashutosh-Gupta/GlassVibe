package com.aagstudios.glassvibe.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.SharedPreferences
import com.aagstudios.glassvibe.repository.GameProgressRepository
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

/**
 * Per-appWidgetId persistent storage for interactive home-screen game widgets.
 * Cleaned up automatically on onDeleted and migrated on onRestored.
 */
object WidgetMiniGameStore {
    private const val PREFS_NAME = "glassvibe_widget_minigames_v1"
    private const val KEY_TTT = "ttt_"
    private const val KEY_MEM = "mem_"
    private const val KEY_REACT = "react_"
    private const val KEY_SUDOKU = "sudoku_"
    private const val KEY_MERGE = "merge_"
    private const val KEY_AQUA = "aqua_"

    private val versionCounter = AtomicLong(0L)
    val storeVersion: Long
        get() = versionCounter.get()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun clearWidget(context: Context, appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        prefs(context).edit()
            .remove("$KEY_TTT$appWidgetId")
            .remove("$KEY_MEM$appWidgetId")
            .remove("$KEY_REACT$appWidgetId")
            .remove("$KEY_SUDOKU$appWidgetId")
            .remove("$KEY_MERGE$appWidgetId")
            .remove("$KEY_AQUA$appWidgetId")
            .apply()
        versionCounter.incrementAndGet()
    }

    @Synchronized
    fun migrateWidget(context: Context, oldId: Int, newId: Int) {
        val p = prefs(context)
        val editor = p.edit()
        listOf(KEY_TTT, KEY_MEM, KEY_REACT, KEY_SUDOKU, KEY_MERGE, KEY_AQUA).forEach { prefix ->
            val raw = p.getString("$prefix$oldId", null)
            if (raw != null) {
                editor.putString("$prefix$newId", raw)
                editor.remove("$prefix$oldId")
            }
        }
        editor.apply()
        versionCounter.incrementAndGet()
    }

    // ---- 1. Tic-Tac-Toe ----
    @Synchronized
    fun getTicTacToe(context: Context, appWidgetId: Int): TicTacToeWidgetState {
        val raw = prefs(context).getString("$KEY_TTT$appWidgetId", null) ?: return TicTacToeWidgetState()
        return try {
            val o = JSONObject(raw)
            val arr = o.optJSONArray("cells") ?: JSONArray()
            val cells = (0 until 9).map { i -> if (i < arr.length()) arr.optString(i, "") else "" }
            TicTacToeWidgetState(
                cells = cells,
                passAndPlay = o.optBoolean("pnp", false),
                currentTurn = o.optString("turn", "X"),
                xWins = o.optInt("xw", 0),
                oWins = o.optInt("ow", 0),
                draws = o.optInt("dw", 0),
                winner = o.optString("win", "").ifBlank { null },
                isDraw = o.optBoolean("draw", false)
            )
        } catch (_: Exception) {
            TicTacToeWidgetState()
        }
    }

    @Synchronized
    fun saveTicTacToe(context: Context, appWidgetId: Int, state: TicTacToeWidgetState) {
        val o = JSONObject().apply {
            put("cells", JSONArray(state.cells))
            put("pnp", state.passAndPlay)
            put("turn", state.currentTurn)
            put("xw", state.xWins)
            put("ow", state.oWins)
            put("dw", state.draws)
            put("win", state.winner ?: "")
            put("draw", state.isDraw)
        }
        prefs(context).edit().putString("$KEY_TTT$appWidgetId", o.toString()).commit()
        versionCounter.incrementAndGet()
    }

    // ---- 2. Memory Match ----
    @Synchronized
    fun getMemory(context: Context, appWidgetId: Int): MemoryWidgetState {
        val raw = prefs(context).getString("$KEY_MEM$appWidgetId", null)
        if (raw == null) {
            return MemoryWidgetEngine.create(seed = System.currentTimeMillis() + appWidgetId).also {
                saveMemory(context, appWidgetId, it)
            }
        }
        return try {
            val o = JSONObject(raw)
            val symArr = o.optJSONArray("sym") ?: JSONArray()
            val symbols = (0 until 8).map { i -> if (i < symArr.length()) symArr.optString(i, "◆") else "◆" }
            val matchArr = o.optJSONArray("mat") ?: JSONArray()
            val revArr = o.optJSONArray("rev") ?: JSONArray()
            val penArr = o.optJSONArray("pen") ?: JSONArray()
            MemoryWidgetState(
                symbols = symbols,
                matched = (0 until 8).map { i -> i < matchArr.length() && matchArr.optBoolean(i, false) },
                revealed = (0 until 8).map { i -> i < revArr.length() && revArr.optBoolean(i, false) },
                pendingMismatch = (0 until penArr.length()).map { i -> penArr.optInt(i) },
                moves = o.optInt("moves", 0),
                bestMoves = o.optInt("best", 0),
                isWon = o.optBoolean("won", false)
            )
        } catch (_: Exception) {
            MemoryWidgetEngine.create(seed = System.currentTimeMillis() + appWidgetId)
        }
    }

    @Synchronized
    fun saveMemory(context: Context, appWidgetId: Int, state: MemoryWidgetState) {
        val o = JSONObject().apply {
            put("sym", JSONArray(state.symbols))
            put("mat", JSONArray(state.matched))
            put("rev", JSONArray(state.revealed))
            put("pen", JSONArray(state.pendingMismatch))
            put("moves", state.moves)
            put("best", state.bestMoves)
            put("won", state.isWon)
        }
        prefs(context).edit().putString("$KEY_MEM$appWidgetId", o.toString()).commit()
        versionCounter.incrementAndGet()
    }

    // ---- 3. Reaction Test ----
    @Synchronized
    fun getReaction(context: Context, appWidgetId: Int): ReactionWidgetState {
        val raw = prefs(context).getString("$KEY_REACT$appWidgetId", null) ?: return ReactionWidgetState()
        return try {
            val o = JSONObject(raw)
            val phase = ReactionWidgetPhase.entries.find { it.name == o.optString("phase") }
                ?: ReactionWidgetPhase.IDLE
            ReactionWidgetState(
                phase = phase,
                armedAtElapsedMs = o.optLong("armed", 0L),
                lastMs = o.optInt("last", 0),
                bestMs = o.optInt("best", 0)
            )
        } catch (_: Exception) {
            ReactionWidgetState()
        }
    }

    @Synchronized
    fun saveReaction(context: Context, appWidgetId: Int, state: ReactionWidgetState) {
        val o = JSONObject().apply {
            put("phase", state.phase.name)
            put("armed", state.armedAtElapsedMs)
            put("last", state.lastMs)
            put("best", state.bestMs)
        }
        prefs(context).edit().putString("$KEY_REACT$appWidgetId", o.toString()).commit()
        versionCounter.incrementAndGet()
    }

    // ---- 4. Mini 4x4 Sudoku ----
    @Synchronized
    fun getSudoku(context: Context, appWidgetId: Int, forceDaily: Boolean = false): SudokuWidgetState {
        val today = GameProgressRepository.todayDateKey()
        val raw = prefs(context).getString("$KEY_SUDOKU$appWidgetId", null)
        if (raw != null) {
            try {
                val o = JSONObject(raw)
                val savedDay = o.optString("day", "")
                val solArr = o.optJSONArray("sol") ?: JSONArray()
                val fixArr = o.optJSONArray("fix") ?: JSONArray()
                val valArr = o.optJSONArray("val") ?: JSONArray()
                val solvedCount = o.optInt("solvedCount", 0)
                if (solArr.length() == 16 && (!forceDaily || savedDay == today)) {
                    return SudokuWidgetState(
                        solution = (0 until 16).map { solArr.optInt(it, 1) },
                        fixedMask = (0 until 16).map { fixArr.optBoolean(it, false) },
                        values = (0 until 16).map { valArr.optInt(it, 0) },
                        selectedCell = o.optInt("sel", -1),
                        moves = o.optInt("moves", 0),
                        solvedCount = solvedCount,
                        isWon = o.optBoolean("won", false),
                        dailyDateKey = savedDay
                    )
                }
            } catch (_: Exception) {
            }
        }
        val seed = if (forceDaily) today.hashCode().toLong() + 44L else System.currentTimeMillis() + appWidgetId
        return SudokuWidgetEngine.create(seed = seed, dailyDateKey = today).also {
            saveSudoku(context, appWidgetId, it)
        }
    }

    @Synchronized
    fun saveSudoku(context: Context, appWidgetId: Int, state: SudokuWidgetState) {
        val o = JSONObject().apply {
            put("sol", JSONArray(state.solution))
            put("fix", JSONArray(state.fixedMask))
            put("val", JSONArray(state.values))
            put("sel", state.selectedCell)
            put("moves", state.moves)
            put("solvedCount", state.solvedCount)
            put("won", state.isWon)
            put("day", state.dailyDateKey)
        }
        prefs(context).edit().putString("$KEY_SUDOKU$appWidgetId", o.toString()).commit()
        versionCounter.incrementAndGet()
    }

    // ---- 5. Number Merge 3x3 ----
    @Synchronized
    fun getNumMerge(context: Context, appWidgetId: Int): NumMergeWidgetState {
        val raw = prefs(context).getString("$KEY_MERGE$appWidgetId", null)
        if (raw == null) {
            return NumMergeWidgetEngine.create(seed = System.currentTimeMillis() + appWidgetId).also {
                saveNumMerge(context, appWidgetId, it)
            }
        }
        return try {
            val o = JSONObject(raw)
            val arr = o.optJSONArray("cells") ?: JSONArray()
            val cells = (0 until 9).map { i -> if (i < arr.length()) arr.optInt(i, 1) else 1 }
            NumMergeWidgetState(
                cells = cells,
                score = o.optInt("score", 0),
                bestScore = o.optInt("best", 0),
                moves = o.optInt("moves", 0),
                isGameOver = o.optBoolean("over", false)
            )
        } catch (_: Exception) {
            NumMergeWidgetEngine.create(seed = System.currentTimeMillis() + appWidgetId)
        }
    }

    @Synchronized
    fun saveNumMerge(context: Context, appWidgetId: Int, state: NumMergeWidgetState) {
        val o = JSONObject().apply {
            put("cells", JSONArray(state.cells))
            put("score", state.score)
            put("best", state.bestScore)
            put("moves", state.moves)
            put("over", state.isGameOver)
        }
        prefs(context).edit().putString("$KEY_MERGE$appWidgetId", o.toString()).commit()
        versionCounter.incrementAndGet()
    }

    // ---- 6. Aqua 4-Tube Sort ----
    @Synchronized
    fun getAquaSort(context: Context, appWidgetId: Int): AquaSortWidgetState {
        val raw = prefs(context).getString("$KEY_AQUA$appWidgetId", null)
        if (raw == null) {
            return AquaSortWidgetEngine.create(level = 1).also {
                saveAquaSort(context, appWidgetId, it)
            }
        }
        return try {
            val o = JSONObject(raw)
            val outer = o.optJSONArray("tubes") ?: JSONArray()
            val tubes = (0 until 4).map { t ->
                val inner = outer.optJSONArray(t) ?: JSONArray()
                (0 until inner.length()).map { j -> inner.optInt(j, 0) }
            }
            AquaSortWidgetState(
                tubes = tubes,
                selectedTube = o.optInt("sel", -1),
                moves = o.optInt("moves", 0),
                level = o.optInt("lvl", 1),
                isWon = o.optBoolean("won", false)
            )
        } catch (_: Exception) {
            AquaSortWidgetEngine.create(level = 1)
        }
    }

    @Synchronized
    fun saveAquaSort(context: Context, appWidgetId: Int, state: AquaSortWidgetState) {
        val outer = JSONArray()
        state.tubes.forEach { t -> outer.put(JSONArray(t)) }
        val o = JSONObject().apply {
            put("tubes", outer)
            put("sel", state.selectedTube)
            put("moves", state.moves)
            put("lvl", state.level)
            put("won", state.isWon)
        }
        prefs(context).edit().putString("$KEY_AQUA$appWidgetId", o.toString()).commit()
        versionCounter.incrementAndGet()
    }
}
