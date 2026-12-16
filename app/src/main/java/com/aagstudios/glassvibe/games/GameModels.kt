package com.aagstudios.glassvibe.games

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class GameSection(val title: String, val subtitle: String) {
    ARCADE("Arcade", "12 Classic & Brain Mini-Games"),
    AQUA_ARCADE("Aqua Arcade", "10 Liquid & Water Physics Games")
}

enum class GameDifficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

data class GameDefinition(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryBadge: String,
    val section: GameSection,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val instructions: String,
    val supportsDifficulty: Boolean = true,
    val supportsLevels: Boolean = false,
    val supportsDailyChallenge: Boolean = false,
    val usesSensors: Boolean = false,
    val isFeatured: Boolean = false
)

data class GameCompletionResult(
    val score: Int,
    val levelReached: Int,
    val won: Boolean,
    val summary: String,
    val canAdvanceLevel: Boolean = false
)

@Stable
class GameController(
    val difficulty: GameDifficulty,
    val level: Int,
    initialPaused: Boolean = false,
    val isDailyChallenge: Boolean,
    val restartToken: Int,
    val onScoreUpdate: (Int) -> Unit,
    val onPlaySound: (GameSoundEffect) -> Unit,
    val onHaptic: (GameHapticType) -> Unit,
    val onComplete: (GameCompletionResult) -> Unit
) {
    var isPaused: Boolean by mutableStateOf(initialPaused)
}

@Stable
data class GameThemePalette(
    val isDark: Boolean,
    val boardBg: Color,
    val cellBg: Color,
    val cellBgAlt: Color,
    val cellBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val canvasDeepBg: Color
)

@Composable
fun rememberGameThemePalette(): GameThemePalette {
    val bg = MaterialTheme.colorScheme.background
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVar = MaterialTheme.colorScheme.onSurfaceVariant
    val isDark = (bg.red * 0.299f + bg.green * 0.587f + bg.blue * 0.114f) < 0.5f
    return remember(isDark, onSurface, onSurfaceVar) {
        if (isDark) {
            GameThemePalette(
                isDark = true,
                boardBg = Color.White.copy(alpha = 0.07f),
                cellBg = Color.White.copy(alpha = 0.08f),
                cellBgAlt = Color.White.copy(alpha = 0.14f),
                cellBorder = Color.White.copy(alpha = 0.22f),
                textPrimary = onSurface,
                textSecondary = onSurfaceVar,
                canvasDeepBg = Color(0xFF15101F).copy(alpha = 0.78f)
            )
        } else {
            GameThemePalette(
                isDark = false,
                boardBg = Color(0xFF1E1430).copy(alpha = 0.06f),
                cellBg = Color.White.copy(alpha = 0.78f),
                cellBgAlt = Color(0xFFEDE7F6).copy(alpha = 0.88f),
                cellBorder = Color(0xFF2A1C46).copy(alpha = 0.15f),
                textPrimary = onSurface,
                textSecondary = onSurfaceVar,
                canvasDeepBg = Color(0xFF2A2040).copy(alpha = 0.90f)
            )
        }
    }
}

enum class GameSoundEffect {
    TAP,
    MERGE,
    SUCCESS,
    SPLASH,
    FAIL
}

enum class GameHapticType {
    LIGHT_TAP,
    MEDIUM_IMPACT,
    SUCCESS_PULSE,
    ERROR_BUZZ
}
