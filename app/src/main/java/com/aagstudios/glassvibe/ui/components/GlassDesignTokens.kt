package com.aagstudios.glassvibe.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.material3.CircularProgressIndicator
import com.aagstudios.glassvibe.ui.screens.rememberGlassUiPalette
import com.aagstudios.glassvibe.ui.theme.CrystalPalette
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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

    // Crystal Glass monochrome steps (single source: CrystalPalette).
    val ObsidianBase = CrystalPalette.Ink900
    val ObsidianElevated = CrystalPalette.Ink700
    val ObsidianTile = CrystalPalette.Ink600

    val AlabasterBase = CrystalPalette.Grey100
    val AlabasterElevated = CrystalPalette.White
    val AlabasterTile = CrystalPalette.Grey150

    // One blur helper, used by the backdrop layer only (see crystalGlassSurface).
    // Kept small so the frost never costs frame time.
    val GlassBlur = 18.dp
    val SheetBlur = 24.dp

    // Calm motion tokens: one press feel and one screen change feel, everywhere.
    val PressScale = 0.982f
    val MotionMs = 220
    val MotionMsLong = 340
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

fun Modifier.appleGlassSurface(
    cornerRadius: Dp = GlassTokens.RadiusCard,
    isDark: Boolean,
    accentTint: Color = Color.Transparent,
    surfaceAlpha: Float = if (isDark) 0.78f else 0.88f,
    borderAlpha: Float = if (isDark) 0.24f else 0.82f,
    elevation: Dp = 8.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    roles: com.aagstudios.glassvibe.ui.theme.ThemePaletteRoles? = null
): Modifier {
    val topBase = if (isDark) {
        (roles?.surfaceGlow ?: CrystalPalette.Ink500).copy(alpha = surfaceAlpha)
    } else {
        (roles?.surface ?: CrystalPalette.White).copy(alpha = surfaceAlpha.coerceAtLeast(0.86f))
    }
    val midBase = if (isDark) {
        (roles?.surfaceVariant ?: CrystalPalette.Ink600).copy(alpha = (surfaceAlpha + 0.06f).coerceAtMost(0.94f))
    } else {
        (roles?.surface ?: CrystalPalette.Paper50).copy(alpha = surfaceAlpha)
    }
    val bottomBase = if (isDark) {
        (roles?.surface ?: CrystalPalette.Ink800).copy(alpha = (surfaceAlpha + 0.14f).coerceAtMost(0.96f))
    } else {
        (roles?.surfaceVariant ?: CrystalPalette.Grey150).copy(alpha = surfaceAlpha)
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
        CrystalPalette.Ink800.copy(alpha = 0.08f)
    }
    val specularBottom = if (accentTint != Color.Transparent) {
        accentTint.copy(alpha = if (isDark) 0.24f else 0.26f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        CrystalPalette.Ink800.copy(alpha = 0.13f)
    }

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = if (accentTint != Color.Transparent) accentTint.copy(alpha = 0.18f) else Color.Black.copy(alpha = if (isDark) 0.34f else 0.12f),
            spotColor = if (accentTint != Color.Transparent) accentTint.copy(alpha = 0.22f) else Color.Black.copy(alpha = if (isDark) 0.38f else 0.14f)
        )
        .clip(shape)
        .drawWithCache {
            // Cached brushes: built once per size/colours instead of allocating
            // 4-5 new gradients on every draw of every glass card.
            val fillBrush = Brush.verticalGradient(listOf(topBase, midBase, bottomBase))
            val radialBrush = if (accentTint != Color.Transparent) {
                Brush.radialGradient(
                    colors = listOf(
                        accentTint.copy(alpha = if (isDark) 0.16f else 0.10f),
                        accentTint.copy(alpha = if (isDark) 0.04f else 0.02f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.05f),
                    radius = size.maxDimension * 0.85f
                )
            } else null
            val sheenBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.11f else 0.56f),
                    Color.White.copy(alpha = if (isDark) 0.03f else 0.16f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.38f
            )
            val bounceBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    (if (accentTint != Color.Transparent) accentTint else Color.White)
                        .copy(alpha = if (isDark) 0.04f else 0.07f)
                ),
                startY = size.height * 0.72f,
                endY = size.height
            )
            val lipBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (isDark) 0.26f else 0.88f),
                    Color.Transparent
                )
            )
            onDrawBehind {
                drawRect(brush = fillBrush)
                if (radialBrush != null) drawCircle(brush = radialBrush)
                drawRect(brush = sheenBrush)
                drawRect(brush = bounceBrush)
                drawLine(
                    brush = lipBrush,
                    start = Offset(size.width * 0.08f, 1.2f),
                    end = Offset(size.width * 0.92f, 1.2f),
                    strokeWidth = 1.6f
                )
            }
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

/**
 * The one shared Crystal Glass surface.
 *
 * A real blurred backdrop layer (API 31+) under a frosted panel with a thin
 * light edge, a top highlight lip and a soft depth shadow. On API 24-30 the
 * same frosted layers draw without the blur, so the look holds on old phones
 * at no frame cost. This is the ONLY blur in the app; every screen, overlay,
 * game shell and widget card draws through it or through appleGlassSurface.
 */
@Composable
fun crystalGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = GlassTokens.RadiusCard,
    isDark: Boolean,
    elevation: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val activeRoles by ThemeManager.activeRoles.collectAsStateWithLifecycle()
    val blurTint = if (isDark) {
        activeRoles.accent.copy(alpha = 0.10f)
    } else {
        CrystalPalette.White.copy(alpha = 0.10f)
    }
    Box(modifier = modifier) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(cornerRadius))
                    .blur(GlassTokens.GlassBlur)
                    .background(blurTint)
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .appleGlassSurface(
                    cornerRadius = cornerRadius,
                    isDark = isDark,
                    elevation = elevation,
                    roles = activeRoles
                )
        )
        Box(modifier = Modifier.fillMaxSize(), content = content)
    }
}

/** Premium loading state: a calm grey spinner on a crystal panel. */
@Composable
fun CrystalLoadingState(
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = rememberGlassUiPalette()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 180.dp)
            .padding(GlassTokens.Space2Xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = palette.textSecondary,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.size(GlassTokens.SpaceMd))
        Text(
            text = label,
            color = palette.textSecondary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

/**
 * Designed empty state: a soft crystal disc, an icon, title, one line of
 * guidance and an optional action. Replaces every bare nothing-here text.
 */
@Composable
fun CrystalEmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = rememberGlassUiPalette()
    // Fixed alpha, not an infinite loop: an empty state must not keep the
    // screen redrawing forever (it blocked idle waits and wasted frames).
    val pulse = 0.85f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = GlassTokens.SpaceXl, vertical = GlassTokens.SpaceXl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(
                    if (palette.isDark) CrystalPalette.Grey450.copy(alpha = 0.35f * pulse)
                    else CrystalPalette.Grey200.copy(alpha = 0.55f * pulse)
                )
                .border(
                    GlassTokens.Hairline,
                    if (palette.isDark) Color.White.copy(alpha = 0.18f) else CrystalPalette.Ink800.copy(alpha = 0.10f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.size(GlassTokens.SpaceLg))
        Text(
            text = title,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            letterSpacing = (-0.2).sp
        )
        Spacer(modifier = Modifier.size(GlassTokens.SpaceXs))
        Text(
            text = subtitle,
            color = palette.textSecondary,
            fontSize = 13.sp,
            maxLines = 3
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.size(GlassTokens.SpaceLg))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                    .background(
                        if (palette.isDark) CrystalPalette.Grey250.copy(alpha = 0.22f)
                        else CrystalPalette.Ink800.copy(alpha = 0.08f)
                    )
                    .border(
                        GlassTokens.Hairline,
                        if (palette.isDark) Color.White.copy(alpha = 0.22f) else CrystalPalette.Ink800.copy(alpha = 0.12f),
                        RoundedCornerShape(GlassTokens.RadiusPill)
                    )
                    .padding(horizontal = GlassTokens.SpaceLg, vertical = GlassTokens.SpaceSm)
                    .clickable(onClick = onAction),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp
                )
            }
        }
    }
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
                        listOf(Color(0xFF262626).copy(alpha = 0.92f), CrystalPalette.Ink700.copy(alpha = 0.94f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.98f), CrystalPalette.Grey100.copy(alpha = 0.94f))
                    }
                )
            )
            .border(
                width = GlassTokens.ThinStroke,
                brush = Brush.verticalGradient(
                    listOf(
                        if (palette.isDark) Color.White.copy(alpha = 0.26f) else Color.White,
                        if (palette.isDark) accent.copy(alpha = 0.24f) else CrystalPalette.Ink800.copy(alpha = 0.12f)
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
        CrystalPalette.Ink700.copy(alpha = 0.88f)
    } else {
        CrystalPalette.Grey150.copy(alpha = 0.90f)
    }
    val trackBorder = if (palette.isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color(0xFF171717).copy(alpha = 0.10f)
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
