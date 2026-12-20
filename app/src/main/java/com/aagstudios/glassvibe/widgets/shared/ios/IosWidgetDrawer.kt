package com.aagstudios.glassvibe.widgets.shared.ios

import android.content.Context
import android.graphics.Canvas
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens

/**
 * Entry point for every widget drawn by the iOS-style kit (clock, date, calendar, productivity,
 * weather, battery, system, storage, network and vitals).
 * Resolves the theme tokens once, dispatches to the per-widget layout and always stamps
 * the studio credit on top.
 */
object IosWidgetDrawer {

    fun draw(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        appWidgetId: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        mode: SharedRenderMode,
        wavePhase: Float? = null,
        tiltDeg: Float = 0f
    ) {
        if (width <= 0 || height <= 0) return
        IosKit.beginPaintScope()
        val tokens = WidgetVisualTokens.resolve(context, customization)
        val id = widget.id
        val density = context.resources.displayMetrics.density
        val isGame = IosWidgetRouting.isGame(id)
        val isShortcut = IosWidgetRouting.isShortcut(id)
        val overlayInset = if (hasOverlayControls(id)) 32f * density else 0f
        val frame = when {
            isShortcut -> IosFrame(
                width.toFloat(),
                height.toFloat(),
                tokens,
                android.graphics.RectF(0f, 0f, width.toFloat(), height.toFloat())
            )
            isGame -> IosKit.gameFrame(width.toFloat(), height.toFloat(), tokens)
            else -> IosKit.frame(width.toFloat(), height.toFloat(), tokens, overlayInset)
        }
        when {
            IosWidgetRouting.isClock(id) -> IosClockWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isDate(id) -> IosDateWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isCalendar(id) -> IosCalendarWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isProductivity(id) -> IosProductivityWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isWeather(id) -> IosWeatherWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isBattery(id) -> IosBatteryWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isSystem(id) -> IosSystemWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isVitals(id) -> IosVitalsWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isMusic(id) -> IosMediaWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isTimer(id) || IosWidgetRouting.isStopwatch(id) || IosWidgetRouting.isFocus(id) ->
                IosTimeWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isFinance(id) -> IosFinanceWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isHealth(id) -> IosHealthWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isUtility(id) -> IosUtilityWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isLiquid(id) -> IosLiquidWidgets.draw(
                canvas, frame, id, customization, sysData, wavePhase, tiltDeg
            )
            IosWidgetRouting.isLifestyle(id) -> IosLifestyleWidgets.draw(
                canvas, frame, id, customization, sysData, wavePhase, tiltDeg, appWidgetId
            )
            IosWidgetRouting.isDecorative(id) -> IosDecorativeWidgets.draw(canvas, frame, id, customization, sysData)
            IosWidgetRouting.isGame(id) -> IosGameWidgets.draw(
                canvas,
                frame,
                id,
                widget.title,
                customization,
                IosGameStore.load(context, appWidgetId, id) ?: IosGameEngine.idle(id)
            )
            IosWidgetRouting.isShortcut(id) -> IosShortcutWidgets.draw(
                canvas,
                frame,
                id,
                appWidgetId,
                widget.title,
                customization,
                context
            )
            else -> Unit
        }
        if (isShortcut) {
            // App icon widgets show only the icon (and optional label): no credit line.
        } else if (isGame) {
            IosKit.drawCredit(
                canvas, width.toFloat(), height.toFloat(), tokens,
                colorOverride = WidgetVisualTokens.withAlpha(0xFFFFFFFF.toInt(), 225)
            )
        } else if (id == "life_dynamic_bar") {
            val creditColor = if (tokens.isDark) {
                WidgetVisualTokens.withAlpha(0xFFFFFFFF.toInt(), 205)
            } else {
                WidgetVisualTokens.withAlpha(0xFF15122E.toInt(), 190)
            }
            IosKit.drawCredit(canvas, width.toFloat(), height.toFloat(), tokens, colorOverride = creditColor)
        } else {
            IosKit.drawCredit(canvas, width.toFloat(), height.toFloat(), tokens)
        }
    }

    /** Per-frame liquid/lifestyle dynamics pass, drawn after the liquid wave and before the overlay. */
    fun drawDynamics(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        appWidgetId: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        wavePhase: Float,
        tiltDeg: Float
    ) {
        if (width <= 0 || height <= 0) return
        val id = widget.id
        val isLiquid = IosWidgetRouting.isLiquid(id)
        val isLifestyle = IosWidgetRouting.isLifestyle(id)
        if (!isLiquid && !isLifestyle) return
        if (id == "life_dynamic_bar") return
        IosKit.beginPaintScope()
        val tokens = WidgetVisualTokens.resolve(context, customization)
        val density = context.resources.displayMetrics.density
        val overlayInset = if (hasOverlayControls(id)) 32f * density else 0f
        val frame = IosKit.frame(width.toFloat(), height.toFloat(), tokens, overlayInset)
        if (isLiquid) {
            IosLiquidWidgets.drawDynamics(canvas, frame, id, customization, sysData, wavePhase, tiltDeg)
        } else {
            IosLifestyleWidgets.drawDynamics(canvas, frame, id, customization, sysData, wavePhase, tiltDeg)
        }
    }

    /** Widgets that carry real RemoteViews overlay buttons (play/pause, start/reset, lap). */
    fun hasOverlayControls(widgetId: String): Boolean =
        widgetId in OVERLAY_IDS || IosWidgetRouting.isGame(widgetId)

    private val OVERLAY_IDS = setOf(
        "music_now_playing",
        "music_controls",
        "music_large",
        "timer_ring",
        "timer_digits",
        "stopwatch_digits",
        "focus_session",
        "prod_focus_timer",
        "health_water_ring"
    )
}
