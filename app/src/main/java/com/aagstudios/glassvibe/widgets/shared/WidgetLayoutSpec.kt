package com.aagstudios.glassvibe.widgets.shared

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import com.aagstudios.glassvibe.model.ContentAlignmentOption
import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.IconStyleOption
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.widgets.toArgbInt
import kotlin.math.roundToInt

enum class WidgetLayoutTier {
    PILL_2x1,
    WIDE_4x1,
    SMALL_2x2,
    MEDIUM_4x2,
    LARGE_4x4;

    val isCompactHeight: Boolean
        get() = this == PILL_2x1 || this == WIDE_4x1

    val isCompactWidth: Boolean
        get() = this == PILL_2x1 || this == SMALL_2x2

    val isSpacious: Boolean
        get() = this == MEDIUM_4x2 || this == LARGE_4x4
}

enum class SharedRenderMode {
    /** Compose preview: renders full visual widget (live LiquidPhysicsCanvas runs separately underneath). */
    PREVIEW_FULL,
    /** Home-screen bitmap layer: renders full visual content directly on Canvas. */
    REMOTE_FULL_CANVAS,
    /** Home-screen bitmap layer when native XML TextClock drives live time text. */
    REMOTE_WITH_NATIVE_CLOCK,
    /** Home-screen bitmap layer when native XML Chronometer/Clock drives live timer text. */
    REMOTE_WITH_NATIVE_CHRONO,
    /** Home-screen bitmap layer when transparent/aligned native XML interactive controls sit over Canvas art. */
    REMOTE_WITH_NATIVE_INTERACTIVE;

    val drawsChromeOnCanvas: Boolean
        get() = this == PREVIEW_FULL || this == REMOTE_FULL_CANVAS
}

data class WidgetCapabilitySpec(
    val supportsLiquidPhysics: Boolean,
    val supportsHeaderToggle: Boolean,
    val supportsSubtitleToggle: Boolean,
    val supportsBadgeToggle: Boolean,
    val supportsSecondaryMetric: Boolean,
    val supportsIconStyle: Boolean,
    val usesNativeTextClock: Boolean,
    val usesNativeChronometer: Boolean,
    val usesCustomPhoto: Boolean,
    val hasInteractiveRemoteControls: Boolean
) {
    companion object {
        private val PHOTO_IDS = setOf("life_photo_frame", "life_photo_spotlight", "deco_transparent_photo")
        private val NATIVE_CLOCK_IDS = setOf(
            "clock_minimal_digital", "clock_large_typo", "clock_liquid", "clock_world",
            "clock_multi_tz", "clock_flip", "clock_neon", "clock_date_time",
            "clock_editorial", "clock_minimal_calendar", "life_dynamic_bar"
        )
        private val NATIVE_CHRONO_IDS = setOf("prod_pomodoro", "prod_focus_timer")
        private val INTERACTIVE_IDS = setOf(
            "prod_todo", "prod_habits", "prod_pomodoro", "prod_focus_timer", "prod_reminder_card",
            "life_water_tracker", "life_app_launcher", "life_quick_shortcuts",
            "game_widget_tictactoe", "game_widget_memory", "game_widget_reaction",
            "game_widget_sudoku", "game_widget_nummerge", "game_widget_water_sort",
            "game_widget_daily_puzzle"
        )
        private val NO_ICON_WIDGET_IDS = setOf(
            "clock_large_typo", "clock_flip", "deco_minimal_quote", "deco_gradient_typo",
            "deco_ambient_color", "deco_elegant_date"
        )

        fun forWidget(widget: WidgetItem): WidgetCapabilitySpec {
            val isLiquid = widget.isLiquid || widget.category == WidgetCategory.LIQUID
            val isNativeClock = widget.id in NATIVE_CLOCK_IDS
            val isNativeChrono = widget.id in NATIVE_CHRONO_IDS
            val isPhoto = widget.id in PHOTO_IDS
            val isInteractive = widget.id in INTERACTIVE_IDS ||
                widget.category == WidgetCategory.MUSIC ||
                widget.category == WidgetCategory.LIQUID

            val hasSecondaryMetric = when {
                widget.id in setOf("weather_minimal", "clock_minimal_digital", "clock_analog_glass", "battery_minimal") -> false
                widget.category == WidgetCategory.DECORATIVE && widget.id !in setOf("deco_crystal_clock", "deco_elegant_date") -> false
                else -> true
            }

            return WidgetCapabilitySpec(
                supportsLiquidPhysics = isLiquid,
                supportsHeaderToggle = widget.id !in setOf("life_photo_frame", "deco_ambient_color"),
                supportsSubtitleToggle = widget.id !in setOf("clock_analog_glass"),
                supportsBadgeToggle = true,
                supportsSecondaryMetric = hasSecondaryMetric,
                supportsIconStyle = widget.id !in NO_ICON_WIDGET_IDS,
                usesNativeTextClock = isNativeClock,
                usesNativeChronometer = isNativeChrono,
                usesCustomPhoto = isPhoto,
                hasInteractiveRemoteControls = isInteractive
            )
        }
    }
}

data class WidgetVisualTokens(
    val fgPrimary: Int,
    val fgSecondary: Int,
    val fgMuted: Int,
    val primaryTint: Int,
    val secondaryTint: Int,
    val glowTint: Int,
    val liquidPrimary: Int,
    val liquidSecondary: Int,
    val pillSurface: Int,
    val pillBorder: Int,
    val cardInnerSurface: Int,
    val textScale: Float,
    val alignment: ContentAlignmentOption,
    val iconStyle: IconStyleOption,
    val glassStyle: GlassStyle,
    val isDark: Boolean,
    val boldTypeface: Typeface,
    val regularTypeface: Typeface,
    val monoTypeface: Typeface,
    val glowAlpha: Int,
    val shadowIntensity: Float
) {
    val paintAlign: Paint.Align
        get() = when (alignment) {
            ContentAlignmentOption.START -> Paint.Align.LEFT
            ContentAlignmentOption.CENTER -> Paint.Align.CENTER
            ContentAlignmentOption.END -> Paint.Align.RIGHT
        }

    fun alignedX(left: Float, right: Float): Float = when (alignment) {
        ContentAlignmentOption.START -> left
        ContentAlignmentOption.CENTER -> (left + right) * 0.5f
        ContentAlignmentOption.END -> right
    }

    companion object {
        fun resolve(context: Context, customization: WidgetCustomization): WidgetVisualTokens {
            val tint = customization.resolveTint()
            val secTint = customization.resolveSecondaryTint()
            val primary = tint.primaryColor.toArgbInt()
            val secondary = secTint.primaryColor.toArgbInt()
            val glow = tint.glowColor.toArgbInt()
            val liq1 = tint.liquidColor.toArgbInt()
            val liq2 = secTint.liquidSecondaryColor.toArgbInt()
                .let { s -> blendColors(tint.liquidSecondaryColor.toArgbInt(), s, 0.35f) }

            val isDark = customization.isDarkGlass
            val effectivePaletteId = customization.paletteId.ifBlank {
                com.aagstudios.glassvibe.ui.theme.ThemeManager.paletteChoice.value.paletteId
            }
            val paletteRoles = if (effectivePaletteId.isNotBlank()) {
                com.aagstudios.glassvibe.ui.theme.ColourPalettes.forId(effectivePaletteId, isDark)
            } else null
            val fgPrimary = paletteRoles?.textPrimary?.toArgbInt()
                ?: if (isDark) Color.rgb(244, 239, 252) else Color.rgb(34, 23, 52)
            val fgSecondary = paletteRoles?.textPrimary?.copy(alpha = 0.84f)?.toArgbInt()
                ?: if (isDark) Color.argb(215, 228, 220, 242) else Color.argb(215, 56, 44, 78)
            val fgMuted = paletteRoles?.textSecondary?.copy(alpha = 0.65f)?.toArgbInt()
                ?: if (isDark) Color.argb(165, 190, 178, 210) else Color.argb(165, 100, 86, 126)
            val accentInt = paletteRoles?.accent?.toArgbInt() ?: primary
            val pillSurface = paletteRoles?.let {
                blendColors(accentInt, it.surfaceVariant.toArgbInt(), if (isDark) 0.78f else 0.82f)
                    .let { c -> Color.argb(if (isDark) 58 else 46, Color.red(c), Color.green(c), Color.blue(c)) }
            } ?: if (isDark) Color.argb(48, 210, 190, 255) else Color.argb(42, 90, 60, 150)
            val pillBorder = paletteRoles?.let {
                Color.argb(if (isDark) 96 else 84, Color.red(accentInt), Color.green(accentInt), Color.blue(accentInt))
            } ?: if (isDark) Color.argb(72, 180, 150, 255) else Color.argb(65, 110, 80, 180)
            val cardInner = paletteRoles?.let {
                Color.argb(
                    if (isDark) 30 else 44,
                    Color.red(accentInt),
                    Color.green(accentInt),
                    Color.blue(accentInt)
                )
            } ?: if (isDark) Color.argb(38, 23, 23, 23) else Color.argb(46, 255, 255, 255)

            return WidgetVisualTokens(
                fgPrimary = fgPrimary,
                fgSecondary = fgSecondary,
                fgMuted = fgMuted,
                primaryTint = primary,
                secondaryTint = secondary,
                glowTint = glow,
                liquidPrimary = liq1,
                liquidSecondary = liq2,
                pillSurface = pillSurface,
                pillBorder = pillBorder,
                cardInnerSurface = cardInner,
                textScale = customization.textScale.coerceIn(0.8f, 1.35f),
                alignment = customization.contentAlignment,
                iconStyle = customization.iconStyle,
                glassStyle = customization.glassStyle,
                isDark = isDark,
                boldTypeface = customization.fontStyle.toAndroidTypeface(context, bold = true),
                regularTypeface = customization.fontStyle.toAndroidTypeface(context, bold = false),
                monoTypeface = Typeface.MONOSPACE,
                glowAlpha = (customization.glowIntensity.coerceIn(0f, 1f) * 200).roundToInt(),
                shadowIntensity = customization.shadowIntensity.coerceIn(0f, 1f)
            )
        }

        fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
            val r = ratio.coerceIn(0f, 1f)
            val inv = 1f - r
            val a = (Color.alpha(c1) * inv + Color.alpha(c2) * r).roundToInt().coerceIn(0, 255)
            val red = (Color.red(c1) * inv + Color.red(c2) * r).roundToInt().coerceIn(0, 255)
            val g = (Color.green(c1) * inv + Color.green(c2) * r).roundToInt().coerceIn(0, 255)
            val b = (Color.blue(c1) * inv + Color.blue(c2) * r).roundToInt().coerceIn(0, 255)
            return Color.argb(a, red, g, b)
        }

        fun withAlpha(color: Int, alpha: Int): Int =
            Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}

object WidgetLayoutSpec {
    fun resolveTier(
        widget: WidgetItem,
        widthPx: Float,
        heightPx: Float
    ): WidgetLayoutTier {
        if (widthPx <= 0f || heightPx <= 0f) {
            return when (widget.sizeType) {
                WidgetSizeType.PILL_2x1 -> WidgetLayoutTier.PILL_2x1
                WidgetSizeType.WIDE_4x1 -> WidgetLayoutTier.WIDE_4x1
                WidgetSizeType.SMALL_2x2 -> WidgetLayoutTier.SMALL_2x2
                WidgetSizeType.MEDIUM_4x2 -> WidgetLayoutTier.MEDIUM_4x2
                WidgetSizeType.LARGE_4x4 -> WidgetLayoutTier.LARGE_4x4
            }
        }
        val aspect = widthPx / heightPx.coerceAtLeast(1f)
        return when {
            aspect >= 2.75f -> WidgetLayoutTier.WIDE_4x1
            aspect >= 1.78f && heightPx < widthPx * 0.56f && widget.sizeType == WidgetSizeType.PILL_2x1 ->
                WidgetLayoutTier.PILL_2x1
            aspect >= 1.55f -> WidgetLayoutTier.MEDIUM_4x2
            widthPx > 260f && heightPx > 240f && aspect < 1.45f -> WidgetLayoutTier.LARGE_4x4
            widget.sizeType == WidgetSizeType.LARGE_4x4 && aspect in 0.78f..1.42f && heightPx >= 170f ->
                WidgetLayoutTier.LARGE_4x4
            widget.sizeType == WidgetSizeType.PILL_2x1 && aspect >= 1.35f ->
                WidgetLayoutTier.PILL_2x1
            else -> WidgetLayoutTier.SMALL_2x2
        }
    }

    fun viscosityWaveParams(viscosity: FluidViscosity): Triple<Float, Float, Float> {
        // returns (waveCyclesMultiplier, amplitudeMultiplier, meniscusThicknessMultiplier)
        return when (viscosity) {
            FluidViscosity.WATER -> Triple(1.0f, 1.0f, 1.0f)
            FluidViscosity.MERCURY -> Triple(1.38f, 0.86f, 1.45f)
            FluidViscosity.NEON_GEL -> Triple(0.82f, 1.18f, 1.32f)
            FluidViscosity.HONEY -> Triple(0.58f, 0.72f, 1.65f)
        }
    }
}

object SharedTextHelper {
    fun drawFittedText(
        canvas: android.graphics.Canvas,
        text: String,
        x: Float,
        baselineY: Float,
        maxWidth: Float,
        paint: Paint
    ) {
        if (text.isEmpty() || maxWidth <= 8f) return
        val tp = paint as? TextPaint ?: TextPaint(paint)
        val measured = tp.measureText(text)
        if (measured <= maxWidth) {
            canvas.drawText(text, x, baselineY, tp)
            return
        }
        val origSize = tp.textSize
        val shrink = (maxWidth / measured).coerceAtLeast(0.76f)
        tp.textSize = origSize * shrink
        val remaining = tp.measureText(text)
        if (remaining <= maxWidth) {
            canvas.drawText(text, x, baselineY, tp)
        } else {
            val ellipsized = android.text.TextUtils.ellipsize(
                text,
                tp,
                maxWidth,
                android.text.TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(ellipsized, x, baselineY, tp)
        }
        tp.textSize = origSize
    }
}
