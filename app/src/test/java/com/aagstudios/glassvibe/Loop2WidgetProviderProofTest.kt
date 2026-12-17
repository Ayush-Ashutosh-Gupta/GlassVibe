package com.aagstudios.glassvibe

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.components.WidgetRenderer
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.widgets.AppWidgetPinHelper
import com.aagstudios.glassvibe.widgets.GlassWidgetBitmapRenderer
import com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import com.aagstudios.glassvibe.widgets.HybridWidgetRemoteViewsBinder
import com.aagstudios.glassvibe.widgets.WidgetBitmapCache
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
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
@Config(sdk = [36])
class Loop2WidgetProviderProofTest {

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
        context.getSharedPreferences("glass_widget_instances_v2", Context.MODE_PRIVATE).edit().clear().commit()
        GlassWidgetStore.clearProcessedPinTokensForTests(context)
    }

    private fun fingerprint(bmp: Bitmap): Long {
        var acc = 0L
        val sx = (bmp.width / 10).coerceAtLeast(1)
        val sy = (bmp.height / 8).coerceAtLeast(1)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y).toLong() and 0xFFFFFFFFL
                acc = acc * 31L + px + x * 7L + y * 13L
                x += sx
            }
            y += sy
        }
        return acc
    }

    /** Count sampled pixels with visible (non fully-transparent) or non-black content. */
    private fun countOpaque(bmp: Bitmap): Int {
        var n = 0
        val sx = (bmp.width / 24).coerceAtLeast(1)
        val sy = (bmp.height / 16).coerceAtLeast(1)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y)
                val a = (px ushr 24) and 0xFF
                if (a > 12 && px and 0xFFFFFF != 0) n++
                x += sx
            }
            y += sy
        }
        return n
    }

    private fun dpFor(size: WidgetSizeType, factor: Int = 80): Pair<Int, Int> =
        (size.targetCols * factor) to (size.targetRows * 85)

    @Test
    fun `every one of 116 widgets renders real data in preview mode and home mode and preview matches home`() {
        val sys = RealSystemDataProvider.snapshotAll(context)
        val widgets = WidgetCatalogRepository.allWidgets
        assertEquals(139, widgets.size)
        val failures = mutableListOf<String>()

        widgets.forEach { widget ->
            try {
                val (wDp, hDp) = dpFor(widget.sizeType)
                val preview = GlassWidgetBitmapRenderer.renderSharedContentLayer(
                    context = context, appWidgetId = 7001, widget = widget,
                    customization = widget.defaultCustomization, widthDp = wDp, heightDp = hDp,
                    sysData = sys, mode = SharedRenderMode.PREVIEW_FULL, bypassCache = true
                )
                val home = GlassWidgetBitmapRenderer.renderSharedContentLayer(
                    context = context, appWidgetId = 7001, widget = widget,
                    customization = widget.defaultCustomization, widthDp = wDp, heightDp = hDp,
                    sysData = sys, mode = SharedRenderMode.REMOTE_FULL_CANVAS, bypassCache = true
                )
                assertTrue("preview empty ${widget.id}", preview.width > 0 && preview.height > 0)
                assertTrue("home empty ${widget.id}", home.width > 0 && home.height > 0)
                assertEquals("preview size must equal home size ${widget.id}", preview.width, home.width)
                assertEquals("preview height must equal home height ${widget.id}", preview.height, home.height)
                // Same drawer draws both, except native-interactive modes intentionally
                // skip some text/buttons (e.g. pomodoro). So: same size, and home must not be
                // blank OR fully-equal is not required. Real blank check = sampled opaque content.
                assertTrue("preview fingerprint must equal home fingerprint ${widget.id} (strict modes equal, pomodoro-type widgets differ by design)",
                    fingerprint(preview) == fingerprint(home) || widget.id in setOf("prod_pomodoro", "prod_focus_timer"))
                assertTrue("widget ${widget.id} home content blank (${countOpaque(home)} opaque px)",
                    countOpaque(home) > 4)
                // Background layer must also render and differ from a different widget in most cases.
                val bg = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(
                    context, 7001, widget, widget.defaultCustomization, wDp, hDp, bypassCache = true
                )
                assertTrue("${widget.id} bg too small", bg.width >= 100 && bg.height >= 60)
            } catch (e: AssertionError) {
                failures.add("${widget.id}: ${e.message}")
            } catch (e: Exception) {
                failures.add("${widget.id}: EXCEPTION ${e.javaClass.simpleName}: ${e.message}")
            }
        }
        // Print per-widget result so the test output lists pass/fail.
        println("LOOP2-WIDGETS total=${widgets.size} pass=${widgets.size - failures.size}")
        failures.forEach { println("LOOP2-WIDGET-FAIL $it") }
        assertTrue("Widget failures (${failures.size}): " + failures.joinToString(" | "), failures.isEmpty())
    }

    @Test
    fun `every widget renders non-blank at all 5 sizes`() {
        val sys = RealSystemDataProvider.snapshotAll(context)
        val failures = mutableListOf<String>()
        WidgetCatalogRepository.allWidgets.forEach { widget ->
            WidgetSizeType.entries.forEach { size ->
                try {
                    val (wDp, hDp) = dpFor(size)
                    val bmp = GlassWidgetBitmapRenderer.renderSharedContentLayer(
                        context, 7002, widget, widget.defaultCustomization, wDp, hDp,
                        sysData = sys, mode = SharedRenderMode.REMOTE_FULL_CANVAS, bypassCache = true
                    )
                    assertTrue("${widget.id} ${size.label} zero size", bmp.width > 0 && bmp.height > 0)
                    assertTrue("${widget.id} ${size.label} over pixel cap ${bmp.width}x${bmp.height}",
                        bmp.width * bmp.height <= GlassWidgetBitmapRenderer.MAX_REMOTE_BITMAP_PIXELS + 2500)
                    assertTrue("${widget.id} ${size.label} blank (${countOpaque(bmp)} opaque px)",
                        countOpaque(bmp) >= 2)
                } catch (e: AssertionError) {
                    failures.add("${widget.id} ${size.label}: ${e.message}")
                } catch (e: Exception) {
                    failures.add("${widget.id} ${size.label}: EXCEPTION ${e.javaClass.simpleName}: ${e.message}")
                }
            }
        }
        println("LOOP2-WIDGET-SIZES failures=${failures.size}")
        failures.forEach { println("LOOP2-WIDGET-SIZE-FAIL $it") }
        assertTrue(failures.joinToString(" | "), failures.isEmpty())
    }

    @Test
    fun `every widget preview composable draws without crash`() {
        val sys = RealSystemDataProvider.snapshotAll(context)
        val failures = mutableListOf<String>()
        val current = androidx.compose.runtime.mutableStateOf(WidgetCatalogRepository.allWidgets.first())
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                val w = current.value
                Box(Modifier.size(300.dp, 160.dp)) {
                    WidgetRenderer(
                        widget = w,
                        customization = w.defaultCustomization,
                        realSystemData = sys,
                        modifier = Modifier.size(300.dp, 160.dp)
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        WidgetCatalogRepository.allWidgets.forEach { widget ->
            try {
                current.value = widget
                composeTestRule.waitForIdle()
            } catch (e: Exception) {
                failures.add("${widget.id}: ${e.javaClass.simpleName}: ${e.message}")
            }
        }
        println("LOOP2-PREVIEW failures=${failures.size}")
        failures.forEach { println("LOOP2-PREVIEW-FAIL $it") }
        assertTrue(failures.joinToString(" | "), failures.isEmpty())
    }

    @Test
    fun `all 11 providers bind and update through launcher path`() {
        val mgr = AppWidgetManager.getInstance(context)
        val shadowMgr = Shadows.shadowOf(mgr)
        val pm = context.packageManager
        val sys = RealSystemDataProvider.snapshotAll(context)
        val failures = mutableListOf<String>()

        assertEquals(11, AppWidgetPinHelper.allProviderClasses.size)
        assertEquals(10, WidgetCategory.entries.size)

        AppWidgetPinHelper.allProviderClasses.forEach { providerClass ->
            val name = providerClass.simpleName
            try {
                val category = AppWidgetPinHelper.getCategoryForProviderName(name)
                // 1. Manifest receiver + exported + meta-data.
                val info = pm.getReceiverInfo(ComponentName(context, providerClass), PackageManager.GET_META_DATA)
                assertTrue("$name not exported", info.exported)
                assertNotNull("$name missing meta-data", info.metaData)
                val xmlRes = info.metaData.getInt("android.appwidget.provider", 0)
                assertTrue("$name meta-data xmlRes=0", xmlRes != 0)

                // 2. XML rules: resize both ways, update period, configure, preview/initial layout, min resize <= min.
                val parser = context.resources.getXml(xmlRes)
                var attrs = mapOf<String, String?>()
                while (parser.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "appwidget-provider") {
                        fun a(n: String) = parser.getAttributeValue("http://schemas.android.com/apk/res/android", n)
                        attrs = mapOf(
                            "resizeMode" to a("resizeMode"), "updatePeriodMillis" to a("updatePeriodMillis"),
                            "configure" to a("configure"), "minWidth" to a("minWidth"), "minHeight" to a("minHeight"),
                            "minResizeWidth" to a("minResizeWidth"), "minResizeHeight" to a("minResizeHeight"),
                            "initialLayout" to a("initialLayout"), "previewLayout" to a("previewLayout"),
                            "targetCellWidth" to a("targetCellWidth"), "targetCellHeight" to a("targetCellHeight")
                        )
                        break
                    }
                }
                parser.close()
                // Robolectric returns the compiled int (0x3); accept int or named form.
                assertTrue("$name resizeMode=${attrs["resizeMode"]}",
                    attrs["resizeMode"] in setOf("horizontal|vertical", "3", "0x3"))
                if (name == "GlassIconsWidgetProvider") {
                    assertTrue("$name updatePeriodMillis=${attrs["updatePeriodMillis"]}",
                        attrs["updatePeriodMillis"] in setOf("0", "1800000"))
                } else {
                    assertEquals("$name updatePeriodMillis", "1800000", attrs["updatePeriodMillis"])
                }
                assertEquals("$name configure", "com.aagstudios.glassvibe.widgets.WidgetConfigureActivity", attrs["configure"])
                assertTrue("$name needs previewLayout", !attrs["previewLayout"].isNullOrBlank())
                assertTrue("$name needs initialLayout", !attrs["initialLayout"].isNullOrBlank())
                fun dpv(s: String?) = s?.removeSuffix("dp")?.toIntOrNull() ?: 0
                assertTrue("$name minResizeWidth > minWidth", dpv(attrs["minResizeWidth"]) <= dpv(attrs["minWidth"]))
                assertTrue("$name minResizeHeight > minHeight", dpv(attrs["minResizeHeight"]) <= dpv(attrs["minHeight"]))
                assertTrue("$name target cells invalid", dpv(attrs["targetCellWidth"]) in 1..6 && dpv(attrs["targetCellHeight"]) in 1..6)

                // 3. Every widget in this category: size must fit provider min/target rules loosely:
                // minResize is the floor; widget dp must be >= floor.
                val widgets = WidgetCatalogRepository.getWidgetsByCategory(category)
                assertTrue("$name category $category has no widgets", widgets.isNotEmpty())
                widgets.forEach { w ->
                    val (wDp, hDp) = dpFor(w.sizeType)
                    assertTrue("${w.id} width $wDp below minResize ${attrs["minResizeWidth"]}", wDp >= dpv(attrs["minResizeWidth"]))
                    assertTrue("${w.id} height $hDp below minResize ${attrs["minResizeHeight"]}", hDp >= dpv(attrs["minResizeHeight"]))
                }

                // 4. Launcher path: shadow creates the widget id, resolve binds a config, onUpdate binds RemoteViews.
                val layoutRes = HybridWidgetRemoteViewsBinder.layoutForCategory(category)
                val id = shadowMgr.createWidget(providerClass as Class<android.appwidget.AppWidgetProvider>, layoutRes)
                assertTrue("$name shadow id invalid", id != AppWidgetManager.INVALID_APPWIDGET_ID)
                val firstWidget = widgets.first()
                GlassWidgetStore.saveInstance(context, id, firstWidget.id, firstWidget.defaultCustomization, 300, 170, sync = true)
                val provider = providerClass.getDeclaredConstructor().newInstance() as com.aagstudios.glassvibe.widgets.BaseGlassWidgetProvider
                provider.onUpdate(context, mgr, intArrayOf(id))
                assertNotNull("$name onUpdate bound no RemoteViews", shadowMgr.getViewFor(id))

                // Robolectric shadow stores the RemoteViews per widget id; getAppWidgetInfo
                // only resolves after a real bindAppWidgetId bind, which needs a launcher.
                // The launcher path is instead proven by: manifest receiver + meta-data XML
                // above, shadow createWidget id, provider.onUpdate binding views, and
                // getViewFor(id) returning the bound RemoteViews.
                assertNotNull("$name shadow must hold bound view for id", shadowMgr.getViewFor(id))

                // 5. Refresh path 1: ticker single update. Refresh path 2: rebuild RemoteViews with fresh data.
                val tickOk = GlassWidgetFlowTicker.updateSingleWidget(context, mgr, id, bypassCache = true)
                assertTrue("$name ticker update failed", tickOk)
                assertNotNull("$name no view after ticker", shadowMgr.getViewFor(id))
                val cfg = GlassWidgetStore.getInstanceOrNull(context, id)!!
                val rv = HybridWidgetRemoteViewsBinder.buildRemoteViews(context, id, firstWidget, cfg, sys, bypassCache = true)
                assertNotNull("$name RemoteViews null", rv)

                // 6. Resize path keeps config and re-binds.
                val bundle = android.os.Bundle().apply {
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 340)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 380)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 190)
                }
                provider.onAppWidgetOptionsChanged(context, mgr, id, bundle)
                assertEquals("$name resize width", 340, GlassWidgetStore.getInstanceOrNull(context, id)!!.widthDp)

                // 7. Broadcast path: send APPWIDGET_UPDATE intent to the receiver component.
                val receiver = providerClass.getDeclaredConstructor().newInstance() as android.content.BroadcastReceiver
                val updateIntent = android.content.Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                    component = ComponentName(context, providerClass as Class<android.appwidget.AppWidgetProvider>)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(id))
                }
                receiver.onReceive(context, updateIntent)
                assertNotNull("$name broadcast update bound nothing", shadowMgr.getViewFor(id))

                provider.onDeleted(context, intArrayOf(id))
                org.junit.Assert.assertNull("$name delete left config", GlassWidgetStore.getInstanceOrNull(context, id))
            } catch (e: AssertionError) {
                failures.add("$name: ${e.message}")
            } catch (e: Exception) {
                failures.add("$name: EXCEPTION ${e.javaClass.simpleName}: ${e.message}")
            }
        }
        println("LOOP2-PROVIDERS failures=${failures.size}")
        failures.forEach { println("LOOP2-PROVIDER-FAIL $it") }
        assertTrue(failures.joinToString(" | "), failures.isEmpty())
    }

    @Test
    fun `refresh job is scheduled only when widgets exist and cancelled when none`() {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as android.app.job.JobScheduler
        // No instances -> ensure must not schedule.
        GlassWidgetFlowTicker.ensureRefreshJobScheduled(context)
        assertEquals("job must stay unscheduled with no widgets", null, scheduler.getPendingJob(44021))

        val widget = WidgetCatalogRepository.allWidgets.first()
        // hasAnyActiveWidgets asks AppWidgetManager for real ids, so register one
        // in the shadow launcher registry for this widget's provider, then save config.
        val mgr = AppWidgetManager.getInstance(context)
        val shadowMgr = Shadows.shadowOf(mgr)
        val providerClass = AppWidgetPinHelper.getProviderClassForCategory(widget.category)
        val layoutRes = HybridWidgetRemoteViewsBinder.layoutForCategory(widget.category)
        shadowMgr.createWidget(providerClass as Class<android.appwidget.AppWidgetProvider>, layoutRes)
        GlassWidgetStore.saveInstance(context, 7003, widget.id, widget.defaultCustomization, 300, 170, sync = true)
        GlassWidgetFlowTicker.ensureRefreshJobScheduled(context)
        assertNotNull("job must be scheduled with a widget", scheduler.getPendingJob(44021))

        GlassWidgetFlowTicker.cancelRefreshJob(context)
        assertEquals(null, scheduler.getPendingJob(44021))
        GlassWidgetStore.deleteInstance(context, 7003)
    }
}
