package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.SystemClock
import android.text.TextPaint
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Lifestyle and personal widgets rendered in the iOS kit visual language.
 */
object IosLifestyleWidgets {

    private val scratchRect = ThreadLocal.withInitial { RectF() }
    private val vesselRect = ThreadLocal.withInitial { RectF() }
    private val scrimPath = ThreadLocal.withInitial { Path() }
    private val scrimPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val vesselPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val bubblePaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val barRect = ThreadLocal.withInitial { RectF() }
    private val barPath = ThreadLocal.withInitial { Path() }
    private val barFillPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val barRimPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val barDotPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val cryptoPath = ThreadLocal.withInitial { Path() }
    private val cryptoPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val breathPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }

    private const val BAR_MODE_NONE = -1
    private const val BAR_MODE_MEDIA = 0
    private const val BAR_MODE_TIMER = 1
    private const val BAR_MODE_STOPWATCH = 2
    private const val BAR_MODE_FOCUS = 3
    private const val BAR_MODE_CLOCK = 4

    /** Cached Dynamic Island strings; rebuilt only when a shown state value changes. */
    private class BarState {
        var mode = BAR_MODE_NONE
        var i1 = 0
        var i2 = 0
        var i3 = 0
        var b1 = false
        var b2 = false
        var s1 = ""
        var s2 = ""
        var s3 = ""
        var main = ""
        var sub = ""
        var widthFactor = 0.94f
    }

    private val barStates = ThreadLocal.withInitial { HashMap<Int, BarState>() }

    internal data class DynamicBarPreview(
        val mode: String,
        val main: String,
        val sub: String,
        val widthFactor: Float
    )

    internal fun previewBarState(id: Int, sysData: RealSystemDataState): DynamicBarPreview {
        val st = refreshBarState(id, sysData)
        val mode = when (st.mode) {
            BAR_MODE_MEDIA -> "media"
            BAR_MODE_TIMER -> "timer"
            BAR_MODE_STOPWATCH -> "stopwatch"
            BAR_MODE_FOCUS -> "focus"
            BAR_MODE_CLOCK -> "clock"
            else -> "none"
        }
        return DynamicBarPreview(mode, st.main, st.sub, st.widthFactor)
    }

    fun draw(
        canvas: Canvas,
        f: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        wavePhase: Float? = null,
        tiltDeg: Float = 0f,
        appWidgetId: Int = 0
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
                val vessel = vesselRect.get()!!
                waterVesselBounds(f, bodyTop, contentBottom, vessel)
                // Translucent readability wash over the card, with a transparent cutout so the
                // animated liquid wave reads as fluid only inside the glass vessel.
                val wash = if (tokens.isDark) Color.argb(72, 10, 8, 20) else Color.argb(84, 252, 248, 255)
                val cardRect = com.aagstudios.glassvibe.widgets.shared.SharedWidgetShellRenderer
                    .computeCardRect(f.width, f.height, true)
                val cardRadius = com.aagstudios.glassvibe.widgets.shared.SharedWidgetShellRenderer
                    .computeCornerRadius(f.width, f.height, customization)
                val path = scrimPath.get()!!
                path.reset()
                path.fillType = Path.FillType.EVEN_ODD
                path.addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW)
                path.addOval(vessel, Path.Direction.CW)
                val scrim = scrimPaint.get()!!
                scrim.reset()
                scrim.isAntiAlias = true
                scrim.style = Paint.Style.FILL
                scrim.color = wash
                canvas.save()
                canvas.clipPath(path)
                canvas.drawRect(cardRect, scrim)
                canvas.restore()
                drawVesselChrome(canvas, vessel, tokens)
                val textRight = (vessel.left - f.unit * 0.07f).coerceAtLeast(f.left + f.cw * 0.30f)
                val textW = (textRight - f.left).coerceAtLeast(24f)
                val tx = when (tokens.paintAlign) {
                    Paint.Align.LEFT -> f.left
                    Paint.Align.RIGHT -> textRight
                    else -> f.left + textW * 0.5f
                }
                IosKit.text(
                    canvas, "${prod.waterMl} ml", tx, bodyTop + h2 * 0.54f, textW,
                    tp(f, f.unit * 0.19f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 12f, 34f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, "Target ${prod.waterGoalMl} ml", tx, bodyTop + h2 * 0.84f, textW,
                        tp(f, f.unit * 0.076f, tokens.fgSecondary, true, tokens.paintAlign, 0f, 8f, 15f)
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
                drawDynamicBar(canvas, f, customization, sysData, wavePhase ?: 0.65f, tiltDeg, appWidgetId)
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

    /** Computes the shared glass vessel bounds for the water tracker (draw + dynamics). */
    private fun waterVesselBounds(f: IosFrame, bodyTop: Float, contentBottom: Float, out: RectF) {
        val bodyH = (contentBottom - bodyTop).coerceAtLeast(8f)
        val d = minOf(bodyH * 0.94f, f.cw * 0.42f)
        val cx = f.right - d * 0.5f
        val cy = bodyTop + bodyH * 0.5f
        out.set(cx - d * 0.5f, cy - d * 0.5f, cx + d * 0.5f, cy + d * 0.5f)
    }

    private fun drawVesselChrome(canvas: Canvas, vessel: RectF, tokens: WidgetVisualTokens) {
        val paint = vesselPaint.get()!!
        paint.reset()
        paint.isAntiAlias = true
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (vessel.width() * 0.045f).coerceIn(1.6f, 4.5f)
        paint.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 190)
        canvas.drawOval(vessel, paint)
        paint.strokeWidth = (vessel.width() * 0.018f).coerceIn(1f, 2f)
        paint.color = Color.argb(if (tokens.isDark) 110 else 150, 255, 255, 255)
        val inset = vessel.width() * 0.11f
        canvas.drawArc(
            vessel.left + inset, vessel.top + inset, vessel.right - inset, vessel.bottom - inset,
            -160f, 62f, false, paint
        )
        // Rim base highlight
        paint.color = WidgetVisualTokens.withAlpha(tokens.primaryTint, 200)
        val baseInset = vessel.width() * 0.22f
        canvas.drawArc(
            vessel.left + baseInset, vessel.bottom - vessel.height() * 0.12f,
            vessel.right - baseInset, vessel.bottom - vessel.height() * 0.005f,
            15f, 150f, false, paint
        )
    }

    /**
     * Allocation-free per-frame dynamics for lifestyle widget vessels. Runs over the rendered
     * liquid wave and never writes into the cached overlay bitmap.
     */
    fun drawDynamics(
        canvas: Canvas,
        f: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        wavePhase: Float,
        tiltDeg: Float
    ) {
        if (widgetId != "life_water_tracker") return
        val tokens = f.tokens
        val prod = sysData.productivity
        val ctrlH = if (!f.isShort) f.unit * 0.17f else 0f
        val contentBottom = if (ctrlH > 0f) f.bottom - ctrlH - f.unit * 0.03f else f.bottom
        val showHeader = customization.showHeader && !f.isShort
        val bodyTop = if (showHeader) f.top + f.ch * 0.18f else f.top
        val vessel = vesselRect.get()!!
        waterVesselBounds(f, bodyTop, contentBottom, vessel)
        val d = vessel.width()
        val frac = (prod.waterMl.toFloat() / prod.waterGoalMl.coerceAtLeast(1).toFloat()).coerceIn(0f, 1.25f)
        val path = scrimPath.get()!!
        path.reset()
        path.addOval(vessel, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(path)
        val paint = bubblePaint.get()!!
        paint.reset()
        paint.isAntiAlias = true
        paint.style = Paint.Style.FILL
        // Meniscus glint at the fluid surface
        val innerH = d * 0.86f
        val surfaceY = vessel.bottom - d * 0.07f - innerH * frac.coerceIn(0f, 1f)
        val shimmer = 0.55f + 0.45f * sin(wavePhase * 2f)
        paint.color = Color.argb((120 * shimmer).toInt().coerceIn(0, 255), 255, 255, 255)
        val gx = vessel.left + d * (0.30f + 0.05f * sin(wavePhase))
        canvas.drawOval(
            gx - d * 0.16f, surfaceY - d * 0.025f,
            gx + d * 0.16f, surfaceY + d * 0.025f, paint
        )
        // Rising bubbles (3 deterministic lanes, phase driven)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (d * 0.022f).coerceIn(1f, 2.4f)
        for (i in 0..2) {
            val lane = 0.36f + i * 0.16f
            val speed = 0.55f + i * 0.17f
            val t = ((wavePhase * speed + i * 0.37f) % 6.2831855f + 6.2831855f) % 6.2831855f / 6.2831855f
            val bx = vessel.left + d * (lane + 0.05f * sin(wavePhase * 1.7f + i * 2.1f))
            val by = vessel.bottom - d * 0.10f - t * (innerH * frac.coerceIn(0f, 1f))
            val r = d * (0.035f + i * 0.012f)
            paint.color = Color.argb(((90 + 60 * (1f - t)) * shimmer).toInt().coerceIn(0, 255), 235, 245, 255)
            canvas.drawCircle(bx, by, r, paint)
        }
        // Top-left specular sheen
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(if (tokens.isDark) 46 else 70, 255, 255, 255)
        val sy = vessel.top + d * 0.20f
        canvas.drawOval(gx - d * 0.22f, sy - d * 0.075f, gx - d * 0.02f, sy + d * 0.045f, paint)
        canvas.restore()
    }

    private fun refreshBarState(id: Int, sysData: RealSystemDataState): BarState {
        val map = barStates.get()!!
        var st = map[id]
        if (st == null) {
            st = BarState()
            map[id] = st
        }
        val media = sysData.media
        val timer = sysData.timer
        val sw = sysData.stopwatch
        val pomo = sysData.productivity.pomodoro
        val nowElapsed = SystemClock.elapsedRealtime()
        val swSec = (sw.accumulatedMs / 1000L +
            if (sw.isRunning) ((nowElapsed - sw.startedAtElapsedMs) / 1000L).coerceAtLeast(0L) else 0L).toInt()
        val timerTotal = timer.totalSeconds
        val pomoTotal = pomo.durationMinutes * 60
        val timerActive = timer.isRunning || timer.isFinished || timer.remainingSeconds != timerTotal
        val focusActive = pomo.isRunning || pomo.remainingSeconds != pomoTotal || pomo.completedSessionsToday > 0
        if (media.isPlaying || media.isMusicActive) {
            val title = media.title
            val artist = media.artist
            if (st.mode != BAR_MODE_MEDIA || st.s1 != title || st.s2 != artist || st.b1 != media.isPlaying) {
                st.mode = BAR_MODE_MEDIA
                st.s1 = title
                st.s2 = artist
                st.b1 = media.isPlaying
                if (title.isNotBlank()) {
                    st.main = title
                    st.sub = when {
                        media.isPlaying && artist.isNotBlank() -> artist
                        media.isPlaying -> "Now Playing"
                        else -> "Paused"
                    }
                } else {
                    st.main = "Media"
                    st.sub = if (media.isPlaying) "Now Playing" else "Paused"
                }
                st.widthFactor = if (media.isPlaying) 1f else 0.93f
            }
        } else if (timerActive) {
            val rem = timer.remainingSeconds.coerceAtLeast(0)
            if (st.mode != BAR_MODE_TIMER || st.i1 != rem || st.b1 != timer.isRunning || st.b2 != timer.isFinished) {
                st.mode = BAR_MODE_TIMER
                st.i1 = rem
                st.b1 = timer.isRunning
                st.b2 = timer.isFinished
                st.main = if (timer.isFinished) "Time's up" else String.format(Locale.US, "%02d:%02d", rem / 60, rem % 60)
                st.sub = when {
                    timer.isFinished -> "Timer"
                    timer.isRunning -> "Timer • Running"
                    else -> "Timer • Paused"
                }
                st.widthFactor = if (timer.isRunning) 0.97f else 0.92f
            }
        } else if (sw.isRunning || sw.accumulatedMs > 0L) {
            if (st.mode != BAR_MODE_STOPWATCH || st.i1 != swSec || st.b1 != sw.isRunning) {
                st.mode = BAR_MODE_STOPWATCH
                st.i1 = swSec
                st.b1 = sw.isRunning
                st.main = if (swSec >= 3600) {
                    String.format(Locale.US, "%d:%02d:%02d", swSec / 3600, (swSec % 3600) / 60, swSec % 60)
                } else {
                    String.format(Locale.US, "%02d:%02d", swSec / 60, swSec % 60)
                }
                st.sub = if (sw.isRunning) "Stopwatch" else "Stopwatch • Paused"
                st.widthFactor = if (sw.isRunning) 0.96f else 0.92f
            }
        } else if (focusActive) {
            val rem = pomo.remainingSeconds.coerceAtLeast(0)
            if (st.mode != BAR_MODE_FOCUS || st.i1 != rem || st.b1 != pomo.isRunning) {
                st.mode = BAR_MODE_FOCUS
                st.i1 = rem
                st.b1 = pomo.isRunning
                st.main = String.format(Locale.US, "%02d:%02d", rem / 60, rem % 60)
                st.sub = if (pomo.isRunning) "Focus" else "Focus • Paused"
                st.widthFactor = if (pomo.isRunning) 0.95f else 0.91f
            }
        } else {
            val time = sysData.clock.localTime
            val lvl = sysData.battery.levelPercent
            val steps = sysData.productivity.stepsToday
            if (st.mode != BAR_MODE_CLOCK || st.s1 != time || st.i1 != lvl || st.i2 != steps) {
                st.mode = BAR_MODE_CLOCK
                st.s1 = time
                st.i1 = lvl
                st.i2 = steps
                st.main = time
                st.sub = "$lvl% • $steps steps"
                st.widthFactor = 0.90f
            }
        }
        return st
    }

    /**
     * Dynamic Island style pill. Near-black glass pill, white text in both dark and light mode,
     * accent dot with pulsing ring. Pill width/height breathe with the state and wave phase.
     */
    private fun drawDynamicBar(
        canvas: Canvas,
        f: IosFrame,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        wavePhase: Float,
        tiltDeg: Float,
        appWidgetId: Int
    ) {
        val tokens = f.tokens
        val state = refreshBarState(appWidgetId, sysData)
        val pulse = sin(wavePhase)
        val pillW = (f.cw * (0.90f + 0.035f * pulse) * state.widthFactor)
            .coerceIn(min(f.cw * 0.58f, f.cw), f.cw)
        val pillH = (min(f.ch * 0.80f, f.unit * 0.48f) * (0.94f + 0.045f * pulse))
            .coerceIn(f.unit * 0.16f, min(f.ch, f.unit * 0.52f))
        val cx = f.cx + tiltDeg.coerceIn(-12f, 12f) * 0.04f * f.unit / 12f
        val cy = f.top + f.ch * 0.48f
        val rect = barRect.get()!!
        rect.set(cx - pillW * 0.5f, cy - pillH * 0.5f, cx + pillW * 0.5f, cy + pillH * 0.5f)
        val radius = pillH * 0.5f
        val path = barPath.get()!!
        IosCornerPath.addTo(path, rect, radius)
        // Soft drop shadow
        val fill = barFillPaint.get()!!
        fill.reset()
        fill.isAntiAlias = true
        fill.style = Paint.Style.FILL
        fill.color = Color.argb(70, 0, 0, 0)
        canvas.save()
        canvas.translate(0f, pillH * 0.05f)
        canvas.drawPath(path, fill)
        canvas.restore()
        // Near-black island body in both themes
        fill.color = Color.argb(230, 8, 10, 16)
        canvas.drawPath(path, fill)
        // Glass rim + top highlight
        val rim = barRimPaint.get()!!
        rim.reset()
        rim.isAntiAlias = true
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = (f.unit * 0.008f).coerceIn(1f, 2.2f)
        rim.color = Color.argb(64, 255, 255, 255)
        canvas.drawPath(path, rim)
        rim.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 120)
        rim.strokeWidth = (f.unit * 0.006f).coerceIn(0.8f, 1.6f)
        val shineRect = scratchRect.get()!!
        shineRect.set(rect.left + pillH * 0.30f, rect.top + pillH * 0.14f, rect.right - pillH * 0.30f, rect.top + pillH * 0.34f)
        canvas.drawLine(shineRect.left, shineRect.centerY(), shineRect.right, shineRect.centerY(), rim)

        // Accent dot with pulsing ring
        val dot = barDotPaint.get()!!
        dot.reset()
        dot.isAntiAlias = true
        dot.style = Paint.Style.FILL
        val dotR = pillH * 0.13f
        val dotX = rect.left + pillH * 0.36f
        dot.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 255)
        canvas.drawCircle(dotX, cy, dotR, dot)
        val ringR = dotR + pillH * (0.08f + 0.07f * (0.5f + 0.5f * pulse))
        dot.style = Paint.Style.STROKE
        dot.strokeWidth = (pillH * 0.035f).coerceIn(1f, 2.2f)
        dot.color = WidgetVisualTokens.withAlpha(tokens.glowTint, (120 * (1f - 0.5f * (0.5f + 0.5f * pulse))).toInt())
        canvas.drawCircle(dotX, cy, ringR, dot)

        val textLeft = dotX + dotR + pillH * 0.26f
        val textRight = rect.right - pillH * 0.36f
        val avail = (textRight - textLeft).coerceAtLeast(12f)
        val mainPaint = IosKit.paint(
            size = f.size(pillH * 0.34f, 9f, 24f),
            color = Color.WHITE,
            typeface = tokens.boldTypeface,
            align = Paint.Align.LEFT,
            letterSpacing = 0f
        )
        val subPaint = IosKit.paint(
            size = f.size(pillH * 0.22f, 7.5f, 14f),
            color = WidgetVisualTokens.blendColors(tokens.glowTint, Color.WHITE, 0.55f),
            typeface = tokens.boldTypeface,
            align = Paint.Align.RIGHT,
            letterSpacing = 0.2f
        )
        val showSub = customization.showSubtitle && state.sub.isNotEmpty() && avail > f.unit * 0.52f
        if (showSub) {
            val subW = subPaint.measureText(state.sub)
            val mainW = mainPaint.measureText(state.main)
            if (mainW + subW + pillH * 0.25f <= avail) {
                canvas.drawText(state.main, textLeft, cy + mainPaint.textSize * 0.35f, mainPaint)
                canvas.drawText(state.sub, textRight, cy + subPaint.textSize * 0.35f, subPaint)
            } else {
                mainPaint.textAlign = Paint.Align.CENTER
                val midX = (textLeft + textRight) * 0.5f
                canvas.drawText(state.main, midX, cy - pillH * 0.04f + mainPaint.textSize * 0.35f, mainPaint)
                subPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(state.sub, midX, cy + pillH * 0.27f + subPaint.textSize * 0.35f, subPaint)
            }
        } else {
            mainPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(state.main, (textLeft + textRight) * 0.5f, cy + mainPaint.textSize * 0.35f, mainPaint)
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
