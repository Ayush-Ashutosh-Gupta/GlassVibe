package com.aagstudios.glassvibe.widgets

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WidgetDiagnosticEntry(
    val timestampMs: Long,
    val level: String,
    val tag: String,
    val appWidgetId: Int?,
    val message: String
) {
    fun formattedTime(): String {
        val sdf = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        return sdf.format(Date(timestampMs))
    }
}

/**
 * Structured diagnostic logger for all home-screen widget lifecycle events:
 * provider init, configuration launch/save, appWidgetId binding, bitmap render,
 * RemoteViews IPC updates, resizing, restoration, deletion, and failures.
 */
object GlassWidgetLogger {

    private const val LOG_TAG = "GlassVibeWidget"
    private const val PREFS_NAME = "glass_widget_diagnostics_v1"
    private const val KEY_ENTRIES = "diag_entries"
    private const val MAX_ENTRIES = 80

    private val lock = Any()
    private val memoryBuffer = ArrayDeque<WidgetDiagnosticEntry>(MAX_ENTRIES)
    private val _entries = MutableStateFlow<List<WidgetDiagnosticEntry>>(emptyList())
    val entries: StateFlow<List<WidgetDiagnosticEntry>> = _entries.asStateFlow()

    fun info(context: Context?, source: String, message: String, appWidgetId: Int? = null) {
        record(context, "INFO", source, message, appWidgetId, null)
    }

    fun warn(context: Context?, source: String, message: String, appWidgetId: Int? = null) {
        record(context, "WARN", source, message, appWidgetId, null)
    }

    fun error(
        context: Context?,
        source: String,
        message: String,
        throwable: Throwable? = null,
        appWidgetId: Int? = null
    ) {
        val fullMsg = if (throwable != null) {
            "$message (${throwable::class.java.simpleName}: ${throwable.message})"
        } else {
            message
        }
        record(context, "ERROR", source, fullMsg, appWidgetId, throwable)
    }

    fun getLogs(context: Context): List<WidgetDiagnosticEntry> {
        synchronized(lock) {
            if (memoryBuffer.isEmpty()) {
                loadFromPrefsLocked(context)
            }
            return memoryBuffer.toList().asReversed()
        }
    }

    fun clear(context: Context) {
        synchronized(lock) {
            memoryBuffer.clear()
            _entries.value = emptyList()
            try {
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .remove(KEY_ENTRIES)
                    .apply()
            } catch (_: Throwable) {
            }
        }
    }

    private fun record(
        context: Context?,
        level: String,
        source: String,
        message: String,
        appWidgetId: Int?,
        throwable: Throwable?
    ) {
        val idPrefix = if (appWidgetId != null) "[#$appWidgetId] " else ""
        val logLine = "[$source] $idPrefix$message"
        try {
            when (level) {
                "ERROR" -> Log.e(LOG_TAG, logLine, throwable)
                "WARN" -> Log.w(LOG_TAG, logLine)
                else -> Log.i(LOG_TAG, logLine)
            }
        } catch (_: Throwable) {
            // Safe when executed inside pure JVM unit tests without android.util.Log mock
        }

        val entry = WidgetDiagnosticEntry(
            timestampMs = System.currentTimeMillis(),
            level = level,
            tag = source,
            appWidgetId = appWidgetId,
            message = message
        )

        synchronized(lock) {
            if (context != null && memoryBuffer.isEmpty()) {
                loadFromPrefsLocked(context)
            }
            while (memoryBuffer.size >= MAX_ENTRIES) {
                memoryBuffer.removeFirst()
            }
            memoryBuffer.addLast(entry)
            val snapshot = memoryBuffer.toList().asReversed()
            _entries.value = snapshot
            if (context != null) {
                persistLocked(context, memoryBuffer.toList())
            }
        }
    }

    private fun loadFromPrefsLocked(context: Context) {
        try {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_ENTRIES, null) ?: return
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                memoryBuffer.addLast(
                    WidgetDiagnosticEntry(
                        timestampMs = obj.optLong("ts", 0L),
                        level = obj.optString("lvl", "INFO"),
                        tag = obj.optString("tag", "Widget"),
                        appWidgetId = if (obj.has("id") && !obj.isNull("id")) obj.optInt("id") else null,
                        message = obj.optString("msg", "")
                    )
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun persistLocked(context: Context, list: List<WidgetDiagnosticEntry>) {
        try {
            val arr = JSONArray()
            for (e in list) {
                arr.put(
                    JSONObject().apply {
                        put("ts", e.timestampMs)
                        put("lvl", e.level)
                        put("tag", e.tag)
                        if (e.appWidgetId != null) put("id", e.appWidgetId)
                        put("msg", e.message)
                    }
                )
            }
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ENTRIES, arr.toString())
                .apply()
        } catch (_: Throwable) {
        }
    }
}
