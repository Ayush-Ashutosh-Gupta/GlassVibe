package com.aagstudios.glassvibe.live

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aagstudios.glassvibe.MainActivity
import com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Handles background actions from GlassVibe Live notifications, Focus completion alarms,
 * and system-wide overlay actions without requiring MainActivity to be active.
 */
class GlassVibeLiveActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appCtx = context.applicationContext ?: context
        when (action) {
            ACTION_FOCUS_TOGGLE -> {
                GlassVibeLiveManager.toggleFocus(appCtx)
                GlassWidgetFlowTicker.updateAllWidgets(appCtx)
            }
            ACTION_FOCUS_RESET -> {
                GlassVibeLiveManager.resetFocus(appCtx)
                GlassWidgetFlowTicker.updateAllWidgets(appCtx)
            }
            ACTION_FOCUS_ALARM -> {
                GlassVibeLiveManager.onFocusAlarmFired(appCtx)
                GlassWidgetFlowTicker.updateAllWidgets(appCtx)
            }
            ACTION_STOPWATCH_TOGGLE -> {
                GlassVibeLiveManager.toggleStopwatch(appCtx)
            }
            ACTION_STOPWATCH_LAP -> {
                GlassVibeLiveManager.lapStopwatch(appCtx)
            }
            ACTION_STOPWATCH_RESET -> {
                GlassVibeLiveManager.resetStopwatch(appCtx)
            }
            ACTION_MEDIA_PREV -> {
                GlassVibeLiveManager.mediaPrevious(appCtx)
                refreshDelayedMedia(appCtx)
            }
            ACTION_MEDIA_PLAY_PAUSE -> {
                GlassVibeLiveManager.mediaPlayPause(appCtx)
                refreshDelayedMedia(appCtx)
            }
            ACTION_MEDIA_NEXT -> {
                GlassVibeLiveManager.mediaNext(appCtx)
                refreshDelayedMedia(appCtx)
            }
            ACTION_GAME_END -> {
                GlassVibeLiveManager.endGameSession(appCtx)
            }
            ACTION_OPEN_AMBIENT -> {
                val open = Intent(appCtx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_OPEN_AMBIENT, true)
                }
                runCatching { appCtx.startActivity(open) }
            }
            ACTION_NOTIFICATION_DISMISSED -> {
                GlassVibeLiveNotificationManager.markDismissedByUser(GlassVibeLiveManager.liveState.value)
            }
        }
    }

    private fun refreshDelayedMedia(appCtx: Context) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                delay(150L)
                GlassVibeLiveManager.onExternalMediaChanged(appCtx)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_AMBIENT = "extra_open_ambient"

        const val ACTION_FOCUS_TOGGLE = "com.aagstudios.glassvibe.live.ACTION_FOCUS_TOGGLE"
        const val ACTION_FOCUS_RESET = "com.aagstudios.glassvibe.live.ACTION_FOCUS_RESET"
        const val ACTION_FOCUS_ALARM = "com.aagstudios.glassvibe.live.ACTION_FOCUS_ALARM"
        const val ACTION_STOPWATCH_TOGGLE = "com.aagstudios.glassvibe.live.ACTION_STOPWATCH_TOGGLE"
        const val ACTION_STOPWATCH_LAP = "com.aagstudios.glassvibe.live.ACTION_STOPWATCH_LAP"
        const val ACTION_STOPWATCH_RESET = "com.aagstudios.glassvibe.live.ACTION_STOPWATCH_RESET"
        const val ACTION_MEDIA_PREV = "com.aagstudios.glassvibe.live.ACTION_MEDIA_PREV"
        const val ACTION_MEDIA_PLAY_PAUSE = "com.aagstudios.glassvibe.live.ACTION_MEDIA_PLAY_PAUSE"
        const val ACTION_MEDIA_NEXT = "com.aagstudios.glassvibe.live.ACTION_MEDIA_NEXT"
        const val ACTION_GAME_END = "com.aagstudios.glassvibe.live.ACTION_GAME_END"
        const val ACTION_OPEN_AMBIENT = "com.aagstudios.glassvibe.live.ACTION_OPEN_AMBIENT"
        const val ACTION_NOTIFICATION_DISMISSED = "com.aagstudios.glassvibe.live.ACTION_NOTIFICATION_DISMISSED"
    }
}
