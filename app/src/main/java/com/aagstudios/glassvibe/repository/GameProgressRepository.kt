package com.aagstudios.glassvibe.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GameStatsRecord(
    val gameId: String,
    val bestScore: Int = 0,
    val highestLevel: Int = 1,
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val lastPlayedMs: Long = 0L,
    val dailyCompletedDate: String = ""
)

object GameStatsCalculator {
    fun recordOutcome(
        current: GameStatsRecord,
        score: Int,
        levelReached: Int,
        won: Boolean,
        nowMs: Long,
        todayDateKey: String,
        isDailyChallenge: Boolean
    ): GameStatsRecord {
        return current.copy(
            bestScore = maxOf(current.bestScore, score.coerceAtLeast(0)),
            highestLevel = maxOf(current.highestLevel, levelReached.coerceAtLeast(1)),
            gamesPlayed = current.gamesPlayed + 1,
            wins = current.wins + if (won) 1 else 0,
            lastPlayedMs = nowMs,
            dailyCompletedDate = if (isDailyChallenge && won) todayDateKey else current.dailyCompletedDate
        )
    }
}

object GameProgressRepository {
    private const val PREFS_NAME = "glassvibe_game_progress"
    private const val KEY_PREFIX_STATS = "stats_"
    private const val KEY_RECENT_GAMES = "recent_game_ids"
    private const val KEY_SOUND_ENABLED = "game_sound_enabled"
    private const val KEY_HAPTICS_ENABLED = "game_haptics_enabled"

    private val _progressVersion = MutableStateFlow(0L)
    val progressVersion: StateFlow<Long> = _progressVersion.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun bump() {
        _progressVersion.value = System.currentTimeMillis()
    }

    fun getStats(context: Context, gameId: String): GameStatsRecord {
        val raw = prefs(context).getString("$KEY_PREFIX_STATS$gameId", null)
            ?: return GameStatsRecord(gameId = gameId)
        return try {
            val o = JSONObject(raw)
            GameStatsRecord(
                gameId = gameId,
                bestScore = o.optInt("best", 0),
                highestLevel = o.optInt("lvl", 1),
                gamesPlayed = o.optInt("played", 0),
                wins = o.optInt("wins", 0),
                lastPlayedMs = o.optLong("lastMs", 0L),
                dailyCompletedDate = o.optString("daily", "")
            )
        } catch (_: Exception) {
            GameStatsRecord(gameId = gameId)
        }
    }

    fun getAllStats(context: Context): Map<String, GameStatsRecord> {
        val p = prefs(context)
        val result = mutableMapOf<String, GameStatsRecord>()
        p.all.keys.filter { it.startsWith(KEY_PREFIX_STATS) }.forEach { key ->
            val id = key.removePrefix(KEY_PREFIX_STATS)
            result[id] = getStats(context, id)
        }
        return result
    }

    fun recordGameStarted(context: Context, gameId: String) {
        val recent = getRecentlyPlayedGameIds(context, 12).toMutableList()
        recent.remove(gameId)
        recent.add(0, gameId)
        prefs(context).edit()
            .putString(KEY_RECENT_GAMES, recent.take(10).joinToString(","))
            .apply()
        bump()
    }

    fun recordGameResult(
        context: Context,
        gameId: String,
        score: Int,
        levelReached: Int = 1,
        won: Boolean = false,
        isDailyChallenge: Boolean = false
    ): GameStatsRecord {
        val current = getStats(context, gameId)
        val updated = GameStatsCalculator.recordOutcome(
            current = current,
            score = score,
            levelReached = levelReached,
            won = won,
            nowMs = System.currentTimeMillis(),
            todayDateKey = todayDateKey(),
            isDailyChallenge = isDailyChallenge
        )
        val o = JSONObject().apply {
            put("best", updated.bestScore)
            put("lvl", updated.highestLevel)
            put("played", updated.gamesPlayed)
            put("wins", updated.wins)
            put("lastMs", updated.lastPlayedMs)
            put("daily", updated.dailyCompletedDate)
        }
        val recent = getRecentlyPlayedGameIds(context, 12).toMutableList()
        recent.remove(gameId)
        recent.add(0, gameId)
        prefs(context).edit()
            .putString("$KEY_PREFIX_STATS$gameId", o.toString())
            .putString(KEY_RECENT_GAMES, recent.take(10).joinToString(","))
            .apply()
        UserPreferencesRepository.recordDailyActivity(context, todayDateKey())
        bump()
        // Refresh placed home-screen game launcher widgets cleanly
        try {
            com.aagstudios.glassvibe.widgets.GlassGamesWidgetProvider.refreshAll(context)
        } catch (_: Throwable) {
        }
        return updated
    }

    fun getRecentlyPlayedGameIds(context: Context, limit: Int = 8): List<String> {
        val raw = prefs(context).getString(KEY_RECENT_GAMES, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").filter { it.isNotBlank() }.take(limit)
    }

    fun isDailyCompletedToday(context: Context, gameId: String): Boolean {
        return getStats(context, gameId).dailyCompletedDate == todayDateKey()
    }

    fun isSoundEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SOUND_ENABLED, true)

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
        bump()
    }

    fun isHapticsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HAPTICS_ENABLED, true)

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
        bump()
    }
}
