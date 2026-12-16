package com.aagstudios.glassvibe.widgets.shared

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.aagstudios.glassvibe.model.ContentAlignmentOption
import com.aagstudios.glassvibe.model.IconStyleOption
import com.aagstudios.glassvibe.model.WidgetCustomization
import kotlin.math.cos
import kotlin.math.sin

enum class SharedGlyph {
    SUN, CLOUD, RAIN, MOON, STORM, BOLT,
    DROPLET, HEART, FOOTSTEPS, FLAME,
    MUSIC, SPEAKER, SHIELD, CLOCK,
    CALENDAR, CHECK, TROPHY, SPARKLE, GAMEPAD, GLOBE, CPU, WIFI
}

object SharedIconDrawer {

    fun drawHeaderAndBadge(
        canvas: Canvas,
        w: Float,
        pad: Float,
        unit: Float,
        titleText: String,
        badgeText: String?,
        customization: WidgetCustomization,
        tokens: WidgetVisualTokens,
        exemptHeader: Boolean = false,
        drawVisible: Boolean = true
    ): Float {
        val showHeader = customization.showHeader && !exemptHeader
        val showBadge = customization.showBadge && !badgeText.isNullOrBlank()
        if (!showHeader && !showBadge) return pad

        val headerTextSize = (unit * 0.062f * tokens.textScale).coerceIn(8.5f, 18f)
        val badgeTextSize = (unit * 0.056f * tokens.textScale).coerceIn(8f, 15.5f)
        val rowHeight = maxOf(headerTextSize * 1.45f, badgeTextSize * 1.9f)
        if (!drawVisible) {
            return pad + rowHeight + unit * 0.03f
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.fgMuted
            typeface = tokens.boldTypeface
            textSize = headerTextSize
            letterSpacing = 0.08f
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.glowTint
            typeface = tokens.boldTypeface
            textSize = badgeTextSize
            letterSpacing = 0.05f
        }

        val badgeW = if (showBadge) {
            (badgePaint.measureText(badgeText!!) + unit * 0.11f).coerceAtMost((w - pad * 2f) * 0.48f)
        } else 0f

        if (showBadge) {
            val badgeX = if (tokens.alignment == ContentAlignmentOption.END && !showHeader) pad else w - pad - badgeW
            val badgeRect = RectF(badgeX, pad * 0.90f, badgeX + badgeW, pad * 0.90f + badgeTextSize * 1.72f)
            val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                val topPill = WidgetVisualTokens.blendColors(tokens.pillSurface, tokens.glowTint, 0.24f)
                val botPill = WidgetVisualTokens.blendColors(tokens.pillSurface, tokens.primaryTint, 0.12f)
                shader = android.graphics.LinearGradient(
                    badgeRect.left, badgeRect.top, badgeRect.left, badgeRect.bottom,
                    topPill, botPill, android.graphics.Shader.TileMode.CLAMP
                )
            }
            val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.05f
                color = WidgetVisualTokens.withAlpha(tokens.glowTint, if (tokens.isDark) 132 else 155)
            }
            canvas.drawRoundRect(badgeRect, badgeRect.height() * 0.5f, badgeRect.height() * 0.5f, pillFill)
            canvas.drawRoundRect(badgeRect, badgeRect.height() * 0.5f, badgeRect.height() * 0.5f, pillBorder)
            badgePaint.textAlign = Paint.Align.CENTER
            SharedTextHelper.drawFittedText(
                canvas,
                badgeText,
                badgeRect.centerX(),
                badgeRect.centerY() + badgeTextSize * 0.34f,
                badgeRect.width() - unit * 0.05f,
                badgePaint
            )
        }

        if (showHeader) {
            val availW = (w - pad * 2f - (if (showBadge) badgeW + unit * 0.05f else 0f)).coerceAtLeast(24f)
            val baseline = pad + headerTextSize * 1.05f
            val alignX = when (tokens.alignment) {
                ContentAlignmentOption.CENTER -> {
                    headerPaint.textAlign = Paint.Align.CENTER
                    pad + availW * 0.5f
                }
                ContentAlignmentOption.END -> {
                    headerPaint.textAlign = Paint.Align.RIGHT
                    pad + availW
                }
                ContentAlignmentOption.START -> {
                    headerPaint.textAlign = Paint.Align.LEFT
                    pad
                }
            }
            SharedTextHelper.drawFittedText(canvas, titleText.uppercase(), alignX, baseline, availW, headerPaint)
        }

        return pad + rowHeight + unit * 0.03f
    }

    fun drawGlassSubCard(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        tokens: WidgetVisualTokens,
        accentTint: Int? = null,
        highlightBorder: Boolean = false
    ) {
        val baseColor = if (accentTint != null) {
            WidgetVisualTokens.blendColors(tokens.cardInnerSurface, accentTint, 0.24f)
        } else {
            tokens.cardInnerSurface
        }
        val topHighlight = WidgetVisualTokens.blendColors(
            baseColor,
            Color.WHITE,
            if (tokens.isDark) 0.14f else 0.42f
        )
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                topHighlight, baseColor, android.graphics.Shader.TileMode.CLAMP
            )
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (highlightBorder) 1.55f else 0.95f
            val topRim = if (highlightBorder && accentTint != null) {
                WidgetVisualTokens.withAlpha(accentTint, 195)
            } else {
                WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 78 else 185)
            }
            val botRim = if (highlightBorder && accentTint != null) {
                WidgetVisualTokens.withAlpha(accentTint, 115)
            } else {
                tokens.pillBorder
            }
            shader = android.graphics.LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                topRim, botRim, android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, fill)
        // Subtle top inner glass glint line
        if (rect.width() > 24f && rect.height() > 14f) {
            val glint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 1f
                color = WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 52 else 145)
            }
            val inset = (radius * 0.45f).coerceIn(4f, rect.width() * 0.25f)
            canvas.drawLine(rect.left + inset, rect.top + 1.2f, rect.right - inset, rect.top + 1.2f, glint)
        }
        canvas.drawRoundRect(rect, radius, radius, stroke)
    }

    fun drawProgressPill(
        canvas: Canvas,
        rect: RectF,
        fraction: Float,
        tokens: WidgetVisualTokens,
        fillColor: Int = tokens.glowTint,
        secondaryColor: Int = tokens.secondaryTint
    ) {
        val r = rect.height() * 0.5f
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.pillSurface }
        val trackStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.75f
            color = WidgetVisualTokens.withAlpha(tokens.pillBorder, 90)
        }
        canvas.drawRoundRect(rect, r, r, track)
        canvas.drawRoundRect(rect, r, r, trackStroke)
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0.01f) {
            val fillW = (rect.width() * clamped).coerceAtLeast(rect.height())
            val fillRect = RectF(rect.left, rect.top, (rect.left + fillW).coerceAtMost(rect.right), rect.bottom)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.LinearGradient(
                    fillRect.left, fillRect.top, fillRect.right, fillRect.bottom,
                    fillColor, secondaryColor, android.graphics.Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(fillRect, r, r, fillPaint)
            if (fillRect.height() >= 4f && fillRect.width() > 8f) {
                val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = WidgetVisualTokens.withAlpha(Color.WHITE, 95)
                    strokeWidth = 1f
                }
                canvas.drawLine(
                    fillRect.left + r * 0.7f, fillRect.top + 1.1f,
                    (fillRect.right - r * 0.7f).coerceAtLeast(fillRect.left + r * 0.7f), fillRect.top + 1.1f,
                    sheen
                )
            }
        }
    }

    fun drawGlyph(
        canvas: Canvas,
        glyph: SharedGlyph,
        cx: Float,
        cy: Float,
        radius: Float,
        iconStyle: IconStyleOption,
        primaryColor: Int,
        secondaryColor: Int
    ) {
        val strokeW = (radius * 0.16f).coerceIn(1.2f, 3.5f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = when (iconStyle) {
                IconStyleOption.DUOTONE -> WidgetVisualTokens.withAlpha(primaryColor, 95)
                IconStyleOption.MINIMAL -> WidgetVisualTokens.withAlpha(primaryColor, 185)
                else -> primaryColor
            }
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = if (iconStyle == IconStyleOption.DUOTONE) secondaryColor else primaryColor
        }
        val useFill = iconStyle == IconStyleOption.FILLED || iconStyle == IconStyleOption.DUOTONE
        val useStroke = iconStyle == IconStyleOption.OUTLINED || iconStyle == IconStyleOption.DUOTONE || iconStyle == IconStyleOption.MINIMAL

        when (glyph) {
            SharedGlyph.SUN -> {
                val coreR = radius * 0.46f
                if (useFill) canvas.drawCircle(cx, cy, coreR, fillPaint)
                if (useStroke) canvas.drawCircle(cx, cy, coreR, strokePaint)
                val rayCount = if (iconStyle == IconStyleOption.MINIMAL) 4 else 8
                for (i in 0 until rayCount) {
                    val a = Math.toRadians((i * (360.0 / rayCount)))
                    val r1 = radius * 0.68f
                    val r2 = radius * 0.94f
                    canvas.drawLine(
                        cx + cos(a).toFloat() * r1, cy + sin(a).toFloat() * r1,
                        cx + cos(a).toFloat() * r2, cy + sin(a).toFloat() * r2,
                        strokePaint
                    )
                }
            }
            SharedGlyph.CLOUD, SharedGlyph.RAIN, SharedGlyph.STORM -> {
                val cloudPath = Path().apply {
                    addCircle(cx - radius * 0.28f, cy + radius * 0.08f, radius * 0.34f, Path.Direction.CW)
                    addCircle(cx + radius * 0.04f, cy - radius * 0.14f, radius * 0.42f, Path.Direction.CW)
                    addCircle(cx + radius * 0.36f, cy + radius * 0.10f, radius * 0.30f, Path.Direction.CW)
                    addRect(cx - radius * 0.32f, cy + radius * 0.06f, cx + radius * 0.38f, cy + radius * 0.42f, Path.Direction.CW)
                }
                if (useFill) canvas.drawPath(cloudPath, fillPaint)
                if (useStroke) canvas.drawPath(cloudPath, strokePaint)
                if (glyph == SharedGlyph.RAIN) {
                    val dropP = Paint(strokePaint).apply { color = secondaryColor }
                    for (dx in floatArrayOf(-0.26f, 0.04f, 0.34f)) {
                        canvas.drawLine(
                            cx + radius * dx, cy + radius * 0.54f,
                            cx + radius * (dx - 0.10f), cy + radius * 0.88f,
                            dropP
                        )
                    }
                } else if (glyph == SharedGlyph.STORM) {
                    val bolt = Path().apply {
                        moveTo(cx + radius * 0.08f, cy + radius * 0.44f)
                        lineTo(cx - radius * 0.14f, cy + radius * 0.72f)
                        lineTo(cx + radius * 0.06f, cy + radius * 0.72f)
                        lineTo(cx - radius * 0.08f, cy + radius * 0.98f)
                    }
                    canvas.drawPath(bolt, strokePaint)
                }
            }
            SharedGlyph.MOON -> {
                val path = Path().apply {
                    addCircle(cx, cy, radius * 0.72f, Path.Direction.CW)
                }
                val cut = Path().apply {
                    addCircle(cx + radius * 0.34f, cy - radius * 0.24f, radius * 0.60f, Path.Direction.CW)
                }
                path.op(cut, Path.Op.DIFFERENCE)
                if (useFill) canvas.drawPath(path, fillPaint)
                if (useStroke) canvas.drawPath(path, strokePaint)
            }
            SharedGlyph.BOLT -> {
                val p = Path().apply {
                    moveTo(cx + radius * 0.12f, cy - radius * 0.84f)
                    lineTo(cx - radius * 0.42f, cy + radius * 0.08f)
                    lineTo(cx + radius * 0.02f, cy + radius * 0.08f)
                    lineTo(cx - radius * 0.16f, cy + radius * 0.84f)
                    lineTo(cx + radius * 0.44f, cy - radius * 0.08f)
                    lineTo(cx - radius * 0.02f, cy - radius * 0.08f)
                    close()
                }
                if (useFill) canvas.drawPath(p, fillPaint)
                if (useStroke) canvas.drawPath(p, strokePaint)
            }
            SharedGlyph.DROPLET -> {
                val p = Path().apply {
                    moveTo(cx, cy - radius * 0.84f)
                    cubicTo(cx + radius * 0.70f, cy - radius * 0.06f, cx + radius * 0.64f, cy + radius * 0.80f, cx, cy + radius * 0.80f)
                    cubicTo(cx - radius * 0.64f, cy + radius * 0.80f, cx - radius * 0.70f, cy - radius * 0.06f, cx, cy - radius * 0.84f)
                    close()
                }
                if (useFill) canvas.drawPath(p, fillPaint)
                if (useStroke) canvas.drawPath(p, strokePaint)
            }
            SharedGlyph.HEART -> {
                val p = Path().apply {
                    moveTo(cx, cy + radius * 0.74f)
                    cubicTo(cx - radius * 0.96f, cy + radius * 0.14f, cx - radius * 0.82f, cy - radius * 0.74f, cx, cy - radius * 0.24f)
                    cubicTo(cx + radius * 0.82f, cy - radius * 0.74f, cx + radius * 0.96f, cy + radius * 0.14f, cx, cy + radius * 0.74f)
                    close()
                }
                if (useFill) canvas.drawPath(p, fillPaint)
                if (useStroke) canvas.drawPath(p, strokePaint)
            }
            SharedGlyph.CHECK -> {
                val box = RectF(cx - radius * 0.75f, cy - radius * 0.75f, cx + radius * 0.75f, cy + radius * 0.75f)
                if (useFill) canvas.drawRoundRect(box, radius * 0.35f, radius * 0.35f, fillPaint)
                canvas.drawRoundRect(box, radius * 0.35f, radius * 0.35f, strokePaint)
                val checkP = Path().apply {
                    moveTo(cx - radius * 0.34f, cy + radius * 0.02f)
                    lineTo(cx - radius * 0.08f, cy + radius * 0.30f)
                    lineTo(cx + radius * 0.38f, cy - radius * 0.26f)
                }
                val chkPaint = Paint(strokePaint).apply {
                    color = if (iconStyle == IconStyleOption.FILLED) Color.WHITE else strokePaint.color
                }
                canvas.drawPath(checkP, chkPaint)
            }
            SharedGlyph.MUSIC -> {
                val stemX = cx + radius * 0.22f
                canvas.drawCircle(cx - radius * 0.20f, cy + radius * 0.44f, radius * 0.26f, if (useFill) fillPaint else strokePaint)
                canvas.drawLine(stemX - radius * 0.18f, cy + radius * 0.42f, stemX - radius * 0.18f, cy - radius * 0.56f, strokePaint)
                canvas.drawLine(stemX - radius * 0.18f, cy - radius * 0.56f, cx + radius * 0.48f, cy - radius * 0.36f, strokePaint)
            }
            SharedGlyph.WIFI -> {
                for (i in 1..3) {
                    val r = radius * (i * 0.28f)
                    val oval = RectF(cx - r, cy + radius * 0.32f - r, cx + r, cy + radius * 0.32f + r)
                    canvas.drawArc(oval, -135f, 90f, false, strokePaint)
                }
                canvas.drawCircle(cx, cy + radius * 0.38f, radius * 0.11f, fillPaint)
            }
            SharedGlyph.CLOCK -> {
                if (useFill) canvas.drawCircle(cx, cy, radius * 0.75f, fillPaint)
                canvas.drawCircle(cx, cy, radius * 0.75f, strokePaint)
                canvas.drawLine(cx, cy, cx, cy - radius * 0.42f, strokePaint)
                canvas.drawLine(cx, cy, cx + radius * 0.34f, cy + radius * 0.14f, strokePaint)
            }
            else -> {
                // Crisp faceted diamond star emblem for TROPHY / SPARKLE / CPU / GLOBE / GAMEPAD / SHIELD / FLAME / FOOTSTEPS / SPEAKER / CALENDAR
                val p = Path().apply {
                    moveTo(cx, cy - radius * 0.78f)
                    lineTo(cx + radius * 0.66f, cy)
                    lineTo(cx, cy + radius * 0.78f)
                    lineTo(cx - radius * 0.66f, cy)
                    close()
                }
                if (useFill) canvas.drawPath(p, fillPaint)
                if (useStroke) canvas.drawPath(p, strokePaint)
                canvas.drawCircle(cx, cy, radius * 0.18f, strokePaint)
            }
        }
    }
}
