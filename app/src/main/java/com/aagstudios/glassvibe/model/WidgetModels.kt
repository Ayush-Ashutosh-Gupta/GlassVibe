package com.aagstudios.glassvibe.model

import androidx.compose.ui.graphics.Color
import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.ui.theme.FontStyleOption
import com.aagstudios.glassvibe.ui.theme.ColourPalettes
import com.aagstudios.glassvibe.ui.theme.ThemeManager

enum class WidgetCategory(
    val title: String,
    val shortTitle: String,
    val description: String
) {
    CLOCKS("Clock & Time", "Clocks", "Minimal digital, typography, analog, liquid, world, flip, neon & editorial"),
    WEATHER("Weather", "Weather", "Minimal, dashboard, hourly/weekly forecast, sunrise/sunset, UV & AQI"),
    BATTERY("Battery & Power", "Battery", "Liquid fuel cell, circular core, minimal, health, charging & stats"),
    SYSTEM("System & Network", "System", "RAM, storage, CPU, network, Wi-Fi, mobile data, device & dashboard"),
    CALENDAR("Calendar & Tasks", "Productivity", "Monthly grid, agenda, planner, reminders, to-do, notes, habits & timers"),
    MUSIC("Music & Media", "Music", "Now playing, album art, playback controls, minimal, large card & playlists"),
    LIQUID("Liquid Physics", "Liquid", "Sensor-driven fluid vessels, beakers, lava glass, hydro & gravity toys"),
    LIFESTYLE("Lifestyle & Personal", "Lifestyle", "Photo frame, quotes, fitness, steps, water, shortcuts & personal cards"),
    DECORATIVE("Decorative Glass", "Decorative", "Aurora glass, crystal clock, gradient type, abstract art & ambient cards"),
    GAMES("Game Launchers", "Games", "Pin playable mini-games & Aqua Arcade challenges straight to your home screen")
}

enum class WidgetSizeType(
    val label: String,
    val gridSpan: Int,
    val targetCols: Int,
    val targetRows: Int,
    val aspectRatio: Float
) {
    SMALL_2x2("2×2", 1, 2, 2, 1.02f),
    MEDIUM_4x2("4×2", 2, 4, 2, 2.05f),
    LARGE_4x4("4×4", 2, 4, 4, 1.05f),
    WIDE_4x1("4×1", 2, 4, 1, 3.4f),
    PILL_2x1("2×1", 1, 2, 1, 1.95f)
}

enum class GlassStyle(val label: String) {
    FROSTED("Frosted"),
    CRYSTAL("Crystal"),
    LIQUID("Liquid"),
    NEON_EDGE("Neon Edge"),
    MATTE_DARK("Matte Dark"),
    PRISM("Prism")
}

enum class IconStyleOption(val label: String) {
    FILLED("Filled"),
    OUTLINED("Outlined"),
    DUOTONE("Duotone"),
    MINIMAL("Minimal")
}

enum class ContentAlignmentOption(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right")
}

enum class FluidViscosity(
    val label: String,
    val omega0: Float,
    val zeta: Float,
    val waveDamping: Float,
    val waveSpeedScale: Float
) {
    WATER("Water", 7.8f, 0.24f, 0.96f, 1.0f),
    MERCURY("Mercury", 10.5f, 0.34f, 0.94f, 1.25f),
    NEON_GEL("Neon Gel", 6.2f, 0.45f, 0.92f, 0.80f),
    HONEY("Amber Oil", 4.8f, 0.62f, 0.88f, 0.55f)
}

data class WallpaperItem(
    val id: String,
    val name: String,
    val resId: Int?,
    val gradientColors: List<Color> = emptyList()
)

object WallpaperPresets {
    val wallpapers = listOf(
        WallpaperItem("cosmic_aurora", "Violet Aurora", R.drawable.bg_cosmic_aurora, listOf(Color(0xFF0B0718), Color(0xFF1A1033), Color(0xFF33225F))),
        WallpaperItem("cyber_sunset", "Amber Dusk", R.drawable.bg_cyber_sunset, listOf(Color(0xFF1A1208), Color(0xFF3F2E18), Color(0xFF2A1E10))),
        WallpaperItem("liquid_prism", "Ocean Prism", R.drawable.bg_liquid_prism, listOf(Color(0xFF05101F), Color(0xFF10284A), Color(0xFF0B1A33))),
        WallpaperItem("obsidian_deep", "Deep Ocean", null, listOf(Color(0xFF030A16), Color(0xFF0B1A33), Color(0xFF020814))),
        WallpaperItem("emerald_abyss", "Emerald Abyss", null, listOf(Color(0xFF04140E), Color(0xFF174532), Color(0xFF01100A))),
        WallpaperItem("royal_iris", "Rose Iris", null, listOf(Color(0xFF1A0A14), Color(0xFF542040), Color(0xFF12060E)))
    )
}

data class GlassTint(
    val name: String,
    val primaryColor: Color,
    val glowColor: Color,
    val liquidColor: Color,
    val liquidSecondaryColor: Color
)

object GlassTintPalettes {
    val tints = listOf(
        GlassTint("Lilac Mist", Color(0xFFB9A6FF), Color(0xFF8B6BFF), Color(0xFF6B4FD6), Color(0xFF8B6BFF)),
        GlassTint("Sea Foam", Color(0xFF9FE0CE), Color(0xFF14B8A6), Color(0xFF0E9488), Color(0xFF14B8A6)),
        GlassTint("Glacier Blue", Color(0xFFA8C2F5), Color(0xFF4C8DF6), Color(0xFF2F6FD6), Color(0xFF4C8DF6)),
        GlassTint("Dawn Coral", Color(0xFFF3B2C8), Color(0xFFEC4899), Color(0xFFC93A80), Color(0xFFEC4899)),
        GlassTint("Warm Brass", Color(0xFFE8C89A), Color(0xFFF0A31B), Color(0xFFC4840F), Color(0xFFF0A31B)),
        GlassTint("Jade Leaf", Color(0xFF9ED9BC), Color(0xFF14B981), Color(0xFF0E8F68), Color(0xFF14B981)),
        GlassTint("Soft Blue", Color(0xFFA9C8EE), Color(0xFF3B82F6), Color(0xFF2563EB), Color(0xFF3B82F6)),
        GlassTint("Deep Plum", Color(0xFF9C7FB8), Color(0xFF7C3AED), Color(0xFF5B21B6), Color(0xFF7C3AED)),
        GlassTint("Slate Blue", Color(0xFF8E93A8), Color(0xFF6B7192), Color(0xFF4A4F6B), Color(0xFF8E93A8)),
        GlassTint("Pearl Rose", Color(0xFFE8CBD8), Color(0xFFDB2777), Color(0xFFA81E5C), Color(0xFFDB2777))
    )
}

data class WidgetCustomization(
    val glassStyle: GlassStyle = GlassStyle.FROSTED,
    val isDarkGlass: Boolean = true,
    val glassAlpha: Float = 0.24f,
    val tintIndex: Int = 0,
    val secondaryTintIndex: Int = 4,
    val customAccentArgb: Long? = null,
    val customSecondaryArgb: Long? = null,
    val paletteId: String = "",
    val gradientAngleDeg: Float = 135f,
    val borderOpacity: Float = 0.55f,
    val borderWidthDp: Float = 1.5f,
    val cornerRadiusDp: Int = 24,
    val shadowIntensity: Float = 0.55f,
    val glowIntensity: Float = 0.65f,
    val fontStyle: FontStyleOption = FontStyleOption.MODERN_SANS,
    val textScale: Float = 1.0f,
    val iconStyle: IconStyleOption = IconStyleOption.FILLED,
    val contentAlignment: ContentAlignmentOption = ContentAlignmentOption.START,
    val wallpaperIndex: Int = 0,
    val layoutVariant: Int = 0,
    val sizeOverride: WidgetSizeType? = null,
    val showHeader: Boolean = true,
    val showSubtitle: Boolean = true,
    val showBadge: Boolean = true,
    val showSecondaryMetric: Boolean = true,
    val manualLiquidLevel: Float = 0.65f,
    val manualTiltAngleDeg: Float = 0f,
    val useSensorPhysics: Boolean = true,
    val viscosity: FluidViscosity = FluidViscosity.WATER,
    val presetName: String = "Frosted Glass"
) {
    /**
     * [paletteId] lets a saved customization follow a user theme palette.
     * Empty means the stored tint index and custom accent win exactly as saved.
     */
    fun resolveTint(paletteId: String = this.paletteId, isDark: Boolean = isDarkGlass): GlassTint {
        val base = GlassTintPalettes.tints.getOrElse(tintIndex) { GlassTintPalettes.tints[0] }
        val effectivePaletteId = paletteId.ifBlank { ThemeManager.paletteChoice.value.paletteId }
        return when {
            customAccentArgb != null -> {
                val raw = Color(customAccentArgb)
                base.copy(
                    primaryColor = raw,
                    glowColor = raw,
                    liquidSecondaryColor = raw
                )
            }
            effectivePaletteId.isNotBlank() -> {
                val paletteAccent = ColourPalettes.forId(effectivePaletteId, isDark).accent
                base.copy(
                    primaryColor = paletteAccent,
                    glowColor = paletteAccent,
                    liquidSecondaryColor = paletteAccent
                )
            }
            else -> base
        }
    }

    fun resolveSecondaryTint(paletteId: String = this.paletteId, isDark: Boolean = isDarkGlass): GlassTint {
        val base = GlassTintPalettes.tints.getOrElse(secondaryTintIndex) { GlassTintPalettes.tints[4] }
        val effectivePaletteId = paletteId.ifBlank { ThemeManager.paletteChoice.value.paletteId }
        val rawSecondary = customSecondaryArgb
        if (rawSecondary != null) {
            val raw = Color(rawSecondary)
            return base.copy(
                primaryColor = raw,
                glowColor = raw,
                liquidSecondaryColor = raw
            )
        }
        val tint = resolveTint(paletteId, isDark)
        return if (effectivePaletteId.isNotBlank() || customAccentArgb != null) base.copy(
            primaryColor = tint.primaryColor,
            glowColor = tint.glowColor,
            liquidSecondaryColor = tint.liquidSecondaryColor
        ) else base
    }
}

data class NamedCustomizationPreset(
    val name: String,
    val description: String,
    val customization: WidgetCustomization,
    val isCustomUserPreset: Boolean = false
)

object CustomizationPresets {
    val all: List<NamedCustomizationPreset> = listOf(
        NamedCustomizationPreset(
            name = "Crystal Clear",
            description = "Ultra-clean transparent glass with sharp specular edges",
            customization = WidgetCustomization(
                glassStyle = GlassStyle.CRYSTAL,
                isDarkGlass = false,
                glassAlpha = 0.12f,
                tintIndex = 0,
                secondaryTintIndex = 4,
                borderOpacity = 0.80f,
                borderWidthDp = 1.5f,
                cornerRadiusDp = 24,
                shadowIntensity = 0.35f,
                glowIntensity = 0.35f,
                presetName = "Crystal Clear"
            )
        ),
        NamedCustomizationPreset(
            name = "Frosted Glass",
            description = "Balanced diffused frost with soft depth and luminous rim",
            customization = WidgetCustomization(
                glassStyle = GlassStyle.FROSTED,
                isDarkGlass = true,
                glassAlpha = 0.24f,
                tintIndex = 0,
                secondaryTintIndex = 4,
                borderOpacity = 0.55f,
                borderWidthDp = 1.5f,
                cornerRadiusDp = 24,
                shadowIntensity = 0.55f,
                glowIntensity = 0.60f,
                presetName = "Frosted Glass"
            )
        ),
        NamedCustomizationPreset(
            name = "Aurora",
            description = "Northern lights emerald & violet chromatic glass gradient",
            customization = WidgetCustomization(
                glassStyle = GlassStyle.PRISM,
                isDarkGlass = true,
                glassAlpha = 0.26f,
                tintIndex = 1,
                secondaryTintIndex = 2,
                gradientAngleDeg = 120f,
                borderOpacity = 0.65f,
                borderWidthDp = 1.6f,
                cornerRadiusDp = 24,
                shadowIntensity = 0.60f,
                glowIntensity = 0.82f,
                presetName = "Aurora"
            )
        ),
        NamedCustomizationPreset(
            name = "Midnight",
            description = "Deep smoked sapphire obsidian glass for AMOLED screens",
            customization = WidgetCustomization(
                glassStyle = GlassStyle.MATTE_DARK,
                isDarkGlass = true,
                glassAlpha = 0.42f,
                tintIndex = 8,
                secondaryTintIndex = 7,
                borderOpacity = 0.38f,
                borderWidthDp = 1.2f,
                cornerRadiusDp = 22,
                shadowIntensity = 0.75f,
                glowIntensity = 0.40f,
                presetName = "Midnight"
            )
        ),
        NamedCustomizationPreset(
            name = "Cyber Neon",
            description = "High-contrast violet glass with radiant edge neon bloom",
            customization = WidgetCustomization(
                glassStyle = GlassStyle.NEON_EDGE,
                isDarkGlass = true,
                glassAlpha = 0.28f,
                tintIndex = 2,
                secondaryTintIndex = 5,
                borderOpacity = 0.90f,
                borderWidthDp = 2.0f,
                cornerRadiusDp = 20,
                shadowIntensity = 0.70f,
                glowIntensity = 0.92f,
                fontStyle = FontStyleOption.MONO_TECH,
                presetName = "Cyber Neon"
            )
        ),
        NamedCustomizationPreset(
            name = "Liquid Glass",
            description = "Fluid-reactive glass with high specular gloss and cyan sheen",
            customization = WidgetCustomization(
                glassStyle = GlassStyle.LIQUID,
                isDarkGlass = true,
                glassAlpha = 0.22f,
                tintIndex = 4,
                secondaryTintIndex = 8,
                borderOpacity = 0.72f,
                borderWidthDp = 1.8f,
                cornerRadiusDp = 28,
                shadowIntensity = 0.60f,
                glowIntensity = 0.78f,
                viscosity = FluidViscosity.WATER,
                presetName = "Liquid Glass"
            )
        ),
        NamedCustomizationPreset(
            name = "Soft Pastel",
            description = "Airy lavender & rose light glass with gentle ambient warmth",
            customization = WidgetCustomization(
                glassStyle = GlassStyle.FROSTED,
                isDarkGlass = false,
                glassAlpha = 0.28f,
                tintIndex = 9,
                secondaryTintIndex = 5,
                borderOpacity = 0.65f,
                borderWidthDp = 1.4f,
                cornerRadiusDp = 28,
                shadowIntensity = 0.40f,
                glowIntensity = 0.55f,
                presetName = "Soft Pastel"
            )
        ),
        NamedCustomizationPreset(
            name = "Minimal",
            description = "Clean hairline border, subtle tint, and distraction-free layout",
            customization = WidgetCustomization(
                glassStyle = GlassStyle.FROSTED,
                isDarkGlass = true,
                glassAlpha = 0.16f,
                tintIndex = 7,
                secondaryTintIndex = 0,
                borderOpacity = 0.30f,
                borderWidthDp = 1.0f,
                cornerRadiusDp = 18,
                shadowIntensity = 0.25f,
                glowIntensity = 0.20f,
                showBadge = false,
                presetName = "Minimal"
            )
        ),
        NamedCustomizationPreset(
            name = "Luxury Black",
            description = "Executive obsidian matte glass with warm champagne gold rim",
            customization = WidgetCustomization(
                glassStyle = GlassStyle.MATTE_DARK,
                isDarkGlass = true,
                glassAlpha = 0.56f,
                tintIndex = 3,
                secondaryTintIndex = 7,
                borderOpacity = 0.55f,
                borderWidthDp = 1.3f,
                cornerRadiusDp = 24,
                shadowIntensity = 0.85f,
                glowIntensity = 0.48f,
                fontStyle = FontStyleOption.EDITORIAL_SERIF,
                presetName = "Luxury Black"
            )
        ),
        NamedCustomizationPreset(
            name = "Ocean Blue",
            description = "Marine turquoise & deep azure glass with crisp aqua glow",
            customization = WidgetCustomization(
                glassStyle = GlassStyle.LIQUID,
                isDarkGlass = true,
                glassAlpha = 0.26f,
                tintIndex = 4,
                secondaryTintIndex = 1,
                borderOpacity = 0.68f,
                borderWidthDp = 1.5f,
                cornerRadiusDp = 26,
                shadowIntensity = 0.55f,
                glowIntensity = 0.72f,
                fontStyle = FontStyleOption.GEOMETRIC,
                presetName = "Ocean Blue"
            )
        )
    )
}

data class CustomThemeSpec(
    val id: String,
    val name: String,
    val description: String,
    val isDarkTheme: Boolean = true,
    val backgroundTopArgb: Long,
    val backgroundMidArgb: Long,
    val backgroundBottomArgb: Long,
    val primaryAccentArgb: Long,
    val secondaryAccentArgb: Long,
    val glassStyle: GlassStyle = GlassStyle.FROSTED,
    val glassAlpha: Float = 0.24f,
    val displayFont: FontStyleOption = FontStyleOption.GEOMETRIC,
    val bodyFont: FontStyleOption = FontStyleOption.MODERN_SANS,
    val iconStyle: IconStyleOption = IconStyleOption.FILLED,
    val cornerRadiusDp: Int = 24,
    val isBuiltIn: Boolean = false
)

data class WidgetItem(
    val id: String,
    val title: String,
    val category: WidgetCategory,
    val description: String,
    val sizeType: WidgetSizeType,
    val isLiquid: Boolean = false,
    val defaultCustomization: WidgetCustomization = WidgetCustomization(),
    val tags: List<String> = emptyList(),
    val isPopular: Boolean = false,
    val isNewRelease: Boolean = false,
    val gameId: String? = null,
    val requiresPermissionHint: String? = null
)

data class WidgetInstanceConfig(
    val appWidgetId: Int,
    val widgetId: String,
    val customization: WidgetCustomization,
    val widthDp: Int = 220,
    val heightDp: Int = 110,
    val updatedAtMs: Long = System.currentTimeMillis()
)
