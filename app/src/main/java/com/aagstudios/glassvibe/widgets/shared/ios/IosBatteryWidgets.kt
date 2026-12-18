package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.BatteryInfo
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens

/** Six independent iOS-style battery layouts. Every value comes from real device data or "--". */
object IosBatteryWidgets {

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        val battery = sysData.battery
        when (widgetId) {
            "battery_liquid" -> drawLiquid(canvas, frame, customization, battery)
            "battery_circular" -> drawCircular(canvas, frame, customization, battery)
            "battery_minimal" -> drawMinimal(canvas, frame, customization, battery)
            "battery_health" -> drawHealth(canvas, frame, customization, battery)
            "battery_charging_anim" -> drawCharging(canvas, frame, customization, battery)
            "battery_stats" -> drawStats(canvas, frame, battery)
            else -> drawLiquid(canvas, frame, customization, battery)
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

    private fun levelColor(battery: BatteryInfo, tokens: WidgetVisualTokens): Int = when {
        !IosFormat.batteryKnown(battery) -> tokens.fgMuted
        battery.isCharging -> tokens.glowTint
        battery.levelPercent <= 15 -> 0xFFE5544B.toInt()
        battery.levelPercent <= 35 -> 0xFFF5A524.toInt()
        else -> tokens.glowTint
    }

    private fun header(canvas: Canvas, f: IosFrame, c: WidgetCustomization, text: String, color: Int = f.tokens.fgSecondary) {
        if (!c.showHeader) return
        IosKit.text(
            canvas, text.uppercase(), f.left, f.top + f.ch * 0.085f, f.cw * 0.7f,
            tp(f, f.ch * 0.095f, color, true, spacing = 0.14f, min = 7f, max = 15f)
        )
    }

    /** battery_liquid: glowing ring with centered percentage. */
    private fun drawLiquid(canvas: Canvas, f: IosFrame, c: WidgetCustomization, b: BatteryInfo) {
        val tokens = f.tokens
        val accent = levelColor(b, tokens)
        val shortHeader = f.isWide || f.isShort
        if (!shortHeader) header(canvas, f, c, "Battery")
        val topSpace = if (shortHeader) 0f else f.ch * 0.13f
        val bottomSpace = if (f.isShort) 0f else f.ch * 0.14f
        val usable = (f.ch - topSpace - bottomSpace).coerceAtLeast(f.ch * 0.4f)
        val ringArea = minOf(f.cw, usable)
        val cx = f.cx
        val cy = f.top + topSpace + usable * 0.5f
        val stroke = (ringArea * 0.075f).coerceIn(5f, 18f)
        val radius = (ringArea * 0.5f - stroke * 0.7f).coerceAtLeast(10f)
        IosKit.glowDisc(canvas, cx, cy, radius * 1.42f, accent, if (tokens.isDark) 0.26f else 0.18f)
        IosMetricDraw.ring(canvas, cx, cy, radius, stroke, IosFormat.levelFraction(b), tokens, accent)
        val valuePaint = tp(f, radius * 0.62f, tokens.fgPrimary, true, Paint.Align.CENTER, min = 16f, max = 72f)
        IosKit.text(canvas, IosFormat.levelLabel(b), cx, cy + valuePaint.textSize * 0.30f, radius * 1.72f, valuePaint)
        IosKit.text(
            canvas, IosFormat.statusLabel(b), cx, cy + radius * 0.62f, radius * 1.7f,
            tp(f, radius * 0.24f, if (b.isCharging) accent else tokens.fgSecondary, true, Paint.Align.CENTER, spacing = 0.04f, min = 7f, max = 15f)
        )
        if (!f.isShort) {
            val line = "${IosFormat.healthLabel(b)}  ·  ${IosFormat.tempLabel(b)}"
            IosKit.text(
                canvas, line, cx, f.bottom - f.ch * 0.015f, f.cw * 0.92f,
                tp(f, f.ch * 0.095f, tokens.fgSecondary, false, Paint.Align.CENTER, min = 8f, max = 15f)
            )
        }
    }

    /** battery_circular: clean ring at left, status / health / temperature column at right. */
    private fun drawCircular(canvas: Canvas, f: IosFrame, c: WidgetCustomization, b: BatteryInfo) {
        val tokens = f.tokens
        val accent = if (IosFormat.batteryKnown(b)) tokens.secondaryTint else tokens.fgMuted
        val radius = (if (f.isWide) minOf(f.ch * 0.32f, f.cw * 0.17f) else minOf(f.cw, f.ch) * 0.25f).coerceAtLeast(14f)
        val stroke = (radius * 0.16f).coerceIn(4f, 13f)
        val cx = f.left + radius + stroke * 0.5f
        val cy = f.cy
        IosMetricDraw.ring(canvas, cx, cy, radius, stroke, IosFormat.levelFraction(b), tokens, accent)
        val valuePaint = tp(f, radius * 0.66f, tokens.fgPrimary, true, Paint.Align.CENTER, min = 13f, max = 56f)
        IosKit.text(canvas, IosFormat.levelLabel(b), cx, cy + valuePaint.textSize * 0.30f, radius * 1.8f, valuePaint)
        val colLeft = cx + radius + stroke * 0.5f + f.cw * 0.05f
        val colW = (f.right - colLeft).coerceAtLeast(20f)
        if (c.showHeader) {
            IosKit.text(
                canvas, "BATTERY", colLeft, f.top + f.ch * 0.10f, colW,
                tp(f, f.ch * 0.09f, tokens.fgSecondary, true, spacing = 0.12f, min = 7f, max = 14f)
            )
        }
        val statusSize = minOf(f.ch * 0.16f, colW * 0.19f).coerceAtLeast(9f)
        IosKit.text(
            canvas, IosFormat.statusLabel(b), colLeft, f.top + f.ch * 0.36f, colW,
            tp(f, statusSize, tokens.fgPrimary, true, min = 9f, max = 26f)
        )
        val infoSize = minOf(f.ch * 0.13f, colW * 0.15f).coerceAtLeast(7.5f)
        IosKit.text(
            canvas, "Health ${IosFormat.healthLabel(b)}", colLeft, f.top + f.ch * 0.62f, colW,
            tp(f, infoSize, tokens.fgSecondary, false, min = 7.5f, max = 19f)
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, "Temp ${IosFormat.tempLabel(b)}", colLeft, f.top + f.ch * 0.84f, colW,
                tp(f, infoSize, tokens.fgSecondary, false, min = 7.5f, max = 19f)
            )
        }
    }

    /** battery_minimal: compact capsule bar for pill and wide sizes. */
    private fun drawMinimal(canvas: Canvas, f: IosFrame, c: WidgetCustomization, b: BatteryInfo) {
        val tokens = f.tokens
        val accent = levelColor(b, tokens)
        val capsuleW = (f.cw * 0.30f).coerceIn(46f, 170f)
        val capsuleH = (capsuleW * 0.42f).coerceIn(18f, 62f)
        val capsule = RectF(f.left, f.cy - capsuleH * 0.5f, f.left + capsuleW, f.cy + capsuleH * 0.5f)
        IosMetricDraw.batteryCapsule(canvas, capsule, IosFormat.levelFraction(b), b.isCharging && IosFormat.batteryKnown(b), tokens, accent)
        val valueX = capsule.right + f.cw * 0.05f
        val valuePaint = tp(f, f.ch * 0.50f, tokens.fgPrimary, true, max = 58f)
        IosKit.text(canvas, IosFormat.levelLabel(b), valueX, f.cy + valuePaint.textSize * 0.35f, f.cw * 0.34f, valuePaint)
        val rightW = (f.right - (valueX + f.cw * 0.30f)).coerceAtLeast(24f)
        if (c.showHeader) {
            IosKit.text(
                canvas, IosFormat.statusLabel(b).uppercase(), f.right, f.top + f.ch * 0.34f, rightW,
                tp(f, f.ch * 0.14f, if (b.isCharging) accent else tokens.fgSecondary, true, Paint.Align.RIGHT, 0.06f, min = 8f, max = 18f)
            )
        }
        if (c.showSubtitle) {
            IosKit.text(
                canvas, IosFormat.tempLabel(b), f.right, f.top + f.ch * 0.62f, rightW,
                tp(f, f.ch * 0.15f, tokens.fgSecondary, false, Paint.Align.RIGHT, min = 8f, max = 18f)
            )
        }
    }

    /** battery_health: health, temperature, voltage and technology card. */
    private fun drawHealth(canvas: Canvas, f: IosFrame, c: WidgetCustomization, b: BatteryInfo) {
        val tokens = f.tokens
        val accent = levelColor(b, tokens)
        header(canvas, f, c, "Battery Health")
        val bigPaint = tp(f, f.ch * 0.30f, tokens.fgPrimary, true, max = 52f, min = 14f)
        IosKit.text(canvas, IosFormat.healthLabel(b), f.left, f.top + f.ch * 0.42f, f.cw * 0.60f, bigPaint)
        val statusPaint = tp(f, f.ch * 0.115f, if (b.isCharging) accent else tokens.fgSecondary, true, Paint.Align.RIGHT, spacing = 0.04f, min = 8f, max = 16f)
        IosKit.text(canvas, IosFormat.statusLabel(b), f.right, f.top + f.ch * 0.25f, f.cw * 0.38f, statusPaint)
        IosKit.text(
            canvas, IosFormat.levelLabel(b), f.right, f.top + f.ch * 0.42f, f.cw * 0.34f,
            tp(f, f.ch * 0.20f, tokens.fgSecondary, true, Paint.Align.RIGHT, min = 11f, max = 30f)
        )
        if (!c.showSubtitle) return
        val rowsTop = f.top + f.ch * 0.54f
        val rowH = (f.ch * 0.145f).coerceAtLeast(14f)
        val rows = listOf(
            "Temperature" to IosFormat.tempLabel(b),
            "Voltage" to IosFormat.voltageLabel(b),
            "Technology" to IosFormat.technologyLabel(b)
        )
        val divider = WidgetVisualTokens.withAlpha(tokens.fgMuted, if (tokens.isDark) 55 else 44)
        rows.forEachIndexed { index, (label, value) ->
            val y = rowsTop + rowH * index
            if (y + rowH > f.bottom + 2f) return@forEachIndexed
            val base = y + rowH * 0.62f
            IosKit.text(canvas, label, f.left, base, f.cw * 0.55f, tp(f, rowH * 0.42f, tokens.fgSecondary, false, min = 7f, max = 15f))
            IosKit.text(canvas, value, f.right, base, f.cw * 0.42f, tp(f, rowH * 0.44f, tokens.fgPrimary, true, Paint.Align.RIGHT, min = 7f, max = 16f))
            if (index < rows.size - 1) {
                IosKit.line(canvas, f.left, y + rowH, f.right, y + rowH, divider, 1f)
            }
        }
    }

    /** battery_charging_anim: medium charging panel with level bar, power source and current. */
    private fun drawCharging(canvas: Canvas, f: IosFrame, c: WidgetCustomization, b: BatteryInfo) {
        val tokens = f.tokens
        val accent = if (IosFormat.batteryKnown(b)) tokens.glowTint else tokens.fgMuted
        IosKit.glowDisc(canvas, f.left + f.cw * 0.16f, f.cy, f.ch * 0.48f, accent, if (tokens.isDark) 0.22f else 0.14f)
        val valuePaint = tp(f, f.ch * 0.56f, tokens.fgPrimary, true, min = 18f, max = 68f)
        val leftW = if (f.isWide) f.cw * 0.34f else f.cw * 0.42f
        IosKit.text(canvas, IosFormat.levelLabel(b), f.left, f.cy + valuePaint.textSize * 0.22f, leftW, valuePaint)
        val stateText = when {
            !IosFormat.batteryKnown(b) -> "NO BATTERY DATA"
            b.isCharging -> "CHARGING"
            else -> "ON BATTERY"
        }
        IosKit.text(
            canvas, stateText, f.left, f.top + f.ch * 0.20f, leftW,
            tp(f, f.ch * 0.105f, if (b.isCharging) accent else tokens.fgSecondary, true, spacing = 0.12f, min = 7f, max = 15f)
        )
        if (f.isWide) {
            val colLeft = f.left + f.cw * 0.42f
            val colW = f.right - colLeft
            val barRect = RectF(colLeft, f.top + f.ch * 0.24f, f.right, f.top + f.ch * 0.24f + f.ch * 0.085f)
            IosMetricDraw.bar(canvas, barRect, IosFormat.levelFraction(b), tokens, accent)
            val cells = listOf(
                "SOURCE" to IosFormat.powerSourceLabel(b),
                "CURRENT" to IosFormat.currentLabel(b),
                "TEMP" to IosFormat.tempLabel(b)
            )
            val weights = floatArrayOf(0.26f, 0.42f, 0.32f)
            val gap = colW * 0.04f
            var x = colLeft
            cells.forEachIndexed { i, (label, value) ->
                val cellW = colW * weights[i] - gap
                IosKit.text(
                    canvas, label, x, f.top + f.ch * 0.52f, cellW,
                    tp(f, f.ch * 0.085f, tokens.fgSecondary, true, spacing = 0.10f, min = 6.5f, max = 12f)
                )
                val valueSize = minOf(f.ch * 0.14f, cellW * 0.22f).coerceAtLeast(8f)
                IosKit.text(
                    canvas, value, x, f.top + f.ch * 0.74f, cellW,
                    tp(f, valueSize, tokens.fgPrimary, true, min = 8f, max = 19f)
                )
                x += colW * weights[i]
            }
        } else {
            val barRect = RectF(f.left, f.bottom - f.ch * 0.20f, f.right, f.bottom - f.ch * 0.12f)
            IosMetricDraw.bar(canvas, barRect, IosFormat.levelFraction(b), tokens, accent)
        }
    }

    /** battery_stats: 2x2 metric tiles. */
    private fun drawStats(canvas: Canvas, f: IosFrame, b: BatteryInfo) {
        val tokens = f.tokens
        val accent = levelColor(b, tokens)
        val gap = (minOf(f.cw, f.ch) * 0.05f).coerceIn(4f, 12f)
        val tileW = (f.cw - gap) * 0.5f
        val tileH = (f.ch - gap) * 0.5f
        val entries = listOf(
            Triple("LEVEL", IosFormat.levelLabel(b), true),
            Triple("TEMPERATURE", IosFormat.tempLabel(b), false),
            Triple("HEALTH", IosFormat.healthLabel(b), false),
            Triple("VOLTAGE", IosFormat.voltageLabel(b), false)
        )
        entries.forEachIndexed { i, (label, value, hero) ->
            val col = i % 2
            val row = i / 2
            val rect = RectF(
                f.left + col * (tileW + gap),
                f.top + row * (tileH + gap),
                f.left + col * (tileW + gap) + tileW,
                f.top + row * (tileH + gap) + tileH
            )
            IosMetricDraw.tile(canvas, rect, tokens, accent = hero)
            val pad = (minOf(tileW, tileH) * 0.14f).coerceIn(5f, 16f)
            IosKit.text(
                canvas, label, rect.left + pad, rect.top + pad + tileH * 0.12f, tileW - pad * 2f,
                tp(f, tileH * 0.13f, tokens.fgSecondary, true, spacing = 0.10f, min = 6.5f, max = 13f)
            )
            val valuePaint = tp(f, tileH * 0.34f, tokens.fgPrimary, true, min = 11f, max = 38f)
            IosKit.text(
                canvas, value, rect.left + pad, rect.bottom - pad - tileH * 0.06f, tileW - pad * 2f, valuePaint
            )
            if (hero) {
                val status = IosFormat.statusLabel(b)
                IosKit.text(
                    canvas, status, rect.right - pad, rect.top + pad + tileH * 0.12f, tileW * 0.55f,
                    tp(f, tileH * 0.12f, tokens.fgSecondary, false, Paint.Align.RIGHT, min = 6.5f, max = 12f)
                )
            }
        }
    }
}
