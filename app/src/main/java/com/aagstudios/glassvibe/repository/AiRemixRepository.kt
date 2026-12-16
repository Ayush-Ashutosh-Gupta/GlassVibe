package com.aagstudios.glassvibe.repository

import com.aagstudios.glassvibe.model.ContentAlignmentOption
import com.aagstudios.glassvibe.model.CustomThemeSpec
import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.IconStyleOption
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.ui.theme.FontStyleOption
import kotlinx.coroutines.delay

enum class RemixTarget(val label: String) {
    FULL_VIBE("Full Vibe"),
    THEME_ONLY("Glass Theme"),
    WIDGET_COPY("Notes & Tasks")
}

data class AiRemixRequest(
    val prompt: String,
    val target: RemixTarget = RemixTarget.FULL_VIBE
)

data class AiRemixResult(
    val title: String,
    val summary: String,
    val themeSpec: CustomThemeSpec,
    val widgetPresetName: String,
    val widgetCustomization: WidgetCustomization,
    val mantraNote: String,
    val suggestedTasks: List<String>,
    val recommendedWidgetIds: List<String>,
    val isSamplePlaceholder: Boolean = true,
    val sampleNotice: String = SAMPLE_NOTICE
) {
    companion object {
        const val SAMPLE_NOTICE =
            "Sample Remix Preview — sample remixes are shown so you can still preview and apply glass styles locally."
    }
}

/**
 * Single repository boundary for all remix calls in GlassVibe.
 * Currently backed by [PlaceholderAiRemixRepository] with built-in sample remixes.
 */
interface AiRemixRepository {
    suspend fun generateRemix(request: AiRemixRequest): AiRemixResult
}

/**
 * Placeholder implementation returning clearly labeled sample remixes.
 * No network calls are made.
 */
class PlaceholderAiRemixRepository : AiRemixRepository {

    override suspend fun generateRemix(request: AiRemixRequest): AiRemixResult {
        delay(320L)
        val normalized = request.prompt.trim().lowercase()
        val template = selectSampleTemplate(normalized)

        val stampedTheme = template.themeSpec.copy(
            id = "remix_sample_${System.currentTimeMillis()}",
            isBuiltIn = false
        )
        val stampedCustom = template.widgetCustomization.copy(
            presetName = template.widgetPresetName
        )

        val focusHeadline = when (request.target) {
            RemixTarget.THEME_ONLY -> "[Sample] Theme Remix: ${template.title}"
            RemixTarget.WIDGET_COPY -> "[Sample] Notes & Tasks: ${template.title}"
            RemixTarget.FULL_VIBE -> "[Sample] ${template.title}"
        }

        return template.copy(
            title = focusHeadline,
            themeSpec = stampedTheme,
            widgetCustomization = stampedCustom,
            isSamplePlaceholder = true,
            sampleNotice = AiRemixResult.SAMPLE_NOTICE
        )
    }

    private fun selectSampleTemplate(promptLower: String): AiRemixResult {
        return when {
            listOf("rose", "pastel", "day", "light", "sakura", "cream", "morning").any { it in promptLower } ->
                sampleTemplates[1]
            listOf("coffee", "espresso", "warm", "amber", "desk", "autumn", "wood", "gold").any { it in promptLower } ->
                sampleTemplates[2]
            listOf("ice", "nordic", "arctic", "minimal", "clean", "white", "snow", "focus").any { it in promptLower } ->
                sampleTemplates[3]
            listOf("neon", "arcade", "cyber", "purple", "violet", "synth", "game").any { it in promptLower } ->
                sampleTemplates[4]
            else -> sampleTemplates[0]
        }
    }

    companion object {
        val quickPromptSuggestions: List<String> = listOf(
            "Bioluminescent Tokyo Rain",
            "Rose Quartz Daylight",
            "Amber Espresso Desk",
            "Nordic Glacier Minimal",
            "Ultraviolet Arcade Pulse"
        )

        private val sampleTemplates: List<AiRemixResult> = listOf(
            AiRemixResult(
                title = "Tokyo Rain Biolume",
                summary = "Sample dark liquid-glass palette inspired by midnight rain reflections and cyan neon.",
                themeSpec = CustomThemeSpec(
                    id = "sample_tokyo_rain",
                    name = "Tokyo Rain",
                    description = "Sample remix: deep slate indigo glass with electric cyan refraction",
                    isDarkTheme = true,
                    backgroundTopArgb = 0xFF070A14,
                    backgroundMidArgb = 0xFF111A2E,
                    backgroundBottomArgb = 0xFF17263F,
                    primaryAccentArgb = 0xFF22D3EE,
                    secondaryAccentArgb = 0xFF818CF8,
                    glassStyle = GlassStyle.LIQUID,
                    glassAlpha = 0.24f,
                    displayFont = FontStyleOption.GEOMETRIC,
                    bodyFont = FontStyleOption.MODERN_SANS,
                    iconStyle = IconStyleOption.DUOTONE,
                    cornerRadiusDp = 26,
                    isBuiltIn = false
                ),
                widgetPresetName = "Tokyo Rain Sample",
                widgetCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.LIQUID,
                    isDarkGlass = true,
                    glassAlpha = 0.24f,
                    tintIndex = 4,
                    secondaryTintIndex = 0,
                    customAccentArgb = 0xFF22D3EE,
                    gradientAngleDeg = 135f,
                    borderOpacity = 0.72f,
                    borderWidthDp = 1.6f,
                    cornerRadiusDp = 26,
                    shadowIntensity = 0.65f,
                    glowIntensity = 0.80f,
                    fontStyle = FontStyleOption.GEOMETRIC,
                    iconStyle = IconStyleOption.DUOTONE,
                    contentAlignment = ContentAlignmentOption.START,
                    viscosity = FluidViscosity.WATER,
                    presetName = "Tokyo Rain Sample"
                ),
                mantraNote = "Sample note: Move like water around static noise — one calm sprint at a time.",
                suggestedTasks = listOf(
                    "25m deep work sprint with rain focus",
                    "Hydrate 500 ml before next break",
                    "Pin Liquid Prism clock to home screen"
                ),
                recommendedWidgetIds = listOf("liquid_prism_chamber", "clock_minimal_digital", "weather_detailed", "prod_quick_notes")
            ),
            AiRemixResult(
                title = "Rose Quartz Daylight",
                summary = "Sample airy light-mode glass recipe with editorial serif headlines and blush highlights.",
                themeSpec = CustomThemeSpec(
                    id = "sample_rose_quartz",
                    name = "Rose Quartz",
                    description = "Sample remix: soft alabaster & rose quartz daylight frost",
                    isDarkTheme = false,
                    backgroundTopArgb = 0xFFF7EEF2,
                    backgroundMidArgb = 0xFFF3E3EA,
                    backgroundBottomArgb = 0xFFEFD9E2,
                    primaryAccentArgb = 0xFFBE185D,
                    secondaryAccentArgb = 0xFFDB2777,
                    glassStyle = GlassStyle.FROSTED,
                    glassAlpha = 0.38f,
                    displayFont = FontStyleOption.EDITORIAL_SERIF,
                    bodyFont = FontStyleOption.MODERN_SANS,
                    iconStyle = IconStyleOption.MINIMAL,
                    cornerRadiusDp = 28,
                    isBuiltIn = false
                ),
                widgetPresetName = "Rose Quartz Sample",
                widgetCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.FROSTED,
                    isDarkGlass = false,
                    glassAlpha = 0.34f,
                    tintIndex = 5,
                    secondaryTintIndex = 9,
                    customAccentArgb = 0xFFBE185D,
                    gradientAngleDeg = 145f,
                    borderOpacity = 0.70f,
                    borderWidthDp = 1.4f,
                    cornerRadiusDp = 28,
                    shadowIntensity = 0.35f,
                    glowIntensity = 0.45f,
                    fontStyle = FontStyleOption.EDITORIAL_SERIF,
                    iconStyle = IconStyleOption.MINIMAL,
                    viscosity = FluidViscosity.WATER,
                    presetName = "Rose Quartz Sample"
                ),
                mantraNote = "Sample note: Protect your quiet morning hours before opening feeds.",
                suggestedTasks = listOf(
                    "Review today's top 3 priorities",
                    "Take a 15-minute daylight walk",
                    "Refresh photo frame widget"
                ),
                recommendedWidgetIds = listOf("life_daily_quote", "deco_minimal_quote", "life_photo_frame", "prod_todo")
            ),
            AiRemixResult(
                title = "Amber Espresso Desk",
                summary = "Sample executive dark matte glass with warm gold accents and crisp editorial contrast.",
                themeSpec = CustomThemeSpec(
                    id = "sample_amber_espresso",
                    name = "Amber Espresso",
                    description = "Sample remix: smoked espresso obsidian with champagne amber trim",
                    isDarkTheme = true,
                    backgroundTopArgb = 0xFF140F0A,
                    backgroundMidArgb = 0xFF241A12,
                    backgroundBottomArgb = 0xFF1C130D,
                    primaryAccentArgb = 0xFFF0A31B,
                    secondaryAccentArgb = 0xFFD97706,
                    glassStyle = GlassStyle.MATTE_DARK,
                    glassAlpha = 0.46f,
                    displayFont = FontStyleOption.EDITORIAL_SERIF,
                    bodyFont = FontStyleOption.MODERN_SANS,
                    iconStyle = IconStyleOption.FILLED,
                    cornerRadiusDp = 22,
                    isBuiltIn = false
                ),
                widgetPresetName = "Espresso Sample",
                widgetCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.MATTE_DARK,
                    isDarkGlass = true,
                    glassAlpha = 0.46f,
                    tintIndex = 3,
                    secondaryTintIndex = 6,
                    customAccentArgb = 0xFFF0A31B,
                    gradientAngleDeg = 120f,
                    borderOpacity = 0.58f,
                    borderWidthDp = 1.4f,
                    cornerRadiusDp = 22,
                    shadowIntensity = 0.78f,
                    glowIntensity = 0.55f,
                    fontStyle = FontStyleOption.EDITORIAL_SERIF,
                    iconStyle = IconStyleOption.FILLED,
                    viscosity = FluidViscosity.HONEY,
                    presetName = "Espresso Sample"
                ),
                mantraNote = "Sample note: Ship one meaningful improvement before checking status twice.",
                suggestedTasks = listOf(
                    "Clear inbox to zero in 15 mins",
                    "Run 45m Pomodoro desk session",
                    "Log evening reflection note"
                ),
                recommendedWidgetIds = listOf("prod_quick_notes", "clock_countdown", "battery_liquid", "music_now_playing")
            ),
            AiRemixResult(
                title = "Nordic Glacier Minimal",
                summary = "Sample ultra-clean crystal frost theme tuned for high readability and calm focus.",
                themeSpec = CustomThemeSpec(
                    id = "sample_nordic_glacier",
                    name = "Nordic Glacier",
                    description = "Sample remix: crisp glacial daylight frost with azure precision",
                    isDarkTheme = false,
                    backgroundTopArgb = 0xFFEEF4FA,
                    backgroundMidArgb = 0xFFFAFCFF,
                    backgroundBottomArgb = 0xFFE3EDF6,
                    primaryAccentArgb = 0xFF0369A1,
                    secondaryAccentArgb = 0xFF0284C7,
                    glassStyle = GlassStyle.CRYSTAL,
                    glassAlpha = 0.30f,
                    displayFont = FontStyleOption.GEOMETRIC,
                    bodyFont = FontStyleOption.MODERN_SANS,
                    iconStyle = IconStyleOption.OUTLINED,
                    cornerRadiusDp = 20,
                    isBuiltIn = false
                ),
                widgetPresetName = "Glacier Sample",
                widgetCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.CRYSTAL,
                    isDarkGlass = false,
                    glassAlpha = 0.22f,
                    tintIndex = 0,
                    secondaryTintIndex = 4,
                    customAccentArgb = 0xFF0369A1,
                    gradientAngleDeg = 135f,
                    borderOpacity = 0.78f,
                    borderWidthDp = 1.3f,
                    cornerRadiusDp = 20,
                    shadowIntensity = 0.30f,
                    glowIntensity = 0.35f,
                    fontStyle = FontStyleOption.GEOMETRIC,
                    iconStyle = IconStyleOption.OUTLINED,
                    viscosity = FluidViscosity.WATER,
                    presetName = "Glacier Sample"
                ),
                mantraNote = "Sample note: Simplicity is removing everything that does not serve today.",
                suggestedTasks = listOf(
                    "Declutter home screen to 3 key widgets",
                    "Drink 2,500 ml water today",
                    "Complete 1 brain puzzle in Arcade"
                ),
                recommendedWidgetIds = listOf("clock_minimal_digital", "sys_dashboard", "prod_todo", "deco_minimal_quote")
            ),
            AiRemixResult(
                title = "Ultraviolet Arcade Pulse",
                summary = "Sample high-contrast neon-edge glass tuned for Arcade sessions and monospace telemetry.",
                themeSpec = CustomThemeSpec(
                    id = "sample_uv_arcade",
                    name = "UV Arcade",
                    description = "Sample remix: ultraviolet neon edge with cyber magenta rim",
                    isDarkTheme = true,
                    backgroundTopArgb = 0xFF0C071A,
                    backgroundMidArgb = 0xFF1D1238,
                    backgroundBottomArgb = 0xFF120A22,
                    primaryAccentArgb = 0xFF8B6BFF,
                    secondaryAccentArgb = 0xFFEC4899,
                    glassStyle = GlassStyle.NEON_EDGE,
                    glassAlpha = 0.28f,
                    displayFont = FontStyleOption.MONO_TECH,
                    bodyFont = FontStyleOption.MODERN_SANS,
                    iconStyle = IconStyleOption.FILLED,
                    cornerRadiusDp = 20,
                    isBuiltIn = false
                ),
                widgetPresetName = "UV Arcade Sample",
                widgetCustomization = WidgetCustomization(
                    glassStyle = GlassStyle.NEON_EDGE,
                    isDarkGlass = true,
                    glassAlpha = 0.28f,
                    tintIndex = 2,
                    secondaryTintIndex = 5,
                    customAccentArgb = 0xFF8B6BFF,
                    gradientAngleDeg = 125f,
                    borderOpacity = 0.90f,
                    borderWidthDp = 1.9f,
                    cornerRadiusDp = 20,
                    shadowIntensity = 0.75f,
                    glowIntensity = 0.92f,
                    fontStyle = FontStyleOption.MONO_TECH,
                    iconStyle = IconStyleOption.FILLED,
                    viscosity = FluidViscosity.NEON_GEL,
                    presetName = "UV Arcade Sample"
                ),
                mantraNote = "Sample note: Beat yesterday's high score — stay sharp, keep momentum.",
                suggestedTasks = listOf(
                    "Play daily 2048 Glass challenge",
                    "Clear 1 Water Sort level in Aqua Arcade",
                    "Pin Tic-Tac-Toe widget to home screen"
                ),
                recommendedWidgetIds = listOf("game_widget_tictactoe", "game_widget_2048", "sys_dashboard", "liquid_prism_chamber")
            )
        )
    }
}
