package com.aagstudios.glassvibe.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.model.WidgetCategory

class GlassGamesWidgetProvider : BaseGlassWidgetProvider(
    category = WidgetCategory.GAMES,
    defaultLayoutResId = R.layout.widget_hybrid_games
) {
    companion object {
        fun refreshAll(context: Context) {
            try {
                val appCtx = context.applicationContext
                val mgr = AppWidgetManager.getInstance(appCtx) ?: return
                val ids = mgr.getAppWidgetIds(ComponentName(appCtx, GlassGamesWidgetProvider::class.java))
                for (id in ids) {
                    updateInstance(
                        context = appCtx,
                        appWidgetManager = mgr,
                        appWidgetId = id,
                        providerSimpleName = GlassGamesWidgetProvider::class.java.simpleName,
                        fallbackCategory = WidgetCategory.GAMES,
                        layoutResOverride = R.layout.widget_hybrid_games,
                        bypassCache = true
                    )
                }
            } catch (_: Throwable) {
            }
        }
    }
}
