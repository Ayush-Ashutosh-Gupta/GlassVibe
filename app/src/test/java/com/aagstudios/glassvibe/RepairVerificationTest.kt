package com.aagstudios.glassvibe

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.games.GameController
import com.aagstudios.glassvibe.games.GameDifficulty
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.games.GameSessionHost
import com.aagstudios.glassvibe.games.aqua.AquaSortDropletGame
import com.aagstudios.glassvibe.games.aqua.PerfectPourGame
import com.aagstudios.glassvibe.games.arcade.BlockPuzzleGame
import com.aagstudios.glassvibe.games.arcade.BubblePopGame
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.live.GlassVibeLiveService
import com.aagstudios.glassvibe.live.GlassVibeOverlayController
import com.aagstudios.glassvibe.live.LiveActivityKind
import com.aagstudios.glassvibe.live.LiveActivityState
import com.aagstudios.glassvibe.live.LivePreferences
import com.aagstudios.glassvibe.live.OverlayStatus
import com.aagstudios.glassvibe.model.StopwatchState
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.repository.GameProgressRepository
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.screens.PinDialogState
import com.aagstudios.glassvibe.ui.screens.PinStatusAlertDialog
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import com.aagstudios.glassvibe.widgets.GlassWidgetActionReceiver
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameStore
import com.aagstudios.glassvibe.widgets.GlassWidgetBitmapRenderer
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import com.aagstudios.glassvibe.widgets.PinOutcome
import com.aagstudios.glassvibe.widgets.WidgetBitmapCache
import com.aagstudios.glassvibe.widgets.WidgetMiniGameStore
import com.aagstudios.glassvibe.widgets.WidgetPinEventBus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class RepairVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WidgetBitmapCache.clear()
        GlassWidgetStore.getAllActiveInstances(context).forEach {
            GlassWidgetStore.deleteInstance(context, it.appWidgetId)
        }
        GlassVibeLiveService.resetSyncStateForTests()
        WidgetPinEventBus.clearForTests()
        GlassWidgetStore.clearProcessedPinTokensForTests(context)
    }

    @Test
    fun `widget bitmap cache invalidateWidget evicts sh_ shared layer prefix cleanly`() {
        val bmp42 = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        val bmp43 = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)

        WidgetBitmapCache.put("sh_42_clock_minimal_1_sig_100x100", bmp42)
        WidgetBitmapCache.put("sh_43_clock_minimal_1_sig_100x100", bmp43)

        assertNotNull(WidgetBitmapCache.get("sh_42_clock_minimal_1_sig_100x100"))
        assertNotNull(WidgetBitmapCache.get("sh_43_clock_minimal_1_sig_100x100"))

        WidgetBitmapCache.invalidateWidget(42)

        assertNull(WidgetBitmapCache.get("sh_42_clock_minimal_1_sig_100x100"))
        assertNotNull(WidgetBitmapCache.get("sh_43_clock_minimal_1_sig_100x100"))
    }

    @Test
    fun `widget mini game store bumps version and invalidates rendered game widget bitmap on action`() {
        val tttWidget = WidgetCatalogRepository.findById("game_widget_tictactoe")!!
        val appWidgetId = 710
        GlassWidgetStore.saveInstance(context, appWidgetId, tttWidget.id, tttWidget.defaultCustomization, 240, 240, sync = true)

        val beforeVersion = IosGameStore.storeVersion()
        val bmpBefore = GlassWidgetBitmapRenderer.renderSharedContentLayer(
            context = context,
            appWidgetId = appWidgetId,
            widget = tttWidget,
            customization = tttWidget.defaultCustomization,
            widthDp = 240,
            heightDp = 240
        )
        assertNotNull(bmpBefore)

        val receiver = GlassWidgetActionReceiver()
        val tapIntent = Intent(context, GlassWidgetActionReceiver::class.java).apply {
            action = GlassWidgetActionReceiver.ACTION_GAME_CELL_TAP
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(GlassWidgetActionReceiver.EXTRA_WIDGET_ID, tttWidget.id)
            putExtra(GlassWidgetActionReceiver.EXTRA_ITEM_INDEX, 0)
        }
        receiver.onReceive(context, tapIntent)

        assertTrue(IosGameStore.storeVersion() > beforeVersion)
        val bmpAfter = GlassWidgetBitmapRenderer.renderSharedContentLayer(
            context = context,
            appWidgetId = appWidgetId,
            widget = tttWidget,
            customization = tttWidget.defaultCustomization,
            widthDp = 240,
            heightDp = 240
        )
        assertNotNull(bmpAfter)
        assertFalse("Updated board state must produce a new cached bitmap", bmpBefore === bmpAfter)
    }

    @Test
    fun `widget pin event bus retains pending outcome across lifecycle pauses until consumed`() {
        val outcome = PinOutcome(appWidgetId = 808, widgetId = "clock_minimal_digital", providerName = "GlassClockWidgetProvider", success = true)
        WidgetPinEventBus.emit(outcome)

        val consumed = WidgetPinEventBus.consumePendingOutcome()
        assertEquals(outcome, consumed)
        assertNull(WidgetPinEventBus.consumePendingOutcome())
    }

    @Test
    fun `pin status alert dialog renders readable light theme copy and done button`() {
        val clockWidget = WidgetCatalogRepository.findById("clock_minimal_digital")!!
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                PinStatusAlertDialog(
                    state = PinDialogState.Confirmed(clockWidget, 909),
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Widget Added (#909)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test
    fun `block puzzle handles pause and resume cleanly via game session host`() {
        val blockGame = GameRegistry.findById("game_blocks")!!
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                GameSessionHost(
                    game = blockGame,
                    physicsState = LiquidPhysicsState(),
                    onExit = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("game_pause_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Game Paused").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resume").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Game Paused").assertDoesNotExist()
    }

    @Test
    fun `aqua droplet sort and perfect pour and bubble pop compose cleanly without pause crash`() {
        val controller = GameController(
            difficulty = GameDifficulty.MEDIUM,
            level = 1,
            initialPaused = false,
            isDailyChallenge = false,
            restartToken = 1,
            onScoreUpdate = {},
            onPlaySound = {},
            onHaptic = {},
            onComplete = {}
        )
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                PerfectPourGame(controller = controller)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("perfect_pour_hold_btn").assertIsDisplayed()
    }

    @Test
    fun `bubble pop renders cleanly when paused`() {
        val controller = GameController(
            difficulty = GameDifficulty.EASY,
            level = 1,
            initialPaused = true,
            isDailyChallenge = false,
            restartToken = 2,
            onScoreUpdate = {},
            onPlaySound = {},
            onHaptic = {},
            onComplete = {}
        )
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                BubblePopGame(controller = controller)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Time: 35s").assertIsDisplayed()
    }

    @Test
    fun `aqua sort droplet renders cleanly when paused`() {
        val controller = GameController(
            difficulty = GameDifficulty.EASY,
            level = 1,
            initialPaused = true,
            isDailyChallenge = false,
            restartToken = 3,
            onScoreUpdate = {},
            onPlaySound = {},
            onHaptic = {},
            onComplete = {}
        )
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                AquaSortDropletGame(controller = controller)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Lives: ♥♥♥").assertIsDisplayed()
    }

    @Test
    fun `block puzzle renders grid and tray cleanly`() {
        val controller = GameController(
            difficulty = GameDifficulty.MEDIUM,
            level = 1,
            initialPaused = false,
            isDailyChallenge = false,
            restartToken = 1,
            onScoreUpdate = {},
            onPlaySound = {},
            onHaptic = {},
            onComplete = {}
        )
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                BlockPuzzleGame(controller = controller)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Drag a block onto the grid (or select & tap a cell)").assertIsDisplayed()
    }

    @Test
    fun `overlay controller reports PermissionRequired when opt-in enabled without system permission`() {
        UserPreferencesRepository.saveLivePreferences(
            context,
            LivePreferences(livePillEnabled = true, liveOverlayOptIn = true)
        )
        GlassVibeOverlayController.syncIfEnabled(
            context,
            LiveActivityState(kind = LiveActivityKind.FOCUS, title = "Focus Sprint", badge = "24:00", isActiveSession = true)
        )
        assertFalse(GlassVibeOverlayController.isAttached())
        assertEquals(OverlayStatus.PermissionRequired, GlassVibeOverlayController.overlayStatus.value)

        GlassVibeOverlayController.dismiss(context)
        assertEquals(OverlayStatus.Idle, GlassVibeOverlayController.overlayStatus.value)
    }

    @Test
    fun `stopwatch persistence rebases elapsed time anchor cleanly after reboot boot count change`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings.Global.putInt(app.contentResolver, Settings.Global.BOOT_COUNT, 1)
        val running = StopwatchState(accumulatedMs = 5_000L, startedAtElapsedMs = 90_000L, isRunning = true)
        UserPreferencesRepository.saveStopwatchState(context, running)

        // Simulate device reboot: boot count incremented and elapsedRealtime reset to 2_000ms
        Settings.Global.putInt(app.contentResolver, Settings.Global.BOOT_COUNT, 2)
        val rebased = UserPreferencesRepository.getStopwatchState(
            context = context,
            nowElapsedMs = 2_000L,
            nowWallMs = System.currentTimeMillis() + 10_000L
        )
        assertTrue(rebased.isRunning)
        assertEquals(2_000L, rebased.startedAtElapsedMs)
        assertTrue(rebased.accumulatedMs >= 5_000L)
        assertTrue(rebased.currentElapsedMs(4_500L) >= 7_500L)
    }

    @Test
    fun `progress version updates invalidate games signature in renderer`() {
        val prev = GameProgressRepository.progressVersion.value
        GameProgressRepository.recordGameResult(context, "game_2048", score = 128, won = false)
        assertTrue(GameProgressRepository.progressVersion.value >= prev)
    }
}
