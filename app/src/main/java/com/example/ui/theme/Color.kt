package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Crystal Glass palettes: one shared grey scale plus four full colour
 * palettes (Ocean, Sunset, Forest, Violet). All five carry the same nine
 * pixel roles on a matching dark and light ladder, so every screen, game
 * and widget draws the same way in every theme and colour reaches them
 * by value, not by accent slapped on grey.
 */
object CrystalPalette {
    val Ink900 = Color(0xFF050505)   // deepest base (dark mode ground)
    val Ink800 = Color(0xFF0B0B0B)
    val Ink700 = Color(0xFF141414)
    val Ink600 = Color(0xFF1E1E1E)
    val Ink500 = Color(0xFF2A2A2A)
    val Grey450 = Color(0xFF3D3D3D)
    val Grey400 = Color(0xFF535353)
    val Grey350 = Color(0xFF6E6E6E)
    val Grey300 = Color(0xFF8E8E8E)
    val Grey250 = Color(0xFFACACAC)
    val Grey200 = Color(0xFFC8C8C8)
    val Grey150 = Color(0xFFDEDEDE)
    val Grey100 = Color(0xFFEFEFEF)
    val Paper50 = Color(0xFFFAFAFA)  // light mode elevated surface
    val White = Color(0xFFFFFFFF)
}

// Legacy names kept so every call site keeps working; they now point at
// the Monochrome palette's primary-accent role (grey steps preserved).
val CyberCyan = CrystalPalette.Grey250
val NeonSky = CrystalPalette.Grey300
val DeepSky = CrystalPalette.Grey400
val CyberIndigo = CrystalPalette.Grey350
val AmethystViolet = CrystalPalette.Grey400
val EmeraldMint = CrystalPalette.Grey350
val CoralSunset = CrystalPalette.Grey300
val AmberGlow = CrystalPalette.Grey250

val DarkBackground = CrystalPalette.Ink900
val DarkSurface = CrystalPalette.Ink800
val DarkSurfaceVariant = CrystalPalette.Ink600
val DarkOutline = Color(0x28FFFFFF)
val DarkOutlineVariant = Color(0x14FFFFFF)

val LightBackground = CrystalPalette.Grey100
val LightSurface = CrystalPalette.White
val LightSurfaceVariant = CrystalPalette.Grey150
val LightOutline = Color(0x24111113)
val LightOutlineVariant = Color(0x14111113)

val Purple80 = NeonSky
val PurpleGrey80 = CrystalPalette.Grey250
val Pink80 = CyberCyan

val Purple40 = DeepSky
val PurpleGrey40 = CrystalPalette.Grey400
val Pink40 = DeepSky

/** Pixel roles every palette carries, in both dark and light ladders. */
data class ThemePaletteRoles(
    val paletteId: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentBright: Color,
    val outline: Color,
    val shadow: Color
)

/** Monochrome support values for the legacy names above. */
object MonoPaletteRoles {
    val Dark = ThemePaletteRoles(
        paletteId = "monochrome", isDark = true,
        background = CrystalPalette.Ink900,
        surface = CrystalPalette.Ink800,
        surfaceVariant = CrystalPalette.Ink600,
        surfaceGlow = CrystalPalette.Ink500,
        textPrimary = Color(0xFFFAFAFB),
        textSecondary = CrystalPalette.Grey300,
        accent = CrystalPalette.Grey250,
        accentBright = CrystalPalette.Grey200,
        outline = Color(0x28FFFFFF),
        shadow = Color.Black
    )
    val Light = ThemePaletteRoles(
        paletteId = "monochrome", isDark = false,
        background = CrystalPalette.Grey100,
        surface = CrystalPalette.White,
        surfaceVariant = CrystalPalette.Grey150,
        surfaceGlow = CrystalPalette.Grey200,
        textPrimary = CrystalPalette.Ink800,
        textSecondary = Color(0xFF545454),
        accent = CrystalPalette.Grey400,
        accentBright = CrystalPalette.Grey350,
        outline = Color(0x24111113),
        shadow = Color.Black
    )
}

/** The four colour palettes, dark and light ladders per palette. */
object ColourPalettes {
    val monochromeDark = MonoPaletteRoles.Dark
    val monochromeLight = MonoPaletteRoles.Light

    val OceanDark = ThemePaletteRoles(
        paletteId = "ocean", isDark = true,
        background = Color(0xFF04121E),
        surface = Color(0xFF071E33),
        surfaceVariant = Color(0xFF0C2E4A),
        surfaceGlow = Color(0xFF123A5C),
        textPrimary = Color(0xFFF2FAFF),
        textSecondary = Color(0xFFA8C8E4),
        accent = Color(0xFF3FA9D8),
        accentBright = Color(0xFF7ED1F7),
        outline = Color(0x3D8FB8D8),
        shadow = Color(0xFF010810)
    )
    val OceanLight = ThemePaletteRoles(
        paletteId = "ocean", isDark = false,
        background = Color(0xFFDFF0FA),
        surface = Color(0xFFF6FCFF),
        surfaceVariant = Color(0xFFCBE6F8),
        surfaceGlow = Color(0xFFAED9F2),
        textPrimary = Color(0xFF07253E),
        textSecondary = Color(0xFF33597C),
        accent = Color(0xFF14618F),
        accentBright = Color(0xFF1E88C2),
        outline = Color(0x391B4A6E),
        shadow = Color(0xFF9FC4DC)
    )

    val SunsetDark = ThemePaletteRoles(
        paletteId = "sunset", isDark = true,
        background = Color(0xFF1B0F0C),
        surface = Color(0xFF2C1A13),
        surfaceVariant = Color(0xFF3F251A),
        surfaceGlow = Color(0xFF542F20),
        textPrimary = Color(0xFFFFF6EE),
        textSecondary = Color(0xFFE8BFA5),
        accent = Color(0xFFE8975A),
        accentBright = Color(0xFFF4B97C),
        outline = Color(0x40D8A470),
        shadow = Color(0xFF120806)
    )
    val SunsetLight = ThemePaletteRoles(
        paletteId = "sunset", isDark = false,
        background = Color(0xFFFBEEDD),
        surface = Color(0xFFFFFBF4),
        surfaceVariant = Color(0xFFF6DEBD),
        surfaceGlow = Color(0xFFF0CDA0),
        textPrimary = Color(0xFF3D1C0F),
        textSecondary = Color(0xFF7A4A2B),
        accent = Color(0xFF9E5518),
        accentBright = Color(0xFFC2712A),
        outline = Color(0x3D6E3812),
        shadow = Color(0xFFE4BE93)
    )

    val ForestDark = ThemePaletteRoles(
        paletteId = "forest", isDark = true,
        background = Color(0xFF05140E),
        surface = Color(0xFF0A2118),
        surfaceVariant = Color(0xFF103125),
        surfaceGlow = Color(0xFF174532),
        textPrimary = Color(0xFFF0FBF4),
        textSecondary = Color(0xFFA9D3BC),
        accent = Color(0xFF3FA97C),
        accentBright = Color(0xFF7BD3A1),
        outline = Color(0x3D63B88F),
        shadow = Color(0xFF01100A)
    )
    val ForestLight = ThemePaletteRoles(
        paletteId = "forest", isDark = false,
        background = Color(0xFFDDEEE2),
        surface = Color(0xFFF5FCF7),
        surfaceVariant = Color(0xFFC6E5D0),
        surfaceGlow = Color(0xFFA5D6B5),
        textPrimary = Color(0xFF07301E),
        textSecondary = Color(0xFF33593F),
        accent = Color(0xFF14764C),
        accentBright = Color(0xFF1E9960),
        outline = Color(0x391D4A30),
        shadow = Color(0xFF9FC9AC)
    )

    val VioletDark = ThemePaletteRoles(
        paletteId = "violet", isDark = true,
        background = Color(0xFF120B24),
        surface = Color(0xFF1D1438),
        surfaceVariant = Color(0xFF2B1E52),
        surfaceGlow = Color(0xFF3A2A6B),
        textPrimary = Color(0xFFFAF5FF),
        textSecondary = Color(0xFFC4B3E8),
        accent = Color(0xFFA06FE0),
        accentBright = Color(0xFFC39BFA),
        outline = Color(0x405B4A9E),
        shadow = Color(0xFF0A0618)
    )
    val VioletLight = ThemePaletteRoles(
        paletteId = "violet", isDark = false,
        background = Color(0xFFE9E2FA),
        surface = Color(0xFFFBF8FF),
        surfaceVariant = Color(0xFFDDD0F5),
        surfaceGlow = Color(0xFFC9B4ED),
        textPrimary = Color(0xFF251144),
        textSecondary = Color(0xFF4E3A75),
        accent = Color(0xFF653AAB),
        accentBright = Color(0xFF8555CF),
        outline = Color(0x394A2E78),
        shadow = Color(0xFFBCA8DC)
    )

    val all: List<Pair<String, Pair<ThemePaletteRoles, ThemePaletteRoles>>> = listOf(
        "monochrome" to (monochromeDark to monochromeLight),
        "ocean" to (OceanDark to OceanLight),
        "sunset" to (SunsetDark to SunsetLight),
        "forest" to (ForestDark to ForestLight),
        "violet" to (VioletDark to VioletLight)
    )

    fun forId(paletteId: String, isDark: Boolean): ThemePaletteRoles = when (paletteId) {
        "ocean" -> if (isDark) OceanDark else OceanLight
        "sunset" -> if (isDark) SunsetDark else SunsetLight
        "forest" -> if (isDark) ForestDark else ForestLight
        "violet" -> if (isDark) VioletDark else VioletLight
        else -> if (isDark) monochromeDark else monochromeLight
    }

    /** WCAG contrast ratio between two colours, 1.0 to 21.0. */
    fun contrastRatio(a: Color, b: Color): Float {
        fun lum(c: Color): Double {
            fun lin(v: Float): Double {
                val x = v.toDouble()
                return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
        }
        val l1 = lum(a)
        val l2 = lum(b)
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return ((hi + 0.05) / (lo + 0.05)).toFloat()
    }
}

/** The five user themes. Monochrome is first and stays the default. */
enum class AppThemeChoice(val displayName: String, val paletteId: String, val description: String) {
    MONOCHROME("Monochrome", "monochrome", "Crystal grey glass, the classic look"),
    OCEAN("Ocean", "ocean", "Deep blue and teal harbour glass"),
    SUNSET("Sunset", "sunset", "Warm amber and rose dusk glass"),
    FOREST("Forest", "forest", "Green and emerald woodland glass"),
    VIOLET("Violet", "violet", "Purple and magenta twilight glass")
}

/** How the light and dark ladder is chosen. */
enum class ThemeModeChoice(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}
