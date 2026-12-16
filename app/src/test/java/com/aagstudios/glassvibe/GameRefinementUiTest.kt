package com.aagstudios.glassvibe

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import com.aagstudios.glassvibe.games.GameController
import com.aagstudios.glassvibe.games.GameDifficulty
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.games.GameSessionHost
import com.aagstudios.glassvibe.games.arcade.ColorMatchGame
import com.aagstudios.glassvibe.games.arcade.SudokuMiniGame
import com.aagstudios.glassvibe.games.arcade.WordPuzzleGame
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.ui.screens.ArcadeHubScreen
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class GameRefinementUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun testController(
        difficulty: GameDifficulty = GameDifficulty.MEDIUM,
        level: Int = 1,
        onScore: (Int) -> Unit = {}
    ) = GameController(
        difficulty = difficulty,
        level = level,
        initialPaused = false,
        isDailyChallenge = false,
        restartToken = 1,
        onScoreUpdate = onScore,
        onPlaySound = {},
        onHaptic = {},
        onComplete = {}
    )

    @Test
    fun `sudoku 6x6 hard renders all 7 pad buttons cleanly on 360dp compact screen`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                SudokuMiniGame(controller = testController(difficulty = GameDifficulty.HARD))
            }
        }
        composeTestRule.waitForIdle()
        for (n in 1..6) {
            composeTestRule.onNodeWithTag("sudoku_num_$n").assertIsDisplayed()
        }
        composeTestRule.onNodeWithTag("sudoku_erase_btn").assertIsDisplayed()
    }

    @Test
    fun `word puzzle informs user when tapping GO with fewer than 5 letters`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                WordPuzzleGame(controller = testController())
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("word_go_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Enter 5 letters first (0/5)").assertIsDisplayed()
    }

    @Test
    fun `color match answers update interaction in light theme`() {
        var scoreChanged = false
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                ColorMatchGame(
                    controller = testController(
                        difficulty = GameDifficulty.HARD,
                        onScore = { scoreChanged = true }
                    )
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colormatch_yes_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(scoreChanged)
    }

    @Test
    fun `game session host pause overlay exposes haptics toggle and preserves session`() {
        val game2048 = GameRegistry.findById("game_2048")!!
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                GameSessionHost(
                    game = game2048,
                    physicsState = LiquidPhysicsState(),
                    onExit = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("game_pause_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Game Paused").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resume").assertIsDisplayed()
        composeTestRule.onNodeWithText("Haptics").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("No Vib").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resume").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Game Paused").assertDoesNotExist()
    }

    @Test
    fun `arcade hub category filters surface strategy, reflex, and hydraulic games`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                ArcadeHubScreen(
                    onLaunchGame = {},
                    onPinGamesWidget = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Brain").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("arcade_hub_grid").performScrollToNode(hasText("Tic-Tac-Toe"))
        composeTestRule.onNodeWithText("Tic-Tac-Toe").assertIsDisplayed()

        composeTestRule.onNodeWithTag("arcade_hub_grid").performScrollToIndex(0)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Reflex").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("arcade_hub_grid").performScrollToNode(hasText("Color Match"))
        composeTestRule.onNodeWithText("Color Match").assertIsDisplayed()

        composeTestRule.onNodeWithTag("arcade_hub_grid").performScrollToIndex(0)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Fluid").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("arcade_hub_grid").performScrollToNode(hasText("Liquid Balance"))
        composeTestRule.onNodeWithText("Liquid Balance").assertIsDisplayed()
    }
}
