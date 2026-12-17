package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Liquid Physics Showcase widgets rendered in the iOS kit visual language.
 */
object IosLiquidWidgets {

    fun draw(
        canvas: Canvas,
        f: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        val tokens = f.tokens
        val badge = customization.viscosity.label.uppercase(Locale.US)
        if (customization.showHeader) {
            IosKit.text(
                canvas, "LIQUID", f.left, f.top + f.ch * 0.09f, f.cw * 0.62f,
                tp(f, f.ch * 0.09f, tokens.glowTint, true, Paint.Align.LEFT, 0.14f, 7f, 14f)
            )
        }
        if (customization.showBadge && badge.isNotEmpty()) {
            IosKit.text(
                canvas, badge, f.right, f.top + f.ch * 0.09f, f.cw * 0.36f,
                tp(f, f.ch * 0.085f, tokens.fgSecondary, true, Paint.Align.RIGHT, 0.04f, 7f, 13f)
            )
        }

        val ctrlH = if (!f.isShort) f.unit * 0.17f else 0f
        val bodyTop = if (customization.showHeader) f.top + f.ch * 0.18f else f.top
        val bodyBottom = if (ctrlH > 0f) f.bottom - ctrlH - f.unit * 0.03f else f.bottom
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(8f)
        val midY = bodyTop + bodyH * 0.5f
        val ax = f.axisX()

        when (widgetId) {
            "liquid_battery_cell" -> {
                val lvl = sysData.battery.levelPercent
                IosKit.text(
                    canvas, "$lvl%", ax, bodyTop + bodyH * 0.54f, f.cw,
                    tp(f, f.unit * 0.24f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 15f, 44f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, sysData.battery.chargeStatusText, ax, bodyTop + bodyH * 0.84f, f.cw,
                        tp(f, f.unit * 0.082f, tokens.glowTint, true, tokens.paintAlign, 0f, 8.5f, 16f)
                    )
                }
            }

            "liquid_screen_time_beaker" -> {
                val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tokens.fgMuted
                    strokeWidth = 1.4f
                }
                for (i in 1..4) {
                    val my = bodyTop + bodyH * (i / 5f)
                    val len = if (i % 2 == 0) f.unit * 0.08f else f.unit * 0.045f
                    canvas.drawLine(f.right - len, my, f.right, my, markPaint)
                }
                IosKit.text(
                    canvas, sysData.screenTime.formattedTime, ax, bodyTop + bodyH * 0.54f, f.cw * 0.86f,
                    tp(f, f.unit * 0.19f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 13f, 36f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, sysData.screenTime.topAppName, ax, bodyTop + bodyH * 0.84f, f.cw * 0.86f,
                        tp(f, f.unit * 0.08f, tokens.glowTint, true, tokens.paintAlign, 0f, 8.5f, 16f)
                    )
                }
            }

            "liquid_hydro_flask" -> {
                val ml = sysData.productivity.waterMl
                val goal = sysData.productivity.waterGoalMl.coerceAtLeast(1)
                IosKit.text(
                    canvas, "$ml ml", ax, bodyTop + bodyH * 0.54f, f.cw,
                    tp(f, f.unit * 0.20f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 14f, 38f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas,
                        "Goal $goal ml • ${(ml * 100 / goal).coerceAtMost(100)}%",
                        ax, bodyTop + bodyH * 0.84f, f.cw,
                        tp(f, f.unit * 0.082f, tokens.glowTint, true, tokens.paintAlign, 0f, 8.5f, 16f)
                    )
                }
            }

            "liquid_mercury_level" -> {
                val tiltDeg = customization.manualTiltAngleDeg
                IosKit.text(
                    canvas, "%.1f°".format(Locale.US, tiltDeg), ax, bodyTop + bodyH * 0.44f, f.cw,
                    tp(f, f.unit * 0.18f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 13f, 34f)
                )
                val track = RectF(f.left, bodyTop + bodyH * 0.60f, f.right, bodyTop + bodyH * 0.90f)
                IosKit.panel(canvas, track, tokens, track.height() * 0.5f, tokens.secondaryTint)
                val norm = ((tiltDeg / 90f) + 1f) * 0.5f
                val r = track.height() * 0.36f
                val bx = track.left + track.height() * 0.5f + (track.width() - track.height()) * norm.coerceIn(0f, 1f)
                canvas.drawCircle(bx, track.centerY(), r, IosKit.paint(r * 2f, tokens.glowTint))
                canvas.drawLine(
                    track.centerX(), track.top + 3f, track.centerX(), track.bottom - 3f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgPrimary; strokeWidth = 1.6f }
                )
            }

            "liquid_physics_telemetry" -> {
                IosKit.text(
                    canvas,
                    "ω ${customization.viscosity.omega0} • ζ ${customization.viscosity.zeta}",
                    ax, bodyTop + bodyH * 0.36f, f.cw,
                    tp(f, f.unit * 0.135f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 10f, 24f)
                )
                val tracePath = Path()
                val traceTop = bodyTop + bodyH * 0.52f
                val traceH = (bodyBottom - traceTop).coerceAtLeast(16f)
                for (i in 0..16) {
                    val t = i / 16f
                    val px = f.left + f.cw * t
                    val py = traceTop + traceH * 0.5f +
                        sin((t * 10f + customization.manualTiltAngleDeg * 0.1f).toDouble()).toFloat() * traceH * 0.36f
                    if (i == 0) tracePath.moveTo(px, py) else tracePath.lineTo(px, py)
                }
                canvas.drawPath(
                    tracePath,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2.2f
                        strokeCap = Paint.Cap.ROUND
                        color = tokens.glowTint
                    }
                )
            }

            "liquid_hourglass" -> {
                val sec = sysData.productivity.pomodoroSecondsLeft
                val frac = (sec / 1500f).coerceIn(0.10f, 0.92f)
                val cx = f.right - f.unit * 0.16f
                val hr = minOf(f.unit * 0.14f, bodyH * 0.40f)
                val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = WidgetVisualTokens.withAlpha(tokens.glowTint, 155)
                }
                val fillTop = Path().apply {
                    moveTo(cx - hr * frac, midY - hr * frac)
                    lineTo(cx + hr * frac, midY - hr * frac)
                    lineTo(cx, midY)
                    close()
                }
                val bf = (1f - frac * 0.85f).coerceIn(0.2f, 0.95f)
                val fillBot = Path().apply {
                    moveTo(cx - hr * bf, midY + hr)
                    lineTo(cx + hr * bf, midY + hr)
                    lineTo(cx, midY + hr * (1f - bf * 0.72f))
                    close()
                }
                canvas.drawPath(fillTop, fillP)
                canvas.drawPath(fillBot, fillP)
                val outline = Path().apply {
                    moveTo(cx - hr, midY - hr); lineTo(cx + hr, midY - hr); lineTo(cx, midY); close()
                    moveTo(cx, midY); lineTo(cx - hr, midY + hr); lineTo(cx + hr, midY + hr); close()
                }
                canvas.drawPath(
                    outline,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2.2f
                        strokeJoin = Paint.Join.ROUND
                        color = tokens.glowTint
                    }
                )
                IosKit.text(
                    canvas,
                    "%02d:%02d".format(Locale.US, sec / 60, sec % 60),
                    ax, midY + f.unit * 0.05f, f.cw * 0.64f,
                    tp(f, f.unit * 0.19f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 13f, 34f)
                )
            }

            "liquid_mana_orb", "liquid_zen_ripple" -> {
                val pct = (customization.manualLiquidLevel * 100f).roundToInt()
                val orbR = minOf(f.unit * 0.20f, bodyH * 0.34f)
                val cx = f.right - orbR * 1.15f
                canvas.drawCircle(
                    cx, midY, orbR,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 38) }
                )
                val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = tokens.glowTint
                }
                canvas.drawCircle(cx, midY, orbR, ringP)
                canvas.drawCircle(
                    cx, midY, orbR * 0.64f,
                    Paint(ringP).apply { color = WidgetVisualTokens.withAlpha(tokens.secondaryTint, 175) }
                )
                canvas.drawCircle(
                    cx, midY, orbR * 0.28f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint }
                )
                canvas.drawCircle(
                    cx - orbR * 0.08f, midY - orbR * 0.08f, orbR * 0.09f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                )
                IosKit.text(
                    canvas, "$pct%", ax, bodyTop + bodyH * 0.52f, f.cw * 0.58f,
                    tp(f, f.unit * 0.21f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 14f, 38f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas,
                        if (widgetId == "liquid_zen_ripple") "Calm Focus" else "Mana Level",
                        ax, bodyTop + bodyH * 0.80f, f.cw * 0.58f,
                        tp(f, f.unit * 0.075f, tokens.fgSecondary, false, tokens.paintAlign, 0f, 8f, 15f)
                    )
                }
            }

            else -> {
                // liquid_lava_lamp, liquid_prism_chamber
                val pct = (customization.manualLiquidLevel * 100f).roundToInt()
                IosKit.text(
                    canvas, "$pct%", ax, bodyTop + bodyH * 0.52f, f.cw,
                    tp(f, f.unit * 0.22f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 14f, 40f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas,
                        "Tap Splash • Tilt ${customization.manualTiltAngleDeg.roundToInt()}°",
                        ax, bodyTop + bodyH * 0.80f, f.cw,
                        tp(f, f.unit * 0.082f, tokens.glowTint, true, tokens.paintAlign, 0f, 8.5f, 16f)
                    )
                }
            }
        }

        if (ctrlH > 0f) {
            val top = f.bottom - ctrlH
            val gap = f.unit * 0.036f
            val bw = (f.cw - gap * 2f) / 3f
            listOf("-", "Splash", "+").forEachIndexed { idx, label ->
                val rect = RectF(f.left + idx * (bw + gap), top, f.left + idx * (bw + gap) + bw, f.bottom)
                IosKit.panel(canvas, rect, tokens, rect.height() * 0.45f, if (idx == 1) tokens.glowTint else null)
                val p = tp(
                    f, (ctrlH * 0.46f).coerceIn(8.5f, 14f),
                    if (idx == 1) tokens.glowTint else tokens.fgPrimary,
                    true, Paint.Align.CENTER, 0f, 8f, 16f
                )
                canvas.drawText(label, rect.centerX(), rect.centerY() + p.textSize * 0.34f, p)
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
