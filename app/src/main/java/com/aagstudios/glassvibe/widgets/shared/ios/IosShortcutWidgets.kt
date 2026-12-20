package com.aagstudios.glassvibe.widgets.shared.ios

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.aagstudios.glassvibe.model.WidgetCustomization
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Draws one Phase 7 app icon widget: the installed app's real icon clipped to the chosen
 * shape at home-screen icon size, with no panel, frame padding or credit. Optional glass
 * finish, tint, size and label are read from the saved [ShortcutConfig].
 * When no app is chosen yet (or the app was removed), the sample artwork is shown instead.
 */
object IosShortcutWidgets {

    /** Kept for callers/tests that still ask whether a label fits a content area. */
    const val LABEL_MIN_CONTENT_DP = 96f

    fun labelVisible(contentHeightPx: Float, density: Float): Boolean {
        if (density <= 0f) return true
        return contentHeightPx / density >= LABEL_MIN_CONTENT_DP
    }

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        appWidgetId: Int,
        widgetTitle: String,
        customization: WidgetCustomization,
        context: Context
    ) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        if (w <= 0f || h <= 0f) return

        val config = IosShortcutStore.load(context, appWidgetId)
        val style = config?.style ?: GlassIconStyle.CLEAR_CRYSTAL
        val shape = config?.shape ?: IconShape.SQUIRCLE
        val sizePercent = (config?.sizePercent ?: 100)
            .coerceIn(ShortcutConfig.MIN_SIZE_PERCENT, ShortcutConfig.MAX_SIZE_PERCENT)
        val tintColor = config?.tintColor ?: 0
        val cornerRadiusPercent = config?.cornerRadiusPercent ?: 0
        val showLabel = config?.showLabel == true
        val density = context.resources.displayMetrics.density

        val gap = if (showLabel) min(5f * density, h * 0.04f) else 0f
        val labelArea = if (showLabel) (h * 0.18f).coerceIn(11f * density, 22f * density) else 0f
        val availH = (h - labelArea - gap).coerceAtLeast(1f)
        val avail = min(w, availH)
        val iconSide = (avail * (sizePercent / 100f)).coerceAtLeast(1f)
        val blockH = iconSide + gap + labelArea
        val left = (w - iconSide) * 0.5f
        val top = (h - blockH).coerceAtLeast(0f) * 0.5f

        val iconPx = iconSide.roundToInt().coerceIn(16, 512)
        val icon = IosGlassIconRenderer.renderWidgetToBitmap(
            context = context,
            packageName = config?.packageName,
            style = style,
            isDark = frame.tokens.isDark,
            shape = shape,
            sizePx = iconPx,
            tintColor = tintColor,
            cornerRadiusPercent = cornerRadiusPercent
        )
        val dst = android.graphics.RectF(left, top, left + iconSide, top + iconSide)
        val drawPaint = IosKit.paint(size = 1f, color = Color.WHITE)
        drawPaint.shader = null
        drawPaint.isFilterBitmap = true
        canvas.drawBitmap(icon, null, dst, drawPaint)

        if (showLabel) {
            val label = config?.label?.trim()?.takeIf { it.isNotEmpty() }
                ?: widgetTitle.trim().ifEmpty { "Glass Icon" }
            val labelTop = top + iconSide + gap
            val textSize = (labelArea * 0.72f).coerceIn(9f * density, 15f * density)
            val customColor = config?.labelColor ?: 0
            val labelColor = if (Color.alpha(customColor) != 0) {
                (customColor and 0x00FFFFFF) or 0xFF000000.toInt()
            } else if (frame.tokens.isDark) {
                0xFFFFFFFF.toInt()
            } else {
                frame.tokens.fgPrimary
            }
            val labelFont = config?.labelFont ?: LabelFont.SYSTEM
            val tp = IosKit.paint(
                size = textSize,
                color = labelColor,
                typeface = typefaceFor(labelFont, frame.tokens.boldTypeface),
                align = Paint.Align.CENTER,
                letterSpacing = 0.01f
            )
            val baseline = labelTop + (labelArea + textSize * 0.72f) / 2f - textSize * 0.18f
            IosKit.text(canvas, label, w * 0.5f, baseline, w * 0.94f, tp)
        }
    }

    private fun typefaceFor(font: LabelFont, bold: Typeface): Typeface = when (font) {
        LabelFont.SYSTEM -> Typeface.DEFAULT
        LabelFont.BOLD -> bold
        LabelFont.SERIF -> Typeface.SERIF
        LabelFont.MONO -> Typeface.MONOSPACE
    }
}
