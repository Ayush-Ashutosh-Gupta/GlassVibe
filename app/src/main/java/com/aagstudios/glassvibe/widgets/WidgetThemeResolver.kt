package com.aagstudios.glassvibe.widgets

import android.content.Context
import android.content.res.Configuration
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.ui.theme.AppThemeChoice
import com.aagstudios.glassvibe.ui.theme.ThemeManager

/**
 * Resolves the active theme for launcher widgets directly from the saved theme
 * preferences and the current system night setting. Widgets rebuild outside the
 * activity process, so they cannot rely on the in-memory theme flows alone.
 */
object WidgetThemeResolver {

    private const val PREFS_NAME = "glassvibe_theme_studio"
    private const val KEY_PALETTE_ID = "palette_id"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_CUSTOM_ACCENT = "custom_accent_argb"
    private const val KEY_CUSTOM_SECONDARY = "custom_secondary_argb"

    data class ResolvedTheme(
        val paletteId: String,
        val isDark: Boolean,
        val customAccentArgb: Long?,
        val customSecondaryArgb: Long?
    )

    fun resolve(context: Context): ResolvedTheme {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val validIds = AppThemeChoice.entries.map { it.paletteId }.toSet()
        val paletteId = prefs.getString(KEY_PALETTE_ID, null)
            ?.takeIf { it in validIds }
            ?: AppThemeChoice.VIOLET.paletteId
        val mode = prefs.getString(KEY_THEME_MODE, null)?.uppercase()
        val systemDark = isSystemDark(context)
        val isDark = when (mode) {
            "LIGHT" -> false
            "DARK" -> true
            else -> systemDark
        }
        val accent = prefs.getString(KEY_CUSTOM_ACCENT, null)?.toLongOrNull()
        val secondary = prefs.getString(KEY_CUSTOM_SECONDARY, null)?.toLongOrNull()
        return ResolvedTheme(
            paletteId = paletteId,
            isDark = isDark,
            customAccentArgb = accent,
            customSecondaryArgb = secondary
        )
    }

    fun stamp(context: Context, base: WidgetCustomization): WidgetCustomization {
        val theme = resolve(context)
        return base.copy(
            paletteId = theme.paletteId,
            isDarkGlass = theme.isDark,
            customAccentArgb = theme.customAccentArgb,
            customSecondaryArgb = theme.customSecondaryArgb
        )
    }

    fun isSystemDark(context: Context): Boolean {
        return try {
            val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            uiMode == Configuration.UI_MODE_NIGHT_YES
        } catch (_: Exception) {
            false
        }
    }

    fun defaultTheme(): ResolvedTheme = ResolvedTheme(
        paletteId = AppThemeChoice.VIOLET.paletteId,
        isDark = true,
        customAccentArgb = null,
        customSecondaryArgb = null
    )
}
