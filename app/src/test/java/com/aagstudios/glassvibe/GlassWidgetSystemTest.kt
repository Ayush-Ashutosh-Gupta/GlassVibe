package com.aagstudios.glassvibe

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.widgets.AppWidgetPinHelper
import com.aagstudios.glassvibe.widgets.GlassCalendarWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassClockWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassDecorativeWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassGamesWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassIconsWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassLiquidBatteryWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassMusicWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassQuickLauncherWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassScreenTimeWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassSystemStatsWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassWeatherWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassWidgetActionReceiver
import com.aagstudios.glassvibe.widgets.GlassWidgetBitmapRenderer
import com.aagstudios.glassvibe.widgets.AquaSortWidgetState
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import com.aagstudios.glassvibe.widgets.HybridWidgetRemoteViewsBinder
import com.aagstudios.glassvibe.widgets.PinRequestResult
import com.aagstudios.glassvibe.widgets.WidgetBitmapCache
import com.aagstudios.glassvibe.widgets.WidgetMiniGameStore
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameEngine
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameState
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameStore
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameWidgets
import com.aagstudios.glassvibe.widgets.WidgetPinSuccessReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class GlassWidgetSystemTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        WidgetBitmapCache.clear()
        GlassWidgetStore.getAllActiveInstances(context).forEach {
            GlassWidgetStore.deleteInstance(context, it.appWidgetId)
        }
    }

    @Test
    fun `multiple installed widgets keep completely independent configs`() {
        val batteryBlue = WidgetCustomization(
            glassStyle = GlassStyle.LIQUID,
            tintIndex = 4,
            isDarkGlass = true,
            viscosity = FluidViscosity.WATER,
            presetName = "Liquid Blue"
        )
        val clockPurple = WidgetCustomization(
            glassStyle = GlassStyle.NEON_EDGE,
            tintIndex = 2,
            isDarkGlass = true,
            presetName = "Purple Neon"
        )
        val weatherClear = WidgetCustomization(
            glassStyle = GlassStyle.CRYSTAL,
            isDarkGlass = false,
            glassAlpha = 0.12f,
            tintIndex = 0,
            presetName = "Crystal Clear"
        )
        val musicDark = WidgetCustomization(
            glassStyle = GlassStyle.MATTE_DARK,
            isDarkGlass = true,
            glassAlpha = 0.48f,
            tintIndex = 7,
            presetName = "Dark Glass"
        )

        GlassWidgetStore.saveInstance(context, 101, "battery_liquid", batteryBlue, 180, 180)
        GlassWidgetStore.saveInstance(context, 102, "clock_minimal_digital", clockPurple, 220, 100)
        GlassWidgetStore.saveInstance(context, 103, "weather_minimal", weatherClear, 220, 100)
        GlassWidgetStore.saveInstance(context, 104, "music_now_playing", musicDark, 320, 170)

        GlassWidgetStore.saveInstance(
            context,
            102,
            "clock_neon",
            clockPurple.copy(cornerRadiusDp = 12, textScale = 1.25f)
        )

        val c1 = GlassWidgetStore.getInstanceOrNull(context, 101)!!
        val c2 = GlassWidgetStore.getInstanceOrNull(context, 102)!!
        val c3 = GlassWidgetStore.getInstanceOrNull(context, 103)!!
        val c4 = GlassWidgetStore.getInstanceOrNull(context, 104)!!

        assertEquals("battery_liquid", c1.widgetId)
        assertEquals(4, c1.customization.tintIndex)
        assertEquals(GlassStyle.LIQUID, c1.customization.glassStyle)

        assertEquals("clock_neon", c2.widgetId)
        assertEquals(12, c2.customization.cornerRadiusDp)

        assertEquals("weather_minimal", c3.widgetId)
        assertEquals(GlassStyle.CRYSTAL, c3.customization.glassStyle)
        assertFalse(c3.customization.isDarkGlass)

        assertEquals("music_now_playing", c4.widgetId)
        assertEquals(GlassStyle.MATTE_DARK, c4.customization.glassStyle)
        assertEquals(320, c4.widthDp)

        GlassWidgetStore.deleteInstance(context, 102)
        assertNull(GlassWidgetStore.getInstanceOrNull(context, 102))
        assertNotNull(GlassWidgetStore.getInstanceOrNull(context, 101))
        assertNotNull(GlassWidgetStore.getInstanceOrNull(context, 103))
        assertNotNull(GlassWidgetStore.getInstanceOrNull(context, 104))
    }

    @Test
    fun `pin success receiver binds queued widget config strictly to assigned appWidgetId`() {
        val widget = WidgetCatalogRepository.findById("battery_circular")!!
        val custom = widget.defaultCustomization.copy(tintIndex = 5, cornerRadiusDp = 30)

        GlassWidgetStore.enqueuePendingPin(context, "GlassLiquidBatteryWidgetProvider", widget, custom, pinToken = "tok-555")

        val receiver = WidgetPinSuccessReceiver()
        val intent = Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 555)
            putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, widget.id)
            putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassLiquidBatteryWidgetProvider")
            putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-555")
        }
        receiver.onReceive(context, intent)

        val bound = GlassWidgetStore.getInstanceOrNull(context, 555)
        assertNotNull(bound)
        assertEquals("battery_circular", bound!!.widgetId)
        assertEquals(5, bound.customization.tintIndex)
        assertEquals(30, bound.customization.cornerRadiusDp)
    }

    @Test
    fun `resizing and restoration update only target appWidgetId`() {
        val clock = WidgetCatalogRepository.findById("clock_flip")!!
        val provider = GlassClockWidgetProvider()
        val mgr = AppWidgetManager.getInstance(context)

        GlassWidgetStore.saveInstance(context, 201, clock.id, clock.defaultCustomization, 180, 120)
        GlassWidgetStore.saveInstance(context, 202, "clock_analog_glass", clock.defaultCustomization, 180, 180)

        val newOptions = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 340)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 380)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160)
        }
        provider.onAppWidgetOptionsChanged(context, mgr, 201, newOptions)

        val resized = GlassWidgetStore.getInstanceOrNull(context, 201)!!
        val untouched = GlassWidgetStore.getInstanceOrNull(context, 202)!!
        assertEquals(340, resized.widthDp)
        assertEquals(160, resized.heightDp)
        assertEquals(180, untouched.widthDp)
        assertEquals(180, untouched.heightDp)

        provider.onRestored(context, intArrayOf(201), intArrayOf(901))
        assertNull(GlassWidgetStore.getInstanceOrNull(context, 201))
        val restored = GlassWidgetStore.getInstanceOrNull(context, 901)!!
        assertEquals("clock_flip", restored.widgetId)
        assertEquals(340, restored.widthDp)
    }

    @Test
    fun `static background cache survives liquid slosh frame rendering and invalidates on config change`() {
        val widget = WidgetCatalogRepository.findById("battery_liquid")!!
        val custom = widget.defaultCustomization

        val bg1 = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(context, 301, widget, custom, 200, 200)
        val liqBurst = GlassWidgetBitmapRenderer.renderLiquidLayer(
            context = context,
            appWidgetId = 301,
            widget = widget,
            customization = custom,
            widthDp = 200,
            heightDp = 200,
            wavePhase = 2.4f,
            amplitudeScale = 1.6f,
            transientTiltDeg = 9f,
            bypassCache = true
        )
        val bg2 = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(context, 301, widget, custom, 200, 200)
        assertSame("Static glass background should remain cached during liquid slosh bursts", bg1, bg2)
        assertTrue(liqBurst.width >= 110)

        GlassWidgetStore.saveInstance(context, 301, widget.id, custom.copy(tintIndex = 2), 200, 200)
        val bg3 = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(
            context, 301, widget, custom.copy(tintIndex = 2), 200, 200
        )
        assertNotEquals("Updated config should produce distinct background bitmap", bg1, bg3)
    }

    @Test
    fun `unsupported launcher in Robolectric returns UnsupportedLauncher rather than false success`() {
        val widget = WidgetCatalogRepository.findById("battery_liquid")!!
        val result = AppWidgetPinHelper.pinWidgetToHomeScreen(context, widget, widget.defaultCustomization)
        assertTrue(
            "Pin helper must never falsely report success without confirmation",
            result is PinRequestResult.UnsupportedLauncher || result is PinRequestResult.AwaitingConfirmation
        )
        assertNotNull(
            GlassWidgetStore.peekDraftForProvider(context, GlassLiquidBatteryWidgetProvider::class.java.simpleName)
        )
    }

    @Test
    fun `all eleven widget providers execute updateInstance and bind per-instance configs cleanly`() {
        val mgr = AppWidgetManager.getInstance(context)
        val providers = listOf(
            GlassClockWidgetProvider() to WidgetCategory.CLOCKS,
            GlassWeatherWidgetProvider() to WidgetCategory.WEATHER,
            GlassLiquidBatteryWidgetProvider() to WidgetCategory.BATTERY,
            GlassSystemStatsWidgetProvider() to WidgetCategory.SYSTEM,
            GlassCalendarWidgetProvider() to WidgetCategory.CALENDAR,
            GlassMusicWidgetProvider() to WidgetCategory.MUSIC,
            GlassScreenTimeWidgetProvider() to WidgetCategory.LIQUID,
            GlassQuickLauncherWidgetProvider() to WidgetCategory.LIFESTYLE,
            GlassDecorativeWidgetProvider() to WidgetCategory.DECORATIVE,
            GlassGamesWidgetProvider() to WidgetCategory.GAMES,
            GlassIconsWidgetProvider() to WidgetCategory.LIFESTYLE
        )

        providers.forEachIndexed { idx, (provider, category) ->
            val widgetId = 700 + idx
            provider.onEnabled(context)
            provider.onUpdate(context, mgr, intArrayOf(widgetId))

            val stored = GlassWidgetStore.getInstanceOrNull(context, widgetId)
            assertNotNull("Expected stored config for $category", stored)
            val catalogItem = WidgetCatalogRepository.findById(stored!!.widgetId)
            assertNotNull(catalogItem)
            assertEquals(category, catalogItem!!.category)

            provider.onDeleted(context, intArrayOf(widgetId))
            assertNull(GlassWidgetStore.getInstanceOrNull(context, widgetId))
        }
    }

    @Test
    fun `every games category widget links to an existing GameRegistry definition`() {
        val gameWidgets = WidgetCatalogRepository.getWidgetsByCategory(WidgetCategory.GAMES)
        assertTrue(gameWidgets.size >= 8)
        for (gw in gameWidgets) {
            val gameId = gw.gameId
            assertNotNull("Missing gameId for ${gw.id}", gameId)
            assertNotNull("Unknown gameId '$gameId' on widget ${gw.id}", GameRegistry.findById(gameId!!))
        }
    }

    @Test
    fun `every catalog widget builds valid hybrid RemoteViews and bounded layer bitmaps`() {
        val sysData = RealSystemDataProvider.snapshotAll(context)
        for (item in WidgetCatalogRepository.allWidgets) {
            GlassWidgetStore.saveInstance(
                context = context,
                appWidgetId = 801,
                widgetId = item.id,
                customization = item.defaultCustomization,
                widthDp = item.sizeType.targetCols * 76,
                heightDp = item.sizeType.targetRows * 76,
                sync = true
            )
            val cfg = GlassWidgetStore.getInstanceOrNull(context, 801)!!
            val rv = HybridWidgetRemoteViewsBinder.buildRemoteViews(
                context = context,
                appWidgetId = 801,
                widget = item,
                instanceConfig = cfg,
                sysData = sysData
            )
            assertNotNull("RemoteViews null for ${item.id}", rv)

            val bg = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(
                context, 801, item, item.defaultCustomization, cfg.widthDp, cfg.heightDp
            )
            assertTrue("${item.id} bg width invalid", bg.width >= 110)
            assertTrue("${item.id} bg allocation exceeded safe limit", bg.allocationByteCount < 420_000)
            assertNotEquals("${item.id} bg center rendered transparent", 0, bg.getPixel(bg.width / 2, bg.height / 2))
        }
    }

    @Test
    fun `all 10 hybrid widget layouts inflate cleanly with required layer image views`() {
        val inflater = LayoutInflater.from(context)
        val hybridLayouts = listOf(
            R.layout.widget_hybrid_clock,
            R.layout.widget_hybrid_battery,
            R.layout.widget_hybrid_weather,
            R.layout.widget_hybrid_calendar_prod,
            R.layout.widget_hybrid_music,
            R.layout.widget_hybrid_system,
            R.layout.widget_hybrid_liquid,
            R.layout.widget_hybrid_lifestyle,
            R.layout.widget_hybrid_decorative,
            R.layout.widget_hybrid_games
        )
        for (resId in hybridLayouts) {
            val root = inflater.inflate(resId, null)
            assertNotNull(root.findViewById<View>(R.id.widget_root))
            assertNotNull(root.findViewById<View>(R.id.widget_placeholder_container))
            assertNotNull(root.findViewById<ImageView>(R.id.widget_glass_bg_image))
            assertNotNull(root.findViewById<ImageView>(R.id.widget_liquid_image))
            assertNotNull(root.findViewById<ImageView>(R.id.widget_glass_image))
        }
    }

    @Test
    fun `interactive action receiver toggles indexed todo, habit, hydration, and liquid level`() {
        val receiver = GlassWidgetActionReceiver()

        val initialTodoDone = UserPreferencesRepository.getTodos(context)[1].isDone
        receiver.onReceive(
            context,
            Intent(GlassWidgetActionReceiver.ACTION_TOGGLE_TODO_INDEX).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                putExtra(GlassWidgetActionReceiver.EXTRA_ITEM_INDEX, 1)
            }
        )
        assertEquals(!initialTodoDone, UserPreferencesRepository.getTodos(context)[1].isDone)

        val initialHabitDone = UserPreferencesRepository.getHabits(context)[0].completedToday
        receiver.onReceive(
            context,
            Intent(GlassWidgetActionReceiver.ACTION_TOGGLE_HABIT_INDEX).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                putExtra(GlassWidgetActionReceiver.EXTRA_ITEM_INDEX, 0)
            }
        )
        assertEquals(!initialHabitDone, UserPreferencesRepository.getHabits(context)[0].completedToday)

        val (initialWater, _) = UserPreferencesRepository.getWaterMl(context)
        receiver.onReceive(
            context,
            Intent(GlassWidgetActionReceiver.ACTION_WATER_SUB).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            }
        )
        assertEquals((initialWater - 250).coerceAtLeast(0), UserPreferencesRepository.getWaterMl(context).first)

        GlassWidgetStore.saveInstance(
            context, 912, "liquid_mana_orb", WidgetCustomization(manualLiquidLevel = 0.50f), 180, 180, sync = true
        )
        receiver.onReceive(
            context,
            Intent(GlassWidgetActionReceiver.ACTION_LIQUID_LEVEL_UP).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 912)
            }
        )
        val updatedLevel = GlassWidgetStore.getInstanceOrNull(context, 912)!!.customization.manualLiquidLevel
        assertEquals(0.62f, updatedLevel, 0.001f)
    }

    @Test
    fun `interactive game widget receiver isolates state per appWidgetId and cleans up on delete`() {
        val receiver = GlassWidgetActionReceiver()
        GlassWidgetStore.saveInstance(context, 951, "game_widget_tictactoe", WidgetCustomization(), 200, 200, sync = true)
        GlassWidgetStore.saveInstance(context, 952, "game_widget_tictactoe", WidgetCustomization(), 200, 200, sync = true)
        GlassWidgetStore.saveInstance(context, 953, "game_widget_water_sort", WidgetCustomization(), 200, 200, sync = true)

        IosGameStore.clearWidget(context, 951)
        IosGameStore.clearWidget(context, 952)
        IosGameStore.clearWidget(context, 953)

        fun tap(id: Int, widgetId: String, index: Int) {
            receiver.onReceive(
                context,
                Intent(GlassWidgetActionReceiver.ACTION_GAME_CELL_TAP).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    putExtra(GlassWidgetActionReceiver.EXTRA_WIDGET_ID, widgetId)
                    putExtra(GlassWidgetActionReceiver.EXTRA_ITEM_INDEX, index)
                }
            )
        }

        // Root tap starts Tic-Tac-Toe widget 951 only.
        tap(951, "game_widget_tictactoe", -1)
        val s951 = IosGameStore.load(context, 951, "game_widget_tictactoe")
        assertNotNull(s951)
        assertTrue(s951!!.started)
        assertEquals(0, s951.moves)
        assertNull(IosGameStore.load(context, 952, "game_widget_tictactoe"))

        // Overlay ◀ moves the cursor on widget 951 only.
        val cursorBefore = s951.cursor
        tap(951, "game_widget_tictactoe", 0)
        val moved = IosGameStore.load(context, 951, "game_widget_tictactoe")!!
        assertNotEquals(cursorBefore, moved.cursor)
        assertNull(IosGameStore.load(context, 952, "game_widget_tictactoe"))

        // Reset starts a fresh round and keeps best score.
        receiver.onReceive(
            context,
            Intent(GlassWidgetActionReceiver.ACTION_GAME_RESET).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 951)
                putExtra(GlassWidgetActionReceiver.EXTRA_WIDGET_ID, "game_widget_tictactoe")
            }
        )
        val reset = IosGameStore.load(context, 951, "game_widget_tictactoe")!!
        assertTrue(reset.started)
        assertEquals(0, reset.moves)
        assertEquals(moved.seed + 1, reset.seed)

        // Aqua Sort on 953: start with a root tap, then make one overlay pour.
        tap(953, "game_widget_water_sort", -1)
        val started = IosGameStore.load(context, 953, "game_widget_water_sort")
        assertNotNull(started)
        assertEquals(IosGameEngine.STATUS_PLAYING, started!!.status)
        val labels = IosGameWidgets.choices(started).drop(1).take(3)
        var pourIndex = -1
        var expected: IosGameState? = null
        for (i in labels.indices) {
            val next = IosGameEngine.tap(started, i, 0L)
            if (IosGameEngine.encode(next) != IosGameEngine.encode(started)) {
                pourIndex = i
                expected = next
                break
            }
        }
        assertTrue("water sort must offer a pour", pourIndex >= 0)
        tap(953, "game_widget_water_sort", pourIndex)
        val poured = IosGameStore.load(context, 953, "game_widget_water_sort")!!
        assertEquals(1, poured.moves)
        assertEquals(IosGameEngine.encode(expected!!), IosGameEngine.encode(poured))

        // Provider delete removes per-widget game state.
        GlassGamesWidgetProvider().onDeleted(context, intArrayOf(951, 952, 953))
        assertNull(IosGameStore.load(context, 951, "game_widget_tictactoe"))
        assertNull(IosGameStore.load(context, 953, "game_widget_water_sort"))
    }

}
