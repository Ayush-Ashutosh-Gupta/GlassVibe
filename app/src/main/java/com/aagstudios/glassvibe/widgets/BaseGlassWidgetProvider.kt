package com.aagstudios.glassvibe.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameStore
import com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore

abstract class BaseGlassWidgetProvider(
    private val category: WidgetCategory,
    private val defaultLayoutResId: Int
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val simpleName = this::class.java.simpleName
        GlassWidgetLogger.info(
            context,
            simpleName,
            "onUpdate called for ${appWidgetIds.size} ids: ${appWidgetIds.joinToString()}"
        )
        for (appWidgetId in appWidgetIds) {
            updateInstance(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = appWidgetId,
                providerSimpleName = simpleName,
                fallbackCategory = category,
                layoutResOverride = defaultLayoutResId
            )
            IosWidgetUpdateScheduler.schedule(context, appWidgetId)
        }
        GlassWidgetFlowTicker.ensureRefreshJobScheduled(context)
        WidgetMotionService.ensureRunning(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val simpleName = this::class.java.simpleName
        val (slotW, slotH) = resolveSlotSizeDp(context, newOptions)
        GlassWidgetLogger.info(
            context,
            simpleName,
            "onAppWidgetOptionsChanged ${slotW}x${slotH}dp",
            appWidgetId
        )
        GlassWidgetStore.updateInstanceSize(context, appWidgetId, slotW, slotH)

        updateInstance(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetId = appWidgetId,
            providerSimpleName = simpleName,
            fallbackCategory = category,
            layoutResOverride = defaultLayoutResId,
            bypassCache = true
        )
        IosWidgetUpdateScheduler.schedule(context, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_CONFIGURATION_CHANGED) {
            val simpleName = this::class.java.simpleName
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, this::class.java))
            for (appWidgetId in ids) {
                updateInstance(
                    context = context,
                    appWidgetManager = manager,
                    appWidgetId = appWidgetId,
                    providerSimpleName = simpleName,
                    fallbackCategory = category,
                    layoutResOverride = defaultLayoutResId,
                    bypassCache = true
                )
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val simpleName = this::class.java.simpleName
        for (appWidgetId in appWidgetIds) {
            GlassWidgetLogger.info(context, simpleName, "onDeleted", appWidgetId)
            GlassWidgetStore.deleteInstance(context, appWidgetId)
            WidgetMiniGameStore.clearWidget(context, appWidgetId)
            IosGameStore.clearWidget(context, appWidgetId)
            IosShortcutStore.clearWidget(context, appWidgetId)
            IosWidgetUpdateScheduler.cancel(context, appWidgetId)
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        GlassWidgetLogger.info(context, this::class.java.simpleName, "onEnabled (first instance active)")
        GlassWidgetFlowTicker.ensureRefreshJobScheduled(context)
        WidgetMotionService.ensureRunning(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        GlassWidgetLogger.info(context, this::class.java.simpleName, "onDisabled (no instances for provider)")
        if (!GlassWidgetStore.hasAnyActiveWidgets(context)) {
            GlassWidgetFlowTicker.cancelRefreshJob(context)
            IosWidgetUpdateScheduler.cancelAll(context)
            WidgetMotionService.stop(context)
        } else {
            WidgetMotionService.ensureRunning(context)
        }
    }

    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) {
        super.onRestored(context, oldWidgetIds, newWidgetIds)
        val simpleName = this::class.java.simpleName
        val count = minOf(oldWidgetIds.size, newWidgetIds.size)
        for (i in 0 until count) {
            IosShortcutStore.migrateWidget(context, oldWidgetIds[i], newWidgetIds[i])
            val oldConfig = GlassWidgetStore.getInstanceOrNull(context, oldWidgetIds[i])
            if (oldConfig != null) {
                GlassWidgetStore.saveInstance(
                    context = context,
                    appWidgetId = newWidgetIds[i],
                    widgetId = oldConfig.widgetId,
                    customization = oldConfig.customization,
                    widthDp = oldConfig.widthDp,
                    heightDp = oldConfig.heightDp,
                    sync = true
                )
                GlassWidgetStore.deleteInstance(context, oldWidgetIds[i])
                WidgetMiniGameStore.migrateWidget(context, oldWidgetIds[i], newWidgetIds[i])
                IosGameStore.migrateWidget(context, oldWidgetIds[i], newWidgetIds[i])
                IosWidgetUpdateScheduler.cancel(context, oldWidgetIds[i])
                IosWidgetUpdateScheduler.schedule(context, newWidgetIds[i])
                GlassWidgetLogger.info(
                    context,
                    simpleName,
                    "onRestored migrated config from #${oldWidgetIds[i]} -> #${newWidgetIds[i]}",
                    newWidgetIds[i]
                )
            }
        }
    }

    companion object {

        fun resolveSlotSizeDp(
            isLandscape: Boolean,
            minW: Int,
            maxW: Int,
            minH: Int,
            maxH: Int,
            fallbackW: Int = 220,
            fallbackH: Int = 110
        ): Pair<Int, Int> {
            val rawW = if (isLandscape) {
                if (maxW > 40) maxW else if (minW > 40) minW else fallbackW
            } else {
                if (minW > 40) minW else fallbackW
            }
            val rawH = if (isLandscape) {
                if (minH > 40) minH else fallbackH
            } else {
                if (maxH > 40) maxH else if (minH > 40) minH else fallbackH
            }
            return rawW.coerceIn(90, 620) to rawH.coerceIn(70, 620)
        }

        fun resolveSlotSizeDp(
            context: Context,
            options: Bundle?,
            fallbackW: Int = 220,
            fallbackH: Int = 110
        ): Pair<Int, Int> {
            if (options == null) return fallbackW.coerceIn(90, 620) to fallbackH.coerceIn(70, 620)
            val isLandscape = try {
                context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            } catch (_: Exception) {
                false
            }
            return resolveSlotSizeDp(
                isLandscape = isLandscape,
                minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0),
                maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0),
                minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0),
                maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0),
                fallbackW = fallbackW,
                fallbackH = fallbackH
            )
        }

        fun updateInstance(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            providerSimpleName: String,
            fallbackCategory: WidgetCategory,
            layoutResOverride: Int? = null,
            wavePhase: Float? = null,
            bypassCache: Boolean = false
        ): Boolean {
            if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
                GlassWidgetLogger.error(context, providerSimpleName, "updateInstance skipped: INVALID_APPWIDGET_ID")
                return false
            }

            return try {
                val options = try {
                    appWidgetManager.getAppWidgetOptions(appWidgetId)
                } catch (_: Exception) {
                    null
                }
                if (options != null) {
                    val hasBounds = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) > 40 &&
                        (options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) > 40 ||
                            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) > 40)
                    if (hasBounds) {
                        val (slotW, slotH) = resolveSlotSizeDp(context, options)
                        GlassWidgetStore.updateInstanceSize(context, appWidgetId, slotW, slotH)
                    }
                }

                val (widget, rawInstanceConfig) = GlassWidgetStore.resolveOrBindInstance(
                    context = context,
                    appWidgetId = appWidgetId,
                    providerSimpleName = providerSimpleName,
                    fallbackCategory = fallbackCategory
                )
                // Widgets follow the active theme palette and dark/light mode:
                // stamp it on every build so launcher output matches the in-app choice.
                val instanceConfig = rawInstanceConfig.copy(
                    customization = WidgetThemeResolver.stamp(context, rawInstanceConfig.customization)
                )
                val sysData = RealSystemDataProvider.snapshotAll(context)

                // Try primary bounded resolution; if Binder rejects RemoteViews size, retry at 0.55x scale
                val scales = floatArrayOf(1.0f, 0.55f)
                var lastError: Throwable? = null
                for (scale in scales) {
                    try {
                        val views = HybridWidgetRemoteViewsBinder.buildRemoteViews(
                            context = context,
                            appWidgetId = appWidgetId,
                            widget = widget,
                            instanceConfig = instanceConfig,
                            sysData = sysData,
                            scaleMultiplier = scale,
                            bypassCache = bypassCache
                        )
                        appWidgetManager.updateAppWidget(appWidgetId, views)
                        GlassWidgetLogger.info(
                            context,
                            providerSimpleName,
                            "updateAppWidget OK hybrid widget='${widget.id}' scale=$scale",
                            appWidgetId
                        )
                        return true
                    } catch (ipcError: Throwable) {
                        lastError = ipcError
                        GlassWidgetLogger.warn(
                            context,
                            providerSimpleName,
                            "updateAppWidget failed at scale=$scale (${ipcError::class.java.simpleName}: ${ipcError.message})",
                            appWidgetId
                        )
                    }
                }

                GlassWidgetLogger.error(
                    context,
                    providerSimpleName,
                    "updateAppWidget failed after downscale retry",
                    lastError,
                    appWidgetId
                )
                false
            } catch (e: Throwable) {
                GlassWidgetLogger.error(
                    context,
                    providerSimpleName,
                    "updateInstance crashed",
                    e,
                    appWidgetId
                )
                false
            }
        }

        const val EXTRA_OPEN_APP_WIDGET_ID = "open_app_widget_id"
        const val EXTRA_OPEN_WIDGET_ID = "open_widget_id"
        const val EXTRA_OPEN_GAME_ID = "open_game_id"
        const val EXTRA_OPEN_QUICK_TOOL = "open_quick_tool"
    }
}
