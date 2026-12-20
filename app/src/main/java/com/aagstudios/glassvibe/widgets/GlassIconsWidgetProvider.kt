package com.aagstudios.glassvibe.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore

/**
 * Phase 7: one static glass app shortcut widget provider for every installed launchable app.
 * Taps open the real app; there is no ticking, no scheduler job and no motion service.
 * Redraws only on config changes, size changes and package install/remove/replace.
 */
class GlassIconsWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.LIFESTYLE,
    defaultLayoutResId = R.layout.widget_hybrid_games_kit
) {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            if (IosShortcutStore.load(context, appWidgetId) == null &&
                GlassWidgetStore.getInstanceOrNull(context, appWidgetId) == null
            ) {
                GlassWidgetStore.saveInstance(
                    context = context,
                    appWidgetId = appWidgetId,
                    widgetId = WIDGET_ID,
                    customization = WidgetCustomization(),
                    sync = true
                )
            }
            updateInstance(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = appWidgetId,
                providerSimpleName = this::class.java.simpleName,
                fallbackCategory = WidgetCategory.LIFESTYLE,
                layoutResOverride = R.layout.widget_hybrid_games_kit
            )
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val (slotW, slotH) = resolveSlotSizeDp(context, newOptions)
        GlassWidgetStore.updateInstanceSize(context, appWidgetId, slotW, slotH)
        updateInstance(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetId = appWidgetId,
            providerSimpleName = this::class.java.simpleName,
            fallbackCategory = WidgetCategory.LIFESTYLE,
            layoutResOverride = R.layout.widget_hybrid_games_kit,
            bypassCache = true
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_PACKAGE_REMOVED -> {
                val pkg = intent.data?.schemeSpecificPart?.takeIf { it.isNotBlank() }
                if (pkg != null) {
                    try {
                        com.aagstudios.glassvibe.launcher.GlassIconCustomizer.removeApp(context, pkg)
                    } catch (_: Throwable) {
                    }
                    IosShortcutStore.clearWidgetsForPackage(context, pkg)
                }
                redrawAll(context)
            }
            Intent.ACTION_CONFIGURATION_CHANGED,
            Intent.ACTION_PACKAGE_ADDED,
            Intent.ACTION_PACKAGE_REPLACED -> redrawAll(context)
        }
    }

    override fun onEnabled(context: Context) {
        // Static shortcut icons need no ticker and no motion service.
    }

    override fun onDisabled(context: Context) {
        // Static shortcut icons need no ticker and no motion service.
    }

    private fun redrawAll(context: Context) {
        try {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(context, GlassIconsWidgetProvider::class.java))
            for (id in ids) {
                updateInstance(
                    context = context,
                    appWidgetManager = mgr,
                    appWidgetId = id,
                    providerSimpleName = this::class.java.simpleName,
                    fallbackCategory = WidgetCategory.LIFESTYLE,
                    layoutResOverride = R.layout.widget_hybrid_games_kit,
                    bypassCache = true
                )
            }
        } catch (_: Throwable) {
        }
    }

    companion object {
        const val WIDGET_ID = "shortcut_glass_icon"
    }
}
