package com.example.ui.theme

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.model.CustomThemeSpec
import com.example.model.GlassStyle
import com.example.model.IconStyleOption
import com.example.model.PerformanceMode
import com.example.model.WidgetCustomization
import com.example.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class GlassmorphicPresetId(val displayName: String) {
    FROSTED_MIDNIGHT("Midnight Glass"),
    OCEAN_DEPTH("Aqua Dreams"),
    ELECTRIC_NEON("Neon Arcade"),
    CYBER_SUNSET("Sunset Studio"),
    EMERALD_AURORA("Cosmic Aurora")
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
                Color(0xFF030712),
                Color(0xFF0F172A),
                Color(0xFF1E293B)
            ),
            accentGlow = Color(0xFF38BDF8),
            specularRimColor = Color(0xFFF8FAFC),
            liquidPrimaryColor = Color(0xFF0284C7),
            liquidSecondaryColor = Color(0xFF38BDF8)
        ),
        GlassmorphicThemePreset(
            id = GlassmorphicPresetId.OCEAN_DEPTH,
            name = "Aqua Dreams",
            description = "Abyssal marine frosted glass with bioluminescent cyan caustics and aquamarine flow",
            tintIndex = 4,
            glassAlpha = 0.22f,
            borderOpacity = 0.65f,
            glowIntensity = 0.85f,
            backgroundGradient = listOf(
                Color(0xFF021B2B),
                Color(0xFF042F2E),
                Color(0xFF0B192C)
            ),
            accentGlow = Color(0xFF22D3EE),
            specularRimColor = Color(0xFF67E8F9),
            liquidPrimaryColor = Color(0xFF0891B2),
            liquidSecondaryColor = Color(0xFF67E8F9)
        ),
        GlassmorphicThemePreset(
            id = GlassmorphicPresetId.ELECTRIC_NEON,
            name = "Neon Arcade",
            description = "High-voltage ultraviolet and cyber magenta glass with radiant electric bloom",
            tintIndex = 2,
            glassAlpha = 0.24f,
            borderOpacity = 0.75f,
            glowIntensity = 0.90f,
            backgroundGradient = listOf(
                Color(0xFF18032B),
                Color(0xFF3B0764),
                Color(0xFF0F172A)
            ),
            accentGlow = Color(0xFFA78BFA),
            specularRimColor = Color(0xFFF472B6),
            liquidPrimaryColor = Color(0xFF7C3AED),
            liquidSecondaryColor = Color(0xFFC084FC)
        ),
        GlassmorphicThemePreset(
            id = GlassmorphicPresetId.CYBER_SUNSET,
            name = "Sunset Studio",
            description = "Warm amber and twilight coral frosted glass with vibrant horizon glow",
            tintIndex = 6,
            glassAlpha = 0.22f,
            borderOpacity = 0.65f,
            glowIntensity = 0.80f,
            backgroundGradient = listOf(
                Color(0xFF1C0A00),
                Color(0xFF3A1010),
                Color(0xFF0F172A)
            ),
            accentGlow = Color(0xFFFF8A65),
            specularRimColor = Color(0xFFFFCCBC),
            liquidPrimaryColor = Color(0xFFE64A19),
            liquidSecondaryColor = Color(0xFFFFAB91)
        ),
        GlassmorphicThemePreset(
            id = GlassmorphicPresetId.EMERALD_AURORA,
            name = "Cosmic Aurora",
            description = "Luminous jade and neon mint glass with cosmic polar particle highlights",
            tintIndex = 1,
            glassAlpha = 0.20f,
            borderOpacity = 0.70f,
            glowIntensity = 0.85f,
            backgroundGradient = listOf(
                Color(0xFF022C22),
                Color(0xFF064E3B),
                Color(0xFF030712)
            ),
            accentGlow = Color(0xFF34D399),
            specularRimColor = Color(0xFFA7F3D0),
            liquidPrimaryColor = Color(0xFF059669),
            liquidSecondaryColor = Color(0xFF10B981)
        )
    )

    val builtInThemes = listOf(
        CustomThemeSpec(
            id = "theme_frosted_midnight",
            name = "Midnight Glass",
            description = "Signature deep obsidian sapphire glass with crisp icy rim highlights",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF030712,
            backgroundMidArgb = 0xFF0F172A,
            backgroundBottomArgb = 0xFF1E293B,
            primaryAccentArgb = 0xFF38BDF8,
            secondaryAccentArgb = 0xFF22D3EE,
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
            backgroundTopArgb = 0xFF0B0F17,
            backgroundMidArgb = 0xFF1E293B,
            backgroundBottomArgb = 0xFF334155,
            primaryAccentArgb = 0xFFE2E8F0,
            secondaryAccentArgb = 0xFF94A3B8,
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
            backgroundTopArgb = 0xFFE0F2FE,
            backgroundMidArgb = 0xFFF8FAFC,
            backgroundBottomArgb = 0xFFE2E8F0,
            primaryAccentArgb = 0xFF0284C7,
            secondaryAccentArgb = 0xFF38BDF8,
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
            name = "Sunset Studio",
            description = "Warm sunset coral embers suspended inside twilight smoked glass",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF1C0A00,
            backgroundMidArgb = 0xFF3A1010,
            backgroundBottomArgb = 0xFF0F172A,
            primaryAccentArgb = 0xFFFF8A65,
            secondaryAccentArgb = 0xFFFBBF24,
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
            backgroundTopArgb = 0xFFFDF2F8,
            backgroundMidArgb = 0xFFF3E8FF,
            backgroundBottomArgb = 0xFFE0F2FE,
            primaryAccentArgb = 0xFF8B5CF6,
            secondaryAccentArgb = 0xFFF43F5E,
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
            name = "Neon Arcade",
            description = "Ultraviolet cyber glow paired with crisp arcade monospace telemetry",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF18032B,
            backgroundMidArgb = 0xFF3B0764,
            backgroundBottomArgb = 0xFF0F172A,
            primaryAccentArgb = 0xFFA78BFA,
            secondaryAccentArgb = 0xFFF472B6,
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
            backgroundMidArgb = 0xFF111115,
            backgroundBottomArgb = 0xFF1C1C22,
            primaryAccentArgb = 0xFFF8FAFC,
            secondaryAccentArgb = 0xFF94A3B8,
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
            name = "Aqua Dreams",
            description = "Abyssal marine glass with glowing aqua and seafoam reflections",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF021B2B,
            backgroundMidArgb = 0xFF042F2E,
            backgroundBottomArgb = 0xFF0B192C,
            primaryAccentArgb = 0xFF22D3EE,
            secondaryAccentArgb = 0xFF10B981,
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
            name = "Cosmic Aurora",
            description = "Polar emerald shimmer shifting into deep cosmic indigo",
            isDarkTheme = true,
            backgroundTopArgb = 0xFF022C22,
            backgroundMidArgb = 0xFF064E3B,
            backgroundBottomArgb = 0xFF0F172A,
            primaryAccentArgb = 0xFF34D399,
            secondaryAccentArgb = 0xFF38BDF8,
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
            backgroundTopArgb = 0xFFDBEAFE,
            backgroundMidArgb = 0xFFEFF6FF,
            backgroundBottomArgb = 0xFFE0F2FE,
            primaryAccentArgb = 0xFF2563EB,
            secondaryAccentArgb = 0xFF06B6D4,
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
        applyThemeInternal(found.copy(isDarkTheme = savedDark))
    }

    fun setPerformanceMode(context: Context, mode: PerformanceMode) {
        _performanceMode.value = mode
        UserPreferencesRepository.setPerformanceMode(context, mode)
    }

    fun allAvailableThemes(): List<CustomThemeSpec> = builtInThemes + _customThemes.value

    fun setDarkMode(context: Context?, dark: Boolean) {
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
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putBoolean(KEY_IS_DARK, dark)
            ?.putString(KEY_ACTIVE_THEME_ID, nextTheme.id)
            ?.apply()
    }

    fun applyThemeSpec(context: Context?, theme: CustomThemeSpec) {
        _isDarkMode.value = theme.isDarkTheme
        applyThemeInternal(theme)
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
            ?.putString(KEY_ACTIVE_THEME_ID, theme.id)
            ?.putBoolean(KEY_IS_DARK, theme.isDarkTheme)
            ?.apply()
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
        val tints = com.example.model.GlassTintPalettes.tints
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
                    backgroundTopArgb = o.optLong("top", 0xFF030712),
                    backgroundMidArgb = o.optLong("mid", 0xFF0F172A),
                    backgroundBottomArgb = o.optLong("bot", 0xFF1E293B),
                    primaryAccentArgb = o.optLong("pri", 0xFF38BDF8),
                    secondaryAccentArgb = o.optLong("sec", 0xFF22D3EE),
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
