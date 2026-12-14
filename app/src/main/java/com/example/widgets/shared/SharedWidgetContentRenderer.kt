package com.example.widgets.shared

import android.content.Context
import android.graphics.Canvas
import com.example.model.WidgetCategory
import com.example.model.WidgetCustomization
import com.example.model.WidgetItem
import com.example.utils.RealSystemDataState

/**
 * Unified single-source content renderer shared identically between Jetpack Compose previews
 * ([com.example.ui.components.WidgetRenderer]) and Home-Screen AppWidgets
 * ([com.example.widgets.GlassWidgetBitmapRenderer] & [com.example.widgets.HybridWidgetRemoteViewsBinder]).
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
        mode: SharedRenderMode = SharedRenderMode.PREVIEW_FULL
    ) {
        if (width <= 8 || height <= 8) return
        val w = width.toFloat()
        val h = height.toFloat()
        val unit = minOf(w, h)
        val pad = (unit * 0.082f).coerceIn(6f, 24f)
        val tokens = WidgetVisualTokens.resolve(context, customization)
        val tier = WidgetLayoutSpec.resolveTier(widget, w, h)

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
}
