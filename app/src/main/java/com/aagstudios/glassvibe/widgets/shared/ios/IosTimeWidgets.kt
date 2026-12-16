package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.text.TextPaint
import com.aagstudios.glassvibe.model.CountdownTimerState
import com.aagstudios.glassvibe.model.PomodoroState
import com.aagstudios.glassvibe.model.StopwatchState
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import java.util.Locale
import kotlin.math.min

/**
 * Phase 4 iOS-style timer, stopwatch and focus widgets.
 * Every value comes from the real countdown timer, stopwatch and pomodoro focus state in
 * [RealSystemDataState]. Actions are real RemoteViews buttons or whole-widget taps.
 */
object IosTimeWidgets {

    val DRAW_IDS = setOf(
        "timer_ring",
        "timer_digits",
        "stopwatch_digits",
        "focus_session",
        "prod_focus_timer"
    )

    // ---- Pure helpers (used by drawing and tests) ----

    /** Countdown as MM:SS (minutes may exceed 59). Never negative. */
    fun formatCountdown(totalSeconds: Int): String {
        val sec = totalSeconds.coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
    }

    /** Elapsed stopwatch time, precise to the second: MM:SS or H:MM:SS. */
    fun formatStopwatch(elapsedMs: Long): String {
        val totalSec = (elapsedMs.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun timerStateLabel(state: CountdownTimerState): String = when {
        state.isFinished -> "FINISHED"
        state.isRunning -> "RUNNING"
        state.remainingSeconds < state.totalSeconds -> "PAUSED"
        else -> "READY"
    }

    fun timerRemainingSeconds(state: CountdownTimerState): Int =
        if (state.isFinished) 0 else state.remainingSeconds.coerceIn(0, state.totalSeconds)

    fun timerFraction(state: CountdownTimerState): Float = when {
        state.isFinished -> 0f
        state.isRunning || state.remainingSeconds < state.totalSeconds -> state.fractionRemaining()
        else -> 1f
    }

    fun stopwatchStateLabel(state: StopwatchState): String = when {
        state.isRunning -> "RUNNING"
        state.accumulatedMs > 0L -> "PAUSED"
        else -> "READY"
    }

    fun stopwatchElapsedMs(state: StopwatchState, nowElapsedMs: Long): Long =
        state.currentElapsedMs(nowElapsedMs)

    /** Seconds progress inside the current minute (real elapsed time). */
    fun stopwatchSecondFraction(elapsedMs: Long): Float {
        val ms = elapsedMs.coerceAtLeast(0L)
        return ((ms % 60_000L) / 60_000f).coerceIn(0f, 1f)
    }

    fun focusTotalSeconds(pomodoro: PomodoroState): Int =
        pomodoro.durationMinutes.coerceAtLeast(1) * 60

    fun focusRemainingSeconds(pomodoro: PomodoroState): Int =
        pomodoro.remainingSeconds.coerceIn(0, focusTotalSeconds(pomodoro))

    fun focusFraction(pomodoro: PomodoroState): Float =
        (focusRemainingSeconds(pomodoro).toFloat() / focusTotalSeconds(pomodoro).toFloat()).coerceIn(0f, 1f)

    fun focusStateLabel(pomodoro: PomodoroState): String = when {
        pomodoro.isRunning -> "FOCUSING"
        focusRemainingSeconds(pomodoro) < focusTotalSeconds(pomodoro) -> "PAUSED"
        else -> "READY"
    }

    // ---- Entry point ----

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        backdrop(canvas, frame)
        when (widgetId) {
            "timer_ring" -> drawTimerRing(canvas, frame, customization, sysData.timer)
            "timer_digits" -> drawTimerDigits(canvas, frame, customization, sysData.timer)
            "stopwatch_digits" -> drawStopwatchDigits(canvas, frame, customization, sysData.stopwatch)
            "focus_session" -> drawFocusCompact(canvas, frame, customization, sysData.productivity.pomodoro)
            "prod_focus_timer" -> drawFocusWide(canvas, frame, customization, sysData.productivity.pomodoro)
        }
    }

    // ---- Shared drawing helpers ----

    /** Frosted glass card behind every timer, stopwatch and focus layout. */
    private fun backdrop(canvas: Canvas, f: IosFrame) {
        val card = android.graphics.RectF(f.left - 6f, f.top - 5f, f.right + 6f, f.bottom + 6f)
        IosKit.panel(
            canvas, card, f.tokens,
            radius = (min(card.width(), card.height()) * 0.13f).coerceIn(10f, 26f),
            accentTint = f.tokens.glowTint,
            fillAlpha = 0.94f
        )
    }

    private fun tp(
        f: IosFrame,
        rawSize: Float,
        color: Int,
        bold: Boolean = true,
        align: Paint.Align = Paint.Align.LEFT,
        spacing: Float = 0f,
        min: Float = 6.5f,
        max: Float = 120f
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

    private fun header(canvas: Canvas, f: IosFrame, text: String, rightText: String?, active: Boolean) {
        val tokens = f.tokens
        val head = tp(f, f.ch * 0.13f, tokens.fgMuted, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 12f)
        IosKit.text(canvas, text.uppercase(Locale.US), f.left, f.top + head.textSize, f.cw * 0.62f, head)
        if (rightText != null) {
            val state = tp(f, f.ch * 0.13f, tokens.glowTint, true, Paint.Align.RIGHT, 0.10f, min = 7f, max = 12f)
            if (!active) state.color = tokens.fgMuted
            IosKit.text(canvas, rightText, f.right, f.top + head.textSize, f.cw * 0.4f, state)
        }
    }

    private fun ringWithCenterText(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        fraction: Float?,
        center: String,
        sub: String?,
        active: Boolean,
        f: IosFrame
    ) {
        val tokens = f.tokens
        val color = if (active) tokens.glowTint else tokens.fgMuted
        IosMetricDraw.ring(
            canvas = canvas,
            cx = cx,
            cy = cy,
            radius = radius,
            stroke = (radius * 0.20f).coerceIn(3f, 10f),
            fraction = fraction,
            tokens = tokens,
            color = color
        )
        val digitSize = (radius * 0.52f).coerceAtLeast(8f)
        val digits = IosKit.paint(
            size = digitSize,
            color = if (active) tokens.fgPrimary else tokens.fgSecondary,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER,
            letterSpacing = 0.02f
        )
        val baseline = if (sub == null) cy + digitSize * 0.35f else cy + digitSize * 0.15f
        IosKit.text(canvas, center, cx, baseline, radius * 1.85f, digits)
        if (sub != null) {
            val subPaint = tp(f, radius * 0.26f, if (active) tokens.glowTint else tokens.fgMuted, true, Paint.Align.CENTER, 0.08f, min = 6.5f, max = 11f)
            IosKit.text(canvas, sub, cx, baseline + digitSize * 0.40f + subPaint.textSize, radius * 1.85f, subPaint)
        }
    }

    // ---- Timer ring (SMALL 2x2): live countdown ring + remaining digits ----

    private fun drawTimerRing(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        state: CountdownTimerState
    ) {
        val tokens = f.tokens
        val label = timerStateLabel(state)
        val remaining = timerRemainingSeconds(state)
        val active = state.isRunning || state.isFinished
        val finished = state.isFinished

        val headSize = tp(f, f.ch * 0.13f, tokens.fgMuted, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 12f).textSize
        var top = f.top
        if (c.showHeader) {
            header(canvas, f, "Timer", null, active)
            top += headSize + 3f
        }

        val statePaint = tp(f, f.ch * 0.12f, if (active) tokens.glowTint else tokens.fgMuted, true, Paint.Align.CENTER, 0.10f, min = 6.5f, max = 11f)
        val stateH = if (c.showSubtitle) statePaint.textSize + 4f else 0f
        val bottom = f.bottom - stateH

        val radius = min(f.cw * 0.33f, ((bottom - top) * 0.5f) * 0.92f).coerceAtLeast(10f)
        val cy = (top + bottom) * 0.5f
        val fraction = when {
            finished -> 1f
            state.isRunning || state.remainingSeconds < state.totalSeconds -> state.fractionRemaining()
            else -> 1f
        }
        val color = when {
            finished -> tokens.glowTint
            state.isRunning -> tokens.glowTint
            state.remainingSeconds < state.totalSeconds -> tokens.fgSecondary
            else -> tokens.fgMuted
        }
        IosMetricDraw.ring(
            canvas = canvas,
            cx = f.cx,
            cy = cy,
            radius = radius,
            stroke = (radius * 0.22f).coerceIn(3f, 9f),
            fraction = fraction,
            tokens = tokens,
            color = color
        )
        val digits = IosKit.paint(
            size = (radius * 0.58f).coerceAtLeast(9f),
            color = if (active) tokens.fgPrimary else tokens.fgSecondary,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER,
            letterSpacing = 0.01f
        )
        val text = formatCountdown(remaining)
        val baseline = cy + if (finished) digits.textSize * 0.10f else digits.textSize * 0.34f
        if (finished) {
            IosKit.text(canvas, "00:00", f.cx, cy + digits.textSize * 0.34f, radius * 1.85f, digits)
            val done = tp(f, radius * 0.40f, tokens.glowTint, true, Paint.Align.CENTER, 0.10f, min = 6.5f, max = 11f)
            IosKit.text(canvas, "DONE", f.cx, cy - digits.textSize * 0.42f, radius * 1.8f, done)
        } else {
            IosKit.text(canvas, text, f.cx, baseline, radius * 1.85f, digits)
        }
        if (c.showSubtitle) {
            statePaint.color = when {
                finished -> tokens.glowTint
                state.isRunning -> tokens.glowTint
                else -> tokens.fgMuted
            }
            IosKit.text(canvas, label, f.cx, f.bottom, f.cw, statePaint)
        }
    }

    // ---- Timer digits (WIDE 4x1): live countdown digits + remaining progress bar ----

    private fun drawTimerDigits(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        state: CountdownTimerState
    ) {
        val tokens = f.tokens
        val label = timerStateLabel(state)
        val remaining = timerRemainingSeconds(state)
        val finished = state.isFinished
        val active = state.isRunning || finished
        val headSize = tp(f, f.ch * 0.13f, tokens.fgMuted, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 12f).textSize
        var top = f.top
        if (c.showHeader) {
            header(canvas, f, "Timer", label, active)
            top += headSize + 2f
        }
        val barH = (f.ch * 0.075f).coerceIn(2.5f, 5f)
        val barY = f.bottom - barH
        val digitAreaTop = top
        val digitAreaBottom = barY - 3f
        val digitSize = min((digitAreaBottom - digitAreaTop) * 0.78f, f.cw * 0.34f).coerceAtLeast(8f)
        val digits = IosKit.paint(
            size = digitSize,
            color = if (active) tokens.fgPrimary else tokens.fgSecondary,
            typeface = tokens.boldTypeface,
            align = Paint.Align.LEFT,
            letterSpacing = 0.01f
        )
        val baseline = (digitAreaTop + digitAreaBottom) * 0.5f + digitSize * 0.34f
        IosKit.text(canvas, formatCountdown(remaining), f.left, baseline, f.cw * 0.62f, digits)

        val sideText = when {
            finished -> "Timer done"
            state.isRunning -> "${state.durationMinutes} min session"
            state.remainingSeconds < state.totalSeconds -> "Paused"
            else -> "${state.durationMinutes} min"
        }
        val side = tp(f, f.ch * 0.15f, if (active) tokens.glowTint else tokens.fgMuted, true, Paint.Align.RIGHT, 0.04f, min = 7f, max = 14f)
        IosKit.text(canvas, sideText, f.right, baseline - digitSize * 0.05f, f.cw * 0.34f, side)
        if (c.showBadge && !finished) {
            val frac = if (state.isRunning || state.remainingSeconds < state.totalSeconds) state.fractionRemaining() else 0f
            IosMetricDraw.bar(canvas, android.graphics.RectF(f.left, barY, f.right, f.bottom), frac, tokens)
        } else if (finished) {
            IosMetricDraw.bar(canvas, android.graphics.RectF(f.left, barY, f.right, f.bottom), 1f, tokens)
        }
    }

    // ---- Stopwatch digits (WIDE 4x1): live elapsed time, precise to the second ----

    private fun drawStopwatchDigits(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        state: StopwatchState
    ) {
        val tokens = f.tokens
        val now = SystemClock.elapsedRealtime()
        val elapsed = stopwatchElapsedMs(state, now)
        val label = stopwatchStateLabel(state)
        val active = state.isRunning
        val headSize = tp(f, f.ch * 0.13f, tokens.fgMuted, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 12f).textSize
        var top = f.top
        if (c.showHeader) {
            header(canvas, f, "Stopwatch", label, active)
            top += headSize + 2f
        }
        val barH = (f.ch * 0.06f).coerceIn(2f, 4.5f)
        val barY = f.bottom - barH
        val digitAreaTop = top
        val digitAreaBottom = barY - 3f
        val digitSize = min((digitAreaBottom - digitAreaTop) * 0.80f, f.cw * 0.34f).coerceAtLeast(8f)
        val digits = IosKit.paint(
            size = digitSize,
            color = if (state.isRunning || state.accumulatedMs > 0L) tokens.fgPrimary else tokens.fgSecondary,
            typeface = tokens.boldTypeface,
            align = Paint.Align.LEFT,
            letterSpacing = 0.01f
        )
        val baseline = (digitAreaTop + digitAreaBottom) * 0.5f + digitSize * 0.34f
        IosKit.text(canvas, formatStopwatch(elapsed), f.left, baseline, f.cw * 0.64f, digits)

        val lapCount = state.lapsMs.size
        val sideText = when {
            lapCount > 0 -> "Lap $lapCount"
            elapsed > 0L -> "Elapsed"
            else -> "Ready"
        }
        val side = tp(f, f.ch * 0.15f, if (active) tokens.glowTint else tokens.fgMuted, true, Paint.Align.RIGHT, 0.04f, min = 7f, max = 14f)
        IosKit.text(canvas, sideText, f.right, baseline - digitSize * 0.05f, f.cw * 0.32f, side)
        if (c.showBadge) {
            val frac = if (elapsed > 0L) stopwatchSecondFraction(elapsed) else 0f
            IosMetricDraw.bar(canvas, android.graphics.RectF(f.left, barY, f.right, f.bottom), frac, tokens)
        }
    }

    // ---- Focus compact card (SMALL 2x2): ring + remaining time ----

    private fun drawFocusCompact(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        pomodoro: PomodoroState
    ) {
        val tokens = f.tokens
        val label = focusStateLabel(pomodoro)
        val active = pomodoro.isRunning
        val headSize = tp(f, f.ch * 0.13f, tokens.fgMuted, true, Paint.Align.CENTER, 0.14f, min = 7f, max = 12f).textSize
        var top = f.top
        if (c.showHeader) {
            header(canvas, f, "Focus", null, active)
            top += headSize + 3f
        }
        val statePaint = tp(f, f.ch * 0.12f, if (active) tokens.glowTint else tokens.fgMuted, true, Paint.Align.CENTER, 0.10f, min = 6.5f, max = 11f)
        val stateH = if (c.showSubtitle) statePaint.textSize + 4f else 0f
        val bottom = f.bottom - stateH
        val radius = min(f.cw * 0.33f, ((bottom - top) * 0.5f) * 0.92f).coerceAtLeast(10f)
        val cy = (top + bottom) * 0.5f
        val remaining = focusRemainingSeconds(pomodoro)
        val sub = if (pomodoro.isRunning) null else "${pomodoro.durationMinutes}m"
        ringWithCenterText(
            canvas = canvas,
            cx = f.cx,
            cy = cy,
            radius = radius,
            fraction = focusFraction(pomodoro),
            center = formatCountdown(remaining),
            sub = sub,
            active = active || remaining < focusTotalSeconds(pomodoro),
            f = f
        )
        if (c.showSubtitle) {
            statePaint.color = if (active) tokens.glowTint else tokens.fgMuted
            IosKit.text(canvas, label, f.cx, f.bottom, f.cw, statePaint)
        }
    }

    // ---- Focus wide card (WIDE 4x1): ring, remaining time, focus state ----

    private fun drawFocusWide(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        pomodoro: PomodoroState
    ) {
        val tokens = f.tokens
        val label = focusStateLabel(pomodoro)
        val active = pomodoro.isRunning
        val headSize = tp(f, f.ch * 0.13f, tokens.fgMuted, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 12f).textSize
        var top = f.top
        if (c.showHeader) {
            header(canvas, f, "Focus", label, active)
            top += headSize + 2f
        }
        val areaBottom = if (c.showSubtitle) f.bottom - (f.ch * 0.14f) else f.bottom
        val remaining = focusRemainingSeconds(pomodoro)
        val ringRadius = min(f.ch * 0.26f, ((areaBottom - top) * 0.5f) * 0.92f).coerceAtLeast(9f)
        val ringCx = f.left + ringRadius + 2f
        val ringCy = (top + areaBottom) * 0.5f
        IosMetricDraw.ring(
            canvas = canvas,
            cx = ringCx,
            cy = ringCy,
            radius = ringRadius,
            stroke = (ringRadius * 0.22f).coerceIn(2.5f, 8f),
            fraction = focusFraction(pomodoro),
            tokens = tokens,
            color = if (active) tokens.glowTint else tokens.fgMuted
        )
        val digitSize = minOf((areaBottom - top) * 0.66f, ringRadius * 1.15f, f.cw * 0.30f).coerceAtLeast(8f)
        val digits = IosKit.paint(
            size = digitSize,
            color = if (active || remaining < focusTotalSeconds(pomodoro)) tokens.fgPrimary else tokens.fgSecondary,
            typeface = tokens.boldTypeface,
            align = Paint.Align.LEFT,
            letterSpacing = 0.01f
        )
        val digitsLeft = f.left + ringRadius * 2f + f.cw * 0.06f
        val baseline = ringCy + digitSize * 0.34f
        IosKit.text(canvas, formatCountdown(remaining), digitsLeft, baseline, f.right - digitsLeft, digits)

        val side = tp(f, f.ch * 0.14f, if (active) tokens.glowTint else tokens.fgMuted, true, Paint.Align.RIGHT, 0.04f, min = 7f, max = 13f)
        val doneText = if (pomodoro.completedSessionsToday > 0) "Done ${pomodoro.completedSessionsToday}" else "${pomodoro.durationMinutes} min"
        IosKit.text(canvas, doneText, f.right, baseline - digitSize * 0.04f, f.cw * 0.24f, side)
        if (c.showSubtitle) {
            val subText = when {
                active -> "Focus session in progress"
                remaining < focusTotalSeconds(pomodoro) -> "Paused - tap to continue"
                else -> "${pomodoro.durationMinutes} min session ready"
            }
            val sub = tp(f, f.ch * 0.12f, tokens.fgMuted, false, Paint.Align.LEFT, 0.02f, min = 6.5f, max = 11f)
            IosKit.text(canvas, subText, f.left, f.bottom, f.cw, sub)
        }
    }
}
