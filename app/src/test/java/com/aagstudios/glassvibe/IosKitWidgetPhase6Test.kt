package com.aagstudios.glassvibe

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.model.BirthdayTarget
import com.aagstudios.glassvibe.model.ExpenseEntry
import com.aagstudios.glassvibe.model.FinanceSnapshot
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.IosWidgetUpdateScheduler
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameEngine
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameState
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameStore
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameWidgets
import com.aagstudios.glassvibe.widgets.shared.ios.IosKit
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetDrawer
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.max

/**
 * Phase 6 proof for the 22 playable game widgets:
 * routing and catalog coverage, every-size rendering in light and dark themes, credit band,
 * battery cadence, persisted state across redraws, and real rules tests for every game
 * (start by tap, move by tap, score, win, lose, restart keeping best).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class IosKitWidgetPhase6Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("glassvibe_game_progress", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("glassvibe_ios_games", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private val games: Set<String> = IosWidgetRouting.GAME_IDS

    private val expectedGames = setOf(
        "game_widget_2048", "game_widget_tictactoe", "game_widget_nummerge", "game_widget_sudoku",
        "game_widget_memory", "game_widget_water_sort", "game_widget_bubble_pop", "game_widget_reaction",
        "game_widget_daily_puzzle", "game_widget_perfect_pour", "game_widget_sliding",
        "game_widget_color_match", "game_widget_blocks", "game_widget_pipes",
        "game_widget_liquid_pour", "game_widget_fill_glass", "game_widget_color_mix",
        "game_widget_water_ripple", "game_widget_ball_maze", "game_widget_liquid_balance",
        "game_widget_bubble_escape", "game_widget_sort_layers"
    )

    // ---------------------------------------------------------------- routing / catalog

    @Test
    fun routingCoversEveryGameWidgetOnTheIosKit() {
        assertEquals(22, expectedGames.size)
        assertEquals(expectedGames, games)
        assertEquals(22, IosGameEngine.GAME_KEY_BY_WIDGET.size)
        assertEquals(games, IosGameEngine.GAME_KEY_BY_WIDGET.keys)
        assertEquals(139, IosWidgetRouting.ALL_IDS.size)
        assertTrue(IosWidgetRouting.ALL_IDS.containsAll(games))

        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val catalogGames = WidgetCatalogRepository.allWidgets.filter { it.category == WidgetCategory.GAMES }
        assertEquals(games, catalogGames.map { it.id }.toSet())
        for (id in games) {
            val widget = requireNotNull(widgetById[id]) { "Catalog missing $id" }
            assertEquals("$id category", WidgetCategory.GAMES, widget.category)
            assertEquals("$id gameId", IosGameEngine.GAME_KEY_BY_WIDGET.getValue(id), widget.gameId)
            assertEquals("$id engine gameId", widget.gameId, IosGameEngine.gameIdFor(id))
            assertTrue("$id must be a kit widget", IosWidgetRouting.isKitWidget(id))
            assertTrue("$id must force full canvas", IosWidgetRouting.forceFullCanvas(id))
            assertTrue("$id must route to game", IosWidgetRouting.isGame(id))
            assertTrue(IosGameEngine.TITLE_BY_GAME.containsKey(widget.gameId))
        }
        for (other in listOf("clock_glass", "fin_budget_ring", "health_water_ring", "util_torch", "game_missing")) {
            assertFalse("$other must not route to game", IosWidgetRouting.isGame(other))
        }
    }

    @Test
    fun gamesHaveOverlayControlsAndNoBackgroundTick() {
        for (id in games) {
            assertTrue("$id must expose overlay buttons", IosWidgetDrawer.hasOverlayControls(id))
            assertNull("$id must not alarm tick (base)", IosWidgetUpdateScheduler.cadenceFor(id))
            assertNull("$id must not alarm tick (context)", IosWidgetUpdateScheduler.cadenceFor(context, id))
        }
        assertFalse(IosWidgetDrawer.hasOverlayControls("clock_glass"))
        assertFalse(IosWidgetDrawer.hasOverlayControls("fin_budget_ring"))
    }

    // ---------------------------------------------------------------- rendering

    @Test
    fun everyGameRendersAtDeclaredSizeInLightAndDarkWithAndWithoutData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val rich = RichData.build()
        val empty = RealSystemDataState()
        for (id in games) {
            val widget = requireNotNull(widgetById[id]) { "Catalog missing $id" }
            val (w, h) = renderSize(widget.sizeType)
            for (dark in listOf(false, true)) {
                val customization = WidgetCustomization(isDarkGlass = dark)
                assertTrue(
                    "$id no pixels with empty data (dark=$dark)",
                    bitmapHasVisiblePixels(render(widget, w, h, customization, empty))
                )
                assertTrue(
                    "$id no pixels with rich data (dark=$dark)",
                    bitmapHasVisiblePixels(render(widget, w, h, customization, rich))
                )
            }
        }
    }

    @Test
    fun everyGameNeverCrashesAtAllSizesLightAndDark() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val edge = RealSystemDataState(
            finance = FinanceSnapshot(monthlyBudget = -100.0, savingsTarget = 0.0, savingsCurrent = -20.0, currencySymbol = ""),
            productivity = ProductivitySnapshot(waterMlToday = -300, waterGoalMl = 0, stepCountToday = 0, hasActivityPermission = false),
            birthday = BirthdayTarget(title = "", dayOfMonth = 31, month = 2, year = 0)
        )
        val datasets = listOf(RealSystemDataState(), RichData.build(), edge)
        for (id in games) {
            val widget = requireNotNull(widgetById[id])
            for (size in WidgetSizeType.entries) {
                val (w, h) = renderSize(size)
                for (data in datasets) {
                    for (dark in listOf(false, true)) {
                        val bitmap = render(widget, w, h, WidgetCustomization(isDarkGlass = dark), data, appWidgetId = 1)
                        if (size == widget.sizeType) {
                            assertTrue("$id at $size produced no pixels", bitmapHasVisiblePixels(bitmap))
                        }
                    }
                }
            }
        }
    }

    @Test
    fun creditMatchesStudioTextAndEveryGameRenderCarriesCreditBandPixels() {
        assertEquals("AAG Studios - AAG AI Maniac Builder", IosKit.CREDIT_TEXT)
        val tokens = WidgetVisualTokens.resolve(context, WidgetCustomization())
        val w = 320
        val h = 320
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        IosKit.drawCredit(Canvas(bitmap), w.toFloat(), h.toFloat(), tokens)
        var painted = 0
        for (y in h - 34 until h) {
            for (x in 0 until w) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 0) painted++
            }
        }
        assertTrue("Credit text drew no pixels", painted > 20)

        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val rich = RichData.build()
        for (id in games) {
            val widget = requireNotNull(widgetById[id])
            val (rw, rh) = renderSize(widget.sizeType)
            val rendered = render(widget, rw, rh, WidgetCustomization(isDarkGlass = true), rich)
            var band = 0
            for (y in rh - 26 until rh) {
                for (x in 0 until rw) {
                    if (Color.alpha(rendered.getPixel(x, y)) > 0) band++
                }
            }
            assertTrue("$id missing credit band pixels", band > 20)
        }
    }

    // ---------------------------------------------------------------- store / persistence

    @Test
    fun storePersistsAndDecodesGameState() {
        val v0 = IosGameStore.storeVersion()
        val state = IosGameEngine.start("game_widget_tictactoe", 42L, NOW, 10)
            .copy(cells = listOf(1, 0, 2, 0, 1, 0, 0, 0, 2), cursor = 3, score = 30, moves = 4)
        IosGameStore.save(context, 5, state)
        assertEquals(v0 + 1, IosGameStore.storeVersion())

        val loaded = IosGameStore.load(context, 5, "game_widget_tictactoe")
        assertEquals(state, loaded)
        assertEquals(IosGameEngine.encode(state), IosGameEngine.encode(loaded!!))
        assertEquals(state, IosGameEngine.decode(IosGameEngine.encode(state)))
        assertNull("wrong widget must not load", IosGameStore.load(context, 5, "game_widget_2048"))
        assertNull("wrong widget id must not load", IosGameStore.load(context, 6, "game_widget_tictactoe"))
        assertFalse(context.getSharedPreferences("glassvibe_ios_games", Context.MODE_PRIVATE).getString("game_5", null).isNullOrBlank())

        assertNull(IosGameEngine.decode(null))
        assertNull(IosGameEngine.decode(""))
        assertNull(IosGameEngine.decode("junk"))
        assertNull(IosGameEngine.decode("v2|a|b|1|0|0|0|0|0|0|0|0|0|"))
        assertNull(IosGameEngine.decode("v1|a|b|1|0|0|0|0|0|0|0|0|0"))
        assertNull(IosGameEngine.decode("v1|a|b|1|x|0|0|0|0|0|0|0|0|"))

        val v1 = IosGameStore.storeVersion()
        IosGameStore.migrateWidget(context, 5, 7)
        assertEquals(v1 + 1, IosGameStore.storeVersion())
        assertNull(IosGameStore.load(context, 5, "game_widget_tictactoe"))
        assertEquals(state, IosGameStore.load(context, 7, "game_widget_tictactoe"))
        val v2 = IosGameStore.storeVersion()
        IosGameStore.migrateWidget(context, 7, 7)
        assertEquals(v2, IosGameStore.storeVersion())
        IosGameStore.clearWidget(context, 7)
        assertEquals(v2 + 1, IosGameStore.storeVersion())
        assertNull(IosGameStore.load(context, 7, "game_widget_tictactoe"))
    }

    @Test
    fun savedBoardSurvivesRedrawAndRendersDifferentFromIdle() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val data = RichData.build()
        for (id in games) {
            val widget = requireNotNull(widgetById[id])
            val (w, h) = renderSize(widget.sizeType)
            val customization = WidgetCustomization(isDarkGlass = true)
            val idle = render(widget, w, h, customization, data, appWidgetId = 3)
            assertTrue("$id idle no pixels", bitmapHasVisiblePixels(idle))

            val playing = IosGameEngine.start(id, 42L, NOW, 0)
            IosGameStore.save(context, 3, playing)
            val first = render(widget, w, h, customization, data, appWidgetId = 3)
            val second = render(widget, w, h, customization, data, appWidgetId = 3)
            assertTrue("$id playing no pixels", bitmapHasVisiblePixels(first))
            assertTrue("$id playing redraw is not deterministic", samePixels(first, second))
            assertEquals(playing, IosGameStore.load(context, 3, id))
            assertFalse("$id playing render equals idle render", samePixels(first, idle))

            val won = winGame(id).copy(best = winGame(id).score)
            IosGameStore.save(context, 3, won)
            val wonBitmap = render(widget, w, h, customization, data, appWidgetId = 3)
            assertTrue("$id won no pixels", bitmapHasVisiblePixels(wonBitmap))

            val lost = loseGame(id)
            IosGameStore.save(context, 3, lost)
            val lostBitmap = render(widget, w, h, customization, data, appWidgetId = 3)
            assertTrue("$id lost no pixels", bitmapHasVisiblePixels(lostBitmap))
        }
    }

    // ---------------------------------------------------------------- engine rules

    @Test
    fun everyGameStartsAndOffersPromptAndChoices() {
        for (id in games) {
            val idle = IosGameEngine.idle(id)
            assertEquals(id, idle.widgetId)
            assertEquals(IosGameEngine.gameIdFor(id), idle.gameId)
            assertFalse("$id idle must not be started", idle.started)
            assertTrue("$id idle choices must be empty", IosGameWidgets.choices(idle).isEmpty())
            assertTrue("$id idle prompt must not be blank", IosGameWidgets.prompt(idle).isNotBlank())

            val startedByTap = IosGameEngine.tap(idle, -1, NOW)
            assertTrue("$id tap on idle must start", startedByTap.started)
            assertEquals(id, startedByTap.widgetId)
            assertEquals(IosGameEngine.STATUS_PLAYING, startedByTap.status)
            assertEquals(0, startedByTap.score)
            assertEquals(0, startedByTap.moves)
            assertEquals(IosGameEngine.seedFor(id, NOW), startedByTap.seed)
            assertEquals(NOW, startedByTap.startedAtMs)
            assertTrue("$id started must offer choices", IosGameWidgets.choices(startedByTap).isNotEmpty())
            assertTrue("$id started prompt must not be blank", IosGameWidgets.prompt(startedByTap).isNotBlank())

            val fresh = fresh(id)
            assertTrue("$id start() must be started", fresh.started)
            assertEquals(IosGameEngine.STATUS_PLAYING, fresh.status)
            assertEquals(IosGameEngine.gameIdFor(id), fresh.gameId)
            assertEquals(id, fresh.widgetId)
            assertTrue("$id fresh must offer choices", IosGameWidgets.choices(fresh).isNotEmpty())
            assertTrue("$id fresh prompt must not be blank", IosGameWidgets.prompt(fresh).isNotBlank())

            // Tapping an overlay that does not exist is ignored.
            assertEquals(IosGameEngine.encode(fresh), IosGameEngine.encode(IosGameEngine.tap(fresh, 7, NOW)))
        }
    }

    @Test
    fun timingGamesScoreOnTheLiveClockAndNeverTickInBackground() {
        val timingIds = listOf(
            "game_widget_reaction", "game_widget_perfect_pour",
            "game_widget_fill_glass", "game_widget_water_ripple"
        )
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val data = RichData.build()
        for (id in timingIds) {
            assertNull("$id must not alarm tick while playing", IosWidgetUpdateScheduler.cadenceFor(id))
            val start = IosGameEngine.start(id, 42L, NOW, 0)
            assertEquals("$id fresh must expose one tap choice", 1, IosGameWidgets.choices(start).size)
            assertEquals("$id prompt must explain timing", true, IosGameWidgets.prompt(start).isNotBlank())

            val hitAt = if (id == "game_widget_water_ripple") {
                NOW + start.target.toLong() - 200L
            } else {
                NOW + start.target.toLong()
            }
            val hit = IosGameEngine.tap(start, -1, hitAt)
            assertEquals("$id tap on target must win", IosGameEngine.STATUS_WON, hit.status)
            assertTrue("$id win must score > 0", hit.score > 0)
            assertEquals(1, hit.moves)

            val miss = IosGameEngine.tap(start, -1, NOW + start.target.toLong() * 2L)
            assertEquals("$id tap off target must lose", IosGameEngine.STATUS_LOST, miss.status)
            assertEquals(0, miss.score)

            val widget = requireNotNull(widgetById[id])
            val (w, h) = renderSize(widget.sizeType)
            for (dark in listOf(false, true)) {
                val customization = WidgetCustomization(isDarkGlass = dark)
                val live = start.copy(startedAtMs = SystemClock.elapsedRealtime() - start.target / 2L)
                IosGameStore.save(context, 1, live)
                val bitmap = render(widget, w, h, customization, data, appWidgetId = 1)
                assertTrue("$id live timing render produced no pixels (dark=$dark)", bitmapHasVisiblePixels(bitmap))
                assertEquals("$id live state must survive redraw", live, IosGameStore.load(context, 1, id))
            }
        }
    }

    @Test
    fun everyGameMakesAReachableMoveByTap() {
        for (id in games) {
            val start = fresh(id)
            val labels = IosGameWidgets.choices(start).take(4).map { it.label }
            assertTrue("$id needs at least one choice", labels.isNotEmpty())
            var moved: IosGameState? = null
            for (k in labels.indices) {
                val next = IosGameEngine.tap(start, k - 1, NOW + start.target)
                if (IosGameEngine.encode(next) != IosGameEngine.encode(start)) {
                    moved = next
                    break
                }
            }
            assertNotNull("$id no reachable tap changed state ($labels)", moved)
            assertTrue("$id move must not corrupt game id", moved!!.started && moved.gameId == start.gameId)
        }
    }

    @Test
    fun everyGameCanWinAndScore() {
        for (id in games) {
            val won = winGame(id)
            assertEquals("$id script must end WON\n${IosGameEngine.encode(won)}", IosGameEngine.STATUS_WON, won.status)
            assertTrue("$id win must score > 0", won.score > 0)
            assertTrue("$id win must record moves", won.moves > 0)
            assertEquals("$id best must track score", max(won.best, won.score), won.best)
            assertTrue("$id finished choices must be empty", IosGameWidgets.choices(won).isEmpty())
            assertTrue("$id finished prompt must not be blank", IosGameWidgets.prompt(won).isNotBlank())
        }
    }

    @Test
    fun everyGameCanLose() {
        for (id in games) {
            val lost = loseGame(id)
            assertEquals("$id script must end LOST\n${IosGameEngine.encode(lost)}", IosGameEngine.STATUS_LOST, lost.status)
            assertTrue("$id lost must record moves", lost.moves > 0)
            assertTrue("$id finished choices must be empty", IosGameWidgets.choices(lost).isEmpty())
        }
    }

    @Test
    fun everyFinishedGameRestartsAndKeepsBest() {
        for (id in games) {
            for (finished in listOf(winGame(id), loseGame(id))) {
                val best = max(finished.best, finished.score)
                val restarted = IosGameEngine.tap(finished, -1, NOW + 120_000L)
                assertTrue("$id restart must start", restarted.started)
                assertEquals("$id restart status", IosGameEngine.STATUS_PLAYING, restarted.status)
                assertEquals("$id restart score", 0, restarted.score)
                assertEquals("$id restart moves", 0, restarted.moves)
                assertEquals("$id restart seed advances", finished.seed + 1, restarted.seed)
                assertEquals("$id restart keeps best", best, restarted.best)
                assertEquals("$id restart starts now", NOW + 120_000L, restarted.startedAtMs)
                assertNotEquals("$id restart must change state", IosGameEngine.encode(finished), IosGameEngine.encode(restarted))
                assertTrue("$id restarted choices", IosGameWidgets.choices(restarted).isNotEmpty())
            }
        }
    }

    // ---------------------------------------------------------------- game scripts

    private fun winGame(id: String): IosGameState {
        val start = fresh(id)
        return when (IosGameEngine.gameIdFor(id)) {
            "game_2048" -> tapLabel(start.copy(cells = listOf(1024, 1024) + List(14) { 0 }), "←")
            "game_tictactoe" -> script(start, listOf("▶", "Place X", "Place X", "▶", "Place X", "▶", "Place X"))
            "game_nummerge" -> script(start, listOf("4", "4", "4"))
            "game_sudoku" -> winSudoku(start)
            "game_memory" -> winMemory(start)
            "aqua_water_sort" -> script(start, listOf("1→3", "2→1", "2→3"))
            "game_bubblepop" -> winBubblePop(start)
            "game_reaction" -> tapLabel(start, "Tap!", NOW + start.target)
            "game_word" -> winWord(start)
            "aqua_perfect_pour" -> tapLabel(start, "Pour!", NOW + start.target)
            "game_sliding" -> winSliding(start)
            "game_colormatch" -> winColorMatch(start)
            "game_blocks" -> script(start, listOf("Col 1", "Col 1", "Col 1", "Col 2", "Col 2", "Col 2", "Col 3"))
            "game_pipes" -> winPipes(start)
            "aqua_liquid_pour" -> script(start, listOf("1→2", "2→3", "3→1", "2→3", "1→2", "2→3"))
            "aqua_fill_glass" -> tapLabel(start, "Stop", NOW + start.target * 9 / 10)
            "aqua_color_mix" -> winColorMix(start)
            "aqua_water_ripple" -> tapLabel(start, "Stop", NOW + start.target - 100)
            "aqua_ball_maze" -> script(start, listOf("↓", "↓", "→", "→"))
            "aqua_liquid_balance" -> winBalance(start)
            "aqua_bubble_escape" -> script(start, listOf("Step", "Step", "Step", "Step", "Step", "▶", "Step"))
            "aqua_sort_layers" -> winSortLayers(start)
            else -> error("No win script for $id")
        }
    }

    private fun loseGame(id: String): IosGameState {
        val start = fresh(id)
        return when (IosGameEngine.gameIdFor(id)) {
            "game_2048" -> tapLabel(
                start.copy(cells = listOf(2, 4, 2, 4, 4, 2, 4, 2, 8, 16, 32, 16, 0, 2, 4, 8)),
                "←"
            )
            "game_tictactoe" -> script(start, listOf("Place X", "Place X", "Place X", "Place X"))
            "game_nummerge" -> script(start, listOf("2", "2", "2", "2", "2", "2", "2", "2", "2"))
            "game_sudoku" -> loseSudoku(start)
            "game_memory" -> loseMemory(start)
            "aqua_water_sort" -> script(
                start,
                listOf(
                    "1→3", "1→4", "2→1", "1→4", "2→1", "1→2", "2→1", "1→2", "2→1", "1→2",
                    "2→1", "1→2", "2→1", "1→2", "2→1", "1→2", "2→1", "1→2", "2→1", "1→2",
                    "2→1", "1→2", "2→1", "1→2", "2→1"
                )
            )
            "game_bubblepop" -> loseBubblePop(start)
            "game_reaction" -> tapLabel(start, "Tap!", NOW)
            "game_word" -> loseWord(start)
            "aqua_perfect_pour" -> tapLabel(start, "Pour!", NOW)
            "game_sliding" -> {
                val near = start.copy(cells = listOf(1, 2, 3, 4, 0, 5, 6, 7, 8), cursor = 4, moves = 59)
                tapLabel(near, IosGameWidgets.choices(near).first().label)
            }
            "game_colormatch" -> loseColorMatch(start)
            "game_blocks" -> script(start, listOf("Col 1", "Col 2", "Col 3", "Col 1", "Col 2", "Col 3", "Col 1", "Col 2", "Col 3"))
            "game_pipes" -> script(start, listOf("Check", "Check"))
            "aqua_liquid_pour" -> script(
                start,
                listOf("1→2", "2→3", "3→1", "2→3", "1→2", "2→1", "1→2", "2→1", "1→2", "2→1", "1→2", "2→1")
            )
            "aqua_fill_glass" -> tapLabel(start, "Stop", NOW)
            "aqua_color_mix" -> loseColorMix(start)
            "aqua_water_ripple" -> tapLabel(start, "Stop", NOW + 500)
            "aqua_ball_maze" -> script(start, listOf("←", "←", "←"))
            "aqua_liquid_balance" -> loseBalance(start)
            "aqua_bubble_escape" -> script(start, List(12) { "◀" })
            "aqua_sort_layers" -> loseSortLayers(start)
            else -> error("No loss script for $id")
        }
    }

    private fun script(start: IosGameState, labels: List<String>, nowMs: Long = NOW): IosGameState {
        var state = start
        for (label in labels) {
            assertEquals("${start.widgetId} ended before '$label'", IosGameEngine.STATUS_PLAYING, state.status)
            state = tapLabel(state, label, nowMs)
        }
        return state
    }

    private fun winSudoku(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("sudoku win loop stuck", guard++ < 60)
            val digit = IosGameEngine.SUDOKU_SOLUTION[IosGameEngine.SUDOKU_EMPTIES[s.cursor]]
            while (s.target != digit) s = tapLabel(s, "Next")
            s = tapLabel(s, "Check")
        }
        return s
    }

    private fun loseSudoku(start: IosGameState): IosGameState {
        var s = start
        repeat(2) {
            assertEquals(IosGameEngine.STATUS_PLAYING, s.status)
            val digit = IosGameEngine.SUDOKU_SOLUTION[IosGameEngine.SUDOKU_EMPTIES[s.cursor]]
            val wrong = if (digit <= 4) (digit % 4) + 1 else 1
            var guard = 0
            while (s.target != wrong) {
                assertTrue("sudoku loss loop stuck", guard++ < 10)
                s = tapLabel(s, "Next")
            }
            s = tapLabel(s, "Check")
        }
        return s
    }

    private fun winMemory(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("memory win loop stuck", guard++ < 80)
            val mask = s.aux and 0xF
            if (s.target == -1) {
                val i = (0..3).first { (mask and (1 shl it)) == 0 }
                while (s.cursor != i) s = tapLabel(s, "▶")
                s = tapLabel(s, "Flip")
            } else {
                val target = s.target
                val j = (0..3).first {
                    it != target && (mask and (1 shl it)) == 0 && s.cells[it] == s.cells[target]
                }
                while (s.cursor != j) s = tapLabel(s, "▶")
                s = tapLabel(s, "Flip")
            }
        }
        return s
    }

    private fun loseMemory(start: IosGameState): IosGameState {
        var s = start
        repeat(3) {
            assertEquals(IosGameEngine.STATUS_PLAYING, s.status)
            val mask = s.aux and 0xF
            val unmatched = (0..3).filter { (mask and (1 shl it)) == 0 }
            val a = unmatched.first()
            val b = unmatched.first { s.cells[it] != s.cells[a] }
            var guard = 0
            while (s.cursor != a) {
                assertTrue("memory loss loop stuck (a)", guard++ < 10)
                s = tapLabel(s, "▶")
            }
            s = tapLabel(s, "Flip")
            guard = 0
            while (s.cursor != b) {
                assertTrue("memory loss loop stuck (b)", guard++ < 10)
                s = tapLabel(s, "▶")
            }
            s = tapLabel(s, "Flip")
        }
        return s
    }

    private fun winWord(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("word win loop stuck", guard++ < IosGameEngine.WORD_LIST.size + 4)
            val correct = IosGameEngine.WORD_LIST[s.cells[s.target]]
            s = tapLabel(s, correct)
        }
        return s
    }

    private fun loseWord(start: IosGameState): IosGameState {
        var s = start
        repeat(2) {
            assertEquals(IosGameEngine.STATUS_PLAYING, s.status)
            val wrong = IosGameEngine.WORD_LIST[s.cells[(s.target + 1) % 4]]
            s = tapLabel(s, wrong)
        }
        return s
    }

    private fun winColorMatch(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("colormatch win loop stuck", guard++ < 10)
            s = tapLabel(s, IosGameEngine.COLOR_WORDS[s.cells[1]])
        }
        return s
    }

    private fun loseColorMatch(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("colormatch loss loop stuck", guard++ < 10)
            val ink = s.cells[1]
            val option = (0..3).first { s.cells[4 + it] != ink }
            s = tapLabel(s, IosGameEngine.COLOR_WORDS[s.cells[4 + option]])
        }
        return s
    }

    private fun winBubblePop(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("bubblepop win loop stuck", guard++ < 30)
            s = if (s.cells[s.cursor] == 1) tapLabel(s, "Pop") else tapLabel(s, "▶")
        }
        return s
    }

    private fun loseBubblePop(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("bubblepop loss loop stuck", guard++ < 30)
            s = if (s.cells[s.cursor] == 2) tapLabel(s, "Pop") else tapLabel(s, "▶")
        }
        return s
    }

    private fun winPipes(start: IosGameState): IosGameState {
        var s = start
        for (i in 0 until 5) {
            var guard = 0
            while (s.cells[s.cursor] != 0) {
                assertTrue("pipes rotate stuck", guard++ < 10)
                s = tapLabel(s, "Rotate")
            }
            s = tapLabel(s, "Next")
        }
        assertEquals(listOf(0, 0, 0, 0, 0), s.cells)
        return tapLabel(s, "Check")
    }

    private fun winColorMix(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("color mix win loop stuck", guard++ < 10)
            val target = s.target
            val mix = s.aux and 7
            val bit = (0..2).first { (target and (1 shl it)) != 0 && (mix and (1 shl it)) == 0 }
            s = tapLabel(s, listOf("Red", "Green", "Blue")[bit])
        }
        return s
    }

    private fun loseColorMix(start: IosGameState): IosGameState {
        var s = start
        val target = s.target
        val badBit = (0..2).first { (target and (1 shl it)) == 0 }
        val label = listOf("Red", "Green", "Blue")[badBit]
        s = tapLabel(s, label)
        assertEquals(IosGameEngine.STATUS_PLAYING, s.status)
        return tapLabel(s, label)
    }

    private fun winBalance(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("balance win loop stuck", guard++ < 12)
            val tilt = s.cells[0]
            s = tapLabel(s, if (tilt > 0) "←" else "→")
        }
        assertEquals(0, s.cells[0])
        return s
    }

    private fun loseBalance(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("balance loss loop stuck", guard++ < 12)
            val tilt = s.cells[0]
            s = tapLabel(s, if (tilt > 0) "→" else "←")
        }
        assertTrue(abs(s.cells[0]) >= 5)
        return s
    }

    private fun winSortLayers(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("sort layers win loop stuck", guard++ < 20)
            val i = (0..2).first { s.cells[it] > s.cells[it + 1] }
            s = tapLabel(s, "${i + 1}↔${i + 2}")
        }
        assertEquals(listOf(1, 2, 3, 4), s.cells)
        return s
    }

    private fun loseSortLayers(start: IosGameState): IosGameState {
        var s = start
        var guard = 0
        while (s.status == IosGameEngine.STATUS_PLAYING) {
            assertTrue("sort layers loss loop stuck", guard++ < 20)
            val i = (0..2).first { i ->
                val c = s.cells.toMutableList()
                val tmp = c[i]; c[i] = c[i + 1]; c[i + 1] = tmp
                c != listOf(1, 2, 3, 4)
            }
            s = tapLabel(s, "${i + 1}↔${i + 2}")
        }
        return s
    }

    private fun winSliding(start: IosGameState): IosGameState {
        val goal = listOf(1, 2, 3, 4, 5, 6, 7, 8, 0)
        fun pack(cells: List<Int>): Long {
            var k = 0L
            for (v in cells) k = k * 9L + v
            return k
        }
        val startKey = pack(start.cells)
        val parent = HashMap<Long, Pair<Long, Int>>()
        val queue = ArrayDeque<List<Int>>()
        queue.add(start.cells)
        var found: Long? = if (start.cells == goal) startKey else null
        while (queue.isNotEmpty() && found == null) {
            val cur = queue.removeFirst()
            val curKey = pack(cur)
            val blank = cur.indexOf(0)
            for (dest in slidingNeighbors(blank)) {
                val next = cur.toMutableList()
                val moved = next[dest]
                next[blank] = moved
                next[dest] = 0
                val nk = pack(next)
                if (nk == startKey || parent.containsKey(nk)) continue
                parent[nk] = curKey to moved
                if (next == goal) {
                    found = nk
                    break
                }
                queue.add(next)
            }
        }
        val goalKey = requireNotNull(found) { "sliding puzzle unsolvable from ${start.cells}" }
        val labels = ArrayList<Int>()
        var k = goalKey
        while (k != startKey) {
            val (prev, moved) = parent.getValue(k)
            labels.add(moved)
            k = prev
        }
        labels.reverse()
        var s = start
        for (label in labels) s = tapLabel(s, label.toString())
        assertTrue("sliding BFS path was too long", labels.size in 2..30)
        return s
    }

    private fun slidingNeighbors(blank: Int): List<Int> {
        val col = blank % 3
        val out = ArrayList<Int>(4)
        if (blank >= 3) out.add(blank - 3)
        if (blank < 6) out.add(blank + 3)
        if (col > 0) out.add(blank - 1)
        if (col < 2) out.add(blank + 1)
        return out
    }

    // ---------------------------------------------------------------- helpers

    private val NOW = 5000L

    private fun fresh(id: String): IosGameState = IosGameEngine.start(id, 42L, NOW, 0)

    /** Taps the reachable choice with display [label] (root tap for index 0, overlay for 1..3). */
    private fun tapLabel(state: IosGameState, label: String, nowMs: Long = NOW): IosGameState {
        val choices = IosGameWidgets.choices(state)
        val k = choices.indexOfFirst { it.label == label }
        assertTrue(
            "Expected '$label' in ${choices.map { it.label }} for ${state.widgetId} [${IosGameEngine.encode(state)}]",
            k >= 0
        )
        assertTrue("'$label' for ${state.widgetId} needs choice slot $k beyond overlay (0..3)", k <= 3)
        val next = IosGameEngine.tap(state, k - 1, nowMs)
        assertNotEquals(
            "Tap '$label' did not change ${state.widgetId} [${IosGameEngine.encode(state)}]",
            IosGameEngine.encode(state),
            IosGameEngine.encode(next)
        )
        return next
    }

    private fun samePixels(a: Bitmap, b: Bitmap): Boolean {
        if (a.width != b.width || a.height != b.height) return false
        for (y in 0 until a.height) {
            for (x in 0 until a.width) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) return false
            }
        }
        return true
    }

    private fun renderSize(size: WidgetSizeType): Pair<Int, Int> = when (size) {
        WidgetSizeType.SMALL_2x2 -> 280 to 280
        WidgetSizeType.PILL_2x1 -> 320 to 160
        WidgetSizeType.MEDIUM_4x2 -> 440 to 220
        WidgetSizeType.WIDE_4x1 -> 480 to 135
        WidgetSizeType.LARGE_4x4 -> 320 to 320
        else -> 320 to 160
    }

    private fun render(
        widget: WidgetItem,
        width: Int,
        height: Int,
        customization: WidgetCustomization,
        data: RealSystemDataState,
        appWidgetId: Int = 1
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        IosWidgetDrawer.draw(
            context = context,
            canvas = Canvas(bitmap),
            width = width,
            height = height,
            appWidgetId = appWidgetId,
            widget = widget,
            customization = customization,
            sysData = data,
            mode = SharedRenderMode.REMOTE_FULL_CANVAS
        )
        return bitmap
    }

    private fun bitmapHasVisiblePixels(bitmap: Bitmap): Boolean {
        var nonEmpty = 0
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 8) {
                    nonEmpty++
                    if (nonEmpty > 40) return true
                }
            }
        }
        return false
    }

    private object RichData {
        fun build(): RealSystemDataState {
            val now = System.currentTimeMillis()
            return RealSystemDataState(
                finance = FinanceSnapshot(
                    monthlyBudget = 1200.0,
                    expenses = listOf(
                        ExpenseEntry(id = "e1", title = "Groceries", amount = 180.5, category = "Food", timestampMs = now),
                        ExpenseEntry(id = "e2", title = "Coffee", amount = 12.0, category = "Food", timestampMs = now)
                    ),
                    savingsTarget = 2000.0,
                    savingsCurrent = 650.0,
                    currencySymbol = "$"
                ),
                productivity = ProductivitySnapshot(
                    waterMlToday = 1250,
                    waterGoalMl = 2500,
                    stepCountToday = 6543,
                    hasActivityPermission = true
                ),
                birthday = BirthdayTarget(title = "Mia", dayOfMonth = 31, month = 12, year = 1990),
                torchOn = true,
                torchSupported = true
            )
        }
    }
}
