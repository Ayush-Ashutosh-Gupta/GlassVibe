package com.aagstudios.glassvibe.repository

import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.IconStyleOption
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.ui.theme.FontStyleOption

object WidgetCatalogRepository {

    val allWidgets: List<WidgetItem> = buildList {
        // ============================================================
        // A. CLOCK & TIME (10 distinct designs)
        // ============================================================
        add(
            WidgetItem(
                id = "clock_minimal_digital",
                title = "Minimal Digital Clock",
                category = WidgetCategory.CLOCKS,
                description = "Crisp minimal time readout with subtle frosted separator and AM/PM indicator.",
                sizeType = WidgetSizeType.PILL_2x1,
                isPopular = true,
                tags = listOf("clock", "minimal", "digital", "clean", "time"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 0,
                    glassAlpha = 0.18f,
                    fontStyle = FontStyleOption.MODERN_SANS
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_large_typo",
                title = "Large Typography Clock",
                category = WidgetCategory.CLOCKS,
                description = "Oversized stacked editorial numerals framed in crystal glass.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isPopular = true,
                tags = listOf("clock", "typography", "bold", "stacked", "editorial"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 9,
                    glassAlpha = 0.16f,
                    fontStyle = FontStyleOption.EDITORIAL_SERIF
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_analog_glass",
                title = "Analog Glass Clock",
                category = WidgetCategory.CLOCKS,
                description = "Translucent dial with glowing hour, minute, and sweep second hands.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isPopular = true,
                tags = listOf("clock", "analog", "watch", "dial", "hands"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 0,
                    cornerRadiusDp = 36,
                    borderOpacity = 0.72f
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_liquid",
                title = "Liquid Horizon Clock",
                category = WidgetCategory.CLOCKS,
                description = "Gravity-reactive fluid sweeps behind a live digital timepiece.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isPopular = true,
                tags = listOf("clock", "liquid", "fluid", "sensor", "slosh"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 8,
                    manualLiquidLevel = 0.56f,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_world",
                title = "World Clock",
                category = WidgetCategory.CLOCKS,
                description = "Local time paired with Tokyo, London & New York live clocks.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("clock", "world", "travel", "timezone", "global"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 8,
                    fontStyle = FontStyleOption.GEOMETRIC
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_multi_tz",
                title = "Multi-Timezone Matrix",
                category = WidgetCategory.CLOCKS,
                description = "Four synchronized city clocks (NYC, LON, TYO, SFO) in a split glass grid.",
                sizeType = WidgetSizeType.LARGE_4x4,
                tags = listOf("clock", "timezone", "cities", "utc", "grid"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    tintIndex = 4,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_flip",
                title = "Glass Flip Clock",
                category = WidgetCategory.CLOCKS,
                description = "Mechanical split-flap panels rendered as frosted glass tiles.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isPopular = true,
                tags = listOf("clock", "flip", "retro", "tiles", "split"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    tintIndex = 7,
                    glassAlpha = 0.36f,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_neon",
                title = "Cyber Neon Clock",
                category = WidgetCategory.CLOCKS,
                description = "High-contrast luminous neon edge frame with live seconds counter.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("clock", "neon", "cyber", "glow", "seconds"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 2,
                    secondaryTintIndex = 5,
                    glowIntensity = 0.90f,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_date_time",
                title = "Date & Time Combo",
                category = WidgetCategory.CLOCKS,
                description = "Wide glass ribbon showing crisp time, weekday, date, and battery glance.",
                sizeType = WidgetSizeType.WIDE_4x1,
                tags = listOf("clock", "date", "wide", "banner", "day"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 0,
                    cornerRadiusDp = 22
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_countdown",
                title = "Target Countdown Clock",
                category = WidgetCategory.CLOCKS,
                description = "Live days-remaining glass badge synced to your custom countdown date.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("clock", "countdown", "event", "days", "timer"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 6,
                    secondaryTintIndex = 2
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_editorial",
                title = "Editorial Serif Clock",
                category = WidgetCategory.CLOCKS,
                description = "Magazine-style frosted card with Playfair editorial hours & date.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                tags = listOf("clock", "editorial", "serif", "minimal", "fashion"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 9,
                    secondaryTintIndex = 0,
                    fontStyle = FontStyleOption.EDITORIAL_SERIF
                )
            )
        )
        add(
            WidgetItem(
                id = "clock_minimal_calendar",
                title = "Minimal Date & Clock",
                category = WidgetCategory.CLOCKS,
                description = "Crisp pill pairing live clock, weekday & upcoming day number.",
                sizeType = WidgetSizeType.PILL_2x1,
                isNewRelease = true,
                tags = listOf("clock", "calendar", "minimal", "date"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 0,
                    fontStyle = FontStyleOption.GEOMETRIC
                )
            )
        )

        // ============================================================
        // B. WEATHER (8 distinct designs)
        // ============================================================
        add(
            WidgetItem(
                id = "weather_minimal",
                title = "Minimal Weather",
                category = WidgetCategory.WEATHER,
                description = "Clean current temperature, sky condition, and city pill.",
                sizeType = WidgetSizeType.PILL_2x1,
                isPopular = true,
                tags = listOf("weather", "minimal", "temperature", "city"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 0,
                    glassAlpha = 0.18f
                )
            )
        )
        add(
            WidgetItem(
                id = "weather_detailed",
                title = "Detailed Weather",
                category = WidgetCategory.WEATHER,
                description = "Live temperature, feels-like, humidity, wind speed, and high/low range.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isPopular = true,
                tags = listOf("weather", "detailed", "humidity", "wind", "feels like"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 4,
                    secondaryTintIndex = 0
                )
            )
        )
        add(
            WidgetItem(
                id = "weather_hourly",
                title = "Hourly Forecast",
                category = WidgetCategory.WEATHER,
                description = "Next 5 hours temperature curve and condition pills from Open-Meteo.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("weather", "hourly", "forecast", "timeline"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 8
                )
            )
        )
        add(
            WidgetItem(
                id = "weather_weekly",
                title = "Weekly Forecast",
                category = WidgetCategory.WEATHER,
                description = "Multi-day weather outlook with daily min/max glass temperature bars.",
                sizeType = WidgetSizeType.LARGE_4x4,
                tags = listOf("weather", "weekly", "5-day", "7-day", "outlook"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 0,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "weather_temp_card",
                title = "Temperature Glass Card",
                category = WidgetCategory.WEATHER,
                description = "Bold oversized degree readout with thermal tint gradient.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("weather", "temperature", "thermometer", "card"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 6,
                    secondaryTintIndex = 3,
                    fontStyle = FontStyleOption.GEOMETRIC
                )
            )
        )
        add(
            WidgetItem(
                id = "weather_animated_cond",
                title = "Atmospheric Liquid Sky",
                category = WidgetCategory.WEATHER,
                description = "Weather conditions paired with reactive fluid mist / rain wave dynamics.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isPopular = true,
                tags = listOf("weather", "animated", "liquid", "rain", "clouds"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 8,
                    manualLiquidLevel = 0.42f
                )
            )
        )
        add(
            WidgetItem(
                id = "weather_sun_cycle",
                title = "Sunrise & Sunset",
                category = WidgetCategory.WEATHER,
                description = "Solar arc trajectory showing today's exact sunrise and sunset times.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("weather", "sunrise", "sunset", "sun", "solar", "astronomy"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 3,
                    secondaryTintIndex = 6
                )
            )
        )
        add(
            WidgetItem(
                id = "weather_uv_aqi",
                title = "UV & Air Quality",
                category = WidgetCategory.WEATHER,
                description = "Live UV Index and US Air Quality Index meter with safety rating.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("weather", "uv", "aqi", "air quality", "pollution"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 1,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "weather_uv_index",
                title = "UV Exposure Index",
                category = WidgetCategory.WEATHER,
                description = "Live UV index gauge with sun protection guidance & solar peak note.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("weather", "uv", "sun", "index"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 3,
                    secondaryTintIndex = 6
                )
            )
        )
        add(
            WidgetItem(
                id = "weather_air_quality",
                title = "Air Quality Monitor",
                category = WidgetCategory.WEATHER,
                description = "Dedicated US AQI rating pill with clean-air health indicator bar.",
                sizeType = WidgetSizeType.PILL_2x1,
                isNewRelease = true,
                tags = listOf("weather", "aqi", "air", "breath", "index"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 1,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "weather_conditions",
                title = "Live Conditions Card",
                category = WidgetCategory.WEATHER,
                description = "Atmospheric sky summary with rain probability, humidity & feels-like.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                tags = listOf("weather", "conditions", "sky", "rain", "humidity"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 4,
                    secondaryTintIndex = 8
                )
            )
        )

        // ============================================================
        // C. BATTERY & POWER (6 distinct designs)
        // ============================================================
        add(
            WidgetItem(
                id = "battery_liquid",
                title = "Liquid Battery Gauge",
                category = WidgetCategory.BATTERY,
                description = "Real battery percentage drives live sensor-tilted fluid inside crystal glass.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isPopular = true,
                tags = listOf("battery", "liquid", "power", "charge"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 1,
                    secondaryTintIndex = 4,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "battery_circular",
                title = "Circular Battery Core",
                category = WidgetCategory.BATTERY,
                description = "Glowing swept arc gauge displaying live charge & power source.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isPopular = true,
                tags = listOf("battery", "ring", "circular", "arc", "percentage"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 4,
                    cornerRadiusDp = 32
                )
            )
        )
        add(
            WidgetItem(
                id = "battery_minimal",
                title = "Minimal Battery Pill",
                category = WidgetCategory.BATTERY,
                description = "Compact frosted capsule showing battery %, bar, and charging state.",
                sizeType = WidgetSizeType.PILL_2x1,
                tags = listOf("battery", "minimal", "pill", "compact"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 1
                )
            )
        )
        add(
            WidgetItem(
                id = "battery_health",
                title = "Battery Health & Temp",
                category = WidgetCategory.BATTERY,
                description = "Live thermal °C, voltage mV, technology, and BatteryManager health.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("battery", "health", "temperature", "voltage", "diagnostics"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    tintIndex = 3,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "battery_charging_anim",
                title = "Charging Surge Fluid",
                category = WidgetCategory.BATTERY,
                description = "High-energy bioluminescent charging chamber reacting to USB/AC/Wireless.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                tags = listOf("battery", "charging", "fast", "fluid", "surge"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 1,
                    secondaryTintIndex = 4,
                    glowIntensity = 0.85f
                )
            )
        )
        add(
            WidgetItem(
                id = "battery_stats",
                title = "Battery Telemetry Card",
                category = WidgetCategory.BATTERY,
                description = "Wide overview combining charge %, current mA, voltage, and thermal bar.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("battery", "stats", "telemetry", "current", "watt"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 8,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )

        // ============================================================
        // D. SYSTEM & NETWORK (8 distinct designs)
        // ============================================================
        add(
            WidgetItem(
                id = "sys_ram",
                title = "RAM Memory Usage",
                category = WidgetCategory.SYSTEM,
                description = "Real ActivityManager memory meter showing used vs total GB.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isPopular = true,
                tags = listOf("system", "ram", "memory", "performance"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 4,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "sys_storage",
                title = "Storage Volume",
                category = WidgetCategory.SYSTEM,
                description = "Live StatFs internal disk consumption with segmented glass bar.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("system", "storage", "disk", "gb", "space"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 2,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "sys_cpu",
                title = "CPU Core & ABI Card",
                category = WidgetCategory.SYSTEM,
                description = "Active core count, CPU architecture ABI, and system uptime readout.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("system", "cpu", "processor", "cores", "abi"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 3,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "sys_network",
                title = "Network Status Pill",
                category = WidgetCategory.SYSTEM,
                description = "Real-time ConnectivityManager online/offline state and link speed.",
                sizeType = WidgetSizeType.PILL_2x1,
                tags = listOf("system", "network", "internet", "online", "bandwidth"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 1
                )
            )
        )
        add(
            WidgetItem(
                id = "sys_wifi",
                title = "Wi-Fi Link Monitor",
                category = WidgetCategory.SYSTEM,
                description = "Wi-Fi transport status and estimated downstream link Mbps.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("system", "wifi", "wireless", "speed", "link"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "sys_mobile_data",
                title = "Cellular & Transport",
                category = WidgetCategory.SYSTEM,
                description = "Active mobile/VPN/Wi-Fi bearer classification and bandwidth cap.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("system", "mobile", "cellular", "5g", "data"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    tintIndex = 8
                )
            )
        )
        add(
            WidgetItem(
                id = "sys_device_info",
                title = "Device Specs Passport",
                category = WidgetCategory.SYSTEM,
                description = "Model name, Android OS build, API level, RAM & uptime summary.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("system", "device", "model", "android", "specs"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    tintIndex = 0,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "sys_dashboard",
                title = "System Monitor Dashboard",
                category = WidgetCategory.SYSTEM,
                description = "All-in-one RAM, Storage, CPU cores, Battery temp & Network matrix.",
                sizeType = WidgetSizeType.LARGE_4x4,
                isPopular = true,
                tags = listOf("system", "dashboard", "monitor", "hardware", "stats"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 4,
                    secondaryTintIndex = 2,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )

        // ============================================================
        // E. CALENDAR & PRODUCTIVITY (19 distinct designs)
        // ============================================================
        add(
            WidgetItem(
                id = "cal_month_grid",
                title = "Monthly Calendar Grid",
                category = WidgetCategory.CALENDAR,
                description = "Clean full-month frosted glass calendar highlighting today's date.",
                sizeType = WidgetSizeType.LARGE_4x4,
                isPopular = true,
                tags = listOf("calendar", "month", "grid", "dates"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 0
                )
            )
        )
        add(
            WidgetItem(
                id = "cal_daily_agenda",
                title = "Daily Agenda Card",
                category = WidgetCategory.CALENDAR,
                description = "Today's date paired with live upcoming CalendarContract events.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isPopular = true,
                requiresPermissionHint = "Calendar permission syncs real events",
                tags = listOf("calendar", "agenda", "schedule", "events"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 8
                )
            )
        )
        add(
            WidgetItem(
                id = "cal_upcoming_events",
                title = "Next Event Spotlight",
                category = WidgetCategory.CALENDAR,
                description = "Compact countdown and location for your very next calendar event.",
                sizeType = WidgetSizeType.SMALL_2x2,
                requiresPermissionHint = "Calendar permission syncs real events",
                tags = listOf("calendar", "next", "meeting", "event"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 2
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_todo",
                title = "Interactive To-Do List",
                category = WidgetCategory.CALENDAR,
                description = "Check off daily tasks directly on your dashboard or home screen.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isPopular = true,
                tags = listOf("todo", "tasks", "checklist", "productivity"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 1
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_quick_notes",
                title = "Quick Glass Note",
                category = WidgetCategory.CALENDAR,
                description = "Pinned sticky memo card customizable right inside GlassVibe Studio.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("notes", "memo", "sticky", "write"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 3,
                    isDarkGlass = true
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_habits",
                title = "Habit Streak Matrix",
                category = WidgetCategory.CALENDAR,
                description = "Tap to complete daily habits (Deep Work, Hydrate, Read) & track streaks.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("habits", "streak", "routine", "tracker"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 1,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_pomodoro",
                title = "Pomodoro Focus Vessel",
                category = WidgetCategory.CALENDAR,
                description = "25-minute deep work timer with reactive liquid progress & controls.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isPopular = true,
                tags = listOf("pomodoro", "focus", "timer", "work", "liquid"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 6,
                    secondaryTintIndex = 3,
                    viscosity = FluidViscosity.NEON_GEL
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_countdown_event",
                title = "Milestone Countdown",
                category = WidgetCategory.CALENDAR,
                description = "Custom named goal date countdown banner with progress indicator.",
                sizeType = WidgetSizeType.WIDE_4x1,
                tags = listOf("countdown", "milestone", "launch", "deadline"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 2
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_daily_goals",
                title = "Daily Goals Rings",
                category = WidgetCategory.CALENDAR,
                description = "Combined Tasks, Habits, and Hydration completion progress bars.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("goals", "progress", "rings", "daily"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_screen_time",
                title = "Digital Wellbeing Glass",
                category = WidgetCategory.CALENDAR,
                description = "Real UsageStatsManager daily screen-on total & top foreground app.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                requiresPermissionHint = "Optional Usage Access permission in Android Settings",
                tags = listOf("screen time", "wellbeing", "usage", "apps"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    tintIndex = 9
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_daily_planner",
                title = "Daily Focus Planner",
                category = WidgetCategory.CALENDAR,
                description = "Unified agenda blocks, top priority task, and focus completion summary.",
                sizeType = WidgetSizeType.LARGE_4x4,
                isNewRelease = true,
                tags = listOf("planner", "schedule", "daily", "focus", "agenda"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 8,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_reminder_card",
                title = "Pinned Reminder Card",
                category = WidgetCategory.CALENDAR,
                description = "One-tap toggleable frosted reminder card synced across home screen & Studio.",
                sizeType = WidgetSizeType.PILL_2x1,
                isNewRelease = true,
                tags = listOf("reminder", "alert", "toggle", "check", "note"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 3,
                    secondaryTintIndex = 1
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_focus_timer",
                title = "Deep Work Sprint Timer",
                category = WidgetCategory.CALENDAR,
                description = "Streamlined countdown bar with interactive Start/Pause sprint button.",
                sizeType = WidgetSizeType.WIDE_4x1,
                isNewRelease = true,
                tags = listOf("focus", "timer", "sprint", "pomodoro", "deep work"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 4,
                    secondaryTintIndex = 2,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "cal_today_card",
                title = "Today Date Card",
                category = WidgetCategory.CALENDAR,
                description = "Large frosted today card with weekday, day number and event count.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("calendar", "today", "date", "day"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 1,
                    secondaryTintIndex = 3
                )
            )
        )
        add(
            WidgetItem(
                id = "cal_week_strip",
                title = "Week Strip",
                category = WidgetCategory.CALENDAR,
                description = "Seven-day strip with today highlighted and event dots.",
                sizeType = WidgetSizeType.WIDE_4x1,
                isNewRelease = true,
                tags = listOf("calendar", "week", "strip", "days"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 3,
                    secondaryTintIndex = 1
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_next_task",
                title = "Next Task Tile",
                category = WidgetCategory.CALENDAR,
                description = "Compact next-task tile with progress count and one-tap complete.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("todo", "task", "next", "checklist"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 2,
                    secondaryTintIndex = 1
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_note_card",
                title = "Glass Note Card",
                category = WidgetCategory.CALENDAR,
                description = "Single paper-like glass note card with clean typography and empty state.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                tags = listOf("note", "memo", "paper", "glass"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 0,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_pinned_note",
                title = "Pinned Note",
                category = WidgetCategory.CALENDAR,
                description = "Wide pinned note with pin marker and the latest saved note text.",
                sizeType = WidgetSizeType.WIDE_4x1,
                isNewRelease = true,
                tags = listOf("note", "pinned", "memo", "latest"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 4,
                    secondaryTintIndex = 2
                )
            )
        )
        add(
            WidgetItem(
                id = "prod_reminder_list",
                title = "Reminders List",
                category = WidgetCategory.CALENDAR,
                description = "Upcoming reminders with relative time and a clear overdue accent.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                tags = listOf("reminder", "list", "upcoming", "overdue"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 3,
                    secondaryTintIndex = 2
                )
            )
        )

        // ============================================================
        // F. MUSIC & MEDIA (8 distinct designs)
        // ============================================================
        add(
            WidgetItem(
                id = "music_now_playing",
                title = "Now Playing Glass",
                category = WidgetCategory.MUSIC,
                description = "Live audio playback status, output route & working Play/Pause/Skip buttons.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isPopular = true,
                tags = listOf("music", "now playing", "audio", "media"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 5,
                    secondaryTintIndex = 2
                )
            )
        )
        add(
            WidgetItem(
                id = "music_album_art",
                title = "Vinyl Disc Glass",
                category = WidgetCategory.MUSIC,
                description = "Translucent rotating vinyl artwork motif with live play status.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("music", "vinyl", "album", "disc"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 2,
                    cornerRadiusDp = 32
                )
            )
        )
        add(
            WidgetItem(
                id = "music_controls",
                title = "Transport Control Deck",
                category = WidgetCategory.MUSIC,
                description = "Tactile Prev / Play-Pause / Next buttons dispatching Android media keys.",
                sizeType = WidgetSizeType.WIDE_4x1,
                tags = listOf("music", "controls", "buttons", "skip", "play"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    tintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "music_minimal",
                title = "Minimal Media Pill",
                category = WidgetCategory.MUSIC,
                description = "Compact glass capsule showing audio active badge & stream volume.",
                sizeType = WidgetSizeType.PILL_2x1,
                tags = listOf("music", "minimal", "pill", "volume"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 9
                )
            )
        )
        add(
            WidgetItem(
                id = "music_large",
                title = "Studio Deck 4×4",
                category = WidgetCategory.MUSIC,
                description = "Full-size glass audio station with output device, volume meter & deck controls.",
                sizeType = WidgetSizeType.LARGE_4x4,
                tags = listOf("music", "large", "studio", "player"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 5,
                    secondaryTintIndex = 8
                )
            )
        )
        add(
            WidgetItem(
                id = "music_visualizer",
                title = "Audio Fluid Visualizer",
                category = WidgetCategory.MUSIC,
                description = "Liquid resonance waves pulsing smoothly inside a smoked audio glass box.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isPopular = true,
                tags = listOf("music", "visualizer", "waves", "liquid", "eq"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 2,
                    secondaryTintIndex = 5,
                    viscosity = FluidViscosity.NEON_GEL
                )
            )
        )
        add(
            WidgetItem(
                id = "music_cassette",
                title = "Glass Cassette Tape",
                category = WidgetCategory.MUSIC,
                description = "Retro transparent cassette shell with dual reels & live media state.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("music", "cassette", "retro", "tape"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 3,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "music_audio_output",
                title = "Output & Volume Pill",
                category = WidgetCategory.MUSIC,
                description = "Displays real AudioManager output (Bluetooth/Wired/Speaker) & volume %.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("music", "bluetooth", "speaker", "headphones", "volume"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "music_playlist_shortcut",
                title = "Playlist Quick Deck",
                category = WidgetCategory.MUSIC,
                description = "Quick mood & audio deck shortcuts paired with live play/pause trigger.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                tags = listOf("music", "playlist", "mix", "shortcut", "audio"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 5,
                    secondaryTintIndex = 2
                )
            )
        )

        add(
            WidgetItem(
                id = "timer_ring",
                title = "Timer Ring",
                category = WidgetCategory.CLOCKS,
                description = "Live countdown ring that ticks down to zero with Start, Pause and Reset controls.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("timer", "countdown", "ring", "clock"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 2,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "timer_digits",
                title = "Timer Digits",
                category = WidgetCategory.CLOCKS,
                description = "Large countdown digits that tick live with Start, Pause and Reset controls.",
                sizeType = WidgetSizeType.WIDE_4x1,
                isNewRelease = true,
                tags = listOf("timer", "countdown", "digits", "clock"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 2,
                    secondaryTintIndex = 5
                )
            )
        )
        add(
            WidgetItem(
                id = "stopwatch_digits",
                title = "Stopwatch Digits",
                category = WidgetCategory.CLOCKS,
                description = "Second-precise elapsed time with Start, Stop, Lap and Reset controls.",
                sizeType = WidgetSizeType.WIDE_4x1,
                isNewRelease = true,
                tags = listOf("stopwatch", "elapsed", "lap", "clock"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 5,
                    secondaryTintIndex = 2
                )
            )
        )
        add(
            WidgetItem(
                id = "focus_session",
                title = "Focus Session",
                category = WidgetCategory.CALENDAR,
                description = "Focus timer ring with Start, Pause and Reset controls and a clean idle state.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("focus", "pomodoro", "timer", "session"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 1,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "music_app_launch",
                title = "Music App Launcher",
                category = WidgetCategory.MUSIC,
                description = "Open the phone's music app in one tap with a glass music tile.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("music", "app", "launch", "shortcut"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 4,
                    secondaryTintIndex = 2
                )
            )
        )

        // ============================================================
        // G. LIQUID PHYSICS SHOWCASE (10 distinct designs)
        // ============================================================
        add(
            WidgetItem(
                id = "liquid_battery_cell",
                title = "Liquid Energy Vessel",
                category = WidgetCategory.LIQUID,
                description = "Live battery energy fills a high-refraction sensor-tilted fluid tank.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isPopular = true,
                tags = listOf("liquid", "battery", "vessel", "sensor", "physics"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 1,
                    secondaryTintIndex = 4,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "liquid_screen_time_beaker",
                title = "Screen Time Lab Beaker",
                category = WidgetCategory.LIQUID,
                description = "Graduated glass beaker whose fluid level tracks today's screen usage.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isPopular = true,
                tags = listOf("liquid", "beaker", "screen time", "lab"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 2,
                    secondaryTintIndex = 4,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "liquid_hydro_flask",
                title = "Hydration Fluid Flask",
                category = WidgetCategory.LIQUID,
                description = "Real daily water intake rendered as sloshing crystalline hydration.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isPopular = true,
                tags = listOf("liquid", "water", "hydration", "flask"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 0,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "liquid_mana_orb",
                title = "Neon Elixir Orb",
                category = WidgetCategory.LIQUID,
                description = "Rounded potion sphere filled with luminescent gel that swirls on tilt.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                tags = listOf("liquid", "orb", "potion", "mana", "glow"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 2,
                    secondaryTintIndex = 5,
                    cornerRadiusDp = 40,
                    viscosity = FluidViscosity.NEON_GEL
                )
            )
        )
        add(
            WidgetItem(
                id = "liquid_mercury_level",
                title = "Mercury Spirit Level",
                category = WidgetCategory.LIQUID,
                description = "Dense metallic fluid horizon measuring live tilt angle in degrees.",
                sizeType = WidgetSizeType.WIDE_4x1,
                isLiquid = true,
                tags = listOf("liquid", "level", "mercury", "angle", "sensor"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 7,
                    secondaryTintIndex = 0,
                    viscosity = FluidViscosity.MERCURY,
                    manualLiquidLevel = 0.50f
                )
            )
        )
        add(
            WidgetItem(
                id = "liquid_lava_lamp",
                title = "Magma Amber Vessel",
                category = WidgetCategory.LIQUID,
                description = "Thick high-viscosity honey/magma liquid with slow hypnotic wave decay.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                tags = listOf("liquid", "lava", "amber", "viscous", "slow"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 6,
                    secondaryTintIndex = 3,
                    viscosity = FluidViscosity.HONEY,
                    manualLiquidLevel = 0.60f
                )
            )
        )
        add(
            WidgetItem(
                id = "liquid_zen_ripple",
                title = "Zen Ripple Chamber",
                category = WidgetCategory.LIQUID,
                description = "Tap anywhere to inject calm circular ripples into shallow indigo water.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                tags = listOf("liquid", "zen", "calm", "ripple", "relax"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 8,
                    secondaryTintIndex = 9,
                    viscosity = FluidViscosity.WATER,
                    manualLiquidLevel = 0.58f
                )
            )
        )
        add(
            WidgetItem(
                id = "liquid_physics_telemetry",
                title = "G-Force Slosh Telemetry",
                category = WidgetCategory.LIQUID,
                description = "Live pitch, tilt angle, gravity magnitude & wave energy oscilloscope.",
                sizeType = WidgetSizeType.LARGE_4x4,
                isLiquid = true,
                tags = listOf("liquid", "telemetry", "gyroscope", "gravity", "lab"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 4,
                    secondaryTintIndex = 1,
                    fontStyle = FontStyleOption.MONO_TECH,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "liquid_hourglass",
                title = "Fluid Hourglass",
                category = WidgetCategory.LIQUID,
                description = "Dual-zone fluid level synced to Pomodoro or hourly elapsed progress.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                tags = listOf("liquid", "hourglass", "time", "sand"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 3,
                    secondaryTintIndex = 6,
                    viscosity = FluidViscosity.HONEY
                )
            )
        )
        add(
            WidgetItem(
                id = "liquid_prism_chamber",
                title = "Aurora Fluid Chamber",
                category = WidgetCategory.LIQUID,
                description = "Iridescent aurora prism fluid showcasing full 360° inversion physics.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isPopular = true,
                tags = listOf("liquid", "aurora", "prism", "invert"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 1,
                    secondaryTintIndex = 2,
                    viscosity = FluidViscosity.WATER,
                    manualLiquidLevel = 0.64f
                )
            )
        )

        // ============================================================
        // H. LIFESTYLE & PERSONALIZATION (14 distinct designs)
        // ============================================================
        add(
            WidgetItem(
                id = "life_photo_frame",
                title = "Glass Photo Frame",
                category = WidgetCategory.LIFESTYLE,
                description = "Showcase any chosen gallery photo (Android Photo Picker) inside a crystal rim.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isPopular = true,
                tags = listOf("photo", "frame", "gallery", "picture", "memory"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 0,
                    cornerRadiusDp = 28
                )
            )
        )
        add(
            WidgetItem(
                id = "life_photo_spotlight",
                title = "Photo Spotlight Card",
                category = WidgetCategory.LIFESTYLE,
                description = "Wide editorial photo showcase with custom caption & frosted lower glass bar.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("photo", "spotlight", "wide", "frame"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 9
                )
            )
        )
        add(
            WidgetItem(
                id = "life_daily_quote",
                title = "Daily Quote Glass",
                category = WidgetCategory.LIFESTYLE,
                description = "Curated daily wisdom quote rendered in editorial serif typography.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isPopular = true,
                tags = listOf("quote", "wisdom", "inspiration", "text"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 9,
                    fontStyle = FontStyleOption.EDITORIAL_SERIF
                )
            )
        )
        add(
            WidgetItem(
                id = "life_motivation",
                title = "Focus Mantra Poster",
                category = WidgetCategory.LIFESTYLE,
                description = "Minimalist bold typography mantra card customized with your own statement.",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("motivation", "mantra", "affirmation", "minimal"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    tintIndex = 3,
                    fontStyle = FontStyleOption.GEOMETRIC
                )
            )
        )
        add(
            WidgetItem(
                id = "life_fitness_rings",
                title = "Activity & Wellness",
                category = WidgetCategory.LIFESTYLE,
                description = "Combined daily step progress, hydration goal & active habits rings.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                requiresPermissionHint = "Optional Activity Recognition permission for step sensor",
                tags = listOf("fitness", "wellness", "activity", "health"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 1,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "life_step_counter",
                title = "Live Step Counter",
                category = WidgetCategory.LIFESTYLE,
                description = "Hardware TYPE_STEP_COUNTER daily step tally toward your goal.",
                sizeType = WidgetSizeType.SMALL_2x2,
                requiresPermissionHint = "Activity Recognition permission reads device step sensor",
                tags = listOf("steps", "walk", "pedometer", "fitness"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 1
                )
            )
        )
        add(
            WidgetItem(
                id = "life_water_tracker",
                title = "Hydration Glass Tracker",
                category = WidgetCategory.LIFESTYLE,
                description = "Interactive +250ml water intake log with rising sloshing fluid level.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isPopular = true,
                tags = listOf("water", "hydration", "drink", "liquid", "health"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 0,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "life_crypto_btc",
                title = "Bitcoin Live Glass",
                category = WidgetCategory.LIFESTYLE,
                description = "Real CoinGecko BTC spot USD price & 24h change percentage.",
                sizeType = WidgetSizeType.PILL_2x1,
                tags = listOf("crypto", "bitcoin", "btc", "price", "market"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    tintIndex = 3,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "life_crypto_multi",
                title = "Crypto Market Matrix",
                category = WidgetCategory.LIFESTYLE,
                description = "Live BTC, ETH & SOL real-time quotes with 24h delta badges.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("crypto", "btc", "eth", "sol", "portfolio"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 3,
                    secondaryTintIndex = 2,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "life_app_launcher",
                title = "Glass App Dock",
                category = WidgetCategory.LIFESTYLE,
                description = "1-tap frosted dock launching your chosen installed Android apps.",
                sizeType = WidgetSizeType.WIDE_4x1,
                isPopular = true,
                tags = listOf("launcher", "apps", "dock", "shortcuts"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 0,
                    iconStyle = IconStyleOption.DUOTONE
                )
            )
        )
        add(
            WidgetItem(
                id = "life_quick_shortcuts",
                title = "Quick Action Tiles",
                category = WidgetCategory.LIFESTYLE,
                description = "2×2 grid of fast utility shortcuts (Settings, Clock, Calendar, Studio).",
                sizeType = WidgetSizeType.SMALL_2x2,
                tags = listOf("shortcuts", "tools", "quick", "actions"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 8,
                    iconStyle = IconStyleOption.FILLED
                )
            )
        )
        add(
            WidgetItem(
                id = "life_dynamic_bar",
                title = "Dynamic Status Capsule",
                category = WidgetCategory.LIFESTYLE,
                description = "Compact live pill adapting to charging, playing media, or Pomodoro timer.",
                sizeType = WidgetSizeType.WIDE_4x1,
                isLiquid = true,
                isPopular = true,
                tags = listOf("dynamic", "capsule", "status", "pill", "live"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 2,
                    secondaryTintIndex = 4,
                    cornerRadiusDp = 32
                )
            )
        )
        add(
            WidgetItem(
                id = "life_greeting_card",
                title = "Smart Morning Glass",
                category = WidgetCategory.LIFESTYLE,
                description = "Time-of-day greeting paired with local weather & battery glance.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                tags = listOf("greeting", "welcome", "summary", "morning"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 9,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "life_breathing_calm",
                title = "Mindful Breath Capsule",
                category = WidgetCategory.LIFESTYLE,
                description = "Guided 4-4-4 calm breathing fluid visual for quick desktop resets.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                tags = listOf("breathe", "mindfulness", "calm", "wellness"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 1,
                    secondaryTintIndex = 9,
                    viscosity = FluidViscosity.HONEY
                )
            )
        )
        add(
            WidgetItem(
                id = "life_personal_info",
                title = "Personal Identity Card",
                category = WidgetCategory.LIFESTYLE,
                description = "Customizable frosted profile badge showing your name, role & flow status.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                tags = listOf("personal", "profile", "bio", "name", "status"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 9,
                    secondaryTintIndex = 4,
                    fontStyle = FontStyleOption.GEOMETRIC
                )
            )
        )
        add(
            WidgetItem(
                id = "life_daily_progress",
                title = "Daily Progress Ring",
                category = WidgetCategory.LIFESTYLE,
                description = "Compact circular score combining daily goals, habits, and hydration %.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("progress", "ring", "daily", "goals", "score"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 1,
                    secondaryTintIndex = 4
                )
            )
        )

        // ============================================================
        // I. DECORATIVE & AESTHETIC WIDGETS (10 distinct designs)
        // ============================================================
        add(
            WidgetItem(
                id = "deco_aurora_glass",
                title = "Aurora Glass Canvas",
                category = WidgetCategory.DECORATIVE,
                description = "Polar emerald & ultraviolet chromatic ribbons behind translucent frost.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isPopular = true,
                isNewRelease = true,
                tags = listOf("decorative", "aurora", "glass", "aesthetic", "gradient"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 1,
                    secondaryTintIndex = 2,
                    glowIntensity = 0.85f
                )
            )
        )
        add(
            WidgetItem(
                id = "deco_crystal_clock",
                title = "Crystal Facet Watch",
                category = WidgetCategory.DECORATIVE,
                description = "Jewelry-inspired faceted crystal bezel framing a minimalist timepiece.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isPopular = true,
                isNewRelease = true,
                tags = listOf("decorative", "crystal", "clock", "luxury", "minimal"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 0,
                    secondaryTintIndex = 9,
                    cornerRadiusDp = 34,
                    fontStyle = FontStyleOption.EDITORIAL_SERIF
                )
            )
        )
        add(
            WidgetItem(
                id = "deco_liquid_glass_card",
                title = "Liquid Glass Sculpture",
                category = WidgetCategory.DECORATIVE,
                description = "Pure reactive optical liquid sculpture tilting smoothly with gravity.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isPopular = true,
                isNewRelease = true,
                tags = listOf("decorative", "liquid", "sculpture", "fluid", "art"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 2,
                    manualLiquidLevel = 0.62f,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "deco_gradient_typo",
                title = "Gradient Typography Poster",
                category = WidgetCategory.DECORATIVE,
                description = "Bold expressive poster typography layered over luminous frosted glass.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                tags = listOf("decorative", "typography", "poster", "gradient", "type"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 5,
                    secondaryTintIndex = 2,
                    fontStyle = FontStyleOption.GEOMETRIC
                )
            )
        )
        add(
            WidgetItem(
                id = "deco_minimal_quote",
                title = "Minimalist Quote Plinth",
                category = WidgetCategory.DECORATIVE,
                description = "Ultra-clean editorial reflection quote with hairline glass border.",
                sizeType = WidgetSizeType.WIDE_4x1,
                isNewRelease = true,
                tags = listOf("decorative", "quote", "minimal", "clean", "aesthetic"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 0,
                    glassAlpha = 0.16f,
                    fontStyle = FontStyleOption.EDITORIAL_SERIF
                )
            )
        )
        add(
            WidgetItem(
                id = "deco_abstract_art",
                title = "Abstract Geometric Glass",
                category = WidgetCategory.DECORATIVE,
                description = "Overlapping Bauhaus glass orbs, arcs & translucent prisms.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("decorative", "abstract", "art", "shapes", "bauhaus"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 6,
                    secondaryTintIndex = 8
                )
            )
        )
        add(
            WidgetItem(
                id = "deco_digital_art",
                title = "Cyber Horizon Matrix",
                category = WidgetCategory.DECORATIVE,
                description = "Neon perspective grid & synthwave glass horizon card.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                tags = listOf("decorative", "digital", "cyber", "neon", "synth"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 2,
                    secondaryTintIndex = 4,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "deco_transparent_photo",
                title = "Frosted Polaroid Glass",
                category = WidgetCategory.DECORATIVE,
                description = "Soft translucent photo showcase framed inside frosted crystal.",
                sizeType = WidgetSizeType.LARGE_4x4,
                isNewRelease = true,
                tags = listOf("decorative", "photo", "transparent", "gallery", "polaroid"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 0,
                    cornerRadiusDp = 28
                )
            )
        )
        add(
            WidgetItem(
                id = "deco_ambient_color",
                title = "Ambient Chromatic Tile",
                category = WidgetCategory.DECORATIVE,
                description = "Minimalist mood color swatch adapting cleanly to your chosen tint.",
                sizeType = WidgetSizeType.PILL_2x1,
                isNewRelease = true,
                tags = listOf("decorative", "ambient", "color", "mood", "swatch"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 9,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "deco_elegant_date",
                title = "Elegant Editorial Date",
                category = WidgetCategory.DECORATIVE,
                description = "Oversized magazine date plaque in refined serif glass typography.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("decorative", "date", "elegant", "serif", "calendar"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    tintIndex = 3,
                    fontStyle = FontStyleOption.EDITORIAL_SERIF
                )
            )
        )

        // ============================================================
        // J. INTERACTIVE GAME WIDGETS (22 playable games)
        // ============================================================
        add(
            WidgetItem(
                id = "game_widget_2048",
                title = "2048 Mini Launcher",
                category = WidgetCategory.GAMES,
                description = "Displays your best 2048 score & launches straight into the tile board.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isPopular = true,
                isNewRelease = true,
                gameId = "game_2048",
                tags = listOf("game", "2048", "puzzle", "launcher", "arcade"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 3,
                    secondaryTintIndex = 6,
                    fontStyle = FontStyleOption.GEOMETRIC
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_tictactoe",
                title = "Tic-Tac-Toe Playable",
                category = WidgetCategory.GAMES,
                description = "Tap-to-play 3×3 board directly on your home screen with smart AI or 2-player mode.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isPopular = true,
                isNewRelease = true,
                gameId = "game_tictactoe",
                tags = listOf("game", "tictactoe", "interactive", "board", "ai", "2p"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 0,
                    secondaryTintIndex = 4,
                    fontStyle = FontStyleOption.GEOMETRIC
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_nummerge",
                title = "Number Merge 3×3",
                category = WidgetCategory.GAMES,
                description = "Interactive 3×3 cluster merge board playable directly on your home screen.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                gameId = "game_nummerge",
                tags = listOf("game", "number merge", "interactive", "puzzle", "tiles"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 2,
                    secondaryTintIndex = 7,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_sudoku",
                title = "Mini 4×4 Sudoku Board",
                category = WidgetCategory.GAMES,
                description = "Interactive 4×4 Sudoku grid playable right on your home screen plus daily link.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                gameId = "game_sudoku",
                tags = listOf("game", "sudoku", "interactive", "daily", "logic"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 8,
                    secondaryTintIndex = 4,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_memory",
                title = "Memory Match 2×4 Board",
                category = WidgetCategory.GAMES,
                description = "Flip pairs directly inside your home-screen glass widget and beat your move record.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                gameId = "game_memory",
                tags = listOf("game", "memory", "cards", "interactive", "brain"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 2,
                    secondaryTintIndex = 5
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_water_sort",
                title = "Water Sort Interactive",
                category = WidgetCategory.GAMES,
                description = "Tap-to-pour 4-tube Aqua puzzle playable right on your home screen with splash feedback.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isPopular = true,
                isNewRelease = true,
                gameId = "aqua_water_sort",
                tags = listOf("game", "water sort", "aqua", "liquid", "tubes", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 1,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_bubble_pop",
                title = "Bubble Pop Stress Relief",
                category = WidgetCategory.GAMES,
                description = "Floating neon bubbles preview card that opens instant Bubble Pop.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isPopular = true,
                isNewRelease = true,
                gameId = "game_bubblepop",
                tags = listOf("game", "bubble", "pop", "relax", "arcade"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 5,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_reaction",
                title = "Reaction Reflex Pad",
                category = WidgetCategory.GAMES,
                description = "Tap to arm and tap again to measure instant home-screen reaction time in ms.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                gameId = "game_reaction",
                tags = listOf("game", "reaction", "reflex", "interactive", "speed", "ms"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    tintIndex = 1,
                    secondaryTintIndex = 4,
                    fontStyle = FontStyleOption.MONO_TECH
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_daily_puzzle",
                title = "Daily Puzzle Deck",
                category = WidgetCategory.GAMES,
                description = "Daily rotating 4×4 glass challenge playable directly on your home screen.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                gameId = "game_word",
                tags = listOf("game", "word", "daily", "puzzle", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 9,
                    secondaryTintIndex = 8
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_perfect_pour",
                title = "Perfect Pour Challenge",
                category = WidgetCategory.GAMES,
                description = "Liquid meniscus challenge launcher showing highest level & best accuracy.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isNewRelease = true,
                gameId = "aqua_perfect_pour",
                tags = listOf("game", "perfect pour", "aqua", "liquid", "physics"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 8,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_sliding",
                title = "Sliding Puzzle",
                category = WidgetCategory.GAMES,
                description = "Tap the tile next to the empty slot to slide the 3×3 board back into order.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                gameId = "game_sliding",
                tags = listOf("game", "sliding", "puzzle", "tiles", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 6,
                    secondaryTintIndex = 3
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_color_match",
                title = "Color Match",
                category = WidgetCategory.GAMES,
                description = "Tap the color that matches the ink, not the word, and beat the clock.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                gameId = "game_colormatch",
                tags = listOf("game", "color", "match", "speed", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    tintIndex = 3,
                    secondaryTintIndex = 4
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_blocks",
                title = "Block Puzzle",
                category = WidgetCategory.GAMES,
                description = "Drop blocks into a column and clear full rows on your home screen.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                gameId = "game_blocks",
                tags = listOf("game", "blocks", "puzzle", "rows", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    tintIndex = 0,
                    secondaryTintIndex = 6
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_pipes",
                title = "Pipes",
                category = WidgetCategory.GAMES,
                description = "Rotate each pipe piece to line up every connection and check your work.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                gameId = "game_pipes",
                tags = listOf("game", "pipes", "rotate", "puzzle", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.PRISM,
                    tintIndex = 1,
                    secondaryTintIndex = 5
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_liquid_pour",
                title = "Liquid Pour",
                category = WidgetCategory.GAMES,
                description = "Pour between three jugs to measure exactly 4 units and win.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isNewRelease = true,
                gameId = "aqua_liquid_pour",
                tags = listOf("game", "liquid", "pour", "jug", "aqua", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 1,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_fill_glass",
                title = "Fill Glass",
                category = WidgetCategory.GAMES,
                description = "Tap Start, then Stop when the glass reaches the line for a perfect fill.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isNewRelease = true,
                gameId = "aqua_fill_glass",
                tags = listOf("game", "fill", "glass", "timing", "aqua", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 2,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_color_mix",
                title = "Color Mix",
                category = WidgetCategory.GAMES,
                description = "Mix red, green and blue to match the target color swatch.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isNewRelease = true,
                gameId = "aqua_color_mix",
                tags = listOf("game", "color", "mix", "rgb", "aqua", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 5,
                    secondaryTintIndex = 3,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_water_ripple",
                title = "Water Ripple",
                category = WidgetCategory.GAMES,
                description = "Tap to start the ripple, then tap Stop when the ring peaks.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isNewRelease = true,
                gameId = "aqua_water_ripple",
                tags = listOf("game", "ripple", "timing", "aqua", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 6,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_ball_maze",
                title = "Ball Maze",
                category = WidgetCategory.GAMES,
                description = "Guide the ball through the glass maze to the goal without hitting walls.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isNewRelease = true,
                gameId = "aqua_ball_maze",
                tags = listOf("game", "ball", "maze", "moves", "aqua", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 1,
                    secondaryTintIndex = 4,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_liquid_balance",
                title = "Liquid Balance",
                category = WidgetCategory.GAMES,
                description = "Tilt the balance left and right until the level settles at zero.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isNewRelease = true,
                gameId = "aqua_liquid_balance",
                tags = listOf("game", "balance", "tilt", "aqua", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 4,
                    secondaryTintIndex = 5,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_bubble_escape",
                title = "Bubble Escape",
                category = WidgetCategory.GAMES,
                description = "Switch lanes and step forward to dodge obstacles and escape.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isLiquid = true,
                isNewRelease = true,
                gameId = "aqua_bubble_escape",
                tags = listOf("game", "bubble", "escape", "lanes", "aqua", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 2,
                    secondaryTintIndex = 4,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "game_widget_sort_layers",
                title = "Sort Layers",
                category = WidgetCategory.GAMES,
                description = "Swap neighboring glass layers until all four are in order.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isLiquid = true,
                isNewRelease = true,
                gameId = "aqua_sort_layers",
                tags = listOf("game", "sort", "layers", "swap", "aqua", "interactive"),
                defaultCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    tintIndex = 3,
                    secondaryTintIndex = 6,
                    viscosity = FluidViscosity.WATER
                )
            )
        )
        add(
            WidgetItem(
                id = "fin_budget_ring",
                title = "Budget Ring",
                category = WidgetCategory.LIFESTYLE,
                description = "Monthly budget ring with the real amount spent this month.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("finance", "budget", "ring", "spending", "money"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, tintIndex = 3, cornerRadiusDp = 28)
            )
        )
        add(
            WidgetItem(
                id = "fin_spend_bar",
                title = "Monthly Spend",
                category = WidgetCategory.LIFESTYLE,
                description = "Wide bar tile with real spending this month against your budget.",
                sizeType = WidgetSizeType.WIDE_4x1,
                isNewRelease = true,
                tags = listOf("finance", "spend", "bar", "monthly", "money"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, tintIndex = 3, cornerRadiusDp = 28)
            )
        )
        add(
            WidgetItem(
                id = "fin_savings_target",
                title = "Savings Target",
                category = WidgetCategory.LIFESTYLE,
                description = "Savings goal progress with saved and target amounts.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                tags = listOf("finance", "savings", "goal", "progress", "money"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, tintIndex = 3, cornerRadiusDp = 28)
            )
        )
        add(
            WidgetItem(
                id = "fin_quick_add",
                title = "Quick Add Expense",
                category = WidgetCategory.LIFESTYLE,
                description = "One-tap shortcut that opens the add-expense form in the app.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("finance", "expense", "quick", "add", "shortcut"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, tintIndex = 3, cornerRadiusDp = 28)
            )
        )
        add(
            WidgetItem(
                id = "health_water_ring",
                title = "Water Intake",
                category = WidgetCategory.LIFESTYLE,
                description = "Hydration ring with a real + button to log a glass of water.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("health", "water", "hydration", "ring", "plus"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, tintIndex = 4, cornerRadiusDp = 28)
            )
        )
        add(
            WidgetItem(
                id = "health_activity_summary",
                title = "Activity Summary",
                category = WidgetCategory.LIFESTYLE,
                description = "Steps and hydration summary built from real activity data.",
                sizeType = WidgetSizeType.MEDIUM_4x2,
                isNewRelease = true,
                tags = listOf("health", "activity", "steps", "water", "summary"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, tintIndex = 4, cornerRadiusDp = 28)
            )
        )
        add(
            WidgetItem(
                id = "util_calculator",
                title = "Calculator Shortcut",
                category = WidgetCategory.LIFESTYLE,
                description = "Opens the built-in calculator directly from the home screen.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("utility", "calculator", "math", "shortcut"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, tintIndex = 0, cornerRadiusDp = 28)
            )
        )
        add(
            WidgetItem(
                id = "util_qr_scanner",
                title = "QR Scanner Shortcut",
                category = WidgetCategory.LIFESTYLE,
                description = "Opens the app scanner screen to scan QR and barcode codes.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("utility", "qr", "barcode", "scanner", "shortcut"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, tintIndex = 0, cornerRadiusDp = 28)
            )
        )
        add(
            WidgetItem(
                id = "util_torch",
                title = "Torch Toggle",
                category = WidgetCategory.LIFESTYLE,
                description = "Toggles the device torch on and off with one tap.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("utility", "torch", "flashlight", "toggle", "light"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.NEON_EDGE, tintIndex = 0, secondaryTintIndex = 2),
            )
        )
        add(
            WidgetItem(
                id = "util_birthday_countdown",
                title = "Birthday Countdown",
                category = WidgetCategory.LIFESTYLE,
                description = "Countdown in days to your birthday or anniversary date.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("utility", "birthday", "anniversary", "countdown", "date"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, tintIndex = 5, cornerRadiusDp = 28)
            )
        )
        add(
            WidgetItem(
                id = "shortcut_glass_icon",
                title = "Glass App Icon",
                category = WidgetCategory.LIFESTYLE,
                description = "Any installed app icon remade as glass, in 7 styles. Tap to open the real app.",
                sizeType = WidgetSizeType.SMALL_2x2,
                isNewRelease = true,
                tags = listOf("shortcut", "icon", "app", "launcher", "glass icon", "apps"),
                defaultCustomization = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, tintIndex = 5, cornerRadiusDp = 28)
            )
        )
    }

    fun findById(id: String): WidgetItem? = allWidgets.find { it.id == id }

    fun getWidgetsByCategory(category: WidgetCategory): List<WidgetItem> =
        allWidgets.filter { it.category == category }

    fun getPopularWidgets(): List<WidgetItem> =
        allWidgets.filter { it.isPopular }

    fun getNewReleases(): List<WidgetItem> =
        allWidgets.filter { it.isNewRelease }

    fun getLiquidWidgets(): List<WidgetItem> =
        allWidgets.filter { it.isLiquid || it.category == WidgetCategory.LIQUID }

    fun getWidgetsByGameId(gameId: String): List<WidgetItem> =
        allWidgets.filter { it.gameId == gameId }

    fun searchWidgets(query: String, category: WidgetCategory? = null): List<WidgetItem> {
        val base = if (category != null) getWidgetsByCategory(category) else allWidgets
        val q = query.trim().lowercase()
        if (q.isEmpty()) return base
        return base.filter {
            it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.category.title.lowercase().contains(q) ||
                it.tags.any { tag -> tag.lowercase().contains(q) }
        }
    }
}
