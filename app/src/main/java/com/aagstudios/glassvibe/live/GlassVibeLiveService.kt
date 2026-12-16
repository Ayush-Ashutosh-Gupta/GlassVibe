package com.aagstudios.glassvibe.live

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.annotation.VisibleForTesting
import androidx.core.content.ContextCompat
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lifecycle-clean Foreground Service (type = specialUse) that runs ONLY while a user-visible
 * Live Activity (Focus countdown, Stopwatch, or active opt-in Floating Overlay) is active
 * in the background. Uses event-driven broadcasts & AudioPlaybackCallback instead of
 * continuous background polling; pauses any overlay frame ticker when screen turns off.
 */
class GlassVibeLiveService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var receiversRegistered = false
    private var audioCallback: AudioManager.AudioPlaybackCallback? = null
    private var isScreenOn = true
    private var tickScheduled = false

    private val systemEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                Intent.ACTION_POWER_CONNECTED -> GlassVibeLiveManager.onPowerChanged(applicationContext, true)
                Intent.ACTION_POWER_DISCONNECTED -> GlassVibeLiveManager.onPowerChanged(applicationContext, false)
                Intent.ACTION_BATTERY_CHANGED -> GlassVibeLiveManager.refresh(applicationContext, triggerServiceSync = false)
                Intent.ACTION_SCREEN_ON -> {
                    isScreenOn = true
                    GlassVibeLiveManager.refresh(applicationContext, triggerServiceSync = false)
                    scheduleOverlayTickIfNeeded()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenOn = false
                    stopOverlayTick()
                }
            }
        }
    }

    private val overlayTickRunnable = object : Runnable {
        override fun run() {
            tickScheduled = false
            if (!isScreenOn) return
            val state = GlassVibeLiveManager.liveState.value
            val prefs = UserPreferencesRepository.getLivePreferences(applicationContext)
            val overlayActive = prefs.liveOverlayOptIn && GlassVibeOverlayController.canDrawOverlay(applicationContext)
            val needsOverlayTick = overlayActive && (
                state.focusRunning ||
                    state.stopwatchRunning ||
                    (state.mediaPlaying && state.mediaProgress != null) ||
                    state.kind == LiveActivityKind.GAME
                )
            if (needsOverlayTick) {
                GlassVibeLiveManager.refresh(applicationContext, triggerServiceSync = false)
                val intervalMs = if (state.stopwatchRunning) 1000L else 1000L
                tickScheduled = true
                handler.postDelayed(this, intervalMs)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isServiceActive = true
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        isScreenOn = pm?.isInteractive ?: true
        registerSystemObservers()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val state = GlassVibeLiveManager.refresh(applicationContext, triggerServiceSync = false)
        val prefs = UserPreferencesRepository.getLivePreferences(applicationContext)

        // Always enter foreground first to satisfy Android 12+ startForegroundService contract.
        val notification = GlassVibeLiveNotificationManager.buildNotification(applicationContext, state)
        startForegroundCompat(notification)

        if (action == ACTION_STOP || !shouldRunService(applicationContext, state, prefs)) {
            GlassVibeOverlayController.dismiss(applicationContext)
            stopOverlayTick()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        GlassVibeOverlayController.syncIfEnabled(applicationContext, state)
        scheduleOverlayTickIfNeeded()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        GlassVibeOverlayController.onDisplayChanged(applicationContext)
    }

    override fun onDestroy() {
        isServiceActive = false
        stopOverlayTick()
        unregisterSystemObservers()
        GlassVibeOverlayController.dismiss(applicationContext)
        super.onDestroy()
    }

    private fun scheduleOverlayTickIfNeeded() {
        val state = GlassVibeLiveManager.liveState.value
        val prefs = UserPreferencesRepository.getLivePreferences(applicationContext)
        val overlayActive = prefs.liveOverlayOptIn && GlassVibeOverlayController.canDrawOverlay(applicationContext)
        val needsTick = isScreenOn && overlayActive && (
            state.focusRunning ||
                state.stopwatchRunning ||
                (state.mediaPlaying && state.mediaProgress != null) ||
                state.kind == LiveActivityKind.GAME
            )
        if (needsTick && !tickScheduled) {
            tickScheduled = true
            handler.postDelayed(overlayTickRunnable, 1000L)
        } else if (!needsTick) {
            stopOverlayTick()
        }
    }

    private fun stopOverlayTick() {
        tickScheduled = false
        handler.removeCallbacks(overlayTickRunnable)
    }

    private fun startForegroundCompat(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                GlassVibeLiveNotificationManager.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(GlassVibeLiveNotificationManager.NOTIFICATION_ID, notification)
        }
    }

    private fun registerSystemObservers() {
        if (receiversRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(
            this,
            systemEventReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val cb = object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<android.media.AudioPlaybackConfiguration>?) {
                    GlassVibeLiveManager.onExternalMediaChanged(applicationContext)
                }
            }
            audioCallback = cb
            runCatching { am?.registerAudioPlaybackCallback(cb, handler) }
        }
        receiversRegistered = true
    }

    private fun unregisterSystemObservers() {
        if (!receiversRegistered) return
        runCatching { unregisterReceiver(systemEventReceiver) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioCallback?.let { cb ->
                val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                runCatching { am?.unregisterAudioPlaybackCallback(cb) }
            }
        }
        audioCallback = null
        receiversRegistered = false
    }

    companion object {
        const val ACTION_SYNC = "com.aagstudios.glassvibe.live.SERVICE_SYNC"
        const val ACTION_STOP = "com.aagstudios.glassvibe.live.SERVICE_STOP"

        @Volatile
        private var isServiceActive: Boolean = false

        private val _lastStartError = MutableStateFlow<String?>(null)
        val lastStartError: StateFlow<String?> = _lastStartError.asStateFlow()

        @VisibleForTesting
        internal fun resetSyncStateForTests() {
            isServiceActive = false
            _lastStartError.value = null
        }

        fun shouldRunService(
            context: Context,
            state: LiveActivityState,
            prefs: LivePreferences
        ): Boolean {
            if (state.kind == LiveActivityKind.IDLE) return false
            val hasOverlay = prefs.liveOverlayOptIn && GlassVibeOverlayController.canDrawOverlay(context)
            val hasNotif = prefs.liveNotificationEnabled && GlassVibeLiveNotificationManager.hasNotificationPermission(context)
            if (!hasOverlay && !hasNotif) return false

            return when {
                hasOverlay -> true
                hasNotif && (state.focusRunning || state.stopwatchRunning || state.kind == LiveActivityKind.GAME) -> true
                else -> false
            }
        }

        fun sync(context: Context, state: LiveActivityState, prefs: LivePreferences) {
            val appCtx = context.applicationContext ?: context
            val shouldRun = shouldRunService(appCtx, state, prefs)
            if (shouldRun) {
                if (!isServiceActive) {
                    val intent = Intent(appCtx, GlassVibeLiveService::class.java).apply {
                        action = ACTION_SYNC
                    }
                    val result = runCatching { ContextCompat.startForegroundService(appCtx, intent) }
                    if (result.isSuccess) {
                        isServiceActive = true
                        _lastStartError.value = null
                    } else {
                        isServiceActive = false
                        val err = result.exceptionOrNull()
                        _lastStartError.value = err?.message ?: err?.javaClass?.simpleName
                            ?: "Foreground service blocked by system power policy."
                    }
                }
            } else if (isServiceActive) {
                isServiceActive = false
                _lastStartError.value = null
                // Directly stop without starting if already stopped
                val intent = Intent(appCtx, GlassVibeLiveService::class.java).apply {
                    action = ACTION_STOP
                }
                runCatching { appCtx.stopService(intent) }
            }
        }
    }
}
