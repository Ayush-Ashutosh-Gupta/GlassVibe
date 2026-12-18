package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.text.TextPaint
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import kotlin.math.cos
import kotlin.math.sin

/**
 * Decorative glass widgets rendered in the iOS kit visual language.
 */
object IosDecorativeWidgets {

    fun draw(
        canvas: Canvas,
        f: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        val tokens = f.tokens
        val badge = if (widgetId == "deco_crystal_clock") sysData.clock.localTime else "GLASS"
        val exemptHeader = widgetId == "deco_ambient_color" || widgetId == "deco_transparent_photo" || f.isShort
        val showHeader = customization.showHeader && !exemptHeader
        if (showHeader) {
            IosKit.text(
                canvas, "DECOR", f.left, f.top + f.ch * 0.09f, f.cw * 0.62f,
                tp(f, f.ch * 0.09f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.14f, 7f, 14f)
            )
        }
        if (customization.showBadge && !exemptHeader && badge.isNotEmpty()) {
            IosKit.text(
                canvas, badge, f.right, f.top + f.ch * 0.09f, f.cw * 0.36f,
                tp(f, f.ch * 0.085f, tokens.fgSecondary, true, Paint.Align.RIGHT, 0.04f, 7f, 13f)
            )
        }

        val bodyTop = if (showHeader) f.top + f.ch * 0.18f else f.top
        val bodyBottom = f.bottom
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(8f)
        val midY = bodyTop + bodyH * 0.5f
        val ax = f.axisX()

        when (widgetId) {
            "deco_aurora_glass" -> {
                val p = Path().apply {
                    moveTo(f.left, f.top + f.ch * 0.72f)
                    cubicTo(
                        f.left + f.cw * 0.25f, f.top + f.ch * 0.18f,
                        f.left + f.cw * 0.62f, f.top + f.ch * 0.86f,
                        f.right, f.top + f.ch * 0.28f
                    )
                    lineTo(f.right, f.bottom); lineTo(f.left, f.bottom); close()
                }
                val aurora = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        f.left, f.top + f.ch * 0.2f, f.right, f.top + f.ch * 0.9f,
                        WidgetVisualTokens.withAlpha(tokens.primaryTint, 128),
                        WidgetVisualTokens.withAlpha(tokens.secondaryTint, 145),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawPath(p, aurora)
                val p2 = Path().apply {
                    moveTo(f.left, f.top + f.ch * 0.84f)
                    cubicTo(
                        f.left + f.cw * 0.35f, f.top + f.ch * 0.36f,
                        f.left + f.cw * 0.72f, f.top + f.ch * 0.92f,
                        f.right, f.top + f.ch * 0.48f
                    )
                    lineTo(f.right, f.bottom); lineTo(f.left, f.bottom); close()
                }
                canvas.drawPath(
                    p2,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 82) }
                )
                IosKit.text(
                    canvas, "Northern Aura", ax, f.bottom - f.unit * 0.08f, f.cw,
                    tp(f, f.unit * 0.145f * tokens.textScale, tokens.fgPrimary, true, tokens.paintAlign, 0f, 11f, 28f)
                )
            }

            "deco_crystal_clock" -> {
                val clock = IosKit.readClock(sysData.clock)
                val r = minOf(f.unit * 0.26f, bodyH * 0.44f)
                val cx = f.left + f.cw * 0.72f
                val cy = midY
                val poly = Path()
                val innerPoly = Path()
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45 + 22.5).toDouble())
                    val px = cx + cos(a).toFloat() * r
                    val py = cy + sin(a).toFloat() * r
                    val ix = cx + cos(a).toFloat() * r * 0.72f
                    val iy = cy + sin(a).toFloat() * r * 0.72f
                    if (i == 0) {
                        poly.moveTo(px, py)
                        innerPoly.moveTo(ix, iy)
                    } else {
                        poly.lineTo(px, py)
                        innerPoly.lineTo(ix, iy)
                    }
                }
                poly.close()
                innerPoly.close()
                canvas.drawPath(
                    poly,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 28) }
                )
                canvas.drawPath(
                    poly,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2.4f
                        color = tokens.glowTint
                    }
                )
                canvas.drawPath(
                    innerPoly,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                        color = WidgetVisualTokens.withAlpha(Color.WHITE, 110)
                    }
                )
                val hRad = Math.toRadians(clock.hourAngle.toDouble())
                val mRad = Math.toRadians(clock.minuteAngle.toDouble())
                val handP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = 3f
                    color = tokens.fgPrimary
                }
                canvas.drawLine(cx, cy, cx + sin(hRad).toFloat() * r * 0.50f, cy - cos(hRad).toFloat() * r * 0.50f, handP)
                handP.color = tokens.glowTint
                handP.strokeWidth = 2f
                canvas.drawLine(cx, cy, cx + sin(mRad).toFloat() * r * 0.74f, cy - cos(mRad).toFloat() * r * 0.74f, handP)
                canvas.drawCircle(
                    cx, cy, 3.2f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint }
                )
                IosKit.text(
                    canvas, "Crystal Time", ax, bodyTop + bodyH * 0.46f, f.cw * 0.52f,
                    tp(f, f.unit * 0.135f * tokens.textScale, tokens.fgPrimary, true, tokens.paintAlign, 0f, 10f, 24f)
                )
            }

            "deco_abstract_art" -> {
                val cr = minOf(f.unit * 0.17f, bodyH * 0.28f)
                val ccx = f.left + f.cw * 0.72f
                val ccy = bodyTop + bodyH * 0.34f
                canvas.drawCircle(
                    ccx, ccy, cr,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 190) }
                )
                val block = RectF(f.left + f.cw * 0.12f, bodyTop + bodyH * 0.16f, f.left + f.cw * 0.44f, bodyTop + bodyH * 0.72f)
                IosKit.panel(canvas, block, tokens, f.unit * 0.07f, tokens.secondaryTint)
                IosKit.text(
                    canvas, "Bauhaus Form", ax, f.bottom - f.unit * 0.04f, f.cw * 0.64f,
                    tp(f, f.unit * 0.13f * tokens.textScale, tokens.fgPrimary, true, tokens.paintAlign, 0f, 10f, 24f)
                )
            }

            "deco_digital_art" -> {
                val hy = bodyTop + bodyH * 0.58f
                canvas.drawCircle(
                    f.left + f.cw * 0.74f, hy - f.unit * 0.08f, f.unit * 0.15f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint }
                )
                val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = WidgetVisualTokens.withAlpha(tokens.glowTint, 115)
                    strokeWidth = 1.6f
                }
                for (i in 0..3) {
                    val y = hy + (f.bottom - hy) * (i / 3f)
                    canvas.drawLine(f.left, y, f.right, y, gp)
                }
                IosKit.text(
                    canvas, "Retro Cyber", ax, bodyTop + bodyH * 0.42f, f.cw * 0.60f,
                    tp(f, f.unit * 0.13f * tokens.textScale, tokens.fgPrimary, true, tokens.paintAlign, 0f, 10f, 24f)
                )
            }

            "deco_elegant_date" -> {
                IosKit.text(
                    canvas, "${sysData.calendar.dayOfMonth}", ax, bodyTop + bodyH * 0.54f, f.cw,
                    tp(f, f.unit * 0.24f * tokens.textScale, tokens.fgPrimary, true, tokens.paintAlign, 0f, 16f, 44f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, "${sysData.calendar.dayOfWeek} • ${sysData.calendar.monthTitle}",
                        ax, bodyTop + bodyH * 0.84f, f.cw,
                        tp(f, f.unit * 0.092f * tokens.textScale, tokens.fgSecondary, true, tokens.paintAlign, 0f, 9f, 18f)
                    )
                }
            }

            else -> {
                // deco_liquid_glass_card, deco_gradient_typo, deco_minimal_quote,
                // deco_transparent_photo, deco_ambient_color
                if (widgetId == "deco_liquid_glass_card") {
                    IosKit.glyph(
                        canvas, SharedGlyph.DROPLET, f.right - f.unit * 0.15f, midY, f.unit * 0.15f,
                        tokens, tokens.glowTint, tokens.secondaryTint
                    )
                }
                val label = when (widgetId) {
                    "deco_gradient_typo" -> "Dream in Glass"
                    "deco_minimal_quote" -> "Less Noise. More Clarity."
                    "deco_ambient_color" -> "Ambient Aura"
                    "deco_transparent_photo" -> "Matte Glass Frame"
                    else -> "Liquid Glass"
                }
                IosKit.text(
                    canvas, label, ax, bodyTop + bodyH * 0.54f, f.cw * 0.80f,
                    tp(f, f.unit * 0.145f * tokens.textScale, tokens.fgPrimary, true, tokens.paintAlign, 0f, 11f, 28f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, "GlassVibe Signature Edition", ax, bodyTop + bodyH * 0.82f, f.cw,
                        tp(f, f.unit * 0.074f * tokens.textScale, tokens.fgMuted, false, tokens.paintAlign, 0f, 8f, 15f)
                    )
                }
            }
        }
    }

    private fun tp(
        f: IosFrame,
        rawSize: Float,
        color: Int,
        bold: Boolean,
        align: Paint.Align,
        spacing: Float = 0f,
        min: Float = 6.5f,
        max: Float = 120f
    ): TextPaint = IosKit.paint(
        size = f.size(rawSize, min, max),
        color = color,
        typeface = if (bold) f.tokens.boldTypeface else f.tokens.regularTypeface,
        align = align,
        letterSpacing = spacing
    )
}
