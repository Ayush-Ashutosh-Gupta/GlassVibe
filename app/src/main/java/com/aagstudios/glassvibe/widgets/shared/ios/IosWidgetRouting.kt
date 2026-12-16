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
        "prod_countdown_event"
    )

    val CALENDAR_IDS: Set<String> = setOf(
        "cal_today_card",
        "cal_week_strip",
        "cal_month_grid",
        "cal_daily_agenda",
        "cal_upcoming_events"
    )

    val PRODUCTIVITY_IDS: Set<String> = setOf(
        "prod_todo",
        "prod_next_task",
        "prod_quick_notes",
        "prod_note_card",
        "prod_pinned_note",
        "prod_reminder_card",
        "prod_reminder_list"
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

    val BATTERY_IDS: Set<String> = setOf(
        "battery_liquid",
        "battery_circular",
        "battery_minimal",
        "battery_health",
        "battery_charging_anim",
        "battery_stats"
    )

    val SYSTEM_IDS: Set<String> = setOf(
        "sys_ram",
        "sys_storage",
        "sys_cpu",
        "sys_network",
        "sys_wifi",
        "sys_mobile_data",
        "sys_device_info",
        "sys_dashboard"
    )

    val VITALS_IDS: Set<String> = setOf(
        "life_fitness_rings",
        "life_step_counter"
    )

    val ALL_IDS: Set<String> =
        CLOCK_IDS + DATE_IDS + CALENDAR_IDS + PRODUCTIVITY_IDS + WEATHER_IDS + BATTERY_IDS + SYSTEM_IDS + VITALS_IDS

    fun isKitWidget(widgetId: String?): Boolean = widgetId != null && widgetId in ALL_IDS

    fun isClock(widgetId: String?): Boolean = widgetId != null && widgetId in CLOCK_IDS

    fun isDate(widgetId: String?): Boolean = widgetId != null && widgetId in DATE_IDS

    fun isCalendar(widgetId: String?): Boolean = widgetId != null && widgetId in CALENDAR_IDS

    fun isProductivity(widgetId: String?): Boolean = widgetId != null && widgetId in PRODUCTIVITY_IDS

    fun isWeather(widgetId: String?): Boolean = widgetId != null && widgetId in WEATHER_IDS

    fun isBattery(widgetId: String?): Boolean = widgetId != null && widgetId in BATTERY_IDS

    fun isSystem(widgetId: String?): Boolean = widgetId != null && widgetId in SYSTEM_IDS

    fun isVitals(widgetId: String?): Boolean = widgetId != null && widgetId in VITALS_IDS

    /**
     * Kit widgets always render as one full composite bitmap on the home screen, so the
     * launcher never shows a stale native text/chronometer layer beside the new design.
     */
    fun forceFullCanvas(widgetId: String?): Boolean = isKitWidget(widgetId)
}
