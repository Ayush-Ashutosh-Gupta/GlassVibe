package com.aagstudios.glassvibe.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.CalendarContract
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.aagstudios.glassvibe.MainActivity
import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetInstanceConfig
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.ui.theme.FontStyleOption
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.WidgetCapabilitySpec
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameEngine
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameStore
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameWidgets
import com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetDrawer
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Multi-layer hybrid RemoteViews binder:
 * - Layer 1: Cached static frosted glass shell / photo frame (`@id/widget_glass_bg_image`)
 * - Layer 2: Independently animated transparent liquid wave (`@id/widget_liquid_image`)
 * - Layer 3: Optional custom canvas graphic overlay (`@id/widget_glass_image`, hidden for pure native widgets)
 * - Layer 4: Native Android RemoteViews components (`TextClock`, `Chronometer`, `ProgressBar`, `Button`, `TextView`, clickable rows)
 */
private val GLASS_PALETTES = setOf("violet", "midnight_blue", "emerald", "amber_sand", "rose", "graphite")

object HybridWidgetRemoteViewsBinder {

    fun layoutForCategory(category: WidgetCategory): Int = when (category) {
        WidgetCategory.CLOCKS -> R.layout.widget_hybrid_clock
        WidgetCategory.BATTERY -> R.layout.widget_hybrid_battery
        WidgetCategory.WEATHER -> R.layout.widget_hybrid_weather
        WidgetCategory.CALENDAR -> R.layout.widget_hybrid_calendar_prod
        WidgetCategory.MUSIC -> R.layout.widget_hybrid_music
        WidgetCategory.SYSTEM -> R.layout.widget_hybrid_system
        WidgetCategory.LIQUID -> R.layout.widget_hybrid_liquid
        WidgetCategory.LIFESTYLE -> R.layout.widget_hybrid_lifestyle
        WidgetCategory.DECORATIVE -> R.layout.widget_hybrid_decorative
        WidgetCategory.GAMES -> R.layout.widget_hybrid_games
    }

    fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        widget: WidgetItem,
        instanceConfig: WidgetInstanceConfig,
        sysData: RealSystemDataState,
        scaleMultiplier: Float = 1.0f,
        bypassCache: Boolean = false
    ): RemoteViews {
        val custom = instanceConfig.customization
        val layoutId = if (IosWidgetRouting.isShortcut(widget.id))
            R.layout.widget_hybrid_shortcut
        else if (IosWidgetRouting.isGame(widget.id))
            R.layout.widget_hybrid_games_kit
        else layoutForCategory(widget.category)
        val views = RemoteViews(context.packageName, layoutId)
        views.setViewVisibility(R.id.widget_placeholder_container, View.GONE)

        val isLiquidWidget = widget.isLiquid || widget.category == WidgetCategory.LIQUID
        val cap = WidgetCapabilitySpec.forWidget(widget)
        val sharedMode = if (IosWidgetRouting.forceFullCanvas(widget.id)) {
            SharedRenderMode.REMOTE_FULL_CANVAS
        } else when {
            cap.usesNativeTextClock -> SharedRenderMode.REMOTE_WITH_NATIVE_CLOCK
            cap.usesNativeChronometer -> SharedRenderMode.REMOTE_WITH_NATIVE_CHRONO
            cap.hasInteractiveRemoteControls -> SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE
            else -> SharedRenderMode.REMOTE_FULL_CANVAS
        }

        // One composite bitmap: shell -> liquid -> shared content -> foreground, in the
        // same order and at the same bounds as the in-app WidgetRenderer. The legacy
        // liquid and glass image views stay hidden so only one bitmap crosses Binder.
        val composite = GlassWidgetBitmapRenderer.renderCompositeLayer(
            context = context,
            appWidgetId = appWidgetId,
            widget = widget,
            customization = custom,
            widthDp = instanceConfig.widthDp,
            heightDp = instanceConfig.heightDp,
            mode = sharedMode,
            sysData = sysData,
            bypassCache = bypassCache || scaleMultiplier < 1.0f,
            scaleMultiplier = scaleMultiplier
        )
        views.setImageViewBitmap(R.id.widget_glass_bg_image, composite)
        views.setContentDescription(R.id.widget_glass_bg_image, "${widget.title} widget")
        views.setViewVisibility(R.id.widget_liquid_image, View.GONE)
        views.setViewVisibility(R.id.widget_glass_image, View.GONE)

        // Common Header + Colors + Root Click. Visual tokens drive the foreground
        // so every text layer matches the in-app palette exactly.
        val tokens = com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens.resolve(context, custom)
        val fg = tokens.fgPrimary
        val fgMuted = tokens.fgMuted
        val accent = tokens.glowTint
        val scale = custom.textScale.coerceIn(0.8f, 1.35f)

        val openPending = buildOpenPendingIntent(context, appWidgetId, widget)
        val sloshPending = buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_SLOSH, slot = 11)
        val rootPending = when {
            IosWidgetRouting.isShortcut(widget.id) -> buildShortcutPendingIntent(context, appWidgetId)
            IosWidgetRouting.isGame(widget.id) ->
                buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_CELL_TAP, -1, widget.id, slot = 60)
            IosWidgetRouting.isKitWidget(widget.id) && (widget.id == "prod_todo" || widget.id == "prod_next_task") ->
                buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_TODO_NEXT, slot = 15)
            IosWidgetRouting.isKitWidget(widget.id) && (widget.id == "prod_reminder_card" || widget.id == "prod_reminder_list") ->
                buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_TOGGLE_REMINDER, slot = 16)
            IosWidgetRouting.isKitWidget(widget.id) && (widget.id == "music_album_art" || widget.id == "music_minimal" || widget.id == "music_visualizer" || widget.id == "music_cassette") ->
                buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_MEDIA_PLAY_PAUSE, slot = 17)
            IosWidgetRouting.isKitWidget(widget.id) && (widget.id == "music_playlist_shortcut" || widget.id == "music_app_launch") ->
                buildMusicAppPendingIntent(context, appWidgetId, openPending)
            IosWidgetRouting.isKitWidget(widget.id) && widget.id == "util_torch" ->
                buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_TORCH_TOGGLE, slot = 51)
            IosWidgetRouting.isKitWidget(widget.id) && widget.id == "fin_quick_add" ->
                buildQuickToolPendingIntent(context, appWidgetId, "expense", openPending)
            IosWidgetRouting.isKitWidget(widget.id) && widget.id == "util_calculator" ->
                buildQuickToolPendingIntent(context, appWidgetId, "calculator", openPending)
            IosWidgetRouting.isKitWidget(widget.id) && widget.id == "util_qr_scanner" ->
                buildQuickToolPendingIntent(context, appWidgetId, "scan", openPending)
            widget.category == WidgetCategory.GAMES && widget.gameId != null && !cap.hasInteractiveRemoteControls ->
                buildLaunchGamePendingIntent(context, appWidgetId, widget.gameId)
            isLiquidWidget -> sloshPending
            else -> openPending
        }
        views.setOnClickPendingIntent(R.id.widget_root, rootPending)

        if (widget.category == WidgetCategory.MUSIC || widget.category == WidgetCategory.CLOCKS ||
            widget.category == WidgetCategory.CALENDAR || IosWidgetDrawer.hasOverlayControls(widget.id)
        ) {
            bindKitOverlayControls(context, views, appWidgetId, widget, sysData, tokens)
        }

        if (sharedMode == SharedRenderMode.REMOTE_FULL_CANVAS) {
            views.setViewVisibility(R.id.widget_content_column, View.GONE)
            return views
        }

        views.setViewVisibility(R.id.widget_content_column, View.VISIBLE)
        views.setTextViewText(R.id.widget_header_title, widget.title.uppercase(Locale.getDefault()))
        views.setTextColor(R.id.widget_header_title, fgMuted)
        views.setViewVisibility(R.id.widget_header_title, if (custom.showHeader) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_badge_pill, if (custom.showBadge) View.VISIBLE else View.GONE)
        views.setTextColor(R.id.widget_badge_pill, accent)

        if (isLiquidWidget) {
            views.setOnClickPendingIntent(R.id.widget_header_title, openPending)
        }

        when (widget.category) {
            WidgetCategory.CLOCKS -> bindClock(context, views, appWidgetId, widget, instanceConfig, sysData, fg, fgMuted, accent, scale, openPending, sloshPending)
            WidgetCategory.BATTERY -> bindBattery(context, views, appWidgetId, widget, instanceConfig, sysData, fg, fgMuted, accent, scale, openPending, sloshPending)
            WidgetCategory.WEATHER -> bindWeather(context, views, appWidgetId, widget, instanceConfig, sysData, fg, fgMuted, accent, scale, sloshPending)
            WidgetCategory.CALENDAR -> bindCalendarProductivity(context, views, appWidgetId, widget, instanceConfig, sysData, fg, fgMuted, accent, scale, openPending, sloshPending)
            WidgetCategory.MUSIC -> bindMusic(context, views, appWidgetId, widget, instanceConfig, sysData, fg, fgMuted, accent, scale, sloshPending)
            WidgetCategory.SYSTEM -> bindSystem(context, views, appWidgetId, widget, instanceConfig, sysData, fg, fgMuted, accent, scale)
            WidgetCategory.LIQUID -> bindLiquid(context, views, appWidgetId, widget, instanceConfig, sysData, fg, fgMuted, accent, scale, openPending, sloshPending)
            WidgetCategory.LIFESTYLE -> bindLifestyle(context, views, appWidgetId, widget, instanceConfig, sysData, fg, fgMuted, accent, scale, openPending, sloshPending)
            WidgetCategory.DECORATIVE -> bindDecorative(context, views, widget, instanceConfig, sysData, fg, fgMuted, accent, scale)
            WidgetCategory.GAMES -> bindGames(context, views, appWidgetId, widget, instanceConfig, fg, fgMuted, accent, scale)
        }

        applyNativeStyling(context, views, instanceConfig, tokens, fg, fgMuted, accent, scale)
        return views
    }

    /**
     * Fits every native RemoteViews layer to the real launcher slot and to the
     * active palette: padded content box, scaled type, tinted pills and buttons,
     * and a header that folds away when the cell is too short for it.
     */
    private val themedDrawableCache = HashMap<String, Int>()

    private fun themedDrawableRes(context: Context, kind: String, palette: String, mode: String): Int {
        val key = "${context.packageName}:$kind:$palette:$mode"
        return themedDrawableCache.getOrPut(key) {
            backgroundResId(context, "bg_glass_${kind}_${palette}_${mode}")
        }
    }

    private fun applyNativeStyling(
        context: Context,
        views: RemoteViews,
        cfg: WidgetInstanceConfig,
        tokens: WidgetVisualTokens,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float
    ) {
        val custom = cfg.customization
        val wDp = cfg.widthDp.coerceAtLeast(40).toFloat()
        val hDp = cfg.heightDp.coerceAtLeast(40).toFloat()
        val unit = minOf(wDp, hDp)
        val density = context.resources.displayMetrics.density

        val padDp = (unit * 0.058f).coerceIn(5f, 14f)
        val padPx = (padDp * density).roundToInt()
        views.setViewPadding(R.id.widget_content_column, padPx, padPx, padPx, padPx)

        val showHeader = custom.showHeader && hDp >= 76f
        val showBadge = custom.showBadge && hDp >= 62f
        views.setViewVisibility(R.id.widget_header_title, if (showHeader) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_badge_pill, if (showBadge) View.VISIBLE else View.GONE)
        views.setViewVisibility(
            R.id.widget_header_row,
            if (showHeader || showBadge) View.VISIBLE else View.GONE
        )
        views.setTextColor(R.id.widget_header_title, fgMuted)
        views.setTextColor(R.id.widget_badge_pill, accent)
        views.setTextViewTextSize(
            R.id.widget_header_title,
            TypedValue.COMPLEX_UNIT_SP,
            (unit * 0.05f).coerceIn(7.5f, 11f) * scale
        )
        views.setTextViewTextSize(
            R.id.widget_badge_pill,
            TypedValue.COMPLEX_UNIT_SP,
            (unit * 0.048f).coerceIn(7f, 10.5f) * scale
        )
        val chipPadH = ((unit * 0.03f).coerceIn(4f, 7f) * density).roundToInt()
        val chipPadV = ((unit * 0.01f).coerceIn(1.5f, 3f) * density).roundToInt()
        views.setViewPadding(R.id.widget_badge_pill, chipPadH, chipPadV, chipPadH, chipPadV)

        val theme = WidgetThemeResolver.resolve(context)
        val modeName = if (theme.isDark) "dark" else "light"
        val palette = theme.paletteId.takeIf { it in GLASS_PALETTES } ?: "violet"
        views.setInt(
            R.id.widget_badge_pill,
            "setBackgroundResource",
            themedDrawableRes(context, "chip", palette, modeName)
        )
        val buttonRes = themedDrawableRes(context, "button", palette, modeName)
        val buttonIds = intArrayOf(
            R.id.widget_action_pill, R.id.widget_btn_left, R.id.widget_btn_right,
            R.id.widget_btn_vol_down, R.id.widget_btn_vol_up, R.id.widget_btn_refresh,
            R.id.widget_btn_game_reset, R.id.widget_btn_open_full, R.id.widget_btn_play,
            R.id.shortcut_btn_1, R.id.shortcut_btn_2, R.id.shortcut_btn_3,
            R.id.reaction_tap_btn, R.id.ttt_mode_btn
        )
        for (id in buttonIds) {
            if (id != 0) views.setInt(id, "setBackgroundResource", buttonRes)
        }
        val fgButtonIds = intArrayOf(
            R.id.widget_action_pill, R.id.widget_btn_left, R.id.widget_btn_right,
            R.id.widget_btn_vol_down, R.id.widget_btn_vol_up, R.id.widget_btn_refresh,
            R.id.widget_btn_game_reset, R.id.widget_btn_open_full, R.id.widget_btn_play,
            R.id.shortcut_btn_1, R.id.shortcut_btn_2, R.id.shortcut_btn_3
        )
        for (id in fgButtonIds) views.setTextColor(id, fg)

        val secondarySp = (unit * 0.068f).coerceIn(8f, 11.5f) * scale
        val labelSp = (unit * 0.06f).coerceIn(7f, 10f) * scale
        val valueSp = (unit * 0.078f).coerceIn(8.5f, 12.5f) * scale
        val rowSp = (unit * 0.07f).coerceIn(8f, 11.5f) * scale
        for (id in intArrayOf(R.id.widget_subtitle_text, R.id.widget_secondary_text, R.id.widget_secondary_label)) {
            views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, secondarySp)
        }
        for (id in intArrayOf(R.id.world_label_1, R.id.world_label_2, R.id.world_label_3, R.id.world_label_4,
            R.id.wx_lbl_1, R.id.wx_lbl_2, R.id.wx_lbl_3, R.id.wx_lbl_4, R.id.wx_lbl_5,
            R.id.habit_streak_1, R.id.habit_streak_2, R.id.habit_streak_3,
            R.id.goal_label_1, R.id.goal_label_2, R.id.goal_label_3)) {
            views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, labelSp)
        }
        for (id in intArrayOf(R.id.world_clock_1, R.id.world_clock_2, R.id.world_clock_3, R.id.world_clock_4,
            R.id.wx_val_1, R.id.wx_val_2, R.id.wx_val_3, R.id.wx_val_4, R.id.wx_val_5)) {
            views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, valueSp)
            views.setTextColor(id, fg)
        }
        for (id in intArrayOf(R.id.todo_text_1, R.id.todo_text_2, R.id.todo_text_3,
            R.id.habit_name_1, R.id.habit_name_2, R.id.habit_name_3,
            R.id.goal_label_1, R.id.goal_label_2, R.id.goal_label_3)) {
            views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, rowSp)
        }
        views.setTextViewTextSize(
            R.id.widget_pomodoro_chronometer,
            TypedValue.COMPLEX_UNIT_SP,
            (unit * 0.2f).coerceIn(16f, 34f) * scale
        )
        views.setTextColor(R.id.reaction_best_text, fgMuted)
        views.setTextColor(R.id.life_photo_caption_text, fg)
        views.setTextViewTextSize(R.id.life_photo_caption_text, TypedValue.COMPLEX_UNIT_SP, rowSp)
        views.setTextViewTextSize(R.id.reaction_best_text, TypedValue.COMPLEX_UNIT_SP, labelSp)

        // Prevent long user strings from wrapping into a second clipped line.
        for (id in intArrayOf(R.id.widget_header_title, R.id.widget_primary_value,
            R.id.widget_subtitle_text, R.id.widget_secondary_text)) {
            views.setInt(id, "setMaxLines", 1)
        }
    }

    private fun backgroundResId(context: Context, name: String): Int {
        return context.resources.getIdentifier(name, "drawable", context.packageName)
    }

    private fun bindClock(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        widget: WidgetItem,
        cfg: WidgetInstanceConfig,
        sys: RealSystemDataState,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float,
        openPending: PendingIntent,
        sloshPending: PendingIntent
    ) {
        val showSub = cfg.customization.showSubtitle
        val baseSp = (cfg.heightDp * 0.25f).coerceIn(20f, 34f) * scale
        views.setTextViewText(R.id.widget_badge_pill, if (widget.isLiquid) "SPLASH" else "LIVE")
        if (widget.isLiquid) {
            views.setOnClickPendingIntent(R.id.widget_badge_pill, sloshPending)
        } else {
            views.setOnClickPendingIntent(R.id.widget_badge_pill, openPending)
        }

        views.setViewVisibility(R.id.clock_standard_group, View.GONE)
        views.setViewVisibility(R.id.clock_split_group, View.GONE)
        views.setViewVisibility(R.id.clock_countdown_group, View.GONE)
        views.setViewVisibility(R.id.clock_world_row, View.GONE)

        when (widget.id) {
            "clock_analog_glass" -> {
                views.setTextViewText(R.id.widget_badge_pill, "${sys.clock.localTime}")
            }
            "clock_flip", "clock_large_typo" -> {
                views.setViewVisibility(R.id.clock_split_group, View.VISIBLE)
                views.setTextColor(R.id.widget_text_clock_hour, fg)
                views.setTextColor(R.id.widget_clock_colon, accent)
                views.setTextColor(R.id.widget_text_clock_min, accent)
                views.setTextColor(R.id.widget_clock_split_date, fgMuted)
                views.setTextViewTextSize(R.id.widget_text_clock_hour, TypedValue.COMPLEX_UNIT_SP, (baseSp * 0.96f).coerceIn(22f, 36f))
                views.setTextViewTextSize(R.id.widget_text_clock_min, TypedValue.COMPLEX_UNIT_SP, (baseSp * 0.96f).coerceIn(22f, 36f))
                views.setViewVisibility(R.id.widget_clock_split_date, if (showSub) View.VISIBLE else View.GONE)
            }
            "clock_countdown" -> {
                val cd = sys.productivity.countdown
                views.setViewVisibility(R.id.clock_countdown_group, View.VISIBLE)
                views.setTextViewText(R.id.widget_primary_value, "${cd.daysRemaining()}d")
                views.setTextColor(R.id.widget_primary_value, accent)
                views.setTextViewText(R.id.widget_subtitle_text, cd.label)
                views.setTextColor(R.id.widget_subtitle_text, fg)
            }
            "clock_world", "clock_multi_tz" -> {
                views.setViewVisibility(R.id.clock_standard_group, View.VISIBLE)
                views.setViewVisibility(R.id.clock_world_row, View.VISIBLE)
                bindStyledClockTime(views, cfg.customization.fontStyle, fg, (baseSp * 0.85f).coerceIn(18f, 30f))
                views.setTextColor(R.id.widget_text_clock_ampm, accent)
                views.setTextColor(R.id.widget_text_clock_date, fgMuted)
                views.setViewVisibility(R.id.widget_text_clock_secs, View.GONE)
                views.setViewVisibility(R.id.widget_text_clock_date, if (showSub) View.VISIBLE else View.GONE)

                views.setTextColor(R.id.world_label_1, fgMuted)
                views.setTextColor(R.id.world_label_2, fgMuted)
                views.setTextColor(R.id.world_label_3, fgMuted)
                views.setTextColor(R.id.world_label_4, fgMuted)
                views.setTextColor(R.id.world_clock_1, fg)
                views.setTextColor(R.id.world_clock_2, fg)
                views.setTextColor(R.id.world_clock_3, fg)
                views.setTextColor(R.id.world_clock_4, accent)
                views.setString(R.id.world_clock_1, "setTimeZone", "America/New_York")
                views.setString(R.id.world_clock_2, "setTimeZone", "Europe/London")
                views.setString(R.id.world_clock_3, "setTimeZone", "Asia/Tokyo")
                views.setString(R.id.world_clock_4, "setTimeZone", "America/Los_Angeles")
                views.setViewVisibility(R.id.world_city_4, if (widget.id == "clock_multi_tz" || cfg.widthDp >= 260) View.VISIBLE else View.GONE)
            }
            "clock_minimal_calendar" -> {
                views.setViewVisibility(R.id.clock_standard_group, View.VISIBLE)
                bindStyledClockTime(views, cfg.customization.fontStyle, fg, baseSp.coerceIn(20f, 34f))
                views.setTextColor(R.id.widget_text_clock_ampm, accent)
                views.setTextColor(R.id.widget_text_clock_date, fgMuted)
                views.setViewVisibility(R.id.widget_text_clock_secs, View.GONE)
                views.setViewVisibility(R.id.widget_text_clock_date, if (showSub) View.VISIBLE else View.GONE)
                views.setTextViewText(R.id.widget_badge_pill, "${sys.calendar.dayOfWeek.take(3).uppercase()} ${sys.calendar.dayOfMonth}")
            }
            else -> { // clock_minimal_digital, clock_neon, clock_liquid, clock_date_time, clock_editorial
                views.setViewVisibility(R.id.clock_standard_group, View.VISIBLE)
                bindStyledClockTime(views, cfg.customization.fontStyle, fg, baseSp.coerceIn(20f, 38f))
                views.setTextColor(R.id.widget_text_clock_secs, accent)
                views.setTextColor(R.id.widget_text_clock_ampm, accent)
                views.setTextColor(R.id.widget_text_clock_date, fgMuted)
                views.setViewVisibility(R.id.widget_text_clock_secs, if (widget.id == "clock_neon") View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.widget_text_clock_date, if (showSub) View.VISIBLE else View.GONE)
                if (widget.id == "clock_date_time" && cfg.customization.showSecondaryMetric) {
                    views.setTextViewText(R.id.widget_badge_pill, "${sys.battery.levelPercent}%")
                } else if (widget.id == "clock_editorial") {
                    views.setTextViewText(R.id.widget_badge_pill, sys.calendar.monthTitle.take(3).uppercase())
                }
            }
        }
    }

    private fun bindStyledClockTime(
        views: RemoteViews,
        fontStyle: FontStyleOption,
        fg: Int,
        sizeSp: Float
    ) {
        val activeId = when (fontStyle) {
            FontStyleOption.MODERN_SANS -> R.id.widget_text_clock_time
            FontStyleOption.GEOMETRIC -> R.id.widget_text_clock_time_geo
            FontStyleOption.MONO_TECH -> R.id.widget_text_clock_time_mono
            FontStyleOption.EDITORIAL_SERIF -> R.id.widget_text_clock_time_serif
        }
        val allIds = intArrayOf(
            R.id.widget_text_clock_time,
            R.id.widget_text_clock_time_geo,
            R.id.widget_text_clock_time_mono,
            R.id.widget_text_clock_time_serif
        )
        for (id in allIds) {
            views.setViewVisibility(id, if (id == activeId) View.VISIBLE else View.GONE)
            if (id == activeId) {
                views.setTextColor(id, fg)
                views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sizeSp)
            }
        }
    }

    private fun bindBattery(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        widget: WidgetItem,
        cfg: WidgetInstanceConfig,
        sys: RealSystemDataState,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float,
        openPending: PendingIntent,
        sloshPending: PendingIntent
    ) {
        val bat = sys.battery
        views.setTextColor(R.id.widget_primary_value, fg)
        views.setTextColor(R.id.widget_subtitle_text, fgMuted)
        views.setTextColor(R.id.widget_secondary_text, accent)
        views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (26f * scale).coerceIn(20f, 34f))

        views.setTextViewText(R.id.widget_badge_pill, if (bat.isCharging) "⚡ CHARGING" else bat.powerSource.uppercase(Locale.getDefault()))
        val ma = bat.currentMa?.let { " • ${it}mA" } ?: ""
        views.setProgressBar(R.id.widget_progress_bar, 100, bat.levelPercent.coerceIn(0, 100), false)

        when (widget.id) {
            "battery_health" -> {
                views.setTextViewText(R.id.widget_primary_value, bat.health)
                views.setTextViewText(R.id.widget_subtitle_text, "${String.format(Locale.US, "%.1f", bat.temperatureC)}°C • ${bat.voltageMv}mV")
                views.setTextViewText(R.id.widget_secondary_text, "${bat.technology} • ${bat.levelPercent}%")
            }
            "battery_circular" -> {
                views.setTextViewText(R.id.widget_primary_value, "${bat.levelPercent}%")
                views.setTextViewText(R.id.widget_subtitle_text, bat.chargeStatusText)
                views.setViewVisibility(R.id.widget_progress_bar, View.GONE)
                views.setTextViewText(R.id.widget_secondary_text, "${String.format(Locale.US, "%.1f", bat.temperatureC)}°C$ma")
            }
            else -> {
                views.setTextViewText(R.id.widget_primary_value, "${bat.levelPercent}%")
                views.setTextViewText(R.id.widget_subtitle_text, "${bat.chargeStatusText}$ma")
                views.setViewVisibility(R.id.widget_progress_bar, if (cfg.customization.showSecondaryMetric) View.VISIBLE else View.GONE)
                views.setTextViewText(R.id.widget_secondary_text, "${String.format(Locale.US, "%.1f", bat.temperatureC)}°C • ${bat.voltageMv}mV")
            }
        }

        if (widget.isLiquid) {
            views.setViewVisibility(R.id.widget_action_pill, View.VISIBLE)
            views.setTextViewText(R.id.widget_action_pill, "Splash")
            views.setOnClickPendingIntent(R.id.widget_action_pill, sloshPending)
            views.setOnClickPendingIntent(R.id.widget_badge_pill, openPending)
        } else {
            views.setViewVisibility(R.id.widget_action_pill, View.VISIBLE)
            views.setTextViewText(R.id.widget_action_pill, "Details")
            views.setOnClickPendingIntent(R.id.widget_action_pill, openPending)
        }
    }

    private fun bindWeather(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        widget: WidgetItem,
        cfg: WidgetInstanceConfig,
        sys: RealSystemDataState,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float,
        sloshPending: PendingIntent
    ) {
        val wx = sys.weather
        views.setTextColor(R.id.widget_primary_value, fg)
        views.setTextColor(R.id.widget_subtitle_text, fgMuted)
        views.setTextColor(R.id.widget_secondary_text, accent)
        views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (26f * scale).coerceIn(20f, 34f))
        views.setTextViewText(R.id.widget_badge_pill, wx.conditionText.uppercase(Locale.getDefault()).take(12))

        val refreshPending = buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_REFRESH_NETWORK, slot = 12)
        views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)
        if (widget.isLiquid) {
            views.setOnClickPendingIntent(R.id.widget_badge_pill, sloshPending)
        }

        views.setViewVisibility(R.id.widget_progress_bar, View.GONE)
        views.setViewVisibility(R.id.widget_forecast_row, View.GONE)

        when (widget.id) {
            "weather_uv_aqi" -> {
                val uv = (wx.uvIndex ?: 0f).roundToInt()
                views.setTextViewText(R.id.widget_primary_value, "UV $uv • AQI ${wx.aqiUs ?: "--"}")
                views.setTextViewText(R.id.widget_subtitle_text, "${wx.aqiCategory} • ${wx.cityName}")
                views.setViewVisibility(R.id.widget_progress_bar, View.VISIBLE)
                views.setProgressBar(R.id.widget_progress_bar, 11, uv.coerceIn(0, 11), false)
                views.setTextViewText(R.id.widget_secondary_text, "Temp ${wx.tempCelsius.roundToInt()}° • Hum ${wx.humidityPercent ?: 0}%")
            }
            "weather_sun_cycle" -> {
                views.setTextViewText(R.id.widget_primary_value, "☀ ${wx.sunriseTime}")
                views.setTextViewText(R.id.widget_subtitle_text, "Sunset ${wx.sunsetTime} • ${wx.cityName}")
                views.setViewVisibility(R.id.widget_progress_bar, View.VISIBLE)
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val dayProg = (((hour - 6).coerceIn(0, 12)) / 12f * 100f).roundToInt()
                views.setProgressBar(R.id.widget_progress_bar, 100, dayProg, false)
                views.setTextViewText(R.id.widget_secondary_text, "${wx.tempCelsius.roundToInt()}° • ${wx.conditionText}")
            }
            "weather_hourly" -> {
                views.setTextViewText(R.id.widget_primary_value, "${wx.tempCelsius.roundToInt()}° ${wx.cityName}")
                views.setTextViewText(R.id.widget_subtitle_text, wx.conditionText)
                views.setViewVisibility(R.id.widget_forecast_row, View.VISIBLE)
                val slots = wx.hourly.take(5)
                bindWeatherForecastSlots(
                    views,
                    slots.map { it.hourLabel to "${it.tempCelsius.roundToInt()}°" },
                    fg,
                    fgMuted
                )
                views.setTextViewText(R.id.widget_secondary_text, "H:${wx.highTemp.roundToInt()}° L:${wx.lowTemp.roundToInt()}° • Hum ${wx.humidityPercent ?: 0}%")
            }
            "weather_weekly" -> {
                views.setTextViewText(R.id.widget_primary_value, "${wx.tempCelsius.roundToInt()}° ${wx.cityName}")
                views.setTextViewText(R.id.widget_subtitle_text, "5-Day Forecast • ${wx.conditionText}")
                views.setViewVisibility(R.id.widget_forecast_row, View.VISIBLE)
                val days = wx.daily.take(5)
                bindWeatherForecastSlots(
                    views,
                    days.map { it.dayLabel.take(3) to "${it.minTemp.roundToInt()}°/${it.maxTemp.roundToInt()}°" },
                    fg,
                    fgMuted
                )
                views.setTextViewText(R.id.widget_secondary_text, "Wind ${wx.windKmh.roundToInt()} km/h • Tap ↻ to refresh")
            }
            "weather_minimal" -> {
                views.setTextViewText(R.id.widget_primary_value, "${wx.tempCelsius.roundToInt()}°")
                views.setTextViewText(R.id.widget_subtitle_text, "${wx.conditionText} • ${wx.cityName}")
                views.setTextViewText(R.id.widget_secondary_text, "H:${wx.highTemp.roundToInt()}° L:${wx.lowTemp.roundToInt()}°")
            }
            "weather_uv_index" -> {
                val uv = (wx.uvIndex ?: 0f).roundToInt()
                views.setTextViewText(R.id.widget_primary_value, "UV $uv")
                views.setTextViewText(R.id.widget_subtitle_text, wx.cityName)
                views.setViewVisibility(R.id.widget_progress_bar, View.VISIBLE)
                views.setProgressBar(R.id.widget_progress_bar, 11, uv.coerceIn(0, 11), false)
                views.setTextViewText(R.id.widget_secondary_text, if (uv <= 2) "Low UV Risk" else if (uv <= 5) "Moderate UV" else "High Sun Exposure")
            }
            "weather_air_quality" -> {
                views.setTextViewText(R.id.widget_primary_value, "AQI ${wx.aqiUs ?: "--"}")
                views.setTextViewText(R.id.widget_subtitle_text, "${wx.aqiCategory} • ${wx.cityName}")
                views.setTextViewText(R.id.widget_secondary_text, "Temp ${wx.tempCelsius.roundToInt()}° • ${wx.conditionText}")
            }
            else -> { // weather_detailed, weather_temp_card, weather_animated_cond, weather_conditions
                views.setTextViewText(R.id.widget_primary_value, "${wx.tempCelsius.roundToInt()}°")
                views.setTextViewText(R.id.widget_subtitle_text, "${wx.conditionText} • ${wx.cityName}")
                views.setTextViewText(
                    R.id.widget_secondary_text,
                    if (widget.id == "weather_conditions") {
                        "Feels ${wx.feelsLikeCelsius.roundToInt()}° • Rain ${wx.precipitationProb ?: 0}% • Hum ${wx.humidityPercent ?: 0}%"
                    } else {
                        "Feels ${wx.feelsLikeCelsius.roundToInt()}° • Hum ${wx.humidityPercent ?: 0}% • ${wx.windKmh.roundToInt()}km/h"
                    }
                )
            }
        }
    }

    private fun bindWeatherForecastSlots(
        views: RemoteViews,
        entries: List<Pair<String, String>>,
        fg: Int,
        fgMuted: Int
    ) {
        val slots = listOf(
            Triple(R.id.wx_slot_1, R.id.wx_lbl_1, R.id.wx_val_1),
            Triple(R.id.wx_slot_2, R.id.wx_lbl_2, R.id.wx_val_2),
            Triple(R.id.wx_slot_3, R.id.wx_lbl_3, R.id.wx_val_3),
            Triple(R.id.wx_slot_4, R.id.wx_lbl_4, R.id.wx_val_4),
            Triple(R.id.wx_slot_5, R.id.wx_lbl_5, R.id.wx_val_5)
        )
        slots.forEachIndexed { idx, (slotId, lblId, valId) ->
            if (idx < entries.size) {
                views.setViewVisibility(slotId, View.VISIBLE)
                views.setTextViewText(lblId, entries[idx].first)
                views.setTextViewText(valId, entries[idx].second)
                views.setTextColor(lblId, fgMuted)
                views.setTextColor(valId, fg)
            } else {
                views.setViewVisibility(slotId, View.GONE)
            }
        }
    }

    private fun bindCalendarProductivity(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        widget: WidgetItem,
        cfg: WidgetInstanceConfig,
        sys: RealSystemDataState,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float,
        openPending: PendingIntent,
        sloshPending: PendingIntent
    ) {
        val cal = sys.calendar
        val prod = sys.productivity
        views.setTextColor(R.id.widget_primary_value, fg)
        views.setTextColor(R.id.widget_subtitle_text, fgMuted)
        views.setViewVisibility(R.id.widget_subtitle_text, if (cfg.customization.showSubtitle) View.VISIBLE else View.GONE)
        views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (19f * scale).coerceIn(15f, 26f))

        views.setViewVisibility(R.id.prod_main_group, View.GONE)
        views.setViewVisibility(R.id.widget_pomodoro_chronometer, View.GONE)
        views.setViewVisibility(R.id.prod_todo_group, View.GONE)
        views.setViewVisibility(R.id.prod_habits_group, View.GONE)
        views.setViewVisibility(R.id.prod_goals_group, View.GONE)
        views.setViewVisibility(R.id.widget_action_row, View.GONE)

        when (widget.id) {
            "cal_month_grid" -> {
                views.setTextViewText(R.id.widget_header_title, cal.monthTitle.uppercase(Locale.getDefault()))
                views.setTextViewText(R.id.widget_badge_pill, "DAY ${cal.dayOfMonth}")
                views.setOnClickPendingIntent(R.id.widget_badge_pill, buildCalendarOpenPendingIntent(context, appWidgetId, openPending))
            }
            "prod_todo" -> {
                views.setViewVisibility(R.id.prod_todo_group, View.VISIBLE)
                val done = prod.todos.count { it.isDone }
                views.setTextViewText(R.id.widget_badge_pill, "$done/${prod.todos.size} DONE")

                val rowIds = listOf(
                    Triple(R.id.todo_row_1, R.id.todo_check_1, R.id.todo_text_1),
                    Triple(R.id.todo_row_2, R.id.todo_check_2, R.id.todo_text_2),
                    Triple(R.id.todo_row_3, R.id.todo_check_3, R.id.todo_text_3)
                )
                rowIds.forEachIndexed { idx, (rowId, checkId, textId) ->
                    val item = prod.todos.getOrNull(idx)
                    if (item != null) {
                        views.setViewVisibility(rowId, View.VISIBLE)
                        views.setTextViewText(checkId, if (item.isDone) "✓" else "○")
                        views.setTextColor(checkId, if (item.isDone) fgMuted else accent)
                        views.setTextViewText(textId, item.title)
                        views.setTextColor(textId, if (item.isDone) fgMuted else fg)
                        val toggleIntent = Intent(context, GlassWidgetActionReceiver::class.java).apply {
                            action = GlassWidgetActionReceiver.ACTION_TOGGLE_TODO_INDEX
                            data = Uri.parse("glassvibe://widget/$appWidgetId/todo/$idx")
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            putExtra(GlassWidgetActionReceiver.EXTRA_ITEM_INDEX, idx)
                        }
                        views.setOnClickPendingIntent(
                            rowId,
                            PendingIntent.getBroadcast(
                                context,
                                appWidgetId * 100 + 30 + idx,
                                toggleIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                        )
                    } else {
                        views.setViewVisibility(rowId, View.GONE)
                    }
                }
            }
            "prod_habits" -> {
                views.setViewVisibility(R.id.prod_habits_group, View.VISIBLE)
                val done = prod.habits.count { it.completedToday }
                views.setTextViewText(R.id.widget_badge_pill, "$done/${prod.habits.size} TODAY")

                val habitIds = listOf(
                    listOf(R.id.habit_col_1, R.id.habit_icon_1, R.id.habit_name_1, R.id.habit_streak_1),
                    listOf(R.id.habit_col_2, R.id.habit_icon_2, R.id.habit_name_2, R.id.habit_streak_2),
                    listOf(R.id.habit_col_3, R.id.habit_icon_3, R.id.habit_name_3, R.id.habit_streak_3)
                )
                habitIds.forEachIndexed { idx, ids ->
                    val habit = prod.habits.getOrNull(idx)
                    if (habit != null) {
                        views.setViewVisibility(ids[0], View.VISIBLE)
                        views.setTextViewText(ids[1], if (habit.completedToday) "✓" else "○")
                        views.setTextColor(ids[1], if (habit.completedToday) fgMuted else accent)
                        views.setTextViewText(ids[2], habit.name)
                        views.setTextColor(ids[2], fg)
                        views.setTextViewText(ids[3], "${habit.streakDays}d")
                        views.setTextColor(ids[3], fgMuted)
                        val toggleIntent = Intent(context, GlassWidgetActionReceiver::class.java).apply {
                            action = GlassWidgetActionReceiver.ACTION_TOGGLE_HABIT_INDEX
                            data = Uri.parse("glassvibe://widget/$appWidgetId/habit/$idx")
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            putExtra(GlassWidgetActionReceiver.EXTRA_ITEM_INDEX, idx)
                        }
                        views.setOnClickPendingIntent(
                            ids[0],
                            PendingIntent.getBroadcast(
                                context,
                                appWidgetId * 100 + 40 + idx,
                                toggleIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                        )
                    } else {
                        views.setViewVisibility(ids[0], View.GONE)
                    }
                }
            }
            "prod_daily_goals" -> {
                views.setViewVisibility(R.id.prod_goals_group, View.VISIBLE)
                val todoPct = if (prod.todos.isNotEmpty()) (prod.todos.count { it.isDone } * 100 / prod.todos.size) else 0
                val habitPct = if (prod.habits.isNotEmpty()) (prod.habits.count { it.completedToday } * 100 / prod.habits.size) else 0
                val waterPct = (prod.waterMl * 100 / prod.waterGoalMl.coerceAtLeast(1)).coerceIn(0, 100)
                views.setTextViewText(R.id.widget_badge_pill, "${((todoPct + habitPct + waterPct) / 3)}%")

                views.setTextViewText(R.id.goal_label_1, "Tasks $todoPct%")
                views.setTextColor(R.id.goal_label_1, fg)
                views.setProgressBar(R.id.goal_bar_1, 100, todoPct, false)

                views.setTextViewText(R.id.goal_label_2, "Habits $habitPct%")
                views.setTextColor(R.id.goal_label_2, fg)
                views.setProgressBar(R.id.goal_bar_2, 100, habitPct, false)

                views.setTextViewText(R.id.goal_label_3, "Water $waterPct%")
                views.setTextColor(R.id.goal_label_3, fg)
                views.setProgressBar(R.id.goal_bar_3, 100, waterPct, false)
            }
            "prod_pomodoro" -> {
                views.setViewVisibility(R.id.prod_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_primary_value, View.GONE)
                views.setViewVisibility(R.id.widget_pomodoro_chronometer, View.VISIBLE)
                views.setViewVisibility(R.id.widget_action_row, View.VISIBLE)

                val remMs = if (prod.pomodoroRunning && prod.pomodoro.endTimestampMs > System.currentTimeMillis()) {
                    prod.pomodoro.endTimestampMs - System.currentTimeMillis()
                } else {
                    prod.pomodoroSecondsLeft.coerceAtLeast(0) * 1000L
                }
                val baseElapsed = SystemClock.elapsedRealtime() + remMs
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    views.setChronometerCountDown(R.id.widget_pomodoro_chronometer, true)
                }
                views.setChronometer(R.id.widget_pomodoro_chronometer, baseElapsed, null, prod.pomodoroRunning)
                views.setTextColor(R.id.widget_pomodoro_chronometer, fg)
                views.setTextViewTextSize(R.id.widget_pomodoro_chronometer, TypedValue.COMPLEX_UNIT_SP, (26f * scale).coerceIn(22f, 34f))

                views.setTextViewText(R.id.widget_badge_pill, if (prod.pomodoroRunning) "FOCUS" else "PAUSED")
                views.setTextViewText(R.id.widget_subtitle_text, if (prod.pomodoroRunning) "Deep focus active • ${prod.pomodoroSessionsDone} done" else "Tap Start to focus")

                views.setTextViewText(R.id.widget_btn_left, if (prod.pomodoroRunning) "Pause" else "Start")
                views.setTextViewText(R.id.widget_btn_center, "Reset")
                views.setTextViewText(R.id.widget_btn_right, "Splash")
                views.setOnClickPendingIntent(R.id.widget_btn_left, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_POMODORO_TOGGLE, 2))
                views.setOnClickPendingIntent(R.id.widget_btn_center, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_POMODORO_RESET, 3))
                views.setOnClickPendingIntent(R.id.widget_btn_right, sloshPending)
                views.setOnClickPendingIntent(R.id.widget_badge_pill, openPending)
            }
            "prod_quick_notes" -> {
                views.setViewVisibility(R.id.prod_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_primary_value, View.VISIBLE)
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (14f * scale).coerceIn(12f, 18f))
                views.setTextViewText(R.id.widget_primary_value, prod.quickNote.ifBlank { "Tap to write note..." })
                views.setTextViewText(R.id.widget_subtitle_text, "Tap to edit in Studio")
                views.setTextViewText(R.id.widget_badge_pill, "NOTE")
            }
            "prod_screen_time" -> {
                views.setViewVisibility(R.id.prod_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_primary_value, View.VISIBLE)
                views.setTextViewText(R.id.widget_primary_value, sys.screenTime.formattedTime)
                views.setTextViewText(R.id.widget_subtitle_text, "Top: ${sys.screenTime.topAppName}")
                views.setTextViewText(R.id.widget_badge_pill, if (sys.screenTime.hasPermission) "WELLBEING" else "ACCESS")
            }
            "prod_countdown_event" -> {
                views.setViewVisibility(R.id.prod_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_primary_value, View.VISIBLE)
                views.setTextViewText(R.id.widget_primary_value, "${prod.countdown.daysRemaining()} Days")
                views.setTextViewText(R.id.widget_subtitle_text, prod.countdown.label)
                views.setTextViewText(R.id.widget_badge_pill, "GOAL")
            }
            "prod_daily_planner" -> {
                views.setViewVisibility(R.id.prod_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_primary_value, View.VISIBLE)
                val doneTasks = prod.todos.count { it.isDone }
                val nextTodo = prod.todos.firstOrNull { !it.isDone }?.title ?: "All tasks complete"
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (16f * scale).coerceIn(14f, 22f))
                views.setTextViewText(R.id.widget_primary_value, cal.title)
                views.setTextViewText(R.id.widget_subtitle_text, "Priority: $nextTodo • $doneTasks/${prod.todos.size} done")
                views.setTextViewText(R.id.widget_badge_pill, "${cal.dayOfWeek.take(3).uppercase()} ${cal.dayOfMonth}")
            }
            "prod_reminder_card" -> {
                views.setViewVisibility(R.id.prod_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_primary_value, View.VISIBLE)
                views.setViewVisibility(R.id.widget_action_row, View.VISIBLE)
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (15f * scale).coerceIn(13f, 20f))
                views.setTextViewText(R.id.widget_primary_value, if (prod.reminderDone) "✓ ${prod.reminderTitle}" else prod.reminderTitle)
                views.setTextViewText(R.id.widget_subtitle_text, if (prod.reminderDone) "Completed • Tap to uncheck" else "Pinned Reminder")
                views.setTextViewText(R.id.widget_badge_pill, if (prod.reminderDone) "DONE" else "ACTIVE")
                views.setViewVisibility(R.id.widget_btn_left, View.GONE)
                views.setViewVisibility(R.id.widget_btn_right, View.GONE)
                views.setViewVisibility(R.id.widget_btn_center, View.VISIBLE)
                views.setTextViewText(R.id.widget_btn_center, if (prod.reminderDone) "Reopen" else "Mark Done")
                views.setOnClickPendingIntent(R.id.widget_btn_center, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_TOGGLE_REMINDER, 14))
            }
            "prod_focus_timer" -> {
                views.setViewVisibility(R.id.prod_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_primary_value, View.GONE)
                views.setViewVisibility(R.id.widget_pomodoro_chronometer, View.VISIBLE)
                views.setViewVisibility(R.id.widget_action_row, View.VISIBLE)
                val remMs = if (prod.pomodoroRunning && prod.pomodoro.endTimestampMs > System.currentTimeMillis()) {
                    prod.pomodoro.endTimestampMs - System.currentTimeMillis()
                } else {
                    prod.pomodoroSecondsLeft.coerceAtLeast(0) * 1000L
                }
                val baseElapsed = SystemClock.elapsedRealtime() + remMs
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    views.setChronometerCountDown(R.id.widget_pomodoro_chronometer, true)
                }
                views.setChronometer(R.id.widget_pomodoro_chronometer, baseElapsed, null, prod.pomodoroRunning)
                views.setTextColor(R.id.widget_pomodoro_chronometer, fg)
                views.setTextViewTextSize(R.id.widget_pomodoro_chronometer, TypedValue.COMPLEX_UNIT_SP, (22f * scale).coerceIn(18f, 28f))
                views.setTextViewText(R.id.widget_badge_pill, if (prod.pomodoroRunning) "SPRINT" else "PAUSED")
                views.setTextViewText(R.id.widget_subtitle_text, "Deep Work Sprint • ${prod.pomodoroSessionsDone} done")
                views.setViewVisibility(R.id.widget_btn_left, View.GONE)
                views.setViewVisibility(R.id.widget_btn_right, View.GONE)
                views.setViewVisibility(R.id.widget_btn_center, View.VISIBLE)
                views.setTextViewText(R.id.widget_btn_center, if (prod.pomodoroRunning) "Pause Sprint" else "Start Sprint")
                views.setOnClickPendingIntent(R.id.widget_btn_center, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_POMODORO_TOGGLE, 2))
            }
            else -> { // cal_daily_agenda, cal_upcoming_events
                views.setViewVisibility(R.id.prod_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_primary_value, View.VISIBLE)
                views.setViewVisibility(R.id.widget_action_row, View.VISIBLE)
                views.setTextViewText(R.id.widget_primary_value, cal.title)
                views.setTextViewText(R.id.widget_subtitle_text, "${cal.timeRange} • ${cal.locationOrMeet}")
                val badge = if (cal.hasPermission && cal.startsInMinutes > 0) "IN ${cal.startsInMinutes}M" else "${cal.dayOfWeek.take(3).uppercase()} ${cal.dayOfMonth}"
                views.setTextViewText(R.id.widget_badge_pill, badge)

                views.setViewVisibility(R.id.widget_btn_left, View.GONE)
                views.setViewVisibility(R.id.widget_btn_right, View.GONE)
                views.setViewVisibility(R.id.widget_btn_center, View.VISIBLE)
                if (cal.hasPermission) {
                    views.setTextViewText(R.id.widget_btn_center, "Open Calendar")
                    views.setOnClickPendingIntent(R.id.widget_btn_center, buildCalendarOpenPendingIntent(context, appWidgetId, openPending))
                } else {
                    views.setTextViewText(R.id.widget_btn_center, "Sync Calendar")
                    views.setOnClickPendingIntent(R.id.widget_btn_center, openPending)
                }
            }
        }
    }

    private fun bindMusic(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        widget: WidgetItem,
        cfg: WidgetInstanceConfig,
        sys: RealSystemDataState,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float,
        sloshPending: PendingIntent
    ) {
        val m = sys.media
        views.setTextColor(R.id.widget_primary_value, fg)
        views.setTextColor(R.id.widget_subtitle_text, fgMuted)
        views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (18f * scale).coerceIn(15f, 24f))

        views.setTextViewText(R.id.widget_badge_pill, if (m.isMusicActive) "PLAYING" else "IDLE")
        val headline = when (widget.id) {
            "music_cassette" -> if (m.isMusicActive) "Tape Deck • Playing" else "Glass Cassette"
            "music_visualizer" -> if (m.isMusicActive) "Resonance Active" else "Audio Visualizer"
            "music_album_art" -> if (m.isMusicActive) "Now Spinning" else "Vinyl Standby"
            "music_audio_output" -> m.outputDeviceName
            "music_playlist_shortcut" -> if (m.isMusicActive) "Playlist Active" else "Focus & Chill Mix"
            else -> if (m.isMusicActive) "Audio Active" else "Media Ready"
        }
        views.setTextViewText(R.id.widget_primary_value, headline)
        views.setTextViewText(R.id.widget_subtitle_text, "${m.outputDeviceName} • Vol ${m.volumePercent}%")
        views.setViewVisibility(R.id.widget_subtitle_text, if (cfg.customization.showSubtitle) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_progress_bar, if (cfg.customization.showSecondaryMetric) View.VISIBLE else View.GONE)
        views.setProgressBar(R.id.widget_progress_bar, 100, m.volumePercent.coerceIn(0, 100), false)

        views.setTextViewText(R.id.widget_btn_center, if (m.isMusicActive) "⏸" else "▶")
        views.setTextColor(R.id.widget_btn_center, accent)
        views.setOnClickPendingIntent(R.id.widget_btn_left, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_MEDIA_PREV, 2))
        views.setOnClickPendingIntent(R.id.widget_btn_center, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_MEDIA_PLAY_PAUSE, 3))
        views.setOnClickPendingIntent(R.id.widget_btn_right, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_MEDIA_NEXT, 4))

        val showVolRow = widget.id == "music_audio_output" || widget.id == "music_large"
        views.setViewVisibility(R.id.widget_vol_row, if (showVolRow) View.VISIBLE else View.GONE)
        if (showVolRow) {
            views.setOnClickPendingIntent(R.id.widget_btn_vol_down, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_VOL_DOWN, 5))
            views.setOnClickPendingIntent(R.id.widget_btn_vol_up, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_VOL_UP, 6))
        }
        if (widget.isLiquid) {
            views.setOnClickPendingIntent(R.id.widget_badge_pill, sloshPending)
        }
    }

    private fun bindSystem(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        widget: WidgetItem,
        cfg: WidgetInstanceConfig,
        sys: RealSystemDataState,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float
    ) {
        val hw = sys.systemHardware
        views.setTextColor(R.id.widget_primary_value, fg)
        views.setTextColor(R.id.widget_subtitle_text, fgMuted)
        views.setTextColor(R.id.widget_secondary_label, fgMuted)
        views.setTextColor(R.id.widget_secondary_text, accent)
        views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (23f * scale).coerceIn(16f, 30f))
        views.setTextViewText(R.id.widget_badge_pill, if (hw.isOnline) hw.transportKind.uppercase() else "OFFLINE")

        views.setOnClickPendingIntent(
            R.id.widget_btn_refresh,
            buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_REFRESH_SYSTEM, 13)
        )

        views.setViewVisibility(R.id.widget_progress_bar, View.VISIBLE)
        views.setViewVisibility(R.id.widget_secondary_label, View.GONE)
        views.setViewVisibility(R.id.widget_progress_bar_2, View.GONE)

        when (widget.id) {
            "sys_ram" -> {
                views.setTextViewText(R.id.widget_primary_value, "${hw.ramPercent}%")
                views.setTextViewText(R.id.widget_subtitle_text, "${hw.ramUsedGb} / ${hw.ramTotalGb} GB RAM")
                views.setProgressBar(R.id.widget_progress_bar, 100, hw.ramPercent.coerceIn(0, 100), false)
                views.setTextViewText(R.id.widget_secondary_text, "${hw.cpuCores} Cores • Up ${hw.uptimeFormatted}")
            }
            "sys_storage" -> {
                views.setTextViewText(R.id.widget_primary_value, "${hw.storagePercent}%")
                views.setTextViewText(R.id.widget_subtitle_text, "${hw.storageUsedGb} / ${hw.storageTotalGb} GB Used")
                views.setProgressBar(R.id.widget_progress_bar, 100, hw.storagePercent.coerceIn(0, 100), false)
                views.setTextViewText(R.id.widget_secondary_text, "Internal Storage • ${hw.deviceModel}")
            }
            "sys_cpu" -> {
                views.setTextViewText(R.id.widget_primary_value, "${hw.cpuCores} Cores")
                views.setTextViewText(R.id.widget_subtitle_text, hw.primaryAbi.uppercase(Locale.getDefault()))
                views.setViewVisibility(R.id.widget_progress_bar, View.GONE)
                views.setTextViewText(R.id.widget_secondary_text, "Uptime ${hw.uptimeFormatted}")
            }
            "sys_network", "sys_wifi", "sys_mobile_data" -> {
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (18f * scale).coerceIn(14f, 24f))
                views.setTextViewText(R.id.widget_primary_value, hw.networkType)
                val mbps = if (hw.linkDownKbps > 0) "${hw.linkDownKbps / 1000} Mbps Link" else hw.transportKind
                views.setTextViewText(R.id.widget_subtitle_text, mbps)
                views.setViewVisibility(R.id.widget_progress_bar, View.GONE)
                views.setTextViewText(R.id.widget_secondary_text, if (hw.isOnline) "Connected & Routable" else "No Active Connection")
            }
            "sys_dashboard" -> {
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (16f * scale).coerceIn(14f, 22f))
                views.setTextViewText(R.id.widget_primary_value, hw.deviceModel)
                views.setTextViewText(R.id.widget_subtitle_text, "RAM ${hw.ramPercent}% (${hw.ramUsedGb}/${hw.ramTotalGb}G)")
                views.setProgressBar(R.id.widget_progress_bar, 100, hw.ramPercent.coerceIn(0, 100), false)
                views.setViewVisibility(R.id.widget_secondary_label, View.VISIBLE)
                views.setViewVisibility(R.id.widget_progress_bar_2, View.VISIBLE)
                views.setTextViewText(R.id.widget_secondary_label, "Storage ${hw.storagePercent}% (${hw.storageUsedGb}/${hw.storageTotalGb}G)")
                views.setProgressBar(R.id.widget_progress_bar_2, 100, hw.storagePercent.coerceIn(0, 100), false)
                views.setTextViewText(R.id.widget_secondary_text, "${hw.cpuCores} Cores • ${String.format(Locale.US, "%.1f", sys.battery.temperatureC)}°C • Up ${hw.uptimeFormatted}")
            }
            else -> { // sys_device_info
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (17f * scale).coerceIn(14f, 22f))
                views.setTextViewText(R.id.widget_primary_value, hw.deviceModel)
                views.setTextViewText(R.id.widget_subtitle_text, hw.androidVersion)
                views.setProgressBar(R.id.widget_progress_bar, 100, hw.ramPercent.coerceIn(0, 100), false)
                views.setTextViewText(R.id.widget_secondary_text, "RAM ${hw.ramPercent}% • Disk ${hw.storagePercent}% • Up ${hw.uptimeFormatted}")
            }
        }
    }

    private fun bindLiquid(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        widget: WidgetItem,
        cfg: WidgetInstanceConfig,
        sys: RealSystemDataState,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float,
        openPending: PendingIntent,
        sloshPending: PendingIntent
    ) {
        val custom = cfg.customization
        views.setTextColor(R.id.widget_primary_value, fg)
        views.setTextColor(R.id.widget_subtitle_text, fgMuted)
        views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (25f * scale).coerceIn(20f, 32f))
        views.setTextViewText(R.id.widget_badge_pill, custom.viscosity.label.uppercase(Locale.getDefault()))
        views.setOnClickPendingIntent(R.id.widget_badge_pill, openPending)

        val levelPct = (GlassWidgetBitmapRenderer.resolveLiquidLevel(widget, custom, sys) * 100f).roundToInt()
        val (metric, subtitle) = when (widget.id) {
            "liquid_battery_cell" -> "${sys.battery.levelPercent}%" to sys.battery.chargeStatusText
            "liquid_screen_time_beaker" -> sys.screenTime.formattedTime to if (sys.screenTime.hasPermission) "Top: ${sys.screenTime.topAppName}" else "Usage Access optional"
            "liquid_hydro_flask" -> "${sys.productivity.waterMl}ml" to "Goal ${sys.productivity.waterGoalMl}ml • Tap to slosh"
            "liquid_mercury_level" -> "${custom.manualTiltAngleDeg.roundToInt()}°" to "${custom.viscosity.label} • Spirit Level"
            "liquid_physics_telemetry" -> "${custom.manualTiltAngleDeg.roundToInt()}°" to "${custom.viscosity.label} • Fluid Physics Lab"
            "liquid_hourglass" -> "${sys.productivity.pomodoroSecondsLeft / 60}m" to "Focus Cycle • ${custom.viscosity.label}"
            else -> "$levelPct%" to "${custom.viscosity.label} • Tap to splash"
        }
        views.setTextViewText(R.id.widget_primary_value, metric)
        views.setTextViewText(R.id.widget_subtitle_text, subtitle)
        views.setViewVisibility(R.id.widget_subtitle_text, if (custom.showSubtitle) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_progress_bar, if (custom.showSecondaryMetric && (widget.id == "liquid_hydro_flask" || widget.id == "liquid_battery_cell")) View.VISIBLE else View.GONE)
        views.setProgressBar(R.id.widget_progress_bar, 100, levelPct.coerceIn(0, 100), false)

        views.setViewVisibility(R.id.widget_action_row, View.VISIBLE)
        views.setTextColor(R.id.widget_btn_center, accent)

        if (widget.id == "liquid_hydro_flask") {
            views.setViewVisibility(R.id.widget_btn_left, View.VISIBLE)
            views.setViewVisibility(R.id.widget_btn_right, View.VISIBLE)
            views.setTextViewText(R.id.widget_btn_left, "-250ml")
            views.setTextViewText(R.id.widget_btn_center, "Splash")
            views.setTextViewText(R.id.widget_btn_right, "+250ml")
            views.setOnClickPendingIntent(R.id.widget_btn_left, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_WATER_SUB, 2))
            views.setOnClickPendingIntent(R.id.widget_btn_center, sloshPending)
            views.setOnClickPendingIntent(R.id.widget_btn_right, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_WATER_ADD, 4))
        } else if (widget.id in setOf("liquid_battery_cell", "liquid_screen_time_beaker", "liquid_hourglass")) {
            views.setViewVisibility(R.id.widget_btn_left, View.GONE)
            views.setViewVisibility(R.id.widget_btn_right, View.GONE)
            views.setTextViewText(R.id.widget_btn_center, "Splash Wave")
            views.setOnClickPendingIntent(R.id.widget_btn_center, sloshPending)
        } else {
            views.setViewVisibility(R.id.widget_btn_left, View.VISIBLE)
            views.setViewVisibility(R.id.widget_btn_right, View.VISIBLE)
            views.setTextViewText(R.id.widget_btn_left, "Level -")
            views.setTextViewText(R.id.widget_btn_center, "Splash")
            views.setTextViewText(R.id.widget_btn_right, "Level +")
            views.setOnClickPendingIntent(R.id.widget_btn_left, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_LIQUID_LEVEL_DOWN, 2))
            views.setOnClickPendingIntent(R.id.widget_btn_center, sloshPending)
            views.setOnClickPendingIntent(R.id.widget_btn_right, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_LIQUID_LEVEL_UP, 4))
        }
    }

    private fun bindLifestyle(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        widget: WidgetItem,
        cfg: WidgetInstanceConfig,
        sys: RealSystemDataState,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float,
        openPending: PendingIntent,
        sloshPending: PendingIntent
    ) {
        val prod = sys.productivity
        val showSub = cfg.customization.showSubtitle
        val showSecondary = cfg.customization.showSecondaryMetric
        views.setTextColor(R.id.widget_primary_value, fg)
        views.setTextColor(R.id.widget_subtitle_text, fgMuted)
        views.setViewVisibility(R.id.widget_subtitle_text, if (showSub) View.VISIBLE else View.GONE)
        views.setTextColor(R.id.widget_secondary_text, accent)

        views.setViewVisibility(R.id.widget_btn_refresh, View.GONE)
        views.setViewVisibility(R.id.life_main_group, View.GONE)
        views.setViewVisibility(R.id.widget_text_clock_time, View.GONE)
        views.setViewVisibility(R.id.widget_progress_bar, View.GONE)
        views.setViewVisibility(R.id.widget_secondary_text, View.GONE)
        views.setViewVisibility(R.id.life_crypto_grid, View.GONE)
        views.setViewVisibility(R.id.life_shortcuts_row, View.GONE)
        views.setViewVisibility(R.id.life_photo_caption_bar, View.GONE)
        views.setViewVisibility(R.id.widget_action_row, View.GONE)

        when (widget.id) {
            "life_photo_frame", "life_photo_spotlight" -> {
                val hasPhoto = com.aagstudios.glassvibe.repository.UserPreferencesRepository.getCustomPhotoFile(context)?.exists() == true
                if (!hasPhoto) {
                    views.setViewVisibility(R.id.life_main_group, View.VISIBLE)
                    views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, 17f)
                    views.setTextViewText(R.id.widget_primary_value, "Photo Frame")
                    views.setTextViewText(R.id.widget_subtitle_text, "Tap to choose photo in GlassVibe")
                } else if (widget.id == "life_photo_spotlight") {
                    views.setViewVisibility(R.id.life_photo_caption_bar, View.VISIBLE)
                    views.setTextViewText(R.id.life_photo_caption_text, prod.countdown.label)
                }
                views.setTextViewText(R.id.widget_badge_pill, "PHOTO")
            }
            "life_water_tracker" -> {
                views.setViewVisibility(R.id.life_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_progress_bar, if (showSecondary) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.widget_action_row, View.VISIBLE)

                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (23f * scale).coerceIn(18f, 30f))
                views.setTextViewText(R.id.widget_primary_value, "${prod.waterMl} ml")
                views.setTextViewText(R.id.widget_subtitle_text, "Goal ${prod.waterGoalMl} ml")
                val pct = (prod.waterMl * 100 / prod.waterGoalMl.coerceAtLeast(1)).coerceIn(0, 100)
                views.setProgressBar(R.id.widget_progress_bar, 100, pct, false)
                views.setTextViewText(R.id.widget_badge_pill, "$pct%")

                views.setTextViewText(R.id.widget_btn_left, "-250ml")
                views.setTextViewText(R.id.widget_btn_center, "Splash")
                views.setTextViewText(R.id.widget_btn_right, "+250ml")
                views.setTextColor(R.id.widget_btn_center, accent)
                views.setOnClickPendingIntent(R.id.widget_btn_left, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_WATER_SUB, 2))
                views.setOnClickPendingIntent(R.id.widget_btn_center, sloshPending)
                views.setOnClickPendingIntent(R.id.widget_btn_right, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_WATER_ADD, 4))
                views.setOnClickPendingIntent(R.id.widget_badge_pill, openPending)
            }
            "life_step_counter", "life_fitness_rings" -> {
                views.setViewVisibility(R.id.life_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_progress_bar, if (showSecondary) View.VISIBLE else View.GONE)
                val pct = (prod.stepsToday * 100 / prod.stepsGoal.coerceAtLeast(1)).coerceIn(0, 100)
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (24f * scale).coerceIn(18f, 30f))
                views.setTextViewText(R.id.widget_primary_value, if (prod.hasActivityPermission) "${prod.stepsToday}" else "Sensor Off")
                views.setTextViewText(R.id.widget_subtitle_text, if (prod.hasActivityPermission) "of ${prod.stepsGoal} steps today" else "Tap to grant Activity permission")
                views.setProgressBar(R.id.widget_progress_bar, 100, pct, false)
                views.setTextViewText(R.id.widget_badge_pill, "$pct%")
            }
            "life_crypto_btc" -> {
                val c = sys.crypto
                views.setViewVisibility(R.id.life_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_btn_refresh, View.VISIBLE)
                views.setViewVisibility(R.id.widget_secondary_text, if (showSecondary) View.VISIBLE else View.GONE)
                views.setOnClickPendingIntent(R.id.widget_btn_refresh, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_REFRESH_NETWORK, 12))

                val priceStr = if (c.btcUsd > 0) "$${String.format(Locale.US, "%,.0f", c.btcUsd)}" else "Tap ↻"
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (22f * scale).coerceIn(16f, 28f))
                views.setTextViewText(R.id.widget_primary_value, "BTC $priceStr")
                views.setTextViewText(R.id.widget_subtitle_text, c.sourceNote)
                views.setTextViewText(R.id.widget_secondary_text, String.format(Locale.US, "%+.2f%% (24h)", c.btcChange24h))
                views.setTextColor(R.id.widget_secondary_text, if (c.btcChange24h >= 0) fg else fgMuted)
                views.setTextViewText(R.id.widget_badge_pill, "CRYPTO")
            }
            "life_crypto_multi" -> {
                val c = sys.crypto
                views.setViewVisibility(R.id.life_crypto_grid, View.VISIBLE)
                views.setViewVisibility(R.id.widget_btn_refresh, View.VISIBLE)
                views.setOnClickPendingIntent(R.id.widget_btn_refresh, buildActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_REFRESH_NETWORK, 12))
                views.setTextViewText(R.id.widget_badge_pill, "MARKETS")

                val coins = listOf(
                    Triple("BTC", c.btcUsd, c.btcChange24h),
                    Triple("ETH", c.ethUsd, c.ethChange24h),
                    Triple("SOL", c.solUsd, c.solChange24h)
                )
                val viewsIds = listOf(
                    Triple(R.id.crypto_sym_1, R.id.crypto_price_1, R.id.crypto_chg_1),
                    Triple(R.id.crypto_sym_2, R.id.crypto_price_2, R.id.crypto_chg_2),
                    Triple(R.id.crypto_sym_3, R.id.crypto_price_3, R.id.crypto_chg_3)
                )
                coins.forEachIndexed { idx, (sym, price, chg) ->
                    val (symId, priceId, chgId) = viewsIds[idx]
                    val pText = if (price <= 0) "--" else if (price >= 1000) "$${String.format(Locale.US, "%,.0f", price)}" else "$${String.format(Locale.US, "%.1f", price)}"
                    views.setTextViewText(symId, sym)
                    views.setTextColor(symId, fgMuted)
                    views.setTextViewText(priceId, pText)
                    views.setTextColor(priceId, fg)
                    views.setTextViewText(chgId, String.format(Locale.US, "%+.1f%%", chg))
                    views.setTextColor(chgId, if (chg >= 0) fg else fgMuted)
                }
            }
            "life_app_launcher", "life_quick_shortcuts" -> {
                views.setViewVisibility(R.id.life_shortcuts_row, View.VISIBLE)
                views.setTextViewText(R.id.widget_badge_pill, "DOCK")
                val shortcuts = prod.shortcuts.ifEmpty {
                    RealSystemDataProvider.queryInstalledLaunchableApps(context).take(3).ifEmpty {
                        listOf(
                            InstalledAppShortcut("com.android.settings", "Settings"),
                            InstalledAppShortcut("com.android.deskclock", "Clock"),
                            InstalledAppShortcut(context.packageName, "GlassVibe")
                        )
                    }
                }.take(3)
                val btnIds = listOf(R.id.shortcut_btn_1, R.id.shortcut_btn_2, R.id.shortcut_btn_3)
                btnIds.forEachIndexed { idx, btnId ->
                    val shortcut = shortcuts.getOrNull(idx)
                    if (shortcut != null) {
                        views.setViewVisibility(btnId, View.VISIBLE)
                        views.setTextViewText(btnId, shortcut.label.take(12))
                        views.setTextColor(btnId, if (idx == 2) accent else fg)
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(shortcut.packageName)?.apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        val pending = if (launchIntent != null) {
                            PendingIntent.getActivity(
                                context,
                                appWidgetId * 100 + 50 + idx,
                                launchIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                        } else {
                            openPending
                        }
                        views.setOnClickPendingIntent(btnId, pending)
                    } else {
                        views.setViewVisibility(btnId, View.GONE)
                    }
                }
            }
            "life_dynamic_bar" -> {
                views.setViewVisibility(R.id.life_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_text_clock_time, View.VISIBLE)
                views.setTextColor(R.id.widget_text_clock_time, accent)
                val statusText = when {
                    sys.battery.isCharging -> "Charging ${sys.battery.levelPercent}% • ${sys.battery.powerSource}"
                    sys.media.isMusicActive -> "Playing • ${sys.media.outputDeviceName}"
                    prod.pomodoroRunning -> "Focus ${prod.pomodoroSecondsLeft / 60}m left"
                    else -> "${sys.weather.tempCelsius.roundToInt()}° ${sys.weather.cityName}"
                }
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (15f * scale).coerceIn(13f, 20f))
                views.setTextViewText(R.id.widget_primary_value, statusText)
                views.setTextViewText(R.id.widget_subtitle_text, "Tap capsule to splash")
                views.setTextViewText(R.id.widget_badge_pill, "${sys.battery.levelPercent}%")
                views.setOnClickPendingIntent(R.id.widget_badge_pill, openPending)
            }
            "life_daily_quote", "life_motivation" -> {
                views.setViewVisibility(R.id.life_main_group, View.VISIBLE)
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (14.5f * scale).coerceIn(12f, 18f))
                views.setTextViewText(R.id.widget_primary_value, prod.dailyQuote)
                views.setTextViewText(R.id.widget_subtitle_text, "Daily Focus")
                views.setTextViewText(R.id.widget_badge_pill, "MINDSET")
            }
            "life_breathing_calm" -> {
                views.setViewVisibility(R.id.life_main_group, View.VISIBLE)
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (22f * scale).coerceIn(18f, 28f))
                views.setTextViewText(R.id.widget_primary_value, "4 • 4 • 4")
                views.setTextViewText(R.id.widget_subtitle_text, "Inhale • Hold • Exhale")
                views.setTextViewText(R.id.widget_badge_pill, "BREATHE")
                views.setOnClickPendingIntent(R.id.widget_badge_pill, sloshPending)
            }
            "life_personal_info" -> {
                val card = prod.personalCard
                views.setViewVisibility(R.id.life_main_group, View.VISIBLE)
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (18f * scale).coerceIn(15f, 24f))
                views.setTextViewText(R.id.widget_primary_value, card.displayName)
                views.setTextViewText(R.id.widget_subtitle_text, card.roleTitle)
                views.setTextViewText(R.id.widget_badge_pill, card.statusBadge.uppercase(Locale.getDefault()))
            }
            "life_daily_progress" -> {
                val todoFrac = if (prod.todos.isNotEmpty()) prod.todos.count { it.isDone }.toFloat() / prod.todos.size else 0f
                val habitFrac = if (prod.habits.isNotEmpty()) prod.habits.count { it.completedToday }.toFloat() / prod.habits.size else 0f
                val waterFrac = (prod.waterMl.toFloat() / prod.waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
                val totalPct = (((todoFrac + habitFrac + waterFrac) / 3f) * 100f).roundToInt().coerceIn(0, 100)
                views.setViewVisibility(R.id.life_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_progress_bar, if (showSecondary) View.VISIBLE else View.GONE)
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (24f * scale).coerceIn(18f, 32f))
                views.setTextViewText(R.id.widget_primary_value, "$totalPct%")
                views.setTextViewText(R.id.widget_subtitle_text, "Tasks • Habits • Water")
                views.setProgressBar(R.id.widget_progress_bar, 100, totalPct, false)
                views.setTextViewText(R.id.widget_badge_pill, "DAILY")
            }
            else -> { // life_greeting_card
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val greeting = when {
                    hour < 12 -> "Good Morning"
                    hour < 17 -> "Good Afternoon"
                    else -> "Good Evening"
                }
                views.setViewVisibility(R.id.life_main_group, View.VISIBLE)
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (18f * scale).coerceIn(15f, 24f))
                views.setTextViewText(R.id.widget_primary_value, "$greeting")
                views.setTextViewText(R.id.widget_subtitle_text, "${sys.weather.tempCelsius.roundToInt()}° in ${sys.weather.cityName} • Bat ${sys.battery.levelPercent}%")
                views.setTextViewText(R.id.widget_badge_pill, sys.clock.localTime)
            }
        }
    }

    private fun bindDecorative(
        context: Context,
        views: RemoteViews,
        widget: WidgetItem,
        cfg: WidgetInstanceConfig,
        sys: RealSystemDataState,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float
    ) {
        views.setTextColor(R.id.widget_primary_value, fg)
        views.setTextColor(R.id.widget_subtitle_text, fgMuted)
        views.setTextViewText(R.id.widget_badge_pill, if (widget.isLiquid) "FLUID" else "AESTHETIC")

        if (widget.id == "deco_transparent_photo" && com.aagstudios.glassvibe.repository.UserPreferencesRepository.getCustomPhotoFile(context)?.exists() == true) {
            views.setViewVisibility(R.id.deco_main_group, View.GONE)
            views.setTextViewText(R.id.widget_badge_pill, "PHOTO")
            return
        }

        views.setViewVisibility(R.id.deco_main_group, View.VISIBLE)
        val (primary, sub) = when (widget.id) {
            "deco_aurora_glass" -> "Northern Light" to "${sys.clock.localTime} • ${sys.clock.localDate}"
            "deco_crystal_clock" -> sys.clock.localTime to "Crystal Facet Watch"
            "deco_liquid_glass_card" -> "Liquid Form" to "${cfg.customization.viscosity.label} • Tap to splash"
            "deco_gradient_typo" -> "DREAM IN GLASS" to "${sys.calendar.dayOfWeek} • ${sys.clock.localDate}"
            "deco_minimal_quote" -> "Simplicity is pure clarity." to "Daily Plinth"
            "deco_abstract_art" -> "Geometric" to "Bauhaus Glass"
            "deco_digital_art" -> sys.clock.localTime to "Cyber Horizon Grid"
            "deco_transparent_photo" -> "Frosted Polaroid" to "Pick image in Studio"
            "deco_ambient_color" -> cfg.customization.resolveTint().name to "${cfg.customization.glassStyle.label} Ambient"
            else -> "${sys.calendar.dayOfMonth}" to "${sys.calendar.monthTitle} • ${sys.calendar.dayOfWeek}"
        }
        views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (20f * scale).coerceIn(15f, 30f))
        views.setTextViewText(R.id.widget_primary_value, primary)
        views.setTextViewText(R.id.widget_subtitle_text, sub)
    }

    private fun bindGames(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        widget: WidgetItem,
        cfg: WidgetInstanceConfig,
        fg: Int,
        fgMuted: Int,
        accent: Int,
        scale: Float
    ) {
        val gameId = widget.gameId ?: "game_2048"
        val game = com.aagstudios.glassvibe.games.GameRegistry.findById(gameId)
        val launchGamePending = buildLaunchGamePendingIntent(context, appWidgetId, gameId)

        // Reset visibility across all game sub-boards before enabling the active one
        views.setViewVisibility(R.id.game_main_group, View.GONE)
        views.setViewVisibility(R.id.widget_btn_play, View.GONE)
        views.setViewVisibility(R.id.game_interactive_status, View.GONE)
        views.setViewVisibility(R.id.game_interactive_controls, View.GONE)
        views.setViewVisibility(R.id.ttt_mode_btn, View.GONE)
        views.setViewVisibility(R.id.game_tictactoe_board, View.GONE)
        views.setViewVisibility(R.id.game_memory_board, View.GONE)
        views.setViewVisibility(R.id.game_reaction_board, View.GONE)
        views.setViewVisibility(R.id.game_sudoku_board, View.GONE)
        views.setViewVisibility(R.id.game_nummerge_board, View.GONE)
        views.setViewVisibility(R.id.game_aqua_board, View.GONE)

        views.setOnClickPendingIntent(R.id.widget_header_title, launchGamePending)
        views.setOnClickPendingIntent(R.id.widget_badge_pill, launchGamePending)
        views.setOnClickPendingIntent(R.id.widget_btn_open_full, launchGamePending)
        views.setTextColor(R.id.widget_btn_open_full, fg)
        views.setTextColor(R.id.widget_btn_game_reset, fg)
        views.setTextColor(R.id.game_interactive_status, fgMuted)

        when (widget.id) {
            "game_widget_tictactoe" -> {
                val st = WidgetMiniGameStore.getTicTacToe(context, appWidgetId)
                views.setViewVisibility(R.id.game_interactive_status, View.VISIBLE)
                views.setViewVisibility(R.id.game_tictactoe_board, View.VISIBLE)
                views.setViewVisibility(R.id.game_interactive_controls, View.VISIBLE)
                views.setViewVisibility(R.id.ttt_mode_btn, View.VISIBLE)

                views.setTextViewText(R.id.widget_badge_pill, "X ${st.xWins}:${st.oWins} O")
                views.setTextViewText(R.id.game_interactive_status, st.statusSummary())
                views.setTextColor(R.id.game_interactive_status, if (st.isFinished) accent else fg)
                views.setTextViewText(R.id.ttt_mode_btn, if (st.passAndPlay) "2P" else "vs AI")
                views.setTextColor(R.id.ttt_mode_btn, accent)
                views.setOnClickPendingIntent(
                    R.id.ttt_mode_btn,
                    buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_MODE_TOGGLE, -1, widget.id, slot = 31)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_game_reset,
                    buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_RESET, -1, widget.id, slot = 32)
                )
                val cellIds = intArrayOf(
                    R.id.ttt_cell_0, R.id.ttt_cell_1, R.id.ttt_cell_2,
                    R.id.ttt_cell_3, R.id.ttt_cell_4, R.id.ttt_cell_5,
                    R.id.ttt_cell_6, R.id.ttt_cell_7, R.id.ttt_cell_8
                )
                cellIds.forEachIndexed { idx, resId ->
                    val mark = st.cells.getOrElse(idx) { "" }
                    views.setTextViewText(resId, if (mark.isEmpty()) "·" else mark)
                    views.setTextColor(resId, when (mark) {
                        "X" -> accent
                        "O" -> fg
                        else -> fgMuted
                    })
                    views.setOnClickPendingIntent(
                        resId,
                        buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_CELL_TAP, idx, widget.id, slot = idx)
                    )
                }
            }

            "game_widget_memory" -> {
                val st = WidgetMiniGameStore.getMemory(context, appWidgetId)
                views.setViewVisibility(R.id.game_interactive_status, View.VISIBLE)
                views.setViewVisibility(R.id.game_memory_board, View.VISIBLE)
                views.setViewVisibility(R.id.game_interactive_controls, View.VISIBLE)

                val matchedPairs = st.matched.count { it } / 2
                views.setTextViewText(R.id.widget_badge_pill, "$matchedPairs/4")
                val status = if (st.isWon) "Cleared in ${st.moves} moves!" else "Moves ${st.moves}${if (st.bestMoves > 0) " • Best ${st.bestMoves}" else ""}"
                views.setTextViewText(R.id.game_interactive_status, status)
                views.setTextColor(R.id.game_interactive_status, if (st.isWon) accent else fgMuted)
                views.setOnClickPendingIntent(
                    R.id.widget_btn_game_reset,
                    buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_RESET, -1, widget.id, slot = 32)
                )
                val cellIds = intArrayOf(
                    R.id.mem_cell_0, R.id.mem_cell_1, R.id.mem_cell_2, R.id.mem_cell_3,
                    R.id.mem_cell_4, R.id.mem_cell_5, R.id.mem_cell_6, R.id.mem_cell_7
                )
                cellIds.forEachIndexed { idx, resId ->
                    val isMatched = st.matched.getOrElse(idx) { false }
                    val isOpen = st.revealed.getOrElse(idx) { false }
                    val symbol = st.symbols.getOrElse(idx) { "?" }
                    views.setTextViewText(resId, if (isMatched || isOpen) symbol else "?")
                    views.setTextColor(resId, when {
                        isMatched -> accent
                        isOpen -> fg
                        else -> fgMuted
                    })
                    views.setOnClickPendingIntent(
                        resId,
                        buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_CELL_TAP, idx, widget.id, slot = idx)
                    )
                }
            }

            "game_widget_reaction" -> {
                val st = WidgetMiniGameStore.getReaction(context, appWidgetId)
                views.setViewVisibility(R.id.game_interactive_status, View.VISIBLE)
                views.setViewVisibility(R.id.game_reaction_board, View.VISIBLE)
                views.setViewVisibility(R.id.game_interactive_controls, View.VISIBLE)

                views.setTextViewText(R.id.widget_badge_pill, "REFLEX")
                val (status, btnText, btnColor) = when (st.phase) {
                    ReactionWidgetPhase.IDLE -> Triple("Tap pad to arm timer", "TAP TO START", fg)
                    ReactionWidgetPhase.ARMED -> Triple("GO! Tap immediately!", "NOW — TAP!", accent)
                    ReactionWidgetPhase.RESULT -> Triple("Last ${st.lastMs} ms", "${st.lastMs} ms • AGAIN", accent)
                }
                views.setTextViewText(R.id.game_interactive_status, status)
                views.setTextViewText(R.id.reaction_tap_btn, btnText)
                views.setTextColor(R.id.reaction_tap_btn, btnColor)
                views.setTextViewText(
                    R.id.reaction_best_text,
                    if (st.bestMs > 0) "Best ${st.bestMs} ms" else "Tap to start test"
                )
                views.setTextColor(R.id.reaction_best_text, accent)
                views.setOnClickPendingIntent(
                    R.id.reaction_tap_btn,
                    buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_CELL_TAP, 0, widget.id, slot = 0)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_game_reset,
                    buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_RESET, -1, widget.id, slot = 32)
                )
            }

            "game_widget_sudoku", "game_widget_daily_puzzle" -> {
                val isDaily = widget.id == "game_widget_daily_puzzle"
                val st = WidgetMiniGameStore.getSudoku(context, appWidgetId, forceDaily = isDaily)
                views.setViewVisibility(R.id.game_interactive_status, View.VISIBLE)
                views.setViewVisibility(R.id.game_sudoku_board, View.VISIBLE)
                views.setViewVisibility(R.id.game_interactive_controls, View.VISIBLE)

                views.setTextViewText(R.id.widget_badge_pill, if (isDaily) "DAILY" else "4×4")
                val status = if (st.isWon) "Solved in ${st.moves} moves!" else "Tap cell then 1–4 (${st.moves} moves)"
                views.setTextViewText(R.id.game_interactive_status, status)
                views.setTextColor(R.id.game_interactive_status, if (st.isWon) accent else fgMuted)
                views.setOnClickPendingIntent(
                    R.id.widget_btn_game_reset,
                    buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_RESET, -1, widget.id, slot = 32)
                )
                val cellIds = intArrayOf(
                    R.id.sud_cell_0, R.id.sud_cell_1, R.id.sud_cell_2, R.id.sud_cell_3,
                    R.id.sud_cell_4, R.id.sud_cell_5, R.id.sud_cell_6, R.id.sud_cell_7,
                    R.id.sud_cell_8, R.id.sud_cell_9, R.id.sud_cell_10, R.id.sud_cell_11,
                    R.id.sud_cell_12, R.id.sud_cell_13, R.id.sud_cell_14, R.id.sud_cell_15
                )
                cellIds.forEachIndexed { idx, resId ->
                    val v = st.values.getOrElse(idx) { 0 }
                    val fixed = st.fixedMask.getOrElse(idx) { false }
                    val selected = st.selectedCell == idx
                    val conflict = st.hasConflict(idx)
                    val label = when {
                        v > 0 -> v.toString()
                        selected -> "[·]"
                        else -> "·"
                    }
                    views.setTextViewText(resId, label)
                    views.setTextColor(resId, when {
                        conflict -> fgMuted
                        selected -> accent
                        fixed -> fg
                        v > 0 -> fgMuted
                        else -> fgMuted
                    })
                    views.setOnClickPendingIntent(
                        resId,
                        buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_CELL_TAP, idx, widget.id, slot = idx)
                    )
                }
                val keyIds = intArrayOf(R.id.sud_key_1, R.id.sud_key_2, R.id.sud_key_3, R.id.sud_key_4)
                keyIds.forEachIndexed { i, resId ->
                    val digit = i + 1
                    views.setTextColor(resId, fg)
                    views.setOnClickPendingIntent(
                        resId,
                        buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_KEY_TAP, digit, widget.id, slot = 20 + digit)
                    )
                }
            }

            "game_widget_nummerge" -> {
                val st = WidgetMiniGameStore.getNumMerge(context, appWidgetId)
                views.setViewVisibility(R.id.game_interactive_status, View.VISIBLE)
                views.setViewVisibility(R.id.game_nummerge_board, View.VISIBLE)
                views.setViewVisibility(R.id.game_interactive_controls, View.VISIBLE)

                views.setTextViewText(R.id.widget_badge_pill, "${st.score} pts")
                val status = if (st.isGameOver) "No merges left! Score ${st.score}" else "Tap matching neighbors • Best ${st.bestScore}"
                views.setTextViewText(R.id.game_interactive_status, status)
                views.setTextColor(R.id.game_interactive_status, if (st.isGameOver) accent else fgMuted)
                views.setOnClickPendingIntent(
                    R.id.widget_btn_game_reset,
                    buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_RESET, -1, widget.id, slot = 32)
                )
                val cellIds = intArrayOf(
                    R.id.nm_cell_0, R.id.nm_cell_1, R.id.nm_cell_2,
                    R.id.nm_cell_3, R.id.nm_cell_4, R.id.nm_cell_5,
                    R.id.nm_cell_6, R.id.nm_cell_7, R.id.nm_cell_8
                )
                cellIds.forEachIndexed { idx, resId ->
                    val v = st.cells.getOrElse(idx) { 1 }
                    views.setTextViewText(resId, v.toString())
                    val color = when {
                        v >= 7 -> fg
                        v >= 5 -> accent
                        v >= 3 -> fg
                        else -> fgMuted
                    }
                    views.setTextColor(resId, color)
                    views.setOnClickPendingIntent(
                        resId,
                        buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_CELL_TAP, idx, widget.id, slot = idx)
                    )
                }
            }

            "game_widget_water_sort" -> {
                val st = WidgetMiniGameStore.getAquaSort(context, appWidgetId)
                views.setViewVisibility(R.id.game_interactive_status, View.VISIBLE)
                views.setViewVisibility(R.id.game_aqua_board, View.VISIBLE)
                views.setViewVisibility(R.id.game_interactive_controls, View.VISIBLE)

                views.setTextViewText(R.id.widget_badge_pill, "LV ${st.level}")
                val status = when {
                    st.isWon -> "Sorted in ${st.moves} pours! Tap Reset"
                    st.selectedTube >= 0 -> "Pour from Tube ${st.selectedTube + 1} -> ?"
                    else -> "Tap tube to pour (${st.moves} moves)"
                }
                views.setTextViewText(R.id.game_interactive_status, status)
                views.setTextColor(R.id.game_interactive_status, if (st.isWon) accent else fgMuted)
                views.setOnClickPendingIntent(
                    R.id.widget_btn_game_reset,
                    buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_RESET, -1, widget.id, slot = 32)
                )
                val tubeIds = intArrayOf(R.id.aqua_tube_0, R.id.aqua_tube_1, R.id.aqua_tube_2, R.id.aqua_tube_3)
                val glyphs = listOf("CYN", "VLT", "COR")
                tubeIds.forEachIndexed { idx, resId ->
                    val layers = st.tubes.getOrElse(idx) { emptyList() }
                    val top = if (st.selectedTube == idx) "[T${idx + 1}]" else "T${idx + 1}"
                    val rows = (AquaSortWidgetEngine.CAPACITY - 1 downTo 0).joinToString("\n") { slotIdx ->
                        if (slotIdx < layers.size) glyphs.getOrElse(layers[slotIdx]) { "LIQ" } else "───"
                    }
                    views.setTextViewText(resId, "$top\n$rows")
                    val topColor = when (layers.lastOrNull()) {
                        0 -> fgMuted
                        1 -> fg
                        2 -> accent
                        else -> fgMuted
                    }
                    views.setTextColor(resId, if (st.selectedTube == idx) accent else topColor)
                    views.setOnClickPendingIntent(
                        resId,
                        buildGameActionPendingIntent(context, appWidgetId, GlassWidgetActionReceiver.ACTION_GAME_CELL_TAP, idx, widget.id, slot = idx)
                    )
                }
            }

            else -> {
                views.setViewVisibility(R.id.game_main_group, View.VISIBLE)
                views.setViewVisibility(R.id.widget_btn_play, View.VISIBLE)

                val stats = com.aagstudios.glassvibe.repository.GameProgressRepository.getStats(context, gameId)
                val dailyDone = com.aagstudios.glassvibe.repository.GameProgressRepository.isDailyCompletedToday(context, gameId)

                val statLine = when {
                    gameId == "game_reaction" && stats.bestScore > 0 -> "Fastest ${stats.bestScore} pts"
                    game?.supportsDailyChallenge == true -> if (dailyDone) "Daily Done ✓" else "Daily Challenge Ready"
                    game?.supportsLevels == true -> "Lv ${stats.highestLevel} • Best ${stats.bestScore}"
                    stats.bestScore > 0 -> "Best ${stats.bestScore} • ${stats.wins} Wins"
                    else -> game?.categoryBadge ?: "Offline Play"
                }

                views.setTextColor(R.id.widget_primary_value, fg)
                views.setTextColor(R.id.widget_subtitle_text, accent)
                views.setTextViewTextSize(R.id.widget_primary_value, TypedValue.COMPLEX_UNIT_SP, (18f * scale).coerceIn(15f, 24f))
                views.setTextViewText(R.id.widget_primary_value, game?.title ?: widget.title)
                views.setTextViewText(R.id.widget_subtitle_text, statLine)
                views.setTextViewText(
                    R.id.widget_badge_pill,
                    if (game?.section == com.aagstudios.glassvibe.games.GameSection.AQUA_ARCADE) "AQUA" else "ARCADE"
                )

                views.setOnClickPendingIntent(R.id.widget_root, launchGamePending)
                views.setOnClickPendingIntent(R.id.widget_btn_play, launchGamePending)
                views.setTextColor(R.id.widget_btn_play, fg)
            }
        }
    }

    private fun buildGameActionPendingIntent(
        context: Context,
        appWidgetId: Int,
        action: String,
        index: Int,
        widgetId: String,
        slot: Int
    ): PendingIntent {
        val intent = Intent(context, GlassWidgetActionReceiver::class.java).apply {
            this.action = action
            data = Uri.parse("glassvibe://widget/$appWidgetId/game/$action/$slot")
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(GlassWidgetActionReceiver.EXTRA_ITEM_INDEX, index)
            putExtra(GlassWidgetActionReceiver.EXTRA_WIDGET_ID, widgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            50_000 + appWidgetId * 64 + slot,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildLaunchGamePendingIntent(
        context: Context,
        appWidgetId: Int,
        gameId: String
    ): PendingIntent {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = "com.aagstudios.glassvibe.action.OPEN_GAME"
            data = Uri.parse("glassvibe://game/$gameId/$appWidgetId")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(BaseGlassWidgetProvider.EXTRA_OPEN_APP_WIDGET_ID, appWidgetId)
            putExtra(BaseGlassWidgetProvider.EXTRA_OPEN_GAME_ID, gameId)
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId * 100 + 88,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildOpenPendingIntent(
        context: Context,
        appWidgetId: Int,
        widget: WidgetItem
    ): PendingIntent {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = "com.aagstudios.glassvibe.action.OPEN_WIDGET"
            data = Uri.parse("glassvibe://widget/$appWidgetId/open/${widget.id}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(BaseGlassWidgetProvider.EXTRA_OPEN_APP_WIDGET_ID, appWidgetId)
            putExtra(BaseGlassWidgetProvider.EXTRA_OPEN_WIDGET_ID, widget.id)
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId * 100 + 1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Phase 7: a configured shortcut opens the real installed app. An unconfigured
     * shortcut (or one whose app was removed) opens the configuration screen instead.
     */
    private fun buildShortcutPendingIntent(
        context: Context,
        appWidgetId: Int
    ): PendingIntent {
        val config = IosShortcutStore.load(context, appWidgetId)
        val launch = if (config != null && config.packageName.isNotBlank()) {
            context.packageManager.getLaunchIntentForPackage(config.packageName)
        } else null
        if (config != null && launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            launch.data = Uri.parse("glassvibe://shortcut/$appWidgetId/${config.packageName}")
            return PendingIntent.getActivity(
                context,
                appWidgetId * 100 + 90,
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val configIntent = Intent(context, WidgetConfigureActivity::class.java).apply {
            action = "android.appwidget.action.APPWIDGET_CONFIGURE"
            data = Uri.parse("glassvibe://shortcut/$appWidgetId/configure")
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId * 100 + 91,
            configIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildMusicAppPendingIntent(
        context: Context,
        appWidgetId: Int,
        fallback: PendingIntent
    ): PendingIntent {
        val musicIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_MUSIC)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (musicIntent.resolveActivity(context.packageManager) == null) return fallback
        return PendingIntent.getActivity(
            context,
            appWidgetId * 100 + 89,
            musicIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Real RemoteViews overlay buttons for kit widgets whose design needs per-button taps.
     * Widgets without overlay controls keep the whole-widget tap action only.
     */
    private fun bindKitOverlayControls(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        widget: WidgetItem,
        sysData: RealSystemDataState,
        tokens: WidgetVisualTokens
    ) {
        if (!IosWidgetDrawer.hasOverlayControls(widget.id)) {
            views.setViewVisibility(R.id.widget_kit_controls, View.GONE)
            return
        }
        val density = context.resources.displayMetrics.density
        val isGame = IosWidgetRouting.isGame(widget.id)
        val hPad = (10f * density).roundToInt()
        val bottomInset = ((if (isGame) 18f else 32f) * density).roundToInt()
        views.setViewVisibility(R.id.widget_kit_controls, View.VISIBLE)
        views.setViewPadding(R.id.widget_kit_controls, hPad, 0, hPad, bottomInset)

        val theme = WidgetThemeResolver.resolve(context)
        val modeName = if (theme.isDark) "dark" else "light"
        val palette = theme.paletteId.takeIf { it in GLASS_PALETTES } ?: "violet"
        val buttonRes = themedDrawableRes(context, "button", palette, modeName)

        data class Btn(val label: String, val pending: PendingIntent?)

        fun action(action: String, slot: Int) =
            buildActionPendingIntent(context, appWidgetId, action, slot)

        fun setButton(viewId: Int, btn: Btn?) {
            if (btn == null) {
                views.setViewVisibility(viewId, View.GONE)
                return
            }
            views.setViewVisibility(viewId, View.VISIBLE)
            views.setInt(viewId, "setBackgroundResource", buttonRes)
            views.setTextViewText(viewId, btn.label)
            views.setTextColor(viewId, tokens.fgPrimary)
            views.setOnClickPendingIntent(viewId, btn.pending)
        }

        val playing = sysData.media.isPlaying
        val playLabel = if (playing) "\u23F8" else "\u25B6"

        if (isGame) {
            val state = IosGameStore.load(context, appWidgetId, widget.id)
                ?: IosGameEngine.idle(widget.id)
            val labels = IosGameWidgets.choices(state).drop(1).take(3)
            val ids = intArrayOf(
                R.id.widget_kit_btn_left,
                R.id.widget_kit_btn_center,
                R.id.widget_kit_btn_right
            )
            for (i in 0..2) {
                val label = labels.getOrNull(i)
                if (label == null) {
                    setButton(ids[i], null)
                } else {
                    setButton(
                        ids[i],
                        Btn(
                            label.label,
                            buildGameActionPendingIntent(
                                context,
                                appWidgetId,
                                GlassWidgetActionReceiver.ACTION_GAME_CELL_TAP,
                                i,
                                widget.id,
                                slot = 61 + i
                            )
                        )
                    )
                }
            }
            return
        }

        when (widget.id) {
            "music_now_playing" -> {
                setButton(R.id.widget_kit_btn_left, null)
                setButton(
                    R.id.widget_kit_btn_center,
                    Btn(playLabel, action(GlassWidgetActionReceiver.ACTION_MEDIA_PLAY_PAUSE, 41))
                )
                setButton(R.id.widget_kit_btn_right, null)
            }
            "music_controls", "music_large" -> {
                setButton(
                    R.id.widget_kit_btn_left,
                    Btn("\u23EE", action(GlassWidgetActionReceiver.ACTION_MEDIA_PREV, 40))
                )
                setButton(
                    R.id.widget_kit_btn_center,
                    Btn(playLabel, action(GlassWidgetActionReceiver.ACTION_MEDIA_PLAY_PAUSE, 41))
                )
                setButton(
                    R.id.widget_kit_btn_right,
                    Btn("\u23ED", action(GlassWidgetActionReceiver.ACTION_MEDIA_NEXT, 42))
                )
            }
            "timer_ring", "timer_digits" -> {
                val running = sysData.timer.isRunning
                setButton(
                    R.id.widget_kit_btn_left,
                    Btn(
                        if (running) "Pause" else "Start",
                        action(GlassWidgetActionReceiver.ACTION_TIMER_TOGGLE, 43)
                    )
                )
                setButton(
                    R.id.widget_kit_btn_center,
                    Btn("Reset", action(GlassWidgetActionReceiver.ACTION_TIMER_RESET, 44))
                )
                setButton(R.id.widget_kit_btn_right, null)
            }
            "stopwatch_digits" -> {
                val running = sysData.stopwatch.isRunning
                setButton(
                    R.id.widget_kit_btn_left,
                    Btn("Reset", action(GlassWidgetActionReceiver.ACTION_STOPWATCH_RESET, 46))
                )
                setButton(
                    R.id.widget_kit_btn_center,
                    Btn(
                        if (running) "Stop" else "Start",
                        action(GlassWidgetActionReceiver.ACTION_STOPWATCH_TOGGLE, 45)
                    )
                )
                setButton(
                    R.id.widget_kit_btn_right,
                    Btn("Lap", action(GlassWidgetActionReceiver.ACTION_STOPWATCH_LAP, 47))
                )
            }
            "focus_session", "prod_focus_timer" -> {
                val running = sysData.productivity.pomodoro.isRunning
                setButton(
                    R.id.widget_kit_btn_left,
                    Btn(
                        if (running) "Pause" else "Start",
                        action(GlassWidgetActionReceiver.ACTION_POMODORO_TOGGLE, 48)
                    )
                )
                setButton(
                    R.id.widget_kit_btn_center,
                    Btn("Reset", action(GlassWidgetActionReceiver.ACTION_POMODORO_RESET, 49))
                )
                setButton(R.id.widget_kit_btn_right, null)
            }
            "health_water_ring" -> {
                setButton(R.id.widget_kit_btn_left, null)
                setButton(
                    R.id.widget_kit_btn_center,
                    Btn("+", action(GlassWidgetActionReceiver.ACTION_WATER_ADD, 50))
                )
                setButton(R.id.widget_kit_btn_right, null)
            }
            else -> views.setViewVisibility(R.id.widget_kit_controls, View.GONE)
        }
    }

    private fun buildQuickToolPendingIntent(
        context: Context,
        appWidgetId: Int,
        tool: String,
        fallback: PendingIntent
    ): PendingIntent {
        return runCatching {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = "com.aagstudios.glassvibe.action.OPEN_QUICK_TOOL"
                data = Uri.parse("glassvibe://widget/$appWidgetId/quick/$tool")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(BaseGlassWidgetProvider.EXTRA_OPEN_APP_WIDGET_ID, appWidgetId)
                putExtra(BaseGlassWidgetProvider.EXTRA_OPEN_QUICK_TOOL, tool)
            }
            PendingIntent.getActivity(
                context,
                appWidgetId * 100 + 20,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }.getOrDefault(fallback)
    }

    private fun buildCalendarOpenPendingIntent(
        context: Context,
        appWidgetId: Int,
        fallback: PendingIntent
    ): PendingIntent {
        val calAppIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            data = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pm = context.packageManager
        val chosen = when {
            calAppIntent.resolveActivity(pm) != null -> calAppIntent
            viewIntent.resolveActivity(pm) != null -> viewIntent
            else -> null
        } ?: return fallback

        return PendingIntent.getActivity(
            context,
            appWidgetId * 100 + 19,
            chosen,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildActionPendingIntent(
        context: Context,
        appWidgetId: Int,
        action: String,
        slot: Int
    ): PendingIntent {
        val intent = Intent(context, GlassWidgetActionReceiver::class.java).apply {
            this.action = action
            data = Uri.parse("glassvibe://widget/$appWidgetId/action/$slot/$action")
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            appWidgetId * 100 + slot,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
