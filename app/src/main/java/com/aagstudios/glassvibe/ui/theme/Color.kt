package com.aagstudios.glassvibe.ui.theme

import androidx.compose.ui.graphics.Color

/** Shared grey scale used for glass surfaces and tokens. */
object CrystalPalette {
    val Ink900 = Color(0xFF050505)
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
    val Paper50 = Color(0xFFFAFAFA)
    val White = Color(0xFFFFFFFF)
}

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

/** Six complete coloured palettes: Violet (default), Midnight Blue, Emerald,
 *  Amber Sand, Rose, Graphite (grey with a violet accent). Each carries the
 *  same nine pixel roles on matching dark and light ladders. */
object ColourPalettes {

    // Violet (default): deep violet ground, violet glass, violet-to-blue accent.
    val VioletDark = ThemePaletteRoles(
        paletteId = "violet", isDark = true,
        background = Color(0xFF0F0820),
        surface = Color(0xFF1A1033),
        surfaceVariant = Color(0xFF26184A),
        surfaceGlow = Color(0xFF342060),
        textPrimary = Color(0xFFF5F0FF),
        textSecondary = Color(0xFFC9B8E8),
        accent = Color(0xFF7B61FF),
        accentBright = Color(0xFFA08BFF),
        outline = Color(0x406B5AA0),
        shadow = Color(0xFF060312)
    )
    val VioletLight = ThemePaletteRoles(
        paletteId = "violet", isDark = false,
        background = Color(0xFFEDE6F9),
        surface = Color(0xFFFBF8FF),
        surfaceVariant = Color(0xFFE2D8F5),
        surfaceGlow = Color(0xFFD4C6EE),
        textPrimary = Color(0xFF1E0F3A),
        textSecondary = Color(0xFF4A3A6B),
        accent = Color(0xFF5B3FB0),
        accentBright = Color(0xFF7B5FCF),
        outline = Color(0x394A2E78),
        shadow = Color(0xFFBCA8DC)
    )

    // Midnight Blue: deep navy ground, blue glass, cyan-blue accent.
    val MidnightBlueDark = ThemePaletteRoles(
        paletteId = "midnight_blue", isDark = true,
        background = Color(0xFF060E1F),
        surface = Color(0xFF0B1A33),
        surfaceVariant = Color(0xFF10284A),
        surfaceGlow = Color(0xFF173A60),
        textPrimary = Color(0xFFF0F6FF),
        textSecondary = Color(0xFFA8C4E8),
        accent = Color(0xFF3B82F6),
        accentBright = Color(0xFF60A5FA),
        outline = Color(0x3D4A8FB8),
        shadow = Color(0xFF020814)
    )
    val MidnightBlueLight = ThemePaletteRoles(
        paletteId = "midnight_blue", isDark = false,
        background = Color(0xFFDCE8F8),
        surface = Color(0xFFF5FAFF),
        surfaceVariant = Color(0xFFC8DCF5),
        surfaceGlow = Color(0xFFA8C8EE),
        textPrimary = Color(0xFF0A2540),
        textSecondary = Color(0xFF33557C),
        accent = Color(0xFF1D4ED8),
        accentBright = Color(0xFF2563EB),
        outline = Color(0x391B4A6E),
        shadow = Color(0xFF9FC4DC)
    )

    // Emerald: deep green ground, green glass, emerald accent.
    val EmeraldDark = ThemePaletteRoles(
        paletteId = "emerald", isDark = true,
        background = Color(0xFF04140E),
        surface = Color(0xFF0A2118),
        surfaceVariant = Color(0xFF103125),
        surfaceGlow = Color(0xFF174532),
        textPrimary = Color(0xFFF0FBF4),
        textSecondary = Color(0xFFA9D3BC),
        accent = Color(0xFF10B981),
        accentBright = Color(0xFF34D399),
        outline = Color(0x3D63B88F),
        shadow = Color(0xFF01100A)
    )
    val EmeraldLight = ThemePaletteRoles(
        paletteId = "emerald", isDark = false,
        background = Color(0xFFDDEEE2),
        surface = Color(0xFFF5FCF7),
        surfaceVariant = Color(0xFFC6E5D0),
        surfaceGlow = Color(0xFFA5D6B5),
        textPrimary = Color(0xFF07301E),
        textSecondary = Color(0xFF33593F),
        accent = Color(0xFF047857),
        accentBright = Color(0xFF059669),
        outline = Color(0x391D4A30),
        shadow = Color(0xFF9FC9AC)
    )

    // Amber Sand: warm sand ground, amber glass, amber accent.
    val AmberSandDark = ThemePaletteRoles(
        paletteId = "amber_sand", isDark = true,
        background = Color(0xFF1A1208),
        surface = Color(0xFF2A1E10),
        surfaceVariant = Color(0xFF3F2E18),
        surfaceGlow = Color(0xFF543D20),
        textPrimary = Color(0xFFFFF6E8),
        textSecondary = Color(0xFFE8C99A),
        accent = Color(0xFFF59E0B),
        accentBright = Color(0xFFFBBF24),
        outline = Color(0x40D8A470),
        shadow = Color(0xFF120A04)
    )
    val AmberSandLight = ThemePaletteRoles(
        paletteId = "amber_sand", isDark = false,
        background = Color(0xFFFBEEDD),
        surface = Color(0xFFFFFBF4),
        surfaceVariant = Color(0xFFF6DEBD),
        surfaceGlow = Color(0xFFF0CDA0),
        textPrimary = Color(0xFF3D2A0F),
        textSecondary = Color(0xFF7A5A2B),
        accent = Color(0xFF92400E),
        accentBright = Color(0xFFB45309),
        outline = Color(0x3D6E3812),
        shadow = Color(0xFFE4BE93)
    )

    // Rose: pink ground, rose glass, rose accent.
    val RoseDark = ThemePaletteRoles(
        paletteId = "rose", isDark = true,
        background = Color(0xFF1A0A14),
        surface = Color(0xFF2A1020),
        surfaceVariant = Color(0xFF3F1830),
        surfaceGlow = Color(0xFF542040),
        textPrimary = Color(0xFFFFF0F5),
        textSecondary = Color(0xFFE8B0C8),
        accent = Color(0xFFEC4899),
        accentBright = Color(0xFFF472B6),
        outline = Color(0x40D870A0),
        shadow = Color(0xFF12060E)
    )
    val RoseLight = ThemePaletteRoles(
        paletteId = "rose", isDark = false,
        background = Color(0xFFFCE7F3),
        surface = Color(0xFFFFF5FA),
        surfaceVariant = Color(0xFFF9D5E8),
        surfaceGlow = Color(0xFFF4B8D8),
        textPrimary = Color(0xFF4A0F2E),
        textSecondary = Color(0xFF7A3355),
        accent = Color(0xFFBE185D),
        accentBright = Color(0xFFDB2777),
        outline = Color(0x3D78305A),
        shadow = Color(0xFFE8B0C8)
    )

    // Graphite: grey ground with a violet accent.
    val GraphiteDark = ThemePaletteRoles(
        paletteId = "graphite", isDark = true,
        background = Color(0xFF0A0A0C),
        surface = Color(0xFF141416),
        surfaceVariant = Color(0xFF1E1E22),
        surfaceGlow = Color(0xFF2A2A2F),
        textPrimary = Color(0xFFFAFAFB),
        textSecondary = Color(0xFFB0B0B8),
        accent = Color(0xFF8B5CF6),
        accentBright = Color(0xFFA78BFA),
        outline = Color(0x28FFFFFF),
        shadow = Color(0xFF000000)
    )
    val GraphiteLight = ThemePaletteRoles(
        paletteId = "graphite", isDark = false,
        background = Color(0xFFEFEFF1),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE4E4E8),
        surfaceGlow = Color(0xFFD8D8DD),
        textPrimary = Color(0xFF1A1A1E),
        textSecondary = Color(0xFF54545C),
        accent = Color(0xFF6D28D9),
        accentBright = Color(0xFF7C3AED),
        outline = Color(0x24111113),
        shadow = Color(0xFF9A9AA0)
    )

    val all: List<Pair<String, Pair<ThemePaletteRoles, ThemePaletteRoles>>> = listOf(
        "violet" to (VioletDark to VioletLight),
        "midnight_blue" to (MidnightBlueDark to MidnightBlueLight),
        "emerald" to (EmeraldDark to EmeraldLight),
        "amber_sand" to (AmberSandDark to AmberSandLight),
        "rose" to (RoseDark to RoseLight),
        "graphite" to (GraphiteDark to GraphiteLight)
    )

    fun forId(paletteId: String, isDark: Boolean): ThemePaletteRoles = when (paletteId) {
        "midnight_blue" -> if (isDark) MidnightBlueDark else MidnightBlueLight
        "emerald" -> if (isDark) EmeraldDark else EmeraldLight
        "amber_sand" -> if (isDark) AmberSandDark else AmberSandLight
        "rose" -> if (isDark) RoseDark else RoseLight
        "graphite" -> if (isDark) GraphiteDark else GraphiteLight
        else -> if (isDark) VioletDark else VioletLight
    }

    fun contrastRatio(a: Color, b: Color): Float {
        fun lum(c: Color): Double {
            fun lin(v: Float): Double {
                val x = v.toDouble()
                return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
        }
        val l1 = lum(a); val l2 = lum(b)
        val hi = maxOf(l1, l2); val lo = minOf(l1, l2)
        return ((hi + 0.05) / (lo + 0.05)).toFloat()
    }
}

enum class AppThemeChoice(val displayName: String, val paletteId: String, val description: String) {
    VIOLET("Violet", "violet", "Deep violet glass with violet-to-blue accents (default)"),
    MIDNIGHT_BLUE("Midnight Blue", "midnight_blue", "Deep navy glass with cyan-blue accents"),
    EMERALD("Emerald", "emerald", "Deep green glass with emerald accents"),
    AMBER_SAND("Amber Sand", "amber_sand", "Warm sand glass with amber accents"),
    ROSE("Rose", "rose", "Soft rose glass with pink accents"),
    GRAPHITE("Graphite", "graphite", "Graphite glass with a violet accent")
}

enum class ThemeModeChoice(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

/** Accent colour palette: 24 colours the user can pick as a global accent. */
object AccentColourPalette {
    val colours: List<Color> = listOf(
        Color(0xFF7B61FF), Color(0xFF5B3FB0), Color(0xFF3B82F6), Color(0xFF1D4ED8),
        Color(0xFF06B6D4), Color(0xFF0891B2), Color(0xFF10B981), Color(0xFF059669),
        Color(0xFF84CC16), Color(0xFF65A30D), Color(0xFFF59E0B), Color(0xFFD97706),
        Color(0xFFEF4444), Color(0xFFDC2626), Color(0xFFEC4899), Color(0xFFDB2777),
        Color(0xFFA855F7), Color(0xFF7E22CE), Color(0xFF14B8A6), Color(0xFF0D9488),
        Color(0xFFF97316), Color(0xFFEA580C), Color(0xFF6366F1), Color(0xFF4F46E5)
    )
    val swatches: List<Color> get() = colours
}
