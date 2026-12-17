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
        "prod_reminder_list",
        "prod_habits",
        "prod_pomodoro",
        "prod_daily_goals",
        "prod_screen_time",
        "prod_daily_planner"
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

    val MEDIA_IDS: Set<String> = setOf(
        "music_now_playing",
        "music_album_art",
        "music_controls",
        "music_minimal",
        "music_large",
        "music_visualizer",
        "music_cassette",
        "music_audio_output",
        "music_playlist_shortcut"
    )

    val MUSIC_IDS: Set<String> = MEDIA_IDS + "music_app_launch"

    val TIMER_IDS: Set<String> = setOf(
        "timer_ring",
        "timer_digits"
    )

    val STOPWATCH_IDS: Set<String> = setOf(
        "stopwatch_digits"
    )

    val FOCUS_IDS: Set<String> = setOf(
        "prod_focus_timer",
        "focus_session",
        "prod_pomodoro"
    )

    val LIQUID_IDS: Set<String> = setOf(
        "liquid_battery_cell",
        "liquid_screen_time_beaker",
        "liquid_hydro_flask",
        "liquid_mana_orb",
        "liquid_mercury_level",
        "liquid_lava_lamp",
        "liquid_zen_ripple",
        "liquid_physics_telemetry",
        "liquid_hourglass",
        "liquid_prism_chamber"
    )

    val LIFESTYLE_IDS: Set<String> = setOf(
        "life_photo_frame",
        "life_photo_spotlight",
        "life_daily_quote",
        "life_motivation",
        "life_water_tracker",
        "life_crypto_btc",
        "life_crypto_multi",
        "life_app_launcher",
        "life_quick_shortcuts",
        "life_dynamic_bar",
        "life_greeting_card",
        "life_breathing_calm",
        "life_personal_info",
        "life_daily_progress"
    )

    val DECORATIVE_IDS: Set<String> = setOf(
        "deco_aurora_glass",
        "deco_crystal_clock",
        "deco_liquid_glass_card",
        "deco_gradient_typo",
        "deco_minimal_quote",
        "deco_abstract_art",
        "deco_digital_art",
        "deco_transparent_photo",
        "deco_ambient_color",
        "deco_elegant_date"
    )

    val FINANCE_IDS: Set<String> = setOf(
        "fin_budget_ring",
        "fin_spend_bar",
        "fin_savings_target",
        "fin_quick_add"
    )

    val HEALTH_IDS: Set<String> = setOf(
        "health_water_ring",
        "health_activity_summary"
    )

    val UTILITY_IDS: Set<String> = setOf(
        "util_calculator",
        "util_qr_scanner",
        "util_torch",
        "util_birthday_countdown"
    )

    val GAME_IDS: Set<String> = setOf(
        "game_widget_2048",
        "game_widget_tictactoe",
        "game_widget_nummerge",
        "game_widget_sudoku",
        "game_widget_memory",
        "game_widget_water_sort",
        "game_widget_bubble_pop",
        "game_widget_reaction",
        "game_widget_daily_puzzle",
        "game_widget_perfect_pour",
        "game_widget_sliding",
        "game_widget_color_match",
        "game_widget_blocks",
        "game_widget_pipes",
        "game_widget_liquid_pour",
        "game_widget_fill_glass",
        "game_widget_color_mix",
        "game_widget_water_ripple",
        "game_widget_ball_maze",
        "game_widget_liquid_balance",
        "game_widget_bubble_escape",
        "game_widget_sort_layers"
    )

    val SHORTCUT_IDS: Set<String> = setOf(
        "shortcut_glass_icon"
    )

    val ALL_IDS: Set<String> =
        CLOCK_IDS + DATE_IDS + CALENDAR_IDS + PRODUCTIVITY_IDS + WEATHER_IDS + BATTERY_IDS + SYSTEM_IDS +
            VITALS_IDS + MUSIC_IDS + TIMER_IDS + STOPWATCH_IDS + FOCUS_IDS +
            FINANCE_IDS + HEALTH_IDS + UTILITY_IDS + GAME_IDS + SHORTCUT_IDS +
            LIQUID_IDS + LIFESTYLE_IDS + DECORATIVE_IDS

    fun isKitWidget(widgetId: String?): Boolean = widgetId != null && widgetId in ALL_IDS

    fun isClock(widgetId: String?): Boolean = widgetId != null && widgetId in CLOCK_IDS

    fun isDate(widgetId: String?): Boolean = widgetId != null && widgetId in DATE_IDS

    fun isCalendar(widgetId: String?): Boolean = widgetId != null && widgetId in CALENDAR_IDS

    fun isProductivity(widgetId: String?): Boolean = widgetId != null && widgetId in PRODUCTIVITY_IDS

    fun isWeather(widgetId: String?): Boolean = widgetId != null && widgetId in WEATHER_IDS

    fun isBattery(widgetId: String?): Boolean = widgetId != null && widgetId in BATTERY_IDS

    fun isSystem(widgetId: String?): Boolean = widgetId != null && widgetId in SYSTEM_IDS

    fun isVitals(widgetId: String?): Boolean = widgetId != null && widgetId in VITALS_IDS

    fun isMedia(widgetId: String?): Boolean = widgetId != null && widgetId in MEDIA_IDS

    fun isMusic(widgetId: String?): Boolean = widgetId != null && widgetId in MUSIC_IDS

    fun isTimer(widgetId: String?): Boolean = widgetId != null && widgetId in TIMER_IDS

    fun isStopwatch(widgetId: String?): Boolean = widgetId != null && widgetId in STOPWATCH_IDS

    fun isFocus(widgetId: String?): Boolean = widgetId != null && widgetId in FOCUS_IDS

    fun isFinance(widgetId: String?): Boolean = widgetId != null && widgetId in FINANCE_IDS

    fun isHealth(widgetId: String?): Boolean = widgetId != null && widgetId in HEALTH_IDS

    fun isUtility(widgetId: String?): Boolean = widgetId != null && widgetId in UTILITY_IDS

    fun isGame(widgetId: String?): Boolean = widgetId != null && widgetId in GAME_IDS

    fun isShortcut(widgetId: String?): Boolean = widgetId != null && widgetId in SHORTCUT_IDS

    fun isLiquid(widgetId: String?): Boolean = widgetId != null && widgetId in LIQUID_IDS

    fun isLifestyle(widgetId: String?): Boolean = widgetId != null && widgetId in LIFESTYLE_IDS

    fun isDecorative(widgetId: String?): Boolean = widgetId != null && widgetId in DECORATIVE_IDS

    /**
     * Kit widgets always render as one full composite bitmap on the home screen, so the
     * launcher never shows a stale native text/chronometer layer beside the new design.
     */
    fun forceFullCanvas(widgetId: String?): Boolean = isKitWidget(widgetId)
}
