package com.aagstudios.glassvibe.widgets.shared

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.widgets.toArgbInt
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Single source of truth for GlassVibe's Apple Liquid Glass × futuristic obsidian/pearl card shell,
 * inner highlights, outer specular/neon rims, shadow halo, and viscosity-aware 360° fluid wave.
 * Invoked identically by Jetpack Compose [WidgetRenderer] and AppWidget [GlassWidgetBitmapRenderer].
 */
object SharedWidgetShellRenderer {

    fun computeCardRect(width: Float, height: Float, includeOuterShadowMargin: Boolean = true): RectF {
        val unit = minOf(width, height)
        val pad = if (includeOuterShadowMargin) (unit * 0.026f).coerceIn(2.5f, 9f) else 0f
        return RectF(pad, pad, (width - pad).coerceAtLeast(pad + 4f), (height - pad).coerceAtLeast(pad + 4f))
    }

    fun computeCornerRadius(width: Float, height: Float, customization: WidgetCustomization): Float {
        val unit = minOf(width, height)
        return (customization.cornerRadiusDp * (unit / 180f))
            .coerceIn(unit * 0.07f, unit * 0.44f)
    }

    fun drawBackgroundShell(
        canvas: Canvas,
        width: Float,
        height: Float,
        customization: WidgetCustomization,
        photoFile: File? = null,
        includeOuterShadowMargin: Boolean = true
    ) {
        val primaryTint = customization.resolveTint().primaryColor.toArgbInt()
        val glowTint = customization.resolveTint().glowColor.toArgbInt()
        val secTint = customization.resolveSecondaryTint().primaryColor.toArgbInt()
        val cardRect = computeCardRect(width, height, includeOuterShadowMargin)
        val cornerRadius = computeCornerRadius(width, height, customization)

        // 1. Subtle ambient drop/elevation shadow halo driven independently by shadowIntensity
        if (includeOuterShadowMargin && customization.shadowIntensity > 0.04f) {
            val sAlpha = (customization.shadowIntensity.coerceIn(0f, 1f) * 110).roundToInt()
            val shadowRect = RectF(
                cardRect.left - 1f,
                cardRect.top + 1.5f,
                cardRect.right + 1f,
                cardRect.bottom + 3f
            )
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (minOf(width, height) * 0.032f).coerceIn(2f, 8f)
                color = Color.argb(sAlpha, 4, 4, 4)
            }
            canvas.drawRoundRect(shadowRect, cornerRadius + 1.5f, cornerRadius + 1.5f, shadowPaint)
        }

        val clipPath = Path().apply {
            addRoundRect(cardRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)

        drawGlassShellFill(canvas, width, height, cardRect, cornerRadius, customization, primaryTint, secTint, glowTint)

        if (photoFile != null && photoFile.exists()) {
            val photoBmp = decodeSampledPhoto(photoFile, width.roundToInt(), height.roundToInt())
            if (photoBmp != null) {
                try {
                    drawCenterCroppedBitmap(canvas, photoBmp, width, height)
                    // Luxury subtle dark vignette so foreground typography remains legible
                    val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, cardRect.top, 0f, cardRect.bottom,
                            intArrayOf(
                                Color.argb(55, 4, 4, 4),
                                Color.argb(20, 4, 4, 4),
                                Color.argb(145, 4, 4, 4)
                            ),
                            floatArrayOf(0f, 0.45f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, vignette)
                } finally {
                    photoBmp.recycle()
                }
            }
        }

        canvas.restore()
    }

    fun drawForegroundOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        customization: WidgetCustomization,
        includeOuterShadowMargin: Boolean = true
    ) {
        val primaryTint = customization.resolveTint().primaryColor.toArgbInt()
        val glowTint = customization.resolveTint().glowColor.toArgbInt()
        val secTint = customization.resolveSecondaryTint().glowColor.toArgbInt()
        val cardRect = computeCardRect(width, height, includeOuterShadowMargin)
        val cornerRadius = computeCornerRadius(width, height, customization)
        val clipPath = Path().apply {
            addRoundRect(cardRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)
        drawGlassSheen(canvas, width, height, cardRect, cornerRadius, customization)
        canvas.restore()

        drawGlassRimBorder(canvas, width, height, cardRect, cornerRadius, customization, primaryTint, secTint, glowTint)
    }

    private fun drawGlassShellFill(
        canvas: Canvas,
        width: Float,
        height: Float,
        cardRect: RectF,
        cornerRadius: Float,
        customization: WidgetCustomization,
        primaryInt: Int,
        secInt: Int,
        glowInt: Int
    ) {
        val angleRad = Math.toRadians(customization.gradientAngleDeg.toDouble())
        val dx = cos(angleRad).toFloat()
        val dy = sin(angleRad).toFloat()
        val cx = width * 0.5f
        val cy = height * 0.5f
        val span = maxOf(width, height) * 0.68f
        val baseAlpha = customization.glassAlpha.coerceIn(0.08f, 0.88f)

        // The card sits on the active theme, so its glass carries that hue.
        // A themed widget looks the same as the panel inside the app.
        val effectivePaletteId = customization.paletteId.ifBlank {
            com.aagstudios.glassvibe.ui.theme.ThemeManager.paletteChoice.value.paletteId
        }
        val roles = if (effectivePaletteId.isNotBlank()) {
            com.aagstudios.glassvibe.ui.theme.ColourPalettes.forId(effectivePaletteId, customization.isDarkGlass)
        } else null
        val backdropBase = roles?.background?.toArgbInt()
            ?: if (customization.isDarkGlass) Color.rgb(17, 12, 30) else Color.rgb(246, 241, 252)
        val backdropMid = roles?.surfaceVariant?.toArgbInt()
            ?: if (customization.isDarkGlass) Color.rgb(32, 23, 52) else Color.rgb(255, 252, 255)
        val backdropAlpha = when (customization.glassStyle) {
            GlassStyle.CRYSTAL -> (baseAlpha * 165).toInt().coerceIn(32, 130)
            GlassStyle.MATTE_DARK -> (baseAlpha * 245).toInt().coerceIn(155, 244)
            GlassStyle.LIQUID -> (baseAlpha * 212).toInt().coerceIn(72, 215)
            GlassStyle.NEON_EDGE -> (baseAlpha * 225).toInt().coerceIn(96, 226)
            else -> (baseAlpha * 215).toInt().coerceIn(66, 215)
        }

        val cStart = Color.argb(
            ((baseAlpha + 0.16f).coerceAtMost(0.88f) * 255).toInt(),
            Color.red(primaryInt), Color.green(primaryInt), Color.blue(primaryInt)
        )
        val cMid = when (customization.glassStyle) {
            GlassStyle.PRISM -> Color.argb(
                (baseAlpha * 215).toInt().coerceIn(55, 215),
                Color.red(secInt), Color.green(secInt), Color.blue(secInt)
            )
            GlassStyle.FROSTED, GlassStyle.LIQUID -> {
                val mixed = WidgetVisualTokens.blendColors(backdropMid, secInt, 0.28f)
                Color.argb((baseAlpha * 165).toInt().coerceIn(40, 185), Color.red(mixed), Color.green(mixed), Color.blue(mixed))
            }
            else -> Color.argb(
                (baseAlpha * 145).toInt().coerceIn(32, 175),
                Color.red(backdropMid), Color.green(backdropMid), Color.blue(backdropMid)
            )
        }
        val cEnd = Color.argb(backdropAlpha, Color.red(backdropBase), Color.green(backdropBase), Color.blue(backdropBase))

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                cx - dx * span, cy - dy * span,
                cx + dx * span, cy + dy * span,
                intArrayOf(cStart, cMid, cEnd),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, bgPaint)

        // Secondary ambient pocket + primary glow spot
        if (customization.glowIntensity > 0.04f) {
            val glowAlpha = (customization.glowIntensity * 112).toInt().coerceIn(10, 165)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.22f, height * 0.18f,
                    maxOf(width, height) * 0.85f,
                    Color.argb(glowAlpha, Color.red(glowInt), Color.green(glowInt), Color.blue(glowInt)),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, glowPaint)

            val secGlowAlpha = (customization.glowIntensity * 62).toInt().coerceIn(6, 90)
            val secGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.84f, height * 0.86f,
                    maxOf(width, height) * 0.72f,
                    Color.argb(secGlowAlpha, Color.red(secInt), Color.green(secInt), Color.blue(secInt)),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, secGlowPaint)
        }

        // Frosted inner diffusion depth layer for FROSTED & PRISM styles
        if (customization.glassStyle == GlassStyle.FROSTED || customization.glassStyle == GlassStyle.PRISM) {
            val frostAlpha = if (customization.isDarkGlass) 22 else 46
            val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(frostAlpha, 255, 255, 255)
            }
            canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, frostPaint)
        }
    }

    private fun drawGlassSheen(
        canvas: Canvas,
        width: Float,
        height: Float,
        cardRect: RectF,
        cornerRadius: Float,
        customization: WidgetCustomization
    ) {
        val topSpecAlpha = when {
            !customization.isDarkGlass -> 108
            customization.glassStyle == GlassStyle.CRYSTAL -> 82
            customization.glassStyle == GlassStyle.LIQUID -> 72
            customization.glassStyle == GlassStyle.MATTE_DARK -> 28
            else -> 48
        }
        val meniscusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, cardRect.top, 0f, cardRect.top + cardRect.height() * 0.34f,
                intArrayOf(
                    Color.argb(topSpecAlpha, 255, 255, 255),
                    Color.argb((topSpecAlpha * 0.22f).toInt(), 255, 255, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, meniscusPaint)

        // Bottom inner refraction bounce (Apple Liquid Glass signature subtle lower lip)
        val bottomLip = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, cardRect.bottom - cardRect.height() * 0.16f, 0f, cardRect.bottom,
                intArrayOf(Color.TRANSPARENT, Color.argb((topSpecAlpha * 0.30f).toInt(), 255, 255, 255)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, bottomLip)

        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width * 0.68f, height * 0.52f,
                intArrayOf(
                    Color.argb((topSpecAlpha * 0.58f).toInt(), 255, 255, 255),
                    Color.argb(8, 255, 255, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, sheenPaint)
    }

    private fun drawGlassRimBorder(
        canvas: Canvas,
        width: Float,
        height: Float,
        cardRect: RectF,
        cornerRadius: Float,
        customization: WidgetCustomization,
        primaryInt: Int,
        secGlowInt: Int,
        glowInt: Int
    ) {
        val borderAlpha = (customization.borderOpacity * 245).toInt().coerceIn(28, 244)
        val borderStroke = (customization.borderWidthDp * (minOf(width, height) / 180f)).coerceIn(0.9f, 4.4f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderStroke
            val rimStart = when (customization.glassStyle) {
                GlassStyle.NEON_EDGE -> Color.argb(borderAlpha, Color.red(glowInt), Color.green(glowInt), Color.blue(glowInt))
                GlassStyle.MATTE_DARK -> Color.argb((borderAlpha * 0.65f).toInt(), 255, 255, 255)
                else -> Color.argb(borderAlpha, 255, 255, 255)
            }
            val rimMid = Color.argb((borderAlpha * 0.68f).toInt(), Color.red(glowInt), Color.green(glowInt), Color.blue(glowInt))
            val rimEnd = Color.argb((borderAlpha * 0.42f).toInt(), Color.red(secGlowInt), Color.green(secGlowInt), Color.blue(secGlowInt))
            shader = LinearGradient(0f, 0f, width, height, intArrayOf(rimStart, rimMid, rimEnd), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, borderPaint)

        // Subtle inset chamfer highlight inside the outer glass bezel
        val inset = (borderStroke * 1.15f).coerceIn(1.2f, 4.5f)
        val innerRect = RectF(
            cardRect.left + inset,
            cardRect.top + inset,
            (cardRect.right - inset).coerceAtLeast(cardRect.left + inset + 2f),
            (cardRect.bottom - inset).coerceAtLeast(cardRect.top + inset + 2f)
        )
        val innerRadius = (cornerRadius - inset).coerceAtLeast(2f)
        val innerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (borderStroke * 0.55f).coerceIn(0.6f, 1.6f)
            shader = LinearGradient(
                0f, innerRect.top, 0f, innerRect.bottom,
                intArrayOf(
                    Color.argb(if (customization.isDarkGlass) 64 else 165, 255, 255, 255),
                    Color.TRANSPARENT,
                    Color.argb(if (customization.isDarkGlass) 28 else 55, Color.red(glowInt), Color.green(glowInt), Color.blue(glowInt))
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(innerRect, innerRadius, innerRadius, innerRimPaint)

        if (customization.glassStyle == GlassStyle.NEON_EDGE && customization.glowIntensity > 0.1f) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = borderStroke * 2.2f
                color = Color.argb((customization.glowIntensity * 74).toInt().coerceIn(8, 92), Color.red(primaryInt), Color.green(primaryInt), Color.blue(primaryInt))
            }
            canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, haloPaint)
        }
    }

    /**
     * Per-thread scratch buffers for the animated wave. Reusing paths, arrays and paints
     * avoids allocations on every animation frame; the canvas draw is immediate so the
     * buffers are never shared across threads.
     */
    private class WaveScratch {
        val segments = 14
        val xs = FloatArray(segments + 1)
        val ys = FloatArray(segments + 1)
        val bgPath = Path()
        val fgPath = Path()
        val crestPath = Path()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val crestGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val crestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    }

    private val waveScratch = ThreadLocal.withInitial { WaveScratch() }

    fun drawDynamicLiquidWave(
        canvas: Canvas,
        width: Int,
        height: Int,
        level: Float,
        primaryLiquid: Int,
        secondaryLiquid: Int,
        wavePhase: Float,
        tiltDeg: Float,
        amplitudeScale: Float = 1.0f,
        viscosity: com.aagstudios.glassvibe.model.FluidViscosity = com.aagstudios.glassvibe.model.FluidViscosity.WATER
    ) {
        val scratch = waveScratch.get()!!
        val h = height.toFloat()
        val w = width.toFloat()
        val gravRad = Math.toRadians(tiltDeg.toDouble()).toFloat()
        val cosG = cos(gravRad)
        val sinG = sin(gravRad)
        val gx = sinG
        val gy = cosG
        val tx = cosG
        val ty = -sinG

        val cx = w * 0.5f
        val cy = h * 0.5f
        val halfSpanT = 0.5f * (w * abs(cosG) + h * abs(sinG)) + 12f
        val halfDepthG = 0.5f * (w * abs(sinG) + h * abs(cosG))
        val clampedLevel = level.coerceIn(0.08f, 0.94f)
        val vSurface = halfDepthG * (1f - 2f * clampedLevel)
        val vDeepFloor = halfDepthG + 32f

        val (freqMult, ampMult, crestMult) = WidgetLayoutSpec.viscosityWaveParams(viscosity)
        val baseAmp = (minOf(w, h) * 0.045f).coerceIn(4.5f, 16f)
        val amp = (baseAmp * ampMult * amplitudeScale.coerceIn(0.60f, 2.40f))

        val bgPath = buildGravityWavePath(
            scratch, scratch.bgPath, calcAmp = amp * 0.72f, wavePhase + 1.4f, freqMult,
            cx, cy, tx, ty, gx, gy, halfSpanT, vSurface, vDeepFloor, closeArea = true
        )
        val gradStartX = cx + gx * vSurface
        val gradStartY = cy + gy * vSurface
        val gradEndX = cx + gx * halfDepthG
        val gradEndY = cy + gy * halfDepthG

        scratch.bgPaint.shader = LinearGradient(
            gradStartX, gradStartY, gradEndX, gradEndY,
            Color.argb(135, Color.red(secondaryLiquid), Color.green(secondaryLiquid), Color.blue(secondaryLiquid)),
            Color.argb(190, Color.red(primaryLiquid), Color.green(primaryLiquid), Color.blue(primaryLiquid)),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(bgPath, scratch.bgPaint)

        val fgPath = buildGravityWavePath(
            scratch, scratch.fgPath, calcAmp = amp, wavePhase, freqMult,
            cx, cy, tx, ty, gx, gy, halfSpanT, vSurface, vDeepFloor, closeArea = true
        )
        scratch.fgPaint.shader = LinearGradient(
            gradStartX, gradStartY, gradEndX, gradEndY,
            Color.argb(226, Color.red(secondaryLiquid), Color.green(secondaryLiquid), Color.blue(secondaryLiquid)),
            Color.argb(242, Color.red(primaryLiquid), Color.green(primaryLiquid), Color.blue(primaryLiquid)),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(fgPath, scratch.fgPaint)

        val crestStroke = (minOf(w, h) * 0.015f * crestMult).coerceIn(1.8f, 5.2f)
        scratch.crestGlowPaint.strokeWidth = crestStroke * 2.4f
        scratch.crestGlowPaint.color = Color.argb(72, Color.red(secondaryLiquid), Color.green(secondaryLiquid), Color.blue(secondaryLiquid))
        scratch.crestPaint.strokeWidth = crestStroke
        scratch.crestPaint.color = Color.argb(220, 255, 255, 255)
        val crestPath = buildGravityWavePath(
            scratch, scratch.crestPath, calcAmp = amp, wavePhase, freqMult,
            cx, cy, tx, ty, gx, gy, halfSpanT, vSurface, vDeepFloor, closeArea = false
        )
        canvas.drawPath(crestPath, scratch.crestGlowPaint)
        canvas.drawPath(crestPath, scratch.crestPaint)
    }

    private fun buildGravityWavePath(
        scratch: WaveScratch,
        path: Path,
        calcAmp: Float,
        phase: Float,
        freqMult: Float,
        cx: Float,
        cy: Float,
        tx: Float,
        ty: Float,
        gx: Float,
        gy: Float,
        halfSpanT: Float,
        vSurface: Float,
        vDeepFloor: Float,
        closeArea: Boolean
    ): Path {
        val segments = scratch.segments
        val xs = scratch.xs
        val ys = scratch.ys
        path.reset()

        for (i in 0..segments) {
            val nx = i.toFloat() / segments
            val u = (nx * 2f - 1f) * halfSpanT
            val w1 = sin((nx * 2f * freqMult * PI.toFloat() + phase).toDouble()).toFloat() * calcAmp
            val w2 = sin((nx * 4f * freqMult * PI.toFloat() - phase * 0.7f).toDouble()).toFloat() * (calcAmp * 0.25f)
            val meniscus = ((1f - nx).pow(4) + nx.pow(4)) * 2.5f
            val v = vSurface + w1 + w2 - meniscus
            xs[i] = cx + u * tx + v * gx
            ys[i] = cy + u * ty + v * gy
        }

        path.moveTo(xs[0], ys[0])
        for (i in 0 until segments) {
            val p0x = xs[maxOf(0, i - 1)]
            val p0y = ys[maxOf(0, i - 1)]
            val p1x = xs[i]
            val p1y = ys[i]
            val p2x = xs[i + 1]
            val p2y = ys[i + 1]
            val p3x = xs[minOf(segments, i + 2)]
            val p3y = ys[minOf(segments, i + 2)]
            path.cubicTo(
                p1x + (p2x - p0x) / 6f, p1y + (p2y - p0y) / 6f,
                p2x - (p3x - p1x) / 6f, p2y - (p3y - p1y) / 6f,
                p2x, p2y
            )
        }
        if (closeArea) {
            path.lineTo(cx + halfSpanT * tx + vDeepFloor * gx, cy + halfSpanT * ty + vDeepFloor * gy)
            path.lineTo(cx - halfSpanT * tx + vDeepFloor * gx, cy - halfSpanT * ty + vDeepFloor * gy)
            path.close()
        }
        return path
    }

    fun decodeSampledPhoto(file: File, reqW: Int, reqH: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var inSampleSize = 1
            val safeReqW = reqW.coerceAtLeast(100)
            val safeReqH = reqH.coerceAtLeast(100)
            while (bounds.outWidth / inSampleSize > safeReqW * 2 && bounds.outHeight / inSampleSize > safeReqH * 2) {
                inSampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    fun drawCenterCroppedBitmap(canvas: Canvas, bmp: Bitmap, dstW: Float, dstH: Float) {
        val bw = bmp.width.toFloat().coerceAtLeast(1f)
        val bh = bmp.height.toFloat().coerceAtLeast(1f)
        val scale = maxOf(dstW / bw, dstH / bh)
        val srcW = dstW / scale
        val srcH = dstH / scale
        val left = ((bw - srcW) * 0.5f).toInt().coerceAtLeast(0)
        val top = ((bh - srcH) * 0.5f).toInt().coerceAtLeast(0)
        val srcRect = Rect(left, top, (left + srcW).toInt().coerceAtMost(bmp.width), (top + srcH).toInt().coerceAtMost(bmp.height))
        val dstRect = RectF(0f, 0f, dstW, dstH)
        canvas.drawBitmap(bmp, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }
}
