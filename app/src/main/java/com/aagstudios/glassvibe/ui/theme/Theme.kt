package com.aagstudios.glassvibe.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val DarkColorScheme = darkColorScheme(
    primary = CrystalPalette.Grey200,
    secondary = CrystalPalette.Grey300,
    tertiary = CrystalPalette.Grey400,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    onPrimary = CrystalPalette.Ink900,
    onSecondary = CrystalPalette.Ink900,
    onTertiary = CrystalPalette.White,
    onBackground = CrystalPalette.Paper50,
    onSurface = CrystalPalette.Paper50,
    onSurfaceVariant = CrystalPalette.Grey200,
    surfaceDim = CrystalPalette.Ink800,
    surfaceContainerLowest = CrystalPalette.Ink900,
    surfaceContainerLow = CrystalPalette.Ink700,
    surfaceContainer = CrystalPalette.Ink600,
    surfaceContainerHigh = CrystalPalette.Ink500,
    surfaceContainerHighest = CrystalPalette.Grey450
)

private val LightColorScheme = lightColorScheme(
    primary = CrystalPalette.Grey400,
    secondary = CrystalPalette.Grey350,
    tertiary = CrystalPalette.Grey300,
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    onPrimary = CrystalPalette.White,
    onSecondary = CrystalPalette.White,
    onTertiary = CrystalPalette.Ink900,
    onBackground = CrystalPalette.Ink800,
    onSurface = CrystalPalette.Ink800,
    onSurfaceVariant = CrystalPalette.Grey400,
    surfaceDim = CrystalPalette.Grey200,
    surfaceContainerLowest = CrystalPalette.White,
    surfaceContainerLow = CrystalPalette.Paper50,
    surfaceContainer = CrystalPalette.Grey100,
    surfaceContainerHigh = CrystalPalette.Grey150,
    surfaceContainerHighest = CrystalPalette.Grey200
)

fun buildAppTypography(
    displayFont: FontStyleOption = FontStyleOption.GEOMETRIC,
    bodyFont: FontStyleOption = FontStyleOption.MODERN_SANS
): Typography {
    val displayFamily = displayFont.toComposeFontFamily()
    val bodyFamily = bodyFont.toComposeFontFamily()
    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 42.sp,
            lineHeight = 46.sp,
            letterSpacing = (-1.1).sp
        ),
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 35.sp,
            letterSpacing = (-0.6).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 23.sp,
            lineHeight = 29.sp,
            letterSpacing = (-0.35).sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = 25.sp,
            letterSpacing = (-0.25).sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.1).sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 19.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.5.sp,
            lineHeight = 23.sp,
            letterSpacing = 0.1.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            lineHeight = 19.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 17.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            lineHeight = 15.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.5.sp,
            lineHeight = 14.sp
        )
    )
}

fun schemeForRoles(roles: ThemePaletteRoles): androidx.compose.material3.ColorScheme {
    return if (roles.isDark) darkColorScheme(
        primary = roles.accent,
        onPrimary = if (ColourPalettes.contrastRatio(Color.White, roles.accent) >= ColourPalettes.contrastRatio(Color.Black, roles.accent)) Color.White else Color.Black,
        secondary = roles.accentBright,
        onSecondary = if (ColourPalettes.contrastRatio(Color.White, roles.accentBright) >= ColourPalettes.contrastRatio(Color.Black, roles.accentBright)) Color.White else Color.Black,
        tertiary = roles.accentBright,
        onTertiary = if (ColourPalettes.contrastRatio(Color.White, roles.accentBright) >= ColourPalettes.contrastRatio(Color.Black, roles.accentBright)) Color.White else Color.Black,
        background = roles.background,
        onBackground = roles.textPrimary,
        surface = roles.surface,
        onSurface = roles.textPrimary,
        surfaceVariant = roles.surfaceVariant,
        onSurfaceVariant = roles.textSecondary,
        surfaceTint = roles.surfaceGlow,
        surfaceDim = roles.background,
        surfaceBright = roles.surface,
        surfaceContainerLowest = roles.background,
        surfaceContainerLow = roles.surface,
        surfaceContainer = roles.surfaceVariant,
        surfaceContainerHigh = roles.surfaceGlow,
        surfaceContainerHighest = roles.surfaceGlow,
        outline = roles.outline,
        outlineVariant = roles.outline,
        error = Color(0xFFD77A7A),
        onError = Color(0xFF2B0B0B)
    ) else lightColorScheme(
        primary = roles.accent,
        onPrimary = Color.White,
        secondary = roles.accentBright,
        onSecondary = Color.White,
        tertiary = roles.accentBright,
        onTertiary = Color.White,
        background = roles.background,
        onBackground = roles.textPrimary,
        surface = roles.surface,
        onSurface = roles.textPrimary,
        surfaceVariant = roles.surfaceVariant,
        onSurfaceVariant = roles.textSecondary,
        surfaceTint = roles.surfaceGlow,
        surfaceDim = roles.background,
        surfaceBright = roles.surface,
        surfaceContainerLowest = roles.surface,
        surfaceContainerLow = roles.surface,
        surfaceContainer = roles.surfaceVariant,
        surfaceContainerHigh = roles.surfaceVariant,
        surfaceContainerHighest = roles.surfaceGlow,
        outline = roles.outline,
        outlineVariant = roles.outline,
        error = Color(0xFFB3261E),
        onError = Color.White
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    primaryAccent: Color? = null,
    secondaryAccent: Color? = null,
    displayFont: FontStyleOption = FontStyleOption.GEOMETRIC,
    bodyFont: FontStyleOption = FontStyleOption.MODERN_SANS,
    paletteRoles: ThemePaletteRoles? = null,
    content: @Composable () -> Unit,
) {
    val baseScheme = paletteRoles?.let { schemeForRoles(it) } ?: when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            // Palettes only: system dynamic colour is deliberately not used,
            // so no colour from the phone wallpaper can enter the app.
            if (darkTheme) DarkColorScheme else LightColorScheme
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val colorScheme = if (primaryAccent != null || secondaryAccent != null) {
        baseScheme.copy(
            primary = primaryAccent ?: baseScheme.primary,
            secondary = secondaryAccent ?: baseScheme.secondary
        )
    } else {
        baseScheme
    }

    val typography = remember(displayFont, bodyFont) {
        buildAppTypography(displayFont, bodyFont)
    }

    MaterialTheme(colorScheme = colorScheme, typography = typography, content = content)
}
