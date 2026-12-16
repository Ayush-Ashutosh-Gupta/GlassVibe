package com.aagstudios.glassvibe.widgets.shared

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.utils.RealSystemDataState
import kotlin.math.roundToInt

/**
 * Renders all 6 Battery & Power widgets and all 8 System & Network widgets with bespoke
 * Apple-luxury cell housings, 270-degree telemetry dials, CPU core matrices, and signal arcs.
 */
object BatterySystemSharedDrawers {

    fun drawBattery(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sys: RealSystemDataState,
        tokens: WidgetVisualTokens,
        tier: WidgetLayoutTier
    ) {
        val bat = sys.battery
        val badge = if (bat.isCharging) "⚡ ${bat.powerSource.uppercase()}" else bat.health.uppercase()
        val contentTop = SharedIconDrawer.drawHeaderAndBadge(
            canvas, w, pad, unit, widget.title, badge, customization, tokens, tier.isCompactHeight
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.fgPrimary
            typeface = tokens.boldTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.fgMuted
            typeface = tokens.regularTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.glowTint
            typeface = tokens.boldTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }

        val maxW = (w - pad * 2f).coerceAtLeast(24f)
        val ax = tokens.alignedX(pad, w - pad)
        val pctFrac = (bat.levelPercent / 100f).coerceIn(0f, 1f)

        when (widget.id) {
            "battery_circular" -> {
                val ringCx = w - pad - unit * 0.19f
                val ringCy = (contentTop + h) * 0.50f
                val ringR = minOf(unit * 0.21f, (h - contentTop) * 0.40f).coerceAtLeast(16f)
                val sw = (ringR * 0.24f).coerceIn(3f, 8f)
                val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; color = tokens.pillSurface }
                val haloP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw * 1.55f; strokeCap = Paint.Cap.ROUND; color = WidgetVisualTokens.withAlpha(tokens.glowTint, 60) }
                val fgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND; color = tokens.glowTint }
                val oval = RectF(ringCx - ringR, ringCy - ringR, ringCx + ringR, ringCy + ringR)
                canvas.drawArc(oval, 0f, 360f, false, trackP)
                canvas.drawArc(oval, -90f, 360f * pctFrac, false, haloP)
                canvas.drawArc(oval, -90f, 360f * pctFrac, false, fgP)
                if (bat.isCharging) {
                    SharedIconDrawer.drawGlyph(canvas, SharedGlyph.BOLT, ringCx, ringCy, ringR * 0.46f, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)
                }

                val textAvail = (ringCx - ringR - pad * 1.4f).coerceAtLeast(maxW * 0.52f)
                val tx = tokens.alignedX(pad, pad + textAvail)
                titlePaint.textSize = (unit * 0.24f * tokens.textScale).coerceIn(15f, 44f)
                SharedTextHelper.drawFittedText(canvas, "${bat.levelPercent}%", tx, contentTop + (h - contentTop) * 0.44f, textAvail, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.086f * tokens.textScale).coerceIn(8.5f, 17f)
                    SharedTextHelper.drawFittedText(canvas, bat.chargeStatusText, tx, contentTop + (h - contentTop) * 0.71f, textAvail, accentPaint)
                }
                if (customization.showSecondaryMetric) {
                    subPaint.textSize = (unit * 0.066f * tokens.textScale).coerceIn(8f, 14f)
                    SharedTextHelper.drawFittedText(canvas, "${bat.temperatureC.roundToInt()}°C • ${bat.voltageMv}mV", tx, contentTop + (h - contentTop) * 0.89f, textAvail, subPaint)
                }
            }

            "battery_health", "battery_stats" -> {
                titlePaint.textSize = (unit * 0.20f * tokens.textScale).coerceIn(14f, 38f)
                val heroY = contentTop + (h - contentTop) * 0.34f
                SharedTextHelper.drawFittedText(canvas, "${bat.levelPercent}%", ax, heroY, maxW * 0.6f, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.084f * tokens.textScale).coerceIn(8.5f, 17f)
                    val mid = if (widget.id == "battery_health") "${bat.health} • ${bat.technology}" else "${bat.chargeStatusText} • ${bat.powerSource}"
                    SharedTextHelper.drawFittedText(canvas, mid, ax, heroY + unit * 0.11f, maxW, accentPaint)
                }
                val gap = unit * 0.036f
                val cardW = (maxW - gap * 2f) / 3f
                val cardH = (h - (heroY + unit * 0.18f) - pad * 0.6f).coerceIn(22f, unit * 0.28f)
                val rowTop = (h - pad * 0.6f - cardH).coerceAtLeast(heroY + unit * 0.15f)
                val cells = if (widget.id == "battery_health") {
                    listOf("TEMP" to "${bat.temperatureC.roundToInt()}°C", "VOLT" to "${bat.voltageMv}mV", "TECH" to bat.technology)
                } else {
                    listOf("TEMP" to "${bat.temperatureC.roundToInt()}°C", "CURR" to "${bat.currentMa ?: "--"}mA", "SRC" to bat.powerSource.take(5))
                }
                cells.forEachIndexed { idx, (k, v) ->
                    val rect = RectF(pad + idx * (cardW + gap), rowTop, pad + idx * (cardW + gap) + cardW, rowTop + cardH)
                    SharedIconDrawer.drawGlassSubCard(canvas, rect, unit * 0.05f, tokens, if (idx == 0) tokens.glowTint else null)
                    val kp = Paint(subPaint).apply { textAlign = Paint.Align.CENTER; textSize = (cardH * 0.28f).coerceIn(7f, 11.5f) }
                    val vp = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = (cardH * 0.38f).coerceIn(8.5f, 15f) }
                    canvas.drawText(k, rect.centerX(), rect.top + cardH * 0.40f, kp)
                    SharedTextHelper.drawFittedText(canvas, v, rect.centerX(), rect.bottom - cardH * 0.18f, rect.width() - 6f, vp)
                }
            }

            else -> {
                // battery_liquid, battery_minimal, battery_charging_anim
                val bodyW = unit * 0.34f
                val bodyH = unit * 0.16f
                val cellRight = w - pad - unit * 0.03f
                val cellLeft = (cellRight - bodyW).coerceAtLeast(w * 0.56f)
                val cellTop = contentTop + (h - contentTop) * 0.24f
                val cellRect = RectF(cellLeft, cellTop, cellRight, cellTop + bodyH)
                val chamberBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.cardInnerSurface }
                canvas.drawRoundRect(cellRect, bodyH * 0.28f, bodyH * 0.28f, chamberBg)
                val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = tokens.pillBorder }
                canvas.drawRoundRect(cellRect, bodyH * 0.28f, bodyH * 0.28f, rim)
                // Battery cap nub
                canvas.drawRoundRect(RectF(cellRight + 1.5f, cellRect.centerY() - bodyH * 0.22f, cellRight + 5f, cellRect.centerY() + bodyH * 0.22f), 2f, 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.pillBorder })
                val fillW = ((cellRect.width() - 6f) * pctFrac).coerceAtLeast(4f)
                val fillRect = RectF(cellRect.left + 3f, cellRect.top + 3f, cellRect.left + 3f + fillW, cellRect.bottom - 3f)
                val fillShader = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(
                        fillRect.left, fillRect.top, fillRect.right, fillRect.bottom,
                        tokens.glowTint, tokens.secondaryTint, android.graphics.Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(fillRect, bodyH * 0.2f, bodyH * 0.2f, fillShader)
                canvas.drawLine(
                    fillRect.left + 3f, fillRect.top + 2f,
                    (fillRect.right - 3f).coerceAtLeast(fillRect.left + 3f), fillRect.top + 2f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(Color.WHITE, 120); strokeWidth = 1.2f }
                )

                val textAvail = (cellLeft - pad * 1.4f).coerceAtLeast(maxW * 0.52f)
                val tx = tokens.alignedX(pad, pad + textAvail)
                titlePaint.textSize = (unit * 0.24f * tokens.textScale).coerceIn(15f, 44f)
                SharedTextHelper.drawFittedText(canvas, "${bat.levelPercent}%", tx, contentTop + (h - contentTop) * 0.44f, textAvail, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.086f * tokens.textScale).coerceIn(8.5f, 17f)
                    SharedTextHelper.drawFittedText(canvas, bat.chargeStatusText, tx, contentTop + (h - contentTop) * 0.72f, textAvail, accentPaint)
                }
                if (customization.showSecondaryMetric && widget.id != "battery_minimal") {
                    SharedIconDrawer.drawProgressPill(canvas, RectF(pad, h - pad - 5f, w - pad, h - pad), pctFrac, tokens)
                }
            }
        }
    }

    fun drawSystem(
        canvas: Canvas,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sys: RealSystemDataState,
        tokens: WidgetVisualTokens,
        tier: WidgetLayoutTier
    ) {
        val hw = sys.systemHardware
        val badge = when (widget.id) {
            "sys_network", "sys_wifi", "sys_mobile_data" -> if (hw.isOnline) "ONLINE" else "OFFLINE"
            "sys_cpu" -> "${hw.cpuCores} CORES"
            "sys_device_info" -> hw.primaryAbi.uppercase()
            else -> hw.networkType.uppercase().take(10)
        }
        val contentTop = SharedIconDrawer.drawHeaderAndBadge(
            canvas, w, pad, unit, widget.title, badge, customization, tokens, tier.isCompactHeight
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.fgPrimary
            typeface = tokens.boldTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.fgMuted
            typeface = tokens.regularTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.glowTint
            typeface = tokens.boldTypeface
            fontFeatureSettings = "tnum"
            textAlign = tokens.paintAlign
        }
        val maxW = (w - pad * 2f).coerceAtLeast(24f)
        val ax = tokens.alignedX(pad, w - pad)

        when (widget.id) {
            "sys_dashboard" -> {
                val gap = unit * 0.04f
                val cardW = (maxW - gap) * 0.5f
                val cardH = ((h - contentTop - pad - gap) * 0.5f).coerceAtLeast(20f)
                val items = listOf(
                    Triple("RAM", "${hw.ramPercent}%", hw.ramPercent / 100f),
                    Triple("STORAGE", "${hw.storagePercent}%", hw.storagePercent / 100f),
                    Triple("CPU", "${hw.cpuCores}c", (hw.cpuCores / 12f).coerceIn(0.25f, 1f)),
                    Triple("NET", if (hw.isOnline) hw.networkType.take(6) else "Off", if (hw.isOnline) 0.85f else 0.12f)
                )
                items.forEachIndexed { idx, (lbl, valStr, frac) ->
                    val col = idx % 2
                    val row = idx / 2
                    val rect = RectF(pad + col * (cardW + gap), contentTop + row * (cardH + gap), pad + col * (cardW + gap) + cardW, contentTop + row * (cardH + gap) + cardH)
                    SharedIconDrawer.drawGlassSubCard(canvas, rect, unit * 0.055f, tokens, if (idx == 0) tokens.glowTint else null, idx == 0)
                    val lp = Paint(subPaint).apply { textAlign = Paint.Align.LEFT; textSize = (cardH * 0.26f).coerceIn(7.5f, 12f) }
                    val vp = Paint(titlePaint).apply { textAlign = Paint.Align.LEFT; textSize = (cardH * 0.36f).coerceIn(9.5f, 17f) }
                    canvas.drawText(lbl, rect.left + unit * 0.045f, rect.top + lp.textSize * 1.25f, lp)
                    SharedTextHelper.drawFittedText(canvas, valStr, rect.left + unit * 0.045f, rect.bottom - cardH * 0.25f, rect.width() - unit * 0.08f, vp)
                    SharedIconDrawer.drawProgressPill(canvas, RectF(rect.left + unit * 0.045f, rect.bottom - 7f, rect.right - unit * 0.045f, rect.bottom - 3.5f), frac, tokens)
                }
            }

            "sys_cpu" -> {
                val cores = hw.cpuCores.coerceIn(2, 8)
                val cols = if (cores <= 4) 2 else 4
                val rows = (cores + cols - 1) / cols
                val gridW = maxW * 0.44f
                val gridLeft = w - pad - gridW
                val gap = 4f
                val cellW = (gridW - gap * (cols - 1)) / cols
                val cellH = ((h - contentTop - pad - gap * (rows - 1)) / rows).coerceIn(8f, unit * 0.16f)
                val gridTop = contentTop + ((h - contentTop - pad) - (rows * cellH + (rows - 1) * gap)) * 0.45f
                for (i in 0 until cores) {
                    val r = i / cols
                    val c = i % cols
                    val rect = RectF(gridLeft + c * (cellW + gap), gridTop + r * (cellH + gap), gridLeft + c * (cellW + gap) + cellW, gridTop + r * (cellH + gap) + cellH)
                    SharedIconDrawer.drawGlassSubCard(canvas, rect, 5f, tokens, if (i % 2 == 0) tokens.glowTint else tokens.secondaryTint, i < 2)
                }
                val textAvail = (gridLeft - pad * 1.4f).coerceAtLeast(maxW * 0.46f)
                val tx = tokens.alignedX(pad, pad + textAvail)
                titlePaint.textSize = (unit * 0.21f * tokens.textScale).coerceIn(13f, 38f)
                SharedTextHelper.drawFittedText(canvas, "${hw.cpuCores} Cores", tx, contentTop + (h - contentTop) * 0.44f, textAvail, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.084f * tokens.textScale).coerceIn(8.5f, 17f)
                    SharedTextHelper.drawFittedText(canvas, hw.primaryAbi, tx, contentTop + (h - contentTop) * 0.72f, textAvail, accentPaint)
                }
                if (customization.showSecondaryMetric) {
                    subPaint.textSize = (unit * 0.066f * tokens.textScale).coerceIn(8f, 14f)
                    SharedTextHelper.drawFittedText(canvas, "Up ${hw.uptimeFormatted}", tx, contentTop + (h - contentTop) * 0.90f, textAvail, subPaint)
                }
            }

            "sys_wifi", "sys_network", "sys_mobile_data" -> {
                val speed = if (hw.linkDownKbps > 0) "${(hw.linkDownKbps / 1000f).roundToInt().coerceAtLeast(1)} Mbps" else hw.networkType
                SharedIconDrawer.drawGlyph(canvas, SharedGlyph.WIFI, w - pad - unit * 0.14f, contentTop + (h - contentTop) * 0.36f, unit * 0.14f, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)
                val textAvail = (maxW - unit * 0.30f).coerceAtLeast(maxW * 0.54f)
                val tx = tokens.alignedX(pad, pad + textAvail)
                titlePaint.textSize = (unit * 0.18f * tokens.textScale).coerceIn(12f, 34f)
                SharedTextHelper.drawFittedText(canvas, speed, tx, contentTop + (h - contentTop) * 0.42f, textAvail, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.086f * tokens.textScale).coerceIn(8.5f, 17f)
                    SharedTextHelper.drawFittedText(canvas, "${hw.networkType} • ${hw.transportKind}", tx, contentTop + (h - contentTop) * 0.70f, maxW, accentPaint)
                }
                if (customization.showSecondaryMetric) {
                    subPaint.textSize = (unit * 0.066f * tokens.textScale).coerceIn(8f, 14f)
                    SharedTextHelper.drawFittedText(canvas, if (hw.isOnline) "Connected • ${hw.uptimeFormatted}" else "No active link", ax, contentTop + (h - contentTop) * 0.89f, maxW, subPaint)
                }
            }

            "sys_device_info" -> {
                titlePaint.textSize = (unit * 0.135f * tokens.textScale).coerceIn(11f, 26f)
                SharedTextHelper.drawFittedText(canvas, hw.deviceModel, ax, contentTop + (h - contentTop) * 0.36f, maxW, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.088f * tokens.textScale).coerceIn(9f, 18f)
                    SharedTextHelper.drawFittedText(canvas, "${hw.androidVersion} • ${hw.primaryAbi}", ax, contentTop + (h - contentTop) * 0.65f, maxW, accentPaint)
                }
                if (customization.showSecondaryMetric) {
                    subPaint.textSize = (unit * 0.068f * tokens.textScale).coerceIn(8f, 14.5f)
                    SharedTextHelper.drawFittedText(canvas, "${hw.cpuCores} Cores • Uptime ${hw.uptimeFormatted}", ax, contentTop + (h - contentTop) * 0.88f, maxW, subPaint)
                }
            }

            else -> {
                // sys_ram, sys_storage
                val isStorage = widget.id == "sys_storage"
                val pct = if (isStorage) hw.storagePercent else hw.ramPercent
                val ringCx = w - pad - unit * 0.17f
                val ringCy = (contentTop + h) * 0.48f
                val ringR = unit * 0.165f
                val oval = RectF(ringCx - ringR, ringCy - ringR, ringCx + ringR, ringCy + ringR)
                val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.24f; color = tokens.pillSurface }
                val haloP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.36f; strokeCap = Paint.Cap.ROUND; color = WidgetVisualTokens.withAlpha(tokens.glowTint, 60) }
                val fgP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringR * 0.24f; strokeCap = Paint.Cap.ROUND; color = tokens.glowTint }
                canvas.drawArc(oval, 0f, 360f, false, trackP)
                canvas.drawArc(oval, -90f, 3.6f * pct, false, haloP)
                canvas.drawArc(oval, -90f, 3.6f * pct, false, fgP)

                val textAvail = (ringCx - ringR - pad * 1.4f).coerceAtLeast(maxW * 0.54f)
                val tx = tokens.alignedX(pad, pad + textAvail)
                titlePaint.textSize = (unit * 0.22f * tokens.textScale).coerceIn(14f, 40f)
                SharedTextHelper.drawFittedText(canvas, "$pct%", tx, contentTop + (h - contentTop) * 0.42f, textAvail, titlePaint)
                if (customization.showSubtitle) {
                    val sub = if (isStorage) {
                        "${"%.1f".format(hw.storageUsedGb)} / ${"%.0f".format(hw.storageTotalGb)} GB"
                    } else {
                        "${"%.1f".format(hw.ramUsedGb)} / ${"%.1f".format(hw.ramTotalGb)} GB"
                    }
                    accentPaint.textSize = (unit * 0.084f * tokens.textScale).coerceIn(8.5f, 17f)
                    SharedTextHelper.drawFittedText(canvas, sub, tx, contentTop + (h - contentTop) * 0.69f, textAvail, accentPaint)
                }
                SharedIconDrawer.drawProgressPill(canvas, RectF(pad, h - pad - 5f, w - pad, h - pad), pct / 100f, tokens)
            }
        }
    }
}
