package com.aagstudios.glassvibe.widgets.shared

import android.content.Context
import android.graphics.Canvas
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetDrawer
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting

/**
 * Unified single-source content renderer shared identically between Jetpack Compose previews
 * ([com.aagstudios.glassvibe.ui.components.WidgetRenderer]) and Home-Screen AppWidgets
 * ([com.aagstudios.glassvibe.widgets.GlassWidgetBitmapRenderer] & [com.aagstudios.glassvibe.widgets.HybridWidgetRemoteViewsBinder]).
 */
object SharedWidgetContentRenderer {

    fun drawContent(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        appWidgetId: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        mode: SharedRenderMode = SharedRenderMode.PREVIEW_FULL,
        wavePhase: Float? = null,
        tiltDeg: Float = 0f
    ) {
        if (width <= 8 || height <= 8) return
        val w = width.toFloat()
        val h = height.toFloat()
        val unit = minOf(w, h)
        val pad = (unit * 0.082f).coerceIn(6f, 24f)
        val tokens = WidgetVisualTokens.resolve(context, customization)
        val tier = WidgetLayoutSpec.resolveTier(widget, w, h)

        if (IosWidgetRouting.isKitWidget(widget.id)) {
            IosWidgetDrawer.draw(
                context, canvas, width, height, appWidgetId, widget, customization, sysData, mode,
                wavePhase, tiltDeg
            )
            return
        }

        when (widget.category) {
            WidgetCategory.CLOCKS -> ClockWeatherSharedDrawers.drawClock(
                canvas, w, h, unit, pad, widget, customization, sysData, tokens, tier, mode
            )
            WidgetCategory.WEATHER -> ClockWeatherSharedDrawers.drawWeather(
                canvas, w, h, unit, pad, widget, customization, sysData, tokens, tier
            )
            WidgetCategory.BATTERY -> BatterySystemSharedDrawers.drawBattery(
                canvas, w, h, unit, pad, widget, customization, sysData, tokens, tier
            )
            WidgetCategory.SYSTEM -> BatterySystemSharedDrawers.drawSystem(
                canvas, w, h, unit, pad, widget, customization, sysData, tokens, tier
            )
            WidgetCategory.CALENDAR -> CalendarMusicSharedDrawers.drawCalendarProductivity(
                canvas, w, h, unit, pad, widget, customization, sysData, tokens, tier, mode
            )
            WidgetCategory.MUSIC -> CalendarMusicSharedDrawers.drawMusic(
                canvas, w, h, unit, pad, widget, customization, sysData, tokens, tier, mode
            )
            WidgetCategory.LIQUID -> LiquidLifestyleSharedDrawers.drawLiquidShowcase(
                canvas, w, h, unit, pad, widget, customization, sysData, tokens, tier, mode
            )
            WidgetCategory.LIFESTYLE -> LiquidLifestyleSharedDrawers.drawLifestyle(
                canvas, w, h, unit, pad, widget, customization, sysData, tokens, tier, mode
            )
            WidgetCategory.DECORATIVE -> DecorativeGamesSharedDrawers.drawDecorative(
                canvas, w, h, unit, pad, widget, customization, sysData, tokens, tier
            )
            WidgetCategory.GAMES -> DecorativeGamesSharedDrawers.drawGames(
                context, canvas, appWidgetId, w, h, unit, pad, widget, customization, tokens, tier, mode
            )
        }
    }

    /**
     * Draws the per-frame liquid dynamics (rim glints, streaks, bubbles, readouts) over the
     * liquid wave. Allocation-free and never cached, so the overlay cache stays reusable.
     */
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
        if (width <= 8 || height <= 8) return
        if (!IosWidgetRouting.isKitWidget(widget.id)) return
        IosWidgetDrawer.drawDynamics(
            context, canvas, width, height, appWidgetId, widget, customization, sysData, wavePhase, tiltDeg
        )
    }
}
