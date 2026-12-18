package com.aagstudios.glassvibe.widgets.shared

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.widgets.shared.ios.IosCornerPath
import com.aagstudios.glassvibe.widgets.toArgbInt
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Single source of truth for GlassVibe's glass shell: crystal glass with edge refraction,
 * crisp specular rim and diagonal glare; frosted glass with a blurred palette field, milky
 * haze and soft highlight; plus legacy liquid, neon, prism and matte materials.
 * Invoked identically by Jetpack Compose [com.aagstudios.glassvibe.ui.components.WidgetRenderer]
 * and AppWidget [GlassWidgetBitmapRenderer].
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
        val scratch = shellScratch.get()!!
        val primaryTint = customization.resolveTint().primaryColor.toArgbInt()
        val glowTint = customization.resolveTint().glowColor.toArgbInt()
        val secTint = customization.resolveSecondaryTint().primaryColor.toArgbInt()
        val cardRect = fillCardRect(scratch.cardRect, width, height, includeOuterShadowMargin)
        val cornerRadius = computeCornerRadius(width, height, customization)

        // 1. Subtle ambient drop/elevation shadow halo driven independently by shadowIntensity
        if (includeOuterShadowMargin && customization.shadowIntensity > 0.04f) {
            val sAlpha = (customization.shadowIntensity.coerceIn(0f, 1f) * 110).roundToInt()
            scratch.shadowRect.set(
                cardRect.left - 1f,
                cardRect.top + 1.5f,
                cardRect.right + 1f,
                cardRect.bottom + 3f
            )
            scratch.shadowPaint.style = Paint.Style.STROKE
            scratch.shadowPaint.strokeWidth = (minOf(width, height) * 0.032f).coerceIn(2f, 8f)
            scratch.shadowPaint.shader = null
            scratch.shadowPaint.color = Color.argb(sAlpha, 4, 4, 4)
            IosCornerPath.draw(canvas, scratch.shadowRect, cornerRadius + 1.5f, scratch.shadowPaint)
        }

        scratch.clipPath.reset()
        IosCornerPath.addTo(scratch.clipPath, cardRect, cornerRadius)

        canvas.save()
        canvas.clipPath(scratch.clipPath)

        drawGlassShellFill(
            canvas, width, height, cardRect, cornerRadius, customization,
            primaryTint, secTint, glowTint, scratch
        )

        if (photoFile != null && photoFile.exists()) {
            val photoBmp = decodeSampledPhoto(photoFile, width.roundToInt(), height.roundToInt())
            if (photoBmp != null) {
                try {
                    drawCenterCroppedBitmap(canvas, photoBmp, width, height)
                    // Luxury subtle dark vignette so foreground typography remains legible
                    scratch.fillPaint.shader = LinearGradient(
                        0f, cardRect.top, 0f, cardRect.bottom,
                        intArrayOf(
                            Color.argb(55, 4, 4, 4),
                            Color.argb(20, 4, 4, 4),
                            Color.argb(145, 4, 4, 4)
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)
                    scratch.fillPaint.shader = null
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
        val scratch = shellScratch.get()!!
        val primaryTint = customization.resolveTint().primaryColor.toArgbInt()
        val glowTint = customization.resolveTint().glowColor.toArgbInt()
        val secTint = customization.resolveSecondaryTint().glowColor.toArgbInt()
        val cardRect = fillCardRect(scratch.cardRect, width, height, includeOuterShadowMargin)
        val cornerRadius = computeCornerRadius(width, height, customization)

        scratch.clipPath.reset()
        IosCornerPath.addTo(scratch.clipPath, cardRect, cornerRadius)

        canvas.save()
        canvas.clipPath(scratch.clipPath)
        drawGlassSheen(canvas, width, height, cardRect, cornerRadius, customization, primaryTint, secTint, scratch)
        canvas.restore()

        drawGlassRimBorder(
            canvas, width, height, cardRect, cornerRadius, customization,
            primaryTint, secTint, glowTint, scratch
        )
    }

    private fun fillCardRect(target: RectF, width: Float, height: Float, includeOuterShadowMargin: Boolean): RectF {
        val unit = minOf(width, height)
        val pad = if (includeOuterShadowMargin) (unit * 0.026f).coerceIn(2.5f, 9f) else 0f
        target.set(pad, pad, (width - pad).coerceAtLeast(pad + 4f), (height - pad).coerceAtLeast(pad + 4f))
        return target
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
        glowInt: Int,
        scratch: ShellScratch
    ) {
        val style = customization.glassStyle
        when (style) {
            GlassStyle.CRYSTAL -> drawCrystalBody(canvas, width, height, cardRect, cornerRadius, customization, primaryInt, secInt, glowInt, scratch)
            GlassStyle.FROSTED -> drawFrostedBody(canvas, width, height, cardRect, cornerRadius, customization, primaryInt, secInt, glowInt, scratch)
            else -> drawLegacyBody(canvas, width, height, cardRect, cornerRadius, customization, primaryInt, secInt, glowInt, scratch)
        }
    }

    // ------------------------------------------------------------------------------------
    // Crystal glass: clear translucent palette body, bent edge light, depth shadow, grain.
    // ------------------------------------------------------------------------------------
    private fun drawCrystalBody(
        canvas: Canvas,
        width: Float,
        height: Float,
        cardRect: RectF,
        cornerRadius: Float,
        customization: WidgetCustomization,
        primaryInt: Int,
        secInt: Int,
        glowInt: Int,
        scratch: ShellScratch
    ) {
        val dark = customization.isDarkGlass
        val baseAlpha = customization.glassAlpha.coerceIn(0.08f, 0.88f)
        val roles = resolveRoles(customization)
        val backdropBase = roles?.background?.toArgbInt()
            ?: if (dark) Color.rgb(17, 12, 30) else Color.rgb(246, 241, 252)
        val backdropMid = roles?.surfaceVariant?.toArgbInt()
            ?: if (dark) Color.rgb(32, 23, 52) else Color.rgb(255, 252, 255)
        val accent = roles?.accentBright?.toArgbInt() ?: primaryInt

        val angleRad = Math.toRadians(customization.gradientAngleDeg.toDouble())
        val dx = cos(angleRad).toFloat()
        val dy = sin(angleRad).toFloat()
        val cx = width * 0.5f
        val cy = height * 0.5f
        val span = max(width, height) * 0.68f
        val gradX0 = cx - dx * span
        val gradY0 = cy - dy * span
        val gradX1 = cx + dx * span
        val gradY1 = cy + dy * span

        val bodyBase = (baseAlpha * 255f).roundToInt()
        val cStart = withAlpha(blendColor(primaryInt, 255, 0.10f), (bodyBase + 26).coerceIn(46, 122))
        val cMid = withAlpha(blendColor(backdropMid, secInt, 0.35f), (bodyBase * 0.50f).roundToInt().coerceIn(24, 64))
        val cEnd = withAlpha(backdropBase, (bodyBase + 36).coerceIn(54, 134))

        scratch.fillPaint.shader = LinearGradient(
            gradX0, gradY0, gradX1, gradY1,
            intArrayOf(cStart, cMid, cEnd),
            floatArrayOf(0f, 0.46f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        // Bent palette light under the crystal: diagonal caustic colour sweep
        scratch.fillPaint.shader = LinearGradient(
            cardRect.left, cardRect.top + cardRect.height() * 0.08f,
            cardRect.right, cardRect.bottom - cardRect.height() * 0.08f,
            intArrayOf(
                withAlpha(accent, if (dark) 54 else 62),
                withAlpha(secInt, 22),
                Color.TRANSPARENT,
                withAlpha(primaryInt, if (dark) 34 else 40),
                withAlpha(glowInt, if (dark) 58 else 44)
            ),
            floatArrayOf(0f, 0.24f, 0.5f, 0.76f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        // Ambient palette glow pockets
        if (customization.glowIntensity > 0.04f) {
            val glowAlpha = (customization.glowIntensity * 96).toInt().coerceIn(10, 150)
            scratch.glowPaint.shader = RadialGradient(
                width * 0.20f, height * 0.16f,
                max(width, height) * 0.86f,
                withAlpha(glowInt, glowAlpha),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.glowPaint)

            val secGlowAlpha = (customization.glowIntensity * 58).toInt().coerceIn(6, 84)
            scratch.glowPaint.shader = RadialGradient(
                width * 0.86f, height * 0.88f,
                max(width, height) * 0.72f,
                withAlpha(secInt, secGlowAlpha),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.glowPaint)
        }

        // Edge refraction: light bending into a bright inner lens ring
        val unit = min(width, height)
        val lensWidth = (unit * 0.050f).coerceIn(3f, 20f)
        val lensInset = lensWidth * 0.45f
        scratch.innerRect.set(
            cardRect.left + lensInset,
            cardRect.top + lensInset,
            (cardRect.right - lensInset).coerceAtLeast(cardRect.left + lensInset + 2f),
            (cardRect.bottom - lensInset).coerceAtLeast(cardRect.top + lensInset + 2f)
        )
        val lensRadius = (cornerRadius - lensInset).coerceAtLeast(2f)
        scratch.strokePaint.style = Paint.Style.STROKE
        scratch.strokePaint.strokeWidth = lensWidth
        scratch.strokePaint.shader = LinearGradient(
            scratch.innerRect.left, scratch.innerRect.top,
            scratch.innerRect.right, scratch.innerRect.bottom,
            intArrayOf(
                withAlpha(accent, if (dark) 120 else 135),
                withAlpha(255, if (dark) 44 else 66),
                withAlpha(secInt, if (dark) 92 else 88),
                withAlpha(primaryInt, if (dark) 64 else 72)
            ),
            floatArrayOf(0f, 0.28f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, scratch.innerRect, lensRadius, scratch.strokePaint)

        // Inner shadow and depth: darker top lip and base inside the glass edge
        scratch.fillPaint.shader = LinearGradient(
            0f, cardRect.top, 0f, cardRect.bottom,
            intArrayOf(
                Color.argb(if (dark) 64 else 36, 0, 0, 0),
                Color.argb(if (dark) 26 else 12, 0, 0, 0),
                Color.TRANSPARENT,
                Color.TRANSPARENT,
                Color.argb(if (dark) 42 else 22, 0, 0, 0),
                Color.argb(if (dark) 86 else 52, 0, 0, 0)
            ),
            floatArrayOf(0f, 0.10f, 0.24f, 0.70f, 0.90f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        // Fine noise grain so the body reads as physical glass
        scratch.grainPaint.shader = noiseShader()
        scratch.grainPaint.alpha = if (dark) 58 else 44
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.grainPaint)
        scratch.grainPaint.shader = null
        scratch.grainPaint.alpha = 255
        scratch.fillPaint.shader = null
        scratch.glowPaint.shader = null
        scratch.strokePaint.shader = null
    }

    // ------------------------------------------------------------------------------------
    // Frosted glass: real blurred palette field behind the card, milky haze, soft highlight.
    // ------------------------------------------------------------------------------------
    private fun drawFrostedBody(
        canvas: Canvas,
        width: Float,
        height: Float,
        cardRect: RectF,
        cornerRadius: Float,
        customization: WidgetCustomization,
        primaryInt: Int,
        secInt: Int,
        glowInt: Int,
        scratch: ShellScratch
    ) {
        val dark = customization.isDarkGlass
        val baseAlpha = customization.glassAlpha.coerceIn(0.08f, 0.88f)
        val roles = resolveRoles(customization)
        val backdropBase = roles?.background?.toArgbInt()
            ?: if (dark) Color.rgb(20, 14, 34) else Color.rgb(244, 239, 250)
        val backdropMid = roles?.surfaceVariant?.toArgbInt()
            ?: if (dark) Color.rgb(36, 26, 58) else Color.rgb(255, 252, 255)
        val accent = roles?.accentBright?.toArgbInt() ?: primaryInt

        val angleRad = Math.toRadians(customization.gradientAngleDeg.toDouble())
        val dx = cos(angleRad).toFloat()
        val dy = sin(angleRad).toFloat()
        val cx = width * 0.5f
        val cy = height * 0.5f
        val span = max(width, height) * 0.68f

        // 1. Dense milky palette base
        val baseStart = withAlpha(blendColor(primaryInt, 255, 0.34f), ((baseAlpha + 0.30f).coerceAtMost(0.92f) * 255).toInt().coerceIn(112, 205))
        val baseMid = withAlpha(blendColor(backdropMid, secInt, 0.24f), ((baseAlpha + 0.24f).coerceAtMost(0.92f) * 255).toInt().coerceIn(104, 198))
        val baseEnd = withAlpha(backdropBase, ((baseAlpha + 0.30f).coerceAtMost(0.94f) * 255).toInt().coerceIn(118, 210))
        scratch.fillPaint.shader = LinearGradient(
            cx - dx * span, cy - dy * span,
            cx + dx * span, cy + dy * span,
            intArrayOf(baseStart, baseMid, baseEnd),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        // 2. Blurred palette field behind the frosted pane (cached low-res bitmap, bilinear upscale)
        val frost = frostedBackdrop(width, height, dark, roles, primaryInt, secInt, glowInt)
        scratch.matrix.reset()
        scratch.matrix.setScale(cardRect.width() / frost.bitmap.width, cardRect.height() / frost.bitmap.height)
        scratch.matrix.postTranslate(cardRect.left, cardRect.top)
        frost.shader.setLocalMatrix(scratch.matrix)
        scratch.fillPaint.isFilterBitmap = true
        scratch.fillPaint.shader = frost.shader
        scratch.fillPaint.alpha = if (dark) 196 else 186
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)
        scratch.fillPaint.alpha = 255

        // 3. Palette tint wash keeps the active tint and palette readable through the frost
        scratch.fillPaint.shader = LinearGradient(
            cardRect.left, cardRect.top,
            cardRect.right, cardRect.bottom,
            intArrayOf(
                withAlpha(primaryInt, if (dark) 54 else 40),
                withAlpha(secInt, 26),
                Color.TRANSPARENT,
                withAlpha(accent, if (dark) 46 else 34)
            ),
            floatArrayOf(0f, 0.30f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        // 4. Soft glow pockets (wide and diffuse for frosted glass)
        if (customization.glowIntensity > 0.04f) {
            val glowAlpha = (customization.glowIntensity * 74).toInt().coerceIn(8, 112)
            scratch.glowPaint.shader = RadialGradient(
                width * 0.22f, height * 0.16f,
                max(width, height) * 1.0f,
                withAlpha(glowInt, glowAlpha),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.glowPaint)

            val secGlowAlpha = (customization.glowIntensity * 46).toInt().coerceIn(5, 68)
            scratch.glowPaint.shader = RadialGradient(
                width * 0.84f, height * 0.86f,
                max(width, height) * 0.84f,
                withAlpha(secInt, secGlowAlpha),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.glowPaint)
        }

        // 5. Milky frosted haze: soft white veil thicker at the top, lighter through the middle
        scratch.fillPaint.isFilterBitmap = false
        scratch.fillPaint.shader = LinearGradient(
            0f, cardRect.top, 0f, cardRect.bottom,
            intArrayOf(
                withAlpha(255, if (dark) 62 else 104),
                withAlpha(255, if (dark) 24 else 52),
                withAlpha(255, if (dark) 14 else 30),
                withAlpha(255, if (dark) 40 else 58)
            ),
            floatArrayOf(0f, 0.30f, 0.66f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        // 6. Soft depth shadow under the frosted rim
        scratch.fillPaint.shader = LinearGradient(
            0f, cardRect.top, 0f, cardRect.bottom,
            intArrayOf(
                Color.argb(if (dark) 28 else 16, 0, 0, 0),
                Color.TRANSPARENT,
                Color.TRANSPARENT,
                Color.argb(if (dark) 44 else 26, 0, 0, 0)
            ),
            floatArrayOf(0f, 0.14f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        // 7. Soft frosted edge lift
        val unit = min(width, height)
        val liftWidth = (unit * 0.040f).coerceIn(2.5f, 14f)
        val liftInset = liftWidth * 0.5f
        scratch.innerRect.set(
            cardRect.left + liftInset,
            cardRect.top + liftInset,
            (cardRect.right - liftInset).coerceAtLeast(cardRect.left + liftInset + 2f),
            (cardRect.bottom - liftInset).coerceAtLeast(cardRect.top + liftInset + 2f)
        )
        val liftRadius = (cornerRadius - liftInset).coerceAtLeast(2f)
        scratch.strokePaint.style = Paint.Style.STROKE
        scratch.strokePaint.strokeWidth = liftWidth
        scratch.strokePaint.shader = LinearGradient(
            scratch.innerRect.left, scratch.innerRect.top,
            scratch.innerRect.right, scratch.innerRect.bottom,
            intArrayOf(
                withAlpha(255, if (dark) 92 else 150),
                withAlpha(255, if (dark) 22 else 42),
                withAlpha(secInt, if (dark) 34 else 40)
            ),
            floatArrayOf(0f, 0.50f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, scratch.innerRect, liftRadius, scratch.strokePaint)

        // 8. Fine grain over the frost so it keeps a physical surface
        scratch.grainPaint.shader = noiseShader()
        scratch.grainPaint.alpha = if (dark) 44 else 36
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.grainPaint)

        scratch.grainPaint.shader = null
        scratch.grainPaint.alpha = 255
        scratch.fillPaint.shader = null
        scratch.fillPaint.alpha = 255
        scratch.glowPaint.shader = null
        scratch.strokePaint.shader = null
    }

    // ------------------------------------------------------------------------------------
    // Existing materials: PRISM, LIQUID, NEON_EDGE, MATTE_DARK.
    // ------------------------------------------------------------------------------------
    private fun drawLegacyBody(
        canvas: Canvas,
        width: Float,
        height: Float,
        cardRect: RectF,
        cornerRadius: Float,
        customization: WidgetCustomization,
        primaryInt: Int,
        secInt: Int,
        glowInt: Int,
        scratch: ShellScratch
    ) {
        val style = customization.glassStyle
        val angleRad = Math.toRadians(customization.gradientAngleDeg.toDouble())
        val dx = cos(angleRad).toFloat()
        val dy = sin(angleRad).toFloat()
        val cx = width * 0.5f
        val cy = height * 0.5f
        val span = max(width, height) * 0.68f
        val baseAlpha = customization.glassAlpha.coerceIn(0.08f, 0.88f)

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
        val backdropAlpha = when (style) {
            GlassStyle.MATTE_DARK -> (baseAlpha * 245).toInt().coerceIn(155, 244)
            GlassStyle.LIQUID -> (baseAlpha * 212).toInt().coerceIn(72, 215)
            GlassStyle.NEON_EDGE -> (baseAlpha * 225).toInt().coerceIn(96, 226)
            else -> (baseAlpha * 215).toInt().coerceIn(66, 215)
        }

        val cStart = Color.argb(
            ((baseAlpha + 0.16f).coerceAtMost(0.88f) * 255).toInt(),
            Color.red(primaryInt), Color.green(primaryInt), Color.blue(primaryInt)
        )
        val cMid = when (style) {
            GlassStyle.PRISM -> Color.argb(
                (baseAlpha * 215).toInt().coerceIn(55, 215),
                Color.red(secInt), Color.green(secInt), Color.blue(secInt)
            )
            GlassStyle.LIQUID -> {
                val mixed = WidgetVisualTokens.blendColors(backdropMid, secInt, 0.28f)
                Color.argb((baseAlpha * 165).toInt().coerceIn(40, 185), Color.red(mixed), Color.green(mixed), Color.blue(mixed))
            }
            else -> Color.argb(
                (baseAlpha * 145).toInt().coerceIn(32, 175),
                Color.red(backdropMid), Color.green(backdropMid), Color.blue(backdropMid)
            )
        }
        val cEnd = Color.argb(backdropAlpha, Color.red(backdropBase), Color.green(backdropBase), Color.blue(backdropBase))

        scratch.fillPaint.shader = LinearGradient(
            cx - dx * span, cy - dy * span,
            cx + dx * span, cy + dy * span,
            intArrayOf(cStart, cMid, cEnd),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        if (customization.glowIntensity > 0.04f) {
            val glowAlpha = (customization.glowIntensity * 112).toInt().coerceIn(10, 165)
            scratch.glowPaint.shader = RadialGradient(
                width * 0.22f, height * 0.18f,
                max(width, height) * 0.85f,
                withAlpha(glowInt, glowAlpha),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.glowPaint)

            val secGlowAlpha = (customization.glowIntensity * 62).toInt().coerceIn(6, 90)
            scratch.glowPaint.shader = RadialGradient(
                width * 0.84f, height * 0.86f,
                max(width, height) * 0.72f,
                withAlpha(secInt, secGlowAlpha),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.glowPaint)
        }

        if (style == GlassStyle.PRISM) {
            val frostAlpha = if (customization.isDarkGlass) 22 else 46
            scratch.fillPaint.shader = null
            scratch.fillPaint.color = Color.argb(frostAlpha, 255, 255, 255)
            IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

            // Prismatic edge band for PRISM
            val unit = min(width, height)
            val bandWidth = (unit * 0.045f).coerceIn(2.5f, 16f)
            val inset = bandWidth * 0.45f
            scratch.innerRect.set(
                cardRect.left + inset, cardRect.top + inset,
                cardRect.right - inset, cardRect.bottom - inset
            )
            scratch.strokePaint.style = Paint.Style.STROKE
            scratch.strokePaint.strokeWidth = bandWidth
            scratch.strokePaint.shader = LinearGradient(
                scratch.innerRect.left, scratch.innerRect.top,
                scratch.innerRect.right, scratch.innerRect.bottom,
                intArrayOf(
                    withAlpha(primaryInt, 120),
                    withAlpha(secInt, 96),
                    withAlpha(glowInt, 110)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            IosCornerPath.draw(canvas, scratch.innerRect, (cornerRadius - inset).coerceAtLeast(2f), scratch.strokePaint)
            scratch.strokePaint.shader = null
        }

        scratch.grainPaint.shader = noiseShader()
        scratch.grainPaint.alpha = if (style == GlassStyle.MATTE_DARK) 34 else 40
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.grainPaint)
        scratch.grainPaint.shader = null
        scratch.grainPaint.alpha = 255
        scratch.fillPaint.shader = null
        scratch.glowPaint.shader = null
    }

    private fun drawGlassSheen(
        canvas: Canvas,
        width: Float,
        height: Float,
        cardRect: RectF,
        cornerRadius: Float,
        customization: WidgetCustomization,
        primaryInt: Int,
        secInt: Int,
        scratch: ShellScratch
    ) {
        val style = customization.glassStyle
        val dark = customization.isDarkGlass
        val unit = min(width, height)
        val crystalLike = style == GlassStyle.CRYSTAL || style == GlassStyle.PRISM
        val topSpecAlpha = when {
            crystalLike -> if (dark) 102 else 140
            !dark -> 108
            style == GlassStyle.LIQUID -> 72
            style == GlassStyle.MATTE_DARK -> 28
            style == GlassStyle.FROSTED -> if (dark) 58 else 86
            else -> 48
        }

        // Top meniscus highlight
        scratch.fillPaint.shader = LinearGradient(
            0f, cardRect.top, 0f, cardRect.top + cardRect.height() * (if (crystalLike) 0.28f else 0.36f),
            intArrayOf(
                withAlpha(255, topSpecAlpha),
                withAlpha(255, (topSpecAlpha * 0.26f).roundToInt()),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        // Bottom inner refraction bounce
        val lipAlpha = when {
            crystalLike -> if (dark) 64 else 92
            style == GlassStyle.FROSTED -> if (dark) 38 else 58
            else -> (topSpecAlpha * 0.30f).roundToInt()
        }
        scratch.fillPaint.shader = LinearGradient(
            0f, cardRect.bottom - cardRect.height() * 0.15f, 0f, cardRect.bottom,
            intArrayOf(Color.TRANSPARENT, withAlpha(255, lipAlpha)),
            null,
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        if (style == GlassStyle.MATTE_DARK) {
            scratch.fillPaint.shader = null
            return
        }

        // Broad upper-left corner lift
        val cornerAlpha = when {
            crystalLike -> if (dark) 72 else 104
            style == GlassStyle.FROSTED -> if (dark) 48 else 74
            else -> 44
        }
        scratch.fillPaint.shader = RadialGradient(
            cardRect.left + cardRect.width() * 0.16f,
            cardRect.top + cardRect.height() * 0.12f,
            unit * (if (crystalLike) 0.72f else 0.90f),
            withAlpha(255, cornerAlpha),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)

        when {
            crystalLike -> {
                // Soft diagonal bloom
                drawDiagonalGlare(canvas, cardRect, unit * 0.130f, 72, 26, 0.0f, scratch)
                // Crisp specular streak
                drawDiagonalGlare(canvas, cardRect, unit * 0.040f, if (dark) 118 else 142, 46, 0.14f, scratch)
                // Fine secondary glint
                drawDiagonalGlare(canvas, cardRect, unit * 0.014f, if (dark) 96 else 118, 22, 0.31f, scratch)
                if (style == GlassStyle.PRISM) {
                    // Prismatic colour split beside the specular streak
                    scratch.fillPaint.shader = LinearGradient(
                        cardRect.left, cardRect.top,
                        cardRect.left + cardRect.width() * 0.58f, cardRect.top + cardRect.height() * 0.72f,
                        intArrayOf(
                            withAlpha(primaryInt, 46),
                            withAlpha(secInt, 30),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)
                }
            }
            style == GlassStyle.FROSTED -> {
                // Broad soft diagonal highlight only, no crisp streak
                drawDiagonalGlare(canvas, cardRect, unit * 0.200f, if (dark) 58 else 82, 18, 0.02f, scratch)
            }
            else -> {
                // Legacy LIQUID / NEON_EDGE: gentle diagonal sheen
                scratch.fillPaint.shader = LinearGradient(
                    0f, 0f, width * 0.68f, height * 0.52f,
                    intArrayOf(
                        withAlpha(255, (topSpecAlpha * 0.58f).roundToInt()),
                        Color.argb(8, 255, 255, 255),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.42f, 1f),
                    Shader.TileMode.CLAMP
                )
                IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.fillPaint)
            }
        }
        scratch.fillPaint.shader = null
    }

    /**
     * Diagonal specular band with a gradient fading along the streak direction.
     * [offset] shifts the band across the card so multiple streaks can run in parallel.
     */
    private fun drawDiagonalGlare(
        canvas: Canvas,
        cardRect: RectF,
        halfWidth: Float,
        startAlpha: Int,
        midAlpha: Int,
        offset: Float,
        scratch: ShellScratch
    ) {
        val w = cardRect.width()
        val h = cardRect.height()
        val dirX = w * 0.55f
        val dirY = h * 0.92f
        val perpX = dirY
        val perpY = -dirX
        val len = hypot(perpX, perpY).coerceAtLeast(1f)
        val nx = perpX / len
        val ny = perpY / len
        val px = cardRect.left + w * (0.10f + offset)
        val py = cardRect.top - h * 0.10f
        val ax = px + nx * halfWidth
        val ay = py + ny * halfWidth
        val bx = px - nx * halfWidth
        val by = py - ny * halfWidth
        val cx = bx + dirX
        val cy = by + dirY
        val dx = ax + dirX
        val dy = ay + dirY

        scratch.path.reset()
        scratch.path.moveTo(ax, ay)
        scratch.path.lineTo(bx, by)
        scratch.path.lineTo(cx, cy)
        scratch.path.lineTo(dx, dy)
        scratch.path.close()

        scratch.fillPaint.shader = LinearGradient(
            px, py, px + dirX, py + dirY,
            intArrayOf(
                withAlpha(255, startAlpha),
                withAlpha(255, midAlpha),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.46f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(scratch.path, scratch.fillPaint)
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
        glowInt: Int,
        scratch: ShellScratch
    ) {
        val style = customization.glassStyle
        val dark = customization.isDarkGlass
        val borderAlpha = (customization.borderOpacity * 245).toInt().coerceIn(28, 244)
        val borderStroke = (customization.borderWidthDp * (min(width, height) / 180f)).coerceIn(0.9f, 4.4f)

        when (style) {
            GlassStyle.CRYSTAL -> {
                val strokeW = (borderStroke * 1.18f).coerceIn(1.0f, 4.8f)
                val topAlpha = max(borderAlpha, if (dark) 238 else 248)
                scratch.rimPaint.style = Paint.Style.STROKE
                scratch.rimPaint.strokeWidth = strokeW
                scratch.rimPaint.shader = LinearGradient(
                    cardRect.left, cardRect.top,
                    cardRect.right, cardRect.bottom,
                    intArrayOf(
                        withAlpha(255, topAlpha),
                        withAlpha(blendColor(255, primaryInt, 0.20f), (topAlpha * 0.84f).toInt().coerceIn(150, 235)),
                        withAlpha(255, (topAlpha * 0.72f).toInt().coerceIn(120, 210)),
                        withAlpha(blendColor(255, secGlowInt, 0.42f), (borderAlpha * 0.78f).toInt().coerceIn(96, 196)),
                        withAlpha(secGlowInt, (borderAlpha * 0.55f).toInt().coerceIn(72, 160))
                    ),
                    floatArrayOf(0f, 0.24f, 0.5f, 0.78f, 1f),
                    Shader.TileMode.CLAMP
                )
                IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.rimPaint)
                scratch.rimPaint.shader = null

                // Crisp inner bevel line
                val inset = (strokeW * 1.45f).coerceIn(1.4f, 5.2f)
                scratch.innerRect.set(
                    cardRect.left + inset,
                    cardRect.top + inset,
                    (cardRect.right - inset).coerceAtLeast(cardRect.left + inset + 2f),
                    (cardRect.bottom - inset).coerceAtLeast(cardRect.top + inset + 2f)
                )
                val innerRadius = (cornerRadius - inset).coerceAtLeast(2f)
                scratch.strokePaint.style = Paint.Style.STROKE
                scratch.strokePaint.strokeWidth = (strokeW * 0.52f).coerceIn(0.6f, 1.9f)
                scratch.strokePaint.shader = LinearGradient(
                    scratch.innerRect.left, scratch.innerRect.top,
                    scratch.innerRect.right, scratch.innerRect.bottom,
                    intArrayOf(
                        withAlpha(255, if (dark) 188 else 224),
                        withAlpha(255, if (dark) 54 else 92),
                        Color.TRANSPARENT,
                        withAlpha(glowInt, if (dark) 96 else 118)
                    ),
                    floatArrayOf(0f, 0.34f, 0.60f, 1f),
                    Shader.TileMode.CLAMP
                )
                IosCornerPath.draw(canvas, scratch.innerRect, innerRadius, scratch.strokePaint)
                scratch.strokePaint.shader = null
            }
            GlassStyle.FROSTED -> {
                val topAlpha = (borderAlpha + 34).coerceIn(104, 204)
                scratch.rimPaint.style = Paint.Style.STROKE
                scratch.rimPaint.strokeWidth = (borderStroke * 0.96f).coerceIn(0.9f, 3.8f)
                scratch.rimPaint.shader = LinearGradient(
                    cardRect.left, cardRect.top,
                    cardRect.right, cardRect.bottom,
                    intArrayOf(
                        withAlpha(255, topAlpha),
                        withAlpha(255, (topAlpha * 0.62f).toInt().coerceIn(64, 150)),
                        withAlpha(glowInt, (borderAlpha * 0.46f).toInt().coerceIn(46, 120)),
                        withAlpha(secGlowInt, (borderAlpha * 0.40f).toInt().coerceIn(40, 110))
                    ),
                    floatArrayOf(0f, 0.38f, 0.74f, 1f),
                    Shader.TileMode.CLAMP
                )
                IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.rimPaint)
                scratch.rimPaint.shader = null

                val inset = (borderStroke * 1.5f).coerceIn(1.2f, 4.8f)
                scratch.innerRect.set(
                    cardRect.left + inset,
                    cardRect.top + inset,
                    (cardRect.right - inset).coerceAtLeast(cardRect.left + inset + 2f),
                    (cardRect.bottom - inset).coerceAtLeast(cardRect.top + inset + 2f)
                )
                val innerRadius = (cornerRadius - inset).coerceAtLeast(2f)
                scratch.strokePaint.style = Paint.Style.STROKE
                scratch.strokePaint.strokeWidth = (borderStroke * 0.58f).coerceIn(0.6f, 1.7f)
                scratch.strokePaint.shader = LinearGradient(
                    scratch.innerRect.left, scratch.innerRect.top,
                    scratch.innerRect.right, scratch.innerRect.bottom,
                    intArrayOf(
                        withAlpha(255, if (dark) 76 else 124),
                        Color.TRANSPARENT,
                        withAlpha(glowInt, if (dark) 32 else 44)
                    ),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP
                )
                IosCornerPath.draw(canvas, scratch.innerRect, innerRadius, scratch.strokePaint)
                scratch.strokePaint.shader = null
            }
            else -> {
                val rimStart = when (style) {
                    GlassStyle.NEON_EDGE -> Color.argb(borderAlpha, Color.red(glowInt), Color.green(glowInt), Color.blue(glowInt))
                    GlassStyle.MATTE_DARK -> Color.argb((borderAlpha * 0.65f).toInt(), 255, 255, 255)
                    else -> Color.argb(borderAlpha, 255, 255, 255)
                }
                val rimMid = Color.argb((borderAlpha * 0.68f).toInt(), Color.red(glowInt), Color.green(glowInt), Color.blue(glowInt))
                val rimEnd = Color.argb((borderAlpha * 0.42f).toInt(), Color.red(secGlowInt), Color.green(secGlowInt), Color.blue(secGlowInt))
                scratch.rimPaint.style = Paint.Style.STROKE
                scratch.rimPaint.strokeWidth = borderStroke
                scratch.rimPaint.shader = LinearGradient(
                    0f, 0f, width, height,
                    intArrayOf(rimStart, rimMid, rimEnd),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.rimPaint)
                scratch.rimPaint.shader = null

                val inset = (borderStroke * 1.15f).coerceIn(1.2f, 4.5f)
                scratch.innerRect.set(
                    cardRect.left + inset,
                    cardRect.top + inset,
                    (cardRect.right - inset).coerceAtLeast(cardRect.left + inset + 2f),
                    (cardRect.bottom - inset).coerceAtLeast(cardRect.top + inset + 2f)
                )
                val innerRadius = (cornerRadius - inset).coerceAtLeast(2f)
                scratch.strokePaint.style = Paint.Style.STROKE
                scratch.strokePaint.strokeWidth = (borderStroke * 0.55f).coerceIn(0.6f, 1.6f)
                scratch.strokePaint.shader = LinearGradient(
                    0f, scratch.innerRect.top, 0f, scratch.innerRect.bottom,
                    intArrayOf(
                        Color.argb(if (dark) 64 else 165, 255, 255, 255),
                        Color.TRANSPARENT,
                        Color.argb(if (dark) 28 else 55, Color.red(glowInt), Color.green(glowInt), Color.blue(glowInt))
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                IosCornerPath.draw(canvas, scratch.innerRect, innerRadius, scratch.strokePaint)
                scratch.strokePaint.shader = null

                if (style == GlassStyle.NEON_EDGE && customization.glowIntensity > 0.1f) {
                    scratch.rimPaint.style = Paint.Style.STROKE
                    scratch.rimPaint.strokeWidth = borderStroke * 2.2f
                    scratch.rimPaint.shader = null
                    scratch.rimPaint.color = Color.argb(
                        (customization.glowIntensity * 74).toInt().coerceIn(8, 92),
                        Color.red(primaryInt), Color.green(primaryInt), Color.blue(primaryInt)
                    )
                    IosCornerPath.draw(canvas, cardRect, cornerRadius, scratch.rimPaint)
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------
    // Palette, colour and texture helpers
    // ------------------------------------------------------------------------------------
    private fun resolveRoles(customization: WidgetCustomization): com.aagstudios.glassvibe.ui.theme.ThemePaletteRoles? {
        val effectivePaletteId = customization.paletteId.ifBlank {
            com.aagstudios.glassvibe.ui.theme.ThemeManager.paletteChoice.value.paletteId
        }
        return if (effectivePaletteId.isNotBlank()) {
            com.aagstudios.glassvibe.ui.theme.ColourPalettes.forId(effectivePaletteId, customization.isDarkGlass)
        } else null
    }

    private fun blendColor(base: Int, overlay: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        val r = (Color.red(base) + (Color.red(overlay) - Color.red(base)) * f).roundToInt()
        val g = (Color.green(base) + (Color.green(overlay) - Color.green(base)) * f).roundToInt()
        val b = (Color.blue(base) + (Color.blue(overlay) - Color.blue(base)) * f).roundToInt()
        return Color.rgb(r, g, b)
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(
            alpha.coerceIn(0, 255),
            Color.red(color), Color.green(color), Color.blue(color)
        )
    }

    private class FrostEntry(val bitmap: Bitmap, val shader: BitmapShader)

    private val frostCache = LruCache<String, FrostEntry>(10)

    /**
     * Low-resolution blurred palette field built once per aspect bucket, palette and tint.
     * Drawn as a bilinearly filtered BitmapShader, so it reads as the soft blur behind frosted
     * glass while staying a tiny cached bitmap (about 18×8..18×40 pixels).
     */
    private fun frostedBackdrop(
        width: Float,
        height: Float,
        dark: Boolean,
        roles: com.aagstudios.glassvibe.ui.theme.ThemePaletteRoles?,
        primaryInt: Int,
        secInt: Int,
        glowInt: Int
    ): FrostEntry {
        val ratio = (width / height.coerceAtLeast(1f)).coerceIn(0.25f, 4f)
        val aspectBucket = (ratio * 100f).roundToInt()
        val baseColor = roles?.background?.toArgbInt()
            ?: if (dark) Color.rgb(20, 14, 34) else Color.rgb(244, 239, 250)
        val variantColor = roles?.surfaceVariant?.toArgbInt()
            ?: if (dark) Color.rgb(36, 26, 58) else Color.rgb(255, 252, 255)
        val glowColor = roles?.surfaceGlow?.toArgbInt() ?: glowInt
        val accentColor = roles?.accentBright?.toArgbInt() ?: primaryInt
        val key = "$aspectBucket|$dark|$baseColor|$variantColor|$glowColor|$accentColor|$primaryInt|$secInt"
        frostCache.get(key)?.let { return it }

        val bmpW = 18
        val bmpH = (bmpW / ratio).roundToInt().coerceIn(7, 44)
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val w = bmpW.toFloat()
        val h = bmpH.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(
                baseColor,
                variantColor,
                blendColor(variantColor, primaryInt, 0.24f),
                blendColor(baseColor, secInt, 0.20f)
            ),
            floatArrayOf(0f, 0.36f, 0.68f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, paint)

        val maxDim = max(w, h)
        paint.shader = RadialGradient(
            w * 0.16f, h * 0.18f, maxDim * 0.80f,
            withAlpha(accentColor, 168), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, paint)

        paint.shader = RadialGradient(
            w * 0.84f, h * 0.80f, maxDim * 0.72f,
            withAlpha(secInt, 138), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, paint)

        paint.shader = RadialGradient(
            w * 0.50f, h * 0.42f, maxDim * 0.58f,
            withAlpha(glowColor, 92), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, paint)

        paint.shader = RadialGradient(
            w * 0.30f, h * 0.12f, maxDim * 0.48f,
            withAlpha(255, if (dark) 42 else 86), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, paint)

        val shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val entry = FrostEntry(bmp, shader)
        frostCache.put(key, entry)
        return entry
    }

    private val noiseTile: Bitmap by lazy {
        val size = 128
        val pixels = IntArray(size * size)
        var state = 0x5EED1234
        for (i in pixels.indices) {
            state = state * 1664525 + 1013904223
            val value = ((state ushr 16) and 0xFF)
            val bright = (value and 1) == 1
            val alpha = 16 + (value % 58)
            pixels[i] = if (bright) {
                Color.argb(alpha, 255, 255, 255)
            } else {
                Color.argb(alpha, 0, 0, 0)
            }
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private var noiseShaderCache: BitmapShader? = null

    @Synchronized
    private fun noiseShader(): BitmapShader {
        noiseShaderCache?.let { return it }
        val shader = BitmapShader(noiseTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        noiseShaderCache = shader
        return shader
    }

    private class ShellScratch {
        val cardRect = RectF()
        val innerRect = RectF()
        val shadowRect = RectF()
        val clipPath = Path()
        val path = Path()
        val matrix = Matrix()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    }

    private val shellScratch = ThreadLocal.withInitial { ShellScratch() }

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
        var bgShader: LinearGradient? = null
        var fgShader: LinearGradient? = null
        var shaderSx = Float.NaN
        var shaderSy = Float.NaN
        var shaderEx = Float.NaN
        var shaderEy = Float.NaN
        var shaderPrimary = 0
        var shaderSecondary = 0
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
        if (scratch.bgShader == null ||
            scratch.shaderSx != gradStartX || scratch.shaderSy != gradStartY ||
            scratch.shaderEx != gradEndX || scratch.shaderEy != gradEndY ||
            scratch.shaderPrimary != primaryLiquid || scratch.shaderSecondary != secondaryLiquid
        ) {
            val secR = Color.red(secondaryLiquid)
            val secG = Color.green(secondaryLiquid)
            val secB = Color.blue(secondaryLiquid)
            val priR = Color.red(primaryLiquid)
            val priG = Color.green(primaryLiquid)
            val priB = Color.blue(primaryLiquid)
            scratch.bgShader = LinearGradient(
                gradStartX, gradStartY, gradEndX, gradEndY,
                Color.argb(135, secR, secG, secB),
                Color.argb(190, priR, priG, priB),
                Shader.TileMode.CLAMP
            )
            scratch.fgShader = LinearGradient(
                gradStartX, gradStartY, gradEndX, gradEndY,
                Color.argb(226, secR, secG, secB),
                Color.argb(242, priR, priG, priB),
                Shader.TileMode.CLAMP
            )
            scratch.shaderSx = gradStartX
            scratch.shaderSy = gradStartY
            scratch.shaderEx = gradEndX
            scratch.shaderEy = gradEndY
            scratch.shaderPrimary = primaryLiquid
            scratch.shaderSecondary = secondaryLiquid
        }
        scratch.bgPaint.shader = scratch.bgShader
        canvas.drawPath(bgPath, scratch.bgPaint)

        val fgPath = buildGravityWavePath(
            scratch, scratch.fgPath, calcAmp = amp, wavePhase, freqMult,
            cx, cy, tx, ty, gx, gy, halfSpanT, vSurface, vDeepFloor, closeArea = true
        )
        scratch.fgPaint.shader = scratch.fgShader
        canvas.drawPath(fgPath, scratch.fgPaint)

        val crestStroke = (minOf(w, h) * 0.011f * crestMult).coerceIn(1.4f, 3.4f)
        scratch.crestGlowPaint.strokeWidth = crestStroke * 2.4f
        scratch.crestGlowPaint.color = Color.argb(60, Color.red(secondaryLiquid), Color.green(secondaryLiquid), Color.blue(secondaryLiquid))
        scratch.crestPaint.strokeWidth = crestStroke
        scratch.crestPaint.color = Color.argb(130, 255, 255, 255)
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
            val inv = 1f - nx
            val inv2 = inv * inv
            val nx2 = nx * nx
            val meniscus = (inv2 * inv2 + nx2 * nx2) * 2.5f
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
        val scale = max(dstW / bw, dstH / bh)
        val srcW = dstW / scale
        val srcH = dstH / scale
        val left = ((bw - srcW) * 0.5f).toInt().coerceAtLeast(0)
        val top = ((bh - srcH) * 0.5f).toInt().coerceAtLeast(0)
        val srcRect = Rect(left, top, (left + srcW).toInt().coerceAtMost(bmp.width), (top + srcH).toInt().coerceAtMost(bmp.height))
        val dstRect = RectF(0f, 0f, dstW, dstH)
        canvas.drawBitmap(bmp, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }
}
