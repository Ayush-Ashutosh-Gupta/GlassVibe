package com.aagstudios.glassvibe.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.aagstudios.glassvibe.repository.NetworkDataRepository
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles the per-widget refresh alarm for the iOS kit widgets.
 * Updates only the widget that owns the alarm, then reschedules its next tick.
 */
class IosWidgetAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != IosWidgetUpdateScheduler.ACTION_IOS_WIDGET_TICK) return
        val appContext = context.applicationContext ?: context
        val appWidgetId = resolveWidgetId(intent)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val instance = GlassWidgetStore.getInstanceOrNull(appContext, appWidgetId)
                if (instance == null || !IosWidgetRouting.isKitWidget(instance.widgetId)) {
                    IosWidgetUpdateScheduler.cancel(appContext, appWidgetId)
                    return@launch
                }
                val cadence = IosWidgetUpdateScheduler.cadenceFor(instance.widgetId)
                if (cadence == null) {
                    IosWidgetUpdateScheduler.cancel(appContext, appWidgetId)
                    return@launch
                }
                if (IosWidgetRouting.isWeather(instance.widgetId)) {
                    try {
                        NetworkDataRepository.refreshAllIfStale(appContext)
                    } catch (_: Throwable) {
                    }
                }
                val manager = AppWidgetManager.getInstance(appContext)
                val updated = try {
                    GlassWidgetFlowTicker.updateSingleWidget(
                        context = appContext,
                        appWidgetManager = manager,
                        appWidgetId = appWidgetId,
                        bypassCache = cadence != IosWidgetUpdateScheduler.Cadence.SECONDS_1
                    )
                } catch (_: Throwable) {
                    false
                }
                if (updated) {
                    IosWidgetUpdateScheduler.scheduleInternal(
                        appContext,
                        appWidgetId,
                        cadence,
                        System.currentTimeMillis()
                    )
                } else {
                    IosWidgetUpdateScheduler.cancel(appContext, appWidgetId)
                }
            } catch (_: Throwable) {
                IosWidgetUpdateScheduler.cancel(appContext, appWidgetId)
            } finally {
                try {
                    pendingResult.finish()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun resolveWidgetId(intent: Intent): Int {
        val extra = intent.getIntExtra(
            IosWidgetUpdateScheduler.EXTRA_APP_WIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (extra != AppWidgetManager.INVALID_APPWIDGET_ID) return extra
        val data: Uri? = intent.data
        return data?.lastPathSegment?.toIntOrNull() ?: AppWidgetManager.INVALID_APPWIDGET_ID
    }
}
