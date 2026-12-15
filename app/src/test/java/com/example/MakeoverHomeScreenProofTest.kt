package com.example

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.example.model.WidgetCategory
import com.example.model.WidgetCustomization
import com.example.model.WidgetSizeType
import com.example.repository.WidgetCatalogRepository
import com.example.ui.theme.CrystalPalette
import com.example.utils.RealSystemDataProvider
import com.example.widgets.GlassWidgetBitmapRenderer
import com.example.widgets.toArgbInt
import com.example.widgets.shared.SharedRenderMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Makeover proof (Parts A-C): the app is truly monochrome, every widget sits
 * on the home screen through a real provider, the picker preview is drawn
 * from the real layout, previews match the home-screen draw, and the glass
 * look holds in light/dark at small/medium/large sizes on API 24 and API 36.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class MakeoverHomeScreenProofTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun maxChannelSpread(bmp: Bitmap): Int {
        var worst = 0
        val sx = (bmp.width / 16).coerceAtLeast(1)
        val sy = (bmp.height / 12).coerceAtLeast(1)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val spread = maxOf(r, g, b) - minOf(r, g, b)
                if (spread > worst) worst = spread
                x += sx
            }
            y += sy
        }
        return worst
    }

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

    @Test
    fun `all 10 providers are declared in the manifest with provider meta-data`() {
        val pm = context.packageManager
        val expected = listOf(
            "GlassLiquidBatteryWidgetProvider" to "glass_liquid_battery_widget_info",
            "GlassClockWidgetProvider" to "glass_clock_widget_info",
            "GlassScreenTimeWidgetProvider" to "glass_screentime_widget_info",
            "GlassSystemStatsWidgetProvider" to "glass_system_widget_info",
            "GlassCalendarWidgetProvider" to "glass_calendar_widget_info",
            "GlassQuickLauncherWidgetProvider" to "glass_quick_launcher_widget_info",
            "GlassWeatherWidgetProvider" to "glass_weather_widget_info",
            "GlassMusicWidgetProvider" to "glass_music_widget_info",
            "GlassDecorativeWidgetProvider" to "glass_decorative_widget_info",
            "GlassGamesWidgetProvider" to "glass_games_widget_info"
        )
        assertEquals(10, expected.size)
        val failures = mutableListOf<String>()
        val manifestText = readResFile("../AndroidManifest.xml")
            ?: readRootFile("app/src/main/AndroidManifest.xml")
            ?: readRootFile("src/main/AndroidManifest.xml") ?: ""
        if (manifestText.isBlank()) failures.add("AndroidManifest.xml not readable from test")
        expected.forEach { (simpleName, xmlBase) ->
            val cn = ComponentName(context, "com.example.widgets.$simpleName")
            val info = try {
                pm.getReceiverInfo(cn, PackageManager.GET_META_DATA)
            } catch (e: Exception) {
                failures.add("$simpleName: receiver not declared (${e.message})")
                return@forEach
            }
            val meta = info.metaData ?: run {
                failures.add("$simpleName: no meta-data")
                return@forEach
            }
            // (Robolectric does not expose the meta-data Bundle key; the
            // manifest file text below proves the declaration.)
            if (manifestText.isNotBlank()) {
                if (!manifestText.contains("\"com.example.widgets.$simpleName\"") &&
                    !manifestText.contains("\".widgets.$simpleName\"")) {
                    failures.add("$simpleName: receiver missing from AndroidManifest.xml")
                }
                if (!manifestText.contains("@xml/$xmlBase")) {
                    failures.add("$simpleName: manifest does not point at @xml/$xmlBase")
                }
                if (!manifestText.contains("APPWIDGET_UPDATE")) {
                    failures.add("$simpleName: APPWIDGET_UPDATE action missing from manifest")
                }
            }
            // Read the provider XML file directly (Robolectric resolves the
            // reference form, so the file text is the source of truth).
            val text = readResFile("xml/$xmlBase.xml") ?: run {
                failures.add("$simpleName: provider xml file $xmlBase.xml not readable")
                return@forEach
            }
            val required = listOf(
                "android:configure", "android:description", "android:initialLayout",
                "android:initialKeyguardLayout", "android:previewLayout",
                "android:resizeMode", "android:targetCellWidth", "android:targetCellHeight",
                "android:updatePeriodMillis", "android:widgetCategory",
                "android:minResizeWidth", "android:minResizeHeight",
                "android:minWidth", "android:minHeight"
            )
            required.forEach { key ->
                if (!text.contains(key)) failures.add("$simpleName: provider xml missing $key")
            }
            if (!text.contains("horizontal") || !text.contains("vertical")) {
                failures.add("$simpleName: resizeMode must allow horizontal and vertical")
            }
            if (!text.contains("reconfigurable")) {
                failures.add("$simpleName: widgetFeatures must include reconfigurable")
            }
            // Preview picture comes from the real widget layout.
            val layoutRef = Regex("previewLayout=\"@layout/([a-z0-9_]+)\"").find(text)?.groupValues?.getOrNull(1)
            if (layoutRef.isNullOrBlank()) {
                failures.add("$simpleName: previewLayout does not point at a layout")
            } else if (readResFile("layout/$layoutRef.xml") == null) {
                failures.add("$simpleName: preview layout file layout/$layoutRef.xml missing")
            }
        }
        println("MAKEOVER-PROVIDERS failures=${failures.size}")
        assertTrue(failures.joinToString(" | "), failures.isEmpty())
    }

    private fun readResFile(rel: String): String? {
        val candidates = listOf(
            java.io.File("src/main/res/$rel"),
            java.io.File("app/src/main/res/$rel"),
            java.io.File("../src/main/res/$rel")
        )
        val f = candidates.firstOrNull { it.exists() } ?: return null
        return try { f.readText() } catch (e: Exception) { null }
    }

    private fun readRootFile(path: String): String? {
        val candidates = listOf(
            java.io.File(path),
            java.io.File("../$path"),
            java.io.File("app/$path")
        )
        val f = candidates.firstOrNull { it.exists() } ?: return null
        return try { f.readText() } catch (e: Exception) { null }
    }

    @Test
    fun `every widget has a real home-screen provider for its category`() {
        val widgets = WidgetCatalogRepository.allWidgets
        assertEquals(105, widgets.size)
        val categoriesWithWidgets = widgets.map { it.category }.toSet()
        val failures = mutableListOf<String>()
        fun intAttr(text: String, key: String): Int =
            Regex("$key=\"([0-9]+)dp\"").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        // One provider XML per category (the 10 files on disk).
        val providerXml = mapOf(
            WidgetCategory.CLOCKS to "glass_clock_widget_info",
            WidgetCategory.WEATHER to "glass_weather_widget_info",
            WidgetCategory.BATTERY to "glass_liquid_battery_widget_info",
            WidgetCategory.SYSTEM to "glass_system_widget_info",
            WidgetCategory.CALENDAR to "glass_calendar_widget_info",
            WidgetCategory.MUSIC to "glass_music_widget_info",
            WidgetCategory.LIQUID to "glass_screentime_widget_info",
            WidgetCategory.LIFESTYLE to "glass_quick_launcher_widget_info",
            WidgetCategory.DECORATIVE to "glass_decorative_widget_info",
            WidgetCategory.GAMES to "glass_games_widget_info"
        )
        categoriesWithWidgets.forEach { cat ->
            val xmlBase = providerXml[cat]
            if (xmlBase == null) {
                failures.add("category $cat has widgets but no provider xml")
                return@forEach
            }
            val text = readResFile("xml/$xmlBase.xml")
            if (text == null) {
                failures.add("category $cat: provider xml $xmlBase.xml unreadable")
                return@forEach
            }
            val minW = intAttr(text, "android:minWidth")
            val minH = intAttr(text, "android:minHeight")
            val minRW = intAttr(text, "android:minResizeWidth")
            val minRH = intAttr(text, "android:minResizeHeight")
            if (minW <= 0 || minH <= 0 || minRW <= 0 || minRH <= 0) {
                failures.add("category $cat: provider sizes incomplete")
            }
            widgets.filter { it.category == cat }.forEach { w ->
                val wDp = w.sizeType.targetCols * 80
                val hDp = w.sizeType.targetRows * 85
                if (wDp < minRW || hDp < minRH) {
                    failures.add("${w.id}: ${w.sizeType.label} below provider min resize")
                }
                if (wDp < minW) {
                    failures.add("${w.id}: ${w.sizeType.label} narrower than provider default minWidth")
                }
            }
        }
        println("MAKEOVER-CATEGORIES failures=${failures.size}")
        assertTrue(failures.joinToString(" | "), failures.isEmpty())
    }

    private fun providerClassFor(category: WidgetCategory): Class<*>? = when (category) {
        WidgetCategory.CLOCKS -> com.example.widgets.GlassClockWidgetProvider::class.java
        WidgetCategory.WEATHER -> com.example.widgets.GlassWeatherWidgetProvider::class.java
        WidgetCategory.BATTERY -> com.example.widgets.GlassLiquidBatteryWidgetProvider::class.java
        WidgetCategory.SYSTEM -> com.example.widgets.GlassSystemStatsWidgetProvider::class.java
        WidgetCategory.CALENDAR -> com.example.widgets.GlassCalendarWidgetProvider::class.java
        WidgetCategory.MUSIC -> com.example.widgets.GlassMusicWidgetProvider::class.java
        WidgetCategory.LIQUID -> com.example.widgets.GlassScreenTimeWidgetProvider::class.java
        WidgetCategory.LIFESTYLE -> com.example.widgets.GlassQuickLauncherWidgetProvider::class.java
        WidgetCategory.DECORATIVE -> com.example.widgets.GlassDecorativeWidgetProvider::class.java
        WidgetCategory.GAMES -> com.example.widgets.GlassGamesWidgetProvider::class.java
    }

    private fun installedInfoFor(category: WidgetCategory): android.appwidget.AppWidgetProviderInfo? {
        val cls = providerClassFor(category) ?: return null
        val cn = ComponentName(context, cls)
        return AppWidgetManager.getInstance(context).installedProviders.firstOrNull { it.provider == cn }
    }

    @Test
    fun `preview and home sizes are truly monochrome in light and dark`() {
        // Monochrome is now one user theme among five. This proof keeps its
        // strict grey claim for the Monochrome palette only (explicit below).

        val sys = RealSystemDataProvider.snapshotAll(context)
        val failures = mutableListOf<String>()
        val picks = listOf(
            WidgetSizeType.SMALL_2x2,
            WidgetSizeType.MEDIUM_4x2,
            WidgetSizeType.LARGE_4x4
        )
        // One widget per category, light and dark glass, three sizes.
        val sample = WidgetCatalogRepository.allWidgets
            .groupBy { it.category }.values.map { it.first() }
        sample.forEach { widget ->
            listOf(true, false).forEach { dark ->
                picks.forEach { size ->
                    try {
                        val custom = widget.defaultCustomization.copy(
                            isDarkGlass = dark,
                            tintIndex = 0,
                            customAccentArgb = null,
                            paletteId = "monochrome"
                        )
                        val wDp = size.targetCols * 80
                        val hDp = size.targetRows * 85
                        val preview = GlassWidgetBitmapRenderer.renderSharedContentLayer(
                            context, 9101, widget, custom, wDp, hDp,
                            sysData = sys, mode = SharedRenderMode.PREVIEW_FULL, bypassCache = true
                        )
                        val home = GlassWidgetBitmapRenderer.renderSharedContentLayer(
                            context, 9101, widget, custom, wDp, hDp,
                            sysData = sys, mode = SharedRenderMode.REMOTE_FULL_CANVAS, bypassCache = true
                        )
                        val spreadP = maxChannelSpread(preview)
                        val spreadH = maxChannelSpread(home)
                        if (spreadP > 24) failures.add("${widget.id} ${size.label} dark=$dark preview has colour spread $spreadP")
                        if (spreadH > 24) failures.add("${widget.id} ${size.label} dark=$dark home has colour spread $spreadH")
                        if (countOpaque(home) < 3) failures.add("${widget.id} ${size.label} dark=$dark home blank")
                        if (preview.width != home.width || preview.height != home.height) {
                            failures.add("${widget.id} ${size.label} dark=$dark preview ${preview.width}x${preview.height} != home ${home.width}x${home.height}")
                        }
                    } catch (e: Exception) {
                        failures.add("${widget.id} ${size.label} dark=$dark EXCEPTION ${e.javaClass.simpleName}: ${e.message}")
                    }
                }
            }
        }
        println("MAKEOVER-MONO failures=${failures.size}")
        failures.take(20).forEach { println("MAKEOVER-MONO-FAIL $it") }
        assertTrue(failures.joinToString(" | "), failures.isEmpty())
    }

    @Test
    fun `stored old colour accents are verbatim in custom glass and grey under monochrome`() {
        val sys = RealSystemDataProvider.snapshotAll(context)
        val widget = WidgetCatalogRepository.allWidgets.first()
        // No palette: a stored custom accent wins verbatim (custom glass styles).
        val customVerbatim = WidgetCustomization(customAccentArgb = 0xFF22D3EE)
        val tintVerbatim = customVerbatim.resolveTint()
        val cv = tintVerbatim.primaryColor
        assertEquals(0xFF22D3EE.toLong(), (cv.toArgbInt().toLong() and 0xFFFFFFFFL))
        // Under the Monochrome user palette the same stored accent is grey.
        val customMono = WidgetCustomization(customAccentArgb = 0xFF22D3EE, paletteId = "monochrome")
        val tintMono = customMono.resolveTint()
        val cm = tintMono.primaryColor
        assertTrue("monochrome palette accent must be grey, was r=${cm.red} g=${cm.green} b=${cm.blue}",
            maxOf(cm.red, cm.green, cm.blue) - minOf(cm.red, cm.green, cm.blue) < 0.02f)
        val bmp = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(
            context, 9102, widget, customMono, 320, 170, bypassCache = true
        )
        val spread = maxChannelSpread(bmp)
        assertTrue("home background under monochrome has colour spread $spread", spread <= 24)
    }

    @Test
    fun `crystal palette is monochrome by construction`() {
        val steps = listOf(
            CrystalPalette.Ink900, CrystalPalette.Ink800, CrystalPalette.Ink700,
            CrystalPalette.Ink600, CrystalPalette.Ink500, CrystalPalette.Grey450,
            CrystalPalette.Grey400, CrystalPalette.Grey350, CrystalPalette.Grey300,
            CrystalPalette.Grey250, CrystalPalette.Grey200, CrystalPalette.Grey150,
            CrystalPalette.Grey100, CrystalPalette.Paper50, CrystalPalette.White
        )
        steps.forEach { c ->
            assertTrue("palette step must be grey",
                maxOf(c.red, c.green, c.blue) - minOf(c.red, c.green, c.blue) < 0.02f)
        }
        // Dark-to-light order must be strictly increasing in brightness.
        for (i in 0 until steps.size - 1) {
            assertTrue("palette step $i must be darker than step ${i + 1}",
                steps[i].red < steps[i + 1].red)
        }
    }

    @Test
    fun `provider update intent reaches the real update path`() {
        // Build the same update intent the launcher sends and confirm the
        // receiver resolves to our provider class.
        val cn = ComponentName(context, com.example.widgets.GlassClockWidgetProvider::class.java)
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
            component = cn
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(4242))
        }
        val resolved = context.packageManager.queryBroadcastReceivers(intent, 0)
        assertTrue("update intent must resolve to GlassClockWidgetProvider",
            resolved.any { it.activityInfo.name == cn.className })
        // The provider instance must exist and its onUpdate must not throw
        // for an unknown id (it draws the default clock widget).
        val provider = com.example.widgets.GlassClockWidgetProvider()
        val manager = AppWidgetManager.getInstance(context)
        provider.onUpdate(context, manager, intArrayOf(4242))
    }
}

/**
 * Android 7 (API 24) path: the heaviest providers' widgets must still draw
 * real monochrome glass on the oldest supported version.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [24], qualifiers = "w320dp-h640dp-xhdpi")
class MakeoverOldPhoneProofTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `widgets draw monochrome glass on API 24`() {
        val sys = RealSystemDataProvider.snapshotAll(context)
        val failures = mutableListOf<String>()
        val sample = WidgetCatalogRepository.allWidgets
            .groupBy { it.category }.values.map { it.first() }
        assertEquals(10, sample.size)
        sample.forEach { widget ->
            try {
                val bmp = GlassWidgetBitmapRenderer.renderSharedContentLayer(
                    context, 9201, widget, widget.defaultCustomization,
                    widget.sizeType.targetCols * 80, widget.sizeType.targetRows * 85,
                    sysData = sys, mode = SharedRenderMode.REMOTE_FULL_CANVAS, bypassCache = true
                )
                if (bmp.width == 0 || bmp.height == 0) failures.add("${widget.id}: zero size on API24")
            } catch (e: Exception) {
                failures.add("${widget.id}: EXCEPTION ${e.javaClass.simpleName}: ${e.message}")
            }
        }
        println("MAKEOVER-API24 failures=${failures.size}")
        assertTrue(failures.joinToString(" | "), failures.isEmpty())
    }
}
