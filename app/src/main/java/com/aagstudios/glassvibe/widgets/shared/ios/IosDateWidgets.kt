package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.text.TextPaint
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens

/** iOS-style countdown layout; calendar layouts live in IosCalendarWidgets. */
object IosDateWidgets {

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        when (widgetId) {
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

    // WIDE — countdown headline: days left, target date, title.
    private fun drawCountdownEvent(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val cd = sys.productivity.countdown
        val hasTarget = cd.targetEpochMs > 0L
        val days = cd.daysRemaining()
        val title = cd.title.trim().ifEmpty { "Countdown" }

        if (c.showHeader) {
            IosKit.text(
                canvas, title.uppercase(), f.left, f.top + f.ch * 0.16f, f.cw * 0.40f,
                tp(f, f.ch * 0.10f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 16f)
            )
        }
        val divX = f.left + f.cw * 0.42f
        val leftW = (divX - f.left - f.unit * 0.05f).coerceAtLeast(10f)
        val dayPaint = tp(f, f.ch * 0.54f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.02f, min = 22f, max = 56f)
        val value = if (hasTarget) days.toString() else "—"
        val baseY = f.bottom - f.ch * 0.03f
        if (hasTarget) {
            IosKit.glowDisc(
                canvas, f.left + dayPaint.textSize * 0.55f, baseY - dayPaint.textSize * 0.30f,
                dayPaint.textSize * 0.85f, tokens.glowTint, 0.20f
            )
        }
        IosKit.text(canvas, value, f.left, baseY, leftW, dayPaint)
        val valueW = dayPaint.measureText(value)
        if (hasTarget) {
            val unit = if (days == 1) "DAY" else "DAYS"
            val unitX = f.left + valueW + f.unit * 0.04f
            val unitW = (divX - f.unit * 0.03f - unitX).coerceAtLeast(10f)
            IosKit.text(
                canvas, unit, unitX, baseY - f.ch * 0.02f, unitW,
                tp(f, f.ch * 0.11f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.12f, min = 7f, max = 18f)
            )
        }

        IosKit.line(
            canvas, divX, f.top + f.ch * 0.10f, divX, f.bottom - f.ch * 0.10f,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 65), 1.2f
        )
        val x0 = divX + f.cw * 0.045f
        val colW = (f.right - x0).coerceAtLeast(10f)
        if (hasTarget) {
            val dateStr = java.text.SimpleDateFormat("EEE, MMM d yyyy", java.util.Locale.getDefault())
                .format(java.util.Date(cd.targetEpochMs))
            IosKit.text(
                canvas, dateStr, x0, f.top + f.ch * 0.34f, colW,
                tp(f, f.ch * 0.19f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 11f, max = 26f)
            )
            IosKit.text(
                canvas, "TARGET DATE", x0, f.top + f.ch * 0.54f, colW,
                tp(f, f.ch * 0.082f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.14f, min = 6.5f, max = 15f)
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
                    tp(f, f.ch * 0.095f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 7f, max = 17f)
                )
            }
        } else {
            IosKit.text(
                canvas, "No target date", x0, f.top + f.ch * 0.42f, colW,
                tp(f, f.ch * 0.19f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, min = 11f, max = 26f)
            )
            IosKit.text(
                canvas, "Set one in the app", x0, f.top + f.ch * 0.64f, colW,
                tp(f, f.ch * 0.10f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 7f, max = 17f)
            )
        }
    }
}
