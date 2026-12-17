package com.aagstudios.glassvibe.widgets.shared.ios

import android.content.Context
import java.util.concurrent.atomic.AtomicLong

/**
 * Persistent storage for the Phase 6 game widgets. One encoded [IosGameState] per
 * appWidgetId, so a board survives widget redraws, launcher restarts and device reboots.
 */
object IosGameStore {

    private const val PREFS = "glassvibe_ios_games"
    private const val KEY_PREFIX = "game_"

    private val version = AtomicLong(0L)

    fun storeVersion(): Long = version.get()

    private fun key(appWidgetId: Int): String = KEY_PREFIX + appWidgetId

    fun load(context: Context, appWidgetId: Int, widgetId: String): IosGameState? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val state = IosGameEngine.decode(prefs.getString(key(appWidgetId), null)) ?: return null
        return if (state.widgetId == widgetId) state else null
    }

    fun save(context: Context, appWidgetId: Int, state: IosGameState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(key(appWidgetId), IosGameEngine.encode(state))
            .commit()
        version.incrementAndGet()
    }

    fun clearWidget(context: Context, appWidgetId: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(key(appWidgetId))
            .commit()
        version.incrementAndGet()
    }

    fun migrateWidget(context: Context, oldAppWidgetId: Int, newAppWidgetId: Int) {
        if (oldAppWidgetId == newAppWidgetId) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val state = IosGameEngine.decode(prefs.getString(key(oldAppWidgetId), null)) ?: return
        prefs.edit()
            .putString(key(newAppWidgetId), IosGameEngine.encode(state))
            .remove(key(oldAppWidgetId))
            .commit()
        version.incrementAndGet()
    }
}
