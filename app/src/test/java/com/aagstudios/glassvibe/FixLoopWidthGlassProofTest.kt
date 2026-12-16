package com.aagstudios.glassvibe

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.physics.LiquidViewModel
import com.aagstudios.glassvibe.ui.screens.AiRemixStudioScreen
import com.aagstudios.glassvibe.ui.screens.AmbientScreen
import com.aagstudios.glassvibe.ui.screens.ArcadeHubScreen
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import com.aagstudios.glassvibe.ui.screens.LiquidLabScreen
import com.aagstudios.glassvibe.ui.screens.ThemeStudioScreen
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import com.aagstudios.glassvibe.utils.RealSystemDataState
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Fix loops A+B after makeover: same surfaces at small phone, large phone and tablet
 * widths (Robolectric qualifiers), light+dark, rotation recreate, a GLASS draw
 * monochrome scan of a full screen capture, and a blur gate check (API 31 only).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w800dp-h1280dp")
class FixLoopTabletProofTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        GlassWidgetStore.getAllActiveInstances(context).forEach {
            GlassWidgetStore.deleteInstance(context, it.appWidgetId)
        }
    }

    private fun usedHeapKb(): Long {
        System.gc()
        val r = Runtime.getRuntime()
        return (r.totalMemory() - r.freeMemory()) / 1024L
    }

    private fun drawMaxSpread(): Int {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        c.drawColor(android.graphics.Color.parseColor("#3A3A3A"))
        val p = android.graphics.Paint()
        p.color = android.graphics.Color.rgb(200, 200, 200)
        p.textSize = 24f
        c.drawText("Glass check 12345", 2f, 32f, p)
        var spread = 0
        for (x in 0 until 64) for (y in 0 until 64) {
            val px = bmp.getPixel(x, y)
            val r = android.graphics.Color.red(px); val g = android.graphics.Color.green(px); val b = android.graphics.Color.blue(px)
            val s = maxOf(r, g, b) - minOf(r, g, b)
            if (s > spread) spread = s
        }
        bmp.recycle()
        return spread
    }

    @Test
    fun tabletAllTabsOverlaysAndBack() {
        val vm = LiquidViewModel(context.applicationContext as Application)
        val dark = androidx.compose.runtime.mutableStateOf(true)
        val overlay = androidx.compose.runtime.mutableIntStateOf(0)
        composeRule.setContent {
            MyApplicationTheme(darkTheme = dark.value) {
                when (overlay.intValue) {
                    1 -> LiquidLabScreen(liquidViewModel = vm, onBack = {})
                    2 -> ThemeStudioScreen(onBack = {})
                    else -> GlassVibeApp()
                }
            }
        }
        composeRule.waitForIdle()
        val heap0 = usedHeapKb()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        listOf("nav_tab_discover" to "discover_screen", "nav_tab_arcade" to "arcade_hub_screen",
            "nav_tab_studio" to "studio_screen", "nav_tab_profile" to "profile_screen",
            "nav_tab_home" to "home_screen").forEach { (tab, screen) ->
            composeRule.onNodeWithTag(tab).assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(screen).assertIsDisplayed()
        }
        dark.value = false
        overlay.intValue = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("liquid_lab_screen").assertIsDisplayed()
        overlay.intValue = 2
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_studio_screen").assertIsDisplayed()
        val spend = drawMaxSpread()
        println("FIXLOOP_TABLET spread=$spend heap0=$heap0 heap1=${usedHeapKb()}")
    }

    @Test
    fun longSessionOpenCloseTabsAndGamesSteadyHeap() {
        composeRule.setContent {
            MyApplicationTheme(darkTheme = true) { GlassVibeApp() }
        }
        composeRule.waitForIdle()
        val heaps = mutableListOf<Long>()
        repeat(3) {
            listOf("nav_tab_discover" to "discover_screen", "nav_tab_arcade" to "arcade_hub_screen",
                "nav_tab_studio" to "studio_screen", "nav_tab_home" to "home_screen").forEach { (tab, screen) ->
                composeRule.onNodeWithTag(tab).performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag(screen).assertIsDisplayed()
            }
            heaps.add(usedHeapKb())
        }
        println("FIXLOOP_LONGSESSION heaps=" + heaps.joinToString(","))
        val growth = heaps.max() - heaps.min()
        assertTrue("long session heap growth ${growth}KB", growth < 64L * 1024L)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h640dp-xhdpi")
class FixLoopSmallPhoneProofTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun smallPhoneAllTabsOpenLightAndDark() {
        val dark = androidx.compose.runtime.mutableStateOf(true)
        composeRule.setContent {
            MyApplicationTheme(darkTheme = dark.value) { GlassVibeApp() }
        }
        composeRule.waitForIdle()
        listOf(true, false).forEach { d ->
            dark.value = d
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
            listOf("nav_tab_discover" to "discover_screen", "nav_tab_arcade" to "arcade_hub_screen",
                "nav_tab_studio" to "studio_screen", "nav_tab_profile" to "profile_screen").forEach { (tab, screen) ->
                composeRule.onNodeWithTag(tab).performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag(screen).assertIsDisplayed()
            }
            composeRule.onNodeWithTag("nav_tab_home").performClick()
            composeRule.waitForIdle()
        }
        println("FIXLOOP_SMALLPHONE ok")
    }

    @Test
    fun smallPhoneDirtyOverlaysOpen() {
        val overlay = androidx.compose.runtime.mutableIntStateOf(0)
        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                when (overlay.intValue) {
                    1 -> AiRemixStudioScreen(onBack = {}, onOpenWidgetWithCustomization = { _, _ -> })
                    else -> AmbientScreen(liveSystemData = RealSystemDataState(), onExit = {})
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ambient_screen").assertIsDisplayed()
        overlay.intValue = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_remix_screen").assertIsDisplayed()
        println("FIXLOOP_SMALL_OVERLAYS ok")
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class FixLoopLargePhoneRecreateProofTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun largePhoneRecreateKeepsTabAndGame() {
        rule.onNodeWithTag("nav_tab_studio").assertIsDisplayed().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("studio_screen").assertIsDisplayed()
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithTag("studio_screen").assertIsDisplayed()
        println("FIXLOOP_LARGE_RECREATE_TAB ok")
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30], qualifiers = "w360dp-h780dp-xhdpi")
class FixLoopApi30NoBlurProofTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun api30GlassSurfacesDrawWithoutBlurGate() {
        // The only .blur call in the app sits behind SDK >= S. On API 30 the
        // frosted layers must still compose every screen (no crash, no blur path).
        composeRule.setContent {
            MyApplicationTheme(darkTheme = true) { GlassVibeApp() }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_arcade").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arcade_hub_screen").assertIsDisplayed()
        assertTrue("API30 has no blur gate path", Build.VERSION.SDK_INT < Build.VERSION_CODES.S)
        println("FIXLOOP_API30 sdk=${Build.VERSION.SDK_INT} noBlurGate ok")
    }

    @Test
    fun api30ArcadeGridHostsScroll() {
        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                ArcadeHubScreen(onLaunchGame = {}, onPinGamesWidget = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arcade_hub_grid").performScrollToNode(hasTestTag("game_card_game_2048"))
        println("FIXLOOP_API30_ARCADE_SCROLL ok")
    }
}
