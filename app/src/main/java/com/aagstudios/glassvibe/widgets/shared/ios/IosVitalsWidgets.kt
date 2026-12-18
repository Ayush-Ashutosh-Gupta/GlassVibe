package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import java.util.Locale
import kotlin.math.roundToInt

/** Two iOS-style lifestyle layouts. Missing activity data shows a clean placeholder, never a fake value. */
object IosVitalsWidgets {

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        val productivity = sysData.productivity
        when (widgetId) {
            "life_fitness_rings" -> drawFitnessRings(canvas, frame, customization, productivity)
            "life_step_counter" -> drawStepCounter(canvas, frame, customization, productivity)
            else -> drawStepCounter(canvas, frame, customization, productivity)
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
        max: Float = 96f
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
            canvas, text.uppercase(), f.left, f.top + f.ch * 0.085f, f.cw * 0.8f,
            tp(f, f.ch * 0.095f, color, true, spacing = 0.14f, min = 7f, max = 14f)
        )
    }

    private fun waterLabel(p: ProductivitySnapshot): String =
        "${p.waterMlToday.coerceAtLeast(0)} / ${p.waterGoalMl.coerceAtLeast(1)} ml"

    private fun goalsLabel(p: ProductivitySnapshot): String =
        "${p.dailyGoalsCompleted.coerceIn(0, p.dailyGoalsTotal.coerceAtLeast(0))} / ${p.dailyGoalsTotal.coerceAtLeast(0)}"

    /** life_fitness_rings: activity ring for steps, hydration ring, daily goals and water totals. */
    private fun drawFitnessRings(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val hasSteps = p.stepCountToday != null
        val activityColor = if (hasSteps) tokens.glowTint else tokens.fgMuted
        val waterColor = tokens.secondaryTint

        if (f.isWide) {
            val radius = minOf(f.ch * 0.33f, f.cw * 0.115f).coerceAtLeast(14f)
            val stroke = (radius * 0.17f).coerceIn(4f, 12f)
            val cy = f.top + f.ch * 0.50f
            val firstCx = f.left + radius + stroke * 0.5f
            val secondCx = firstCx + radius * 2f + stroke + f.cw * 0.035f
            val stepFraction = IosFormat.stepsFraction(p)
            IosMetricDraw.ring(canvas, firstCx, cy, radius, stroke, stepFraction, tokens, activityColor)
            IosMetricDraw.ring(canvas, secondCx, cy, radius, stroke, IosFormat.waterFraction(p), tokens, waterColor)
            val centerSize = (radius * 0.52f).coerceIn(9f, 22f)
            IosKit.text(
                canvas,
                if (stepFraction != null) IosFormat.pct((stepFraction * 100f).roundToInt()) else IosFormat.DASH,
                firstCx, cy + centerSize * 0.32f, radius * 1.5f,
                tp(f, centerSize, if (hasSteps) tokens.fgPrimary else tokens.fgMuted, true, Paint.Align.CENTER, min = 9f, max = 22f)
            )
            IosKit.text(
                canvas, IosFormat.pct((IosFormat.waterFraction(p) * 100f).roundToInt()),
                secondCx, cy + centerSize * 0.32f, radius * 1.5f,
                tp(f, centerSize, tokens.fgPrimary, true, Paint.Align.CENTER, min = 9f, max = 22f)
            )
            val labelY = (cy + radius + f.ch * 0.16f).coerceAtMost(f.bottom)
            val labelSize = (f.ch * 0.095f).coerceIn(7f, 13f)
            IosKit.text(
                canvas, "Steps", firstCx, labelY, radius * 1.9f,
                tp(f, labelSize, tokens.fgSecondary, true, Paint.Align.CENTER, min = 7f, max = 13f)
            )
            IosKit.text(
                canvas, "Water", secondCx, labelY, radius * 1.9f,
                tp(f, labelSize, tokens.fgPrimary, true, Paint.Align.CENTER, min = 7f, max = 13f)
            )

            val textLeft = secondCx + radius + stroke + f.cw * 0.05f
            val textW = (f.right - textLeft).coerceAtLeast(40f)
            if (c.showHeader) {
                IosKit.text(
                    canvas, "ACTIVITY", textLeft, f.top + f.ch * 0.15f, textW,
                    tp(f, f.ch * 0.10f, tokens.fgSecondary, true, spacing = 0.12f, min = 7f, max = 13f)
                )
            }
            val bigPaint = tp(f, f.ch * 0.30f, if (hasSteps) tokens.fgPrimary else tokens.fgMuted, true, min = 14f, max = 42f)
            IosKit.text(canvas, IosFormat.stepsLabel(p), textLeft, f.top + f.ch * 0.46f, textW, bigPaint)
            IosKit.text(
                canvas, IosFormat.stepsHint(p), textLeft, f.top + f.ch * 0.62f, textW,
                tp(f, f.ch * 0.115f, tokens.fgSecondary, false, min = 8f, max = 15f)
            )
            if (c.showSubtitle) {
                IosKit.text(
                    canvas, "Daily goals ${goalsLabel(p)}", textLeft, f.top + f.ch * 0.80f, textW,
                    tp(f, f.ch * 0.105f, tokens.fgSecondary, false, min = 7f, max = 14f)
                )
                IosKit.text(
                    canvas, waterLabel(p), textLeft, f.top + f.ch * 0.96f, textW,
                    tp(f, f.ch * 0.105f, tokens.fgSecondary, true, min = 7f, max = 14f)
                )
            }
            return
        }

        // Narrow layout: two rings side by side on top, text rows below.
        header(canvas, f, c, "Activity", tokens.fgSecondary)
        val topSpace = if (c.showHeader) f.ch * 0.12f else 0f
        val ringArea = (f.ch - topSpace) * 0.52f
        val radius = (minOf(f.cw * 0.20f, ringArea * 0.46f)).coerceAtLeast(14f)
        val stroke = (radius * 0.17f).coerceIn(4f, 12f)
        val cy = f.top + topSpace + ringArea * 0.52f
        val firstCx = f.cx - radius - stroke
        val secondCx = f.cx + radius + stroke
        val stepFraction = IosFormat.stepsFraction(p)
        IosMetricDraw.ring(canvas, firstCx, cy, radius, stroke, stepFraction, tokens, activityColor)
        IosMetricDraw.ring(canvas, secondCx, cy, radius, stroke, IosFormat.waterFraction(p), tokens, waterColor)
        val centerSize = (radius * 0.50f).coerceIn(9f, 22f)
        IosKit.text(
            canvas,
            if (stepFraction != null) IosFormat.pct((stepFraction * 100f).roundToInt()) else IosFormat.DASH,
            firstCx, cy + centerSize * 0.32f, radius * 1.5f,
            tp(f, centerSize, if (hasSteps) tokens.fgPrimary else tokens.fgMuted, true, Paint.Align.CENTER, min = 9f, max = 22f)
        )
        IosKit.text(
            canvas, IosFormat.pct((IosFormat.waterFraction(p) * 100f).roundToInt()),
            secondCx, cy + centerSize * 0.32f, radius * 1.5f,
            tp(f, centerSize, tokens.fgPrimary, true, Paint.Align.CENTER, min = 9f, max = 22f)
        )
        val textTop = f.top + topSpace + ringArea
        IosKit.text(
            canvas, IosFormat.stepsLabel(p), f.left, textTop + f.ch * 0.10f, f.cw * 0.6f,
            tp(f, f.ch * 0.17f, if (hasSteps) tokens.fgPrimary else tokens.fgMuted, true, min = 12f, max = 30f)
        )
        IosKit.text(
            canvas, IosFormat.stepsHint(p), f.left, textTop + f.ch * 0.21f, f.cw * 0.9f,
            tp(f, f.ch * 0.095f, tokens.fgSecondary, false, min = 7f, max = 14f)
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, "Goals ${goalsLabel(p)} · ${waterLabel(p)}", f.left, f.bottom, f.cw * 0.94f,
                tp(f, f.ch * 0.09f, tokens.fgSecondary, false, min = 7f, max = 13f)
            )
        }
    }

    /** life_step_counter: big step count with a progress bar and a clean empty state. */
    private fun drawStepCounter(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val hasSteps = p.stepCountToday != null
        val accent = if (hasSteps) tokens.glowTint else tokens.fgMuted
        if (c.showHeader) {
            IosKit.text(
                canvas, "STEPS", f.left, f.top + f.ch * 0.085f, f.cw * 0.6f,
                tp(f, f.ch * 0.095f, tokens.fgSecondary, true, spacing = 0.14f, min = 7f, max = 14f)
            )
        }
        val discR = (minOf(f.cw, f.ch) * 0.115f).coerceIn(12f, 24f)
        val discCx = f.right - discR
        val discCy = f.top + discR + f.ch * 0.03f
        if (hasSteps) {
            IosKit.glowDisc(canvas, discCx, discCy, discR * 1.35f, accent, if (tokens.isDark) 0.22f else 0.14f)
        }
        IosKit.glyph(
            canvas, SharedGlyph.FOOTSTEPS, discCx, discCy, discR * 0.62f, tokens,
            if (hasSteps) (if (tokens.isDark) tokens.fgPrimary else accent) else tokens.fgMuted, accent
        )
        val fraction = IosFormat.stepsFraction(p)
        val valueSize = minOf(f.ch * 0.30f, f.cw * 0.27f).coerceAtLeast(18f)
        val valuePaint = tp(f, valueSize, if (hasSteps) tokens.fgPrimary else tokens.fgMuted, true, min = 18f, max = 62f)
        val valueBaseline = f.top + f.ch * 0.52f
        IosKit.text(canvas, IosFormat.stepsLabel(p), f.left, valueBaseline, f.cw * 0.74f, valuePaint)
        if (fraction != null) {
            IosKit.text(
                canvas, IosFormat.pct((fraction * 100f).roundToInt()), f.right, valueBaseline, f.cw * 0.24f,
                tp(f, minOf(f.ch * 0.135f, f.cw * 0.13f), tokens.fgPrimary, true, Paint.Align.RIGHT, min = 11f, max = 28f)
            )
        }
        val barTop = f.top + f.ch * 0.63f
        val barRect = RectF(f.left, barTop, f.right, barTop + (f.ch * 0.085f).coerceIn(5f, 14f))
        IosMetricDraw.bar(canvas, barRect, fraction, tokens, accent)
        val hintPaint = tp(f, f.ch * 0.105f, tokens.fgSecondary, false, min = 8f, max = 15f)
        val goal = p.stepsGoal.coerceAtLeast(1)
        val remaining = p.stepCountToday?.let { goal - it.coerceAtLeast(0) } ?: 0
        if (hasSteps && remaining > 0) {
            IosKit.text(
                canvas, "${String.format(Locale.US, "%,d", remaining)} to go", f.right, f.bottom, f.cw * 0.45f,
                tp(f, f.ch * 0.105f, tokens.fgPrimary, true, Paint.Align.RIGHT, min = 8f, max = 15f)
            )
            IosKit.text(canvas, IosFormat.stepsHint(p), f.left, f.bottom, f.cw * 0.52f, hintPaint)
        } else {
            IosKit.text(canvas, IosFormat.stepsHint(p), f.left, f.bottom, f.cw * 0.92f, hintPaint)
        }
    }
}
