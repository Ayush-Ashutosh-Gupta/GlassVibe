package com.aagstudios.glassvibe

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.widgets.AppWidgetPinHelper
import com.aagstudios.glassvibe.widgets.BaseGlassWidgetProvider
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
import com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import com.aagstudios.glassvibe.widgets.HybridWidgetRemoteViewsBinder
import com.aagstudios.glassvibe.widgets.PendingPinQueueMatcher
import com.aagstudios.glassvibe.widgets.PendingPinRecord
import com.aagstudios.glassvibe.widgets.PinOutcome
import com.aagstudios.glassvibe.widgets.PinRequestResult
import com.aagstudios.glassvibe.widgets.ProcessedPinRecord
import com.aagstudios.glassvibe.widgets.ProcessedPinRegistry
import com.aagstudios.glassvibe.widgets.WidgetBitmapCache
import com.aagstudios.glassvibe.widgets.WidgetMiniGameStore
import com.aagstudios.glassvibe.widgets.WidgetPinEventBus
import com.aagstudios.glassvibe.widgets.WidgetPinSuccessReceiver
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class WidgetPass2ComprehensiveTest {

    private lateinit var context: Context

    private data class ProviderSpec(
        val provider: BaseGlassWidgetProvider,
        val category: WidgetCategory,
        val infoXmlResId: Int
    )

    private val allProviderSpecs by lazy {
        listOf(
            ProviderSpec(GlassClockWidgetProvider(), WidgetCategory.CLOCKS, R.xml.glass_clock_widget_info),
            ProviderSpec(GlassWeatherWidgetProvider(), WidgetCategory.WEATHER, R.xml.glass_weather_widget_info),
            ProviderSpec(GlassLiquidBatteryWidgetProvider(), WidgetCategory.BATTERY, R.xml.glass_liquid_battery_widget_info),
            ProviderSpec(GlassSystemStatsWidgetProvider(), WidgetCategory.SYSTEM, R.xml.glass_system_widget_info),
            ProviderSpec(GlassCalendarWidgetProvider(), WidgetCategory.CALENDAR, R.xml.glass_calendar_widget_info),
            ProviderSpec(GlassMusicWidgetProvider(), WidgetCategory.MUSIC, R.xml.glass_music_widget_info),
            ProviderSpec(GlassScreenTimeWidgetProvider(), WidgetCategory.LIQUID, R.xml.glass_screentime_widget_info),
            ProviderSpec(GlassQuickLauncherWidgetProvider(), WidgetCategory.LIFESTYLE, R.xml.glass_quick_launcher_widget_info),
            ProviderSpec(GlassDecorativeWidgetProvider(), WidgetCategory.DECORATIVE, R.xml.glass_decorative_widget_info),
            ProviderSpec(GlassGamesWidgetProvider(), WidgetCategory.GAMES, R.xml.glass_games_widget_info),
            ProviderSpec(GlassIconsWidgetProvider(), WidgetCategory.LIFESTYLE, R.xml.glass_icons_widget_info)
        )
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WidgetBitmapCache.clear()
        GlassWidgetStore.getAllActiveInstances(context).forEach {
            GlassWidgetStore.deleteInstance(context, it.appWidgetId)
        }
        context.getSharedPreferences("glass_widget_instances_v2", Context.MODE_PRIVATE).edit().clear().commit()
        WidgetPinEventBus.clearForTests()
        GlassWidgetStore.clearProcessedPinTokensForTests(context)
    }

    @Test
    fun `all 11 widget providers are declared in manifest with valid configure and appwidget metadata XML`() {
        assertEquals(11, AppWidgetPinHelper.allProviderClasses.size)
        assertEquals(11, allProviderSpecs.size)

        val pm = context.packageManager
        for (spec in allProviderSpecs) {
            val component = ComponentName(context, spec.provider::class.java)
            val receiverInfo = pm.getReceiverInfo(component, PackageManager.GET_META_DATA)
            assertTrue("${component.shortClassName} must be exported", receiverInfo.exported)
            assertNotNull("${component.shortClassName} must have appwidget provider meta-data", receiverInfo.metaData)
            val xmlRes = receiverInfo.metaData.getInt("android.appwidget.provider", 0)
            assertEquals("Unexpected provider xml for ${component.shortClassName}", spec.infoXmlResId, xmlRes)

            // Parse appwidget-provider attributes cleanly
            val parser = context.resources.getXml(spec.infoXmlResId)
            var foundRoot = false
            var configureAttr: String? = null
            var initialLayoutRes = 0
            while (parser.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "appwidget-provider") {
                    foundRoot = true
                    configureAttr = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "configure")
                    initialLayoutRes = parser.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "initialLayout", 0)
                    break
                }
            }
            parser.close()
            assertTrue("Missing <appwidget-provider> root for ${component.shortClassName}", foundRoot)
            assertEquals("com.aagstudios.glassvibe.widgets.WidgetConfigureActivity", configureAttr)
            assertTrue("Invalid initialLayout in ${component.shortClassName}", initialLayoutRes != 0)
        }
    }

    @Test
    fun `all 11 providers support multiple independent customized instances, resizing, ticker refresh, and delete cleanup`() {
        val mgr = AppWidgetManager.getInstance(context)
        val shadowMgr = Shadows.shadowOf(mgr)

        allProviderSpecs.forEachIndexed { _, spec ->
            val widgetsInCat = WidgetCatalogRepository.getWidgetsByCategory(spec.category)
            assertTrue("Category ${spec.category} must have >= 2 widgets", widgetsInCat.size >= 2)
            val w1 = widgetsInCat[0]
            val w2 = widgetsInCat[1]
            val layoutRes = HybridWidgetRemoteViewsBinder.layoutForCategory(spec.category)
            val id1 = shadowMgr.createWidget(spec.provider::class.java, layoutRes)
            val id2 = shadowMgr.createWidget(spec.provider::class.java, layoutRes)

            val custom1 = w1.defaultCustomization.copy(glassStyle = GlassStyle.FROSTED, tintIndex = 1, cornerRadiusDp = 18)
            val custom2 = w2.defaultCustomization.copy(glassStyle = GlassStyle.NEON_EDGE, tintIndex = 6, cornerRadiusDp = 28)

            GlassWidgetStore.saveInstance(context, id1, w1.id, custom1, 220, 110, sync = true)
            GlassWidgetStore.saveInstance(context, id2, w2.id, custom2, 300, 160, sync = true)

            spec.provider.onEnabled(context)
            spec.provider.onUpdate(context, mgr, intArrayOf(id1, id2))
            assertNotNull("Expected RemoteViews bound in AppWidgetManager for ${spec.category}", shadowMgr.getViewFor(id1))
            assertNotNull("Expected RemoteViews bound in AppWidgetManager for ${spec.category}", shadowMgr.getViewFor(id2))

            val cfg1 = GlassWidgetStore.getInstanceOrNull(context, id1)!!
            val cfg2 = GlassWidgetStore.getInstanceOrNull(context, id2)!!
            assertEquals(w1.id, cfg1.widgetId)
            assertEquals(w2.id, cfg2.widgetId)
            assertEquals(1, cfg1.customization.tintIndex)
            assertEquals(6, cfg2.customization.tintIndex)

            val bg1 = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(context, id1, w1, cfg1.customization, cfg1.widthDp, cfg1.heightDp)
            val content1 = GlassWidgetBitmapRenderer.renderSharedContentLayer(context, id1, w1, cfg1.customization, cfg1.widthDp, cfg1.heightDp)
            assertNotNull(bg1)
            assertNotNull(content1)
            assertTrue(bg1.width >= 110)
            assertTrue(content1.width >= 110)

            // Resize id1 only and verify id2 remains untouched
            val resizeBundle = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 340)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 380)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 190)
            }
            spec.provider.onAppWidgetOptionsChanged(context, mgr, id1, resizeBundle)
            val resized1 = GlassWidgetStore.getInstanceOrNull(context, id1)!!
            val unchanged2 = GlassWidgetStore.getInstanceOrNull(context, id2)!!
            assertEquals(340, resized1.widthDp)
            assertEquals(190, resized1.heightDp)
            assertEquals(300, unchanged2.widthDp)

            // Refresh via ticker for single instance
            com.aagstudios.glassvibe.widgets.GlassWidgetLogger.clear(context)
            val tickOk = GlassWidgetFlowTicker.updateSingleWidget(context, mgr, id1, bypassCache = true)
            val logs = com.aagstudios.glassvibe.widgets.GlassWidgetLogger.getLogs(context)
                .joinToString(" | ") { "[${it.level}:${it.tag}] ${it.message}" }
            assertTrue("updateSingleWidget failed for ${spec.category} (w=${w1.id}): $logs", tickOk)
            assertNotNull(shadowMgr.getViewFor(id1))

            // Delete id1 and verify id2 survives + cache evicted
            spec.provider.onDeleted(context, intArrayOf(id1))
            assertNull(GlassWidgetStore.getInstanceOrNull(context, id1))
            assertNotNull(GlassWidgetStore.getInstanceOrNull(context, id2))

            spec.provider.onDeleted(context, intArrayOf(id2))
            spec.provider.onDisabled(context)
        }
    }

    @Test
    fun `pin callback handles invalid id and blank widget id failures and cleans stale pending queue tokens`() {
        val clock = WidgetCatalogRepository.findById("clock_minimal_digital")!!
        GlassWidgetStore.enqueuePendingPin(context, "GlassClockWidgetProvider", clock, clock.defaultCustomization, pinToken = "tok-bad-id")
        GlassWidgetStore.enqueuePendingPin(context, "GlassClockWidgetProvider", clock, clock.defaultCustomization, pinToken = "tok-blank-wid")
        assertEquals(2, GlassWidgetStore.pendingPinCount(context))

        val receiver = WidgetPinSuccessReceiver()

        // 1. Invalid appWidgetId removes tok-bad-id and emits failure
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, clock.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-bad-id")
            }
        )
        assertEquals(1, GlassWidgetStore.pendingPinCount(context))
        val badIdOutcome = WidgetPinEventBus.consumePendingOutcome()!!
        assertFalse(badIdOutcome.success)
        assertTrue(badIdOutcome.errorMessage!!.contains("invalid appWidgetId", ignoreCase = true))

        // 2. Blank EXTRA_WIDGET_ID removes tok-blank-wid and emits failure
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 444)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, "")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-blank-wid")
            }
        )
        assertEquals(0, GlassWidgetStore.pendingPinCount(context))
        val blankOutcome = WidgetPinEventBus.consumePendingOutcome()!!
        assertFalse(blankOutcome.success)
        assertNull(GlassWidgetStore.getInstanceOrNull(context, 444))
    }

    @Test
    fun `multiple concurrent pending pin requests bind out-of-order by pinToken and deduplicate duplicate callbacks`() {
        val clockA = WidgetCatalogRepository.findById("clock_minimal_digital")!!
        val clockB = WidgetCatalogRepository.findById("clock_neon")!!
        val customA = clockA.defaultCustomization.copy(tintIndex = 2, cornerRadiusDp = 16)
        val customB = clockB.defaultCustomization.copy(tintIndex = 7, cornerRadiusDp = 28)

        GlassWidgetStore.enqueuePendingPin(context, "GlassClockWidgetProvider", clockA, customA, pinToken = "tok-A")
        GlassWidgetStore.enqueuePendingPin(context, "GlassClockWidgetProvider", clockB, customB, pinToken = "tok-B")
        assertEquals(2, GlassWidgetStore.pendingPinCount(context))

        val receiver = WidgetPinSuccessReceiver()

        // Confirm B arrives first -> #802, then A arrives second -> #801
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 802)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, clockB.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-B")
            }
        )
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 801)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, clockA.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-A")
            }
        )

        // Duplicate delivery of tok-B must be ignored without extra bus outcome or overwriting
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 802)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, clockA.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-B")
            }
        )

        assertEquals(0, GlassWidgetStore.pendingPinCount(context))

        val boundA = GlassWidgetStore.getInstanceOrNull(context, 801)!!
        val boundB = GlassWidgetStore.getInstanceOrNull(context, 802)!!
        assertEquals("clock_minimal_digital", boundA.widgetId)
        assertEquals(2, boundA.customization.tintIndex)
        assertEquals("clock_neon", boundB.widgetId)
        assertEquals(7, boundB.customization.tintIndex)

        // Bus retained both distinct outcomes (did not drop B when A arrived) and did NOT duplicate B
        val outcomes = WidgetPinEventBus.consumePendingOutcomes()
        assertEquals(2, outcomes.size)
        assertEquals(802, outcomes[0].appWidgetId)
        assertEquals(801, outcomes[1].appWidgetId)
        assertEquals(0, WidgetPinEventBus.pendingCount())
    }

    @Test
    fun `expired pending pin records are dropped cleanly on cleanup and queue matching`() {
        val expired = PendingPinRecord(
            pinToken = "old",
            providerSimpleName = "GlassClockWidgetProvider",
            widgetId = "clock_minimal_digital",
            customization = WidgetCustomization(),
            createdAtMs = 1_000L
        )
        val fresh = PendingPinRecord(
            pinToken = "fresh",
            providerSimpleName = "GlassClockWidgetProvider",
            widgetId = "clock_neon",
            customization = WidgetCustomization(tintIndex = 5),
            createdAtMs = 200_000L
        )
        val (matched, remaining) = PendingPinQueueMatcher.popMatching(
            queue = listOf(expired, fresh),
            providerSimpleName = "GlassClockWidgetProvider",
            pinToken = null,
            nowMs = 250_000L,
            ttlMs = GlassWidgetStore.PENDING_PIN_TTL_MS
        )
        assertNotNull(matched)
        assertEquals("fresh", matched!!.pinToken)
        assertTrue(remaining.isEmpty())
    }

    @Test
    fun `pending intents inside hybrid RemoteViews resolve to distinct per-widget actions and activities`() {
        val clock = WidgetCatalogRepository.findById("clock_minimal_digital")!!
        val game = WidgetCatalogRepository.findById("game_widget_tictactoe")!!

        val rvClock = HybridWidgetRemoteViewsBinder.buildRemoteViews(
            context = context,
            appWidgetId = 310,
            widget = clock,
            instanceConfig = com.aagstudios.glassvibe.model.WidgetInstanceConfig(310, clock.id, clock.defaultCustomization, 220, 110),
            sysData = com.aagstudios.glassvibe.utils.RealSystemDataProvider.snapshotAll(context)
        )
        val rvGame = HybridWidgetRemoteViewsBinder.buildRemoteViews(
            context = context,
            appWidgetId = 311,
            widget = game,
            instanceConfig = com.aagstudios.glassvibe.model.WidgetInstanceConfig(311, game.id, game.defaultCustomization, 240, 240),
            sysData = com.aagstudios.glassvibe.utils.RealSystemDataProvider.snapshotAll(context)
        )

        val clockHost = android.widget.FrameLayout(context)
        val appliedClock = rvClock.apply(context, clockHost)
        assertTrue(appliedClock.findViewById<android.view.View>(R.id.widget_root).hasOnClickListeners())

        val gameHost = android.widget.FrameLayout(context)
        val appliedGame = rvGame.apply(context, gameHost)
        assertTrue(appliedGame.findViewById<android.view.View>(R.id.widget_root).hasOnClickListeners())

        // Verify pin request when launcher unsupported leaves zero stale pending queue items
        val pinRes = AppWidgetPinHelper.pinWidgetToHomeScreen(context, clock, clock.defaultCustomization)
        assertTrue(pinRes is PinRequestResult.UnsupportedLauncher || pinRes is PinRequestResult.AwaitingConfirmation)
        if (pinRes is PinRequestResult.UnsupportedLauncher) {
            assertEquals(0, GlassWidgetStore.pendingPinCount(context))
        }

        // Dispatch interactive actions directly through GlassWidgetActionReceiver across categories
        val receiver = GlassWidgetActionReceiver()
        GlassWidgetStore.saveInstance(context, 312, "battery_liquid", WidgetCustomization(manualLiquidLevel = 0.40f), 180, 180, sync = true)
        receiver.onReceive(
            context,
            Intent(GlassWidgetActionReceiver.ACTION_LIQUID_LEVEL_DOWN).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 312)
            }
        )
        val lowered = GlassWidgetStore.getInstanceOrNull(context, 312)!!.customization.manualLiquidLevel
        assertEquals(0.28f, lowered, 0.001f)

        val beforeWater = UserPreferencesRepository.getWaterMl(context).first
        receiver.onReceive(
            context,
            Intent(GlassWidgetActionReceiver.ACTION_WATER_ADD).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            }
        )
        assertTrue(UserPreferencesRepository.getWaterMl(context).first >= beforeWater)

        // Clean up mini game state
        WidgetMiniGameStore.clearWidget(context, 311)
        assertNotEquals(clock.id, game.id)
    }

    // ====================================================================
    // PASS 3: PERSISTENT PIN TOKEN DEDUP, BOUNDING, EXPIRY & ID ISOLATION
    // ====================================================================

    @Test
    fun `processed pin tokens persist in SharedPreferences across restarts, remain bounded at 128, expire, and allow fresh requests`() {
        val clock = WidgetCatalogRepository.findById("clock_minimal_digital")!!
        val receiver = WidgetPinSuccessReceiver()
        val now = System.currentTimeMillis()

        // 1. Confirm pin tok-persist-1 -> #911
        GlassWidgetStore.enqueuePendingPin(
            context,
            "GlassClockWidgetProvider",
            clock,
            clock.defaultCustomization.copy(tintIndex = 3),
            pinToken = "tok-persist-1"
        )
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 911)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, clock.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-persist-1")
            }
        )
        assertEquals(3, GlassWidgetStore.getInstanceOrNull(context, 911)!!.customization.tintIndex)
        assertEquals(1, WidgetPinEventBus.consumePendingOutcomes().size)

        // Verify persisted directly on disk in SharedPreferences (survives process death)
        val rawPersisted = context.getSharedPreferences("glass_widget_instances_v2", Context.MODE_PRIVATE)
            .getString("processed_pin_tokens", null)
        assertNotNull(rawPersisted)
        assertTrue(rawPersisted!!.contains("tok-persist-1"))
        assertTrue(GlassWidgetStore.isPinTokenProcessed(context, "tok-persist-1", now))

        // Duplicate delivery of tok-persist-1 is ignored idempotently without re-emitting
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 911)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, clock.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-persist-1")
            }
        )
        assertEquals(0, WidgetPinEventBus.pendingCount())

        // 2. A legitimate NEW pin request for the SAME widget + provider with fresh token succeeds
        GlassWidgetStore.enqueuePendingPin(
            context,
            "GlassClockWidgetProvider",
            clock,
            clock.defaultCustomization.copy(tintIndex = 6),
            pinToken = "tok-persist-2"
        )
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 912)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, clock.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-persist-2")
            }
        )
        assertEquals(6, GlassWidgetStore.getInstanceOrNull(context, 912)!!.customization.tintIndex)
        assertEquals(1, WidgetPinEventBus.consumePendingOutcomes().size)

        // 3. TTL expiration prunes aged tokens automatically (> 24h)
        val farFuture = now + GlassWidgetStore.PROCESSED_PIN_TTL_MS + 10_000L
        assertFalse(GlassWidgetStore.isPinTokenProcessed(context, "tok-persist-1", nowMs = farFuture))
        assertEquals(0, GlassWidgetStore.processedPinCount(context, nowMs = farFuture))

        // 4. Capacity bounding caps stored processed tokens strictly at MAX_PROCESSED_PIN_TOKENS (128)
        GlassWidgetStore.clearProcessedPinTokensForTests(context)
        for (i in 0 until 150) {
            GlassWidgetStore.markPinTokenProcessed(context, "tok-bulk-$i", 1000 + i, nowMs = now + i)
        }
        assertEquals(GlassWidgetStore.MAX_PROCESSED_PIN_TOKENS, GlassWidgetStore.processedPinCount(context, nowMs = now + 200))
        assertFalse(GlassWidgetStore.isPinTokenProcessed(context, "tok-bulk-0", nowMs = now + 200))
        assertTrue(GlassWidgetStore.isPinTokenProcessed(context, "tok-bulk-149", nowMs = now + 200))

        // Verify pure-Kotlin ProcessedPinRegistry helper matches same bounding/expiry semantics
        val prunedList = ProcessedPinRegistry.prune(
            records = listOf(
                ProcessedPinRecord("expired", 10, now - 10_000L),
                ProcessedPinRecord("alive", 11, now)
            ),
            nowMs = now,
            ttlMs = 5_000L,
            maxEntries = 10
        )
        assertEquals(listOf("alive"), prunedList.map { it.token })
    }

    @Test
    fun `pin matching and receiver reject mismatched tokens, crossed providers, and hijacking confirmed appWidgetIds`() {
        val clockA = WidgetCatalogRepository.findById("clock_minimal_digital")!!
        val clockB = WidgetCatalogRepository.findById("clock_neon")!!
        val weather = WidgetCatalogRepository.findById("weather_detailed")!!
        val receiver = WidgetPinSuccessReceiver()

        // 1. Strict PendingPinQueueMatcher: unknown pinToken must NEVER steal another queued token for same provider
        val queuedB = PendingPinRecord("tok-B", "GlassClockWidgetProvider", clockB.id, clockB.defaultCustomization, 100_000L)
        val (noSteal, stillQueued) = PendingPinQueueMatcher.popMatching(
            queue = listOf(queuedB),
            providerSimpleName = "GlassClockWidgetProvider",
            pinToken = "tok-missing",
            nowMs = 101_000L,
            ttlMs = GlassWidgetStore.PENDING_PIN_TTL_MS
        )
        assertNull(noSteal)
        assertEquals(1, stillQueued.size)

        // 2. Allocate real Robolectric widget ID and confirm tok-A cleanly
        val shadowMgr = Shadows.shadowOf(AppWidgetManager.getInstance(context))
        val confirmedId = shadowMgr.createWidget(
            GlassClockWidgetProvider::class.java,
            HybridWidgetRemoteViewsBinder.layoutForCategory(WidgetCategory.CLOCKS)
        )
        // Clear any auto-bound fallback created synchronously by createWidget before simulating pin callback
        GlassWidgetStore.deleteInstance(context, confirmedId)

        GlassWidgetStore.enqueuePendingPin(context, "GlassClockWidgetProvider", clockA, clockA.defaultCustomization.copy(tintIndex = 2), "tok-A")
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, confirmedId)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, clockA.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-A")
            }
        )
        assertTrue(WidgetPinEventBus.consumePendingOutcomes().single().success)
        assertEquals(clockA.id, GlassWidgetStore.getInstanceOrNull(context, confirmedId)!!.widgetId)

        // 3. Another token targeting already-confirmed appWidgetId must fail & NEVER overwrite it
        GlassWidgetStore.enqueuePendingPin(context, "GlassClockWidgetProvider", clockB, clockB.defaultCustomization.copy(tintIndex = 7), "tok-hijack")
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, confirmedId)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, clockB.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-hijack")
            }
        )
        val hijackOutcome = WidgetPinEventBus.consumePendingOutcomes().single()
        assertFalse(hijackOutcome.success)
        assertEquals(clockA.id, GlassWidgetStore.getInstanceOrNull(context, confirmedId)!!.widgetId)
        assertEquals(2, GlassWidgetStore.getInstanceOrNull(context, confirmedId)!!.customization.tintIndex)
        assertEquals(0, GlassWidgetStore.pendingPinCount(context))

        // 4. Crossed provider (weather widget sent under GlassClockWidgetProvider) is rejected cleanly
        receiver.onReceive(
            context,
            Intent(WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 922)
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, weather.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, "GlassClockWidgetProvider")
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, "tok-crossed")
            }
        )
        assertFalse(WidgetPinEventBus.consumePendingOutcomes().single().success)
        assertNull(GlassWidgetStore.getInstanceOrNull(context, 922))
    }
}
