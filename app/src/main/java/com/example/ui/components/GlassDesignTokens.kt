package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.rememberGlassUiPalette

/**
 * Unified Apple-inspired × Liquid Glass design tokens.
 * Ensures coherent spatial hierarchy, frosted surface refraction,
 * restrained hairline strokes, and jitter-free tabular numerals across
 * the entire GlassVibe ecosystem.
 */
object GlassTokens {
    val RadiusHero = 28.dp
    val RadiusShell = 24.dp
    val RadiusCard = 20.dp
    val RadiusTile = 16.dp
    val RadiusControl = 14.dp
    val RadiusPill = 999.dp

    val SpaceXs = 4.dp
    val SpaceSm = 8.dp
    val SpaceMd = 12.dp
    val SpaceLg = 16.dp
    val SpaceXl = 24.dp
    val Space2Xl = 32.dp

    val Hairline = 0.85.dp
    val ThinStroke = 1.dp

    val ObsidianBase = Color(0xFF04070D)
    val ObsidianElevated = Color(0xFF0D1422)
    val ObsidianTile = Color(0xFF151F31)

    val AlabasterBase = Color(0xFFF0F4FA)
    val AlabasterElevated = Color(0xFFFFFFFF)
    val AlabasterTile = Color(0xFFE4ECF7)
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

fun Modifier.appleGlassSurface(
    cornerRadius: Dp = GlassTokens.RadiusCard,
    isDark: Boolean,
    accentTint: Color = Color.Transparent,
    surfaceAlpha: Float = if (isDark) 0.78f else 0.88f,
    borderAlpha: Float = if (isDark) 0.24f else 0.82f,
    elevation: Dp = 8.dp,
    shape: Shape = RoundedCornerShape(cornerRadius)
): Modifier {
    val topBase = if (isDark) {
        Color(0xFF161F31).copy(alpha = surfaceAlpha)
    } else {
        Color.White.copy(alpha = surfaceAlpha.coerceAtLeast(0.86f))
    }
    val midBase = if (isDark) {
        Color(0xFF0E1523).copy(alpha = (surfaceAlpha + 0.06f).coerceAtMost(0.94f))
    } else {
        Color(0xFFF7FAFF).copy(alpha = surfaceAlpha)
    }
    val bottomBase = if (isDark) {
        Color(0xFF080C16).copy(alpha = (surfaceAlpha + 0.14f).coerceAtMost(0.96f))
    } else {
        Color(0xFFEAEEF6).copy(alpha = surfaceAlpha)
    }

    val specularTop = if (isDark) {
        Color.White.copy(alpha = borderAlpha)
    } else {
        Color.White.copy(alpha = 0.96f)
    }
    val specularMid = if (accentTint != Color.Transparent) {
        accentTint.copy(alpha = if (isDark) 0.16f else 0.18f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.08f)
    }
    val specularBottom = if (accentTint != Color.Transparent) {
        accentTint.copy(alpha = if (isDark) 0.24f else 0.26f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.13f)
    }

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = if (accentTint != Color.Transparent) accentTint.copy(alpha = 0.18f) else Color.Black.copy(alpha = if (isDark) 0.34f else 0.12f),
            spotColor = if (accentTint != Color.Transparent) accentTint.copy(alpha = 0.22f) else Color.Black.copy(alpha = if (isDark) 0.38f else 0.14f)
        )
        .clip(shape)
        .drawBehind {
            // Multi-stop optical glass depth fill
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topBase, midBase, bottomBase)
                )
            )
            // Soft ambient radial tint bloom near top-left edge
            if (accentTint != Color.Transparent) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentTint.copy(alpha = if (isDark) 0.16f else 0.10f),
                            accentTint.copy(alpha = if (isDark) 0.04f else 0.02f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.05f),
                        radius = size.maxDimension * 0.85f
                    )
                )
            }
            // Delicate upper optical meniscus sheen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.11f else 0.56f),
                        Color.White.copy(alpha = if (isDark) 0.03f else 0.16f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.38f
                )
            )
            // Subtle bottom inner refraction bounce
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        (if (accentTint != Color.Transparent) accentTint else Color.White)
                            .copy(alpha = if (isDark) 0.04f else 0.07f)
                    ),
                    startY = size.height * 0.72f,
                    endY = size.height
                )
            )
            // Razor-thin inner top lip specular line
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.26f else 0.88f),
                        Color.Transparent
                    )
                ),
                start = Offset(size.width * 0.08f, 1.2f),
                end = Offset(size.width * 0.92f, 1.2f),
                strokeWidth = 1.6f
            )
        }
        .border(
            width = GlassTokens.ThinStroke,
            brush = Brush.linearGradient(
                colors = listOf(specularTop, specularMid, specularBottom),
                start = Offset(0f, 0f),
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            ),
            shape = shape
        )
}

@Composable
fun AppleGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = GlassTokens.RadiusCard,
    accentTint: Color = Color.Transparent,
    elevation: Dp = 8.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = rememberGlassUiPalette()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.982f else 1f,
        label = "apple_glass_card_scale"
    )
    val rippleColor = if (accentTint != Color.Transparent) accentTint else palette.primaryAccent

    Box(
        modifier = modifier
            .scale(scale)
            .appleGlassSurface(
                cornerRadius = cornerRadius,
                isDark = palette.isDark,
                accentTint = accentTint,
                elevation = elevation
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = rippleColor),
                        onClick = onClick
                    )
                } else Modifier
            ),
        content = content
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp
) {
    val palette = rememberGlassUiPalette()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.93f else 1f, label = "glass_icon_btn_scale")

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .size(size)
            .scale(scale)
            .shadow(
                elevation = 4.dp,
                shape = CircleShape,
                ambientColor = accent.copy(alpha = 0.14f),
                spotColor = accent.copy(alpha = 0.16f)
            )
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    if (palette.isDark) {
                        listOf(Color(0xFF1D273B).copy(alpha = 0.92f), Color(0xFF0E1422).copy(alpha = 0.94f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.98f), Color(0xFFEAF0F8).copy(alpha = 0.94f))
                    }
                )
            )
            .border(
                width = GlassTokens.ThinStroke,
                brush = Brush.verticalGradient(
                    listOf(
                        if (palette.isDark) Color.White.copy(alpha = 0.26f) else Color.White,
                        if (palette.isDark) accent.copy(alpha = 0.24f) else Color(0xFF0F172A).copy(alpha = 0.12f)
                    )
                ),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = accent),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
fun GlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = rememberGlassUiPalette()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                letterSpacing = (-0.25).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                palette.primaryAccent.copy(alpha = if (palette.isDark) 0.18f else 0.14f),
                                palette.primaryAccent.copy(alpha = if (palette.isDark) 0.10f else 0.08f)
                            )
                        )
                    )
                    .border(
                        GlassTokens.Hairline,
                        palette.primaryAccent.copy(alpha = 0.34f),
                        RoundedCornerShape(GlassTokens.RadiusPill)
                    )
                    .clickable(onClick = onAction)
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    color = palette.primaryAccent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
    testTagPrefix: String? = null
) {
    val palette = rememberGlassUiPalette()
    val trackBg = if (palette.isDark) {
        Color(0xFF0A101C).copy(alpha = 0.88f)
    } else {
        Color(0xFFE0E7F1).copy(alpha = 0.90f)
    }
    val trackBorder = if (palette.isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.10f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
            .background(trackBg)
            .border(GlassTokens.Hairline, trackBorder, RoundedCornerShape(GlassTokens.RadiusPill))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) {
                    if (palette.isDark) accent.copy(alpha = 0.26f) else Color.White
                } else Color.Transparent,
                label = "seg_bg_$index"
            )
            val border by animateColorAsState(
                targetValue = if (selected) {
                    if (palette.isDark) accent.copy(alpha = 0.62f) else accent.copy(alpha = 0.38f)
                } else Color.Transparent,
                label = "seg_border_$index"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) {
                    if (palette.isDark) Color.White else accent
                } else palette.textSecondary,
                label = "seg_text_$index"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                    .background(bg)
                    .border(GlassTokens.ThinStroke, border, RoundedCornerShape(GlassTokens.RadiusPill))
                    .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_$index") else Modifier)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = textColor,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlassActionChip(
    label: String,
    icon: ImageVector? = null,
    accent: Color,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberGlassUiPalette()
    val bg = if (selected) {
        accent.copy(alpha = if (palette.isDark) 0.24f else 0.16f)
    } else {
        palette.chipSurface
    }
    val stroke = if (selected) {
        accent.copy(alpha = 0.64f)
    } else {
        palette.cardBorder
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 38.dp)
            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
            .background(bg)
            .border(GlassTokens.ThinStroke, stroke, RoundedCornerShape(GlassTokens.RadiusPill))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else accent.copy(alpha = 0.90f),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = if (selected && palette.isDark) Color.White else palette.textPrimary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
