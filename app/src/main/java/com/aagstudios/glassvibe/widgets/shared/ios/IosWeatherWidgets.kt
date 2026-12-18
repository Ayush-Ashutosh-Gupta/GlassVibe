package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import com.aagstudios.glassvibe.model.ContentAlignmentOption
import com.aagstudios.glassvibe.model.RealWeatherInfo
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Eleven independent iOS-style weather layouts with graceful missing-data states. */
object IosWeatherWidgets {

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        when (widgetId) {
            "weather_minimal" -> drawMinimal(canvas, frame, customization, sysData)
            "weather_detailed" -> drawDetailed(canvas, frame, customization, sysData)
            "weather_hourly" -> drawHourly(canvas, frame, customization, sysData)
            "weather_weekly" -> drawWeekly(canvas, frame, customization, sysData)
            "weather_temp_card" -> drawTempCard(canvas, frame, customization, sysData)
            "weather_animated_cond" -> drawAnimatedCond(canvas, frame, customization, sysData)
            "weather_sun_cycle" -> drawSunCycle(canvas, frame, customization, sysData)
            "weather_uv_aqi" -> drawUvAqi(canvas, frame, customization, sysData)
            "weather_uv_index" -> drawUvIndex(canvas, frame, customization, sysData)
            "weather_air_quality" -> drawAirQuality(canvas, frame, customization, sysData)
            "weather_conditions" -> drawConditions(canvas, frame, customization, sysData)
        }
    }

    // ---- shared helpers ----

    private fun tp(
        f: IosFrame,
        rawSize: Float,
        color: Int,
        bold: Boolean = true,
        align: Paint.Align = Paint.Align.LEFT,
        spacing: Float = 0f,
        min: Float = 6.5f,
        max: Float = 120f
    ): TextPaint {
        val tokens = f.tokens
        return IosKit.paint(
            size = f.size(rawSize, min, max),
            color = color,
            typeface = if (bold) tokens.boldTypeface else tokens.regularTypeface,
            align = align,
            letterSpacing = spacing
        )
    }

    private fun hasData(w: RealWeatherInfo): Boolean = IosKit.weatherHasData(w)

    private fun tempText(w: RealWeatherInfo): String = IosKit.formatTemp(w.temperatureC)

    private fun conditionText(w: RealWeatherInfo): String {
        if (!hasData(w)) return "No weather data"
        val raw = w.conditionLabel.trim()
        return if (raw.isEmpty() || raw == "Location or city needed") "Current conditions" else raw
    }

    private fun cityText(w: RealWeatherInfo): String {
        if (!w.isConfigured) return if (hasData(w)) IosKit.sanitizeLabel(w.cityName, "My location").let {
            if (it == "Tap to set location") "My location" else it
        } else "Set location"
        return IosKit.sanitizeLabel(w.cityName, "My location").let {
            if (it == "Tap to set location") "My location" else it
        }
    }

    private fun highLowText(w: RealWeatherInfo): String =
        "H ${IosKit.formatTemp(w.highTempC)}  L ${IosKit.formatTemp(w.lowTempC)}"

    private fun glyphFor(w: RealWeatherInfo, code: Int = w.weatherCode): SharedGlyph =
        IosKit.weatherGlyph(code, hasData(w))

    private fun uvCategory(uv: Float): String = when {
        uv < 3f -> "Low"
        uv < 6f -> "Moderate"
        uv < 8f -> "High"
        uv < 11f -> "Very High"
        else -> "Extreme"
    }

    private fun uvText(uv: Float?): String = when {
        uv == null -> "—"
        uv == uv.toInt().toFloat() -> uv.toInt().toString()
        else -> String.format(Locale.US, "%.1f", uv)
    }

    private fun aqiCategory(aqi: Int?): String = when (aqi) {
        null -> "Unavailable"
        in 0..50 -> "Good"
        in 51..100 -> "Moderate"
        in 101..150 -> "Sensitive"
        in 151..200 -> "Unhealthy"
        in 201..300 -> "Very unhealthy"
        else -> "Hazardous"
    }

    private val trackPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val fillPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val scratchRect = ThreadLocal.withInitial { RectF() }

    private fun bar(canvas: Canvas, rect: RectF, fraction: Float, tokens: WidgetVisualTokens, fillColor: Int = tokens.glowTint) {
        val h = rect.height().coerceAtLeast(2f)
        val r = h * 0.5f
        val track = trackPaint.get()!!
        track.reset()
        track.isAntiAlias = true
        track.color = WidgetVisualTokens.withAlpha(tokens.fgMuted, 55)
        canvas.drawRoundRect(rect, r, r, track)
        val f = fraction.coerceIn(0f, 1f)
        if (f > 0.001f) {
            val fillRect = scratchRect.get()!!
            fillRect.set(rect.left, rect.top, rect.left + (rect.width() * f).coerceAtLeast(h), rect.bottom)
            val fill = fillPaint.get()!!
            fill.reset()
            fill.isAntiAlias = true
            fill.color = fillColor
            canvas.drawRoundRect(fillRect, r, r, fill)
        }
    }

    private fun metricColumn(
        canvas: Canvas,
        cx: Float,
        top: Float,
        width: Float,
        label: String,
        value: String,
        f: IosFrame
    ) {
        val tokens = f.tokens
        IosKit.text(
            canvas, label.uppercase(), cx, top + f.ch * 0.075f, width,
            tp(f, f.ch * 0.065f, tokens.fgSecondary, true, Paint.Align.CENTER, 0.10f)
        )
        IosKit.text(
            canvas, value, cx, top + f.ch * 0.175f, width,
            tp(f, f.ch * 0.105f, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, max = 24f)
        )
    }

    private fun parseIntOrDash(value: Int?, suffix: String = ""): String =
        if (value == null) "—" else "$value$suffix"

    // ---- 1. PILL — compact current conditions ----

    private fun drawMinimal(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        val data = hasData(w)
        val glyph = glyphFor(w)

        val iconCx = f.left + f.ch * 0.20f
        val iconCy = f.cy - f.ch * 0.03f
        IosKit.glowDisc(canvas, iconCx, iconCy, f.ch * 0.36f, tokens.glowTint, 0.22f)
        IosKit.glyph(canvas, glyph, iconCx, iconCy, f.ch * 0.18f, tokens)

        val x0 = f.left + f.ch * 0.43f
        val tempPaint = tp(f, f.ch * 0.44f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.03f, min = 18f, max = 56f)
        val tempMaxW = (f.right - x0 - f.cw * 0.36f).coerceAtLeast(10f)
        IosKit.text(canvas, tempText(w), x0, f.top + f.ch * 0.56f, tempMaxW, tempPaint)
        IosKit.text(
            canvas, conditionText(w), x0, f.top + f.ch * 0.80f, f.cw * 0.52f,
            tp(f, f.ch * 0.105f, tokens.fgSecondary, false, Paint.Align.LEFT, max = 20f)
        )

        val rightW = (f.right - x0).coerceAtLeast(10f)
        IosKit.text(
            canvas, cityText(w), f.right, f.top + f.ch * 0.15f, rightW,
            tp(f, f.ch * 0.095f, tokens.fgSecondary, true, Paint.Align.RIGHT, 0.06f, max = 18f)
        )
        if (c.showSecondaryMetric) {
            IosKit.text(
                canvas, highLowText(w), f.right, f.top + f.ch * 0.56f, f.cw * 0.34f,
                tp(f, f.ch * 0.10f, tokens.fgPrimary, true, Paint.Align.RIGHT, 0f, max = 19f)
            )
        } else if (!data && c.showSubtitle) {
            IosKit.text(
                canvas, "Tap to configure", f.right, f.top + f.ch * 0.56f, f.cw * 0.34f,
                tp(f, f.ch * 0.085f, tokens.fgSecondary, false, Paint.Align.RIGHT, max = 16f)
            )
        }
    }

    // ---- 2. MEDIUM — detailed conditions, honors alignment and visibility flags ----

    private fun drawDetailed(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        val leftW = f.cw * 0.58f
        val alignOpt = tokens.alignment
        val align = when (alignOpt) {
            ContentAlignmentOption.START -> Paint.Align.LEFT
            ContentAlignmentOption.CENTER -> Paint.Align.CENTER
            ContentAlignmentOption.END -> Paint.Align.RIGHT
        }
        val anchorX = when (alignOpt) {
            ContentAlignmentOption.START -> f.left
            ContentAlignmentOption.CENTER -> f.left + leftW * 0.5f
            ContentAlignmentOption.END -> f.left + leftW
        }

        if (c.showHeader) {
            IosKit.text(
                canvas, cityText(w).uppercase(), anchorX, f.top + f.ch * 0.09f, leftW,
                tp(f, f.ch * 0.072f, tokens.fgSecondary, true, align, 0.14f, max = 17f)
            )
        }
        IosKit.text(
            canvas, tempText(w), anchorX, f.top + f.ch * 0.48f, leftW,
            tp(f, f.ch * 0.40f, tokens.fgPrimary, true, align, -0.03f, min = 22f, max = 76f)
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, conditionText(w), anchorX, f.top + f.ch * 0.64f, leftW,
                tp(f, f.ch * 0.10f, tokens.fgSecondary, false, align, 0f, max = 21f)
            )
        }
        IosKit.text(
            canvas, highLowText(w), anchorX, f.top + f.ch * 0.78f, leftW,
            tp(f, f.ch * 0.10f, tokens.fgPrimary, true, align, 0f, max = 20f)
        )
        if (c.showSecondaryMetric) {
            val metrics = "Humidity " + parseIntOrDash(w.humidityPercent, "%") +
                "  ·  Wind " + parseIntOrDash(w.windSpeedKmh, " km/h") +
                "  ·  Rain " + parseIntOrDash(w.precipitationProb, "%")
            IosKit.text(
                canvas, metrics, anchorX, f.bottom - f.ch * 0.03f, leftW,
                tp(f, f.ch * 0.070f, tokens.fgSecondary, false, align, 0f, max = 15f)
            )
        }

        // Right hero icon
        val iconCx = f.right - min(f.ch * 0.26f, f.cw * 0.20f)
        val iconCy = f.top + f.ch * 0.36f
        val iconR = min(f.ch * 0.30f, leftW * 0.32f)
        if (hasData(w)) IosKit.glowDisc(canvas, iconCx, iconCy, iconR * 1.7f, tokens.glowTint, 0.24f)
        IosKit.glyph(canvas, glyphFor(w), iconCx, iconCy, iconR, tokens)

        if (c.showSecondaryMetric) {
            val tileW = min(f.cw * 0.34f, iconR * 3.2f)
            val tileTop = f.bottom - f.ch * 0.27f
            val tileRect = scratchRect.get()!!
            tileRect.set(f.right - tileW, tileTop, f.right, f.bottom)
            IosKit.panel(canvas, tileRect, tokens, IosKit.defaultPanelRadius(tileRect))
            IosKit.text(
                canvas, "Feels ${IosKit.formatTemp(w.apparentTempC ?: w.temperatureC)}",
                tileRect.centerX(), tileRect.centerY() + f.ch * 0.035f, tileRect.width() * 0.9f,
                tp(f, f.ch * 0.095f, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, max = 19f)
            )
        } else if (!hasData(w)) {
            IosKit.text(
                canvas, "Set location", anchorX, f.bottom - f.ch * 0.03f, leftW,
                tp(f, f.ch * 0.078f, tokens.fgSecondary, false, align, 0f, max = 16f)
            )
        }
    }

    // ---- 3. MEDIUM — current summary + hourly row ----

    private fun drawHourly(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        // Top summary
        val summaryH = f.ch * 0.42f
        IosKit.text(
            canvas, cityText(w), f.left, f.top + f.ch * 0.075f, f.cw * 0.62f,
            tp(f, f.ch * 0.072f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.10f, max = 18f)
        )
        val tempPaint = tp(f, f.ch * 0.26f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.02f, min = 20f, max = 52f)
        IosKit.text(canvas, tempText(w), f.left, f.top + summaryH - f.ch * 0.02f, f.cw * 0.30f, tempPaint)
        val tempW = tempPaint.measureText(tempText(w))
        IosKit.text(
            canvas, conditionText(w), f.left + tempW + f.unit * 0.035f, f.top + summaryH - f.ch * 0.145f,
            f.cw * 0.44f - tempW,
            tp(f, f.ch * 0.088f, tokens.fgSecondary, false, Paint.Align.LEFT, max = 19f)
        )
        if (c.showSecondaryMetric) {
            IosKit.text(
                canvas, highLowText(w), f.left + tempW + f.unit * 0.035f, f.top + summaryH - f.ch * 0.02f,
                f.cw * 0.44f - tempW,
                tp(f, f.ch * 0.076f, tokens.fgMuted, true, Paint.Align.LEFT, max = 16f)
            )
        }
        val iconCx = f.right - f.unit * 0.09f
        val iconCy = f.top + summaryH * 0.48f
        val iconR = min(summaryH * 0.34f, f.unit * 0.10f)
        if (hasData(w)) IosKit.glowDisc(canvas, iconCx, iconCy, iconR * 1.8f, tokens.glowTint, 0.22f)
        IosKit.glyph(canvas, glyphFor(w), iconCx, iconCy, iconR, tokens)

        // Hourly panel
        val panelRect = RectF(f.left, f.top + summaryH + f.ch * 0.03f, f.right, f.bottom)
        IosKit.panel(canvas, panelRect, tokens, IosKit.defaultPanelRadius(panelRect))
        val hours = w.hourly.take(5)
        if (hours.isEmpty()) {
            IosKit.text(
                canvas, "Hourly forecast unavailable", panelRect.centerX(), panelRect.centerY() + f.ch * 0.03f,
                panelRect.width() * 0.9f,
                tp(f, f.ch * 0.095f, tokens.fgSecondary, false, Paint.Align.CENTER, max = 18f)
            )
            return
        }
        val colW = (panelRect.width() - f.unit * 0.05f) / hours.size
        val startX = panelRect.left + f.unit * 0.025f
        val hourPaint = tp(f, f.ch * 0.072f, tokens.fgSecondary, true, Paint.Align.CENTER, 0.04f, max = 16f)
        val tempRowPaint = tp(f, f.ch * 0.095f, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, max = 20f)
        hours.forEachIndexed { i, h ->
            val cx = startX + colW * (i + 0.5f)
            val isNow = i == 0
            IosKit.text(
                canvas, if (isNow) "NOW" else h.hourLabel, cx, panelRect.top + f.ch * 0.11f, colW * 0.94f,
                if (isNow) tp(f, f.ch * 0.072f, tokens.fgPrimary, true, Paint.Align.CENTER, 0.08f, max = 16f) else hourPaint
            )
            IosKit.glyph(
                canvas, IosKit.weatherGlyph(h.weatherCode, hasData(w)),
                cx, panelRect.centerY() - f.ch * 0.01f, f.ch * 0.075f, tokens
            )
            IosKit.text(canvas, "${h.tempC}°", cx, panelRect.bottom - f.ch * 0.075f, colW * 0.94f, tempRowPaint)
            if (i > 0) {
                val x = startX + colW * i
                IosKit.line(
                    canvas, x, panelRect.top + f.ch * 0.12f, x, panelRect.bottom - f.ch * 0.09f,
                    WidgetVisualTokens.withAlpha(tokens.fgMuted, 35), 1f
                )
            }
        }
    }

    // ---- 4. LARGE — current summary + multi-day rows with temperature range bars ----

    private fun drawWeekly(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        val summaryH = f.ch * 0.34f
        IosKit.text(
            canvas, cityText(w), f.left, f.top + f.ch * 0.085f, f.cw * 0.62f,
            tp(f, f.ch * 0.070f, tokens.fgPrimary, true, Paint.Align.LEFT, 0.10f, max = 18f)
        )
        val tempPaint = tp(f, f.ch * 0.24f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.03f, min = 20f, max = 58f)
        IosKit.text(canvas, tempText(w), f.left, f.top + summaryH - f.ch * 0.035f, f.cw * 0.36f, tempPaint)
        val tempW = tempPaint.measureText(tempText(w))
        val textX = f.left + tempW + f.unit * 0.035f
        val iconReserve = min(summaryH * 0.85f, f.cw * 0.24f)
        val textRight = f.right - iconReserve
        val colW = (textRight - textX).coerceAtLeast(10f)
        IosKit.text(
            canvas, conditionText(w), textX, f.top + f.ch * 0.15f, colW,
            tp(f, f.ch * 0.082f, tokens.fgSecondary, false, Paint.Align.LEFT, max = 19f)
        )
        if (c.showSecondaryMetric) {
            IosKit.text(
                canvas, highLowText(w), textX, f.top + f.ch * 0.27f, colW,
                tp(f, f.ch * 0.072f, tokens.fgSecondary, true, Paint.Align.LEFT, max = 16f)
            )
        }
        val iconCx = f.right - f.unit * 0.12f
        val iconCy = f.top + summaryH * 0.45f
        val iconR = min(summaryH * 0.34f, f.unit * 0.11f)
        if (hasData(w)) IosKit.glowDisc(canvas, iconCx, iconCy, iconR * 1.7f, tokens.glowTint, 0.24f)
        IosKit.glyph(canvas, glyphFor(w), iconCx, iconCy, iconR, tokens)

        val dividerY = f.top + summaryH + f.ch * 0.01f
        IosKit.line(
            canvas, f.left, dividerY, f.right, dividerY,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 50), 1f
        )

        val days = w.weekly.take(5)
        if (days.isEmpty()) {
            val midY = (dividerY + f.bottom) / 2f
            IosKit.text(
                canvas, "Daily forecast unavailable", f.cx, midY - f.ch * 0.01f, f.cw * 0.9f,
                tp(f, f.ch * 0.10f, tokens.fgSecondary, false, Paint.Align.CENTER, max = 20f)
            )
            IosKit.text(
                canvas, "Check back when online", f.cx, midY + f.ch * 0.08f, f.cw * 0.9f,
                tp(f, f.ch * 0.07f, tokens.fgMuted, false, Paint.Align.CENTER, max = 16f)
            )
            return
        }

        val rowsTop = dividerY + f.ch * 0.025f
        val rowH = ((f.bottom - rowsTop) / 5f).coerceAtLeast(8f)
        val minLow = days.minOfOrNull { it.lowC } ?: 0
        val maxHigh = days.maxOfOrNull { it.highC } ?: 1
        val span = (maxHigh - minLow).coerceAtLeast(1)

        val dayPaint = tp(f, f.ch * 0.070f, tokens.fgPrimary, true, Paint.Align.LEFT, 0.04f, max = 16f)
        val tempPaintSmall = tp(f, f.ch * 0.070f, tokens.fgPrimary, true, Paint.Align.RIGHT, 0f, max = 16f)
        val lowPaint = tp(f, f.ch * 0.070f, tokens.fgSecondary, false, Paint.Align.RIGHT, 0f, max = 16f)

        val dayColW = f.cw * 0.21f
        val glyphCx = f.left + f.cw * 0.28f
        val lowRight = f.left + f.cw * 0.50f
        val barLeft = f.left + f.cw * 0.54f
        val barRight = f.right - f.cw * 0.14f
        val highRight = f.right
        val barSpan = (barRight - barLeft).coerceAtLeast(1f)
        val track = trackPaint.get()!!
        val fill = fillPaint.get()!!
        val barShader = android.graphics.LinearGradient(
            barLeft, 0f, barRight, 0f,
            tokens.glowTint, WidgetVisualTokens.blendColors(tokens.glowTint, tokens.primaryTint, 0.55f),
            android.graphics.Shader.TileMode.CLAMP
        )
        val barRect = scratchRect.get()!!

        days.forEachIndexed { i, d ->
            val top = rowsTop + rowH * i
            val cy = top + rowH * 0.5f
            val label = when {
                i == 0 && d.dayLabel.trim().equals("Today", true) -> "Today"
                d.dayLabel.isBlank() -> "Day ${i + 1}"
                else -> d.dayLabel.trim().take(4)
            }
            IosKit.text(canvas, label, f.left, cy + dayPaint.textSize * 0.35f, dayColW, dayPaint)
            IosKit.glyph(canvas, IosKit.weatherGlyph(d.weatherCode, hasData(w)), glyphCx, cy, rowH * 0.27f, tokens)
            IosKit.text(canvas, "${d.lowC}°", lowRight, cy + lowPaint.textSize * 0.35f, f.cw * 0.11f, lowPaint)

            val barH = (rowH * 0.18f).coerceIn(3f, 6f)
            track.reset()
            track.isAntiAlias = true
            track.color = WidgetVisualTokens.withAlpha(tokens.fgMuted, 45)
            barRect.set(barLeft, cy - barH * 0.5f, barRight, cy + barH * 0.5f)
            canvas.drawRoundRect(barRect, barH * 0.5f, barH * 0.5f, track)
            val startF = ((d.lowC - minLow).toFloat() / span).coerceIn(0f, 1f)
            val endF = ((d.highC - minLow).toFloat() / span).coerceIn(0f, 1f)
            val x1 = barLeft + barSpan * startF
            val x2 = barLeft + barSpan * endF
            fill.reset()
            fill.isAntiAlias = true
            fill.shader = barShader
            barRect.set(
                x1.coerceAtMost(x2 - barH), cy - barH * 0.5f,
                x2.coerceAtLeast(x1 + barH), cy + barH * 0.5f
            )
            canvas.drawRoundRect(barRect, barH * 0.5f, barH * 0.5f, fill)
            IosKit.text(canvas, "${d.highC}°", highRight, cy + tempPaintSmall.textSize * 0.35f, f.cw * 0.13f, tempPaintSmall)
            if (i < days.lastIndex) {
                val y = rowsTop + rowH * (i + 1)
                IosKit.line(
                    canvas, f.left, y, f.right, y,
                    WidgetVisualTokens.withAlpha(tokens.fgMuted, 28), 1f
                )
            }
        }
        fill.shader = null
    }

    // ---- 5. SMALL — temperature hero card ----

    private fun drawTempCard(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        val iconCx = f.right - f.ch * 0.12f
        val iconCy = f.top + f.ch * 0.14f
        IosKit.glowDisc(canvas, iconCx, iconCy, f.ch * 0.24f, tokens.glowTint, 0.24f)
        IosKit.glyph(canvas, glyphFor(w), iconCx, iconCy, f.ch * 0.095f, tokens)

        if (c.showHeader) {
            IosKit.text(
                canvas, conditionText(w).uppercase(), f.left, f.top + f.ch * 0.10f, f.cw * 0.72f,
                tp(f, f.ch * 0.078f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.12f, max = 18f)
            )
        }
        IosKit.text(
            canvas, tempText(w), f.left, f.top + f.ch * 0.56f, f.cw,
            tp(f, f.ch * 0.50f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.04f, min = 30f, max = 112f)
        )
        IosKit.line(
            canvas, f.left, f.bottom - f.ch * 0.20f, f.right, f.bottom - f.ch * 0.20f,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 50), 1f
        )
        if (c.showSecondaryMetric) {
            IosKit.text(
                canvas, highLowText(w), f.left, f.bottom - f.ch * 0.03f, f.cw * 0.62f,
                tp(f, f.ch * 0.095f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, max = 20f)
            )
            IosKit.text(
                canvas, cityText(w), f.right, f.bottom - f.ch * 0.03f, f.cw * 0.34f,
                tp(f, f.ch * 0.085f, tokens.fgSecondary, false, Paint.Align.RIGHT, 0f, max = 18f)
            )
        } else {
            IosKit.text(
                canvas, cityText(w), f.left, f.bottom - f.ch * 0.03f, f.cw,
                tp(f, f.ch * 0.09f, tokens.fgSecondary, false, Paint.Align.LEFT, max = 18f)
            )
        }
    }

    // ---- 6. MEDIUM — animated look: glow disc behind hero glyph ----

    private fun drawAnimatedCond(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        val discCx = f.left + f.ch * 0.44f
        val discCy = f.cy - f.ch * 0.02f
        IosKit.glowDisc(canvas, discCx, discCy, f.ch * 0.46f, tokens.glowTint, if (hasData(w)) 0.32f else 0.16f)
        IosKit.glowDisc(canvas, discCx, discCy, f.ch * 0.26f, tokens.primaryTint, if (hasData(w)) 0.26f else 0.12f)
        val ringR = f.ch * 0.34f
        IosKit.arc(canvas, discCx, discCy, ringR, 135f, 270f, 1.5f, WidgetVisualTokens.withAlpha(tokens.glowTint, 90))
        IosKit.arc(canvas, discCx, discCy, ringR, -90f, 90f, 2.2f, tokens.glowTint)
        IosKit.glyph(canvas, glyphFor(w), discCx, discCy, f.ch * 0.22f, tokens)

        val x0 = f.left + f.ch * 0.96f
        val colW = (f.right - x0).coerceAtLeast(10f)
        IosKit.text(
            canvas, cityText(w), x0, f.top + f.ch * 0.11f, colW,
            tp(f, f.ch * 0.082f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.12f, max = 19f)
        )
        IosKit.text(
            canvas, conditionText(w), x0, f.top + f.ch * 0.38f, colW,
            tp(f, f.ch * 0.19f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 14f, max = 36f)
        )
        val tempPaint = tp(f, f.ch * 0.40f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.04f, min = 24f, max = 84f)
        IosKit.text(canvas, tempText(w), x0, f.top + f.ch * 0.78f, colW, tempPaint)
        if (c.showSubtitle) {
            val highLow = highLowText(w)
            val tempW = tempPaint.measureText(tempText(w))
            IosKit.text(
                canvas, highLow, x0 + tempW + f.unit * 0.035f, f.top + f.ch * 0.78f, colW - tempW - f.unit * 0.03f,
                tp(f, f.ch * 0.088f, tokens.fgSecondary, false, Paint.Align.LEFT, 0f, max = 18f)
            )
        }
    }

    // ---- 7. MEDIUM — sunrise / sunset arc with live sun position ----

    private fun parseMinutes(raw: String): Int? {
        val parts = raw.trim().split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].take(2).toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    private fun currentMinutes(clockTime: String): Int {
        parseMinutes(clockTime)?.let { return it }
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    private fun drawSunCycle(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        val rise = parseMinutes(w.sunriseTime)
        val set = parseMinutes(w.sunsetTime)
        val valid = rise != null && set != null && set > rise

        IosKit.text(
            canvas, "SUN CYCLE", f.left, f.top + f.ch * 0.09f, f.cw * 0.5f,
            tp(f, f.ch * 0.072f, tokens.fgPrimary, true, Paint.Align.LEFT, 0.16f, max = 17f)
        )
        IosKit.text(
            canvas, cityText(w), f.right, f.top + f.ch * 0.09f, f.cw * 0.44f,
            tp(f, f.ch * 0.075f, tokens.fgSecondary, false, Paint.Align.RIGHT, 0f, max = 17f)
        )

        val baseY = f.bottom - f.ch * 0.26f
        val arcCx = f.cx
        val arcR = min(f.cw * 0.34f, (baseY - f.top - f.ch * 0.22f).coerceAtLeast(f.ch * 0.20f))
        val arcTop = baseY - arcR
        if (arcR > 6f) {
            IosKit.glowDisc(canvas, arcCx, arcTop + arcR * 0.35f, arcR * 1.05f, tokens.glowTint, if (valid) 0.20f else 0.10f)
            IosKit.arc(canvas, arcCx, baseY, arcR, 180f, 180f, 2f, WidgetVisualTokens.withAlpha(tokens.fgMuted, 70))
            IosKit.line(canvas, arcCx - arcR * 1.08f, baseY, arcCx + arcR * 1.08f, baseY, WidgetVisualTokens.withAlpha(tokens.fgMuted, 60), 1.2f)
            if (valid && rise != null && set != null) {
                val now = currentMinutes(sys.clock.localTime)
                val fraction = ((now - rise).toFloat() / (set - rise).toFloat()).coerceIn(0f, 1f)
                if (fraction > 0.002f) {
                    IosKit.arc(canvas, arcCx, baseY, arcR, 180f, 180f * fraction, 2.6f, tokens.glowTint)
                }
                val deg = 180f + 180f * fraction
                val rad = Math.toRadians(deg.toDouble())
                val sunX = arcCx + arcR * cos(rad).toFloat()
                val sunY = baseY + arcR * sin(rad).toFloat()
                IosKit.glowDisc(canvas, sunX, sunY, arcR * 0.26f, tokens.glowTint, 0.45f)
                val dot = fillPaint.get()!!
                dot.reset()
                dot.isAntiAlias = true
                dot.color = tokens.glowTint
                canvas.drawCircle(sunX, sunY, (arcR * 0.085f).coerceIn(3f, 8f), dot)
            }
        }

        // Sunrise (left) and sunset (right) times
        val timePaint = tp(f, f.ch * 0.14f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 13f, max = 26f)
        val timePaintR = tp(f, f.ch * 0.14f, tokens.fgPrimary, true, Paint.Align.RIGHT, 0f, min = 13f, max = 26f)
        val labelPaintL = tp(f, f.ch * 0.065f, tokens.fgMuted, true, Paint.Align.LEFT, 0.14f, max = 15f)
        val labelPaintR = tp(f, f.ch * 0.065f, tokens.fgMuted, true, Paint.Align.RIGHT, 0.14f, max = 15f)
        val riseStr = if (rise != null) w.sunriseTime.trim() else "--:--"
        val setStr = if (set != null) w.sunsetTime.trim() else "--:--"
        IosKit.text(canvas, "SUNRISE", f.left, f.bottom - f.ch * 0.14f, f.cw * 0.34f, labelPaintL)
        IosKit.text(canvas, riseStr, f.left, f.bottom - f.ch * 0.005f, f.cw * 0.34f, timePaint)
        IosKit.text(canvas, "SUNSET", f.right, f.bottom - f.ch * 0.14f, f.cw * 0.34f, labelPaintR)
        IosKit.text(canvas, setStr, f.right, f.bottom - f.ch * 0.005f, f.cw * 0.34f, timePaintR)

        if (!valid) {
            IosKit.text(
                canvas, "Sun times unavailable", f.cx, baseY - f.ch * 0.09f, f.cw * 0.6f,
                tp(f, f.ch * 0.075f, tokens.fgMuted, false, Paint.Align.CENTER, max = 16f)
            )
        } else if (c.showSubtitle) {
            val now = currentMinutes(sys.clock.localTime)
            val status = when {
                rise != null && now < rise -> "Before sunrise"
                set != null && now > set -> "After sunset"
                else -> "Daylight"
            }
            IosKit.text(
                canvas, status, f.cx, baseY - f.ch * 0.09f, f.cw * 0.6f,
                tp(f, f.ch * 0.07f, tokens.fgSecondary, true, Paint.Align.CENTER, 0.10f, max = 16f)
            )
        }
    }

    // ---- 8. SMALL — UV and air-quality twin tiles ----

    private fun drawUvAqi(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        val gap = f.cw * 0.055f
        val tileW = (f.cw - gap) / 2f
        val tileTop = f.top
        val tileBottom = f.bottom
        val leftRect = RectF(f.left, tileTop, f.left + tileW, tileBottom)
        val rightRect = RectF(f.right - tileW, tileTop, f.right, tileBottom)
        IosKit.panel(canvas, leftRect, tokens, IosKit.defaultPanelRadius(leftRect))
        IosKit.panel(canvas, rightRect, tokens, IosKit.defaultPanelRadius(rightRect), accentTint = tokens.primaryTint)

        // UV tile
        val uv = w.uvIndex
        IosKit.text(
            canvas, "UV INDEX", leftRect.centerX(), leftRect.top + f.ch * 0.11f, tileW * 0.9f,
            tp(f, f.ch * 0.066f, tokens.fgPrimary, true, Paint.Align.CENTER, 0.12f, max = 15f)
        )
        IosKit.glowDisc(canvas, leftRect.centerX(), leftRect.top + f.ch * 0.40f, tileW * 0.42f, tokens.glowTint, if (uv != null) 0.26f else 0.10f)
        IosKit.text(
            canvas, uvText(uv), leftRect.centerX(), leftRect.top + f.ch * 0.50f, tileW * 0.9f,
            tp(f, f.ch * 0.32f, tokens.fgPrimary, true, Paint.Align.CENTER, -0.03f, min = 22f, max = 54f)
        )
        IosKit.text(
            canvas, if (uv != null) uvCategory(uv) else "Unavailable", leftRect.centerX(), leftRect.top + f.ch * 0.65f, tileW * 0.9f,
            tp(f, f.ch * 0.075f, tokens.fgSecondary, true, Paint.Align.CENTER, 0.04f, max = 17f)
        )
        bar(
            canvas,
            RectF(leftRect.left + tileW * 0.12f, leftRect.bottom - f.ch * 0.16f, leftRect.right - tileW * 0.12f, leftRect.bottom - f.ch * 0.11f),
            (uv ?: 0f) / 11f, tokens
        )

        // AQI tile
        val aqi = w.aqiUs
        IosKit.text(
            canvas, "AIR QUALITY", rightRect.centerX(), rightRect.top + f.ch * 0.11f, tileW * 0.9f,
            tp(f, f.ch * 0.066f, tokens.fgPrimary, true, Paint.Align.CENTER, 0.12f, max = 15f)
        )
        IosKit.glowDisc(canvas, rightRect.centerX(), rightRect.top + f.ch * 0.40f, tileW * 0.42f, tokens.primaryTint, if (aqi != null) 0.26f else 0.10f)
        IosKit.text(
            canvas, aqi?.toString() ?: "—", rightRect.centerX(), rightRect.top + f.ch * 0.50f, tileW * 0.9f,
            tp(f, f.ch * 0.32f, tokens.fgPrimary, true, Paint.Align.CENTER, -0.03f, min = 22f, max = 54f)
        )
        IosKit.text(
            canvas, aqiCategory(aqi), rightRect.centerX(), rightRect.top + f.ch * 0.65f, tileW * 0.9f,
            tp(f, f.ch * 0.075f, tokens.fgSecondary, true, Paint.Align.CENTER, 0.02f, max = 17f)
        )
        bar(
            canvas,
            RectF(rightRect.left + tileW * 0.12f, rightRect.bottom - f.ch * 0.16f, rightRect.right - tileW * 0.12f, rightRect.bottom - f.ch * 0.11f),
            (aqi ?: 0).toFloat() / 150f, tokens, tokens.primaryTint
        )
    }

    // ---- 9. SMALL — UV hero ----

    private fun drawUvIndex(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        val uv = w.uvIndex
        IosKit.text(
            canvas, "UV INDEX", f.left, f.top + f.ch * 0.09f, f.cw * 0.60f,
            tp(f, f.ch * 0.075f, tokens.fgPrimary, true, Paint.Align.LEFT, 0.16f, max = 17f)
        )
        IosKit.text(
            canvas, cityText(w), f.right, f.top + f.ch * 0.09f, f.cw * 0.36f,
            tp(f, f.ch * 0.070f, tokens.fgSecondary, false, Paint.Align.RIGHT, max = 15f)
        )

        val cx = f.left + f.cw * 0.30f
        val cy = f.top + f.ch * 0.48f
        val ringR = min(f.cw * 0.27f, f.ch * 0.30f)
        IosKit.glowDisc(canvas, cx, cy, ringR * 1.45f, tokens.glowTint, if (uv != null) 0.28f else 0.12f)
        IosKit.arc(canvas, cx, cy, ringR, 140f, 260f, ringR * 0.11f, WidgetVisualTokens.withAlpha(tokens.fgMuted, 55))
        if (uv != null) {
            IosKit.arc(canvas, cx, cy, ringR, 140f, 260f * (uv / 11f).coerceIn(0f, 1f), ringR * 0.11f, tokens.glowTint)
        }
        IosKit.text(
            canvas, uvText(uv), cx, cy + f.ch * 0.10f, ringR * 2.1f,
            tp(f, f.ch * 0.28f, tokens.fgPrimary, true, Paint.Align.CENTER, -0.03f, min = 24f, max = 58f)
        )

        val x0 = f.left + f.cw * 0.60f
        val colW = f.right - x0
        IosKit.text(
            canvas, if (uv != null) uvCategory(uv) else "Unavailable", x0, cy - f.ch * 0.03f, colW,
            tp(f, f.ch * 0.135f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 12f, max = 26f)
        )
        IosKit.text(
            canvas, if (uv != null) "Max 11 scale" else "No UV data", x0, cy + f.ch * 0.09f, colW,
            tp(f, f.ch * 0.085f, tokens.fgSecondary, false, Paint.Align.LEFT, max = 17f)
        )

        // Scale ticks along the bottom
        val barTop = f.bottom - f.ch * 0.17f
        val segGap = f.cw * 0.018f
        val segW = (f.cw - segGap * 4f) / 5f
        val thresholds = floatArrayOf(3f, 6f, 8f, 11f)
        val active = uv ?: 0f
        val segRect = scratchRect.get()!!
        val track = trackPaint.get()!!
        val fill = fillPaint.get()!!
        val segTop = barTop
        val segBottom = barTop + f.ch * 0.045f
        val segRadius = (segBottom - segTop) * 0.5f
        for (i in 0 until 5) {
            val segLeft = f.left + (segW + segGap) * i
            val segRight = segLeft + segW
            val start = if (i == 0) 0f else thresholds[i - 1]
            val end = if (i < 4) thresholds[i] else 12f
            val segFraction = ((active - start) / (end - start)).coerceIn(0f, 1f)
            track.reset()
            track.isAntiAlias = true
            track.color = WidgetVisualTokens.withAlpha(tokens.fgMuted, 55)
            segRect.set(segLeft, segTop, segRight, segBottom)
            canvas.drawRoundRect(segRect, segRadius, segRadius, track)
            if (segFraction > 0f) {
                fill.reset()
                fill.isAntiAlias = true
                fill.color = WidgetVisualTokens.blendColors(tokens.glowTint, tokens.primaryTint, i / 4f)
                segRect.set(segLeft, segTop, segLeft + segW * segFraction, segBottom)
                canvas.drawRoundRect(segRect, segRadius, segRadius, fill)
            }
        }
    }

    // ---- 10. PILL — air quality hero ----

    private fun drawAirQuality(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        val aqi = w.aqiUs
        IosKit.text(
            canvas, "AIR QUALITY", f.left, f.top + f.ch * 0.10f, f.cw * 0.34f,
            tp(f, f.ch * 0.082f, tokens.fgPrimary, true, Paint.Align.LEFT, 0.14f, max = 16f)
        )
        val aqiPaint = tp(f, f.ch * 0.42f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.03f, min = 20f, max = 58f)
        IosKit.glowDisc(canvas, f.left + f.cw * 0.09f, f.top + f.ch * 0.42f, f.ch * 0.32f, tokens.glowTint, if (aqi != null) 0.26f else 0.10f)
        IosKit.text(canvas, aqi?.toString() ?: "—", f.left, f.top + f.ch * 0.56f, f.cw * 0.30f, aqiPaint)
        val aqiW = aqiPaint.measureText(aqi?.toString() ?: "—")
        IosKit.text(
            canvas, "AQI", f.left + aqiW + f.unit * 0.045f, f.top + f.ch * 0.53f, f.cw * 0.10f,
            tp(f, f.ch * 0.088f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.10f, max = 16f)
        )

        val x0 = f.left + f.cw * 0.37f
        val colW = f.right - x0
        IosKit.text(
            canvas, aqiCategory(aqi), x0, f.top + f.ch * 0.38f, colW,
            tp(f, f.ch * 0.17f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 13f, max = 30f)
        )
        IosKit.text(
            canvas, cityText(w), x0, f.top + f.ch * 0.55f, colW,
            tp(f, f.ch * 0.09f, tokens.fgSecondary, false, Paint.Align.LEFT, max = 17f)
        )
        val barTop = f.top + f.ch * 0.76f
        bar(
            canvas,
            RectF(x0, barTop, f.right, barTop + f.ch * 0.065f),
            (aqi ?: 0).toFloat() / 150f, tokens
        )
        if (aqi == null) {
            IosKit.text(
                canvas, "No air quality data", x0, f.bottom - f.ch * 0.005f, colW,
                tp(f, f.ch * 0.07f, tokens.fgSecondary, false, Paint.Align.LEFT, max = 15f)
            )
        }
    }

    // ---- 11. MEDIUM — conditions with metrics row ----

    private fun drawConditions(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val w = sys.weather
        val metricsOn = c.showSecondaryMetric
        val topH = if (metricsOn) f.ch * 0.62f else f.ch

        val iconCx = f.left + min(f.ch * 0.17f, f.cw * 0.11f)
        val iconCy = f.top + topH * 0.44f
        val iconR = min(topH * 0.24f, f.cw * 0.10f)
        if (hasData(w)) IosKit.glowDisc(canvas, iconCx, iconCy, iconR * 1.8f, tokens.glowTint, 0.24f)
        IosKit.glyph(canvas, glyphFor(w), iconCx, iconCy, iconR, tokens)

        val textX = iconCx + iconR + f.unit * 0.045f
        val tempPaint = tp(f, topH * 0.30f, tokens.fgPrimary, true, Paint.Align.RIGHT, -0.03f, min = 20f, max = 64f)
        IosKit.text(canvas, tempText(w), f.right, f.top + topH * 0.34f, f.cw * 0.26f, tempPaint)
        val tempW = tempPaint.measureText(tempText(w))
        val condW = (f.right - tempW - f.unit * 0.03f - textX).coerceAtLeast(20f)
        if (c.showSubtitle) {
            IosKit.text(
                canvas, conditionText(w), textX, f.top + topH * 0.24f, condW,
                tp(f, topH * 0.17f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 13f, max = 32f)
            )
            IosKit.text(
                canvas, cityText(w), textX, f.top + topH * 0.44f, condW,
                tp(f, topH * 0.088f, tokens.fgSecondary, false, Paint.Align.LEFT, max = 18f)
            )
        } else {
            IosKit.text(
                canvas, conditionText(w), textX, f.top + topH * 0.34f, condW,
                tp(f, topH * 0.17f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 13f, max = 32f)
            )
        }
        if (metricsOn) {
            val sepY = f.top + topH + f.ch * 0.01f
            IosKit.line(
                canvas, f.left, sepY, f.right, sepY,
                WidgetVisualTokens.withAlpha(tokens.fgMuted, 45), 1f
            )
            val cellW = f.cw / 4f
            val top = sepY + f.ch * 0.03f
            metricColumn(canvas, f.left + cellW * 0.5f, top, cellW * 0.92f, "Feels", IosKit.formatTemp(w.apparentTempC ?: w.temperatureC), f)
            metricColumn(canvas, f.left + cellW * 1.5f, top, cellW * 0.92f, "Humidity", parseIntOrDash(w.humidityPercent, "%"), f)
            metricColumn(canvas, f.left + cellW * 2.5f, top, cellW * 0.92f, "Wind", parseIntOrDash(w.windSpeedKmh, " km/h"), f)
            metricColumn(canvas, f.left + cellW * 3.5f, top, cellW * 0.92f, "Rain", parseIntOrDash(w.precipitationProb, "%"), f)
        } else {
            IosKit.text(
                canvas, highLowText(w), f.right, f.top + topH * 0.56f, f.cw * 0.30f,
                tp(f, topH * 0.095f, tokens.fgSecondary, true, Paint.Align.RIGHT, max = 18f)
            )
        }
    }
}
