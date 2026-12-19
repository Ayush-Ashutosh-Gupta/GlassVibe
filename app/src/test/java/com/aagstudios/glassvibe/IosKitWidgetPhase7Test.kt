package com.aagstudios.glassvibe

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.widgets.AppWidgetPinHelper
import com.aagstudios.glassvibe.widgets.GlassIconsWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import com.aagstudios.glassvibe.widgets.IosWidgetUpdateScheduler
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import com.aagstudios.glassvibe.widgets.shared.ios.GlassIconStyle
import com.aagstudios.glassvibe.widgets.shared.ios.IosGlassIconRenderer
import com.aagstudios.glassvibe.widgets.shared.ios.IosKit
import com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore
import com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutWidgets
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting
import com.aagstudios.glassvibe.widgets.shared.ios.ShortcutConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/**
 * Phase 7 proof: glass app shortcut widgets. One home-screen icon widget per installed
 * launchable app, seven real glass finishes per app, persistent per-widget app/style
 * config, special hand-made brand styles, launch-tap routing, zero background ticking
 * and catalog/picker wiring.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class IosKitWidgetPhase7Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        IosShortcutStore.clearAllForTests(context)
    }

    private fun syntheticIcon(): Bitmap {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF3366CC.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawCircle(48f, 48f, 26f, p)
        return bmp
    }

    @Test
    fun sevenStylesAllRenderRealGlassLayers() {
        assertEquals(7, GlassIconStyle.entries.size)
        assertEquals(7, GlassIconStyle.entries.map { it.id }.toSet().size)
        assertTrue(GlassIconStyle.entries.all { it.label.isNotBlank() })
        assertEquals(GlassIconStyle.CLEAR_CRYSTAL, GlassIconStyle.fromId("clear_crystal"))
        assertEquals(GlassIconStyle.COLOURED_GLASS, GlassIconStyle.fromId("coloured_glass"))
        assertNull(GlassIconStyle.fromId("unknown"))

        val art = syntheticIcon()
        val size = 180
        for (style in GlassIconStyle.entries) {
            for (dark in listOf(true, false)) {
                for (artwork in listOf(art, null)) {
                    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    IosGlassIconRenderer.renderIcon(
                        canvas = canvas,
                        bounds = android.graphics.RectF(0f, 0f, size.toFloat(), size.toFloat()),
                        artwork = artwork,
                        style = style,
                        brand = IosGlassIconRenderer.recipeFor("com.whatsapp"),
                        isDark = dark
                    )
                    // Centre has visible glass/artwork pixels (glass styles stay translucent by design).
                    assertTrue(
                        "style ${style.id} dark=$dark artwork=${artwork != null} centre must be visible",
                        Color.alpha(bmp.getPixel(size / 2, size / 2)) >= 40
                    )
                    // Far top-left corner outside the squircle stays transparent.
                    assertEquals(
                        "style ${style.id} corner must be clipped",
                        0,
                        Color.alpha(bmp.getPixel(0, 0))
                    )
                    // Some pixels differ across the icon (real layers, not a flat fill).
                    val distinct = HashSet<Int>()
                    for (y in 20 until size - 20 step 8) {
                        for (x in 20 until size - 20 step 8) {
                            distinct.add(bmp.getPixel(x, y))
                        }
                    }
                    assertTrue("style ${style.id} needs layered pixels", distinct.size > 12)
                }
            }
        }
    }

    @Test
    fun sampleBitmapAndPreviewAreNeverBlank() {
        val sample = IosGlassIconRenderer.sampleBitmap(context)
        assertNotNull(sample)
        assertFalse(sample!!.isRecycled)
        assertTrue(sample.getPixel(sample.width / 2, sample.height / 2) != 0)
        for (style in GlassIconStyle.entries) {
            val preview = IosGlassIconRenderer.renderToBitmap(
                context = context,
                packageName = "com.example.missing.package",
                style = style,
                isDark = false
            )
            assertEquals(160, preview.width)
            assertEquals(160, preview.height)
            assertTrue("style ${style.id} preview centre must be visible", Color.alpha(preview.getPixel(80, 80)) >= 40)
        }
        val none = IosGlassIconRenderer.renderToBitmap(
            context = context,
            packageName = null,
            style = GlassIconStyle.FROSTED,
            isDark = true
        )
        assertTrue("null package preview centre must be visible", Color.alpha(none.getPixel(80, 80)) >= 40)
    }

    @Test
    fun realAppIconUsesRequestedSizeAndCache() {
        val pkg = "com.example.iconapp"
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)
        shadowPm.setApplicationIcon(pkg, android.graphics.drawable.ColorDrawable(Color.RED))
        val small = IosGlassIconRenderer.loadAppIcon(context, pkg, 64)
        assertNotNull(small)
        assertEquals(64, small!!.width)
        assertEquals(64, small.height)
        assertSame(small, IosGlassIconRenderer.loadAppIcon(context, pkg, 64))
        val large = IosGlassIconRenderer.loadAppIcon(context, pkg, 128)
        assertNotNull(large)
        assertEquals(128, large!!.width)
        assertEquals(128, large.height)
    }

    @Test
    fun renderedIconUsesRequestedSizeAndCache() {
        val first = IosGlassIconRenderer.renderToBitmap(
            context = context,
            packageName = null,
            style = GlassIconStyle.CLEAR_CRYSTAL,
            isDark = false,
            sizePx = 48
        )
        assertEquals(48, first.width)
        assertEquals(48, first.height)
        assertSame(
            first,
            IosGlassIconRenderer.renderToBitmap(
                context = context,
                packageName = null,
                style = GlassIconStyle.CLEAR_CRYSTAL,
                isDark = false,
                sizePx = 48
            )
        )
    }

    @Test
    fun labelVisibilityDependsOnContentHeight() {
        assertTrue(IosShortcutWidgets.labelVisible(140f * 2f, 2f))
        assertFalse(IosShortcutWidgets.labelVisible(60f * 2f, 2f))
        assertFalse(IosShortcutWidgets.labelVisible(20f, 2f))
        assertTrue(IosShortcutWidgets.labelVisible(120f, 0f))
    }

    @Test
    fun configuredShortcutDrawsGlassIconAndLabelOnCanvas() {
        val id = 4401
        IosShortcutStore.save(
            context,
            id,
            ShortcutConfig("com.whatsapp", "WhatsApp", GlassIconStyle.NEON_GLOW)
        )
        val tokens = WidgetVisualTokens.resolve(context, WidgetCustomization())
        val w = 360
        val h = 420
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val frame = IosKit.frame(w.toFloat(), h.toFloat(), tokens)
        IosShortcutWidgets.draw(
            canvas = canvas,
            frame = frame,
            widgetId = GlassIconsWidgetProvider.WIDGET_ID,
            appWidgetId = id,
            widgetTitle = "Glass Icon",
            customization = WidgetCustomization(),
            context = context
        )
        var nonEmpty = 0
        for (y in 0 until h step 4) {
            for (x in 0 until w step 4) {
                if (Color.alpha(bmp.getPixel(x, y)) > 0) nonEmpty++
            }
        }
        assertTrue("configured shortcut must draw pixels", nonEmpty > 200)
    }

    @Test
    fun unconfiguredShortcutDrawsSamplePlaceholder() {
        val tokens = WidgetVisualTokens.resolve(context, WidgetCustomization())
        val w = 300
        val h = 300
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        IosShortcutWidgets.draw(
            canvas = canvas,
            frame = IosKit.frame(w.toFloat(), h.toFloat(), tokens),
            widgetId = GlassIconsWidgetProvider.WIDGET_ID,
            appWidgetId = 9999,
            widgetTitle = "Glass Icon",
            customization = WidgetCustomization(),
            context = context
        )
        var nonEmpty = 0
        for (y in 0 until h step 5) {
            for (x in 0 until w step 5) {
                if (Color.alpha(bmp.getPixel(x, y)) > 0) nonEmpty++
            }
        }
        assertTrue("placeholder sample must draw pixels", nonEmpty > 100)
    }

    @Test
    fun storeRoundTripClearMigrateAndDrafts() {
        val cfg = ShortcutConfig("com.instagram.android", "Instagram", GlassIconStyle.COLOURED_GLASS)
        IosShortcutStore.save(context, 101, cfg)
        assertEquals(cfg, IosShortcutStore.load(context, 101))
        assertNull(IosShortcutStore.load(context, 102))

        val v0 = IosShortcutStore.storeVersion()
        IosShortcutStore.migrateWidget(context, 101, 202)
        assertNull(IosShortcutStore.load(context, 101))
        assertEquals(cfg, IosShortcutStore.load(context, 202))
        assertTrue(IosShortcutStore.storeVersion() > v0)

        IosShortcutStore.clearWidget(context, 202)
        assertNull(IosShortcutStore.load(context, 202))

        // Draft bridge for launcher picker placement.
        val draft = ShortcutConfig("com.spotify.music", "Spotify", GlassIconStyle.FROSTED)
        IosShortcutStore.saveDraft(context, "GlassIconsWidgetProvider", draft)
        assertEquals(draft, IosShortcutStore.peekDraft(context, "GlassIconsWidgetProvider"))
        assertEquals(draft, IosShortcutStore.consumeDraft(context, "GlassIconsWidgetProvider"))
        assertNull(IosShortcutStore.peekDraft(context, "GlassIconsWidgetProvider"))

        // Pin draft bridge for requestPinAppWidget confirmation.
        val pinCfg = ShortcutConfig("com.android.chrome", "Chrome", GlassIconStyle.DARK_CRYSTAL)
        IosShortcutStore.savePinDraft(context, "token-1", pinCfg)
        assertEquals(pinCfg, IosShortcutStore.consumePinDraft(context, "token-1"))
        assertNull(IosShortcutStore.consumePinDraft(context, "token-1"))
        assertNull(IosShortcutStore.consumePinDraft(context, null))

        // Malformed values are rejected.
        assertNull(IosShortcutStore.decode(null))
        assertNull(IosShortcutStore.decode(""))
        assertNull(IosShortcutStore.decode("only-one-part"))
        assertNull(IosShortcutStore.decode("com.foo\u001FFoo\u001Fbad_style"))
        val fallbackLabel = IosShortcutStore.decode("com.foo\u001F\u001Fclear_crystal")
        assertEquals("com.foo", fallbackLabel?.label)
        assertEquals(GlassIconStyle.CLEAR_CRYSTAL, fallbackLabel?.style)
    }

    @Test
    fun specialAppsHaveHandMadeRecipes() {
        val expected = setOf(
            "com.whatsapp",
            "com.instagram.android",
            "com.android.chrome",
            "com.spotify.music",
            "com.google.android.youtube",
            "com.google.android.gm",
            "com.google.android.apps.maps",
            "org.telegram.messenger",
            "com.twitter.android",
            "com.x.android",
            "com.facebook.katana",
            "com.snapchat.android",
            "com.netflix.mediaclient"
        )
        val packages = IosGlassIconRenderer.specialPackages()
        assertTrue(packages.containsAll(expected))
        for (pkg in expected) {
            val recipe = IosGlassIconRenderer.recipeFor(pkg)
            assertNotNull("missing recipe for $pkg", recipe)
            assertTrue(recipe!!.displayName.isNotBlank())
            assertTrue(recipe.primary != 0)
            assertTrue(recipe.secondary != 0)
            assertTrue(IosGlassIconRenderer.isSpecialApp(pkg))
        }
        assertEquals(IosGlassIconRenderer.recipeFor("com.netflix.mediaclient"), IosGlassIconRenderer.recipeFor("COM.NETFLIX.MEDIACLIENT"))
        assertNull(IosGlassIconRenderer.recipeFor("com.example.other"))
        assertFalse(IosGlassIconRenderer.isSpecialApp(null))
    }

    @Test
    fun specialRecipeRendersDifferentlyFromGenericForEachStyle() {
        val art = syntheticIcon()
        val bmpA = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        val bmpB = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        val rect = android.graphics.RectF(0f, 0f, 120f, 120f)
        val styles = listOf(GlassIconStyle.CLEAR_CRYSTAL, GlassIconStyle.NEON_GLOW, GlassIconStyle.OUTLINE)
        for (style in styles) {
            bmpA.eraseColor(0)
            bmpB.eraseColor(0)
            IosGlassIconRenderer.renderIcon(
                Canvas(bmpA), rect, art, style,
                IosGlassIconRenderer.recipeFor("com.spotify.music"), true
            )
            IosGlassIconRenderer.renderIcon(Canvas(bmpB), rect, art, style, null, true)
            var diff = 0
            for (y in 0 until 120 step 6) {
                for (x in 0 until 120 step 6) {
                    if (bmpA.getPixel(x, y) != bmpB.getPixel(x, y)) diff++
                }
            }
            assertTrue("brand recipe must change pixels for $style", diff > 10)
        }
    }

    @Test
    fun routingCatalogProviderAndZeroTicking() {
        assertEquals(139, IosWidgetRouting.ALL_IDS.size)
        val id = GlassIconsWidgetProvider.WIDGET_ID
        assertTrue(id in IosWidgetRouting.ALL_IDS)
        assertTrue(IosWidgetRouting.isShortcut(id))
        assertTrue(IosWidgetRouting.isKitWidget(id))
        assertTrue(IosWidgetRouting.forceFullCanvas(id))
        assertFalse(IosWidgetRouting.isGame(id))
        assertNull(IosWidgetUpdateScheduler.cadenceFor(id))

        val widget = WidgetCatalogRepository.findById(id)
        assertNotNull(widget)
        assertEquals(WidgetCategory.LIFESTYLE, widget!!.category)
        assertEquals(WidgetSizeType.SMALL_2x2, widget.sizeType)
        assertTrue(widget.description.isNotBlank())
        assertEquals(139, WidgetCatalogRepository.allWidgets.size)

        assertEquals(GlassIconsWidgetProvider::class.java, AppWidgetPinHelper.providerClassForWidget(widget))
        assertEquals(WidgetCategory.LIFESTYLE, AppWidgetPinHelper.getCategoryForProviderName("GlassIconsWidgetProvider"))
        assertEquals(11, AppWidgetPinHelper.allProviderClasses.size)
        assertTrue(AppWidgetPinHelper.allProviderClasses.contains(GlassIconsWidgetProvider::class.java))
        // Existing LIFESTYLE category mapping still points to the launcher provider.
        assertEquals(
            "com.aagstudios.glassvibe.widgets.GlassQuickLauncherWidgetProvider",
            AppWidgetPinHelper.getProviderClassForCategory(WidgetCategory.LIFESTYLE).name
        )
    }

    @Test
    fun providerOnUpdateSavesInstanceWithoutTicking() {
        val id = 7301
        val provider = GlassIconsWidgetProvider()
        val mgr = AppWidgetManager.getInstance(context)
        provider.onUpdate(context, mgr, intArrayOf(id))
        val instance = GlassWidgetStore.getInstanceOrNull(context, id)
        assertNotNull(instance)
        assertEquals(GlassIconsWidgetProvider.WIDGET_ID, instance!!.widgetId)
        assertTrue(instance!!.widthDp > 0)
        // No shortcut config yet: the widget shows the sample placeholder until configured.
        assertNull(IosShortcutStore.load(context, id))
    }

    @Test
    fun installedAppsQueryReturnsRealLaunchablePackages() {
        // Robolectric has no external launcher entries by default, so register one fake app.
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)
        val component = android.content.ComponentName("com.example.fakeapp", "com.example.fakeapp.MainActivity")
        shadowPm.addActivityIfNotPresent(component)
        shadowPm.addIntentFilterForActivity(
            component,
            android.content.IntentFilter(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_LAUNCHER)
            }
        )
        val apps = RealSystemDataProvider.queryInstalledLaunchableApps(context)
        assertTrue(apps.any { it.packageName == "com.example.fakeapp" })
        assertTrue(apps.all { it.packageName.isNotBlank() && it.label.isNotBlank() })
        // Own app is excluded from the shortcut catalog to avoid recursive self-launch icons.
        assertTrue(apps.none { it.packageName == context.packageName })
        // Unknown package does not launch and does not crash.
        assertFalse(RealSystemDataProvider.launchAppPackage(context, "com.example.not.installed"))
    }

    @Test
    fun creditTextIsExact() {
        assertEquals("AAG Studios - AAG AI Maniac Builder", IosKit.CREDIT_TEXT)
    }
}
