package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.CalendarDayEvent
import com.aagstudios.glassvibe.utils.CalendarEventInfo
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.min

/**
 * iOS-style calendar family: today card, week strip, month grid, daily agenda and the up-next card.
 * Every layout reads real CalendarContract data and falls back to a calm empty state.
 */
object IosCalendarWidgets {

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        val cal = sysData.calendar
        when (widgetId) {
            "cal_today_card" -> drawTodayCard(canvas, frame, customization, cal)
            "cal_week_strip" -> drawWeekStrip(canvas, frame, customization, cal)
            "cal_month_grid" -> drawMonthGrid(canvas, frame, customization, cal)
            "cal_daily_agenda" -> drawDailyAgenda(canvas, frame, customization, cal)
            "cal_upcoming_events" -> drawUpNext(canvas, frame, customization, cal)
            else -> drawTodayCard(canvas, frame, customization, cal)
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

    private fun header(canvas: Canvas, f: IosFrame, c: WidgetCustomization, text: String, color: Int) {
        if (!c.showHeader) return
        IosKit.text(
            canvas, text.uppercase(), f.left, f.top + f.ch * 0.09f, f.cw * 0.72f,
            tp(f, f.ch * 0.09f, color, true, spacing = 0.14f, min = 7f, max = 14f)
        )
    }

    private fun emptyState(canvas: Canvas, f: IosFrame, title: String, subtitle: String, glyph: Boolean = true) {
        val tokens = f.tokens
        val midY = f.cy
        if (glyph) {
            IosKit.glowDisc(canvas, f.cx, midY - f.ch * 0.10f, f.cw * 0.26f, tokens.glowTint, 0.16f)
            val r = (min(f.cw, f.ch) * 0.10f).coerceIn(8f, 22f)
            IosKit.glyph(canvas, SharedGlyph.CALENDAR, f.cx, midY - f.ch * 0.13f, r, tokens, tokens.fgSecondary, tokens.glowTint)
            IosKit.text(
                canvas, title, f.cx, midY + f.ch * 0.11f, f.cw * 0.92f,
                tp(f, f.ch * 0.15f, tokens.fgPrimary, true, Paint.Align.CENTER, max = 34f)
            )
            IosKit.text(
                canvas, subtitle, f.cx, midY + f.ch * 0.26f, f.cw * 0.94f,
                tp(f, f.ch * 0.095f, tokens.fgSecondary, false, Paint.Align.CENTER)
            )
        } else {
            IosKit.text(
                canvas, title, f.cx, midY, f.cw * 0.92f,
                tp(f, f.ch * 0.15f, tokens.fgPrimary, true, Paint.Align.CENTER, max = 34f)
            )
            IosKit.text(
                canvas, subtitle, f.cx, midY + f.ch * 0.16f, f.cw * 0.94f,
                tp(f, f.ch * 0.095f, tokens.fgSecondary, false, Paint.Align.CENTER)
            )
        }
    }

    private fun eventTime(ev: CalendarDayEvent): String {
        val raw = ev.timeText.trim()
        if (raw.isNotEmpty()) return raw
        return if (ev.startMs > 0L) IosFormat.reminderTime(ev.startMs) else "All day"
    }

    private fun eventMinutes(ev: CalendarDayEvent, nowMs: Long): Int {
        if (ev.startMs > 0L) {
            return ceil((ev.startMs - nowMs).coerceAtLeast(0L) / 60_000.0).toInt()
        }
        return ev.startsInMinutes.coerceAtLeast(0)
    }

    /** SMALL — today card: large day number, weekday, month and today's event count. */
    private fun drawTodayCard(canvas: Canvas, f: IosFrame, c: WidgetCustomization, cal: CalendarEventInfo) {
        val tokens = f.tokens
        val model = IosKit.monthModel(cal)
        val eventCount = cal.todayEvents.size

        header(canvas, f, c, "Today", tokens.fgSecondary)
        val glyphR = (min(f.cw, f.ch) * 0.085f).coerceIn(7f, 18f)
        IosKit.glyph(
            canvas, SharedGlyph.CALENDAR, f.right - glyphR, f.top + f.ch * 0.115f, glyphR, tokens,
            tokens.fgSecondary, tokens.glowTint
        )

        val dayText = model.today.toString()
        if (f.isWide) {
            val dayPaint = tp(f, f.ch * 0.56f, tokens.fgPrimary, true, spacing = -0.02f, min = 22f, max = 90f)
            IosKit.glowDisc(canvas, f.left + f.cw * 0.17f, f.top + f.ch * 0.52f, f.ch * 0.52f, tokens.glowTint, 0.18f)
            IosKit.text(canvas, dayText, f.left, f.top + f.ch * 0.80f, f.cw * 0.34f, dayPaint)
            val x0 = f.left + f.cw * 0.38f
            val colW = f.cw * 0.60f
            IosKit.text(
                canvas, model.weekdayLabel.uppercase(), x0, f.top + f.ch * 0.34f, colW,
                tp(f, f.ch * 0.16f, tokens.fgPrimary, true, spacing = 0.10f, max = 26f)
            )
            IosKit.text(
                canvas, "${model.monthTitle} ${model.year}", x0, f.top + f.ch * 0.56f, colW,
                tp(f, f.ch * 0.135f, tokens.fgSecondary, false, max = 24f)
            )
            IosKit.text(
                canvas, todayCountLabel(cal.hasPermission, eventCount), x0, f.top + f.ch * 0.80f, colW,
                tp(f, f.ch * 0.115f, if (eventCount > 0) tokens.fgSecondary else tokens.fgMuted, true, spacing = 0.04f)
            )
            return
        }

        val dayGap = f.cw * 0.035f
        val bigSize = min(f.ch * 0.46f, f.cw * 0.44f)
        val dayPaint = tp(f, bigSize, tokens.fgPrimary, true, Paint.Align.LEFT, -0.02f, min = 22f, max = 92f)
        val dayBaseline = f.top + f.ch * (if (c.showHeader) 0.60f else 0.52f)
        IosKit.glowDisc(canvas, f.left + bigSize * 0.55f, dayBaseline - bigSize * 0.28f, bigSize * 0.85f, tokens.glowTint, 0.18f)
        IosKit.text(canvas, dayText, f.left, dayBaseline, f.cw * 0.70f, dayPaint)
        val dayW = dayPaint.measureText(dayText)
        val colX = (f.left + dayW + dayGap).coerceAtMost(f.right - f.cw * 0.30f)
        val colW = (f.right - colX).coerceAtLeast(10f)
        val weekday = model.weekdayLabel.uppercase()
        IosKit.text(
            canvas, weekday, colX, f.top + f.ch * 0.35f, colW,
            tp(f, f.ch * 0.105f, tokens.fgSecondary, true, spacing = 0.12f, min = 7f, max = 18f)
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, model.monthTitle, colX, f.top + f.ch * 0.47f, colW,
                tp(f, f.ch * 0.11f, tokens.fgSecondary, false, min = 7f, max = 18f)
            )
            IosKit.text(
                canvas, model.year.toString(), colX, f.top + f.ch * 0.59f, colW,
                tp(f, f.ch * 0.10f, tokens.fgSecondary, false, min = 7f, max = 16f)
            )
        }
        val divY = f.bottom - f.ch * 0.19f
        IosKit.line(
            canvas, f.left, divY, f.right, divY,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 45), 1f
        )
        IosKit.text(
            canvas, todayCountLabel(cal.hasPermission, eventCount), f.left, f.bottom - f.ch * 0.035f, f.cw * 0.96f,
            tp(f, f.ch * 0.085f, if (eventCount > 0) tokens.fgSecondary else tokens.fgMuted, true, spacing = 0.04f, min = 7f, max = 14f)
        )
    }

    private fun todayCountLabel(hasPermission: Boolean, count: Int): String = when {
        !hasPermission -> "Calendar access needed"
        count <= 0 -> "No events today"
        count == 1 -> "1 event today"
        else -> "$count events today"
    }

    /** WIDE — seven-day strip with today highlighted and small event dots. */
    private fun drawWeekStrip(canvas: Canvas, f: IosFrame, c: WidgetCustomization, cal: CalendarEventInfo) {
        val tokens = f.tokens
        val now = Calendar.getInstance()
        val todayYear = now.get(Calendar.YEAR)
        val todayDay = now.get(Calendar.DAY_OF_YEAR)
        val todayDow = now.get(Calendar.DAY_OF_WEEK)
        val start = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -(todayDow - 1)) }

        val monthModel = IosKit.monthModel(cal)
        val eventDays = mutableSetOf<Int>()
        if (cal.hasPermission) {
            eventDays.addAll(cal.monthEventDays)
            for (ev in cal.upcomingEvents) {
                if (ev.startMs > 0L) {
                    val c2 = Calendar.getInstance().apply { timeInMillis = ev.startMs }
                    if (c2.get(Calendar.YEAR) == todayYear && c2.get(Calendar.MONTH) == now.get(Calendar.MONTH)) {
                        eventDays.add(c2.get(Calendar.DAY_OF_MONTH))
                    }
                }
            }
        }

        val colW = f.cw / 7f
        val labels = IosKit.weekdayLabels()
        val showCompactHeader = c.showHeader && !f.isWide
        if (showCompactHeader) {
            IosKit.text(
                canvas, "WEEK ${IosKit.isoWeekNumber()}", f.left, f.top + f.ch * 0.09f, f.cw,
                tp(f, f.ch * 0.09f, tokens.fgSecondary, true, spacing = 0.30f, min = 7f, max = 13f)
            )
        }
        val topPad = if (showCompactHeader) f.ch * 0.13f else f.ch * 0.05f
        val areaTop = f.top + topPad
        val areaH = (f.bottom - areaTop).coerceAtLeast(10f)
        val labelPaint = tp(f, areaH * 0.20f, tokens.fgSecondary, true, Paint.Align.CENTER, 0.06f, min = 7.5f, max = 16f)
        val numberSize = min(areaH * 0.40f, colW * 0.52f).coerceAtLeast(10f)
        val numberPaint = tp(f, numberSize, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, min = 10f, max = 32f)
        val todayPaint = tp(f, numberSize, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, min = 10f, max = 32f)
        val dotR = min(colW, areaH * 0.5f) * 0.055f
        val circleR = min(colW * 0.42f, areaH * 0.31f).coerceAtLeast(8f)

        val labelBaseline = areaTop + areaH * 0.19f
        val numberY = areaTop + areaH * 0.54f
        val dotY = areaTop + areaH * 0.80f
        val dayPaint = tp(f, numberSize, tokens.fgPrimary, false, Paint.Align.CENTER, 0f, min = 10f, max = 32f)
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val currentMonth = now.get(Calendar.MONTH)
        val cursor = start.clone() as Calendar
        for (i in 0 until 7) {
            val d = cursor
            val cx = f.left + colW * (i + 0.5f)
            val isToday = d.get(Calendar.YEAR) == todayYear && d.get(Calendar.DAY_OF_YEAR) == todayDay
            val dowIndex = d.get(Calendar.DAY_OF_WEEK) - 1
            val dayNum = d.get(Calendar.DAY_OF_MONTH)
            val weekend = dowIndex == 0 || dowIndex == 6
            val labelColor = when {
                isToday -> tokens.fgPrimary
                weekend -> WidgetVisualTokens.withAlpha(tokens.fgSecondary, 230)
                else -> tokens.fgSecondary
            }
            labelPaint.color = labelColor
            IosKit.text(canvas, labels[dowIndex], cx, labelBaseline, colW * 0.9f, labelPaint)
            if (isToday) {
                circlePaint.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 210)
                canvas.drawCircle(cx, numberY, circleR, circlePaint)
                IosKit.text(canvas, dayNum.toString(), cx, numberY + todayPaint.textSize * 0.35f, colW * 0.9f, todayPaint)
            } else {
                dayPaint.alpha = if (d.get(Calendar.MONTH) == currentMonth) 235 else 140
                IosKit.text(canvas, dayNum.toString(), cx, numberY + dayPaint.textSize * 0.35f, colW * 0.9f, dayPaint)
            }
            val hasEvent = d.get(Calendar.YEAR) == todayYear &&
                d.get(Calendar.MONTH) == currentMonth &&
                eventDays.contains(dayNum)
            if (hasEvent) {
                circlePaint.color = if (isToday) tokens.fgPrimary else tokens.glowTint
                canvas.drawCircle(cx, dotY, dotR.coerceAtLeast(1.5f), circlePaint)
            }
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        dayPaint.alpha = 255
        // Keep the month title reachable through the content description of the month model.
        if (monthModel.monthTitle.isBlank() && !cal.hasPermission && f.isWide) {
            IosKit.text(
                canvas, "Calendar access needed", f.cx, f.bottom, f.cw * 0.9f,
                tp(f, f.ch * 0.09f, tokens.fgMuted, false, Paint.Align.CENTER)
            )
        }
    }

    /** LARGE — full month grid with today ringed and event-day dots. */
    private fun drawMonthGrid(canvas: Canvas, f: IosFrame, c: WidgetCustomization, cal: CalendarEventInfo) {
        val tokens = f.tokens
        val model = IosKit.monthModel(cal)
        val eventDays = if (cal.hasPermission) cal.monthEventDays else emptySet()

        val headerPaint = tp(f, f.ch * 0.075f, tokens.fgPrimary, true, spacing = 0.10f, max = 26f)
        IosKit.text(canvas, model.monthTitle.uppercase(), f.left, f.top + headerPaint.textSize * 0.95f, f.cw * 0.62f, headerPaint)
        val yearPaint = tp(f, f.ch * 0.064f, tokens.fgSecondary, true, Paint.Align.RIGHT, 0.10f, max = 22f)
        IosKit.text(canvas, model.year.toString(), f.right, f.top + yearPaint.textSize * 0.95f, f.cw * 0.30f, yearPaint)
        val headerBottom = f.top + headerPaint.textSize * 0.95f + f.ch * 0.035f
        IosKit.line(
            canvas, f.left, headerBottom, f.right, headerBottom,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 55), 1f
        )

        val footerH = if (c.showSubtitle) f.ch * 0.085f else 0f
        val colW = f.cw / 7f
        val weekdayBaseline = headerBottom + f.ch * 0.085f
        val labels = IosKit.weekdayLabels()
        for (i in 0 until 7) {
            val cx = f.left + colW * (i + 0.5f)
            val color = if (i == 0 || i == 6) WidgetVisualTokens.withAlpha(tokens.fgSecondary, 230) else tokens.fgMuted
            val p = tp(f, f.ch * 0.048f, color, true, Paint.Align.CENTER, 0.06f, max = 15f)
            IosKit.text(canvas, labels[i], cx, weekdayBaseline, colW * 0.9f, p)
        }

        val gridTop = weekdayBaseline + f.ch * 0.035f
        val gridBottom = (f.bottom - footerH).coerceAtLeast(gridTop + 24f)
        val rows = 6
        val rowH = ((gridBottom - gridTop) / rows).coerceAtLeast(6f)
        val dayPaintSize = min(rowH * 0.46f, colW * 0.38f)
        val dayPaint = tp(f, dayPaintSize, tokens.fgSecondary, false, Paint.Align.CENTER, 0f, max = 22f)
        val markedPaint = tp(f, dayPaintSize, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, max = 22f)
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
        val dotR = (min(colW, rowH) * 0.065f).coerceIn(1.4f, 3.2f)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = tokens.glowTint
        }

        for (day in 1..model.daysInMonth) {
            val index = model.firstDayOffset + (day - 1)
            val row = index / 7
            val col = index % 7
            if (row >= rows) break
            val cx = f.left + colW * (col + 0.5f)
            val cy = gridTop + rowH * (row + 0.5f)
            val isToday = day == model.today
            val hasEvent = eventDays.contains(day)
            val p = if (isToday) markedPaint else if (hasEvent) markedPaint else dayPaint
            if (isToday) {
                canvas.drawCircle(cx, cy, radius, circlePaint)
                canvas.drawCircle(cx, cy, radius, ringPaint)
            }
            IosKit.text(canvas, day.toString(), cx, cy + p.textSize * 0.36f, colW * 0.92f, p)
            if (hasEvent && !isToday) {
                canvas.drawCircle(cx, cy + radius * 0.92f, dotR, dotPaint)
            }
        }

        if (c.showSubtitle) {
            val footer = when {
                !cal.hasPermission -> "Calendar access needed"
                eventDays.isEmpty() -> "No events this month"
                eventDays.size == 1 -> "1 event this month"
                else -> "${eventDays.size} events this month"
            }
            IosKit.text(
                canvas, footer, f.left, f.bottom, f.cw * 0.96f,
                tp(f, f.ch * 0.075f, if (cal.hasPermission) tokens.fgSecondary else tokens.fgMuted, false, min = 7f, max = 14f)
            )
        }
    }

    /** MEDIUM — date folio on the left, today's agenda list with times on the right. */
    private fun drawDailyAgenda(canvas: Canvas, f: IosFrame, c: WidgetCustomization, cal: CalendarEventInfo) {
        val tokens = f.tokens
        val model = IosKit.monthModel(cal)
        val leftW = f.cw * 0.30f

        if (c.showHeader) {
            val wd = model.weekdayLabel.trim().uppercase().take(9).ifEmpty { "TODAY" }
            IosKit.text(
                canvas, wd, f.left, f.top + f.ch * 0.12f, leftW,
                tp(f, f.ch * 0.085f, tokens.fgSecondary, true, spacing = 0.16f, min = 7f, max = 16f)
            )
        }
        val dayPaint = tp(f, f.ch * 0.56f, tokens.fgPrimary, true, spacing = -0.03f, min = 24f, max = 100f)
        IosKit.glowDisc(canvas, f.left + leftW * 0.42f, f.top + f.ch * 0.44f, f.ch * 0.42f, tokens.glowTint, 0.16f)
        IosKit.text(canvas, model.today.toString(), f.left, f.top + f.ch * 0.62f, leftW, dayPaint)
        if (c.showSubtitle) {
            IosKit.text(
                canvas, "${model.monthShort} ${model.year}", f.left, f.bottom - f.ch * 0.03f, leftW,
                tp(f, f.ch * 0.085f, tokens.fgSecondary, true, spacing = 0.10f, min = 7f, max = 16f)
            )
        }

        val divX = f.left + leftW + f.cw * 0.02f
        IosKit.line(
            canvas, divX, f.top + f.ch * 0.04f, divX, f.bottom - f.ch * 0.04f,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 60), 1.2f
        )
        val x0 = divX + f.cw * 0.045f
        val colW = (f.right - x0).coerceAtLeast(10f)

        val events = if (cal.hasPermission) cal.todayEvents.take(3) else emptyList()
        if (events.isEmpty()) {
            if (!cal.hasPermission) {
                IosKit.text(
                    canvas, "AGENDA", x0, f.top + f.ch * 0.12f, colW,
                    tp(f, f.ch * 0.075f, tokens.fgMuted, true, spacing = 0.18f, min = 7f, max = 13f)
                )
                IosKit.text(
                    canvas, "Calendar access needed", x0, f.top + f.ch * 0.44f, colW,
                    tp(f, f.ch * 0.165f, tokens.fgPrimary, true, max = 30f)
                )
                IosKit.text(
                    canvas, "Tap to allow your events", x0, f.top + f.ch * 0.62f, colW,
                    tp(f, f.ch * 0.10f, tokens.fgSecondary, false, max = 18f)
                )
            } else {
                IosKit.text(
                    canvas, "TODAY", x0, f.top + f.ch * 0.12f, colW,
                    tp(f, f.ch * 0.075f, tokens.fgSecondary, true, spacing = 0.18f, min = 7f, max = 13f)
                )
                IosKit.text(
                    canvas, "No events today", x0, f.top + f.ch * 0.44f, colW,
                    tp(f, f.ch * 0.165f, tokens.fgPrimary, true, max = 30f)
                )
                IosKit.text(
                    canvas, "Your day is clear", x0, f.top + f.ch * 0.62f, colW,
                    tp(f, f.ch * 0.10f, tokens.fgSecondary, false, max = 18f)
                )
            }
            return
        }

        IosKit.text(
            canvas, "TODAY'S AGENDA", x0, f.top + f.ch * 0.11f, colW,
            tp(f, f.ch * 0.072f, tokens.fgSecondary, true, spacing = 0.18f, min = 7f, max = 13f)
        )
        val rowsTop = f.top + f.ch * 0.18f
        val rowH = ((f.bottom - rowsTop) / 3f).coerceAtLeast(8f)
        val timeColW = colW * 0.27f
        val titleX = x0 + timeColW
        val titleW = (f.right - titleX).coerceAtLeast(10f)
        val timePaint = tp(f, f.ch * 0.085f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.02f, min = 7f, max = 16f)
        val titlePaint = tp(f, f.ch * 0.105f, tokens.fgPrimary, true, min = 8f, max = 20f)
        val subPaint = tp(f, f.ch * 0.078f, tokens.fgSecondary, false, min = 7f, max = 14f)

        events.forEachIndexed { i, ev ->
            val top = rowsTop + rowH * i
            val centerY = top + rowH * 0.5f
            val barW = (f.cw * 0.010f).coerceAtLeast(2f)
            val barTop = centerY - rowH * 0.32f
            val barBottom = centerY + rowH * 0.32f
            IosKit.panel(
                canvas, RectF(x0, barTop, x0 + barW, barBottom), tokens, barW * 0.5f,
                accentTint = if (i == 0) tokens.glowTint else WidgetVisualTokens.withAlpha(tokens.fgMuted, 90),
                strokeWidth = 0f
            )
            val contentX = x0 + barW + f.unit * 0.03f
            val time = eventTime(ev)
            IosKit.text(canvas, time, contentX, centerY + timePaint.textSize * 0.12f, timeColW * 0.9f, timePaint)
            val title = ev.title.trim().ifEmpty { "Untitled event" }
            val titleBaseline = centerY - rowH * 0.02f
            IosKit.text(canvas, title, titleX, titleBaseline, titleW, titlePaint)
            val location = ev.location.trim()
            if (location.isNotEmpty()) {
                IosKit.text(canvas, location, titleX, centerY + rowH * 0.30f, titleW, subPaint)
            } else if (ev.endMs > ev.startMs && ev.startMs > 0L) {
                val endText = IosFormat.reminderTime(ev.endMs)
                if (endText.isNotEmpty()) {
                    IosKit.text(canvas, "until $endText", titleX, centerY + rowH * 0.30f, titleW, subPaint)
                }
            }
            if (i < events.lastIndex) {
                val y = rowsTop + rowH * (i + 1)
                IosKit.line(canvas, contentX, y, f.right, y, WidgetVisualTokens.withAlpha(tokens.fgMuted, 32), 1f)
            }
        }
        val remaining = cal.todayEvents.size - events.size
        if (remaining > 0) {
            IosKit.text(
                canvas, "+$remaining more", f.right, f.top + f.ch * 0.11f, colW * 0.30f,
                tp(f, f.ch * 0.075f, tokens.fgMuted, true, Paint.Align.RIGHT, 0.04f, min = 7f, max = 13f)
            )
        }
    }

    /** SMALL — up-next event card with countdown tag, time, title and location. */
    private fun drawUpNext(canvas: Canvas, f: IosFrame, c: WidgetCustomization, cal: CalendarEventInfo) {
        val tokens = f.tokens
        val upcoming = if (cal.hasPermission) cal.upcomingEvents else emptyList()
        val event = upcoming.firstOrNull()

        if (event == null) {
            if (!cal.hasPermission) {
                header(canvas, f, c, "Up next", tokens.fgMuted)
                emptyState(canvas, f, "Calendar access needed", "Tap to allow your events")
            } else {
                header(canvas, f, c, "Up next", tokens.fgSecondary)
                emptyState(canvas, f, "No upcoming events", "Your schedule is clear")
            }
            return
        }

        val nowMs = System.currentTimeMillis()
        val title = event.title.trim().ifEmpty { "Untitled event" }
        val time = eventTime(event)
        val location = event.location.trim()
        val mins = eventMinutes(event, nowMs)
        val tag = IosFormat.calendarCountdown(mins)

        if (f.isWide) {
            val leftW = f.cw * 0.46f
            if (c.showHeader) {
                IosKit.text(
                    canvas, "NEXT UP", f.left, f.top + f.ch * 0.16f, leftW * 0.6f,
                    tp(f, f.ch * 0.115f, tokens.fgSecondary, true, spacing = 0.16f, min = 7f, max = 16f)
                )
            }
            IosKit.text(canvas, time, f.left, f.top + f.ch * 0.40f, leftW, tp(f, f.ch * 0.15f, tokens.glowTint, true, max = 24f))
            val titleLines = IosFormat.wrapText(title, tp(f, f.ch * 0.17f, tokens.fgPrimary, true, max = 28f), leftW, 2)
            var y = f.top + f.ch * 0.62f
            for (line in titleLines) {
                IosKit.text(canvas, line, f.left, y, leftW, tp(f, f.ch * 0.17f, tokens.fgPrimary, true, max = 28f))
                y += f.ch * 0.22f
            }
            if (location.isNotEmpty() && y <= f.bottom) {
                IosKit.text(canvas, location, f.right, f.bottom - f.ch * 0.04f, leftW, tp(f, f.ch * 0.10f, tokens.fgSecondary, false, Paint.Align.RIGHT, max = 18f))
            }
            return
        }

        header(canvas, f, c, "Up next", tokens.fgSecondary)
        val glyphR = (min(f.cw, f.ch) * 0.085f).coerceIn(7f, 18f)
        IosKit.glyph(
            canvas, SharedGlyph.CALENDAR, f.right - glyphR, f.top + f.ch * 0.115f, glyphR, tokens,
            tokens.fgSecondary, tokens.glowTint
        )

        val tagPaint = tp(f, f.ch * 0.13f, tokens.fgSecondary, true, spacing = 0.08f, min = 9f, max = 26f)
        IosKit.text(canvas, tag, f.left, f.top + f.ch * 0.27f, f.cw * 0.9f, tagPaint)
        IosKit.text(
            canvas, time, f.left, f.top + f.ch * 0.39f, f.cw * 0.9f,
            tp(f, f.ch * 0.095f, tokens.fgSecondary, false, min = 7f, max = 16f)
        )
        val titlePaint = tp(f, f.ch * 0.145f, tokens.fgPrimary, true, min = 9f, max = 26f)
        val titleLines = IosFormat.wrapText(title, titlePaint, f.cw * 0.94f, 2)
        var y = f.top + f.ch * 0.55f
        for (line in titleLines) {
            IosKit.text(canvas, line, f.left, y, f.cw * 0.94f, titlePaint)
            y += titlePaint.textSize * 1.12f
        }
        val footerText = when {
            location.isNotEmpty() -> location
            upcoming.size > 1 -> "+${upcoming.size - 1} more upcoming"
            else -> ""
        }
        if (footerText.isNotEmpty() && y - titlePaint.textSize <= f.bottom) {
            val footerBaseline = if (location.isNotEmpty()) f.bottom else f.bottom - f.ch * 0.02f
            IosKit.text(
                canvas, footerText, f.left, footerBaseline, f.cw * 0.94f,
                tp(f, f.ch * 0.085f, tokens.fgMuted, false, min = 7f, max = 14f)
            )
        }
    }
}
