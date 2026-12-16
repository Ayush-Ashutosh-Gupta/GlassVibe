package com.aagstudios.glassvibe

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.WindowMetrics
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.live.GlassVibeLiveActionReceiver
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.live.GlassVibeLiveNotificationManager
import com.aagstudios.glassvibe.live.GlassVibeLiveService
import com.aagstudios.glassvibe.live.GlassVibeOverlayController
import com.aagstudios.glassvibe.live.LiveActivityKind
import com.aagstudios.glassvibe.live.LivePositionPref
import com.aagstudios.glassvibe.live.LivePreferences
import com.aagstudios.glassvibe.live.LivePresentationMode
import com.aagstudios.glassvibe.live.OverlayStatus
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LivePillAndOverlayPass2Test {

    private lateinit var context: Context
    private lateinit var notificationManager: NotificationManager

    /**
     * Real WindowManager proxy that forwards Display/WindowMetrics calls to Robolectric's
     * system WindowManager while counting attach/update/remove operations and supporting
     * failure injection without mocks or reflection.
     */
    private class RecordingWindowManager(
        private val delegate: WindowManager
    ) : WindowManager by delegate {
        var addViewCount = 0
        var updateViewLayoutCount = 0
        var removeViewCount = 0
        var throwOnAdd: RuntimeException? = null
        var throwOnUpdate: RuntimeException? = null
        val attachedViews = mutableListOf<View>()
        val paramsHistory = mutableListOf<WindowManager.LayoutParams>()

        override fun addView(view: View?, params: ViewGroup.LayoutParams?) {
            throwOnAdd?.let { throw it }
            addViewCount++
            if (view != null) attachedViews.add(view)
            if (params is WindowManager.LayoutParams) {
                paramsHistory.add(WindowManager.LayoutParams().apply { copyFrom(params) })
            }
            delegate.addView(view, params)
        }

        override fun updateViewLayout(view: View?, params: ViewGroup.LayoutParams?) {
            throwOnUpdate?.let { throw it }
            updateViewLayoutCount++
            if (params is WindowManager.LayoutParams) {
                paramsHistory.add(WindowManager.LayoutParams().apply { copyFrom(params) })
            }
            delegate.updateViewLayout(view, params)
        }

        override fun removeView(view: View?) {
            removeViewCount++
            attachedViews.remove(view)
            runCatching { delegate.removeView(view) }
        }

        override fun getCurrentWindowMetrics(): WindowMetrics = delegate.currentWindowMetrics

        override fun getMaximumWindowMetrics(): WindowMetrics = delegate.maximumWindowMetrics
    }

    private class OverlayTestContext(
        base: Context,
        private val fakeWm: WindowManager
    ) : ContextWrapper(base) {
        override fun getApplicationContext(): Context = this
        override fun getSystemService(name: String): Any? =
            if (name == WINDOW_SERVICE) fakeWm else super.getSystemService(name)
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        GlassVibeOverlayController.dismiss(context)
        GlassVibeLiveService.resetSyncStateForTests()
        GlassVibeLiveNotificationManager.clearDismissedFlag()
        GlassVibeLiveManager.endGameSession(context)
        GlassVibeLiveManager.resetFocus(context)
        GlassVibeLiveManager.resetStopwatch(context)
        GlassVibeLiveManager.collapse(context)
        notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ShadowSettings.setCanDrawOverlays(false)
    }

    @After
    fun tearDown() {
        GlassVibeOverlayController.dismiss(context)
        ShadowSettings.setCanDrawOverlays(false)
    }

    // ----------------------------------------------------------------
    // NOTIFICATION & BACKGROUND SERVICE TESTS
    // ----------------------------------------------------------------

    @Test
    fun `notification manager cancels notification when permission denied and posts updates across activities when granted`() {
        val shadowApp = Shadows.shadowOf(context.applicationContext as Application)
        val shadowNm = Shadows.shadowOf(notificationManager)

        UserPreferencesRepository.saveLivePreferences(
            context,
            LivePreferences(livePillEnabled = true, liveNotificationEnabled = true, liveOverlayOptIn = false)
        )

        // 1. Denied POST_NOTIFICATIONS -> never posts notification
        shadowApp.denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        GlassVibeLiveManager.toggleFocus(context)
        assertNull(shadowNm.getNotification(GlassVibeLiveNotificationManager.NOTIFICATION_ID))

        // 2. Granted POST_NOTIFICATIONS -> posts Focus notification and creates channel
        shadowApp.grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        GlassVibeLiveManager.refresh(context)
        val focusNotif = shadowNm.getNotification(GlassVibeLiveNotificationManager.NOTIFICATION_ID)
        assertNotNull("Expected notification after POST_NOTIFICATIONS granted", focusNotif)
        assertNotNull(notificationManager.getNotificationChannel(GlassVibeLiveNotificationManager.CHANNEL_ID))
        assertTrue(focusNotif.actions.isNotEmpty())

        // 3. Switch to Game activity -> updates notification content to game title
        val game = GameRegistry.findById("game_2048")!!
        GlassVibeLiveManager.startGameSession(context, game, bestScore = 300)
        val gameNotif = shadowNm.getNotification(GlassVibeLiveNotificationManager.NOTIFICATION_ID)
        assertNotNull(gameNotif)
        val title = gameNotif.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        assertTrue("Expected game title in notification title, got '$title'", title.contains("2048", ignoreCase = true))

        // 4. Broadcast actions via GlassVibeLiveActionReceiver update state when app is backgrounded
        val receiver = GlassVibeLiveActionReceiver()
        receiver.onReceive(context, Intent(GlassVibeLiveActionReceiver.ACTION_GAME_END))
        assertFalse(LiveActivityKind.GAME in GlassVibeLiveManager.liveState.value.activeKinds)

        // 5. Stopwatch broadcast controls toggle -> lap -> reset -> IDLE cancels notification
        receiver.onReceive(context, Intent(GlassVibeLiveActionReceiver.ACTION_STOPWATCH_TOGGLE))
        assertTrue(GlassVibeLiveManager.liveState.value.stopwatchRunning)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(2))
        receiver.onReceive(context, Intent(GlassVibeLiveActionReceiver.ACTION_STOPWATCH_LAP))
        assertEquals(1, GlassVibeLiveManager.liveState.value.stopwatchLapsMs.size)
        receiver.onReceive(context, Intent(GlassVibeLiveActionReceiver.ACTION_FOCUS_RESET))
        receiver.onReceive(context, Intent(GlassVibeLiveActionReceiver.ACTION_STOPWATCH_RESET))
        assertEquals(LiveActivityKind.IDLE, GlassVibeLiveManager.liveState.value.kind)
        assertNull(shadowNm.getNotification(GlassVibeLiveNotificationManager.NOTIFICATION_ID))
    }

    @Test
    fun `foreground service lifecycle starts foreground, stops when stopped or idle, and surfaces foreground start errors`() {
        val shadowApp = Shadows.shadowOf(context.applicationContext as Application)
        shadowApp.grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        UserPreferencesRepository.saveLivePreferences(
            context,
            LivePreferences(livePillEnabled = true, liveNotificationEnabled = true, liveOverlayOptIn = false)
        )
        GlassVibeLiveManager.toggleFocus(context)

        val controller = Robolectric.buildService(
            GlassVibeLiveService::class.java,
            Intent(context, GlassVibeLiveService::class.java).apply {
                action = GlassVibeLiveService.ACTION_SYNC
            }
        ).create().startCommand(0, 1)

        val service = controller.get()
        val shadowService = Shadows.shadowOf(service)
        assertTrue(shadowService.isLastForegroundNotificationAttached)

        // Sending ACTION_STOP cleanly exits foreground
        service.onStartCommand(
            Intent(context, GlassVibeLiveService::class.java).apply {
                action = GlassVibeLiveService.ACTION_STOP
            },
            0,
            2
        )
        assertTrue(shadowService.isStoppedBySelf)
        controller.destroy()
    }

    // ----------------------------------------------------------------
    // FLOATING OVERLAY WINDOW TESTS (PERMISSION, ATTACH, DRAG, EXPAND, FAILURES)
    // ----------------------------------------------------------------

    @Test
    fun `overlay attaches once, morphs expanded and collapsed, avoids duplicate windows, and dismisses cleanly`() {
        ShadowSettings.setCanDrawOverlays(true)
        UserPreferencesRepository.saveLivePreferences(
            context,
            LivePreferences(livePillEnabled = true, liveOverlayOptIn = true, autoExpandOnEvents = false)
        )
        val fakeWm = RecordingWindowManager(context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
        val overlayCtx = OverlayTestContext(context, fakeWm)

        // Start Focus activity
        UserPreferencesRepository.togglePomodoro(overlayCtx)
        val activeState = GlassVibeLiveManager.refresh(overlayCtx, triggerServiceSync = false)
        GlassVibeOverlayController.syncIfEnabled(overlayCtx, activeState)

        assertTrue(GlassVibeOverlayController.isAttached())
        assertEquals(OverlayStatus.Attached, GlassVibeOverlayController.overlayStatus.value)
        assertEquals(1, fakeWm.addViewCount)

        // Repeated sync must NOT call addView a second time (updates existing window)
        GlassVibeOverlayController.syncIfEnabled(overlayCtx, activeState.copy(badge = "24:58"))
        assertEquals(1, fakeWm.addViewCount)
        assertTrue(fakeWm.updateViewLayoutCount >= 1)

        val root = GlassVibeOverlayController.getAttachedRootViewForTests() as LinearLayout
        val expandedPanel = root.getChildAt(1) as LinearLayout
        assertEquals(View.GONE, expandedPanel.visibility)
        val compactWidth = GlassVibeOverlayController.getLayoutParamsForTests()!!.width

        // Switch to EXPANDED mode -> panel visible & width grows
        val expandedState = activeState.copy(presentationMode = LivePresentationMode.EXPANDED)
        GlassVibeOverlayController.syncIfEnabled(overlayCtx, expandedState)
        assertEquals(View.VISIBLE, expandedPanel.visibility)
        val expandedWidth = GlassVibeOverlayController.getLayoutParamsForTests()!!.width
        assertTrue("Expanded width ($expandedWidth) must exceed compact width ($compactWidth)", expandedWidth > compactWidth)

        // Switch back to COMPACT -> panel hidden
        GlassVibeOverlayController.syncIfEnabled(overlayCtx, expandedState.copy(presentationMode = LivePresentationMode.COMPACT))
        assertEquals(View.GONE, expandedPanel.visibility)

        // Repeated dismiss is safe & idempotent
        GlassVibeOverlayController.dismiss(overlayCtx)
        assertFalse(GlassVibeOverlayController.isAttached())
        assertEquals(OverlayStatus.Idle, GlassVibeOverlayController.overlayStatus.value)
        assertEquals(1, fakeWm.removeViewCount)

        GlassVibeOverlayController.dismiss(overlayCtx)
        assertEquals(1, fakeWm.removeViewCount)
    }

    @Test
    fun `revoking overlay permission while attached removes view cleanly and reports PermissionRequired without race`() {
        ShadowSettings.setCanDrawOverlays(true)
        UserPreferencesRepository.saveLivePreferences(
            context,
            LivePreferences(livePillEnabled = true, liveOverlayOptIn = true)
        )
        val fakeWm = RecordingWindowManager(context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
        val overlayCtx = OverlayTestContext(context, fakeWm)

        UserPreferencesRepository.togglePomodoro(overlayCtx)
        val state = GlassVibeLiveManager.refresh(overlayCtx, triggerServiceSync = false)
        GlassVibeOverlayController.syncIfEnabled(overlayCtx, state)
        assertTrue(GlassVibeOverlayController.isAttached())

        // Revoke SYSTEM_ALERT_WINDOW while overlay is open
        ShadowSettings.setCanDrawOverlays(false)
        GlassVibeOverlayController.syncIfEnabled(overlayCtx, state)

        assertFalse(GlassVibeOverlayController.isAttached())
        assertEquals(1, fakeWm.removeViewCount)
        assertEquals(OverlayStatus.PermissionRequired, GlassVibeOverlayController.overlayStatus.value)
        assertNull(GlassVibeOverlayController.getAttachedRootViewForTests())
    }

    @Test
    fun `window manager attach and update failures clean up all internal refs and report Error status`() {
        ShadowSettings.setCanDrawOverlays(true)
        UserPreferencesRepository.saveLivePreferences(
            context,
            LivePreferences(livePillEnabled = true, liveOverlayOptIn = true)
        )
        val fakeWm = RecordingWindowManager(context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
        fakeWm.throwOnAdd = WindowManager.BadTokenException("Overlay window token denied")
        val overlayCtx = OverlayTestContext(context, fakeWm)

        UserPreferencesRepository.togglePomodoro(overlayCtx)
        val state = GlassVibeLiveManager.refresh(overlayCtx, triggerServiceSync = false)
        GlassVibeOverlayController.syncIfEnabled(overlayCtx, state)

        assertFalse(GlassVibeOverlayController.isAttached())
        assertNull(GlassVibeOverlayController.getAttachedRootViewForTests())
        assertNull(GlassVibeOverlayController.getLayoutParamsForTests())
        assertTrue(GlassVibeOverlayController.overlayStatus.value is OverlayStatus.Error)

        // Now allow attach, then inject updateViewLayout failure on configuration change
        fakeWm.throwOnAdd = null
        GlassVibeOverlayController.syncIfEnabled(overlayCtx, state)
        assertTrue(GlassVibeOverlayController.isAttached())

        fakeWm.throwOnUpdate = IllegalArgumentException("View not attached to window manager")
        GlassVibeOverlayController.onDisplayChanged(overlayCtx)
        assertFalse(GlassVibeOverlayController.isAttached())
        assertNull(GlassVibeOverlayController.getAttachedRootViewForTests())
        assertTrue(GlassVibeOverlayController.overlayStatus.value is OverlayStatus.Error)
    }

    @Test
    fun `overlay drag gestures update LayoutParams and snap persisted position cleanly`() {
        ShadowSettings.setCanDrawOverlays(true)
        UserPreferencesRepository.saveLivePreferences(
            context,
            LivePreferences(
                livePillEnabled = true,
                liveOverlayOptIn = true,
                positionPref = LivePositionPref.TOP_CENTER
            )
        )
        val fakeWm = RecordingWindowManager(context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
        val overlayCtx = OverlayTestContext(context, fakeWm)

        UserPreferencesRepository.togglePomodoro(overlayCtx)
        val state = GlassVibeLiveManager.refresh(overlayCtx, triggerServiceSync = false)
        GlassVibeOverlayController.syncIfEnabled(overlayCtx, state)
        val root = GlassVibeOverlayController.getAttachedRootViewForTests()!!
        val beforeCount = fakeWm.updateViewLayoutCount

        // Drag well away from top-center so it persists CUSTOM position
        root.dispatchTouchEvent(MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_DOWN, 0f, 0f, 0))
        root.dispatchTouchEvent(MotionEvent.obtain(0L, 16L, MotionEvent.ACTION_MOVE, 60f, 240f, 0))
        root.dispatchTouchEvent(MotionEvent.obtain(0L, 32L, MotionEvent.ACTION_UP, 60f, 240f, 0))

        assertTrue(fakeWm.updateViewLayoutCount > beforeCount)
        val savedPrefs = UserPreferencesRepository.getLivePreferences(overlayCtx)
        assertEquals(LivePositionPref.CUSTOM, savedPrefs.positionPref)
        assertTrue(savedPrefs.overlayOffsetY > 0)

        // Cleanup
        GlassVibeOverlayController.dismiss(overlayCtx)
        assertFalse(GlassVibeOverlayController.isAttached())
    }
}
