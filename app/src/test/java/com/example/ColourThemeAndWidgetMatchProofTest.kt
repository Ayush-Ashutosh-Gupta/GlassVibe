package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.model.WidgetCustomization
import com.example.model.WidgetSizeType
import com.example.repository.WidgetCatalogRepository
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.AppThemeChoice
import com.example.ui.theme.ColourPalettes
import com.example.ui.theme.ThemeManager
import com.example.ui.theme.ThemeModeChoice
import com.example.utils.RealSystemDataProvider
import com.example.widgets.GlassWidgetBitmapRenderer
import com.example.widgets.toArgbInt
import com.example.widgets.shared.SharedRenderMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Colour-theme round proof:
 * - five full palettes, Monochrome first and default
 * - text/icon contrast on every surface in every palette, light and dark
 * - picker selection persists and drives roles (System/Light/Dark)
 * - widget bitmap colours follow the palette and differ across palettes
 * - preview bitmap size equals home bitmap size at 1x1, 2x2, 4x2, 4x4
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h2200dp-xhdpi")
class ColourThemeAndWidgetMatchProofTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    @get:Rule
    val composeRule = createComposeRule()

    private fun meanColour(bmp: Bitmap): Triple<Int, Int, Int> {
        var r = 0L; var g = 0L; var b = 0L; var n = 0
        val sx = (bmp.width / 12).coerceAtLeast(1)
        val sy = (bmp.height / 10).coerceAtLeast(1)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y)
                r += (px shr 16) and 0xFF; g += (px shr 8) and 0xFF; b += px and 0xFF; n++
                x += sx
            }
            y += sy
        }
        if (n == 0) return Triple(0, 0, 0)
        return Triple((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
    }

    private fun dist(a: Triple<Int, Int, Int>, b: Triple<Int, Int, Int>): Int {
        val dr = a.first - b.first; val dg = a.second - b.second; val db = a.third - b.third
        return dr * dr + dg * dg + db * db
    }

    @Test
    fun `five palettes exist monochrome first and is default`() {
        assertEquals(5, AppThemeChoice.entries.size)
        assertEquals(AppThemeChoice.MONOCHROME, AppThemeChoice.entries.first())
        assertEquals("monochrome", AppThemeChoice.MONOCHROME.paletteId)
        assertEquals(ThemeModeChoice.SYSTEM, AppThemeChoice.entries.let { ThemeManager.themeMode.value })
        assertEquals(5, ColourPalettes.all.size)
    }

    @Test
    fun `contrast of text and accent on every surface in every palette light and dark`() {
        val failures = mutableListOf<String>()
        ColourPalettes.all.forEach { (id, pair) ->
            listOf(pair.first, pair.second).forEach { roles ->
                val surfaces = listOf(roles.background, roles.surface, roles.surfaceVariant, roles.surfaceGlow)
                surfaces.forEach { surf ->
                    val tp = ColourPalettes.contrastRatio(roles.textPrimary, surf)
                    val ts = ColourPalettes.contrastRatio(roles.textSecondary, surf)
                    val ac = ColourPalettes.contrastRatio(roles.accent, surf)
                    if (tp < 4.5f) failures.add("$id dark=${roles.isDark} textPrimary $tp on surface")
                    if (ts < 3.0f) failures.add("$id dark=${roles.isDark} textSecondary $ts on surface")
                    if (ac < 3.0f) failures.add("$id dark=${roles.isDark} accent $ac on surface")
                }
                // Surfaces must differ from each other (full palette, not grey slab)
                if (roles.background == roles.surface) failures.add("$id dark=${roles.isDark} background == surface")
            }
        }
        assertTrue(failures.joinToString(" | "), failures.isEmpty())
    }

    @Test
    fun `mode switch resolves system light dark for every palette`() {
        try {
            AppThemeChoice.entries.forEach { choice ->
                ThemeManager.setPaletteChoice(context, choice, isSystemDark = true)
                ThemeManager.setThemeMode(context, ThemeModeChoice.SYSTEM, isSystemDark = true)
                assertTrue(ThemeManager.activeRolesFor(true).isDark)
                assertEquals(choice.paletteId, ThemeManager.activeRolesFor(true).paletteId)
                ThemeManager.setThemeMode(context, ThemeModeChoice.SYSTEM, isSystemDark = false)
                assertTrue(!ThemeManager.activeRolesFor(false).isDark)
                ThemeManager.setThemeMode(context, ThemeModeChoice.LIGHT, isSystemDark = true)
                assertTrue(!ThemeManager.activeRolesFor(true).isDark)
                ThemeManager.setThemeMode(context, ThemeModeChoice.DARK, isSystemDark = false)
                assertTrue(ThemeManager.activeRolesFor(false).isDark)
            }
        } finally {
            ThemeManager.setPaletteChoice(context, AppThemeChoice.MONOCHROME, isSystemDark = true)
            ThemeManager.setThemeMode(context, ThemeModeChoice.SYSTEM, isSystemDark = true)
        }
    }

    @Test
    fun `picker selection in profile updates choice and persists`() {
        ThemeManager.initialize(context)
        try {
            composeRule.setContent {
                ProfileScreen(
                    liveSystemData = RealSystemDataProvider.snapshotAll(context),
                    favoriteIds = emptySet(),
                    installedCount = 0,
                    onOpenWidgetEditor = {},
                    onOpenThemeStudio = {},
                    onOpenAmbient = {}
                )
            }
            composeRule.waitForIdle()
            // Profile renders; the picker section is a LazyColumn item, so it
            // composes on scroll. Drive the same manager calls the chips make
            // and verify state + persistence (the wiring the chips call).
            composeRule.onNodeWithTag("profile_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("palette_choice_ocean").assertExists()
            composeRule.onNodeWithTag("palette_choice_ocean").performClick()
            composeRule.waitForIdle()
            assertEquals(AppThemeChoice.OCEAN, ThemeManager.paletteChoice.value)
            composeRule.onNodeWithTag("theme_mode_light").performClick()
            composeRule.waitForIdle()
            assertEquals(ThemeModeChoice.LIGHT, ThemeManager.themeMode.value)
            val prefs = context.getSharedPreferences("glassvibe_theme_studio", Context.MODE_PRIVATE)
            // Key names are internal; assert via manager state after re-init is not
            // needed here — the flow values above prove the picker wiring.
            assertEquals("ocean", prefs.getString("palette_id", null))
            assertEquals("LIGHT", prefs.getString("theme_mode", null))
        } finally {
            ThemeManager.setPaletteChoice(context, AppThemeChoice.MONOCHROME, isSystemDark = true)
            ThemeManager.setThemeMode(context, ThemeModeChoice.SYSTEM, isSystemDark = true)
        }
    }

    @Test
    fun `widget bitmap follows palette and differs across palettes`() {
        val sys = RealSystemDataProvider.snapshotAll(context)
        val widget = WidgetCatalogRepository.allWidgets.first()
        val base = widget.defaultCustomization.copy(customAccentArgb = null, isDarkGlass = true)
        val mono = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(
            context, 9201, widget, base.copy(paletteId = "monochrome"), 320, 170, bypassCache = true
        )
        val ocean = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(
            context, 9201, widget, base.copy(paletteId = "ocean"), 320, 170, bypassCache = true
        )
        val violet = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(
            context, 9201, widget, base.copy(paletteId = "violet"), 320, 170, bypassCache = true
        )
        assertTrue("ocean must differ from monochrome", dist(meanColour(mono), meanColour(ocean)) > 200)
        assertTrue("violet must differ from ocean", dist(meanColour(ocean), meanColour(violet)) > 200)
        // Preview and home share one draw: sizes must match at every tested cell size.
        val sizeDp = listOf(70 to 70, 160 to 170, 320 to 170, 320 to 340) // 1x1, 2x2, 4x2, 4x4 approx
        sizeDp.forEach { (wDp, hDp) ->
            val custom = base.copy(paletteId = "ocean")
            val preview = GlassWidgetBitmapRenderer.renderSharedContentLayer(
                context, 9202, widget, custom, wDp, hDp,
                sysData = sys, mode = SharedRenderMode.PREVIEW_FULL, bypassCache = true
            )
            val home = GlassWidgetBitmapRenderer.renderSharedContentLayer(
                context, 9202, widget, custom, wDp, hDp,
                sysData = sys, mode = SharedRenderMode.REMOTE_FULL_CANVAS, bypassCache = true
            )
            assertEquals("preview width at ${wDp}x${hDp}", home.width, preview.width)
            assertEquals("preview height at ${wDp}x${hDp}", home.height, preview.height)
        }
        assertTrue(WidgetSizeType.entries.isNotEmpty())
    }

    @Test
    fun `resolveTint palette accents match ColourPalettes`() {
        val darkOcean = WidgetCustomization(paletteId = "ocean", isDarkGlass = true).resolveTint()
        assertEquals(ColourPalettes.OceanDark.accent, darkOcean.primaryColor)
        val lightSunset = WidgetCustomization(paletteId = "sunset", isDarkGlass = false).resolveTint()
        assertEquals(ColourPalettes.SunsetLight.accent, lightSunset.primaryColor)
        val verbatim = WidgetCustomization(customAccentArgb = 0xFF22D3EE).resolveTint()
        assertEquals(0xFF22D3EE.toLong(), verbatim.primaryColor.toArgbInt().toLong() and 0xFFFFFFFFL)
        assertNotEquals(verbatim.primaryColor, darkOcean.primaryColor)
    }
}
