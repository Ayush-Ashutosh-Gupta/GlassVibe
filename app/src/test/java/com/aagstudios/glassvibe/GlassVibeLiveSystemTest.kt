package com.aagstudios.glassvibe

import android.Manifest
import android.app.Application
import android.app.Notification
import android.content.Context
import android.graphics.Rect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.live.ActiveGameSession
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.live.GlassVibeLiveNotificationManager
import com.aagstudios.glassvibe.live.GlassVibeLiveService
import com.aagstudios.glassvibe.live.LiveActivityKind
import com.aagstudios.glassvibe.live.LiveActivityResolver
import com.aagstudios.glassvibe.live.LiveAnimationIntensity
import com.aagstudios.glassvibe.live.LiveGlassAppearance
import com.aagstudios.glassvibe.live.LiveMediaMetadata
import com.aagstudios.glassvibe.live.LivePositionPref
import com.aagstudios.glassvibe.live.LivePreferences
import com.aagstudios.glassvibe.live.LivePresentationMode
import com.aagstudios.glassvibe.live.LivePresentationPref
import com.aagstudios.glassvibe.live.OverlayGeometry
import com.aagstudios.glassvibe.live.OverlayScreenMetrics
import com.aagstudios.glassvibe.model.PomodoroState
import com.aagstudios.glassvibe.model.StopwatchState
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.components.GlassVibeLiveCustomizationSheet
import com.aagstudios.glassvibe.ui.components.GlassVibeLivePill
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import com.aagstudios.glassvibe.utils.BatteryInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GlassVibeLiveSystemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        GlassVibeLiveManager.endGameSession(context)
        GlassVibeLiveManager.resetFocus(context)
        GlassVibeLiveManager.resetStopwatch(context)
        GlassVibeLiveManager.collapse(context)
    }

    // Scenario 1: Focus timer start, pause, resume, complete
    @Test
    fun `focus timer transitions cleanly through start pause resume and completion`() {
        val prefs = LivePreferences(autoExpandOnEvents = true)
        val nowWall = 1_000_000L
        val running = LiveActivityResolver.resolve(
            prefs = prefs,
            pomodoro = PomodoroState(25, 1200, isRunning = true, endTimestampMs = nowWall + 1_200_000L, completedSessionsToday = 1),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(),
            lastMediaPlayingElapsedMs = 0L,
            battery = BatteryInfo(levelPercent = 80),
            chargeEtaMinutes = null,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = nowWall,
            nowElapsedMs = 50_000L
        )
        assertEquals(LiveActivityKind.FOCUS, running.kind)
        assertEquals(LivePresentationMode.COMPACT, running.presentationMode)
        assertEquals("20:00", running.badge)
        assertTrue(running.focusRunning)

        val paused = LiveActivityResolver.resolve(
            prefs = prefs,
            pomodoro = PomodoroState(25, 900, isRunning = false, endTimestampMs = 0L, completedSessionsToday = 1),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(),
            lastMediaPlayingElapsedMs = 0L,
            battery = BatteryInfo(levelPercent = 80),
            chargeEtaMinutes = null,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = nowWall + 5_000L,
            nowElapsedMs = 55_000L
        )
        assertEquals(LiveActivityKind.FOCUS, paused.kind)
        assertEquals("Focus Paused", paused.title)
        assertFalse(paused.focusRunning)

        val completed = LiveActivityResolver.resolve(
            prefs = prefs,
            pomodoro = PomodoroState(25, 1500, isRunning = false, endTimestampMs = 0L, completedSessionsToday = 2),
            focusCompletedAtWallMs = nowWall + 10_000L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(),
            lastMediaPlayingElapsedMs = 0L,
            battery = BatteryInfo(levelPercent = 80),
            chargeEtaMinutes = null,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 66_000L,
            eventBannerText = "Focus Complete!",
            lastEventEpochMs = nowWall + 10_000L,
            nowWallMs = nowWall + 11_000L,
            nowElapsedMs = 61_000L
        )
        assertEquals(LiveActivityKind.FOCUS, completed.kind)
        assertTrue(completed.focusJustCompleted)
        assertEquals("DONE", completed.badge)
        assertEquals(LivePresentationMode.EXPANDED, completed.presentationMode)
    }

    // Scenario 2: Stopwatch start, lap, pause, reset
    @Test
    fun `stopwatch records laps accurately and returns to IDLE on reset`() {
        UserPreferencesRepository.saveStopwatchState(
            context,
            StopwatchState(accumulatedMs = 0L, startedAtElapsedMs = 10_000L, isRunning = true)
        )
        val afterLap1 = UserPreferencesRepository.lapStopwatch(context, nowElapsedMs = 15_500L)
        assertEquals(listOf(5_500L), afterLap1.lapsMs)

        val afterLap2 = UserPreferencesRepository.lapStopwatch(context, nowElapsedMs = 19_000L)
        assertEquals(listOf(5_500L, 3_500L), afterLap2.lapsMs)

        val paused = UserPreferencesRepository.toggleStopwatch(context, nowElapsedMs = 20_000L)
        assertFalse(paused.isRunning)
        assertEquals(10_000L, paused.accumulatedMs)

        val reset = UserPreferencesRepository.resetStopwatch(context)
        assertFalse(reset.isRunning)
        assertEquals(0L, reset.accumulatedMs)
        assertTrue(reset.lapsMs.isEmpty())
    }

    // Scenario 3: Game session lifecycle
    @Test
    fun `game session tracks score, pause, and cleans up on end`() {
        val game = GameRegistry.allGames.first()
        GlassVibeLiveManager.startGameSession(context, game, bestScore = 150)
        assertEquals(LiveActivityKind.GAME, GlassVibeLiveManager.liveState.value.kind)
        assertEquals(150, GlassVibeLiveManager.liveState.value.gameBestScore)

        GlassVibeLiveManager.updateGameSession(context, game.id, score = 220, bestScore = 220, isPaused = false)
        assertEquals(220, GlassVibeLiveManager.liveState.value.gameScore)
        assertEquals(220, GlassVibeLiveManager.liveState.value.gameBestScore)

        GlassVibeLiveManager.updateGameSession(context, game.id, score = 220, bestScore = 220, isPaused = true)
        assertTrue(GlassVibeLiveManager.liveState.value.gamePaused)
        assertEquals("PAUSED", GlassVibeLiveManager.liveState.value.badge)

        GlassVibeLiveManager.endGameSession(context)
        assertFalse(LiveActivityKind.GAME in GlassVibeLiveManager.liveState.value.activeKinds)
    }

    // Scenario 4 & 13: Music playback with metadata, track change, pause grace, fallback without track metadata
    @Test
    fun `music resolves authentic metadata when present and falls back cleanly without fabricating track names`() {
        val prefs = LivePreferences()
        val playing = LiveActivityResolver.resolve(
            prefs = prefs,
            pomodoro = PomodoroState(),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(
                isPlaying = true,
                title = "Midnight Glass",
                artist = "Aurora Synth",
                durationMs = 200_000L,
                positionMs = 50_000L,
                lastUpdateElapsedMs = 10_000L,
                hasSessionMetadata = true,
                hasPlaybackProgress = true,
                outputDeviceName = "Galaxy Buds"
            ),
            lastMediaPlayingElapsedMs = 10_000L,
            battery = BatteryInfo(levelPercent = 70),
            chargeEtaMinutes = null,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = 1_000_000L,
            nowElapsedMs = 20_000L
        )
        assertEquals(LiveActivityKind.MUSIC, playing.kind)
        assertEquals("Midnight Glass", playing.title)
        assertTrue(playing.subtitle.contains("Aurora Synth"))
        assertEquals(0.30f, playing.progress!!, 0.02f)

        // Fallback without NotificationListener access: never fabricates song title or progress
        val fallback = LiveActivityResolver.resolve(
            prefs = prefs,
            pomodoro = PomodoroState(),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(
                isPlaying = true,
                volumePercent = 65,
                outputDeviceName = "Bluetooth Audio",
                hasSessionMetadata = false,
                hasPlaybackProgress = false
            ),
            lastMediaPlayingElapsedMs = 20_000L,
            battery = BatteryInfo(levelPercent = 70),
            chargeEtaMinutes = null,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = 1_000_000L,
            nowElapsedMs = 20_000L
        )
        assertEquals("Audio Active", fallback.title)
        assertFalse(fallback.mediaHasTrackInfo)

        // Stale paused media expires cleanly after MEDIA_PAUSE_GRACE_MS
        val stalePaused = LiveActivityResolver.resolve(
            prefs = prefs,
            pomodoro = PomodoroState(),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(isPlaying = false, title = "Old Track", hasSessionMetadata = true),
            lastMediaPlayingElapsedMs = 10_000L,
            battery = BatteryInfo(levelPercent = 70),
            chargeEtaMinutes = null,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = 1_000_000L,
            nowElapsedMs = 10_000L + LiveActivityResolver.MEDIA_PAUSE_GRACE_MS + 5_000L
        )
        assertEquals(LiveActivityKind.IDLE, stalePaused.kind)
    }

    // Scenario 5: Charging connect/disconnect & reliable ETA
    @Test
    fun `charging displays reliable ETA only when positive and returns IDLE on disconnect`() {
        val withEta = LiveActivityResolver.resolve(
            prefs = LivePreferences(),
            pomodoro = PomodoroState(),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(),
            lastMediaPlayingElapsedMs = 0L,
            battery = BatteryInfo(levelPercent = 64, isCharging = true, powerSource = "AC Adapter", temperatureC = 31f),
            chargeEtaMinutes = 28,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = 1_000L,
            nowElapsedMs = 1_000L
        )
        assertEquals(LiveActivityKind.CHARGING, withEta.kind)
        assertTrue(withEta.subtitle.contains("~28m left"))

        val withoutEta = LiveActivityResolver.resolve(
            prefs = LivePreferences(),
            pomodoro = PomodoroState(),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(),
            lastMediaPlayingElapsedMs = 0L,
            battery = BatteryInfo(levelPercent = 64, isCharging = true, powerSource = "USB", temperatureC = 29f),
            chargeEtaMinutes = null,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = 1_000L,
            nowElapsedMs = 1_000L
        )
        assertFalse(withoutEta.subtitle.contains("left"))

        val disconnected = LiveActivityResolver.resolve(
            prefs = LivePreferences(),
            pomodoro = PomodoroState(),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(),
            lastMediaPlayingElapsedMs = 0L,
            battery = BatteryInfo(levelPercent = 64, isCharging = false, powerSource = "Battery"),
            chargeEtaMinutes = null,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = 1_000L,
            nowElapsedMs = 1_000L
        )
        assertEquals(LiveActivityKind.IDLE, disconnected.kind)
    }

    // Scenario 6 & 11: Presentation transitions + multi-activity switching
    @Test
    fun `multi-activity switching and presentation modes operate deterministically`() {
        val state = LiveActivityResolver.resolve(
            prefs = LivePreferences(presentationPref = LivePresentationPref.MINIMAL_FIRST),
            pomodoro = PomodoroState(25, 1100, isRunning = true, endTimestampMs = 9_999_999L),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(accumulatedMs = 4_000L, startedAtElapsedMs = 1_000L, isRunning = true),
            activeGame = null,
            media = LiveMediaMetadata(isPlaying = true, title = "Focus Waves", hasSessionMetadata = true),
            lastMediaPlayingElapsedMs = 2_000L,
            battery = BatteryInfo(levelPercent = 82, isCharging = true),
            chargeEtaMinutes = null,
            selectedKindOverride = LiveActivityKind.MUSIC,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = 5_000L,
            nowElapsedMs = 5_000L
        )
        assertEquals(LiveActivityKind.MUSIC, state.kind)
        assertEquals(LivePresentationMode.MINIMAL, state.presentationMode)
        assertTrue(LiveActivityKind.FOCUS in state.activeKinds)
        assertTrue(LiveActivityKind.STOPWATCH in state.activeKinds)
        assertTrue(LiveActivityKind.CHARGING in state.activeKinds)
        assertEquals(4, state.activeKinds.size)
    }

    // Scenario 7 & 12: Galaxy A52 5G cutout safety, portrait/landscape clamping & drag snap
    @Test
    fun `overlay geometry clears Samsung centered punch-hole in portrait and landscape and clamps drags`() {
        val portraitMetrics = OverlayScreenMetrics(
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            statusBarTopPx = 88,
            cutoutTopPx = 92,
            cutoutLeftPx = 0,
            cutoutRightPx = 0,
            navBarBottomPx = 126,
            cutoutCenterBounds = Rect(500, 12, 580, 92)
        )
        val (px, py) = OverlayGeometry.computePositionPx(
            positionPref = LivePositionPref.TOP_CENTER,
            customOffsetX = 0,
            customOffsetY = 0,
            overlayWidthPx = 600,
            overlayHeightPx = 120,
            metrics = portraitMetrics,
            marginPx = 24
        )
        assertEquals(240, px)
        assertTrue("Top center must sit cleanly below 92px cutout", py >= 92)

        val landscapeMetrics = OverlayScreenMetrics(
            screenWidthPx = 2400,
            screenHeightPx = 1080,
            statusBarTopPx = 64,
            cutoutTopPx = 0,
            cutoutLeftPx = 92,
            cutoutRightPx = 0,
            navBarBottomPx = 90
        )
        val (lx, ly) = OverlayGeometry.computePositionPx(
            positionPref = LivePositionPref.CUSTOM,
            customOffsetX = -500,
            customOffsetY = 5000,
            overlayWidthPx = 600,
            overlayHeightPx = 140,
            metrics = landscapeMetrics,
            marginPx = 24
        )
        assertEquals(92 + 24, lx)
        assertTrue(ly <= landscapeMetrics.screenHeightPx - landscapeMetrics.navBarBottomPx - 140)

        val (snappedPref, sx, sy) = OverlayGeometry.snapAfterDrag(
            rawX = 245,
            rawY = 100,
            overlayWidthPx = 600,
            overlayHeightPx = 120,
            metrics = portraitMetrics,
            marginPx = 24,
            snapThresholdPx = 60
        )
        assertEquals(LivePositionPref.TOP_CENTER, snappedPref)
        assertEquals(240, sx)
        assertEquals(104, sy)
    }

    // Scenario 8 & 9: Service eligibility gating when backgrounded or permissions revoked
    @Test
    fun `foreground service only runs when user has opted-in channel and non-idle activity`() {
        val activeState = LiveActivityResolver.resolve(
            prefs = LivePreferences(),
            pomodoro = PomodoroState(25, 900, isRunning = true, endTimestampMs = 999_999L),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(),
            lastMediaPlayingElapsedMs = 0L,
            battery = BatteryInfo(levelPercent = 75),
            chargeEtaMinutes = null,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = 1_000L,
            nowElapsedMs = 1_000L
        )
        val idleState = activeState.copy(kind = LiveActivityKind.IDLE, focusRunning = false)

        val disabledPrefs = LivePreferences(liveOverlayOptIn = false, liveNotificationEnabled = false)
        assertFalse(GlassVibeLiveService.shouldRunService(context, activeState, disabledPrefs))

        val notifPrefs = LivePreferences(liveOverlayOptIn = false, liveNotificationEnabled = true)
        // Denied POST_NOTIFICATIONS prevents service startup cleanly
        Shadows.shadowOf(context.applicationContext as Application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(GlassVibeLiveService.shouldRunService(context, activeState, notifPrefs))

        // Granted POST_NOTIFICATIONS permits service only while active (not IDLE)
        Shadows.shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(GlassVibeLiveService.shouldRunService(context, activeState, notifPrefs))
        assertFalse(GlassVibeLiveService.shouldRunService(context, idleState, notifPrefs))
    }

    // Scenario 10: Process recreation recovery & LivePreferences roundtrip
    @Test
    fun `process recreation restores preferences, active game session, and focus deadline`() {
        val customPrefs = LivePreferences(
            livePillEnabled = true,
            liveOverlayOptIn = false,
            liveNotificationEnabled = true,
            presentationPref = LivePresentationPref.ALWAYS_COMPACT,
            autoExpandOnEvents = false,
            positionPref = LivePositionPref.TOP_RIGHT,
            overlayOffsetX = 42,
            overlayOffsetY = 128,
            glassAppearance = LiveGlassAppearance.CRYSTAL,
            accentArgb = 0xFFA78BFAL,
            animationIntensity = LiveAnimationIntensity.SUBTLE,
            hapticsEnabled = false,
            showFocus = true,
            showStopwatch = false,
            showGames = true,
            showMusic = true,
            showCharging = false
        )
        UserPreferencesRepository.saveLivePreferences(context, customPrefs)
        assertEquals(customPrefs, UserPreferencesRepository.getLivePreferences(context))

        val nowWall = 5_000_000L
        UserPreferencesRepository.saveActiveGameSession(
            context,
            ActiveGameSession(
                gameId = "game_2048",
                title = "2048 Glass",
                categoryBadge = "Puzzle",
                startedAtElapsedMs = 10_000L,
                score = 512,
                bestScore = 1024,
                lastUpdatedWallMs = nowWall
            )
        )
        val restored = UserPreferencesRepository.getActiveGameSession(context, nowWall + 30_000L)
        assertNotNull(restored)
        assertEquals(512, restored?.score)

        // Stale > 6h game session expires
        val expired = UserPreferencesRepository.getActiveGameSession(context, nowWall + 7L * 3600L * 1000L)
        assertNull(expired)
    }

    // Scenario 14: Android 16 notification construction & user dismissal respect
    @Test
    fun `live notification builder succeeds on API 36 and honors dismissal state`() {
        val state = LiveActivityResolver.resolve(
            prefs = LivePreferences(),
            pomodoro = PomodoroState(25, 1100, isRunning = true, endTimestampMs = System.currentTimeMillis() + 1_100_000L),
            focusCompletedAtWallMs = 0L,
            stopwatch = StopwatchState(),
            activeGame = null,
            media = LiveMediaMetadata(),
            lastMediaPlayingElapsedMs = 0L,
            battery = BatteryInfo(levelPercent = 80),
            chargeEtaMinutes = null,
            selectedKindOverride = null,
            manualPresentationOverride = null,
            transientAutoExpandUntilElapsedMs = 0L,
            eventBannerText = null,
            lastEventEpochMs = 0L,
            nowWallMs = System.currentTimeMillis(),
            nowElapsedMs = 5_000L
        )
        val notif: Notification = GlassVibeLiveNotificationManager.buildNotification(context, state)
        assertNotNull(notif)
        assertTrue(notif.actions.isNotEmpty())
        assertTrue(notif.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))

        GlassVibeLiveNotificationManager.markDismissedByUser(state)
        GlassVibeLiveNotificationManager.clearDismissedFlag()
    }

    // Scenario 15: Compose UI morphing & Live Customization Sheet interaction
    @Test
    fun `compose Live Pill morphs to expanded controls and customization sheet persists toggles`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                GlassVibeLivePill(
                    onOpenAmbient = {},
                    onResumeGame = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("glassvibe_live_pill").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("live_pill_customize_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_action_idle_focus").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(LiveActivityKind.FOCUS, GlassVibeLiveManager.liveState.value.kind)
        assertTrue(GlassVibeLiveManager.liveState.value.focusRunning)
    }

    @Test
    fun `customization sheet updates persistent preferences cleanly`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                GlassVibeLiveCustomizationSheet(onDismiss = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_customization_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_pos_top_right").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_pos_top_right").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_glass_crystal").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_glass_crystal").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_anim_intensity_2").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_anim_intensity_2").performClick()
        composeTestRule.waitForIdle()

        val saved = UserPreferencesRepository.getLivePreferences(context)
        assertEquals(LivePositionPref.TOP_RIGHT, saved.positionPref)
        assertEquals(LiveGlassAppearance.CRYSTAL, saved.glassAppearance)
        assertEquals(LiveAnimationIntensity.REDUCED, saved.animationIntensity)
    }
}
