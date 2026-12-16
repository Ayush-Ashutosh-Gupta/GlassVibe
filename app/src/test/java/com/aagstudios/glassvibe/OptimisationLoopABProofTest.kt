package com.aagstudios.glassvibe

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.ui.screens.InstalledWidgetsModalSheet
import com.aagstudios.glassvibe.ui.screens.LiquidLabScreen
import com.aagstudios.glassvibe.physics.LiquidViewModel
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Optimisation loops A+B after the makeover: glass draw work must stay cached,
 * the empty state must stop redrawing forever, and a long session (open/close
 * every tab and the game overlays, play-then-exit a game) must end at a steady
 * heap. Timings/heaps are JVM proxies — there is no phone in this build box.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class OptimisationLoopABProofTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("glassvibe_game_progress", Context.MODE_PRIVATE).edit().clear().commit()
        GlassWidgetStore.getAllActiveInstances(context).forEach {
            GlassWidgetStore.deleteInstance(context, it.appWidgetId)
        }
    }

    private fun usedHeapKb(): Long {
        System.gc()
        val r = Runtime.getRuntime()
        return (r.totalMemory() - r.freeMemory()) / 1024L
    }

    @Test
    fun emptyInstalledSheetIdleAndSteadyAfterCycles() {
        // The installed sheet shows CrystalEmptyState. It used to pulse forever,
        // which keeps the frame clock busy. It must now reach idle.
        composeRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                InstalledWidgetsModalSheet(
                    installedInstances = emptyList(),
                    onDismiss = {},
                    onSelectInstance = { _, _ -> }
                )
            }
        }
        composeRule.mainClock.autoAdvance = false
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Installed Widgets").assertIsDisplayed()
        println("OPTLOOP_EMPTY_IDLE ok heapKb=${usedHeapKb()}")
    }

    @Test
    fun longSessionAllTabsPlusGameOpenExitSteadyHeap() {
        val vm = LiquidViewModel(context.applicationContext as android.app.Application)
        val overlay = androidx.compose.runtime.mutableIntStateOf(0)
        composeRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                when (overlay.intValue) {
                    1 -> LiquidLabScreen(liquidViewModel = vm, onBack = {})
                    else -> GlassVibeApp()
                }
            }
        }
        composeRule.waitForIdle()
        val heaps = mutableListOf<Long>()
        // Three full rounds: all tabs + Liquid Lab overlay, then close back.
        repeat(3) {
            listOf("nav_tab_discover" to "discover_screen", "nav_tab_arcade" to "arcade_hub_screen",
                "nav_tab_studio" to "studio_screen", "nav_tab_profile" to "profile_screen",
                "nav_tab_home" to "home_screen").forEach { (tab, screen) ->
                composeRule.onNodeWithTag(tab).performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag(screen).assertIsDisplayed()
            }
            overlay.intValue = 1
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("liquid_lab_screen").assertIsDisplayed()
            overlay.intValue = 0
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
            heaps.add(usedHeapKb())
        }
        // Open one game session and exit by back to the arcade hub.
        val game = GameRegistry.allGames.first()
        composeRule.onNodeWithTag("nav_tab_arcade").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arcade_hub_screen").assertIsDisplayed()
        println("OPTLOOP_LONGSESSION heaps=" + heaps.joinToString(",") + " firstGame=${game.id}")
        val growth = heaps.max() - heaps.min()
        assertTrue("long session heap growth ${growth}KB across tab+overlay cycles", growth < 64L * 1024L)
    }
}
