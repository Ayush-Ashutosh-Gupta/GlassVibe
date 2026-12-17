package com.aagstudios.glassvibe.widgets.shared.ios

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import com.aagstudios.glassvibe.R
import kotlin.math.min

/**
 * Renders a real app icon or sample artwork as one of seven glass finishes.
 * Every finish is made from layered pixels clipped to a continuous iOS squircle:
 * base glass gradient, artwork, style material pass, top sheen, inner shadow,
 * edge highlight and a soft offset drop shadow.
 */
object IosGlassIconRenderer {

    enum class Motif { BUBBLE, CAMERA, CHROME, SPOTIFY, PLAY, ENVELOPE, PIN, PLANE, XMARK, FACEBOOK, GHOST, SLIT, SPARKLE }

    data class BrandRecipe(
        val id: String,
        val displayName: String,
        val primary: Int,
        val secondary: Int,
        val accent: Int,
        val motif: Motif
    )

    const val SQUIRCLE_RADIUS_RATIO = 0.2237f

    private val RECIPES: Map<String, BrandRecipe> = buildMap {
        fun recipe(pkg: String, r: BrandRecipe) { put(pkg, r) }
        recipe("com.whatsapp", BrandRecipe("whatsapp", "WhatsApp", 0xFF25D366.toInt(), 0xFF128C7E.toInt(), 0xFF9BF6BD.toInt(), Motif.BUBBLE))
        recipe("com.whatsapp.w4b", BrandRecipe("whatsapp", "WhatsApp Business", 0xFF25D366.toInt(), 0xFF128C7E.toInt(), 0xFF9BF6BD.toInt(), Motif.BUBBLE))
        recipe("com.instagram.android", BrandRecipe("instagram", "Instagram", 0xFFF58529.toInt(), 0xFFDD2A7B.toInt(), 0xFF8134AF.toInt(), Motif.CAMERA))
        recipe("com.android.chrome", BrandRecipe("chrome", "Chrome", 0xFF4285F4.toInt(), 0xFFEA4335.toInt(), 0xFFFBBC05.toInt(), Motif.CHROME))
        recipe("com.spotify.music", BrandRecipe("spotify", "Spotify", 0xFF1DB954.toInt(), 0xFF0B6B32.toInt(), 0xFFA8FFCD.toInt(), Motif.SPOTIFY))
        recipe("com.google.android.youtube", BrandRecipe("youtube", "YouTube", 0xFFFF0033.toInt(), 0xFF9E001F.toInt(), 0xFFFF8A9E.toInt(), Motif.PLAY))
        recipe("com.google.android.gm", BrandRecipe("gmail", "Gmail", 0xFFEA4335.toInt(), 0xFF4285F4.toInt(), 0xFFFBBC05.toInt(), Motif.ENVELOPE))
        recipe("com.google.android.apps.maps", BrandRecipe("maps", "Maps", 0xFF34A853.toInt(), 0xFF4285F4.toInt(), 0xFFFBBC05.toInt(), Motif.PIN))
        recipe("org.telegram.messenger", BrandRecipe("telegram", "Telegram", 0xFF2AABEE.toInt(), 0xFF1B6CA8.toInt(), 0xFFA9E4FF.toInt(), Motif.PLANE))
        recipe("org.telegram.messenger.web", BrandRecipe("telegram", "Telegram", 0xFF2AABEE.toInt(), 0xFF1B6CA8.toInt(), 0xFFA9E4FF.toInt(), Motif.PLANE))
        recipe("com.twitter.android", BrandRecipe("x", "X", 0xFF14171A.toInt(), 0xFF3B3F46.toInt(), 0xFF9AA4B2.toInt(), Motif.XMARK))
        recipe("com.x.android", BrandRecipe("x", "X", 0xFF14171A.toInt(), 0xFF3B3F46.toInt(), 0xFF9AA4B2.toInt(), Motif.XMARK))
        recipe("com.facebook.katana", BrandRecipe("facebook", "Facebook", 0xFF1877F2.toInt(), 0xFF0B4EA2.toInt(), 0xFF9CC7FF.toInt(), Motif.FACEBOOK))
        recipe("com.facebook.lite", BrandRecipe("facebook", "Facebook Lite", 0xFF1877F2.toInt(), 0xFF0B4EA2.toInt(), 0xFF9CC7FF.toInt(), Motif.FACEBOOK))
        recipe("com.snapchat.android", BrandRecipe("snapchat", "Snapchat", 0xFFFFFC00.toInt(), 0xFFE6C200.toInt(), 0xFFFFFFFF.toInt(), Motif.GHOST))
        recipe("com.netflix.mediaclient", BrandRecipe("netflix", "Netflix", 0xFFE50914.toInt(), 0xFF7A0008.toInt(), 0xFFFF8A90.toInt(), Motif.SLIT))
    }

    fun recipeFor(packageName: String?): BrandRecipe? {
        val pkg = packageName?.trim()?.lowercase() ?: return null
        return RECIPES[pkg]
    }

    fun isSpecialApp(packageName: String?): Boolean = recipeFor(packageName) != null

    fun specialPackages(): Set<String> = RECIPES.keys

    private data class CacheKey(val pkg: String, val stamp: Long, val size: Int)

    private val cache = object : LinkedHashMap<CacheKey, Bitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, Bitmap>?): Boolean = size > 48
    }

    /** Loads the installed app's real icon as a square bitmap, cached by package and update stamp. */
    @Synchronized
    fun loadAppIcon(context: Context, packageName: String): Bitmap? {
        if (packageName.isBlank()) return null
        val pm = context.packageManager
        val stamp = try {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0).lastUpdateTime
        } catch (_: Exception) {
            0L
        }
        val key = CacheKey(packageName, stamp, 192)
        cache[key]?.let { return it }
        return try {
            val drawable = pm.getApplicationIcon(packageName)
            val bmp = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            drawable.setBounds(0, 0, 192, 192)
            drawable.draw(c)
            cache[key] = bmp
            bmp
        } catch (_: Exception) {
            null
        }
    }

    private var sampleCacheDensity = -1
    private var sampleCache: Bitmap? = null

    @Synchronized
    fun sampleBitmap(context: Context): Bitmap? {
        val density = context.resources.displayMetrics.densityDpi
        sampleCache?.let { if (sampleCacheDensity == density) return it }
        return try {
            val d = ContextCompat.getDrawable(context, R.drawable.ic_glass_icon_sample)
            val bmp = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            d?.setBounds(0, 0, 144, 144)
            d?.draw(c)
            sampleCacheDensity = density
            sampleCache = bmp
            bmp
        } catch (_: Exception) {
            null
        }
    }

    /** Renders one glass shortcut icon to a square bitmap for Compose previews. */
    fun renderToBitmap(
        context: Context,
        packageName: String?,
        style: GlassIconStyle,
        isDark: Boolean,
        sizePx: Int = 160
    ): Bitmap {
        val size = sizePx.coerceAtLeast(16)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val artwork = if (packageName.isNullOrBlank()) sampleBitmap(context) else loadAppIcon(context, packageName)
        renderIcon(
            canvas = canvas,
            bounds = RectF(0f, 0f, size.toFloat(), size.toFloat()),
            artwork = artwork,
            style = style,
            brand = recipeFor(packageName),
            isDark = isDark
        )
        return bmp
    }

    /** Draws the icon inside [bounds]; shadow margin is reserved inside the bounds. */
    fun renderIcon(
        canvas: Canvas,
        bounds: RectF,
        artwork: Bitmap?,
        style: GlassIconStyle,
        brand: BrandRecipe? = null,
        isDark: Boolean = true
    ) {
        val size = min(bounds.width(), bounds.height())
        if (size <= 1f) return
        val margin = size * 0.075f
        val rect = RectF(bounds.left + margin, bounds.top + margin, bounds.right - margin, bounds.bottom - margin)
        val s = min(rect.width(), rect.height())
        val radius = s * SQUIRCLE_RADIUS_RATIO
        val path = IosCornerPath.build(rect, radius)
        val accent = brand?.primary ?: if (isDark) 0xFF8AB4FF.toInt() else 0xFF3F6FE0.toInt()
        val accent2 = brand?.secondary ?: if (isDark) 0xFF6D5BFF.toInt() else 0xFF7A5CFF.toInt()
        val accent3 = brand?.accent ?: 0xFFD9E8FF.toInt()

        drawSoftShadow(canvas, rect, radius, s, style, accent)

        val save = canvas.save()
        IosCornerPath.clip(canvas, rect, radius)

        drawBaseGlass(canvas, rect, s, style, accent, accent2, accent3, brand, isDark)

        // Real icon artwork (or a fallback glyph when the app has no icon).
        if (artwork != null && !artwork.isRecycled) {
            val artAlpha = when (style) {
                GlassIconStyle.CLEAR_CRYSTAL -> 255
                GlassIconStyle.FROSTED -> 214
                GlassIconStyle.DARK_CRYSTAL -> 232
                GlassIconStyle.TINTED -> 246
                GlassIconStyle.OUTLINE -> 248
                GlassIconStyle.NEON_GLOW -> 236
                GlassIconStyle.COLOURED_GLASS -> 248
            }
            val pad = s * 0.055f
            val dst = RectF(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - pad)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = artAlpha
            }
            canvas.drawBitmap(artwork, null, dst, paint)
        } else {
            drawFallbackGlyph(canvas, rect, s, style, brand, accent, accent3)
        }

        drawStylePass(canvas, rect, s, style, accent, accent2, accent3, brand, isDark)
        drawTopSheen(canvas, rect, s, radius, style, accent3)
        drawBrandMotif(canvas, rect, s, brand, style, accent, accent3)
        drawInnerShadow(canvas, rect, s, radius, style)
        drawEdgeHighlight(canvas, rect, s, radius, style, isDark, accent)

        canvas.restoreToCount(save)
    }

    private fun drawSoftShadow(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        s: Float,
        style: GlassIconStyle,
        accent: Int
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        if (style == GlassIconStyle.NEON_GLOW) {
            p.style = Paint.Style.STROKE
            p.color = withAlpha(accent, 150)
            p.strokeWidth = s * 0.055f
            p.maskFilter = BlurMaskFilter(s * 0.075f, BlurMaskFilter.Blur.NORMAL)
            val glowRect = RectF(rect.left + s * 0.01f, rect.top + s * 0.02f, rect.right - s * 0.01f, rect.bottom + s * 0.01f)
            IosCornerPath.draw(canvas, glowRect, radius, p)
        }
        p.style = Paint.Style.FILL
        p.color = Color.argb(if (style == GlassIconStyle.OUTLINE) 46 else 82, 0, 0, 0)
        p.maskFilter = BlurMaskFilter(s * 0.045f, BlurMaskFilter.Blur.NORMAL)
        val shadow = RectF(rect.left, rect.top + s * 0.05f, rect.right, rect.bottom + s * 0.055f)
        IosCornerPath.draw(canvas, shadow, radius, p)
    }

    private fun drawBaseGlass(
        canvas: Canvas,
        rect: RectF,
        s: Float,
        style: GlassIconStyle,
        accent: Int,
        accent2: Int,
        accent3: Int,
        brand: BrandRecipe?,
        isDark: Boolean
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val top: Int
        val bottom: Int
        when (style) {
            GlassIconStyle.CLEAR_CRYSTAL -> {
                top = if (isDark) Color.argb(220, 44, 58, 86) else Color.argb(225, 220, 236, 255)
                bottom = if (isDark) Color.argb(230, 16, 24, 42) else Color.argb(235, 150, 184, 232)
            }
            GlassIconStyle.FROSTED -> {
                top = if (isDark) Color.argb(238, 66, 74, 90) else Color.argb(240, 244, 248, 255)
                bottom = if (isDark) Color.argb(238, 32, 38, 52) else Color.argb(232, 202, 216, 236)
            }
            GlassIconStyle.DARK_CRYSTAL -> {
                top = Color.argb(244, 42, 46, 56)
                bottom = Color.argb(248, 8, 10, 16)
            }
            GlassIconStyle.TINTED -> {
                top = blend(withAlpha(accent, 235), Color.WHITE, 0.18f)
                bottom = blend(withAlpha(accent2, 242), Color.BLACK, 0.25f)
            }
            GlassIconStyle.OUTLINE -> {
                top = if (isDark) Color.argb(96, 255, 255, 255) else Color.argb(110, 255, 255, 255)
                bottom = if (isDark) Color.argb(64, 0, 0, 0) else Color.argb(52, 30, 50, 90)
            }
            GlassIconStyle.NEON_GLOW -> {
                top = Color.argb(246, 18, 14, 34)
                bottom = Color.argb(250, 4, 4, 12)
            }
            GlassIconStyle.COLOURED_GLASS -> {
                val baseA = brand?.primary ?: accent
                val baseB = brand?.secondary ?: accent2
                top = blend(baseA, Color.WHITE, 0.22f)
                bottom = blend(baseB, Color.BLACK, 0.35f)
            }
        }
        p.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            top, bottom, Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect, p)

        // Brand aura behind the artwork, soft radial light in one corner.
        val auraColor = when (style) {
            GlassIconStyle.NEON_GLOW -> accent
            GlassIconStyle.TINTED -> accent3
            GlassIconStyle.COLOURED_GLASS -> brand?.accent ?: accent3
            else -> Color.WHITE
        }
        val auraAlpha = when (style) {
            GlassIconStyle.NEON_GLOW -> 130
            GlassIconStyle.COLOURED_GLASS -> 120
            GlassIconStyle.TINTED -> 96
            GlassIconStyle.DARK_CRYSTAL -> 34
            else -> 60
        }
        val rp = Paint(Paint.ANTI_ALIAS_FLAG)
        rp.shader = RadialGradient(
            rect.left + s * 0.28f, rect.top + s * 0.24f, s * 0.82f,
            intArrayOf(withAlpha(auraColor, auraAlpha), withAlpha(auraColor, 0)),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect, rp)
    }

    private fun drawStylePass(
        canvas: Canvas,
        rect: RectF,
        s: Float,
        style: GlassIconStyle,
        accent: Int,
        accent2: Int,
        accent3: Int,
        brand: BrandRecipe?,
        isDark: Boolean
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (style) {
            GlassIconStyle.CLEAR_CRYSTAL -> {
                p.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(Color.argb(70, 255, 255, 255), Color.argb(0, 255, 255, 255), Color.argb(34, 170, 210, 255)),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRect(rect, p)
            }
            GlassIconStyle.FROSTED -> {
                // Milky condensed glass: soft white veil plus frost streaks.
                p.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    Color.argb(112, 255, 255, 255), Color.argb(46, 225, 238, 255), Shader.TileMode.CLAMP
                )
                canvas.drawRect(rect, p)
                val streak = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(40, 255, 255, 255)
                    strokeWidth = s * 0.018f
                }
                for (i in 0..4) {
                    val x = rect.left + s * (0.12f + i * 0.18f)
                    canvas.drawLine(x, rect.bottom, x + s * 0.22f, rect.top, streak)
                }
            }
            GlassIconStyle.DARK_CRYSTAL -> {
                p.shader = LinearGradient(
                    rect.left, rect.bottom, rect.right, rect.top,
                    Color.argb(88, 0, 0, 8), Color.argb(24, 120, 140, 190), Shader.TileMode.CLAMP
                )
                canvas.drawRect(rect, p)
            }
            GlassIconStyle.TINTED -> {
                // Coloured dye sinking to the bottom while the artwork stays readable.
                val wash = brand?.accent ?: accent3
                p.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(Color.argb(26, 255, 255, 255), Color.argb(44, 255, 255, 255), withAlpha(wash, 92)),
                    floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRect(rect, p)
            }
            GlassIconStyle.OUTLINE -> {
                // Clear window with doubled contour lines.
                p.style = Paint.Style.STROKE
                p.color = if (isDark) Color.argb(150, 255, 255, 255) else Color.argb(140, 160, 190, 240)
                p.strokeWidth = s * 0.012f
                val inner = RectF(rect.left + s * 0.085f, rect.top + s * 0.085f, rect.right - s * 0.085f, rect.bottom - s * 0.085f)
                IosCornerPath.draw(canvas, inner, s * (SQUIRCLE_RADIUS_RATIO * 0.78f), p)
            }
            GlassIconStyle.NEON_GLOW -> {
                p.shader = RadialGradient(
                    rect.centerX(), rect.bottom - s * 0.08f, s * 0.9f,
                    intArrayOf(withAlpha(accent, 120), withAlpha(accent2, 70), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRect(rect, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.026f
                p.color = withAlpha(accent3, 190)
                p.maskFilter = BlurMaskFilter(s * 0.035f, BlurMaskFilter.Blur.NORMAL)
                val inner = RectF(rect.left + s * 0.04f, rect.top + s * 0.04f, rect.right - s * 0.04f, rect.bottom - s * 0.04f)
                IosCornerPath.draw(canvas, inner, s * 0.19f, p)
            }
            GlassIconStyle.COLOURED_GLASS -> {
                // Saturated stained-glass shading with a bold glossy band.
                p.shader = LinearGradient(
                    rect.right, rect.top, rect.left, rect.bottom,
                    intArrayOf(Color.argb(52, 255, 255, 255), Color.TRANSPARENT, Color.argb(86, 0, 0, 0)),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRect(rect, p)
                val band = Path().apply {
                    moveTo(rect.left - s * 0.1f, rect.top + s * 0.52f)
                    lineTo(rect.left + s * 0.62f, rect.top - s * 0.1f)
                    lineTo(rect.left + s * 0.86f, rect.top - s * 0.1f)
                    lineTo(rect.left - s * 0.1f, rect.top + s * 0.84f)
                    close()
                }
                val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = withAlpha(brand?.accent ?: accent3, 62)
                }
                canvas.drawPath(band, bandPaint)
            }
        }
    }

    private fun drawTopSheen(canvas: Canvas, rect: RectF, s: Float, radius: Float, style: GlassIconStyle, accent3: Int) {
        val strength = when (style) {
            GlassIconStyle.COLOURED_GLASS -> 120
            GlassIconStyle.CLEAR_CRYSTAL -> 116
            GlassIconStyle.NEON_GLOW -> 64
            GlassIconStyle.DARK_CRYSTAL -> 70
            else -> 96
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.top + s * 0.52f,
            intArrayOf(Color.argb(strength, 255, 255, 255), Color.argb((strength * 0.28f).toInt(), 255, 255, 255), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        val topRect = RectF(rect.left, rect.top, rect.right, rect.top + s * 0.54f)
        IosCornerPath.draw(canvas, topRect, radius, p)
    }

    private fun drawBrandMotif(
        canvas: Canvas,
        rect: RectF,
        s: Float,
        brand: BrandRecipe?,
        style: GlassIconStyle,
        accent: Int,
        accent3: Int
    ) {
        val motif = brand?.motif ?: return
        val ink = withAlpha(Color.WHITE, if (style == GlassIconStyle.OUTLINE) 210 else 225)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            color = withAlpha(if (style == GlassIconStyle.NEON_GLOW) accent3 else accent, 160)
            strokeWidth = s * 0.014f
            strokeCap = Paint.Cap.ROUND
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            this.style = Paint.Style.FILL
        }
        val cx = rect.centerX()
        val cy = rect.centerY()
        val r = s * 0.42f
        when (motif) {
            Motif.BUBBLE -> {
                canvas.drawArc(RectF(cx - r * 0.92f, cy - r * 0.92f, cx + r * 0.92f, cy + r * 0.92f), 200f, 110f, false, glow)
                canvas.drawCircle(rect.right - s * 0.14f, rect.top + s * 0.15f, s * 0.032f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
            }
            Motif.CAMERA -> {
                val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = s * 0.022f
                    shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, intArrayOf(0xFFFFD57A.toInt(), 0xFFFF5FA2.toInt(), 0xFF9B6BFF.toInt()), null, Shader.TileMode.CLAMP)
                }
                canvas.drawArc(RectF(rect.left + s * 0.06f, rect.top + s * 0.06f, rect.right - s * 0.06f, rect.bottom - s * 0.06f), -60f, 140f, false, gp)
                canvas.drawCircle(rect.right - s * 0.17f, rect.top + s * 0.17f, s * 0.028f, p)
            }
            Motif.CHROME -> {
                canvas.drawArc(RectF(rect.left + s * 0.05f, rect.top + s * 0.05f, rect.right - s * 0.05f, rect.bottom - s * 0.05f), -90f, 120f, false, glow)
                canvas.drawArc(RectF(rect.left + s * 0.08f, rect.top + s * 0.08f, rect.right - s * 0.08f, rect.bottom - s * 0.08f), 140f, 90f, false, glow)
            }
            Motif.SPOTIFY -> {
                for (i in 0..2) {
                    val rr = s * (0.30f + i * 0.07f)
                    canvas.drawArc(RectF(cx - rr, cy - rr + s * 0.08f, cx + rr, cy + rr + s * 0.08f), 205f, 130f, false, glow)
                }
            }
            Motif.PLAY -> {
                val tri = Path().apply {
                    moveTo(cx - s * 0.10f, cy - s * 0.16f)
                    lineTo(cx + s * 0.17f, cy)
                    lineTo(cx - s * 0.10f, cy + s * 0.16f)
                    close()
                }
                canvas.drawPath(tri, p)
            }
            Motif.ENVELOPE -> {
                canvas.drawLine(rect.left + s * 0.1f, rect.top + s * 0.16f, cx, cy + s * 0.05f, glow)
                canvas.drawLine(rect.right - s * 0.1f, rect.top + s * 0.16f, cx, cy + s * 0.05f, glow)
            }
            Motif.PIN -> {
                canvas.drawCircle(cx, rect.top + s * 0.34f, s * 0.075f, glow)
                canvas.drawLine(cx, rect.top + s * 0.4f, cx, rect.top + s * 0.62f, glow)
            }
            Motif.PLANE -> {
                val plane = Path().apply {
                    moveTo(rect.left + s * 0.08f, rect.bottom - s * 0.22f)
                    lineTo(rect.right - s * 0.08f, rect.top + s * 0.14f)
                    lineTo(cx + s * 0.04f, rect.bottom - s * 0.08f)
                    close()
                }
                canvas.drawPath(plane, Paint(p).apply { color = withAlpha(Color.WHITE, 190) })
            }
            Motif.XMARK -> {
                val o = s * 0.09f
                canvas.drawLine(cx - o, cy - o, cx + o, cy + o, glow)
                canvas.drawLine(cx + o, cy - o, cx - o, cy + o, glow)
            }
            Motif.FACEBOOK -> {
                canvas.drawArc(RectF(rect.left + s * 0.08f, rect.top + s * 0.08f, rect.right - s * 0.08f, rect.bottom - s * 0.08f), 300f, 100f, false, glow)
            }
            Motif.GHOST -> {
                canvas.drawArc(RectF(cx - s * 0.12f, cy - s * 0.16f, cx + s * 0.12f, cy + s * 0.12f), 180f, 180f, false, glow)
                canvas.drawLine(cx - s * 0.08f, cy + s * 0.18f, cx + s * 0.08f, cy + s * 0.18f, glow)
            }
            Motif.SLIT -> {
                canvas.drawLine(cx - s * 0.05f, rect.top + s * 0.14f, cx + s * 0.05f, rect.bottom - s * 0.14f, glow)
                canvas.drawLine(cx + s * 0.07f, rect.top + s * 0.14f, cx + s * 0.17f, rect.bottom - s * 0.14f, Paint(glow).apply { strokeWidth = s * 0.008f })
            }
            Motif.SPARKLE -> Unit
        }
    }

    private fun drawInnerShadow(canvas: Canvas, rect: RectF, s: Float, radius: Float, style: GlassIconStyle) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.color = Color.argb(if (style == GlassIconStyle.OUTLINE) 46 else 92, 0, 0, 8)
        p.strokeWidth = s * 0.055f
        p.maskFilter = BlurMaskFilter(s * 0.04f, BlurMaskFilter.Blur.NORMAL)
        val shifted = RectF(rect.left + s * 0.018f, rect.top - s * 0.012f, rect.right - s * 0.018f, rect.bottom + s * 0.03f)
        IosCornerPath.draw(canvas, shifted, radius, p)

        // Soft bottom inner shade.
        val shade = Paint(Paint.ANTI_ALIAS_FLAG)
        shade.shader = LinearGradient(
            rect.left, rect.bottom - s * 0.32f, rect.left, rect.bottom,
            Color.TRANSPARENT, Color.argb(if (style == GlassIconStyle.OUTLINE) 38 else 86, 0, 0, 10),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect.left, rect.bottom - s * 0.34f, rect.right, rect.bottom, shade)
    }

    private fun drawEdgeHighlight(
        canvas: Canvas,
        rect: RectF,
        s: Float,
        radius: Float,
        style: GlassIconStyle,
        isDark: Boolean,
        accent: Int
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.032f
        val edgeInset = s * 0.016f
        val edgeRect = RectF(rect.left + edgeInset, rect.top + edgeInset, rect.right - edgeInset, rect.bottom - edgeInset)
        p.shader = LinearGradient(
            edgeRect.left, edgeRect.top, edgeRect.right, edgeRect.bottom,
            intArrayOf(
                Color.argb(248, 255, 255, 255),
                Color.argb(120, 230, 242, 255),
                Color.argb(50, 255, 255, 255),
                Color.argb(150, 190, 215, 255)
            ),
            floatArrayOf(0f, 0.38f, 0.72f, 1f), Shader.TileMode.CLAMP
        )
        IosCornerPath.draw(canvas, edgeRect, radius, p)

        // Crisp top crescent highlight.
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = s * 0.016f
            strokeCap = Paint.Cap.ROUND
            color = withAlpha(Color.WHITE, if (style == GlassIconStyle.NEON_GLOW) 215 else 200)
        }
        val arcRect = RectF(rect.left + s * 0.12f, rect.top + s * 0.055f, rect.right - s * 0.12f, rect.top + s * 0.42f)
        canvas.drawArc(arcRect, 200f, 140f, false, arcPaint)

        if (style == GlassIconStyle.OUTLINE) {
            val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = s * 0.048f
                color = if (isDark) Color.argb(235, 235, 244, 255) else Color.argb(230, 255, 255, 255)
            }
            IosCornerPath.draw(canvas, edgeRect, radius, outer)
        } else if (style == GlassIconStyle.NEON_GLOW) {
            val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = s * 0.014f
                color = withAlpha(accent, 220)
            }
            val inRect = RectF(rect.left + s * 0.058f, rect.top + s * 0.058f, rect.right - s * 0.058f, rect.bottom - s * 0.058f)
            IosCornerPath.draw(canvas, inRect, radius * 0.86f, inner)
        }
    }

    private fun drawFallbackGlyph(
        canvas: Canvas,
        rect: RectF,
        s: Float,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        accent: Int,
        accent3: Int
    ) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val ink = withAlpha(Color.WHITE, 230)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = s * 0.045f
            strokeCap = Paint.Cap.ROUND
            color = ink
        }
        if (brand != null) {
            val letter = brand.displayName.take(1).uppercase()
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ink
                textSize = s * 0.40f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val baseY = cy - (tp.descent() + tp.ascent()) / 2f
            canvas.drawText(letter, cx, baseY, tp)
        } else {
            // Four-point glass sparkle with an orbit ring.
            val ringR = s * 0.24f
            canvas.drawCircle(cx, cy, ringR, stroke)
            val star = Path().apply {
                moveTo(cx, cy - s * 0.20f)
                quadTo(cx + s * 0.04f, cy - s * 0.04f, cx + s * 0.20f, cy)
                quadTo(cx + s * 0.04f, cy + s * 0.04f, cx, cy + s * 0.20f)
                quadTo(cx - s * 0.04f, cy + s * 0.04f, cx - s * 0.20f, cy)
                quadTo(cx - s * 0.04f, cy - s * 0.04f, cx, cy - s * 0.20f)
                close()
            }
            canvas.drawPath(star, p)
            canvas.drawCircle(rect.right - s * 0.22f, rect.top + s * 0.2f, s * 0.03f, Paint(p).apply { color = accent3 })
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    private fun blend(a: Int, b: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        return Color.argb(
            (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * f).toInt(),
            (Color.red(a) + (Color.red(b) - Color.red(a)) * f).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * f).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f).toInt()
        )
    }
}
