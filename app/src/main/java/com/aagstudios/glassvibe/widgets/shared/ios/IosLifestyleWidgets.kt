package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Lifestyle and personal widgets rendered in the iOS kit visual language.
 */
object IosLifestyleWidgets {

    private val scratchRect = ThreadLocal.withInitial { RectF() }
    private val cryptoPath = ThreadLocal.withInitial { Path() }
    private val cryptoPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val breathPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }

    fun draw(
        canvas: Canvas,
        f: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        val tokens = f.tokens
        val prod = sysData.productivity
        val crypto = sysData.crypto
        val badge = when (widgetId) {
            "life_crypto_btc", "life_crypto_multi" -> "LIVE"
            "life_personal_info" -> prod.personalCard.statusBadge.uppercase(Locale.US)
            "life_water_tracker" ->
                "${(prod.waterMl * 100 / prod.waterGoalMl.coerceAtLeast(1)).coerceAtMost(100)}%"
            "life_photo_frame", "life_photo_spotlight" -> "PHOTO"
            else -> "GLASSVIBE"
        }
        val exemptHeader = widgetId == "life_photo_frame" || widgetId == "life_dynamic_bar" || f.isShort
        val showHeader = customization.showHeader && !exemptHeader
        if (showHeader) {
            IosKit.text(
                canvas, "LIFESTYLE", f.left, f.top + f.ch * 0.09f, f.cw * 0.62f,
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
            "life_photo_frame" -> {
                val ring = minOf(f.unit * 0.20f, bodyH * 0.34f)
                IosKit.glyph(canvas, SharedGlyph.SPARKLE, f.cx, midY, ring, tokens, tokens.glowTint, tokens.secondaryTint)
            }

            "life_photo_spotlight" -> {
                val bar = scratchRect.get().apply { set(f.left, f.bottom - f.unit * 0.16f, f.right, f.bottom) }
                IosKit.panel(canvas, bar, tokens, bar.height() * 0.45f, tokens.glowTint)
                val p = tp(
                    f, (bar.height() * 0.44f).coerceIn(9f, 15f), tokens.fgPrimary, true,
                    Paint.Align.CENTER, 0f, 8f, 16f
                )
                IosKit.text(canvas, prod.personalCard.displayName, bar.centerX(), bar.centerY() + p.textSize * 0.34f, bar.width() - 14f, p)
            }

            "life_daily_quote", "life_motivation" -> {
                val quote = prod.dailyQuote
                val quoteP = tp(f, f.ch * 0.18f, tokens.glowTint, true, f.tokens.paintAlign, 0f, 14f, 30f)
                    .apply { textAlign = Paint.Align.LEFT }
                canvas.drawText("“", f.left, bodyTop + quoteP.textSize * 0.85f, quoteP)
                val lineH = (f.unit * 0.095f * tokens.textScale).coerceIn(9.5f, 19f)
                val tp = tp(f, lineH, tokens.fgPrimary, true, tokens.paintAlign, 0f, 9.5f, 19f)
                val qTop = bodyTop + f.unit * 0.10f + lineH
                IosKit.text(canvas, quote.take(36), ax, qTop, f.cw, tp)
                if (quote.length > 36) {
                    IosKit.text(canvas, quote.drop(36), ax, qTop + lineH * 1.35f, f.cw, tp)
                }
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas,
                        if (widgetId == "life_motivation") "Daily Momentum" else "Daily Reflection",
                        ax, f.bottom - f.unit * 0.02f, f.cw,
                        tp(f, f.unit * 0.068f, tokens.fgSecondary, true, tokens.paintAlign, 0f, 8f, 14f)
                    )
                }
            }

            "life_daily_progress" -> {
                val ringR = minOf(f.unit * 0.21f, bodyH * 0.44f)
                val cx = f.right - ringR
                val cy = midY
                val stepFrac = (prod.stepsToday / prod.stepsGoal.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 1f)
                val goalFrac = (prod.dailyGoalsCompleted / prod.dailyGoalsTotal.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 1f)
                val waterFrac = (prod.waterMl / prod.waterGoalMl.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 1f)
                val stroke = ringR * 0.16f
                IosMetricDraw.ring(canvas, cx, cy, ringR, stroke, stepFrac, tokens, tokens.glowTint)
                IosMetricDraw.ring(canvas, cx, cy, ringR * 0.72f, stroke, goalFrac, tokens, tokens.secondaryTint)
                IosMetricDraw.ring(canvas, cx, cy, ringR * 0.45f, stroke, waterFrac, tokens, tokens.primaryTint)
                val avail = (cx - ringR - f.left - f.unit * 0.06f).coerceAtLeast(f.cw * 0.48f)
                val tx = when (tokens.paintAlign) {
                    Paint.Align.LEFT -> f.left
                    Paint.Align.RIGHT -> f.left + avail
                    else -> f.left + avail * 0.5f
                }
                IosKit.text(
                    canvas, "${prod.dailyGoalsCompleted}/${prod.dailyGoalsTotal}",
                    tx, bodyTop + bodyH * 0.46f, avail,
                    tp(f, f.unit * 0.19f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 13f, 34f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, "${prod.waterMl}ml • ${prod.stepsGoal} goal",
                        tx, bodyTop + bodyH * 0.78f, avail,
                        tp(f, f.unit * 0.08f, IosKit.accentText(tokens), true, tokens.paintAlign, 0f, 8.5f, 15f)
                    )
                }
            }

            "life_water_tracker" -> {
                val ctrlH = if (!f.isShort) f.unit * 0.17f else 0f
                val contentBottom = if (ctrlH > 0f) f.bottom - ctrlH - f.unit * 0.03f else f.bottom
                val h2 = (contentBottom - bodyTop).coerceAtLeast(8f)
                IosKit.text(
                    canvas, "${prod.waterMl} ml", ax, bodyTop + h2 * 0.54f, f.cw,
                    tp(f, f.unit * 0.21f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 14f, 38f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, "Target ${prod.waterGoalMl} ml", ax, bodyTop + h2 * 0.84f, f.cw,
                        tp(f, f.unit * 0.082f, tokens.fgSecondary, true, tokens.paintAlign, 0f, 8.5f, 16f)
                    )
                }
                if (ctrlH > 0f) {
                    val top = f.bottom - ctrlH
                    val gap = f.unit * 0.036f
                    val bw = (f.cw - gap * 2f) / 3f
                    listOf("-250", "Splash", "+250").forEachIndexed { idx, label ->
                        val rect = scratchRect.get().apply {
                            set(f.left + idx * (bw + gap), top, f.left + idx * (bw + gap) + bw, f.bottom)
                        }
                        IosKit.panel(canvas, rect, tokens, rect.height() * 0.45f, if (idx == 1) tokens.glowTint else null)
                        val p = tp(
                            f, (ctrlH * 0.44f).coerceIn(8.5f, 14f),
                            tokens.fgPrimary,
                            true, Paint.Align.CENTER, 0f, 8f, 16f
                        )
                        IosKit.text(canvas, label, rect.centerX(), rect.centerY() + p.textSize * 0.34f, rect.width() - 6f, p)
                    }
                }
            }

            "life_crypto_btc", "life_crypto_multi" -> {
                val coins = if (widgetId == "life_crypto_btc") {
                    listOf(Triple("BTC", crypto.btcUsd, crypto.btcChange24h))
                } else {
                    listOf(
                        Triple("BTC", crypto.btcUsd, crypto.btcChange24h),
                        Triple("ETH", crypto.ethUsd, crypto.ethChange24h),
                        Triple("SOL", crypto.solUsd, crypto.solChange24h)
                    )
                }
                val gap = f.unit * 0.032f
                val tileW = (f.cw - gap * (coins.size - 1)) / coins.size
                val tileTop = bodyTop
                val tileH = (bodyBottom - tileTop).coerceAtLeast(28f)
                coins.forEachIndexed { idx, (sym, price, chg) ->
                    val rect = scratchRect.get().apply {
                        set(f.left + idx * (tileW + gap), tileTop, f.left + idx * (tileW + gap) + tileW, tileTop + tileH)
                    }
                    IosKit.panel(canvas, rect, tokens, f.unit * 0.06f, if (idx == 0) tokens.glowTint else null)
                    val inPad = f.unit * 0.045f
                    val trendColor = if (chg >= 0) {
                        if (tokens.isDark) Color.rgb(52, 211, 153) else Color.rgb(5, 122, 85)
                    } else {
                        if (tokens.isDark) Color.rgb(251, 113, 133) else Color.rgb(190, 24, 60)
                    }
                    val symSize = (f.unit * 0.068f).coerceIn(8f, 14f)
                    val symP = tp(f, symSize, tokens.fgSecondary, true, Paint.Align.LEFT, 0f, 8f, 14f)
                    val priceSize = (f.unit * (if (coins.size == 1) 0.18f else 0.092f) * tokens.textScale).coerceIn(9.5f, 32f)
                    val priceP = tp(f, priceSize, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, 9.5f, 32f)
                    val chgP = tp(f, symSize, trendColor, true, Paint.Align.LEFT, 0f, 8f, 14f)
                    val textW = (rect.width() - inPad * 2f).coerceAtLeast(12f)

                    val sparkPath = cryptoPath.get().apply { reset() }
                    val sx0 = rect.left + rect.width() * 0.52f
                    val sxW = rect.width() * 0.36f
                    val syBase = rect.top + symP.textSize * 1.35f
                    val offsets = if (chg >= 0) floatArrayOf(0.8f, 0.6f, 0.7f, 0.3f, 0.1f) else floatArrayOf(0.2f, 0.4f, 0.3f, 0.7f, 0.9f)
                    offsets.forEachIndexed { si, oy ->
                        val px = sx0 + sxW * (si / 4f)
                        val py = syBase + oy * 9f
                        if (si == 0) sparkPath.moveTo(px, py) else sparkPath.lineTo(px, py)
                    }
                    canvas.drawPath(
                        sparkPath,
                        cryptoPaint.get().apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 1.6f
                            strokeCap = Paint.Cap.ROUND
                            color = WidgetVisualTokens.withAlpha(trendColor, 185)
                        }
                    )
                    IosKit.text(canvas, sym, rect.left + inPad, rect.top + symP.textSize * 1.5f, textW, symP)
                    val priceStr = if (price > 0) "$${price.roundToInt()}" else "--"
                    IosKit.text(canvas, priceStr, rect.left + inPad, rect.centerY() + priceP.textSize * 0.36f, textW, priceP)
                    val chgStr = "${if (chg >= 0) "+" else ""}${"%.1f".format(Locale.US, chg)}%"
                    IosKit.text(canvas, chgStr, rect.left + inPad, rect.bottom - inPad, textW, chgP)
                }
            }

            "life_app_launcher", "life_quick_shortcuts" -> {
                val shortcuts = prod.shortcuts.take(3).ifEmpty {
                    listOf(
                        InstalledAppShortcut("settings", "Settings"),
                        InstalledAppShortcut("clock", "Clock"),
                        InstalledAppShortcut("studio", "Studio")
                    )
                }
                val gap = f.unit * 0.04f
                val cw = (f.cw - gap * (shortcuts.size - 1)) / shortcuts.size
                val ch = bodyH.coerceIn(24f, f.unit * 0.42f)
                val top = bodyTop + (bodyH - ch) * 0.5f
                shortcuts.forEachIndexed { idx, sc ->
                    val rect = scratchRect.get().apply { set(f.left + idx * (cw + gap), top, f.left + idx * (cw + gap) + cw, top + ch) }
                    IosKit.panel(canvas, rect, tokens, f.unit * 0.07f, if (idx == 2) tokens.glowTint else null)
                    val p = tp(
                        f, (f.unit * 0.076f * tokens.textScale).coerceIn(8.5f, 15f), tokens.fgPrimary,
                        true, Paint.Align.CENTER, 0f, 8f, 16f
                    )
                    IosKit.text(canvas, sc.label, rect.centerX(), rect.centerY() + p.textSize * 0.34f, rect.width() - 10f, p)
                }
            }

            "life_dynamic_bar" -> {
                IosKit.text(
                    canvas, "${sysData.clock.localTime}  •  ${sysData.battery.levelPercent}%",
                    ax, bodyTop + bodyH * 0.56f, f.cw,
                    tp(f, f.unit * 0.14f * tokens.textScale, tokens.fgPrimary, true, tokens.paintAlign, 0f, 11f, 24f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, "${sysData.weather.conditionText} • ${prod.stepsToday} steps",
                        ax, bodyTop + bodyH * 0.84f, f.cw,
                        tp(f, f.unit * 0.074f * tokens.textScale, IosKit.accentText(tokens), true, tokens.paintAlign, 0f, 8f, 14f)
                    )
                }
            }

            "life_breathing_calm" -> {
                val r = minOf(f.unit * 0.21f, bodyH * 0.42f)
                val cx = f.right - r
                val cy = midY
                val petalP = breathPaint.get().apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = tokens.glowTint
                }
                canvas.drawCircle(cx, cy, r, petalP)
                petalP.color = tokens.secondaryTint
                canvas.drawCircle(cx, cy, r * 0.66f, petalP)
                petalP.style = Paint.Style.FILL
                petalP.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 130)
                canvas.drawCircle(cx, cy, r * 0.30f, petalP)
                IosKit.text(
                    canvas, "4 • 4 • 4", ax, bodyTop + bodyH * 0.52f, f.cw * 0.58f,
                    tp(f, f.unit * 0.16f * tokens.textScale, tokens.fgPrimary, true, tokens.paintAlign, 0f, 12f, 28f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, "Breathe In • Calm", ax, bodyTop + bodyH * 0.80f, f.cw * 0.58f,
                        tp(f, f.unit * 0.078f * tokens.textScale, tokens.fgSecondary, true, tokens.paintAlign, 0f, 8f, 15f)
                    )
                }
            }

            else -> {
                // life_greeting_card, life_personal_info
                val monogramR = minOf(f.unit * 0.14f, bodyH * 0.26f)
                val mx = f.left + monogramR
                val my = midY
                val tile = scratchRect.get().apply { set(mx - monogramR, my - monogramR, mx + monogramR, my + monogramR) }
                IosKit.panel(canvas, tile, tokens, monogramR, tokens.glowTint)
                val initials = prod.personalCard.displayName.split(" ")
                    .mapNotNull { it.firstOrNull() }.take(2).joinToString("").uppercase(Locale.US)
                val mp = tp(
                    f, monogramR * 0.9f, tokens.glowTint, true, Paint.Align.CENTER, 0f, 8f, 60f
                )
                canvas.drawText(initials.ifBlank { "GV" }, mx, my + mp.textSize * 0.36f, mp)

                val tx = mx + monogramR + f.unit * 0.06f
                val avail = (f.right - tx).coerceAtLeast(24f)
                val head = if (widgetId == "life_greeting_card") {
                    "Hello, ${prod.personalCard.displayName.substringBefore(" ")}"
                } else {
                    prod.personalCard.displayName
                }
                IosKit.text(
                    canvas, head, tx, my - f.unit * 0.01f, avail,
                    tp(f, f.unit * 0.135f * tokens.textScale, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, 11f, 24f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, prod.personalCard.roleTitle, tx, my + f.unit * 0.10f, avail,
                        tp(f, f.unit * 0.078f * tokens.textScale, tokens.fgSecondary, true, Paint.Align.LEFT, 0f, 8f, 15f)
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
