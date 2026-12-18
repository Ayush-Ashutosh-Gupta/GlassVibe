package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import kotlin.math.roundToInt

/**
 * Phase 5 iOS-style health layouts: water intake ring with a real overlay "+" glass button and
 * an activity summary built from the Phase 2 steps data. No sleep or mood tiles exist because
 * the app stores neither value.
 */
object IosHealthWidgets {

    private val scratchRect = ThreadLocal.withInitial { RectF() }

    const val ML_PER_GLASS = 250
    const val WATER_EMPTY_HINT = "Tap + to add a glass"
    const val ACTIVITY_EMPTY_HINT = "Open app to sync"

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        val productivity = sysData.productivity
        when (widgetId) {
            "health_water_ring" -> drawWaterRing(canvas, frame, customization, productivity)
            "health_activity_summary" -> drawActivitySummary(canvas, frame, customization, productivity)
            else -> drawWaterRing(canvas, frame, customization, productivity)
        }
    }

    fun glassCount(waterMl: Int): Int = (waterMl.coerceAtLeast(0)) / ML_PER_GLASS

    fun glassesLabel(waterMl: Int): String {
        val count = glassCount(waterMl)
        return "$count ${if (count == 1) "glass" else "glasses"}"
    }

    fun waterHint(p: ProductivitySnapshot): String {
        val ml = p.waterMlToday.coerceAtLeast(0)
        val goal = p.waterGoalMl.coerceAtLeast(1)
        return if (ml <= 0) WATER_EMPTY_HINT else "$ml / $goal ml"
    }

    fun activityHint(p: ProductivitySnapshot): String =
        if (p.stepCountToday != null) IosFormat.stepsHint(p) else "No steps yet today"

    private fun tp(
        f: IosFrame,
        rawSize: Float,
        color: Int,
        bold: Boolean = true,
        align: Paint.Align = Paint.Align.LEFT,
        spacing: Float = 0f,
        min: Float = 6.5f,
        max: Float = 96f
    ): Paint {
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
            canvas, text.uppercase(), f.left, f.top + f.ch * 0.085f, f.cw * 0.85f,
            tp(f, f.ch * 0.095f, color, true, spacing = 0.14f, min = 7f, max = 14f)
        )
    }

    /** health_water_ring: hydration ring with glass count in the centre; "+" overlay adds 250 ml. */
    private fun drawWaterRing(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val waterColor = tokens.secondaryTint
        val fraction = IosFormat.waterFraction(p)
        val hasWater = p.waterMlToday > 0
        header(canvas, f, c, "Water", tokens.fgSecondary)

        val headerSpace = if (c.showHeader) f.ch * 0.14f else 0f
        val footerSpace = if (c.showSubtitle) f.ch * 0.16f else 0f
        val availH = (f.ch - headerSpace - footerSpace).coerceAtLeast(20f)
        val radius = (minOf(f.cw, availH) * 0.34f).coerceAtLeast(12f)
        val stroke = (radius * 0.17f).coerceIn(4f, 12f)
        val cx = f.left + f.cw * 0.5f
        val cy = f.top + headerSpace + availH * 0.50f
        IosMetricDraw.ring(canvas, cx, cy, radius, stroke, fraction, tokens, waterColor)

        val centerSize = (radius * 0.60f).coerceIn(10f, 30f)
        IosKit.text(
            canvas, glassCount(p.waterMlToday).toString(), cx, cy + centerSize * 0.10f, radius * 1.5f,
            tp(f, centerSize, if (hasWater) tokens.fgPrimary else tokens.fgSecondary, true, Paint.Align.CENTER, min = 10f, max = 30f)
        )
        val subSize = (radius * 0.28f).coerceIn(6.5f, 11f)
        IosKit.text(
            canvas, "GLASSES", cx, cy + centerSize * 0.10f + subSize * 1.15f, radius * 1.8f,
            tp(f, subSize, tokens.fgSecondary, true, Paint.Align.CENTER, spacing = 0.10f, min = 6.5f, max = 11f)
        )

        if (c.showSubtitle) {
            IosKit.text(
                canvas, waterHint(p), f.left, f.bottom, f.cw * 0.96f,
                tp(f, f.ch * 0.092f, tokens.fgSecondary, true, min = 7f, max = 13f)
            )
        }
    }

    /** health_activity_summary: steps ring, step total and goal bar from real activity data. */
    private fun drawActivitySummary(canvas: Canvas, f: IosFrame, c: WidgetCustomization, p: ProductivitySnapshot) {
        val tokens = f.tokens
        val hasSteps = p.stepCountToday != null
        val accent = if (hasSteps) tokens.glowTint else tokens.fgSecondary
        val fraction = IosFormat.stepsFraction(p)
        header(canvas, f, c, "Activity", tokens.fgSecondary)

        if (f.isWide) {
            val radius = minOf(f.ch * 0.32f, f.cw * 0.15f).coerceAtLeast(14f)
            val stroke = (radius * 0.17f).coerceIn(4f, 12f)
            val cx = f.left + radius + stroke * 0.5f
            val cy = f.top + f.ch * 0.52f
            IosMetricDraw.ring(canvas, cx, cy, radius, stroke, fraction, tokens, accent)
            val centerSize = (radius * 0.54f).coerceIn(9f, 22f)
            IosKit.text(
                canvas,
                if (fraction != null) IosFormat.pct((fraction * 100f).roundToInt()) else IosFormat.DASH,
                cx, cy + centerSize * 0.32f, radius * 1.7f,
                tp(f, centerSize, if (hasSteps) tokens.fgPrimary else tokens.fgSecondary, true, Paint.Align.CENTER, min = 9f, max = 22f)
            )
            val textLeft = cx + radius + stroke + f.cw * 0.06f
            val textW = (f.right - textLeft).coerceAtLeast(40f)
            IosKit.text(
                canvas, IosFormat.stepsLabel(p), textLeft, f.top + f.ch * 0.46f, textW,
                tp(f, f.ch * 0.24f, if (hasSteps) tokens.fgPrimary else tokens.fgSecondary, true, min = 14f, max = 34f)
            )
            if (c.showSubtitle) {
                IosKit.text(
                    canvas, activityHint(p), textLeft, f.top + f.ch * 0.64f, textW,
                    tp(f, f.ch * 0.10f, tokens.fgSecondary, true, min = 7f, max = 14f)
                )
            }
            val glyphR = (f.ch * 0.11f).coerceIn(7f, 16f)
            IosKit.glyph(
                canvas, SharedGlyph.FOOTSTEPS, f.right - glyphR, f.top + f.ch * 0.16f, glyphR, tokens,
                if (hasSteps) tokens.fgPrimary else tokens.fgSecondary, accent
            )
            return
        }

        val headerSpace = if (c.showHeader) f.ch * 0.14f else 0f
        val footerSpace = if (c.showSubtitle) f.ch * 0.17f else 0f
        val availH = (f.ch - headerSpace - footerSpace).coerceAtLeast(20f)
        val radius = (minOf(f.cw, availH) * 0.34f).coerceAtLeast(12f)
        val stroke = (radius * 0.17f).coerceIn(4f, 12f)
        val cx = f.left + f.cw * 0.5f
        val cy = f.top + headerSpace + availH * 0.48f
        IosMetricDraw.ring(canvas, cx, cy, radius, stroke, fraction, tokens, accent)
        val centerSize = (radius * 0.54f).coerceIn(9f, 22f)
        IosKit.text(
            canvas,
            if (fraction != null) IosFormat.pct((fraction * 100f).roundToInt()) else IosFormat.DASH,
            cx, cy + centerSize * 0.32f, radius * 1.7f,
            tp(f, centerSize, if (hasSteps) tokens.fgPrimary else tokens.fgSecondary, true, Paint.Align.CENTER, min = 9f, max = 22f)
        )
        val barH = (f.ch * 0.065f).coerceIn(4f, 10f)
        val barTop = f.bottom - barH
        val barRect = scratchRect.get().apply { set(f.left, barTop, f.right, barTop + barH) }
        IosMetricDraw.bar(canvas, barRect, fraction, tokens, accent)
        if (c.showSubtitle) {
            IosKit.text(
                canvas, IosFormat.stepsLabel(p), f.left, barTop - f.ch * 0.045f, f.cw * 0.95f,
                tp(f, f.ch * 0.13f, if (hasSteps) tokens.fgPrimary else tokens.fgSecondary, true, min = 9f, max = 18f)
            )
        }
    }
}
