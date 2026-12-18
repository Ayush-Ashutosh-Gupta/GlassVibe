package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.text.TextPaint
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Twelve independent iOS-style clock layouts. */
object IosClockWidgets {

    private val scratchFill = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val scratchStroke = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        when (widgetId) {
            "clock_minimal_digital" -> drawMinimalDigital(canvas, frame, customization, sysData)
            "clock_large_typo" -> drawLargeTypo(canvas, frame, customization, sysData)
            "clock_analog_glass" -> drawAnalogGlass(canvas, frame, customization, sysData)
            "clock_liquid" -> drawLiquid(canvas, frame, customization, sysData)
            "clock_world" -> drawWorld(canvas, frame, customization, sysData)
            "clock_multi_tz" -> drawMultiTz(canvas, frame, customization, sysData)
            "clock_flip" -> drawFlip(canvas, frame, customization, sysData)
            "clock_neon" -> drawNeon(canvas, frame, customization, sysData)
            "clock_date_time" -> drawDateTime(canvas, frame, customization, sysData)
            "clock_countdown" -> drawCountdown(canvas, frame, customization, sysData)
            "clock_editorial" -> drawEditorial(canvas, frame, customization, sysData)
            "clock_minimal_calendar" -> drawMinimalCalendar(canvas, frame, customization, sysData)
        }
    }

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

    // 1. PILL — huge time left, weekday + date stack right.
    private fun drawMinimalDigital(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        val timePaint = tp(f, f.ch * 0.62f, tokens.fgPrimary, true, max = 64f, min = 18f)
        IosKit.text(
            canvas, r.hhmm, f.left, f.cy + timePaint.textSize * 0.34f, f.cw * 0.62f, timePaint
        )
        val rightW = f.cw * 0.34f
        if (c.showHeader) {
            IosKit.text(
                canvas, r.dayLabel.uppercase(), f.right, f.top + f.ch * 0.28f, rightW,
                tp(f, f.ch * 0.155f, tokens.glowTint, true, Paint.Align.RIGHT, 0.14f)
            )
        }
        IosKit.text(
            canvas, r.dateLabel, f.right, f.top + f.ch * 0.55f, rightW,
            tp(f, f.ch * 0.145f, tokens.fgSecondary, false, Paint.Align.RIGHT)
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, "${r.amPm}  ${r.second.toString().padStart(2, '0')}s",
                f.right, f.top + f.ch * 0.80f, rightW,
                tp(f, f.ch * 0.115f, tokens.fgMuted, false, Paint.Align.RIGHT)
            )
        }
    }

    // 2. SMALL — billboard typography, weekday top, giant time, date foot.
    private fun drawLargeTypo(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        if (c.showHeader) {
            IosKit.text(
                canvas, r.dayLabel.uppercase(), f.left, f.top + f.ch * 0.11f, f.cw * 0.60f,
                tp(f, f.ch * 0.10f, tokens.fgMuted, true, Paint.Align.LEFT, 0.16f)
            )
        }
        IosKit.text(
            canvas, r.amPm, f.right, f.top + f.ch * 0.11f, f.cw * 0.30f,
            tp(f, f.ch * 0.095f, tokens.glowTint, true, Paint.Align.RIGHT, 0.10f)
        )
        val timePaint = tp(f, f.cw * 0.34f, tokens.fgPrimary, true, Paint.Align.CENTER, -0.02f, min = 28f, max = 92f)
        IosKit.glowDisc(canvas, f.cx, f.cy, f.cw * 0.58f, tokens.glowTint, 0.16f)
        IosKit.text(
            canvas, r.hhmm, f.cx, f.cy + timePaint.textSize * 0.30f, f.cw * 0.98f, timePaint
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, r.dateLabel, f.cx, f.bottom - f.ch * 0.03f, f.cw,
                tp(f, f.ch * 0.09f, tokens.fgSecondary, false, Paint.Align.CENTER)
            )
        }
    }

    // 3. SMALL — round glass dial with smooth sweep second hand.
    private fun drawAnalogGlass(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        val dialR = min(f.cw, f.ch) * 0.48f
        val cx = f.cx
        val cy = f.cy
        if (dialR < 8f) return

        // Dial glass disc
        val base = tokens.cardInnerSurface
        val topTone = WidgetVisualTokens.blendColors(base, Color.WHITE, if (tokens.isDark) 0.18f else 0.5f)
        val discPaint = scratchFill.get()!!
        discPaint.reset()
        discPaint.isAntiAlias = true
        discPaint.style = Paint.Style.FILL
        discPaint.shader = RadialGradient(
            cx - dialR * 0.32f, cy - dialR * 0.38f, dialR * 1.65f,
            topTone, base, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, dialR, discPaint)
        discPaint.reset()
        val rimPaint = scratchStroke.get()!!
        rimPaint.reset()
        rimPaint.isAntiAlias = true
        rimPaint.style = Paint.Style.STROKE
        rimPaint.strokeWidth = (dialR * 0.022f).coerceAtLeast(1f)
        rimPaint.color = WidgetVisualTokens.withAlpha(
            if (tokens.isDark) tokens.glowTint else tokens.fgPrimary,
            if (tokens.isDark) 110 else 60
        )
        canvas.drawCircle(cx, cy, dialR * 0.985f, rimPaint)
        IosKit.glowDisc(canvas, cx - dialR * 0.28f, cy - dialR * 0.34f, dialR * 0.62f, Color.WHITE, 0.10f)

        // Minute ticks (60) and hour ticks (12)
        val tickDim = WidgetVisualTokens.withAlpha(tokens.fgSecondary, 110)
        for (i in 0 until 60) {
            val isHour = i % 5 == 0
            val rad = Math.toRadians(i * 6.0)
            val inner = dialR * (if (isHour) 0.82f else 0.895f)
            val outer = dialR * 0.95f
            val sx = cx + sin(rad).toFloat() * inner
            val sy = cy - cos(rad).toFloat() * inner
            val ex = cx + sin(rad).toFloat() * outer
            val ey = cy - cos(rad).toFloat() * outer
            IosKit.line(
                canvas, sx, sy, ex, ey,
                if (isHour) tokens.fgPrimary else tickDim,
                dialR * (if (isHour) 0.038f else 0.014f)
            )
        }

        // Cardinal numerals 12, 3, 6, 9
        val numeralPaint = tp(f, dialR * 0.19f, tokens.fgPrimary, true, Paint.Align.CENTER)
        val numR = dialR * 0.66f
        val numerals = listOf("12" to 0.0, "3" to 90.0, "6" to 180.0, "9" to 270.0)
        for ((text, deg) in numerals) {
            val rad = Math.toRadians(deg)
            val nx = cx + sin(rad).toFloat() * numR
            val ny = cy - cos(rad).toFloat() * numR + numeralPaint.textSize * 0.35f
            canvas.drawText(text, nx, ny, numeralPaint)
        }

        fun hand(angleDeg: Float, length: Float, tail: Float, width: Float, color: Int) {
            val rad = Math.toRadians(angleDeg.toDouble())
            val dx = sin(rad).toFloat()
            val dy = -cos(rad).toFloat()
            IosKit.line(
                canvas,
                cx - dx * tail, cy - dy * tail,
                cx + dx * length, cy + dy * length,
                color, width
            )
        }
        hand(r.hourAngle, dialR * 0.46f, dialR * 0.07f, dialR * 0.078f, tokens.fgPrimary)
        hand(r.minuteAngle, dialR * 0.68f, dialR * 0.09f, dialR * 0.050f, tokens.fgPrimary)
        hand(r.secondAngle, dialR * 0.78f, dialR * 0.16f, dialR * 0.022f, tokens.glowTint)
        val hub = scratchFill.get()!!
        hub.reset()
        hub.isAntiAlias = true
        hub.color = tokens.fgPrimary
        canvas.drawCircle(cx, cy, dialR * 0.060f, hub)
        hub.color = tokens.glowTint
        canvas.drawCircle(cx, cy, dialR * 0.030f, hub)

        if (c.showHeader) {
            IosKit.text(
                canvas, r.dayLabel.take(3).uppercase(), cx, f.top + f.ch * 0.065f, f.cw * 0.4f,
                tp(f, f.ch * 0.065f, tokens.fgMuted, true, Paint.Align.CENTER, 0.16f)
            )
        }
    }

    // 4. MEDIUM — time hero left, liquid second ring right.
    private fun drawLiquid(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        val ringR = f.ch * 0.38f
        val ringCx = f.right - ringR - f.ch * 0.04f
        val ringCy = f.cy
        val textRight = ringCx - ringR - f.unit * 0.07f
        val textW = (textRight - f.left).coerceAtLeast(10f)

        if (c.showHeader) {
            IosKit.text(
                canvas, r.dayLabel.uppercase(), f.left, f.top + f.ch * 0.10f, textW * 0.9f,
                tp(f, f.ch * 0.085f, tokens.glowTint, true, Paint.Align.LEFT, 0.16f)
            )
        }
        val timePaint = tp(f, f.ch * 0.46f, tokens.fgPrimary, true, min = 18f, max = 72f)
        IosKit.text(
            canvas, r.hhmm, f.left, f.cy + timePaint.textSize * 0.10f, textW, timePaint
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, r.dateLabel, f.left, f.cy + f.ch * 0.28f, textW,
                tp(f, f.ch * 0.105f, tokens.fgSecondary, false)
            )
        }

        // Liquid ring: track + second progress + soft glow
        IosKit.glowDisc(canvas, ringCx, ringCy, ringR * 1.35f, tokens.glowTint, 0.22f)
        val ringW = ringR * 0.14f
        IosKit.arc(canvas, ringCx, ringCy, ringR, -90f, 359.6f, ringW, WidgetVisualTokens.withAlpha(tokens.fgMuted, 55))
        val sweep = (r.secondAngle).coerceIn(0f, 359.6f)
        if (sweep > 0.5f) {
            IosKit.arc(canvas, ringCx, ringCy, ringR, -90f, sweep, ringW, tokens.glowTint)
        }
        val secPaint = tp(f, ringR * 0.72f, tokens.fgPrimary, true, Paint.Align.CENTER)
        IosKit.text(
            canvas, r.second.toString().padStart(2, '0'), ringCx,
            ringCy + secPaint.textSize * 0.30f, ringR * 1.2f, secPaint
        )
        IosKit.text(
            canvas, "SEC", ringCx, ringCy + ringR * 0.62f, ringR * 0.9f,
            tp(f, ringR * 0.20f, tokens.fgMuted, true, Paint.Align.CENTER, 0.16f)
        )
    }

    // 5. MEDIUM — local time hero + three world clocks.
    private fun drawWorld(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        val leftW = f.cw * 0.40f
        if (c.showHeader) {
            IosKit.text(
                canvas, "LOCAL", f.left, f.top + f.ch * 0.10f, leftW,
                tp(f, f.ch * 0.085f, tokens.glowTint, true, Paint.Align.LEFT, 0.18f)
            )
        }
        val timePaint = tp(f, f.ch * 0.38f, tokens.fgPrimary, true, min = 18f, max = 62f)
        IosKit.text(
            canvas, r.hhmm, f.left, f.cy + timePaint.textSize * 0.16f, leftW, timePaint
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, r.dayLabel, f.left, f.cy + timePaint.textSize * 0.16f + f.ch * 0.14f, leftW,
                tp(f, f.ch * 0.095f, tokens.fgSecondary, false)
            )
        }

        val divX = f.left + leftW + f.cw * 0.035f
        IosKit.line(
            canvas, divX, f.top + f.ch * 0.06f, divX, f.bottom - f.ch * 0.06f,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 55), 1f
        )
        val rows = listOf(
            "Tokyo" to sys.clock.tokyoTime,
            "London" to sys.clock.londonTime,
            "New York" to sys.clock.newYorkTime
        )
        val x0 = divX + f.cw * 0.045f
        val rowW = (f.right - x0).coerceAtLeast(10f)
        val rowH = f.ch / rows.size
        val cityPaint = tp(f, f.ch * 0.095f, tokens.fgMuted, true, Paint.Align.LEFT, 0.10f)
        val timePaintRow = tp(f, f.ch * 0.175f, tokens.fgPrimary, true, Paint.Align.RIGHT)
        rows.forEachIndexed { i, (city, time) ->
            val centerY = f.top + rowH * i + rowH * 0.5f
            IosKit.text(canvas, city.uppercase(), x0, centerY + cityPaint.textSize * 0.34f, rowW * 0.5f, cityPaint)
            IosKit.text(canvas, time, f.right, centerY + timePaintRow.textSize * 0.34f, rowW * 0.48f, timePaintRow)
            if (i < rows.lastIndex) {
                val y = f.top + rowH * (i + 1)
                IosKit.line(
                    canvas, x0, y, f.right, y,
                    WidgetVisualTokens.withAlpha(tokens.fgMuted, 36), 1f
                )
            }
        }
    }

    // 6. LARGE — local hero header + four world rows with day markers.
    private fun drawMultiTz(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        val heroPaint = tp(f, f.ch * 0.20f, tokens.fgPrimary, true, min = 22f, max = 56f)
        IosKit.text(
            canvas, r.hhmm, f.left, f.top + heroPaint.textSize * 0.86f, f.cw * 0.60f, heroPaint
        )
        if (c.showHeader) {
            IosKit.text(
                canvas, "LOCAL", f.right, f.top + f.ch * 0.045f, f.cw * 0.30f,
                tp(f, f.ch * 0.058f, tokens.fgSecondary, true, Paint.Align.RIGHT, 0.18f)
            )
        }
        if (c.showSubtitle) {
            IosKit.text(
                canvas, r.dateLabel, f.right, f.top + f.ch * 0.13f, f.cw * 0.40f,
                tp(f, f.ch * 0.060f, tokens.fgSecondary, false, Paint.Align.RIGHT)
            )
        }
        val divY = f.top + heroPaint.textSize * 0.86f + f.ch * 0.055f
        IosKit.line(
            canvas, f.left, divY, f.right, divY,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 60), 1.2f
        )

        val rows = listOf(
            "Tokyo" to sys.clock.tokyoTime,
            "London" to sys.clock.londonTime,
            "New York" to sys.clock.newYorkTime,
            "San Francisco" to sys.clock.sfTime
        )
        val rowsTop = divY + f.ch * 0.04f
        val rowH = ((f.bottom - rowsTop) / rows.size).coerceAtLeast(10f)
        val cityPaint = tp(f, f.ch * 0.056f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.06f)
        val timePaint = tp(f, f.ch * 0.125f, tokens.fgPrimary, true, Paint.Align.RIGHT, max = 32f)
        val dotR = (f.ch * 0.017f).coerceAtLeast(2f)
        val dot = scratchFill.get()!!
        val cityColW = (f.cw * 0.565f - dotR * 2.8f).coerceAtLeast(10f)
        rows.forEachIndexed { i, (city, time) ->
            val centerY = rowsTop + rowH * i + rowH * 0.5f
            dot.reset()
            dot.isAntiAlias = true
            dot.color = WidgetVisualTokens.withAlpha(tokens.glowTint, if (i == 0) 255 else 140)
            canvas.drawCircle(f.left + dotR, centerY, dotR, dot)
            IosKit.text(
                canvas, city.uppercase(), f.left + dotR * 2.8f,
                centerY + cityPaint.textSize * 0.34f, cityColW, cityPaint
            )
            IosKit.text(
                canvas, time, f.right, centerY + timePaint.textSize * 0.34f, f.cw * 0.42f, timePaint
            )
            if (i < rows.lastIndex) {
                val y = rowsTop + rowH * (i + 1)
                IosKit.line(
                    canvas, f.left + dotR * 2.8f, y, f.right, y,
                    WidgetVisualTokens.withAlpha(tokens.fgMuted, 32), 1f
                )
            }
        }
    }

    // 7. MEDIUM — split-flap style glass cards for hours and minutes.
    private fun drawFlip(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        val gap = f.cw * 0.10f
        val cardW = ((f.cw - gap) / 2f).coerceAtLeast(10f)
        val cardH = (f.ch * 0.60f).coerceAtLeast(10f)
        val top = f.top + f.ch * 0.015f
        val leftCard = RectF(f.left, top, f.left + cardW, top + cardH)
        val rightCard = RectF(f.right - cardW, top, f.right, top + cardH)
        val radius = cardH * 0.24f
        IosKit.panel(canvas, leftCard, tokens, radius)
        IosKit.panel(canvas, rightCard, tokens, radius)
        IosKit.glowDisc(canvas, leftCard.centerX(), leftCard.top + cardH * 0.18f, cardW * 0.5f, Color.WHITE, 0.12f)
        IosKit.glowDisc(canvas, rightCard.centerX(), rightCard.top + cardH * 0.18f, cardW * 0.5f, Color.WHITE, 0.12f)

        val numPaint = tp(f, cardH * 0.58f, tokens.fgPrimary, true, Paint.Align.CENTER, -0.02f, min = 22f, max = 90f)
        val baseline = leftCard.centerY() + numPaint.textSize * 0.34f
        val parts = r.hhmm.split(":")
        IosKit.text(canvas, parts.getOrElse(0) { "00" }, leftCard.centerX(), baseline, cardW * 0.86f, numPaint)
        IosKit.text(canvas, parts.getOrElse(1) { "00" }, rightCard.centerX(), baseline, cardW * 0.86f, numPaint)

        val dotR = (cardH * 0.048f).coerceAtLeast(2f)
        val dotPaint = scratchFill.get()!!
        dotPaint.reset()
        dotPaint.isAntiAlias = true
        dotPaint.color = tokens.glowTint
        canvas.drawCircle(f.cx, leftCard.centerY() - dotR * 1.7f, dotR, dotPaint)
        canvas.drawCircle(f.cx, leftCard.centerY() + dotR * 1.7f, dotR, dotPaint)

        val footBaseline = f.bottom - f.ch * 0.03f
        if (c.showSubtitle) {
            IosKit.text(
                canvas, r.dateLabel, f.left, footBaseline, f.cw * 0.54f,
                tp(f, f.ch * 0.10f, tokens.fgSecondary, false, max = 20f)
            )
        }
        IosKit.text(
            canvas, "${r.amPm}  ${r.second.toString().padStart(2, '0')}s",
            f.right, footBaseline, f.cw * 0.42f,
            tp(f, f.ch * 0.095f, tokens.glowTint, true, Paint.Align.RIGHT, 0.02f, max = 22f)
        )
    }

    // 8. MEDIUM — luminous neon hour with glow halo and second readout.
    private fun drawNeon(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        if (c.showHeader) {
            IosKit.text(
                canvas, r.dayLabel.uppercase(), f.left, f.top + f.ch * 0.09f, f.cw * 0.55f,
                tp(f, f.ch * 0.085f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.18f)
            )
        }
        val timeW = f.cw * 0.66f
        IosKit.glowDisc(canvas, f.left + timeW * 0.5f, f.cy, f.ch * 0.62f, tokens.glowTint, 0.30f)
        val warm = WidgetVisualTokens.blendColors(tokens.fgPrimary, tokens.glowTint, 0.22f)
        val timePaint = tp(f, f.ch * 0.52f, warm, true, min = 20f, max = 74f).apply {
            setShadowLayer((textSize * 0.12f).coerceAtLeast(2f), 0f, 0f, tokens.glowTint)
        }
        IosKit.text(canvas, r.hhmm, f.left, f.cy + timePaint.textSize * 0.32f, timeW, timePaint)

        val lineY = f.cy + timePaint.textSize * 0.32f + f.ch * 0.10f
        IosKit.line(canvas, f.left, lineY, f.left + timeW * 0.72f, lineY, tokens.glowTint, (f.ch * 0.016f).coerceAtLeast(1.5f))

        val secPaint = tp(f, f.ch * 0.26f, tokens.fgPrimary, true, Paint.Align.RIGHT, min = 16f, max = 50f).apply {
            setShadowLayer((textSize * 0.12f).coerceAtLeast(2f), 0f, 0f, tokens.glowTint)
        }
        IosKit.text(
            canvas, r.second.toString().padStart(2, '0'), f.right, f.top + f.ch * 0.36f, f.cw * 0.34f, secPaint
        )
        IosKit.text(
            canvas, "SEC", f.right, f.top + f.ch * 0.50f, f.cw * 0.34f,
            tp(f, f.ch * 0.072f, tokens.fgSecondary, true, Paint.Align.RIGHT, 0.18f)
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, r.dateLabel, f.right, f.bottom - f.ch * 0.02f, f.cw * 0.56f,
                tp(f, f.ch * 0.085f, tokens.fgSecondary, false, Paint.Align.RIGHT)
            )
        }
    }

    // 9. WIDE — horizontal date + time strip with divider.
    private fun drawDateTime(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        val timePaint = tp(f, f.ch * 0.72f, tokens.fgPrimary, true, min = 16f, max = 64f)
        IosKit.text(
            canvas, r.hhmm, f.left, f.cy + timePaint.textSize * 0.24f, f.cw * 0.40f, timePaint
        )

        val divX = f.left + f.cw * 0.44f
        IosKit.line(
            canvas, divX, f.top + f.ch * 0.12f, divX, f.bottom - f.ch * 0.12f,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 55), 1.2f
        )
        val x0 = divX + f.cw * 0.05f
        val colW = (f.right - x0).coerceAtLeast(10f)
        if (c.showHeader) {
            IosKit.text(
                canvas, r.dayLabel.uppercase(), x0, f.top + f.ch * 0.32f, colW * 0.62f,
                tp(f, f.ch * 0.16f, tokens.glowTint, true, Paint.Align.LEFT, 0.14f)
            )
        }
        if (c.showSubtitle) {
            IosKit.text(
                canvas, r.dateLabel, x0, f.top + f.ch * 0.60f, colW * 0.62f,
                tp(f, f.ch * 0.135f, tokens.fgSecondary, false)
            )
        }
        IosKit.text(
            canvas, "${r.amPm}  ${r.second.toString().padStart(2, '0')}s",
            f.right, f.top + f.ch * 0.60f, colW * 0.30f,
            tp(f, f.ch * 0.115f, tokens.fgMuted, false, Paint.Align.RIGHT)
        )
        IosKit.text(
            canvas, "W${IosKit.isoWeekNumber()}", f.right, f.top + f.ch * 0.28f, colW * 0.30f,
            tp(f, f.ch * 0.115f, tokens.fgSecondary, true, Paint.Align.RIGHT, 0.08f)
        )
    }

    // 10. SMALL — countdown to the saved target date.
    private fun drawCountdown(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val cd = sys.productivity.countdown
        val hasTarget = cd.targetEpochMs > 0L
        val days = cd.daysRemaining()

        if (c.showHeader) {
            val title = cd.title.trim().ifEmpty { "Countdown" }
            IosKit.text(
                canvas, title.uppercase(), f.cx, f.top + f.ch * 0.10f, f.cw,
                tp(f, f.ch * 0.088f, tokens.glowTint, true, Paint.Align.CENTER, 0.14f)
            )
        }
        val value = if (hasTarget) days.toString() else "—"
        val bigPaint = tp(
            f, f.cw * 0.44f, if (hasTarget) tokens.fgPrimary else tokens.fgMuted,
            true, Paint.Align.CENTER, -0.02f, min = 28f, max = 106f
        )
        if (hasTarget) IosKit.glowDisc(canvas, f.cx, f.cy, f.cw * 0.42f, tokens.glowTint, 0.20f)
        val baseline = f.cy + bigPaint.textSize * 0.30f
        IosKit.text(canvas, value, f.cx, baseline, f.cw, bigPaint)
        val unitText = if (hasTarget) (if (days == 1) "DAY" else "DAYS") else "NO TARGET DATE"
        IosKit.text(
            canvas, unitText, f.cx, baseline + f.ch * 0.125f, f.cw * 0.9f,
            tp(f, f.ch * 0.075f, tokens.fgMuted, true, Paint.Align.CENTER, 0.18f)
        )
        if (c.showSubtitle) {
            val foot = if (hasTarget) {
                java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
                    .format(java.util.Date(cd.targetEpochMs))
            } else "Tap to set a date"
            IosKit.text(
                canvas, foot, f.cx, f.bottom - f.ch * 0.015f, f.cw * 0.9f,
                tp(f, f.ch * 0.08f, tokens.fgSecondary, false, Paint.Align.CENTER)
            )
        }
    }

    // 11. MEDIUM — magazine-style split: day folio left, month + time right.
    private fun drawEditorial(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        val model = IosKit.monthModel(sys.calendar)
        val leftW = f.cw * 0.28f
        val bigSize = min(f.ch * 0.68f, leftW / 1.15f)
        val bigPaint = tp(f, bigSize, tokens.fgPrimary, true, Paint.Align.LEFT, -0.04f, min = 24f, max = 120f)
        IosKit.text(
            canvas, model.today.toString().padStart(2, '0'), f.left, f.top + bigPaint.textSize * 0.78f, leftW, bigPaint
        )

        val divX = f.left + leftW + f.cw * 0.05f
        IosKit.line(
            canvas, divX, f.top + f.ch * 0.04f, divX, f.bottom - f.ch * 0.04f,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 60), 1.2f
        )
        val x0 = divX + f.cw * 0.05f
        val colW = (f.right - x0).coerceAtLeast(10f)
        val monthLine = "${model.monthTitle} ${model.year}".uppercase()
        IosKit.text(
            canvas, monthLine, x0, f.top + f.ch * 0.12f, colW,
            tp(f, f.ch * 0.085f, tokens.glowTint, true, Paint.Align.LEFT, 0.16f)
        )
        val timePaint = tp(f, f.ch * 0.34f, tokens.fgPrimary, true, min = 18f, max = 60f)
        IosKit.text(
            canvas, r.hhmm, x0, f.top + f.ch * 0.54f + timePaint.textSize * 0.28f, colW, timePaint
        )
        if (c.showSubtitle) {
            val sub = sys.calendar.fullDateStr.trim().ifEmpty {
                "${model.weekdayLabel.take(3).lowercase().replaceFirstChar { it.uppercase() }} ${model.today}"
            }
            IosKit.text(
                canvas, sub, x0, f.bottom - f.ch * 0.03f, colW,
                tp(f, f.ch * 0.09f, tokens.fgSecondary, false)
            )
        }
    }

    // 12. PILL — time left, compact date tile right.
    private fun drawMinimalCalendar(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val r = IosKit.readClock(sys.clock)
        val model = IosKit.monthModel(sys.calendar)
        val timePaint = tp(f, f.ch * 0.68f, tokens.fgPrimary, true, min = 16f, max = 60f)
        IosKit.text(
            canvas, r.hhmm, f.left, f.cy + timePaint.textSize * 0.34f, f.cw * 0.60f, timePaint
        )
        val rightW = f.cw * 0.32f
        val weekday = model.weekdayLabel.trim().take(3).uppercase().ifEmpty { model.monthShort }
        IosKit.text(
            canvas, weekday, f.right, f.top + f.ch * 0.20f, rightW,
            tp(f, f.ch * 0.10f, tokens.fgMuted, true, Paint.Align.RIGHT, 0.14f)
        )
        val dayPaint = tp(f, f.ch * 0.42f, tokens.glowTint, true, Paint.Align.RIGHT, -0.02f, min = 16f, max = 48f)
        IosKit.text(
            canvas, model.today.toString(), f.right, f.top + f.ch * 0.64f, rightW, dayPaint
        )
        IosKit.text(
            canvas, model.monthShort.uppercase(), f.right, f.top + f.ch * 0.84f, rightW,
            tp(f, f.ch * 0.085f, tokens.fgSecondary, true, Paint.Align.RIGHT, 0.18f)
        )
    }
}
