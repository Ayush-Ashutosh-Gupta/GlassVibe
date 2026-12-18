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

    // Per-thread scratch paints, paths and rect: glyphs are drawn many times per widget.
    private val glyphFill = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val glyphStroke = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val glyphPathA = ThreadLocal.withInitial { Path() }
    private val glyphPathB = ThreadLocal.withInitial { Path() }
    private val glyphRect = ThreadLocal.withInitial { RectF() }

    private fun contrastDetail(color: Int): Int {
        val lum = (Color.red(color) * 0.299f + Color.green(color) * 0.587f + Color.blue(color) * 0.114f) / 255f
        return if (lum > 0.58f) 0xFF12161C.toInt() else Color.WHITE
    }

    private fun drawFootprint(canvas: Canvas, x: Float, y: Float, r: Float, fill: Paint?, stroke: Paint?) {
        val rect = glyphRect.get()!!
        rect.set(x - r * 0.23f, y - r * 0.12f, x + r * 0.23f, y + r * 0.56f)
        if (fill != null) canvas.drawOval(rect, fill)
        if (stroke != null) canvas.drawOval(rect, stroke)
        if (fill != null) canvas.drawCircle(x, y - r * 0.30f, r * 0.19f, fill)
        if (stroke != null) canvas.drawCircle(x, y - r * 0.30f, r * 0.19f, stroke)
    }

    private fun drawExtendedGlyph(
        canvas: Canvas,
        glyph: SharedGlyph,
        cx: Float,
        cy: Float,
        r: Float,
        iconStyle: IconStyleOption,
        useFill: Boolean,
        useStroke: Boolean,
        fillPaint: Paint,
        strokePaint: Paint,
        detailColor: Int,
        pA: Path,
        pB: Path,
        rect: RectF
    ) {
        when (glyph) {
            SharedGlyph.CALENDAR -> {
                rect.set(cx - r * 0.72f, cy - r * 0.46f, cx + r * 0.72f, cy + r * 0.76f)
                if (useFill) canvas.drawRoundRect(rect, r * 0.20f, r * 0.20f, fillPaint)
                if (useStroke) canvas.drawRoundRect(rect, r * 0.20f, r * 0.20f, strokePaint)
                strokePaint.color = detailColor
                canvas.drawLine(cx - r * 0.72f, cy - r * 0.10f, cx + r * 0.72f, cy - r * 0.10f, strokePaint)
                canvas.drawLine(cx - r * 0.34f, cy - r * 0.78f, cx - r * 0.34f, cy - r * 0.34f, strokePaint)
                canvas.drawLine(cx + r * 0.34f, cy - r * 0.78f, cx + r * 0.34f, cy - r * 0.34f, strokePaint)
                fillPaint.color = detailColor
                fillPaint.style = Paint.Style.FILL
                for (row in 0..1) {
                    for (col in -1..1) {
                        canvas.drawCircle(cx + col * r * 0.34f, cy + r * (0.16f + row * 0.30f), r * 0.095f, fillPaint)
                    }
                }
            }
            SharedGlyph.FOOTSTEPS -> {
                drawFootprint(canvas, cx - r * 0.33f, cy + r * 0.12f, r, if (useFill) fillPaint else null, if (useStroke) strokePaint else null)
                drawFootprint(canvas, cx + r * 0.33f, cy - r * 0.12f, r, if (useFill) fillPaint else null, if (useStroke) strokePaint else null)
            }
            SharedGlyph.GLOBE -> {
                val gr = r * 0.74f
                if (useFill) canvas.drawCircle(cx, cy, gr, fillPaint)
                if (useStroke) canvas.drawCircle(cx, cy, gr, strokePaint)
                strokePaint.color = detailColor
                rect.set(cx - gr * 0.46f, cy - gr, cx + gr * 0.46f, cy + gr)
                canvas.drawOval(rect, strokePaint)
                val lat = gr * 0.42f
                val halfW = kotlin.math.sqrt(gr * gr - lat * lat)
                canvas.drawLine(cx - halfW, cy - lat, cx + halfW, cy - lat, strokePaint)
                canvas.drawLine(cx - halfW, cy + lat, cx + halfW, cy + lat, strokePaint)
            }
            SharedGlyph.CPU -> {
                val half = r * 0.44f
                rect.set(cx - half, cy - half, cx + half, cy + half)
                val corner = r * 0.16f
                if (useFill) canvas.drawRoundRect(rect, corner, corner, fillPaint)
                if (useStroke) canvas.drawRoundRect(rect, corner, corner, strokePaint)
                strokePaint.color = detailColor
                for (o in floatArrayOf(-0.24f, 0f, 0.24f)) {
                    val d = r * o
                    canvas.drawLine(cx + d, cy - half, cx + d, cy - r * 0.78f, strokePaint)
                    canvas.drawLine(cx + d, cy + half, cx + d, cy + r * 0.78f, strokePaint)
                    canvas.drawLine(cx - half, cy + d, cx - r * 0.78f, cy + d, strokePaint)
                    canvas.drawLine(cx + half, cy + d, cx + r * 0.78f, cy + d, strokePaint)
                }
                val inner = r * 0.18f
                rect.set(cx - inner, cy - inner, cx + inner, cy + inner)
                canvas.drawRoundRect(rect, r * 0.05f, r * 0.05f, strokePaint)
            }
            SharedGlyph.TROPHY -> {
                pA.reset()
                pA.moveTo(cx - r * 0.44f, cy - r * 0.66f)
                pA.lineTo(cx + r * 0.44f, cy - r * 0.66f)
                pA.cubicTo(cx + r * 0.44f, cy - r * 0.20f, cx + r * 0.24f, cy + r * 0.06f, cx, cy + r * 0.06f)
                pA.cubicTo(cx - r * 0.24f, cy + r * 0.06f, cx - r * 0.44f, cy - r * 0.20f, cx - r * 0.44f, cy - r * 0.66f)
                pA.close()
                if (useFill) canvas.drawPath(pA, fillPaint)
                if (useStroke) canvas.drawPath(pA, strokePaint)
                strokePaint.color = detailColor
                rect.set(cx - r * 0.74f, cy - r * 0.56f, cx - r * 0.18f, cy - r * 0.02f)
                canvas.drawArc(rect, 90f, 180f, false, strokePaint)
                rect.set(cx + r * 0.18f, cy - r * 0.56f, cx + r * 0.74f, cy - r * 0.02f)
                canvas.drawArc(rect, -90f, 180f, false, strokePaint)
                canvas.drawLine(cx, cy + r * 0.06f, cx, cy + r * 0.46f, strokePaint)
                canvas.drawLine(cx - r * 0.34f, cy + r * 0.64f, cx + r * 0.34f, cy + r * 0.64f, strokePaint)
            }
            SharedGlyph.SPARKLE -> {
                val sr = r * 0.74f
                pA.reset()
                pA.moveTo(cx, cy - sr)
                pA.quadTo(cx + sr * 0.20f, cy - sr * 0.20f, cx + sr, cy)
                pA.quadTo(cx + sr * 0.20f, cy + sr * 0.20f, cx, cy + sr)
                pA.quadTo(cx - sr * 0.20f, cy + sr * 0.20f, cx - sr, cy)
                pA.quadTo(cx - sr * 0.20f, cy - sr * 0.20f, cx, cy - sr)
                pA.close()
                if (useFill) canvas.drawPath(pA, fillPaint)
                if (useStroke) canvas.drawPath(pA, strokePaint)
                val sx = cx + r * 0.60f
                val sy = cy - r * 0.56f
                val ss = r * 0.28f
                pB.reset()
                pB.moveTo(sx, sy - ss)
                pB.quadTo(sx + ss * 0.20f, sy - ss * 0.20f, sx + ss, sy)
                pB.quadTo(sx + ss * 0.20f, sy + ss * 0.20f, sx, sy + ss)
                pB.quadTo(sx - ss * 0.20f, sy + ss * 0.20f, sx - ss, sy)
                pB.quadTo(sx - ss * 0.20f, sy - ss * 0.20f, sx, sy - ss)
                pB.close()
                if (useFill) canvas.drawPath(pB, fillPaint)
                if (useStroke) canvas.drawPath(pB, strokePaint)
            }
            SharedGlyph.GAMEPAD -> {
                rect.set(cx - r * 0.86f, cy - r * 0.44f, cx + r * 0.86f, cy + r * 0.44f)
                val corner = r * 0.44f
                if (useFill) canvas.drawRoundRect(rect, corner, corner, fillPaint)
                if (useStroke) canvas.drawRoundRect(rect, corner, corner, strokePaint)
                strokePaint.color = detailColor
                canvas.drawLine(cx - r * 0.54f, cy, cx - r * 0.26f, cy, strokePaint)
                canvas.drawLine(cx - r * 0.40f, cy - r * 0.14f, cx - r * 0.40f, cy + r * 0.14f, strokePaint)
                fillPaint.color = detailColor
                fillPaint.style = Paint.Style.FILL
                canvas.drawCircle(cx + r * 0.28f, cy - r * 0.12f, r * 0.085f, fillPaint)
                canvas.drawCircle(cx + r * 0.48f, cy + r * 0.10f, r * 0.085f, fillPaint)
            }
            SharedGlyph.SPEAKER -> {
                pA.reset()
                pA.moveTo(cx - r * 0.62f, cy - r * 0.24f)
                pA.lineTo(cx - r * 0.30f, cy - r * 0.24f)
                pA.lineTo(cx + r * 0.06f, cy - r * 0.58f)
                pA.lineTo(cx + r * 0.06f, cy + r * 0.58f)
                pA.lineTo(cx - r * 0.30f, cy + r * 0.24f)
                pA.lineTo(cx - r * 0.62f, cy + r * 0.24f)
                pA.close()
                if (useFill) canvas.drawPath(pA, fillPaint)
                if (useStroke) canvas.drawPath(pA, strokePaint)
                strokePaint.color = detailColor
                rect.set(cx - r * 0.52f, cy - r * 0.42f, cx + r * 0.34f, cy + r * 0.42f)
                canvas.drawArc(rect, -44f, 88f, false, strokePaint)
                rect.set(cx - r * 0.76f, cy - r * 0.68f, cx + r * 0.60f, cy + r * 0.68f)
                canvas.drawArc(rect, -44f, 88f, false, strokePaint)
            }
            SharedGlyph.SHIELD -> {
                pA.reset()
                pA.moveTo(cx, cy - r * 0.84f)
                pA.cubicTo(cx + r * 0.30f, cy - r * 0.66f, cx + r * 0.54f, cy - r * 0.60f, cx + r * 0.64f, cy - r * 0.54f)
                pA.lineTo(cx + r * 0.64f, cy + r * 0.04f)
                pA.cubicTo(cx + r * 0.64f, cy + r * 0.46f, cx + r * 0.34f, cy + r * 0.70f, cx, cy + r * 0.86f)
                pA.cubicTo(cx - r * 0.34f, cy + r * 0.70f, cx - r * 0.64f, cy + r * 0.46f, cx - r * 0.64f, cy + r * 0.04f)
                pA.lineTo(cx - r * 0.64f, cy - r * 0.54f)
                pA.cubicTo(cx - r * 0.54f, cy - r * 0.60f, cx - r * 0.30f, cy - r * 0.66f, cx, cy - r * 0.84f)
                pA.close()
                if (useFill) canvas.drawPath(pA, fillPaint)
                if (useStroke) canvas.drawPath(pA, strokePaint)
                strokePaint.color = detailColor
                pB.reset()
                pB.moveTo(cx - r * 0.26f, cy + r * 0.02f)
                pB.lineTo(cx - r * 0.06f, cy + r * 0.24f)
                pB.lineTo(cx + r * 0.30f, cy - r * 0.20f)
                canvas.drawPath(pB, strokePaint)
            }
            SharedGlyph.FLAME -> {
                pA.reset()
                pA.moveTo(cx + r * 0.04f, cy - r * 0.88f)
                pA.cubicTo(cx + r * 0.20f, cy - r * 0.48f, cx + r * 0.68f, cy - r * 0.26f, cx + r * 0.62f, cy + r * 0.22f)
                pA.cubicTo(cx + r * 0.58f, cy + r * 0.62f, cx + r * 0.28f, cy + r * 0.84f, cx, cy + r * 0.84f)
                pA.cubicTo(cx - r * 0.36f, cy + r * 0.84f, cx - r * 0.66f, cy + r * 0.54f, cx - r * 0.62f, cy + r * 0.16f)
                pA.cubicTo(cx - r * 0.60f, cy - r * 0.12f, cx - r * 0.40f, cy - r * 0.16f, cx - r * 0.34f, cy - r * 0.44f)
                pA.cubicTo(cx - r * 0.30f, cy - r * 0.20f, cx - r * 0.14f, cy - r * 0.18f, cx - r * 0.12f, cy - r * 0.40f)
                pA.cubicTo(cx - r * 0.10f, cy - r * 0.62f, cx - r * 0.04f, cy - r * 0.76f, cx + r * 0.04f, cy - r * 0.88f)
                pA.close()
                if (useFill) canvas.drawPath(pA, fillPaint)
                if (useStroke) canvas.drawPath(pA, strokePaint)
                strokePaint.color = detailColor
                pB.reset()
                pB.moveTo(cx, cy + r * 0.56f)
                pB.cubicTo(cx + r * 0.26f, cy + r * 0.34f, cx + r * 0.16f, cy + r * 0.02f, cx, cy - r * 0.14f)
                pB.cubicTo(cx - r * 0.16f, cy + r * 0.02f, cx - r * 0.26f, cy + r * 0.34f, cx, cy + r * 0.56f)
                pB.close()
                canvas.drawPath(pB, strokePaint)
            }
            else -> {
                if (useFill) canvas.drawCircle(cx, cy, r * 0.40f, fillPaint)
                canvas.drawCircle(cx, cy, r * 0.40f, strokePaint)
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
        val fillPaint = glyphFill.get()!!
        fillPaint.reset()
        fillPaint.isAntiAlias = true
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = when (iconStyle) {
            IconStyleOption.DUOTONE -> WidgetVisualTokens.withAlpha(primaryColor, 95)
            IconStyleOption.MINIMAL -> WidgetVisualTokens.withAlpha(primaryColor, 185)
            else -> primaryColor
        }
        val strokePaint = glyphStroke.get()!!
        strokePaint.reset()
        strokePaint.isAntiAlias = true
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = strokeW
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeJoin = Paint.Join.ROUND
        strokePaint.color = if (iconStyle == IconStyleOption.DUOTONE) secondaryColor else primaryColor
        val pA = glyphPathA.get()!!
        val pB = glyphPathB.get()!!
        val rect = glyphRect.get()!!
        val detailColor = when (iconStyle) {
            IconStyleOption.FILLED -> contrastDetail(primaryColor)
            IconStyleOption.DUOTONE -> secondaryColor
            else -> primaryColor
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
                val cloudPath = pA
                cloudPath.reset()
                cloudPath.addCircle(cx - radius * 0.28f, cy + radius * 0.08f, radius * 0.34f, Path.Direction.CW)
                cloudPath.addCircle(cx + radius * 0.04f, cy - radius * 0.14f, radius * 0.42f, Path.Direction.CW)
                cloudPath.addCircle(cx + radius * 0.36f, cy + radius * 0.10f, radius * 0.30f, Path.Direction.CW)
                cloudPath.addRect(cx - radius * 0.32f, cy + radius * 0.06f, cx + radius * 0.38f, cy + radius * 0.42f, Path.Direction.CW)
                if (useFill) canvas.drawPath(cloudPath, fillPaint)
                if (useStroke) canvas.drawPath(cloudPath, strokePaint)
                if (glyph == SharedGlyph.RAIN) {
                    val saved = strokePaint.color
                    strokePaint.color = secondaryColor
                    for (dx in floatArrayOf(-0.26f, 0.04f, 0.34f)) {
                        canvas.drawLine(
                            cx + radius * dx, cy + radius * 0.54f,
                            cx + radius * (dx - 0.10f), cy + radius * 0.88f,
                            strokePaint
                        )
                    }
                    strokePaint.color = saved
                } else if (glyph == SharedGlyph.STORM) {
                    val bolt = pA
                    bolt.reset()
                    bolt.moveTo(cx + radius * 0.08f, cy + radius * 0.44f)
                    bolt.lineTo(cx - radius * 0.14f, cy + radius * 0.72f)
                    bolt.lineTo(cx + radius * 0.06f, cy + radius * 0.72f)
                    bolt.lineTo(cx - radius * 0.08f, cy + radius * 0.98f)
                    canvas.drawPath(bolt, strokePaint)
                }
            }
            SharedGlyph.MOON -> {
                pA.reset()
                pA.addCircle(cx, cy, radius * 0.72f, Path.Direction.CW)
                pB.reset()
                pB.addCircle(cx + radius * 0.34f, cy - radius * 0.24f, radius * 0.60f, Path.Direction.CW)
                pA.op(pB, Path.Op.DIFFERENCE)
                if (useFill) canvas.drawPath(pA, fillPaint)
                if (useStroke) canvas.drawPath(pA, strokePaint)
            }
            SharedGlyph.BOLT -> {
                pA.reset()
                pA.moveTo(cx + radius * 0.12f, cy - radius * 0.84f)
                pA.lineTo(cx - radius * 0.42f, cy + radius * 0.08f)
                pA.lineTo(cx + radius * 0.02f, cy + radius * 0.08f)
                pA.lineTo(cx - radius * 0.16f, cy + radius * 0.84f)
                pA.lineTo(cx + radius * 0.44f, cy - radius * 0.08f)
                pA.lineTo(cx - radius * 0.02f, cy - radius * 0.08f)
                pA.close()
                if (useFill) canvas.drawPath(pA, fillPaint)
                if (useStroke) canvas.drawPath(pA, strokePaint)
            }
            SharedGlyph.DROPLET -> {
                pA.reset()
                pA.moveTo(cx, cy - radius * 0.84f)
                pA.cubicTo(cx + radius * 0.70f, cy - radius * 0.06f, cx + radius * 0.64f, cy + radius * 0.80f, cx, cy + radius * 0.80f)
                pA.cubicTo(cx - radius * 0.64f, cy + radius * 0.80f, cx - radius * 0.70f, cy - radius * 0.06f, cx, cy - radius * 0.84f)
                pA.close()
                if (useFill) canvas.drawPath(pA, fillPaint)
                if (useStroke) canvas.drawPath(pA, strokePaint)
            }
            SharedGlyph.HEART -> {
                pA.reset()
                pA.moveTo(cx, cy + radius * 0.74f)
                pA.cubicTo(cx - radius * 0.96f, cy + radius * 0.14f, cx - radius * 0.82f, cy - radius * 0.74f, cx, cy - radius * 0.24f)
                pA.cubicTo(cx + radius * 0.82f, cy - radius * 0.74f, cx + radius * 0.96f, cy + radius * 0.14f, cx, cy + radius * 0.74f)
                pA.close()
                if (useFill) canvas.drawPath(pA, fillPaint)
                if (useStroke) canvas.drawPath(pA, strokePaint)
            }
            SharedGlyph.CHECK -> {
                rect.set(cx - radius * 0.75f, cy - radius * 0.75f, cx + radius * 0.75f, cy + radius * 0.75f)
                if (useFill) canvas.drawRoundRect(rect, radius * 0.35f, radius * 0.35f, fillPaint)
                canvas.drawRoundRect(rect, radius * 0.35f, radius * 0.35f, strokePaint)
                pA.reset()
                pA.moveTo(cx - radius * 0.34f, cy + radius * 0.02f)
                pA.lineTo(cx - radius * 0.08f, cy + radius * 0.30f)
                pA.lineTo(cx + radius * 0.38f, cy - radius * 0.26f)
                if (iconStyle == IconStyleOption.FILLED) strokePaint.color = Color.WHITE
                canvas.drawPath(pA, strokePaint)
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
                    rect.set(cx - r, cy + radius * 0.32f - r, cx + r, cy + radius * 0.32f + r)
                    canvas.drawArc(rect, -135f, 90f, false, strokePaint)
                }
                canvas.drawCircle(cx, cy + radius * 0.38f, radius * 0.11f, fillPaint)
            }
            SharedGlyph.CLOCK -> {
                if (useFill) canvas.drawCircle(cx, cy, radius * 0.75f, fillPaint)
                canvas.drawCircle(cx, cy, radius * 0.75f, strokePaint)
                canvas.drawLine(cx, cy, cx, cy - radius * 0.42f, strokePaint)
                canvas.drawLine(cx, cy, cx + radius * 0.34f, cy + radius * 0.14f, strokePaint)
            }
            else -> drawExtendedGlyph(
                canvas, glyph, cx, cy, radius, iconStyle, useFill, useStroke,
                fillPaint, strokePaint, detailColor, pA, pB, rect
            )
        }
    }
}
