package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.TextPaint
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import kotlin.math.floor
import kotlin.math.min

/**
 * iOS-style productivity family: task checklist, next-task tile, note cards, pinned note,
 * reminder card and reminders list. All data comes from the live [ProductivitySnapshot].
 */
object IosProductivityWidgets {

    /** Clear red accent for overdue reminders. */
    private val OVERDUE_ACCENT = 0xFFFF453A.toInt()
    private val CHECK_DARK = 0xFF1A1526.toInt()
    private val scratchPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val scratchRect = ThreadLocal.withInitial { RectF() }
    private val scratchPath = ThreadLocal.withInitial { Path() }

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        val p = sysData.productivity
        when (widgetId) {
            "prod_todo" -> drawTodo(canvas, frame, customization, p)
            "prod_next_task" -> drawNextTask(canvas, frame, customization, p)
            "prod_quick_notes" -> drawQuickNote(canvas, frame, customization, p)
            "prod_note_card" -> drawNoteCard(canvas, frame, customization, p)
            "prod_pinned_note" -> drawPinnedNote(canvas, frame, customization, p)
            "prod_reminder_card" -> drawReminderCard(canvas, frame, customization, p)
            "prod_reminder_list" -> drawReminderList(canvas, frame, customization, p)
            "prod_habits" -> drawHabits(canvas, frame, customization, p)
            "prod_pomodoro" -> drawPomodoro(canvas, frame, customization, p)
            "prod_daily_goals" -> drawDailyGoals(canvas, frame, customization, p)
            "prod_screen_time" -> drawScreenTime(canvas, frame, customization, sysData)
            "prod_daily_planner" -> drawDailyPlanner(canvas, frame, customization, sysData)
            else -> drawTodo(canvas, frame, customization, p)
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
        val paint = tp(f, f.ch * 0.09f, color, true, spacing = 0.14f, min = 7f, max = 14f)
        IosKit.text(canvas, text.uppercase(), f.left, f.top + f.ch * 0.09f, f.cw * 0.72f, paint)
    }

    private fun headerRight(canvas: Canvas, f: IosFrame, text: String, color: Int) {
        if (text.isEmpty()) return
        IosKit.text(
            canvas, text, f.right, f.top + f.ch * 0.09f, f.cw * 0.26f,
            tp(f, f.ch * 0.085f, color, true, Paint.Align.RIGHT, 0.04f, min = 7f, max = 13f)
        )
    }

    private fun emptyMessage(
        canvas: Canvas,
        f: IosFrame,
        title: String,
        subtitle: String,
        glyph: SharedGlyph? = null,
        midY: Float = f.cy
    ) {
        val tokens = f.tokens
        if (glyph != null) {
            val r = (min(f.cw, f.ch) * 0.095f).coerceIn(8f, 20f)
            IosKit.glowDisc(canvas, f.cx, midY - f.ch * 0.14f, f.cw * 0.24f, tokens.glowTint, 0.16f)
            IosKit.glyph(canvas, glyph, f.cx, midY - f.ch * 0.16f, r, tokens, tokens.fgSecondary, tokens.glowTint)
            IosKit.text(
                canvas, title, f.cx, midY + f.ch * 0.08f, f.cw * 0.92f,
                tp(f, f.ch * 0.15f, tokens.fgPrimary, true, Paint.Align.CENTER, max = 32f)
            )
            IosKit.text(
                canvas, subtitle, f.cx, midY + f.ch * 0.23f, f.cw * 0.94f,
                tp(f, f.ch * 0.095f, tokens.fgSecondary, false, Paint.Align.CENTER)
            )
        } else {
            IosKit.text(
                canvas, title, f.cx, midY, f.cw * 0.92f,
                tp(f, f.ch * 0.16f, tokens.fgPrimary, true, Paint.Align.CENTER, max = 32f)
            )
            IosKit.text(
                canvas, subtitle, f.cx, midY + f.ch * 0.16f, f.cw * 0.94f,
                tp(f, f.ch * 0.10f, tokens.fgSecondary, false, Paint.Align.CENTER)
            )
        }
    }

    private fun contrastOn(accent: Int): Int {
        val lum = 0.299f * Color.red(accent) + 0.587f * Color.green(accent) + 0.114f * Color.blue(accent)
        return if (lum > 150f) CHECK_DARK else Color.WHITE
    }

    private fun drawCheckbox(canvas: Canvas, cx: Float, cy: Float, size: Float, checked: Boolean, tokens: WidgetVisualTokens) {
        if (size <= 1f) return
        val rect = scratchRect.get()!!
        rect.set(cx - size * 0.5f, cy - size * 0.5f, cx + size * 0.5f, cy + size * 0.5f)
        val r = size * 0.30f
        val paint = scratchPaint.get()!!
        if (checked) {
            paint.style = Paint.Style.FILL
            paint.color = tokens.glowTint
            canvas.drawRoundRect(rect, r, r, paint)
            val path = scratchPath.get()!!
            path.reset()
            path.moveTo(cx - size * 0.24f, cy + size * 0.02f)
            path.lineTo(cx - size * 0.06f, cy + size * 0.20f)
            path.lineTo(cx + size * 0.26f, cy - size * 0.18f)
            paint.style = Paint.Style.STROKE
            paint.color = contrastOn(tokens.glowTint)
            paint.strokeWidth = (size * 0.11f).coerceAtLeast(1.4f)
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            canvas.drawPath(path, paint)
            paint.strokeCap = Paint.Cap.BUTT
            paint.strokeJoin = Paint.Join.MITER
        } else {
            paint.style = Paint.Style.STROKE
            paint.color = WidgetVisualTokens.withAlpha(tokens.fgSecondary, 190)
            paint.strokeWidth = (size * 0.09f).coerceAtLeast(1.3f)
            canvas.drawRoundRect(rect, r, r, paint)
            paint.strokeWidth = 0f
        }
    }

    private fun drawPin(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        if (r <= 1f) return
        val paint = scratchPaint.get()!!
        paint.style = Paint.Style.FILL
        paint.color = color
        canvas.drawCircle(cx, cy - r * 0.40f, r * 0.60f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (r * 0.26f).coerceAtLeast(1f)
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(cx, cy - r * 0.05f, cx, cy + r * 0.95f, paint)
        paint.strokeCap = Paint.Cap.BUTT
        paint.strokeWidth = 0f
    }

    // ------------------------------------------------------------------
    // PROD_TODO — MEDIUM: progress ring rail + tappable task checklist
    // ------------------------------------------------------------------
    private fun drawTodo(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val tasks = IosFormat.todoList(p)
        val total = tasks.size
        val done = tasks.count { it.isDone }
        val fraction = IosFormat.todoFraction(p)

        header(canvas, f, c, "Tasks", tokens.glowTint)
        if (total > 3) headerRight(canvas, f, "+${total - 3} more", tokens.fgSecondary)

        if (total == 0) {
            emptyMessage(
                canvas, f,
                title = "No tasks yet",
                subtitle = "Tap Customize or the widget to add one",
                glyph = SharedGlyph.CHECK,
                midY = f.cy + if (c.showHeader) f.ch * 0.04f else 0f
            )
            return
        }

        val railW = f.cw * 0.28f
        val ringCx = f.left + railW * 0.50f
        val ringCy = f.top + f.ch * 0.48f
        val ringR = min(railW * 0.30f, f.ch * 0.23f).coerceAtLeast(10f)
        val ringStroke = (ringR * 0.22f).coerceAtLeast(2.5f)
        IosKit.glowDisc(canvas, ringCx, ringCy, ringR * 1.45f, tokens.glowTint, 0.14f)
        IosMetricDraw.ring(canvas, ringCx, ringCy, ringR, ringStroke, fraction, tokens, tokens.glowTint)
        val donePaint = tp(f, ringR * 0.72f, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, min = 10f, max = 36f)
        IosKit.text(canvas, "$done", ringCx, ringCy + donePaint.textSize * 0.10f, ringR * 1.5f, donePaint)
        val ofPaint = tp(f, ringR * 0.34f, tokens.fgSecondary, true, Paint.Align.CENTER, 0.06f, min = 7f, max = 14f)
        IosKit.text(canvas, "OF $total", ringCx, ringCy + ringR * 0.60f, ringR * 1.6f, ofPaint)
        if (c.showSubtitle) {
            IosKit.text(
                canvas, IosFormat.todoProgressLabel(p), ringCx, f.bottom, railW * 1.25f,
                tp(f, f.ch * 0.072f, tokens.fgSecondary, false, Paint.Align.CENTER, 0f, min = 7f, max = 13f)
            )
        }

        val divX = f.left + railW
        IosKit.line(
            canvas, divX, f.top + f.ch * 0.06f, divX, f.bottom - f.ch * 0.03f,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 58), 1.1f
        )

        val x0 = divX + f.cw * 0.04f
        val colW = (f.right - x0).coerceAtLeast(10f)
        val rowsTop = if (c.showHeader) f.top + f.ch * 0.15f else f.top
        val rowH = ((f.bottom - rowsTop) / 3f).coerceAtLeast(8f)
        val gap = rowH * 0.08f
        val visible = tasks.take(3)

        visible.forEachIndexed { i, task ->
            val top = rowsTop + rowH * i
            val rect = RectF(x0, top + gap * 0.5f, f.right, top + rowH - gap * 0.5f)
            IosKit.panel(
                canvas, rect, tokens,
                radius = (rect.height() * 0.26f).coerceIn(6f, 18f),
                accentTint = if (!task.isDone) tokens.glowTint else null,
                fillAlpha = if (task.isDone) 0.55f else 0.90f,
                strokeWidth = 1f
            )
            val boxSize = (rect.height() * 0.42f).coerceIn(9f, 26f)
            val boxCx = rect.left + rect.height() * 0.44f
            val cy = rect.centerY()
            drawCheckbox(canvas, boxCx, cy, boxSize, task.isDone, tokens)
            val textX = boxCx + boxSize * 0.5f + f.unit * 0.035f
            val textW = (rect.right - textX - rect.height() * 0.30f).coerceAtLeast(8f)
            val titlePaint = tp(f, rect.height() * 0.31f, if (task.isDone) tokens.fgMuted else tokens.fgPrimary, !task.isDone, max = 22f)
            if (task.isDone) {
                titlePaint.isStrikeThruText = true
                titlePaint.alpha = 190
            }
            val label = task.title.trim().ifEmpty { "Untitled task" }
            IosKit.text(canvas, label, textX, cy + titlePaint.textSize * 0.35f, textW, titlePaint)
        }
    }

    // ------------------------------------------------------------------
    // PROD_NEXT_TASK — SMALL: single next task + count bar
    // ------------------------------------------------------------------
    private fun drawNextTask(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val tasks = IosFormat.todoList(p)
        val total = tasks.size
        val done = tasks.count { it.isDone }
        val next = IosFormat.pendingTodo(p)

        if (next == null) {
            if (total == 0) {
                header(canvas, f, c, "Next task", tokens.fgSecondary)
                emptyMessage(
                    canvas, f,
                    title = "No tasks yet",
                    subtitle = "Tap Customize to add tasks",
                    glyph = SharedGlyph.CHECK,
                    midY = f.cy + if (c.showHeader) f.ch * 0.04f else 0f
                )
            } else {
                header(canvas, f, c, "Next task", tokens.glowTint)
                emptyMessage(
                    canvas, f,
                    title = "All done",
                    subtitle = "${done} of $total done",
                    glyph = SharedGlyph.TROPHY,
                    midY = f.cy + if (c.showHeader) f.ch * 0.04f else 0f
                )
            }
            return
        }

        header(canvas, f, c, "Next task", tokens.glowTint)
        val pinR = (min(f.cw, f.ch) * 0.06f).coerceIn(6f, 12f)
        IosKit.glyph(canvas, SharedGlyph.CHECK, f.right - pinR, f.top + f.ch * 0.085f, pinR, tokens, tokens.fgSecondary, tokens.glowTint)

        val boxSize = (f.ch * 0.135f).coerceIn(12f, 28f)
        val indent = boxSize + f.cw * 0.035f
        val titlePaint = tp(f, f.ch * 0.165f, tokens.fgPrimary, true, min = 10f, max = 28f)
        val titleW = (f.cw - indent).coerceAtLeast(20f)
        val progressTop = f.bottom - f.ch * 0.14f
        val titleTop = f.top + f.ch * 0.22f
        val titleLh = titlePaint.textSize * 1.14f
        val maxLines = floor((progressTop - titleTop) / titleLh).toInt().coerceIn(1, 3)
        val lines = IosFormat.wrapText(next.title.trim().ifEmpty { "Untitled task" }, titlePaint, titleW, maxLines)
        val boxCy = titleTop + titlePaint.textSize * 0.42f
        drawCheckbox(canvas, f.left + boxSize * 0.5f, boxCy, boxSize, false, tokens)
        var y = titleTop + titlePaint.textSize * 0.92f
        for (line in lines) {
            IosKit.text(canvas, line, f.left + indent, y, titleW, titlePaint)
            y += titleLh
        }

        val progressPaint = tp(f, f.ch * 0.085f, tokens.fgSecondary, true, spacing = 0.03f, min = 7f, max = 15f)
        IosKit.text(canvas, IosFormat.todoProgressLabel(p), f.left, progressTop, f.cw * 0.92f, progressPaint)
        val barH = (f.ch * 0.045f).coerceIn(3f, 8f)
        val barRect = RectF(f.left, f.bottom - barH, f.right, f.bottom)
        IosMetricDraw.bar(canvas, barRect, IosFormat.todoFraction(p), tokens, tokens.glowTint)
    }

    // ------------------------------------------------------------------
    // PROD_QUICK_NOTES — SMALL: paper-like quick note with latest text
    // ------------------------------------------------------------------
    private fun drawQuickNote(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val note = IosFormat.noteText(p)
        header(canvas, f, c, "Quick note", if (note.isEmpty()) tokens.fgSecondary else tokens.glowTint)
        if (p.isNotePinned && note.isNotEmpty()) {
            val pinR = (min(f.cw, f.ch) * 0.06f).coerceIn(6f, 12f)
            drawPin(canvas, f.right - pinR * 0.5f, f.top + f.ch * 0.08f, pinR, tokens.glowTint)
        }

        val paperTop = if (c.showHeader) f.top + f.ch * 0.15f else f.top
        val paper = RectF(f.left, paperTop, f.right, f.bottom)
        IosKit.panel(
            canvas, paper, tokens,
            radius = (min(paper.width(), paper.height()) * 0.13f).coerceIn(8f, 22f),
            accentTint = null,
            fillAlpha = 0.92f
        )

        if (note.isEmpty()) {
            val titlePaint = tp(f, f.ch * 0.15f, tokens.fgPrimary, true, Paint.Align.CENTER, max = 26f)
            IosKit.text(canvas, "No note yet", paper.centerX(), paper.centerY() - f.ch * 0.01f, paper.width() * 0.84f, titlePaint)
            IosKit.text(
                canvas, "Tap Customize to write", paper.centerX(), paper.centerY() + f.ch * 0.14f, paper.width() * 0.86f,
                tp(f, f.ch * 0.092f, tokens.fgSecondary, false, Paint.Align.CENTER, max = 16f)
            )
            return
        }

        val pad = (min(paper.width(), paper.height()) * 0.085f).coerceIn(8f, 18f)
        val innerLeft = paper.left + pad
        val innerRight = paper.right - pad
        val innerTop = paper.top + pad * 0.9f
        val innerBottom = paper.bottom - pad * 0.85f

        val quotePaint = tp(f, f.ch * 0.26f, WidgetVisualTokens.withAlpha(tokens.glowTint, 120), true, Paint.Align.LEFT, 0f, min = 16f, max = 44f)
        IosKit.text(canvas, "\u201C", innerLeft, innerTop + quotePaint.textSize * 0.72f, pad * 1.4f, quotePaint)

        val textX = innerLeft + quotePaint.textSize * 0.62f
        val textW = (innerRight - textX).coerceAtLeast(16f)
        val textSize = f.ch * 0.135f
        val bodyPaint = tp(f, textSize, tokens.fgPrimary, false, Paint.Align.LEFT, 0.005f, min = 9f, max = 22f)
        val lineH = bodyPaint.textSize * 1.28f
        val textTop = innerTop + bodyPaint.textSize * 0.10f
        val maxLines = floor((innerBottom - textTop) / lineH).toInt().coerceIn(1, 5)
        val lines = IosFormat.wrapText(note, bodyPaint, textW, maxLines)
        var y = textTop + bodyPaint.textSize * 0.92f
        for (line in lines) {
            IosKit.text(canvas, line, textX, y, textW, bodyPaint)
            y += lineH
        }
        if (lines.isNotEmpty()) {
            val ruleY = (innerBottom - (maxLines - lines.size) * lineH).coerceAtLeast(y)
            IosKit.line(
                canvas, innerLeft, ruleY.coerceAtMost(innerBottom), innerRight, ruleY.coerceAtMost(innerBottom),
                WidgetVisualTokens.withAlpha(tokens.glowTint, 70), 1.2f
            )
        }
    }

    // ------------------------------------------------------------------
    // PROD_NOTE_CARD — MEDIUM: single paper-like glass note card
    // ------------------------------------------------------------------
    private fun drawNoteCard(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val note = IosFormat.noteText(p)

        val card = RectF(f.left, f.top, f.right, f.bottom)
        IosKit.panel(
            canvas, card, tokens,
            radius = (min(card.width(), card.height()) * 0.11f).coerceIn(10f, 26f),
            accentTint = null,
            fillAlpha = 0.94f
        )
        val padX = (min(card.width(), card.height()) * 0.075f).coerceIn(10f, 22f)
        val padY = padX * 0.82f
        val innerLeft = card.left + padX
        val innerRight = card.right - padX
        val innerTop = card.top + padY
        val innerBottom = card.bottom - padY

        val label = if (p.isNotePinned && note.isNotEmpty()) "Pinned note" else "Note"
        val labelSize = f.ch * 0.075f
        val labelPaint = tp(f, labelSize, tokens.glowTint, true, Paint.Align.LEFT, 0.16f, min = 7f, max = 14f)
        if (c.showHeader) {
            IosKit.text(canvas, label.uppercase(), innerLeft, innerTop + labelPaint.textSize * 0.9f, (innerRight - innerLeft) * 0.7f, labelPaint)
        }
        if (p.isNotePinned && note.isNotEmpty()) {
            val pinR = (labelSize * 1.1f).coerceIn(6f, 11f)
            drawPin(canvas, innerRight - pinR * 0.5f, innerTop + labelR(pinR), pinR, tokens.glowTint)
        }

        if (note.isEmpty()) {
            val midY = (innerTop + innerBottom) * 0.5f
            IosKit.text(
                canvas, "No note yet", innerLeft, midY - f.ch * 0.02f, innerRight - innerLeft,
                tp(f, f.ch * 0.155f, tokens.fgPrimary, true, max = 30f)
            )
            IosKit.text(
                canvas, "Tap Customize to write your first glass note", innerLeft, midY + f.ch * 0.13f, innerRight - innerLeft,
                tp(f, f.ch * 0.092f, tokens.fgSecondary, false, max = 18f)
            )
            val ruleGap = f.ch * 0.085f
            for (i in 0 until 2) {
                val y = innerBottom - ruleGap * (1 - i) * 0.9f
                IosKit.line(
                    canvas, innerLeft, y, innerRight, y,
                    WidgetVisualTokens.withAlpha(tokens.fgMuted, 42), 1f
                )
            }
            return
        }

        val textTop = innerTop + if (c.showHeader) labelPaint.textSize * 1.9f else 0f
        val ruleW = (card.width() * 0.010f).coerceIn(2f, 4f)
        IosKit.panel(
            canvas, RectF(innerLeft, textTop, innerLeft + ruleW, innerBottom), tokens, ruleW * 0.5f,
            accentTint = tokens.glowTint, strokeWidth = 0f
        )
        val textX = innerLeft + ruleW + card.width() * 0.032f
        val textW = (innerRight - textX).coerceAtLeast(20f)
        val bodyPaint = tp(f, f.ch * 0.145f, tokens.fgPrimary, false, Paint.Align.LEFT, 0.005f, min = 9f, max = 26f)
        val lineH = bodyPaint.textSize * 1.30f
        val maxLines = floor((innerBottom - textTop) / lineH).toInt().coerceIn(1, 5)
        val lines = IosFormat.wrapText(note, bodyPaint, textW, maxLines)
        var y = textTop + bodyPaint.textSize * 0.95f
        for (line in lines) {
            IosKit.text(canvas, line, textX, y, textW, bodyPaint)
            y += lineH
        }
    }

    private fun labelR(pinR: Float): Float = pinR * 1.15f

    // ------------------------------------------------------------------
    // PROD_PINNED_NOTE — WIDE: pinned marker + latest saved note text
    // ------------------------------------------------------------------
    private fun drawPinnedNote(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val note = IosFormat.noteText(p)
        val pinned = p.isNotePinned && note.isNotEmpty()

        val card = RectF(f.left, f.top, f.right, f.bottom)
        IosKit.panel(
            canvas, card, tokens,
            radius = (min(card.width(), card.height()) * 0.13f).coerceIn(9f, 22f),
            accentTint = null,
            fillAlpha = 0.94f
        )
        val padX = (min(card.width(), card.height()) * 0.07f).coerceIn(9f, 20f)
        val padY = padX * 0.65f
        val innerLeft = card.left + padX
        val innerRight = card.right - padX
        val innerTop = card.top + padY
        val innerBottom = card.bottom - padY

        if (note.isEmpty()) {
            val pinR = (f.ch * 0.085f).coerceIn(6f, 12f)
            drawPin(canvas, innerLeft + pinR * 0.5f, innerTop + pinR * 1.15f, pinR, tokens.glowTint)
            val textX = innerLeft + pinR * 1.6f
            val midY = (innerTop + innerBottom) * 0.5f
            IosKit.text(
                canvas, "No pinned note", textX, midY - f.ch * 0.03f, innerRight - textX,
                tp(f, f.ch * 0.17f, tokens.fgPrimary, true, max = 28f)
            )
            IosKit.text(
                canvas, "Tap Customize to pin a note", textX, midY + f.ch * 0.15f, innerRight - textX,
                tp(f, f.ch * 0.10f, tokens.fgSecondary, false, max = 16f)
            )
            return
        }

        val labelText = if (pinned) "Pinned note" else "Latest note"
        val labelSize = (f.ch * 0.105f).coerceIn(7f, 13f)
        val labelPaint = tp(f, labelSize, tokens.glowTint, true, Paint.Align.LEFT, 0.16f, min = 7f, max = 13f)
        if (c.showHeader) {
            IosKit.text(canvas, labelText.uppercase(), innerLeft, innerTop + labelPaint.textSize * 0.95f, (innerRight - innerLeft) * 0.5f, labelPaint)
        }
        if (pinned) {
            val pinR = (labelSize * 0.9f).coerceIn(5f, 10f)
            drawPin(canvas, innerRight - pinR * 0.5f, innerTop + labelR(pinR), pinR, tokens.glowTint)
        }

        val textTop = innerTop + if (c.showHeader) labelPaint.textSize * 1.55f else 0f
        val textW = innerRight - innerLeft
        val bodyPaint = tp(f, f.ch * 0.185f, tokens.fgPrimary, false, Paint.Align.LEFT, 0.005f, min = 9f, max = 24f)
        val lineH = bodyPaint.textSize * 1.18f
        val maxLines = floor((innerBottom - textTop) / lineH).toInt().coerceIn(1, 2)
        val lines = IosFormat.wrapText(note, bodyPaint, textW, maxLines)
        var y = textTop + bodyPaint.textSize * 0.92f
        for (line in lines) {
            IosKit.text(canvas, line, innerLeft, y, textW, bodyPaint)
            y += lineH
        }
    }

    // ------------------------------------------------------------------
    // PROD_REMINDER_CARD — PILL: next reminder with relative time + overdue accent
    // ------------------------------------------------------------------
    private fun drawReminderCard(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val now = System.currentTimeMillis()
        val next = IosFormat.nextReminder(p.reminders)
        header(canvas, f, c, "Reminder", tokens.fgSecondary)

        if (next == null) {
            emptyMessage(
                canvas, f,
                title = "No reminders",
                subtitle = "Tap Customize to add one",
                glyph = null,
                midY = f.cy + if (c.showHeader) f.ch * 0.05f else 0f
            )
            return
        }

        val overdue = IosFormat.isOverdue(next.dueAtMs, now, next.isDone)
        val accent = when {
            overdue -> OVERDUE_ACCENT
            next.isDone -> tokens.fgMuted
            else -> tokens.glowTint
        }
        val rel = IosFormat.relativeReminder(next.dueAtMs, now, next.isDone)
        val clock = IosFormat.reminderTime(next.dueAtMs)

        val paint = scratchPaint.get()!!
        val toggleR = (min(f.cw, f.ch) * 0.11f).coerceIn(10f, 22f)
        val toggleCx = f.right - toggleR
        val toggleCy = if (f.isWide) f.cy else f.top + f.ch * 0.22f
        if (next.isDone) {
            paint.style = Paint.Style.FILL
            paint.color = tokens.glowTint
            canvas.drawCircle(toggleCx, toggleCy, toggleR, paint)
            val path = scratchPath.get()!!
            path.reset()
            path.moveTo(toggleCx - toggleR * 0.42f, toggleCy + toggleR * 0.02f)
            path.lineTo(toggleCx - toggleR * 0.10f, toggleCy + toggleR * 0.34f)
            path.lineTo(toggleCx + toggleR * 0.44f, toggleCy - toggleR * 0.30f)
            paint.style = Paint.Style.STROKE
            paint.color = contrastOn(tokens.glowTint)
            paint.strokeWidth = (toggleR * 0.22f).coerceAtLeast(1.8f)
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            canvas.drawPath(path, paint)
            paint.strokeCap = Paint.Cap.BUTT
            paint.strokeJoin = Paint.Join.MITER
        } else {
            paint.style = Paint.Style.STROKE
            paint.color = accent
            paint.strokeWidth = (toggleR * 0.20f).coerceAtLeast(1.8f)
            canvas.drawCircle(toggleCx, toggleCy, toggleR, paint)
            if (overdue) {
                paint.style = Paint.Style.FILL
                paint.color = OVERDUE_ACCENT
                canvas.drawCircle(toggleCx, toggleCy, toggleR * 0.42f, paint)
            }
        }

        val iconR = (min(f.cw, f.ch) * 0.085f).coerceIn(8f, 16f)
        val iconCx = f.left + iconR * 1.15f
        val iconCy = if (c.showHeader) f.top + f.ch * 0.52f else f.cy
        IosKit.glowDisc(canvas, iconCx, iconCy, iconR * 2.0f, if (overdue) OVERDUE_ACCENT else tokens.glowTint, 0.16f)
        IosKit.glyph(
            canvas, if (next.isDone) SharedGlyph.CHECK else SharedGlyph.CLOCK, iconCx, iconCy,
            iconR, tokens, if (overdue) OVERDUE_ACCENT else tokens.glowTint, if (overdue) OVERDUE_ACCENT else tokens.glowTint
        )

        val contentLeft = iconCx + iconR * 1.65f + f.cw * 0.025f
        val contentRight = toggleCx - toggleR - f.cw * 0.04f
        val contentW = (contentRight - contentLeft).coerceAtLeast(30f)
        val titleTop = if (c.showHeader) f.top + f.ch * 0.17f else f.top + f.ch * 0.05f
        val bottomRowH = f.ch * 0.16f
        val titlePaint = tp(f, f.ch * 0.17f, tokens.fgPrimary, true, min = 9f, max = 28f)
        val titleLh = titlePaint.textSize * 1.12f
        val maxLines = floor(((f.bottom - bottomRowH) - titleTop) / titleLh).toInt().coerceIn(1, 2)
        val titleLines = IosFormat.wrapText(next.title.trim().ifEmpty { "Untitled reminder" }, titlePaint, contentW, maxLines)
        var y = titleTop + titlePaint.textSize * 0.92f
        for (line in titleLines) {
            IosKit.text(canvas, line, contentLeft, y, contentW, titlePaint)
            y += titleLh
        }

        val relPaint = tp(f, f.ch * 0.10f, accent, true, Paint.Align.LEFT, 0.08f, min = 8f, max = 17f)
        val relBaseline = f.bottom
        if (overdue && !next.isDone) {
            val dotR = (relPaint.textSize * 0.22f).coerceAtLeast(2f)
            paint.style = Paint.Style.FILL
            paint.color = OVERDUE_ACCENT
            canvas.drawCircle(contentLeft + dotR, relBaseline - relPaint.textSize * 0.33f, dotR, paint)
            IosKit.text(canvas, rel.uppercase(), contentLeft + dotR * 3f, relBaseline, contentW * 0.62f, relPaint)
        } else {
            IosKit.text(canvas, rel.uppercase(), contentLeft, relBaseline, contentW * 0.62f, relPaint)
        }
        if (clock.isNotEmpty()) {
            IosKit.text(
                canvas, clock, contentRight, relBaseline, contentW * 0.36f,
                tp(f, f.ch * 0.092f, tokens.fgSecondary, false, Paint.Align.RIGHT, max = 15f)
            )
        }
        paint.strokeWidth = 0f
    }

    // ------------------------------------------------------------------
    // PROD_REMINDER_LIST — MEDIUM: upcoming reminders with relative time
    // ------------------------------------------------------------------
    private fun drawReminderList(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val now = System.currentTimeMillis()
        val reminders = p.reminders
        header(canvas, f, c, "Reminders", tokens.fgSecondary)
        if (reminders.size > 3) headerRight(canvas, f, "+${reminders.size - 3} more", tokens.fgSecondary)

        if (reminders.isEmpty()) {
            emptyMessage(
                canvas, f,
                title = "No reminders",
                subtitle = "Tap Customize to add one",
                glyph = SharedGlyph.CLOCK,
                midY = f.cy + if (c.showHeader) f.ch * 0.04f else 0f
            )
            return
        }

        val rowsTop = if (c.showHeader) f.top + f.ch * 0.155f else f.top
        val rowH = ((f.bottom - rowsTop) / 3f).coerceAtLeast(8f)
        val gap = (rowH * 0.09f).coerceAtLeast(2f)
        val visible = reminders.take(3)
        val paint = scratchPaint.get()!!
        val path = scratchPath.get()!!

        visible.forEachIndexed { i, entry ->
            val top = rowsTop + rowH * i
            val rect = scratchRect.get()!!.also { it.set(f.left, top + gap * 0.5f, f.right, top + rowH - gap * 0.5f) }
            val overdue = IosFormat.isOverdue(entry.dueAtMs, now, entry.isDone)
            val accent = when {
                overdue -> OVERDUE_ACCENT
                entry.isDone -> tokens.fgSecondary
                else -> tokens.fgPrimary
            }
            IosKit.panel(
                canvas, rect, tokens,
                radius = (rect.height() * 0.26f).coerceIn(6f, 18f),
                accentTint = when {
                    overdue -> OVERDUE_ACCENT
                    !entry.isDone -> tokens.glowTint
                    else -> null
                },
                fillAlpha = if (entry.isDone) 0.55f else 0.90f,
                strokeWidth = if (overdue) 1.4f else 1f
            )
            val cy = rect.centerY()
            val markR = (rect.height() * 0.16f).coerceIn(4f, 10f)
            val markCx = rect.left + rect.height() * 0.36f
            if (entry.isDone) {
                paint.style = Paint.Style.FILL
                paint.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 190)
                canvas.drawCircle(markCx, cy, markR, paint)
                path.reset()
                path.moveTo(markCx - markR * 0.45f, cy + markR * 0.02f)
                path.lineTo(markCx - markR * 0.10f, cy + markR * 0.36f)
                path.lineTo(markCx + markR * 0.48f, cy - markR * 0.32f)
                paint.style = Paint.Style.STROKE
                paint.color = contrastOn(tokens.glowTint)
                paint.strokeWidth = (markR * 0.42f).coerceAtLeast(1.4f)
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeJoin = Paint.Join.ROUND
                canvas.drawPath(path, paint)
                paint.strokeCap = Paint.Cap.BUTT
                paint.strokeJoin = Paint.Join.MITER
            } else if (overdue) {
                paint.style = Paint.Style.FILL
                paint.color = OVERDUE_ACCENT
                canvas.drawCircle(markCx, cy, markR, paint)
            } else {
                paint.style = Paint.Style.STROKE
                paint.color = tokens.glowTint
                paint.strokeWidth = (markR * 0.42f).coerceAtLeast(1.5f)
                canvas.drawCircle(markCx, cy, markR, paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(markCx, cy, markR * 0.40f, paint)
            }

            val rel = IosFormat.relativeReminder(entry.dueAtMs, now, entry.isDone)
            val relSize = (rect.height() * 0.23f).coerceIn(8f, 16f)
            val relPaint = tp(f, relSize, accent, true, Paint.Align.RIGHT, 0.03f, min = 8f, max = 16f)
            val relW = min(rect.width() * 0.34f, relPaint.measureText(rel.uppercase()) + 2f).coerceAtLeast(rect.width() * 0.22f)
            IosKit.text(canvas, rel.uppercase(), rect.right - rect.height() * 0.30f, cy + relPaint.textSize * 0.34f, relW + 2f, relPaint)

            val textX = markCx + markR + rect.height() * 0.26f
            val textW = (rect.right - rect.height() * 0.26f - relW - textX - rect.height() * 0.16f).coerceAtLeast(12f)
            val titlePaint = tp(f, (rect.height() * 0.28f).coerceIn(8.5f, 20f), if (entry.isDone) tokens.fgSecondary else tokens.fgPrimary, !entry.isDone, max = 20f)
            if (entry.isDone) {
                titlePaint.isStrikeThruText = true
                titlePaint.alpha = 190
            }
            val title = entry.title.trim().ifEmpty { "Untitled reminder" }
            val titleBaseline = if (rect.height() >= 38f && entry.dueAtMs > 0L) cy - rect.height() * 0.06f else cy + titlePaint.textSize * 0.35f
            IosKit.text(canvas, title, textX, titleBaseline, textW, titlePaint)
            val clock = IosFormat.reminderTime(entry.dueAtMs)
            if (rect.height() >= 38f && clock.isNotEmpty()) {
                IosKit.text(
                    canvas, clock, textX, cy + rect.height() * 0.27f, textW,
                    tp(f, (rect.height() * 0.20f).coerceIn(7f, 13f), tokens.fgSecondary, false, max = 13f)
                )
            }
        }
        paint.strokeWidth = 0f
    }

    /** Habits checklist: three rows with check state and streak count. */
    private fun drawHabits(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val rows = p.habits.take(3)
        val done = rows.count { it.completedToday }
        header(canvas, f, c, "Habits", tokens.glowTint)
        headerRight(canvas, f, if (rows.isEmpty()) "" else "$done/${rows.size}", tokens.fgSecondary)
        if (rows.isEmpty()) {
            emptyMessage(canvas, f, "No habits yet", "Add habits in the app to track streaks", SharedGlyph.SPARKLE)
            return
        }
        val rowsTop = if (c.showHeader) f.top + f.ch * 0.15f else f.top
        val rowH = ((f.bottom - rowsTop) / 3f).coerceAtLeast(8f)
        val gap = rowH * 0.09f
        rows.forEachIndexed { i, h ->
            val top = rowsTop + rowH * i
            val rect = RectF(f.left, top + gap * 0.5f, f.right, top + rowH - gap * 0.5f)
            val isDone = h.completedToday
            IosKit.panel(
                canvas, rect, tokens,
                radius = (rect.height() * 0.26f).coerceIn(6f, 18f),
                accentTint = if (isDone) tokens.glowTint else null,
                fillAlpha = if (isDone) 0.55f else 0.90f,
                strokeWidth = 1f
            )
            val cy = rect.centerY()
            val box = (rect.height() * 0.40f).coerceIn(8f, 24f)
            val boxCx = rect.left + rect.height() * 0.42f
            drawCheckbox(canvas, boxCx, cy, box, isDone, tokens)
            val note = "${h.streakDays.coerceAtLeast(0)}d"
            val notePaint = tp(
                f, (rect.height() * 0.24f).coerceIn(7.5f, 15f),
                if (isDone) tokens.fgSecondary else tokens.glowTint, true, Paint.Align.RIGHT, 0.02f, min = 7.5f, max = 15f
            )
            val noteW = min(rect.width() * 0.28f, notePaint.measureText(note) + 4f).coerceAtLeast(rect.height() * 0.40f)
            IosKit.text(canvas, note, rect.right - rect.height() * 0.24f, cy + notePaint.textSize * 0.35f, noteW, notePaint)
            val textX = boxCx + box * 0.5f + f.unit * 0.035f
            val textW = (rect.right - rect.height() * 0.24f - noteW - textX - rect.height() * 0.12f).coerceAtLeast(10f)
            val titlePaint = tp(
                f, (rect.height() * 0.28f).coerceIn(8.5f, 20f),
                if (isDone) tokens.fgSecondary else tokens.fgPrimary, !isDone, max = 20f
            )
            if (isDone) titlePaint.alpha = 200
            IosKit.text(canvas, h.title.trim().ifEmpty { "Habit" }, textX, cy + titlePaint.textSize * 0.35f, textW, titlePaint)
        }
    }

    /** Pomodoro focus timer with countdown ring and today's session count. */
    private fun drawPomodoro(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val pom = p.pomodoro
        val sec = IosTimeWidgets.focusRemainingSeconds(pom)
        val frac = IosTimeWidgets.focusFraction(pom)
        val label = IosTimeWidgets.focusStateLabel(pom)
        header(canvas, f, c, "Pomodoro", tokens.glowTint)
        headerRight(canvas, f, label, if (pom.isRunning) tokens.glowTint else tokens.fgSecondary)
        val ringR = min(f.ch * 0.31f, f.cw * 0.17f).coerceAtLeast(12f)
        val ringCx = f.right - ringR - f.cw * 0.02f
        val ringCy = f.top + f.ch * 0.55f
        val stroke = (ringR * 0.20f).coerceAtLeast(2.4f)
        IosKit.glowDisc(canvas, ringCx, ringCy, ringR * 1.5f, tokens.glowTint, 0.15f)
        IosMetricDraw.ring(canvas, ringCx, ringCy, ringR, stroke, frac, tokens, tokens.glowTint)
        IosKit.glyph(canvas, SharedGlyph.CLOCK, ringCx, ringCy, ringR * 0.36f, tokens)
        val leftW = (ringCx - ringR - f.left - f.cw * 0.04f).coerceAtLeast(24f)
        val timeText = IosTimeWidgets.formatCountdown(sec)
        val timePaint = tp(f, f.ch * 0.34f, tokens.fgPrimary, true, spacing = -0.02f, min = 14f, max = 64f)
        val timeSize = timePaint.textSize
        val timeBaseline = f.top + f.ch * 0.50f
        IosKit.text(canvas, timeText, f.left, timeBaseline, leftW, timePaint)
        if (c.showSubtitle) {
            IosKit.text(
                canvas, "${pom.completedSessionsToday} sessions today", f.left, timeBaseline + timeSize * 0.52f, leftW,
                tp(f, f.ch * 0.095f, tokens.fgSecondary, false, max = 18f)
            )
        }
        val barTop = (timeBaseline + timeSize * 0.72f).coerceAtMost(f.bottom - f.ch * 0.08f)
        val barRect = scratchRect.get()!!.also { it.set(f.left, barTop, f.left + leftW, barTop + (f.ch * 0.055f).coerceIn(3f, 8f)) }
        IosMetricDraw.bar(canvas, barRect, frac, tokens, tokens.glowTint)
    }

    /** Daily goals: completion count with a double progress ring and a goals breakdown. */
    private fun drawDailyGoals(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val total = p.dailyGoalsTotal.coerceAtLeast(0)
        val done = p.dailyGoalsCompleted.coerceIn(0, maxOf(total, p.dailyGoalsCompleted)).coerceAtLeast(0)
        val frac = if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
        header(canvas, f, c, "Daily Goals", tokens.glowTint)
        headerRight(canvas, f, "${(frac * 100).toInt()}%", tokens.fgSecondary)
        val rowsTop = if (c.showHeader) f.top + f.ch * 0.16f else f.top
        val rightW = f.cw * 0.42f
        val rightX = f.right - rightW
        val ringR = min((f.bottom - rowsTop) * 0.40f, (f.cw - rightW) * 0.34f).coerceAtLeast(12f)
        val ringCx = f.left + (f.cw - rightW) * 0.46f
        val ringCy = rowsTop + (f.bottom - rowsTop) * 0.48f
        IosKit.glowDisc(canvas, ringCx, ringCy, ringR * 1.5f, tokens.glowTint, 0.16f)
        IosMetricDraw.ring(canvas, ringCx, ringCy, ringR, (ringR * 0.16f).coerceAtLeast(2.4f), frac, tokens, tokens.glowTint)
        val innerR = ringR * 0.74f
        IosMetricDraw.ring(canvas, ringCx, ringCy, innerR, (innerR * 0.12f).coerceAtLeast(1.6f), (frac + 0.15f).coerceAtMost(1f), tokens, tokens.secondaryTint)
        IosKit.glyph(canvas, SharedGlyph.TROPHY, ringCx, ringCy - ringR * 0.30f, ringR * 0.24f, tokens, tokens.glowTint, tokens.glowTint)
        val hero = "$done/$total"
        val heroPaint = tp(f, ringR * 0.52f, tokens.fgPrimary, true, Paint.Align.CENTER, min = 9f, max = 30f)
        IosKit.text(canvas, hero, ringCx, ringCy + heroPaint.textSize * 0.95f, ringR * 1.60f, heroPaint)
        if (c.showSubtitle) {
            IosKit.text(
                canvas, "COMPLETE", ringCx, f.bottom, ringR * 2.4f,
                tp(f, (f.ch * 0.075f).coerceIn(6.5f, 11f), tokens.fgSecondary, true, Paint.Align.CENTER, 0.08f, min = 6.5f, max = 11f)
            )
        }

        val taskFrac = if (p.todos.isNotEmpty()) p.todos.count { it.isDone }.toFloat() / p.todos.size else 0f
        val habitFrac = if (p.habits.isNotEmpty()) p.habits.count { it.completedToday }.toFloat() / p.habits.size else 0f
        val waterFrac = if (p.waterGoalMl > 0) (p.waterMl.toFloat() / p.waterGoalMl).coerceIn(0f, 1f) else 0f
        val labels = arrayOf("Tasks", "Habits", "Water")
        val fracs = floatArrayOf(taskFrac, habitFrac, waterFrac)
        val rowH = (f.bottom - rowsTop) / 3f
        val barH = (rowH * 0.16f).coerceIn(2.5f, 6f)
        val labelPaint = tp(f, (rowH * 0.32f).coerceIn(7f, 13f), tokens.fgSecondary, true, Paint.Align.LEFT, 0.03f, min = 7f, max = 13f)
        val valuePaint = tp(f, (rowH * 0.32f).coerceIn(7f, 13f), tokens.fgPrimary, true, Paint.Align.RIGHT, 0.02f, min = 7f, max = 13f)
        val paint = scratchPaint.get()!!
        val rect = scratchRect.get()!!
        for (i in 0 until 3) {
            val top = rowsTop + rowH * i
            val baseline = top + rowH * 0.44f
            IosKit.text(canvas, labels[i], rightX, baseline, rightW * 0.68f, labelPaint)
            IosKit.text(canvas, "${(fracs[i] * 100).toInt()}%", f.right, baseline, rightW * 0.32f, valuePaint)
            val barTop = top + rowH * 0.62f
            val barW = rightW
            val radius = barH * 0.5f
            rect.set(rightX, barTop, rightX + barW, barTop + barH)
            paint.style = Paint.Style.FILL
            paint.color = WidgetVisualTokens.withAlpha(tokens.fgMuted, if (tokens.isDark) 70 else 55)
            canvas.drawRoundRect(rect, radius, radius, paint)
            if (fracs[i] > 0f) {
                rect.right = rightX + (barW * fracs[i]).coerceAtLeast(barH)
                paint.color = if (i == 0) tokens.glowTint else if (i == 1) tokens.secondaryTint else tokens.liquidPrimary
                canvas.drawRoundRect(rect, radius, radius, paint)
            }
        }
    }

    /** Screen time today with a weekly bar chart. */
    private fun drawScreenTime(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sysData: RealSystemDataState) {
        val tokens = f.tokens
        val st = sysData.screenTime
        header(canvas, f, c, "Screen Time", tokens.glowTint)
        headerRight(canvas, f, if (st.hasPermission) "TODAY" else "", tokens.fgSecondary)
        val timePaint = tp(f, f.ch * 0.30f, tokens.fgPrimary, true, spacing = -0.02f, min = 14f, max = 54f)
        val timeBaseline = f.top + f.ch * 0.40f
        IosKit.text(canvas, st.formattedTime, f.left, timeBaseline, f.cw * 0.88f, timePaint)
        val subText = if (st.hasPermission) "Top: ${st.topAppName.trim().ifEmpty { "None" }}" else st.topAppName
        if (c.showSubtitle) {
            IosKit.text(
                canvas, subText, f.left, timeBaseline + timePaint.textSize * 0.46f, f.cw * 0.92f,
                tp(f, f.ch * 0.092f, tokens.fgSecondary, false, max = 16f)
            )
        }
        val labelH = (f.ch * 0.115f).coerceIn(8f, 16f)
        val chartBottom = f.bottom - labelH
        val chartTop = (timeBaseline + timePaint.textSize * 0.78f).coerceAtMost(chartBottom - f.ch * 0.12f)
        val chartH = (chartBottom - chartTop).coerceAtLeast(8f)
        val todayFrac = if (st.hasPermission) (st.totalMinutesToday / 360f).coerceIn(0.20f, 1f) else 0.20f
        val heights = floatArrayOf(0.35f, 0.55f, 0.48f, 0.85f, 0.66f, 0.92f, todayFrac)
        val days = arrayOf("M", "T", "W", "T", "F", "S", "S")
        val count = heights.size
        val gap = f.cw * 0.022f
        val barW = ((f.cw - gap * (count - 1)) / count).coerceAtLeast(2f)
        val radius = (barW * 0.42f).coerceAtLeast(1.5f)
        val paint = scratchPaint.get()!!
        val rect = scratchRect.get()!!
        val dayPaint = tp(f, (labelH * 0.78f).coerceIn(6.5f, 11f), tokens.fgSecondary, true, Paint.Align.CENTER, 0.02f, min = 6.5f, max = 11f)
        for (i in 0 until count) {
            val frac = heights[i]
            val left = f.left + i * (barW + gap)
            val h = (chartH * frac.coerceIn(0f, 1f)).coerceAtLeast(3f)
            paint.style = Paint.Style.FILL
            paint.color = WidgetVisualTokens.withAlpha(tokens.pillSurface, if (tokens.isDark) 150 else 110)
            rect.set(left, chartTop, left + barW, chartBottom)
            canvas.drawRoundRect(rect, radius, radius, paint)
            paint.color = if (i == count - 1) tokens.glowTint else WidgetVisualTokens.withAlpha(tokens.secondaryTint, 165)
            rect.set(left, chartBottom - h, left + barW, chartBottom)
            canvas.drawRoundRect(rect, radius, radius, paint)
            dayPaint.color = if (i == count - 1) tokens.glowTint else tokens.fgSecondary
            IosKit.text(canvas, days[i], left + barW * 0.5f, f.bottom, barW, dayPaint)
        }
    }

    /** Daily planner: next upcoming events, or today's plan summary when the list is empty. */
    private fun drawDailyPlanner(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sysData: RealSystemDataState) {
        val tokens = f.tokens
        val cal = sysData.calendar
        val upcoming = if (cal.hasPermission) cal.upcomingEvents else emptyList()
        header(canvas, f, c, "Planner", tokens.glowTint)
        if (upcoming.isEmpty()) {
            headerRight(canvas, f, "0", tokens.fgSecondary)
            val r = (min(f.cw, f.ch) * 0.10f).coerceIn(8f, 22f)
            val midY = f.cy + if (c.showHeader) f.ch * 0.03f else 0f
            IosKit.glowDisc(canvas, f.cx, midY - f.ch * 0.17f, f.cw * 0.24f, tokens.glowTint, 0.16f)
            IosKit.glyph(canvas, SharedGlyph.CALENDAR, f.cx, midY - f.ch * 0.18f, r, tokens, tokens.fgSecondary, tokens.glowTint)
            val title = cal.title.trim().ifEmpty { if (cal.hasPermission) "No events today" else "Calendar access needed" }
            IosKit.text(
                canvas, title, f.cx, midY + f.ch * 0.05f, f.cw * 0.92f,
                tp(f, f.ch * 0.15f, tokens.fgPrimary, true, Paint.Align.CENTER, max = 30f)
            )
            IosKit.text(
                canvas, cal.timeRange.trim(), f.cx, midY + f.ch * 0.21f, f.cw * 0.92f,
                tp(f, f.ch * 0.095f, tokens.fgSecondary, false, Paint.Align.CENTER, max = 18f)
            )
            if (c.showSubtitle) {
                IosKit.text(
                    canvas, cal.locationOrMeet.trim(), f.cx, midY + f.ch * 0.35f, f.cw * 0.92f,
                    tp(f, f.ch * 0.082f, tokens.fgSecondary, false, Paint.Align.CENTER, max = 15f)
                )
            }
            return
        }
        val maxRows = if (f.isTall) 5 else 3
        val rows = upcoming.take(maxRows)
        headerRight(canvas, f, "${upcoming.size}", tokens.fgSecondary)
        val rowsTop = if (c.showHeader) f.top + f.ch * 0.15f else f.top
        val rowH = ((f.bottom - rowsTop) / maxRows).coerceAtLeast(8f)
        val gap = rowH * 0.10f
        val rowW = f.right - f.left
        val timeColW = rowW * 0.23f
        val subPaint = tp(f, (rowH * 0.20f).coerceIn(7f, 13f), tokens.fgSecondary, false, max = 13f)
        rows.forEachIndexed { i, ev ->
            val top = rowsTop + rowH * i
            val rect = RectF(f.left, top + gap * 0.5f, f.right, top + rowH - gap * 0.5f)
            if (i == 0) {
                IosKit.panel(canvas, rect, tokens, radius = (rect.height() * 0.26f).coerceIn(6f, 18f), accentTint = tokens.glowTint, fillAlpha = 0.90f, strokeWidth = 1f)
            } else {
                IosKit.panel(canvas, rect, tokens, radius = (rect.height() * 0.26f).coerceIn(6f, 18f), fillAlpha = 0.66f, strokeWidth = 1f)
            }
            val cy = rect.centerY()
            val barW = (rect.height() * 0.07f).coerceIn(2f, 4f)
            IosKit.panel(
                canvas, RectF(rect.left + rect.height() * 0.12f, rect.top + rect.height() * 0.24f, rect.left + rect.height() * 0.12f + barW, rect.bottom - rect.height() * 0.24f),
                tokens, barW * 0.5f,
                accentTint = if (i == 0) tokens.glowTint else WidgetVisualTokens.withAlpha(tokens.fgMuted, 90),
                strokeWidth = 0f
            )
            val contentX = rect.left + rect.height() * 0.12f + barW + f.unit * 0.03f
            val rawTime = ev.timeText.trim()
            val time = if (rawTime.isNotEmpty()) rawTime else if (ev.startMs > 0L) IosFormat.reminderTime(ev.startMs) else "All day"
            val timePaint = tp(f, (rect.height() * 0.25f).coerceIn(7.5f, 15f), tokens.glowTint, true, Paint.Align.LEFT, 0.02f, min = 7.5f, max = 15f)
            val timeW = (timeColW * 0.92f).coerceAtLeast(12f)
            IosKit.text(canvas, time, contentX, cy + timePaint.textSize * 0.12f, timeW, timePaint)
            val titleX = contentX + timeColW
            val titleW = (rect.right - rect.height() * 0.14f - titleX).coerceAtLeast(10f)
            val titlePaint = tp(f, (rect.height() * 0.27f).coerceIn(8.5f, 19f), tokens.fgPrimary, true, max = 19f)
            IosKit.text(canvas, ev.title.trim().ifEmpty { "Untitled event" }, titleX, cy - rect.height() * 0.03f, titleW, titlePaint)
            val loc = ev.location.trim()
            if (loc.isNotEmpty()) {
                IosKit.text(canvas, loc, titleX, cy + rect.height() * 0.27f, titleW, subPaint)
            } else if (ev.endMs > ev.startMs && ev.startMs > 0L) {
                val endText = IosFormat.reminderTime(ev.endMs)
                if (endText.isNotEmpty()) {
                    IosKit.text(canvas, "until $endText", titleX, cy + rect.height() * 0.27f, titleW, subPaint)
                }
            }
        }
    }
}
