package com.aagstudios.glassvibe.launcher

import android.content.Context
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.widgets.shared.ios.GlassIconStyle
import com.aagstudios.glassvibe.widgets.shared.ios.IconShape
import com.aagstudios.glassvibe.widgets.shared.ios.IosGlassIconRenderer
import com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore
import com.aagstudios.glassvibe.widgets.shared.ios.LabelFont
import com.aagstudios.glassvibe.widgets.shared.ios.ShortcutConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Covers full per-app configs, undo/redo, history, pack import/export and uninstall cleanup. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class GlassIconConfigPhaseTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_icon_customizer", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences("glassvibe_ios_shortcuts", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    private fun config(
        style: GlassIconStyle = GlassIconStyle.FROSTED,
        shape: IconShape = IconShape.ROUNDED_SQUARE,
        size: Int = 80,
        tint: Int = 0xFF4FC3F7.toInt(),
        radius: Int = 35
    ) = AppIconConfig(style, shape, size, tint, radius)

    @Test
    fun fullConfigRoundTripsAndClampsValues() {
        val cfg = config(radius = 140, size = 5)
        val normalized = cfg.normalized()
        assertEquals(55, normalized.sizePercent)
        assertEquals(100, normalized.cornerRadiusPercent)
        assertEquals(IconShape.ROUNDED_SQUARE, normalized.shape)

        assertTrue(GlassIconCustomizer.setAppConfig(context, "com.example.app", cfg))
        assertEquals(normalized, GlassIconCustomizer.configForApp(context, "com.example.app"))
        assertEquals(normalized.style, GlassIconCustomizer.styleForApp(context, "com.example.app"))
        assertEquals(normalized.style, GlassIconCustomizer.appStyles(context)["com.example.app"])
        assertFalse(GlassIconCustomizer.setAppConfig(context, " ", cfg))
    }

    @Test
    fun undoRedoResetAndHistoryWorkForBulkChanges() {
        val apps = listOf("com.a.one", "com.b.two", "com.c.three")
        assertTrue(GlassIconCustomizer.applyConfigToApps(context, apps, config(style = GlassIconStyle.CLEAR_CRYSTAL)))
        assertEquals(3, GlassIconCustomizer.appConfigs(context).size)
        assertTrue(GlassIconCustomizer.history(context).isNotEmpty())

        assertTrue(GlassIconCustomizer.canUndo(context))
        assertTrue(GlassIconCustomizer.undoAppStyleChange(context))
        assertTrue(GlassIconCustomizer.appConfigs(context).isEmpty())
        assertTrue(GlassIconCustomizer.canRedo(context))

        assertTrue(GlassIconCustomizer.redoAppStyleChange(context))
        assertEquals(3, GlassIconCustomizer.appConfigs(context).size)

        assertFalse(GlassIconCustomizer.clearAppStyle(context, "com.missing.app"))
        assertTrue(GlassIconCustomizer.clearAppStyle(context, "com.a.one"))
        assertEquals(2, GlassIconCustomizer.appConfigs(context).size)

        assertTrue(GlassIconCustomizer.resetAllAppStyles(context))
        assertTrue(GlassIconCustomizer.appConfigs(context).isEmpty())
        assertFalse(GlassIconCustomizer.resetAllAppStyles(context))
    }

    @Test
    fun iconPackExportImportAndUninstallCleanupAreSafe() {
        assertTrue(GlassIconCustomizer.setAppConfig(context, "com.example.one", config(style = GlassIconStyle.NEON_GLOW)))
        assertTrue(GlassIconCustomizer.setAppConfig(context, "com.example.two", config(style = GlassIconStyle.COLOURED_GLASS)))
        val json = GlassIconCustomizer.exportPackJson(context)
        assertTrue(json.contains("glassvibe-icon-pack"))

        assertTrue(GlassIconCustomizer.resetAllAppStyles(context))
        assertTrue(GlassIconCustomizer.appConfigs(context).isEmpty())

        assertEquals(0, GlassIconCustomizer.applyPackJson(context, "not json", setOf("com.example.one")))
        assertEquals(1, GlassIconCustomizer.applyPackJson(context, json, setOf("com.example.one")))
        assertNotNull(GlassIconCustomizer.configForApp(context, "com.example.one"))
        assertNull(GlassIconCustomizer.configForApp(context, "com.example.two"))

        assertTrue(GlassIconCustomizer.removeApp(context, "com.example.one"))
        assertNull(GlassIconCustomizer.configForApp(context, "com.example.one"))
        assertFalse(GlassIconCustomizer.removeApp(context, "com.example.one"))
    }

    @Test
    fun shortcutStoreKeepsCornerRadiusAndClearsUninstalledWidgets() {
        val full = ShortcutConfig(
            packageName = "com.example.widget",
            label = "Widget",
            style = GlassIconStyle.TINTED,
            shape = IconShape.ROUNDED_SQUARE,
            sizePercent = 85,
            tintColor = 0xFF112233.toInt(),
            showLabel = true,
            labelFont = LabelFont.BOLD,
            labelColor = 0xFF445566.toInt(),
            cornerRadiusPercent = 42
        )
        IosShortcutStore.save(context, 7001, full)
        assertEquals(full, IosShortcutStore.load(context, 7001))
        assertEquals(full, IosShortcutStore.decode(IosShortcutStore.encode(full)))

        val other = full.copy(packageName = "com.example.other")
        IosShortcutStore.save(context, 7002, other)
        assertEquals(1, IosShortcutStore.clearWidgetsForPackage(context, "com.example.widget"))
        assertNull(IosShortcutStore.load(context, 7001))
        assertEquals(other, IosShortcutStore.load(context, 7002))
        assertEquals(0, IosShortcutStore.clearWidgetsForPackage(context, "com.none"))
    }

    @Test
    fun rendererUsesCustomCornerRadiusWithoutTouchingCorners() {
        val plain = IosGlassIconRenderer.renderWidgetToBitmap(
            context = context,
            packageName = null,
            style = GlassIconStyle.FROSTED,
            isDark = true,
            shape = IconShape.SQUIRCLE,
            sizePx = 160,
            cornerRadiusPercent = 0
        )
        val round = IosGlassIconRenderer.renderWidgetToBitmap(
            context = context,
            packageName = null,
            style = GlassIconStyle.FROSTED,
            isDark = true,
            shape = IconShape.SQUIRCLE,
            sizePx = 160,
            cornerRadiusPercent = 60
        )
        assertEquals(0, plain.getPixel(0, 0) and 0xFF000000.toInt())
        assertEquals(0, round.getPixel(0, 0) and 0xFF000000.toInt())
        var diff = 0
        for (y in 0 until 160) {
            for (x in 0 until 160) {
                if (plain.getPixel(x, y) != round.getPixel(x, y)) diff++
            }
        }
        assertTrue("corner radius must change the icon silhouette", diff > 500)
        assertEquals(255, Color.alpha(round.getPixel(80, 80)))
    }
}
