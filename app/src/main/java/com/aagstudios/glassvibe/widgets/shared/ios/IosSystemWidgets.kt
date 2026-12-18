package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.utils.SystemHardwareInfo
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens

/** Eight independent iOS-style system, storage and network layouts. */
object IosSystemWidgets {

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        val hardware = sysData.systemHardware
        when (widgetId) {
            "sys_ram" -> drawRam(canvas, frame, customization, hardware)
            "sys_storage" -> drawStorage(canvas, frame, customization, hardware)
            "sys_cpu" -> drawCpu(canvas, frame, customization, hardware)
            "sys_network" -> drawNetwork(canvas, frame, customization, hardware)
            "sys_wifi" -> drawWifi(canvas, frame, customization, hardware)
            "sys_mobile_data" -> drawMobileData(canvas, frame, customization, hardware)
            "sys_device_info" -> drawDeviceInfo(canvas, frame, customization, sysData)
            "sys_dashboard" -> drawDashboard(canvas, frame, customization, sysData)
            else -> drawDashboard(canvas, frame, customization, sysData)
        }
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
    ): TextPaint {
        val tokens = f.tokens
        return IosKit.paint(
            size = f.size(rawSize, min, max),
            color = color,
            typeface = if (bold) tokens.boldTypeface else tokens.regularTypeface,
            align = align,
            letterSpacing = spacing
        )
    }

    private fun header(canvas: Canvas, f: IosFrame, c: WidgetCustomization, text: String) {
        if (!c.showHeader) return
        IosKit.text(
            canvas, text.uppercase(), f.left, f.top + f.ch * 0.085f, f.cw * 0.8f,
            tp(f, f.ch * 0.095f, f.tokens.fgSecondary, true, spacing = 0.14f, min = 7f, max = 14f)
        )
    }

    private fun connected(h: SystemHardwareInfo): Boolean =
        h.isOnline || (h.transportKind.isNotBlank() && !h.transportKind.equals("Offline", true) && !h.transportKind.equals("None", true))

    private fun transportLabel(h: SystemHardwareInfo): String = when {
        !connected(h) -> "Offline"
        h.transportKind.isNotBlank() && !h.transportKind.equals("None", true) -> IosKit.sanitizeLabel(h.transportKind, "Online")
        else -> "Online"
    }

    private fun androidShort(version: String): String {
        val raw = version.trim()
        if (raw.isEmpty()) return IosFormat.DASH
        return raw.removePrefix("Android ").trim().ifEmpty { raw }
    }

    private fun ringFraction(percent: Int, valid: Boolean): Float? =
        if (valid) percent.coerceIn(0, 100) / 100f else null

    /** sys_ram: memory ring with used / total line. */
    private fun drawRam(canvas: Canvas, f: IosFrame, c: WidgetCustomization, h: SystemHardwareInfo) {
        val tokens = f.tokens
        val valid = h.ramTotalGb > 0f
        header(canvas, f, c, "Memory")
        val topSpace = if (c.showHeader) f.ch * 0.13f else 0f
        val area = minOf(f.cw, f.ch - topSpace)
        val radius = (area * 0.34f).coerceAtLeast(16f)
        val cx = f.cx
        val cy = f.top + topSpace + (f.ch - topSpace - f.ch * 0.10f) * 0.5f
        val stroke = (radius * 0.17f).coerceIn(4f, 14f)
        IosMetricDraw.ring(canvas, cx, cy, radius, stroke, ringFraction(h.ramPercent, valid), tokens, tokens.glowTint)
        val valuePaint = tp(f, radius * 0.60f, tokens.fgPrimary, true, Paint.Align.CENTER, min = 13f, max = 54f)
        IosKit.text(
            canvas, if (valid) IosFormat.pct(h.ramPercent) else IosFormat.DASH,
            cx, cy + valuePaint.textSize * 0.32f, radius * 1.74f, valuePaint
        )
        IosKit.text(
            canvas, IosFormat.gbRange(h.ramUsedGb, h.ramTotalGb), cx, f.bottom, f.cw * 0.88f,
            tp(f, f.ch * 0.11f, tokens.fgSecondary, false, Paint.Align.CENTER, min = 8f, max = 17f)
        )
    }

    /** sys_storage: big percentage, bar, internal and external rows. */
    private fun drawStorage(canvas: Canvas, f: IosFrame, c: WidgetCustomization, h: SystemHardwareInfo) {
        val tokens = f.tokens
        val valid = h.storageTotalGb > 0f
        header(canvas, f, c, "Storage")
        val bigPaint = tp(f, f.ch * 0.34f, tokens.fgPrimary, true, min = 16f, max = 56f)
        IosKit.text(
            canvas, if (valid) IosFormat.pct(h.storagePercent) else IosFormat.DASH,
            f.left, f.top + f.ch * (if (c.showHeader) 0.46f else 0.34f), f.cw * 0.56f, bigPaint
        )
        val freeValid = valid
        val freeGb = (h.storageTotalGb - h.storageUsedGb).coerceAtLeast(0f)
        IosKit.text(
            canvas, if (freeValid) "${IosFormat.gb(freeGb)} GB free" else "No storage data",
            f.right, f.top + f.ch * (if (c.showHeader) 0.30f else 0.20f), f.cw * 0.42f,
            tp(f, f.ch * 0.115f, tokens.fgSecondary, true, Paint.Align.RIGHT, min = 8f, max = 16f)
        )
        val barTop = f.top + f.ch * (if (c.showHeader) 0.54f else 0.42f)
        val barRect = RectF(f.left, barTop, f.right, barTop + (f.ch * 0.075f).coerceIn(5f, 14f))
        IosMetricDraw.bar(canvas, barRect, ringFraction(h.storagePercent, valid), tokens, tokens.glowTint)
        if (!c.showSubtitle) return
        val rowTop = f.top + f.ch * 0.70f
        val rowH = (f.bottom - rowTop) * 0.5f
        val rows = listOf(
            "Internal" to IosFormat.gbRange(h.storageUsedGb, h.storageTotalGb),
            "External" to IosFormat.externalLabel(h)
        )
        rows.forEachIndexed { i, (label, value) ->
            val y = rowTop + rowH * i
            if (rowH < 8f) return@forEachIndexed
            val base = y + rowH * 0.68f
            IosKit.text(canvas, label, f.left, base, f.cw * 0.36f, tp(f, rowH * 0.40f, tokens.fgSecondary, false, min = 7f, max = 15f))
            IosKit.text(canvas, value, f.right, base, f.cw * 0.60f, tp(f, rowH * 0.42f, tokens.fgPrimary, true, Paint.Align.RIGHT, min = 7f, max = 16f))
        }
    }

    /** sys_cpu: big CPU percentage with usage bar and core count. */
    private fun drawCpu(canvas: Canvas, f: IosFrame, c: WidgetCustomization, h: SystemHardwareInfo) {
        val tokens = f.tokens
        val usage = h.cpuUsagePercent
        header(canvas, f, c, "CPU")
        val discR = (minOf(f.cw, f.ch) * 0.115f).coerceIn(12f, 24f)
        val discCx = f.right - discR
        val discCy = f.top + discR + f.ch * 0.03f
        IosKit.glowDisc(canvas, discCx, discCy, discR * 1.35f, tokens.glowTint, if (tokens.isDark) 0.24f else 0.15f)
        IosKit.glyph(
            canvas, SharedGlyph.CPU, discCx, discCy, discR * 0.62f, tokens,
            if (tokens.isDark) tokens.fgPrimary else tokens.glowTint, tokens.glowTint
        )
        val bigPaint = tp(f, f.ch * 0.40f, tokens.fgPrimary, true, min = 18f, max = 62f)
        val valueText = IosFormat.cpuLabel(usage)
        IosKit.text(canvas, valueText, f.left, f.top + f.ch * 0.48f, f.cw * 0.68f, bigPaint)
        val barTop = f.top + f.ch * 0.60f
        val barRect = RectF(f.left, barTop, f.right, barTop + (f.ch * 0.075f).coerceIn(5f, 13f))
        IosMetricDraw.bar(canvas, barRect, if (usage == null) null else usage.coerceIn(0, 100) / 100f, tokens, tokens.glowTint)
        val coresText = "${h.cpuCores.coerceAtLeast(1)} cores · ${IosKit.sanitizeLabel(h.primaryAbi, IosFormat.DASH)}"
        IosKit.text(
            canvas, coresText, f.left, f.bottom, f.cw * 0.92f,
            tp(f, f.ch * 0.105f, tokens.fgSecondary, false, min = 7f, max = 15f)
        )
    }

    /** sys_network: compact pill with transport glyph, IP address, signal and link speed. */
    private fun drawNetwork(canvas: Canvas, f: IosFrame, c: WidgetCustomization, h: SystemHardwareInfo) {
        val tokens = f.tokens
        val online = connected(h)
        val accent = if (online) tokens.glowTint else tokens.fgMuted
        val glyph = when {
            !online -> SharedGlyph.GLOBE
            h.transportKind.equals("Wi-Fi", true) -> SharedGlyph.WIFI
            else -> SharedGlyph.GLOBE
        }
        val glyphR = (minOf(f.ch * 0.24f, f.cw * 0.11f)).coerceAtLeast(10f)
        val gcx = f.left + glyphR
        val gcy = f.cy
        IosKit.glowDisc(canvas, gcx, gcy, glyphR * 1.6f, accent, if (tokens.isDark) 0.24f else 0.16f)
        IosKit.glyph(
            canvas, glyph, gcx, gcy, glyphR, tokens,
            if (online) (if (tokens.isDark) tokens.fgPrimary else accent) else tokens.fgMuted,
            accent
        )
        val textLeft = f.left + glyphR * 2f + f.cw * 0.055f
        val rightBlockW = (f.cw * 0.28f).coerceAtLeast(30f)
        val textW = (f.right - rightBlockW - textLeft).coerceAtLeast(30f)
        if (c.showHeader) {
            IosKit.text(
                canvas, transportLabel(h).uppercase(), textLeft, f.top + f.ch * 0.30f, textW,
                tp(f, f.ch * 0.15f, accent, true, spacing = 0.08f, min = 9f, max = 20f)
            )
        }
        IosKit.text(
            canvas, "IP ${IosFormat.ipLabel(h.ipAddress)}", textLeft, f.top + f.ch * 0.58f, textW,
            tp(f, f.ch * 0.145f, tokens.fgPrimary, true, min = 8f, max = 19f)
        )
        if (c.showSubtitle) {
            IosKit.text(
                canvas, IosFormat.speedLabel(h.linkDownKbps), textLeft, f.top + f.ch * 0.82f, textW,
                tp(f, f.ch * 0.115f, tokens.fgSecondary, false, min = 7f, max = 15f)
            )
        }
        val bars = IosFormat.signalBars(h.signalBars)
        val barsW = (rightBlockW * 0.82f).coerceAtMost(rightBlockW - 4f)
        if (barsW > 8f) {
            IosMetricDraw.signalBars(
                canvas, f.right - barsW, f.top + f.ch * 0.34f, barsW, f.ch * 0.20f,
                if (online) bars else null, tokens, accent
            )
            IosKit.text(
                canvas, if (bars != null) IosFormat.signalLabel(bars) else IosFormat.DASH,
                f.right, f.top + f.ch * 0.62f, rightBlockW,
                tp(f, f.ch * 0.11f, tokens.fgSecondary, false, Paint.Align.RIGHT, min = 7f, max = 14f)
            )
        }
    }

    /** sys_wifi: Wi-Fi connection state with IP address, signal bars and link speed. */
    private fun drawWifi(canvas: Canvas, f: IosFrame, c: WidgetCustomization, h: SystemHardwareInfo) {
        val tokens = f.tokens
        val onWifi = connected(h) && h.transportKind.equals("Wi-Fi", true)
        val accent = if (onWifi) tokens.glowTint else tokens.fgMuted
        header(canvas, f, c, "Wi-Fi")
        val discR = (minOf(f.cw, f.ch) * 0.125f).coerceIn(12f, 26f)
        val discCx = f.right - discR
        val discCy = f.top + discR + f.ch * 0.02f
        if (onWifi) {
            IosKit.glowDisc(canvas, discCx, discCy, discR * 1.35f, accent, if (tokens.isDark) 0.24f else 0.15f)
        }
        IosKit.glyph(
            canvas, SharedGlyph.WIFI, discCx, discCy, discR * 0.62f, tokens,
            if (onWifi) (if (tokens.isDark) tokens.fgPrimary else accent) else tokens.fgMuted, accent
        )
        val stateText = when {
            onWifi -> "Connected"
            connected(h) -> "Not on Wi-Fi"
            else -> "Offline"
        }
        IosKit.text(
            canvas, stateText, f.left, f.top + f.ch * 0.46f, f.cw * 0.80f,
            tp(f, f.ch * 0.21f, if (onWifi) tokens.fgPrimary else tokens.fgSecondary, true, min = 12f, max = 34f)
        )
        IosKit.text(
            canvas, "IP ${IosFormat.ipLabel(h.ipAddress)}", f.left, f.top + f.ch * 0.67f, f.cw * 0.92f,
            tp(f, f.ch * 0.14f, tokens.fgPrimary, false, min = 8f, max = 19f)
        )
        val bars = IosFormat.signalBars(h.signalBars)
        val barsW = (f.cw * 0.24f).coerceIn(24f, 72f)
        val barsBottom = f.bottom - f.ch * 0.12f
        IosMetricDraw.signalBars(
            canvas, f.left, barsBottom, barsW, (f.ch * 0.13f).coerceAtLeast(8f),
            if (onWifi) bars else null, tokens, accent
        )
        val footerRight = if (onWifi) {
            if (bars != null) "Signal ${IosFormat.signalLabel(bars)} · ${IosFormat.speedLabel(h.linkDownKbps)}"
            else IosFormat.speedLabel(h.linkDownKbps)
        } else {
            IosFormat.speedLabel(h.linkDownKbps)
        }
        IosKit.text(
            canvas, footerRight, f.right, f.bottom - f.ch * 0.01f, f.cw * 0.68f,
            tp(f, f.ch * 0.11f, tokens.fgSecondary, false, Paint.Align.RIGHT, min = 7f, max = 15f)
        )
    }

    /** sys_mobile_data: cellular state, data used and signal bars with a clean offline state. */
    private fun drawMobileData(canvas: Canvas, f: IosFrame, c: WidgetCustomization, h: SystemHardwareInfo) {
        val tokens = f.tokens
        val online = connected(h)
        val onCell = online && h.transportKind.equals("Cellular", true)
        val accent = if (onCell) tokens.glowTint else tokens.fgMuted
        header(canvas, f, c, "Mobile Data")
        val bars = IosFormat.signalBars(h.signalBars)
        val barsW = (f.cw * 0.26f).coerceIn(26f, 76f)
        IosMetricDraw.signalBars(
            canvas, f.right - barsW, f.top + f.ch * 0.26f, barsW, f.ch * 0.14f,
            if (onCell) bars else null, tokens, accent
        )
        val stateText = when {
            onCell -> "Connected"
            online -> "On ${transportLabel(h)}"
            else -> "Offline"
        }
        IosKit.text(
            canvas, stateText, f.left, f.top + f.ch * 0.44f, f.cw * 0.62f,
            tp(f, f.ch * 0.17f, if (onCell) tokens.fgPrimary else tokens.fgSecondary, true, min = 10f, max = 26f)
        )
        val dataText = IosFormat.dataLabel(h.dataUsedMb)
        IosKit.text(
            canvas, dataText, f.left, f.top + f.ch * 0.72f, f.cw * 0.86f,
            tp(f, f.ch * 0.22f, if (dataText == IosFormat.DASH) tokens.fgMuted else tokens.fgPrimary, true, min = 12f, max = 32f)
        )
        if (c.showSubtitle) {
            val hint = if (dataText == IosFormat.DASH) "Data usage not available" else "Data used since boot"
            IosKit.text(
                canvas, hint, f.left, f.bottom - f.ch * 0.015f, f.cw * 0.92f,
                tp(f, f.ch * 0.105f, tokens.fgSecondary, false, min = 7f, max = 14f)
            )
        }
    }

    /** sys_device_info: Apple-like rows for device, OS, uptime, brightness and volume. */
    private fun drawDeviceInfo(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val h = sys.systemHardware
        val model = IosKit.sanitizeLabel(h.deviceModel, "Android Device")
        val titleSize = (f.ch * 0.16f).coerceIn(12f, 24f)
        IosKit.text(
            canvas, model, f.left, f.top + titleSize * 0.95f, f.cw,
            tp(f, titleSize, tokens.fgPrimary, true, min = 10f, max = 22f)
        )
        val rows = buildList {
            add("System" to androidShort(h.androidVersion))
            add("Uptime" to IosFormat.uptimeLabel(h.uptimeFormatted))
            add("Chip" to "${h.cpuCores.coerceAtLeast(1)} cores · ${IosKit.sanitizeLabel(h.primaryAbi, IosFormat.DASH)}")
            add("Brightness" to IosFormat.brightnessLabel(h.brightnessPercent))
            add("Volume" to IosFormat.volumeLabel(sys.media.volumePercent))
        }
        val rowsTop = f.top + titleSize * 1.75f
        val available = (f.bottom - rowsTop).coerceAtLeast(0f)
        val rowH = (available / rows.size).coerceAtLeast(8f)
        val divider = WidgetVisualTokens.withAlpha(tokens.fgMuted, if (tokens.isDark) 52 else 42)
        rows.forEachIndexed { index, (label, value) ->
            val y = rowsTop + rowH * index
            if (y + rowH > f.bottom + 1.5f) return@forEachIndexed
            val base = y + rowH * 0.66f
            IosKit.text(
                canvas, label, f.left, base, f.cw * 0.36f,
                tp(f, rowH * 0.45f, tokens.fgSecondary, false, min = 8f, max = 16f)
            )
            IosKit.text(
                canvas, value, f.right, base, f.cw * 0.60f,
                tp(f, rowH * 0.47f, tokens.fgPrimary, true, Paint.Align.RIGHT, min = 8f, max = 18f)
            )
            if (index < rows.size - 1) {
                IosKit.line(canvas, f.left, y + rowH, f.right, y + rowH, divider, 1f)
            }
        }
    }

    /** sys_dashboard: 2x2 big-number tiles for RAM, storage, CPU and network. */
    private fun drawDashboard(canvas: Canvas, f: IosFrame, c: WidgetCustomization, sys: RealSystemDataState) {
        val tokens = f.tokens
        val h = sys.systemHardware
        val headerSpace = if (c.showHeader) f.ch * 0.13f else 0f
        if (c.showHeader) header(canvas, f, c, "System")
        val gridTop = f.top + headerSpace
        val gridH = (f.bottom - gridTop).coerceAtLeast(20f)
        val gap = (minOf(f.cw, gridH) * 0.055f).coerceIn(4f, 12f)
        val tileW = (f.cw - gap) * 0.5f
        val tileH = (gridH - gap) * 0.5f
        val online = connected(h)
        val netAccent = if (online) tokens.glowTint else tokens.fgMuted
        data class Tile(val label: String, val value: String, val sub: String, val fraction: Float?, val glyph: SharedGlyph?, val accent: Int)

        val tiles = listOf(
            Tile(
                "RAM",
                if (h.ramTotalGb > 0f) IosFormat.pct(h.ramPercent) else IosFormat.DASH,
                IosFormat.gbRange(h.ramUsedGb, h.ramTotalGb),
                ringFraction(h.ramPercent, h.ramTotalGb > 0f),
                null,
                tokens.glowTint
            ),
            Tile(
                "STORAGE",
                if (h.storageTotalGb > 0f) IosFormat.pct(h.storagePercent) else IosFormat.DASH,
                "of ${IosFormat.gbLabel(h.storageTotalGb)}",
                ringFraction(h.storagePercent, h.storageTotalGb > 0f),
                null,
                tokens.glowTint
            ),
            Tile(
                "CPU",
                IosFormat.cpuLabel(h.cpuUsagePercent),
                "${h.cpuCores.coerceAtLeast(1)} cores",
                if (h.cpuUsagePercent == null) null else h.cpuUsagePercent.coerceIn(0, 100) / 100f,
                SharedGlyph.CPU,
                tokens.glowTint
            ),
            Tile(
                transportLabel(h),
                IosFormat.ipLabel(h.ipAddress),
                IosFormat.speedLabel(h.linkDownKbps),
                null,
                if (online && h.transportKind.equals("Wi-Fi", true)) SharedGlyph.WIFI else SharedGlyph.GLOBE,
                netAccent
            )
        )
        tiles.forEachIndexed { i, tile ->
            val col = i % 2
            val row = i / 2
            val left = f.left + col * (tileW + gap)
            val top = gridTop + row * (tileH + gap)
            val rect = RectF(left, top, left + tileW, top + tileH)
            IosMetricDraw.tile(canvas, rect, tokens, accent = i == 0 || i == 1)
            val pad = (minOf(tileW, tileH) * 0.13f).coerceIn(4f, 14f)
            val contentW = tileW - pad * 2f
            val gr = (tileH * 0.13f).coerceIn(6f, 14f)
            val labelBase = rect.top + pad + tileH * 0.09f
            if (tile.glyph != null) {
                IosKit.glyph(
                    canvas, tile.glyph, rect.right - pad - gr, labelBase - tileH * 0.035f, gr, tokens,
                    if (i == 3 && !online) tokens.fgMuted else (if (tokens.isDark) tokens.fgPrimary else tile.accent),
                    tile.accent
                )
            }
            val labelW = if (tile.glyph != null) (contentW - gr * 2f - 4f).coerceAtLeast(10f) else contentW
            IosKit.text(
                canvas, if (i == 3) tile.label.uppercase() else tile.label, rect.left + pad, labelBase, labelW,
                tp(f, tileH * 0.135f, tokens.fgSecondary, true, spacing = 0.10f, min = 6.5f, max = 13f)
            )
            if (i == 3) {
                val ipSize = minOf(tileH * 0.20f, contentW * 0.105f).coerceIn(9f, 26f)
                IosKit.text(
                    canvas, tile.value, rect.left + pad, rect.top + tileH * 0.52f, contentW,
                    tp(f, ipSize, tokens.fgPrimary, true, min = 9f, max = 26f)
                )
                val bars = IosFormat.signalBars(h.signalBars)
                val barsW = (contentW * 0.24f).coerceIn(16f, 46f)
                val barsH = (tileH * 0.12f).coerceIn(8f, 20f)
                val barsBottom = rect.bottom - pad
                IosMetricDraw.signalBars(
                    canvas, rect.left + pad, barsBottom, barsW, barsH,
                    if (online) bars else null, tokens, netAccent
                )
                IosKit.text(
                    canvas, tile.sub, rect.right - pad, barsBottom, (contentW - barsW - 8f).coerceAtLeast(20f),
                    tp(f, tileH * 0.135f, tokens.fgSecondary, false, Paint.Align.RIGHT, min = 7f, max = 14f)
                )
            } else {
                val valueSize = (tileH * 0.40f).coerceIn(14f, 42f)
                IosKit.text(
                    canvas, tile.value, rect.left + pad, rect.top + tileH * 0.57f, contentW,
                    tp(f, valueSize, tokens.fgPrimary, true, min = 14f, max = 42f)
                )
                val barH = (tileH * 0.085f).coerceIn(3.5f, 9f)
                val barRect = RectF(rect.left + pad, rect.bottom - pad - barH, rect.right - pad, rect.bottom - pad)
                IosMetricDraw.bar(canvas, barRect, tile.fraction, tokens, tile.accent)
                val subBase = barRect.top - barH * 0.85f
                IosKit.text(
                    canvas, tile.sub, rect.left + pad, subBase, contentW,
                    tp(f, tileH * 0.13f, tokens.fgSecondary, false, min = 7f, max = 13f)
                )
            }
        }
    }
}
