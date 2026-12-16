package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.ReminderEntry
import com.aagstudios.glassvibe.model.TodoItem
import com.aagstudios.glassvibe.utils.BatteryInfo
import com.aagstudios.glassvibe.utils.SystemHardwareInfo
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Shared formatting and graceful-state rules for the battery, system, storage,
 * network and vitals widgets of the iOS-style kit. Never invents values: any
 * reading the device does not provide becomes "--".
 */
internal object IosFormat {
    const val DASH = "--"

    fun pct(value: Int): String = "${value.coerceIn(0, 100)}%"

    fun ratioPct(used: Float, total: Float): String =
        if (total <= 0f) DASH else "${((used / total) * 100f).roundToInt().coerceIn(0, 100)}%"

    fun gb(value: Float): String = String.format(Locale.US, "%.1f", value.coerceAtLeast(0f))

    fun gbLabel(value: Float?): String =
        if (value == null || value <= 0f) DASH else "${gb(value)} GB"

    fun gbRange(used: Float, total: Float): String =
        if (total <= 0f) DASH else "${gb(used)} / ${gb(total)} GB"

    fun batteryKnown(battery: BatteryInfo): Boolean {
        if (battery.levelPercent !in 0..100) return false
        val status = battery.chargeStatusText.trim()
        if (status.isEmpty()) return false
        if (status.equals("Unknown", ignoreCase = true)) return false
        return true
    }

    fun levelLabel(battery: BatteryInfo): String =
        if (batteryKnown(battery)) "${battery.levelPercent.coerceIn(0, 100)}%" else DASH

    fun levelFraction(battery: BatteryInfo): Float? =
        if (batteryKnown(battery)) battery.levelPercent.coerceIn(0, 100) / 100f else null

    fun statusLabel(battery: BatteryInfo): String = when {
        !batteryKnown(battery) -> "No battery data"
        battery.isCharging -> "Charging"
        battery.chargeStatusText.isNotBlank() -> battery.chargeStatusText.trim()
        else -> "On battery"
    }

    fun healthLabel(battery: BatteryInfo): String {
        val raw = IosKit.sanitizeLabel(battery.health, DASH)
        return if (raw.equals("Unknown", ignoreCase = true) || raw.isEmpty()) DASH else raw
    }

    fun tempValid(battery: BatteryInfo): Boolean {
        if (!batteryKnown(battery)) return false
        val t = battery.temperatureC
        return !t.isNaN() && t != 0f && t in -20f..100f
    }

    fun tempLabel(battery: BatteryInfo): String =
        if (tempValid(battery)) String.format(Locale.US, "%.1f°C", battery.temperatureC) else DASH

    fun voltageLabel(battery: BatteryInfo): String =
        if (battery.voltageMv > 0) "${battery.voltageMv} mV" else DASH

    fun currentLabel(battery: BatteryInfo): String =
        if (battery.currentMa != null && battery.currentMa != 0) "${battery.currentMa} mA" else DASH

    fun powerSourceLabel(battery: BatteryInfo): String {
        val raw = IosKit.sanitizeLabel(battery.powerSource, DASH)
        return if (raw.equals("Unknown", ignoreCase = true) || raw.isEmpty()) DASH else raw
    }

    fun technologyLabel(battery: BatteryInfo): String {
        val raw = IosKit.sanitizeLabel(battery.technology, DASH)
        return if (raw.equals("Unknown", ignoreCase = true) || raw.isEmpty()) DASH else raw
    }

    fun cpuLabel(value: Int?): String = if (value == null) DASH else "${value.coerceIn(0, 100)}%"

    fun brightnessLabel(value: Int?): String =
        if (value == null) DASH else "${value.coerceIn(0, 100)}%"

    fun ipLabel(value: String?): String = value?.trim()?.takeIf { it.isNotEmpty() } ?: DASH

    fun signalBars(value: Int?): Int? = value?.coerceIn(0, 4)

    fun signalLabel(value: Int?): String =
        if (value == null) DASH else "${value.coerceIn(0, 4)}/4"

    fun dataLabel(value: Long?): String = when {
        value == null || value < 0L -> DASH
        value >= 1024L -> String.format(Locale.US, "%.2f GB", value / 1024f)
        else -> "$value MB"
    }

    fun appSizeLabel(value: Float?): String =
        if (value == null || value <= 0f) DASH else "${gb(value)} MB"

    fun uptimeLabel(value: String): String = IosKit.sanitizeLabel(value, DASH)

    fun speedLabel(kbps: Int): String = when {
        kbps <= 0 -> DASH
        kbps >= 1000 -> String.format(Locale.US, "%.1f Mbps", kbps / 1000f)
        else -> "$kbps kbps"
    }

    fun connectionLabel(hardware: SystemHardwareInfo): String =
        if (hardware.isOnline) {
            IosKit.sanitizeLabel(hardware.networkType, "Online").let {
                if (it.equals("Offline", ignoreCase = true)) "Online" else it
            }
        } else {
            "Offline"
        }

    fun externalUsed(hardware: SystemHardwareInfo): Float? =
        hardware.externalStorageUsedGb?.takeIf { it > 0f && (hardware.externalStorageTotalGb ?: 0f) > 0f }

    fun externalLabel(hardware: SystemHardwareInfo): String {
        val total = hardware.externalStorageTotalGb ?: return DASH
        val used = hardware.externalStorageUsedGb ?: return DASH
        if (total <= 0f) return DASH
        return "${gb(used)} / ${gb(total)} GB"
    }

    fun stepsLabel(p: ProductivitySnapshot): String =
        p.stepCountToday?.let { String.format(Locale.US, "%,d", it.coerceAtLeast(0)) } ?: DASH

    fun stepsFraction(p: ProductivitySnapshot): Float? =
        p.stepCountToday?.let { (it.coerceAtLeast(0).toFloat() / p.stepsGoal.coerceAtLeast(1)).coerceIn(0f, 1f) }

    fun stepsHint(p: ProductivitySnapshot): String = when {
        p.stepCountToday != null -> "of ${String.format(Locale.US, "%,d", p.stepsGoal)} steps"
        !p.hasActivityPermission -> "Activity access needed"
        else -> "Open app to sync"
    }

    fun waterFraction(p: ProductivitySnapshot): Float =
        (p.waterMlToday.coerceAtLeast(0).toFloat() / p.waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)

    fun volumeLabel(percent: Int): String = "${percent.coerceIn(0, 100)}%"

    // ---- Notes, tasks, reminders and calendar helpers ----

    const val NOTE_PLACEHOLDER_APP = "Tap Customize to edit your glass note or pin reminders."
    const val NOTE_PLACEHOLDER_SNAPSHOT = "Tap Customize to write your personal glass note."

    fun noteIsEmpty(raw: String?): Boolean {
        val text = raw?.trim().orEmpty()
        return text.isEmpty() || text == NOTE_PLACEHOLDER_APP || text == NOTE_PLACEHOLDER_SNAPSHOT
    }

    fun noteText(p: ProductivitySnapshot): String =
        if (p.hasNote && !noteIsEmpty(p.quickNote)) p.quickNote.trim() else ""

    fun isOverdue(dueAtMs: Long, nowMs: Long, isDone: Boolean): Boolean =
        !isDone && dueAtMs > 0L && dueAtMs < nowMs

    fun relativeReminder(dueAtMs: Long, nowMs: Long, isDone: Boolean = false): String {
        if (isDone) return "Done"
        if (dueAtMs <= 0L) return "No time set"
        val diff = dueAtMs - nowMs
        if (diff <= 0L) {
            val over = -diff
            val mins = over / 60_000L
            val hours = over / 3_600_000L
            val days = over / 86_400_000L
            return when {
                over < 60_000L -> "Overdue"
                mins < 60L -> "Overdue ${mins}m"
                hours < 24L -> "Overdue ${hours}h"
                else -> "Overdue ${days}d"
            }
        }
        val mins = diff / 60_000L
        val hours = diff / 3_600_000L
        val days = diff / 86_400_000L
        return when {
            diff < 60_000L -> "In <1m"
            mins < 60L -> "In ${mins}m"
            hours < 24L -> if (mins % 60L == 0L) "In ${hours}h" else "In ${hours}h ${mins % 60L}m"
            else -> "In ${days}d"
        }
    }

    fun reminderTime(ms: Long): String =
        if (ms <= 0L) "" else SimpleDateFormat("h:mm a", Locale.US).format(Date(ms))

    fun nextReminder(reminders: List<ReminderEntry>): ReminderEntry? =
        reminders.firstOrNull { !it.isDone } ?: reminders.firstOrNull()

    fun todoList(p: ProductivitySnapshot): List<TodoItem> = if (p.hasTodos) p.todos else emptyList()

    fun todoTotal(p: ProductivitySnapshot): Int = todoList(p).size

    fun todoDone(p: ProductivitySnapshot): Int = todoList(p).count { it.isDone }

    fun todoFraction(p: ProductivitySnapshot): Float? {
        val total = todoTotal(p)
        return if (total <= 0) null else todoDone(p).toFloat() / total.toFloat()
    }

    fun todoProgressLabel(p: ProductivitySnapshot): String {
        val total = todoTotal(p)
        return if (total <= 0) "No tasks" else "${todoDone(p)} of $total done"
    }

    fun pendingTodo(p: ProductivitySnapshot): TodoItem? = todoList(p).firstOrNull { !it.isDone }

    fun calendarCountdown(minutes: Int): String {
        val m = minutes.coerceAtLeast(0)
        return when {
            m == 0 -> "NOW"
            m < 60 -> "IN ${m}M"
            m < 1440 -> "IN ${m / 60}H"
            else -> "IN ${m / 1440}D"
        }
    }

    fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int = 2): List<String> {
        val clean = text.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty() || maxLines <= 0 || maxWidth <= 0f) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        var overflow = false
        for (word in clean.split(" ")) {
            if (overflow) break
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
                continue
            }
            if (current.isNotEmpty()) {
                lines.add(current.toString())
                current = StringBuilder()
                if (lines.size >= maxLines) {
                    overflow = true
                    break
                }
            }
            var rest = word
            while (rest.isNotEmpty() && paint.measureText(rest) > maxWidth) {
                val count = paint.breakText(rest, true, maxWidth, null).coerceAtLeast(1)
                if (lines.size >= maxLines) {
                    overflow = true
                    break
                }
                lines.add(rest.substring(0, count))
                rest = rest.substring(count)
            }
            if (overflow) break
            if (rest.isNotEmpty() && lines.size >= maxLines) {
                overflow = true
                break
            }
            current = StringBuilder(rest)
        }
        if (!overflow && current.isNotEmpty()) {
            if (lines.size < maxLines) lines.add(current.toString()) else overflow = true
        }
        if (overflow && lines.isNotEmpty()) {
            var last = lines.last() + "…"
            while (last.length > 1 && paint.measureText(last) > maxWidth) {
                last = last.dropLast(2) + "…"
            }
            lines[lines.size - 1] = last
        }
        return lines.take(maxLines)
    }
}

/** Shared drawing primitives for rings, bars, battery capsules and signal bars. */
internal object IosMetricDraw {

    fun ringTrackColor(tokens: WidgetVisualTokens): Int =
        WidgetVisualTokens.withAlpha(tokens.fgMuted, if (tokens.isDark) 72 else 56)

    fun ring(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        stroke: Float,
        fraction: Float?,
        tokens: WidgetVisualTokens,
        color: Int = tokens.glowTint,
        startAngle: Float = -90f
    ) {
        IosKit.arc(canvas, cx, cy, radius, startAngle, 359.6f, stroke, ringTrackColor(tokens))
        if (fraction != null && fraction > 0.001f) {
            IosKit.arc(
                canvas,
                cx,
                cy,
                radius,
                startAngle,
                (360f * fraction.coerceIn(0f, 1f)).coerceAtLeast(1f),
                stroke,
                color
            )
        }
    }

    fun bar(
        canvas: Canvas,
        rect: RectF,
        fraction: Float?,
        tokens: WidgetVisualTokens,
        color: Int = tokens.glowTint
    ) {
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = WidgetVisualTokens.withAlpha(tokens.fgMuted, if (tokens.isDark) 70 else 52)
        }
        val r = rect.height() * 0.5f
        canvas.drawRoundRect(rect, r, r, trackPaint)
        if (fraction == null || fraction <= 0.001f) return
        val fillWidth = (rect.width() * fraction.coerceIn(0f, 1f)).coerceAtLeast(rect.height())
        val fill = RectF(rect.left, rect.top, (rect.left + fillWidth).coerceAtMost(rect.right), rect.bottom)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        canvas.drawRoundRect(fill, r, r, fillPaint)
    }

    fun batteryCapsule(
        canvas: Canvas,
        rect: RectF,
        fraction: Float?,
        charging: Boolean,
        tokens: WidgetVisualTokens,
        color: Int = tokens.glowTint
    ) {
        val stroke = (rect.height() * 0.09f).coerceIn(1.6f, 5f)
        val body = RectF(rect.left, rect.top, rect.right - rect.height() * 0.24f, rect.bottom)
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeJoin = Paint.Join.ROUND
            this.color = WidgetVisualTokens.withAlpha(tokens.fgPrimary, if (tokens.isDark) 210 else 190)
        }
        val radius = body.height() * 0.28f
        canvas.drawRoundRect(body, radius, radius, outline)
        val nubW = rect.height() * 0.12f
        val nubH = body.height() * 0.42f
        val nubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = WidgetVisualTokens.withAlpha(tokens.fgPrimary, if (tokens.isDark) 210 else 190)
        }
        canvas.drawRoundRect(
            RectF(body.right + stroke * 0.6f, body.centerY() - nubH * 0.5f, body.right + stroke * 0.6f + nubW, body.centerY() + nubH * 0.5f),
            nubW * 0.5f,
            nubW * 0.5f,
            nubPaint
        )
        if (fraction == null) return
        val inner = body.height() * 0.18f
        val fillRect = RectF(body.left + inner, body.top + inner, body.right - inner, body.bottom - inner)
        val fullW = fillRect.width()
        val fillW = (fullW * fraction.coerceIn(0f, 1f)).coerceAtLeast(if (fraction > 0f) fillRect.height() else 0f)
        if (fillW <= 0f) return
        val fill = RectF(fillRect.left, fillRect.top, fillRect.left + fillW, fillRect.bottom)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        canvas.drawRoundRect(fill, radius * 0.55f, radius * 0.55f, fillPaint)
        if (charging) {
            val cx = body.centerX()
            val cy = body.centerY()
            val boltH = fillRect.height() * 0.9f
            val boltW = boltH * 0.52f
            val path = Path().apply {
                moveTo(cx + boltW * 0.18f, cy - boltH * 0.5f)
                lineTo(cx - boltW * 0.42f, cy + boltH * 0.06f)
                lineTo(cx - boltW * 0.02f, cy + boltH * 0.06f)
                lineTo(cx - boltW * 0.18f, cy + boltH * 0.5f)
                lineTo(cx + boltW * 0.42f, cy - boltH * 0.08f)
                lineTo(cx + boltW * 0.02f, cy - boltH * 0.08f)
                close()
            }
            val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                this.color = if (tokens.isDark) 0xFFFFFFFF.toInt() else 0xFF101418.toInt()
            }
            canvas.drawPath(path, boltPaint)
        }
    }

    fun signalBars(
        canvas: Canvas,
        left: Float,
        bottom: Float,
        totalWidth: Float,
        maxHeight: Float,
        bars: Int?,
        tokens: WidgetVisualTokens,
        activeColor: Int = tokens.glowTint
    ) {
        val count = 4
        val gap = totalWidth * 0.08f
        val barW = (totalWidth - gap * (count - 1)) / count
        val muted = WidgetVisualTokens.withAlpha(tokens.fgMuted, if (tokens.isDark) 84 else 64)
        for (i in 0 until count) {
            val h = maxHeight * (0.36f + 0.64f * (i + 1) / count.toFloat())
            val l = left + i * (barW + gap)
            val rect = RectF(l, bottom - h, l + barW, bottom)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = if (bars != null && i < bars) activeColor else muted
            }
            canvas.drawRoundRect(rect, barW * 0.35f, barW * 0.35f, p)
        }
    }

    /** Soft rounded tile for 2x2 grids and metric cells. */
    fun tile(canvas: Canvas, rect: RectF, tokens: WidgetVisualTokens, accent: Boolean = false) {
        IosKit.panel(
            canvas = canvas,
            rect = rect,
            tokens = tokens,
            radius = IosKit.defaultPanelRadius(rect),
            accentTint = if (accent) tokens.glowTint else null,
            fillAlpha = if (tokens.isDark) 0.42f else 0.60f,
            strokeWidth = 1.2f
        )
    }
}
