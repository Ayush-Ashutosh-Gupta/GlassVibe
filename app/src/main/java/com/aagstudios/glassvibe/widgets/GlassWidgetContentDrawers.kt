package com.aagstudios.glassvibe.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.theme.ColourPalettes
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.RealSystemDataState
import java.io.File
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object GlassWidgetContentDrawers {

    private val HEADER_EXEMPT_IDS = setOf(
        "clock_large_typo",
        "clock_analog_glass",
        "life_photo_frame",
        "life_photo_spotlight",
        "cal_month_grid",
        "weather_weekly",
        "sys_dashboard",
        "life_dynamic_bar"
    )

    fun drawContent(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        primaryTint: Int,
        glowTint: Int,
        boldTypeface: Typeface,
        regularTypeface: Typeface
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val unit = minOf(w, h)
        val scale = customization.textScale.coerceIn(0.8f, 1.35f)
        val pad = unit * 0.085f

        val palette = ColourPalettes.forId(
            customization.paletteId.ifBlank { ThemeManager.paletteChoice.value.paletteId },
            customization.isDarkGlass
        )
        val fg = palette.textPrimary.toArgbInt()
        val fgMuted = palette.textSecondary.copy(alpha = 0.78f).toArgbInt()
        val surfacePill = palette.accent.copy(alpha = if (customization.isDarkGlass) 0.16f else 0.14f).toArgbInt()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            typeface = boldTypeface
            fontFeatureSettings = "tnum"
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgMuted
            typeface = regularTypeface
            fontFeatureSettings = "tnum"
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glowTint
            typeface = boldTypeface
            fontFeatureSettings = "tnum"
        }
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = surfacePill
            style = Paint.Style.FILL
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glowTint
            style = Paint.Style.FILL
        }

        val showHeader = customization.showHeader && widget.id !in HEADER_EXEMPT_IDS && h >= 110f
        var contentTop = pad
        if (showHeader) {
            titlePaint.textSize = (unit * 0.064f * scale).coerceIn(11f, 20f)
            titlePaint.color = fgMuted
            val headerBaseline = pad + titlePaint.textSize
            drawFittedText(canvas, widget.title.uppercase(Locale.getDefault()), pad, headerBaseline, w - pad * 2f, titlePaint)
            titlePaint.color = fg
            contentTop = headerBaseline + unit * 0.045f
        }

        when (widget.category) {
            WidgetCategory.CLOCKS -> drawClockWidget(canvas, w, h, unit, pad, contentTop, scale, widget, customization, sysData, titlePaint, subPaint, accentPaint, trackPaint, fg, glowTint)
            WidgetCategory.WEATHER -> drawWeatherWidget(canvas, w, h, unit, pad, contentTop, scale, widget, customization, sysData, titlePaint, subPaint, accentPaint, trackPaint)
            WidgetCategory.BATTERY -> drawBatteryWidget(canvas, w, h, unit, pad, contentTop, scale, widget, customization, sysData, titlePaint, subPaint, accentPaint, trackPaint, fillPaint, glowTint)
            WidgetCategory.SYSTEM -> drawSystemWidget(canvas, w, h, unit, pad, contentTop, scale, widget, sysData, titlePaint, subPaint, accentPaint, trackPaint, fillPaint)
            WidgetCategory.CALENDAR -> drawCalendarProductivityWidget(canvas, w, h, unit, pad, contentTop, scale, widget, sysData, titlePaint, subPaint, accentPaint, trackPaint, fillPaint, fg)
            WidgetCategory.MUSIC -> drawMusicWidget(canvas, w, h, unit, pad, contentTop, scale, widget, sysData, titlePaint, subPaint, accentPaint, trackPaint, fillPaint, fg)
            WidgetCategory.LIQUID -> drawLiquidShowcaseWidget(canvas, w, h, unit, pad, contentTop, scale, widget, customization, sysData, titlePaint, subPaint, accentPaint, trackPaint, fillPaint)
            WidgetCategory.LIFESTYLE -> drawLifestyleWidget(context, canvas, w, h, unit, pad, contentTop, scale, widget, sysData, titlePaint, subPaint, accentPaint, trackPaint, fillPaint)
            WidgetCategory.DECORATIVE -> drawDecorativeWidget(canvas, w, h, unit, pad, contentTop, scale, widget, sysData, titlePaint, subPaint, accentPaint, trackPaint, fillPaint)
            WidgetCategory.GAMES -> drawGamesWidget(context, canvas, w, h, unit, pad, contentTop, scale, widget, titlePaint, subPaint, accentPaint, trackPaint)
        }
    }

    internal val GRAPHIC_OVERLAY_WIDGET_IDS = setOf(
        "clock_analog_glass",
        "cal_month_grid",
        "battery_circular",
        "music_album_art",
        "music_cassette",
        "music_visualizer",
        "life_breathing_calm",
        "liquid_mercury_level",
        "deco_aurora_glass",
        "deco_crystal_clock",
        "deco_abstract_art",
        "deco_digital_art",
        "game_widget_2048",
        "game_widget_sudoku",
        "game_widget_water_sort",
        "game_widget_bubble_pop",
        "game_widget_perfect_pour"
    )

    internal fun drawGraphicOverlay(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        primaryTint: Int,
        glowTint: Int,
        wavePhase: Float? = null
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val unit = minOf(w, h)
        val scale = customization.textScale.coerceIn(0.8f, 1.35f)
        val pad = unit * 0.085f
        val palette = ColourPalettes.forId(
            customization.paletteId.ifBlank { ThemeManager.paletteChoice.value.paletteId },
            customization.isDarkGlass
        )
        val fg = palette.textPrimary.toArgbInt()
        val fgMuted = palette.textSecondary.copy(alpha = 0.78f).toArgbInt()
        val surfacePill = palette.accent.copy(alpha = if (customization.isDarkGlass) 0.16f else 0.14f).toArgbInt()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            typeface = customization.fontStyle.toAndroidTypeface(context, bold = true)
            fontFeatureSettings = "tnum"
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgMuted
            typeface = customization.fontStyle.toAndroidTypeface(context, bold = false)
            fontFeatureSettings = "tnum"
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glowTint
            typeface = titlePaint.typeface
            fontFeatureSettings = "tnum"
        }
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = surfacePill
            style = Paint.Style.FILL
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glowTint
            style = Paint.Style.FILL
        }

        when (widget.id) {
            "clock_analog_glass" -> {
                val c = sysData.clock
                val cx = w * 0.5f
                val cy = h * 0.54f
                val r = unit * 0.34f
                val dialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = Color.argb(135, 255, 255, 255)
                }
                canvas.drawCircle(cx, cy, r, dialPaint)
                for (m in 0 until 12) {
                    val a = Math.toRadians((m * 30).toDouble())
                    val rIn = if (m % 3 == 0) r * 0.78f else r * 0.87f
                    canvas.drawLine(
                        cx + sin(a).toFloat() * rIn, cy - cos(a).toFloat() * rIn,
                        cx + sin(a).toFloat() * r * 0.94f, cy - cos(a).toFloat() * r * 0.94f,
                        dialPaint
                    )
                }
                val hRad = Math.toRadians(c.hourAngle.toDouble())
                val mRad = Math.toRadians(c.minuteAngle.toDouble())
                val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fg; strokeCap = Paint.Cap.ROUND; strokeWidth = unit * 0.032f
                }
                canvas.drawLine(cx, cy, cx + sin(hRad).toFloat() * r * 0.52f, cy - cos(hRad).toFloat() * r * 0.52f, handPaint)
                handPaint.strokeWidth = unit * 0.022f
                canvas.drawLine(cx, cy, cx + sin(mRad).toFloat() * r * 0.76f, cy - cos(mRad).toFloat() * r * 0.76f, handPaint)
                handPaint.color = glowTint
                canvas.drawCircle(cx, cy, unit * 0.035f, handPaint)
            }
            "cal_month_grid" -> {
                val cal = sysData.calendar
                val maxW = w - pad * 2f
                val cols = 7
                val cellW = maxW / cols
                val startY = h * 0.28f
                val rowH = ((h - startY - pad * 0.6f) / 6f).coerceAtLeast(unit * 0.085f)
                for (day in 1..minOf(cal.daysInMonth, 31)) {
                    val idx = day - 1 + cal.firstDayOffset
                    val col = idx % cols
                    val row = idx / cols
                    val cx = pad + col * cellW + cellW * 0.32f
                    val cy = startY + row * rowH
                    if (day == cal.dayOfMonth) {
                        canvas.drawCircle(cx + unit * 0.02f, cy - unit * 0.022f, unit * 0.045f, fillPaint)
                        titlePaint.textSize = unit * 0.054f
                        canvas.drawText(day.toString(), cx, cy, titlePaint)
                    } else {
                        subPaint.textSize = unit * 0.054f
                        canvas.drawText(day.toString(), cx, cy, subPaint)
                    }
                }
            }
            "battery_circular" -> {
                val bat = sysData.battery
                val cx = w * 0.74f
                val cy = h * 0.48f
                val r = unit * 0.24f
                val arcBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = unit * 0.055f; color = Color.argb(65, 255, 255, 255)
                }
                val arcFg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = unit * 0.055f; strokeCap = Paint.Cap.ROUND; color = glowTint
                }
                val oval = RectF(cx - r, cy - r, cx + r, cy + r)
                canvas.drawArc(oval, 0f, 360f, false, arcBg)
                canvas.drawArc(oval, -90f, 3.6f * bat.levelPercent, false, arcFg)
            }
            "music_album_art" -> {
                val cx = w * 0.72f
                val cy = h * 0.42f
                val r = unit * 0.19f
                val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = unit * 0.028f; color = glowTint
                }
                canvas.drawCircle(cx, cy, r, trackPaint)
                canvas.drawCircle(cx, cy, r, discPaint)
                canvas.drawCircle(cx, cy, r * 0.28f, fillPaint)
            }
            "music_cassette" -> {
                val reelY = h * 0.44f
                canvas.drawCircle(w * 0.72f, reelY, unit * 0.065f, trackPaint)
                canvas.drawCircle(w * 0.86f, reelY, unit * 0.065f, trackPaint)
                canvas.drawLine(w * 0.72f, reelY, w * 0.86f, reelY, subPaint)
            }
            "music_visualizer" -> {
                val bars = 10
                val rightRegionW = w * 0.42f
                val startX = w - pad - rightRegionW
                val barW = rightRegionW / bars
                val baseY = h * 0.52f
                val baseHeights = floatArrayOf(0.35f, 0.72f, 0.50f, 0.90f, 0.62f, 0.84f, 0.46f, 0.78f, 0.55f, 0.40f)
                val phase = wavePhase ?: 0f
                for (i in 0 until bars) {
                    val mod = if (sysData.media.isMusicActive) {
                        (0.65f + 0.35f * sin((phase + i * 0.7f).toDouble()).toFloat()).coerceIn(0.25f, 1f)
                    } else 0.7f
                    val bh = unit * 0.16f * baseHeights[i] * mod
                    val bx = startX + i * barW
                    canvas.drawRoundRect(RectF(bx, baseY - bh, bx + barW * 0.68f, baseY), 5f, 5f, fillPaint)
                }
            }
            "life_breathing_calm" -> {
                val cx = w * 0.76f
                val cy = h * 0.44f
                val r = unit * 0.18f
                canvas.drawCircle(cx, cy, r, trackPaint)
                val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = unit * 0.025f; color = glowTint
                }
                canvas.drawCircle(cx, cy, r, ring)
                canvas.drawCircle(cx, cy, r * 0.55f, ring)
            }
            "liquid_mercury_level" -> {
                val bubbleTrack = RectF(pad, h * 0.64f, w - pad, h * 0.74f)
                canvas.drawRoundRect(bubbleTrack, 12f, 12f, trackPaint)
                val norm = ((customization.manualTiltAngleDeg / 90f) + 1f) * 0.5f
                val bx = pad + (w - pad * 2f) * norm.coerceIn(0.1f, 0.9f)
                canvas.drawCircle(bx, h * 0.69f, unit * 0.045f, fillPaint)
            }
            "deco_aurora_glass" -> {
                val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, h * 0.3f, w, h * 0.85f,
                        Color.argb(110, Color.red(primaryTint), Color.green(primaryTint), Color.blue(primaryTint)),
                        Color.argb(120, Color.red(glowTint), Color.green(glowTint), Color.blue(glowTint)),
                        Shader.TileMode.CLAMP
                    )
                }
                val path = android.graphics.Path().apply {
                    moveTo(0f, h * 0.68f)
                    cubicTo(w * 0.28f, h * 0.22f, w * 0.58f, h * 0.84f, w, h * 0.32f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                canvas.drawPath(path, ribbonPaint)
            }
            "deco_crystal_clock" -> {
                val c = sysData.clock
                val cx = w * 0.72f
                val cy = h * 0.48f
                val r = unit * 0.25f
                val bezel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = Color.argb(140, Color.red(glowTint), Color.green(glowTint), Color.blue(glowTint))
                }
                canvas.drawCircle(cx, cy, r, bezel)
                val hRad = Math.toRadians(c.hourAngle.toDouble())
                val mRad = Math.toRadians(c.minuteAngle.toDouble())
                val hand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fg; strokeCap = Paint.Cap.ROUND; strokeWidth = unit * 0.028f
                }
                canvas.drawLine(cx, cy, cx + sin(hRad).toFloat() * r * 0.50f, cy - cos(hRad).toFloat() * r * 0.50f, hand)
                hand.color = glowTint
                hand.strokeWidth = unit * 0.02f
                canvas.drawLine(cx, cy, cx + sin(mRad).toFloat() * r * 0.74f, cy - cos(mRad).toFloat() * r * 0.74f, hand)
            }
            "deco_abstract_art" -> {
                val p1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(105, Color.red(primaryTint), Color.green(primaryTint), Color.blue(primaryTint))
                }
                val p2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(105, Color.red(glowTint), Color.green(glowTint), Color.blue(glowTint))
                }
                canvas.drawCircle(w * 0.65f, h * 0.42f, unit * 0.22f, p1)
                canvas.drawCircle(w * 0.78f, h * 0.58f, unit * 0.16f, p2)
            }
            "deco_digital_art" -> {
                val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(115, Color.red(glowTint), Color.green(glowTint), Color.blue(glowTint))
                    strokeWidth = 2f
                }
                val hy = h * 0.55f
                canvas.drawCircle(w * 0.76f, hy - unit * 0.08f, unit * 0.14f, fillPaint)
                for (i in 0..3) {
                    val y = hy + (h - hy) * (i / 3f)
                    canvas.drawLine(0f, y, w, y, gridPaint)
                }
            }
            "game_widget_water_sort" -> {
                val tubeColors = intArrayOf(Color.rgb(156, 156, 156), Color.rgb(157, 157, 157), Color.rgb(161, 161, 161))
                for (i in 0 until 3) {
                    val tx = w * (0.58f + i * 0.11f)
                    val rect = RectF(tx, h * 0.30f, tx + unit * 0.09f, h * 0.70f)
                    canvas.drawRoundRect(rect, 10f, 10f, trackPaint)
                    val pTube = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tubeColors[i] }
                    canvas.drawRoundRect(RectF(rect.left + 2f, h * 0.48f, rect.right - 2f, rect.bottom - 2f), 8f, 8f, pTube)
                }
            }
            "game_widget_bubble_pop" -> {
                val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = 2.5f; color = glowTint
                }
                canvas.drawCircle(w * 0.75f, h * 0.36f, unit * 0.08f, bPaint)
                canvas.drawCircle(w * 0.85f, h * 0.52f, unit * 0.06f, bPaint)
                canvas.drawCircle(w * 0.67f, h * 0.56f, unit * 0.05f, bPaint)
            }
            "game_widget_2048", "game_widget_sudoku", "game_widget_perfect_pour" -> {
                val badgeRect = RectF(w * 0.66f, h * 0.28f, w - pad, h * 0.64f)
                canvas.drawRoundRect(badgeRect, 14f, 14f, trackPaint)
                accentPaint.textSize = unit * 0.11f * scale
                val glyph = when (widget.id) {
                    "game_widget_2048" -> "2048"
                    "game_widget_sudoku" -> "9×9"
                    else -> "≈≈"
                }
                drawFittedText(canvas, glyph, badgeRect.left + unit * 0.04f, badgeRect.centerY() + unit * 0.04f, badgeRect.width() - unit * 0.06f, accentPaint)
            }
        }
    }

    private fun drawClockWidget(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        contentTop: Float,
        scale: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        titlePaint: Paint,
        subPaint: Paint,
        accentPaint: Paint,
        trackPaint: Paint,
        fg: Int,
        glowTint: Int
    ) {
        val c = sysData.clock
        val maxW = w - pad * 2f
        when (widget.id) {
            "clock_analog_glass" -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val r = unit * 0.38f
                val dialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = Color.argb(120, 255, 255, 255)
                }
                canvas.drawCircle(cx, cy, r, dialPaint)
                for (m in 0 until 12) {
                    val a = Math.toRadians((m * 30).toDouble())
                    val rIn = if (m % 3 == 0) r * 0.78f else r * 0.87f
                    canvas.drawLine(
                        cx + sin(a).toFloat() * rIn, cy - cos(a).toFloat() * rIn,
                        cx + sin(a).toFloat() * r * 0.94f, cy - cos(a).toFloat() * r * 0.94f,
                        dialPaint
                    )
                }
                val hRad = Math.toRadians(c.hourAngle.toDouble())
                val mRad = Math.toRadians(c.minuteAngle.toDouble())
                val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fg; strokeCap = Paint.Cap.ROUND; strokeWidth = unit * 0.032f
                }
                canvas.drawLine(cx, cy, cx + sin(hRad).toFloat() * r * 0.52f, cy - cos(hRad).toFloat() * r * 0.52f, handPaint)
                handPaint.strokeWidth = unit * 0.022f
                canvas.drawLine(cx, cy, cx + sin(mRad).toFloat() * r * 0.76f, cy - cos(mRad).toFloat() * r * 0.76f, handPaint)
                handPaint.color = glowTint
                canvas.drawCircle(cx, cy, unit * 0.035f, handPaint)
            }
            "clock_large_typo" -> {
                val parts = c.localTime.split(":")
                titlePaint.textSize = unit * 0.34f * scale
                canvas.drawText(parts.getOrElse(0) { "12" }, pad, h * 0.45f, titlePaint)
                accentPaint.textSize = unit * 0.34f * scale
                canvas.drawText(parts.getOrElse(1) { "00" }, pad + unit * 0.22f, h * 0.79f, accentPaint)
                if (customization.showSubtitle) {
                    subPaint.textSize = unit * 0.072f
                    drawFittedText(canvas, c.localDate, pad, h - pad * 0.45f, maxW, subPaint)
                }
            }
            "clock_multi_tz" -> {
                val topY = maxOf(contentTop + unit * 0.14f, h * 0.26f)
                titlePaint.textSize = unit * 0.16f * scale
                canvas.drawText(c.localTime, pad, topY, titlePaint)
                subPaint.textSize = unit * 0.065f
                drawFittedText(canvas, "LOCAL • ${c.localDate}", pad, topY + unit * 0.08f, maxW, subPaint)

                val cities = listOf(
                    "NYC" to c.newYorkTime,
                    "LON" to c.londonTime,
                    "TYO" to c.tokyoTime,
                    "SFO" to c.sfTime
                )
                val gridTop = maxOf(topY + unit * 0.14f, h * 0.46f)
                val gap = unit * 0.045f
                val cardW = (maxW - gap) / 2f
                val cardH = (h - gridTop - pad - gap) / 2f
                cities.forEachIndexed { idx, (code, time) ->
                    val col = idx % 2
                    val row = idx / 2
                    val x = pad + col * (cardW + gap)
                    val y = gridTop + row * (cardH + gap)
                    canvas.drawRoundRect(RectF(x, y, x + cardW, y + cardH), 14f, 14f, trackPaint)
                    subPaint.textSize = unit * 0.056f
                    canvas.drawText(code, x + unit * 0.05f, y + cardH * 0.38f, subPaint)
                    accentPaint.textSize = unit * 0.095f * scale
                    canvas.drawText(time, x + unit * 0.05f, y + cardH * 0.80f, accentPaint)
                }
            }
            "clock_world" -> {
                val mainY = maxOf(contentTop + unit * 0.18f, h * 0.43f)
                titlePaint.textSize = unit * 0.19f * scale
                canvas.drawText(c.localTime, pad, mainY, titlePaint)
                subPaint.textSize = unit * 0.07f * scale
                drawFittedText(canvas, "NYC ${c.newYorkTime}  •  LON ${c.londonTime}", pad, h * 0.69f, maxW, subPaint)
                if (customization.showSecondaryMetric) {
                    accentPaint.textSize = unit * 0.07f * scale
                    drawFittedText(canvas, "TYO ${c.tokyoTime}  •  SFO ${c.sfTime}", pad, h * 0.86f, maxW, accentPaint)
                }
            }
            "clock_flip" -> {
                val parts = c.localTime.split(":")
                val tileW = (w - pad * 2.5f) * 0.5f
                val topY = maxOf(contentTop + 4f, h * 0.28f)
                val tileH = (h - topY - pad * 1.4f - unit * 0.09f).coerceAtLeast(h * 0.42f)
                canvas.drawRoundRect(RectF(pad, topY, pad + tileW, topY + tileH), 16f, 16f, trackPaint)
                canvas.drawRoundRect(RectF(pad * 1.5f + tileW, topY, w - pad, topY + tileH), 16f, 16f, trackPaint)
                titlePaint.textSize = unit * 0.25f * scale
                canvas.drawText(parts.getOrElse(0) { "12" }, pad + tileW * 0.22f, topY + tileH * 0.68f, titlePaint)
                canvas.drawText(parts.getOrElse(1) { "00" }, pad * 1.5f + tileW * 1.22f, topY + tileH * 0.68f, titlePaint)
                subPaint.textSize = unit * 0.072f
                drawFittedText(canvas, c.localDate, pad, h - pad * 0.45f, maxW, subPaint)
            }
            "clock_liquid" -> {
                val mainY = maxOf(contentTop + unit * 0.22f, h * 0.56f)
                titlePaint.textSize = unit * 0.26f * scale
                canvas.drawText("${c.localTime} ${c.amPm}".trim(), pad, mainY, titlePaint)
                if (customization.showSubtitle) {
                    subPaint.textSize = unit * 0.075f * scale
                    drawFittedText(canvas, c.localDate, pad, h * 0.82f, maxW, subPaint)
                }
            }
            "clock_countdown" -> {
                val cd = sysData.productivity.countdown
                accentPaint.textSize = unit * 0.26f * scale
                canvas.drawText("${cd.daysRemaining()}d", pad, maxOf(contentTop + unit * 0.24f, h * 0.56f), accentPaint)
                titlePaint.textSize = unit * 0.09f * scale
                drawFittedText(canvas, cd.label, pad, h * 0.76f, maxW, titlePaint)
                subPaint.textSize = unit * 0.068f
                drawFittedText(canvas, "Target Milestone", pad, h * 0.89f, maxW, subPaint)
            }
            else -> {
                titlePaint.textSize = unit * 0.25f * scale
                canvas.drawText("${c.localTime} ${c.amPm}".trim(), pad, maxOf(contentTop + unit * 0.22f, h * 0.58f), titlePaint)
                if (customization.showSubtitle) {
                    subPaint.textSize = unit * 0.078f * scale
                    drawFittedText(canvas, c.localDate, pad, h * 0.83f, maxW, subPaint)
                }
            }
        }
    }

    private fun drawWeatherWidget(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        contentTop: Float,
        scale: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sys: RealSystemDataState,
        titlePaint: Paint,
        subPaint: Paint,
        accentPaint: Paint,
        trackPaint: Paint
    ) {
        val wx = sys.weather
        val maxW = w - pad * 2f
        when (widget.id) {
            "weather_uv_aqi" -> {
                val y1 = maxOf(contentTop + unit * 0.16f, h * 0.47f)
                titlePaint.textSize = unit * 0.17f * scale
                canvas.drawText("UV ${(wx.uvIndex ?: 0f).roundToInt()}", pad, y1, titlePaint)
                accentPaint.textSize = unit * 0.135f * scale
                canvas.drawText("AQI ${wx.aqiUs ?: "--"}", pad, h * 0.69f, accentPaint)
                subPaint.textSize = unit * 0.07f
                drawFittedText(canvas, "${wx.aqiCategory} • ${wx.cityName}", pad, h * 0.86f, maxW, subPaint)
            }
            "weather_sun_cycle" -> {
                titlePaint.textSize = unit * 0.13f * scale
                canvas.drawText("Sunrise ${wx.sunriseTime}", pad, maxOf(contentTop + unit * 0.15f, h * 0.49f), titlePaint)
                accentPaint.textSize = unit * 0.13f * scale
                canvas.drawText("Sunset ${wx.sunsetTime}", pad, h * 0.72f, accentPaint)
                subPaint.textSize = unit * 0.07f
                drawFittedText(canvas, wx.cityName, pad, h * 0.88f, maxW, subPaint)
            }
            "weather_hourly" -> {
                val topY = maxOf(contentTop + unit * 0.11f, h * 0.34f)
                titlePaint.textSize = unit * 0.115f * scale
                drawFittedText(canvas, "${wx.cityName}  ${wx.tempCelsius.roundToInt()}°C", pad, topY, maxW, titlePaint)
                val hours = wx.hourly.take(5)
                val gap = unit * 0.03f
                val colW = (maxW - gap * maxOf(0, hours.size - 1)) / maxOf(1, hours.size)
                val pillTop = topY + unit * 0.08f
                val pillBottom = h - pad * 0.7f
                hours.forEachIndexed { idx, slot ->
                    val x = pad + idx * (colW + gap)
                    canvas.drawRoundRect(RectF(x, pillTop, x + colW, pillBottom), 12f, 12f, trackPaint)
                    subPaint.textSize = unit * 0.065f
                    canvas.drawText(slot.hourLabel, x + unit * 0.035f, pillTop + (pillBottom - pillTop) * 0.38f, subPaint)
                    accentPaint.textSize = unit * 0.092f
                    canvas.drawText("${slot.tempCelsius.roundToInt()}°", x + unit * 0.035f, pillTop + (pillBottom - pillTop) * 0.78f, accentPaint)
                }
            }
            "weather_weekly" -> {
                titlePaint.textSize = unit * 0.115f * scale
                drawFittedText(canvas, "${wx.cityName} • ${wx.tempCelsius.roundToInt()}°C", pad, pad + titlePaint.textSize, maxW, titlePaint)
                val days = wx.daily.take(5)
                val startY = pad + titlePaint.textSize + h * 0.11f
                val rowStep = ((h - startY - pad * 0.5f) / maxOf(1, days.size)).coerceAtLeast(unit * 0.09f)
                days.forEachIndexed { idx, d ->
                    val y = startY + idx * rowStep
                    subPaint.textSize = unit * 0.068f
                    canvas.drawText(d.dayLabel, pad, y, subPaint)
                    accentPaint.textSize = unit * 0.068f
                    canvas.drawText("${d.minTemp.roundToInt()}° / ${d.maxTemp.roundToInt()}°", w * 0.56f, y, accentPaint)
                }
            }
            "weather_temp_card" -> {
                titlePaint.textSize = unit * 0.28f * scale
                canvas.drawText("${wx.tempCelsius.roundToInt()}°", pad, maxOf(contentTop + unit * 0.26f, h * 0.56f), titlePaint)
                accentPaint.textSize = unit * 0.092f * scale
                drawFittedText(canvas, wx.conditionText, pad, h * 0.74f, maxW, accentPaint)
                subPaint.textSize = unit * 0.068f
                drawFittedText(
                    canvas,
                    "Feels ${wx.feelsLikeCelsius.roundToInt()}° • H:${wx.highTemp.roundToInt()}° L:${wx.lowTemp.roundToInt()}°",
                    pad,
                    h * 0.88f,
                    maxW,
                    subPaint
                )
            }
            "weather_minimal" -> {
                titlePaint.textSize = unit * 0.24f * scale
                canvas.drawText("${wx.tempCelsius.roundToInt()}°", pad, maxOf(contentTop + unit * 0.22f, h * 0.58f), titlePaint)
                accentPaint.textSize = unit * 0.088f
                drawFittedText(canvas, "${wx.conditionText} • ${wx.cityName}", pad, h * 0.83f, maxW, accentPaint)
            }
            else -> { // weather_detailed, weather_animated_cond
                titlePaint.textSize = unit * 0.24f * scale
                canvas.drawText("${wx.tempCelsius.roundToInt()}°", pad, maxOf(contentTop + unit * 0.22f, h * 0.54f), titlePaint)
                accentPaint.textSize = unit * 0.092f * scale
                drawFittedText(canvas, "${wx.conditionText} • ${wx.cityName}", pad, h * 0.72f, maxW, accentPaint)
                if (customization.showSecondaryMetric) {
                    subPaint.textSize = unit * 0.068f
                    drawFittedText(
                        canvas,
                        "Feels ${wx.feelsLikeCelsius.roundToInt()}° • Hum ${wx.humidityPercent}% • ${wx.windKmh.roundToInt()}km/h",
                        pad,
                        h * 0.87f,
                        maxW,
                        subPaint
                    )
                }
            }
        }
    }

    private fun drawBatteryWidget(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        contentTop: Float,
        scale: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sys: RealSystemDataState,
        titlePaint: Paint,
        subPaint: Paint,
        accentPaint: Paint,
        trackPaint: Paint,
        fillPaint: Paint,
        glowTint: Int
    ) {
        val bat = sys.battery
        val maxW = w - pad * 2f
        when (widget.id) {
            "battery_circular" -> {
                val cx = w * 0.5f
                val cy = maxOf(contentTop + unit * 0.30f, h * 0.55f)
                val r = (minOf(w, h - contentTop) * 0.36f).coerceAtLeast(unit * 0.22f)
                val arcBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = unit * 0.06f; color = Color.argb(65, 255, 255, 255)
                }
                val arcFg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = unit * 0.06f; strokeCap = Paint.Cap.ROUND; color = glowTint
                }
                val oval = RectF(cx - r, cy - r, cx + r, cy + r)
                canvas.drawArc(oval, 0f, 360f, false, arcBg)
                canvas.drawArc(oval, -90f, 3.6f * bat.levelPercent, false, arcFg)
                titlePaint.textSize = unit * 0.16f * scale
                val label = "${bat.levelPercent}%"
                val bounds = Rect()
                titlePaint.getTextBounds(label, 0, label.length, bounds)
                canvas.drawText(label, cx - bounds.width() / 2f, cy + bounds.height() / 2f, titlePaint)
            }
            "battery_health" -> {
                titlePaint.textSize = unit * 0.16f * scale
                canvas.drawText(bat.health, pad, maxOf(contentTop + unit * 0.16f, h * 0.48f), titlePaint)
                accentPaint.textSize = unit * 0.095f * scale
                drawFittedText(canvas, "${String.format(Locale.US, "%.1f", bat.temperatureC)}°C • ${bat.voltageMv}mV", pad, h * 0.69f, maxW, accentPaint)
                subPaint.textSize = unit * 0.068f
                drawFittedText(canvas, "${bat.technology} • ${bat.powerSource}", pad, h * 0.86f, maxW, subPaint)
            }
            "battery_stats" -> {
                titlePaint.textSize = unit * 0.22f * scale
                canvas.drawText("${bat.levelPercent}%", pad, maxOf(contentTop + unit * 0.18f, h * 0.48f), titlePaint)
                drawBar(canvas, pad, h * 0.58f, maxW, h * 0.08f, bat.levelPercent / 100f, trackPaint, fillPaint)
                subPaint.textSize = unit * 0.068f
                val ma = bat.currentMa?.let { " • ${it}mA" } ?: ""
                drawFittedText(canvas, "${String.format(Locale.US, "%.1f", bat.temperatureC)}°C • ${bat.voltageMv}mV$ma", pad, h * 0.84f, maxW, subPaint)
            }
            else -> {
                titlePaint.textSize = unit * 0.24f * scale
                canvas.drawText("${bat.levelPercent}%", pad, maxOf(contentTop + unit * 0.20f, h * 0.54f), titlePaint)
                subPaint.textSize = unit * 0.075f * scale
                val ma = bat.currentMa?.let { " • ${it}mA" } ?: ""
                drawFittedText(canvas, "${bat.chargeStatusText}$ma", pad, h * 0.72f, maxW, subPaint)
                if (customization.showSecondaryMetric) {
                    drawBar(canvas, pad, h * 0.80f, maxW, h * 0.08f, bat.levelPercent / 100f, trackPaint, fillPaint)
                }
            }
        }
    }

    private fun drawSystemWidget(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        contentTop: Float,
        scale: Float,
        widget: WidgetItem,
        sys: RealSystemDataState,
        titlePaint: Paint,
        subPaint: Paint,
        accentPaint: Paint,
        trackPaint: Paint,
        fillPaint: Paint
    ) {
        val hw = sys.systemHardware
        val maxW = w - pad * 2f
        when (widget.id) {
            "sys_ram" -> {
                titlePaint.textSize = unit * 0.21f * scale
                canvas.drawText("${hw.ramPercent}%", pad, maxOf(contentTop + unit * 0.18f, h * 0.50f), titlePaint)
                subPaint.textSize = unit * 0.072f
                drawFittedText(canvas, "${hw.ramUsedGb} / ${hw.ramTotalGb} GB RAM", pad, h * 0.70f, maxW, subPaint)
                drawBar(canvas, pad, h * 0.80f, maxW, h * 0.08f, hw.ramPercent / 100f, trackPaint, fillPaint)
            }
            "sys_storage" -> {
                titlePaint.textSize = unit * 0.21f * scale
                canvas.drawText("${hw.storagePercent}%", pad, maxOf(contentTop + unit * 0.18f, h * 0.50f), titlePaint)
                subPaint.textSize = unit * 0.072f
                drawFittedText(canvas, "${hw.storageUsedGb} / ${hw.storageTotalGb} GB Used", pad, h * 0.70f, maxW, subPaint)
                drawBar(canvas, pad, h * 0.80f, maxW, h * 0.08f, hw.storagePercent / 100f, trackPaint, fillPaint)
            }
            "sys_cpu" -> {
                titlePaint.textSize = unit * 0.19f * scale
                canvas.drawText("${hw.cpuCores} Cores", pad, maxOf(contentTop + unit * 0.18f, h * 0.50f), titlePaint)
                accentPaint.textSize = unit * 0.082f
                drawFittedText(canvas, hw.primaryAbi.uppercase(Locale.getDefault()), pad, h * 0.68f, maxW, accentPaint)
                subPaint.textSize = unit * 0.07f
                drawFittedText(canvas, "Uptime ${hw.uptimeFormatted}", pad, h * 0.85f, maxW, subPaint)
            }
            "sys_network", "sys_wifi", "sys_mobile_data" -> {
                titlePaint.textSize = unit * 0.135f * scale
                drawFittedText(canvas, hw.networkType, pad, maxOf(contentTop + unit * 0.14f, h * 0.48f), maxW, titlePaint)
                accentPaint.textSize = unit * 0.105f * scale
                val mbps = if (hw.linkDownKbps > 0) "${hw.linkDownKbps / 1000} Mbps Link" else hw.transportKind
                drawFittedText(canvas, mbps, pad, h * 0.70f, maxW, accentPaint)
                subPaint.textSize = unit * 0.068f
                drawFittedText(canvas, if (hw.isOnline) "Connected & Routable" else "No Active Connection", pad, h * 0.86f, maxW, subPaint)
            }
            "sys_dashboard" -> {
                titlePaint.textSize = unit * 0.105f * scale
                drawFittedText(canvas, hw.deviceModel, pad, pad + titlePaint.textSize, maxW, titlePaint)
                subPaint.textSize = unit * 0.065f
                drawFittedText(canvas, "RAM ${hw.ramPercent}% (${hw.ramUsedGb}/${hw.ramTotalGb}G)", pad, h * 0.35f, maxW, subPaint)
                drawBar(canvas, pad, h * 0.39f, maxW, h * 0.06f, hw.ramPercent / 100f, trackPaint, fillPaint)
                drawFittedText(canvas, "Storage ${hw.storagePercent}% (${hw.storageUsedGb}/${hw.storageTotalGb}G)", pad, h * 0.57f, maxW, subPaint)
                drawBar(canvas, pad, h * 0.61f, maxW, h * 0.06f, hw.storagePercent / 100f, trackPaint, fillPaint)
                accentPaint.textSize = unit * 0.068f
                drawFittedText(
                    canvas,
                    "${hw.cpuCores} Cores • ${String.format(Locale.US, "%.1f", sys.battery.temperatureC)}°C • Up ${hw.uptimeFormatted}",
                    pad,
                    h * 0.84f,
                    maxW,
                    accentPaint
                )
            }
            else -> {
                titlePaint.textSize = unit * 0.11f * scale
                drawFittedText(canvas, hw.deviceModel, pad, maxOf(contentTop + unit * 0.11f, h * 0.36f), maxW, titlePaint)
                subPaint.textSize = unit * 0.07f
                drawFittedText(canvas, hw.androidVersion, pad, h * 0.51f, maxW, subPaint)
                accentPaint.textSize = unit * 0.074f
                drawFittedText(canvas, "RAM ${hw.ramPercent}% • Disk ${hw.storagePercent}% • ${hw.cpuCores} Cores", pad, h * 0.70f, maxW, accentPaint)
                subPaint.textSize = unit * 0.068f
                drawFittedText(canvas, "${hw.networkType} • Up ${hw.uptimeFormatted}", pad, h * 0.85f, maxW, subPaint)
            }
        }
    }

    private fun drawCalendarProductivityWidget(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        contentTop: Float,
        scale: Float,
        widget: WidgetItem,
        sys: RealSystemDataState,
        titlePaint: Paint,
        subPaint: Paint,
        accentPaint: Paint,
        trackPaint: Paint,
        fillPaint: Paint,
        fg: Int
    ) {
        val cal = sys.calendar
        val prod = sys.productivity
        val maxW = w - pad * 2f
        when (widget.id) {
            "cal_month_grid" -> {
                titlePaint.textSize = unit * 0.088f * scale
                drawFittedText(canvas, cal.monthTitle, pad, pad + titlePaint.textSize, maxW, titlePaint)
                val cols = 7
                val cellW = maxW / cols
                val startY = pad + titlePaint.textSize + h * 0.12f
                val rowH = ((h - startY - pad * 0.5f) / 6f).coerceAtLeast(unit * 0.085f)
                for (day in 1..minOf(cal.daysInMonth, 31)) {
                    val idx = day - 1 + cal.firstDayOffset
                    val col = idx % cols
                    val row = idx / cols
                    val cx = pad + col * cellW + cellW * 0.32f
                    val cy = startY + row * rowH
                    if (day == cal.dayOfMonth) {
                        canvas.drawCircle(cx + unit * 0.02f, cy - unit * 0.022f, unit * 0.042f, fillPaint)
                        titlePaint.textSize = unit * 0.052f
                        canvas.drawText(day.toString(), cx, cy, titlePaint)
                    } else {
                        subPaint.textSize = unit * 0.052f
                        canvas.drawText(day.toString(), cx, cy, subPaint)
                    }
                }
            }
            "cal_upcoming_events" -> {
                accentPaint.textSize = unit * 0.078f
                val timing = if (cal.hasPermission && cal.startsInMinutes > 0) "IN ${cal.startsInMinutes} MIN" else "${cal.dayOfWeek.uppercase(Locale.getDefault())} ${cal.dayOfMonth}"
                drawFittedText(canvas, timing, pad, maxOf(contentTop + unit * 0.09f, h * 0.34f), maxW, accentPaint)
                titlePaint.textSize = unit * 0.105f * scale
                drawFittedText(canvas, cal.title, pad, h * 0.57f, maxW, titlePaint)
                subPaint.textSize = unit * 0.068f
                drawFittedText(canvas, "${cal.timeRange} • ${cal.locationOrMeet}", pad, h * 0.80f, maxW, subPaint)
            }
            "prod_todo" -> {
                val done = prod.todos.count { it.isDone }
                accentPaint.textSize = unit * 0.076f
                canvas.drawText("$done / ${prod.todos.size} Completed", pad, maxOf(contentTop + unit * 0.08f, h * 0.34f), accentPaint)
                prod.todos.take(3).forEachIndexed { idx, item ->
                    val y = h * 0.49f + idx * h * 0.135f
                    subPaint.textSize = unit * 0.072f
                    subPaint.color = if (item.isDone) accentPaint.color else fg
                    val mark = if (item.isDone) "[✓]" else "[ ]"
                    drawFittedText(canvas, "$mark ${item.title}", pad, y, maxW, subPaint)
                }
            }
            "prod_quick_notes" -> {
                titlePaint.textSize = unit * 0.08f * scale
                val note = prod.quickNote.ifBlank { "Tap to write note..." }
                drawWrappedLines(canvas, note, pad, maxOf(contentTop + unit * 0.11f, h * 0.42f), maxW, unit * 0.105f, 3, titlePaint)
            }
            "prod_habits" -> {
                val habits = prod.habits.take(3)
                val gap = unit * 0.04f
                val cardW = (maxW - gap * maxOf(0, habits.size - 1)) / maxOf(1, habits.size)
                val topY = maxOf(contentTop + 4f, h * 0.30f)
                val cardH = (h - topY - pad * 1.8f).coerceAtLeast(unit * 0.25f)
                habits.forEachIndexed { idx, habit ->
                    val x = pad + idx * (cardW + gap)
                    canvas.drawRoundRect(RectF(x, topY, x + cardW, topY + cardH), 12f, 12f, trackPaint)
                    accentPaint.textSize = unit * 0.095f
                    canvas.drawText(if (habit.completedToday) "✓" else "○", x + unit * 0.05f, topY + cardH * 0.38f, accentPaint)
                    titlePaint.textSize = unit * 0.068f
                    drawFittedText(canvas, habit.name, x + unit * 0.05f, topY + cardH * 0.68f, cardW - unit * 0.08f, titlePaint)
                    subPaint.textSize = unit * 0.058f
                    canvas.drawText("${habit.streakDays}d", x + unit * 0.05f, topY + cardH * 0.90f, subPaint)
                }
            }
            "prod_pomodoro" -> {
                val mins = prod.pomodoroSecondsLeft / 60
                val secs = prod.pomodoroSecondsLeft % 60
                titlePaint.textSize = unit * 0.23f * scale
                canvas.drawText(String.format(Locale.US, "%02d:%02d", mins, secs), pad, maxOf(contentTop + unit * 0.20f, h * 0.53f), titlePaint)
                subPaint.textSize = unit * 0.072f
                drawFittedText(
                    canvas,
                    if (prod.pomodoroRunning) "Focus Active • Tap Controls" else "Paused • Tap Controls",
                    pad,
                    h * 0.74f,
                    maxW,
                    subPaint
                )
            }
            "prod_screen_time" -> {
                titlePaint.textSize = unit * 0.19f * scale
                drawFittedText(canvas, sys.screenTime.formattedTime, pad, maxOf(contentTop + unit * 0.18f, h * 0.52f), maxW, titlePaint)
                subPaint.textSize = unit * 0.072f
                drawFittedText(canvas, "Top: ${sys.screenTime.topAppName}", pad, h * 0.78f, maxW, subPaint)
            }
            "prod_countdown_event" -> {
                accentPaint.textSize = unit * 0.17f * scale
                canvas.drawText("${prod.countdown.daysRemaining()} Days", pad, maxOf(contentTop + unit * 0.16f, h * 0.55f), accentPaint)
                subPaint.textSize = unit * 0.076f
                drawFittedText(canvas, prod.countdown.label, pad, h * 0.80f, maxW, subPaint)
            }
            "prod_daily_goals" -> {
                val todoFrac = if (prod.todos.isNotEmpty()) prod.todos.count { it.isDone }.toFloat() / prod.todos.size else 0f
                val habitFrac = if (prod.habits.isNotEmpty()) prod.habits.count { it.completedToday }.toFloat() / prod.habits.size else 0f
                val waterFrac = (prod.waterMl.toFloat() / prod.waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
                val rows = listOf(
                    "Tasks ${(todoFrac * 100).roundToInt()}%" to todoFrac,
                    "Habits ${(habitFrac * 100).roundToInt()}%" to habitFrac,
                    "Water ${(waterFrac * 100).roundToInt()}%" to waterFrac
                )
                val startY = maxOf(contentTop + unit * 0.08f, h * 0.34f)
                val step = ((h - startY - pad * 0.6f) / 3f).coerceAtLeast(unit * 0.16f)
                subPaint.textSize = unit * 0.065f
                rows.forEachIndexed { idx, (label, frac) ->
                    val y = startY + idx * step
                    canvas.drawText(label, pad, y, subPaint)
                    drawBar(canvas, pad, y + unit * 0.025f, maxW, unit * 0.042f, frac, trackPaint, fillPaint)
                }
            }
            else -> { // cal_daily_agenda
                titlePaint.textSize = unit * 0.145f * scale
                drawFittedText(canvas, "${cal.dayOfWeek} ${cal.dayOfMonth}", pad, maxOf(contentTop + unit * 0.15f, h * 0.44f), maxW, titlePaint)
                accentPaint.textSize = unit * 0.082f
                drawFittedText(canvas, cal.title, pad, h * 0.65f, maxW, accentPaint)
                subPaint.textSize = unit * 0.07f
                drawFittedText(canvas, cal.timeRange, pad, h * 0.82f, maxW, subPaint)
            }
        }
    }

    private fun drawMusicWidget(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        contentTop: Float,
        scale: Float,
        widget: WidgetItem,
        sys: RealSystemDataState,
        titlePaint: Paint,
        subPaint: Paint,
        accentPaint: Paint,
        trackPaint: Paint,
        fillPaint: Paint,
        fg: Int
    ) {
        val m = sys.media
        val maxW = w - pad * 2f
        when (widget.id) {
            "music_minimal" -> {
                titlePaint.textSize = unit * 0.16f * scale
                canvas.drawText(if (m.isMusicActive) "Active" else "Idle", pad, maxOf(contentTop + unit * 0.16f, h * 0.52f), titlePaint)
                accentPaint.textSize = unit * 0.085f
                drawFittedText(canvas, "Vol ${m.volumePercent}% • ${m.outputDeviceName}", pad, h * 0.78f, maxW, accentPaint)
            }
            "music_audio_output" -> {
                titlePaint.textSize = unit * 0.125f * scale
                drawFittedText(canvas, m.outputDeviceName, pad, maxOf(contentTop + unit * 0.15f, h * 0.48f), maxW, titlePaint)
                subPaint.textSize = unit * 0.075f
                canvas.drawText("Volume ${m.volumePercent}%", pad, h * 0.67f, subPaint)
                drawBar(canvas, pad, h * 0.78f, maxW, h * 0.08f, m.volumePercent / 100f, trackPaint, fillPaint)
            }
            "music_album_art" -> {
                val cx = w * 0.5f
                val cy = maxOf(contentTop + unit * 0.18f, h * 0.40f)
                val r = unit * 0.20f
                val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = unit * 0.03f; color = accentPaint.color
                }
                canvas.drawCircle(cx, cy, r, trackPaint)
                canvas.drawCircle(cx, cy, r, discPaint)
                canvas.drawCircle(cx, cy, r * 0.28f, fillPaint)
                titlePaint.textSize = unit * 0.092f * scale
                drawFittedText(canvas, if (m.isMusicActive) "Playing" else "Vinyl Standby", pad, h * 0.72f, maxW, titlePaint)
                subPaint.textSize = unit * 0.068f
                drawFittedText(canvas, m.outputDeviceName, pad, h * 0.86f, maxW, subPaint)
            }
            else -> {
                // Interactive transport widgets (music_now_playing, music_controls, music_large, music_visualizer, music_cassette)
                val headerY = maxOf(contentTop + unit * 0.11f, h * 0.34f)
                titlePaint.textSize = unit * 0.11f * scale
                val headline = when (widget.id) {
                    "music_cassette" -> if (m.isMusicActive) "Tape Deck • Playing" else "Glass Cassette"
                    "music_visualizer" -> if (m.isMusicActive) "Resonance Active" else "Audio Visualizer"
                    else -> if (m.isMusicActive) "Audio Active" else "Media Ready"
                }
                drawFittedText(canvas, headline, pad, headerY, maxW, titlePaint)
                subPaint.textSize = unit * 0.072f
                drawFittedText(canvas, "${m.outputDeviceName} • Vol ${m.volumePercent}%", pad, headerY + unit * 0.12f, maxW, subPaint)

                if (widget.id == "music_visualizer") {
                    val bars = 10
                    val barW = (maxW * 0.7f) / bars
                    val baseY = h * 0.66f
                    val heights = floatArrayOf(0.35f, 0.72f, 0.50f, 0.90f, 0.62f, 0.84f, 0.46f, 0.78f, 0.55f, 0.40f)
                    for (i in 0 until bars) {
                        val bh = unit * 0.16f * heights[i]
                        val bx = pad + i * (barW + 4f)
                        canvas.drawRoundRect(RectF(bx, baseY - bh, bx + barW * 0.7f, baseY), 6f, 6f, fillPaint)
                    }
                } else if (widget.id == "music_cassette") {
                    val reelY = h * 0.58f
                    canvas.drawCircle(w * 0.34f, reelY, unit * 0.075f, trackPaint)
                    canvas.drawCircle(w * 0.66f, reelY, unit * 0.075f, trackPaint)
                    canvas.drawLine(w * 0.34f, reelY, w * 0.66f, reelY, subPaint)
                }

                // Bottom frosted transport glyphs aligned cleanly with widget_glass_interactive_controls.xml hotspots
                val btnY = h * 0.83f
                accentPaint.textSize = unit * 0.11f
                val leftX = w * 0.21f
                val midX = w * 0.47f
                val rightX = w * 0.73f
                canvas.drawCircle(midX + unit * 0.03f, btnY - unit * 0.035f, unit * 0.088f, trackPaint)
                canvas.drawText("⏮", leftX, btnY, accentPaint)
                titlePaint.textSize = unit * 0.105f
                titlePaint.color = fg
                canvas.drawText(if (m.isMusicActive) "⏸" else "▶", midX, btnY, titlePaint)
                canvas.drawText("⏭", rightX, btnY, accentPaint)
            }
        }
    }

    private fun drawLiquidShowcaseWidget(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        contentTop: Float,
        scale: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sys: RealSystemDataState,
        titlePaint: Paint,
        subPaint: Paint,
        accentPaint: Paint,
        trackPaint: Paint,
        fillPaint: Paint
    ) {
        val maxW = w - pad * 2f
        val (metric, subtitle) = when (widget.id) {
            "liquid_battery_cell" -> "${sys.battery.levelPercent}%" to sys.battery.chargeStatusText
            "liquid_screen_time_beaker" -> sys.screenTime.formattedTime to if (sys.screenTime.hasPermission) "Top: ${sys.screenTime.topAppName}" else "Usage Access optional"
            "liquid_hydro_flask" -> "${sys.productivity.waterMl}ml" to "Goal ${sys.productivity.waterGoalMl}ml • - / +250ml"
            "liquid_mercury_level" -> "${customization.manualTiltAngleDeg.roundToInt()}°" to "${customization.viscosity.label} • Spirit Level"
            "liquid_physics_telemetry" -> "${customization.manualTiltAngleDeg.roundToInt()}°" to "${customization.viscosity.label} • Fluid Physics Lab"
            "liquid_hourglass" -> "${sys.productivity.pomodoroSecondsLeft / 60}m" to "Focus Cycle • ${customization.viscosity.label}"
            else -> "${(customization.manualLiquidLevel * 100).roundToInt()}%" to "${customization.viscosity.label} • Tap to splash"
        }
        titlePaint.textSize = unit * 0.21f * scale
        drawFittedText(canvas, metric, pad, maxOf(contentTop + unit * 0.19f, h * 0.54f), maxW, titlePaint)
        if (customization.showSubtitle) {
            subPaint.textSize = unit * 0.07f
            drawFittedText(canvas, subtitle, pad, h * 0.76f, maxW, subPaint)
        }
        if (widget.id == "liquid_mercury_level") {
            val bubbleTrack = RectF(pad, h * 0.82f, w - pad, h * 0.89f)
            canvas.drawRoundRect(bubbleTrack, 12f, 12f, trackPaint)
            val norm = ((customization.manualTiltAngleDeg / 90f) + 1f) * 0.5f
            val bx = pad + (w - pad * 2f) * norm.coerceIn(0.1f, 0.9f)
            canvas.drawCircle(bx, h * 0.855f, unit * 0.045f, fillPaint)
            accentPaint.textSize = unit * 0.055f
        }
    }

    private fun drawLifestyleWidget(
        context: Context,
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        contentTop: Float,
        scale: Float,
        widget: WidgetItem,
        sys: RealSystemDataState,
        titlePaint: Paint,
        subPaint: Paint,
        accentPaint: Paint,
        trackPaint: Paint,
        fillPaint: Paint
    ) {
        val prod = sys.productivity
        val maxW = w - pad * 2f
        when (widget.id) {
            "life_photo_frame", "life_photo_spotlight" -> {
                val photoFile = UserPreferencesRepository.getCustomPhotoFile(context)
                val bmp = if (photoFile != null && photoFile.exists()) {
                    decodeSampledPhoto(photoFile, width = w.roundToInt(), height = h.roundToInt())
                } else null

                if (bmp != null) {
                    try {
                        drawCenterCroppedBitmap(canvas, bmp, w, h)
                    } finally {
                        bmp.recycle()
                    }
                    if (widget.id == "life_photo_spotlight") {
                        val barTop = h * 0.64f
                        val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = LinearGradient(
                                0f, barTop, 0f, h,
                                Color.TRANSPARENT, Color.argb(185, 0, 0, 0),
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(0f, barTop, w, h, gradPaint)
                        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.WHITE
                            typeface = titlePaint.typeface
                            textSize = unit * 0.088f * scale
                        }
                        drawFittedText(canvas, prod.countdown.label, pad, h - pad * 0.65f, maxW, captionPaint)
                    }
                } else {
                    titlePaint.textSize = unit * 0.11f * scale
                    drawFittedText(canvas, "Photo Frame", pad, h * 0.48f, maxW, titlePaint)
                    subPaint.textSize = unit * 0.072f
                    drawFittedText(canvas, "Pick image in GlassVibe", pad, h * 0.66f, maxW, subPaint)
                }
            }
            "life_water_tracker" -> {
                titlePaint.textSize = unit * 0.19f * scale
                canvas.drawText("${prod.waterMl} ml", pad, maxOf(contentTop + unit * 0.17f, h * 0.50f), titlePaint)
                val frac = prod.waterMl.toFloat() / prod.waterGoalMl.coerceAtLeast(1)
                drawBar(canvas, pad, h * 0.61f, maxW, unit * 0.048f, frac, trackPaint, fillPaint)
                subPaint.textSize = unit * 0.068f
                canvas.drawText("-250ml", w * 0.14f, h * 0.85f, subPaint)
                accentPaint.textSize = unit * 0.068f
                canvas.drawText("Splash", w * 0.43f, h * 0.85f, accentPaint)
                canvas.drawText("+250ml", w * 0.71f, h * 0.85f, accentPaint)
            }
            "life_step_counter", "life_fitness_rings" -> {
                val frac = (prod.stepsToday.toFloat() / prod.stepsGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
                titlePaint.textSize = unit * 0.19f * scale
                val txt = if (prod.hasActivityPermission) "${prod.stepsToday}" else "Sensor Off"
                drawFittedText(canvas, txt, pad, maxOf(contentTop + unit * 0.17f, h * 0.50f), maxW, titlePaint)
                subPaint.textSize = unit * 0.07f
                drawFittedText(
                    canvas,
                    if (prod.hasActivityPermission) "of ${prod.stepsGoal} steps today" else "Tap to allow Activity access",
                    pad,
                    h * 0.69f,
                    maxW,
                    subPaint
                )
                drawBar(canvas, pad, h * 0.80f, maxW, unit * 0.055f, frac, trackPaint, fillPaint)
            }
            "life_crypto_btc" -> {
                val c = sys.crypto
                titlePaint.textSize = unit * 0.165f * scale
                val priceStr = if (c.btcUsd > 0) "$${String.format(Locale.US, "%,.0f", c.btcUsd)}" else "Loading..."
                drawFittedText(canvas, "BTC $priceStr", pad, maxOf(contentTop + unit * 0.15f, h * 0.54f), maxW, titlePaint)
                val changePaint = Paint(accentPaint).apply {
                    color = if (c.btcChange24h >= 0) Color.rgb(157, 157, 157) else Color.rgb(153, 153, 153)
                    textSize = unit * 0.088f
                }
                drawFittedText(
                    canvas,
                    "${String.format(Locale.US, "%+.2f%%", c.btcChange24h)} (24h) • ${c.sourceNote}",
                    pad,
                    h * 0.80f,
                    maxW,
                    changePaint
                )
            }
            "life_crypto_multi" -> {
                val c = sys.crypto
                val coins = listOf(
                    Triple("BTC", c.btcUsd, c.btcChange24h),
                    Triple("ETH", c.ethUsd, c.ethChange24h),
                    Triple("SOL", c.solUsd, c.solChange24h)
                )
                val gap = unit * 0.04f
                val cardW = (maxW - gap * 2f) / 3f
                val topY = maxOf(contentTop + 4f, h * 0.28f)
                val cardH = (h - topY - pad * 1.1f).coerceAtLeast(unit * 0.30f)
                coins.forEachIndexed { idx, (sym, price, chg) ->
                    val x = pad + idx * (cardW + gap)
                    canvas.drawRoundRect(RectF(x, topY, x + cardW, topY + cardH), 12f, 12f, trackPaint)
                    subPaint.textSize = unit * 0.062f
                    canvas.drawText(sym, x + unit * 0.045f, topY + cardH * 0.28f, subPaint)
                    titlePaint.textSize = unit * 0.082f * scale
                    val pText = if (price >= 1000) "$${String.format(Locale.US, "%,.0f", price)}" else "$${String.format(Locale.US, "%.1f", price)}"
                    drawFittedText(canvas, pText, x + unit * 0.045f, topY + cardH * 0.60f, cardW - unit * 0.08f, titlePaint)
                    val chgPaint = Paint(accentPaint).apply {
                        color = if (chg >= 0) Color.rgb(157, 157, 157) else Color.rgb(153, 153, 153)
                        textSize = unit * 0.062f
                    }
                    canvas.drawText(String.format(Locale.US, "%+.1f%%", chg), x + unit * 0.045f, topY + cardH * 0.86f, chgPaint)
                }
            }
            "life_daily_quote", "life_motivation" -> {
                titlePaint.textSize = unit * 0.085f * scale
                drawWrappedLines(canvas, prod.dailyQuote, pad, maxOf(contentTop + unit * 0.12f, h * 0.44f), maxW, unit * 0.112f, 3, titlePaint)
            }
            "life_app_launcher", "life_quick_shortcuts" -> {
                val shortcuts = prod.shortcuts.ifEmpty {
                    listOf(
                        InstalledAppShortcut("com.android.settings", "Settings"),
                        InstalledAppShortcut("com.android.deskclock", "Clock"),
                        InstalledAppShortcut("com.android.calculator2", "Calc")
                    )
                }.take(3)
                val gap = unit * 0.045f
                val pillW = (maxW - gap * maxOf(0, shortcuts.size - 1)) / maxOf(1, shortcuts.size)
                val topY = maxOf(contentTop + 4f, h * 0.34f)
                val pillH = (h - topY - pad).coerceAtLeast(unit * 0.24f)
                shortcuts.forEachIndexed { idx, app ->
                    val x = pad + idx * (pillW + gap)
                    canvas.drawRoundRect(RectF(x, topY, x + pillW, topY + pillH), 14f, 14f, trackPaint)
                    titlePaint.textSize = unit * 0.08f * scale
                    drawFittedText(canvas, app.label, x + unit * 0.04f, topY + pillH * 0.58f, pillW - unit * 0.08f, titlePaint)
                }
            }
            "life_dynamic_bar" -> {
                val dotR = unit * 0.065f
                canvas.drawCircle(pad + dotR, h * 0.5f, dotR, fillPaint)
                val statusText = when {
                    sys.battery.isCharging -> "Charging ${sys.battery.levelPercent}% • ${sys.battery.powerSource}"
                    sys.media.isMusicActive -> "Audio Playing • ${sys.media.outputDeviceName}"
                    prod.pomodoroRunning -> "Focus ${prod.pomodoroSecondsLeft / 60}m left"
                    else -> "${sys.clock.localTime} • ${sys.weather.tempCelsius.roundToInt()}° ${sys.weather.cityName}"
                }
                titlePaint.textSize = unit * 0.125f * scale
                drawFittedText(canvas, statusText, pad + dotR * 2.8f, h * 0.56f, w - pad * 3.5f - unit * 0.25f, titlePaint)
                accentPaint.textSize = unit * 0.105f
                canvas.drawText("${sys.battery.levelPercent}%", w - pad - accentPaint.measureText("${sys.battery.levelPercent}%"), h * 0.56f, accentPaint)
            }
            "life_breathing_calm" -> {
                val cx = w * 0.5f
                val cy = maxOf(contentTop + unit * 0.22f, h * 0.52f)
                val r = unit * 0.22f
                canvas.drawCircle(cx, cy, r, trackPaint)
                val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = unit * 0.025f; color = accentPaint.color
                }
                canvas.drawCircle(cx, cy, r, ring)
                titlePaint.textSize = unit * 0.095f * scale
                val bText = "4•4•4"
                canvas.drawText(bText, cx - titlePaint.measureText(bText) * 0.5f, cy + titlePaint.textSize * 0.35f, titlePaint)
                subPaint.textSize = unit * 0.068f
                drawFittedText(canvas, "Inhale • Hold • Exhale", pad, h * 0.87f, maxW, subPaint)
            }
            else -> { // life_greeting_card
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val greeting = when {
                    hour < 12 -> "Good Morning"
                    hour < 17 -> "Good Afternoon"
                    else -> "Good Evening"
                }
                accentPaint.textSize = unit * 0.085f
                drawFittedText(canvas, "$greeting • ${sys.clock.localDate}", pad, maxOf(contentTop + unit * 0.10f, h * 0.38f), maxW, accentPaint)
                titlePaint.textSize = unit * 0.135f * scale
                drawFittedText(canvas, "${sys.weather.tempCelsius.roundToInt()}° in ${sys.weather.cityName}", pad, h * 0.62f, maxW, titlePaint)
                subPaint.textSize = unit * 0.072f
                drawFittedText(canvas, "Battery ${sys.battery.levelPercent}% • ${sys.battery.chargeStatusText}", pad, h * 0.82f, maxW, subPaint)
            }
        }
    }

    private fun drawDecorativeWidget(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        contentTop: Float,
        scale: Float,
        widget: WidgetItem,
        sys: RealSystemDataState,
        titlePaint: Paint,
        subPaint: Paint,
        accentPaint: Paint,
        trackPaint: Paint,
        fillPaint: Paint
    ) {
        val maxW = w - pad * 2f
        val (title, subtitle) = when (widget.id) {
            "deco_aurora_glass" -> "Northern Light" to "${sys.clock.localTime} • ${sys.clock.localDate}"
            "deco_crystal_clock" -> sys.clock.localTime to "Crystal Facet Watch"
            "deco_liquid_glass_card" -> "Liquid Form" to "Fluid Sculpture"
            "deco_gradient_typo" -> "DREAM IN GLASS" to "${sys.calendar.dayOfWeek} • ${sys.clock.localDate}"
            "deco_minimal_quote" -> "Simplicity is pure clarity." to "Daily Plinth"
            "deco_abstract_art" -> "Geometric" to "Bauhaus Glass"
            "deco_digital_art" -> sys.clock.localTime to "Cyber Horizon"
            "deco_ambient_color" -> "Ambient Mood" to "Frosted Tint"
            "deco_elegant_date" -> "${sys.calendar.dayOfMonth}" to "${sys.calendar.monthTitle} • ${sys.calendar.dayOfWeek}"
            else -> widget.title to "GlassVibe Edition"
        }
        titlePaint.textSize = unit * 0.17f * scale
        drawFittedText(canvas, title, pad, maxOf(contentTop + unit * 0.16f, h * 0.56f), maxW, titlePaint)
        subPaint.textSize = unit * 0.075f
        drawFittedText(canvas, subtitle, pad, h * 0.80f, maxW, subPaint)
    }

    private fun drawGamesWidget(
        context: Context,
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        contentTop: Float,
        scale: Float,
        widget: WidgetItem,
        titlePaint: Paint,
        subPaint: Paint,
        accentPaint: Paint,
        trackPaint: Paint
    ) {
        val maxW = w - pad * 2f
        val gId = widget.gameId ?: "game_2048"
        val game = com.aagstudios.glassvibe.games.GameRegistry.findById(gId)
        val stats = com.aagstudios.glassvibe.repository.GameProgressRepository.getStats(context, gId)
        titlePaint.textSize = unit * 0.145f * scale
        drawFittedText(canvas, game?.title ?: widget.title, pad, maxOf(contentTop + unit * 0.14f, h * 0.50f), maxW, titlePaint)
        accentPaint.textSize = unit * 0.078f
        val statLine = if (stats.bestScore > 0) "Best ${stats.bestScore} • Lv ${stats.highestLevel}" else "Tap to Play"
        drawFittedText(canvas, statLine, pad, h * 0.72f, maxW, accentPaint)
    }

    internal fun decodeSampledPhoto(file: File, width: Int, height: Int): Bitmap? {
        return try {
            val reqW = width.coerceAtLeast(120)
            val reqH = height.coerceAtLeast(80)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var inSampleSize = 1
            while ((bounds.outHeight / (inSampleSize * 2)) >= reqH &&
                (bounds.outWidth / (inSampleSize * 2)) >= reqW
            ) {
                inSampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                this.inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    internal fun drawCenterCroppedBitmap(canvas: Canvas, bmp: Bitmap, dstW: Float, dstH: Float) {
        val srcW = bmp.width.toFloat()
        val srcH = bmp.height.toFloat()
        if (srcW <= 0f || srcH <= 0f) return
        val dstRatio = dstW / dstH
        val srcRatio = srcW / srcH
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = srcH * dstRatio
            val left = ((srcW - cropW) * 0.5f).roundToInt()
            Rect(left, 0, (left + cropW).roundToInt().coerceAtMost(bmp.width), bmp.height)
        } else {
            val cropH = srcW / dstRatio
            val top = ((srcH - cropH) * 0.5f).roundToInt()
            Rect(0, top, bmp.width, (top + cropH).roundToInt().coerceAtMost(bmp.height))
        }
        canvas.drawBitmap(bmp, srcRect, RectF(0f, 0f, dstW, dstH), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawFittedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: Paint
    ) {
        if (text.isEmpty() || maxWidth <= 8f) return
        if (paint.measureText(text) <= maxWidth) {
            canvas.drawText(text, x, y, paint)
            return
        }
        val ellipsis = "…"
        var low = 0
        var high = text.length
        while (low < high) {
            val mid = (low + high + 1) / 2
            val candidate = text.substring(0, mid) + ellipsis
            if (paint.measureText(candidate) <= maxWidth) {
                low = mid
            } else {
                high = mid - 1
            }
        }
        val clipped = if (low > 0) text.substring(0, low) + ellipsis else ellipsis
        canvas.drawText(clipped, x, y, paint)
    }

    private fun drawWrappedLines(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        maxLines: Int,
        paint: Paint
    ) {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val next = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(next) <= maxWidth) {
                current = next
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
                if (lines.size >= maxLines) break
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(current)
        }
        lines.take(maxLines).forEachIndexed { idx, line ->
            drawFittedText(canvas, line, x, startY + idx * lineHeight, maxWidth, paint)
        }
    }

    private fun drawBar(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        fraction: Float,
        trackPaint: Paint,
        fillPaint: Paint
    ) {
        canvas.drawRoundRect(RectF(x, y, x + width, y + height), 10f, 10f, trackPaint)
        val fillW = (width * fraction.coerceIn(0.04f, 1f))
        canvas.drawRoundRect(RectF(x, y, x + fillW, y + height), 10f, 10f, fillPaint)
    }
}
