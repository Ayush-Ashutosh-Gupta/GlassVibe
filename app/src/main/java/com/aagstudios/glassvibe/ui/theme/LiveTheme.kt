package com.aagstudios.glassvibe.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Live theme colours for places that cannot use a composable scope, such as
 * game canvases, widget drawers and live overlay code.
 *
 * It reads the same role ladder the rest of the app uses, so a widget or a
 * game board always carries the hue of the theme the user picked.
 */
object LiveTheme {

    private val roles: ThemePaletteRoles get() = ThemeManager.activeRoles.value

    /** Main accent of the active theme. */
    val accent: Color get() = roles.accent

    /** Brighter accent used for rims and highlights. */
    val accentBright: Color get() = roles.accentBright

    /** Muted but readable text colour of the active theme. */
    val textSecondary: Color get() = roles.textSecondary

    /** Glass surface tone of the active theme. */
    val surfaceVariant: Color get() = roles.surfaceVariant

    /** Lifted glass tone of the active theme. */
    val surfaceGlow: Color get() = roles.surfaceGlow

    /** True when the active theme is a dark theme. */
    val isDark: Boolean get() = roles.isDark
}
