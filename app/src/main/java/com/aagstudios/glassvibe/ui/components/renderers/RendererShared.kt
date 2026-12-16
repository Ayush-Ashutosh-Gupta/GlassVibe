package com.aagstudios.glassvibe.ui.components.renderers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aagstudios.glassvibe.model.GlassTint
import com.aagstudios.glassvibe.model.IconStyleOption
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.physics.LiquidPhysicsStateHolder
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.utils.RealSystemDataState

val TabularStyle = TextStyle(fontFeatureSettings = "tnum")

data class RendererPalette(
    val fg: Color,
    val fgMuted: Color,
    val surfacePill: Color,
    val accent: Color,
    val primary: Color,
    val fontFamily: FontFamily,
    val scale: Float
)

fun buildRendererPalette(customization: WidgetCustomization, tint: GlassTint): RendererPalette {
    val dark = customization.isDarkGlass
    val effectivePaletteId = customization.paletteId.ifBlank {
        com.aagstudios.glassvibe.ui.theme.ThemeManager.paletteChoice.value.paletteId
    }
    val paletteRoles = if (effectivePaletteId.isNotEmpty()) {
        com.aagstudios.glassvibe.ui.theme.ColourPalettes.forId(effectivePaletteId, dark)
    } else null
    return RendererPalette(
        fg = paletteRoles?.textPrimary ?: (if (dark) Color.White else Color(0xFF2A1C46)),
        fgMuted = paletteRoles?.textSecondary?.copy(alpha = 0.82f)
            ?: (if (dark) Color.White.copy(alpha = 0.74f) else Color(0xFF5B4A7A).copy(alpha = 0.86f)),
        surfacePill = if (dark) Color.White.copy(alpha = 0.12f) else Color(0xFF171717).copy(alpha = 0.08f),
        accent = tint.glowColor,
        primary = tint.primaryColor,
        fontFamily = customization.fontStyle.toComposeFontFamily(),
        scale = customization.textScale.coerceIn(0.8f, 1.35f)
    )
}

@Composable
fun GlassBadgePill(
    text: String,
    palette: RendererPalette,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(GlassTokens.RadiusPill)
    Box(
        modifier = modifier
            .clip(pillShape)
            .background(palette.surfacePill)
            .border(GlassTokens.Hairline, palette.accent.copy(alpha = 0.48f), pillShape)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = palette.accent,
            fontFamily = palette.fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (9.5f * palette.scale).sp,
            style = TabularStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassStyledIcon(
    icon: ImageVector,
    contentDescription: String?,
    palette: RendererPalette,
    iconStyle: IconStyleOption,
    size: Dp = 18.dp
) {
    val boxShape = RoundedCornerShape(10.dp)
    when (iconStyle) {
        IconStyleOption.DUOTONE -> {
            Box(
                modifier = Modifier
                    .size(size + 8.dp)
                    .clip(boxShape)
                    .background(palette.accent.copy(alpha = 0.20f))
                    .border(GlassTokens.Hairline, palette.accent.copy(alpha = 0.34f), boxShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription, tint = palette.accent, modifier = Modifier.size(size * 0.82f))
            }
        }
        IconStyleOption.OUTLINED -> {
            Box(
                modifier = Modifier
                    .size(size + 8.dp)
                    .clip(boxShape)
                    .border(GlassTokens.ThinStroke, palette.accent.copy(alpha = 0.65f), boxShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription, tint = palette.fg, modifier = Modifier.size(size * 0.78f))
            }
        }
        IconStyleOption.MINIMAL -> {
            Icon(icon, contentDescription, tint = palette.fgMuted, modifier = Modifier.size(size * 0.88f))
        }
        IconStyleOption.FILLED -> {
            Icon(icon, contentDescription, tint = palette.accent, modifier = Modifier.size(size))
        }
    }
}

@Composable
fun GlassProgressBar(
    fraction: Float,
    palette: RendererPalette,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp
) {
    val trackShape = RoundedCornerShape(GlassTokens.RadiusPill)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(trackShape)
            .background(palette.surfacePill)
            .border(GlassTokens.Hairline, palette.fg.copy(alpha = 0.12f), trackShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                .fillMaxHeight()
                .clip(trackShape)
                .background(Brush.horizontalGradient(listOf(palette.primary, palette.accent)))
        )
    }
}

data class WidgetRenderActions(
    val onSplash: (Float, Float) -> Unit = { _, _ -> },
    val onDragDelta: (Float, Float, Float) -> Unit = { _, _, _ -> },
    val onRequestCalendarPermission: () -> Unit = {},
    val onRequestActivityPermission: () -> Unit = {},
    val onRefreshNetwork: () -> Unit = {},
    val onOpenStudio: () -> Unit = {},
    val onOpenGame: (String) -> Unit = {}
)

fun com.aagstudios.glassvibe.model.ContentAlignmentOption.toHorizontalAlignment(): Alignment.Horizontal = when (this) {
    com.aagstudios.glassvibe.model.ContentAlignmentOption.START -> Alignment.Start
    com.aagstudios.glassvibe.model.ContentAlignmentOption.CENTER -> Alignment.CenterHorizontally
    com.aagstudios.glassvibe.model.ContentAlignmentOption.END -> Alignment.End
}

fun com.aagstudios.glassvibe.model.ContentAlignmentOption.toBoxAlignment(): Alignment = when (this) {
    com.aagstudios.glassvibe.model.ContentAlignmentOption.START -> Alignment.CenterStart
    com.aagstudios.glassvibe.model.ContentAlignmentOption.CENTER -> Alignment.Center
    com.aagstudios.glassvibe.model.ContentAlignmentOption.END -> Alignment.CenterEnd
}

data class WidgetRenderParams(
    val widgetId: String,
    val customization: WidgetCustomization,
    val tint: GlassTint,
    val palette: RendererPalette,
    val sys: RealSystemDataState,
    val stateHolder: LiquidPhysicsStateHolder?,
    val physicsState: LiquidPhysicsState,
    val isInteractive: Boolean,
    val actions: WidgetRenderActions
)
