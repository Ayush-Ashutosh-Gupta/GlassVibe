package com.aagstudios.glassvibe.model

data class WeatherForecastHour(
    val hourLabel: String,
    val tempC: Int,
    val weatherCode: Int
) {
    val tempCelsius: Float get() = tempC.toFloat()
}

data class WeatherForecastDay(
    val dayLabel: String,
    val highC: Int,
    val lowC: Int,
    val weatherCode: Int
) {
    val minTemp: Float get() = lowC.toFloat()
    val maxTemp: Float get() = highC.toFloat()
    val condition: String get() = com.aagstudios.glassvibe.repository.NetworkDataRepository.mapWmoCode(weatherCode)
}

data class RealWeatherInfo(
    val cityName: String = "Tap to set location",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val temperatureC: Int? = null,
    val apparentTempC: Int? = null,
    val highTempC: Int? = null,
    val lowTempC: Int? = null,
    val humidityPercent: Int? = null,
    val windSpeedKmh: Int? = null,
    val windDirectionDeg: Int? = null,
    val pressureHpa: Int? = null,
    val uvIndex: Float? = null,
    val aqiUs: Int? = null,
    val precipitationProb: Int? = null,
    val weatherCode: Int = 0,
    val conditionLabel: String = "Location or city needed",
    val sunriseTime: String = "--:--",
    val sunsetTime: String = "--:--",
    val hourly: List<WeatherForecastHour> = emptyList(),
    val weekly: List<WeatherForecastDay> = emptyList(),
    val lastUpdatedMs: Long = 0L,
    val isConfigured: Boolean = false,
    val isStaleOrOffline: Boolean = false
) {
    val tempCelsius: Float get() = (temperatureC ?: 0).toFloat()
    val feelsLikeCelsius: Float get() = (apparentTempC ?: temperatureC ?: 0).toFloat()
    val highTemp: Float get() = (highTempC ?: temperatureC ?: 0).toFloat()
    val lowTemp: Float get() = (lowTempC ?: temperatureC ?: 0).toFloat()
    val windKmh: Float get() = (windSpeedKmh ?: 0).toFloat()
    val conditionText: String get() = conditionLabel
    val daily: List<WeatherForecastDay> get() = weekly
    val aqiCategory: String
        get() = when (val a = aqiUs) {
            null -> "Unavailable"
            in 0..50 -> "Good ($a)"
            in 51..100 -> "Moderate ($a)"
            in 101..150 -> "Sensitive ($a)"
            else -> "Poor ($a)"
        }
}

data class CryptoAssetQuote(
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val change24hPct: Double
)

data class RealCryptoInfo(
    val quotes: List<CryptoAssetQuote> = emptyList(),
    val lastUpdatedMs: Long = 0L,
    val statusText: String = "Tap refresh for live CoinGecko rates"
) {
    val btcUsd: Double get() = quotes.firstOrNull { it.symbol.equals("BTC", ignoreCase = true) }?.priceUsd ?: 0.0
    val btcChange24h: Double get() = quotes.firstOrNull { it.symbol.equals("BTC", ignoreCase = true) }?.change24hPct ?: 0.0
    val ethUsd: Double get() = quotes.firstOrNull { it.symbol.equals("ETH", ignoreCase = true) }?.priceUsd ?: 0.0
    val ethChange24h: Double get() = quotes.firstOrNull { it.symbol.equals("ETH", ignoreCase = true) }?.change24hPct ?: 0.0
    val solUsd: Double get() = quotes.firstOrNull { it.symbol.equals("SOL", ignoreCase = true) }?.priceUsd ?: 0.0
    val solChange24h: Double get() = quotes.firstOrNull { it.symbol.equals("SOL", ignoreCase = true) }?.change24hPct ?: 0.0
    val sourceNote: String get() = statusText
}

data class TodoItem(
    val id: String,
    val text: String,
    val isDone: Boolean
) {
    val title: String get() = text
}

data class ReminderEntry(
    val id: String,
    val title: String,
    val dueAtMs: Long = 0L,
    val isDone: Boolean = false
)

data class HabitEntry(
    val id: String,
    val title: String,
    val completedToday: Boolean,
    val streakDays: Int
) {
    val name: String get() = title
}

data class PomodoroState(
    val durationMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val endTimestampMs: Long = 0L,
    val completedSessionsToday: Int = 0
)

data class CountdownTimerState(
    val durationMinutes: Int = 5,
    val remainingSeconds: Int = 5 * 60,
    val isRunning: Boolean = false,
    val endTimestampMs: Long = 0L,
    val isFinished: Boolean = false
) {
    val totalSeconds: Int get() = durationMinutes.coerceAtLeast(1) * 60
    fun fractionRemaining(): Float {
        val total = totalSeconds.coerceAtLeast(1)
        return (remainingSeconds.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
}

data class CountdownTarget(
    val title: String = "New Year",
    val targetEpochMs: Long = 0L
) {
    val label: String get() = title
    fun daysRemaining(): Int {
        if (targetEpochMs <= 0L) return 0
        val diff = targetEpochMs - System.currentTimeMillis()
        return (diff / 86_400_000L).toInt().coerceAtLeast(0)
    }
}

data class InstalledAppShortcut(
    val packageName: String,
    val label: String
)

data class PersonalCardInfo(
    val displayName: String = "Alex Rivera",
    val roleTitle: String = "Creative Explorer",
    val statusBadge: String = "In Flow"
)

data class ProductivitySnapshot(
    val todos: List<TodoItem> = emptyList(),
    val quickNote: String = "Tap Customize to write your personal glass note.",
    val habits: List<HabitEntry> = emptyList(),
    val pomodoro: PomodoroState = PomodoroState(),
    val waterMlToday: Int = 750,
    val waterGoalMl: Int = 2500,
    val dailyGoalsCompleted: Int = 2,
    val dailyGoalsTotal: Int = 5,
    val countdown: CountdownTarget = CountdownTarget(),
    val customPhotoPath: String? = null,
    val shortcuts: List<InstalledAppShortcut> = emptyList(),
    val stepCountToday: Int? = null,
    val hasActivityPermission: Boolean = false,
    val reminderTitle: String = "Evening design review at 6:00 PM",
    val reminderDone: Boolean = false,
    val hasNote: Boolean = false,
    val hasTodos: Boolean = false,
    val hasReminder: Boolean = false,
    val isNotePinned: Boolean = false,
    val reminders: List<ReminderEntry> = emptyList(),
    val personalCard: PersonalCardInfo = PersonalCardInfo()
) {
    val waterMl: Int get() = waterMlToday
    val pomodoroSecondsLeft: Int get() = pomodoro.remainingSeconds
    val pomodoroRunning: Boolean get() = pomodoro.isRunning
    val pomodoroSessionsDone: Int get() = pomodoro.completedSessionsToday
    val stepsToday: Int get() = stepCountToday ?: 0
    val stepsGoal: Int get() = 8000
    val dailyQuote: String get() = "Clarity in motion: stay focused, hydrated, and intentional today."
}

enum class PerformanceMode(
    val label: String,
    val description: String,
    val targetFrameIntervalNs: Long
) {
    BALANCED(
        label = "Balanced (60 FPS)",
        description = "Smooth 60 FPS foreground fluid physics with smart thermal efficiency",
        targetFrameIntervalNs = 15_500_000L
    ),
    PERFORMANCE(
        label = "Performance",
        description = "Maximum 60 FPS sensor responsiveness for active tilt and Arcade play",
        targetFrameIntervalNs = 15_500_000L
    ),
    BATTERY_SAVER(
        label = "Battery Saver",
        description = "30 FPS fluid updates for extended battery life",
        targetFrameIntervalNs = 31_500_000L
    ),
    REDUCED_MOTION(
        label = "Reduced Motion",
        description = "Calm minimal waves and gentle transitions for visual comfort",
        targetFrameIntervalNs = 95_000_000L
    )
}

data class StopwatchState(
    val accumulatedMs: Long = 0L,
    val startedAtElapsedMs: Long = 0L,
    val isRunning: Boolean = false,
    val lapsMs: List<Long> = emptyList()
) {
    fun currentElapsedMs(nowElapsedMs: Long): Long {
        if (!isRunning || startedAtElapsedMs <= 0L) return accumulatedMs.coerceAtLeast(0L)
        return (accumulatedMs + (nowElapsedMs - startedAtElapsedMs).coerceAtLeast(0L)).coerceAtLeast(0L)
    }

    fun currentLapElapsedMs(nowElapsedMs: Long): Long {
        val total = currentElapsedMs(nowElapsedMs)
        val previousLapsTotal = lapsMs.sum()
        return (total - previousLapsTotal).coerceAtLeast(0L)
    }
}

data class DailyStreakInfo(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastActiveDay: String = ""
)

