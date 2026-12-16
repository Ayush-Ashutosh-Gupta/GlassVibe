package com.aagstudios.glassvibe.repository

import android.content.Context
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.games.GameSection
import com.aagstudios.glassvibe.model.DailyStreakInfo
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.widgets.GlassWidgetStore

data class AchievementItem(
    val id: String,
    val title: String,
    val description: String,
    val badgeLabel: String,
    val progress: Int,
    val target: Int,
    val unlocked: Boolean
)

object AchievementEvaluator {
    fun evaluate(
        allStats: Map<String, GameStatsRecord>,
        streakInfo: DailyStreakInfo,
        installedCount: Int,
        favoriteCount: Int,
        customThemeCount: Int,
        customPresetCount: Int
    ): List<AchievementItem> {
        val totalPlayed = allStats.values.sumOf { it.gamesPlayed }
        val totalWins = allStats.values.sumOf { it.wins }
        val distinctGames = allStats.values.count { it.gamesPlayed > 0 }
        val aquaIds = GameRegistry.aquaGames.map { it.id }.toSet()
        val distinctAqua = allStats.entries.count { it.key in aquaIds && it.value.gamesPlayed > 0 }
        val dailyCompletedCount = allStats.values.count { it.dailyCompletedDate.isNotBlank() }
        val reactionBestPts = allStats["game_reaction"]?.bestScore ?: 0
        val mergeBest = maxOf(
            allStats["game_2048"]?.bestScore ?: 0,
            allStats["game_nummerge"]?.bestScore ?: 0
        )
        val studioEdits = customThemeCount + customPresetCount

        return listOf(
            AchievementItem(
                id = "ach_first_pin",
                title = "Home Architect",
                description = "Place your first GlassVibe widget on the home screen.",
                badgeLabel = "PIN",
                progress = installedCount.coerceAtMost(1),
                target = 1,
                unlocked = installedCount >= 1
            ),
            AchievementItem(
                id = "ach_widget_curator",
                title = "Glass Curator",
                description = "Save 3 or more favorite widgets in Discover.",
                badgeLabel = "FAV",
                progress = favoriteCount.coerceAtMost(3),
                target = 3,
                unlocked = favoriteCount >= 3
            ),
            AchievementItem(
                id = "ach_studio_maker",
                title = "Studio Craft",
                description = "Create a custom theme or saved widget preset in Studio.",
                badgeLabel = "MIX",
                progress = studioEdits.coerceAtMost(1),
                target = 1,
                unlocked = studioEdits >= 1
            ),
            AchievementItem(
                id = "ach_arcade_explorer",
                title = "Arcade Explorer",
                description = "Play 5 different games across Arcade & Aqua.",
                badgeLabel = "5X",
                progress = distinctGames.coerceAtMost(5),
                target = 5,
                unlocked = distinctGames >= 5
            ),
            AchievementItem(
                id = "ach_aqua_master",
                title = "Aqua Master",
                description = "Try 3 fluid games in Aqua Arcade.",
                badgeLabel = "H2O",
                progress = distinctAqua.coerceAtMost(3),
                target = 3,
                unlocked = distinctAqua >= 3
            ),
            AchievementItem(
                id = "ach_daily_spark",
                title = "Daily Challenger",
                description = "Complete a Daily Challenge puzzle.",
                badgeLabel = "DAY",
                progress = dailyCompletedCount.coerceAtMost(1),
                target = 1,
                unlocked = dailyCompletedCount >= 1
            ),
            AchievementItem(
                id = "ach_streak_3",
                title = "3-Day Flow",
                description = "Keep a 3-day play streak alive.",
                badgeLabel = "3D",
                progress = streakInfo.bestStreak.coerceAtMost(3),
                target = 3,
                unlocked = streakInfo.bestStreak >= 3
            ),
            AchievementItem(
                id = "ach_winner_10",
                title = "Glass Champion",
                description = "Reach 10 total wins across widgets & full games.",
                badgeLabel = "WIN",
                progress = totalWins.coerceAtMost(10),
                target = 10,
                unlocked = totalWins >= 10
            ),
            AchievementItem(
                id = "ach_reaction_fast",
                title = "Lightning Reflex",
                description = "Score 700+ pts (<300 ms) in Reaction Test.",
                badgeLabel = "MS",
                progress = reactionBestPts.coerceAtMost(700),
                target = 700,
                unlocked = reactionBestPts >= 700
            ),
            AchievementItem(
                id = "ach_tile_legend",
                title = "Tile Strategist",
                description = "Reach 256+ pts in 2048 or Number Merge.",
                badgeLabel = "256",
                progress = mergeBest.coerceAtMost(256),
                target = 256,
                unlocked = mergeBest >= 256
            ),
            AchievementItem(
                id = "ach_session_25",
                title = "Playground Regular",
                description = "Complete 25 total game rounds.",
                badgeLabel = "25",
                progress = totalPlayed.coerceAtMost(25),
                target = 25,
                unlocked = totalPlayed >= 25
            )
        )
    }
}

object AchievementsRepository {
    fun getAchievements(context: Context): List<AchievementItem> {
        val allStats = GameProgressRepository.getAllStats(context)
        val streak = UserPreferencesRepository.getDailyStreak(context)
        val installedCount = try {
            GlassWidgetStore.getAllActiveInstances(context).size
        } catch (_: Exception) {
            0
        }
        val favCount = UserPreferencesRepository.getFavorites(context).size
        val customThemeCount = ThemeManager.customThemes.value.size
        val customPresetCount = UserPreferencesRepository.getCustomPresets(context).size
        return AchievementEvaluator.evaluate(
            allStats = allStats,
            streakInfo = streak,
            installedCount = installedCount,
            favoriteCount = favCount,
            customThemeCount = customThemeCount,
            customPresetCount = customPresetCount
        )
    }
}
