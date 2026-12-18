package com.aagstudios.glassvibe.widgets.shared.ios

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.aagstudios.glassvibe.model.WidgetCustomization
import kotlin.math.min

/**
 * Draws one Phase 7 glass app shortcut: the installed app's real icon remade as glass
 * inside a continuous squircle, with a fitted app label below when the widget is tall enough.
 * When no app is chosen yet (or the app was removed), a sample glass icon is shown so the
 * home screen tile is never blank.
 */
object IosShortcutWidgets {

    /** Label is drawn only when the content area is at least this tall in dp. */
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
        val config = IosShortcutStore.load(context, appWidgetId)
        val style = config?.style ?: GlassIconStyle.CLEAR_CRYSTAL
        val brand = config?.let { IosGlassIconRenderer.recipeFor(it.packageName) }
        val artwork = if (config != null) {
            IosGlassIconRenderer.loadAppIcon(context, config.packageName)
                ?: if (brand != null) null else IosGlassIconRenderer.sampleBitmap(context)
        } else {
            IosGlassIconRenderer.sampleBitmap(context)
        }
        val label = config?.label?.trim()?.takeIf { it.isNotEmpty() }
            ?: widgetTitle.trim().ifEmpty { "Glass Icon" }

        val density = context.resources.displayMetrics.density
        val showLabel = labelVisible(frame.ch, density)
        val gap = if (showLabel) frame.ch * 0.035f else 0f
        val labelArea = if (showLabel) (frame.ch * 0.17f).coerceIn(11f * density, 20f * density) else 0f
        val iconSize = min(frame.cw, (frame.ch - labelArea - gap).coerceAtLeast(frame.unit * 0.2f))
        val blockH = iconSize + gap + labelArea
        val top = frame.top + ((frame.ch - blockH) / 2f).coerceAtLeast(0f)
        val left = frame.left + (frame.cw - iconSize) / 2f

        IosGlassIconRenderer.renderIcon(
            canvas = canvas,
            bounds = RectF(left, top, left + iconSize, top + iconSize),
            artwork = artwork,
            style = style,
            brand = brand,
            isDark = frame.tokens.isDark
        )

        if (showLabel) {
            val labelTop = top + iconSize + gap
            val textSize = (labelArea * 0.68f).coerceIn(9f * density, 15f * density)
            val tp = IosKit.paint(
                size = textSize,
                color = if (frame.tokens.isDark) 0xFFFFFFFF.toInt() else frame.tokens.fgPrimary,
                typeface = frame.tokens.boldTypeface,
                align = Paint.Align.CENTER,
                letterSpacing = 0.01f
            )
            val baseline = labelTop + (labelArea + textSize * 0.72f) / 2f - textSize * 0.18f
            IosKit.text(canvas, label, frame.cx, baseline, frame.cw * 0.96f, tp)
        }
    }
}
