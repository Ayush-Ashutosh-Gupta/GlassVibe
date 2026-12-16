package com.aagstudios.glassvibe.live

import android.annotation.SuppressLint
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.aagstudios.glassvibe.MainActivity
import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import kotlin.math.roundToInt

/**
 * Android-version-aware notification bridge for GlassVibe Live 2.0.
 * - Uses native Chronometer countdown/count-up so Focus & Stopwatch stay accurate without 1Hz background polling.
 * - Uses official Android 16 (API 36) ProgressStyle + setRequestPromotedOngoing/setShortCriticalText public APIs when running on API 36+,
 *   with clean NotificationCompat fallbacks for Galaxy A52 5G / Android 7-15 devices.
 * - Respects explicit user notification dismissal via deleteIntent.
 */
object GlassVibeLiveNotificationManager {

    const val CHANNEL_ID = "glassvibe_live_channel"
    const val NOTIFICATION_ID = 2601

    @Volatile
    private var dismissedSignature: String? = null

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canPostPromotedNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching { mgr.canPostPromotedNotifications() }.getOrDefault(false)
    }

    fun markDismissedByUser(state: LiveActivityState) {
        dismissedSignature = sessionSignature(state)
    }

    fun clearDismissedFlag() {
        dismissedSignature = null
    }

    fun sync(context: Context, state: LiveActivityState) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val enabled = UserPreferencesRepository.isLiveNotificationEnabled(context)
        if (!enabled || !hasNotificationPermission(context) || state.kind == LiveActivityKind.IDLE) {
            mgr.cancel(NOTIFICATION_ID)
            return
        }
        val sig = sessionSignature(state)
        if (dismissedSignature == sig) {
            return
        }
        if (dismissedSignature != null && dismissedSignature != sig) {
            dismissedSignature = null
        }

        val notification = buildNotification(context, state)
        mgr.notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        mgr.cancel(NOTIFICATION_ID)
    }

    fun buildNotification(context: Context, state: LiveActivityState): Notification {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (mgr != null) ensureChannel(mgr)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (state.kind == LiveActivityKind.GAME && !state.gameId.isNullOrBlank()) {
                putExtra(com.aagstudios.glassvibe.widgets.BaseGlassWidgetProvider.EXTRA_OPEN_GAME_ID, state.gameId)
            }
        }
        val contentPending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val deleteIntent = Intent(context, GlassVibeLiveActionReceiver::class.java).apply {
            action = GlassVibeLiveActionReceiver.ACTION_NOTIFICATION_DISMISSED
        }
        val deletePending = PendingIntent.getBroadcast(
            context,
            2699,
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return if (Build.VERSION.SDK_INT >= 36) {
            buildAndroid16Notification(context, state, contentPending, deletePending)
        } else {
            buildCompatNotification(context, state, contentPending, deletePending)
        }
    }

    private fun ensureChannel(mgr: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "GlassVibe Live Activities",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live updates for active Focus timers, Stopwatch, Music, Games, and Charging."
                setShowBadge(false)
            }
            mgr.createNotificationChannel(channel)
        }
    }

    private fun sessionSignature(state: LiveActivityState): String =
        "${state.kind.name}:${state.gameId.orEmpty()}:${state.focusJustCompleted}"

    private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, GlassVibeLiveActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildCompatNotification(
        context: Context,
        state: LiveActivityState,
        contentPending: PendingIntent,
        deletePending: PendingIntent
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("${state.title} • ${state.badge}")
            .setContentText(state.subtitle)
            .setContentIntent(contentPending)
            .setDeleteIntent(deletePending)
            .setOngoing(state.isActiveSession)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(
                when (state.kind) {
                    LiveActivityKind.MUSIC -> NotificationCompat.CATEGORY_TRANSPORT
                    LiveActivityKind.FOCUS, LiveActivityKind.STOPWATCH -> NotificationCompat.CATEGORY_STOPWATCH
                    else -> NotificationCompat.CATEGORY_PROGRESS
                }
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)

        configureTimingCompat(builder, state)
        state.mediaAlbumArt?.let { builder.setLargeIcon(it) }
        state.progress?.let { frac ->
            builder.setProgress(100, (frac * 100f).roundToInt().coerceIn(0, 100), false)
        }

        appendCompatActions(context, builder, state)
        return builder.build()
    }

    private fun configureTimingCompat(builder: NotificationCompat.Builder, state: LiveActivityState) {
        when (state.kind) {
            LiveActivityKind.FOCUS -> {
                if (state.focusRunning && state.focusEndTimestampMs > 0L) {
                    builder.setShowWhen(true)
                        .setWhen(state.focusEndTimestampMs)
                        .setUsesChronometer(true)
                        .setChronometerCountDown(true)
                }
            }
            LiveActivityKind.STOPWATCH -> {
                if (state.stopwatchRunning) {
                    val baseWallMs = System.currentTimeMillis() - state.stopwatchElapsedMs
                    builder.setShowWhen(true)
                        .setWhen(baseWallMs)
                        .setUsesChronometer(true)
                        .setChronometerCountDown(false)
                }
            }
            else -> Unit
        }
    }

    private fun appendCompatActions(
        context: Context,
        builder: NotificationCompat.Builder,
        state: LiveActivityState
    ) {
        when (state.kind) {
            LiveActivityKind.FOCUS -> {
                builder.addAction(
                    0,
                    if (state.focusRunning) "Pause" else "Resume",
                    actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_FOCUS_TOGGLE, 2610)
                )
                builder.addAction(
                    0,
                    "Reset",
                    actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_FOCUS_RESET, 2611)
                )
            }
            LiveActivityKind.STOPWATCH -> {
                builder.addAction(
                    0,
                    if (state.stopwatchRunning) "Pause" else "Resume",
                    actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_STOPWATCH_TOGGLE, 2620)
                )
                if (state.stopwatchRunning) {
                    builder.addAction(
                        0,
                        "Lap",
                        actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_STOPWATCH_LAP, 2621)
                    )
                }
                builder.addAction(
                    0,
                    "Reset",
                    actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_STOPWATCH_RESET, 2622)
                )
            }
            LiveActivityKind.MUSIC -> {
                builder.addAction(
                    0,
                    "Prev",
                    actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_MEDIA_PREV, 2630)
                )
                builder.addAction(
                    0,
                    if (state.mediaPlaying) "Pause" else "Play",
                    actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_MEDIA_PLAY_PAUSE, 2631)
                )
                builder.addAction(
                    0,
                    "Next",
                    actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_MEDIA_NEXT, 2632)
                )
            }
            LiveActivityKind.GAME -> {
                builder.addAction(
                    0,
                    "End Session",
                    actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_GAME_END, 2640)
                )
            }
            LiveActivityKind.CHARGING -> {
                builder.addAction(
                    0,
                    "Ambient",
                    actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_OPEN_AMBIENT, 2650)
                )
            }
            LiveActivityKind.IDLE -> Unit
        }
    }

    @SuppressLint("NewApi")
    private fun buildAndroid16Notification(
        context: Context,
        state: LiveActivityState,
        contentPending: PendingIntent,
        deletePending: PendingIntent
    ): Notification {
        if (Build.VERSION.SDK_INT < 36) {
            return buildCompatNotification(context, state, contentPending, deletePending)
        }
        return try {
            val builder = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(state.title)
                .setContentText(state.subtitle)
                .setSubText(state.kind.label)
                .setContentIntent(contentPending)
                .setDeleteIntent(deletePending)
                .setOngoing(state.isActiveSession)
                .setOnlyAlertOnce(true)
                .setRequestPromotedOngoing(true)
                .setShortCriticalText(state.badge.take(7))

            when (state.kind) {
                LiveActivityKind.FOCUS -> {
                    if (state.focusRunning && state.focusEndTimestampMs > 0L) {
                        builder.setShowWhen(true)
                            .setWhen(state.focusEndTimestampMs)
                            .setUsesChronometer(true)
                            .setChronometerCountDown(true)
                    }
                }
                LiveActivityKind.STOPWATCH -> {
                    if (state.stopwatchRunning) {
                        builder.setShowWhen(true)
                            .setWhen(System.currentTimeMillis() - state.stopwatchElapsedMs)
                            .setUsesChronometer(true)
                            .setChronometerCountDown(false)
                    }
                }
                else -> Unit
            }

            state.mediaAlbumArt?.let { builder.setLargeIcon(it) }

            state.progress?.let { frac ->
                val pct = (frac * 100f).roundToInt().coerceIn(0, 100)
                val progressStyle = Notification.ProgressStyle()
                    .setStyledByProgress(true)
                    .setProgress(pct)
                    .setProgressTrackerIcon(Icon.createWithResource(context, R.drawable.ic_launcher_foreground))
                    .setProgressSegments(
                        listOf(
                            Notification.ProgressStyle.Segment(100)
                                .setColor(Color.parseColor("#38BDF8"))
                        )
                    )
                builder.setStyle(progressStyle)
            }

            appendPlatformActions(context, builder, state)
            builder.build()
        } catch (_: Throwable) {
            buildCompatNotification(context, state, contentPending, deletePending)
        }
    }

    private fun appendPlatformActions(
        context: Context,
        builder: Notification.Builder,
        state: LiveActivityState
    ) {
        when (state.kind) {
            LiveActivityKind.FOCUS -> {
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        if (state.focusRunning) "Pause" else "Resume",
                        actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_FOCUS_TOGGLE, 2610)
                    ).build()
                )
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        "Reset",
                        actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_FOCUS_RESET, 2611)
                    ).build()
                )
            }
            LiveActivityKind.STOPWATCH -> {
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        if (state.stopwatchRunning) "Pause" else "Resume",
                        actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_STOPWATCH_TOGGLE, 2620)
                    ).build()
                )
                if (state.stopwatchRunning) {
                    builder.addAction(
                        Notification.Action.Builder(
                            null,
                            "Lap",
                            actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_STOPWATCH_LAP, 2621)
                        ).build()
                    )
                }
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        "Reset",
                        actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_STOPWATCH_RESET, 2622)
                    ).build()
                )
            }
            LiveActivityKind.MUSIC -> {
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        "Prev",
                        actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_MEDIA_PREV, 2630)
                    ).build()
                )
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        if (state.mediaPlaying) "Pause" else "Play",
                        actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_MEDIA_PLAY_PAUSE, 2631)
                    ).build()
                )
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        "Next",
                        actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_MEDIA_NEXT, 2632)
                    ).build()
                )
            }
            LiveActivityKind.GAME -> {
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        "End Session",
                        actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_GAME_END, 2640)
                    ).build()
                )
            }
            LiveActivityKind.CHARGING -> {
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        "Ambient",
                        actionPendingIntent(context, GlassVibeLiveActionReceiver.ACTION_OPEN_AMBIENT, 2650)
                    ).build()
                )
            }
            LiveActivityKind.IDLE -> Unit
        }
    }
}
