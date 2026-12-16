package com.aagstudios.glassvibe.widgets.shared

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.utils.RealSystemDataState
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renders all 10 Liquid Physics Showcase widgets and all 16 Lifestyle & Personal widgets.
 */
object LiquidLifestyleSharedDrawers {

    fun drawLiquidShowcase(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sys: RealSystemDataState,
        tokens: WidgetVisualTokens,
        tier: WidgetLayoutTier,
        mode: SharedRenderMode
    ) {
        val badge = customization.viscosity.label.uppercase(Locale.getDefault())
        val contentTop = SharedIconDrawer.drawHeaderAndBadge(
            canvas, w, pad, unit, widget.title, badge, customization, tokens, tier.isCompactHeight,
            drawVisible = mode.drawsChromeOnCanvas
        )
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgPrimary; typeface = tokens.boldTypeface; fontFeatureSettings = "tnum"; textAlign = tokens.paintAlign }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgMuted; typeface = tokens.regularTypeface; fontFeatureSettings = "tnum"; textAlign = tokens.paintAlign }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint; typeface = tokens.boldTypeface; fontFeatureSettings = "tnum"; textAlign = tokens.paintAlign }

        val maxW = (w - pad * 2f).coerceAtLeast(24f)
        val ax = tokens.alignedX(pad, w - pad)
        val ctrlH = if (!tier.isCompactHeight) unit * 0.17f else 0f
        val bodyBottom = h - pad - ctrlH - (if (ctrlH > 0f) 5f else 0f)

        val drawStaticText = mode != SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE

        when (widget.id) {
            "liquid_battery_cell" -> {
                if (drawStaticText) {
                    val lvl = sys.battery.levelPercent
                    titlePaint.textSize = (unit * 0.24f * tokens.textScale).coerceIn(15f, 44f)
                    SharedTextHelper.drawFittedText(canvas, "$lvl%", ax, contentTop + (bodyBottom - contentTop) * 0.45f, maxW, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textSize = (unit * 0.082f * tokens.textScale).coerceIn(8.5f, 16f)
                        SharedTextHelper.drawFittedText(canvas, sys.battery.chargeStatusText, ax, contentTop + (bodyBottom - contentTop) * 0.76f, maxW, accentPaint)
                    }
                }
            }

            "liquid_screen_time_beaker" -> {
                // Laboratory graduation marks along right glass wall
                val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgMuted; strokeWidth = 1.4f }
                for (i in 1..4) {
                    val my = contentTop + (bodyBottom - contentTop) * (i / 5f)
                    val len = if (i % 2 == 0) unit * 0.08f else unit * 0.045f
                    canvas.drawLine(w - pad - len, my, w - pad, my, markPaint)
                }
                if (drawStaticText) {
                    titlePaint.textSize = (unit * 0.19f * tokens.textScale).coerceIn(13f, 36f)
                    SharedTextHelper.drawFittedText(canvas, sys.screenTime.formattedTime, ax, contentTop + (bodyBottom - contentTop) * 0.45f, maxW * 0.84f, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textSize = (unit * 0.08f * tokens.textScale).coerceIn(8.5f, 16f)
                        SharedTextHelper.drawFittedText(canvas, sys.screenTime.topAppName, ax, contentTop + (bodyBottom - contentTop) * 0.76f, maxW * 0.84f, accentPaint)
                    }
                }
            }

            "liquid_hydro_flask" -> {
                if (drawStaticText) {
                    val ml = sys.productivity.waterMl
                    val goal = sys.productivity.waterGoalMl.coerceAtLeast(1)
                    titlePaint.textSize = (unit * 0.20f * tokens.textScale).coerceIn(14f, 38f)
                    SharedTextHelper.drawFittedText(canvas, "${ml} ml", ax, contentTop + (bodyBottom - contentTop) * 0.45f, maxW, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textSize = (unit * 0.082f * tokens.textScale).coerceIn(8.5f, 16f)
                        SharedTextHelper.drawFittedText(canvas, "Goal ${goal} ml • ${(ml * 100 / goal).coerceAtMost(100)}%", ax, contentTop + (bodyBottom - contentTop) * 0.76f, maxW, accentPaint)
                    }
                }
            }

            "liquid_mercury_level" -> {
                val tiltDeg = customization.manualTiltAngleDeg
                val track = RectF(pad, contentTop + (bodyBottom - contentTop) * 0.56f, w - pad, contentTop + (bodyBottom - contentTop) * 0.84f)
                SharedIconDrawer.drawGlassSubCard(canvas, track, track.height() * 0.5f, tokens, tokens.secondaryTint)
                val norm = ((tiltDeg / 90f) + 1f) * 0.5f
                val bx = track.left + track.height() * 0.5f + (track.width() - track.height()) * norm.coerceIn(0f, 1f)
                canvas.drawCircle(bx, track.centerY(), track.height() * 0.36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint })
                canvas.drawLine(track.centerX(), track.top + 3f, track.centerX(), track.bottom - 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgPrimary; strokeWidth = 1.6f })

                if (drawStaticText) {
                    titlePaint.textSize = (unit * 0.18f * tokens.textScale).coerceIn(13f, 34f)
                    SharedTextHelper.drawFittedText(canvas, "${"%.1f".format(tiltDeg)}°", ax, contentTop + (bodyBottom - contentTop) * 0.36f, maxW, titlePaint)
                }
            }

            "liquid_physics_telemetry" -> {
                val tracePath = Path()
                val traceTop = contentTop + (bodyBottom - contentTop) * 0.54f
                val traceH = (bodyBottom - traceTop).coerceAtLeast(16f)
                for (i in 0..16) {
                    val f = i / 16f
                    val px = pad + maxW * f
                    val py = traceTop + traceH * 0.5f + sin((f * 10f + customization.manualTiltAngleDeg * 0.1f).toDouble()).toFloat() * traceH * 0.36f
                    if (i == 0) tracePath.moveTo(px, py) else tracePath.lineTo(px, py)
                }
                canvas.drawPath(tracePath, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f; color = tokens.glowTint })
                if (drawStaticText) {
                    titlePaint.textSize = (unit * 0.135f * tokens.textScale).coerceIn(10f, 24f)
                    SharedTextHelper.drawFittedText(canvas, "ω ${customization.viscosity.omega0} • ζ ${customization.viscosity.zeta}", ax, contentTop + (bodyBottom - contentTop) * 0.35f, maxW, titlePaint)
                }
            }

            "liquid_hourglass" -> {
                val cx = w - pad - unit * 0.16f
                val cy = (contentTop + bodyBottom) * 0.5f
                val hr = minOf(unit * 0.14f, (bodyBottom - contentTop) * 0.40f)
                val sec = sys.productivity.pomodoroSecondsLeft
                val frac = (sec / 1500f).coerceIn(0.10f, 0.92f)
                val fillTop = Path().apply {
                    moveTo(cx - hr * frac, cy - hr * frac)
                    lineTo(cx + hr * frac, cy - hr * frac)
                    lineTo(cx, cy)
                    close()
                }
                val fillBot = Path().apply {
                    val bf = (1f - frac * 0.85f).coerceIn(0.2f, 0.95f)
                    moveTo(cx - hr * bf, cy + hr)
                    lineTo(cx + hr * bf, cy + hr)
                    lineTo(cx, cy + hr * (1f - bf * 0.72f))
                    close()
                }
                val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 155) }
                canvas.drawPath(fillTop, fillP)
                canvas.drawPath(fillBot, fillP)
                val p = Path().apply {
                    moveTo(cx - hr, cy - hr); lineTo(cx + hr, cy - hr); lineTo(cx, cy); close()
                    moveTo(cx, cy); lineTo(cx - hr, cy + hr); lineTo(cx + hr, cy + hr); close()
                }
                canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f; color = tokens.glowTint; strokeJoin = Paint.Join.ROUND })
                if (drawStaticText) {
                    titlePaint.textSize = (unit * 0.19f * tokens.textScale).coerceIn(13f, 34f)
                    SharedTextHelper.drawFittedText(canvas, "%02d:%02d".format(sec / 60, sec % 60), ax, cy, maxW * 0.62f, titlePaint)
                }
            }

            "liquid_mana_orb", "liquid_zen_ripple" -> {
                val orbR = minOf(unit * 0.19f, (bodyBottom - contentTop) * 0.42f)
                val cx = w - pad - orbR
                val cy = (contentTop + bodyBottom) * 0.5f
                canvas.drawCircle(cx, cy, orbR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 38) })
                val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = tokens.glowTint }
                canvas.drawCircle(cx, cy, orbR, ringP)
                canvas.drawCircle(cx, cy, orbR * 0.64f, Paint(ringP).apply { color = WidgetVisualTokens.withAlpha(tokens.secondaryTint, 175) })
                canvas.drawCircle(cx, cy, orbR * 0.28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint })
                canvas.drawCircle(cx - orbR * 0.08f, cy - orbR * 0.08f, orbR * 0.09f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

                if (drawStaticText) {
                    val pct = (customization.manualLiquidLevel * 100f).roundToInt()
                    titlePaint.textSize = (unit * 0.21f * tokens.textScale).coerceIn(14f, 38f)
                    SharedTextHelper.drawFittedText(canvas, "$pct%", ax, contentTop + (bodyBottom - contentTop) * 0.46f, maxW * 0.60f, titlePaint)
                    if (customization.showSubtitle) {
                        subPaint.textSize = (unit * 0.075f * tokens.textScale).coerceIn(8f, 15f)
                        SharedTextHelper.drawFittedText(canvas, if (widget.id == "liquid_zen_ripple") "Calm Focus" else "Mana Level", ax, contentTop + (bodyBottom - contentTop) * 0.78f, maxW * 0.60f, subPaint)
                    }
                }
            }

            else -> {
                // liquid_lava_lamp, liquid_prism_chamber
                if (drawStaticText) {
                    val pct = (customization.manualLiquidLevel * 100f).roundToInt()
                    titlePaint.textSize = (unit * 0.22f * tokens.textScale).coerceIn(14f, 40f)
                    SharedTextHelper.drawFittedText(canvas, "$pct%", ax, contentTop + (bodyBottom - contentTop) * 0.46f, maxW, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textSize = (unit * 0.082f * tokens.textScale).coerceIn(8.5f, 16f)
                        SharedTextHelper.drawFittedText(canvas, "Tap Splash • Tilt ${customization.manualTiltAngleDeg.roundToInt()}°", ax, contentTop + (bodyBottom - contentTop) * 0.78f, maxW, accentPaint)
                    }
                }
            }
        }

        if (ctrlH > 0f && mode != SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE) {
            val top = h - pad - ctrlH
            val gap = unit * 0.036f
            val bw = (maxW - gap * 2f) / 3f
            listOf("-", "Splash", "+").forEachIndexed { idx, txt ->
                val rect = RectF(pad + idx * (bw + gap), top, pad + idx * (bw + gap) + bw, h - pad)
                SharedIconDrawer.drawGlassSubCard(canvas, rect, rect.height() * 0.45f, tokens, if (idx == 1) tokens.glowTint else null, idx == 1)
                val p = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = (ctrlH * 0.46f).coerceIn(8.5f, 14f); color = if (idx == 1) tokens.glowTint else tokens.fgPrimary }
                canvas.drawText(txt, rect.centerX(), rect.centerY() + p.textSize * 0.34f, p)
            }
        }
    }

    fun drawLifestyle(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sys: RealSystemDataState,
        tokens: WidgetVisualTokens,
        tier: WidgetLayoutTier,
        mode: SharedRenderMode
    ) {
        val prod = sys.productivity
        val crypto = sys.crypto
        val badge = when (widget.id) {
            "life_crypto_btc", "life_crypto_multi" -> "LIVE"
            "life_personal_info" -> prod.personalCard.statusBadge.uppercase()
            "life_water_tracker" -> "${(prod.waterMl * 100 / prod.waterGoalMl.coerceAtLeast(1)).coerceAtMost(100)}%"
            "life_photo_frame", "life_photo_spotlight" -> "PHOTO"
            else -> "GLASSVIBE"
        }
        val exemptHeader = widget.id == "life_photo_frame" || widget.id == "life_dynamic_bar" || tier.isCompactHeight
        val contentTop = SharedIconDrawer.drawHeaderAndBadge(
            canvas, w, pad, unit, widget.title, badge, customization, tokens, exemptHeader,
            drawVisible = mode.drawsChromeOnCanvas
        )
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgPrimary; typeface = tokens.boldTypeface; fontFeatureSettings = "tnum"; textAlign = tokens.paintAlign }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgMuted; typeface = tokens.regularTypeface; fontFeatureSettings = "tnum"; textAlign = tokens.paintAlign }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint; typeface = tokens.boldTypeface; fontFeatureSettings = "tnum"; textAlign = tokens.paintAlign }

        val maxW = (w - pad * 2f).coerceAtLeast(24f)
        val ax = tokens.alignedX(pad, w - pad)

        when (widget.id) {
            "life_photo_frame", "life_photo_spotlight" -> {
                if (widget.id == "life_photo_spotlight") {
                    val bar = RectF(pad, h - pad - unit * 0.16f, w - pad, h - pad)
                    SharedIconDrawer.drawGlassSubCard(canvas, bar, bar.height() * 0.45f, tokens, tokens.glowTint)
                    val p = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = (bar.height() * 0.44f).coerceIn(9f, 15f) }
                    SharedTextHelper.drawFittedText(canvas, prod.personalCard.displayName, bar.centerX(), bar.centerY() + p.textSize * 0.34f, bar.width() - 14f, p)
                }
            }

            "life_daily_quote", "life_motivation" -> {
                val quote = prod.dailyQuote
                accentPaint.textSize = (unit * 0.18f).coerceIn(14f, 30f)
                accentPaint.textAlign = Paint.Align.LEFT
                canvas.drawText("“", pad, contentTop + accentPaint.textSize * 0.8f, accentPaint)
                titlePaint.textSize = (unit * 0.095f * tokens.textScale).coerceIn(9.5f, 19f)
                val qTop = contentTop + unit * 0.09f
                SharedTextHelper.drawFittedText(canvas, quote.take(36), ax, qTop + titlePaint.textSize, maxW, titlePaint)
                if (quote.length > 36) {
                    SharedTextHelper.drawFittedText(canvas, quote.drop(36), ax, qTop + titlePaint.textSize * 2.35f, maxW, titlePaint)
                }
                if (customization.showSubtitle) {
                    subPaint.textSize = (unit * 0.068f * tokens.textScale).coerceIn(8f, 14f)
                    SharedTextHelper.drawFittedText(canvas, if (widget.id == "life_motivation") "Daily Momentum" else "Daily Reflection", ax, h - pad * 0.45f, maxW, subPaint)
                }
            }

            "life_fitness_rings", "life_daily_progress" -> {
                val ringR = minOf(unit * 0.21f, (h - contentTop) * 0.42f)
                val cx = w - pad - ringR
                val cy = (contentTop + h) * 0.50f
                val stepFrac = (prod.stepsToday / prod.stepsGoal.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 1f)
                val goalFrac = (prod.dailyGoalsCompleted / prod.dailyGoalsTotal.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 1f)
                val waterFrac = (prod.waterMl / prod.waterGoalMl.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 1f)
                listOf(
                    Triple(ringR, tokens.glowTint, stepFrac),
                    Triple(ringR * 0.72f, tokens.secondaryTint, goalFrac),
                    Triple(ringR * 0.45f, tokens.primaryTint, waterFrac)
                ).forEach { (r, col, f) ->
                    val ov = RectF(cx - r, cy - r, cx + r, cy + r)
                    canvas.drawArc(ov, 0f, 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.16f; color = tokens.pillSurface })
                    canvas.drawArc(ov, -90f, 360f * f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.16f; strokeCap = Paint.Cap.ROUND; color = col })
                }
                val textAvail = (cx - ringR - pad * 1.4f).coerceAtLeast(maxW * 0.52f)
                val tx = tokens.alignedX(pad, pad + textAvail)
                titlePaint.textSize = (unit * 0.19f * tokens.textScale).coerceIn(13f, 34f)
                val hero = if (widget.id == "life_fitness_rings") "${prod.stepsToday}" else "${prod.dailyGoalsCompleted}/${prod.dailyGoalsTotal}"
                SharedTextHelper.drawFittedText(canvas, hero, tx, contentTop + (h - contentTop) * 0.45f, textAvail, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.08f * tokens.textScale).coerceIn(8.5f, 15f)
                    SharedTextHelper.drawFittedText(canvas, "${prod.waterMl}ml • ${prod.stepsGoal} goal", tx, contentTop + (h - contentTop) * 0.76f, textAvail, accentPaint)
                }
            }

            "life_step_counter" -> {
                SharedIconDrawer.drawGlyph(canvas, SharedGlyph.FOOTSTEPS, w - pad - unit * 0.13f, contentTop + (h - contentTop) * 0.36f, unit * 0.12f, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)
                titlePaint.textSize = (unit * 0.21f * tokens.textScale).coerceIn(14f, 38f)
                SharedTextHelper.drawFittedText(canvas, "${prod.stepsToday}", ax, contentTop + (h - contentTop) * 0.44f, maxW * 0.76f, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.082f * tokens.textScale).coerceIn(8.5f, 16f)
                    SharedTextHelper.drawFittedText(canvas, "of ${prod.stepsGoal} steps", ax, contentTop + (h - contentTop) * 0.70f, maxW, accentPaint)
                }
                SharedIconDrawer.drawProgressPill(canvas, RectF(pad, h - pad - 5f, w - pad, h - pad), prod.stepsToday / prod.stepsGoal.toFloat(), tokens)
            }

            "life_water_tracker" -> {
                val ctrlH = if (!tier.isCompactHeight) unit * 0.17f else 0f
                val bodyBottom = h - pad - ctrlH - 4f
                if (mode != SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE) {
                    titlePaint.textSize = (unit * 0.21f * tokens.textScale).coerceIn(14f, 38f)
                    SharedTextHelper.drawFittedText(canvas, "${prod.waterMl} ml", ax, contentTop + (bodyBottom - contentTop) * 0.45f, maxW, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textSize = (unit * 0.082f * tokens.textScale).coerceIn(8.5f, 16f)
                        SharedTextHelper.drawFittedText(canvas, "Target ${prod.waterGoalMl} ml", ax, contentTop + (bodyBottom - contentTop) * 0.78f, maxW, accentPaint)
                    }
                    if (ctrlH > 0f) {
                        val gap = unit * 0.036f
                        val bw = (maxW - gap * 2f) / 3f
                        listOf("-250", "Splash", "+250").forEachIndexed { idx, txt ->
                            val rect = RectF(pad + idx * (bw + gap), h - pad - ctrlH, pad + idx * (bw + gap) + bw, h - pad)
                            SharedIconDrawer.drawGlassSubCard(canvas, rect, rect.height() * 0.45f, tokens, if (idx == 1) tokens.glowTint else null, idx == 1)
                            val p = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = (ctrlH * 0.44f).coerceIn(8.5f, 14f) }
                            canvas.drawText(txt, rect.centerX(), rect.centerY() + p.textSize * 0.34f, p)
                        }
                    }
                }
            }

            "life_crypto_btc", "life_crypto_multi" -> {
                val coins = if (widget.id == "life_crypto_btc") {
                    listOf(Triple("BTC", crypto.btcUsd, crypto.btcChange24h))
                } else {
                    listOf(
                        Triple("BTC", crypto.btcUsd, crypto.btcChange24h),
                        Triple("ETH", crypto.ethUsd, crypto.ethChange24h),
                        Triple("SOL", crypto.solUsd, crypto.solChange24h)
                    )
                }
                val gap = unit * 0.032f
                val cw = (maxW - gap * (coins.size - 1)) / coins.size
                val ch = (h - contentTop - pad).coerceAtLeast(28f)
                coins.forEachIndexed { idx, (sym, price, chg) ->
                    val rect = RectF(pad + idx * (cw + gap), contentTop, pad + idx * (cw + gap) + cw, contentTop + ch)
                    SharedIconDrawer.drawGlassSubCard(canvas, rect, unit * 0.06f, tokens, if (idx == 0) tokens.glowTint else null, idx == 0)
                    val sp = Paint(subPaint).apply { textAlign = Paint.Align.LEFT; textSize = (unit * 0.068f).coerceIn(8f, 14f) }
                    val pp = Paint(titlePaint).apply { textAlign = Paint.Align.LEFT; textSize = (unit * (if (coins.size == 1) 0.18f else 0.092f) * tokens.textScale).coerceIn(9.5f, 32f) }
                    val trendColor = if (chg >= 0) Color.rgb(157, 157, 157) else Color.rgb(153, 153, 153)
                    val cp = Paint(accentPaint).apply {
                        textAlign = Paint.Align.LEFT
                        textSize = (unit * 0.068f).coerceIn(8f, 14f)
                        color = trendColor
                    }
                    // Subtle sparkline trace inside tile
                    val sparkPath = Path()
                    val sx0 = rect.left + rect.width() * 0.52f
                    val sxW = rect.width() * 0.38f
                    val syBase = rect.top + sp.textSize * 1.35f
                    val offsets = if (chg >= 0) floatArrayOf(0.8f, 0.6f, 0.7f, 0.3f, 0.1f) else floatArrayOf(0.2f, 0.4f, 0.3f, 0.7f, 0.9f)
                    offsets.forEachIndexed { si, oy ->
                        val px = sx0 + sxW * (si / 4f)
                        val py = syBase + oy * 9f
                        if (si == 0) sparkPath.moveTo(px, py) else sparkPath.lineTo(px, py)
                    }
                    canvas.drawPath(sparkPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.6f; color = WidgetVisualTokens.withAlpha(trendColor, 185); strokeCap = Paint.Cap.ROUND })

                    canvas.drawText(sym, rect.left + 9f, rect.top + sp.textSize * 1.45f, sp)
                    val priceStr = if (price > 0) "$${price.roundToInt()}" else "--"
                    SharedTextHelper.drawFittedText(canvas, priceStr, rect.left + 9f, rect.centerY() + pp.textSize * 0.34f, rect.width() - 16f, pp)
                    SharedTextHelper.drawFittedText(canvas, "${if (chg >= 0) "+" else ""}${"%.1f".format(chg)}%", rect.left + 9f, rect.bottom - 9f, rect.width() - 16f, cp)
                }
            }

            "life_app_launcher", "life_quick_shortcuts" -> {
                val shortcuts = prod.shortcuts.take(3).ifEmpty {
                    listOf(
                        com.aagstudios.glassvibe.model.InstalledAppShortcut("settings", "Settings"),
                        com.aagstudios.glassvibe.model.InstalledAppShortcut("clock", "Clock"),
                        com.aagstudios.glassvibe.model.InstalledAppShortcut("studio", "Studio")
                    )
                }
                if (mode != SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE) {
                    val gap = unit * 0.04f
                    val cw = (maxW - gap * (shortcuts.size - 1)) / shortcuts.size
                    val ch = (h - contentTop - pad).coerceIn(24f, unit * 0.36f)
                    val top = contentTop + ((h - contentTop - pad) - ch) * 0.5f
                    shortcuts.forEachIndexed { idx, sc ->
                        val rect = RectF(pad + idx * (cw + gap), top, pad + idx * (cw + gap) + cw, top + ch)
                        SharedIconDrawer.drawGlassSubCard(canvas, rect, unit * 0.07f, tokens, if (idx == 2) tokens.glowTint else null, idx == 2)
                        val p = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = (unit * 0.076f * tokens.textScale).coerceIn(8.5f, 15f) }
                        SharedTextHelper.drawFittedText(canvas, sc.label, rect.centerX(), rect.centerY() + p.textSize * 0.34f, rect.width() - 10f, p)
                    }
                }
            }

            "life_dynamic_bar" -> {
                if (mode != SharedRenderMode.REMOTE_WITH_NATIVE_CLOCK) {
                    titlePaint.textSize = (unit * 0.14f * tokens.textScale).coerceIn(11f, 24f)
                    SharedTextHelper.drawFittedText(canvas, "${sys.clock.localTime}  •  ${sys.battery.levelPercent}%", ax, h * 0.56f, maxW, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textSize = (unit * 0.074f * tokens.textScale).coerceIn(8f, 14f)
                        SharedTextHelper.drawFittedText(canvas, "${sys.weather.conditionText} • ${sys.productivity.stepsToday} steps", ax, h * 0.84f, maxW, accentPaint)
                    }
                }
            }

            "life_breathing_calm" -> {
                val r = minOf(unit * 0.21f, (h - contentTop) * 0.42f)
                val cx = w - pad - r
                val cy = (contentTop + h) * 0.50f
                val petalP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = tokens.glowTint }
                canvas.drawCircle(cx, cy, r, petalP)
                canvas.drawCircle(cx, cy, r * 0.66f, Paint(petalP).apply { color = tokens.secondaryTint })
                canvas.drawCircle(cx, cy, r * 0.30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 130) })
                titlePaint.textSize = (unit * 0.16f * tokens.textScale).coerceIn(12f, 28f)
                SharedTextHelper.drawFittedText(canvas, "4 • 4 • 4", ax, contentTop + (h - contentTop) * 0.46f, maxW * 0.58f, titlePaint)
                if (customization.showSubtitle) {
                    subPaint.textSize = (unit * 0.078f * tokens.textScale).coerceIn(8f, 15f)
                    SharedTextHelper.drawFittedText(canvas, "Breathe In • Calm", ax, contentTop + (h - contentTop) * 0.76f, maxW * 0.58f, subPaint)
                }
            }

            else -> {
                // life_greeting_card, life_personal_info
                val monogramR = unit * 0.14f
                val mx = pad + monogramR
                val my = (contentTop + h) * 0.46f
                SharedIconDrawer.drawGlassSubCard(canvas, RectF(mx - monogramR, my - monogramR, mx + monogramR, my + monogramR), monogramR, tokens, tokens.glowTint, true)
                val initials = prod.personalCard.displayName.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString("").uppercase()
                val mp = Paint(accentPaint).apply { textAlign = Paint.Align.CENTER; textSize = monogramR * 0.9f }
                canvas.drawText(initials.ifBlank { "GV" }, mx, my + mp.textSize * 0.34f, mp)

                val tx = mx + monogramR + unit * 0.06f
                val avail = (w - pad - tx).coerceAtLeast(24f)
                titlePaint.textSize = (unit * 0.135f * tokens.textScale).coerceIn(11f, 24f)
                titlePaint.textAlign = Paint.Align.LEFT
                val head = if (widget.id == "life_greeting_card") "Hello, ${prod.personalCard.displayName.substringBefore(" ")}" else prod.personalCard.displayName
                SharedTextHelper.drawFittedText(canvas, head, tx, my - unit * 0.01f, avail, titlePaint)
                if (customization.showSubtitle) {
                    subPaint.textSize = (unit * 0.078f * tokens.textScale).coerceIn(8f, 15f)
                    subPaint.textAlign = Paint.Align.LEFT
                    SharedTextHelper.drawFittedText(canvas, prod.personalCard.roleTitle, tx, my + unit * 0.10f, avail, subPaint)
                }
            }
        }
    }
}
