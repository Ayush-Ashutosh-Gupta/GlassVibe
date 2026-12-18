package com.aagstudios.glassvibe.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.widgets.shared.ios.GlassIconStyle
import com.aagstudios.glassvibe.widgets.shared.ios.IosGlassIconRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Proof for the real app-icon round: 7 activity aliases for GlassVibe's own launcher
 * icon, an optional HOME launcher activity, and opaque full-bleed remade artwork for
 * each style (no transparent glass sheet).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class GlassIconCustomizerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_icon_customizer", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    private fun syntheticIcon(): Bitmap {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF3366CC.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawCircle(48f, 48f, 26f, p)
        return bmp
    }

    private fun render(style: GlassIconStyle, art: Bitmap?, brand: Boolean, size: Int = 160): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val r = RectF(0f, 0f, size.toFloat(), size.toFloat())
        val recipe = if (brand) IosGlassIconRenderer.recipeFor("com.spotify.music") else null
        IosGlassIconRenderer.renderIcon(Canvas(bmp), r, art, style, recipe, true)
        return bmp
    }

    @Test
    fun aliasesCoverAllSevenStylesAndManifestDeclaresEachOne() {
        val names = GlassIconStyle.entries.map { GlassIconCustomizer.aliasName(it) }
        assertEquals(7, names.toSet().size)
        assertTrue(names.all { it.startsWith("com.aagstudios.glassvibe.IconStyle") })
        val pm = context.packageManager
        val pkg = pm.getPackageInfo(
            "com.aagstudios.glassvibe",
            PackageManager.GET_ACTIVITIES or PackageManager.MATCH_DISABLED_COMPONENTS
        )
        val declared = pkg.activities.orEmpty().map { it.name }.toSet()
        for (style in GlassIconStyle.entries) {
            val cn = GlassIconCustomizer.aliasComponent(style)
            assertEquals("com.aagstudios.glassvibe", cn.packageName)
            assertEquals(GlassIconCustomizer.aliasName(style), cn.className)
            assertTrue("manifest must declare alias ${cn.className}", cn.className in declared)
        }
    }

    @Test
    fun applyLauncherIconEnablesOnlyChosenAliasAndPersists() {
        val pm = context.packageManager
        for (style in GlassIconStyle.entries) {
            assertTrue(GlassIconCustomizer.applyLauncherIcon(context, style))
            assertEquals(style, GlassIconCustomizer.selectedIconStyle(context))
            for (other in GlassIconStyle.entries) {
                val state = pm.getComponentEnabledSetting(GlassIconCustomizer.aliasComponent(other))
                if (other == style) {
                    assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, state)
                } else {
                    assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, state)
                }
            }
        }
    }

    @Test
    fun glassHomeActivityIsRegisteredAsOptionalHomeAndOpensSettingsChooser() {
        assertEquals(Settings.ACTION_HOME_SETTINGS, GlassIconCustomizer.homeSettingsIntent().action)
        assertTrue(GlassIconCustomizer.homeSettingsIntent().flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)

        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.queryIntentActivities(home, PackageManager.MATCH_DEFAULT_ONLY)
        assertTrue(
            "GlassVibe Launcher must be offered as a home app",
            resolved.any {
                it.activityInfo.packageName == "com.aagstudios.glassvibe" &&
                    it.activityInfo.name == GlassHomeActivity::class.java.name
            }
        )
        val info = context.packageManager.getActivityInfo(
            ComponentName(context, GlassHomeActivity::class.java), 0
        )
        assertTrue(info.exported)
    }

    @Test
    fun homeStyleFallsBackToLauncherStyleAndPersistsOwnChoice() {
        assertEquals(GlassIconStyle.CLEAR_CRYSTAL, GlassIconCustomizer.homeStyle(context))
        assertTrue(GlassIconCustomizer.applyLauncherIcon(context, GlassIconStyle.NEON_GLOW))
        assertEquals(GlassIconStyle.NEON_GLOW, GlassIconCustomizer.homeStyle(context))
        GlassIconCustomizer.setHomeStyle(context, GlassIconStyle.OUTLINE)
        assertEquals(GlassIconStyle.OUTLINE, GlassIconCustomizer.homeStyle(context))
        assertTrue(GlassIconCustomizer.launchIntentFor(context, " ").let { it == null })
        assertFalse(GlassIconCustomizer.pinRemadeShortcut(
            context, "com.example.not.installed", "Missing", GlassIconStyle.FROSTED
        ))
    }

    @Test
    fun remadeIconsAreOpaqueFullBleedAndEachStyleIsDifferent() {
        val art = syntheticIcon()
        for (artwork in listOf(art, null)) {
            val samples = mutableMapOf<GlassIconStyle, IntArray>()
            for (style in GlassIconStyle.entries) {
                val bmp = render(style, artwork, brand = false)
                assertEquals("corner must be transparent for $style", 0, Color.alpha(bmp.getPixel(0, 0)))
                assertEquals("edge must be filled for $style", 255, Color.alpha(bmp.getPixel(80, 4)))
                assertEquals("centre must be opaque for $style", 255, Color.alpha(bmp.getPixel(80, 80)))
                samples[style] = IntArray(160 * 160) { i -> bmp.getPixel(i % 160, i / 160) }
            }
            val styles = GlassIconStyle.entries
            for (i in styles.indices) {
                for (j in i + 1 until styles.size) {
                    val a = samples.getValue(styles[i])
                    val b = samples.getValue(styles[j])
                    var diff = 0
                    for (k in a.indices) if (a[k] != b[k]) diff++
                    assertTrue("${styles[i]} and ${styles[j]} must look different", diff > 1500)
                }
            }
        }
    }

    @Test
    fun brandTilesAreFinishedOpaqueArtworkForSpecialApps() {
        val art = syntheticIcon()
        for (style in GlassIconStyle.entries) {
            val bmp = render(style, art, brand = true)
            assertEquals(0, Color.alpha(bmp.getPixel(0, 0)))
            assertEquals(255, Color.alpha(bmp.getPixel(80, 80)))
            assertEquals(255, Color.alpha(bmp.getPixel(80, 6)))
            val generic = render(style, null, brand = false)
            var diff = 0
            for (y in 0 until 160 step 5) {
                for (x in 0 until 160 step 5) {
                    if (bmp.getPixel(x, y) != generic.getPixel(x, y)) diff++
                }
            }
            assertTrue("special app tile must differ from generic for $style", diff > 20)
        }
    }
}
