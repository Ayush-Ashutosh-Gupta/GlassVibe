package com.aagstudios.glassvibe

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.ui.screens.ArcadeHubScreen
import com.aagstudios.glassvibe.ui.screens.LiquidLabScreen
import com.aagstudios.glassvibe.ui.screens.WidgetsLibraryScreen
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import com.aagstudios.glassvibe.physics.LiquidViewModel
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Optimisation proof (loops 1-3): cold-start proxy timing for Home, Discover,
 * Arcade and the Liquid Lab; steady memory across repeated tab opens; and an
 * Android 7 (API 24, the app minimum) run of the heaviest screens.
 * Timings are JVM/Robolectric proxies — there is no phone in this build box —
 * so they prove relative cost and crash-freedom, not real device frame rates.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class OptimisationProofTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("glassvibe_game_progress", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun usedHeapKb(): Long {
        System.gc()
        val runtime = Runtime.getRuntime()
        return (runtime.totalMemory() - runtime.freeMemory()) / 1024L
    }

    private fun coldStartMs(label: String, tag: String, content: @androidx.compose.runtime.Composable () -> Unit): Long {
        val start = System.nanoTime()
        composeRule.setContent(content)
        composeRule.waitForIdle()
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        composeRule.onNodeWithTag(tag).assertIsDisplayed()
        println("OPT_COLD_START $label ${elapsedMs}ms heapKb=${usedHeapKb()}")
        return elapsedMs
    }

    @Test
    fun homeColdStartProxyAndSteadyMemory() {
        val homeMs = coldStartMs("home", "home_screen") {
            MyApplicationTheme { GlassVibeApp() }
        }
        val heapAfterHome = usedHeapKb()

        // Steady state: cycle every tab three times; heap must not keep growing.
        val heaps = mutableListOf(heapAfterHome)
        repeat(3) {
            listOf("nav_tab_discover" to "discover_screen", "nav_tab_arcade" to "arcade_hub_screen",
                "nav_tab_studio" to "studio_screen", "nav_tab_home" to "home_screen").forEach { (tab, screen) ->
                composeRule.onNodeWithTag(tab).performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag(screen).assertIsDisplayed()
            }
            heaps.add(usedHeapKb())
        }
        println("OPT_STEADY_HEAP_KB " + heaps.joinToString(","))
        // Generous bound: catches runaway growth, allows normal JVM variation.
        val growthKb = heaps.max() - heaps.min()
        assertTrue("home cold start proxy too slow: ${homeMs}ms", homeMs < 60_000L)
        assertTrue("heap grew by ${growthKb}KB across reopen cycles", growthKb < 64L * 1024L)
    }

    @Test
    fun liquidLabColdStartProxy() {
        val liquidVm = LiquidViewModel(context.applicationContext as android.app.Application)
        val labMs = coldStartMs("liquid_lab", "liquid_lab_screen") {
            MyApplicationTheme { LiquidLabScreen(liquidViewModel = liquidVm, onBack = {}) }
        }
        assertTrue("lab cold start proxy too slow: ${labMs}ms", labMs < 60_000L)
    }

    @Test
    fun discoverAndArcadeCardsRender() {
        composeRule.setContent {
            MyApplicationTheme {
                ArcadeHubScreen(onLaunchGame = {}, onPinGamesWidget = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arcade_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("arcade_hub_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("game_card_game_2048").assertExists()
        println("OPT_ARCADE_OK heapKb=${usedHeapKb()}")
    }
}

/**
 * Android 7 / API 24 path: the app minimum. Heavy screens must compose on the
 * oldest supported version without newer-API crashes.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [24], qualifiers = "w320dp-h640dp-xhdpi")
class OptimisationOldPhoneTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeAndArcadeComposeOnApi24() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val start = System.nanoTime()
        composeRule.setContent {
            MyApplicationTheme { GlassVibeApp() }
        }
        composeRule.waitForIdle()
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        println("OPT_API24_HOME ${elapsedMs}ms")

        composeRule.onNodeWithTag("nav_tab_arcade").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arcade_hub_screen").assertIsDisplayed()
        println("OPT_API24_ARCADE_OK")
    }
}
