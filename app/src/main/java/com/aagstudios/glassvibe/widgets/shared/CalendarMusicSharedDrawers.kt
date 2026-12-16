package com.aagstudios.glassvibe.widgets.shared

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.utils.RealSystemDataState
import java.util.Locale

/**
 * Renders all 13 Calendar & Productivity widgets and all 9 Music & Media widgets.
 * Supports SharedRenderMode so native Chronometer/interactive controls stay cleanly aligned.
 */
object CalendarMusicSharedDrawers {

    fun drawCalendarProductivity(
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
        val cal = sys.calendar
        val prod = sys.productivity
        val badge = when (widget.id) {
            "cal_month_grid" -> cal.monthTitle.ifBlank { cal.dayOfWeek }.take(8).uppercase()
            "prod_todo" -> "${prod.todos.count { it.isDone }}/${prod.todos.size.coerceAtLeast(1)}"
            "prod_habits" -> "${prod.habits.count { it.completedToday }}/${prod.habits.size.coerceAtLeast(1)}"
            "prod_pomodoro", "prod_focus_timer" -> if (prod.pomodoroRunning) "RUNNING" else "FOCUS"
            "prod_screen_time" -> if (sys.screenTime.hasPermission) "TODAY" else "ACCESS"
            "prod_countdown_event" -> "${prod.countdown.daysRemaining()}D"
            else -> "${cal.dayOfWeek.take(3).uppercase()} ${cal.dayOfMonth}"
        }
        val exemptHeader = widget.id == "cal_month_grid" || tier.isCompactHeight
        val contentTop = SharedIconDrawer.drawHeaderAndBadge(
            canvas, w, pad, unit, widget.title, badge, customization, tokens, exemptHeader,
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
        val maxW = (w - pad * 2f).coerceAtLeast(24f)
        val ax = tokens.alignedX(pad, w - pad)

        when (widget.id) {
            "cal_month_grid" -> {
                val monthHeader = cal.monthTitle.ifBlank { "${cal.dayOfWeek} ${cal.dayOfMonth}" }
                titlePaint.textSize = (unit * 0.095f * tokens.textScale).coerceIn(9f, 19f)
                titlePaint.textAlign = Paint.Align.LEFT
                canvas.drawText(monthHeader.uppercase(Locale.getDefault()), pad, contentTop + titlePaint.textSize * 0.9f, titlePaint)

                val gridTop = contentTop + titlePaint.textSize * 1.45f
                val daysHeader = listOf("S", "M", "T", "W", "T", "F", "S")
                val cellW = maxW / 7f
                val dowPaint = Paint(subPaint).apply { textAlign = Paint.Align.CENTER; textSize = (unit * 0.052f).coerceIn(7f, 12f) }
                daysHeader.forEachIndexed { idx, d ->
                    canvas.drawText(d, pad + idx * cellW + cellW * 0.5f, gridTop, dowPaint)
                }

                val calBodyTop = gridTop + unit * 0.06f
                val rowH = ((h - calBodyTop - pad * 0.5f) / 6f).coerceAtLeast(unit * 0.075f)
                val dayPaint = Paint(subPaint).apply { textAlign = Paint.Align.CENTER; textSize = (unit * 0.058f * tokens.textScale).coerceIn(7.5f, 14f) }
                val todayPaint = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = dayPaint.textSize; color = Color.WHITE }
                val todayHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 64) }
                val todayFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint }

                for (day in 1..cal.daysInMonth.coerceIn(28, 31)) {
                    val idx = day - 1 + cal.firstDayOffset
                    val col = idx % 7
                    val row = idx / 7
                    val cx = pad + col * cellW + cellW * 0.5f
                    val cy = calBodyTop + row * rowH + rowH * 0.5f
                    if (day == cal.dayOfMonth) {
                        canvas.drawCircle(cx, cy, minOf(cellW, rowH) * 0.54f, todayHalo)
                        canvas.drawCircle(cx, cy, minOf(cellW, rowH) * 0.42f, todayFill)
                        canvas.drawText(day.toString(), cx, cy + todayPaint.textSize * 0.34f, todayPaint)
                    } else {
                        canvas.drawText(day.toString(), cx, cy + dayPaint.textSize * 0.34f, dayPaint)
                    }
                }
            }

            "cal_daily_agenda", "cal_upcoming_events", "prod_daily_planner" -> {
                val events = cal.upcomingEvents
                if (events.isEmpty()) {
                    SharedIconDrawer.drawGlyph(canvas, SharedGlyph.CALENDAR, w - pad - unit * 0.14f, contentTop + (h - contentTop) * 0.36f, unit * 0.13f, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)
                    titlePaint.textSize = (unit * 0.125f * tokens.textScale).coerceIn(10f, 24f)
                    SharedTextHelper.drawFittedText(canvas, cal.title, ax, contentTop + (h - contentTop) * 0.42f, maxW * 0.78f, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textSize = (unit * 0.082f * tokens.textScale).coerceIn(8.5f, 16f)
                        SharedTextHelper.drawFittedText(canvas, cal.timeRange, ax, contentTop + (h - contentTop) * 0.68f, maxW, accentPaint)
                    }
                    if (customization.showSecondaryMetric) {
                        subPaint.textSize = (unit * 0.066f * tokens.textScale).coerceIn(8f, 14f)
                        SharedTextHelper.drawFittedText(canvas, cal.locationOrMeet, ax, contentTop + (h - contentTop) * 0.88f, maxW, subPaint)
                    }
                } else {
                    val showCount = if (tier == WidgetLayoutTier.LARGE_4x4) 4 else 3
                    val list = events.take(showCount)
                    val gap = unit * 0.03f
                    val rowH = ((h - contentTop - pad - gap * (list.size - 1)) / list.size).coerceAtLeast(18f)
                    list.forEachIndexed { idx, ev ->
                        val rect = RectF(pad, contentTop + idx * (rowH + gap), w - pad, contentTop + idx * (rowH + gap) + rowH)
                        SharedIconDrawer.drawGlassSubCard(canvas, rect, unit * 0.05f, tokens, if (idx == 0) tokens.glowTint else null, idx == 0)
                        val bar = RectF(rect.left + 4f, rect.top + 5f, rect.left + 8f, rect.bottom - 5f)
                        canvas.drawRoundRect(bar, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (idx == 0) tokens.glowTint else tokens.secondaryTint })
                        val tp = Paint(titlePaint).apply { textAlign = Paint.Align.LEFT; textSize = (rowH * 0.34f * tokens.textScale).coerceIn(8.5f, 15f) }
                        val sp = Paint(subPaint).apply { textAlign = Paint.Align.RIGHT; textSize = (rowH * 0.28f).coerceIn(7.5f, 13f) }
                        SharedTextHelper.drawFittedText(canvas, ev.title, rect.left + 14f, rect.centerY() + tp.textSize * 0.34f, rect.width() * 0.62f, tp)
                        SharedTextHelper.drawFittedText(canvas, ev.timeText, rect.right - 8f, rect.centerY() + sp.textSize * 0.34f, rect.width() * 0.30f, sp)
                    }
                }
            }

            "prod_todo", "prod_habits" -> {
                val isHabit = widget.id == "prod_habits"
                val rows = if (isHabit) {
                    prod.habits.take(3).map { Triple(it.name, it.completedToday, "${it.streakDays}d") }
                } else {
                    prod.todos.take(3).map { Triple(it.text, it.isDone, if (it.isDone) "DONE" else "") }
                }
                val count = rows.size.coerceAtLeast(1)
                val gap = unit * 0.032f
                val rowH = ((h - contentTop - pad - gap * (count - 1)) / count).coerceAtLeast(18f)
                rows.forEachIndexed { idx, (label, done, rightNote) ->
                    val rect = RectF(pad, contentTop + idx * (rowH + gap), w - pad, contentTop + idx * (rowH + gap) + rowH)
                    SharedIconDrawer.drawGlassSubCard(canvas, rect, unit * 0.055f, tokens, if (done) tokens.glowTint else null, done)
                    val boxR = (rowH * 0.25f).coerceIn(5f, 11f)
                    val bx = rect.left + boxR + 8f
                    val by = rect.centerY()
                    if (done) {
                        SharedIconDrawer.drawGlyph(canvas, SharedGlyph.CHECK, bx, by, boxR, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)
                    } else {
                        canvas.drawCircle(bx, by, boxR * 0.78f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.6f; color = tokens.fgMuted })
                    }
                    if (mode != SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE) {
                        val lp = Paint(titlePaint).apply {
                            textAlign = Paint.Align.LEFT
                            textSize = (rowH * 0.34f * tokens.textScale).coerceIn(8.5f, 15.5f)
                            color = if (done) tokens.fgMuted else tokens.fgPrimary
                            isStrikeThruText = done
                        }
                        SharedTextHelper.drawFittedText(canvas, label, bx + boxR + 8f, rect.centerY() + lp.textSize * 0.34f, rect.width() - boxR * 3f - 36f, lp)
                        if (rightNote.isNotEmpty()) {
                            val rp = Paint(accentPaint).apply { textAlign = Paint.Align.RIGHT; textSize = (rowH * 0.28f).coerceIn(7.5f, 13f) }
                            canvas.drawText(rightNote, rect.right - 9f, rect.centerY() + rp.textSize * 0.34f, rp)
                        }
                    }
                }
            }

            "prod_quick_notes" -> {
                val noteBox = RectF(pad, contentTop, w - pad, h - pad)
                SharedIconDrawer.drawGlassSubCard(canvas, noteBox, unit * 0.07f, tokens, tokens.secondaryTint, false)
                // Subtle ruled lines inside the luxury note card
                val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = WidgetVisualTokens.withAlpha(tokens.pillBorder, 55); strokeWidth = 1f
                }
                val lines = 3
                for (i in 1..lines) {
                    val ry = noteBox.top + noteBox.height() * (i / (lines + 1f))
                    canvas.drawLine(noteBox.left + 10f, ry, noteBox.right - 10f, ry, rulePaint)
                }
                val noteP = Paint(titlePaint).apply {
                    textAlign = Paint.Align.LEFT
                    textSize = (unit * 0.095f * tokens.textScale).coerceIn(9.5f, 19f)
                }
                val words = prod.quickNote.ifBlank { "Tap to write note" }
                val line1 = words.take(28)
                val line2 = if (words.length > 28) words.drop(28).take(28) else ""
                SharedTextHelper.drawFittedText(canvas, line1, noteBox.left + 10f, noteBox.top + noteBox.height() * 0.40f, noteBox.width() - 20f, noteP)
                if (line2.isNotEmpty()) {
                    SharedTextHelper.drawFittedText(canvas, line2, noteBox.left + 10f, noteBox.top + noteBox.height() * 0.72f, noteBox.width() - 20f, noteP)
                }
            }

            "prod_pomodoro", "prod_focus_timer" -> {
                val sec = prod.pomodoroSecondsLeft
                val totalSec = (prod.pomodoro.durationMinutes.coerceAtLeast(1) * 60f)
                val frac = (sec / totalSec).coerceIn(0f, 1f)
                val hasBottomBtn = mode == SharedRenderMode.REMOTE_WITH_NATIVE_CHRONO || mode == SharedRenderMode.PREVIEW_FULL
                val ctrlH = if (hasBottomBtn && !tier.isCompactHeight) unit * 0.18f else 0f
                val bodyBottom = h - pad - ctrlH - (if (ctrlH > 0f) 4f else 0f)

                val ringR = minOf(unit * 0.17f, (bodyBottom - contentTop) * 0.42f).coerceAtLeast(14f)
                val ringCx = w - pad - ringR - 2f
                val ringCy = (contentTop + bodyBottom) * 0.5f
                val oval = RectF(ringCx - ringR, ringCy - ringR, ringCx + ringR, ringCy + ringR)
                canvas.drawArc(oval, 0f, 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.24f; color = tokens.pillSurface })
                canvas.drawArc(oval, -90f, 360f * frac, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.24f; strokeCap = Paint.Cap.ROUND; color = tokens.glowTint })

                if (mode != SharedRenderMode.REMOTE_WITH_NATIVE_CHRONO) {
                    val textAvail = (ringCx - ringR - pad * 1.3f).coerceAtLeast(maxW * 0.54f)
                    val tx = tokens.alignedX(pad, pad + textAvail)
                    titlePaint.textSize = (unit * 0.21f * tokens.textScale).coerceIn(14f, 40f)
                    SharedTextHelper.drawFittedText(canvas, "%02d:%02d".format(sec / 60, sec % 60), tx, contentTop + (bodyBottom - contentTop) * 0.48f, textAvail, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textSize = (unit * 0.078f * tokens.textScale).coerceIn(8f, 16f)
                        SharedTextHelper.drawFittedText(canvas, "${prod.pomodoroSessionsDone} sessions today", tx, contentTop + (bodyBottom - contentTop) * 0.80f, textAvail, accentPaint)
                    }
                }
            }

            "prod_daily_goals" -> {
                val frac = (prod.dailyGoalsCompleted.toFloat() / prod.dailyGoalsTotal.coerceAtLeast(1)).coerceIn(0f, 1f)
                val ringR = unit * 0.20f
                val cx = w - pad - ringR
                val cy = (contentTop + h) * 0.50f
                val oval = RectF(cx - ringR, cy - ringR, cx + ringR, cy + ringR)
                canvas.drawArc(oval, 0f, 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.22f; color = tokens.pillSurface })
                canvas.drawArc(oval, -90f, 360f * frac, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.22f; strokeCap = Paint.Cap.ROUND; color = tokens.glowTint })
                val inner = RectF(cx - ringR * 0.64f, cy - ringR * 0.64f, cx + ringR * 0.64f, cy + ringR * 0.64f)
                canvas.drawArc(inner, 0f, 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.18f; color = tokens.pillSurface })
                canvas.drawArc(inner, -90f, 360f * ((frac + 0.15f).coerceAtMost(1f)), false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.18f; strokeCap = Paint.Cap.ROUND; color = tokens.secondaryTint })

                val textAvail = (cx - ringR - pad * 1.4f).coerceAtLeast(maxW * 0.52f)
                val tx = tokens.alignedX(pad, pad + textAvail)
                titlePaint.textSize = (unit * 0.22f * tokens.textScale).coerceIn(14f, 40f)
                SharedTextHelper.drawFittedText(canvas, "${prod.dailyGoalsCompleted}/${prod.dailyGoalsTotal}", tx, contentTop + (h - contentTop) * 0.45f, textAvail, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.082f * tokens.textScale).coerceIn(8.5f, 16f)
                    SharedTextHelper.drawFittedText(canvas, "${(frac * 100).toInt()}% Complete", tx, contentTop + (h - contentTop) * 0.74f, textAvail, accentPaint)
                }
            }

            "prod_screen_time" -> {
                val st = sys.screenTime
                titlePaint.textSize = (unit * 0.18f * tokens.textScale).coerceIn(12f, 34f)
                val heroY = contentTop + (h - contentTop) * 0.36f
                SharedTextHelper.drawFittedText(canvas, st.formattedTime, ax, heroY, maxW, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.082f * tokens.textScale).coerceIn(8.5f, 16f)
                    SharedTextHelper.drawFittedText(canvas, "Top: ${st.topAppName}", ax, heroY + unit * 0.11f, maxW, accentPaint)
                }
                val barsTop = heroY + unit * 0.16f
                val barHMax = (h - pad - barsTop).coerceAtLeast(14f)
                val heights = floatArrayOf(0.35f, 0.55f, 0.48f, 0.85f, 0.66f, 0.92f, (st.totalMinutesToday / 360f).coerceIn(0.20f, 1f))
                val gap = unit * 0.03f
                val bw = (maxW - gap * (heights.size - 1)) / heights.size
                heights.forEachIndexed { idx, f ->
                    val bx = pad + idx * (bw + gap)
                    val trackRect = RectF(bx, h - pad - barHMax, bx + bw, h - pad)
                    canvas.drawRoundRect(trackRect, bw * 0.35f, bw * 0.35f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.pillSurface })
                    val rect = RectF(bx, h - pad - barHMax * f, bx + bw, h - pad)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (idx == heights.lastIndex) tokens.glowTint else WidgetVisualTokens.withAlpha(tokens.secondaryTint, 165)
                    }
                    canvas.drawRoundRect(rect, bw * 0.35f, bw * 0.35f, p)
                }
            }

            "prod_countdown_event" -> {
                val cd = prod.countdown
                titlePaint.textSize = (unit * 0.24f * tokens.textScale).coerceIn(15f, 44f)
                SharedTextHelper.drawFittedText(canvas, "${cd.daysRemaining()} Days", ax, contentTop + (h - contentTop) * 0.42f, maxW, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.09f * tokens.textScale).coerceIn(9f, 18f)
                    SharedTextHelper.drawFittedText(canvas, cd.label, ax, contentTop + (h - contentTop) * 0.70f, maxW, accentPaint)
                }
                SharedIconDrawer.drawProgressPill(canvas, RectF(pad, h - pad - 5f, w - pad, h - pad), 0.72f, tokens)
            }

            else -> {
                // prod_reminder_card
                val card = RectF(pad, contentTop, w - pad, h - pad)
                SharedIconDrawer.drawGlassSubCard(canvas, card, unit * 0.065f, tokens, if (prod.reminderDone) tokens.glowTint else tokens.secondaryTint, !prod.reminderDone)
                if (mode != SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE) {
                    SharedIconDrawer.drawGlyph(canvas, SharedGlyph.CHECK, card.left + unit * 0.13f, card.centerY(), unit * 0.095f, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)
                    val tp = Paint(titlePaint).apply { textAlign = Paint.Align.LEFT; textSize = (unit * 0.105f * tokens.textScale).coerceIn(10f, 20f) }
                    SharedTextHelper.drawFittedText(canvas, prod.reminderTitle, card.left + unit * 0.26f, card.centerY() + tp.textSize * 0.34f, card.width() - unit * 0.32f, tp)
                }
            }
        }
    }

    fun drawMusic(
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
        val m = sys.media
        val badge = if (m.isMusicActive) "PLAYING" else "READY"
        val contentTop = SharedIconDrawer.drawHeaderAndBadge(
            canvas, w, pad, unit, widget.title, badge, customization, tokens, tier.isCompactHeight,
            drawVisible = mode.drawsChromeOnCanvas
        )
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgPrimary; typeface = tokens.boldTypeface; textAlign = tokens.paintAlign }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgMuted; typeface = tokens.regularTypeface; textAlign = tokens.paintAlign }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint; typeface = tokens.boldTypeface; textAlign = tokens.paintAlign }

        val maxW = (w - pad * 2f).coerceAtLeast(24f)
        val ax = tokens.alignedX(pad, w - pad)
        val hasTransport = widget.id !in setOf("music_minimal")
        val ctrlH = if (hasTransport && !tier.isCompactHeight) unit * 0.18f else 0f
        val bodyBottom = h - pad - ctrlH - (if (ctrlH > 0f) 6f else 0f)
        val drawStaticText = mode != SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE

        when (widget.id) {
            "music_album_art" -> {
                val r = minOf(unit * 0.20f, (bodyBottom - contentTop) * 0.44f).coerceAtLeast(14f)
                val cx = w - pad - r
                val cy = (contentTop + bodyBottom) * 0.5f
                canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(Color.BLACK, 165) })
                canvas.drawCircle(cx, cy, r * 0.72f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f; color = tokens.pillBorder })
                canvas.drawCircle(cx, cy, r * 0.48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f; color = tokens.glowTint })
                canvas.drawCircle(cx, cy, r * 0.26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint })
                canvas.drawCircle(cx, cy, r * 0.09f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

                if (drawStaticText) {
                    val avail = (cx - r - pad * 1.4f).coerceAtLeast(maxW * 0.52f)
                    val tx = tokens.alignedX(pad, pad + avail)
                    titlePaint.textSize = (unit * 0.12f * tokens.textScale).coerceIn(10f, 22f)
                    SharedTextHelper.drawFittedText(canvas, if (m.isMusicActive) "Live Playback" else "System Media", tx, contentTop + (bodyBottom - contentTop) * 0.44f, avail, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textSize = (unit * 0.08f * tokens.textScale).coerceIn(8.5f, 16f)
                        SharedTextHelper.drawFittedText(canvas, m.outputDeviceName, tx, contentTop + (bodyBottom - contentTop) * 0.76f, avail, accentPaint)
                    }
                }
            }

            "music_cassette" -> {
                val deck = RectF(pad, contentTop + 2f, w - pad, bodyBottom - 2f)
                SharedIconDrawer.drawGlassSubCard(canvas, deck, unit * 0.07f, tokens, tokens.secondaryTint, true)
                val win = RectF(deck.left + deck.width() * 0.16f, deck.top + deck.height() * 0.24f, deck.right - deck.width() * 0.16f, deck.bottom - deck.height() * 0.24f)
                SharedIconDrawer.drawGlassSubCard(canvas, win, win.height() * 0.45f, tokens, tokens.glowTint)
                val reelR = (win.height() * 0.34f).coerceAtLeast(6f)
                val reelP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = tokens.glowTint }
                canvas.drawCircle(win.left + win.width() * 0.26f, win.centerY(), reelR, reelP)
                canvas.drawCircle(win.right - win.width() * 0.26f, win.centerY(), reelR, reelP)
                canvas.drawLine(win.left + win.width() * 0.26f, win.centerY(), win.right - win.width() * 0.26f, win.centerY(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgMuted; strokeWidth = 1.5f })
            }

            "music_visualizer" -> {
                val bars = 12
                val gap = unit * 0.024f
                val barW = (maxW - gap * (bars - 1)) / bars
                val heights = floatArrayOf(0.32f, 0.70f, 0.48f, 0.92f, 0.64f, 0.86f, 0.42f, 0.78f, 0.95f, 0.58f, 0.74f, 0.40f)
                val maxH = (bodyBottom - contentTop - unit * 0.12f).coerceAtLeast(16f)
                val base = bodyBottom - 4f
                heights.forEachIndexed { idx, f ->
                    val mod = if (m.isMusicActive) f else f * 0.45f
                    val bh = maxH * mod
                    val rect = RectF(pad + idx * (barW + gap), base - bh, pad + idx * (barW + gap) + barW, base)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = android.graphics.LinearGradient(
                            rect.left, rect.top, rect.left, rect.bottom,
                            if (idx % 2 == 0) tokens.glowTint else tokens.secondaryTint,
                            WidgetVisualTokens.withAlpha(tokens.primaryTint, 155),
                            android.graphics.Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRoundRect(rect, barW * 0.42f, barW * 0.42f, p)
                    // Crisp bright peak cap
                    canvas.drawCircle(rect.centerX(), (rect.top - 3f).coerceAtLeast(contentTop), (barW * 0.24f).coerceIn(1.5f, 3.2f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(180, 255, 255, 255) })
                }
            }

            "music_audio_output" -> {
                SharedIconDrawer.drawGlyph(canvas, SharedGlyph.SPEAKER, w - pad - unit * 0.13f, contentTop + (bodyBottom - contentTop) * 0.36f, unit * 0.12f, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)
                if (drawStaticText) {
                    titlePaint.textSize = (unit * 0.13f * tokens.textScale).coerceIn(10f, 24f)
                    SharedTextHelper.drawFittedText(canvas, m.outputDeviceName, ax, contentTop + (bodyBottom - contentTop) * 0.42f, maxW * 0.74f, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textSize = (unit * 0.082f * tokens.textScale).coerceIn(8.5f, 16f)
                        SharedTextHelper.drawFittedText(canvas, "Volume ${m.volumePercent}%", ax, contentTop + (bodyBottom - contentTop) * 0.70f, maxW, accentPaint)
                    }
                    SharedIconDrawer.drawProgressPill(canvas, RectF(pad, bodyBottom - 7f, w - pad, bodyBottom - 2f), m.volumePercent / 100f, tokens)
                }
            }

            else -> {
                // music_now_playing, music_controls, music_minimal, music_large, music_playlist_shortcut
                val artSize = minOf(unit * 0.25f, (bodyBottom - contentTop) * 0.78f).coerceAtLeast(20f)
                val artRect = RectF(pad, contentTop + ((bodyBottom - contentTop) - artSize) * 0.5f, pad + artSize, contentTop + ((bodyBottom - contentTop) + artSize) * 0.5f)
                SharedIconDrawer.drawGlassSubCard(canvas, artRect, unit * 0.06f, tokens, tokens.glowTint, true)
                SharedIconDrawer.drawGlyph(canvas, SharedGlyph.MUSIC, artRect.centerX(), artRect.centerY(), artSize * 0.36f, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)

                if (drawStaticText) {
                    val textLeft = artRect.right + unit * 0.06f
                    val avail = (w - pad - textLeft).coerceAtLeast(24f)
                    titlePaint.textSize = (unit * 0.115f * tokens.textScale).coerceIn(10f, 22f)
                    titlePaint.textAlign = Paint.Align.LEFT
                    val titleStr = if (widget.id == "music_playlist_shortcut") "Focus & Chill Mix" else if (m.isMusicActive) "Now Playing" else "Media Ready"
                    SharedTextHelper.drawFittedText(canvas, titleStr, textLeft, artRect.centerY() - unit * 0.02f, avail, titlePaint)
                    if (customization.showSubtitle) {
                        subPaint.textAlign = Paint.Align.LEFT
                        subPaint.textSize = (unit * 0.076f * tokens.textScale).coerceIn(8f, 15f)
                        SharedTextHelper.drawFittedText(canvas, "${m.outputDeviceName} • Vol ${m.volumePercent}%", textLeft, artRect.centerY() + unit * 0.09f, avail, subPaint)
                    }
                }
            }
        }

        if (ctrlH > 0f && mode != SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE) {
            val top = h - pad - ctrlH
            val gap = unit * 0.04f
            val bw = (maxW - gap * 2f) / 3f
            val labels = listOf("⏮", if (m.isMusicActive) "⏸" else "▶", "⏭")
            labels.forEachIndexed { idx, sym ->
                val rect = RectF(pad + idx * (bw + gap), top, pad + idx * (bw + gap) + bw, h - pad)
                SharedIconDrawer.drawGlassSubCard(canvas, rect, rect.height() * 0.45f, tokens, if (idx == 1) tokens.glowTint else null, idx == 1)
                val p = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = (ctrlH * 0.52f).coerceIn(10f, 18f); color = if (idx == 1) tokens.glowTint else tokens.fgPrimary }
                canvas.drawText(sym, rect.centerX(), rect.centerY() + p.textSize * 0.34f, p)
            }
        }
    }
}
