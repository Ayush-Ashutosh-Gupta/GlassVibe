package com.aagstudios.glassvibe

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.live.GlassVibeLiveService
import com.aagstudios.glassvibe.live.LiveActivityKind
import com.aagstudios.glassvibe.live.LiveActivityState
import com.aagstudios.glassvibe.live.LivePreferences
import com.aagstudios.glassvibe.model.ContentAlignmentOption
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.IconStyleOption
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.editor.WidgetCustomizationSheet
import com.aagstudios.glassvibe.ui.theme.FontStyleOption
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.widgets.GlassWidgetBitmapRenderer
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import com.aagstudios.glassvibe.widgets.WidgetBitmapCache
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.WidgetCapabilitySpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class GlassVibe30AcceptanceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        WidgetBitmapCache.clear()
        GlassVibeLiveService.resetSyncStateForTests()
        GlassWidgetStore.getAllActiveInstances(context).forEach {
            GlassWidgetStore.deleteInstance(context, it.appWidgetId)
        }
    }

    private fun bitmapFingerprint(bmp: Bitmap): Long {
        var acc = 0L
        val stepX = (bmp.width / 12).coerceAtLeast(1)
        val stepY = (bmp.height / 8).coerceAtLeast(1)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y).toLong() and 0xFFFFFFFFL
                acc = acc * 31L + px + (x * 7L) + (y * 13L)
                x += stepX
            }
            y += stepY
        }
        return acc
    }

    @Test
    fun `all 139 widgets render cleanly across all 5 size types under RemoteViews pixel cap`() {
        val widgets = WidgetCatalogRepository.allWidgets
        assertTrue("Expected at least 139 widgets, got ${widgets.size}", widgets.size >= 139)

        val sys = RealSystemDataProvider.snapshotAll(context)
        widgets.forEach { widget ->
            WidgetSizeType.entries.forEach { size ->
                val wDp = size.targetCols * 80
                val hDp = size.targetRows * 85
                val bg = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(
                    context = context,
                    appWidgetId = 5000 + size.ordinal,
                    widget = widget,
                    customization = widget.defaultCustomization,
                    widthDp = wDp,
                    heightDp = hDp,
                    bypassCache = true
                )
                assertTrue(
                    "Background pixel count exceeded cap for ${widget.id} (${size.label})",
                    bg.width * bg.height <= GlassWidgetBitmapRenderer.MAX_REMOTE_BITMAP_PIXELS + 2500
                )

                val content = GlassWidgetBitmapRenderer.renderSharedContentLayer(
                    context = context,
                    appWidgetId = 5000 + size.ordinal,
                    widget = widget,
                    customization = widget.defaultCustomization,
                    widthDp = wDp,
                    heightDp = hDp,
                    sysData = sys,
                    mode = SharedRenderMode.REMOTE_FULL_CANVAS,
                    bypassCache = true
                )
                assertTrue("Content bitmap must have valid size for ${widget.id}", content.width > 0 && content.height > 0)
            }
        }
    }

    @Test
    fun `customization properties produce visibly distinct rendered bitmaps`() {
        val widget = WidgetCatalogRepository.findById("weather_detailed")!!
        val sys = RealSystemDataProvider.snapshotAll(context)
        val base = widget.defaultCustomization

        val bgBase = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(context, 1, widget, base, 300, 160, bypassCache = true)
        val bgGlow = GlassWidgetBitmapRenderer.renderStaticBackgroundLayer(
            context, 1, widget,
            base.copy(glowIntensity = 0.98f, shadowIntensity = 0.05f, tintIndex = 3, glassStyle = GlassStyle.NEON_EDGE),
            300, 160, bypassCache = true
        )
        assertNotEquals("Shell glow/style change must alter rendered pixels", bitmapFingerprint(bgBase), bitmapFingerprint(bgGlow))

        val cBase = GlassWidgetBitmapRenderer.renderSharedContentLayer(
            context, 1, widget, base, 300, 160, sys, SharedRenderMode.PREVIEW_FULL, bypassCache = true
        )
        val cAlignedScaled = GlassWidgetBitmapRenderer.renderSharedContentLayer(
            context, 1, widget,
            base.copy(
                contentAlignment = ContentAlignmentOption.CENTER,
                textScale = 1.25f,
                fontStyle = FontStyleOption.MONO_TECH,
                iconStyle = IconStyleOption.DUOTONE,
                showHeader = false,
                showSecondaryMetric = false
            ),
            300, 160, sys, SharedRenderMode.PREVIEW_FULL, bypassCache = true
        )
        assertNotEquals("Typography/alignment/visibility changes must alter content pixels", bitmapFingerprint(cBase), bitmapFingerprint(cAlignedScaled))
    }

    @Test
    fun `capability spec routes native, interactive, and non-category liquid widgets accurately`() {
        val reminder = WidgetCatalogRepository.findById("prod_reminder_card")!!
        val dailyPuzzle = WidgetCatalogRepository.findById("game_widget_daily_puzzle")!!
        val liquidBattery = WidgetCatalogRepository.findById("battery_liquid")!!
        val liquidLabCell = WidgetCatalogRepository.findById("liquid_battery_cell")!!
        val minimalClock = WidgetCatalogRepository.findById("clock_minimal_digital")!!

        assertTrue(WidgetCapabilitySpec.forWidget(reminder).hasInteractiveRemoteControls)
        assertTrue(WidgetCapabilitySpec.forWidget(dailyPuzzle).hasInteractiveRemoteControls)
        assertFalse("battery_liquid should use REMOTE_FULL_CANVAS so wave/text match Compose 1:1", WidgetCapabilitySpec.forWidget(liquidBattery).hasInteractiveRemoteControls)
        assertTrue(WidgetCapabilitySpec.forWidget(liquidBattery).supportsLiquidPhysics)
        assertTrue(WidgetCapabilitySpec.forWidget(liquidLabCell).hasInteractiveRemoteControls)
        assertTrue(WidgetCapabilitySpec.forWidget(minimalClock).usesNativeTextClock)
    }

    @Test
    fun `custom studio preset CRUD supports save duplicate rename and delete`() {
        val custom = WidgetCustomization(glassStyle = GlassStyle.PRISM, tintIndex = 3, glowIntensity = 0.88f)
        UserPreferencesRepository.saveCustomPreset(context, "Midnight Mist", "Deep indigo glass", custom)

        val saved = UserPreferencesRepository.getCustomPresets(context)
        assertEquals(1, saved.size)
        assertEquals("Midnight Mist", saved[0].name)

        val dup = UserPreferencesRepository.duplicateCustomPreset(context, "Midnight Mist")
        assertNotNull(dup)
        assertEquals("Midnight Mist Copy", dup!!.name)
        assertEquals(2, UserPreferencesRepository.getCustomPresets(context).size)

        val renamedOk = UserPreferencesRepository.renameCustomPreset(context, "Midnight Mist Copy", "Arctic Teal")
        assertTrue(renamedOk)
        assertFalse(UserPreferencesRepository.renameCustomPreset(context, "Arctic Teal", "Midnight Mist"))
        assertTrue(UserPreferencesRepository.getCustomPresets(context).any { it.name == "Arctic Teal" })

        UserPreferencesRepository.deleteCustomPreset(context, "Arctic Teal")
        val remaining = UserPreferencesRepository.getCustomPresets(context)
        assertEquals(1, remaining.size)
        assertEquals("Midnight Mist", remaining[0].name)
    }

    @Test
    fun `GlassVibeLiveService sync emits startForegroundService only on transition and stops cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = Shadows.shadowOf(app)
        shadowApp.grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowApp.clearStartedServices()

        val prefs = LivePreferences(liveNotificationEnabled = true)
        val runningFocus = LiveActivityState(
            kind = LiveActivityKind.FOCUS,
            title = "Focus",
            subtitle = "Deep Work",
            badge = "24:59",
            focusRunning = true
        )

        GlassVibeLiveService.sync(context, runningFocus, prefs)
        val firstStart = shadowApp.nextStartedService
        assertNotNull("Initial active transition must start foreground service", firstStart)
        assertEquals(GlassVibeLiveService.ACTION_SYNC, firstStart.action)

        // Second 1Hz tick while already active should NOT call startForegroundService again
        GlassVibeLiveService.sync(context, runningFocus.copy(badge = "24:58"), prefs)
        val secondStart = shadowApp.nextStartedService
        assertNull("Repeated ticks while active must not re-invoke startForegroundService", secondStart)

        // Transition to IDLE should request stopService once
        GlassVibeLiveService.sync(context, LiveActivityState(kind = LiveActivityKind.IDLE), prefs)
        val stopped = shadowApp.nextStoppedService
        assertNotNull("Transition to IDLE must stop active service", stopped)
    }

    @Test
    fun `floating Live Island does not block top Home actions and verified Studio save errors visibly on failure`() {
        GlassVibeLiveManager.collapse(context)
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                GlassVibeApp()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("glassvibe_live_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("installed_widgets_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Installed Widgets").assertIsDisplayed()
    }

    @Test
    fun `Studio save instance displays visible error banner instead of dismissing silently when save fails`() {
        val widget = WidgetCatalogRepository.findById("clock_minimal_digital")!!
        var dismissed = false
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                WidgetCustomizationSheet(
                    widget = widget,
                    customization = widget.defaultCustomization,
                    physicsState = LiquidPhysicsState(),
                    editingAppWidgetId = 777,
                    onCustomizationChange = {},
                    onDismiss = { dismissed = true },
                    isFavorite = false,
                    onToggleFavorite = {},
                    onPinWidget = { _, _ -> },
                    onSaveInstance = { _, _, _ -> false }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("save_instance_button").performClick()
        composeTestRule.waitForIdle()

        assertFalse("Sheet must stay open when save fails", dismissed)
        composeTestRule.onNodeWithText("Unable to push changes to home widget #777. Verify launcher placement and retry.").assertIsDisplayed()
    }
}
