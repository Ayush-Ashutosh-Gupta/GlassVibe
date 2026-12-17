package com.aagstudios.glassvibe.repository

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import com.aagstudios.glassvibe.live.ActiveGameSession
import com.aagstudios.glassvibe.live.LiveAnimationIntensity
import com.aagstudios.glassvibe.live.LiveGlassAppearance
import com.aagstudios.glassvibe.live.LivePositionPref
import com.aagstudios.glassvibe.live.LivePreferences
import com.aagstudios.glassvibe.live.LivePresentationPref
import com.aagstudios.glassvibe.model.BirthdayTarget
import com.aagstudios.glassvibe.model.CountdownTarget
import com.aagstudios.glassvibe.model.CountdownTimerState
import com.aagstudios.glassvibe.model.CryptoAssetQuote
import com.aagstudios.glassvibe.model.DailyStreakInfo
import com.aagstudios.glassvibe.model.ExpenseEntry
import com.aagstudios.glassvibe.model.FinanceSnapshot
import com.aagstudios.glassvibe.model.HabitEntry
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.model.NamedCustomizationPreset
import com.aagstudios.glassvibe.model.PerformanceMode
import com.aagstudios.glassvibe.model.PersonalCardInfo
import com.aagstudios.glassvibe.model.PomodoroState
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.RealCryptoInfo
import com.aagstudios.glassvibe.model.RealWeatherInfo
import com.aagstudios.glassvibe.model.ReminderEntry
import com.aagstudios.glassvibe.model.StopwatchState
import com.aagstudios.glassvibe.model.TodoItem
import com.aagstudios.glassvibe.model.WeatherForecastDay
import com.aagstudios.glassvibe.model.WeatherForecastHour
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object UserPreferencesRepository {
    private const val PREFS_NAME = "glassvibe_user_data"
    private const val KEY_FAVORITES = "favorite_widget_ids"
    private const val KEY_RECENT = "recent_widget_ids"
    private const val KEY_TODOS = "todos_json"
    private const val KEY_NOTE = "quick_note_text"
    private const val KEY_NOTE_PINNED = "note_pinned"
    private const val KEY_HABITS = "habits_json"
    private const val KEY_POMODORO = "pomodoro_json"
    private const val KEY_TIMER_JSON = "timer_state_json"
    private const val KEY_WATER_ML = "water_ml_today"
    private const val KEY_WATER_GOAL = "water_goal_ml"
    private const val KEY_WATER_DAY = "water_day_key"
    private const val KEY_GOALS_DONE = "daily_goals_done"
    private const val KEY_GOALS_TOTAL = "daily_goals_total"
    private const val KEY_COUNTDOWN_TITLE = "countdown_title"
    private const val KEY_COUNTDOWN_MS = "countdown_ms"
    private const val KEY_PHOTO_PATH = "custom_photo_path"
    private const val KEY_SHORTCUTS = "shortcuts_json"
    private const val KEY_WEATHER_CACHE = "weather_cache_json"
    private const val KEY_CRYPTO_CACHE = "crypto_cache_json"
    private const val KEY_WEATHER_CITY = "weather_city"
    private const val KEY_WEATHER_LAT = "weather_lat"
    private const val KEY_WEATHER_LON = "weather_lon"
    private const val KEY_STEP_BASELINE = "step_baseline"
    private const val KEY_STEP_BASELINE_DAY = "step_baseline_day"
    private const val KEY_STEP_LATEST = "step_latest_today"
    private const val KEY_CUSTOM_PRESETS = "custom_widget_presets_json"
    private const val KEY_PERSONAL_CARD = "personal_card_json"
    private const val KEY_REMINDER_TITLE = "reminder_card_title"
    private const val KEY_REMINDER_DONE = "reminder_card_done"
    private const val KEY_REMINDERS = "reminders_json"
    private const val KEY_PERFORMANCE_MODE = "performance_mode"
    private const val KEY_STOPWATCH_JSON = "stopwatch_state_json"
    private const val KEY_STREAK_JSON = "daily_streak_json"
    private const val KEY_LIVE_NOTIF_ENABLED = "live_notif_enabled"
    private const val KEY_LIVE_OVERLAY_OPT_IN = "live_overlay_opt_in"
    private const val KEY_AMBIENT_ACCENT_INDEX = "ambient_accent_index"
    private const val KEY_FOCUS_COMPLETED_MS = "focus_completed_epoch_ms"
    private const val KEY_ACTIVE_GAME_JSON = "active_game_session_json"
    private const val KEY_LIVE_PREFS_JSON = "live_preferences_json"
    private const val KEY_FIN_BUDGET = "finance_monthly_budget"
    private const val KEY_FIN_SAVINGS_TARGET = "finance_savings_target"
    private const val KEY_FIN_SAVINGS_CURRENT = "finance_savings_current"
    private const val KEY_FIN_EXPENSES_JSON = "finance_expenses_json"
    private const val KEY_BIRTHDAY_TITLE = "birthday_title"
    private const val KEY_BIRTHDAY_DAY = "birthday_day"
    private const val KEY_BIRTHDAY_MONTH = "birthday_month"
    private const val KEY_BIRTHDAY_YEAR = "birthday_year"
    private const val KEY_TORCH_ON = "torch_on_state"

    private val _dataVersion = MutableStateFlow(0L)
    val dataVersion: StateFlow<Long> = _dataVersion.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun bumpVersion() {
        _dataVersion.value = System.currentTimeMillis()
    }

    private fun currentBootCount(context: Context): Int =
        runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
        }.getOrDefault(0)

    // ---- Favorites & Recent ----
    fun getFavorites(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()

    fun toggleFavorite(context: Context, widgetId: String): Boolean {
        val current = getFavorites(context).toMutableSet()
        val added = if (current.contains(widgetId)) {
            current.remove(widgetId)
            false
        } else {
            current.add(widgetId)
            true
        }
        prefs(context).edit().putStringSet(KEY_FAVORITES, current).apply()
        bumpVersion()
        return added
    }

    fun getRecentlyUsed(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_RECENT, "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }
    }

    fun recordWidgetUsed(context: Context, widgetId: String) {
        val list = getRecentlyUsed(context).toMutableList()
        list.remove(widgetId)
        list.add(0, widgetId)
        val trimmed = list.take(12)
        prefs(context).edit().putString(KEY_RECENT, trimmed.joinToString(",")).apply()
        bumpVersion()
    }

    // ---- Todos ----
    fun hasSavedTodos(context: Context): Boolean = prefs(context).contains(KEY_TODOS)

    fun getTodos(context: Context): List<TodoItem> {
        val raw = prefs(context).getString(KEY_TODOS, null)
        if (raw.isNullOrBlank()) {
            return listOf(
                TodoItem("t1", "Customize home screen glass", false),
                TodoItem("t2", "Hydrate 2,500 ml today", false),
                TodoItem("t3", "25 min deep focus sprint", false)
            )
        }
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                TodoItem(
                    id = obj.getString("id"),
                    text = obj.getString("text"),
                    isDone = obj.getBoolean("done")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveTodos(context: Context, items: List<TodoItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("text", item.text)
                put("done", item.isDone)
            })
        }
        prefs(context).edit().putString(KEY_TODOS, arr.toString()).apply()
        bumpVersion()
    }

    fun toggleTodo(context: Context, index: Int) {
        val list = getTodos(context).toMutableList()
        if (index in list.indices) {
            list[index] = list[index].copy(isDone = !list[index].isDone)
            saveTodos(context, list)
        }
    }

    fun addTodo(context: Context, text: String) {
        if (text.isBlank()) return
        val list = getTodos(context).toMutableList()
        list.add(0, TodoItem("t_${System.currentTimeMillis()}", text.trim(), false))
        saveTodos(context, list.take(12))
    }

    // ---- Quick Note ----
    fun getQuickNote(context: Context): String =
        prefs(context).getString(KEY_NOTE, "Tap Customize to edit your glass note or pin reminders.") ?: ""

    fun saveQuickNote(context: Context, note: String) {
        prefs(context).edit().putString(KEY_NOTE, note.take(300)).apply()
        bumpVersion()
    }

    fun getNotePinned(context: Context): Boolean = prefs(context).getBoolean(KEY_NOTE_PINNED, false)

    fun saveNotePinned(context: Context, pinned: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTE_PINNED, pinned).apply()
        bumpVersion()
    }

    // ---- Habits ----
    fun getHabits(context: Context): List<HabitEntry> {
        val raw = prefs(context).getString(KEY_HABITS, null)
        if (raw.isNullOrBlank()) {
            return listOf(
                HabitEntry("h1", "Morning Walk", false, 3),
                HabitEntry("h2", "Read 20 mins", true, 7),
                HabitEntry("h3", "Mindful Break", false, 4)
            )
        }
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HabitEntry(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    completedToday = o.getBoolean("done"),
                    streakDays = o.getInt("streak")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun toggleHabit(context: Context, index: Int) {
        val list = getHabits(context).toMutableList()
        if (index in list.indices) {
            val h = list[index]
            val nowDone = !h.completedToday
            val newStreak = if (nowDone) h.streakDays + 1 else (h.streakDays - 1).coerceAtLeast(0)
            list[index] = h.copy(completedToday = nowDone, streakDays = newStreak)
            val arr = JSONArray()
            list.forEach { item ->
                arr.put(JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("done", item.completedToday)
                    put("streak", item.streakDays)
                })
            }
            prefs(context).edit().putString(KEY_HABITS, arr.toString()).apply()
            bumpVersion()
        }
    }

    // ---- Pomodoro ----
    fun getPomodoroState(context: Context, nowWallMs: Long = System.currentTimeMillis()): PomodoroState {
        val raw = prefs(context).getString(KEY_POMODORO, null) ?: return PomodoroState()
        return try {
            val o = JSONObject(raw)
            val isRunning = o.optBoolean("running", false)
            val endMs = o.optLong("endMs", 0L)
            val durationMin = o.optInt("durMin", 25)
            val completed = o.optInt("doneCount", 0)
            val storedRem = o.optInt("remSec", durationMin * 60)
            val effectiveRem = if (isRunning && endMs > 0L) {
                ((endMs - nowWallMs) / 1000L).toInt().coerceAtLeast(0)
            } else {
                storedRem
            }
            if (isRunning && effectiveRem == 0) {
                val finished = PomodoroState(
                    durationMinutes = durationMin,
                    remainingSeconds = durationMin * 60,
                    isRunning = false,
                    endTimestampMs = 0L,
                    completedSessionsToday = completed + 1
                )
                prefs(context).edit().putLong(KEY_FOCUS_COMPLETED_MS, nowWallMs).apply()
                savePomodoroState(context, finished)
                finished
            } else {
                PomodoroState(durationMin, effectiveRem, isRunning, endMs, completed)
            }
        } catch (_: Exception) {
            PomodoroState()
        }
    }

    fun savePomodoroState(context: Context, state: PomodoroState) {
        val o = JSONObject().apply {
            put("durMin", state.durationMinutes)
            put("remSec", state.remainingSeconds)
            put("running", state.isRunning)
            put("endMs", state.endTimestampMs)
            put("doneCount", state.completedSessionsToday)
        }
        prefs(context).edit().putString(KEY_POMODORO, o.toString()).apply()
        bumpVersion()
    }

    fun togglePomodoro(context: Context): PomodoroState {
        val cur = getPomodoroState(context)
        val next = if (cur.isRunning) {
            cur.copy(isRunning = false, endTimestampMs = 0L)
        } else {
            val rem = if (cur.remainingSeconds <= 0) cur.durationMinutes * 60 else cur.remainingSeconds
            clearFocusCompletedTimestamp(context)
            cur.copy(
                remainingSeconds = rem,
                isRunning = true,
                endTimestampMs = System.currentTimeMillis() + rem * 1000L
            )
        }
        savePomodoroState(context, next)
        return next
    }

    fun resetPomodoro(context: Context): PomodoroState {
        val cur = getPomodoroState(context)
        clearFocusCompletedTimestamp(context)
        val next = cur.copy(
            remainingSeconds = cur.durationMinutes * 60,
            isRunning = false,
            endTimestampMs = 0L
        )
        savePomodoroState(context, next)
        return next
    }

    // ---- Countdown Timer ----
    fun getTimerState(context: Context, nowWallMs: Long = System.currentTimeMillis()): CountdownTimerState {
        val raw = prefs(context).getString(KEY_TIMER_JSON, null) ?: return CountdownTimerState()
        return try {
            val o = JSONObject(raw)
            val durationMin = o.optInt("durMin", 5).coerceIn(1, 180)
            val isRunning = o.optBoolean("running", false)
            val endMs = o.optLong("endMs", 0L)
            val storedRem = o.optInt("remSec", durationMin * 60).coerceIn(0, durationMin * 60)
            val finished = o.optBoolean("finished", false)
            if (isRunning && endMs > 0L) {
                val remMs = endMs - nowWallMs
                if (remMs <= 0L) {
                    val done = CountdownTimerState(
                        durationMinutes = durationMin,
                        remainingSeconds = 0,
                        isRunning = false,
                        endTimestampMs = 0L,
                        isFinished = true
                    )
                    saveTimerState(context, done)
                    done
                } else {
                    val remSec = ((remMs + 999L) / 1000L).toInt().coerceIn(0, durationMin * 60)
                    CountdownTimerState(durationMin, remSec, true, endMs, false)
                }
            } else {
                CountdownTimerState(durationMin, storedRem, false, 0L, finished && storedRem == 0)
            }
        } catch (_: Exception) {
            CountdownTimerState()
        }
    }

    fun saveTimerState(context: Context, state: CountdownTimerState) {
        val o = JSONObject().apply {
            put("durMin", state.durationMinutes)
            put("remSec", state.remainingSeconds)
            put("running", state.isRunning)
            put("endMs", state.endTimestampMs)
            put("finished", state.isFinished)
        }
        prefs(context).edit().putString(KEY_TIMER_JSON, o.toString()).apply()
        bumpVersion()
    }

    fun toggleTimer(context: Context, nowWallMs: Long = System.currentTimeMillis()): CountdownTimerState {
        val cur = getTimerState(context, nowWallMs)
        val next = when {
            cur.isRunning -> cur.copy(isRunning = false, endTimestampMs = 0L, isFinished = false)
            cur.remainingSeconds <= 0 || cur.isFinished -> {
                val full = cur.durationMinutes * 60
                cur.copy(
                    remainingSeconds = full,
                    isRunning = true,
                    endTimestampMs = nowWallMs + full * 1000L,
                    isFinished = false
                )
            }
            else -> cur.copy(
                isRunning = true,
                endTimestampMs = nowWallMs + cur.remainingSeconds * 1000L,
                isFinished = false
            )
        }
        saveTimerState(context, next)
        return next
    }

    fun resetTimer(context: Context): CountdownTimerState {
        val cur = getTimerState(context)
        val next = cur.copy(
            remainingSeconds = cur.durationMinutes * 60,
            isRunning = false,
            endTimestampMs = 0L,
            isFinished = false
        )
        saveTimerState(context, next)
        return next
    }

    fun getFocusCompletedTimestampMs(context: Context): Long =
        prefs(context).getLong(KEY_FOCUS_COMPLETED_MS, 0L)

    fun clearFocusCompletedTimestamp(context: Context) {
        if (prefs(context).contains(KEY_FOCUS_COMPLETED_MS)) {
            prefs(context).edit().remove(KEY_FOCUS_COMPLETED_MS).apply()
        }
    }

    // ---- Water Intake ----
    fun getWaterMl(context: Context): Pair<Int, Int> {
        val p = prefs(context)
        val savedDay = p.getString(KEY_WATER_DAY, "")
        val today = todayKey()
        val ml = if (savedDay == today) p.getInt(KEY_WATER_ML, 750) else 0
        val goal = p.getInt(KEY_WATER_GOAL, 2500)
        return ml to goal
    }

    fun adjustWaterMl(context: Context, deltaMl: Int): Int {
        val (cur, goal) = getWaterMl(context)
        val next = (cur + deltaMl).coerceIn(0, 6000)
        prefs(context).edit()
            .putString(KEY_WATER_DAY, todayKey())
            .putInt(KEY_WATER_ML, next)
            .putInt(KEY_WATER_GOAL, goal)
            .apply()
        bumpVersion()
        return next
    }

    // ---- Daily Goals & Countdown ----
    fun getDailyGoals(context: Context): Pair<Int, Int> {
        val p = prefs(context)
        return p.getInt(KEY_GOALS_DONE, 2) to p.getInt(KEY_GOALS_TOTAL, 5)
    }

    fun incrementDailyGoal(context: Context) {
        val (done, total) = getDailyGoals(context)
        val next = if (done >= total) 0 else done + 1
        prefs(context).edit().putInt(KEY_GOALS_DONE, next).apply()
        bumpVersion()
    }

    fun getCountdownTarget(context: Context): CountdownTarget {
        val p = prefs(context)
        val defaultMs = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 14)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
        }.timeInMillis
        return CountdownTarget(
            title = p.getString(KEY_COUNTDOWN_TITLE, "Project Launch") ?: "Project Launch",
            targetEpochMs = p.getLong(KEY_COUNTDOWN_MS, defaultMs)
        )
    }

    fun saveCountdownTarget(context: Context, title: String, targetEpochMs: Long) {
        prefs(context).edit()
            .putString(KEY_COUNTDOWN_TITLE, title.take(40))
            .putLong(KEY_COUNTDOWN_MS, targetEpochMs)
            .apply()
        bumpVersion()
    }

    // ---- Finance (budget, expenses, savings) ----
    fun getFinanceSnapshot(context: Context): FinanceSnapshot {
        val p = prefs(context)
        val expenses = ArrayList<ExpenseEntry>()
        val raw = p.getString(KEY_FIN_EXPENSES_JSON, null)
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    expenses.add(
                        ExpenseEntry(
                            id = o.optString("id", "exp_$i"),
                            title = o.optString("title", "Expense"),
                            amount = o.optDouble("amount", 0.0).coerceAtLeast(0.0),
                            category = o.optString("category", "General"),
                            timestampMs = o.optLong("timestampMs", 0L)
                        )
                    )
                }
            } catch (_: Exception) {}
        }
        return FinanceSnapshot(
            monthlyBudget = p.getFloat(KEY_FIN_BUDGET, 0f).toDouble().coerceAtLeast(0.0),
            expenses = expenses,
            savingsTarget = p.getFloat(KEY_FIN_SAVINGS_TARGET, 0f).toDouble().coerceAtLeast(0.0),
            savingsCurrent = p.getFloat(KEY_FIN_SAVINGS_CURRENT, 0f).toDouble().coerceAtLeast(0.0)
        )
    }

    fun addExpense(context: Context, title: String, amount: Double, category: String = "General"): ExpenseEntry? {
        if (!amount.isFinite() || amount <= 0.0) return null
        val entry = ExpenseEntry(
            id = java.util.UUID.randomUUID().toString(),
            title = title.trim().ifBlank { "Expense" }.take(48),
            amount = amount,
            category = category.trim().ifBlank { "General" }.take(24),
            timestampMs = System.currentTimeMillis()
        )
        val all = getFinanceSnapshot(context).expenses + entry
        saveExpenses(context, all.takeLast(300))
        return entry
    }

    fun deleteExpense(context: Context, id: String): Boolean {
        val all = getFinanceSnapshot(context).expenses
        val next = all.filterNot { it.id == id }
        if (next.size == all.size) return false
        saveExpenses(context, next)
        return true
    }

    private fun saveExpenses(context: Context, expenses: List<ExpenseEntry>) {
        val arr = JSONArray()
        expenses.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("title", e.title)
                    .put("amount", e.amount)
                    .put("category", e.category)
                    .put("timestampMs", e.timestampMs)
            )
        }
        prefs(context).edit().putString(KEY_FIN_EXPENSES_JSON, arr.toString()).apply()
        bumpVersion()
    }

    fun setBudget(context: Context, monthlyBudget: Double) {
        prefs(context).edit().putFloat(KEY_FIN_BUDGET, monthlyBudget.coerceAtLeast(0.0).toFloat()).apply()
        bumpVersion()
    }

    fun setSavingsTarget(context: Context, target: Double) {
        prefs(context).edit().putFloat(KEY_FIN_SAVINGS_TARGET, target.coerceAtLeast(0.0).toFloat()).apply()
        bumpVersion()
    }

    fun setSavingsCurrent(context: Context, current: Double) {
        prefs(context).edit().putFloat(KEY_FIN_SAVINGS_CURRENT, current.coerceAtLeast(0.0).toFloat()).apply()
        bumpVersion()
    }

    // ---- Birthday / anniversary countdown ----
    fun getBirthdayTarget(context: Context): BirthdayTarget {
        val p = prefs(context)
        return BirthdayTarget(
            title = p.getString(KEY_BIRTHDAY_TITLE, "") ?: "",
            dayOfMonth = p.getInt(KEY_BIRTHDAY_DAY, 0),
            month = p.getInt(KEY_BIRTHDAY_MONTH, 0),
            year = p.getInt(KEY_BIRTHDAY_YEAR, 0)
        )
    }

    fun setBirthdayTarget(context: Context, title: String, dayOfMonth: Int, month: Int, year: Int = 0) {
        prefs(context).edit()
            .putString(KEY_BIRTHDAY_TITLE, title.trim().take(32))
            .putInt(KEY_BIRTHDAY_DAY, dayOfMonth)
            .putInt(KEY_BIRTHDAY_MONTH, month)
            .putInt(KEY_BIRTHDAY_YEAR, year)
            .apply()
        bumpVersion()
    }

    fun clearBirthdayTarget(context: Context) {
        prefs(context).edit()
            .remove(KEY_BIRTHDAY_TITLE)
            .remove(KEY_BIRTHDAY_DAY)
            .remove(KEY_BIRTHDAY_MONTH)
            .remove(KEY_BIRTHDAY_YEAR)
            .apply()
        bumpVersion()
    }

    // ---- Torch state (real torch toggled via CameraManager) ----
    fun getTorchOn(context: Context): Boolean = prefs(context).getBoolean(KEY_TORCH_ON, false)

    fun setTorchOn(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(KEY_TORCH_ON, on).apply()
        bumpVersion()
    }

    // ---- Custom Photo Frame (copied to app-private filesDir so URI permissions never expire) ----
    fun saveWidgetPhotoFromUri(context: Context, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "widget_photos").apply { mkdirs() }
            val outFile = File(dir, "frame_photo.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                val bytes = input.readBytes()
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                val sampleSize = (maxDim / 800).coerceAtLeast(1)
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                if (bmp != null) {
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                    }
                    bmp.recycle()
                }
            }
            prefs(context).edit().putString(KEY_PHOTO_PATH, outFile.absolutePath).apply()
            bumpVersion()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun getCustomPhotoPath(context: Context): String? {
        val path = prefs(context).getString(KEY_PHOTO_PATH, null) ?: return null
        return if (File(path).exists()) path else null
    }

    // ---- Shortcuts ----
    fun getSavedShortcuts(context: Context): List<InstalledAppShortcut> {
        val raw = prefs(context).getString(KEY_SHORTCUTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                InstalledAppShortcut(o.getString("pkg"), o.getString("label"))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveShortcuts(context: Context, shortcuts: List<InstalledAppShortcut>) {
        val arr = JSONArray()
        shortcuts.take(6).forEach { s ->
            arr.put(JSONObject().apply {
                put("pkg", s.packageName)
                put("label", s.label)
            })
        }
        prefs(context).edit().putString(KEY_SHORTCUTS, arr.toString()).apply()
        bumpVersion()
    }

    // ---- Step Counter Daily Baseline ----
    fun recordHardwareStepTotal(context: Context, totalSinceBoot: Int): Int {
        val p = prefs(context)
        val today = todayKey()
        val savedDay = p.getString(KEY_STEP_BASELINE_DAY, "")
        var baseline = p.getInt(KEY_STEP_BASELINE, -1)
        if (savedDay != today || baseline < 0 || totalSinceBoot < baseline) {
            baseline = totalSinceBoot
            p.edit()
                .putString(KEY_STEP_BASELINE_DAY, today)
                .putInt(KEY_STEP_BASELINE, baseline)
                .apply()
        }
        val stepsToday = (totalSinceBoot - baseline).coerceAtLeast(0)
        p.edit().putInt(KEY_STEP_LATEST, stepsToday).apply()
        return stepsToday
    }

    fun getCachedStepsToday(context: Context): Int? {
        val p = prefs(context)
        return if (p.getString(KEY_STEP_BASELINE_DAY, "") == todayKey() && p.contains(KEY_STEP_LATEST)) {
            p.getInt(KEY_STEP_LATEST, 0)
        } else null
    }

    // ---- Weather Location & Cache ----
    fun getSavedWeatherLocation(context: Context): Triple<String, Double, Double>? {
        val p = prefs(context)
        val city = p.getString(KEY_WEATHER_CITY, null) ?: return null
        val lat = p.getFloat(KEY_WEATHER_LAT, 0f).toDouble()
        val lon = p.getFloat(KEY_WEATHER_LON, 0f).toDouble()
        if (lat == 0.0 && lon == 0.0) return null
        return Triple(city, lat, lon)
    }

    fun saveWeatherLocation(context: Context, city: String, lat: Double, lon: Double) {
        prefs(context).edit()
            .putString(KEY_WEATHER_CITY, city)
            .putFloat(KEY_WEATHER_LAT, lat.toFloat())
            .putFloat(KEY_WEATHER_LON, lon.toFloat())
            .apply()
        bumpVersion()
    }

    fun saveWeatherCache(context: Context, info: RealWeatherInfo) {
        val o = JSONObject().apply {
            put("city", info.cityName)
            put("lat", info.latitude)
            put("lon", info.longitude)
            info.temperatureC?.let { put("temp", it) }
            info.apparentTempC?.let { put("appTemp", it) }
            info.highTempC?.let { put("high", it) }
            info.lowTempC?.let { put("low", it) }
            info.humidityPercent?.let { put("hum", it) }
            info.windSpeedKmh?.let { put("wind", it) }
            info.windDirectionDeg?.let { put("windDir", it) }
            info.pressureHpa?.let { put("press", it) }
            info.uvIndex?.let { put("uv", it.toDouble()) }
            info.aqiUs?.let { put("aqi", it) }
            info.precipitationProb?.let { put("precip", it) }
            put("code", info.weatherCode)
            put("cond", info.conditionLabel)
            put("sunrise", info.sunriseTime)
            put("sunset", info.sunsetTime)
            put("updated", info.lastUpdatedMs)
            put("hourly", JSONArray().apply {
                info.hourly.forEach { h ->
                    put(JSONObject().apply {
                        put("lbl", h.hourLabel)
                        put("t", h.tempC)
                        put("c", h.weatherCode)
                    })
                }
            })
            put("weekly", JSONArray().apply {
                info.weekly.forEach { d ->
                    put(JSONObject().apply {
                        put("lbl", d.dayLabel)
                        put("hi", d.highC)
                        put("lo", d.lowC)
                        put("c", d.weatherCode)
                    })
                }
            })
        }
        prefs(context).edit().putString(KEY_WEATHER_CACHE, o.toString()).apply()
        bumpVersion()
    }

    fun getCachedWeather(context: Context): RealWeatherInfo {
        val raw = prefs(context).getString(KEY_WEATHER_CACHE, null) ?: return RealWeatherInfo()
        return try {
            val o = JSONObject(raw)
            val hourlyArr = o.optJSONArray("hourly") ?: JSONArray()
            val hourly = (0 until hourlyArr.length()).map { i ->
                val h = hourlyArr.getJSONObject(i)
                WeatherForecastHour(h.getString("lbl"), h.getInt("t"), h.getInt("c"))
            }
            val weeklyArr = o.optJSONArray("weekly") ?: JSONArray()
            val weekly = (0 until weeklyArr.length()).map { i ->
                val d = weeklyArr.getJSONObject(i)
                WeatherForecastDay(d.getString("lbl"), d.getInt("hi"), d.getInt("lo"), d.getInt("c"))
            }
            RealWeatherInfo(
                cityName = o.optString("city", "Local Weather"),
                latitude = o.optDouble("lat", 0.0),
                longitude = o.optDouble("lon", 0.0),
                temperatureC = if (o.has("temp")) o.getInt("temp") else null,
                apparentTempC = if (o.has("appTemp")) o.getInt("appTemp") else null,
                highTempC = if (o.has("high")) o.getInt("high") else null,
                lowTempC = if (o.has("low")) o.getInt("low") else null,
                humidityPercent = if (o.has("hum")) o.getInt("hum") else null,
                windSpeedKmh = if (o.has("wind")) o.getInt("wind") else null,
                windDirectionDeg = if (o.has("windDir")) o.getInt("windDir") else null,
                pressureHpa = if (o.has("press")) o.getInt("press") else null,
                uvIndex = if (o.has("uv")) o.getDouble("uv").toFloat() else null,
                aqiUs = if (o.has("aqi")) o.getInt("aqi") else null,
                precipitationProb = if (o.has("precip")) o.getInt("precip") else null,
                weatherCode = o.optInt("code", 0),
                conditionLabel = o.optString("cond", "Clear"),
                sunriseTime = o.optString("sunrise", "--:--"),
                sunsetTime = o.optString("sunset", "--:--"),
                hourly = hourly,
                weekly = weekly,
                lastUpdatedMs = o.optLong("updated", 0L),
                isConfigured = true,
                isStaleOrOffline = false
            )
        } catch (_: Exception) {
            RealWeatherInfo()
        }
    }

    // ---- Crypto Cache ----
    fun saveCryptoCache(context: Context, info: RealCryptoInfo) {
        val o = JSONObject().apply {
            put("updated", info.lastUpdatedMs)
            put("status", info.statusText)
            put("quotes", JSONArray().apply {
                info.quotes.forEach { q ->
                    put(JSONObject().apply {
                        put("sym", q.symbol)
                        put("name", q.name)
                        put("price", q.priceUsd)
                        put("chg", q.change24hPct)
                    })
                }
            })
        }
        prefs(context).edit().putString(KEY_CRYPTO_CACHE, o.toString()).apply()
        bumpVersion()
    }

    fun getCachedCrypto(context: Context): RealCryptoInfo {
        val raw = prefs(context).getString(KEY_CRYPTO_CACHE, null) ?: return RealCryptoInfo()
        return try {
            val o = JSONObject(raw)
            val arr = o.optJSONArray("quotes") ?: JSONArray()
            val quotes = (0 until arr.length()).map { i ->
                val q = arr.getJSONObject(i)
                CryptoAssetQuote(
                    symbol = q.getString("sym"),
                    name = q.getString("name"),
                    priceUsd = q.getDouble("price"),
                    change24hPct = q.getDouble("chg")
                )
            }
            RealCryptoInfo(
                quotes = quotes,
                lastUpdatedMs = o.optLong("updated", 0L),
                statusText = o.optString("status", "Live CoinGecko")
            )
        } catch (_: Exception) {
            RealCryptoInfo()
        }
    }

    // ---- Custom Widget Presets ----
    fun getCustomPresets(context: Context): List<NamedCustomizationPreset> {
        val raw = prefs(context).getString(KEY_CUSTOM_PRESETS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val name = o.optString("name").trim()
                val customObj = o.optJSONObject("custom") ?: return@mapNotNull null
                if (name.isBlank()) return@mapNotNull null
                NamedCustomizationPreset(
                    name = name,
                    description = o.optString("desc", "Custom saved glass preset"),
                    customization = GlassWidgetStore.deserializeCustomization(customObj)
                        .copy(presetName = name),
                    isCustomUserPreset = true
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistCustomPresets(context: Context, presets: List<NamedCustomizationPreset>) {
        val arr = JSONArray()
        presets.takeLast(12).forEach { preset ->
            arr.put(JSONObject().apply {
                put("name", preset.name)
                put("desc", preset.description)
                put("custom", GlassWidgetStore.serializeCustomization(preset.customization))
            })
        }
        prefs(context).edit().putString(KEY_CUSTOM_PRESETS, arr.toString()).apply()
        bumpVersion()
    }

    fun saveCustomPreset(
        context: Context,
        name: String,
        description: String,
        customization: WidgetCustomization
    ) {
        val cleanName = name.trim().take(28)
        if (cleanName.isBlank()) return
        val existing = getCustomPresets(context).filterNot { it.name.equals(cleanName, ignoreCase = true) }
        val next = (existing + NamedCustomizationPreset(
            name = cleanName,
            description = description.ifBlank { "Saved in Customization Studio" },
            customization = customization.copy(presetName = cleanName),
            isCustomUserPreset = true
        )).takeLast(12)
        persistCustomPresets(context, next)
    }

    fun renameCustomPreset(context: Context, oldName: String, newName: String): Boolean {
        val cleanNew = newName.trim().take(28)
        if (cleanNew.isBlank()) return false
        val current = getCustomPresets(context)
        val idx = current.indexOfFirst { it.name.equals(oldName, ignoreCase = true) }
        if (idx < 0) return false
        val collision = current.indices.any { i -> i != idx && current[i].name.equals(cleanNew, ignoreCase = true) }
        if (collision) return false
        val updated = current.mapIndexed { i, preset ->
            if (i == idx) {
                preset.copy(
                    name = cleanNew,
                    customization = preset.customization.copy(presetName = cleanNew)
                )
            } else {
                preset
            }
        }
        persistCustomPresets(context, updated)
        return true
    }

    fun duplicateCustomPreset(
        context: Context,
        sourceName: String,
        customName: String? = null
    ): NamedCustomizationPreset? {
        val existingCustom = getCustomPresets(context)
        val source = existingCustom.firstOrNull { it.name.equals(sourceName, ignoreCase = true) }
            ?: com.aagstudios.glassvibe.model.CustomizationPresets.all.firstOrNull { it.name.equals(sourceName, ignoreCase = true) }
            ?: return null

        val usedNames = existingCustom.map { it.name.lowercase() }.toSet()
        val desired = customName?.trim()?.take(28)?.takeIf { it.isNotEmpty() }
        var candidate = desired ?: "${source.name.take(22).trim()} Copy".take(28)
        var suffix = 2
        while (candidate.lowercase() in usedNames) {
            val suffixTag = " $suffix"
            val baseLen = (28 - suffixTag.length).coerceAtLeast(1)
            val stem = (desired ?: "${source.name.take(18).trim()} Copy").take(baseLen).trim()
            candidate = "$stem$suffixTag"
            suffix++
        }
        val duplicated = NamedCustomizationPreset(
            name = candidate,
            description = source.description.ifBlank { "Duplicated Studio preset" },
            customization = source.customization.copy(presetName = candidate),
            isCustomUserPreset = true
        )
        persistCustomPresets(context, (existingCustom + duplicated).takeLast(12))
        return duplicated
    }

    fun deleteCustomPreset(context: Context, name: String) {
        val remaining = getCustomPresets(context).filterNot { it.name.equals(name, ignoreCase = true) }
        persistCustomPresets(context, remaining)
    }

    // ---- Personal Card & Reminder Card ----
    fun getPersonalCard(context: Context): PersonalCardInfo {
        val raw = prefs(context).getString(KEY_PERSONAL_CARD, null) ?: return PersonalCardInfo()
        return try {
            val o = JSONObject(raw)
            PersonalCardInfo(
                displayName = o.optString("name", "Alex Rivera"),
                roleTitle = o.optString("role", "Creative Explorer"),
                statusBadge = o.optString("badge", "In Flow")
            )
        } catch (_: Exception) {
            PersonalCardInfo()
        }
    }

    fun savePersonalCard(context: Context, info: PersonalCardInfo) {
        val o = JSONObject().apply {
            put("name", info.displayName.take(36))
            put("role", info.roleTitle.take(40))
            put("badge", info.statusBadge.take(24))
        }
        prefs(context).edit().putString(KEY_PERSONAL_CARD, o.toString()).apply()
        bumpVersion()
    }

    fun getReminder(context: Context): Pair<String, Boolean> {
        val p = prefs(context)
        val title = p.getString(KEY_REMINDER_TITLE, "Evening design review at 6:00 PM")
            ?: "Evening design review at 6:00 PM"
        val done = p.getBoolean(KEY_REMINDER_DONE, false)
        return title to done
    }

    fun saveReminder(context: Context, title: String, done: Boolean) {
        prefs(context).edit()
            .putString(KEY_REMINDER_TITLE, title.trim().ifBlank { "Daily Reminder" }.take(80))
            .putBoolean(KEY_REMINDER_DONE, done)
            .apply()
        bumpVersion()
    }

    private fun sortReminders(list: List<ReminderEntry>): List<ReminderEntry> =
        list.sortedWith(
            compareBy<ReminderEntry> { it.isDone }
                .thenBy { if (it.dueAtMs > 0L) 0 else 1 }
                .thenBy { it.dueAtMs }
        )

    fun getReminders(context: Context): List<ReminderEntry> {
        val p = prefs(context)
        val raw = p.getString(KEY_REMINDERS, null)
        if (raw != null) {
            return try {
                val arr = JSONArray(raw)
                sortReminders((0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    ReminderEntry(
                        id = obj.optString("id", "r_$i"),
                        title = obj.optString("title", "Reminder"),
                        dueAtMs = obj.optLong("due", 0L),
                        isDone = obj.optBoolean("done", false)
                    )
                }.filter { it.title.isNotBlank() })
            } catch (_: Exception) {
                emptyList()
            }
        }
        if (p.contains(KEY_REMINDER_TITLE)) {
            val (title, done) = getReminder(context)
            return listOf(ReminderEntry("legacy", title, 0L, done))
        }
        return emptyList()
    }

    fun saveReminders(context: Context, items: List<ReminderEntry>) {
        val arr = JSONArray()
        items.take(24).forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("due", item.dueAtMs)
                put("done", item.isDone)
            })
        }
        prefs(context).edit().putString(KEY_REMINDERS, arr.toString()).apply()
        bumpVersion()
    }

    fun addReminder(context: Context, title: String, dueAtMs: Long = 0L) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val list = getReminders(context).toMutableList()
        list.add(
            0,
            ReminderEntry(
                id = "r_${System.currentTimeMillis()}",
                title = clean.take(80),
                dueAtMs = dueAtMs,
                isDone = false
            )
        )
        saveReminders(context, sortReminders(list))
    }

    fun toggleReminder(context: Context, id: String) {
        val list = getReminders(context).toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx >= 0) {
            list[idx] = list[idx].copy(isDone = !list[idx].isDone)
            saveReminders(context, sortReminders(list))
        }
    }

    fun toggleReminder(context: Context): Boolean {
        val list = getReminders(context).toMutableList()
        if (list.isEmpty()) {
            val (title, done) = getReminder(context)
            val next = !done
            saveReminder(context, title, next)
            return next
        }
        var idx = list.indexOfFirst { !it.isDone }
        if (idx < 0) idx = list.indices.last
        list[idx] = list[idx].copy(isDone = !list[idx].isDone)
        saveReminders(context, sortReminders(list))
        return list[idx].isDone
    }

    fun getProductivitySnapshot(context: Context, hasActivityPermission: Boolean): ProductivitySnapshot {
        val (waterMl, waterGoal) = getWaterMl(context)
        val (goalsDone, goalsTotal) = getDailyGoals(context)
        val reminders = getReminders(context)
        val legacyReminder = getReminder(context)
        val firstReminder = reminders.firstOrNull()
        val remTitle = firstReminder?.title ?: legacyReminder.first
        val remDone = firstReminder?.isDone ?: legacyReminder.second
        val p = prefs(context)
        val savedNote = p.getString(KEY_NOTE, null)
        return ProductivitySnapshot(
            todos = getTodos(context),
            quickNote = getQuickNote(context),
            habits = getHabits(context),
            pomodoro = getPomodoroState(context),
            waterMlToday = waterMl,
            waterGoalMl = waterGoal,
            dailyGoalsCompleted = goalsDone,
            dailyGoalsTotal = goalsTotal,
            countdown = getCountdownTarget(context),
            customPhotoPath = getCustomPhotoPath(context),
            shortcuts = getSavedShortcuts(context),
            stepCountToday = getCachedStepsToday(context),
            hasActivityPermission = hasActivityPermission,
            reminderTitle = remTitle,
            reminderDone = remDone,
            hasNote = !savedNote.isNullOrBlank(),
            hasTodos = hasSavedTodos(context),
            hasReminder = reminders.isNotEmpty(),
            isNotePinned = getNotePinned(context),
            reminders = reminders,
            personalCard = getPersonalCard(context)
        )
    }

    // ---- Compatibility helpers for renderers, studio & widget action receivers ----
    fun getFavoriteIds(context: Context): Set<String> = getFavorites(context)
    fun getRecentIds(context: Context): List<String> = getRecentlyUsed(context)
    fun recordRecentWidget(context: Context, widgetId: String) = recordWidgetUsed(context, widgetId)
    fun addWaterMl(context: Context, deltaMl: Int): Int = adjustWaterMl(context, deltaMl)
    fun setQuickNote(context: Context, note: String) = saveQuickNote(context, note)
    fun getCountdown(context: Context): CountdownTarget = getCountdownTarget(context)
    fun setCountdown(context: Context, label: String, targetEpochMs: Long) = saveCountdownTarget(context, label, targetEpochMs)
    fun saveCustomPhotoFromUri(context: Context, uri: Uri): String? = saveWidgetPhotoFromUri(context, uri)
    fun getCustomPhotoFile(context: Context): File? = getCustomPhotoPath(context)?.let { File(it) }
    fun getShortcuts(context: Context): List<InstalledAppShortcut> = getSavedShortcuts(context)
    fun setShortcuts(context: Context, shortcuts: List<InstalledAppShortcut>) = saveShortcuts(context, shortcuts)
    fun getWeatherCity(context: Context): String = getSavedWeatherLocation(context)?.first ?: ""

    fun toggleTodo(context: Context, todoId: String) {
        val idx = getTodos(context).indexOfFirst { it.id == todoId }
        if (idx >= 0) toggleTodo(context, idx)
    }

    fun toggleHabit(context: Context, habitId: String) {
        val idx = getHabits(context).indexOfFirst { it.id == habitId }
        if (idx >= 0) toggleHabit(context, idx)
    }

    // ---- Performance Mode ----
    fun getPerformanceMode(context: Context): PerformanceMode {
        val raw = prefs(context).getString(KEY_PERFORMANCE_MODE, PerformanceMode.BALANCED.name)
        return PerformanceMode.entries.find { it.name == raw } ?: PerformanceMode.BALANCED
    }

    fun setPerformanceMode(context: Context, mode: PerformanceMode) {
        prefs(context).edit().putString(KEY_PERFORMANCE_MODE, mode.name).apply()
        bumpVersion()
    }

    // ---- Stopwatch Persistence ----
    fun getStopwatchState(
        context: Context,
        nowElapsedMs: Long = SystemClock.elapsedRealtime(),
        nowWallMs: Long = System.currentTimeMillis()
    ): StopwatchState {
        val raw = prefs(context).getString(KEY_STOPWATCH_JSON, null) ?: return StopwatchState()
        return try {
            val o = JSONObject(raw)
            val lapsArr = o.optJSONArray("laps")
            val laps = if (lapsArr != null) {
                (0 until lapsArr.length()).map { i -> lapsArr.optLong(i, 0L).coerceAtLeast(0L) }
            } else {
                emptyList()
            }
            val savedBoot = o.optInt("boot", -1)
            val savedWall = o.optLong("wall", 0L)
            val acc = o.optLong("acc", 0L).coerceAtLeast(0L)
            val start = o.optLong("start", 0L).coerceAtLeast(0L)
            val run = o.optBoolean("run", false)
            val bootNow = currentBootCount(context)
            if (run && savedBoot >= 0 && savedBoot != bootNow) {
                val wallDelta = if (savedWall > 0L && nowWallMs > savedWall) {
                    (nowWallMs - savedWall).coerceAtMost(12L * 3600L * 1000L)
                } else 0L
                val rebased = StopwatchState(
                    accumulatedMs = acc + wallDelta,
                    startedAtElapsedMs = nowElapsedMs,
                    isRunning = true,
                    lapsMs = laps
                )
                saveStopwatchState(context, rebased)
                return rebased
            }
            StopwatchState(
                accumulatedMs = acc,
                startedAtElapsedMs = start,
                isRunning = run,
                lapsMs = laps
            )
        } catch (_: Exception) {
            StopwatchState()
        }
    }

    fun saveStopwatchState(context: Context, state: StopwatchState) {
        val lapsArr = JSONArray().apply {
            state.lapsMs.takeLast(20).forEach { put(it.coerceAtLeast(0L)) }
        }
        val o = JSONObject().apply {
            put("acc", state.accumulatedMs.coerceAtLeast(0L))
            put("start", state.startedAtElapsedMs.coerceAtLeast(0L))
            put("run", state.isRunning)
            put("laps", lapsArr)
            put("boot", currentBootCount(context))
            put("wall", System.currentTimeMillis())
        }
        prefs(context).edit().putString(KEY_STOPWATCH_JSON, o.toString()).apply()
        bumpVersion()
    }

    fun toggleStopwatch(context: Context, nowElapsedMs: Long = SystemClock.elapsedRealtime()): StopwatchState {
        val cur = getStopwatchState(context, nowElapsedMs = nowElapsedMs)
        val next = if (cur.isRunning) {
            StopwatchState(
                accumulatedMs = cur.currentElapsedMs(nowElapsedMs),
                startedAtElapsedMs = 0L,
                isRunning = false,
                lapsMs = cur.lapsMs
            )
        } else {
            StopwatchState(
                accumulatedMs = cur.accumulatedMs,
                startedAtElapsedMs = nowElapsedMs,
                isRunning = true,
                lapsMs = cur.lapsMs
            )
        }
        saveStopwatchState(context, next)
        return next
    }

    fun lapStopwatch(context: Context, nowElapsedMs: Long = SystemClock.elapsedRealtime()): StopwatchState {
        val cur = getStopwatchState(context, nowElapsedMs = nowElapsedMs)
        val lapDelta = cur.currentLapElapsedMs(nowElapsedMs)
        if (lapDelta <= 0L) return cur
        val next = cur.copy(lapsMs = (cur.lapsMs + lapDelta).takeLast(20))
        saveStopwatchState(context, next)
        return next
    }

    fun resetStopwatch(context: Context): StopwatchState {
        val next = StopwatchState()
        saveStopwatchState(context, next)
        return next
    }

    // ---- Active Game Session Persistence (Process Recreation) ----
    fun saveActiveGameSession(context: Context, session: ActiveGameSession) {
        val o = JSONObject().apply {
            put("id", session.gameId)
            put("title", session.title)
            put("cat", session.categoryBadge)
            put("start", session.startedAtElapsedMs)
            put("acc", session.accumulatedPausedMs)
            put("paused", session.isPaused)
            put("score", session.score)
            put("best", session.bestScore)
            put("wall", session.lastUpdatedWallMs)
            put("boot", currentBootCount(context))
        }
        prefs(context).edit().putString(KEY_ACTIVE_GAME_JSON, o.toString()).apply()
        bumpVersion()
    }

    fun getActiveGameSession(
        context: Context,
        nowWallMs: Long = System.currentTimeMillis(),
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): ActiveGameSession? {
        val raw = prefs(context).getString(KEY_ACTIVE_GAME_JSON, null) ?: return null
        return try {
            val o = JSONObject(raw)
            val wall = o.optLong("wall", 0L)
            // Expire stale orphaned sessions older than 6 hours without heartbeat
            if (wall > 0L && nowWallMs - wall > 6L * 3600L * 1000L) {
                clearActiveGameSession(context)
                return null
            }
            val savedBoot = o.optInt("boot", -1)
            val bootNow = currentBootCount(context)
            val isPaused = o.optBoolean("paused", false)
            val start = o.optLong("start", 0L)
            val acc = o.optLong("acc", 0L)
            val session = ActiveGameSession(
                gameId = o.getString("id"),
                title = o.getString("title"),
                categoryBadge = o.optString("cat", "Game"),
                startedAtElapsedMs = start,
                accumulatedPausedMs = acc,
                isPaused = isPaused,
                score = o.optInt("score", 0),
                bestScore = o.optInt("best", 0),
                lastUpdatedWallMs = wall
            )
            if (!isPaused && savedBoot >= 0 && savedBoot != bootNow) {
                val rebased = session.copy(
                    accumulatedPausedMs = acc,
                    startedAtElapsedMs = nowElapsedMs,
                    isPaused = true,
                    lastUpdatedWallMs = nowWallMs
                )
                saveActiveGameSession(context, rebased)
                return rebased
            }
            session
        } catch (_: Exception) {
            null
        }
    }

    fun clearActiveGameSession(context: Context) {
        if (prefs(context).contains(KEY_ACTIVE_GAME_JSON)) {
            prefs(context).edit().remove(KEY_ACTIVE_GAME_JSON).apply()
            bumpVersion()
        }
    }

    // ---- Daily Streaks ----
    fun getDailyStreak(context: Context): DailyStreakInfo {
        val raw = prefs(context).getString(KEY_STREAK_JSON, null) ?: return DailyStreakInfo()
        return try {
            val o = JSONObject(raw)
            DailyStreakInfo(
                currentStreak = o.optInt("cur", 0),
                bestStreak = o.optInt("best", 0),
                lastActiveDay = o.optString("day", "")
            )
        } catch (_: Exception) {
            DailyStreakInfo()
        }
    }

    fun recordDailyActivity(context: Context, dateKey: String = todayKey()): DailyStreakInfo {
        val cur = getDailyStreak(context)
        val next = DailyStreakCalculator.advance(cur, dateKey)
        if (next != cur) {
            val o = JSONObject().apply {
                put("cur", next.currentStreak)
                put("best", next.bestStreak)
                put("day", next.lastActiveDay)
            }
            prefs(context).edit().putString(KEY_STREAK_JSON, o.toString()).apply()
            bumpVersion()
        }
        return next
    }

    // ---- GlassVibe Live & Ambient Settings ----
    fun getLivePreferences(context: Context): LivePreferences {
        val p = prefs(context)
        val legacyNotif = p.getBoolean(KEY_LIVE_NOTIF_ENABLED, false)
        val legacyOverlay = p.getBoolean(KEY_LIVE_OVERLAY_OPT_IN, false)
        val raw = p.getString(KEY_LIVE_PREFS_JSON, null) ?: return LivePreferences(
            liveNotificationEnabled = legacyNotif,
            liveOverlayOptIn = legacyOverlay
        )
        return try {
            val o = JSONObject(raw)
            LivePreferences(
                livePillEnabled = o.optBoolean("pillEnabled", true),
                liveOverlayOptIn = legacyOverlay,
                liveNotificationEnabled = legacyNotif,
                presentationPref = LivePresentationPref.entries.find { it.name == o.optString("presPref") }
                    ?: LivePresentationPref.AUTO,
                autoExpandOnEvents = o.optBoolean("autoExpand", true),
                positionPref = LivePositionPref.entries.find { it.name == o.optString("posPref") }
                    ?: LivePositionPref.TOP_CENTER,
                overlayOffsetX = o.optInt("offX", 0),
                overlayOffsetY = o.optInt("offY", 0),
                glassAppearance = LiveGlassAppearance.entries.find { it.name == o.optString("glassApp") }
                    ?: LiveGlassAppearance.OBSIDIAN,
                accentArgb = if (o.has("accent") && !o.isNull("accent")) o.getLong("accent") else null,
                animationIntensity = LiveAnimationIntensity.entries.find { it.name == o.optString("animInt") }
                    ?: LiveAnimationIntensity.FULL,
                hapticsEnabled = o.optBoolean("haptics", true),
                showFocus = o.optBoolean("showFocus", true),
                showStopwatch = o.optBoolean("showStopwatch", true),
                showGames = o.optBoolean("showGames", true),
                showMusic = o.optBoolean("showMusic", true),
                showCharging = o.optBoolean("showCharging", true)
            )
        } catch (_: Exception) {
            LivePreferences(
                liveNotificationEnabled = legacyNotif,
                liveOverlayOptIn = legacyOverlay
            )
        }
    }

    fun saveLivePreferences(context: Context, livePrefs: LivePreferences) {
        val o = JSONObject().apply {
            put("pillEnabled", livePrefs.livePillEnabled)
            put("presPref", livePrefs.presentationPref.name)
            put("autoExpand", livePrefs.autoExpandOnEvents)
            put("posPref", livePrefs.positionPref.name)
            put("offX", livePrefs.overlayOffsetX)
            put("offY", livePrefs.overlayOffsetY)
            put("glassApp", livePrefs.glassAppearance.name)
            if (livePrefs.accentArgb != null) put("accent", livePrefs.accentArgb)
            put("animInt", livePrefs.animationIntensity.name)
            put("haptics", livePrefs.hapticsEnabled)
            put("showFocus", livePrefs.showFocus)
            put("showStopwatch", livePrefs.showStopwatch)
            put("showGames", livePrefs.showGames)
            put("showMusic", livePrefs.showMusic)
            put("showCharging", livePrefs.showCharging)
        }
        prefs(context).edit()
            .putBoolean(KEY_LIVE_NOTIF_ENABLED, livePrefs.liveNotificationEnabled)
            .putBoolean(KEY_LIVE_OVERLAY_OPT_IN, livePrefs.liveOverlayOptIn)
            .putString(KEY_LIVE_PREFS_JSON, o.toString())
            .apply()
        bumpVersion()
    }

    fun isLiveNotificationEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LIVE_NOTIF_ENABLED, false)

    fun setLiveNotificationEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LIVE_NOTIF_ENABLED, enabled).apply()
        bumpVersion()
    }

    fun isLiveOverlayOptIn(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LIVE_OVERLAY_OPT_IN, false)

    fun setLiveOverlayOptIn(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LIVE_OVERLAY_OPT_IN, enabled).apply()
        bumpVersion()
    }

    fun getAmbientAccentIndex(context: Context): Int =
        prefs(context).getInt(KEY_AMBIENT_ACCENT_INDEX, 0).coerceIn(0, 5)

    fun setAmbientAccentIndex(context: Context, index: Int) {
        prefs(context).edit().putInt(KEY_AMBIENT_ACCENT_INDEX, index.coerceIn(0, 5)).apply()
        bumpVersion()
    }
}

object DailyStreakCalculator {
    fun advance(current: DailyStreakInfo, todayDateKey: String): DailyStreakInfo {
        if (todayDateKey.isBlank()) return current
        if (current.lastActiveDay == todayDateKey) return current
        val nextStreak = if (current.lastActiveDay.isBlank()) {
            1
        } else if (isConsecutiveDay(current.lastActiveDay, todayDateKey)) {
            current.currentStreak + 1
        } else {
            1
        }
        return DailyStreakInfo(
            currentStreak = nextStreak,
            bestStreak = maxOf(current.bestStreak, nextStreak),
            lastActiveDay = todayDateKey
        )
    }

    private fun isConsecutiveDay(previousKey: String, todayKey: String): Boolean {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val prev = fmt.parse(previousKey) ?: return false
            val curr = fmt.parse(todayKey) ?: return false
            val diffDays = ((curr.time - prev.time) / 86_400_000L)
            diffDays == 1L
        } catch (_: Exception) {
            false
        }
    }
}

