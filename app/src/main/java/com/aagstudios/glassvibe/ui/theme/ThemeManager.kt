package com.aagstudios.glassvibe.ui.theme

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.aagstudios.glassvibe.model.CustomThemeSpec
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.IconStyleOption
import com.aagstudios.glassvibe.model.PerformanceMode
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class GlassmorphicPresetId(val displayName: String) {
    FROSTED_MIDNIGHT("Midnight Glass"),
    OCEAN_DEPTH("Graphite Flow"),
    ELECTRIC_NEON("Silver Edge"),
    CYBER_SUNSET("Smoke Grey"),
    EMERALD_AURORA("Pearl Aurora")
}

data class GlassmorphicThemePreset(
    val id: GlassmorphicPresetId,
    val name: String,
    val description: String,
    val tintIndex: Int,
    val glassAlpha: Float,
    val borderOpacity: Float,
    val glowIntensity: Float,
    val backgroundGradient: List<Color>,
    val accentGlow: Color,
    val specularRimColor: Color,
    val liquidPrimaryColor: Color,
    val liquidSecondaryColor: Color
)

object ThemeManager {

    private const val PREFS_NAME = "glassvibe_theme_studio"
    private const val KEY_ACTIVE_THEME_ID = "active_theme_id"
    private const val KEY_IS_DARK = "is_dark_theme"
    private const val KEY_CUSTOM_THEMES = "custom_themes_json"
    private const val KEY_PALETTE_ID = "palette_id"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_CUSTOM_ACCENT = "custom_accent_argb"
    private const val KEY_CUSTOM_SECONDARY = "custom_secondary_argb"

    val presets = listOf(
        GlassmorphicThemePreset(
            id = GlassmorphicPresetId.FROSTED_MIDNIGHT,
            name = "Midnight Glass",
            description = "Smoked slate glass with icy diamond specular highlights and deep sapphire liquid",
            tintIndex = 0,
            glassAlpha = 0.20f,
            borderOpacity = 0.70f,
            glowIntensity = 0.75f,
            backgroundGradient = listOf(
                Color(0xFF070707),
                Color(0xFF171717),
                Color(0xFF282828)
            ),
            accentGlow = Color(0xFF9C9C9C),
            specularRimColor = Color(0xFFFAFAFA),
            liquidPrimaryColor = Color(0xFF656565),
            liquidSecondaryColor = Color(0xFF9C9C9C)
        ),
        GlassmorphicThemePreset(
            id = GlassmorphicPresetId.OCEAN_DEPTH,
            name = "Graphite Flow",
            description = "Abyssal marine frosted glass with bioluminescent cyan caustics and aquamarine flow",
            tintIndex = 4,
            glassAlpha = 0.22f,
            borderOpacity = 0.65f,
            glowIntensity = 0.85f,
            backgroundGradient = listOf(
                Color(0xFF151515),
                Color(0xFF222222),
                Color(0xFF171717)
            ),
            accentGlow = Color(0xFFA1A1A1),
            specularRimColor = Color(0xFFC3C3C3),
            liquidPrimaryColor = Color(0xFF6C6C6C),
            liquidSecondaryColor = Color(0xFFC3C3C3)
        ),
        GlassmorphicThemePreset(
            id = GlassmorphicPresetId.ELECTRIC_NEON,
            name = "Silver Edge",
            description = "High-voltage ultraviolet and cyber magenta glass with radiant electric bloom",
            tintIndex = 2,
            glassAlpha = 0.24f,
            borderOpacity = 0.75f,
            glowIntensity = 0.90f,
            backgroundGradient = listOf(
                Color(0xFF0E0E0E),
                Color(0xFF212121),
                Color(0xFF171717)
            ),
            accentGlow = Color(0xFFA0A0A0),
            specularRimColor = Color(0xFFA1A1A1),
            liquidPrimaryColor = Color(0xFF626262),
            liquidSecondaryColor = Color(0xFFA4A4A4)
        ),
        GlassmorphicThemePreset(
            id = GlassmorphicPresetId.CYBER_SUNSET,
            name = "Smoke Grey",
            description = "Warm amber and twilight coral frosted glass with vibrant horizon glow",
            tintIndex = 6,
            glassAlpha = 0.22f,
            borderOpacity = 0.65f,
            glowIntensity = 0.80f,
            backgroundGradient = listOf(
                Color(0xFF0E0E0E),
                Color(0xFF1D1D1D),
                Color(0xFF171717)
            ),
            accentGlow = Color(0xFFA9A9A9),
            specularRimColor = Color(0xFFD9D9D9),
            liquidPrimaryColor = Color(0xFF737373),
            liquidSecondaryColor = Color(0xFFC1C1C1)
        ),
        GlassmorphicThemePreset(
            id = GlassmorphicPresetId.EMERALD_AURORA,
            name = "Pearl Aurora",
            description = "Luminous jade and neon mint glass with cosmic polar particle highlights",
            tintIndex = 1,
            glassAlpha = 0.20f,
            borderOpacity = 0.70f,
            glowIntensity = 0.85f,
            backgroundGradient = listOf(
                Color(0xFF1E1E1E),
                Color(0xFF363636),
                Color(0xFF070707)
            ),
            accentGlow = Color(0xFF9D9D9D),
            specularRimColor = Color(0xFFD8D8D8),
            liquidPrimaryColor = Color(0xFF666666),
            liquidSecondaryColor = Color(0xFF808080)
        )
    )

    val builtInThemes = listOf(
        CustomThemeSpec(
            id = "theme_frosted_midnight",
            name = "Midnight Glass",
            description = "Signature deep obsidian sapphire glass with crisp icy rim highlights",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF070707,
            backgroundMidArgb = 0xFF171717,
            backgroundBottomArgb = 0xFF282828,
            primaryAccentArgb = 0xFF9C9C9C,
            secondaryAccentArgb = 0xFFA1A1A1,
            glassStyle = GlassStyle.FROSTED,
            glassAlpha = 0.22f,
            displayFont = FontStyleOption.GEOMETRIC,
            bodyFont = FontStyleOption.MODERN_SANS,
            iconStyle = IconStyleOption.FILLED,
            cornerRadiusDp = 24,
            isBuiltIn = true
        ),
        CustomThemeSpec(
            id = "theme_liquid_chrome",
            name = "Liquid Chrome",
            description = "Brushed metallic silver glass with mirror highlights and cool platinum sheen",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF0F0F0F,
            backgroundMidArgb = 0xFF282828,
            backgroundBottomArgb = 0xFF3F3F3F,
            primaryAccentArgb = 0xFFE7E7E7,
            secondaryAccentArgb = 0xFFA1A1A1,
            glassStyle = GlassStyle.CRYSTAL,
            glassAlpha = 0.26f,
            displayFont = FontStyleOption.GEOMETRIC,
            bodyFont = FontStyleOption.MODERN_SANS,
            iconStyle = IconStyleOption.OUTLINED,
            cornerRadiusDp = 24,
            isBuiltIn = true
        ),
        CustomThemeSpec(
            id = "theme_arctic_frost",
            name = "Arctic Frost",
            description = "Crisp glacial daylight frost with ultra-clean translucent ice edges",
            isDarkTheme = false,
            backgroundTopArgb = 0xFFEEEEEE,
            backgroundMidArgb = 0xFFFAFAFA,
            backgroundBottomArgb = 0xFFE7E7E7,
            primaryAccentArgb = 0xFF656565,
            secondaryAccentArgb = 0xFF9C9C9C,
            glassStyle = GlassStyle.CRYSTAL,
            glassAlpha = 0.34f,
            displayFont = FontStyleOption.GEOMETRIC,
            bodyFont = FontStyleOption.MODERN_SANS,
            iconStyle = IconStyleOption.OUTLINED,
            cornerRadiusDp = 24,
            isBuiltIn = true
        ),
        CustomThemeSpec(
            id = "theme_cyber_sunset",
            name = "Smoke Grey",
            description = "Warm sunset coral embers suspended inside twilight smoked glass",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF0E0E0E,
            backgroundMidArgb = 0xFF1D1D1D,
            backgroundBottomArgb = 0xFF171717,
            primaryAccentArgb = 0xFFA9A9A9,
            secondaryAccentArgb = 0xFFBFBFBF,
            glassStyle = GlassStyle.FROSTED,
            glassAlpha = 0.24f,
            displayFont = FontStyleOption.EDITORIAL_SERIF,
            bodyFont = FontStyleOption.MODERN_SANS,
            iconStyle = IconStyleOption.FILLED,
            cornerRadiusDp = 24,
            isBuiltIn = true
        ),
        CustomThemeSpec(
            id = "theme_soft_pastel",
            name = "Soft Pastel",
            description = "Airy lavender and rose light mode with gentle editorial serenity",
            isDarkTheme = false,
            backgroundTopArgb = 0xFFF6F6F6,
            backgroundMidArgb = 0xFFEEEEEE,
            backgroundBottomArgb = 0xFFEEEEEE,
            primaryAccentArgb = 0xFF7C7C7C,
            secondaryAccentArgb = 0xFF797979,
            glassStyle = GlassStyle.FROSTED,
            glassAlpha = 0.38f,
            displayFont = FontStyleOption.EDITORIAL_SERIF,
            bodyFont = FontStyleOption.MODERN_SANS,
            iconStyle = IconStyleOption.MINIMAL,
            cornerRadiusDp = 28,
            isBuiltIn = true
        ),
        CustomThemeSpec(
            id = "theme_electric_neon",
            name = "Silver Edge",
            description = "Ultraviolet cyber glow paired with crisp arcade monospace telemetry",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF0E0E0E,
            backgroundMidArgb = 0xFF212121,
            backgroundBottomArgb = 0xFF171717,
            primaryAccentArgb = 0xFFA0A0A0,
            secondaryAccentArgb = 0xFFA1A1A1,
            glassStyle = GlassStyle.NEON_EDGE,
            glassAlpha = 0.26f,
            displayFont = FontStyleOption.MONO_TECH,
            bodyFont = FontStyleOption.MODERN_SANS,
            iconStyle = IconStyleOption.FILLED,
            cornerRadiusDp = 20,
            isBuiltIn = true
        ),
        CustomThemeSpec(
            id = "theme_minimal_mono",
            name = "Minimal Mono",
            description = "Architectural high-contrast monochrome glass with razor-thin borders",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF050507,
            backgroundMidArgb = 0xFF111111,
            backgroundBottomArgb = 0xFF1D1D1D,
            primaryAccentArgb = 0xFFFAFAFA,
            secondaryAccentArgb = 0xFFA1A1A1,
            glassStyle = GlassStyle.MATTE_DARK,
            glassAlpha = 0.40f,
            displayFont = FontStyleOption.MODERN_SANS,
            bodyFont = FontStyleOption.MODERN_SANS,
            iconStyle = IconStyleOption.MINIMAL,
            cornerRadiusDp = 18,
            isBuiltIn = true
        ),
        CustomThemeSpec(
            id = "theme_ocean_depth",
            name = "Graphite Flow",
            description = "Abyssal marine glass with glowing aqua and seafoam reflections",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF151515,
            backgroundMidArgb = 0xFF222222,
            backgroundBottomArgb = 0xFF171717,
            primaryAccentArgb = 0xFFA1A1A1,
            secondaryAccentArgb = 0xFF808080,
            glassStyle = GlassStyle.LIQUID,
            glassAlpha = 0.24f,
            displayFont = FontStyleOption.GEOMETRIC,
            bodyFont = FontStyleOption.MODERN_SANS,
            iconStyle = IconStyleOption.DUOTONE,
            cornerRadiusDp = 28,
            isBuiltIn = true
        ),
        CustomThemeSpec(
            id = "theme_aurora_prism",
            name = "Pearl Aurora",
            description = "Polar emerald shimmer shifting into deep cosmic indigo",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF1E1E1E,
            backgroundMidArgb = 0xFF363636,
            backgroundBottomArgb = 0xFF171717,
            primaryAccentArgb = 0xFF9D9D9D,
            secondaryAccentArgb = 0xFF9C9C9C,
            glassStyle = GlassStyle.PRISM,
            glassAlpha = 0.22f,
            displayFont = FontStyleOption.GEOMETRIC,
            bodyFont = FontStyleOption.MODERN_SANS,
            iconStyle = IconStyleOption.DUOTONE,
            cornerRadiusDp = 26,
            isBuiltIn = true
        ),
        CustomThemeSpec(
            id = "theme_crystal_blue",
            name = "Crystal Blue",
            description = "Luminous sapphire daylight surface with clear azure prism accents",
            isDarkTheme = false,
            backgroundTopArgb = 0xFFE8E8E8,
            backgroundMidArgb = 0xFFF5F5F5,
            backgroundBottomArgb = 0xFFEEEEEE,
            primaryAccentArgb = 0xFF606060,
            secondaryAccentArgb = 0xFF858585,
            glassStyle = GlassStyle.LIQUID,
            glassAlpha = 0.30f,
            displayFont = FontStyleOption.GEOMETRIC,
            bodyFont = FontStyleOption.MODERN_SANS,
            iconStyle = IconStyleOption.FILLED,
            cornerRadiusDp = 26,
            isBuiltIn = true
        )
    )

    private var initialized = false

    private val _currentPreset = MutableStateFlow(presets[0])
    val currentPreset: StateFlow<GlassmorphicThemePreset> = _currentPreset.asStateFlow()

    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _customThemes = MutableStateFlow<List<CustomThemeSpec>>(emptyList())
    val customThemes: StateFlow<List<CustomThemeSpec>> = _customThemes.asStateFlow()

    private val _activeTheme = MutableStateFlow(builtInThemes[0])
    val activeTheme: StateFlow<CustomThemeSpec> = _activeTheme.asStateFlow()

    private val _performanceMode = MutableStateFlow(PerformanceMode.BALANCED)
    val performanceMode: StateFlow<PerformanceMode> = _performanceMode.asStateFlow()

    private val _paletteChoice = MutableStateFlow(AppThemeChoice.VIOLET)
    val paletteChoice: StateFlow<AppThemeChoice> = _paletteChoice.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeModeChoice.SYSTEM)
    val themeMode: StateFlow<ThemeModeChoice> = _themeMode.asStateFlow()

    /**
     * The palette roles the UI must use right now. Kept in step by
     * refreshRoles() from the choice, the mode, and the isDarkMode ladder,
     * so collectors never chase a side collection.
     */
    private val _activeRoles = MutableStateFlow(
        ColourPalettes.forId(AppThemeChoice.VIOLET.paletteId, true)
    )
    val activeRoles: StateFlow<ThemePaletteRoles> = _activeRoles.asStateFlow()

    private val _customAccentArgb = MutableStateFlow<Long?>(null)
    val customAccentArgb: StateFlow<Long?> = _customAccentArgb.asStateFlow()
    private val _customSecondaryArgb = MutableStateFlow<Long?>(null)
    val customSecondaryArgb: StateFlow<Long?> = _customSecondaryArgb.asStateFlow()

    /** Accent colour palette exposed for UI pickers (24 colours). */
    val accentPalette: List<androidx.compose.ui.graphics.Color> = AccentColourPalette.colours

    /**
     * Pure resolution: SYSTEM follows the phone setting, LIGHT and DARK
     * force their ladder. [isSystemDark] is only read for SYSTEM.
     */
    fun resolveDark(isSystemDark: Boolean): Boolean = when (_themeMode.value) {
        ThemeModeChoice.SYSTEM -> isSystemDark
        ThemeModeChoice.LIGHT -> false
        ThemeModeChoice.DARK -> true
    }

    fun activeRolesFor(isSystemDark: Boolean): ThemePaletteRoles =
        ColourPalettes.forId(_paletteChoice.value.paletteId, resolveDark(isSystemDark))

    /** Recompute activeRoles from the current choice, mode and last known dark flag. */
    fun refreshRoles(isSystemDark: Boolean? = null) {
        val dark = if (_themeMode.value == ThemeModeChoice.SYSTEM && isSystemDark != null) {
            isSystemDark
        } else {
            _isDarkMode.value
        }
        _activeRoles.value = ColourPalettes.forId(_paletteChoice.value.paletteId, dark)
    }

    fun setCustomAccent(context: Context?, argb: Long?) {
        _customAccentArgb.value = argb
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putString(KEY_CUSTOM_ACCENT, argb?.toString())
            ?.apply()
        if (context != null) {
            runCatching { com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker.updateAllWidgets(context) }
        }
    }

    fun setCustomSecondary(context: Context?, argb: Long?) {
        _customSecondaryArgb.value = argb
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putString(KEY_CUSTOM_SECONDARY, argb?.toString())
            ?.apply()
        if (context != null) {
            runCatching { com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker.updateAllWidgets(context) }
        }
    }

    /** Persist choice and mode, refresh roles, and notify widgets via the ticker. */
    fun setPaletteChoice(context: Context?, choice: AppThemeChoice, isSystemDark: Boolean? = null) {
        _paletteChoice.value = choice
        refreshRoles(isSystemDark)
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putString(KEY_PALETTE_ID, choice.paletteId)
            ?.apply()
        if (context != null) {
            runCatching { com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker.updateAllWidgets(context) }
        }
    }

    fun setThemeMode(context: Context?, mode: ThemeModeChoice, isSystemDark: Boolean? = null) {
        _themeMode.value = mode
        val dark = resolveDark(isSystemDark ?: _isDarkMode.value)
        _isDarkMode.value = dark
        refreshRoles(isSystemDark)
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putString(KEY_THEME_MODE, mode.name)
            ?.apply()
        if (context != null) {
            runCatching { com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker.updateAllWidgets(context) }
        }
    }

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loadedCustom = deserializeThemes(p.getString(KEY_CUSTOM_THEMES, null))
        _customThemes.value = loadedCustom
        val savedId = p.getString(KEY_ACTIVE_THEME_ID, builtInThemes[0].id)
        val found = (builtInThemes + loadedCustom).find { it.id == savedId } ?: builtInThemes[0]
        val savedDark = if (p.contains(KEY_IS_DARK)) p.getBoolean(KEY_IS_DARK, found.isDarkTheme) else found.isDarkTheme
        _isDarkMode.value = savedDark
        _performanceMode.value = UserPreferencesRepository.getPerformanceMode(context)
        _paletteChoice.value = AppThemeChoice.entries.firstOrNull {
            it.paletteId == p.getString(KEY_PALETTE_ID, AppThemeChoice.VIOLET.paletteId)
        } ?: AppThemeChoice.VIOLET
        val savedAccent = p.getString(KEY_CUSTOM_ACCENT, null)
        _customAccentArgb.value = savedAccent?.toLongOrNull()
        val savedSecondary = p.getString(KEY_CUSTOM_SECONDARY, null)
        _customSecondaryArgb.value = savedSecondary?.toLongOrNull()
        _themeMode.value = ThemeModeChoice.entries.firstOrNull {
            it.name == p.getString(KEY_THEME_MODE, ThemeModeChoice.SYSTEM.name)
        } ?: ThemeModeChoice.SYSTEM
        applyThemeInternal(found.copy(isDarkTheme = savedDark))
        refreshRoles()
    }

    fun setPerformanceMode(context: Context, mode: PerformanceMode) {
        _performanceMode.value = mode
        UserPreferencesRepository.setPerformanceMode(context, mode)
    }

    fun allAvailableThemes(): List<CustomThemeSpec> = builtInThemes + _customThemes.value

    fun setDarkMode(context: Context?, dark: Boolean) {
        _themeMode.value = if (dark) ThemeModeChoice.DARK else ThemeModeChoice.LIGHT
        _isDarkMode.value = dark
        val cur = _activeTheme.value
        val nextTheme = if (dark && !cur.isDarkTheme) {
            builtInThemes[0]
        } else if (!dark && cur.isDarkTheme) {
            builtInThemes.firstOrNull { !it.isDarkTheme } ?: builtInThemes[2]
        } else {
            cur.copy(isDarkTheme = dark)
        }
        applyThemeInternal(nextTheme)
        refreshRoles()
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putBoolean(KEY_IS_DARK, dark)
            ?.putString(KEY_ACTIVE_THEME_ID, nextTheme.id)
            ?.putString(KEY_THEME_MODE, _themeMode.value.name)
            ?.apply()
        if (context != null) {
            runCatching { com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker.updateAllWidgets(context) }
        }
    }

    fun applyThemeSpec(context: Context?, theme: CustomThemeSpec) {
        _themeMode.value = if (theme.isDarkTheme) ThemeModeChoice.DARK else ThemeModeChoice.LIGHT
        _isDarkMode.value = theme.isDarkTheme
        applyThemeInternal(theme)
        refreshRoles()
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putString(KEY_ACTIVE_THEME_ID, theme.id)
            ?.putBoolean(KEY_IS_DARK, theme.isDarkTheme)
            ?.putString(KEY_THEME_MODE, _themeMode.value.name)
            ?.apply()
        if (context != null) {
            runCatching { com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker.updateAllWidgets(context) }
        }
    }

    fun saveCustomTheme(context: Context, theme: CustomThemeSpec, applyImmediately: Boolean = true) {
        val normalized = theme.copy(
            id = if (theme.id.isBlank()) "custom_${System.currentTimeMillis()}" else theme.id,
            isBuiltIn = false
        )
        val updated = (_customThemes.value.filterNot { it.id == normalized.id } + normalized).takeLast(12)
        _customThemes.value = updated
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_CUSTOM_THEMES, serializeThemes(updated))
            .apply()
        if (applyImmediately) {
            applyThemeSpec(context, normalized)
        }
    }

    fun duplicateTheme(
        context: Context,
        source: CustomThemeSpec,
        newName: String = "${source.name} Copy"
    ): CustomThemeSpec {
        val copy = source.copy(
            id = "custom_${System.currentTimeMillis()}",
            name = newName.trim().ifBlank { "${source.name} Copy" }.take(28),
            description = "Remixed from ${source.name}",
            isBuiltIn = false
        )
        saveCustomTheme(context, copy, applyImmediately = true)
        return copy
    }

    fun renameCustomTheme(context: Context, themeId: String, newName: String): Boolean {
        val clean = newName.trim().take(28)
        if (clean.isBlank()) return false
        var renamed: CustomThemeSpec? = null
        val updated = _customThemes.value.map { spec ->
            if (spec.id == themeId) {
                spec.copy(name = clean).also { renamed = it }
            } else {
                spec
            }
        }
        val target = renamed ?: return false
        _customThemes.value = updated
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_CUSTOM_THEMES, serializeThemes(updated))
            .apply()
        if (_activeTheme.value.id == themeId) {
            applyThemeSpec(context, target)
        }
        return true
    }

    fun deleteCustomTheme(context: Context, themeId: String) {
        val updated = _customThemes.value.filterNot { it.id == themeId }
        _customThemes.value = updated
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_CUSTOM_THEMES, serializeThemes(updated))
            .apply()
        if (_activeTheme.value.id == themeId) {
            applyThemeSpec(context, builtInThemes[0])
        }
    }

    fun setPreset(id: GlassmorphicPresetId) {
        val found = presets.find { it.id == id } ?: presets[0]
        _currentPreset.value = found
        val matchingTheme = when (id) {
            GlassmorphicPresetId.FROSTED_MIDNIGHT -> builtInThemes.first { it.id == "theme_frosted_midnight" }
            GlassmorphicPresetId.OCEAN_DEPTH -> builtInThemes.first { it.id == "theme_ocean_depth" }
            GlassmorphicPresetId.ELECTRIC_NEON -> builtInThemes.first { it.id == "theme_electric_neon" }
            GlassmorphicPresetId.CYBER_SUNSET -> builtInThemes.first { it.id == "theme_cyber_sunset" }
            GlassmorphicPresetId.EMERALD_AURORA -> builtInThemes.first { it.id == "theme_aurora_prism" }
        }
        _activeTheme.value = matchingTheme
        _isDarkMode.value = matchingTheme.isDarkTheme
    }

    fun setPresetByName(name: String) {
        val found = presets.find { it.name.equals(name, ignoreCase = true) } ?: presets[0]
        setPreset(found.id)
    }

    fun toWidgetCustomization(
        theme: CustomThemeSpec,
        base: WidgetCustomization = WidgetCustomization()
    ): WidgetCustomization {
        val nearestTint = findNearestTintIndex(theme.primaryAccentArgb)
        val nearestSecondary = findNearestTintIndex(theme.secondaryAccentArgb)
        return base.copy(
            glassStyle = theme.glassStyle,
            isDarkGlass = theme.isDarkTheme,
            glassAlpha = theme.glassAlpha,
            tintIndex = nearestTint,
            secondaryTintIndex = nearestSecondary,
            customAccentArgb = theme.primaryAccentArgb,
            paletteId = _paletteChoice.value.paletteId,
            fontStyle = theme.displayFont,
            iconStyle = theme.iconStyle,
            cornerRadiusDp = theme.cornerRadiusDp,
            presetName = theme.name
        )
    }

    private fun applyThemeInternal(theme: CustomThemeSpec) {
        _activeTheme.value = theme
        val tintIdx = findNearestTintIndex(theme.primaryAccentArgb)
        _currentPreset.value = GlassmorphicThemePreset(
            id = when (theme.id) {
                "theme_ocean_depth" -> GlassmorphicPresetId.OCEAN_DEPTH
                "theme_electric_neon" -> GlassmorphicPresetId.ELECTRIC_NEON
                "theme_cyber_sunset" -> GlassmorphicPresetId.CYBER_SUNSET
                "theme_aurora_prism" -> GlassmorphicPresetId.EMERALD_AURORA
                else -> GlassmorphicPresetId.FROSTED_MIDNIGHT
            },
            name = theme.name,
            description = theme.description,
            tintIndex = tintIdx,
            glassAlpha = theme.glassAlpha,
            borderOpacity = if (theme.isDarkTheme) 0.68f else 0.78f,
            glowIntensity = 0.80f,
            backgroundGradient = listOf(
                Color(theme.backgroundTopArgb),
                Color(theme.backgroundMidArgb),
                Color(theme.backgroundBottomArgb)
            ),
            accentGlow = Color(theme.primaryAccentArgb),
            specularRimColor = if (theme.isDarkTheme) Color(theme.secondaryAccentArgb) else Color.White,
            liquidPrimaryColor = Color(theme.primaryAccentArgb),
            liquidSecondaryColor = Color(theme.secondaryAccentArgb)
        )
    }

    private fun findNearestTintIndex(argb: Long): Int {
        val target = Color(argb)
        val tints = com.aagstudios.glassvibe.model.GlassTintPalettes.tints
        var bestIdx = 0
        var bestDist = Float.MAX_VALUE
        tints.forEachIndexed { idx, tint ->
            val c = tint.glowColor
            val dr = c.red - target.red
            val dg = c.green - target.green
            val db = c.blue - target.blue
            val d = dr * dr + dg * dg + db * db
            if (d < bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
        return bestIdx
    }

    private fun serializeThemes(list: List<CustomThemeSpec>): String {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("desc", t.description)
                put("dark", t.isDarkTheme)
                put("top", t.backgroundTopArgb)
                put("mid", t.backgroundMidArgb)
                put("bot", t.backgroundBottomArgb)
                put("pri", t.primaryAccentArgb)
                put("sec", t.secondaryAccentArgb)
                put("style", t.glassStyle.name)
                put("alpha", t.glassAlpha.toDouble())
                put("dFont", t.displayFont.name)
                put("bFont", t.bodyFont.name)
                put("icon", t.iconStyle.name)
                put("rad", t.cornerRadiusDp)
            })
        }
        return arr.toString()
    }

    private fun deserializeThemes(raw: String?): List<CustomThemeSpec> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CustomThemeSpec(
                    id = o.optString("id"),
                    name = o.optString("name", "Custom Theme"),
                    description = o.optString("desc", "Personal GlassVibe studio theme"),
                    isDarkTheme = o.optBoolean("dark", true),
                    backgroundTopArgb = o.optLong("top", 0xFF070707),
                    backgroundMidArgb = o.optLong("mid", 0xFF171717),
                    backgroundBottomArgb = o.optLong("bot", 0xFF282828),
                    primaryAccentArgb = o.optLong("pri", 0xFF9C9C9C),
                    secondaryAccentArgb = o.optLong("sec", 0xFFA1A1A1),
                    glassStyle = GlassStyle.entries.find { it.name == o.optString("style") } ?: GlassStyle.FROSTED,
                    glassAlpha = o.optDouble("alpha", 0.24).toFloat(),
                    displayFont = FontStyleOption.entries.find { it.name == o.optString("dFont") } ?: FontStyleOption.GEOMETRIC,
                    bodyFont = FontStyleOption.entries.find { it.name == o.optString("bFont") } ?: FontStyleOption.MODERN_SANS,
                    iconStyle = IconStyleOption.entries.find { it.name == o.optString("icon") } ?: IconStyleOption.FILLED,
                    cornerRadiusDp = o.optInt("rad", 24),
                    isBuiltIn = false
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
