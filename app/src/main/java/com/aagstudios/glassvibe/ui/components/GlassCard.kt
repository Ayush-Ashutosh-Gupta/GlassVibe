package com.aagstudios.glassvibe.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.WallpaperPresets
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.glassmorphic(
    cornerRadius: Dp = 24.dp,
    tintPrimary: Color = Color.Unspecified,
    tintSecondary: Color = Color.Unspecified,
    tintGlow: Color = Color.Unspecified,
    glassStyle: GlassStyle = GlassStyle.FROSTED,
    isDarkGlass: Boolean = true,
    gradientAngleDeg: Float = 135f,
    glassAlpha: Float = 0.24f,
    borderAlpha: Float = 0.55f,
    borderWidth: Dp = 1.5.dp,
    glowIntensity: Float = 0.65f,
    elevation: Dp = 8.dp,
    shape: Shape = RoundedCornerShape(cornerRadius)
): Modifier {
    val activeRoles = ThemeManager.activeRoles.value
    val primaryTint = if (tintPrimary.isSpecified) tintPrimary else activeRoles.accent
    val secondaryTint = if (tintSecondary.isSpecified) tintSecondary else activeRoles.accentBright
    val glowTint = if (tintGlow.isSpecified) tintGlow else activeRoles.accentBright
    val baseAlpha = glassAlpha.coerceIn(0.08f, 0.85f)
    val bAlpha = borderAlpha.coerceIn(0.10f, 0.95f)
    val glowAlpha = (glowIntensity * 0.34f).coerceIn(0f, 0.65f)

    val rad = Math.toRadians(gradientAngleDeg.toDouble())
    val dirX = cos(rad).toFloat()
    val dirY = sin(rad).toFloat()

    val baseDark = activeRoles.background
    val endBackdropAlpha = when (glassStyle) {
        GlassStyle.CRYSTAL -> (baseAlpha * 0.36f).coerceIn(0.06f, 0.28f)
        GlassStyle.MATTE_DARK -> (baseAlpha * 0.92f + 0.42f).coerceIn(0.62f, 0.95f)
        GlassStyle.LIQUID -> (baseAlpha * 0.70f + 0.22f).coerceIn(0.24f, 0.78f)
        else -> (baseAlpha * 0.78f + 0.22f).coerceIn(0.24f, 0.84f)
    }

    val startTintAlpha = when (glassStyle) {
        GlassStyle.MATTE_DARK -> (baseAlpha * 0.65f + 0.14f).coerceAtMost(0.75f)
        GlassStyle.CRYSTAL -> (baseAlpha * 0.80f + 0.08f).coerceAtMost(0.68f)
        else -> (baseAlpha + 0.14f).coerceAtMost(0.88f)
    }

    val midColor = when (glassStyle) {
        GlassStyle.PRISM -> secondaryTint.copy(alpha = (baseAlpha + 0.10f).coerceAtMost(0.74f))
        GlassStyle.CRYSTAL -> Color.White.copy(alpha = baseAlpha * 0.34f)
        GlassStyle.LIQUID -> glowTint.copy(alpha = baseAlpha * 0.46f)
        GlassStyle.MATTE_DARK -> activeRoles.surfaceVariant.copy(alpha = (baseAlpha + 0.32f).coerceAtMost(0.88f))
        else -> Color.White.copy(alpha = if (isDarkGlass) baseAlpha * 0.36f else baseAlpha * 0.64f)
    }

    val edgeHighlightBrush = Brush.linearGradient(
        colors = when (glassStyle) {
            GlassStyle.NEON_EDGE -> listOf(
                glowTint.copy(alpha = (bAlpha * 1.05f).coerceAtMost(0.98f)),
                primaryTint.copy(alpha = bAlpha * 0.82f),
                secondaryTint.copy(alpha = bAlpha * 0.68f),
                glowTint.copy(alpha = bAlpha * 0.90f)
            )
            GlassStyle.PRISM -> listOf(
                Color.White.copy(alpha = (bAlpha * 0.92f).coerceAtMost(0.96f)),
                glowTint.copy(alpha = bAlpha * 0.72f),
                secondaryTint.copy(alpha = bAlpha * 0.56f),
                primaryTint.copy(alpha = bAlpha * 0.52f)
            )
            else -> listOf(
                Color.White.copy(alpha = (bAlpha * 0.94f).coerceAtMost(0.96f)),
                glowTint.copy(alpha = bAlpha * 0.62f),
                Color.White.copy(alpha = if (isDarkGlass) bAlpha * 0.18f else bAlpha * 0.40f),
                primaryTint.copy(alpha = bAlpha * 0.46f)
            )
        },
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = glowTint.copy(alpha = glowAlpha),
            spotColor = primaryTint.copy(alpha = (glowAlpha * 1.1f).coerceAtMost(0.70f))
        )
        .clip(shape)
        .drawWithCache {
            // Brushes are built once per size/style, not on every draw frame.
            val causticBrush = if (glowAlpha > 0.04f) Brush.radialGradient(
                colors = listOf(glowTint.copy(alpha = glowAlpha * 0.90f), Color.Transparent),
                center = Offset(size.width * 0.25f, size.height * 0.18f),
                radius = size.maxDimension * 0.78f
            ) else null
            val prismBrush = if (glowAlpha > 0.04f && (glassStyle == GlassStyle.PRISM || glassStyle == GlassStyle.LIQUID)) Brush.radialGradient(
                colors = listOf(secondaryTint.copy(alpha = glowAlpha * 0.55f), Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.84f),
                radius = size.maxDimension * 0.65f
            ) else null
            val w = size.width; val h = size.height
            val cx = w * 0.5f; val cy = h * 0.5f
            val span = maxOf(w, h) * 0.68f
            val volumeBrush = Brush.linearGradient(
                colors = listOf(
                    primaryTint.copy(alpha = startTintAlpha),
                    midColor,
                    baseDark.copy(alpha = endBackdropAlpha)
                ),
                start = Offset(cx - dirX * span, cy - dirY * span),
                end = Offset(cx + dirX * span, cy + dirY * span)
            )
            val glintAlpha = when (glassStyle) {
                GlassStyle.CRYSTAL -> 0.28f
                GlassStyle.LIQUID -> 0.25f
                GlassStyle.PRISM -> 0.22f
                GlassStyle.MATTE_DARK -> 0.09f
                else -> 0.15f
            }
            val topGlintBrush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = glintAlpha * 0.90f), Color.Transparent),
                startY = 0f, endY = h * 0.34f
            )
            val diagonalGlintBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = glintAlpha),
                    Color.White.copy(alpha = 0.03f),
                    Color.Transparent
                ),
                start = Offset(0f, 0f), end = Offset(w * 0.76f, h * 0.56f)
            )
            val bottomBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    glowTint.copy(alpha = if (glassStyle == GlassStyle.NEON_EDGE) 0.14f else 0.06f)
                ),
                startY = h * 0.78f, endY = h
            )
            val rimBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (glassStyle == GlassStyle.MATTE_DARK) 0.18f else 0.42f),
                    Color.Transparent
                )
            )
            onDrawBehind {
                if (causticBrush != null) drawCircle(brush = causticBrush)
                if (prismBrush != null) drawCircle(brush = prismBrush)
                drawRect(brush = volumeBrush)
                drawRect(brush = topGlintBrush)
                drawRect(brush = diagonalGlintBrush)
                drawRect(brush = bottomBrush)
                drawLine(
                    brush = rimBrush,
                    start = Offset(w * 0.10f, 1.5f),
                    end = Offset(w * 0.90f, 1.5f),
                    strokeWidth = 1.6f
                )
            }
        }
        .border(width = borderWidth, brush = edgeHighlightBrush, shape = shape)
}

@Composable
fun GlassmorphicBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintPrimary: Color = Color.Unspecified,
    tintGlow: Color = Color.Unspecified,
    glassAlpha: Float = 0.22f,
    borderAlpha: Float = 0.60f,
    borderWidth: Dp = 1.5.dp,
    glowIntensity: Float = 0.65f,
    elevation: Dp = 8.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val activeRoles by ThemeManager.activeRoles.collectAsState()
    val resolvedPrimary = if (tintPrimary.isSpecified) tintPrimary else activeRoles.accent
    val resolvedGlow = if (tintGlow.isSpecified) tintGlow else activeRoles.accentBright
    val scaleAnim by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        label = "glassmorphic_press_scale"
    )

    Box(
        modifier = modifier
            .scale(scaleAnim)
            .glassmorphic(
                cornerRadius = cornerRadius,
                tintPrimary = resolvedPrimary,
                tintGlow = resolvedGlow,
                glassAlpha = glassAlpha,
                borderAlpha = borderAlpha,
                borderWidth = borderWidth,
                glowIntensity = glowIntensity,
                elevation = elevation
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = resolvedGlow),
                        onClick = onClick
                    )
                } else Modifier
            ),
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    customization: WidgetCustomization = WidgetCustomization(),
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = customization.cornerRadiusDp.dp,
    showWallpaperInside: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val activeRoles by ThemeManager.activeRoles.collectAsState()
    val tint = remember(customization.tintIndex, customization.customAccentArgb, customization.paletteId, customization.isDarkGlass, activeRoles) {
        customization.resolveTint(activeRoles.paletteId, customization.isDarkGlass)
    }
    val secTint = remember(customization.secondaryTintIndex, customization.customAccentArgb, customization.paletteId, customization.isDarkGlass, activeRoles) {
        customization.resolveSecondaryTint(activeRoles.paletteId, customization.isDarkGlass)
    }
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val elevation = remember(customization.shadowIntensity) {
        (customization.shadowIntensity * 14f).dp
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleAnim by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        label = "glass_press_scale"
    )

    Box(
        modifier = modifier
            .scale(scaleAnim)
            .glassmorphic(
                cornerRadius = cornerRadius,
                tintPrimary = tint.primaryColor,
                tintSecondary = secTint.primaryColor,
                tintGlow = tint.glowColor,
                glassStyle = customization.glassStyle,
                isDarkGlass = customization.isDarkGlass,
                gradientAngleDeg = customization.gradientAngleDeg,
                glassAlpha = customization.glassAlpha,
                borderAlpha = customization.borderOpacity,
                borderWidth = customization.borderWidthDp.dp,
                glowIntensity = customization.glowIntensity,
                elevation = elevation,
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = tint.glowColor),
                        onClick = onClick
                    )
                } else Modifier
            )
    ) {
        if (showWallpaperInside) {
            val wallpaper = WallpaperPresets.wallpapers.getOrElse(customization.wallpaperIndex) { WallpaperPresets.wallpapers[0] }
            if (wallpaper.resId != null) {
                Image(
                    painter = painterResource(id = wallpaper.resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (wallpaper.gradientColors.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(wallpaper.gradientColors))
                )
            }
        }
        content()
    }
}
