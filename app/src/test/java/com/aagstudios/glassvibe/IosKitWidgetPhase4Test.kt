package com.aagstudios.glassvibe

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.model.CountdownTimerState
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.model.PomodoroState
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.StopwatchState
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.utils.MediaStatusInfo
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.IosWidgetUpdateScheduler
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import com.aagstudios.glassvibe.widgets.shared.ios.IosKit
import com.aagstudios.glassvibe.widgets.shared.ios.IosMediaWidgets
import com.aagstudios.glassvibe.widgets.shared.ios.IosTimeWidgets
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetDrawer
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting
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
import java.util.Calendar

/**
 * Phase 4 proof for the media, music, timer, stopwatch and focus widgets:
 * routing and catalog coverage, every-size rendering in light and dark themes with
 * missing, rich and edge data, credit band, refresh cadence, trigger boundaries and fallbacks.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class IosKitWidgetPhase4Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("glassvibe_game_progress", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private val expectedMedia = listOf(
        "music_now_playing", "music_album_art", "music_controls", "music_minimal",
        "music_large", "music_visualizer", "music_cassette", "music_audio_output",
        "music_playlist_shortcut"
    )
    private val expectedMusic = expectedMedia + "music_app_launch"
    private val expectedTimer = listOf("timer_ring", "timer_digits")
    private val expectedStopwatch = listOf("stopwatch_digits")
    private val expectedFocus = listOf("prod_focus_timer", "focus_session", "prod_pomodoro")
    private val phase4 = expectedMusic + expectedTimer + expectedStopwatch + expectedFocus

    @Test
    fun routingCoversEveryPhase4WidgetAndForcesFullCanvas() {
        assertEquals(expectedMedia.toSet(), IosWidgetRouting.MEDIA_IDS)
        assertEquals(expectedMusic.toSet(), IosWidgetRouting.MUSIC_IDS)
        assertEquals(expectedTimer.toSet(), IosWidgetRouting.TIMER_IDS)
        assertEquals(expectedStopwatch.toSet(), IosWidgetRouting.STOPWATCH_IDS)
        assertEquals(expectedFocus.toSet(), IosWidgetRouting.FOCUS_IDS)
        assertEquals(139, IosWidgetRouting.ALL_IDS.size)
        assertTrue(IosWidgetRouting.ALL_IDS.containsAll(phase4))

        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        for (id in phase4) {
            val widget = widgetById[id]
            assertTrue("$id missing from catalog", widget != null)
            val expectedCategory = when (id) {
                in expectedMusic -> WidgetCategory.MUSIC
                in expectedTimer + expectedStopwatch -> WidgetCategory.CLOCKS
                else -> WidgetCategory.CALENDAR
            }
            assertEquals("$id category", expectedCategory, widget!!.category)
            assertTrue("$id must be a kit widget", IosWidgetRouting.isKitWidget(id))
            assertTrue("$id must force full canvas", IosWidgetRouting.forceFullCanvas(id))
        }
        for (id in expectedMusic) assertTrue("$id must be music", IosWidgetRouting.isMusic(id))
        for (id in expectedTimer + expectedStopwatch + expectedFocus) assertFalse("$id must not be music", IosWidgetRouting.isMusic(id))
        for (id in expectedMedia) {
            assertTrue(IosWidgetRouting.isMedia(id))
            assertFalse(IosWidgetRouting.isTimer(id))
            assertFalse(IosWidgetRouting.isStopwatch(id))
            assertFalse(IosWidgetRouting.isFocus(id))
        }
        assertTrue(IosWidgetRouting.isMusic("music_app_launch"))
        assertFalse(IosWidgetRouting.isMedia("music_app_launch"))
        for (id in expectedTimer) {
            assertTrue(IosWidgetRouting.isTimer(id))
            assertFalse(IosWidgetRouting.isKitWidget("$id-missing"))
            assertEquals(WidgetCategory.CLOCKS, widgetById.getValue(id).category)
            assertEquals(WidgetSizeType.SMALL_2x2, widgetById.getValue("timer_ring").sizeType)
            assertEquals(WidgetSizeType.WIDE_4x1, widgetById.getValue("timer_digits").sizeType)
        }
        for (id in expectedStopwatch) {
            assertTrue(IosWidgetRouting.isStopwatch(id))
            assertEquals(WidgetCategory.CLOCKS, widgetById.getValue(id).category)
            assertEquals(WidgetSizeType.WIDE_4x1, widgetById.getValue(id).sizeType)
        }
        for (id in expectedFocus) {
            assertTrue(IosWidgetRouting.isFocus(id))
            assertEquals(WidgetCategory.CALENDAR, widgetById.getValue(id).category)
        }
        assertEquals(WidgetSizeType.SMALL_2x2, widgetById.getValue("focus_session").sizeType)
        assertEquals(WidgetCategory.MUSIC, widgetById.getValue("music_app_launch").category)
        assertEquals(WidgetSizeType.SMALL_2x2, widgetById.getValue("music_app_launch").sizeType)

        assertFalse(IosWidgetRouting.isTimer("clock_glass"))
        assertFalse(IosWidgetRouting.isStopwatch("clock_minimal_digital"))
        assertTrue(IosWidgetRouting.isFocus("prod_pomodoro"))
    }

    @Test
    fun overlayControlsOnlyOnWidgetsWithRealButtons() {
        val expected = setOf(
            "music_now_playing", "music_controls", "music_large",
            "timer_ring", "timer_digits", "stopwatch_digits",
            "focus_session", "prod_focus_timer"
        )
        for (id in phase4) {
            assertEquals("$id overlay", id in expected, IosWidgetDrawer.hasOverlayControls(id))
        }
        for (id in listOf("music_minimal", "music_album_art", "music_visualizer", "music_app_launch", "clock_glass")) {
            assertFalse("$id must not have overlay buttons", IosWidgetDrawer.hasOverlayControls(id))
        }
    }

    @Test
    fun everyPhase4WidgetRendersAtDeclaredSizeInLightAndDarkWithAndWithoutData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val empty = RealSystemDataState()
        val rich = RichData.build()
        for (id in phase4) {
            val widget = requireNotNull(widgetById[id]) { "Catalog missing $id" }
            val (w, h) = renderSize(widget.sizeType)
            for (dark in listOf(false, true)) {
                val customization = WidgetCustomization(isDarkGlass = dark)
                assertTrue(
                    "$id no pixels with empty data (dark=$dark)",
                    bitmapHasVisiblePixels(render(widget, w, h, customization, empty))
                )
                assertTrue(
                    "$id no pixels with rich data (dark=$dark)",
                    bitmapHasVisiblePixels(render(widget, w, h, customization, rich))
                )
            }
        }
    }

    @Test
    fun everyPhase4WidgetNeverCrashesAtAllSizesWithAnyData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val nowElapsed = SystemClock.elapsedRealtime()
        val edge = RealSystemDataState(
            media = MediaStatusInfo(
                isMusicActive = true,
                volumePercent = 500,
                outputDeviceName = "   ",
                isPlaying = true,
                title = "   ",
                artist = "",
                album = "x",
                packageName = "",
                albumArt = null,
                durationMs = 0L,
                positionMs = -500L,
                playbackSpeed = 0f,
                lastUpdateElapsedMs = -10L,
                hasSessionMetadata = true,
                hasPlaybackProgress = true
            ),
            timer = CountdownTimerState(
                durationMinutes = 0,
                remainingSeconds = -50,
                isRunning = true,
                endTimestampMs = -1L,
                isFinished = true
            ),
            stopwatch = StopwatchState(
                accumulatedMs = -100L,
                startedAtElapsedMs = -5L,
                isRunning = true,
                lapsMs = listOf(-1L, 0L)
            ),
            productivity = ProductivitySnapshot(
                pomodoro = PomodoroState(
                    durationMinutes = 0,
                    remainingSeconds = -5,
                    isRunning = true,
                    endTimestampMs = -1L,
                    completedSessionsToday = -2
                ),
                shortcuts = emptyList()
            )
        )
        val longEdge = edge.copy(
            media = edge.media.copy(
                title = "An extremely long track title that keeps playing far beyond any widget width available on any home screen size",
                artist = "An extremely long artist name that should be truncated cleanly and never crash the renderer",
                volumePercent = -40,
                durationMs = 1L,
                positionMs = Long.MAX_VALUE,
                playbackSpeed = 10f,
                lastUpdateElapsedMs = nowElapsed
            ),
            timer = CountdownTimerState(
                durationMinutes = 180,
                remainingSeconds = 100_000,
                isRunning = true,
                endTimestampMs = Long.MAX_VALUE,
                isFinished = false
            ),
            stopwatch = StopwatchState(
                accumulatedMs = 999_999_999L,
                startedAtElapsedMs = nowElapsed - 10_000L,
                isRunning = true,
                lapsMs = List(40) { it * 1000L }
            ),
            productivity = ProductivitySnapshot(
                pomodoro = PomodoroState(
                    durationMinutes = 180,
                    remainingSeconds = 999_999,
                    isRunning = true,
                    endTimestampMs = Long.MAX_VALUE,
                    completedSessionsToday = 999
                ),
                shortcuts = listOf(InstalledAppShortcut("", ""))
            )
        )
        val datasets = listOf(RealSystemDataState(), RichData.build(), edge, longEdge)
        for (id in phase4) {
            val widget = requireNotNull(widgetById[id])
            for (size in WidgetSizeType.entries) {
                val (w, h) = renderSize(size)
                for (data in datasets) {
                    for (dark in listOf(false, true)) {
                        val bitmap = render(widget, w, h, WidgetCustomization(isDarkGlass = dark), data)
                        if (size == widget.sizeType) {
                            assertTrue("$id at $size produced no pixels", bitmapHasVisiblePixels(bitmap))
                        }
                    }
                }
            }
        }
    }

    @Test
    fun creditMatchesStudioTextAndEveryPhase4RenderCarriesCreditBandPixels() {
        assertEquals("AAG Studios - AAG AI Maniac Builder", IosKit.CREDIT_TEXT)
        val tokens = WidgetVisualTokens.resolve(context, WidgetCustomization())
        val w = 320
        val h = 320
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        IosKit.drawCredit(Canvas(bitmap), w.toFloat(), h.toFloat(), tokens)
        var painted = 0
        for (y in h - 34 until h) {
            for (x in 0 until w) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 0) painted++
            }
        }
        assertTrue("Credit text drew no pixels", painted > 20)

        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val rich = RichData.build()
        for (id in phase4) {
            val widget = requireNotNull(widgetById[id])
            val (rw, rh) = renderSize(widget.sizeType)
            val rendered = render(widget, rw, rh, WidgetCustomization(isDarkGlass = true), rich)
            var band = 0
            for (y in rh - 26 until rh) {
                for (x in 0 until rw) {
                    if (Color.alpha(rendered.getPixel(x, y)) > 0) band++
                }
            }
            assertTrue("$id missing credit band pixels", band > 20)
        }
    }

    @Test
    fun cadencePolicyMatchesPhase4PlanAndTicksLiveState() {
        for (id in phase4) {
            assertEquals("$id base cadence", IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor(id))
            assertEquals("$id idle cadence", IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor(context, id))
        }
        assertNull(IosWidgetUpdateScheduler.cadenceFor("unknown_widget"))

        // Running timer ticks each second, stopped timer returns to minute boundary.
        val nowWall = System.currentTimeMillis()
        UserPreferencesRepository.saveTimerState(
            context,
            CountdownTimerState(durationMinutes = 5, remainingSeconds = 120, isRunning = true, endTimestampMs = nowWall + 120_000L)
        )
        assertEquals(IosWidgetUpdateScheduler.Cadence.SECONDS_1, IosWidgetUpdateScheduler.cadenceFor(context, "timer_ring"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.SECONDS_1, IosWidgetUpdateScheduler.cadenceFor(context, "timer_digits"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor(context, "stopwatch_digits"))
        UserPreferencesRepository.resetTimer(context)
        assertEquals(IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor(context, "timer_ring"))

        // Running stopwatch ticks each second.
        UserPreferencesRepository.saveStopwatchState(
            context,
            StopwatchState(accumulatedMs = 5_000L, startedAtElapsedMs = SystemClock.elapsedRealtime(), isRunning = true)
        )
        assertEquals(IosWidgetUpdateScheduler.Cadence.SECONDS_1, IosWidgetUpdateScheduler.cadenceFor(context, "stopwatch_digits"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor(context, "timer_ring"))
        UserPreferencesRepository.resetStopwatch(context)
        assertEquals(IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor(context, "stopwatch_digits"))

        // Running focus session ticks each second.
        UserPreferencesRepository.savePomodoroState(
            context,
            PomodoroState(durationMinutes = 25, remainingSeconds = 900, isRunning = true, endTimestampMs = nowWall + 900_000L)
        )
        assertEquals(IosWidgetUpdateScheduler.Cadence.SECONDS_1, IosWidgetUpdateScheduler.cadenceFor(context, "focus_session"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.SECONDS_1, IosWidgetUpdateScheduler.cadenceFor(context, "prod_focus_timer"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor(context, "music_now_playing"))
        UserPreferencesRepository.resetPomodoro(context)
        assertEquals(IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor(context, "focus_session"))
    }

    @Test
    fun triggerBoundariesStayInsideCadenceBounds() {
        val now = 1_800_000_123_000L
        assertEquals(now + 1_000L, IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.SECONDS_1, now))
        val minute = IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.MINUTE, now)
        assertTrue(minute > now)
        assertTrue(minute - now <= 60_000L)
        val at = Calendar.getInstance().apply { timeInMillis = minute }
        assertEquals(0, at.get(Calendar.SECOND))
        assertEquals(0, at.get(Calendar.MILLISECOND))
        // Exactly on a minute boundary still moves to the next minute.
        val exact = 1_800_000_000_000L
        assertEquals(exact + 60_000L, IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.MINUTE, exact))
    }

    @Test
    fun mediaHelpersNeverFakeProgressOrTrackNames() {
        val empty = MediaStatusInfo()
        assertFalse(IosMediaWidgets.hasSession(empty))
        assertEquals("Nothing playing", IosMediaWidgets.trackTitle(empty))
        assertEquals("Open music to start", IosMediaWidgets.trackArtist(empty))
        assertEquals("NO SESSION", IosMediaWidgets.stateLabel(empty))
        assertEquals("No session", IosMediaWidgets.timeLabel(empty, 5_000L))
        assertNull(IosMediaWidgets.progressFraction(empty, 5_000L))
        assertEquals(0.5f, IosMediaWidgets.volumeFraction(MediaStatusInfo()), 0.0001f)
        assertEquals(1f, IosMediaWidgets.volumeFraction(MediaStatusInfo(volumePercent = 100)), 0.0001f)
        assertEquals(0f, IosMediaWidgets.volumeFraction(MediaStatusInfo(volumePercent = 0)), 0.0001f)
        assertEquals(0.5f, IosMediaWidgets.volumeFraction(MediaStatusInfo(volumePercent = -10)), 0.0001f)
        assertEquals(0.5f, IosMediaWidgets.volumeFraction(MediaStatusInfo(volumePercent = 500)), 0.0001f)

        val playing = MediaStatusInfo(
            isPlaying = true,
            title = "  Glass Waves  ",
            artist = "",
            album = "Night Mix",
            durationMs = 240_000L,
            positionMs = 60_000L,
            playbackSpeed = 1f,
            lastUpdateElapsedMs = 1_000L,
            hasSessionMetadata = true,
            hasPlaybackProgress = true
        )
        assertEquals("Glass Waves", IosMediaWidgets.trackTitle(playing))
        assertEquals("Night Mix", IosMediaWidgets.trackArtist(playing))
        assertEquals("PLAYING", IosMediaWidgets.stateLabel(playing))
        assertEquals("PAUSED", IosMediaWidgets.stateLabel(playing.copy(isPlaying = false)))
        // Position moves forward while playing and clamps at duration.
        assertEquals(60_000L, IosMediaWidgets.livePositionMs(playing, 1_000L))
        assertEquals(65_000L, IosMediaWidgets.livePositionMs(playing, 6_000L))
        assertEquals(240_000L, IosMediaWidgets.livePositionMs(playing, 999_000L))
        // Base position never moves backwards when time going backwards.
        assertEquals(60_000L, IosMediaWidgets.livePositionMs(playing, 0L))
        assertEquals(0.25f, IosMediaWidgets.progressFraction(playing, 1_000L)!!, 0.0001f)
        assertEquals("1:00 / 4:00", IosMediaWidgets.timeLabel(playing, 1_000L))
        // Paused track never extrapolates.
        val paused = playing.copy(isPlaying = false)
        assertEquals(60_000L, IosMediaWidgets.livePositionMs(paused, 60_000L))
        assertEquals(0.25f, IosMediaWidgets.progressFraction(paused, 60_000L)!!, 0.0001f)
        // Unknown duration and missing timestamp mean no fake progress.
        val unknown = playing.copy(durationMs = 0L)
        assertNull(IosMediaWidgets.progressFraction(unknown, 6_000L))
        assertEquals(60_000L, IosMediaWidgets.livePositionMs(unknown, 6_000L))
        assertEquals("1:00", IosMediaWidgets.timeLabel(unknown, 6_000L))
        val noStamp = playing.copy(lastUpdateElapsedMs = 0L)
        assertEquals(60_000L, IosMediaWidgets.livePositionMs(noStamp, 60_000L))
        // Speed above 1 is honored.
        assertEquals(82_000L, IosMediaWidgets.livePositionMs(playing.copy(playbackSpeed = 2f), 12_000L))
        assertEquals("1:00", IosMediaWidgets.formatMillis(60_000L))
        assertEquals("0:00", IosMediaWidgets.formatMillis(-50L))
        assertEquals("1:01:05", IosMediaWidgets.formatMillis(3_665_000L))

        // App launch label falls back to "Music" and accepts a matching installed app.
        assertEquals("Music", IosMediaWidgets.launchAppLabel(RealSystemDataState()))
        assertEquals(
            "Glass Music",
            IosMediaWidgets.launchAppLabel(
                RealSystemDataState(
                    productivity = ProductivitySnapshot(
                        shortcuts = listOf(InstalledAppShortcut("com.example.glassmusic", "Glass Music"))
                    )
                )
            )
        )
    }

    @Test
    fun timerStopwatchAndFocusHelpersTickFromRealState() {
        assertEquals("00:00", IosTimeWidgets.formatCountdown(-20))
        assertEquals("00:00", IosTimeWidgets.formatCountdown(0))
        assertEquals("00:59", IosTimeWidgets.formatCountdown(59))
        assertEquals("01:00", IosTimeWidgets.formatCountdown(60))
        assertEquals("90:05", IosTimeWidgets.formatCountdown(5_405))
        assertEquals("00:00", IosTimeWidgets.formatStopwatch(-100L))
        assertEquals("00:00", IosTimeWidgets.formatStopwatch(999L))
        assertEquals("00:01", IosTimeWidgets.formatStopwatch(1_000L))
        assertEquals("59:59", IosTimeWidgets.formatStopwatch(3_599_000L))
        assertEquals("1:00:00", IosTimeWidgets.formatStopwatch(3_600_000L))
        assertEquals("1:01:01", IosTimeWidgets.formatStopwatch(3_661_000L))

        // Timer: ready, running, paused, finished.
        val ready = CountdownTimerState(durationMinutes = 5, remainingSeconds = 300)
        assertEquals("READY", IosTimeWidgets.timerStateLabel(ready))
        assertEquals(300, IosTimeWidgets.timerRemainingSeconds(ready))
        assertEquals(1f, IosTimeWidgets.timerFraction(ready), 0.0001f)
        val running = ready.copy(remainingSeconds = 120, isRunning = true)
        assertEquals("RUNNING", IosTimeWidgets.timerStateLabel(running))
        assertEquals(120, IosTimeWidgets.timerRemainingSeconds(running))
        assertEquals(0.4f, IosTimeWidgets.timerFraction(running), 0.0001f)
        val paused = ready.copy(remainingSeconds = 60)
        assertEquals("PAUSED", IosTimeWidgets.timerStateLabel(paused))
        assertEquals(0.2f, IosTimeWidgets.timerFraction(paused), 0.0001f)
        val finished = ready.copy(remainingSeconds = 0, isFinished = true)
        assertEquals("FINISHED", IosTimeWidgets.timerStateLabel(finished))
        assertEquals(0, IosTimeWidgets.timerRemainingSeconds(finished))
        assertEquals(0f, IosTimeWidgets.timerFraction(finished), 0.0001f)
        val edgeTimer = CountdownTimerState(durationMinutes = 0, remainingSeconds = -9)
        assertEquals(0, IosTimeWidgets.timerRemainingSeconds(edgeTimer))
        assertEquals(0f, IosTimeWidgets.timerFraction(edgeTimer), 0.0001f)

        // Stopwatch follows elapsed real time.
        val swReady = StopwatchState()
        assertEquals("READY", IosTimeWidgets.stopwatchStateLabel(swReady))
        assertEquals(0L, IosTimeWidgets.stopwatchElapsedMs(swReady, 50_000L))
        val swRunning = StopwatchState(accumulatedMs = 10_000L, startedAtElapsedMs = 40_000L, isRunning = true)
        assertEquals("RUNNING", IosTimeWidgets.stopwatchStateLabel(swRunning))
        assertEquals(15_000L, IosTimeWidgets.stopwatchElapsedMs(swRunning, 45_000L))
        assertEquals("PAUSED", IosTimeWidgets.stopwatchStateLabel(swRunning.copy(isRunning = false)))
        assertEquals(0f, IosTimeWidgets.stopwatchSecondFraction(0L), 0.0001f)
        assertEquals(0.5f, IosTimeWidgets.stopwatchSecondFraction(30_000L), 0.0001f)
        assertEquals(0.5f, IosTimeWidgets.stopwatchSecondFraction(90_000L), 0.0001f)

        // Focus uses the pomodoro state.
        val focusReady = PomodoroState(durationMinutes = 25, remainingSeconds = 1_500)
        assertEquals("READY", IosTimeWidgets.focusStateLabel(focusReady))
        assertEquals(1_500, IosTimeWidgets.focusTotalSeconds(focusReady))
        assertEquals(1f, IosTimeWidgets.focusFraction(focusReady), 0.0001f)
        val focusRunning = focusReady.copy(remainingSeconds = 750, isRunning = true)
        assertEquals("FOCUSING", IosTimeWidgets.focusStateLabel(focusRunning))
        assertEquals(0.5f, IosTimeWidgets.focusFraction(focusRunning), 0.0001f)
        assertEquals("PAUSED", IosTimeWidgets.focusStateLabel(focusReady.copy(remainingSeconds = 300)))
        val focusEdge = PomodoroState(durationMinutes = 0, remainingSeconds = 999_999)
        assertEquals(60, IosTimeWidgets.focusTotalSeconds(focusEdge))
        assertEquals(60, IosTimeWidgets.focusRemainingSeconds(focusEdge))
        assertNotNull(IosTimeWidgets.DRAW_IDS)
        assertEquals(5, IosTimeWidgets.DRAW_IDS.size)
        assertTrue(IosTimeWidgets.DRAW_IDS.containsAll(expectedTimer + expectedStopwatch + (expectedFocus - "prod_pomodoro")))
        assertFalse(IosTimeWidgets.DRAW_IDS.contains("prod_pomodoro"))
    }

    private fun renderSize(size: WidgetSizeType): Pair<Int, Int> = when (size) {
        WidgetSizeType.SMALL_2x2 -> 280 to 280
        WidgetSizeType.PILL_2x1 -> 320 to 160
        WidgetSizeType.MEDIUM_4x2 -> 440 to 220
        WidgetSizeType.WIDE_4x1 -> 480 to 135
        WidgetSizeType.LARGE_4x4 -> 320 to 320
        else -> 320 to 160
    }

    private fun render(
        widget: WidgetItem,
        width: Int,
        height: Int,
        customization: WidgetCustomization,
        data: RealSystemDataState
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        IosWidgetDrawer.draw(
            context = context,
            canvas = Canvas(bitmap),
            width = width,
            height = height,
            appWidgetId = 1,
            widget = widget,
            customization = customization,
            sysData = data,
            mode = SharedRenderMode.REMOTE_FULL_CANVAS
        )
        return bitmap
    }

    private fun bitmapHasVisiblePixels(bitmap: Bitmap): Boolean {
        var nonEmpty = 0
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 8) {
                    nonEmpty++
                    if (nonEmpty > 40) return true
                }
            }
        }
        return false
    }

    private object RichData {
        fun build(): RealSystemDataState {
            val nowElapsed = SystemClock.elapsedRealtime()
            val art = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.rgb(90, 60, 180))
            }
            val media = MediaStatusInfo(
                isMusicActive = true,
                volumePercent = 65,
                outputDeviceName = "Pixel Buds",
                isPlaying = true,
                title = "Glass Waves",
                artist = "AAG Sound",
                album = "Night Mix",
                packageName = "com.example.music",
                albumArt = art,
                durationMs = 240_000L,
                positionMs = 75_000L,
                playbackSpeed = 1f,
                lastUpdateElapsedMs = nowElapsed - 4_000L,
                hasSessionMetadata = true,
                hasPlaybackProgress = true
            )
            val timer = CountdownTimerState(
                durationMinutes = 5,
                remainingSeconds = 180,
                isRunning = true,
                endTimestampMs = System.currentTimeMillis() + 180_000L,
                isFinished = false
            )
            val stopwatch = StopwatchState(
                accumulatedMs = 65_000L,
                startedAtElapsedMs = nowElapsed - 3_000L,
                isRunning = true,
                lapsMs = listOf(20_000L, 25_000L)
            )
            val pomodoro = PomodoroState(
                durationMinutes = 25,
                remainingSeconds = 900,
                isRunning = true,
                endTimestampMs = System.currentTimeMillis() + 900_000L,
                completedSessionsToday = 3
            )
            return RealSystemDataState(
                media = media,
                timer = timer,
                stopwatch = stopwatch,
                productivity = ProductivitySnapshot(
                    pomodoro = pomodoro,
                    shortcuts = listOf(InstalledAppShortcut("com.example.music", "Glass Music"))
                )
            )
        }
    }
}
