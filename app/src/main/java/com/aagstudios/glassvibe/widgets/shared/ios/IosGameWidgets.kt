package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.text.TextPaint
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.WidgetLayoutSpec
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Phase 4 crystal / frosted glass drawers for the 22 playable game widgets.
 *
 * Every game draws a compact glass header (accent bar, title, score / best chip), a polished
 * board with glossy tiles, wells and highlights, and a footer prompt pill. Idle and finished
 * states use a frosted sub-panel with a fixed glow. Drawing uses thread-local scratch paints
 * and rects only, so a redraw makes zero per-frame allocations and keeps hit targets clear
 * on the smallest widget.
 */
object IosGameWidgets {

    private const val ACCENT = 0xFF4FC3F7.toInt()
    private const val PURPLE = 0xFF7E57C2.toInt()
    private const val GREEN = 0xFF66BB6A.toInt()
    private const val ORANGE = 0xFFFFB74D.toInt()
    private const val RED = 0xFFEF5350.toInt()
    private const val YELLOW = 0xFFFBC02D.toInt()
    private const val BLUE = 0xFF42A5F5.toInt()
    private const val TEAL = 0xFF4DB6AC.toInt()
    private const val VIOLET = 0xFFAB47BC.toInt()
    private const val CYAN = 0xFF26C6DA.toInt()

    private const val INK_DARK = 0xFF0E1B2A.toInt()
    private const val DEEP_TINT = 0xFF0B1626.toInt()
    private const val LIGHT_INK_BASE = 0xFF102030.toInt()

    private val POUR_REGEX = Regex("(\\d)→(\\d)")
    private val SMALL_NUM_TEXT = Array(256) { it.toString() }

    /** Avoids a String allocation on every draw for common small game numbers. */
    private fun numText(n: Int): String = if (n in 0..255) SMALL_NUM_TEXT[n] else n.toString()
    private val VESSEL_CAPS = intArrayOf(8, 5, 3)
    private val VESSEL_OFFSETS = intArrayOf(0, 8, 13)
    private val MIX_COLORS = intArrayOf(RED, GREEN, BLUE)

    private val fillPaint: ThreadLocal<Paint> = ThreadLocal.withInitial {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }
    private val strokePaint: ThreadLocal<Paint> = ThreadLocal.withInitial {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }
    private val rr: ThreadLocal<RectF> = ThreadLocal.withInitial { RectF() }
    private val bodyRect: ThreadLocal<RectF> = ThreadLocal.withInitial { RectF() }
    private val panelRect: ThreadLocal<RectF> = ThreadLocal.withInitial { RectF() }
    private val innerRect: ThreadLocal<RectF> = ThreadLocal.withInitial { RectF() }
    private val boardRect: ThreadLocal<RectF> = ThreadLocal.withInitial { RectF() }

    // Wide widgets draw a square board on the left with a stat panel on the right for these games.
    private val SIDE_BOARD_GAMES = setOf(
        "game_2048", "game_tictactoe", "game_nummerge", "game_sudoku", "game_memory",
        "aqua_perfect_pour", "aqua_fill_glass", "game_sliding", "game_blocks",
        "game_bubblepop", "game_reaction", "aqua_color_mix", "aqua_water_ripple",
        "aqua_ball_maze"
    )

    /** Display choices for [state]. Overlay buttons show `choices(state).drop(1).take(3)`. */
    fun choices(state: IosGameState): List<GameChoice> =
        IosGameEngine.choices(state).map { GameChoice(prettyLabel(state.gameId, it.label), it.correct) }

    private fun prettyLabel(gameId: String, label: String): String {
        if (gameId != "aqua_water_sort" && gameId != "aqua_liquid_pour") return label
        return POUR_REGEX.replace(label) { m ->
            "${m.groupValues[1].toInt() + 1}→${m.groupValues[2].toInt() + 1}"
        }
    }

    /** Footer hint that tells the player what the next tap (or root tap) does. */
    fun prompt(state: IosGameState): String {
        val root = choices(state).firstOrNull()?.label.orEmpty()
        return when (state.gameId) {
            "game_reaction" -> "Tap when it lights!"
            "aqua_perfect_pour" -> "Tap at the fill line!"
            "aqua_fill_glass" -> "Tap at the fill line!"
            "aqua_water_ripple" -> "Tap on the ring!"
            "game_word" -> if (root.isNotBlank()) "Tap: $root" else "Pick the word"
            else -> if (root.isNotBlank()) "Tap: $root" else "Tap"
        }
    }

    fun draw(
        canvas: Canvas,
        f: IosFrame,
        widgetId: String,
        title: String,
        customization: WidgetCustomization,
        state: IosGameState
    ) {
        val tokens = f.tokens
        drawGlassCard(canvas, f.left, f.top, f.right, f.bottom, tokens)
        val pad = (min(f.cw, f.ch) * 0.055f).coerceIn(5f, 11f)
        val inner = innerRect.get()!!
        inner.set(f.left + pad, f.top + pad, f.right - pad, f.bottom - pad)
        if (inner.width() < 10f || inner.height() < 10f) return
        val name = IosGameEngine.titleFor(state.gameId).ifBlank { title }
        if (!state.started) {
            drawIdle(canvas, inner, f, tokens, state)
            return
        }
        if (state.status != IosGameEngine.STATUS_PLAYING) {
            drawFinished(canvas, inner, f, tokens, state)
            return
        }
        val wide = f.width > f.height * 1.25f
        when {
            wide && state.gameId in SIDE_BOARD_GAMES ->
                drawSidePlaying(canvas, inner, f, tokens, name, state)
            wide -> drawWidePlaying(canvas, inner, f, tokens, name, state)
            else -> drawTallPlaying(canvas, inner, f, tokens, name, state)
        }
    }

    // ---------------------------------------------------------------- scratch helpers

    private fun solid(color: Int, tokens: WidgetVisualTokens): Int =
        if (tokens.isDark) color else WidgetVisualTokens.blendColors(color, DEEP_TINT, 0.12f)

    private fun lineInk(color: Int, tokens: WidgetVisualTokens): Int =
        if (tokens.isDark) color else WidgetVisualTokens.blendColors(color, DEEP_TINT, 0.30f)

    private fun accentInk(color: Int, tokens: WidgetVisualTokens): Int =
        if (tokens.isDark) WidgetVisualTokens.blendColors(color, Color.WHITE, 0.30f)
        else WidgetVisualTokens.blendColors(color, LIGHT_INK_BASE, 0.45f)

    private fun inkOn(color: Int): Int {
        val l = (0.299f * Color.red(color) + 0.587f * Color.green(color) + 0.114f * Color.blue(color)) / 255f
        return if (l >= 0.55f) INK_DARK else Color.WHITE
    }

    private fun rimFor(fillColor: Int, tokens: WidgetVisualTokens): Int =
        if (tokens.isDark) WidgetVisualTokens.withAlpha(Color.WHITE, 96)
        else WidgetVisualTokens.withAlpha(WidgetVisualTokens.blendColors(fillColor, DEEP_TINT, 0.5f), 160)

    private fun slotFill(tokens: WidgetVisualTokens): Int =
        if (tokens.isDark) Color.argb(46, 255, 255, 255)
        else WidgetVisualTokens.withAlpha(tokens.fgPrimary, 46)

    private fun slotRim(tokens: WidgetVisualTokens): Int =
        if (tokens.isDark) Color.argb(68, 255, 255, 255)
        else WidgetVisualTokens.withAlpha(tokens.fgPrimary, 105)

    private fun chipFill(tokens: WidgetVisualTokens): Int {
        val accent = IosKit.accentText(tokens)
        return if (tokens.isDark) {
            WidgetVisualTokens.withAlpha(WidgetVisualTokens.blendColors(0xFF0E1626.toInt(), accent, 0.24f), 225)
        } else {
            WidgetVisualTokens.withAlpha(WidgetVisualTokens.blendColors(Color.WHITE, accent, 0.14f), 236)
        }
    }

    private fun pillFill(tokens: WidgetVisualTokens): Int {
        val accent = IosKit.accentText(tokens)
        return if (tokens.isDark) {
            WidgetVisualTokens.withAlpha(WidgetVisualTokens.blendColors(0xFF0E1626.toInt(), accent, 0.22f), 224)
        } else {
            WidgetVisualTokens.withAlpha(WidgetVisualTokens.blendColors(Color.WHITE, accent, 0.20f), 240)
        }
    }

    private fun pillText(tokens: WidgetVisualTokens): Int =
        if (tokens.isDark) IosKit.accentText(tokens)
        else WidgetVisualTokens.blendColors(IosKit.accentText(tokens), tokens.fgPrimary, 0.55f)

    private fun fillRound(
        canvas: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, color: Int
    ) {
        if (r <= l || b <= t) return
        val p = fillPaint.get()!!
        p.color = color
        val rect = rr.get()!!
        rect.set(l, t, r, b)
        canvas.drawRoundRect(rect, rad, rad, p)
    }

    private fun strokeRound(
        canvas: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, color: Int, width: Float
    ) {
        if (r <= l || b <= t) return
        val p = strokePaint.get()!!
        p.color = color
        p.strokeWidth = width.coerceAtLeast(0.8f)
        val rect = rr.get()!!
        rect.set(l, t, r, b)
        canvas.drawRoundRect(rect, rad, rad, p)
    }

    private fun fillCircle(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        if (radius <= 0f) return
        val p = fillPaint.get()!!
        p.color = color
        canvas.drawCircle(cx, cy, radius, p)
    }

    private fun strokeCircle(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int, width: Float) {
        if (radius <= 0f) return
        val p = strokePaint.get()!!
        p.color = color
        p.strokeWidth = width.coerceAtLeast(0.8f)
        canvas.drawCircle(cx, cy, radius, p)
    }

    private fun drawLine(
        canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float
    ) {
        val p = strokePaint.get()!!
        p.color = color
        p.strokeWidth = width.coerceAtLeast(0.8f)
        canvas.drawLine(x1, y1, x2, y2, p)
    }

    private fun tp(
        f: IosFrame,
        base: Float,
        color: Int,
        bold: Boolean,
        align: Paint.Align,
        spacing: Float = 0f,
        min: Float = 6.5f,
        max: Float = 24f
    ): TextPaint = IosKit.paint(
        size = f.size(base, min, max),
        color = color,
        typeface = if (bold) f.tokens.boldTypeface else f.tokens.regularTypeface,
        align = align,
        letterSpacing = spacing
    )

    private fun centeredText(canvas: Canvas, value: String, cx: Float, cy: Float, maxWidth: Float, paint: TextPaint) {
        IosKit.text(canvas, value, cx, cy + paint.textSize * 0.35f, maxWidth, paint)
    }

    /** Rounded glass well: translucent recessed slot with a soft rim. */
    private fun slot(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, tokens: WidgetVisualTokens) {
        fillRound(canvas, l, t, r, b, rad, slotFill(tokens))
        strokeRound(canvas, l, t, r, b, rad, slotRim(tokens), 1f)
    }

    /** Glossy glass tile: tinted base, top highlight capsule and crisp rim. */
    private fun tile(
        canvas: Canvas,
        l: Float, t: Float, r: Float, b: Float,
        rad: Float,
        rawColor: Int,
        tokens: WidgetVisualTokens,
        gloss: Boolean = true
    ) {
        val w = r - l
        val h = b - t
        val fill = solid(rawColor, tokens)
        fillRound(canvas, l, t, r, b, rad, fill)
        if (gloss && w > 4f && h > 4f) {
            val inset = w * 0.12f
            val capTop = t + h * 0.075f
            val capBot = capTop + h * 0.30f
            fillRound(
                canvas, l + inset, capTop, r - inset, capBot, (capBot - capTop) * 0.5f,
                WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 54 else 92)
            )
        }
        val rw = (min(w, h) * 0.035f).coerceIn(1f, 1.8f)
        strokeRound(canvas, l, t, r, b, rad, rimFor(fill, tokens), rw)
    }

    /** Frosted neutral tile used for face-down cards, fixed digits and empty bridge tiles. */
    private fun frostTile(
        canvas: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, tokens: WidgetVisualTokens
    ) {
        val base = if (tokens.isDark) {
            WidgetVisualTokens.blendColors(0xFF24344E.toInt(), tokens.glowTint, 0.35f)
        } else {
            WidgetVisualTokens.blendColors(Color.WHITE, tokens.glowTint, 0.22f)
        }
        tile(canvas, l, t, r, b, rad, base, tokens, gloss = true)
    }

    /** Glossy sphere: filled disc, offset highlight and rim. */
    private fun bubble(
        canvas: Canvas, cx: Float, cy: Float, radius: Float, rawColor: Int, tokens: WidgetVisualTokens
    ) {
        if (radius <= 0f) return
        val fill = solid(rawColor, tokens)
        fillCircle(canvas, cx, cy, radius, fill)
        fillCircle(
            canvas, cx - radius * 0.28f, cy - radius * 0.30f, radius * 0.28f,
            WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 150 else 172)
        )
        strokeCircle(canvas, cx, cy, radius, rimFor(fill, tokens), (radius * 0.10f).coerceIn(1f, 1.8f))
    }

    private fun highlightRing(
        canvas: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, tokens: WidgetVisualTokens, width: Float
    ) {
        strokeRound(
            canvas, l, t, r, b, rad,
            WidgetVisualTokens.withAlpha(IosKit.accentText(tokens), if (tokens.isDark) 235 else 220),
            width
        )
    }

    private fun drawStrikes(canvas: Canvas, b: RectF, tokens: WidgetVisualTokens, rawCount: Int, maxStrikes: Int) {
        val count = rawCount.coerceIn(0, maxStrikes)
        if (count <= 0) return
        val size = (min(b.width(), b.height()) * 0.15f).coerceIn(12f, 18f)
        val inset = 2f
        val pillH = size
        val pillW = size * 0.95f + count * size * 0.64f
        val right = b.right - inset
        val top = b.top + inset
        val pillFill = if (tokens.isDark) slotFill(tokens)
        else WidgetVisualTokens.withAlpha(WidgetVisualTokens.blendColors(Color.WHITE, RED, 0.10f), 244)
        fillRound(canvas, right - pillW, top, right, top + pillH, pillH * 0.5f, pillFill)
        strokeRound(
            canvas, right - pillW, top, right, top + pillH, pillH * 0.5f,
            WidgetVisualTokens.withAlpha(RED, if (tokens.isDark) 220 else 190), 1.2f
        )
        for (i in 0 until count) {
            val cx = right - pillW + pillH * 0.68f + i * pillH * 0.64f
            fillCircle(canvas, cx, top + pillH * 0.5f, pillH * 0.22f, solid(RED, tokens))
        }
    }

    // ---------------------------------------------------------------- chrome

    /** Strong frosted glass card that sits on the vivid widget shell in both themes. */
    private fun drawGlassCard(
        canvas: Canvas,
        l: Float, t: Float, r: Float, b: Float,
        tokens: WidgetVisualTokens
    ) {
        val rad = (min(r - l, b - t) * 0.14f).coerceIn(12f, 26f)
        val base = if (tokens.isDark) {
            WidgetVisualTokens.withAlpha(
                WidgetVisualTokens.blendColors(0xFF0B1324.toInt(), tokens.glowTint, 0.16f), 196
            )
        } else {
            WidgetVisualTokens.withAlpha(
                WidgetVisualTokens.blendColors(Color.WHITE, tokens.primaryTint, 0.09f), 238
            )
        }
        fillRound(canvas, l, t, r, b, rad, base)
        val glintB = t + (b - t) * 0.46f
        fillRound(
            canvas, l + 1.4f, t + 1.4f, r - 1.4f, glintB, (rad * 0.86f),
            WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 34 else 128)
        )
        strokeRound(
            canvas, l + 0.7f, t + 0.7f, r - 0.7f, b - 0.7f, rad,
            WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 122 else 235), 1.4f
        )
        if (!tokens.isDark) {
            strokeRound(
                canvas, l + 1.2f, t + 1.2f, r - 1.2f, b - 1.2f, rad,
                WidgetVisualTokens.withAlpha(tokens.fgPrimary, 42), 1f
            )
        }
    }

    private fun drawHeader(
        canvas: Canvas,
        inner: RectF,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        name: String,
        state: IosGameState,
        headerH: Float
    ) {
        val accent = IosKit.accentText(tokens)
        val cy = inner.top + headerH * 0.5f
        val chipH = (headerH * 0.86f).coerceAtLeast(12f)
        val padH = headerH * 0.34f
        val chipLabel = "SCORE ${state.score}"
        val chipPaint = tp(f, headerH * 0.46f, tokens.fgPrimary, true, Paint.Align.CENTER, 0.04f, 7f, 11.5f)
        val chipW = min(chipPaint.measureText(chipLabel) + padH * 2f, inner.width() * 0.46f)
        val chipLeft = inner.right - chipW
        val chipTop = cy - chipH * 0.5f
        fillRound(canvas, chipLeft, chipTop, inner.right, chipTop + chipH, chipH * 0.5f, chipFill(tokens))
        strokeRound(
            canvas, chipLeft, chipTop, inner.right, chipTop + chipH, chipH * 0.5f,
            WidgetVisualTokens.withAlpha(tokens.primaryTint, if (tokens.isDark) 205 else 180), 1.1f
        )
        centeredText(canvas, chipLabel, chipLeft + chipW * 0.5f, cy, chipW - padH * 1.1f, chipPaint)

        val barW = (headerH * 0.13f).coerceIn(2f, 3.2f)
        val barH = headerH * 0.62f
        fillRound(canvas, inner.left, cy - barH * 0.5f, inner.left + barW, cy + barH * 0.5f, barW * 0.5f, accent)

        val titlePaint = tp(f, headerH * 0.60f, tokens.fgPrimary, true, Paint.Align.LEFT, 0.08f, 8f, 14.5f)
        val titleX = inner.left + barW + headerH * 0.24f
        val titleMax = (chipLeft - headerH * 0.30f - titleX).coerceAtLeast(8f)
        IosKit.text(canvas, name, titleX, cy + titlePaint.textSize * 0.35f, titleMax, titlePaint)
    }

    private fun drawPrompt(
        canvas: Canvas,
        l: Float, t: Float, r: Float, b: Float,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        state: IosGameState
    ) {
        val h = b - t
        if (h <= 4f || r <= l) return
        val accent = tokens.primaryTint
        fillRound(canvas, l, t, r, b, h * 0.5f, WidgetVisualTokens.withAlpha(accent, 242))
        fillRound(
            canvas, l + h * 0.12f, t + h * 0.09f, r - h * 0.12f, t + h * 0.45f, h * 0.22f,
            WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 38 else 62)
        )
        strokeRound(
            canvas, l, t, r, b, h * 0.5f,
            WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 120 else 190), 1.1f
        )
        val paint = tp(f, h * 0.56f, inkOn(accent), true, Paint.Align.CENTER, 0.05f, 7f, 12f)
        centeredText(canvas, prompt(state), (l + r) * 0.5f, (t + b) * 0.5f, r - l - h * 1.1f, paint)
    }

    private fun drawTallPlaying(
        canvas: Canvas,
        inner: RectF,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        name: String,
        state: IosGameState
    ) {
        val headerH = (inner.height() * 0.135f).coerceIn(15f, 23f)
        val footerH = (inner.height() * 0.125f).coerceIn(15f, 22f)
        val gap = (inner.height() * 0.015f).coerceIn(1.2f, 3f)
        val body = bodyRect.get()!!
        body.set(
            inner.left,
            inner.top + headerH + gap,
            inner.right,
            (inner.bottom - footerH - gap).coerceAtLeast(inner.top + headerH + gap + 4f)
        )
        drawHeader(canvas, inner, f, tokens, name, state, headerH)
        drawBoard(canvas, body, f, tokens, state)
        drawPrompt(
            canvas, inner.left, inner.bottom - footerH, inner.right, inner.bottom, f, tokens, state
        )
    }

    private fun drawWidePlaying(
        canvas: Canvas,
        inner: RectF,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        name: String,
        state: IosGameState
    ) {
        val headerH = (inner.height() * 0.18f).coerceIn(15f, 24f)
        val footerH = (inner.height() * 0.16f).coerceIn(15f, 22f)
        val gap = (inner.height() * 0.035f).coerceIn(2f, 5f)
        val body = bodyRect.get()!!
        body.set(
            inner.left,
            inner.top + headerH + gap,
            inner.right,
            (inner.bottom - footerH - gap).coerceAtLeast(inner.top + headerH + gap + 4f)
        )
        drawHeader(canvas, inner, f, tokens, name, state, headerH)
        drawBoard(canvas, body, f, tokens, state)
        drawPrompt(
            canvas, inner.left, inner.bottom - footerH, inner.right, inner.bottom, f, tokens, state
        )
    }

    private fun drawSidePlaying(
        canvas: Canvas,
        inner: RectF,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        name: String,
        state: IosGameState
    ) {
        val gap = (inner.height() * 0.08f).coerceAtLeast(5f)
        val board = boardRect.get()!!
        board.set(inner.left, inner.top, inner.left + inner.height(), inner.bottom)
        val panelL = board.right + gap
        val panelW = (inner.right - panelL).coerceAtLeast(20f)

        val titlePaint = tp(f, inner.height() * 0.155f, tokens.fgPrimary, true, Paint.Align.LEFT, 0.07f, 9f, 15f)
        val barH = titlePaint.textSize * 0.86f
        val barW = (inner.height() * 0.045f).coerceIn(2f, 3.4f)
        val titleCy = inner.top + titlePaint.textSize * 0.56f
        fillRound(
            canvas, panelL, titleCy - barH * 0.5f, panelL + barW, titleCy + barH * 0.5f, barW * 0.5f,
            IosKit.accentText(tokens)
        )
        val titleX = panelL + barW + 4.5f
        IosKit.text(
            canvas, name, titleX, titleCy + titlePaint.textSize * 0.35f,
            (inner.right - titleX).coerceAtLeast(8f), titlePaint
        )

        val footerH = (inner.height() * 0.165f).coerceIn(16f, 22f)
        val statTop = inner.top + titlePaint.textSize * 1.30f
        val statBot = (inner.bottom - footerH - gap).coerceAtLeast(statTop + 20f)
        val statH = statBot - statTop
        val rad = (statH * 0.20f).coerceIn(8f, 16f)
        val statFill = if (tokens.isDark) chipFill(tokens)
        else WidgetVisualTokens.withAlpha(
            WidgetVisualTokens.blendColors(Color.WHITE, tokens.primaryTint, 0.16f), 246
        )
        fillRound(canvas, panelL, statTop, inner.right, statBot, rad, statFill)
        fillRound(
            canvas, panelL + 1.2f, statTop + 1.2f, inner.right - 1.2f, statTop + statH * 0.42f,
            rad * 0.8f, WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 28 else 150)
        )
        strokeRound(
            canvas, panelL, statTop, inner.right, statBot, rad,
            WidgetVisualTokens.withAlpha(tokens.primaryTint, if (tokens.isDark) 232 else 215), 1.3f
        )

        val padX = (statH * 0.20f).coerceIn(6f, 11f)
        val labelColor = WidgetVisualTokens.withAlpha(tokens.fgPrimary, 205)
        val labelPaint = tp(f, statH * 0.22f, labelColor, true, Paint.Align.LEFT, 0.10f, 7.5f, 11f)
        val labelBase = statTop + padX * 0.9f + labelPaint.textSize * 0.85f
        IosKit.text(canvas, "SCORE", panelL + padX, labelBase, panelW * 0.5f, labelPaint)
        val scorePaint = tp(f, statH * 0.50f, tokens.fgPrimary, true, Paint.Align.LEFT, 0f, 11f, 30f)
        val valueBase = statBot - statH * 0.14f
        IosKit.text(canvas, numText(state.score), panelL + padX, valueBase, panelW * 0.54f, scorePaint)

        val bestLabel = tp(f, statH * 0.22f, labelColor, true, Paint.Align.RIGHT, 0.10f, 7.5f, 11f)
        IosKit.text(canvas, "BEST", inner.right - padX, labelBase, panelW * 0.34f, bestLabel)
        val bestPaint = tp(f, statH * 0.34f, tokens.fgPrimary, true, Paint.Align.RIGHT, 0.02f, 10f, 22f)
        IosKit.text(canvas, numText(state.best), inner.right - padX, valueBase, panelW * 0.34f, bestPaint)

        drawPrompt(
            canvas, panelL, inner.bottom - footerH, inner.right, inner.bottom, f, tokens, state
        )
        drawBoard(canvas, board, f, tokens, state)
    }

    private fun drawIdle(
        canvas: Canvas,
        inner: RectF,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        state: IosGameState
    ) {
        val w = inner.width()
        val h = inner.height().coerceAtLeast(1f)
        val rect = panelRect.get()!!
        rect.set(inner.left, inner.top, inner.right, inner.bottom)
        val radius = (min(w, h) * 0.18f).coerceIn(9f, 24f)
        val fill = if (tokens.isDark) {
            WidgetVisualTokens.withAlpha(WidgetVisualTokens.blendColors(0xFF0E1626.toInt(), tokens.primaryTint, 0.20f), 150)
        } else {
            WidgetVisualTokens.withAlpha(WidgetVisualTokens.blendColors(Color.WHITE, tokens.primaryTint, 0.10f), 220)
        }
        fillRound(canvas, rect.left, rect.top, rect.right, rect.bottom, radius, fill)
        strokeRound(
            canvas, rect.left, rect.top, rect.right, rect.bottom, radius,
            WidgetVisualTokens.withAlpha(tokens.primaryTint, if (tokens.isDark) 185 else 180), 1.2f
        )
        val cx = inner.centerX()
        val cy = inner.centerY()
        IosKit.glowDisc(canvas, cx, cy - h * 0.06f, min(w, h) * 0.46f, tokens.glowTint, 0.24f)
        val iconR = min(h * 0.22f, w * 0.14f).coerceIn(8f, 26f)
        val labelPaint = tp(f, h * 0.17f, tokens.fgPrimary, true, Paint.Align.CENTER, 0.08f, 7.5f, 14f)
        val bestPaint = tp(f, h * 0.11f, tokens.fgSecondary, true, Paint.Align.CENTER, 0.06f, 6.5f, 11f)
        val showBest = state.best > 0
        val gap = h * 0.06f
        val stackH = iconR * 2f + gap + labelPaint.textSize + if (showBest) gap * 0.7f + bestPaint.textSize else 0f
        var y = cy - stackH * 0.5f
        IosKit.glyph(canvas, SharedGlyph.GAMEPAD, cx, y + iconR, iconR * 0.78f, tokens)
        y += iconR * 2f + gap
        IosKit.text(canvas, "TAP TO START", cx, y + labelPaint.textSize * 0.95f, w * 0.9f, labelPaint)
        y += labelPaint.textSize + gap * 0.7f
        if (showBest) {
            IosKit.text(canvas, "BEST ${state.best}", cx, y + bestPaint.textSize * 0.95f, w * 0.9f, bestPaint)
        }
    }

    private fun drawFinished(
        canvas: Canvas,
        inner: RectF,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        state: IosGameState
    ) {
        val w = inner.width()
        val h = inner.height().coerceAtLeast(1f)
        val accent = if (state.status == IosGameEngine.STATUS_WON) GREEN else ORANGE
        val rect = panelRect.get()!!
        rect.set(inner.left, inner.top, inner.right, inner.bottom)
        val radius = (min(w, h) * 0.18f).coerceIn(9f, 24f)
        val fill = if (tokens.isDark) {
            WidgetVisualTokens.withAlpha(WidgetVisualTokens.blendColors(0xFF0E1626.toInt(), accent, 0.20f), 165)
        } else {
            WidgetVisualTokens.withAlpha(WidgetVisualTokens.blendColors(Color.WHITE, accent, 0.14f), 228)
        }
        fillRound(canvas, rect.left, rect.top, rect.right, rect.bottom, radius, fill)
        strokeRound(
            canvas, rect.left, rect.top, rect.right, rect.bottom, radius,
            WidgetVisualTokens.withAlpha(accent, if (tokens.isDark) 195 else 175), 1.3f
        )
        val cx = inner.centerX()
        val cy = inner.centerY()
        IosKit.glowDisc(canvas, cx, cy, min(w, h) * 0.46f, accent, 0.24f)

        val winTitle = if (state.status == IosGameEngine.STATUS_WON) "YOU WIN!" else "GAME OVER"
        val winPaint = tp(f, h * 0.19f, accentInk(accent, tokens), true, Paint.Align.CENTER, 0.08f, 8.5f, 17f)
        val scorePaint = tp(f, h * 0.30f, tokens.fgPrimary, true, Paint.Align.CENTER, 0.02f, 11f, 30f)
        val hintH = (h * 0.20f).coerceIn(15f, 22f)
        val hintW = min(w * 0.82f, maxOf(hintH * 5.4f, 92f))
        val hintPaint = tp(f, hintH * 0.54f, inkOn(tokens.primaryTint), true, Paint.Align.CENTER, 0.06f, 7f, 11f)
        val gap = h * 0.055f
        val stackH = winPaint.textSize + gap + scorePaint.textSize + gap + hintH
        var y = cy - stackH * 0.5f
        IosKit.text(canvas, winTitle, cx, y + winPaint.textSize * 0.90f, w * 0.9f, winPaint)
        y += winPaint.textSize + gap
        IosKit.text(canvas, numText(state.score), cx, y + scorePaint.textSize * 0.86f, w * 0.9f, scorePaint)
        y += scorePaint.textSize + gap
        val hintLeft = cx - hintW * 0.5f
        fillRound(canvas, hintLeft, y, hintLeft + hintW, y + hintH, hintH * 0.5f, WidgetVisualTokens.withAlpha(tokens.primaryTint, 242))
        strokeRound(
            canvas, hintLeft, y, hintLeft + hintW, y + hintH, hintH * 0.5f,
            WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 120 else 185), 1.1f
        )
        centeredText(canvas, "TAP TO RESTART", cx, y + hintH * 0.5f, hintW - hintH * 0.9f, hintPaint)
    }

    // ---------------------------------------------------------------- boards

    private fun drawBoard(
        canvas: Canvas,
        b: RectF,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        state: IosGameState
    ) {
        when (state.gameId) {
            "game_2048" -> draw2048(canvas, b, f, tokens, state)
            "game_tictactoe" -> drawTicTacToe(canvas, b, f, tokens, state)
            "game_nummerge" -> drawNumMerge(canvas, b, f, tokens, state)
            "game_sudoku" -> drawSudoku(canvas, b, f, tokens, state)
            "game_memory" -> drawMemory(canvas, b, f, tokens, state)
            "aqua_water_sort" -> drawWaterSort(canvas, b, f, tokens, state)
            "game_bubblepop" -> drawBubblePop(canvas, b, f, tokens, state)
            "game_reaction" -> drawReaction(canvas, b, f, tokens, state)
            "game_word" -> drawWord(canvas, b, f, tokens, state)
            "aqua_perfect_pour", "aqua_fill_glass" -> drawPourGlass(canvas, b, tokens, state)
            "game_sliding" -> drawSliding(canvas, b, f, tokens, state)
            "game_colormatch" -> drawColorMatch(canvas, b, f, tokens, state)
            "game_blocks" -> drawBlocks(canvas, b, f, tokens, state)
            "game_pipes" -> drawPipes(canvas, b, f, tokens, state)
            "aqua_liquid_pour" -> drawLiquidPour(canvas, b, f, tokens, state)
            "aqua_color_mix" -> drawColorMix(canvas, b, f, tokens, state)
            "aqua_water_ripple" -> drawRipple(canvas, b, f, tokens, state)
            "aqua_ball_maze" -> drawBallMaze(canvas, b, f, tokens, state)
            "aqua_liquid_balance" -> drawBalance(canvas, b, f, tokens, state)
            "aqua_bubble_escape" -> drawBubbleEscape(canvas, b, f, tokens, state)
            "aqua_sort_layers" -> drawSortLayers(canvas, b, f, tokens, state)
            else -> drawUnknown(canvas, b, f, tokens)
        }
    }

    private fun squareSide(b: RectF, frac: Float): Float = min(b.width(), b.height()) * frac

    private fun valueColor(v: Int): Int = when {
        v < 4 -> BLUE
        v < 8 -> ACCENT
        v < 16 -> TEAL
        v < 32 -> GREEN
        v < 64 -> ORANGE
        v < 128 -> VIOLET
        v < 512 -> PURPLE
        else -> CYAN
    }

    // 2048: 4x4 glossy value tiles
    private fun draw2048(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val s = squareSide(b, 0.94f)
        val left = b.centerX() - s * 0.5f
        val top = b.centerY() - s * 0.5f
        val gap = s * 0.03f
        val cs = (s - gap * 5f) / 4f
        val rad = cs * 0.20f
        val numPaint = tp(f, cs * 0.42f, inkOn(BLUE), true, Paint.Align.CENTER, 0f, 6.5f, 20f)
        for (i in 0 until 16) {
            val row = i / 4
            val col = i % 4
            val l = left + gap + col * (cs + gap)
            val t = top + gap + row * (cs + gap)
            val v = state.cells.getOrElse(i) { 0 }
            if (v <= 0) {
                slot(canvas, l, t, l + cs, t + cs, rad, tokens)
            } else {
                val raw = valueColor(v)
                tile(canvas, l, t, l + cs, t + cs, rad, raw, tokens)
                numPaint.color = inkOn(raw)
                centeredText(canvas, numText(v), l + cs * 0.5f, t + cs * 0.5f, cs * 0.86f, numPaint)
            }
        }
    }

    // Tic-tac-toe: 3x3 wells with glowing X / O strokes
    private fun drawTicTacToe(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val s = squareSide(b, 0.92f)
        val left = b.centerX() - s * 0.5f
        val top = b.centerY() - s * 0.5f
        val gap = s * 0.04f
        val cs = (s - gap * 4f) / 3f
        val rad = cs * 0.22f
        val strokeW = (cs * 0.13f).coerceAtLeast(2f)
        val xColor = lineInk(ACCENT, tokens)
        val oColor = lineInk(ORANGE, tokens)
        for (i in 0 until 9) {
            val row = i / 3
            val col = i % 3
            val l = left + gap + col * (cs + gap)
            val t = top + gap + row * (cs + gap)
            slot(canvas, l, t, l + cs, t + cs, rad, tokens)
            if (state.cursor == i) {
                highlightRing(canvas, l, t, l + cs, t + cs, rad, tokens, (cs * 0.065f).coerceIn(1.4f, 2.2f))
            }
            val cx = l + cs * 0.5f
            val cy = t + cs * 0.5f
            when (state.cells.getOrElse(i) { 0 }) {
                1 -> {
                    val half = cs * 0.24f
                    drawLine(canvas, cx - half, cy - half, cx + half, cy + half, xColor, strokeW)
                    drawLine(canvas, cx - half, cy + half, cx + half, cy - half, xColor, strokeW)
                }
                2 -> strokeCircle(canvas, cx, cy, cs * 0.27f, oColor, strokeW)
            }
        }
    }

    // Number merge: 3x3 tiles, locked rows tinted and outlined
    private fun drawNumMerge(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val s = squareSide(b, 0.92f)
        val left = b.centerX() - s * 0.5f
        val top = b.centerY() - s * 0.5f
        val gap = s * 0.04f
        val cs = (s - gap * 4f) / 3f
        val rad = cs * 0.22f
        val numPaint = tp(f, cs * 0.44f, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, 7f, 21f)
        for (i in 0 until 9) {
            val row = i / 3
            val col = i % 3
            val l = left + gap + col * (cs + gap)
            val t = top + gap + row * (cs + gap)
            val v = state.cells.getOrElse(i) { 0 }
            val locked = ((state.aux shr i) and 1) == 1
            if (v <= 0) {
                slot(canvas, l, t, l + cs, t + cs, rad, tokens)
            } else {
                val raw = valueColor(v)
                if (locked) {
                    val tint = solid(raw, tokens)
                    fillRound(canvas, l, t, l + cs, t + cs, rad, WidgetVisualTokens.withAlpha(tint, 76))
                    strokeRound(
                        canvas, l, t, l + cs, t + cs, rad,
                        WidgetVisualTokens.withAlpha(tint, if (tokens.isDark) 225 else 200),
                        (cs * 0.055f).coerceIn(1.2f, 2f)
                    )
                    numPaint.color = tokens.fgPrimary
                } else {
                    tile(canvas, l, t, l + cs, t + cs, rad, raw, tokens)
                    numPaint.color = inkOn(raw)
                }
                centeredText(canvas, numText(v), l + cs * 0.5f, t + cs * 0.5f, cs * 0.86f, numPaint)
            }
        }
    }

    // Sudoku 4x4: frosted fixed digits, glass editable slots, preview digit and thick 2x2 divider
    private fun drawSudoku(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val s = squareSide(b, 0.94f)
        val left = b.centerX() - s * 0.5f
        val top = b.centerY() - s * 0.5f
        val gap = s * 0.02f
        val cs = (s - gap * 5f) / 4f
        val rad = cs * 0.16f
        val cursorIdx = IosGameEngine.SUDOKU_EMPTIES.getOrElse(state.cursor.coerceIn(0, 4)) { 1 }
        val numPaint = tp(f, cs * 0.46f, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, 7f, 21f)
        for (i in 0 until 16) {
            val row = i / 4
            val col = i % 4
            val l = left + gap + col * (cs + gap)
            val t = top + gap + row * (cs + gap)
            val v = state.cells.getOrElse(i) { 0 }
            val editable = i in IosGameEngine.SUDOKU_EMPTIES
            if (!editable) {
                frostTile(canvas, l, t, l + cs, t + cs, rad, tokens)
                numPaint.color = tokens.fgPrimary
                if (v > 0) centeredText(canvas, numText(v), l + cs * 0.5f, t + cs * 0.5f, cs * 0.84f, numPaint)
            } else if (v > 0) {
                tile(canvas, l, t, l + cs, t + cs, rad, ACCENT, tokens)
                numPaint.color = inkOn(ACCENT)
                centeredText(canvas, numText(v), l + cs * 0.5f, t + cs * 0.5f, cs * 0.84f, numPaint)
            } else {
                slot(canvas, l, t, l + cs, t + cs, rad, tokens)
                if (i == cursorIdx) {
                    highlightRing(canvas, l, t, l + cs, t + cs, rad, tokens, (cs * 0.085f).coerceIn(1.6f, 2.4f))
                    if (state.target in 1..4) {
                        numPaint.color = IosKit.accentText(tokens)
                        centeredText(canvas, numText(state.target), l + cs * 0.5f, t + cs * 0.5f, cs * 0.84f, numPaint)
                    }
                }
            }
        }
        val lineColor = WidgetVisualTokens.withAlpha(tokens.fgPrimary, if (tokens.isDark) 170 else 150)
        val lineW = (cs * 0.075f).coerceIn(1.5f, 2.4f)
        val midX = left + gap + 2f * cs + 1.5f * gap
        val midY = top + gap + 2f * cs + 1.5f * gap
        drawLine(canvas, midX, top + gap, midX, top + s - gap, lineColor, lineW)
        drawLine(canvas, left + gap, midY, left + s - gap, midY, lineColor, lineW)
        strokeRound(canvas, left, top, left + s, top + s, s * 0.07f, slotRim(tokens), 1.4f)
        drawStrikes(canvas, b, tokens, state.aux, 2)
    }

    // Memory: 2x2 glossy cards, frosted backs and colour coded symbols
    private fun drawMemory(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val s = squareSide(b, 0.86f)
        val left = b.centerX() - s * 0.5f
        val top = b.centerY() - s * 0.5f
        val gap = s * 0.06f
        val cs = (s - gap * 3f) / 2f
        val rad = cs * 0.18f
        val mask = state.aux and 0xF
        val markPaint = tp(f, cs * 0.42f, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, 8f, 26f)
        for (i in 0 until 4) {
            val row = i / 2
            val col = i % 2
            val l = left + gap + col * (cs + gap)
            val t = top + gap + row * (cs + gap)
            val matched = (mask and (1 shl i)) != 0
            val faceUp = matched || state.target == i
            if (faceUp) {
                val v = state.cells.getOrElse(i) { 1 }
                val raw = if (v == 1) BLUE else PURPLE
                tile(canvas, l, t, l + cs, t + cs, rad, raw, tokens)
                val ink = inkOn(raw)
                val cx = l + cs * 0.5f
                val cy = t + cs * 0.5f
                if (v == 1) {
                    fillCircle(canvas, cx, cy, cs * 0.20f, ink)
                } else {
                    val half = cs * 0.19f
                    fillRound(canvas, cx - half, cy - half, cx + half, cy + half, cs * 0.06f, ink)
                }
                if (matched) {
                    val checkColor = lineInk(GREEN, tokens)
                    strokeRound(canvas, l, t, l + cs, t + cs, rad, checkColor, (cs * 0.06f).coerceIn(1.4f, 2.2f))
                }
            } else {
                frostTile(canvas, l, t, l + cs, t + cs, rad, tokens)
                markPaint.color = tokens.fgPrimary
                centeredText(canvas, "?", l + cs * 0.5f, t + cs * 0.5f, cs * 0.7f, markPaint)
                if (state.cursor == i) {
                    highlightRing(canvas, l, t, l + cs, t + cs, rad, tokens, (cs * 0.055f).coerceIn(1.6f, 2.4f))
                }
            }
        }
    }

    // Water sort: 4 glass tubes x 3 slots with glossy liquid segments
    private fun drawWaterSort(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val tubeH = b.height() * 0.92f
        val tubeW = min(b.width() * 0.90f / 5.44f, tubeH * 0.42f)
        val gap = tubeW * 0.48f
        val left = b.centerX() - (tubeW * 4f + gap * 3f) * 0.5f
        val top = b.centerY() - tubeH * 0.5f
        val rad = tubeW * 0.28f
        val rimW = (tubeW * 0.06f).coerceIn(1.2f, 2f)
        for (tIdx in 0 until 4) {
            val l = left + tIdx * (tubeW + gap)
            val r = l + tubeW
            slot(canvas, l, top, r, top + tubeH, rad, tokens)
            val slotH = tubeH / 3f
            val pad = tubeW * 0.11f
            for (sIdx in 0 until 3) {
                val cell = state.cells.getOrElse(tIdx * 3 + sIdx) { 0 }
                if (cell == 0) continue
                val raw = if (cell == 1) ACCENT else PURPLE
                val sb = top + tubeH - sIdx * slotH - pad
                val st = sb - slotH + pad * 0.7f
                val fill = solid(raw, tokens)
                fillRound(canvas, l + pad, st, r - pad, sb, (tubeW * 0.16f), fill)
                if (sb - st > 4f) {
                    fillRound(
                        canvas, l + pad * 1.7f, st + (sb - st) * 0.14f, r - pad * 1.7f,
                        st + (sb - st) * 0.30f, (sb - st) * 0.08f,
                        WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 70 else 100)
                    )
                }
            }
            strokeRound(
                canvas, l, top, r, top + tubeH, rad,
                if (tokens.isDark) WidgetVisualTokens.withAlpha(Color.WHITE, 96)
                else WidgetVisualTokens.withAlpha(tokens.fgPrimary, 96),
                rimW
            )
            if (state.cursor == tIdx) {
                highlightRing(canvas, l - 1.5f, top - 1.5f, r + 1.5f, top + tubeH + 1.5f, rad, tokens, 2f)
            }
        }
    }

    // Bubble pop: 3x2 glossy bubbles with bombs and popped wells
    private fun drawBubblePop(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val s = squareSide(b, 0.88f)
        val left = b.centerX() - s * 0.5f
        val gap = s * 0.06f
        val cs = (s - gap * 4f) / 3f
        val boardH = cs * 2f + gap
        val top = b.centerY() - boardH * 0.5f
        val rad = cs * 0.24f
        val bubbleR = cs * 0.36f
        val markPaint = tp(f, cs * 0.40f, Color.WHITE, true, Paint.Align.CENTER, 0f, 8f, 20f)
        for (i in 0 until 6) {
            val row = i / 3
            val col = i % 3
            val l = left + gap + col * (cs + gap)
            val t = top + row * (cs + gap)
            val cx = l + cs * 0.5f
            val cy = t + cs * 0.5f
            val v = state.cells.getOrElse(i) { 0 }
            when (v) {
                1 -> bubble(canvas, cx, cy, bubbleR, ACCENT, tokens)
                2 -> {
                    bubble(canvas, cx, cy, bubbleR, RED, tokens)
                    markPaint.color = inkOn(RED)
                    centeredText(canvas, "!", cx, cy, cs * 0.5f, markPaint)
                }
                else -> {
                    fillCircle(canvas, cx, cy, bubbleR, slotFill(tokens))
                    strokeCircle(canvas, cx, cy, bubbleR, slotRim(tokens), 1.2f)
                }
            }
            if (state.cursor == i) {
                highlightRing(canvas, l, t, l + cs, t + cs, rad, tokens, (cs * 0.06f).coerceIn(1.6f, 2.4f))
            }
        }
    }

    // Reaction: expanding core inside a fixed ring, label below
    private fun drawReaction(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val p = quantized(timingProgress(state, false), 16)
        val cx = b.centerX()
        val r = squareSide(b, 0.30f)
        val cy = b.centerY() - b.height() * 0.07f
        IosKit.glowDisc(canvas, cx, cy, r * 1.12f, ACCENT, 0.24f)
        fillCircle(canvas, cx, cy, r, slotFill(tokens))
        strokeCircle(canvas, cx, cy, r, slotRim(tokens), (r * 0.06f).coerceIn(1.2f, 2f))
        val inner = r * (0.16f + 0.66f * p)
        val fill = solid(ACCENT, tokens)
        fillCircle(canvas, cx, cy, inner, WidgetVisualTokens.withAlpha(fill, (150f + 100f * p).toInt().coerceIn(150, 250)))
        fillCircle(
            canvas, cx - inner * 0.26f, cy - inner * 0.28f, inner * 0.26f,
            WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 120 else 150)
        )
        strokeCircle(
            canvas, cx, cy, r * (0.70f + 0.26f * p),
            WidgetVisualTokens.withAlpha(lineInk(ACCENT, tokens), (110f + 110f * p).toInt().coerceIn(110, 225)),
            (r * 0.055f).coerceIn(1.4f, 2.4f)
        )
        val label = tp(f, min(b.height() * 0.15f, b.width() * 0.15f), tokens.fgPrimary, true, Paint.Align.CENTER, 0.08f, 8.5f, 15f)
        val baseline = cy + r + label.textSize * 1.35f
        IosKit.text(canvas, "TAP!", cx, baseline, b.width() * 0.9f, label)
    }

    // Word: big glassy target word and 4 option chips
    private fun drawWord(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val wordPaint = tp(
            f, min(b.height() * 0.30f, b.width() * 0.22f), IosKit.accentText(tokens), true,
            Paint.Align.CENTER, 0.10f, 10f, 26f
        )
        val cy = b.centerY()
        IosKit.text(
            canvas, IosGameEngine.WORD_LIST.getOrElse(state.cursor % 8) { "?" },
            b.centerX(), cy - b.height() * 0.12f + wordPaint.textSize * 0.35f, b.width() * 0.94f, wordPaint
        )
        val count = 4
        val gap = b.width() * 0.022f
        val chipW = (b.width() - gap * (count - 1)) / count
        val chipH = min(b.height() * 0.30f, 34f)
        var top = b.centerY() + b.height() * 0.10f
        if (top + chipH > b.bottom - 1f) top = (b.bottom - chipH - 1f).coerceAtLeast(b.top + 1f)
        val chipPaint = tp(f, chipH * 0.42f, tokens.fgPrimary, true, Paint.Align.CENTER, 0.03f, 7f, 12f)
        val accent = IosKit.accentText(tokens)
        for (i in 0 until count) {
            val l = b.left + i * (chipW + gap)
            val r = l + chipW
            val active = i == 0
            fillRound(canvas, l, top, r, top + chipH, chipH * 0.28f, chipFill(tokens))
            strokeRound(
                canvas, l, top, r, top + chipH, chipH * 0.28f,
                WidgetVisualTokens.withAlpha(accent, if (active) 230 else 95),
                if (active) 1.8f else 1f
            )
            val label = IosGameEngine.WORD_LIST.getOrElse(state.cells.getOrElse(i) { 0 }) { "?" }
            centeredText(canvas, label, l + chipW * 0.5f, top + chipH * 0.5f, chipW * 0.84f, chipPaint)
        }
        drawStrikes(canvas, b, tokens, state.aux, 2)
    }

    // Pour / fill glass: live fill level against a bright target line
    private fun drawPourGlass(canvas: Canvas, b: RectF, tokens: WidgetVisualTokens, state: IosGameState) {
        val p = quantized(timingProgress(state, false), 16)
        val glassH = b.height() * 0.84f
        val glassW = min(glassH * 0.48f, b.width() * 0.42f)
        val left = b.centerX() - glassW * 0.5f
        val top = b.centerY() - glassH * 0.5f
        val bottom = top + glassH
        val rad = glassW * 0.26f
        val rimW = (glassW * 0.045f).coerceIn(1.2f, 2.2f)
        slot(canvas, left, top, left + glassW, bottom, rad, tokens)
        val inset = glassW * 0.09f
        val innerBottom = bottom - inset
        val innerTop = top + inset
        val innerH = innerBottom - innerTop
        if (p > 0f) {
            val liqH = innerH * p
            val liqTop = innerBottom - liqH
            val fill = solid(ACCENT, tokens)
            fillRound(
                canvas, left + inset, liqTop, left + glassW - inset, innerBottom,
                min(glassW * 0.18f, liqH * 0.5f).coerceAtLeast(1f), WidgetVisualTokens.withAlpha(fill, 235)
            )
            val glossH = (liqH * 0.10f).coerceIn(1.2f, 3f)
            fillRound(
                canvas, left + inset * 2.1f, liqTop + inset * 0.5f, left + glassW - inset * 2.1f,
                liqTop + inset * 0.5f + glossH, glossH * 0.5f,
                WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 130 else 150)
            )
        }
        val tickColor = WidgetVisualTokens.withAlpha(tokens.fgPrimary, if (tokens.isDark) 70 else 60)
        for (k in 1..3) {
            val y = innerBottom - innerH * (k / 4f)
            drawLine(canvas, left + glassW * 0.72f, y, left + glassW - inset, y, tickColor, 1f)
        }
        val lineY = innerBottom - innerH * 0.9f
        val lineColor = IosKit.accentText(tokens)
        drawLine(canvas, left - glassW * 0.14f, lineY, left + glassW + glassW * 0.14f, lineY, lineColor, 2f)
        val cap = glassW * 0.10f
        drawLine(canvas, left - glassW * 0.14f, lineY - cap, left - glassW * 0.14f, lineY + cap, lineColor, 2f)
        drawLine(canvas, left + glassW + glassW * 0.14f, lineY - cap, left + glassW + glassW * 0.14f, lineY + cap, lineColor, 2f)
        strokeRound(
            canvas, left, top, left + glassW, bottom, rad,
            if (tokens.isDark) WidgetVisualTokens.withAlpha(Color.WHITE, 110)
            else WidgetVisualTokens.withAlpha(tokens.fgPrimary, 100),
            rimW
        )
    }

    // Sliding puzzle: 3x3 frosted number tiles and a recessed gap
    private fun drawSliding(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val s = squareSide(b, 0.92f)
        val left = b.centerX() - s * 0.5f
        val top = b.centerY() - s * 0.5f
        val gap = s * 0.035f
        val cs = (s - gap * 4f) / 3f
        val rad = cs * 0.20f
        val numPaint = tp(f, cs * 0.44f, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, 8f, 22f)
        for (i in 0 until 9) {
            val row = i / 3
            val col = i % 3
            val l = left + gap + col * (cs + gap)
            val t = top + gap + row * (cs + gap)
            val v = state.cells.getOrElse(i) { 0 }
            if (v <= 0) {
                slot(canvas, l, t, l + cs, t + cs, rad, tokens)
            } else {
                frostTile(canvas, l, t, l + cs, t + cs, rad, tokens)
                numPaint.color = tokens.fgPrimary
                centeredText(canvas, numText(v), l + cs * 0.5f, t + cs * 0.5f, cs * 0.84f, numPaint)
            }
        }
    }

    // Colour match: word in a tricky ink above four colour dots
    private fun colorWordInk(index: Int, tokens: WidgetVisualTokens): Int = if (tokens.isDark) {
        when (index) {
            0 -> 0xFFFF7A7A.toInt()
            1 -> 0xFF69F0AE.toInt()
            2 -> 0xFF64B5F6.toInt()
            else -> 0xFFFFD740.toInt()
        }
    } else {
        when (index) {
            0 -> 0xFFD32F2F.toInt()
            1 -> 0xFF2E7D32.toInt()
            2 -> 0xFF1565C0.toInt()
            else -> 0xFF9A7300.toInt()
        }
    }

    private fun drawColorMatch(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val wordIdx = state.cells.getOrElse(0) { 0 }.coerceIn(0, 3)
        val inkIdx = state.cells.getOrElse(1) { 0 }.coerceIn(0, 3)
        val cx = b.centerX()
        val cy = b.centerY()
        val wordPaint = tp(
            f, min(b.height() * 0.30f, b.width() * 0.22f), colorWordInk(inkIdx, tokens), true,
            Paint.Align.CENTER, 0.10f, 10f, 28f
        )
        IosKit.text(
            canvas, IosGameEngine.COLOR_WORDS.getOrElse(wordIdx) { "?" },
            cx, cy - b.height() * 0.12f + wordPaint.textSize * 0.35f, b.width() * 0.94f, wordPaint
        )
        val dotR = min(b.height() * 0.16f, b.width() * 0.11f).coerceIn(9f, 22f)
        val spacing = dotR * 2.9f
        val rowY = cy + b.height() * 0.22f
        val startX = cx - spacing * 1.5f
        val accent = IosKit.accentText(tokens)
        for (i in 0 until 4) {
            val optIdx = state.cells.getOrElse(4 + i) { 0 }.coerceIn(0, 3)
            val dx = startX + i * spacing
            val raw = when (optIdx) {
                0 -> RED
                1 -> GREEN
                2 -> BLUE
                else -> YELLOW
            }
            bubble(canvas, dx, rowY, dotR, raw, tokens)
            if (i == 0) {
                strokeCircle(canvas, dx, rowY, dotR + 3.4f, WidgetVisualTokens.withAlpha(accent, 235), 1.8f)
            }
        }
        drawStrikes(canvas, b, tokens, state.aux, 2)
    }

    // Blocks: 3x3 falling blocks with row 0 at the bottom
    private fun drawBlocks(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val s = squareSide(b, 0.90f)
        val left = b.centerX() - s * 0.5f
        val top = b.centerY() - s * 0.5f
        val gap = s * 0.035f
        val cs = (s - gap * 4f) / 3f
        val rad = cs * 0.20f
        val numPaint = tp(f, cs * 0.44f, inkOn(ACCENT), true, Paint.Align.CENTER, 0f, 8f, 22f)
        for (col in 0 until 3) {
            for (row in 0 until 3) {
                val l = left + gap + col * (cs + gap)
                val yBottom = top + s - gap - row * (cs + gap)
                val t = yBottom - cs
                val v = state.cells.getOrElse(col * 3 + row) { 0 }
                if (v <= 0) {
                    slot(canvas, l, t, l + cs, yBottom, rad, tokens)
                } else {
                    val raw = when (v) {
                        1 -> ACCENT
                        2 -> PURPLE
                        else -> ORANGE
                    }
                    tile(canvas, l, t, l + cs, yBottom, rad, raw, tokens)
                    numPaint.color = inkOn(raw)
                    centeredText(canvas, numText(v.coerceIn(1, 3)), l + cs * 0.5f, t + cs * 0.5f, cs * 0.82f, numPaint)
                }
            }
        }
    }

    // Pipes: 5 rotatable bridge tiles, cursor ring, strike badge
    private fun drawPipes(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val gap = b.width() * 0.025f
        val reserve = if (state.aux > 0) (min(b.width(), b.height()) * 0.15f).coerceIn(12f, 18f) + 4f else 0f
        val areaTop = b.top + reserve
        val areaH = (b.bottom - areaTop).coerceAtLeast(10f)
        val size = min((b.width() - gap * 4f - 4f) / 5f, areaH * 0.96f).coerceAtLeast(10f)
        val totalW = size * 5f + gap * 4f
        val left = b.centerX() - totalW * 0.5f
        val top = areaTop + (areaH - size) * 0.5f
        val rad = size * 0.22f
        val arm = size * 0.31f
        val strokeW = (size * 0.14f).coerceAtLeast(2f)
        val accent = IosKit.accentText(tokens)
        for (i in 0 until 5) {
            val l = left + i * (size + gap)
            val r = l + size
            val t = top
            val btm = top + size
            val base = if (tokens.isDark) {
                WidgetVisualTokens.blendColors(0xFF1E2C44.toInt(), tokens.glowTint, 0.35f)
            } else {
                WidgetVisualTokens.blendColors(Color.WHITE, tokens.glowTint, 0.20f)
            }
            tile(canvas, l, t, r, btm, rad, base, tokens, gloss = true)
            val active = state.cursor == i
            if (active) {
                highlightRing(canvas, l, t, r, btm, rad, tokens, (size * 0.055f).coerceIn(1.6f, 2.4f))
            }
            val cx = l + size * 0.5f
            val cy = t + size * 0.5f
            val rot = ((state.cells.getOrElse(i) { 0 } % 4) + 4) % 4
            val a1x: Float
            val a1y: Float
            when (rot) {
                0 -> { a1x = 0f; a1y = -1f }
                1 -> { a1x = 1f; a1y = 0f }
                2 -> { a1x = 0f; a1y = 1f }
                else -> { a1x = -1f; a1y = 0f }
            }
            val a2x = -a1y
            val a2y = a1x
            val pipeColor = if (active) accent else tokens.fgPrimary
            drawLine(canvas, cx, cy, cx + a1x * arm, cy + a1y * arm, pipeColor, strokeW)
            drawLine(canvas, cx, cy, cx + a2x * arm, cy + a2y * arm, pipeColor, strokeW)
            fillCircle(canvas, cx, cy, (size * 0.13f).coerceAtLeast(2.2f), pipeColor)
        }
        drawStrikes(canvas, b, tokens, state.aux, 2)
    }

    // Liquid pour: three measuring vessels with a four-unit line
    private fun drawLiquidPour(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val unit = b.height() * 0.94f / 8f
        val gap = b.width() * 0.06f
        val vesselW = min(b.width() * 0.29f, unit * 5.4f)
        val totalW = vesselW * 3f + gap * 2f
        val left = b.centerX() - totalW * 0.5f
        val bottom = b.centerY() + unit * 4f
        val rad = vesselW * 0.24f
        val rimW = (vesselW * 0.05f).coerceIn(1.2f, 2f)
        val inset = vesselW * 0.08f
        val fill = solid(ACCENT, tokens)
        val lineY = bottom - unit * 4f
        val lineColor = IosKit.accentText(tokens)
        drawLine(canvas, left - gap * 0.4f, lineY, left + totalW + gap * 0.4f, lineY, lineColor, 1.8f)
        for (j in 0 until 3) {
            val l = left + j * (vesselW + gap)
            val r = l + vesselW
            val cap = VESSEL_CAPS[j]
            val top = bottom - cap * unit
            slot(canvas, l, top, r, bottom, rad, tokens)
            var count = 0
            for (k in 0 until cap) {
                if (state.cells.getOrElse(VESSEL_OFFSETS[j] + k) { 0 } == 1) count++
            }
            if (count > 0) {
                val liqH = count * unit
                val liqTop = bottom - inset - liqH
                val lr = min(vesselW * 0.18f, liqH * 0.5f).coerceAtLeast(1f)
                fillRound(
                    canvas, l + inset, liqTop, r - inset, bottom - inset, lr,
                    WidgetVisualTokens.withAlpha(fill, 235)
                )
                fillRound(
                    canvas, l + inset * 2f, liqTop + unit * 0.12f, r - inset * 2f,
                    liqTop + (unit * 0.34f).coerceAtLeast(1.6f), unit * 0.1f,
                    WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 110 else 140)
                )
            }
            strokeRound(
                canvas, l, top, r, bottom, rad,
                if (tokens.isDark) WidgetVisualTokens.withAlpha(Color.WHITE, 100)
                else WidgetVisualTokens.withAlpha(tokens.fgPrimary, 96),
                rimW
            )
        }
        val capTick = unit * 0.22f
        drawLine(canvas, left - gap * 0.4f, lineY - capTick, left - gap * 0.4f, lineY + capTick, lineColor, 1.8f)
        drawLine(canvas, left + totalW + gap * 0.4f, lineY - capTick, left + totalW + gap * 0.4f, lineY + capTick, lineColor, 1.8f)
    }

    // Colour mix: target disc vs mixed disc, three colour buttons and strikes
    private fun blendBits(bits: Int): Int {
        val r = if ((bits and 1) != 0) 255 else 48
        val g = if ((bits and 2) != 0) 255 else 48
        val b = if ((bits and 4) != 0) 255 else 48
        return Color.rgb(r, g, b)
    }

    private fun drawColorMix(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val targetBits = state.target and 0x7
        val mixBits = state.aux and 0x7
        val strikes = state.aux shr 3
        val cx = b.centerX()
        val cy = b.centerY()
        val discR = min(b.height() * 0.20f, b.width() * 0.14f).coerceIn(6.5f, 20f)
        val rowY = cy - b.height() * 0.10f
        val leftCx = cx - discR * 2.1f
        val rightCx = cx + discR * 2.1f
        fillCircle(canvas, leftCx, rowY, discR, solid(blendBits(targetBits), tokens))
        fillCircle(
            canvas, leftCx - discR * 0.28f, rowY - discR * 0.30f, discR * 0.26f,
            WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 110 else 140)
        )
        strokeCircle(canvas, leftCx, rowY, discR, rimFor(solid(blendBits(targetBits), tokens), tokens), (discR * 0.10f).coerceIn(1f, 1.8f))
        if (mixBits == 0) {
            fillCircle(canvas, rightCx, rowY, discR, slotFill(tokens))
            strokeCircle(canvas, rightCx, rowY, discR, slotRim(tokens), (discR * 0.10f).coerceIn(1f, 1.8f))
        } else {
            fillCircle(canvas, rightCx, rowY, discR, solid(blendBits(mixBits), tokens))
            fillCircle(
                canvas, rightCx - discR * 0.28f, rowY - discR * 0.30f, discR * 0.26f,
                WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 110 else 140)
            )
            strokeCircle(canvas, rightCx, rowY, discR, rimFor(solid(blendBits(mixBits), tokens), tokens), (discR * 0.10f).coerceIn(1f, 1.8f))
        }
        val eqPaint = tp(f, discR * 1.3f, tokens.fgPrimary, true, Paint.Align.CENTER, 0f, 9f, 24f)
        centeredText(canvas, "=", cx, rowY, discR * 1.2f, eqPaint)
        val dotR = discR * 0.38f
        val spacing = discR * 1.5f
        val dotY = cy + b.height() * 0.28f
        val startX = cx - spacing
        val accent = IosKit.accentText(tokens)
        for (k in 0 until 3) {
            val dx = startX + k * spacing
            val lit = (mixBits and (1 shl k)) != 0
            if (lit) {
                bubble(canvas, dx, dotY, dotR, MIX_COLORS[k], tokens)
            } else {
                fillCircle(canvas, dx, dotY, dotR, slotFill(tokens))
                strokeCircle(canvas, dx, dotY, dotR, withAlphaMix(MIX_COLORS[k], tokens), 1.6f)
            }
            strokeCircle(canvas, dx, dotY, dotR + 2.6f, WidgetVisualTokens.withAlpha(accent, 90), 1f)
        }
        drawStrikes(canvas, b, tokens, strikes, 2)
    }

    private fun withAlphaMix(color: Int, tokens: WidgetVisualTokens): Int =
        WidgetVisualTokens.withAlpha(lineInk(color, tokens), if (tokens.isDark) 200 else 190)

    // Water ripple: pulsing ring on a fixed glow, deterministic phase
    private fun drawRipple(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val p = quantized(timingProgress(state, true), 12)
        val cx = b.centerX()
        val cy = b.centerY()
        val r = squareSide(b, 0.43f)
        IosKit.glowDisc(canvas, cx, cy, r, tokens.glowTint, 0.24f)
        val ring = lineInk(ACCENT, tokens)
        val outer = r * (0.35f + 0.65f * p)
        strokeCircle(canvas, cx, cy, outer, WidgetVisualTokens.withAlpha(ring, 235), (r * 0.055f).coerceIn(1.5f, 3f))
        strokeCircle(canvas, cx, cy, outer * 0.70f, WidgetVisualTokens.withAlpha(ring, 175), (r * 0.045f).coerceIn(1.2f, 2.4f))
        strokeCircle(canvas, cx, cy, outer * 0.45f, WidgetVisualTokens.withAlpha(ring, 115), (r * 0.040f).coerceIn(1f, 2.2f))
        bubble(canvas, cx, cy, r * 0.14f, ACCENT, tokens)
    }

    // Ball maze: 3x3 grid, glassy ball, goal ring and wall tiles
    private fun drawBallMaze(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val s = squareSide(b, 0.92f)
        val left = b.centerX() - s * 0.5f
        val top = b.centerY() - s * 0.5f
        val gap = s * 0.04f
        val cs = (s - gap * 4f) / 3f
        val rad = cs * 0.22f
        val pos = state.cursor.coerceIn(0, 8)
        val wallBase = if (tokens.isDark) {
            WidgetVisualTokens.blendColors(0xFF394A63.toInt(), tokens.glowTint, 0.25f)
        } else {
            WidgetVisualTokens.blendColors(0xFFD5DCE9.toInt(), tokens.glowTint, 0.30f)
        }
        for (i in 0 until 9) {
            val row = i / 3
            val col = i % 3
            val l = left + gap + col * (cs + gap)
            val t = top + gap + row * (cs + gap)
            val cx = l + cs * 0.5f
            val cy = t + cs * 0.5f
            val v = state.cells.getOrElse(i) { 0 }
            when (v) {
                9 -> {
                    tile(canvas, l, t, l + cs, t + cs, rad, wallBase, tokens, gloss = true)
                    val inner = cs * 0.16f
                    fillRound(
                        canvas, cx - inner, cy - inner, cx + inner, cy + inner, inner * 0.5f,
                        WidgetVisualTokens.withAlpha(tokens.fgPrimary, if (tokens.isDark) 70 else 46)
                    )
                }
                8 -> {
                    slot(canvas, l, t, l + cs, t + cs, rad, tokens)
                    val goalColor = lineInk(GREEN, tokens)
                    strokeCircle(canvas, cx, cy, cs * 0.24f, goalColor, (cs * 0.09f).coerceIn(1.5f, 2.6f))
                    fillCircle(canvas, cx, cy, cs * 0.10f, goalColor)
                }
                else -> slot(canvas, l, t, l + cs, t + cs, rad, tokens)
            }
        }
        val row = pos / 3
        val col = pos % 3
        val bx = left + gap + col * (cs + gap) + cs * 0.5f
        val by = top + gap + row * (cs + gap) + cs * 0.5f
        bubble(canvas, bx, by, cs * 0.30f, ACCENT, tokens)
        drawStrikes(canvas, b, tokens, state.aux, 3)
    }

    // Liquid balance: tilt ball on a glass track
    private fun drawBalance(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val tilt = state.cells.firstOrNull() ?: 0
        val cx = b.centerX()
        val cy = b.centerY() + b.height() * 0.11f
        val trackW = min(b.width() * 0.86f, b.height() * 2.2f)
        val trackH = (b.height() * 0.30f).coerceIn(14f, 28f)
        val l = cx - trackW * 0.5f
        val t = cy - trackH * 0.5f
        fillRound(canvas, l, t, l + trackW, t + trackH, trackH * 0.5f, slotFill(tokens))
        strokeRound(canvas, l, t, l + trackW, t + trackH, trackH * 0.5f, slotRim(tokens), 1.2f)
        val accent = IosKit.accentText(tokens)
        val midX = cx
        drawLine(canvas, midX, t + trackH * 0.2f, midX, t + trackH * 0.8f, WidgetVisualTokens.withAlpha(accent, 220), 1.8f)
        for (k in 1..4) {
            val off = (trackW * 0.5f - trackH * 0.75f) * (k / 5f)
            drawLine(canvas, midX - off, t + trackH * 0.36f, midX - off, t + trackH * 0.64f, WidgetVisualTokens.withAlpha(accent, 60), 1f)
            drawLine(canvas, midX + off, t + trackH * 0.36f, midX + off, t + trackH * 0.64f, WidgetVisualTokens.withAlpha(accent, 60), 1f)
        }
        val frac = (tilt / 5f).coerceIn(-1f, 1f)
        val travel = trackW * 0.5f - trackH * 0.72f
        val bx = cx + frac * travel
        val raw = when {
            tilt == 0 -> GREEN
            abs(tilt) >= 4 -> RED
            else -> ORANGE
        }
        bubble(canvas, bx, cy, trackH * 0.42f, raw, tokens)
        val label = tp(f, (b.height() * 0.20f).coerceIn(9f, 16f), tokens.fgPrimary, true, Paint.Align.CENTER, 0.08f, 9f, 16f)
        IosKit.text(canvas, "TILT $tilt", cx, t - label.textSize * 0.62f, b.width() * 0.9f, label)
    }

    // Bubble escape: 6 rising rows, lane obstacles and player bubble
    private fun drawBubbleEscape(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val step = state.aux.coerceIn(0, 6)
        val cellH = b.height() * 0.98f / 6f
        val laneW = min(b.width() * 0.92f / 3f, cellH * 2.6f).coerceAtLeast(8f)
        val areaW = laneW * 3f
        val areaH = cellH * 6f
        val left = b.centerX() - areaW * 0.5f
        val bottom = b.centerY() + areaH * 0.5f
        val top = bottom - areaH
        val laneLine = WidgetVisualTokens.withAlpha(tokens.fgPrimary, if (tokens.isDark) 55 else 46)
        drawLine(canvas, left + laneW, top, left + laneW, bottom, laneLine, 1f)
        drawLine(canvas, left + laneW * 2f, top, left + laneW * 2f, bottom, laneLine, 1f)
        drawLine(canvas, left, bottom, left + areaW, bottom, laneLine, 1.2f)
        val bubbleR = min(laneW, cellH) * 0.46f
        val accent = IosKit.accentText(tokens)
        for (rIdx in 0 until 6) {
            val rowBottom = bottom - rIdx * cellH
            val rowCenterY = rowBottom - cellH * 0.5f
            val passed = rIdx < step
            val obstacleLane = state.cells.getOrElse(rIdx) { 0 }.coerceIn(0, 2)
            val ox = left + (obstacleLane + 0.5f) * laneW
            if (passed) {
                strokeCircle(
                    canvas, ox, rowCenterY, bubbleR * 0.86f,
                    WidgetVisualTokens.withAlpha(tokens.fgPrimary, if (tokens.isDark) 60 else 52), 1.2f
                )
            } else {
                bubble(canvas, ox, rowCenterY, bubbleR, RED, tokens)
            }
        }
        if (step < 6) {
            val lane = state.cursor.coerceIn(0, 2)
            val rowBottom = bottom - step * cellH
            val rowTop = rowBottom - cellH
            val px = left + (lane + 0.5f) * laneW
            val py = rowTop + cellH * 0.5f
            val pad = laneW * 0.06f
            highlightRing(
                canvas, left + lane * laneW + pad, rowTop + pad * 0.8f,
                left + (lane + 1) * laneW - pad, rowBottom - pad * 0.8f,
                laneW * 0.18f, tokens, 1.8f
            )
            bubble(canvas, px, py, bubbleR * 1.02f, ACCENT, tokens)
            strokeCircle(canvas, px, py, bubbleR * 1.02f + 2.2f, WidgetVisualTokens.withAlpha(accent, 120), 1f)
        }
    }

    // Sort layers: 4 coloured bars with their size digits, sorted bars ringed
    private fun drawSortLayers(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val areaW = min(b.width() * 0.90f, b.height() * 3.0f).coerceAtLeast(40f)
        val left = b.centerX() - areaW * 0.5f
        val rowH = b.height() * 0.90f / 4f
        val barH = (rowH * 0.86f).coerceAtLeast(8f)
        val gap = rowH - barH
        val top = b.centerY() - (rowH * 4f) * 0.5f
        val accent = IosKit.accentText(tokens)
        val numPaint = tp(f, barH * 0.56f, INK_DARK, true, Paint.Align.LEFT, 0f, 8f, 17f)
        for (i in 0 until 4) {
            val v = state.cells.getOrElse(i) { i + 1 }.coerceIn(1, 4)
            val t = top + i * rowH + gap * 0.5f
            val btm = t + barH
            fillRound(canvas, left, t, left + areaW, btm, barH * 0.5f, slotFill(tokens))
            strokeRound(canvas, left, t, left + areaW, btm, barH * 0.5f, slotRim(tokens), 1f)
            val raw = when (v) {
                1 -> ACCENT
                2 -> PURPLE
                3 -> GREEN
                else -> ORANGE
            }
            val barW = (areaW * (0.36f + 0.64f * v / 4f)).coerceAtLeast(barH * 1.15f).coerceAtMost(areaW)
            val rad = barH * 0.5f
            tile(canvas, left, t, left + barW, btm, rad, raw, tokens, gloss = true)
            if (v == i + 1) {
                highlightRing(canvas, left - 1.5f, t - 1.5f, left + barW + 1.5f, btm + 1.5f, rad + 1.5f, tokens, 1.6f)
            }
            numPaint.color = inkOn(raw)
            IosKit.text(canvas, numText(v), left + barH * 0.42f, t + barH * 0.5f + numPaint.textSize * 0.35f, barH * 0.8f, numPaint)
        }
    }

    // Fallback: pulsing rings for unknown ids (keeps the widget playable and never blank)
    private fun drawUnknown(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens) {
        val cx = b.centerX()
        val cy = b.centerY()
        val r = squareSide(b, 0.30f)
        IosKit.glowDisc(canvas, cx, cy, r * 1.1f, tokens.glowTint, 0.24f)
        val ring = lineInk(ACCENT, tokens)
        strokeCircle(canvas, cx, cy, r, WidgetVisualTokens.withAlpha(ring, 220), (r * 0.07f).coerceIn(1.5f, 2.6f))
        strokeCircle(canvas, cx, cy, r * 0.62f, WidgetVisualTokens.withAlpha(ring, 150), (r * 0.055f).coerceIn(1.2f, 2.2f))
        bubble(canvas, cx, cy, r * 0.22f, ACCENT, tokens)
        val label = tp(f, min(b.height() * 0.12f, b.width() * 0.12f), IosKit.accentText(tokens), true, Paint.Align.CENTER, 0.06f, 7.5f, 12.5f)
        IosKit.text(canvas, "TAP!", cx, cy + r + label.textSize * 1.35f, b.width() * 0.9f, label)
    }

    // ---------------------------------------------------------------- timing

    private fun quantized(ratio: Float, steps: Int): Float {
        val clamped = ratio.coerceIn(0f, 1f)
        return (clamped * steps).roundToInt() / steps.toFloat()
    }

    private fun timingProgress(state: IosGameState, cycles: Boolean): Float {
        val elapsed = SystemClock.elapsedRealtime() - state.startedAtMs
        if (elapsed <= 0L) return 0f
        val target = state.target.toLong().coerceAtLeast(1L)
        val ratio = if (cycles) {
            (elapsed % target).toFloat() / target.toFloat()
        } else {
            elapsed.toFloat() / target.toFloat()
        }
        return ratio
    }
}
