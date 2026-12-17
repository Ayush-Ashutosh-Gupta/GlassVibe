package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import kotlin.math.min

/**
 * Phase 6 drawers for the 22 playable game widgets. Every game is a glass card on the Phase 1
 * kit: a compact header (title + score/best), one of three body states (idle / playing / finished)
 * and a footer prompt that names the next tap. Boards stay inside [IosFrame.content] so the
 * overlay buttons and the studio credit always keep their own space.
 */
object IosGameWidgets {

    private const val ACCENT = 0xFF4FC3F7.toInt()
    private const val PURPLE = 0xFF7E57C2.toInt()
    private const val GREEN = 0xFF66BB6A.toInt()
    private const val ORANGE = 0xFFFFB74D.toInt()
    private const val RED = 0xFFEF5350.toInt()
    private const val YELLOW = 0xFFFBC02D.toInt()
    private const val BLUE = 0xFF42A5F5.toInt()

    private val POUR_REGEX = Regex("(\\d)→(\\d)")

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
        val headerH = (f.ch * 0.17f).coerceAtLeast(8f)
        val footerH = (f.ch * 0.16f).coerceAtLeast(8f)
        val body = RectF(
            f.left,
            f.top + headerH,
            f.right,
            (f.bottom - footerH).coerceAtLeast(f.top + headerH + 2f)
        )
        drawHeader(canvas, f, tokens, title, state)
        when {
            !state.started -> drawIdle(canvas, body, f, tokens, state)
            state.status != IosGameEngine.STATUS_PLAYING ->
                drawFinished(canvas, body, f, tokens, state)
            else -> {
                drawBoard(canvas, body, f, tokens, state)
                drawFooter(canvas, f, tokens, state)
            }
        }
    }

    // ---------------------------------------------------------------- chrome

    private fun tp(
        f: IosFrame,
        base: Float,
        color: Int,
        bold: Boolean,
        align: Paint.Align,
        spacing: Float = 0f,
        min: Float = 6.5f,
        max: Float = 15f
    ): android.text.TextPaint = IosKit.paint(
        size = f.size(base, min, max),
        color = color,
        typeface = if (bold) f.tokens.boldTypeface else f.tokens.regularTypeface,
        align = align,
        letterSpacing = spacing
    )

    private fun drawHeader(
        canvas: Canvas,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        title: String,
        state: IosGameState
    ) {
        val name = IosGameEngine.titleFor(state.gameId).ifBlank { title.uppercase() }
        val head = tp(f, f.ch * 0.125f, tokens.fgMuted, true, Paint.Align.LEFT, 0.14f, 6.5f, 13f)
        val baseline = f.top + head.textSize * 0.95f
        IosKit.text(canvas, name, f.left, baseline, f.cw * 0.55f, head)
        val right = if (state.started) {
            "SCORE ${state.score}"
        } else if (state.best > 0) {
            "BEST ${state.best}"
        } else {
            ""
        }
        if (right.isNotEmpty()) {
            val score = tp(f, f.ch * 0.125f, tokens.glowTint, true, Paint.Align.RIGHT, 0.06f, 6.5f, 13f)
            IosKit.text(canvas, right, f.right, baseline, f.cw * 0.4f, score)
        }
    }

    private fun drawFooter(canvas: Canvas, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val p = tp(f, f.ch * 0.12f, tokens.glowTint, true, Paint.Align.CENTER, 0.08f, 6.5f, 12.5f)
        IosKit.text(canvas, prompt(state), f.cx, f.bottom, f.cw, p)
    }

    private fun drawIdle(
        canvas: Canvas,
        body: RectF,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        state: IosGameState
    ) {
        val h = body.height().coerceAtLeast(1f)
        val r = min(body.width(), h) * 0.5f
        IosKit.glowDisc(canvas, body.centerX(), body.centerY(), r, tokens.glowTint, 0.24f)
        val g = h * 0.24f
        IosKit.glyph(canvas, SharedGlyph.GAMEPAD, body.centerX(), body.centerY() - h * 0.14f, g, tokens)
        val p = tp(f, h * 0.18f, tokens.fgPrimary, true, Paint.Align.CENTER, 0.1f, 7.5f, 16f)
        IosKit.text(
            canvas,
            "TAP TO START",
            body.centerX(),
            body.centerY() + h * 0.14f + p.textSize * 0.55f,
            body.width() * 0.94f,
            p
        )
        if (state.best > 0) {
            val bp = tp(f, h * 0.12f, tokens.fgMuted, false, Paint.Align.CENTER, 0.06f, 6.5f, 11f)
            IosKit.text(
                canvas,
                "BEST ${state.best}",
                body.centerX(),
                body.centerY() + h * 0.34f + bp.textSize,
                body.width() * 0.9f,
                bp
            )
        }
    }

    private fun drawFinished(
        canvas: Canvas,
        body: RectF,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        state: IosGameState
    ) {
        val won = state.status == IosGameEngine.STATUS_WON
        val h = body.height().coerceAtLeast(1f)
        val accent = if (won) GREEN else ORANGE
        val cx = body.centerX()
        val cy = body.centerY()
        IosKit.glowDisc(canvas, cx, cy, min(body.width(), h) * 0.6f, accent, 0.24f)
        val p1 = tp(f, h * 0.2f, accent, true, Paint.Align.CENTER, 0.12f, 8f, 18f)
        IosKit.text(canvas, if (won) "YOU WIN!" else "GAME OVER", cx, cy - h * 0.16f, body.width() * 0.92f, p1)
        val p2 = tp(f, h * 0.28f, tokens.fgPrimary, true, Paint.Align.CENTER, 0.02f, 9f, 28f)
        IosKit.text(canvas, state.score.toString(), cx, cy + h * 0.1f, body.width() * 0.7f, p2)
        val p3 = tp(f, h * 0.13f, tokens.fgMuted, true, Paint.Align.CENTER, 0.1f, 6.5f, 11.5f)
        IosKit.text(canvas, "TAP TO RESTART", cx, cy + h * 0.34f, body.width() * 0.92f, p3)
    }

    // ---------------------------------------------------------------- board dispatch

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
            "aqua_water_sort" -> drawWaterSort(canvas, b, tokens, state)
            "game_bubblepop" -> drawBubblePop(canvas, b, f, tokens, state)
            "game_reaction" -> drawPulse(canvas, b, f, tokens, "Tap!", ACCENT)
            "game_word" -> drawWord(canvas, b, f, tokens, state)
            "aqua_perfect_pour" -> drawPourGlass(canvas, b, tokens, 0.55f, 0.9f)
            "game_sliding" -> drawSliding(canvas, b, f, tokens, state)
            "game_colormatch" -> drawColorMatch(canvas, b, f, tokens, state)
            "game_blocks" -> drawBlocks(canvas, b, tokens, state)
            "game_pipes" -> drawPipes(canvas, b, f, tokens, state)
            "aqua_liquid_pour" -> drawLiquidPour(canvas, b, f, tokens, state)
            "aqua_fill_glass" -> drawPourGlass(canvas, b, tokens, 0.78f, 0.9f)
            "aqua_color_mix" -> drawColorMix(canvas, b, f, tokens, state)
            "aqua_water_ripple" -> drawRipple(canvas, b, tokens)
            "aqua_ball_maze" -> drawBallMaze(canvas, b, tokens, state)
            "aqua_liquid_balance" -> drawBalance(canvas, b, f, tokens, state)
            "aqua_bubble_escape" -> drawBubbleEscape(canvas, b, tokens, state)
            "aqua_sort_layers" -> drawSortLayers(canvas, b, f, tokens, state)
            else -> drawPulse(canvas, b, f, tokens, "Tap!", ACCENT)
        }
    }

    // ---------------------------------------------------------------- primitives

    private fun fillRound(canvas: Canvas, rect: RectF, color: Int, radius: Float = -1f) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        IosCornerPath.draw(canvas, rect, if (radius > 0f) radius else IosKit.defaultPanelRadius(rect), p)
    }

    private fun strokeRound(canvas: Canvas, rect: RectF, color: Int, width: Float, radius: Float = -1f) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.color = color
            strokeWidth = width.coerceAtLeast(0.8f)
        }
        IosCornerPath.draw(canvas, rect, if (radius > 0f) radius else IosKit.defaultPanelRadius(rect), p)
    }

    private fun circle(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int, stroke: Float = 0f) {
        if (r <= 0.3f) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            if (stroke > 0f) {
                style = Paint.Style.STROKE
                strokeWidth = stroke
            } else {
                style = Paint.Style.FILL
            }
            this.color = color
        }
        canvas.drawCircle(cx, cy, r, p)
    }

    private fun line(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = width.coerceAtLeast(0.8f)
            this.color = color
        }
        canvas.drawLine(x1, y1, x2, y2, p)
    }

    private fun squareRect(b: RectF, frac: Float = 1f): RectF {
        val s = min(b.width(), b.height()) * frac
        val cx = b.centerX()
        val cy = b.centerY()
        return RectF(cx - s / 2f, cy - s / 2f, cx + s / 2f, cy + s / 2f)
    }

    private fun centeredText(
        canvas: Canvas,
        value: String,
        rect: RectF,
        paint: Paint
    ) {
        val baseline = rect.centerY() + paint.textSize * 0.35f
        IosKit.text(canvas, value, rect.centerX(), baseline, rect.width() * 0.86f, paint)
    }

    private fun valueColor(v: Int): Int = when {
        v >= 512 -> 0xFF26C6DA.toInt()
        v >= 128 -> PURPLE
        v >= 64 -> 0xFFAB47BC.toInt()
        v >= 32 -> ORANGE
        v >= 16 -> GREEN
        v >= 8 -> 0xFF4DB6AC.toInt()
        v >= 4 -> ACCENT
        else -> BLUE
    }

    private fun colorByName(name: String): Int = when (name) {
        "RED" -> RED
        "GREEN" -> GREEN
        "BLUE" -> BLUE
        "YELLOW" -> YELLOW
        else -> Color.WHITE
    }

    // ---------------------------------------------------------------- 2048

    private fun draw2048(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val g = squareRect(b, 0.98f)
        fillRound(canvas, g, WidgetVisualTokens.withAlpha(tokens.fgMuted, 24), g.width() * 0.06f)
        val gap = g.width() * 0.035f
        val cs = (g.width() - gap * 5f) / 4f
        val tp = IosKit.paint(
            size = f.size(cs * 0.4f, 6f, 22f),
            color = Color.WHITE,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        for (i in 0 until 16) {
            val r = i / 4
            val c = i % 4
            val v = state.cells.getOrElse(i) { 0 }
            val l = g.left + gap + c * (cs + gap)
            val t = g.top + gap + r * (cs + gap)
            val rect = RectF(l, t, l + cs, t + cs)
            if (v == 0) {
                fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tokens.fgMuted, 26), cs * 0.16f)
            } else {
                fillRound(canvas, rect, valueColor(v), cs * 0.16f)
                centeredText(canvas, v.toString(), rect, tp)
            }
        }
    }

    // ---------------------------------------------------------------- tic tac toe

    private fun drawTicTacToe(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val g = squareRect(b, 0.94f)
        val cs = g.width() / 3f
        val grid = WidgetVisualTokens.withAlpha(tokens.fgMuted, 110)
        val lw = (g.width() * 0.015f).coerceAtLeast(1f)
        for (k in 1..2) {
            line(canvas, g.left + cs * k, g.top, g.left + cs * k, g.bottom, grid, lw)
            line(canvas, g.left, g.top + cs * k, g.right, g.top + cs * k, grid, lw)
        }
        val xPaint = IosKit.paint(
            size = f.size(cs * 0.5f, 7f, 26f),
            color = ACCENT,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        val oPaint = IosKit.paint(
            size = f.size(cs * 0.5f, 7f, 26f),
            color = ORANGE,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        for (i in 0 until 9) {
            val r = i / 3
            val c = i % 3
            val rect = RectF(g.left + c * cs, g.top + r * cs, g.left + (c + 1) * cs, g.top + (r + 1) * cs)
            val inner = RectF(rect.left + cs * 0.15f, rect.top + cs * 0.15f, rect.right - cs * 0.15f, rect.bottom - cs * 0.15f)
            if (state.cursor == i) {
                strokeRound(canvas, inner, tokens.glowTint, (cs * 0.045f).coerceAtLeast(1.2f), cs * 0.14f)
            }
            when (state.cells.getOrElse(i) { 0 }) {
                1 -> centeredText(canvas, "X", inner, xPaint)
                2 -> centeredText(canvas, "O", inner, oPaint)
            }
        }
    }

    // ---------------------------------------------------------------- num merge

    private fun drawNumMerge(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val g = squareRect(b, 0.96f)
        val gap = g.width() * 0.04f
        val cs = (g.width() - gap * 4f) / 3f
        val tp = IosKit.paint(
            size = f.size(cs * 0.42f, 7f, 24f),
            color = Color.WHITE,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        for (i in 0 until 9) {
            val r = i / 3
            val c = i % 3
            val l = g.left + gap + c * (cs + gap)
            val t = g.top + gap + r * (cs + gap)
            val rect = RectF(l, t, l + cs, t + cs)
            val v = state.cells.getOrElse(i) { 0 }
            val locked = ((state.aux shr i) and 1) == 1
            if (v == 0) {
                fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tokens.fgMuted, 26), cs * 0.18f)
            } else if (locked) {
                fillRound(canvas, rect, WidgetVisualTokens.withAlpha(valueColor(v), 80), cs * 0.18f)
                strokeRound(canvas, rect, WidgetVisualTokens.withAlpha(tokens.fgMuted, 90), 1f, cs * 0.18f)
                centeredText(canvas, v.toString(), rect, tp)
            } else {
                fillRound(canvas, rect, valueColor(v), cs * 0.18f)
                centeredText(canvas, v.toString(), rect, tp)
            }
        }
    }

    // ---------------------------------------------------------------- sudoku

    private fun drawSudoku(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val g = squareRect(b, 0.94f)
        val cs = g.width() / 4f
        val curIdx = IosGameEngine.SUDOKU_EMPTIES.getOrElse(state.cursor.coerceIn(0, IosGameEngine.SUDOKU_EMPTIES.size - 1)) { 1 }
        val numPaint = IosKit.paint(
            size = f.size(cs * 0.52f, 7f, 24f),
            color = tokens.fgPrimary,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        val previewPaint = IosKit.paint(
            size = f.size(cs * 0.52f, 7f, 24f),
            color = tokens.glowTint,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        for (i in 0 until 16) {
            val r = i / 4
            val c = i % 4
            val rect = RectF(g.left + c * cs, g.top + r * cs, g.left + (c + 1) * cs, g.top + (r + 1) * cs)
            val inner = RectF(rect.left + cs * 0.06f, rect.top + cs * 0.06f, rect.right - cs * 0.06f, rect.bottom - cs * 0.06f)
            val editable = i in IosGameEngine.SUDOKU_EMPTIES
            if (editable) fillRound(canvas, inner, WidgetVisualTokens.withAlpha(tokens.fgMuted, 26), cs * 0.14f)
            if (i == curIdx) {
                strokeRound(canvas, inner, tokens.glowTint, (cs * 0.06f).coerceAtLeast(1.2f), cs * 0.14f)
                if (state.target != 0 && state.cells.getOrElse(i) { 0 } == 0) {
                    centeredText(canvas, state.target.toString(), inner, previewPaint)
                }
            }
            val v = state.cells.getOrElse(i) { 0 }
            if (v != 0) centeredText(canvas, v.toString(), inner, numPaint)
        }
        val thick = WidgetVisualTokens.withAlpha(tokens.fgMuted, 150)
        val thin = WidgetVisualTokens.withAlpha(tokens.fgMuted, 70)
        for (k in 1..3) {
            val x = g.left + cs * k
            val y = g.top + cs * k
            line(canvas, x, g.top, x, g.bottom, if (k == 2) thick else thin, if (k == 2) 2f else 1f)
            line(canvas, g.left, y, g.right, y, if (k == 2) thick else thin, if (k == 2) 2f else 1f)
        }
        strokeRound(canvas, g, thick, 1.4f, cs * 0.1f)
        for (s in 0 until state.aux.coerceIn(0, 2)) {
            circle(canvas, b.right - 4f - s * 8f, b.top + 4f, 2.4f, RED)
        }
    }

    // ---------------------------------------------------------------- memory match

    private fun drawMemory(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val g = squareRect(b, 0.94f)
        val gap = g.width() * 0.05f
        val cs = (g.width() - gap) / 2f
        val mask = state.aux and 0xF
        val qPaint = IosKit.paint(
            size = f.size(cs * 0.42f, 8f, 26f),
            color = tokens.fgMuted,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        for (i in 0 until 4) {
            val r = i / 2
            val c = i % 2
            val l = g.left + c * (cs + gap)
            val t = g.top + r * (cs + gap)
            val rect = RectF(l, t, l + cs, t + cs)
            val matched = ((mask shr i) and 1) == 1
            val faceUp = matched || state.target == i
            if (faceUp) {
                val v = state.cells.getOrElse(i) { 1 }
                val tint = if (v == 1) BLUE else PURPLE
                fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tint, if (matched) 150 else 230), cs * 0.2f)
                val cx = rect.centerX()
                val cy = rect.centerY()
                if (v == 1) {
                    circle(canvas, cx, cy, cs * 0.2f, Color.WHITE)
                } else {
                    val s = cs * 0.17f
                    fillRound(canvas, RectF(cx - s, cy - s, cx + s, cy + s), Color.WHITE, s * 0.3f)
                }
            } else {
                val accent = if (state.cursor == i) tokens.glowTint else null
                IosKit.panel(canvas, rect, tokens, cs * 0.2f, accent, 1f, 1.4f)
                centeredText(canvas, "?", rect, qPaint)
            }
            if (state.cursor == i && faceUp) {
                strokeRound(canvas, rect, tokens.glowTint, (cs * 0.05f).coerceAtLeast(1.2f), cs * 0.2f)
            }
        }
    }

    // ---------------------------------------------------------------- water sort

    private fun drawWaterSort(canvas: Canvas, b: RectF, tokens: WidgetVisualTokens, state: IosGameState) {
        val areaW = min(b.width() * 0.96f, b.height() * 1.9f)
        val gap = areaW * 0.055f
        val tw = (areaW - gap * 3f) / 4f
        val th = b.height() * 0.86f
        val top = b.centerY() - th / 2f
        val left0 = b.centerX() - areaW / 2f
        val pad = tw * 0.14f
        val slotH = (th - pad * 3f) / 3f
        for (t in 0 until 4) {
            val l = left0 + t * (tw + gap)
            val tube = RectF(l, top, l + tw, top + th)
            fillRound(canvas, tube, WidgetVisualTokens.withAlpha(tokens.fgMuted, 22), tw * 0.3f)
            for (s in 0 until 3) {
                val v = state.cells.getOrElse(t * 3 + s) { 0 }
                if (v == 0) continue
                val bottom = tube.bottom - pad - s * slotH
                val rect = RectF(
                    tube.left + pad,
                    bottom - slotH + slotH * 0.08f,
                    tube.right - pad,
                    bottom
                )
                val tint = if (v == 1) ACCENT else PURPLE
                fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tint, 235), min(tw * 0.12f, slotH * 0.3f))
                line(
                    canvas,
                    rect.left + rect.width() * 0.22f,
                    rect.top + rect.height() * 0.3f,
                    rect.left + rect.width() * 0.5f,
                    rect.top + rect.height() * 0.3f,
                    WidgetVisualTokens.withAlpha(Color.WHITE, 120),
                    (slotH * 0.08f).coerceAtLeast(1f)
                )
            }
            strokeRound(canvas, tube, WidgetVisualTokens.withAlpha(tokens.fgMuted, 160), (tw * 0.055f).coerceAtLeast(1.2f), tw * 0.3f)
        }
    }

    // ---------------------------------------------------------------- bubble pop

    private fun drawBubblePop(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val g = squareRect(b, 0.94f)
        val cw = g.width() / 3f
        val ch = g.height() / 2f
        val r = min(cw, ch) * 0.34f
        for (i in 0 until 6) {
            val col = i % 3
            val row = i / 3
            val cx = g.left + (col + 0.5f) * cw
            val cy = g.top + (row + 0.5f) * ch
            val v = state.cells.getOrElse(i) { 1 }
            when (v) {
                1 -> {
                    IosKit.glowDisc(canvas, cx, cy, r * 1.5f, tokens.glowTint, 0.2f)
                    circle(canvas, cx, cy, r, ACCENT)
                    circle(canvas, cx - r * 0.3f, cy - r * 0.32f, r * 0.24f, WidgetVisualTokens.withAlpha(Color.WHITE, 190))
                }
                2 -> {
                    circle(canvas, cx, cy, r, RED)
                    circle(canvas, cx - r * 0.3f, cy - r * 0.32f, r * 0.24f, WidgetVisualTokens.withAlpha(Color.WHITE, 170))
                }
                else -> circle(canvas, cx, cy, r * 0.82f, WidgetVisualTokens.withAlpha(tokens.fgMuted, 70), 1.2f)
            }
            if (state.cursor == i) {
                circle(canvas, cx, cy, r * 1.18f, tokens.glowTint, (r * 0.12f).coerceAtLeast(1.2f))
            }
        }
    }

    // ---------------------------------------------------------------- reaction / timing pulse

    private fun drawPulse(
        canvas: Canvas,
        b: RectF,
        f: IosFrame,
        tokens: WidgetVisualTokens,
        label: String,
        accent: Int
    ) {
        val cx = b.centerX()
        val cy = b.centerY()
        val r = min(b.width(), b.height()) * 0.44f
        IosKit.glowDisc(canvas, cx, cy, r * 1.05f, accent, 0.3f)
        circle(canvas, cx, cy, r * 0.7f, WidgetVisualTokens.withAlpha(accent, 220), (r * 0.07f).coerceAtLeast(1.4f))
        val p = IosKit.paint(
            size = f.size(r * 0.55f, 8f, 22f),
            color = accent,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        IosKit.text(canvas, label, cx, cy + p.textSize * 0.35f, r * 1.3f, p)
    }

    // ---------------------------------------------------------------- word puzzle

    private fun drawWord(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val target = IosGameEngine.WORD_LIST.getOrElse(state.cursor % IosGameEngine.WORD_LIST.size) { "?" }
        val wordPaint = IosKit.paint(
            size = f.size(b.height() * 0.36f, 9f, 28f),
            color = tokens.glowTint,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER,
            letterSpacing = 0.12f
        )
        IosKit.text(canvas, target, b.centerX(), b.top + b.height() * 0.42f, b.width() * 0.92f, wordPaint)
        val list = choices(state)
        if (list.isEmpty()) return
        val n = list.size
        val gap = b.width() * 0.025f
        val chipW = (b.width() * 0.94f - gap * (n - 1)) / n
        val chipH = (b.height() * 0.3f).coerceAtLeast(8f)
        val top = b.bottom - chipH
        val left0 = b.centerX() - (chipW * n + gap * (n - 1)) / 2f
        val cp = IosKit.paint(
            size = f.size(chipH * 0.44f, 6.5f, 12f),
            color = tokens.fgPrimary,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER,
            letterSpacing = 0.04f
        )
        for (i in 0 until n) {
            val l = left0 + i * (chipW + gap)
            val rect = RectF(l, top, l + chipW, top + chipH)
            IosKit.panel(canvas, rect, tokens, chipH * 0.3f, if (i == 0) tokens.glowTint else null, 1f, 1.2f)
            centeredText(canvas, list[i].label, rect, cp)
        }
        for (s in 0 until state.aux.coerceIn(0, 2)) {
            circle(canvas, b.right - 4f - s * 8f, b.top + 4f, 2.4f, RED)
        }
    }

    // ---------------------------------------------------------------- timing glass

    private fun drawPourGlass(
        canvas: Canvas,
        b: RectF,
        tokens: WidgetVisualTokens,
        fillFrac: Float,
        lineFrac: Float
    ) {
        val h = b.height() * 0.92f
        val w = (h * 0.5f).coerceAtMost(b.width() * 0.5f)
        val cx = b.centerX()
        val top = b.centerY() - h / 2f
        val glass = RectF(cx - w / 2f, top, cx + w / 2f, top + h)
        val inner = RectF(glass.left + w * 0.08f, glass.top + w * 0.08f, glass.right - w * 0.08f, glass.bottom - w * 0.08f)
        fillRound(canvas, glass, WidgetVisualTokens.withAlpha(tokens.fgMuted, 22), w * 0.22f)
        val liqTop = inner.bottom - inner.height() * fillFrac
        val liq = RectF(inner.left, liqTop, inner.right, inner.bottom)
        if (liq.height() > 1f) {
            IosKit.glowDisc(canvas, cx, inner.bottom, w * 0.7f, tokens.glowTint, 0.16f)
            fillRound(canvas, liq, WidgetVisualTokens.withAlpha(ACCENT, 225), w * 0.12f)
        }
        val ly = inner.bottom - inner.height() * lineFrac
        line(canvas, glass.left - w * 0.16f, ly, glass.right + w * 0.16f, ly, tokens.glowTint, (h * 0.022f).coerceAtLeast(1.2f))
        strokeRound(canvas, glass, WidgetVisualTokens.withAlpha(tokens.fgMuted, 180), (w * 0.07f).coerceAtLeast(1.2f), w * 0.22f)
    }

    // ---------------------------------------------------------------- sliding puzzle

    private fun drawSliding(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val g = squareRect(b, 0.94f)
        val gap = g.width() * 0.035f
        val cs = (g.width() - gap * 4f) / 3f
        val tp = IosKit.paint(
            size = f.size(cs * 0.44f, 7f, 24f),
            color = tokens.fgPrimary,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        for (i in 0 until 9) {
            val r = i / 3
            val c = i % 3
            val l = g.left + gap + c * (cs + gap)
            val t = g.top + gap + r * (cs + gap)
            val rect = RectF(l, t, l + cs, t + cs)
            val v = state.cells.getOrElse(i) { 0 }
            if (v == 0) {
                fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tokens.fgMuted, 22), cs * 0.18f)
            } else {
                IosKit.panel(canvas, rect, tokens, cs * 0.18f, tokens.glowTint, 1f, 1.2f)
                centeredText(canvas, v.toString(), rect, tp)
            }
        }
    }

    // ---------------------------------------------------------------- color match

    private fun drawColorMatch(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val wordName = IosGameEngine.COLOR_WORDS.getOrElse(state.cells.getOrElse(0) { 0 }) { "?" }
        val inkName = IosGameEngine.COLOR_WORDS.getOrElse(state.cells.getOrElse(1) { 1 }) { "?" }
        val wordPaint = IosKit.paint(
            size = f.size(b.height() * 0.48f, 10f, 42f),
            color = colorByName(inkName),
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER,
            letterSpacing = 0.06f
        )
        IosKit.text(canvas, wordName, b.centerX(), b.top + b.height() * 0.5f, b.width() * 0.9f, wordPaint)
        val opts = (4 until 8).map { state.cells.getOrElse(it) { 0 } }
        val n = opts.size
        val r = min(b.height() * 0.085f, b.width() / (n * 4.2f)).coerceAtLeast(2.5f)
        val gap = r * 2.8f
        val left0 = b.centerX() - gap * (n - 1) / 2f
        val cy = b.bottom - r * 1.3f
        for (i in 0 until n) {
            val cx = left0 + i * gap
            circle(canvas, cx, cy, r, colorByName(IosGameEngine.COLOR_WORDS.getOrElse(opts[i]) { "RED" }))
            if (i == 0) circle(canvas, cx, cy, r * 1.32f, tokens.glowTint, (r * 0.22f).coerceAtLeast(1f))
        }
    }

    // ---------------------------------------------------------------- block puzzle

    private fun drawBlocks(canvas: Canvas, b: RectF, tokens: WidgetVisualTokens, state: IosGameState) {
        val g = squareRect(b, 0.94f)
        val gap = g.width() * 0.035f
        val cs = (g.width() - gap * 4f) / 3f
        for (c in 0 until 3) {
            for (r in 0 until 3) {
                val l = g.left + gap + c * (cs + gap)
                val t = g.top + gap + c * (cs + gap) // placeholder overwritten below
                val y = g.bottom - gap - (r + 1) * cs - r * gap
                val rect = RectF(l, y, l + cs, y + cs)
                val v = state.cells.getOrElse(c * 3 + r) { 0 }
                if (v == 0) {
                    fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tokens.fgMuted, 24), cs * 0.18f)
                } else {
                    val tint = when (v) {
                        1 -> ACCENT
                        2 -> PURPLE
                        else -> ORANGE
                    }
                    fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tint, 235), cs * 0.18f)
                }
                if (t < 0f) continue
            }
        }
    }

    // ---------------------------------------------------------------- pipes

    private fun drawPipes(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val gap = b.width() * 0.02f
        val tile = min((b.width() - gap * 4f) / 5f, b.height() * 0.86f)
        val left0 = b.centerX() - (tile * 5f + gap * 4f) / 2f
        val top = b.centerY() - tile / 2f
        val pw = (tile * 0.14f).coerceAtLeast(1.6f)
        for (i in 0 until 5) {
            val l = left0 + i * (tile + gap)
            val rect = RectF(l, top, l + tile, top + tile)
            IosKit.panel(canvas, rect, tokens, tile * 0.2f, if (state.cursor == i) tokens.glowTint else null, 1f, 1.2f)
            val rot = state.cells.getOrElse(i) { 0 } * 90f
            canvas.save()
            canvas.rotate(rot, rect.centerX(), rect.centerY())
            val c = if (state.cursor == i) tokens.glowTint else tokens.fgPrimary
            line(canvas, rect.centerX(), rect.centerY(), rect.centerX(), top + tile * 0.16f, c, pw)
            line(canvas, rect.centerX(), rect.centerY(), rect.right - tile * 0.16f, rect.centerY(), c, pw)
            circle(canvas, rect.centerX(), rect.centerY(), tile * 0.1f, c)
            canvas.restore()
        }
        for (s in 0 until state.aux.coerceIn(0, 2)) {
            circle(canvas, b.right - 4f - s * 8f, b.top + 4f, 2.4f, RED)
        }
    }

    // ---------------------------------------------------------------- liquid pour

    private fun drawLiquidPour(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val caps = intArrayOf(8, 5, 3)
        val offsets = intArrayOf(0, 8, 13)
        val unit = b.height() * 0.8f / 8f
        val gw = min(unit * 2.2f, b.width() * 0.2f)
        val gap = b.width() * 0.06f
        val total = gw * 3f + gap * 2f
        val left0 = b.centerX() - total / 2f
        val bottom = b.centerY() + b.height() * 0.42f
        val fourY = bottom - unit * 4f
        line(canvas, left0 - 4f, fourY, left0 + total + 4f, fourY, WidgetVisualTokens.withAlpha(tokens.glowTint, 130), 1.2f)
        for (g in 0 until 3) {
            val cap = caps[g]
            val gh = unit * cap
            val l = left0 + g * (gw + gap)
            val rect = RectF(l, bottom - gh, l + gw, bottom)
            fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tokens.fgMuted, 22), gw * 0.24f)
            val amount = (0 until cap).count { state.cells.getOrElse(offsets[g] + it) { 0 } != 0 }
            if (amount > 0) {
                val lh = unit * amount
                val inner = RectF(rect.left + gw * 0.1f, bottom - gw * 0.1f - lh, rect.right - gw * 0.1f, bottom - gw * 0.1f)
                if (inner.height() > 1f) {
                    fillRound(canvas, inner, WidgetVisualTokens.withAlpha(ACCENT, 230), gw * 0.14f)
                }
            }
            strokeRound(canvas, rect, WidgetVisualTokens.withAlpha(tokens.fgMuted, 170), (gw * 0.07f).coerceAtLeast(1.2f), gw * 0.24f)
        }
    }

    // ---------------------------------------------------------------- color mix

    private fun drawColorMix(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val targetBits = state.target and 7
        val mixBits = state.aux and 7
        val r = min(b.height() * 0.3f, b.width() * 0.16f).coerceAtLeast(5f)
        val cy = b.centerY() - b.height() * 0.06f
        val cx1 = b.left + b.width() * 0.25f
        val cx2 = b.right - b.width() * 0.25f
        circle(canvas, cx1, cy, r, blend(targetBits))
        circle(canvas, cx1, cy, r * 1.12f, WidgetVisualTokens.withAlpha(tokens.fgMuted, 140), 1.2f)
        if (mixBits == 0) {
            circle(canvas, cx2, cy, r, WidgetVisualTokens.withAlpha(tokens.fgMuted, 60))
        } else {
            circle(canvas, cx2, cy, r, blend(mixBits))
        }
        circle(canvas, cx2, cy, r * 1.12f, WidgetVisualTokens.withAlpha(tokens.glowTint, 170), 1.2f)
        val plus = IosKit.paint(
            size = f.size(b.height() * 0.3f, 8f, 20f),
            color = tokens.fgMuted,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        IosKit.text(canvas, "=", b.centerX(), cy + plus.textSize * 0.35f, b.width() * 0.2f, plus)
        val dotR = (r * 0.26f).coerceAtLeast(2.2f)
        val gap = dotR * 3.2f
        val x0 = b.centerX() - gap
        val y0 = b.bottom - dotR * 1.2f
        val cols = intArrayOf(RED, GREEN, BLUE)
        for (i in 0 until 3) {
            val lit = ((mixBits shr i) and 1) == 1
            val cx = x0 + i * gap
            if (lit) {
                circle(canvas, cx, y0, dotR, cols[i])
            } else {
                circle(canvas, cx, y0, dotR, WidgetVisualTokens.withAlpha(cols[i], 150), 1.1f)
            }
        }
    }

    private fun blend(bits: Int): Int {
        val r = if ((bits and 1) != 0) 255 else 48
        val g = if ((bits and 2) != 0) 255 else 48
        val b = if ((bits and 4) != 0) 255 else 48
        return Color.rgb(r, g, b)
    }

    // ---------------------------------------------------------------- ripple

    private fun drawRipple(canvas: Canvas, b: RectF, tokens: WidgetVisualTokens) {
        val cx = b.centerX()
        val cy = b.centerY()
        val r = min(b.width(), b.height()) * 0.46f
        IosKit.glowDisc(canvas, cx, cy, r, tokens.glowTint, 0.26f)
        for (k in 1..3) {
            circle(canvas, cx, cy, r * k / 3f, WidgetVisualTokens.withAlpha(ACCENT, 210 - k * 45), (r * 0.045f).coerceAtLeast(1.2f))
        }
        circle(canvas, cx, cy, r * 0.12f, ACCENT)
    }

    // ---------------------------------------------------------------- ball maze

    private fun drawBallMaze(canvas: Canvas, b: RectF, tokens: WidgetVisualTokens, state: IosGameState) {
        val g = squareRect(b, 0.92f)
        val gap = g.width() * 0.03f
        val cs = (g.width() - gap * 4f) / 3f
        for (i in 0 until 9) {
            val r = i / 3
            val c = i % 3
            val l = g.left + gap + c * (cs + gap)
            val t = g.top + gap + r * (cs + gap)
            val rect = RectF(l, t, l + cs, t + cs)
            val v = state.cells.getOrElse(i) { 0 }
            when (v) {
                9 -> fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tokens.fgMuted, 120), cs * 0.18f)
                8 -> {
                    fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tokens.glowTint, 60), cs * 0.18f)
                    circle(canvas, rect.centerX(), rect.centerY(), cs * 0.24f, GREEN, (cs * 0.08f).coerceAtLeast(1.2f))
                }
                else -> fillRound(canvas, rect, WidgetVisualTokens.withAlpha(tokens.fgMuted, 24), cs * 0.18f)
            }
        }
        val cur = state.cursor.coerceIn(0, 8)
        val c = cur % 3
        val r = cur / 3
        val cx = g.left + gap + c * (cs + gap) + cs / 2f
        val cy = g.top + gap + r * (cs + gap) + cs / 2f
        IosKit.glowDisc(canvas, cx, cy, cs * 0.72f, tokens.glowTint, 0.35f)
        circle(canvas, cx, cy, cs * 0.24f, ACCENT)
        circle(canvas, cx - cs * 0.07f, cy - cs * 0.08f, cs * 0.06f, WidgetVisualTokens.withAlpha(Color.WHITE, 200))
        for (s in 0 until state.aux.coerceIn(0, 3)) {
            circle(canvas, b.right - 4f - s * 8f, b.top + 4f, 2.4f, RED)
        }
    }

    // ---------------------------------------------------------------- liquid balance

    private fun drawBalance(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val tilt = state.cells.getOrElse(0) { 0 }
        val trackW = b.width() * 0.84f
        val trackH = (b.height() * 0.16f).coerceAtLeast(6f)
        val cy = b.centerY() + b.height() * 0.06f
        val left = b.centerX() - trackW / 2f
        val track = RectF(left, cy - trackH / 2f, left + trackW, cy + trackH / 2f)
        fillRound(canvas, track, WidgetVisualTokens.withAlpha(tokens.fgMuted, 32), trackH / 2f)
        strokeRound(canvas, track, WidgetVisualTokens.withAlpha(tokens.fgMuted, 90), 1f, trackH / 2f)
        line(canvas, b.centerX(), cy - trackH, b.centerX(), cy + trackH, tokens.glowTint, (trackH * 0.14f).coerceAtLeast(1.2f))
        val frac = (tilt.toFloat() / 5f).coerceIn(-1f, 1f)
        val ballR = (b.height() * 0.16f).coerceAtLeast(4f)
        val bx = b.centerX() + frac * (trackW / 2f - ballR)
        val ballColor = when {
            tilt == 0 -> GREEN
            kotlin.math.abs(tilt) >= 4 -> RED
            else -> ORANGE
        }
        IosKit.glowDisc(canvas, bx, cy, ballR * 2f, ballColor, 0.3f)
        circle(canvas, bx, cy, ballR, ballColor)
        val label = IosKit.paint(
            size = f.size(b.height() * 0.2f, 7f, 15f),
            color = tokens.fgMuted,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER,
            letterSpacing = 0.08f
        )
        IosKit.text(canvas, "TILT $tilt", b.centerX(), cy - trackH * 1.6f, b.width() * 0.6f, label)
    }

    // ---------------------------------------------------------------- bubble escape

    private fun drawBubbleEscape(canvas: Canvas, b: RectF, tokens: WidgetVisualTokens, state: IosGameState) {
        val g = squareRect(b, 0.92f)
        val cw = g.width() / 3f
        val rh = g.height() / 6f
        val step = state.aux.coerceIn(0, 5)
        val lane = state.cursor.coerceIn(0, 2)
        for (k in 1..2) {
            line(canvas, g.left + cw * k, g.top, g.left + cw * k, g.bottom, WidgetVisualTokens.withAlpha(tokens.fgMuted, 50), 1f)
        }
        for (r in 0 until 6) {
            val cy = g.bottom - (r + 0.5f) * rh
            val obs = state.cells.getOrElse(r) { 1 }.coerceIn(0, 2)
            val obsCx = g.left + (obs + 0.5f) * cw
            val passed = r < step
            val rObs = min(cw, rh) * 0.3f
            if (passed) {
                circle(canvas, obsCx, cy, rObs * 0.7f, WidgetVisualTokens.withAlpha(tokens.fgMuted, 40))
            } else {
                circle(canvas, obsCx, cy, rObs * 1.15f, WidgetVisualTokens.withAlpha(RED, 70))
                circle(canvas, obsCx, cy, rObs, RED)
            }
            if (r == step) {
                val plCx = g.left + (lane + 0.5f) * cw
                IosKit.glowDisc(canvas, plCx, cy, rObs * 2.2f, tokens.glowTint, 0.32f)
                circle(canvas, plCx, cy, rObs * 0.92f, ACCENT)
                circle(canvas, plCx - rObs * 0.3f, cy - rObs * 0.3f, rObs * 0.24f, WidgetVisualTokens.withAlpha(Color.WHITE, 190))
                strokeRound(
                    canvas,
                    RectF(g.left + lane * cw + cw * 0.06f, cy - rh * 0.44f, g.left + (lane + 1) * cw - cw * 0.06f, cy + rh * 0.44f),
                    WidgetVisualTokens.withAlpha(tokens.glowTint, 140),
                    1.1f,
                    rh * 0.2f
                )
            }
        }
    }

    // ---------------------------------------------------------------- sort layers

    private fun drawSortLayers(canvas: Canvas, b: RectF, f: IosFrame, tokens: WidgetVisualTokens, state: IosGameState) {
        val fullW = b.width() * 0.88f
        val left = b.centerX() - fullW / 2f
        val gap = b.height() * 0.035f
        val barH = ((b.height() * 0.94f - gap * 3f) / 4f).coerceAtLeast(4f)
        val totalH = barH * 4f + gap * 3f
        val top = b.centerY() - totalH / 2f
        val tp = IosKit.paint(
            size = f.size(barH * 0.52f, 6.5f, 16f),
            color = Color.WHITE,
            typeface = tokens.boldTypeface,
            align = Paint.Align.CENTER
        )
        for (i in 0 until 4) {
            val y = top + i * (barH + gap)
            val slot = RectF(left, y, left + fullW, y + barH)
            fillRound(canvas, slot, WidgetVisualTokens.withAlpha(tokens.fgMuted, 26), barH * 0.32f)
            val v = state.cells.getOrElse(i) { i + 1 }.coerceIn(1, 4)
            val w = fullW * (v / 4f)
            val tint = when (v) {
                1 -> ACCENT
                2 -> PURPLE
                3 -> GREEN
                else -> ORANGE
            }
            val bar = RectF(left, y, left + w, y + barH)
            fillRound(canvas, bar, WidgetVisualTokens.withAlpha(tint, 235), barH * 0.32f)
            if (v == i + 1) {
                strokeRound(canvas, bar, WidgetVisualTokens.withAlpha(Color.WHITE, 200), 1.3f, barH * 0.32f)
            }
            centeredText(canvas, v.toString(), bar, tp)
        }
    }
}
