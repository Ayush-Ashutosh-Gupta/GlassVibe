package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.aagstudios.glassvibe.model.BirthdayTarget
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph

/**
 * Phase 5 iOS-style utility layouts: calculator, QR scanner, torch toggle and birthday
 * countdown. World clock tiles already exist in the Phase 3 clock set. The app has no unit
 * or currency converter and cannot read another app's clipboard, so no tile is drawn for
 * those. Every tap is a real action; the torch tile only lights a flash unit the device has.
 */
object IosUtilityWidgets {

    private val scratchRect = ThreadLocal.withInitial { RectF() }

    const val TORCH_ON_LABEL = "On"
    const val TORCH_OFF_LABEL = "Off"
    const val TORCH_UNAVAILABLE_LABEL = "N/A"
    const val TORCH_UNAVAILABLE_HINT = "No torch on this device"
    const val TORCH_HINT = "Tap to toggle"
    const val CALCULATOR_HINT = "Tap to calculate"
    const val SCANNER_HINT = "Tap to scan"
    const val BIRTHDAY_EMPTY_HINT = "Set a date in Quick Tools"

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        when (widgetId) {
            "util_calculator" -> drawCalculator(canvas, frame, customization)
            "util_qr_scanner" -> drawScanner(canvas, frame, customization)
            "util_torch" -> drawTorch(canvas, frame, customization, sysData.torchSupported, sysData.torchOn)
            "util_birthday_countdown" -> drawBirthday(canvas, frame, customization, sysData.birthday)
            else -> drawCalculator(canvas, frame, customization)
        }
    }

    fun torchLabel(supported: Boolean, on: Boolean): String = when {
        !supported -> TORCH_UNAVAILABLE_LABEL
        on -> TORCH_ON_LABEL
        else -> TORCH_OFF_LABEL
    }

    fun torchHint(supported: Boolean): String = if (supported) TORCH_HINT else TORCH_UNAVAILABLE_HINT

    fun birthdayValueLabel(target: BirthdayTarget, nowMs: Long = System.currentTimeMillis()): String {
        if (!target.isSet) return IosFormat.DASH
        val days = target.daysRemaining(nowMs) ?: return IosFormat.DASH
        return if (days <= 0) "Today" else days.toString()
    }

    fun birthdayHint(target: BirthdayTarget, nowMs: Long = System.currentTimeMillis()): String {
        if (!target.isSet) return BIRTHDAY_EMPTY_HINT
        val days = target.daysRemaining(nowMs) ?: return BIRTHDAY_EMPTY_HINT
        return if (days <= 0) "${target.title.trim()} is today" else "${target.title.trim()} · ${target.shortDate}"
    }

    private fun tp(
        f: IosFrame,
        rawSize: Float,
        color: Int,
        bold: Boolean = true,
        align: Paint.Align = Paint.Align.LEFT,
        spacing: Float = 0f,
        min: Float = 6.5f,
        max: Float = 96f
    ): Paint {
        val tokens = f.tokens
        return IosKit.paint(
            size = f.size(rawSize, min, max),
            color = color,
            typeface = if (bold) tokens.boldTypeface else tokens.regularTypeface,
            align = align,
            letterSpacing = spacing
        )
    }

    private fun header(canvas: Canvas, f: IosFrame, c: WidgetCustomization, text: String, color: Int) {
        if (!c.showHeader) return
        IosKit.text(
            canvas, text.uppercase(), f.left, f.top + f.ch * 0.085f, f.cw * 0.85f,
            tp(f, f.ch * 0.095f, color, true, spacing = 0.14f, min = 7f, max = 14f)
        )
    }

    private fun subtitle(canvas: Canvas, f: IosFrame, c: WidgetCustomization, text: String, color: Int) {
        if (!c.showSubtitle) return
        IosKit.text(
            canvas, text, f.left, f.bottom, f.cw * 0.96f,
            tp(f, f.ch * 0.092f, color, true, min = 7f, max = 13f)
        )
    }

    /** util_calculator: keypad motif and a label; tapping opens the real calculator screen. */
    private fun drawCalculator(canvas: Canvas, f: IosFrame, c: WidgetCustomization) {
        val tokens = f.tokens
        val accent = tokens.glowTint
        header(canvas, f, c, "Calculator", tokens.fgSecondary)
        val headerSpace = if (c.showHeader) f.ch * 0.14f else 0f
        val footerSpace = if (c.showSubtitle) f.ch * 0.16f else 0f
        val availH = (f.ch - headerSpace - footerSpace).coerceAtLeast(20f)
        val area = minOf(f.cw, availH)
        val cx = f.left + f.cw * 0.5f
        val cy = f.top + headerSpace + availH * 0.50f
        if (f.isWide) {
            val r = (availH * 0.30f).coerceIn(8f, 24f)
            val gx = f.left + r * 1.4f
            IosKit.glowDisc(canvas, gx, cy, r * 1.3f, accent, if (tokens.isDark) 0.24f else 0.16f)
            val symSize = r * 1.5f
            IosKit.text(
                canvas, "=", gx, cy + symSize * 0.34f, r * 2.2f,
                tp(f, symSize, if (tokens.isDark) tokens.fgPrimary else IosKit.accentText(tokens), true, Paint.Align.CENTER, min = 12f, max = 40f)
            )
            val textLeft = gx + r * 1.6f
            val textW = (f.right - textLeft).coerceAtLeast(40f)
            IosKit.text(
                canvas, "Calculator", textLeft, f.top + f.ch * 0.50f, textW,
                tp(f, f.ch * 0.18f, tokens.fgPrimary, true, min = 11f, max = 28f)
            )
            if (c.showSubtitle) {
                IosKit.text(
                    canvas, CALCULATOR_HINT, textLeft, f.top + f.ch * 0.72f, textW,
                    tp(f, f.ch * 0.10f, tokens.fgSecondary, true, min = 7f, max = 14f)
                )
            }
            return
        }
        val cell = (area * 0.15f).coerceAtLeast(5f)
        val gap = cell * 0.35f
        val gridW = cell * 3f + gap * 2f
        val gridH = cell * 4f + gap * 3f
        val left = cx - gridW * 0.5f
        val top = cy - gridH * 0.5f
        for (row in 0 until 4) {
            for (col in 0 until 3) {
                val l = left + col * (cell + gap)
                val t = top + row * (cell + gap)
                val light = !tokens.isDark
                val color = when {
                    col == 2 -> tokens.glowTint
                    row == 3 -> tokens.secondaryTint
                    else -> if (light) tokens.fgSecondary else tokens.fgMuted
                }
                val isEq = row == 3 && col == 1
                val alpha = when {
                    isEq -> if (light) 0.95f else 0.9f
                    col == 2 -> if (light) 0.85f else 0.55f
                    row == 3 -> if (light) 0.70f else 0.20f
                    else -> if (light) 0.42f else 0.20f
                }
                IosKit.glowDisc(canvas, l + cell * 0.5f, t + cell * 0.5f, cell * 0.5f, color, alpha)
            }
        }
        val eqSize = cell * 1.1f
        IosKit.text(
            canvas, "=", left + cell * 1.5f + gap, top + 3f * (cell + gap) + cell * 0.5f + eqSize * 0.34f, cell * 1.6f,
            tp(f, eqSize, tokens.fgPrimary, true, Paint.Align.CENTER, min = 8f, max = 24f)
        )
        subtitle(canvas, f, c, CALCULATOR_HINT, tokens.fgSecondary)
    }

    /** util_qr_scanner: viewfinder corner brackets; tapping opens the in-app scanner. */
    private fun drawScanner(canvas: Canvas, f: IosFrame, c: WidgetCustomization) {
        val tokens = f.tokens
        val accent = tokens.glowTint
        header(canvas, f, c, "Scanner", tokens.fgSecondary)
        val headerSpace = if (c.showHeader) f.ch * 0.14f else 0f
        val footerSpace = if (c.showSubtitle) f.ch * 0.16f else 0f
        val availH = (f.ch - headerSpace - footerSpace).coerceAtLeast(20f)
        val area = minOf(f.cw, availH)
        val cx = f.left + f.cw * 0.5f
        val cy = f.top + headerSpace + availH * 0.50f
        if (f.isWide) {
            val boxR = (availH * 0.30f).coerceIn(8f, 24f)
            val gx = f.left + boxR * 1.5f
            drawViewfinder(canvas, gx, cy, boxR, accent, tokens)
            val textLeft = gx + boxR * 1.7f
            val textW = (f.right - textLeft).coerceAtLeast(40f)
            IosKit.text(
                canvas, "Scan a code", textLeft, f.top + f.ch * 0.50f, textW,
                tp(f, f.ch * 0.18f, tokens.fgPrimary, true, min = 11f, max = 28f)
            )
            if (c.showSubtitle) {
                IosKit.text(
                    canvas, SCANNER_HINT, textLeft, f.top + f.ch * 0.72f, textW,
                    tp(f, f.ch * 0.10f, tokens.fgSecondary, true, min = 7f, max = 14f)
                )
            }
            return
        }
        val boxR = (minOf(f.cw, availH) * 0.30f).coerceAtLeast(10f)
        drawViewfinder(canvas, cx, cy, boxR, accent, tokens)
        subtitle(canvas, f, c, SCANNER_HINT, tokens.fgSecondary)
    }

    private fun drawViewfinder(canvas: Canvas, cx: Float, cy: Float, r: Float, accent: Int, tokens: com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens) {
        val box = scratchRect.get().apply { set(cx - r, cy - r, cx + r, cy + r) }
        IosKit.panel(
            canvas,
            box,
            tokens = tokens,
            accentTint = accent,
            fillAlpha = if (tokens.isDark) 0.30f else 0.22f
        )
        val arm = r * 0.55f
        val stroke = (r * 0.14f).coerceIn(1.5f, 5f)
        val c = accent
        // top-left
        IosKit.line(canvas, cx - r, cy - r + arm, cx - r, cy - r, c, stroke)
        IosKit.line(canvas, cx - r, cy - r, cx - r + arm, cy - r, c, stroke)
        // top-right
        IosKit.line(canvas, cx + r - arm, cy - r, cx + r, cy - r, c, stroke)
        IosKit.line(canvas, cx + r, cy - r, cx + r, cy - r + arm, c, stroke)
        // bottom-left
        IosKit.line(canvas, cx - r, cy + r - arm, cx - r, cy + r, c, stroke)
        IosKit.line(canvas, cx - r, cy + r, cx - r + arm, cy + r, c, stroke)
        // bottom-right
        IosKit.line(canvas, cx + r - arm, cy + r, cx + r, cy + r, c, stroke)
        IosKit.line(canvas, cx + r, cy + r - arm, cx + r, cy + r, c, stroke)
        // scan line
        IosKit.line(canvas, cx - r * 0.62f, cy, cx + r * 0.62f, cy, tokens.secondaryTint, stroke * 0.7f)
    }

    /** util_torch: real torch toggle; shows "N/A" on devices without a flash unit. */
    private fun drawTorch(canvas: Canvas, f: IosFrame, c: WidgetCustomization, supported: Boolean, on: Boolean) {
        val tokens = f.tokens
        val active = supported && on
        val accent = when {
            !supported -> tokens.fgSecondary
            active -> tokens.glowTint
            else -> tokens.secondaryTint
        }
        header(canvas, f, c, "Torch", tokens.fgSecondary)
        if (active) {
            IosKit.glowDisc(canvas, f.left + f.cw * 0.5f, f.top + f.ch * 0.50f, f.cw * 0.42f, accent, if (tokens.isDark) 0.24f else 0.14f)
        }
        val glyphR = (minOf(f.cw, f.ch) * 0.085f).coerceIn(7f, 18f)
        val glyphColor = when {
            !supported -> tokens.fgSecondary
            active -> IosKit.accentText(tokens)
            else -> tokens.fgSecondary
        }
        IosKit.glyph(canvas, SharedGlyph.BOLT, f.right - glyphR, f.top + f.ch * 0.15f, glyphR, tokens, glyphColor, accent)
        val label = torchLabel(supported, on).uppercase()
        val labelSize = f.ch * 0.30f
        IosKit.text(
            canvas, label, f.left + f.cw * 0.5f, f.top + f.ch * 0.56f, f.cw * 0.92f,
            tp(f, labelSize, if (!supported) tokens.fgSecondary else tokens.fgPrimary, true, Paint.Align.CENTER, min = 16f, max = 56f)
        )
        subtitle(canvas, f, c, torchHint(supported), tokens.fgSecondary)
    }

    /** util_birthday_countdown: days until the stored birthday or anniversary. */
    private fun drawBirthday(canvas: Canvas, f: IosFrame, c: WidgetCustomization, target: BirthdayTarget) {
        val tokens = f.tokens
        val now = System.currentTimeMillis()
        val set = target.isSet && target.daysRemaining(now) != null
        val accent = if (set) tokens.glowTint else tokens.fgSecondary
        header(canvas, f, c, "Countdown", tokens.fgSecondary)
        val value = birthdayValueLabel(target, now)
        val isToday = set && value == "Today"
        val glyphR = (minOf(f.cw, f.ch) * 0.09f).coerceIn(8f, 18f)
        IosKit.glyph(
            canvas, SharedGlyph.CALENDAR, f.right - glyphR, f.top + f.ch * 0.15f, glyphR, tokens,
            if (set) (if (tokens.isDark) tokens.fgPrimary else IosKit.accentText(tokens)) else tokens.fgSecondary, accent
        )
        val valueTop = if (c.showHeader) f.ch * 0.22f else f.ch * 0.08f
        val valueSize = if (isToday) f.ch * 0.26f else f.ch * 0.36f
        IosKit.text(
            canvas, value, f.left, f.top + valueTop + valueSize * 0.80f, f.cw * 0.86f,
            tp(f, valueSize, if (set) tokens.fgPrimary else tokens.fgSecondary, true, min = 14f, max = 58f)
        )
        if (set && !isToday) {
            IosKit.text(
                canvas, "days", f.left, f.top + valueTop + valueSize * 0.80f + f.ch * 0.13f, f.cw * 0.86f,
                tp(f, f.ch * 0.10f, IosKit.accentText(tokens), true, min = 7f, max = 15f)
            )
        }
        subtitle(canvas, f, c, birthdayHint(target, now), tokens.fgSecondary)
    }
}
