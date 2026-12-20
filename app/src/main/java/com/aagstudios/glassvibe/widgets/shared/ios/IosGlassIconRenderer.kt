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
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import com.aagstudios.glassvibe.R
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renders a real app icon or sample artwork as one of seven glass finishes on the
 * crystal/frosted kit. Icons sit in a continuous squircle frame of layered glass with a
 * rounded app tile inside: real icons are shown as-is under style material, while the
 * twelve special apps get hand-made full brand emblems (and a brand-tinted glass frame,
 * rim and glow even when the installed icon is used). Every finish is drawn from cached
 * shaders and per-thread scratch paints so widget redraws stay allocation light.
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

    private const val APP_ICON_CACHE_MAX_BYTES = 6 * 1024 * 1024
    private const val RENDER_CACHE_MAX_BYTES = 10 * 1024 * 1024

    /**
     * Least-recently-used bitmap cache with a byte budget. Eviction only drops the
     * reference, never recycles, so a bitmap already on screen stays valid.
     */
    private class BitmapCache<K : Any>(private val maxBytes: Int) {
        private class Entry(val bitmap: Bitmap, val bytes: Int)

        private val entries = LinkedHashMap<K, Entry>(16, 0.75f, true)
        private var totalBytes = 0

        @Synchronized
        fun get(key: K): Bitmap? {
            val entry = entries[key] ?: return null
            if (entry.bitmap.isRecycled) {
                entries.remove(key)
                totalBytes -= entry.bytes
                return null
            }
            return entry.bitmap
        }

        /** Stores [bmp] unless a live bitmap already exists for [key]. Returns the bitmap to use. */
        @Synchronized
        fun putIfAbsent(key: K, bmp: Bitmap): Bitmap {
            val existing = entries[key]
            if (existing != null) {
                if (!existing.bitmap.isRecycled) return existing.bitmap
                entries.remove(key)
                totalBytes -= existing.bytes
            }
            val bytes = try {
                bmp.byteCount
            } catch (_: Exception) {
                0
            }
            if (bytes <= 0 || bytes > maxBytes) return bmp
            entries[key] = Entry(bmp, bytes)
            totalBytes += bytes
            val it = entries.entries.iterator()
            while (totalBytes > maxBytes && it.hasNext()) {
                val entry = it.next()
                if (entry.key == key) continue
                totalBytes -= entry.value.bytes
                it.remove()
            }
            return bmp
        }
    }

    private data class CacheKey(val pkg: String, val stamp: Long, val size: Int)

    private val cache = BitmapCache<CacheKey>(APP_ICON_CACHE_MAX_BYTES)

    /**
     * Loads the installed app's real icon as a square bitmap at [sizePx] pixels, cached by
     * package, update stamp and size. The default size stays 192 for widget and launcher callers.
     */
    fun loadAppIcon(context: Context, packageName: String, sizePx: Int = 192): Bitmap? {
        if (packageName.isBlank()) return null
        val size = sizePx.coerceIn(16, 512)
        val pm = context.packageManager
        val stamp = try {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0).lastUpdateTime
        } catch (_: Exception) {
            0L
        }
        val key = CacheKey(packageName, stamp, size)
        cache.get(key)?.let { return it }
        val bmp = try {
            val drawable = pm.getApplicationIcon(packageName)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(c)
            bmp
        } catch (_: Exception) {
            return null
        }
        return cache.putIfAbsent(key, bmp)
    }

    private val sampleLock = Any()
    private var sampleCacheDensity = -1
    private var sampleCache: Bitmap? = null

    fun sampleBitmap(context: Context): Bitmap? {
        val density = context.resources.displayMetrics.densityDpi
        synchronized(sampleLock) {
            sampleCache?.let { if (sampleCacheDensity == density) return it }
        }
        val bmp = try {
            val d = ContextCompat.getDrawable(context, R.drawable.ic_glass_icon_sample)
            val bmp = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            d?.setBounds(0, 0, 144, 144)
            d?.draw(c)
            bmp
        } catch (_: Exception) {
            return null
        }
        synchronized(sampleLock) {
            sampleCache?.let { if (sampleCacheDensity == density) return it }
            sampleCacheDensity = density
            sampleCache = bmp
        }
        return bmp
    }

    private data class RenderKey(
        val pkg: String,
        val style: GlassIconStyle,
        val isDark: Boolean,
        val size: Int,
        val stamp: Long
    )

    private val renderCache = BitmapCache<RenderKey>(RENDER_CACHE_MAX_BYTES)

    private fun updateStamp(context: Context, packageName: String): Long = try {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(packageName, 0).lastUpdateTime
    } catch (_: Exception) {
        0L
    }

    /**
     * Renders one finished app icon to a square bitmap for previews, pinned shortcuts and
     * GlassVibe Launcher. Results are cached per package, style, theme, size and app update
     * stamp so scrolling the launcher does not redraw icons.
     */
    fun renderToBitmap(
        context: Context,
        packageName: String?,
        style: GlassIconStyle,
        isDark: Boolean,
        sizePx: Int = 160
    ): Bitmap {
        val size = sizePx.coerceAtLeast(16)
        val pkg = packageName.orEmpty()
        val stamp = if (pkg.isBlank()) 0L else updateStamp(context, pkg)
        val key = RenderKey(pkg, style, isDark, size, stamp)
        renderCache.get(key)?.let { return it }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val artwork = if (pkg.isBlank()) sampleBitmap(context) else loadAppIcon(context, pkg, size)
        renderIcon(
            canvas = canvas,
            bounds = RectF(0f, 0f, size.toFloat(), size.toFloat()),
            artwork = artwork,
            style = style,
            brand = recipeFor(pkg),
            isDark = isDark
        )
        return renderCache.putIfAbsent(key, bmp)
    }

    private data class WidgetRenderKey(
        val pkg: String,
        val style: GlassIconStyle,
        val isDark: Boolean,
        val shape: IconShape,
        val tint: Int,
        val radius: Int,
        val size: Int,
        val stamp: Long
    )

    private val widgetRenderCache = BitmapCache<WidgetRenderKey>(RENDER_CACHE_MAX_BYTES)

    /**
     * Renders an installed app's real icon at home-screen icon size: full-bleed artwork clipped
     * to [shape], with an optional glass [style] finish and [tintColor] overlay. No panel, frame
     * padding or credit is added, so pixels outside the silhouette stay transparent. Falls back
     * to the sample artwork only when no app is chosen or its icon cannot be loaded.
     */
    fun renderWidgetToBitmap(
        context: Context,
        packageName: String?,
        style: GlassIconStyle,
        isDark: Boolean,
        shape: IconShape = IconShape.SQUIRCLE,
        sizePx: Int = 192,
        tintColor: Int = 0,
        cornerRadiusPercent: Int = 0
    ): Bitmap {
        val size = sizePx.coerceIn(16, 512)
        val pkg = packageName.orEmpty().trim()
        val stamp = if (pkg.isEmpty()) 0L else updateStamp(context, pkg)
        val tint = if (Color.alpha(tintColor) == 0) 0 else (tintColor and 0x00FFFFFF) or 0xFF000000.toInt()
        val radius = cornerRadiusPercent.coerceIn(0, 100)
        val key = WidgetRenderKey(pkg, style, isDark, shape, tint, radius, size, stamp)
        widgetRenderCache.get(key)?.let { return it }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val artwork = if (pkg.isEmpty()) {
            sampleBitmap(context)
        } else {
            loadAppIcon(context, pkg, maxOf(size, 192)) ?: sampleBitmap(context)
        }
        if (artwork != null) {
            val bounds = RectF(0f, 0f, size.toFloat(), size.toFloat())
            drawRealWidgetIcon(canvas, bounds, artwork, style, shape, tint, isDark, radius)
        }
        return widgetRenderCache.putIfAbsent(key, bmp)
    }

    private fun drawRealWidgetIcon(
        canvas: Canvas,
        bounds: RectF,
        artwork: Bitmap,
        style: GlassIconStyle,
        shape: IconShape,
        tint: Int,
        isDark: Boolean,
        cornerRadiusPercent: Int = 0
    ) {
        val s = min(bounds.width(), bounds.height())
        if (s <= 0f) return
        val sc = scratch.get() ?: return
        val left = bounds.left
        val top = bounds.top
        val right = bounds.right
        val bottom = bounds.bottom
        val customRadius = cornerRadiusPercent.coerceIn(0, 100)
        val useCustomPath = customRadius > 0 && shape != IconShape.CIRCLE
        if (useCustomPath) {
            val r = s * 0.5f * (customRadius / 100f)
            sc.path.reset()
            sc.path.addRoundRect(bounds, r, r, Path.Direction.CW)
        }

        canvas.save()
        if (customRadius > 0) {
            if (shape == IconShape.CIRCLE) {
                sc.path.reset()
                sc.path.addOval(bounds, Path.Direction.CW)
            }
            canvas.clipPath(sc.path)
        } else {
            IosCornerPath.clipShape(canvas, bounds, shape)
        }

        // Real icon artwork, full bleed and centre-cropped to a square.
        val aw = artwork.width.toFloat()
        val ah = artwork.height.toFloat()
        if (aw > 0f && ah > 0f) {
            val side = min(aw, ah)
            sc.src.set(
                ((aw - side) * 0.5f).roundToInt(),
                ((ah - side) * 0.5f).roundToInt(),
                (((aw - side) * 0.5f) + side).roundToInt().coerceAtMost(artwork.width),
                (((ah - side) * 0.5f) + side).roundToInt().coerceAtMost(artwork.height)
            )
            val art = fillPaint(sc.fill)
            art.isFilterBitmap = true
            canvas.drawBitmap(artwork, sc.src, bounds, art)
        }

        // Colour adaptation: sample the real artwork so highlights and sheen match it.
        val accent = sampleAccent(artwork, if (tint != 0) tint else 0xFF7AA8FF.toInt())

        val finish = fillPaint(sc.fill)
        when (style) {
            GlassIconStyle.CLEAR_CRYSTAL -> {
                finish.shader = linear(0, left, top, left, top + s * 0.55f, withAlpha(Color.WHITE, 92), withAlpha(Color.WHITE, 0))
                canvas.drawRect(bounds, finish)
                finish.shader = linear(0, left, bottom, left, bottom - s * 0.42f, withAlpha(Color.WHITE, 0), withAlpha(Color.WHITE, 24))
                canvas.drawRect(bounds, finish)
                finish.shader = null
            }
            GlassIconStyle.FROSTED -> {
                finish.shader = null
                finish.color = withAlpha(Color.WHITE, 56)
                canvas.drawRect(bounds, finish)
                finish.shader = linear(0, left, top, left, top + s * 0.58f, withAlpha(Color.WHITE, 128), withAlpha(Color.WHITE, 0))
                canvas.drawRect(bounds, finish)
                finish.shader = radial(
                    1, left + s * 0.5f, top + s * 0.5f, s * 0.72f,
                    withAlpha(blend(accent, Color.WHITE, 0.45f), 34),
                    withAlpha(blend(accent, Color.WHITE, 0.25f), 20),
                    withAlpha(accent, 0)
                )
                canvas.drawRect(bounds, finish)
                finish.shader = null
            }
            GlassIconStyle.DARK_CRYSTAL -> {
                finish.shader = null
                finish.color = withAlpha(0xFF0A0E1A.toInt(), 92)
                canvas.drawRect(bounds, finish)
                finish.shader = linear(0, left, top, left, top + s * 0.50f, withAlpha(Color.WHITE, 70), withAlpha(Color.WHITE, 0))
                canvas.drawRect(bounds, finish)
                finish.shader = null
            }
            GlassIconStyle.OUTLINE -> Unit
            GlassIconStyle.NEON_GLOW -> {
                val neon = if (tint != 0) tint else 0xFF7CE7FF.toInt()
                finish.shader = radial(
                    1, left + s * 0.24f, top + s * 0.16f, s * 0.72f,
                    withAlpha(neon, 96), withAlpha(neon, 28), withAlpha(neon, 0)
                )
                canvas.drawRect(bounds, finish)
                finish.shader = radial(
                    1, right - s * 0.18f, bottom - s * 0.14f, s * 0.60f,
                    withAlpha(blend(neon, Color.WHITE, 0.35f), 70), withAlpha(neon, 18), withAlpha(neon, 0)
                )
                canvas.drawRect(bounds, finish)
                finish.shader = null
            }
            GlassIconStyle.COLOURED_GLASS -> {
                // Liquid glass: broad flowing sheen tinted by the app's own colours.
                finish.shader = linear(
                    2, left, top, right, bottom,
                    withAlpha(blend(accent, Color.WHITE, 0.55f), 36), withAlpha(Color.WHITE, 86),
                    withAlpha(accent, 34), withAlpha(Color.WHITE, 44)
                )
                canvas.drawRect(bounds, finish)
                finish.shader = linear(
                    0, left + s * 0.10f, top, right - s * 0.10f, bottom,
                    withAlpha(accent, 0), withAlpha(blend(accent, Color.WHITE, 0.65f), 52)
                )
                canvas.drawRect(bounds, finish)
                finish.shader = null
            }
            GlassIconStyle.TINTED -> {
                val a = if (tint != 0) tint else blend(accent, 0xFF5AA7FF.toInt(), 0.35f)
                finish.shader = null
                finish.color = withAlpha(a, 84)
                canvas.drawRect(bounds, finish)
                finish.shader = linear(0, left, top, right, bottom, withAlpha(blend(a, Color.WHITE, 0.40f), 76), withAlpha(a, 0), withAlpha(a, 0))
                canvas.drawRect(bounds, finish)
                finish.shader = null
            }
        }

        if (tint != 0) {
            finish.shader = null
            finish.color = withAlpha(tint, 74)
            canvas.drawRect(bounds, finish)
        }

        // Glass depth: soft inner shadow along the bottom edge.
        finish.shader = linear(
            1, left, bottom, left, bottom - s * 0.36f,
            withAlpha(0xFF050810.toInt(), 92), withAlpha(0xFF050810.toInt(), 24),
            withAlpha(0xFF050810.toInt(), 0)
        )
        canvas.drawRect(bounds, finish)
        finish.shader = null

        // Specular highlight: curved glass glint from the top-left corner.
        finish.shader = radial(
            1, left + s * 0.28f, top + s * 0.14f, s * 0.62f,
            withAlpha(Color.WHITE, 132), withAlpha(Color.WHITE, 44),
            withAlpha(Color.WHITE, 0)
        )
        canvas.drawRect(bounds, finish)
        finish.shader = linear(
            0, left, top, left + s * 0.46f, top + s * 0.56f,
            withAlpha(Color.WHITE, 64), withAlpha(Color.WHITE, 0)
        )
        canvas.drawRect(bounds, finish)
        finish.shader = null

        // Soft colour glow and subtle edge falloff inside the silhouette.
        finish.shader = linear(
            0, left, top, right, bottom,
            withAlpha(accent, 30), withAlpha(blend(accent, Color.BLACK, 0.25f), 34)
        )
        canvas.drawRect(bounds, finish)
        finish.shader = null

        // Rim stroke inside the silhouette so the shape edge stays crisp.
        val rim = strokePaint(sc.line)
        val inset = s * 0.014f
        sc.tmp.set(left + inset, top + inset, right - inset, bottom - inset)
        val isOutline = style == GlassIconStyle.OUTLINE
        val isNeon = style == GlassIconStyle.NEON_GLOW
        val baseRim = when {
            isOutline -> if (isDark) withAlpha(Color.WHITE, 220) else withAlpha(0xFF1B1F3A.toInt(), 190)
            isNeon -> withAlpha(if (tint != 0) tint else 0xFF8CEBFF.toInt(), 230)
            tint != 0 -> withAlpha(blend(tint, Color.WHITE, 0.35f), 180)
            else -> if (isDark) withAlpha(Color.WHITE, 95) else withAlpha(Color.WHITE, 150)
        }
        rim.color = baseRim
        rim.strokeWidth = if (isOutline) s * 0.030f else s * 0.024f
        rim.maskFilter = if (isNeon) blur(s * 0.030f) else null
        drawRim(canvas, sc, shape, bounds, useCustomPath, rim)
        rim.maskFilter = null
        if (isOutline || isNeon) {
            rim.strokeWidth = s * 0.010f
            rim.color = if (isOutline) withAlpha(Color.WHITE, if (isDark) 235 else 190) else withAlpha(Color.WHITE, 205)
            drawRim(canvas, sc, shape, bounds, useCustomPath, rim)
        }
        // Thin inner glass thickness ring.
        rim.strokeWidth = s * 0.012f
        rim.color = withAlpha(Color.WHITE, 34)
        val ringInset = s * 0.036f
        if (ringInset * 2f < s) {
            sc.tmp.set(left + ringInset, top + ringInset, right - ringInset, bottom - ringInset)
            if (!useCustomPath) IosCornerPath.drawShape(canvas, sc.tmp, shape, rim)
        }
        canvas.restore()
    }

    private fun drawRim(
        canvas: Canvas,
        sc: Scratch,
        shape: IconShape,
        bounds: RectF,
        useCustomPath: Boolean,
        paint: Paint
    ) {
        if (useCustomPath) {
            canvas.drawPath(sc.path, paint)
        } else {
            sc.tmp.set(bounds.left + bounds.width() * 0.014f, bounds.top + bounds.height() * 0.014f,
                bounds.right - bounds.width() * 0.014f, bounds.bottom - bounds.height() * 0.014f)
            IosCornerPath.drawShape(canvas, sc.tmp, shape, paint)
        }
    }

    /** Averages a small grid of opaque artwork pixels into a usable accent colour. */
    private fun sampleAccent(artwork: Bitmap, fallback: Int): Int {
        val w = artwork.width
        val h = artwork.height
        if (w <= 0 || h <= 0) return fallback
        var r = 0L
        var g = 0L
        var b = 0L
        var weight = 0L
        val grid = 6
        for (gy in 0 until grid) {
            for (gx in 0 until grid) {
                val x = ((gx + 0.5f) * w / grid).toInt().coerceIn(0, w - 1)
                val y = ((gy + 0.5f) * h / grid).toInt().coerceIn(0, h - 1)
                val c = try { artwork.getPixel(x, y) } catch (_: Exception) { continue }
                val a = Color.alpha(c)
                if (a < 80) continue
                val pr = Color.red(c)
                val pg = Color.green(c)
                val pb = Color.blue(c)
                val max = maxOf(pr, pg, pb)
                val min = minOf(pr, pg, pb)
                // Ignore pure white/black areas that carry no colour information.
                val chroma = max - min
                val wt = (40 + chroma).toLong() * a / 255L
                r += pr * wt; g += pg * wt; b += pb * wt; weight += wt
            }
        }
        if (weight == 0L) return fallback
        val cr = (r / weight).toInt().coerceIn(0, 255)
        val cg = (g / weight).toInt().coerceIn(0, 255)
        val cb = (b / weight).toInt().coerceIn(0, 255)
        // Keep the accent saturated enough for glass highlights.
        val gray = (cr + cg + cb) / 3
        val sr = (gray + (cr - gray) * 1.5f).toInt().coerceIn(0, 255)
        val sg = (gray + (cg - gray) * 1.5f).toInt().coerceIn(0, 255)
        val sb = (gray + (cb - gray) * 1.5f).toInt().coerceIn(0, 255)
        return Color.rgb(sr, sg, sb)
    }

    // ------------------------------------------------------------------------------------
    // Scratch objects and caches
    // ------------------------------------------------------------------------------------

    private class Scratch {
        val rect = RectF()
        val tmp = RectF()
        val tile = RectF()
        val path = Path()
        val src = Rect()
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val line = Paint(Paint.ANTI_ALIAS_FLAG)
        val text = Paint(Paint.ANTI_ALIAS_FLAG)
    }

    private val scratch = ThreadLocal.withInitial { Scratch() }
    private val BOLD_TYPEFACE: Typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

    private data class ShaderKey(
        val kind: Int,
        val c0: Int,
        val c1: Int,
        val c2: Int,
        val c3: Int,
        val c4: Int,
        val a: Float,
        val b: Float,
        val c: Float,
        val d: Float
    )

    private val shaderCache = object : LinkedHashMap<ShaderKey, Shader>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<ShaderKey, Shader>?): Boolean = size > 128
    }

    private val blurCache = object : LinkedHashMap<Int, BlurMaskFilter>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, BlurMaskFilter>?): Boolean = size > 32
    }

    private fun q(v: Float): Float = (v * 16f).roundToInt() / 16f

    private fun blur(radius: Float): BlurMaskFilter {
        val r = radius.coerceAtLeast(0.5f)
        val key = (r * 100f).roundToInt()
        synchronized(blurCache) { blurCache[key]?.let { return it } }
        val filter = BlurMaskFilter(r, BlurMaskFilter.Blur.NORMAL)
        synchronized(blurCache) {
            blurCache[key]?.let { return it }
            blurCache[key] = filter
        }
        return filter
    }

    private fun linear(
        kind: Int,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        c0: Int,
        c1: Int,
        c2: Int = 0,
        c3: Int = 0,
        c4: Int = 0
    ): Shader {
        val key = ShaderKey(kind, c0, c1, c2, c3, c4, q(x0), q(y0), q(x1), q(y1))
        synchronized(shaderCache) { shaderCache[key]?.let { return it } }
        val colors: IntArray
        val stops: FloatArray?
        when (kind) {
            0 -> { colors = intArrayOf(c0, c1); stops = null }
            1 -> { colors = intArrayOf(c0, c1, c2); stops = floatArrayOf(0f, 0.5f, 1f) }
            2 -> { colors = intArrayOf(c0, c1, c2, c3); stops = floatArrayOf(0f, 0.36f, 0.68f, 1f) }
            3 -> { colors = intArrayOf(c0, c1, c2, c3, c4); stops = floatArrayOf(0f, 0.24f, 0.5f, 0.76f, 1f) }
            else -> { colors = intArrayOf(c0, c1, c2); stops = floatArrayOf(0f, 0.30f, 1f) }
        }
        val shader = LinearGradient(x0, y0, x1, y1, colors, stops, Shader.TileMode.CLAMP)
        synchronized(shaderCache) {
            shaderCache[key]?.let { return it }
            shaderCache[key] = shader
        }
        return shader
    }

    private fun radial(
        kind: Int,
        cx: Float,
        cy: Float,
        r: Float,
        c0: Int,
        c1: Int,
        c2: Int = 0
    ): Shader {
        val key = ShaderKey(1000 + kind, c0, c1, c2, 0, 0, q(cx), q(cy), q(r), 0f)
        synchronized(shaderCache) { shaderCache[key]?.let { return it } }
        val colors: IntArray
        val stops: FloatArray?
        when (kind) {
            0 -> { colors = intArrayOf(c0, c1); stops = null }
            1 -> { colors = intArrayOf(c0, c1, c2); stops = floatArrayOf(0f, 0.55f, 1f) }
            else -> { colors = intArrayOf(c0, c1, c2); stops = floatArrayOf(0f, 0.30f, 1f) }
        }
        val shader = RadialGradient(cx, cy, r.coerceAtLeast(1f), colors, stops, Shader.TileMode.CLAMP)
        synchronized(shaderCache) {
            shaderCache[key]?.let { return it }
            shaderCache[key] = shader
        }
        return shader
    }

    private fun fillPaint(p: Paint): Paint {
        p.reset()
        p.isAntiAlias = true
        p.style = Paint.Style.FILL
        return p
    }

    private fun strokePaint(p: Paint): Paint {
        p.reset()
        p.isAntiAlias = true
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        return p
    }

    // ------------------------------------------------------------------------------------
    // Entry point
    // ------------------------------------------------------------------------------------

    /**
     * Draws a finished, full-bleed app icon inside [bounds]. Each style is its own opaque
     * design (no transparent glass sheet over the artwork): full brand emblems for the
     * special apps, the installed icon composed on a style-specific opaque plate for other
     * apps, and a styled crystal mark when no artwork exists.
     */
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
        val sc = scratch.get() ?: return
        val inset = size * 0.012f
        val rect = sc.rect
        rect.set(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
        val s = min(rect.width(), rect.height())
        if (s <= 1f) return
        val radius = s * SQUIRCLE_RADIUS_RATIO

        val accent = brand?.primary ?: if (isDark) 0xFF4C7BE8.toInt() else 0xFF3B6CE8.toInt()
        val accent2 = brand?.secondary ?: if (isDark) 0xFF7B4DFF.toInt() else 0xFF7A4DFF.toInt()
        val accent3 = brand?.accent ?: 0xFFBFE4FF.toInt()

        // Opaque style plate, slightly larger than the icon so soft edges stay clean.
        val outer = sc.tmp
        outer.set(rect.left - inset, rect.top - inset, rect.right + inset, rect.bottom + inset)
        val plate = fillPaint(sc.fill)
        plate.color = 0xFF000000.toInt()
        plate.maskFilter = blur(s * 0.018f)
        IosCornerPath.draw(canvas, outer, radius + inset, plate)
        plate.maskFilter = null

        val save = canvas.save()
        IosCornerPath.clip(canvas, rect, radius)

        drawPlate(canvas, rect, s, style, brand, isDark, accent, accent2, accent3, sc)

        when {
            brand != null -> drawBrandTile(canvas, rect, s, brand, style, isDark, sc)
            artwork != null && !artwork.isRecycled -> drawArtworkPlate(canvas, rect, s, artwork, style, brand, isDark, sc)
            else -> drawGenericTile(canvas, rect, s, isDark, sc, style)
        }

        drawStylePolish(canvas, rect, radius, s, style, brand, isDark, accent, accent2, accent3, sc)

        canvas.restoreToCount(save)
    }

    private fun drawPlate(
        canvas: Canvas,
        rect: RectF,
        s: Float,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        isDark: Boolean,
        accent: Int,
        accent2: Int,
        accent3: Int,
        sc: Scratch
    ) {
        val p = fillPaint(sc.fill)
        val (top, bottom) = when (style) {
            GlassIconStyle.CLEAR_CRYSTAL -> Color.rgb(96, 176, 255) to Color.rgb(36, 74, 190)
            GlassIconStyle.FROSTED -> Color.rgb(248, 251, 255) to Color.rgb(196, 214, 240)
            GlassIconStyle.DARK_CRYSTAL -> Color.rgb(38, 42, 58) to Color.rgb(8, 10, 18)
            GlassIconStyle.TINTED -> blend(brand?.primary ?: accent, Color.WHITE, 0.18f) to blend(brand?.secondary ?: accent2, Color.BLACK, 0.28f)
            GlassIconStyle.OUTLINE -> if (isDark) Color.rgb(24, 30, 48) to Color.rgb(8, 12, 24) else Color.rgb(250, 252, 255) to Color.rgb(208, 224, 248)
            GlassIconStyle.NEON_GLOW -> Color.rgb(22, 16, 42) to Color.rgb(4, 4, 12)
            GlassIconStyle.COLOURED_GLASS -> blend(brand?.primary ?: 0xFF3E7BFA.toInt(), Color.WHITE, 0.20f) to blend(brand?.secondary ?: 0xFF7B3FF2.toInt(), Color.BLACK, 0.24f)
        }
        p.shader = linear(0, rect.left, rect.top, rect.right, rect.bottom, top, bottom)
        IosCornerPath.draw(canvas, rect, s * SQUIRCLE_RADIUS_RATIO, p)
        val glow = when (style) {
            GlassIconStyle.NEON_GLOW -> brand?.primary ?: 0xFF7CE7FF.toInt()
            GlassIconStyle.DARK_CRYSTAL -> brand?.primary ?: accent
            GlassIconStyle.TINTED, GlassIconStyle.COLOURED_GLASS -> brand?.accent ?: accent3
            else -> accent3
        }
        p.shader = radial(
            1, rect.left + s * 0.22f, rect.top + s * 0.16f, s * 0.9f,
            withAlpha(glow, if (style == GlassIconStyle.FROSTED) 60 else 110),
            withAlpha(glow, 24),
            withAlpha(glow, 0)
        )
        IosCornerPath.draw(canvas, rect, s * SQUIRCLE_RADIUS_RATIO, p)
        p.shader = null
    }

    /** Places the real installed artwork as an opaque part of the style design. */
    private fun drawArtworkPlate(
        canvas: Canvas,
        rect: RectF,
        s: Float,
        artwork: Bitmap,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        isDark: Boolean,
        sc: Scratch
    ) {
        val bw = artwork.width
        val bh = artwork.height
        if (bw <= 0 || bh <= 0) return
        val src = sc.src
        val side = min(bw, bh)
        val sx = (bw - side) / 2
        val sy = (bh - side) / 2
        src.set(sx, sy, sx + side, sy + side)

        val framed = style == GlassIconStyle.DARK_CRYSTAL || style == GlassIconStyle.TINTED ||
            style == GlassIconStyle.OUTLINE || style == GlassIconStyle.FROSTED || style == GlassIconStyle.NEON_GLOW
        val p = fillPaint(sc.fill)
        p.isFilterBitmap = true
        if (!framed) {
            // Full-bleed artwork: the art fills the squircle edge to edge.
            canvas.drawBitmap(artwork, src, rect, p)
            p.isFilterBitmap = false
            return
        }
        val fraction = when (style) {
            GlassIconStyle.DARK_CRYSTAL -> 0.80f
            GlassIconStyle.TINTED -> 0.80f
            GlassIconStyle.OUTLINE -> 0.68f
            GlassIconStyle.FROSTED -> 0.86f
            else -> 0.82f
        }
        val sideS = s * fraction
        val tile = sc.tile
        tile.set(
            rect.centerX() - sideS / 2f,
            rect.centerY() - sideS / 2f,
            rect.centerX() + sideS / 2f,
            rect.centerY() + sideS / 2f
        )
        val tr = sideS * 0.225f
        // Contact shadow under the framed app tile.
        p.color = Color.argb(110, 0, 0, 0)
        p.maskFilter = blur(s * 0.024f)
        val sh = sc.tmp
        sh.set(tile.left, tile.top + s * 0.022f, tile.right, tile.bottom + s * 0.032f)
        IosCornerPath.draw(canvas, sh, tr, p)
        p.maskFilter = null
        fillPaint(p)
        p.isFilterBitmap = true
        val save = canvas.save()
        IosCornerPath.clip(canvas, tile, tr)
        canvas.drawBitmap(artwork, src, tile, p)
        canvas.restoreToCount(save)
        p.isFilterBitmap = false

        val line = strokePaint(sc.line)
        when (style) {
            GlassIconStyle.OUTLINE -> {
                line.color = if (isDark) Color.WHITE else Color.rgb(30, 48, 92)
                line.strokeWidth = s * 0.046f
                IosCornerPath.draw(canvas, tile, tr, line)
            }
            GlassIconStyle.FROSTED -> {
                line.color = withAlpha(Color.WHITE, 235)
                line.strokeWidth = s * 0.030f
                IosCornerPath.draw(canvas, tile, tr, line)
            }
            GlassIconStyle.DARK_CRYSTAL -> {
                line.color = Color.argb(150, 0, 0, 0)
                line.strokeWidth = s * 0.018f
                IosCornerPath.draw(canvas, tile, tr, line)
            }
            GlassIconStyle.TINTED -> {
                val a = brand?.primary ?: 0xFF4C7BE8.toInt()
                line.color = withAlpha(blend(a, Color.WHITE, 0.45f), 235)
                line.strokeWidth = s * 0.024f
                IosCornerPath.draw(canvas, tile, tr, line)
            }
            GlassIconStyle.NEON_GLOW -> {
                val neon = brand?.primary ?: 0xFF7CE7FF.toInt()
                line.color = withAlpha(neon, 235)
                line.strokeWidth = s * 0.034f
                line.maskFilter = blur(s * 0.028f)
                IosCornerPath.draw(canvas, tile, tr, line)
                line.maskFilter = null
                line.color = withAlpha(blend(neon, Color.WHITE, 0.45f), 250)
                line.strokeWidth = s * 0.018f
                IosCornerPath.draw(canvas, tile, tr, line)
            }
            else -> Unit
        }
    }

    private fun drawStylePolish(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        s: Float,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        isDark: Boolean,
        accent: Int,
        accent2: Int,
        accent3: Int,
        sc: Scratch
    ) {
        val p = fillPaint(sc.fill)
        val rim = strokePaint(sc.line)
        when (style) {
            GlassIconStyle.CLEAR_CRYSTAL -> {
                // Crisp top gloss and bright edge: real finished glossy icon.
                p.shader = linear(
                    0, rect.left, rect.top, rect.left, rect.top + s * 0.46f,
                    withAlpha(Color.WHITE, 78), withAlpha(Color.WHITE, 0)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
                rim.strokeWidth = s * 0.026f
                rim.shader = linear(
                    0, rect.left, rect.top, rect.right, rect.bottom,
                    withAlpha(Color.WHITE, 235), withAlpha(0xFF9CC8FF.toInt(), 180), withAlpha(0xFF2858D8.toInt(), 180)
                )
                val i = s * 0.014f
                val r = sc.tmp
                r.set(rect.left + i, rect.top + i, rect.right - i, rect.bottom - i)
                IosCornerPath.draw(canvas, r, (radius - i).coerceAtLeast(2f), rim)
            }
            GlassIconStyle.FROSTED -> {
                rim.color = withAlpha(Color.WHITE, 245)
                rim.strokeWidth = s * 0.028f
                val i = s * 0.014f
                val r = sc.tmp
                r.set(rect.left + i, rect.top + i, rect.right - i, rect.bottom - i)
                IosCornerPath.draw(canvas, r, (radius - i).coerceAtLeast(2f), rim)
                p.shader = linear(
                    0, rect.left, rect.top, rect.left, rect.top + s * 0.34f,
                    withAlpha(Color.WHITE, 62), withAlpha(Color.WHITE, 0)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
            }
            GlassIconStyle.DARK_CRYSTAL -> {
                p.shader = linear(
                    0, rect.left, rect.top, rect.left, rect.top + s * 0.38f,
                    withAlpha(Color.WHITE, 42), withAlpha(Color.WHITE, 0)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
                rim.shader = linear(
                    0, rect.left, rect.top, rect.right, rect.bottom,
                    withAlpha(Color.WHITE, 150), withAlpha(Color.WHITE, 34), withAlpha(accent, 120)
                )
                rim.strokeWidth = s * 0.026f
                val i = s * 0.013f
                val r = sc.tmp
                r.set(rect.left + i, rect.top + i, rect.right - i, rect.bottom - i)
                IosCornerPath.draw(canvas, r, (radius - i).coerceAtLeast(2f), rim)
            }
            GlassIconStyle.TINTED -> {
                rim.shader = linear(
                    0, rect.left, rect.top, rect.right, rect.bottom,
                    withAlpha(blend(accent, Color.WHITE, 0.4f), 240),
                    withAlpha(brand?.accent ?: accent3, 220)
                )
                rim.strokeWidth = s * 0.028f
                val i = s * 0.014f
                val r = sc.tmp
                r.set(rect.left + i, rect.top + i, rect.right - i, rect.bottom - i)
                IosCornerPath.draw(canvas, r, (radius - i).coerceAtLeast(2f), rim)
            }
            GlassIconStyle.OUTLINE -> {
                rim.color = if (isDark) withAlpha(Color.WHITE, 235) else Color.rgb(28, 46, 92)
                rim.strokeWidth = s * 0.046f
                val i = s * 0.050f
                val r = sc.tmp
                r.set(rect.left + i, rect.top + i, rect.right - i, rect.bottom - i)
                IosCornerPath.draw(canvas, r, (radius - i).coerceAtLeast(2f), rim)
                rim.color = withAlpha(Color.WHITE, 80)
                rim.strokeWidth = s * 0.012f
                val i2 = s * 0.086f
                r.set(rect.left + i2, rect.top + i2, rect.right - i2, rect.bottom - i2)
                IosCornerPath.draw(canvas, r, (radius - i2).coerceAtLeast(2f), rim)
            }
            GlassIconStyle.NEON_GLOW -> {
                val neon = brand?.primary ?: 0xFF7CE7FF.toInt()
                val neon2 = brand?.accent ?: accent3
                rim.color = withAlpha(neon, 230)
                rim.strokeWidth = s * 0.040f
                rim.maskFilter = blur(s * 0.042f)
                IosCornerPath.draw(canvas, rect, radius, rim)
                rim.maskFilter = null
                rim.color = withAlpha(blend(neon, Color.WHITE, 0.5f), 250)
                rim.strokeWidth = s * 0.024f
                val i = s * 0.016f
                val r = sc.tmp
                r.set(rect.left + i, rect.top + i, rect.right - i, rect.bottom - i)
                IosCornerPath.draw(canvas, r, (radius - i).coerceAtLeast(2f), rim)
                rim.color = withAlpha(neon2, 170)
                rim.strokeWidth = s * 0.010f
                val i2 = s * 0.066f
                r.set(rect.left + i2, rect.top + i2, rect.right - i2, rect.bottom - i2)
                IosCornerPath.draw(canvas, r, (radius - i2).coerceAtLeast(2f), rim)
                p.shader = radial(
                    1, rect.left + s * 0.20f, rect.top + s * 0.12f, s * 0.62f,
                    withAlpha(neon, 74), withAlpha(neon, 20), withAlpha(neon, 0)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
            }
            GlassIconStyle.COLOURED_GLASS -> {
                val save = canvas.save()
                canvas.rotate(-32f, rect.centerX(), rect.centerY())
                fillPaint(p)
                p.color = withAlpha(Color.WHITE, 66)
                canvas.drawRect(rect.centerX() - s * 0.44f, rect.top - s, rect.centerX() - s * 0.20f, rect.bottom + s, p)
                p.color = withAlpha(Color.WHITE, 34)
                canvas.drawRect(rect.centerX() + s * 0.02f, rect.top - s, rect.centerX() + s * 0.10f, rect.bottom + s, p)
                canvas.restoreToCount(save)
                rim.color = withAlpha(Color.WHITE, 220)
                rim.strokeWidth = s * 0.024f
                val i = s * 0.014f
                val r = sc.tmp
                r.set(rect.left + i, rect.top + i, rect.right - i, rect.bottom - i)
                IosCornerPath.draw(canvas, r, (radius - i).coerceAtLeast(2f), rim)
            }
        }
        rim.shader = null
        p.shader = null
    }

    // ------------------------------------------------------------------------------------
    // Shadow and glass frame
    // ------------------------------------------------------------------------------------

    private fun drawSoftShadow(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        s: Float,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        accent: Int,
        sc: Scratch
    ) {
        val p = fillPaint(sc.fill)
        p.color = Color.argb(if (style == GlassIconStyle.OUTLINE) 44 else 92, 0, 0, 0)
        p.maskFilter = blur(s * 0.048f)
        sc.tmp.set(rect.left, rect.top + s * 0.042f, rect.right, rect.bottom + s * 0.050f)
        IosCornerPath.draw(canvas, sc.tmp, radius, p)
        p.maskFilter = null
        if (style == GlassIconStyle.NEON_GLOW) {
            strokePaint(p)
            p.color = withAlpha(brand?.primary ?: accent, 195)
            p.strokeWidth = s * 0.052f
            p.maskFilter = blur(s * 0.075f)
            IosCornerPath.draw(canvas, rect, radius, p)
            p.maskFilter = null
        }
    }

    private fun drawBody(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        s: Float,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        isDark: Boolean,
        accent: Int,
        accent2: Int,
        accent3: Int,
        sc: Scratch
    ) {
        val dark = isDark
        val topRgb: Int
        val bottomRgb: Int
        val bodyAlpha: Int
        when (style) {
            GlassIconStyle.CLEAR_CRYSTAL -> {
                val t = if (dark) Color.rgb(46, 64, 104) else Color.rgb(228, 241, 255)
                val b = if (dark) Color.rgb(12, 20, 42) else Color.rgb(140, 180, 238)
                topRgb = if (brand != null) blend(t, brand.primary, if (dark) 0.42f else 0.30f) else t
                bottomRgb = if (brand != null) blend(b, brand.secondary, if (dark) 0.42f else 0.30f) else b
                bodyAlpha = if (dark) 236 else 240
            }
            GlassIconStyle.FROSTED -> {
                val t = if (dark) Color.rgb(74, 88, 120) else Color.rgb(250, 252, 255)
                val b = if (dark) Color.rgb(34, 42, 66) else Color.rgb(200, 218, 244)
                topRgb = if (brand != null) blend(t, brand.primary, if (dark) 0.28f else 0.20f) else t
                bottomRgb = if (brand != null) blend(b, brand.secondary, if (dark) 0.28f else 0.20f) else b
                bodyAlpha = if (dark) 246 else 248
            }
            GlassIconStyle.DARK_CRYSTAL -> {
                val t = if (dark) Color.rgb(40, 46, 62) else Color.rgb(66, 74, 96)
                val b = if (dark) Color.rgb(6, 8, 14) else Color.rgb(18, 22, 34)
                topRgb = if (brand != null) blend(t, brand.primary, 0.24f) else t
                bottomRgb = if (brand != null) blend(b, brand.secondary, 0.20f) else b
                bodyAlpha = 250
            }
            GlassIconStyle.TINTED -> {
                val a = brand?.primary ?: accent
                val b = brand?.secondary ?: accent2
                topRgb = blend(a, Color.WHITE, 0.24f)
                bottomRgb = blend(b, Color.BLACK, 0.30f)
                bodyAlpha = 246
            }
            GlassIconStyle.OUTLINE -> {
                topRgb = if (dark) Color.rgb(128, 158, 220) else Color.rgb(236, 244, 255)
                bottomRgb = if (dark) Color.rgb(54, 74, 122) else Color.rgb(176, 204, 244)
                bodyAlpha = if (dark) 120 else 190
            }
            GlassIconStyle.NEON_GLOW -> {
                topRgb = blend(Color.rgb(18, 14, 34), brand?.primary ?: accent, 0.16f)
                bottomRgb = Color.rgb(4, 4, 12)
                bodyAlpha = 252
            }
            GlassIconStyle.COLOURED_GLASS -> {
                val a = brand?.primary ?: accent
                val b = brand?.secondary ?: accent2
                topRgb = blend(a, Color.WHITE, 0.24f)
                bottomRgb = blend(b, Color.BLACK, 0.30f)
                bodyAlpha = 252
            }
        }

        val p = fillPaint(sc.fill)
        p.shader = linear(
            0, rect.left, rect.top, rect.right, rect.bottom,
            withAlpha(topRgb, bodyAlpha), withAlpha(bottomRgb, bodyAlpha)
        )
        IosCornerPath.draw(canvas, rect, radius, p)

        // Palette / brand glows in opposite corners.
        val glowColor = when (style) {
            GlassIconStyle.NEON_GLOW -> brand?.primary ?: accent
            GlassIconStyle.COLOURED_GLASS -> brand?.accent ?: accent3
            GlassIconStyle.DARK_CRYSTAL -> brand?.primary ?: accent
            else -> accent3
        }
        val glowAlpha = when (style) {
            GlassIconStyle.NEON_GLOW -> 150
            GlassIconStyle.COLOURED_GLASS -> 120
            GlassIconStyle.TINTED -> 92
            GlassIconStyle.FROSTED -> 86
            GlassIconStyle.DARK_CRYSTAL -> 58
            GlassIconStyle.OUTLINE -> 70
            else -> 84
        }
        p.shader = radial(
            1, rect.left + s * 0.24f, rect.top + s * 0.18f, s * 0.92f,
            withAlpha(glowColor, glowAlpha),
            withAlpha(glowColor, (glowAlpha * 0.36f).toInt()),
            withAlpha(glowColor, 0)
        )
        IosCornerPath.draw(canvas, rect, radius, p)

        val secondGlow = brand?.primary ?: accent2
        p.shader = radial(
            1, rect.right - s * 0.16f, rect.bottom - s * 0.12f, s * 0.82f,
            withAlpha(secondGlow, (glowAlpha * 0.68f).toInt()),
            withAlpha(secondGlow, (glowAlpha * 0.24f).toInt()),
            withAlpha(secondGlow, 0)
        )
        IosCornerPath.draw(canvas, rect, radius, p)

        when (style) {
            GlassIconStyle.CLEAR_CRYSTAL -> {
                p.shader = linear(
                    4, rect.left, rect.top, rect.right, rect.bottom,
                    withAlpha(accent, if (dark) 44 else 34),
                    withAlpha(accent3, if (dark) 52 else 38),
                    withAlpha(accent2, if (dark) 40 else 30)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
            }
            GlassIconStyle.FROSTED -> {
                p.shader = linear(
                    0, rect.left, rect.top, rect.left, rect.bottom,
                    withAlpha(Color.WHITE, if (dark) 70 else 108),
                    withAlpha(Color.WHITE, if (dark) 26 else 48)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
            }
            GlassIconStyle.DARK_CRYSTAL -> {
                p.shader = linear(
                    0, rect.left, rect.top, rect.right, rect.bottom,
                    withAlpha(Color.rgb(120, 146, 198), 26),
                    withAlpha(Color.rgb(0, 0, 8), 92)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
            }
            GlassIconStyle.OUTLINE -> {
                p.shader = linear(
                    0, rect.left, rect.top, rect.left, rect.bottom,
                    withAlpha(Color.WHITE, if (dark) 46 else 86),
                    withAlpha(Color.WHITE, if (dark) 10 else 30)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
            }
            else -> Unit
        }
        p.shader = null
    }

    // ------------------------------------------------------------------------------------
    // Inner app tile
    // ------------------------------------------------------------------------------------

    private fun drawTile(
        canvas: Canvas,
        rect: RectF,
        s: Float,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        artwork: Bitmap?,
        isDark: Boolean,
        accent: Int,
        accent2: Int,
        accent3: Int,
        sc: Scratch
    ) {
        val pad = s * 0.088f
        val tile = sc.tile
        tile.set(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - pad)
        val t = min(tile.width(), tile.height())
        val tr = t * 0.215f

        // Soft contact shadow under the tile.
        val p = fillPaint(sc.fill)
        p.color = Color.argb(if (isDark) 96 else 64, 0, 0, 0)
        p.maskFilter = blur(s * 0.028f)
        sc.tmp.set(tile.left, tile.top + s * 0.014f, tile.right, tile.bottom + s * 0.018f)
        IosCornerPath.draw(canvas, sc.tmp, tr, p)
        p.maskFilter = null

        val save = canvas.save()
        IosCornerPath.clip(canvas, tile, tr)
        if (artwork != null && !artwork.isRecycled) {
            drawArtwork(canvas, tile, t, artwork, style, brand, isDark, accent, accent2, accent3, sc)
        } else if (brand != null) {
            drawBrandTile(canvas, tile, t, brand, style, isDark, sc)
        } else {
            drawGenericTile(canvas, tile, t, isDark, sc)
        }
        canvas.restoreToCount(save)

        // Neon glow around the tile, then the crisp tile rim.
        val rim = strokePaint(sc.line)
        if (style == GlassIconStyle.NEON_GLOW) {
            rim.color = withAlpha(brand?.primary ?: accent, 200)
            rim.strokeWidth = s * 0.034f
            rim.maskFilter = blur(s * 0.030f)
            IosCornerPath.draw(canvas, tile, tr, rim)
            rim.maskFilter = null
        }
        rim.strokeWidth = when (style) {
            GlassIconStyle.OUTLINE -> s * 0.030f
            GlassIconStyle.NEON_GLOW -> s * 0.017f
            else -> s * 0.016f
        }
        val rimA = brand?.primary ?: accent
        val rimB = brand?.accent ?: accent3
        when (style) {
            GlassIconStyle.OUTLINE -> {
                rim.shader = null
                rim.color = withAlpha(Color.WHITE, if (isDark) 236 else 244)
            }
            GlassIconStyle.NEON_GLOW -> {
                rim.shader = null
                rim.color = withAlpha(blend(rimA, Color.WHITE, 0.45f), 248)
            }
            else -> {
                rim.shader = linear(
                    0, tile.left, tile.top, tile.right, tile.bottom,
                    withAlpha(blend(rimA, Color.WHITE, 0.55f), 225),
                    withAlpha(rimB, 205)
                )
            }
        }
        IosCornerPath.draw(canvas, tile, tr, rim)
        rim.shader = null
    }

    private fun drawArtwork(
        canvas: Canvas,
        tile: RectF,
        t: Float,
        artwork: Bitmap,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        isDark: Boolean,
        accent: Int,
        accent2: Int,
        accent3: Int,
        sc: Scratch
    ) {
        val bw = artwork.width
        val bh = artwork.height
        if (bw <= 0 || bh <= 0) return
        val p = fillPaint(sc.fill)
        p.isFilterBitmap = true
        p.alpha = when (style) {
            GlassIconStyle.CLEAR_CRYSTAL -> 255
            GlassIconStyle.FROSTED -> 230
            GlassIconStyle.DARK_CRYSTAL -> 240
            GlassIconStyle.TINTED -> 248
            GlassIconStyle.OUTLINE -> 255
            GlassIconStyle.NEON_GLOW -> 246
            GlassIconStyle.COLOURED_GLASS -> 252
        }
        if (bw == bh) {
            canvas.drawBitmap(artwork, null, tile, p)
        } else {
            val side = min(bw, bh)
            val sx = (bw - side) / 2
            val sy = (bh - side) / 2
            sc.src.set(sx, sy, sx + side, sy + side)
            canvas.drawBitmap(artwork, sc.src, tile, p)
        }
        p.alpha = 255
        p.isFilterBitmap = false

        val over = fillPaint(sc.fill)
        when (style) {
            GlassIconStyle.FROSTED -> {
                over.shader = linear(
                    0, tile.left, tile.top, tile.left, tile.bottom,
                    withAlpha(Color.WHITE, if (isDark) 96 else 110),
                    withAlpha(Color.WHITE, 36)
                )
                canvas.drawRect(tile, over)
                over.shader = radial(
                    1, tile.left + t * 0.24f, tile.top + t * 0.18f, t * 0.85f,
                    withAlpha(Color.WHITE, 88), withAlpha(Color.WHITE, 30), withAlpha(Color.WHITE, 0)
                )
                canvas.drawRect(tile, over)
            }
            GlassIconStyle.DARK_CRYSTAL -> {
                over.shader = linear(
                    0, tile.left, tile.top, tile.left, tile.bottom,
                    withAlpha(Color.BLACK, 22), withAlpha(Color.BLACK, 84)
                )
                canvas.drawRect(tile, over)
            }
            GlassIconStyle.TINTED -> {
                val a = brand?.primary ?: accent
                val b = brand?.secondary ?: accent2
                over.shader = linear(
                    0, tile.left, tile.top, tile.right, tile.bottom,
                    withAlpha(a, 44), withAlpha(b, 74)
                )
                canvas.drawRect(tile, over)
                over.shader = linear(
                    0, tile.left, tile.top, tile.left, tile.top + t * 0.5f,
                    withAlpha(Color.WHITE, 42), withAlpha(Color.WHITE, 0)
                )
                canvas.drawRect(tile, over)
            }
            GlassIconStyle.NEON_GLOW -> {
                over.shader = linear(
                    0, tile.left, tile.top, tile.left, tile.bottom,
                    withAlpha(Color.BLACK, 26), withAlpha(Color.BLACK, 58)
                )
                canvas.drawRect(tile, over)
                val nc = brand?.primary ?: accent
                over.shader = radial(
                    1, tile.centerX(), tile.bottom, t * 0.9f,
                    withAlpha(nc, 74), withAlpha(nc, 24), withAlpha(nc, 0)
                )
                canvas.drawRect(tile, over)
            }
            GlassIconStyle.COLOURED_GLASS -> {
                val a = brand?.primary ?: accent
                val b = brand?.secondary ?: accent2
                over.shader = linear(
                    0, tile.left, tile.top, tile.right, tile.bottom,
                    withAlpha(a, 32), withAlpha(b, 58)
                )
                canvas.drawRect(tile, over)
            }
            GlassIconStyle.OUTLINE -> {
                over.shader = linear(
                    0, tile.left, tile.top, tile.left, tile.top + t * 0.42f,
                    withAlpha(Color.WHITE, 26), withAlpha(Color.WHITE, 0)
                )
                canvas.drawRect(tile, over)
            }
            GlassIconStyle.CLEAR_CRYSTAL -> {
                over.shader = linear(
                    0, tile.left, tile.top, tile.left, tile.top + t * 0.46f,
                    withAlpha(Color.WHITE, 22), withAlpha(Color.WHITE, 0)
                )
                canvas.drawRect(tile, over)
            }
        }
        over.shader = null
        if (brand != null && style != GlassIconStyle.OUTLINE && style != GlassIconStyle.NEON_GLOW && style != GlassIconStyle.TINTED && style != GlassIconStyle.COLOURED_GLASS) {
            // Brand lens light inside the tile for special apps using their installed artwork.
            fillPaint(over)
            over.shader = radial(
                1, tile.left + t * 0.18f, tile.top + t * 0.14f, t * 0.72f,
                withAlpha(brand.accent, 74), withAlpha(brand.accent, 24), withAlpha(brand.accent, 0)
            )
            canvas.drawRect(tile, over)
            over.shader = null
        }
    }

    // ------------------------------------------------------------------------------------
    // Generic glass tile
    // ------------------------------------------------------------------------------------

    private fun drawGenericTile(
        canvas: Canvas,
        tile: RectF,
        t: Float,
        isDark: Boolean,
        sc: Scratch,
        style: GlassIconStyle? = null
    ) {
        val p = fillPaint(sc.fill)
        val top: Int
        val bottom: Int
        when (style) {
            GlassIconStyle.DARK_CRYSTAL -> { top = 0xFF3A4054.toInt(); bottom = 0xFF0A0C14.toInt() }
            GlassIconStyle.OUTLINE -> { top = if (isDark) 0xFF26304C.toInt() else 0xFFF4F8FF.toInt(); bottom = if (isDark) 0xFF0C1222.toInt() else 0xFFC8DAF6.toInt() }
            GlassIconStyle.NEON_GLOW -> { top = 0xFF241A44.toInt(); bottom = 0xFF060612.toInt() }
            GlassIconStyle.FROSTED -> { top = 0xFFF8FBFF.toInt(); bottom = 0xFFC4D6F0.toInt() }
            GlassIconStyle.TINTED -> { top = if (isDark) 0xFF6D5BFF.toInt() else 0xFF8B5CF6.toInt(); bottom = if (isDark) 0xFF1C1A58.toInt() else 0xFF3B2AA8.toInt() }
            GlassIconStyle.COLOURED_GLASS -> { top = 0xFF4C8DFF.toInt(); bottom = 0xFF7A3BF0.toInt() }
            else -> { top = if (isDark) 0xFF4C7BE8.toInt() else 0xFF6EA8FF.toInt(); bottom = if (isDark) 0xFF111A3C.toInt() else 0xFF2450C8.toInt() }
        }
        p.shader = linear(0, tile.left, tile.top, tile.right, tile.bottom, top, bottom)
        canvas.drawRect(tile, p)
        p.shader = radial(
            1, tile.left + t * 0.26f, tile.top + t * 0.20f, t * 0.86f,
            withAlpha(Color.WHITE, if (isDark) 112 else 164),
            withAlpha(Color.WHITE, 38),
            withAlpha(Color.WHITE, 0)
        )
        canvas.drawRect(tile, p)

        val cx = tile.centerX()
        val cy = tile.centerY()
        val line = strokePaint(sc.line)
        line.color = withAlpha(Color.WHITE, 155)
        line.strokeWidth = t * 0.032f
        canvas.drawCircle(cx, cy, t * 0.285f, line)

        fillPaint(p)
        p.color = withAlpha(Color.WHITE, 246)
        val path = sc.path
        val sr = t * 0.225f
        val k = sr * 0.22f
        path.reset()
        path.moveTo(cx, cy - sr)
        path.quadTo(cx + k, cy - k, cx + sr, cy)
        path.quadTo(cx + k, cy + k, cx, cy + sr)
        path.quadTo(cx - k, cy + k, cx - sr, cy)
        path.quadTo(cx - k, cy - k, cx, cy - sr)
        path.close()
        canvas.drawPath(path, p)

        p.color = withAlpha(Color.WHITE, 215)
        canvas.drawCircle(tile.right - t * 0.20f, tile.top + t * 0.20f, t * 0.042f, p)
    }

    // ------------------------------------------------------------------------------------
    // Hand-made special brand emblems
    // ------------------------------------------------------------------------------------

    private fun drawBrandTile(
        canvas: Canvas,
        tile: RectF,
        t: Float,
        brand: BrandRecipe,
        style: GlassIconStyle,
        isDark: Boolean,
        sc: Scratch
    ) {
        when (brand.motif) {
            Motif.BUBBLE -> drawWhatsappTile(canvas, tile, t, sc)
            Motif.CAMERA -> drawInstagramTile(canvas, tile, t, sc)
            Motif.CHROME -> drawChromeTile(canvas, tile, t, sc)
            Motif.SPOTIFY -> drawSpotifyTile(canvas, tile, t, sc)
            Motif.PLAY -> drawYoutubeTile(canvas, tile, t, sc)
            Motif.ENVELOPE -> drawGmailTile(canvas, tile, t, sc)
            Motif.PIN -> drawMapsTile(canvas, tile, t, sc)
            Motif.PLANE -> drawTelegramTile(canvas, tile, t, sc)
            Motif.XMARK -> drawXTile(canvas, tile, t, sc)
            Motif.FACEBOOK -> drawFacebookTile(canvas, tile, t, sc)
            Motif.GHOST -> drawSnapchatTile(canvas, tile, t, sc)
            Motif.SLIT -> drawNetflixTile(canvas, tile, t, sc)
            Motif.SPARKLE -> drawGenericTile(canvas, tile, t, isDark, sc, style)
        }
    }

    private fun fillBrandBg(canvas: Canvas, tile: RectF, sc: Scratch, c0: Int, c1: Int, vertical: Boolean = false) {
        val p = fillPaint(sc.fill)
        p.shader = if (vertical) {
            linear(0, tile.left, tile.top, tile.left, tile.bottom, c0, c1)
        } else {
            linear(0, tile.left, tile.top, tile.right, tile.bottom, c0, c1)
        }
        canvas.drawRect(tile, p)
        p.shader = null
    }

    private fun brandTopLight(canvas: Canvas, tile: RectF, t: Float, alpha: Int, sc: Scratch) {
        val p = fillPaint(sc.fill)
        p.shader = radial(
            1, tile.left + t * 0.22f, tile.top + t * 0.16f, t * 0.85f,
            withAlpha(Color.WHITE, alpha), withAlpha(Color.WHITE, (alpha * 0.32f).toInt()), withAlpha(Color.WHITE, 0)
        )
        canvas.drawRect(tile, p)
        p.shader = null
    }

    private fun drawWhatsappTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFF2EE07A.toInt(), 0xFF0E8A6B.toInt())
        brandTopLight(canvas, tile, t, 76, sc)
        val cx = tile.centerX()
        val cy = tile.centerY()
        val r = t * 0.30f
        val bcy = cy - t * 0.03f
        val p = fillPaint(sc.fill)
        p.color = Color.WHITE
        canvas.drawCircle(cx, bcy, r, p)
        val path = sc.path
        path.reset()
        path.moveTo(cx - r * 0.62f, bcy + r * 0.42f)
        path.lineTo(cx - r * 1.12f, bcy + r * 0.94f)
        path.lineTo(cx - r * 0.22f, bcy + r * 0.84f)
        path.close()
        canvas.drawPath(path, p)

        val line = strokePaint(sc.line)
        line.color = 0xFF0E8A6B.toInt()
        line.strokeWidth = r * 0.22f
        sc.tmp.set(cx - r * 0.52f, bcy - r * 0.54f, cx + r * 0.32f, bcy + r * 0.30f)
        canvas.drawArc(sc.tmp, 118f, 148f, false, line)
    }

    private fun drawInstagramTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        val p = fillPaint(sc.fill)
        p.shader = linear(
            3, tile.left, tile.top, tile.right, tile.bottom,
            0xFFFEDA75.toInt(), 0xFFFA7E1E.toInt(), 0xFFD62976.toInt(), 0xFF962FBF.toInt(), 0xFF4F5BD5.toInt()
        )
        canvas.drawRect(tile, p)
        p.shader = linear(
            4, tile.left, tile.top, tile.right, tile.bottom,
            withAlpha(0xFFFFE08A.toInt(), 130), withAlpha(0xFFD62976.toInt(), 30), withAlpha(0xFF4F5BD5.toInt(), 0)
        )
        canvas.drawRect(tile, p)
        p.shader = null

        val cx = tile.centerX()
        val cy = tile.centerY()
        val line = strokePaint(sc.line)
        line.color = Color.WHITE
        line.strokeWidth = t * 0.052f
        sc.tmp.set(cx - t * 0.28f, cy - t * 0.28f, cx + t * 0.28f, cy + t * 0.28f)
        canvas.drawRoundRect(sc.tmp, t * 0.17f, t * 0.17f, line)
        line.strokeWidth = t * 0.050f
        canvas.drawCircle(cx, cy, t * 0.145f, line)
        fillPaint(p)
        p.color = Color.WHITE
        canvas.drawCircle(cx + t * 0.195f, cy - t * 0.195f, t * 0.038f, p)
    }

    private fun drawChromeTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFFFCFDFF.toInt(), 0xFFE2E8F1.toInt(), vertical = true)
        brandTopLight(canvas, tile, t, 90, sc)
        val cx = tile.centerX()
        val cy = tile.centerY()
        val R = t * 0.40f
        val line = strokePaint(sc.line)
        line.strokeCap = Paint.Cap.BUTT
        line.strokeWidth = R * 0.60f
        sc.tmp.set(cx - R * 0.70f, cy - R * 0.70f, cx + R * 0.70f, cy + R * 0.70f)
        line.color = 0xFFEA4335.toInt()
        canvas.drawArc(sc.tmp, -152f, 124f, false, line)
        line.color = 0xFFFBBC05.toInt()
        canvas.drawArc(sc.tmp, -28f, 124f, false, line)
        line.color = 0xFF34A853.toInt()
        canvas.drawArc(sc.tmp, 92f, 124f, false, line)
        val p = fillPaint(sc.fill)
        p.color = Color.WHITE
        canvas.drawCircle(cx, cy, R * 0.46f, p)
        p.color = 0xFF4285F4.toInt()
        canvas.drawCircle(cx, cy, R * 0.34f, p)
    }

    private fun drawSpotifyTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFF1FD65F.toInt(), 0xFF0A6B3C.toInt())
        brandTopLight(canvas, tile, t, 70, sc)
        val cx = tile.centerX()
        val cy = tile.centerY()
        val line = strokePaint(sc.line)
        line.strokeCap = Paint.Cap.ROUND
        line.color = 0xF20A1A12.toInt()
        for (i in 0..2) {
            val rr = t * (0.285f - i * 0.070f)
            val cyc = cy + t * (0.015f + i * 0.030f)
            sc.tmp.set(cx - rr, cyc - rr, cx + rr, cyc + rr)
            line.strokeWidth = t * (0.072f - i * 0.006f)
            canvas.drawArc(sc.tmp, 200f, 140f, false, line)
        }
    }

    private fun drawYoutubeTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFFFF2A3E.toInt(), 0xFF9E001C.toInt())
        brandTopLight(canvas, tile, t, 66, sc)
        val cx = tile.centerX()
        val cy = tile.centerY()
        val p = fillPaint(sc.fill)
        p.color = Color.WHITE
        val w = t * 0.66f
        val h = t * 0.46f
        sc.tmp.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
        canvas.drawRoundRect(sc.tmp, h * 0.28f, h * 0.28f, p)
        p.color = 0xFFE50914.toInt()
        val path = sc.path
        path.reset()
        path.moveTo(cx - t * 0.075f, cy - t * 0.125f)
        path.lineTo(cx + t * 0.135f, cy)
        path.lineTo(cx - t * 0.075f, cy + t * 0.125f)
        path.close()
        canvas.drawPath(path, p)
    }

    private fun drawGmailTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFFFFFFFF.toInt(), 0xFFEDF0F3.toInt(), vertical = true)
        brandTopLight(canvas, tile, t, 80, sc)
        val cx = tile.centerX()
        val cy = tile.centerY()
        val w = t * 0.70f
        val h = t * 0.48f
        sc.tmp.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
        val p = fillPaint(sc.fill)
        p.color = 0xFFEA4335.toInt()
        canvas.drawRoundRect(sc.tmp, t * 0.075f, t * 0.075f, p)
        // White V flap plus short side folds read as the Gmail envelope.
        val line = strokePaint(sc.line)
        line.color = Color.WHITE
        line.strokeWidth = t * 0.050f
        line.strokeJoin = Paint.Join.ROUND
        val path = sc.path
        path.reset()
        path.moveTo(sc.tmp.left + t * 0.055f, sc.tmp.top + t * 0.075f)
        path.lineTo(cx, cy + t * 0.035f)
        path.lineTo(sc.tmp.right - t * 0.055f, sc.tmp.top + t * 0.075f)
        canvas.drawPath(path, line)
        line.strokeWidth = t * 0.032f
        line.color = withAlpha(Color.WHITE, 200)
        canvas.drawLine(sc.tmp.left + t * 0.045f, sc.tmp.bottom - t * 0.050f, sc.tmp.left + t * 0.220f, cy + t * 0.060f, line)
        canvas.drawLine(sc.tmp.right - t * 0.045f, sc.tmp.bottom - t * 0.050f, sc.tmp.right - t * 0.220f, cy + t * 0.060f, line)
        line.strokeJoin = Paint.Join.MITER
    }

    private fun drawMapsTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFFEAF4EC.toInt(), 0xFFD2E7F6.toInt())
        val p = fillPaint(sc.fill)
        val path = sc.path
        // Green park field (bottom-left) and yellow block (top-right).
        p.color = 0xAA34A853.toInt()
        path.reset()
        path.moveTo(tile.left, tile.top + t * 0.52f)
        path.lineTo(tile.left + t * 0.42f, tile.top + t * 0.78f)
        path.lineTo(tile.left, tile.bottom)
        path.close()
        canvas.drawPath(path, p)
        p.color = 0x99FBBC05.toInt()
        path.reset()
        path.moveTo(tile.right, tile.top)
        path.lineTo(tile.right, tile.top + t * 0.34f)
        path.lineTo(tile.right - t * 0.26f, tile.top)
        path.close()
        canvas.drawPath(path, p)

        val line = strokePaint(sc.line)
        line.color = withAlpha(Color.WHITE, 235)
        line.strokeWidth = t * 0.035f
        canvas.drawLine(tile.left + t * 0.05f, tile.bottom - t * 0.10f, tile.right - t * 0.05f, tile.top + t * 0.16f, line)
        line.strokeWidth = t * 0.022f
        canvas.drawLine(tile.left + t * 0.08f, tile.top + t * 0.22f, tile.right - t * 0.10f, tile.bottom - t * 0.12f, line)
        line.color = 0xCC4285F4.toInt()
        line.strokeWidth = t * 0.050f
        path.reset()
        path.moveTo(tile.left + t * 0.20f, tile.top - t * 0.02f)
        path.quadTo(tile.left + t * 0.36f, tile.top + t * 0.22f, tile.left + t * 0.16f, tile.top + t * 0.38f)
        path.quadTo(tile.left + t * 0.02f, tile.top + t * 0.50f, tile.left + t * 0.14f, tile.top + t * 0.68f)
        canvas.drawPath(path, line)

        // Red pin with white centre.
        val cx = tile.centerX()
        val cy = tile.centerY()
        val headR = t * 0.165f
        val headCy = cy - t * 0.125f
        fillPaint(p)
        p.color = 0xFFEA4335.toInt()
        path.reset()
        path.addOval(cx - headR, headCy - headR, cx + headR, headCy + headR, Path.Direction.CW)
        path.moveTo(cx - headR * 0.76f, headCy + headR * 0.62f)
        path.quadTo(cx - t * 0.06f, cy + t * 0.15f, cx, cy + t * 0.29f)
        path.quadTo(cx + t * 0.06f, cy + t * 0.15f, cx + headR * 0.76f, headCy + headR * 0.62f)
        path.close()
        canvas.drawPath(path, p)
        p.color = withAlpha(Color.WHITE, 248)
        canvas.drawCircle(cx, headCy, headR * 0.40f, p)
    }

    private fun drawTelegramTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFF3FC1FF.toInt(), 0xFF1479B8.toInt())
        brandTopLight(canvas, tile, t, 78, sc)
        val cx = tile.centerX()
        val cy = tile.centerY()
        val tipX = cx + t * 0.33f
        val tipY = cy - t * 0.27f
        val leftX = cx - t * 0.34f
        val leftY = cy - t * 0.02f
        val foldX = cx - t * 0.10f
        val foldY = cy + t * 0.06f
        val botX = cx - t * 0.02f
        val botY = cy + t * 0.31f
        val p = fillPaint(sc.fill)
        val path = sc.path
        p.color = Color.WHITE
        path.reset()
        path.moveTo(tipX, tipY)
        path.lineTo(leftX, leftY)
        path.lineTo(foldX, foldY)
        path.close()
        canvas.drawPath(path, p)
        p.color = withAlpha(Color.WHITE, 222)
        path.reset()
        path.moveTo(tipX, tipY)
        path.lineTo(foldX, foldY)
        path.lineTo(botX, botY)
        path.close()
        canvas.drawPath(path, p)
    }

    private fun drawXTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFF181B20.toInt(), 0xFF050608.toInt())
        brandTopLight(canvas, tile, t, 40, sc)
        val cx = tile.centerX()
        val cy = tile.centerY()
        val line = strokePaint(sc.line)
        line.strokeCap = Paint.Cap.BUTT
        line.color = Color.WHITE
        line.strokeWidth = t * 0.105f
        canvas.drawLine(cx - t * 0.21f, cy - t * 0.23f, cx + t * 0.21f, cy + t * 0.23f, line)
        canvas.drawLine(cx + t * 0.21f, cy - t * 0.23f, cx - t * 0.21f, cy + t * 0.23f, line)
    }

    private fun drawFacebookTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFF3C97FF.toInt(), 0xFF0B4EA2.toInt())
        brandTopLight(canvas, tile, t, 72, sc)
        val cx = tile.centerX()
        val cy = tile.centerY()
        val p = sc.text
        p.reset()
        p.isAntiAlias = true
        p.color = Color.WHITE
        p.textSize = t * 0.74f
        p.typeface = BOLD_TYPEFACE
        p.textAlign = Paint.Align.CENTER
        canvas.drawText("f", cx + t * 0.015f, cy + t * 0.275f, p)
    }

    private fun drawSnapchatTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFFFFFD00.toInt(), 0xFFF0D000.toInt())
        brandTopLight(canvas, tile, t, 84, sc)
        val cx = tile.centerX()
        val cy = tile.centerY()
        val w = t * 0.20f
        val topCurve = cy - t * 0.56f
        val bottom = cy + t * 0.28f
        val path = sc.path
        path.reset()
        path.moveTo(cx - w, bottom)
        path.lineTo(cx - w, cy - t * 0.10f)
        path.cubicTo(cx - w, topCurve, cx + w, topCurve, cx + w, cy - t * 0.10f)
        path.lineTo(cx + w, bottom)
        path.quadTo(cx + w * 0.72f, bottom - t * 0.09f, cx + w * 0.42f, bottom)
        path.quadTo(cx + w * 0.14f, bottom - t * 0.09f, cx - w * 0.14f, bottom)
        path.quadTo(cx - w * 0.42f, bottom - t * 0.09f, cx - w * 0.70f, bottom)
        path.quadTo(cx - w * 0.90f, bottom - t * 0.03f, cx - w, bottom)
        path.close()
        val p = fillPaint(sc.fill)
        p.color = Color.WHITE
        canvas.drawPath(path, p)
        val line = strokePaint(sc.line)
        line.color = 0xFF262626.toInt()
        line.strokeWidth = t * 0.030f
        canvas.drawPath(path, line)
        fillPaint(p)
        p.color = 0xFF262626.toInt()
        canvas.drawCircle(cx - t * 0.075f, cy - t * 0.075f, t * 0.037f, p)
        canvas.drawCircle(cx + t * 0.075f, cy - t * 0.075f, t * 0.037f, p)
    }

    private fun drawNetflixTile(canvas: Canvas, tile: RectF, t: Float, sc: Scratch) {
        fillBrandBg(canvas, tile, sc, 0xFF1E1E1E.toInt(), 0xFF000000.toInt())
        val cx = tile.centerX()
        val cy = tile.centerY()
        val path = sc.path
        path.reset()
        path.addRect(cx - t * 0.21f, cy - t * 0.25f, cx - t * 0.105f, cy + t * 0.25f, Path.Direction.CW)
        path.addRect(cx + t * 0.105f, cy - t * 0.25f, cx + t * 0.21f, cy + t * 0.25f, Path.Direction.CW)
        path.moveTo(cx - t * 0.21f, cy - t * 0.25f)
        path.lineTo(cx - t * 0.07f, cy - t * 0.25f)
        path.lineTo(cx + t * 0.21f, cy + t * 0.25f)
        path.lineTo(cx + t * 0.07f, cy + t * 0.25f)
        path.close()
        val p = fillPaint(sc.fill)
        p.shader = linear(0, cx, cy - t * 0.25f, cx, cy + t * 0.25f, 0xFFFF1A24.toInt(), 0xFFC4000A.toInt())
        canvas.drawPath(path, p)
        p.shader = null
    }

    // ------------------------------------------------------------------------------------
    // Style material passes
    // ------------------------------------------------------------------------------------

    private fun drawStyleOverlay(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        s: Float,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        isDark: Boolean,
        accent: Int,
        accent2: Int,
        accent3: Int,
        sc: Scratch
    ) {
        val p = fillPaint(sc.fill)
        when (style) {
            GlassIconStyle.FROSTED -> {
                p.shader = linear(
                    0, rect.left, rect.top, rect.left, rect.top + s * 0.62f,
                    withAlpha(Color.WHITE, if (isDark) 60 else 84),
                    withAlpha(Color.WHITE, 0)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
            }
            GlassIconStyle.DARK_CRYSTAL -> {
                p.shader = linear(
                    0, rect.left, rect.top, rect.left, rect.bottom,
                    withAlpha(Color.BLACK, if (isDark) 26 else 14),
                    withAlpha(Color.BLACK, 70)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
            }
            GlassIconStyle.TINTED -> {
                val a = brand?.primary ?: accent
                val b = brand?.secondary ?: accent2
                p.shader = linear(
                    0, rect.left, rect.top, rect.left, rect.bottom,
                    withAlpha(a, 36), withAlpha(b, 68)
                )
                IosCornerPath.draw(canvas, rect, radius, p)
            }
            else -> Unit
        }
        p.shader = null
    }

    private fun drawSheen(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        s: Float,
        style: GlassIconStyle,
        isDark: Boolean,
        accent: Int,
        accent2: Int,
        accent3: Int,
        brand: BrandRecipe?,
        sc: Scratch
    ) {
        val p = fillPaint(sc.fill)
        val strength = when (style) {
            GlassIconStyle.COLOURED_GLASS -> 118
            GlassIconStyle.CLEAR_CRYSTAL -> 128
            GlassIconStyle.FROSTED -> 104
            GlassIconStyle.DARK_CRYSTAL -> 66
            GlassIconStyle.TINTED -> 76
            GlassIconStyle.OUTLINE -> 60
            GlassIconStyle.NEON_GLOW -> 58
        }
        p.shader = linear(
            0, rect.left, rect.top, rect.left, rect.top + s * 0.50f,
            withAlpha(Color.WHITE, strength), withAlpha(Color.WHITE, 0)
        )
        IosCornerPath.draw(canvas, rect, radius, p)

        val cx = rect.centerX()
        val cy = rect.centerY()
        val save = canvas.save()
        canvas.rotate(-34f, cx, cy)
        if (style == GlassIconStyle.COLOURED_GLASS) {
            fillPaint(p)
            p.color = withAlpha(Color.WHITE, 72)
            canvas.drawRect(cx - s * 0.42f, rect.top - s, cx - s * 0.17f, rect.bottom + s, p)
            p.color = withAlpha(Color.WHITE, 38)
            canvas.drawRect(cx + s * 0.02f, rect.top - s, cx + s * 0.10f, rect.bottom + s, p)
        } else {
            val bandA = when (style) {
                GlassIconStyle.CLEAR_CRYSTAL -> 80
                GlassIconStyle.FROSTED -> 56
                GlassIconStyle.DARK_CRYSTAL -> 40
                GlassIconStyle.TINTED -> 48
                GlassIconStyle.OUTLINE -> 34
                GlassIconStyle.NEON_GLOW -> 44
                else -> 60
            }
            fillPaint(p)
            p.shader = linear(
                1, cx - s * 0.50f, 0f, cx - s * 0.06f, 0f,
                withAlpha(Color.WHITE, 0), withAlpha(Color.WHITE, bandA), withAlpha(Color.WHITE, 0)
            )
            canvas.drawRect(cx - s * 0.52f, rect.top - s, cx - s * 0.04f, rect.bottom + s, p)
            fillPaint(p)
            p.shader = linear(
                1, cx + s * 0.02f, 0f, cx + s * 0.14f, 0f,
                withAlpha(Color.WHITE, 0), withAlpha(Color.WHITE, (bandA * 0.7f).toInt()), withAlpha(Color.WHITE, 0)
            )
            canvas.drawRect(cx + s * 0.01f, rect.top - s, cx + s * 0.15f, rect.bottom + s, p)
        }
        p.shader = null
        canvas.restoreToCount(save)
    }

    private fun drawDepth(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        s: Float,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        isDark: Boolean,
        accent: Int,
        accent3: Int,
        sc: Scratch
    ) {
        val p = fillPaint(sc.fill)
        val shadeA = when (style) {
            GlassIconStyle.OUTLINE -> 30
            GlassIconStyle.NEON_GLOW -> 74
            else -> 78
        }
        p.shader = linear(
            0, rect.left, rect.bottom - s * 0.26f, rect.left, rect.bottom,
            withAlpha(Color.BLACK, 0), withAlpha(Color.BLACK, shadeA)
        )
        IosCornerPath.draw(canvas, rect, radius, p)
        p.shader = null

        strokePaint(p)
        p.color = withAlpha(Color.BLACK, if (style == GlassIconStyle.OUTLINE) 38 else 84)
        p.strokeWidth = s * 0.050f
        p.maskFilter = blur(s * 0.035f)
        sc.tmp.set(rect.left + s * 0.010f, rect.top + s * 0.006f, rect.right - s * 0.010f, rect.bottom - s * 0.006f)
        IosCornerPath.draw(canvas, sc.tmp, radius, p)
        p.maskFilter = null

        // Glass edge highlight with a hint of palette/brand colour.
        strokePaint(p)
        val inset = s * 0.014f
        sc.tmp.set(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)
        p.strokeWidth = s * 0.030f
        val rimColor = blend(accent3, brand?.accent ?: accent3, 0.4f)
        val rimBrand = brand?.primary ?: accent
        p.shader = linear(
            2, sc.tmp.left, sc.tmp.top, sc.tmp.right, sc.tmp.bottom,
            withAlpha(Color.WHITE, 250), withAlpha(rimColor, 190),
            withAlpha(rimBrand, 165), withAlpha(Color.WHITE, 200)
        )
        IosCornerPath.draw(canvas, sc.tmp, radius - inset, p)
        p.shader = null

        // Crisp top crescent highlight.
        strokePaint(p)
        p.color = withAlpha(Color.WHITE, if (style == GlassIconStyle.NEON_GLOW) 205 else 215)
        p.strokeWidth = s * 0.015f
        p.strokeCap = Paint.Cap.ROUND
        sc.tmp.set(rect.left + s * 0.16f, rect.top + s * 0.035f, rect.right - s * 0.16f, rect.top + s * 0.34f)
        canvas.drawArc(sc.tmp, 200f, 140f, false, p)
    }

    private fun drawRims(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        s: Float,
        style: GlassIconStyle,
        brand: BrandRecipe?,
        isDark: Boolean,
        accent: Int,
        accent2: Int,
        accent3: Int,
        sc: Scratch
    ) {
        val p = sc.line
        when (style) {
            GlassIconStyle.OUTLINE -> {
                strokePaint(p)
                val inset = s * 0.024f
                sc.tmp.set(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)
                p.color = withAlpha(Color.WHITE, if (isDark) 242 else 250)
                p.strokeWidth = s * 0.044f
                IosCornerPath.draw(canvas, sc.tmp, (radius - inset).coerceAtLeast(2f), p)
                val i2 = s * 0.074f
                sc.tmp.set(rect.left + i2, rect.top + i2, rect.right - i2, rect.bottom - i2)
                p.color = withAlpha(blend(brand?.primary ?: accent, Color.WHITE, 0.45f), 220)
                p.strokeWidth = s * 0.010f
                IosCornerPath.draw(canvas, sc.tmp, (radius - i2).coerceAtLeast(2f), p)
            }
            GlassIconStyle.NEON_GLOW -> {
                val neon = brand?.primary ?: 0xFF7CE7FF.toInt()
                val neon2 = brand?.accent ?: accent3
                strokePaint(p)
                val i1 = s * 0.020f
                sc.tmp.set(rect.left + i1, rect.top + i1, rect.right - i1, rect.bottom - i1)
                p.color = withAlpha(neon, 225)
                p.strokeWidth = s * 0.036f
                p.maskFilter = blur(s * 0.040f)
                IosCornerPath.draw(canvas, sc.tmp, (radius - i1).coerceAtLeast(2f), p)
                p.maskFilter = null
                p.color = withAlpha(blend(neon, Color.WHITE, 0.45f), 250)
                p.strokeWidth = s * 0.017f
                IosCornerPath.draw(canvas, sc.tmp, (radius - i1).coerceAtLeast(2f), p)
                val i2 = s * 0.062f
                sc.tmp.set(rect.left + i2, rect.top + i2, rect.right - i2, rect.bottom - i2)
                p.color = withAlpha(neon2, 190)
                p.strokeWidth = s * 0.008f
                IosCornerPath.draw(canvas, sc.tmp, (radius - i2).coerceAtLeast(2f), p)

                // Accent spotlights.
                val spot = fillPaint(sc.fill)
                spot.shader = radial(
                    1, rect.left + s * 0.20f, rect.top + s * 0.12f, s * 0.55f,
                    withAlpha(neon, 86), withAlpha(neon, 26), withAlpha(neon, 0)
                )
                IosCornerPath.draw(canvas, rect, radius, spot)
                val s2 = brand?.secondary ?: accent2
                spot.shader = radial(
                    1, rect.right - s * 0.14f, rect.bottom - s * 0.10f, s * 0.55f,
                    withAlpha(s2, 82), withAlpha(s2, 24), withAlpha(s2, 0)
                )
                IosCornerPath.draw(canvas, rect, radius, spot)
                spot.shader = null
            }
            GlassIconStyle.TINTED -> {
                strokePaint(p)
                val i1 = s * 0.022f
                sc.tmp.set(rect.left + i1, rect.top + i1, rect.right - i1, rect.bottom - i1)
                val a = brand?.primary ?: accent
                val b = brand?.accent ?: accent3
                p.strokeWidth = s * 0.020f
                p.shader = linear(
                    0, rect.left, rect.top, rect.right, rect.bottom,
                    withAlpha(blend(a, Color.WHITE, 0.25f), 235), withAlpha(b, 215)
                )
                IosCornerPath.draw(canvas, sc.tmp, (radius - i1).coerceAtLeast(2f), p)
                p.shader = null
            }
            else -> Unit
        }
    }

    // ------------------------------------------------------------------------------------
    // Colour helpers
    // ------------------------------------------------------------------------------------

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    private fun blend(a: Int, b: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * f).roundToInt().coerceIn(0, 255),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * f).roundToInt().coerceIn(0, 255),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f).roundToInt().coerceIn(0, 255)
        )
    }
}
