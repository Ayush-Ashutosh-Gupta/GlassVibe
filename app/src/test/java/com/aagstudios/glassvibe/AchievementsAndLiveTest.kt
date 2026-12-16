package com.aagstudios.glassvibe

import com.aagstudios.glassvibe.model.DailyStreakInfo
import com.aagstudios.glassvibe.model.PerformanceMode
import com.aagstudios.glassvibe.model.StopwatchState
import com.aagstudios.glassvibe.repository.AchievementEvaluator
import com.aagstudios.glassvibe.repository.DailyStreakCalculator
import com.aagstudios.glassvibe.repository.GameStatsRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsAndLiveTest {

    @Test
    fun `achievement evaluator unlocks expected badges for progress thresholds`() {
        val stats = mapOf(
            "game_tictactoe" to GameStatsRecord("game_tictactoe", bestScore = 100, gamesPlayed = 6, wins = 4),
            "game_memory" to GameStatsRecord("game_memory", bestScore = 340, gamesPlayed = 5, wins = 3),
            "game_reaction" to GameStatsRecord("game_reaction", bestScore = 780, gamesPlayed = 4, wins = 2),
            "game_2048" to GameStatsRecord("game_2048", bestScore = 512, gamesPlayed = 5, wins = 1, dailyCompletedDate = "2026-11-28"),
            "aqua_water_sort" to GameStatsRecord("aqua_water_sort", bestScore = 300, gamesPlayed = 3, wins = 1),
            "aqua_liquid_pour" to GameStatsRecord("aqua_liquid_pour", bestScore = 200, gamesPlayed = 2, wins = 0),
            "aqua_water_ripple" to GameStatsRecord("aqua_water_ripple", bestScore = 180, gamesPlayed = 1, wins = 0)
        )
        val achievements = AchievementEvaluator.evaluate(
            allStats = stats,
            streakInfo = DailyStreakInfo(currentStreak = 3, bestStreak = 3, lastActiveDay = "2026-11-28"),
            installedCount = 2,
            favoriteCount = 3,
            customThemeCount = 1,
            customPresetCount = 0
        )

        val unlockedIds = achievements.filter { it.unlocked }.map { it.id }.toSet()
        assertTrue("ach_first_pin" in unlockedIds)
        assertTrue("ach_widget_curator" in unlockedIds)
        assertTrue("ach_studio_maker" in unlockedIds)
        assertTrue("ach_arcade_explorer" in unlockedIds)
        assertTrue("ach_aqua_master" in unlockedIds)
        assertTrue("ach_daily_spark" in unlockedIds)
        assertTrue("ach_streak_3" in unlockedIds)
        assertTrue("ach_winner_10" in unlockedIds)
        assertTrue("ach_reaction_fast" in unlockedIds)
        assertTrue("ach_tile_legend" in unlockedIds)
        assertTrue("ach_session_25" in unlockedIds)
        assertEquals(11, achievements.size)
    }

    @Test
    fun `stopwatch state accumulates elapsed time only while running`() {
        val paused = StopwatchState(accumulatedMs = 4_200L, startedAtElapsedMs = 0L, isRunning = false)
        assertEquals(4_200L, paused.currentElapsedMs(99_000L))

        val running = StopwatchState(accumulatedMs = 4_200L, startedAtElapsedMs = 10_000L, isRunning = true)
        assertEquals(7_700L, running.currentElapsedMs(13_500L))
    }

    @Test
    fun `daily streak calculator increments consecutive days, ignores same-day duplicates, and resets on gaps`() {
        val day1 = DailyStreakCalculator.advance(DailyStreakInfo(), "2026-11-25")
        assertEquals(1, day1.currentStreak)
        assertEquals(1, day1.bestStreak)

        // Same day duplicate must not increment
        val sameDay = DailyStreakCalculator.advance(day1, "2026-11-25")
        assertEquals(day1, sameDay)

        // Consecutive day increments
        val day2 = DailyStreakCalculator.advance(day1, "2026-11-26")
        assertEquals(2, day2.currentStreak)
        assertEquals(2, day2.bestStreak)

        val day3 = DailyStreakCalculator.advance(day2, "2026-11-27")
        assertEquals(3, day3.currentStreak)
        assertEquals(3, day3.bestStreak)

        // Skipped day resets current streak but keeps bestStreak
        val afterGap = DailyStreakCalculator.advance(day3, "2026-11-29")
        assertEquals(1, afterGap.currentStreak)
        assertEquals(3, afterGap.bestStreak)
        assertEquals("2026-11-29", afterGap.lastActiveDay)
    }

    @Test
    fun `performance mode intervals cap balanced and performance at 60 FPS and throttle battery saver and reduced motion`() {
        assertTrue(PerformanceMode.BALANCED.targetFrameIntervalNs in 15_000_000L..16_700_000L)
        assertTrue(PerformanceMode.PERFORMANCE.targetFrameIntervalNs in 15_000_000L..16_700_000L)
        assertTrue(PerformanceMode.BATTERY_SAVER.targetFrameIntervalNs >= 30_000_000L)
        assertTrue(PerformanceMode.REDUCED_MOTION.targetFrameIntervalNs >= 90_000_000L)
        assertFalse(PerformanceMode.BALANCED.label.contains("120", ignoreCase = true))
    }
}
