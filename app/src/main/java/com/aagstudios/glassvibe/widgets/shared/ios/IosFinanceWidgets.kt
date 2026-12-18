package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.aagstudios.glassvibe.model.FinanceSnapshot
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Phase 5 iOS-style finance layouts: budget ring, monthly spend bar, savings target and
 * quick add expense shortcut. Every number comes from stored user data; with none stored the
 * widgets show a clean placeholder and a hint, never a made-up amount.
 */
object IosFinanceWidgets {

    private val scratchRect = ThreadLocal.withInitial { RectF() }

    const val BUDGET_EMPTY_HINT = "Set a budget in Quick Tools"
    const val SPEND_EMPTY_HINT = "No expenses this month. Tap to add one."
    const val SPEND_NO_BUDGET_HINT = "Set a budget in Quick Tools"
    const val SAVINGS_EMPTY_HINT = "Set a savings target in Quick Tools"
    const val QUICK_ADD_HINT = "Tap to open Quick Tools"

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        val finance = sysData.finance
        when (widgetId) {
            "fin_budget_ring" -> drawBudgetRing(canvas, frame, customization, finance)
            "fin_spend_bar" -> drawSpendBar(canvas, frame, customization, finance)
            "fin_savings_target" -> drawSavingsTarget(canvas, frame, customization, finance)
            "fin_quick_add" -> drawQuickAdd(canvas, frame, customization, finance)
            else -> drawBudgetRing(canvas, frame, customization, finance)
        }
    }

    fun money(symbol: String, value: Double): String {
        val safe = if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0
        val sym = symbol.ifBlank { "$" }
        return String.format(Locale.US, "%s%,.2f", sym, safe)
    }

    fun budgetCenterLabel(f: FinanceSnapshot): String =
        f.budgetFraction?.let { IosFormat.pct((it * 100f).roundToInt()) } ?: IosFormat.DASH

    fun budgetHint(f: FinanceSnapshot): String = when {
        !f.hasBudget -> BUDGET_EMPTY_HINT
        f.hasSpend -> "${money(f.currencySymbol, f.remainingBudget)} left"
        else -> "No spend yet this month"
    }

    fun spendHint(f: FinanceSnapshot): String = when {
        !f.hasSpend -> SPEND_EMPTY_HINT
        !f.hasBudget -> SPEND_NO_BUDGET_HINT
        else -> "of ${money(f.currencySymbol, f.monthlyBudget)}"
    }

    fun savingsCenterLabel(f: FinanceSnapshot): String =
        f.savingsFraction?.let { IosFormat.pct((it * 100f).roundToInt()) } ?: IosFormat.DASH

    fun savingsHint(f: FinanceSnapshot): String =
        if (f.hasSavings) "${money(f.currencySymbol, f.savingsCurrent)} / ${money(f.currencySymbol, f.savingsTarget)}"
        else SAVINGS_EMPTY_HINT

    private fun tp(
        f: IosFrame,
        rawSize: Float,
        color: Int,
        bold: Boolean = true,
        align: Paint.Align = Paint.Align.LEFT,
        spacing: Float = 0f,
        min: Float = 6.5f,
        max: Float = 96f
    ): Paint {
        val tokens = f.tokens
        return IosKit.paint(
            size = f.size(rawSize, min, max),
            color = color,
            typeface = if (bold) tokens.boldTypeface else tokens.regularTypeface,
            align = align,
            letterSpacing = spacing
        )
    }

    private fun header(canvas: Canvas, f: IosFrame, c: WidgetCustomization, text: String, color: Int) {
        if (!c.showHeader) return
        IosKit.text(
            canvas, text.uppercase(), f.left, f.top + f.ch * 0.085f, f.cw * 0.85f,
            tp(f, f.ch * 0.095f, color, true, spacing = 0.14f, min = 7f, max = 14f)
        )
    }

    private fun subtitle(canvas: Canvas, f: IosFrame, c: WidgetCustomization, text: String, color: Int) {
        if (!c.showSubtitle) return
        IosKit.text(
            canvas, text, f.left, f.bottom, f.cw * 0.96f,
            tp(f, f.ch * 0.092f, color, true, min = 7f, max = 13f)
        )
    }

    /** fin_budget_ring: ring of monthly budget spent, percent in the centre, amount left below. */
    private fun drawBudgetRing(canvas: Canvas, f: IosFrame, c: WidgetCustomization, finance: FinanceSnapshot) {
        val tokens = f.tokens
        val fraction = finance.budgetFraction
        val over = finance.hasBudget && finance.spentThisMonth > finance.monthlyBudget
        val accent = when {
            fraction == null -> tokens.fgSecondary
            over -> tokens.secondaryTint
            else -> tokens.glowTint
        }
        header(canvas, f, c, "Budget", tokens.fgSecondary)

        if (f.isWide) {
            val radius = minOf(f.ch * 0.32f, f.cw * 0.16f).coerceAtLeast(14f)
            val stroke = (radius * 0.17f).coerceIn(4f, 12f)
            val cx = f.left + radius + stroke * 0.5f
            val cy = f.top + f.ch * 0.52f
            IosMetricDraw.ring(canvas, cx, cy, radius, stroke, fraction, tokens, accent)
            val centerSize = (radius * 0.54f).coerceIn(9f, 24f)
            IosKit.text(
                canvas, budgetCenterLabel(finance), cx, cy + centerSize * 0.32f, radius * 1.7f,
                tp(f, centerSize, if (fraction != null) tokens.fgPrimary else tokens.fgSecondary, true, Paint.Align.CENTER, min = 9f, max = 24f)
            )
            val textLeft = cx + radius + stroke + f.cw * 0.06f
            val textW = (f.right - textLeft).coerceAtLeast(40f)
            IosKit.text(
                canvas, if (finance.hasBudget) money(finance.currencySymbol, finance.spentThisMonth) else IosFormat.DASH,
                textLeft, f.top + f.ch * 0.44f, textW,
                tp(f, f.ch * 0.22f, if (finance.hasBudget) tokens.fgPrimary else tokens.fgSecondary, true, min = 12f, max = 32f)
            )
            if (c.showSubtitle) {
                IosKit.text(
                    canvas, budgetHint(finance), textLeft, f.top + f.ch * 0.62f, textW,
                    tp(f, f.ch * 0.10f, tokens.fgSecondary, true, min = 7f, max = 14f)
                )
            }
            return
        }

        val headerSpace = if (c.showHeader) f.ch * 0.14f else 0f
        val footerSpace = if (c.showSubtitle) f.ch * 0.16f else 0f
        val availH = (f.ch - headerSpace - footerSpace).coerceAtLeast(20f)
        val radius = (minOf(f.cw, availH) * 0.36f).coerceAtLeast(12f)
        val stroke = (radius * 0.17f).coerceIn(4f, 12f)
        val cx = f.left + f.cw * 0.5f
        val cy = f.top + headerSpace + availH * 0.50f
        IosMetricDraw.ring(canvas, cx, cy, radius, stroke, fraction, tokens, accent)
        val centerSize = (radius * 0.55f).coerceIn(9f, 24f)
        IosKit.text(
            canvas, budgetCenterLabel(finance), cx, cy + centerSize * 0.32f, radius * 1.7f,
            tp(f, centerSize, if (fraction != null) tokens.fgPrimary else tokens.fgSecondary, true, Paint.Align.CENTER, min = 9f, max = 24f)
        )
        subtitle(canvas, f, c, budgetHint(finance), tokens.fgSecondary)
    }

    /** fin_spend_bar: monthly spend amount with a bar toward the budget. */
    private fun drawSpendBar(canvas: Canvas, f: IosFrame, c: WidgetCustomization, finance: FinanceSnapshot) {
        val tokens = f.tokens
        val hasSpend = finance.hasSpend
        val accent = if (hasSpend) tokens.glowTint else tokens.fgSecondary
        if (f.isShort || f.isWide) {
            header(canvas, f, c, "Monthly spend", tokens.fgSecondary)
            val glyphR = (minOf(f.cw, f.ch) * 0.10f).coerceIn(7f, 20f)
            IosKit.glyph(
                canvas, SharedGlyph.SPARKLE, f.right - glyphR, f.top + f.ch * 0.15f, glyphR, tokens,
                if (hasSpend) tokens.fgPrimary else tokens.fgSecondary, accent
            )
            val valueTop = f.top + f.ch * 0.24f
            IosKit.text(
                canvas,
                if (hasSpend) money(finance.currencySymbol, finance.spentThisMonth) else IosFormat.DASH,
                f.left, valueTop + f.ch * 0.30f, f.cw * 0.70f,
                tp(f, f.ch * 0.34f, if (hasSpend) tokens.fgPrimary else tokens.fgSecondary, true, min = 14f, max = 54f)
            )
            if (c.showSubtitle) {
                IosKit.text(
                    canvas, spendHint(finance), f.left, valueTop + f.ch * 0.48f, f.cw * 0.92f,
                    tp(f, f.ch * 0.115f, tokens.fgSecondary, true, min = 7f, max = 15f)
                )
            }
            val barH = (f.ch * 0.075f).coerceIn(4f, 10f)
            val barTop = f.bottom - barH
            val barRect = scratchRect.get().apply { set(f.left, barTop, f.right, barTop + barH) }
            IosMetricDraw.bar(canvas, barRect, finance.budgetFraction, tokens, accent)
            return
        }

        header(canvas, f, c, "Monthly spend", tokens.fgSecondary)
        val barHeight = (f.ch * 0.075f).coerceIn(5f, 14f)
        val barRect = scratchRect.get().apply { set(f.left, f.top + f.ch * 0.22f, f.right, f.top + f.ch * 0.22f + barHeight) }
        IosMetricDraw.bar(canvas, barRect, finance.budgetFraction, tokens, accent)
        IosKit.text(
            canvas,
            if (hasSpend) money(finance.currencySymbol, finance.spentThisMonth) else IosFormat.DASH,
            f.left, f.top + f.ch * 0.56f, f.cw * 0.95f,
            tp(f, f.ch * 0.26f, if (hasSpend) tokens.fgPrimary else tokens.fgSecondary, true, min = 14f, max = 48f)
        )
        subtitle(canvas, f, c, spendHint(finance), tokens.fgSecondary)
    }

    /** fin_savings_target: progress toward the savings target with current/target amounts. */
    private fun drawSavingsTarget(canvas: Canvas, f: IosFrame, c: WidgetCustomization, finance: FinanceSnapshot) {
        val tokens = f.tokens
        val fraction = finance.savingsFraction
        val accent = if (fraction != null) tokens.glowTint else tokens.fgSecondary
        header(canvas, f, c, "Savings", tokens.fgSecondary)

        if (f.isWide) {
            val radius = minOf(f.ch * 0.32f, f.cw * 0.14f).coerceAtLeast(14f)
            val stroke = (radius * 0.17f).coerceIn(4f, 12f)
            val cx = f.left + radius + stroke * 0.5f
            val cy = f.top + f.ch * 0.52f
            IosMetricDraw.ring(canvas, cx, cy, radius, stroke, fraction, tokens, accent)
            val centerSize = (radius * 0.54f).coerceIn(9f, 24f)
            IosKit.text(
                canvas, savingsCenterLabel(finance), cx, cy + centerSize * 0.32f, radius * 1.7f,
                tp(f, centerSize, if (fraction != null) tokens.fgPrimary else tokens.fgSecondary, true, Paint.Align.CENTER, min = 9f, max = 24f)
            )
            val textLeft = cx + radius + stroke + f.cw * 0.06f
            val textW = (f.right - textLeft).coerceAtLeast(40f)
            IosKit.text(
                canvas,
                if (finance.hasSavings) money(finance.currencySymbol, finance.savingsCurrent) else IosFormat.DASH,
                textLeft, f.top + f.ch * 0.46f, textW,
                tp(f, f.ch * 0.22f, if (finance.hasSavings) tokens.fgPrimary else tokens.fgSecondary, true, min = 12f, max = 32f)
            )
            if (c.showSubtitle) {
                IosKit.text(
                    canvas, savingsHint(finance), textLeft, f.top + f.ch * 0.64f, textW,
                    tp(f, f.ch * 0.10f, tokens.fgSecondary, true, min = 7f, max = 14f)
                )
            }
            return
        }

        val headerSpace = if (c.showHeader) f.ch * 0.14f else 0f
        val footerSpace = if (c.showSubtitle) f.ch * 0.18f else 0f
        val availH = (f.ch - headerSpace - footerSpace).coerceAtLeast(20f)
        val radius = (minOf(f.cw, availH) * 0.34f).coerceAtLeast(12f)
        val stroke = (radius * 0.17f).coerceIn(4f, 12f)
        val cx = f.left + f.cw * 0.5f
        val cy = f.top + headerSpace + availH * 0.48f
        IosMetricDraw.ring(canvas, cx, cy, radius, stroke, fraction, tokens, accent)
        val centerSize = (radius * 0.55f).coerceIn(9f, 24f)
        IosKit.text(
            canvas, savingsCenterLabel(finance), cx, cy + centerSize * 0.32f, radius * 1.7f,
            tp(f, centerSize, if (fraction != null) tokens.fgPrimary else tokens.fgSecondary, true, Paint.Align.CENTER, min = 9f, max = 24f)
        )
        subtitle(canvas, f, c, savingsHint(finance), tokens.fgSecondary)
    }

    /** fin_quick_add: shortcut tile that opens the add-expense form inside the app. */
    private fun drawQuickAdd(canvas: Canvas, f: IosFrame, c: WidgetCustomization, finance: FinanceSnapshot) {
        val tokens = f.tokens
        header(canvas, f, c, "Quick add", tokens.fgSecondary)
        val accent = tokens.glowTint
        val glyphR = (minOf(f.cw, f.ch) * 0.13f).coerceIn(9f, 26f)
        val cx = f.left + glyphR + f.cw * 0.02f
        val cy = f.top + f.ch * (if (f.isWide) 0.50f else 0.40f)
        IosKit.glowDisc(canvas, cx, cy, glyphR * 1.35f, accent, if (tokens.isDark) 0.26f else 0.18f)
        val plusSize = glyphR * 1.4f
        IosKit.text(
            canvas, "+", cx, cy + plusSize * 0.35f, glyphR * 2f,
            tp(f, plusSize, if (tokens.isDark) tokens.fgPrimary else IosKit.accentText(tokens), true, Paint.Align.CENTER, min = 14f, max = 52f)
        )
        val labelX = if (f.isWide) cx + glyphR * 1.9f else f.left
        val labelY = if (f.isWide) f.top + f.ch * 0.52f else f.top + f.ch * 0.68f
        val labelW = if (f.isWide) (f.right - labelX).coerceAtLeast(40f) else f.cw * 0.95f
        IosKit.text(
            canvas, "Add expense", labelX, labelY, labelW,
            tp(f, f.ch * 0.15f, tokens.fgPrimary, true, min = 10f, max = 24f)
        )
        if (c.showSubtitle) {
            val subY = if (f.isWide) f.top + f.ch * 0.76f else f.bottom
            IosKit.text(
                canvas, QUICK_ADD_HINT, labelX, subY, labelW,
                tp(f, f.ch * 0.095f, tokens.fgSecondary, true, min = 7f, max = 13f)
            )
        }
    }
}
