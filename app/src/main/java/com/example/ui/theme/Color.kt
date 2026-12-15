package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Crystal Glass monochrome palette.
 * One shared scale from near-black to near-white. Every screen, game and
 * widget draws its colours from these grey steps only. No coloured accent
 * exists anywhere in the app.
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

// Legacy names kept so every call site keeps working, now bound to grey steps.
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
