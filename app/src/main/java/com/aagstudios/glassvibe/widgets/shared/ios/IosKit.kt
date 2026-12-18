package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import com.aagstudios.glassvibe.model.ContentAlignmentOption
import com.aagstudios.glassvibe.utils.CalendarEventInfo
import com.aagstudios.glassvibe.utils.LiveClockInfo
import com.aagstudios.glassvibe.model.RealWeatherInfo
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.SharedTextHelper
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import java.util.Calendar

/**
 * Geometry and typography primitives for the iOS-style widget kit.
 * Every kit widget works inside an [IosFrame]: generous padding, a content rect, and a
 * reserved bottom line for the studio credit.
 */
class IosFrame(
    val width: Float,
    val height: Float,
    val tokens: WidgetVisualTokens,
    val content: RectF
) {
    val unit: Float = minOf(width, height)
    val left: Float get() = content.left
    val right: Float get() = content.right
    val top: Float get() = content.top
    val bottom: Float get() = content.bottom
    val cx: Float get() = content.centerX()
    val cy: Float get() = content.centerY()
    val cw: Float get() = content.width()
    val ch: Float get() = content.height()
    val isWide: Boolean = width >= height * 1.45f
    val isTall: Boolean = height > width * 1.12f
    val isShort: Boolean = height <= width * 0.62f

    fun axisX(): Float = tokens.alignedX(left, right)

    fun alignX(align: ContentAlignmentOption): Float = when (align) {
        ContentAlignmentOption.START -> left
        ContentAlignmentOption.CENTER -> cx
        ContentAlignmentOption.END -> right
    }

    fun size(base: Float, min: Float = 6.5f, max: Float = 96f): Float =
        (base * tokens.textScale).coerceIn(min, max)
}

object IosKit {
    const val CREDIT_TEXT = "AAG Studios - AAG AI Maniac Builder"

    // Rendering happens on widget worker threads; one scratch paint/rect per thread avoids
    // allocating a new Paint and RectF for every panel, glow, arc and line.
    private val scratchPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val scratchRect = ThreadLocal.withInitial { RectF() }
    private val creditPaint = ThreadLocal.withInitial { TextPaint(Paint.ANTI_ALIAS_FLAG) }

    // Text paints come from a bounded per-thread pool, reset at the start of each widget draw.
    // Every paint() call inside one draw returns a distinct object, so held paints never alias.
    private const val PAINT_POOL_SIZE = 48
    private val paintPool = ThreadLocal.withInitial { Array(PAINT_POOL_SIZE) { TextPaint(Paint.ANTI_ALIAS_FLAG) } }
    private val paintCursor = ThreadLocal.withInitial { intArrayOf(0) }

    fun beginPaintScope() {
        paintCursor.get()!![0] = 0
    }

    // Shaders are immutable before draw, so identical geometry+colour reuses the native shader.
    private data class ShaderKey(
        val kind: Int,
        val c1: Int,
        val c2: Int,
        val c3: Int,
        val a: Float,
        val b: Float,
        val c: Float,
        val d: Float
    )

    private val shaderCache = object : LinkedHashMap<ShaderKey, Shader>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<ShaderKey, Shader>?): Boolean = size > 64
    }

    @Synchronized
    private fun cachedShader(key: ShaderKey, create: () -> Shader): Shader =
        shaderCache.getOrPut(key, create)

    private val MONTH_NAMES = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val WEEKDAY_SHORT = arrayOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
    private val MONTH_SHORT = arrayOf(
        "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
        "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"
    )

    /** Accent color for small accent text; deeper in light mode so it stays readable. */
    fun accentText(tokens: WidgetVisualTokens): Int =
        if (tokens.isDark) tokens.glowTint
        else WidgetVisualTokens.blendColors(tokens.glowTint, tokens.fgPrimary, 0.35f)

    fun creditSize(width: Float, height: Float): Float =
        (minOf(width, height) * 0.040f).coerceIn(8.5f, 13.5f)

    fun frame(width: Float, height: Float, tokens: WidgetVisualTokens, bottomInset: Float = 0f): IosFrame {
        val unit = minOf(width, height)
        val hPad = (unit * 0.085f).coerceIn(8f, 26f)
        val vPad = minOf(height * 0.125f, unit * 0.085f).coerceIn(6f, 24f)
        val creditH = creditSize(width, height) + 3f
        val top = vPad
        val bottom = (height - vPad - creditH - bottomInset.coerceAtLeast(0f)).coerceAtLeast(top + 6f)
        val right = (width - hPad).coerceAtLeast(hPad + 6f)
        return IosFrame(width, height, tokens, RectF(hPad, top, right, bottom))
    }

    /** Compact frame for playable game widgets: the bottom band is reserved for overlay buttons. */
    fun gameFrame(width: Float, height: Float, tokens: WidgetVisualTokens): IosFrame {
        val unit = minOf(width, height)
        val hPad = (unit * 0.042f).coerceIn(8f, 16f)
        val top = (height * 0.045f).coerceIn(7f, 14f)
        val bottom = (height * 0.76f).coerceAtLeast(top + 28f)
        val right = (width - hPad).coerceAtLeast(hPad + 6f)
        return IosFrame(width, height, tokens, RectF(hPad, top, right, bottom))
    }

    fun paint(
        size: Float,
        color: Int,
        typeface: Typeface = Typeface.DEFAULT,
        align: Paint.Align = Paint.Align.LEFT,
        letterSpacing: Float = 0f
    ): TextPaint {
        val cursor = paintCursor.get()!!
        val index = cursor[0]
        val tp = if (index < PAINT_POOL_SIZE) {
            cursor[0] = index + 1
            paintPool.get()!![index]
        } else {
            TextPaint(Paint.ANTI_ALIAS_FLAG)
        }
        tp.reset()
        tp.flags = Paint.ANTI_ALIAS_FLAG
        tp.color = color
        tp.textSize = size
        tp.typeface = typeface
        tp.textAlign = align
        tp.letterSpacing = letterSpacing
        return tp
    }

    /**
     * Draws text in one line, anchored by the paint alignment at [x].
     * The text shrinks down to 0.76x and then ellipsizes inside [maxWidth].
     */
    fun text(canvas: Canvas, value: String, x: Float, baseline: Float, maxWidth: Float, paint: Paint) {
        if (value.isEmpty() || maxWidth <= 4f) return
        val align = paint.textAlign
        val anchorX = when (align) {
            Paint.Align.LEFT -> x
            Paint.Align.CENTER -> x
            Paint.Align.RIGHT -> x
        }
        if (maxWidth <= 6f) return
        val avail = when (align) {
            Paint.Align.LEFT -> maxWidth
            Paint.Align.RIGHT -> maxWidth
            else -> maxWidth
        }
        SharedTextHelper.drawFittedText(canvas, value, anchorX, baseline, avail, paint)
    }

    fun measure(value: String, paint: Paint): Float = paint.measureText(value)

    fun drawCredit(
        canvas: Canvas,
        width: Float,
        height: Float,
        tokens: WidgetVisualTokens,
        colorOverride: Int? = null
    ) {
        val size = creditSize(width, height)
        val unit = minOf(width, height)
        val hPad = (unit * 0.085f).coerceIn(8f, 26f)
        val vPad = minOf(height * 0.125f, unit * 0.085f).coerceIn(6f, 24f)
        val p = creditPaint.get()!!
        p.reset()
        p.isAntiAlias = true
        p.color = colorOverride ?: WidgetVisualTokens.withAlpha(tokens.fgMuted, 168)
        p.textSize = size
        p.typeface = tokens.regularTypeface
        p.textAlign = tokens.paintAlign
        p.letterSpacing = 0.015f
        val avail = (width - hPad * 2f).coerceAtLeast(10f)
        val measured = p.measureText(CREDIT_TEXT)
        if (measured > avail) p.textSize = (size * avail / measured).coerceAtLeast(7.5f)
        val x = tokens.alignedX(hPad, width - hPad)
        val baseline = height - vPad * 0.62f
        canvas.drawText(CREDIT_TEXT, x, baseline, p)
    }

    /** Frosted sub-panel with continuous corners, top glint and a soft rim. */
    fun panel(
        canvas: Canvas,
        rect: RectF,
        tokens: WidgetVisualTokens,
        radius: Float = defaultPanelRadius(rect),
        accentTint: Int? = null,
        fillAlpha: Float = 1f,
        strokeWidth: Float = 1f
    ) {
        val base = if (accentTint != null) {
            WidgetVisualTokens.blendColors(tokens.cardInnerSurface, accentTint, 0.22f)
        } else tokens.cardInnerSurface
        val top = WidgetVisualTokens.blendColors(base, Color.WHITE, if (tokens.isDark) 0.14f else 0.42f)
        val fill = scratchPaint.get()!!
        fill.reset()
        fill.isAntiAlias = true
        fill.style = Paint.Style.FILL
        if (fillAlpha < 0.999f) fill.alpha = (255f * fillAlpha.coerceIn(0f, 1f)).toInt()
        fill.shader = cachedShader(
            ShaderKey(0, top, base, 0, rect.left, rect.top, 0f, rect.bottom)
        ) {
            LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                top, base, Shader.TileMode.CLAMP
            )
        }
        IosCornerPath.draw(canvas, rect, radius, fill)
        fill.reset()
        fill.isAntiAlias = true
        fill.style = Paint.Style.STROKE
        fill.strokeWidth = strokeWidth
        val rimColor = WidgetVisualTokens.withAlpha(if (accentTint != null) accentTint else Color.WHITE, if (tokens.isDark) 96 else 190)
        fill.shader = cachedShader(
            ShaderKey(1, rimColor, tokens.pillBorder, 0, rect.left, rect.top, rect.right, rect.bottom)
        ) {
            LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                rimColor, tokens.pillBorder, Shader.TileMode.CLAMP
            )
        }
        IosCornerPath.draw(canvas, rect, radius, fill)
    }

    fun defaultPanelRadius(rect: RectF): Float =
        (minOf(rect.width(), rect.height()) * 0.24f).coerceIn(7f, 30f)

    /** Soft circular glow / highlight disc used behind hero numbers and icons. */
    fun glowDisc(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int, alpha: Float = 0.22f) {
        if (radius <= 1f) return
        val p = scratchPaint.get()!!
        p.reset()
        p.isAntiAlias = true
        p.style = Paint.Style.FILL
        p.shader = cachedShader(
            ShaderKey(2, color, (255f * alpha).toInt().coerceIn(0, 255), 0, cx, cy, radius, 0f)
        ) {
            android.graphics.RadialGradient(
                cx, cy, radius,
                intArrayOf(
                    WidgetVisualTokens.withAlpha(color, (255f * alpha).toInt().coerceIn(0, 255)),
                    WidgetVisualTokens.withAlpha(color, (255f * alpha * 0.35f).toInt().coerceIn(0, 255)),
                    WidgetVisualTokens.withAlpha(color, 0)
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius, p)
    }

    fun weatherGlyph(code: Int, hasData: Boolean = true): SharedGlyph {
        if (!hasData) return SharedGlyph.CLOUD
        return when {
            code >= 95 -> SharedGlyph.STORM
            code >= 51 -> SharedGlyph.RAIN
            code in 1..48 -> SharedGlyph.CLOUD
            else -> SharedGlyph.SUN
        }
    }

    fun glyph(
        canvas: Canvas,
        glyph: SharedGlyph,
        cx: Float,
        cy: Float,
        radius: Float,
        tokens: WidgetVisualTokens,
        primaryColor: Int = if (tokens.isDark) Color.WHITE else tokens.glowTint,
        secondaryColor: Int = tokens.glowTint
    ) {
        if (radius <= 1f) return
        com.aagstudios.glassvibe.widgets.shared.SharedIconDrawer.drawGlyph(
            canvas, glyph, cx, cy, radius, tokens.iconStyle, primaryColor, secondaryColor
        )
    }

    /** Rounded-cap arc. [start] and [sweep] are in degrees, clockwise from 3 o'clock. */
    fun arc(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        start: Float,
        sweep: Float,
        strokeWidth: Float,
        color: Int
    ) {
        if (radius <= 1f || strokeWidth <= 0.2f || sweep == 0f) return
        val p = scratchPaint.get()!!
        p.reset()
        p.isAntiAlias = true
        p.style = Paint.Style.STROKE
        p.strokeWidth = strokeWidth
        p.color = color
        p.strokeCap = Paint.Cap.ROUND
        val rect = scratchRect.get()!!
        rect.set(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(rect, start, sweep, false, p)
    }

    fun line(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float) {
        val p = scratchPaint.get()!!
        p.reset()
        p.isAntiAlias = true
        p.style = Paint.Style.STROKE
        p.strokeWidth = width
        p.color = color
        p.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(x1, y1, x2, y2, p)
    }

    fun labelWidth(value: String, paint: Paint): Float = paint.measureText(value)

    fun glyphForForce(force: Int): SharedGlyph = when (force) {
        0 -> SharedGlyph.SUN
        1 -> SharedGlyph.CLOUD
        2 -> SharedGlyph.RAIN
        3 -> SharedGlyph.STORM
        4 -> SharedGlyph.DROPLET
        5 -> SharedGlyph.MOON
        else -> SharedGlyph.SPARKLE
    }

    fun formatTemp(celsius: Int?, withUnit: Boolean = true): String {
        if (celsius == null) return "--°"
        return if (withUnit) "$celsius°" else celsius.toString()
    }

    fun weatherHasData(w: RealWeatherInfo): Boolean =
        w.temperatureC != null || w.isConfigured

    fun formatTimeRange(raw: String): String = raw.trim().ifEmpty { "All day" }

    fun sanitizeLabel(raw: String?, fallback: String): String =
        raw?.trim()?.takeIf { it.isNotEmpty() } ?: fallback

    /** Parsed wall-clock readout with angle fallback when system angles are missing. */
    data class ClockReadout(
        val hour24: Int,
        val hour12: Int,
        val minute: Int,
        val second: Int,
        val amPm: String,
        val hhmm: String,
        val hhmmss: String,
        val hourAngle: Float,
        val minuteAngle: Float,
        val secondAngle: Float,
        val dayLabel: String,
        val dateLabel: String
    )

    fun readClock(clock: LiveClockInfo): ClockReadout {
        val parts = clock.localTime.trim().split(":")
        val fallbackCal = Calendar.getInstance()
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: fallbackCal.get(Calendar.HOUR_OF_DAY)
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: fallbackCal.get(Calendar.MINUTE)
        val s = clock.localSeconds.trim().toIntOrNull()?.coerceIn(0, 59) ?: fallbackCal.get(Calendar.SECOND)
        val h12 = when {
            h % 12 == 0 -> 12
            else -> h % 12
        }
        val ampm = clock.amPm.trim().ifEmpty { if (h < 12) "AM" else "PM" }
        val hh = h.toString().padStart(2, '0')
        val mm = m.toString().padStart(2, '0')
        val ss = s.toString().padStart(2, '0')
        val hourAngle = if (clock.hourAngle != 0f || (h == 0 && m == 0)) {
            if (clock.hourAngle == 0f) (((h % 12) + m / 60f) * 30f) else clock.hourAngle
        } else (((h % 12) + m / 60f) * 30f)
        val minuteAngle = if (clock.minuteAngle != 0f || m == 0) {
            if (clock.minuteAngle == 0f) ((m + s / 60f) * 6f) else clock.minuteAngle
        } else ((m + s / 60f) * 6f)
        val secondAngle = if (clock.secondAngle != 0f || s == 0) {
            if (clock.secondAngle == 0f) s * 6f else clock.secondAngle
        } else s * 6f
        val rawDate = clock.localDate.trim()
        val fmt = java.text.SimpleDateFormat("EEEE, MMM d", java.util.Locale.getDefault())
        val resolvedDate = rawDate.ifEmpty { fmt.format(fallbackCal.time) }
        val dayLabel = resolvedDate.substringBefore(",").trim().ifEmpty {
            WEEKDAY_SHORT[fallbackCal.get(Calendar.DAY_OF_WEEK) - 1]
        }
        return ClockReadout(
            hour24 = h,
            hour12 = h12,
            minute = m,
            second = s,
            amPm = ampm,
            hhmm = "$hh:$mm",
            hhmmss = "$hh:$mm:$ss",
            hourAngle = hourAngle,
            minuteAngle = minuteAngle,
            secondAngle = secondAngle,
            dayLabel = dayLabel,
            dateLabel = resolvedDate
        )
    }

    data class MonthModel(
        val monthTitle: String,
        val year: Int,
        val monthIndex: Int,
        val daysInMonth: Int,
        val firstDayOffset: Int,
        val today: Int,
        val weekdayLabel: String,
        val monthShort: String
    )

    fun monthModel(cal: CalendarEventInfo): MonthModel {
        val now = Calendar.getInstance()
        val todayFallback = cal.dayOfMonth.takeIf { it in 1..31 } ?: now.get(Calendar.DAY_OF_MONTH)
        val rawTitle = cal.monthTitle.trim()
        if (rawTitle.isNotEmpty()) {
            val year = now.get(Calendar.YEAR)
            val monthIdx = MONTH_NAMES.indexOfFirst { rawTitle.startsWith(it, ignoreCase = true) }
                .takeIf { it >= 0 } ?: now.get(Calendar.MONTH)
            val days = cal.daysInMonth.takeIf { it in 28..31 } ?: daysIn(monthIdx, year)
            val offset = cal.firstDayOffset.takeIf { it in 0..6 } ?: firstOffset(monthIdx, year)
            return MonthModel(
                monthTitle = rawTitle,
                year = year,
                monthIndex = monthIdx,
                daysInMonth = days,
                firstDayOffset = offset,
                today = todayFallback,
                weekdayLabel = WEEKDAY_SHORT[now.get(Calendar.DAY_OF_WEEK) - 1],
                monthShort = MONTH_SHORT[monthIdx]
            )
        }
        val monthIdx = now.get(Calendar.MONTH)
        val year = now.get(Calendar.YEAR)
        return MonthModel(
            monthTitle = MONTH_NAMES[monthIdx],
            year = year,
            monthIndex = monthIdx,
            daysInMonth = cal.daysInMonth.takeIf { it in 28..31 } ?: daysIn(monthIdx, year),
            firstDayOffset = cal.firstDayOffset.takeIf { it in 0..6 } ?: firstOffset(monthIdx, year),
            today = todayFallback,
            weekdayLabel = cal.dayOfWeek.trim().ifEmpty { WEEKDAY_SHORT[now.get(Calendar.DAY_OF_WEEK) - 1] },
            monthShort = MONTH_SHORT[monthIdx]
        )
    }

    private fun daysIn(monthIdx: Int, year: Int): Int {
        val c = Calendar.getInstance()
        c.set(Calendar.YEAR, year)
        c.set(Calendar.MONTH, monthIdx)
        c.set(Calendar.DAY_OF_MONTH, 1)
        return c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    private fun firstOffset(monthIdx: Int, year: Int): Int {
        val c = Calendar.getInstance()
        c.set(Calendar.YEAR, year)
        c.set(Calendar.MONTH, monthIdx)
        c.set(Calendar.DAY_OF_MONTH, 1)
        return c.get(Calendar.DAY_OF_WEEK) - 1
    }

    fun weekdayLabels(): Array<String> = arrayOf("S", "M", "T", "W", "T", "F", "S")

    fun isoWeekNumber(now: Calendar = Calendar.getInstance()): Int = now.get(Calendar.WEEK_OF_YEAR)

    fun dayOfYear(now: Calendar = Calendar.getInstance()): Int = now.get(Calendar.DAY_OF_YEAR)
}
