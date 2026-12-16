package com.aagstudios.glassvibe.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restores and refreshes all installed home-screen widgets and Live 2.0 activities after device reboot,
 * app updates, timezone/date changes, or charger connect/disconnect events.
 */
class GlassWidgetBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        GlassWidgetLogger.info(context, "GlassWidgetBootReceiver", "Received action=$action")
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED -> {
                when (action) {
                    Intent.ACTION_POWER_CONNECTED -> GlassVibeLiveManager.onPowerChanged(context, true)
                    Intent.ACTION_POWER_DISCONNECTED -> GlassVibeLiveManager.onPowerChanged(context, false)
                    else -> GlassVibeLiveManager.refresh(context)
                }
                if (GlassWidgetStore.hasAnyActiveWidgets(context)) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.Default).launch {
                        try {
                            GlassWidgetFlowTicker.updateAllWidgetsNow(context)
                            IosWidgetUpdateScheduler.rescheduleAll(context)
                            GlassWidgetFlowTicker.ensureRefreshJobScheduled(context)
                            WidgetMotionService.ensureRunning(context)
                            if (action == Intent.ACTION_POWER_CONNECTED || action == Intent.ACTION_POWER_DISCONNECTED) {
                                GlassWidgetFlowTicker.triggerChargingSloshForPowerWidgets(context)
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                } else {
                    GlassWidgetFlowTicker.cancelRefreshJob(context)
                    IosWidgetUpdateScheduler.cancelAll(context)
                    WidgetMotionService.stop(context)
                }
            }
        }
    }
}
