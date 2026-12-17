package com.aagstudios.glassvibe.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting
import java.util.Calendar
import kotlin.math.max

/**
 * Per-widget refresh scheduler for the iOS kit widgets.
 *
 * Every installed kit widget owns one PendingIntent keyed by its appWidgetId, so each widget
 * refreshes on its own without waking the full app or redrawing other widgets.
 *
 * Cadence policy (battery friendly):
 *  - analog glass clock: 1 second tick (non-wakeup exact alarm when permitted, never while-idle)
 *  - today card, week strip, month calendar and countdowns: next local midnight (allow-while-idle)
 *  - agenda, upcoming events, reminder card and reminder list: next minute boundary (non-wakeup)
 *  - tasks, next-task tile, quick note, note card and pinned note: next 15 minute boundary (allow-while-idle)
 *  - weather: next 30 minute boundary (allow-while-idle)
 *  - battery, network and vitals: next 15 minute boundary (allow-while-idle)
 *  - RAM, storage, CPU, device info and system dashboard: next 30 minute boundary (allow-while-idle)
 *  - slow data never uses the 1 second cadence
 */
object IosWidgetUpdateScheduler {

    const val ACTION_IOS_WIDGET_TICK = "com.aagstudios.glassvibe.action.IOS_WIDGET_TICK"
    const val EXTRA_APP_WIDGET_ID = "ios_widget_id"

    private const val PREFS_NAME = "ios_widget_alarms"
    private const val KEY_SCHEDULED_IDS = "scheduled_ids"

    enum class Cadence {
        SECONDS_1,
        MINUTE,
        MIDNIGHT,
        HALF_HOUR,
        QUARTER_HOUR
    }

    fun cadenceFor(widgetId: String): Cadence? {
        if (!IosWidgetRouting.isKitWidget(widgetId)) return null
        // Turn-based and tap games never tick: they redraw only when the user taps.
        if (IosWidgetRouting.isGame(widgetId)) return null
        // Glass app shortcuts are static icons: redraw only on config/package changes.
        if (IosWidgetRouting.isShortcut(widgetId)) return null
        if (IosWidgetRouting.isWeather(widgetId)) return Cadence.HALF_HOUR
        if (widgetId == "clock_analog_glass") return Cadence.SECONDS_1
        if (widgetId == "clock_countdown" || widgetId == "prod_countdown_event" ||
            widgetId == "cal_today_card" || widgetId == "cal_week_strip" || widgetId == "cal_month_grid" ||
            widgetId == "util_birthday_countdown"
        ) {
            return Cadence.MIDNIGHT
        }
        if (IosWidgetRouting.isFinance(widgetId) || IosWidgetRouting.isHealth(widgetId) ||
            IosWidgetRouting.isUtility(widgetId)
        ) {
            return Cadence.QUARTER_HOUR
        }
        if (widgetId == "prod_todo" || widgetId == "prod_next_task" ||
            widgetId == "prod_quick_notes" || widgetId == "prod_note_card" || widgetId == "prod_pinned_note"
        ) {
            return Cadence.QUARTER_HOUR
        }
        if (IosWidgetRouting.isBattery(widgetId) || IosWidgetRouting.isVitals(widgetId) ||
            widgetId == "sys_network" || widgetId == "sys_wifi" || widgetId == "sys_mobile_data"
        ) {
            return Cadence.QUARTER_HOUR
        }
        if (IosWidgetRouting.isSystem(widgetId)) return Cadence.HALF_HOUR
        if (IosWidgetRouting.isLiquid(widgetId)) return Cadence.QUARTER_HOUR
        if (IosWidgetRouting.isDecorative(widgetId)) {
            return if (widgetId == "deco_crystal_clock") Cadence.MINUTE else Cadence.MIDNIGHT
        }
        if (IosWidgetRouting.isLifestyle(widgetId)) {
            return when (widgetId) {
                "life_dynamic_bar" -> Cadence.MINUTE
                "life_water_tracker" -> Cadence.QUARTER_HOUR
                else -> Cadence.HALF_HOUR
            }
        }
        return Cadence.MINUTE
    }

    /**
     * Dynamic cadence: live widgets (timer, stopwatch, focus, playing media) tick each second
     * while their state is active, then fall back to their static boundary cadence.
     */
    fun cadenceFor(context: Context, widgetId: String): Cadence? {
        val base = cadenceFor(widgetId) ?: return null
        val appContext = context.applicationContext ?: context
        val live = try {
            when {
                IosWidgetRouting.isTimer(widgetId) ->
                    com.aagstudios.glassvibe.repository.UserPreferencesRepository
                        .getTimerState(appContext).isRunning
                IosWidgetRouting.isStopwatch(widgetId) ->
                    com.aagstudios.glassvibe.repository.UserPreferencesRepository
                        .getStopwatchState(appContext).isRunning
                IosWidgetRouting.isFocus(widgetId) ->
                    com.aagstudios.glassvibe.repository.UserPreferencesRepository
                        .getPomodoroState(appContext).isRunning
                widgetId == "music_now_playing" || widgetId == "music_controls" || widgetId == "music_large" -> {
                    val media = com.aagstudios.glassvibe.utils.RealSystemDataProvider
                        .getMediaStatusInfo(appContext)
                    media.isPlaying && media.hasPlaybackProgress && media.durationMs > 0L
                }
                else -> false
            }
        } catch (_: Throwable) {
            false
        }
        return if (live) Cadence.SECONDS_1 else base
    }

    fun rescheduleWidget(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext ?: context
        val instance = try {
            GlassWidgetStore.getInstanceOrNull(appContext, appWidgetId)
        } catch (_: Throwable) {
            null
        }
        if (instance == null) {
            cancel(appContext, appWidgetId)
            return
        }
        val cadence = cadenceFor(appContext, instance.widgetId)
        if (cadence == null) {
            cancel(appContext, appWidgetId)
            return
        }
        scheduleInternal(appContext, appWidgetId, cadence, System.currentTimeMillis())
    }

    fun nextTriggerAt(cadence: Cadence, nowMs: Long): Long {
        return when (cadence) {
            Cadence.SECONDS_1 -> nowMs + 1_000L
            Cadence.MINUTE -> {
                val minuteMs = 60_000L
                ((nowMs / minuteMs) + 1L) * minuteMs
            }
            Cadence.HALF_HOUR -> {
                val halfMs = 30L * 60_000L
                ((nowMs / halfMs) + 1L) * halfMs + 1_500L
            }
            Cadence.QUARTER_HOUR -> {
                val quarterMs = 15L * 60_000L
                ((nowMs / quarterMs) + 1L) * quarterMs + 1_500L
            }
            Cadence.MIDNIGHT -> {
                val cal = Calendar.getInstance()
                cal.timeInMillis = nowMs
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.add(Calendar.DAY_OF_YEAR, 1)
                max(cal.timeInMillis, nowMs + 1_000L)
            }
        }
    }

    fun schedule(context: Context, appWidgetId: Int): Boolean {
        val appContext = context.applicationContext ?: context
        val instance = GlassWidgetStore.getInstanceOrNull(appContext, appWidgetId) ?: return false
        val cadence = cadenceFor(appContext, instance.widgetId) ?: return false
        return scheduleInternal(appContext, appWidgetId, cadence, System.currentTimeMillis())
    }

    internal fun scheduleInternal(
        context: Context,
        appWidgetId: Int,
        cadence: Cadence,
        nowMs: Long
    ): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val pendingIntent = buildPendingIntent(context, appWidgetId)
        val triggerAt = nextTriggerAt(cadence, nowMs)
        val ok = try {
            when (cadence) {
                Cadence.SECONDS_1 -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExact(AlarmManager.RTC, triggerAt, pendingIntent)
                    } else {
                        alarmManager.set(AlarmManager.RTC, triggerAt, pendingIntent)
                    }
                }
                Cadence.MINUTE -> alarmManager.set(AlarmManager.RTC, triggerAt, pendingIntent)
                Cadence.MIDNIGHT, Cadence.HALF_HOUR, Cadence.QUARTER_HOUR ->
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
            true
        } catch (_: SecurityException) {
            try {
                alarmManager.set(AlarmManager.RTC, triggerAt, pendingIntent)
                true
            } catch (_: Throwable) {
                false
            }
        } catch (_: Throwable) {
            false
        }
        if (ok) rememberScheduled(context, appWidgetId) else forgetScheduled(context, appWidgetId)
        return ok
    }

    fun cancel(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext ?: context
        try {
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            val pendingIntent = buildPendingIntent(appContext, appWidgetId)
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        } catch (_: Throwable) {
        }
        forgetScheduled(appContext, appWidgetId)
    }

    fun rescheduleAll(context: Context) {
        val appContext = context.applicationContext ?: context
        val active = try {
            GlassWidgetStore.getAllActiveInstances(appContext)
        } catch (_: Throwable) {
            emptyList()
        }
        val activeIds = active.map { it.appWidgetId }.toSet()
        for (staleId in scheduledIds(appContext)) {
            if (staleId !in activeIds) cancel(appContext, staleId)
        }
        for (instance in active) {
            if (IosWidgetRouting.isKitWidget(instance.widgetId)) {
                scheduleInternal(
                    appContext,
                    instance.appWidgetId,
                    cadenceFor(appContext, instance.widgetId) ?: continue,
                    System.currentTimeMillis()
                )
            } else {
                cancel(appContext, instance.appWidgetId)
            }
        }
    }

    fun cancelAll(context: Context) {
        val appContext = context.applicationContext ?: context
        for (id in scheduledIds(appContext)) cancel(appContext, id)
        try {
            for (instance in GlassWidgetStore.getAllActiveInstances(appContext)) {
                if (IosWidgetRouting.isKitWidget(instance.widgetId)) cancel(appContext, instance.appWidgetId)
            }
        } catch (_: Throwable) {
        }
    }

    fun buildPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, IosWidgetAlarmReceiver::class.java).apply {
            action = ACTION_IOS_WIDGET_TICK
            data = Uri.parse("ioswidget://tick/$appWidgetId")
            putExtra(EXTRA_APP_WIDGET_ID, appWidgetId)
        }
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, appWidgetId, intent, flags)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun scheduledIds(context: Context): Set<Int> {
        return try {
            prefs(context).getStringSet(KEY_SCHEDULED_IDS, emptySet())
                .orEmpty()
                .mapNotNull { it.toIntOrNull() }
                .toSet()
        } catch (_: Throwable) {
            emptySet()
        }
    }

    private fun rememberScheduled(context: Context, appWidgetId: Int) {
        try {
            val next = scheduledIds(context) + appWidgetId
            prefs(context).edit().putStringSet(KEY_SCHEDULED_IDS, next.map { it.toString() }.toSet()).apply()
        } catch (_: Throwable) {
        }
    }

    private fun forgetScheduled(context: Context, appWidgetId: Int) {
        try {
            val current = scheduledIds(context)
            if (appWidgetId !in current) return
            val next = current - appWidgetId
            prefs(context).edit().putStringSet(KEY_SCHEDULED_IDS, next.map { it.toString() }.toSet()).apply()
        } catch (_: Throwable) {
        }
    }
}
