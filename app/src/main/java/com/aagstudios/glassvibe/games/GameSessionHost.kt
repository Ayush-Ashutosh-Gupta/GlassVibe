package com.aagstudios.glassvibe.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.aagstudios.glassvibe.ui.theme.icons.HelpOutline
import com.aagstudios.glassvibe.ui.theme.icons.VolumeOff
import com.aagstudios.glassvibe.ui.theme.icons.VolumeUp
import com.aagstudios.glassvibe.ui.theme.icons.EmojiEvents
import com.aagstudios.glassvibe.ui.theme.icons.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import com.aagstudios.glassvibe.ui.theme.icons.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.games.aqua.ColorMixingLabGame
import com.aagstudios.glassvibe.games.aqua.FillTheGlassGame
import com.aagstudios.glassvibe.games.aqua.FloatingBallMazeGame
import com.aagstudios.glassvibe.games.aqua.AquaSortDropletGame
import com.aagstudios.glassvibe.games.aqua.BubbleEscapeGame
import com.aagstudios.glassvibe.games.aqua.LiquidBalanceGame
import com.aagstudios.glassvibe.games.aqua.LiquidPourGame
import com.aagstudios.glassvibe.games.aqua.PerfectPourGame
import com.aagstudios.glassvibe.games.aqua.WaterRippleGame
import com.aagstudios.glassvibe.games.aqua.WaterSortChallengeGame
import com.aagstudios.glassvibe.games.arcade.BlockPuzzleGame
import com.aagstudios.glassvibe.games.arcade.BubblePopGame
import com.aagstudios.glassvibe.games.arcade.ColorMatchGame
import com.aagstudios.glassvibe.games.arcade.Game2048Screen
import com.aagstudios.glassvibe.games.arcade.MemoryMatchGame
import com.aagstudios.glassvibe.games.arcade.NumberMergeGame
import com.aagstudios.glassvibe.games.arcade.PipeConnectGame
import com.aagstudios.glassvibe.games.arcade.ReactionTestGame
import com.aagstudios.glassvibe.games.arcade.SlidingPuzzleGame
import com.aagstudios.glassvibe.games.arcade.SudokuMiniGame
import com.aagstudios.glassvibe.games.arcade.TicTacToeGame
import com.aagstudios.glassvibe.games.arcade.WordPuzzleGame
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.repository.GameProgressRepository
import com.aagstudios.glassvibe.ui.components.AppleGlassCard
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.tabular

@Composable
fun GameSessionHost(
    game: GameDefinition,
    physicsState: LiquidPhysicsState,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val progressVersion by GameProgressRepository.progressVersion.collectAsStateWithLifecycle()

    var difficulty by remember(game.id) { mutableStateOf(GameDifficulty.MEDIUM) }
    var currentLevel by remember(game.id) { mutableIntStateOf(1) }
    var isDailyChallenge by remember(game.id) { mutableStateOf(false) }
    var currentScore by remember(game.id) { mutableIntStateOf(0) }
    var restartToken by remember(game.id) { mutableIntStateOf(0) }
    var isPaused by remember(game.id) { mutableStateOf(false) }
    var showInstructions by remember(game.id) { mutableStateOf(false) }
    var completionResult by remember(game.id) { mutableStateOf<GameCompletionResult?>(null) }
    var roundEnded by remember(game.id, restartToken) { mutableStateOf(false) }

    var soundEnabled by remember(progressVersion) {
        mutableStateOf(GameProgressRepository.isSoundEnabled(context))
    }
    var hapticsEnabled by remember(progressVersion) {
        mutableStateOf(GameProgressRepository.isHapticsEnabled(context))
    }
    val stats = remember(game.id, progressVersion) {
        GameProgressRepository.getStats(context, game.id)
    }

    LaunchedEffect(game.id) {
        GameProgressRepository.recordGameStarted(context, game.id)
    }

    DisposableEffect(game.id) {
        GlassVibeLiveManager.startGameSession(context, game, stats.bestScore)
        onDispose {
            GlassVibeLiveManager.endGameSession(context)
        }
    }

    LaunchedEffect(game.id, currentScore, stats.bestScore, isPaused) {
        GlassVibeLiveManager.updateGameSession(
            context = context,
            gameId = game.id,
            score = currentScore,
            bestScore = maxOf(stats.bestScore, currentScore),
            isPaused = isPaused
        )
    }

    BackHandler {
        when {
            showInstructions -> showInstructions = false
            completionResult != null -> completionResult = null
            isPaused -> isPaused = false
            else -> onExit()
        }
    }

    val controller = remember(
        game.id,
        difficulty,
        currentLevel,
        isDailyChallenge,
        restartToken
    ) {
        GameController(
            difficulty = difficulty,
            level = currentLevel,
            initialPaused = isPaused || completionResult != null || showInstructions || roundEnded,
            isDailyChallenge = isDailyChallenge,
            restartToken = restartToken,
            onScoreUpdate = { currentScore = it },
            onPlaySound = { GameAudioHaptics.playSound(context, it) },
            onHaptic = { GameAudioHaptics.triggerHaptic(context, it) },
            onComplete = { result ->
                if (roundEnded || completionResult != null) return@GameController
                roundEnded = true
                currentScore = result.score
                GameProgressRepository.recordGameResult(
                    context = context,
                    gameId = game.id,
                    score = result.score,
                    levelReached = result.levelReached,
                    won = result.won,
                    isDailyChallenge = isDailyChallenge
                )
                completionResult = result
                if (result.won) {
                    GameAudioHaptics.playSound(context, GameSoundEffect.SUCCESS)
                    GameAudioHaptics.triggerHaptic(context, GameHapticType.SUCCESS_PULSE)
                }
            }
        )
    }
    controller.isPaused = isPaused || completionResult != null || showInstructions || roundEnded

    val isDark = MaterialTheme.colorScheme.background.red < 0.5f
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val accentLum = game.primaryAccent.red * 0.299f + game.primaryAccent.green * 0.587f + game.primaryAccent.blue * 0.114f
    val onPrimaryAccent = if (accentLum > 0.52f) Color(0xFF070707) else Color.White
    val controlPillBg = if (isDark) Color(0xFF202020).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.94f)
    val controlPillBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFF171717).copy(alpha = 0.12f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = controlPillBg,
                        border = BorderStroke(GlassTokens.ThinStroke, controlPillBorder),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onExit,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("game_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Arcade",
                                tint = textPrimary
                            )
                        }
                    }
                    Column(modifier = Modifier.padding(start = 10.dp)) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = game.categoryBadge.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = game.primaryAccent
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = controlPillBg,
                        border = BorderStroke(GlassTokens.ThinStroke, controlPillBorder),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = { showInstructions = true },
                            modifier = Modifier.fillMaxSize().testTag("game_help_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "Instructions",
                                tint = textPrimary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (soundEnabled) game.primaryAccent.copy(alpha = if (isDark) 0.16f else 0.12f) else controlPillBg,
                        border = BorderStroke(
                            GlassTokens.ThinStroke,
                            if (soundEnabled) game.primaryAccent.copy(alpha = 0.42f) else controlPillBorder
                        ),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val next = !soundEnabled
                                soundEnabled = next
                                GameProgressRepository.setSoundEnabled(context, next)
                            },
                            modifier = Modifier.fillMaxSize().testTag("game_sound_button")
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Toggle Sound",
                                tint = if (soundEnabled) game.primaryAccent else textSecondary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = controlPillBg,
                        border = BorderStroke(GlassTokens.ThinStroke, controlPillBorder),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = { isPaused = !isPaused },
                            modifier = Modifier.fillMaxSize().testTag("game_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (isPaused) "Resume" else "Pause",
                                tint = textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Score / Best / Level HUD
            AppleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = GlassTokens.RadiusCard,
                accentTint = game.primaryAccent,
                elevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HudMetric("SCORE", currentScore.toString(), game.primaryAccent, textSecondary)
                        HudMetric("BEST", maxOf(stats.bestScore, currentScore).toString(), textPrimary, textSecondary)
                        if (game.supportsLevels) {
                            HudMetric("LEVEL", "$currentLevel", game.secondaryAccent, textSecondary)
                        }
                        Surface(
                            shape = CircleShape,
                            color = controlPillBg,
                            border = BorderStroke(GlassTokens.ThinStroke, controlPillBorder),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    currentScore = 0
                                    completionResult = null
                                    roundEnded = false
                                    isPaused = false
                                    restartToken++
                                },
                                modifier = Modifier.fillMaxSize().testTag("game_restart_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Restart Game",
                                    tint = textPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    if (game.supportsDifficulty || game.supportsDailyChallenge) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (game.supportsDifficulty) {
                                GameDifficulty.entries.forEach { d ->
                                    val selected = difficulty == d
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) {
                                            game.primaryAccent.copy(alpha = if (isDark) 0.22f else 0.16f)
                                        } else {
                                            textPrimary.copy(alpha = 0.05f)
                                        },
                                        border = BorderStroke(
                                            GlassTokens.Hairline,
                                            if (selected) game.primaryAccent.copy(alpha = 0.58f) else controlPillBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (difficulty != d) {
                                                    difficulty = d
                                                    currentScore = 0
                                                    completionResult = null
                                                    roundEnded = false
                                                    isPaused = false
                                                    restartToken++
                                                }
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = d.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) game.primaryAccent else textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                            if (game.supportsDailyChallenge) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDailyChallenge) {
                                        game.primaryAccent.copy(alpha = if (isDark) 0.22f else 0.16f)
                                    } else {
                                        textPrimary.copy(alpha = 0.05f)
                                    },
                                    border = BorderStroke(
                                        GlassTokens.Hairline,
                                        if (isDailyChallenge) game.primaryAccent.copy(alpha = 0.58f) else controlPillBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            isDailyChallenge = !isDailyChallenge
                                            currentScore = 0
                                            completionResult = null
                                            roundEnded = false
                                            isPaused = false
                                            restartToken++
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isDailyChallenge) "Daily Mode Active" else "Classic Mode (Tap for Daily)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDailyChallenge) game.primaryAccent else textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Active game surface
            Surface(
                shape = RoundedCornerShape(GlassTokens.RadiusShell),
                color = Color.Transparent,
                border = BorderStroke(
                    GlassTokens.ThinStroke,
                    if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF171717).copy(alpha = 0.10f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    game.primaryAccent.copy(alpha = if (isDark) 0.10f else 0.06f),
                                    if (isDark) Color(0xFF111111).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.45f)
                                )
                            )
                        )
                ) {
                    RenderGameStage(
                        gameId = game.id,
                        controller = controller,
                        physicsState = physicsState
                    )

                // Non-blocking bottom bar if user dismissed completion modal to inspect the board
                if (roundEnded && completionResult == null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, game.primaryAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Round finished",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    currentScore = 0
                                    roundEnded = false
                                    restartToken++
                                }
                            ) {
                                Text("Play Again")
                            }
                        }
                    }
                }

                    // Pause Overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isPaused && completionResult == null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.72f))
                                .clickable(enabled = true) { },
                            contentAlignment = Alignment.Center
                        ) {
                            AppleGlassCard(
                                cornerRadius = GlassTokens.RadiusShell,
                                accentTint = game.primaryAccent,
                                elevation = 16.dp,
                                modifier = Modifier.padding(24.dp).widthIn(max = 380.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Game Paused",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                    Text(
                                        text = game.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textSecondary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val next = !soundEnabled
                                                soundEnabled = next
                                                GameProgressRepository.setSoundEnabled(context, next)
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(
                                                if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (soundEnabled) "Sound On" else "Muted")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val next = !hapticsEnabled
                                                hapticsEnabled = next
                                                GameProgressRepository.setHapticsEnabled(context, next)
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Vibration,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (hapticsEnabled) "Haptics" else "No Vib")
                                        }
                                    }
                                    Button(
                                        onClick = { isPaused = false },
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = game.primaryAccent,
                                            contentColor = onPrimaryAccent
                                        )
                                    ) {
                                        Text("Resume", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            isPaused = false
                                            roundEnded = false
                                            currentScore = 0
                                            restartToken++
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("Restart")
                                    }
                                    TextButton(onClick = onExit) {
                                        Text("Exit to Arcade")
                                    }
                                }
                            }
                        }
                    }

                    // Completion / Game Over Overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = completionResult != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val res = completionResult
                        if (res != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.74f))
                                    .clickable(enabled = true) { },
                                contentAlignment = Alignment.Center
                            ) {
                                AppleGlassCard(
                                    cornerRadius = GlassTokens.RadiusHero,
                                    accentTint = game.primaryAccent,
                                    elevation = 18.dp,
                                    modifier = Modifier.padding(22.dp).widthIn(max = 390.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .background(game.primaryAccent.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.EmojiEvents,
                                                contentDescription = null,
                                                tint = game.primaryAccent,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                        Text(
                                            text = if (res.won) "Stage Complete!" else "Round Finished",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary
                                        )
                                        Text(
                                            text = res.summary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = textSecondary
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("SCORE", style = MaterialTheme.typography.labelSmall, color = textSecondary)
                                                Text(
                                                    "${res.score}",
                                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                                    color = game.primaryAccent,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("BEST", style = MaterialTheme.typography.labelSmall, color = textSecondary)
                                                Text(
                                                    "${stats.bestScore}",
                                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                                    fontWeight = FontWeight.Bold,
                                                    color = textPrimary
                                                )
                                            }
                                        }
                                        if (res.canAdvanceLevel) {
                                            Button(
                                                onClick = {
                                                    currentLevel++
                                                    completionResult = null
                                                    roundEnded = false
                                                    restartToken++
                                                },
                                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = game.primaryAccent,
                                                    contentColor = onPrimaryAccent
                                                )
                                            ) {
                                                Text("Next Level (${currentLevel + 1})", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                completionResult = null
                                                roundEnded = false
                                                currentScore = 0
                                                restartToken++
                                            },
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                            colors = if (res.canAdvanceLevel) {
                                                ButtonDefaults.buttonColors(
                                                    containerColor = textPrimary.copy(alpha = 0.12f),
                                                    contentColor = textPrimary
                                                )
                                            } else {
                                                ButtonDefaults.buttonColors(
                                                    containerColor = game.primaryAccent,
                                                    contentColor = onPrimaryAccent
                                                )
                                            }
                                        ) {
                                            Text("Play Again", fontWeight = FontWeight.SemiBold)
                                        }
                                        TextButton(onClick = onExit) {
                                            Text("Back to Hub")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInstructions) {
        AlertDialog(
            onDismissRequest = { showInstructions = false },
            title = { Text("How to Play ${game.title}") },
            text = { Text(game.instructions) },
            confirmButton = {
                TextButton(onClick = { showInstructions = false }) {
                    Text("Got it")
                }
            }
        )
    }
}

@Composable
private fun HudMetric(label: String, value: String, valueColor: Color, labelColor: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun RenderGameStage(
    gameId: String,
    controller: GameController,
    physicsState: LiquidPhysicsState
) {
    when (gameId) {
        "game_2048" -> Game2048Screen(controller)
        "game_memory" -> MemoryMatchGame(controller)
        "game_sliding" -> SlidingPuzzleGame(controller)
        "game_tictactoe" -> TicTacToeGame(controller)
        "game_reaction" -> ReactionTestGame(controller)
        "game_colormatch" -> ColorMatchGame(controller)
        "game_bubblepop" -> BubblePopGame(controller)
        "game_sudoku" -> SudokuMiniGame(controller)
        "game_word" -> WordPuzzleGame(controller)
        "game_blocks" -> BlockPuzzleGame(controller)
        "game_pipes" -> PipeConnectGame(controller)
        "game_nummerge" -> NumberMergeGame(controller)
        "aqua_water_sort" -> WaterSortChallengeGame(controller)
        "aqua_liquid_pour" -> LiquidPourGame(controller)
        "aqua_fill_glass" -> FillTheGlassGame(controller)
        "aqua_color_mix" -> ColorMixingLabGame(controller)
        "aqua_water_ripple" -> WaterRippleGame(controller)
        "aqua_ball_maze" -> FloatingBallMazeGame(controller, physicsState)
        "aqua_liquid_balance" -> LiquidBalanceGame(controller)
        "aqua_bubble_escape" -> BubbleEscapeGame(controller, physicsState)
        "aqua_sort_layers" -> AquaSortDropletGame(controller)
        "aqua_perfect_pour" -> PerfectPourGame(controller)
    }
}
