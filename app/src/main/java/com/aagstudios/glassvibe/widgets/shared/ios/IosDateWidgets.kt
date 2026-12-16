package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.text.TextPaint
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import kotlin.math.min

/** Four independent iOS-style date / calendar / countdown layouts. */
object IosDateWidgets {

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        when (widgetId) {
            "cal_month_grid" -> drawMonthGrid(canvas, frame, customization, sysData)
            "cal_daily_agenda" -> drawDailyAgenda(canvas, frame, customization, sysData)
            "cal_upcoming_events" -> drawUpcomingEvents(canvas, frame, customization, sysData)
            "prod_countdown_event" -> drawCountdownEvent(canvas, frame, customization, sysData)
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

    // LARGE — month calendar with today circled in the accent tint.
    private fun drawMonthGrid(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val cal = sys.calendar
        val model = IosKit.monthModel(cal)

        // Header: month title left, year right
        val headerPaint = tp(f, f.ch * 0.078f, tokens.fgPrimary, true, Paint.Align.LEFT, 0.10f, max = 26f)
        IosKit.text(canvas, model.monthTitle.uppercase(), f.left, f.top + headerPaint.textSize * 0.95f, f.cw * 0.66f, headerPaint)
        val yearPaint = tp(f, f.ch * 0.066f, tokens.glowTint, true, Paint.Align.RIGHT, 0.10f, max = 22f)
        IosKit.text(canvas, model.year.toString(), f.right, f.top + yearPaint.textSize * 0.95f, f.cw * 0.28f, yearPaint)

        val headerBottom = f.top + headerPaint.textSize * 0.95f + f.ch * 0.035f
        IosKit.line(
            canvas, f.left, headerBottom, f.right, headerBottom,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 55), 1f
        )

        val colW = f.cw / 7f
        val weekdayPaint = tp(f, f.ch * 0.048f, tokens.fgMuted, true, Paint.Align.CENTER, 0.06f, max = 15f)
        val weekdayBaseline = headerBottom + f.ch * 0.085f
        val labels = IosKit.weekdayLabels()
        for (i in 0 until 7) {
            val cx = f.left + colW * (i + 0.5f)
            val color = if (i == 0 || i == 6) WidgetVisualTokens.withAlpha(tokens.glowTint, 190) else tokens.fgMuted
            val p = tp(f, f.ch * 0.048f, color, true, Paint.Align.CENTER, 0.06f, max = 15f)
            IosKit.text(canvas, labels[i], cx, weekdayBaseline, colW * 0.9f, p)
        }

        val gridTop = weekdayBaseline + f.ch * 0.04f
        val rows = 6
        val rowH = ((f.bottom - gridTop) / rows).coerceAtLeast(6f)
        val dayPaintSize = min(rowH * 0.44f, colW * 0.36f)
        val dayPaint = tp(f, dayPaintSize, tokens.fgSecondary, false, Paint.Align.CENTER, 0f, max = 22f)
        val todayPaint = tp(f, dayPaintSize, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, max = 22f)
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = WidgetVisualTokens.withAlpha(tokens.glowTint, 70)
        }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (rowH * 0.05f).coerceAtLeast(1.2f)
            color = tokens.glowTint
        }
        val radius = (min(colW, rowH) * 0.42f).coerceAtLeast(4f)

        for (day in 1..model.daysInMonth) {
            val index = model.firstDayOffset + (day - 1)
            val row = index / 7
            val col = index % 7
            if (row >= rows) break
            val cx = f.left + colW * (col + 0.5f)
            val cy = gridTop + rowH * (row + 0.5f)
            val isToday = day == model.today
            val p = if (isToday) todayPaint else dayPaint
            if (isToday) {
                canvas.drawCircle(cx, cy, radius, circlePaint)
                canvas.drawCircle(cx, cy, radius, ringPaint)
            }
            IosKit.text(canvas, day.toString(), cx, cy + p.textSize * 0.36f, colW * 0.92f, p)
        }
    }

    // MEDIUM — large day folio left, next event right.
    private fun drawDailyAgenda(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val cal = sys.calendar
        val model = IosKit.monthModel(cal)
        val leftW = f.cw * 0.33f

        if (c.showHeader) {
            val wd = model.weekdayLabel.trim().let { if (it.length > 3) it else it.uppercase() }.take(9).uppercase()
            IosKit.text(
                canvas, wd, f.left, f.top + f.ch * 0.10f, leftW,
                tp(f, f.ch * 0.085f, tokens.glowTint, true, Paint.Align.LEFT, 0.16f)
            )
        }
        val dayPaint = tp(f, f.ch * 0.58f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.03f, min = 24f, max = 100f)
        IosKit.glowDisc(canvas, f.left + leftW * 0.42f, f.top + f.ch * 0.42f, f.ch * 0.44f, tokens.glowTint, 0.16f)
        IosKit.text(
            canvas, model.today.toString(), f.left, f.top + f.ch * 0.62f, leftW, dayPaint
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, "${model.monthShort} ${model.year}", f.left, f.bottom - f.ch * 0.03f, leftW,
                tp(f, f.ch * 0.085f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.10f)
            )
        }

        val divX = f.left + leftW + f.cw * 0.02f
        IosKit.line(
            canvas, divX, f.top + f.ch * 0.04f, divX, f.bottom - f.ch * 0.04f,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 60), 1.2f
        )
        val x0 = divX + f.cw * 0.04f
        val colW = (f.right - x0).coerceAtLeast(10f)

        val event = cal.upcomingEvents.firstOrNull()
        val title = event?.title?.trim()?.takeIf { it.isNotEmpty() }
            ?: cal.title.trim().takeIf { it.isNotEmpty() }
            ?: "No upcoming events"
        val timeText = event?.timeText?.trim()?.takeIf { it.isNotEmpty() }
            ?: cal.timeRange.trim().takeIf { it.isNotEmpty() }
            ?: "Clear schedule"
        val location = event?.location?.trim().orEmpty()

        IosKit.text(
            canvas, "NEXT UP", x0, f.top + f.ch * 0.11f, colW,
            tp(f, f.ch * 0.072f, tokens.glowTint, true, Paint.Align.LEFT, 0.18f)
        )
        val titlePaint = tp(f, f.ch * 0.20f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 12f, max = 34f)
        IosKit.text(canvas, title, x0, f.top + f.ch * 0.42f, colW, titlePaint)
        IosKit.text(
            canvas, timeText, x0, f.top + f.ch * 0.62f, colW * 0.72f,
            tp(f, f.ch * 0.105f, tokens.glowTint, true, Paint.Align.LEFT, 0.04f)
        )
        if (location.isNotEmpty()) {
            IosKit.text(
                canvas, location, x0, f.top + f.ch * 0.77f, colW,
                tp(f, f.ch * 0.085f, tokens.fgSecondary, false, Paint.Align.LEFT)
            )
        }
        if (cal.upcomingEvents.size > 1) {
            IosKit.text(
                canvas, "+${cal.upcomingEvents.size - 1}", f.right, f.top + f.ch * 0.62f, colW * 0.24f,
                tp(f, f.ch * 0.10f, tokens.fgMuted, true, Paint.Align.RIGHT, 0.04f)
            )
        } else if (event?.startsInMinutes != null && event.startsInMinutes in 0..180) {
            val mins = event.startsInMinutes
            val tag = if (mins < 1) "NOW" else "IN ${mins}M"
            IosKit.text(
                canvas, tag, f.right, f.top + f.ch * 0.62f, colW * 0.24f,
                tp(f, f.ch * 0.085f, tokens.fgMuted, true, Paint.Align.RIGHT, 0.08f)
            )
        }
    }

    // SMALL — up to three upcoming events, with a calm empty state.
    private fun drawUpcomingEvents(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val events = sys.calendar.upcomingEvents.take(3)
        if (c.showHeader) {
            IosKit.text(
                canvas, "UPCOMING", f.left, f.top + f.ch * 0.09f, f.cw,
                tp(f, f.ch * 0.075f, tokens.glowTint, true, Paint.Align.LEFT, 0.18f)
            )
        }
        val headerBottom = f.top + f.ch * 0.09f + f.ch * 0.045f
        IosKit.line(
            canvas, f.left, headerBottom, f.right, headerBottom,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 50), 1f
        )

        if (events.isEmpty()) {
            val midY = (headerBottom + f.bottom) / 2f
            IosKit.glowDisc(canvas, f.cx, midY - f.ch * 0.05f, f.cw * 0.36f, tokens.glowTint, 0.18f)
            IosKit.text(
                canvas, "No events", f.cx, midY + f.ch * 0.02f, f.cw * 0.9f,
                tp(f, f.ch * 0.14f, tokens.fgPrimary, true, Paint.Align.CENTER, -0.01f, max = 42f)
            )
            IosKit.text(
                canvas, "Your day is clear", f.cx, midY + f.ch * 0.13f, f.cw * 0.9f,
                tp(f, f.ch * 0.082f, tokens.fgSecondary, false, Paint.Align.CENTER)
            )
            return
        }

        val rowsTop = headerBottom + f.ch * 0.035f
        val rowH = ((f.bottom - rowsTop) / 3f).coerceAtLeast(8f)
        val titlePaint = tp(f, f.ch * 0.095f, tokens.fgPrimary, true, Paint.Align.LEFT, max = 22f)
        val timePaint = tp(f, f.ch * 0.078f, tokens.fgSecondary, false, Paint.Align.LEFT, max = 18f)
        val barW = (f.cw * 0.012f).coerceAtLeast(2f)
        val textX = f.left + barW + f.unit * 0.045f
        val textW = (f.right - textX).coerceAtLeast(10f)
        events.forEachIndexed { i, ev ->
            val top = rowsTop + rowH * i
            val centerY = top + rowH * 0.5f
            // Accent bar for the next event, muted for later ones
            val barColor = if (i == 0) tokens.glowTint else WidgetVisualTokens.withAlpha(tokens.fgMuted, 90)
            val barTop = centerY - rowH * 0.32f
            val barBottom = centerY + rowH * 0.32f
            IosKit.panel(canvas, android.graphics.RectF(f.left, barTop, f.left + barW, barBottom), tokens, barW * 0.5f, accentTint = barColor, strokeWidth = 0f)
            val title = ev.title.trim().ifEmpty { "Untitled event" }
            val time = ev.timeText.trim().ifEmpty { "All day" }
            IosKit.text(canvas, title, textX, centerY - rowH * 0.04f, textW, titlePaint)
            IosKit.text(canvas, time, textX, centerY + rowH * 0.32f, textW, timePaint)
            if (i < events.lastIndex) {
                val y = rowsTop + rowH * (i + 1)
                IosKit.line(
                    canvas, textX, y, f.right, y,
                    WidgetVisualTokens.withAlpha(tokens.fgMuted, 32), 1f
                )
            }
        }
    }

    // WIDE — countdown headline: days left, target date, title.
    private fun drawCountdownEvent(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val cd = sys.productivity.countdown
        val hasTarget = cd.targetEpochMs > 0L
        val days = cd.daysRemaining()
        val title = cd.title.trim().ifEmpty { "Countdown" }

        if (c.showHeader) {
            IosKit.text(
                canvas, title.uppercase(), f.left, f.top + f.ch * 0.18f, f.cw * 0.44f,
                tp(f, f.ch * 0.125f, tokens.glowTint, true, Paint.Align.LEFT, 0.14f, max = 20f)
            )
        }
        val dayPaint = tp(f, f.ch * 0.68f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.02f, min = 24f, max = 68f)
        val value = if (hasTarget) days.toString() else "—"
        if (hasTarget) IosKit.glowDisc(canvas, f.left + f.cw * 0.14f, f.cy + f.ch * 0.10f, f.ch * 0.62f, tokens.glowTint, 0.20f)
        val baseY = f.bottom - f.ch * 0.02f
        IosKit.text(canvas, value, f.left, baseY, f.cw * 0.36f, dayPaint)
        val valueW = dayPaint.measureText(value)
        val unit = if (hasTarget) (if (days == 1) "DAY" else "DAYS") else "NO TARGET"
        IosKit.text(
            canvas, unit, f.left + valueW + f.unit * 0.045f, baseY - f.ch * 0.03f, f.cw * 0.20f,
            tp(f, f.ch * 0.13f, tokens.fgMuted, true, Paint.Align.LEFT, 0.14f)
        )

        val divX = f.left + f.cw * 0.46f
        IosKit.line(
            canvas, divX, f.top + f.ch * 0.12f, divX, f.bottom - f.ch * 0.12f,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 55), 1.2f
        )
        val x0 = divX + f.cw * 0.045f
        val colW = (f.right - x0).coerceAtLeast(10f)
        if (hasTarget) {
            val dateStr = java.text.SimpleDateFormat("EEE, MMM d yyyy", java.util.Locale.getDefault())
                .format(java.util.Date(cd.targetEpochMs))
            IosKit.text(
                canvas, dateStr, x0, f.top + f.ch * 0.42f, colW,
                tp(f, f.ch * 0.21f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 12f, max = 32f)
            )
            IosKit.text(
                canvas, "TARGET DATE", x0, f.top + f.ch * 0.68f, colW,
                tp(f, f.ch * 0.095f, tokens.fgMuted, true, Paint.Align.LEFT, 0.16f)
            )
            if (c.showSubtitle) {
                val weeks = days / 7
                val sub = when {
                    days <= 0 -> "The day is here"
                    weeks >= 1 -> "$weeks week${if (weeks == 1) "" else "s"} to go"
                    else -> "$days day${if (days == 1) "" else "s"} to go"
                }
                IosKit.text(
                    canvas, sub, x0, f.bottom - f.ch * 0.03f, colW,
                    tp(f, f.ch * 0.095f, tokens.fgSecondary, false, Paint.Align.LEFT)
                )
            }
        } else {
            IosKit.text(
                canvas, "No target date", x0, f.top + f.ch * 0.42f, colW,
                tp(f, f.ch * 0.21f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 12f, max = 32f)
            )
            IosKit.text(
                canvas, "Set one in the app", x0, f.top + f.ch * 0.68f, colW,
                tp(f, f.ch * 0.11f, tokens.fgSecondary, false, Paint.Align.LEFT)
            )
        }
    }
}
