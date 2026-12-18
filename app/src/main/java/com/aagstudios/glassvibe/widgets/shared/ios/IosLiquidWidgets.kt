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
import com.aagstudios.glassvibe.widgets.shared.SharedWidgetShellRenderer
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Liquid Physics Showcase widgets rendered in the iOS kit visual language.
 *
 * Each widget splits into three layers:
 *  - the background glass shell + liquid wave (drawn by the bitmap/compose renderer),
 *  - a cached overlay (readability wash, glass vessel chrome, static text, controls),
 *  - a per-frame, allocation-free [drawDynamics] pass for the moving liquid details.
 */
object IosLiquidWidgets {

    private const val TAU = 6.2831855f
    private const val SHAPE_ROUND = 0
    private const val SHAPE_OVAL = 1
    private val CONTROL_LABELS = arrayOf("-", "Splash", "+")
    private val SPECTRAL = intArrayOf(
        0xFFFF5A5A.toInt(), 0xFFFFB454.toInt(), 0xFFFFF05A.toInt(),
        0xFF5CE08A.toInt(), 0xFF5AB8FF.toInt(), 0xFFB07CFF.toInt()
    )

    /** Precomputed tilt readouts for every tenth of a degree in [-90.0, 90.0]. */
    private val MERCURY_LABELS: Array<String> = Array(1801) { idx ->
        String.format(Locale.US, "%.1f°", (idx - 900) / 10f)
    }

    /** Precomputed hourglass countdown labels for 0..1500 seconds. */
    private val HOURGLASS_TIMES: Array<String> = Array(1501) { sec ->
        String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
    }

    private val vesselRect = ThreadLocal.withInitial { RectF() }
    private val ctrlRect = ThreadLocal.withInitial { RectF() }
    private val vesselPath = ThreadLocal.withInitial { Path() }
    private val scrimPath = ThreadLocal.withInitial { Path() }
    private val tracePath = ThreadLocal.withInitial { Path() }
    private val sidePath = ThreadLocal.withInitial { Path() }
    private val scrimPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val vesselPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val dynFill = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val dynStroke = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }

    private class TiltLabel {
        var deg = Int.MIN_VALUE
        var text = ""
    }

    private val tiltLabels = ThreadLocal.withInitial { TiltLabel() }

    fun draw(
        canvas: Canvas,
        f: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        wavePhase: Float? = null,
        tiltDeg: Float = 0f
    ) {
        val tokens = f.tokens
        val badge = customization.viscosity.label.uppercase(Locale.US)

        val ctrlH = if (!f.isShort) f.unit * 0.17f else 0f
        val bodyTop = if (customization.showHeader) f.top + f.ch * 0.18f else f.top
        val bodyBottom = if (ctrlH > 0f) f.bottom - ctrlH - f.unit * 0.03f else f.bottom
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(8f)
        val midY = bodyTop + bodyH * 0.5f
        val ax = f.axisX()

        val vessel = vesselRect.get()!!
        val radius = layoutVessel(widgetId, f, bodyTop, bodyBottom, vessel)
        val shape = if (widgetId == "liquid_mana_orb" || widgetId == "liquid_zen_ripple") SHAPE_OVAL else SHAPE_ROUND
        val vPath = vesselPath.get()!!
        buildVesselPath(vPath, vessel, radius, shape)

        // Readability wash over the whole card with a transparent vessel cutout so the animated
        // liquid wave only shows through the glass vessel.
        val wash = if (tokens.isDark) Color.argb(78, 10, 8, 20) else Color.argb(92, 252, 248, 255)
        val cardRect = SharedWidgetShellRenderer.computeCardRect(f.width, f.height, true)
        val cardRadius = SharedWidgetShellRenderer.computeCornerRadius(f.width, f.height, customization)
        val scrimP = scrimPath.get()!!
        scrimP.reset()
        scrimP.fillType = Path.FillType.EVEN_ODD
        scrimP.addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW)
        scrimP.addPath(vPath)
        val washPaint = scrimPaint.get()!!
        washPaint.reset()
        washPaint.isAntiAlias = true
        washPaint.style = Paint.Style.FILL
        washPaint.color = wash
        canvas.save()
        canvas.clipPath(scrimP)
        canvas.drawRect(cardRect, washPaint)
        canvas.restore()

        // Header/badge sit above the readability wash so contrast is preserved on light glass.
        if (customization.showHeader) {
            IosKit.text(
                canvas, "LIQUID", f.left, f.top + f.ch * 0.09f, f.cw * 0.62f,
                tpShadow(f, f.ch * 0.09f, tokens.fgPrimary, true, Paint.Align.LEFT, 0.14f, 7f, 14f)
            )
        }
        if (customization.showBadge && badge.isNotEmpty()) {
            IosKit.text(
                canvas, badge, f.right, f.top + f.ch * 0.09f, f.cw * 0.36f,
                tpShadow(f, f.ch * 0.085f, tokens.fgPrimary, true, Paint.Align.RIGHT, 0.04f, 7f, 13f)
            )
        }

        drawVesselChrome(canvas, f, widgetId, customization, vessel, radius, shape, tokens)

        val textRight = (vessel.left - f.unit * 0.07f).coerceAtLeast(f.left + f.cw * 0.28f)
        val textW = (textRight - f.left).coerceAtLeast(24f)
        val tx = when (tokens.paintAlign) {
            Paint.Align.LEFT -> f.left
            Paint.Align.RIGHT -> textRight
            else -> f.left + textW * 0.5f
        }

        when (widgetId) {
            "liquid_battery_cell" -> {
                val lvl = sysData.battery.levelPercent
                IosKit.text(
                    canvas, "$lvl%", tx, midY + f.unit * 0.03f, textW,
                    tpShadow(f, f.unit * 0.24f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 15f, 44f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, sysData.battery.chargeStatusText, tx, bodyBottom - bodyH * 0.07f, textW,
                        tpShadow(f, f.unit * 0.082f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 8.5f, 16f)
                    )
                }
            }

            "liquid_screen_time_beaker" -> {
                IosKit.text(
                    canvas, sysData.screenTime.formattedTime, tx, midY - f.unit * 0.01f, textW,
                    tpShadow(f, f.unit * 0.155f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 11f, 34f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, sysData.screenTime.topAppName, tx, bodyBottom - bodyH * 0.03f, textW,
                        tpShadow(f, f.unit * 0.08f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 8.5f, 16f)
                    )
                }
            }

            "liquid_hydro_flask" -> {
                val ml = sysData.productivity.waterMl
                val goal = sysData.productivity.waterGoalMl.coerceAtLeast(1)
                IosKit.text(
                    canvas, "$ml ml", tx, bodyTop + bodyH * 0.52f, textW,
                    tp(f, f.unit * 0.19f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 12f, 34f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas,
                        "Goal $goal ml • ${(ml * 100 / goal).coerceAtMost(100)}%",
                        tx, bodyTop + bodyH * 0.80f, textW,
                        tp(f, f.unit * 0.076f, tokens.glowTint, true, tokens.paintAlign, 0f, 8f, 15f)
                    )
                }
            }

            "liquid_mercury_level" -> {
                // Tilt readout is drawn in drawDynamics (it changes every frame).
            }

            "liquid_physics_telemetry" -> {
                IosKit.text(
                    canvas,
                    "ω ${customization.viscosity.omega0} • ζ ${customization.viscosity.zeta}",
                    ax, bodyTop + bodyH * 0.14f, f.cw,
                    tp(f, f.unit * 0.125f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 10f, 24f)
                )
            }

            "liquid_hourglass" -> {
                // Countdown readout is drawn in drawDynamics (seconds tick between data updates).
            }

            "liquid_mana_orb" -> {
                val pct = (customization.manualLiquidLevel * 100f).roundToInt()
                IosKit.text(
                    canvas, "$pct%", ax, midY + f.unit * 0.03f, f.cw * 0.72f,
                    tpShadow(f, f.unit * 0.21f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 14f, 38f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, "Mana Level", ax, bodyBottom - bodyH * 0.05f, f.cw * 0.80f,
                        tpShadow(f, f.unit * 0.075f, tokens.fgSecondary, false, tokens.paintAlign, 0f, 8f, 15f)
                    )
                }
            }

            "liquid_zen_ripple" -> {
                val pct = (customization.manualLiquidLevel * 100f).roundToInt()
                IosKit.text(
                    canvas, "$pct%", tx, bodyTop + bodyH * 0.52f, textW,
                    tp(f, f.unit * 0.20f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 13f, 36f)
                )
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, "Calm Focus", tx, bodyTop + bodyH * 0.80f, textW,
                        tp(f, f.unit * 0.076f, tokens.fgSecondary, false, tokens.paintAlign, 0f, 8f, 15f)
                    )
                }
            }

            "liquid_lava_lamp" -> {
                val pct = (customization.manualLiquidLevel * 100f).roundToInt()
                IosKit.text(
                    canvas, "$pct%", tx, bodyTop + bodyH * 0.52f, textW,
                    tp(f, f.unit * 0.20f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 13f, 36f)
                )
                // Tilt subtitle is drawn in drawDynamics (it changes every frame).
            }

            else -> {
                // liquid_prism_chamber: tilt subtitle is drawn in drawDynamics.
                val pct = (customization.manualLiquidLevel * 100f).roundToInt()
                IosKit.text(
                    canvas, "$pct%", tx, bodyTop + bodyH * 0.48f, textW,
                    tp(f, f.unit * 0.20f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 13f, 36f)
                )
            }
        }

        if (ctrlH > 0f) {
            val top = f.bottom - ctrlH
            val gap = f.unit * 0.036f
            val bw = (f.cw - gap * 2f) / 3f
            val rect = ctrlRect.get()!!
            for (idx in 0..2) {
                rect.set(f.left + idx * (bw + gap), top, f.left + idx * (bw + gap) + bw, f.bottom)
                IosKit.panel(canvas, rect, tokens, rect.height() * 0.45f, if (idx == 1) tokens.glowTint else null)
                val p = tp(
                    f, (ctrlH * 0.46f).coerceIn(8.5f, 14f),
                    if (idx == 1) tokens.glowTint else tokens.fgPrimary,
                    true, Paint.Align.CENTER, 0f, 8f, 16f
                )
                canvas.drawText(CONTROL_LABELS[idx], rect.centerX(), rect.centerY() + p.textSize * 0.34f, p)
            }
        }
    }

    /**
     * Allocation-free per-frame liquid dynamics: bubbles, meniscus glints, mercury fill, slosh
     * traces, hourglass sand, orb glints, bowl ripples, lava blobs, spectral bands and the
     * live tilt/time readouts. Runs after the wave and before the cached overlay.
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
        val tokens = f.tokens
        val ctrlH = if (!f.isShort) f.unit * 0.17f else 0f
        val bodyTop = if (customization.showHeader) f.top + f.ch * 0.18f else f.top
        val bodyBottom = if (ctrlH > 0f) f.bottom - ctrlH - f.unit * 0.03f else f.bottom
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(8f)
        val midY = bodyTop + bodyH * 0.5f
        val ax = f.axisX()
        val vessel = vesselRect.get()!!
        val radius = layoutVessel(widgetId, f, bodyTop, bodyBottom, vessel)
        val shape = if (widgetId == "liquid_mana_orb" || widgetId == "liquid_zen_ripple") SHAPE_OVAL else SHAPE_ROUND
        val vPath = vesselPath.get()!!
        buildVesselPath(vPath, vessel, radius, shape)
        val fill = dynFill.get()!!
        val stroke = dynStroke.get()!!
        fill.reset()
        fill.isAntiAlias = true
        fill.style = Paint.Style.FILL
        stroke.reset()
        stroke.isAntiAlias = true
        stroke.style = Paint.Style.STROKE
        stroke.strokeCap = Paint.Cap.ROUND
        val w = vessel.width()
        val h = vessel.height()
        val shimmer = 0.55f + 0.45f * sin(wavePhase * 2f)

        when (widgetId) {
            "liquid_battery_cell" -> {
                val lvl = (sysData.battery.levelPercent / 100f).coerceIn(0f, 1f)
                canvas.save()
                canvas.clipPath(vPath)
                drawBubbles(canvas, vessel, wavePhase, lvl, 3, stroke, shimmer, 0.10f)
                fill.color = Color.argb(62, 255, 255, 255)
                canvas.drawOval(
                    vessel.left + w * 0.16f, vessel.top + h * 0.08f,
                    vessel.left + w * 0.40f, vessel.top + h * 0.08f + w * 0.16f, fill
                )
                canvas.restore()
            }

            "liquid_screen_time_beaker" -> {
                val frac = (sysData.screenTime.totalMinutesToday / 480f).coerceIn(0.15f, 0.95f)
                canvas.save()
                canvas.clipPath(vPath)
                drawBubbles(canvas, vessel, wavePhase, frac, 3, stroke, shimmer, 0.12f)
                val surfaceY = vessel.bottom - h * 0.14f
                fill.color = Color.argb((120 * shimmer).toInt().coerceIn(0, 255), 255, 255, 255)
                canvas.drawOval(
                    vessel.left + w * 0.22f, surfaceY - h * 0.022f,
                    vessel.right - w * 0.22f, surfaceY + h * 0.022f, fill
                )
                canvas.restore()
            }

            "liquid_hydro_flask" -> {
                val frac = (sysData.productivity.waterMl.toFloat() /
                    sysData.productivity.waterGoalMl.coerceAtLeast(1).toFloat()).coerceIn(0f, 1.25f)
                canvas.save()
                canvas.clipPath(vPath)
                drawBubbles(canvas, vessel, wavePhase, frac.coerceIn(0f, 1f), 4, stroke, shimmer, 0.10f)
                fill.color = Color.argb(58, 255, 255, 255)
                canvas.drawOval(
                    vessel.left + w * 0.18f, vessel.top + h * 0.07f,
                    vessel.left + w * 0.44f, vessel.top + h * 0.07f + w * 0.18f, fill
                )
                canvas.restore()
            }

            "liquid_mercury_level" -> {
                val norm = ((tiltDeg / 90f) + 1f) * 0.5f
                val cy = vessel.centerY()
                val r = h * 0.30f
                val bx = vessel.left + h * 0.5f + (w - h) * norm.coerceIn(0f, 1f)
                val cx = vessel.centerX()
                canvas.save()
                canvas.clipPath(vPath)
                val x1 = min(cx, bx)
                val x2 = maxOf(cx, bx)
                if (x2 - x1 > 1f) {
                    fill.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 210)
                    canvas.drawRoundRect(x1, cy - r * 0.74f, x2, cy + r * 0.74f, r * 0.74f, r * 0.74f, fill)
                }
                fill.color = Color.argb(238, 255, 255, 255)
                canvas.drawCircle(bx, cy, r, fill)
                fill.color = Color.argb(170, 255, 255, 255)
                canvas.drawCircle(bx - r * 0.28f, cy - r * 0.28f, r * 0.24f, fill)
                canvas.restore()
                val labelIdx = (tiltDeg * 10f).roundToInt().coerceIn(-900, 900) + 900
                IosKit.text(
                    canvas, MERCURY_LABELS[labelIdx], ax, bodyTop + bodyH * 0.34f, f.cw,
                    tpShadow(f, f.unit * 0.17f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 13f, 34f)
                )
            }

            "liquid_physics_telemetry" -> {
                canvas.save()
                canvas.clipPath(vPath)
                val amp = (0.60f + 0.22f * sin(wavePhase * 0.8f) + (tiltDeg / 90f) * 0.22f)
                    .coerceIn(0.24f, 0.96f)
                val trace = tracePath.get()!!
                trace.reset()
                val steps = 24
                val cy = vessel.centerY()
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val px = vessel.left + w * t
                    val py = cy + sin(t * 9f + wavePhase * 1.4f + tiltDeg * 0.04f) * h * 0.24f * amp
                    if (i == 0) trace.moveTo(px, py) else trace.lineTo(px, py)
                }
                stroke.strokeWidth = (f.unit * 0.011f).coerceIn(1.4f, 3f)
                stroke.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 230)
                canvas.drawPath(trace, stroke)
                // Secondary faint trace for depth
                trace.reset()
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val px = vessel.left + w * t
                    val py = cy + sin(t * 7f + wavePhase * 1.1f + 1.3f + tiltDeg * 0.02f) * h * 0.20f * amp
                    if (i == 0) trace.moveTo(px, py) else trace.lineTo(px, py)
                }
                stroke.strokeWidth = (f.unit * 0.006f).coerceIn(1f, 1.8f)
                stroke.color = WidgetVisualTokens.withAlpha(tokens.secondaryTint, 140)
                canvas.drawPath(trace, stroke)
                fill.color = Color.argb(190, 255, 255, 255)
                canvas.drawCircle(vessel.left + w * 0.5f, cy, f.unit * 0.012f, fill)
                canvas.restore()
            }

            "liquid_hourglass" -> {
                val sec = sysData.productivity.pomodoroSecondsLeft.coerceIn(0, 1500)
                val frac = (sec / 1500f).coerceIn(0.10f, 0.92f)
                val cx = vessel.centerX()
                val glassTop = vessel.top + h * 0.05f
                val glassBot = vessel.bottom - h * 0.05f
                val gMid = (glassTop + glassBot) * 0.5f
                val hr = w * 0.40f
                canvas.save()
                canvas.clipPath(vPath)
                fill.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 175)
                val topSand = sidePath.get()!!
                topSand.reset()
                topSand.moveTo(cx - hr * frac, glassTop)
                topSand.lineTo(cx + hr * frac, glassTop)
                topSand.lineTo(cx, gMid)
                topSand.close()
                canvas.drawPath(topSand, fill)
                val bf = (1f - frac * 0.85f).coerceIn(0.2f, 0.95f)
                topSand.reset()
                topSand.moveTo(cx - hr * bf, glassBot)
                topSand.lineTo(cx + hr * bf, glassBot)
                topSand.lineTo(cx, gMid + (glassBot - gMid) * (1f - bf))
                topSand.close()
                canvas.drawPath(topSand, fill)
                // Falling stream + droplets
                fill.color = WidgetVisualTokens.withAlpha(tokens.glowTint, (130 + 60 * shimmer).toInt().coerceIn(0, 255))
                canvas.drawRect(
                    cx - w * 0.012f, gMid - h * 0.01f,
                    cx + w * 0.012f, glassBot - (glassBot - gMid) * 0.16f, fill
                )
                for (i in 0..1) {
                    val t = (((wavePhase * 0.9f + i * 0.5f) % 1f) + 1f) % 1f
                    val dy = gMid + (glassBot - gMid) * 0.10f + t * (glassBot - gMid) * 0.72f
                    canvas.drawCircle(cx, dy, w * 0.028f, fill)
                }
                canvas.restore()
                val textRight = (vessel.left - f.unit * 0.07f).coerceAtLeast(f.left + f.cw * 0.28f)
                val textW = (textRight - f.left).coerceAtLeast(24f)
                val tx = when (tokens.paintAlign) {
                    Paint.Align.LEFT -> f.left
                    Paint.Align.RIGHT -> textRight
                    else -> f.left + textW * 0.5f
                }
                IosKit.text(
                    canvas, HOURGLASS_TIMES[sec], tx, bodyTop + bodyH * 0.52f, textW,
                    tpShadow(f, f.unit * 0.17f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 12f, 34f)
                )
            }

            "liquid_mana_orb" -> {
                val cx = vessel.centerX()
                val cy = vessel.centerY()
                val r = w * 0.5f
                canvas.save()
                canvas.clipPath(vPath)
                fill.color = Color.argb(84, 255, 255, 255)
                canvas.drawCircle(cx - r * 0.30f, cy - r * 0.32f, r * 0.26f, fill)
                val a = wavePhase * 0.6f
                val gx = cx + cos(a) * r * 0.55f
                val gy = cy + sin(a * 0.8f) * r * 0.40f
                fill.color = Color.argb(185, 255, 255, 255)
                canvas.drawCircle(gx, gy, r * 0.075f, fill)
                canvas.restore()
                stroke.strokeWidth = (f.unit * 0.012f).coerceIn(1.4f, 2.6f)
                stroke.color = WidgetVisualTokens.withAlpha(
                    tokens.glowTint, (80 + 70 * (0.5f + 0.5f * shimmer)).toInt().coerceIn(0, 255)
                )
                canvas.drawCircle(cx, cy, r * (1.04f + 0.02f * sin(wavePhase)), stroke)
            }

            "liquid_zen_ripple" -> {
                val cx = vessel.centerX() + (tiltDeg / 90f) * w * 0.10f
                val cy = vessel.centerY()
                canvas.save()
                canvas.clipPath(vPath)
                for (i in 0..2) {
                    val t = (((wavePhase * 0.45f + i / 3f) % 1f) + 1f) % 1f
                    val rr = vessel.width() * (0.14f + 0.36f * t)
                    stroke.strokeWidth = (f.unit * 0.010f).coerceIn(1.2f, 2.4f)
                    stroke.color = Color.argb(((1f - t) * 170f).toInt().coerceIn(0, 255), 255, 255, 255)
                    canvas.drawCircle(cx, cy, rr, stroke)
                }
                fill.color = Color.argb(64, 255, 255, 255)
                canvas.drawOval(
                    vessel.left + w * 0.16f, vessel.top + h * 0.14f,
                    vessel.left + w * 0.38f, vessel.top + h * 0.14f + h * 0.12f, fill
                )
                canvas.restore()
            }

            "liquid_lava_lamp" -> {
                canvas.save()
                canvas.clipPath(vPath)
                for (i in 0..2) {
                    val t = 0.5f + 0.34f * sin(wavePhase * 0.55f + i * 2.2f)
                    val bx = vessel.left + w * (0.5f + 0.16f * sin(wavePhase * 0.4f + i * 1.7f))
                    val by = vessel.top + h * (0.18f + 0.64f * t)
                    val br = w * (0.24f - i * 0.035f)
                    fill.color = WidgetVisualTokens.withAlpha(
                        if (i == 1) tokens.secondaryTint else tokens.glowTint, 150 - i * 20
                    )
                    canvas.drawCircle(bx, by, br, fill)
                    fill.color = Color.argb(70, 255, 255, 255)
                    canvas.drawCircle(bx - br * 0.3f, by - br * 0.3f, br * 0.28f, fill)
                }
                canvas.restore()
                drawLavaTiltSubtitle(canvas, f, customization, tokens, bodyTop, bodyH, tiltDeg)
            }

            else -> {
                // liquid_prism_chamber: spectral bands fill only the liquid column
                canvas.save()
                canvas.clipPath(vPath)
                val liquidTop = vessel.bottom - h * customization.manualLiquidLevel.coerceIn(0.12f, 0.90f)
                for (i in 0..5) {
                    val t = (((i / 6f + wavePhase * 0.06f) % 1f) + 1f) % 1f
                    val x = vessel.left + t * w
                    fill.color = Color.argb(74, Color.red(SPECTRAL[i]), Color.green(SPECTRAL[i]), Color.blue(SPECTRAL[i]))
                    canvas.drawRect(x, liquidTop, x + w * 0.14f, vessel.bottom, fill)
                }
                fill.color = Color.argb(64, 255, 255, 255)
                canvas.drawOval(
                    vessel.left + w * 0.18f, liquidTop + h * 0.03f,
                    vessel.left + w * 0.46f, liquidTop + h * 0.03f + w * 0.18f, fill
                )
                canvas.restore()
                val label = tiltLabels.get()!!
                val deg = tiltDeg.roundToInt()
                if (deg != label.deg) {
                    label.deg = deg
                    label.text = "Tap Splash • Tilt $deg°"
                }
                val textRight = (vessel.left - f.unit * 0.07f).coerceAtLeast(f.left + f.cw * 0.28f)
                val textW = (textRight - f.left).coerceAtLeast(24f)
                val tx = when (tokens.paintAlign) {
                    Paint.Align.LEFT -> f.left
                    Paint.Align.RIGHT -> textRight
                    else -> f.left + textW * 0.5f
                }
                if (customization.showSubtitle) {
                    IosKit.text(
                        canvas, label.text, tx, bodyTop + bodyH * 0.76f, textW,
                        tpShadow(f, f.unit * 0.074f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 8f, 15f)
                    )
                }
            }
        }
    }

    /** Lava lamp tilt subtitle drawn in drawDynamics so the live tilt value updates per frame. */
    private fun drawLavaTiltSubtitle(
        canvas: Canvas,
        f: IosFrame,
        customization: WidgetCustomization,
        tokens: WidgetVisualTokens,
        bodyTop: Float,
        bodyH: Float,
        tiltDeg: Float
    ) {
        if (!customization.showSubtitle) return
        val label = tiltLabels.get()!!
        val deg = tiltDeg.roundToInt()
        if (deg != label.deg) {
            label.deg = deg
            label.text = "Tap Splash • Tilt $deg°"
        }
        val vessel = vesselRect.get()!!
        val textRight = (vessel.left - f.unit * 0.07f).coerceAtLeast(f.left + f.cw * 0.28f)
        val textW = (textRight - f.left).coerceAtLeast(24f)
        val tx = when (tokens.paintAlign) {
            Paint.Align.LEFT -> f.left
            Paint.Align.RIGHT -> textRight
            else -> f.left + textW * 0.5f
        }
        IosKit.text(
            canvas, label.text, tx, bodyTop + bodyH * 0.80f, textW,
            tpShadow(f, f.unit * 0.074f, tokens.fgPrimary, true, tokens.paintAlign, 0f, 8f, 15f)
        )
    }

    /** Rising bubble lanes used by the vessel widgets (deterministic, allocation-free). */
    private fun drawBubbles(
        canvas: Canvas,
        vessel: RectF,
        wavePhase: Float,
        frac: Float,
        lanes: Int,
        paint: Paint,
        shimmer: Float,
        inset: Float
    ) {
        val w = vessel.width()
        val h = vessel.height()
        val innerH = h * (1f - inset * 2f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (w * 0.026f).coerceIn(1f, 2.4f)
        for (i in 0 until lanes) {
            val speed = 0.50f + i * 0.15f
            val t = (((wavePhase * speed + i * 0.37f) % TAU) + TAU) % TAU / TAU
            val laneX = if (lanes <= 1) 0.5f else 0.28f + (i.toFloat() / (lanes - 1)) * 0.44f
            val bx = vessel.left + w * (laneX + 0.05f * sin(wavePhase * 1.7f + i * 2.1f))
            val by = vessel.bottom - h * inset - t * innerH * frac.coerceIn(0.08f, 1f)
            val r = w * (0.034f + i * 0.010f)
            val alpha = ((95 + 65 * (1f - t)) * shimmer).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, 235, 245, 255)
            canvas.drawCircle(bx, by, r, paint)
        }
        paint.style = Paint.Style.FILL
    }

    private fun buildVesselPath(path: Path, rect: RectF, radius: Float, shape: Int) {
        path.reset()
        if (shape == SHAPE_OVAL) {
            path.addOval(rect, Path.Direction.CW)
        } else {
            path.addRoundRect(rect, radius, radius, Path.Direction.CW)
        }
    }

    /** Fills [out] with the widget vessel bounds and returns its corner radius. */
    private fun layoutVessel(
        widgetId: String,
        f: IosFrame,
        bodyTop: Float,
        bodyBottom: Float,
        out: RectF
    ): Float {
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(8f)
        val cy = bodyTop + bodyH * 0.5f
        return when (widgetId) {
            "liquid_battery_cell" -> {
                val w = min(f.cw * 0.26f, bodyH * 0.44f)
                val h = bodyH * 0.84f
                out.set(f.right - w, cy - h * 0.5f, f.right, cy + h * 0.5f)
                w * 0.28f
            }
            "liquid_screen_time_beaker" -> {
                val w = min(f.cw * 0.26f, bodyH * 0.44f)
                val h = bodyH * 0.86f
                out.set(f.right - w, cy - h * 0.5f, f.right, cy + h * 0.5f)
                w * 0.14f
            }
            "liquid_hydro_flask" -> {
                val w = min(f.cw * 0.30f, bodyH * 0.42f)
                val h = bodyH * 0.86f
                out.set(f.right - w, cy - h * 0.5f, f.right, cy + h * 0.5f)
                w * 0.30f
            }
            "liquid_mercury_level" -> {
                val h = bodyH * 0.32f
                val top = bodyTop + bodyH * 0.60f
                out.set(f.left, top, f.right, top + h)
                h * 0.5f
            }
            "liquid_physics_telemetry" -> {
                val top = bodyTop + bodyH * 0.24f
                out.set(f.left, top, f.right, bodyBottom)
                min(f.cw, f.unit) * 0.05f
            }
            "liquid_hourglass" -> {
                val w = min(f.cw * 0.31f, bodyH * 0.44f)
                val h = bodyH * 0.84f
                out.set(f.right - w, cy - h * 0.5f, f.right, cy + h * 0.5f)
                w * 0.24f
            }
            "liquid_mana_orb" -> {
                val r = min(f.cw * 0.21f, bodyH * 0.34f)
                val oy = bodyTop + bodyH * 0.47f
                val cx = f.right - r
                out.set(cx - r, oy - r, cx + r, oy + r)
                r
            }
            "liquid_zen_ripple" -> {
                val d = min(bodyH * 0.80f, f.cw * 0.42f)
                out.set(f.right - d, cy - d * 0.5f, f.right, cy + d * 0.5f)
                d * 0.5f
            }
            "liquid_lava_lamp" -> {
                val w = min(f.cw * 0.30f, bodyH * 0.42f)
                val h = bodyH * 0.86f
                out.set(f.right - w, cy - h * 0.5f, f.right, cy + h * 0.5f)
                w * 0.38f
            }
            else -> {
                // liquid_prism_chamber
                val w = min(f.cw * 0.36f, bodyH * 0.52f)
                val h = bodyH * 0.86f
                out.set(f.right - w, cy - h * 0.5f, f.right, cy + h * 0.5f)
                w * 0.10f
            }
        }
    }

    private fun drawVesselChrome(
        canvas: Canvas,
        f: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        vessel: RectF,
        radius: Float,
        shape: Int,
        tokens: WidgetVisualTokens
    ) {
        val paint = vesselPaint.get()!!
        paint.reset()
        paint.isAntiAlias = true
        paint.style = Paint.Style.STROKE
        val w = vessel.width()
        val h = vessel.height()
        val strokeW = (min(w, h) * 0.045f).coerceIn(1.6f, 4.5f)
        paint.strokeWidth = strokeW
        paint.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 195)
        if (shape == SHAPE_OVAL) {
            canvas.drawOval(vessel, paint)
        } else {
            canvas.drawRoundRect(vessel, radius, radius, paint)
        }
        // Inner glass rim
        paint.strokeWidth = (strokeW * 0.40f).coerceIn(1f, 2f)
        paint.color = Color.argb(if (tokens.isDark) 105 else 150, 255, 255, 255)
        val inset = min(w, h) * 0.07f
        val inner = ctrlRect.get()!!
        inner.set(vessel.left + inset, vessel.top + inset, vessel.right - inset, vessel.bottom - inset)
        if (shape == SHAPE_OVAL) {
            canvas.drawOval(inner, paint)
        } else {
            canvas.drawRoundRect(inner, (radius - inset).coerceAtLeast(1f), (radius - inset).coerceAtLeast(1f), paint)
        }
        // Top-left sheen arc
        paint.color = Color.argb(if (tokens.isDark) 130 else 175, 255, 255, 255)
        canvas.drawArc(
            vessel.left + w * 0.14f, vessel.top + w * 0.14f,
            vessel.left + w * 0.44f, vessel.top + w * 0.44f,
            -165f, 70f, false, paint
        )

        when (widgetId) {
            "liquid_battery_cell" -> {
                // Battery cap above the cell
                val capW = w * 0.42f
                val capH = h * 0.055f
                val capRect = ctrlRect.get()!!
                capRect.set(
                    vessel.centerX() - capW * 0.5f, vessel.top - capH * 1.35f,
                    vessel.centerX() + capW * 0.5f, vessel.top - capH * 0.35f
                )
                paint.style = Paint.Style.FILL
                paint.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 200)
                canvas.drawRoundRect(capRect, capH * 0.4f, capH * 0.4f, paint)
                paint.style = Paint.Style.STROKE
                // Measurement ticks left of the cell
                paint.color = WidgetVisualTokens.withAlpha(tokens.fgMuted, 190)
                paint.strokeWidth = (f.unit * 0.007f).coerceIn(1f, 1.8f)
                val tickLeft = vessel.left - f.unit * 0.075f
                for (i in 1..4) {
                    val ty = vessel.top + h * (i / 5f)
                    val len = if (i % 2 == 0) f.unit * 0.05f else f.unit * 0.028f
                    canvas.drawLine(tickLeft, ty, tickLeft + len, ty, paint)
                }
            }
            "liquid_screen_time_beaker" -> {
                paint.color = WidgetVisualTokens.withAlpha(tokens.fgMuted, 200)
                paint.strokeWidth = (f.unit * 0.008f).coerceIn(1f, 2f)
                val tickRight = vessel.right - w * 0.07f
                for (i in 1..4) {
                    val ty = vessel.top + h * (i / 5f)
                    val len = if (i % 2 == 0) w * 0.16f else w * 0.09f
                    canvas.drawLine(tickRight - len, ty, tickRight, ty, paint)
                }
            }
            "liquid_hydro_flask" -> {
                // Bottle neck highlight band
                paint.color = WidgetVisualTokens.withAlpha(tokens.secondaryTint, 190)
                paint.strokeWidth = (h * 0.018f).coerceIn(1.4f, 3f)
                canvas.drawLine(
                    vessel.left + w * 0.24f, vessel.top + h * 0.10f,
                    vessel.right - w * 0.24f, vessel.top + h * 0.10f, paint
                )
            }
            "liquid_mercury_level" -> {
                // Center zero tick + end caps
                paint.color = WidgetVisualTokens.withAlpha(tokens.fgPrimary, 170)
                paint.strokeWidth = (h * 0.055f).coerceIn(1.2f, 2.4f)
                canvas.drawLine(vessel.centerX(), vessel.top + h * 0.14f, vessel.centerX(), vessel.bottom - h * 0.14f, paint)
                paint.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 160)
                canvas.drawLine(vessel.left + h * 0.16f, vessel.top + h * 0.20f, vessel.left + h * 0.16f, vessel.bottom - h * 0.20f, paint)
                canvas.drawLine(vessel.right - h * 0.16f, vessel.top + h * 0.20f, vessel.right - h * 0.16f, vessel.bottom - h * 0.20f, paint)
            }
            "liquid_physics_telemetry" -> {
                // Tank corner brackets
                paint.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 170)
                paint.strokeWidth = (f.unit * 0.008f).coerceIn(1.2f, 2.2f)
                val b = f.unit * 0.06f
                canvas.drawLine(vessel.left, vessel.top, vessel.left + b, vessel.top, paint)
                canvas.drawLine(vessel.left, vessel.top, vessel.left, vessel.top + b, paint)
                canvas.drawLine(vessel.right, vessel.bottom, vessel.right - b, vessel.bottom, paint)
                canvas.drawLine(vessel.right, vessel.bottom, vessel.right, vessel.bottom - b, paint)
            }
            "liquid_hourglass" -> {
                val cx = vessel.centerX()
                val topY = vessel.top + h * 0.05f
                val botY = vessel.bottom - h * 0.05f
                val midY = (topY + botY) * 0.5f
                val hr = w * 0.40f
                paint.color = WidgetVisualTokens.withAlpha(tokens.glowTint, 220)
                paint.strokeWidth = (min(w, h) * 0.045f).coerceIn(1.6f, 3.4f)
                paint.strokeJoin = Paint.Join.ROUND
                val glass = sidePath.get()!!
                glass.reset()
                glass.moveTo(cx - hr, topY)
                glass.lineTo(cx + hr, topY)
                glass.lineTo(cx, midY)
                glass.close()
                glass.moveTo(cx, midY)
                glass.lineTo(cx - hr, botY)
                glass.lineTo(cx + hr, botY)
                glass.close()
                canvas.drawPath(glass, paint)
                paint.strokeJoin = Paint.Join.MITER
                // Top / bottom caps
                paint.color = WidgetVisualTokens.withAlpha(tokens.primaryTint, 200)
                paint.strokeWidth = (h * 0.03f).coerceIn(1.6f, 3.4f)
                canvas.drawLine(cx - hr * 1.18f, topY, cx + hr * 1.18f, topY, paint)
                canvas.drawLine(cx - hr * 1.18f, botY, cx + hr * 1.18f, botY, paint)
            }
            "liquid_mana_orb" -> {
                paint.color = WidgetVisualTokens.withAlpha(tokens.secondaryTint, 175)
                paint.strokeWidth = (f.unit * 0.009f).coerceIn(1.2f, 2.2f)
                canvas.drawCircle(vessel.centerX(), vessel.centerY(), w * 0.34f, paint)
            }
            "liquid_zen_ripple" -> {
                paint.color = WidgetVisualTokens.withAlpha(tokens.secondaryTint, 165)
                paint.strokeWidth = (f.unit * 0.009f).coerceIn(1.2f, 2.2f)
                canvas.drawCircle(vessel.centerX(), vessel.centerY(), w * 0.40f, paint)
            }
            "liquid_lava_lamp" -> {
                // Cap ring on the bottle neck
                paint.color = WidgetVisualTokens.withAlpha(tokens.primaryTint, 210)
                paint.strokeWidth = (h * 0.024f).coerceIn(1.6f, 3.2f)
                canvas.drawLine(
                    vessel.centerX(), vessel.top - h * 0.015f,
                    vessel.centerX(), vessel.top + h * 0.035f, paint
                )
            }
            else -> {
                // liquid_prism_chamber: edge highlights hint at the spectral bands
                val colors = SPECTRAL
                for (i in 0..2) {
                    paint.color = Color.argb(150, Color.red(colors[i]), Color.green(colors[i]), Color.blue(colors[i]))
                    paint.strokeWidth = (f.unit * 0.008f).coerceIn(1.2f, 2.2f)
                    val y = vessel.top + h * (0.14f + i * 0.08f)
                    canvas.drawLine(vessel.left + w * 0.12f, y, vessel.left + w * 0.42f, y, paint)
                }
            }
        }
    }

    private fun tpShadow(
        f: IosFrame,
        rawSize: Float,
        color: Int,
        bold: Boolean,
        align: Paint.Align,
        spacing: Float,
        min: Float,
        max: Float
    ): TextPaint {
        val p = tp(f, rawSize, color, bold, align, spacing, min, max)
        val lum = (Color.red(color) * 0.299f + Color.green(color) * 0.587f + Color.blue(color) * 0.114f) / 255f
        val shadow = if (lum > 0.55f) Color.argb(175, 0, 0, 0) else Color.argb(190, 255, 255, 255)
        val r = (f.unit * 0.020f).coerceIn(2f, 5f)
        p.setShadowLayer(r, 0f, r * 0.4f, shadow)
        return p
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
