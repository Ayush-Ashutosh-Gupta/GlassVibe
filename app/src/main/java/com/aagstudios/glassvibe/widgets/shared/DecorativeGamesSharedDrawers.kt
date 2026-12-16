package com.aagstudios.glassvibe.widgets.shared

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.ReactionWidgetPhase
import com.aagstudios.glassvibe.widgets.WidgetMiniGameStore
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders all 10 Decorative Glass widgets and all 10 Game Launcher / Interactive Mini-Game widgets.
 */
object DecorativeGamesSharedDrawers {

    fun drawDecorative(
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
        val badge = if (widget.id == "deco_crystal_clock") sys.clock.localTime else "GLASS"
        val exemptHeader = widget.id in setOf("deco_ambient_color", "deco_transparent_photo") || tier.isCompactHeight
        val contentTop = SharedIconDrawer.drawHeaderAndBadge(
            canvas, w, pad, unit, widget.title, badge, customization, tokens, exemptHeader
        )
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgPrimary; typeface = tokens.boldTypeface; textAlign = tokens.paintAlign }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgMuted; typeface = tokens.regularTypeface; textAlign = tokens.paintAlign }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint; typeface = tokens.boldTypeface; textAlign = tokens.paintAlign }

        val maxW = (w - pad * 2f).coerceAtLeast(24f)
        val ax = tokens.alignedX(pad, w - pad)

        when (widget.id) {
            "deco_aurora_glass" -> {
                val p = Path().apply {
                    moveTo(0f, h * 0.72f)
                    cubicTo(w * 0.25f, h * 0.18f, w * 0.62f, h * 0.86f, w, h * 0.28f)
                    lineTo(w, h); lineTo(0f, h); close()
                }
                val aurora = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, h * 0.2f, w, h * 0.9f,
                        WidgetVisualTokens.withAlpha(tokens.primaryTint, 128),
                        WidgetVisualTokens.withAlpha(tokens.secondaryTint, 145),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawPath(p, aurora)
                val p2 = Path().apply {
                    moveTo(0f, h * 0.84f)
                    cubicTo(w * 0.35f, h * 0.36f, w * 0.72f, h * 0.92f, w, h * 0.48f)
                    lineTo(w, h); lineTo(0f, h); close()
                }
                canvas.drawPath(p2, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = WidgetVisualTokens.withAlpha(tokens.glowTint, 82)
                })
                titlePaint.textSize = (unit * 0.145f * tokens.textScale).coerceIn(11f, 28f)
                SharedTextHelper.drawFittedText(canvas, "Northern Aura", ax, h - pad - unit * 0.08f, maxW, titlePaint)
            }

            "deco_crystal_clock" -> {
                val c = sys.clock
                val r = minOf(unit * 0.26f, (h - contentTop) * 0.44f)
                val cx = w * 0.72f
                val cy = (contentTop + h) * 0.50f
                val poly = Path()
                val innerPoly = Path()
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45 + 22.5))
                    val px = cx + cos(a).toFloat() * r
                    val py = cy + sin(a).toFloat() * r
                    val ix = cx + cos(a).toFloat() * r * 0.72f
                    val iy = cy + sin(a).toFloat() * r * 0.72f
                    if (i == 0) {
                        poly.moveTo(px, py)
                        innerPoly.moveTo(ix, iy)
                    } else {
                        poly.lineTo(px, py)
                        innerPoly.lineTo(ix, iy)
                    }
                }
                poly.close(); innerPoly.close()
                canvas.drawPath(poly, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 28) })
                canvas.drawPath(poly, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.4f; color = tokens.glowTint })
                canvas.drawPath(innerPoly, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = WidgetVisualTokens.withAlpha(Color.WHITE, 110) })
                val hRad = Math.toRadians(c.hourAngle.toDouble())
                val mRad = Math.toRadians(c.minuteAngle.toDouble())
                val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeWidth = 3f; color = tokens.fgPrimary }
                canvas.drawLine(cx, cy, cx + sin(hRad).toFloat() * r * 0.50f, cy - cos(hRad).toFloat() * r * 0.50f, hp)
                hp.color = tokens.glowTint; hp.strokeWidth = 2f
                canvas.drawLine(cx, cy, cx + sin(mRad).toFloat() * r * 0.74f, cy - cos(mRad).toFloat() * r * 0.74f, hp)
                canvas.drawCircle(cx, cy, 3.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint })
                titlePaint.textSize = (unit * 0.135f * tokens.textScale).coerceIn(10f, 24f)
                SharedTextHelper.drawFittedText(canvas, "Crystal Time", ax, contentTop + (h - contentTop) * 0.45f, maxW * 0.52f, titlePaint)
            }

            "deco_abstract_art" -> {
                canvas.drawCircle(w * 0.64f, h * 0.45f, unit * 0.22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.primaryTint, 120) })
                canvas.drawRoundRect(RectF(w * 0.68f, h * 0.36f, w * 0.92f, h * 0.76f), 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.secondaryTint, 125) })
                titlePaint.textSize = (unit * 0.13f * tokens.textScale).coerceIn(10f, 24f)
                SharedTextHelper.drawFittedText(canvas, "Bauhaus Form", ax, h - pad - unit * 0.04f, maxW * 0.60f, titlePaint)
            }

            "deco_digital_art" -> {
                val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 115); strokeWidth = 1.6f }
                val hy = h * 0.58f
                canvas.drawCircle(w * 0.74f, hy - unit * 0.08f, unit * 0.15f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint })
                for (i in 0..3) {
                    val y = hy + (h - hy) * (i / 3f)
                    canvas.drawLine(pad, y, w - pad, y, gp)
                }
                titlePaint.textSize = (unit * 0.13f * tokens.textScale).coerceIn(10f, 24f)
                SharedTextHelper.drawFittedText(canvas, "Retro Cyber", ax, contentTop + (h - contentTop) * 0.44f, maxW * 0.58f, titlePaint)
            }

            "deco_elegant_date" -> {
                titlePaint.textSize = (unit * 0.24f * tokens.textScale).coerceIn(16f, 44f)
                SharedTextHelper.drawFittedText(canvas, "${sys.calendar.dayOfMonth}", ax, contentTop + (h - contentTop) * 0.46f, maxW, titlePaint)
                if (customization.showSubtitle) {
                    accentPaint.textSize = (unit * 0.092f * tokens.textScale).coerceIn(9f, 18f)
                    SharedTextHelper.drawFittedText(canvas, "${sys.calendar.dayOfWeek} • ${sys.calendar.monthTitle}", ax, contentTop + (h - contentTop) * 0.78f, maxW, accentPaint)
                }
            }

            else -> {
                // deco_liquid_glass_card, deco_gradient_typo, deco_minimal_quote, deco_transparent_photo, deco_ambient_color
                if (widget.id == "deco_liquid_glass_card") {
                    SharedIconDrawer.drawGlyph(canvas, SharedGlyph.DROPLET, w - pad - unit * 0.15f, (contentTop + h) * 0.5f, unit * 0.15f, tokens.iconStyle, tokens.glowTint, tokens.secondaryTint)
                }
                val label = when (widget.id) {
                    "deco_gradient_typo" -> "Dream in Glass"
                    "deco_minimal_quote" -> "Less Noise. More Clarity."
                    "deco_ambient_color" -> "Ambient Aura"
                    "deco_transparent_photo" -> "Matte Glass Frame"
                    else -> "Liquid Glass"
                }
                titlePaint.textSize = (unit * 0.145f * tokens.textScale).coerceIn(11f, 28f)
                SharedTextHelper.drawFittedText(canvas, label, ax, contentTop + (h - contentTop) * 0.52f, maxW * 0.78f, titlePaint)
                if (customization.showSubtitle) {
                    subPaint.textSize = (unit * 0.074f * tokens.textScale).coerceIn(8f, 15f)
                    SharedTextHelper.drawFittedText(canvas, "GlassVibe Signature Edition", ax, contentTop + (h - contentTop) * 0.80f, maxW, subPaint)
                }
            }
        }
    }

    fun drawGames(
        context: Context,
        canvas: Canvas,
        appWidgetId: Int,
        w: Float,
        h: Float,
        unit: Float,
        pad: Float,
        widget: WidgetItem,
        customization: WidgetCustomization,
        tokens: WidgetVisualTokens,
        tier: WidgetLayoutTier,
        mode: SharedRenderMode
    ) {
        val statusText = when (widget.id) {
            "game_widget_tictactoe" -> WidgetMiniGameStore.getTicTacToe(context, appWidgetId).statusSummary()
            "game_widget_memory" -> {
                val ms = WidgetMiniGameStore.getMemory(context, appWidgetId)
                if (ms.isWon) "Cleared in ${ms.moves}!" else "Moves ${ms.moves}"
            }
            "game_widget_reaction" -> {
                val rs = WidgetMiniGameStore.getReaction(context, appWidgetId)
                if (rs.bestMs > 0) "Best ${rs.bestMs}ms" else "Reflex Tap"
            }
            "game_widget_sudoku" -> {
                val ss = WidgetMiniGameStore.getSudoku(context, appWidgetId)
                if (ss.isWon) "Solved!" else "Moves ${ss.moves}"
            }
            "game_widget_nummerge" -> "Score ${WidgetMiniGameStore.getNumMerge(context, appWidgetId).score}"
            "game_widget_water_sort" -> "Lvl ${WidgetMiniGameStore.getAquaSort(context, appWidgetId).level}"
            else -> "ARCADE"
        }

        val contentTop = SharedIconDrawer.drawHeaderAndBadge(
            canvas, w, pad, unit, widget.title, statusText.take(12).uppercase(), customization, tokens, tier.isCompactHeight,
            drawVisible = mode.drawsChromeOnCanvas
        )
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgPrimary; typeface = tokens.boldTypeface; textAlign = tokens.paintAlign }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint; typeface = tokens.boldTypeface; textAlign = tokens.paintAlign }
        val maxW = (w - pad * 2f).coerceAtLeast(24f)
        val ax = tokens.alignedX(pad, w - pad)

        // When Home Screen native interactive buttons are displayed over widget_games, draw subtle frame halo behind board without duplicating button text
        val suppressInteractiveCellText = mode == SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE

        when (widget.id) {
            "game_widget_tictactoe" -> {
                val state = WidgetMiniGameStore.getTicTacToe(context, appWidgetId)
                val gridSize = minOf(maxW, h - contentTop - pad).coerceAtLeast(36f)
                val gx = (w - gridSize) * 0.5f
                val gap = 4f
                val cell = (gridSize - gap * 2f) / 3f
                for (i in 0 until 9) {
                    val r = i / 3; val c = i % 3
                    val rect = RectF(gx + c * (cell + gap), contentTop + r * (cell + gap), gx + c * (cell + gap) + cell, contentTop + r * (cell + gap) + cell)
                    val mark = state.cells.getOrElse(i) { "" }
                    SharedIconDrawer.drawGlassSubCard(canvas, rect, 8f, tokens, if (mark == "X") tokens.glowTint else if (mark == "O") tokens.secondaryTint else null, mark.isNotEmpty())
                    if (!suppressInteractiveCellText && mark.isNotEmpty()) {
                        val p = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = cell * 0.52f; color = if (mark == "X") tokens.glowTint else tokens.secondaryTint }
                        canvas.drawText(mark, rect.centerX(), rect.centerY() + p.textSize * 0.34f, p)
                    }
                }
            }

            "game_widget_memory" -> {
                val state = WidgetMiniGameStore.getMemory(context, appWidgetId)
                val cols = 4; val rows = 2; val gap = 4f
                val cw = (maxW - gap * (cols - 1)) / cols
                val ch = ((h - contentTop - pad - gap) / rows).coerceAtLeast(14f)
                for (i in 0 until 8) {
                    val r = i / cols; val c = i % cols
                    val rect = RectF(pad + c * (cw + gap), contentTop + r * (ch + gap), pad + c * (cw + gap) + cw, contentTop + r * (ch + gap) + ch)
                    val shown = state.matched.getOrElse(i) { false } || state.revealed.getOrElse(i) { false }
                    SharedIconDrawer.drawGlassSubCard(canvas, rect, 8f, tokens, if (shown) tokens.glowTint else null, shown)
                    if (!suppressInteractiveCellText) {
                        val txt = if (shown) state.symbols.getOrElse(i) { "◆" } else "?"
                        val p = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = minOf(cw, ch) * 0.45f }
                        canvas.drawText(txt, rect.centerX(), rect.centerY() + p.textSize * 0.34f, p)
                    }
                }
            }

            "game_widget_water_sort" -> {
                val state = WidgetMiniGameStore.getAquaSort(context, appWidgetId)
                val tubeColors = intArrayOf(Color.rgb(156, 156, 156), Color.rgb(157, 157, 157), Color.rgb(161, 161, 161))
                val gap = unit * 0.05f
                val tw = ((maxW - gap * 3f) / 4f).coerceAtMost(unit * 0.22f)
                val totalW = tw * 4f + gap * 3f
                val startX = (w - totalW) * 0.5f
                val th = (h - contentTop - pad).coerceAtLeast(32f)
                for (t in 0 until 4) {
                    val rect = RectF(startX + t * (tw + gap), contentTop, startX + t * (tw + gap) + tw, contentTop + th)
                    val isSel = state.selectedTube == t
                    SharedIconDrawer.drawGlassSubCard(canvas, rect, tw * 0.35f, tokens, if (isSel) tokens.glowTint else null, isSel)
                    val layers = state.tubes.getOrElse(t) { emptyList() }
                    val segH = (th - 8f) / 3f
                    layers.forEachIndexed { li, cIdx ->
                        val top = rect.bottom - 4f - (li + 1) * segH
                        val segRect = RectF(rect.left + 3f, top + 1f, rect.right - 3f, top + segH - 1f)
                        canvas.drawRoundRect(segRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tubeColors[cIdx % tubeColors.size] })
                        if (li == layers.lastIndex) {
                            canvas.drawLine(segRect.left + 3f, segRect.top + 1.5f, segRect.right - 3f, segRect.top + 1.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(165, 255, 255, 255); strokeWidth = 1.4f })
                        }
                    }
                    // Tube vertical glass sheen strip
                    canvas.drawLine(rect.left + 4f, rect.top + 6f, rect.left + 4f, rect.bottom - 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(75, 255, 255, 255); strokeWidth = 1.6f; strokeCap = Paint.Cap.ROUND })
                }
            }

            "game_widget_sudoku", "game_widget_nummerge" -> {
                val dim = if (widget.id == "game_widget_sudoku") 4 else 3
                val gridSize = minOf(maxW, h - contentTop - pad).coerceAtLeast(36f)
                val gx = (w - gridSize) * 0.5f
                val gap = 3f
                val cell = (gridSize - gap * (dim - 1)) / dim
                val sVals = if (widget.id == "game_widget_sudoku") WidgetMiniGameStore.getSudoku(context, appWidgetId).values else WidgetMiniGameStore.getNumMerge(context, appWidgetId).cells
                for (i in 0 until dim * dim) {
                    val r = i / dim; val c = i % dim
                    val rect = RectF(gx + c * (cell + gap), contentTop + r * (cell + gap), gx + c * (cell + gap) + cell, contentTop + r * (cell + gap) + cell)
                    val v = sVals.getOrElse(i) { 0 }
                    SharedIconDrawer.drawGlassSubCard(canvas, rect, 6f, tokens, if (v > 0) tokens.secondaryTint else null, v > 0)
                    if (!suppressInteractiveCellText && v > 0) {
                        val p = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = cell * 0.50f }
                        canvas.drawText(v.toString(), rect.centerX(), rect.centerY() + p.textSize * 0.34f, p)
                    }
                }
            }

            "game_widget_reaction" -> {
                val rs = WidgetMiniGameStore.getReaction(context, appWidgetId)
                val padRect = RectF(pad, contentTop, w - pad, h - pad)
                val accent = when (rs.phase) {
                    ReactionWidgetPhase.ARMED -> Color.rgb(128, 128, 128)
                    ReactionWidgetPhase.RESULT -> tokens.glowTint
                    ReactionWidgetPhase.IDLE -> tokens.secondaryTint
                }
                SharedIconDrawer.drawGlassSubCard(canvas, padRect, unit * 0.08f, tokens, accent, true)
                if (!suppressInteractiveCellText) {
                    val label = when (rs.phase) {
                        ReactionWidgetPhase.ARMED -> "TAP NOW!"
                        ReactionWidgetPhase.RESULT -> "${rs.lastMs} ms"
                        ReactionWidgetPhase.IDLE -> "TAP TO START"
                    }
                    titlePaint.textSize = (unit * 0.145f * tokens.textScale).coerceIn(11f, 26f)
                    titlePaint.textAlign = Paint.Align.CENTER
                    SharedTextHelper.drawFittedText(canvas, label, padRect.centerX(), padRect.centerY() + titlePaint.textSize * 0.34f, padRect.width() - 16f, titlePaint)
                }
            }

            else -> {
                // game_widget_2048, game_widget_bubble_pop, game_widget_daily_puzzle, game_widget_perfect_pour
                if (widget.id == "game_widget_bubble_pop") {
                    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f; color = tokens.glowTint }
                    val fillB = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WidgetVisualTokens.withAlpha(tokens.glowTint, 46) }
                    val glintB = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(185, 255, 255, 255) }
                    val bubbles = listOf(Triple(w * 0.76f, h * 0.42f, unit * 0.11f), Triple(w * 0.87f, h * 0.62f, unit * 0.075f), Triple(w * 0.66f, h * 0.66f, unit * 0.06f))
                    bubbles.forEach { (bx, by, br) ->
                        canvas.drawCircle(bx, by, br, fillB)
                        canvas.drawCircle(bx, by, br, ring)
                        canvas.drawCircle(bx - br * 0.34f, by - br * 0.34f, br * 0.22f, glintB)
                    }
                } else {
                    val tile = RectF(w - pad - unit * 0.30f, contentTop + 2f, w - pad, contentTop + unit * 0.30f)
                    SharedIconDrawer.drawGlassSubCard(canvas, tile, 12f, tokens, tokens.glowTint, true)
                    val gTxt = when (widget.id) {
                        "game_widget_2048" -> "2048"
                        "game_widget_daily_puzzle" -> "DAILY"
                        else -> "POUR"
                    }
                    accentPaint.textSize = (unit * 0.082f * tokens.textScale).coerceIn(8.5f, 15f)
                    accentPaint.textAlign = Paint.Align.CENTER
                    canvas.drawText(gTxt, tile.centerX(), tile.centerY() + accentPaint.textSize * 0.34f, accentPaint)
                }
                if (!suppressInteractiveCellText) {
                    titlePaint.textSize = (unit * 0.145f * tokens.textScale).coerceIn(11f, 26f)
                    SharedTextHelper.drawFittedText(canvas, widget.title, ax, contentTop + (h - contentTop) * 0.48f, maxW * 0.62f, titlePaint)
                    if (customization.showSubtitle) {
                        accentPaint.textAlign = tokens.paintAlign
                        accentPaint.textSize = (unit * 0.078f * tokens.textScale).coerceIn(8.5f, 15f)
                        SharedTextHelper.drawFittedText(canvas, "Tap to Play in Arcade", ax, contentTop + (h - contentTop) * 0.78f, maxW * 0.66f, accentPaint)
                    }
                }
            }
        }
    }
}
