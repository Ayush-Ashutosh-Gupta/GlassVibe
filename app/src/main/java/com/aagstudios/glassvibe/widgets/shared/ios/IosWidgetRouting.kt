package com.aagstudios.glassvibe.widgets.shared.ios

/** Single source of truth for which widgets are drawn by the iOS-style kit. */
object IosWidgetRouting {
    val CLOCK_IDS: Set<String> = setOf(
        "clock_minimal_digital",
        "clock_large_typo",
        "clock_analog_glass",
        "clock_liquid",
        "clock_world",
        "clock_multi_tz",
        "clock_flip",
        "clock_neon",
        "clock_date_time",
        "clock_countdown",
        "clock_editorial",
        "clock_minimal_calendar"
    )

    val DATE_IDS: Set<String> = setOf(
        "cal_month_grid",
        "cal_daily_agenda",
        "cal_upcoming_events",
        "prod_countdown_event"
    )

    val WEATHER_IDS: Set<String> = setOf(
        "weather_minimal",
        "weather_detailed",
        "weather_hourly",
        "weather_weekly",
        "weather_temp_card",
        "weather_animated_cond",
        "weather_sun_cycle",
        "weather_uv_aqi",
        "weather_uv_index",
        "weather_air_quality",
        "weather_conditions"
    )

    val ALL_IDS: Set<String> = CLOCK_IDS + DATE_IDS + WEATHER_IDS

    fun isKitWidget(widgetId: String?): Boolean = widgetId != null && widgetId in ALL_IDS

    fun isClock(widgetId: String?): Boolean = widgetId != null && widgetId in CLOCK_IDS

    fun isDate(widgetId: String?): Boolean = widgetId != null && widgetId in DATE_IDS

    fun isWeather(widgetId: String?): Boolean = widgetId != null && widgetId in WEATHER_IDS

    /**
     * Kit widgets always render as one full composite bitmap on the home screen, so the
     * launcher never shows a stale native text/chronometer layer beside the new design.
     */
    fun forceFullCanvas(widgetId: String?): Boolean = isKitWidget(widgetId)
}
