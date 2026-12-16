package com.aagstudios.glassvibe.widgets.shared

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.aagstudios.glassvibe.model.ContentAlignmentOption
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.utils.RealSystemDataState
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renders all 10 Clock & Time widgets and all 11 Weather widgets with bespoke, Apple-luxury
 * Apple-Watch / Dynamic-Glass geometry that responds cleanly to every WidgetCustomization property.
 */
object ClockWeatherSharedDrawers {

    fun drawClock(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sys: RealSystemDataState,
        tokens: WidgetVisualTokens,
        tier: WidgetLayoutTier,
        mode: SharedRenderMode
    ) {
        val c = sys.clock
        val isNativeTick = mode == SharedRenderMode.REMOTE_WITH_NATIVE_CLOCK
        val badgeLabel = when {
            widget.isLiquid -> "SPLASH"
            widget.id == "clock_minimal_calendar" -> "${sys.calendar.dayOfWeek.take(3).uppercase()} ${sys.calendar.dayOfMonth}"
            widget.id == "clock_date_time" && customization.showSecondaryMetric -> "${sys.battery.levelPercent}%"
            widget.id == "clock_countdown" -> "TARGET"
            widget.id == "clock_analog_glass" -> c.localTime
            else -> c.amPm.ifBlank { "LIVE" }
        }
        val exemptHeader = widget.id == "clock_large_typo" || widget.id == "clock_analog_glass" || tier.isCompactHeight
        val contentTop = SharedIconDrawer.drawHeaderAndBadge(
            canvas, w, pad, unit, widget.title, badgeLabel, customization, tokens, exemptHeader,
            drawVisible = mode.drawsChromeOnCanvas
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.fgPrimary
            typeface = tokens.boldTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.fgMuted
            typeface = tokens.regularTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.glowTint
            typeface = tokens.boldTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }

        val maxW = (w - pad * 2f).coerceAtLeast(20f)
        val ax = tokens.alignedX(pad, w - pad)

        when (widget.id) {
            "clock_analog_glass" -> {
                val cx = w * 0.5f
                val cy = (contentTop + (h - contentTop) * 0.48f).coerceIn(h * 0.44f, h * 0.58f)
                val r = minOf(maxW * 0.44f, (h - contentTop) * 0.45f).coerceAtLeast(18f)

                val dialGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.RadialGradient(
                        cx, cy - r * 0.25f, r * 1.05f,
                        WidgetVisualTokens.withAlpha(tokens.glowTint, if (tokens.isDark) 42 else 28),
                        Color.TRANSPARENT,
                        android.graphics.Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, cy, r, dialGlow)

                val outerRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (r * 0.06f).coerceIn(1.5f, 3.8f)
                    color = WidgetVisualTokens.withAlpha(tokens.fgPrimary, 155)
                }
                canvas.drawCircle(cx, cy, r, outerRim)

                val innerTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (r * 0.025f).coerceIn(1f, 2f)
                    color = WidgetVisualTokens.withAlpha(tokens.glowTint, 128)
                }
                canvas.drawCircle(cx, cy, r * 0.80f, innerTrack)

                for (m in 0 until 12) {
                    val a = Math.toRadians((m * 30).toDouble())
                    val isCardinal = m % 3 == 0
                    val rIn = if (isCardinal) r * 0.76f else r * 0.86f
                    val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (isCardinal) tokens.glowTint else WidgetVisualTokens.withAlpha(tokens.fgMuted, 175)
                        strokeWidth = if (isCardinal) (r * 0.055f).coerceIn(1.5f, 3.2f) else (r * 0.028f).coerceIn(1f, 2f)
                        strokeCap = Paint.Cap.ROUND
                    }
                    canvas.drawLine(
                        cx + sin(a).toFloat() * rIn, cy - cos(a).toFloat() * rIn,
                        cx + sin(a).toFloat() * r * 0.94f, cy - cos(a).toFloat() * r * 0.94f,
                        tickPaint
                    )
                }

                val hRad = Math.toRadians(c.hourAngle.toDouble())
                val mRad = Math.toRadians(c.minuteAngle.toDouble())
                val sRad = Math.toRadians(c.secondAngle.toDouble())
                val hand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tokens.fgPrimary
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = (r * 0.085f).coerceIn(2f, 4.8f)
                }
                canvas.drawLine(cx, cy, cx + sin(hRad).toFloat() * r * 0.50f, cy - cos(hRad).toFloat() * r * 0.50f, hand)
                hand.strokeWidth = (r * 0.056f).coerceIn(1.5f, 3.4f)
                hand.color = tokens.fgSecondary
                canvas.drawLine(cx, cy, cx + sin(mRad).toFloat() * r * 0.75f, cy - cos(mRad).toFloat() * r * 0.75f, hand)
                hand.strokeWidth = (r * 0.028f).coerceIn(1f, 2f)
                hand.color = tokens.glowTint
                // Sweep second hand with balanced counterweight tail
                canvas.drawLine(
                    cx - sin(sRad).toFloat() * r * 0.18f, cy + cos(sRad).toFloat() * r * 0.18f,
                    cx + sin(sRad).toFloat() * r * 0.82f, cy - cos(sRad).toFloat() * r * 0.82f,
                    hand
                )
                canvas.drawCircle(cx, cy, (r * 0.085f).coerceIn(2.5f, 5.5f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint })
                canvas.drawCircle(cx, cy, (r * 0.036f).coerceIn(1.2f, 2.5f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            }

            "clock_countdown" -> {
                val cd = sys.productivity.countdown
                val days = cd.daysRemaining()
                val ringCx = if (tier.isCompactWidth) w - pad - unit * 0.16f else w - pad - unit * 0.21f
                val ringCy = (contentTop + h) * 0.50f
                val ringR = unit * (if (tier.isCompactHeight) 0.22f else 0.18f)
                val ringBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = ringR * 0.22f; color = tokens.pillSurface
                }
                val ringHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = ringR * 0.34f; strokeCap = Paint.Cap.ROUND; color = WidgetVisualTokens.withAlpha(tokens.glowTint, 65)
                }
                val ringFg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = ringR * 0.22f; strokeCap = Paint.Cap.ROUND; color = tokens.glowTint
                }
                val oval = RectF(ringCx - ringR, ringCy - ringR, ringCx + ringR, ringCy + ringR)
                canvas.drawArc(oval, 0f, 360f, false, ringBg)
                val sweep = ((1f - (days.coerceAtMost(90) / 90f)) * 320f).coerceIn(28f, 340f)
                canvas.drawArc(oval, -90f, sweep, false, ringHalo)
                canvas.drawArc(oval, -90f, sweep, false, ringFg)

                val textAvail = (ringCx - ringR - pad * 1.4f).coerceAtLeast(maxW * 0.55f)
                val textX = tokens.alignedX(pad, pad + textAvail)
                accentPaint.textSize = (unit * 0.24f * tokens.textScale).coerceIn(16f, 46f)
                SharedTextHelper.drawFittedText(canvas, "${days}d", textX, contentTop + (h - contentTop) * 0.44f, textAvail, accentPaint)
                if (customization.showSubtitle) {
                    titlePaint.textSize = (unit * 0.088f * tokens.textScale).coerceIn(9f, 20f)
                    SharedTextHelper.drawFittedText(canvas, cd.label, textX, contentTop + (h - contentTop) * 0.72f, textAvail, titlePaint)
                }
                if (customization.showSecondaryMetric) {
                    subPaint.textSize = (unit * 0.064f * tokens.textScale).coerceIn(8f, 15f)
                    SharedTextHelper.drawFittedText(canvas, "Countdown Milestone", textX, contentTop + (h - contentTop) * 0.90f, textAvail, subPaint)
                }
            }

            "clock_large_typo" -> {
                if (!isNativeTick) {
                    val parts = c.localTime.split(":")
                    val bigSize = (unit * 0.34f * tokens.textScale).coerceIn(20f, 70f)
                    titlePaint.textSize = bigSize
                    accentPaint.textSize = bigSize
                    if (tier.isCompactHeight) {
                        SharedTextHelper.drawFittedText(canvas, c.localTime, ax, h * 0.60f, maxW, titlePaint)
                    } else {
                        val hStr = parts.getOrElse(0) { "12" }
                        val mStr = parts.getOrElse(1) { "00" }
                        titlePaint.textAlign = Paint.Align.LEFT
                        accentPaint.textAlign = Paint.Align.RIGHT
                        canvas.drawText(hStr, pad, h * 0.47f, titlePaint)
                        canvas.drawText(mStr, w - pad, h * 0.80f, accentPaint)
                    }
                    if (customization.showSubtitle) {
                        subPaint.textSize = (unit * 0.068f * tokens.textScale).coerceIn(8f, 16f)
                        SharedTextHelper.drawFittedText(canvas, c.localDate, ax, h - pad * 0.45f, maxW, subPaint)
                    }
                }
            }

            "clock_flip" -> {
                val gap = unit * 0.04f
                val bottomReserve = if (customization.showSubtitle) unit * 0.11f else 0f
                val cardH = (h - contentTop - pad - bottomReserve).coerceAtLeast(unit * 0.36f)
                val tileW = (maxW - gap) * 0.5f
                val leftRect = RectF(pad, contentTop, pad + tileW, contentTop + cardH)
                val rightRect = RectF(pad + tileW + gap, contentTop, w - pad, contentTop + cardH)
                SharedIconDrawer.drawGlassSubCard(canvas, leftRect, unit * 0.08f, tokens, tokens.primaryTint, false)
                SharedIconDrawer.drawGlassSubCard(canvas, rightRect, unit * 0.08f, tokens, tokens.secondaryTint, false)
                // Signature horizontal split-flap upper-half sheen & hinge line
                val topFlapShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 18 else 65)
                }
                canvas.drawRoundRect(RectF(leftRect.left + 2f, leftRect.top + 2f, leftRect.right - 2f, leftRect.centerY()), unit * 0.06f, unit * 0.06f, topFlapShade)
                canvas.drawRoundRect(RectF(rightRect.left + 2f, rightRect.top + 2f, rightRect.right - 2f, rightRect.centerY()), unit * 0.06f, unit * 0.06f, topFlapShade)
                val hingePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = WidgetVisualTokens.withAlpha(Color.BLACK, 140)
                    strokeWidth = 1.8f
                }
                canvas.drawLine(leftRect.left + 4f, leftRect.centerY(), leftRect.right - 4f, leftRect.centerY(), hingePaint)
                canvas.drawLine(rightRect.left + 4f, rightRect.centerY(), rightRect.right - 4f, rightRect.centerY(), hingePaint)

                if (!isNativeTick) {
                    val parts = c.localTime.split(":")
                    val numSize = (cardH * 0.62f * tokens.textScale).coerceIn(14f, 52f)
                    titlePaint.textSize = numSize
                    titlePaint.textAlign = Paint.Align.CENTER
                    accentPaint.textSize = numSize
                    accentPaint.textAlign = Paint.Align.CENTER
                    canvas.drawText(parts.getOrElse(0) { "12" }, leftRect.centerX(), leftRect.centerY() + numSize * 0.34f, titlePaint)
                    canvas.drawText(parts.getOrElse(1) { "00" }, rightRect.centerX(), rightRect.centerY() + numSize * 0.34f, accentPaint)
                    if (customization.showSubtitle) {
                        subPaint.textSize = (unit * 0.068f * tokens.textScale).coerceIn(8f, 15f)
                        SharedTextHelper.drawFittedText(canvas, c.localDate, ax, h - pad * 0.35f, maxW, subPaint)
                    }
                }
            }

            "clock_world", "clock_multi_tz" -> {
                val cities = if (widget.id == "clock_multi_tz" || tier.isSpacious) {
                    listOf("NYC" to c.newYorkTime, "LON" to c.londonTime, "TYO" to c.tokyoTime, "SFO" to c.sfTime)
                } else {
                    listOf("NYC" to c.newYorkTime, "LON" to c.londonTime, "TYO" to c.tokyoTime)
                }
                val heroH = if (isNativeTick) (h - contentTop) * 0.42f else 0f
                var gridTop = contentTop + heroH
                if (!isNativeTick) {
                    titlePaint.textSize = (unit * 0.16f * tokens.textScale).coerceIn(12f, 34f)
                    val timeY = contentTop + titlePaint.textSize * 0.96f
                    SharedTextHelper.drawFittedText(canvas, "${c.localTime} ${c.amPm}".trim(), ax, timeY, maxW, titlePaint)
                    if (customization.showSubtitle) {
                        subPaint.textSize = (unit * 0.062f * tokens.textScale).coerceIn(8f, 14f)
                        SharedTextHelper.drawFittedText(canvas, c.localDate, ax, timeY + subPaint.textSize * 1.25f, maxW, subPaint)
                        gridTop = timeY + subPaint.textSize * 1.9f
                    } else {
                        gridTop = timeY + unit * 0.06f
                    }
                }
                val gap = unit * 0.036f
                if (tier == WidgetLayoutTier.LARGE_4x4 || (widget.id == "clock_multi_tz" && !tier.isCompactHeight)) {
                    val colW = (maxW - gap) / 2f
                    val rowH = ((h - gridTop - pad - gap) / 2f).coerceAtLeast(20f)
                    cities.take(4).forEachIndexed { i, (code, t) ->
                        val col = i % 2
                        val row = i / 2
                        val rect = RectF(pad + col * (colW + gap), gridTop + row * (rowH + gap), pad + col * (colW + gap) + colW, gridTop + row * (rowH + gap) + rowH)
                        SharedIconDrawer.drawGlassSubCard(canvas, rect, unit * 0.06f, tokens, if (i == 3) tokens.glowTint else null, i == 0)
                        if (!isNativeTick) {
                            val lblP = Paint(subPaint).apply { textAlign = Paint.Align.LEFT; textSize = (rowH * 0.28f).coerceIn(7.5f, 13f) }
                            val valP = Paint(accentPaint).apply { textAlign = Paint.Align.LEFT; textSize = (rowH * 0.40f).coerceIn(10f, 19f) }
                            canvas.drawText(code, rect.left + unit * 0.05f, rect.top + lblP.textSize * 1.2f, lblP)
                            SharedTextHelper.drawFittedText(canvas, t, rect.left + unit * 0.05f, rect.bottom - rect.height() * 0.18f, rect.width() - unit * 0.09f, valP)
                        }
                    }
                } else {
                    val count = if (tier.isCompactWidth) 2 else cities.size.coerceAtMost(4)
                    val colW = (maxW - gap * (count - 1)) / count
                    val pillH = (h - gridTop - pad * 0.6f).coerceIn(22f, unit * 0.32f)
                    val topY = (h - pad * 0.6f - pillH).coerceAtLeast(gridTop)
                    cities.take(count).forEachIndexed { i, (code, t) ->
                        val rect = RectF(pad + i * (colW + gap), topY, pad + i * (colW + gap) + colW, topY + pillH)
                        SharedIconDrawer.drawGlassSubCard(canvas, rect, unit * 0.05f, tokens, if (i == 0) tokens.glowTint else null)
                        if (!isNativeTick) {
                            val lblP = Paint(subPaint).apply { textAlign = Paint.Align.CENTER; textSize = (pillH * 0.28f).coerceIn(7f, 12f) }
                            val valP = Paint(accentPaint).apply { textAlign = Paint.Align.CENTER; textSize = (pillH * 0.36f).coerceIn(9f, 16f) }
                            canvas.drawText(code, rect.centerX(), rect.top + pillH * 0.40f, lblP)
                            SharedTextHelper.drawFittedText(canvas, t, rect.centerX(), rect.bottom - pillH * 0.18f, rect.width() - 6f, valP)
                        }
                    }
                }
            }

            else -> {
                // clock_minimal_digital, clock_liquid, clock_neon, clock_date_time, clock_editorial, clock_minimal_calendar
                if (widget.id == "clock_neon") {
                    val neonRail = RectF(pad, contentTop + 2f, pad + (unit * 0.025f).coerceIn(2f, 5f), h - pad)
                    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint }
                    canvas.drawRoundRect(neonRail, 3f, 3f, glowPaint)
                }
                if (widget.id == "clock_minimal_calendar" && !tier.isCompactHeight) {
                    val badgeBox = RectF(w - pad - unit * 0.24f, contentTop + unit * 0.02f, w - pad, contentTop + unit * 0.26f)
                    SharedIconDrawer.drawGlassSubCard(canvas, badgeBox, unit * 0.06f, tokens, tokens.secondaryTint, true)
                    val dayP = Paint(accentPaint).apply { textAlign = Paint.Align.CENTER; textSize = badgeBox.height() * 0.46f }
                    canvas.drawText(sys.calendar.dayOfMonth.toString(), badgeBox.centerX(), badgeBox.centerY() + dayP.textSize * 0.34f, dayP)
                }
                if (!isNativeTick) {
                    val timeSize = (unit * (if (tier.isCompactHeight) 0.28f else 0.24f) * tokens.textScale).coerceIn(16f, 48f)
                    titlePaint.textSize = timeSize
                    val timeY = (contentTop + (h - contentTop) * 0.48f).coerceIn(contentTop + timeSize, h - pad)
                    val timeLabel = when (widget.id) {
                        "clock_neon" -> "${c.localTime}:${c.localSeconds}"
                        else -> "${c.localTime} ${c.amPm}".trim()
                    }
                    val textLeft = if (widget.id == "clock_neon") pad + unit * 0.06f else pad
                    val textW = (w - pad - textLeft).coerceAtLeast(24f)
                    val tx = when (tokens.alignment) {
                        ContentAlignmentOption.START -> textLeft
                        ContentAlignmentOption.CENTER -> textLeft + textW * 0.5f
                        ContentAlignmentOption.END -> w - pad
                    }
                    SharedTextHelper.drawFittedText(canvas, timeLabel, tx, timeY, textW, titlePaint)
                    if (customization.showSubtitle) {
                        subPaint.textSize = (unit * 0.072f * tokens.textScale).coerceIn(8f, 16f)
                        val subLabel = if (widget.id == "clock_editorial") "${c.localDate}  •  Edition" else c.localDate
                        SharedTextHelper.drawFittedText(canvas, subLabel, tx, (timeY + subPaint.textSize * 1.6f).coerceAtMost(h - pad * 0.5f), textW, subPaint)
                    }
                }
            }
        }
    }

    fun drawWeather(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sys: RealSystemDataState,
        tokens: WidgetVisualTokens,
        tier: WidgetLayoutTier
    ) {
        val wx = sys.weather
        val tempStr = if (wx.temperatureC != null) "${wx.tempCelsius.roundToInt()}°" else "--°"
        val badgeText = when (widget.id) {
            "weather_uv_index", "weather_uv_aqi" -> "UV ${wx.uvIndex?.roundToInt() ?: "--"}"
            "weather_air_quality" -> "AQI ${wx.aqiUs ?: "--"}"
            "weather_sun_cycle" -> "SOLAR"
            else -> wx.cityName.take(12).uppercase()
        }
        val contentTop = SharedIconDrawer.drawHeaderAndBadge(
            canvas, w, pad, unit, widget.title, badgeText, customization, tokens, tier.isCompactHeight
        )
        val glyph = when {
            wx.weatherCode >= 95 -> SharedGlyph.STORM
            wx.weatherCode >= 51 -> SharedGlyph.RAIN
            wx.weatherCode in 1..48 -> SharedGlyph.CLOUD
            else -> SharedGlyph.SUN
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.fgPrimary
            typeface = tokens.boldTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.fgMuted
            typeface = tokens.regularTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.glowTint
            typeface = tokens.boldTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }
        val maxW = (w - pad * 2f).coerceAtLeast(24f)
        val ax = tokens.alignedX(pad, w - pad)

        when (widget.id) {
            "weather_hourly" -> {
                titlePaint.textSize = (unit * 0.115f * tokens.textScale).coerceIn(10f, 24f)
                val headY = contentTop + titlePaint.textSize
                SharedTextHelper.drawFittedText(canvas, "${wx.cityName}  $tempStr", ax, headY, maxW * 0.78f, titlePaint)
                SharedIconDrawer.drawGlyph(canvas, glyph, w - pad - unit * 0.08f, headY - titlePaint.textSize * 0.35f, unit * 0.08f, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)

                val hours = wx.hourly.take(if (tier.isCompactWidth) 4 else 5)
                val rowTop = headY + unit * 0.07f
                val cardH = (h - rowTop - pad * 0.7f).coerceAtLeast(24f)
                if (hours.isNotEmpty()) {
                    // Subtle temperature bezier curve behind hourly pills
                    val minT = hours.minOf { it.tempC }.toFloat()
                    val maxT = hours.maxOf { it.tempC }.toFloat().coerceAtLeast(minT + 1f)
                    val curvePath = Path()
                    val gap = unit * 0.028f
                    val colW = (maxW - gap * (hours.size - 1)) / hours.size
                    hours.forEachIndexed { idx, slot ->
                        val rect = RectF(pad + idx * (colW + gap), rowTop, pad + idx * (colW + gap) + colW, rowTop + cardH)
                        SharedIconDrawer.drawGlassSubCard(canvas, rect, unit * 0.055f, tokens, if (idx == 0) tokens.glowTint else null, idx == 0)
                        val normY = 1f - ((slot.tempC - minT) / (maxT - minT))
                        val cy = rect.top + rect.height() * (0.28f + normY * 0.40f)
                        if (idx == 0) curvePath.moveTo(rect.centerX(), cy) else curvePath.lineTo(rect.centerX(), cy)

                        val lblP = Paint(subPaint).apply { textAlign = Paint.Align.CENTER; textSize = (cardH * 0.22f).coerceIn(7.5f, 13f) }
                        val tmpP = Paint(accentPaint).apply { textAlign = Paint.Align.CENTER; textSize = (cardH * 0.32f).coerceIn(9.5f, 17f) }
                        canvas.drawText(slot.hourLabel, rect.centerX(), rect.top + lblP.textSize * 1.25f, lblP)
                        canvas.drawText("${slot.tempC}°", rect.centerX(), rect.bottom - rect.height() * 0.16f, tmpP)
                    }
                    val curvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE; strokeWidth = 1.8f; color = WidgetVisualTokens.withAlpha(tokens.glowTint, 120)
                    }
                    canvas.drawPath(curvePath, curvePaint)
                } else {
                    subPaint.textSize = (unit * 0.08f * tokens.textScale).coerceIn(9f, 16f)
                    SharedTextHelper.drawFittedText(canvas, "Tap to refresh hourly forecast", ax, rowTop + cardH * 0.5f, maxW, subPaint)
                }
            }

            "weather_weekly" -> {
                titlePaint.textSize = (unit * 0.11f * tokens.textScale).coerceIn(10f, 22f)
                val headY = contentTop + titlePaint.textSize
                SharedTextHelper.drawFittedText(canvas, "${wx.cityName} • $tempStr", ax, headY, maxW * 0.8f, titlePaint)
                val days = wx.weekly.take(if (tier == WidgetLayoutTier.LARGE_4x4) 6 else 4)
                val startY = headY + unit * 0.07f
                val step = ((h - startY - pad * 0.5f) / days.size.coerceAtLeast(1)).coerceAtLeast(unit * 0.095f)
                val gMin = (days.minOfOrNull { it.lowC } ?: 0).toFloat()
                val gMax = ((days.maxOfOrNull { it.highC } ?: 30).toFloat()).coerceAtLeast(gMin + 1f)
                days.forEachIndexed { idx, d ->
                    val rowY = startY + idx * step + step * 0.5f
                    val dayP = Paint(subPaint).apply { textAlign = Paint.Align.LEFT; textSize = (step * 0.44f).coerceIn(8f, 14f) }
                    val valP = Paint(accentPaint).apply { textAlign = Paint.Align.RIGHT; textSize = (step * 0.44f).coerceIn(8f, 14f) }
                    canvas.drawText(d.dayLabel.take(3), pad, rowY + dayP.textSize * 0.32f, dayP)
                    val barLeft = pad + maxW * 0.25f
                    val barRight = w - pad - maxW * 0.26f
                    val barRect = RectF(barLeft, rowY - 3.5f, barRight, rowY + 3.5f)
                    canvas.drawRoundRect(barRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.pillSurface })
                    val f1 = ((d.lowC - gMin) / (gMax - gMin)).coerceIn(0f, 0.9f)
                    val f2 = ((d.highC - gMin) / (gMax - gMin)).coerceIn(f1 + 0.08f, 1f)
                    val capRect = RectF(barLeft + barRect.width() * f1, barRect.top, barLeft + barRect.width() * f2, barRect.bottom)
                    canvas.drawRoundRect(capRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint })
                    canvas.drawText("${d.lowC}°/${d.highC}°", w - pad, rowY + valP.textSize * 0.32f, valP)
                }
            }

            "weather_sun_cycle" -> {
                val arcCenterX = w * 0.5f
                val arcRadius = minOf(maxW * 0.40f, (h - contentTop) * 0.56f).coerceAtLeast(18f)
                val arcBaseY = (h - pad * 1.45f).coerceAtLeast(contentTop + arcRadius + 6f)
                val oval = RectF(arcCenterX - arcRadius, arcBaseY - arcRadius, arcCenterX + arcRadius, arcBaseY + arcRadius)
                val horizonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.pillBorder; strokeWidth = 1.4f }
                canvas.drawLine(pad, arcBaseY, w - pad, arcBaseY, horizonPaint)
                val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = tokens.pillSurface }
                val sunHaloP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 6.5f; color = WidgetVisualTokens.withAlpha(tokens.glowTint, 65); strokeCap = Paint.Cap.ROUND }
                val sunArcP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3.2f; color = tokens.glowTint; strokeCap = Paint.Cap.ROUND }
                canvas.drawArc(oval, 180f, 180f, false, trackP)
                canvas.drawArc(oval, 180f, 118f, false, sunHaloP)
                canvas.drawArc(oval, 180f, 118f, false, sunArcP)
                val sunAngle = Math.toRadians((180f + 118f).toDouble())
                val sx = arcCenterX + cos(sunAngle).toFloat() * arcRadius
                val sy = arcBaseY + sin(sunAngle).toFloat() * arcRadius
                canvas.drawCircle(sx, sy, unit * 0.072f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 72) })
                canvas.drawCircle(sx, sy, unit * 0.048f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint })
                canvas.drawCircle(sx, sy, unit * 0.025f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

                val lblSize = (unit * 0.072f * tokens.textScale).coerceIn(8.5f, 15f)
                titlePaint.textSize = lblSize
                titlePaint.textAlign = Paint.Align.LEFT
                accentPaint.textSize = lblSize
                accentPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("☀ ${wx.sunriseTime}", pad, h - pad * 0.35f, titlePaint)
                canvas.drawText("☾ ${wx.sunsetTime}", w - pad, h - pad * 0.35f, accentPaint)
            }

            "weather_uv_aqi", "weather_uv_index", "weather_air_quality" -> {
                val uv = wx.uvIndex ?: 0f
                val aqi = wx.aqiUs ?: 0
                val isAqi = widget.id == "weather_air_quality"
                val ringCx = w - pad - unit * 0.18f
                val ringCy = (contentTop + h) * 0.50f
                val ringR = unit * 0.17f
                val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.25f; color = tokens.pillSurface; strokeCap = Paint.Cap.ROUND }
                val fgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.25f; color = tokens.glowTint; strokeCap = Paint.Cap.ROUND }
                val oval = RectF(ringCx - ringR, ringCy - ringR, ringCx + ringR, ringCy + ringR)
                canvas.drawArc(oval, 135f, 270f, false, trackP)
                val frac = if (isAqi) (aqi / 200f).coerceIn(0.08f, 1f) else (uv / 11f).coerceIn(0.08f, 1f)
                canvas.drawArc(oval, 135f, 270f * frac, false, fgP)

                val textAvail = (ringCx - ringR - pad * 1.3f).coerceAtLeast(maxW * 0.55f)
                val tx = tokens.alignedX(pad, pad + textAvail)
                titlePaint.textSize = (unit * 0.20f * tokens.textScale).coerceIn(13f, 36f)
                val hero = if (isAqi) "AQI ${wx.aqiUs ?: "--"}" else "UV ${uv.roundToInt()}"
                SharedTextHelper.drawFittedText(canvas, hero, tx, contentTop + (h - contentTop) * 0.44f, textAvail, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.084f * tokens.textScale).coerceIn(9f, 17f)
                    val mid = if (widget.id == "weather_uv_aqi") "AQI ${wx.aqiUs ?: "--"} • ${wx.aqiCategory}" else wx.aqiCategory
                    SharedTextHelper.drawFittedText(canvas, mid, tx, contentTop + (h - contentTop) * 0.72f, textAvail, accentPaint)
                }
                if (customization.showSecondaryMetric) {
                    subPaint.textSize = (unit * 0.066f * tokens.textScale).coerceIn(8f, 14f)
                    SharedTextHelper.drawFittedText(canvas, wx.cityName, tx, contentTop + (h - contentTop) * 0.90f, textAvail, subPaint)
                }
            }

            else -> {
                // weather_minimal, weather_detailed, weather_temp_card, weather_animated_cond, weather_conditions
                val iconR = unit * (if (tier.isCompactHeight) 0.14f else 0.155f)
                val iconX = w - pad - iconR
                val iconY = contentTop + (h - contentTop) * (if (tier.isCompactHeight) 0.42f else 0.34f)
                SharedIconDrawer.drawGlyph(canvas, glyph, iconX, iconY, iconR, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)

                val textAvail = (maxW - iconR * 2.2f).coerceAtLeast(maxW * 0.54f)
                val tx = tokens.alignedX(pad, pad + textAvail)
                titlePaint.textSize = (unit * (if (tier.isCompactHeight) 0.26f else 0.24f) * tokens.textScale).coerceIn(16f, 44f)
                val tempY = contentTop + (h - contentTop) * 0.42f
                SharedTextHelper.drawFittedText(canvas, tempStr, tx, tempY, textAvail, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.086f * tokens.textScale).coerceIn(9f, 18f)
                    SharedTextHelper.drawFittedText(canvas, wx.conditionText, tx, contentTop + (h - contentTop) * 0.68f, maxW, accentPaint)
                }
                if (customization.showSecondaryMetric && widget.id != "weather_minimal") {
                    subPaint.textSize = (unit * 0.066f * tokens.textScale).coerceIn(8f, 14.5f)
                    val sec = when (widget.id) {
                        "weather_temp_card" -> "Feels ${wx.feelsLikeCelsius.roundToInt()}° • H ${wx.highTemp.roundToInt()}° L ${wx.lowTemp.roundToInt()}°"
                        "weather_conditions" -> "Wind ${wx.windKmh.roundToInt()} km/h • Hum ${wx.humidityPercent ?: "--"}%"
                        else -> "Feels ${wx.feelsLikeCelsius.roundToInt()}° • Hum ${wx.humidityPercent ?: "--"}% • ${wx.windKmh.roundToInt()} km/h"
                    }
                    SharedTextHelper.drawFittedText(canvas, sec, ax, contentTop + (h - contentTop) * 0.89f, maxW, subPaint)
                }
            }
        }
    }
}
