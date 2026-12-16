package com.aagstudios.glassvibe.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.VolumeOff
import com.aagstudios.glassvibe.ui.theme.icons.VolumeUp
import com.aagstudios.glassvibe.ui.theme.icons.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import com.aagstudios.glassvibe.ui.theme.icons.EmojiEvents
import com.aagstudios.glassvibe.ui.theme.icons.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import com.aagstudios.glassvibe.ui.theme.icons.Sensors
import com.aagstudios.glassvibe.ui.theme.icons.SportsEsports
import com.aagstudios.glassvibe.ui.theme.icons.Vibration
import com.aagstudios.glassvibe.ui.theme.icons.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.games.GameDefinition
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.games.GameSection
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.model.PerformanceMode
import com.aagstudios.glassvibe.repository.AchievementsRepository
import com.aagstudios.glassvibe.repository.GameProgressRepository
import com.aagstudios.glassvibe.repository.GameStatsRecord
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.components.AppleGlassCard
import com.aagstudios.glassvibe.ui.components.GlassActionChip
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.tabular
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.HapticHelper
import kotlin.math.PI
import kotlin.math.sin

enum class ArcadeHubSectionFilter(val label: String) {
    ALL("All (22)"),
    ARCADE("Classic (12)"),
    AQUA("Aqua (10)")
}

enum class ArcadeCategoryFilter(val label: String) {
    ALL("All"),
    BRAIN("Brain"),
    PUZZLE("Puzzle"),
    REFLEX("Reflex"),
    FLUID("Fluid")
}

@Composable
fun ArcadeHubScreen(
    initialSectionFilter: ArcadeHubSectionFilter = ArcadeHubSectionFilter.ALL,
    onLaunchGame: (GameDefinition) -> Unit,
    onPinGamesWidget: () -> Unit
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val progressVersion by GameProgressRepository.progressVersion.collectAsStateWithLifecycle()
    val dataVersion by UserPreferencesRepository.dataVersion.collectAsStateWithLifecycle()
    val perfMode by ThemeManager.performanceMode.collectAsStateWithLifecycle()
    val allStats = remember(progressVersion) { GameProgressRepository.getAllStats(context) }
    val soundOn = remember(progressVersion) { GameProgressRepository.isSoundEnabled(context) }
    val hapticsOn = remember(progressVersion) { GameProgressRepository.isHapticsEnabled(context) }
    val todayKey = remember { GameProgressRepository.todayDateKey() }
    val streak = remember(dataVersion, progressVersion) { UserPreferencesRepository.getDailyStreak(context) }
    val achievements = remember(dataVersion, progressVersion) { AchievementsRepository.getAchievements(context) }
    val unlockedCount = remember(achievements) { achievements.count { it.unlocked } }

    var sectionFilter by remember(initialSectionFilter) { mutableStateOf(initialSectionFilter) }
    var categoryFilter by remember { mutableStateOf(ArcadeCategoryFilter.ALL) }

    val recentGameIds = remember(progressVersion) { GameProgressRepository.getRecentlyPlayedGameIds(context, 6) }
    val recentGames = remember(recentGameIds) { recentGameIds.mapNotNull { GameRegistry.findById(it) } }
    val dailyGames = remember {
        listOfNotNull(
            GameRegistry.findById("game_sudoku"),
            GameRegistry.findById("game_word")
        )
    }

    val displayedGames = remember(sectionFilter, categoryFilter) {
        val bySection = when (sectionFilter) {
            ArcadeHubSectionFilter.ALL -> GameRegistry.allGames
            ArcadeHubSectionFilter.ARCADE -> GameRegistry.arcadeGames
            ArcadeHubSectionFilter.AQUA -> GameRegistry.aquaGames
        }
        when (categoryFilter) {
            ArcadeCategoryFilter.ALL -> bySection
            ArcadeCategoryFilter.BRAIN -> bySection.filter {
                it.categoryBadge.contains("Logic", true) ||
                    it.categoryBadge.contains("Memory", true) ||
                    it.categoryBadge.contains("Daily", true) ||
                    it.categoryBadge.contains("Strategy", true) ||
                    it.id == "game_nummerge"
            }
            ArcadeCategoryFilter.PUZZLE -> bySection.filter {
                it.categoryBadge.contains("Puzzle", true) ||
                    it.categoryBadge.contains("Word", true) ||
                    it.categoryBadge.contains("Logic", true) ||
                    it.categoryBadge.contains("Riddle", true) ||
                    it.categoryBadge.contains("Hydraulics", true) ||
                    it.categoryBadge.contains("Alchemy", true) ||
                    it.id == "game_blocks" ||
                    it.id == "game_sudoku"
            }
            ArcadeCategoryFilter.REFLEX -> bySection.filter {
                it.categoryBadge.contains("Reflex", true) ||
                    it.categoryBadge.contains("Speed", true) ||
                    it.categoryBadge.contains("Action", true) ||
                    it.categoryBadge.contains("Flow", true) ||
                    it.categoryBadge.contains("Precision", true) ||
                    it.categoryBadge.contains("Zen", true)
            }
            ArcadeCategoryFilter.FLUID -> bySection.filter { it.section == GameSection.AQUA_ARCADE }
        }
    }

    val liveState by GlassVibeLiveManager.liveState.collectAsStateWithLifecycle()
    val topClearance = if (liveState.isPillEnabled) 52.dp else 10.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("arcade_hub_screen")
    ) {
        val cols = if (maxWidth >= 700.dp) 3 else if (maxWidth >= 480.dp) 2 else 1
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.TopCenter)
                .testTag("arcade_hub_grid"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(cols) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "ARCADE & FLUID LAB",
                                color = palette.primaryAccent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                "Glass Arcade",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                letterSpacing = (-0.5).sp
                            )
                            Text(
                                "22 Free Offline & Aqua Physics Games • Zero Ads",
                                color = palette.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ToggleAudioChip(
                                icon = if (soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                active = soundOn,
                                label = "SFX"
                            ) {
                                GameProgressRepository.setSoundEnabled(context, !soundOn)
                                HapticHelper.tick(context)
                            }
                            ToggleAudioChip(
                                icon = Icons.Default.Vibration,
                                active = hapticsOn,
                                label = "Haptics"
                            ) {
                                GameProgressRepository.setHapticsEnabled(context, !hapticsOn)
                            }
                        }
                    }

                    // Frosted Segmented Track
                    val trackBg = if (palette.isDark) GlassTokens.ObsidianBase.copy(alpha = 0.85f) else palette.chipSurface.copy(alpha = 0.85f)
                    val trackBorder = if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF171717).copy(alpha = 0.08f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                            .background(trackBg)
                            .border(GlassTokens.Hairline, trackBorder, RoundedCornerShape(GlassTokens.RadiusPill))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ArcadeHubSectionFilter.entries.forEach { sec ->
                            val sel = sectionFilter == sec
                            val bg by animateColorAsState(
                                targetValue = if (sel) {
                                    if (palette.isDark) palette.primaryAccent.copy(alpha = 0.24f) else Color.White
                                } else Color.Transparent,
                                label = "arcade_seg_bg_${sec.name}"
                            )
                            val stroke by animateColorAsState(
                                targetValue = if (sel) palette.primaryAccent.copy(alpha = 0.50f) else Color.Transparent,
                                label = "arcade_seg_border_${sec.name}"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 38.dp)
                                    .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                    .background(bg)
                                    .border(GlassTokens.ThinStroke, stroke, RoundedCornerShape(GlassTokens.RadiusPill))
                                    .clickable {
                                        sectionFilter = sec
                                        HapticHelper.click(context)
                                    }
                                    .padding(vertical = 8.dp)
                                    .testTag("arcade_section_${sec.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    sec.label,
                                    color = if (sel) (if (palette.isDark) Color.White else palette.primaryAccent) else palette.textSecondary,
                                    style = LocalTextStyle.current.tabular(),
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Category Filter Chips
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArcadeCategoryFilter.entries.forEach { cat ->
                            GlassActionChip(
                                label = cat.label,
                                accent = palette.secondaryAccent,
                                selected = categoryFilter == cat,
                                onClick = {
                                    categoryFilter = cat
                                    HapticHelper.tick(context)
                                }
                            )
                        }
                    }

                    if (sectionFilter != ArcadeHubSectionFilter.ARCADE) {
                        AquaAnimatedBanner(
                            gameCount = GameRegistry.aquaGames.size,
                            reducedMotion = perfMode == PerformanceMode.REDUCED_MOTION,
                            onPinAquaWidget = onPinGamesWidget
                        )
                    }

                    // Streak & Achievements Summary Strip
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = GlassTokens.RadiusTile,
                        elevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    "Streak ${streak.currentStreak}d (Best ${streak.bestStreak}d)",
                                    color = palette.textPrimary,
                                    style = LocalTextStyle.current.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                Text(
                                    "$unlockedCount/${achievements.size} Badges",
                                    color = palette.textSecondary,
                                    style = LocalTextStyle.current.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Daily Challenge Spotlight
                    if (dailyGames.isNotEmpty()) {
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = GlassTokens.RadiusCard,
                            accentTint = palette.secondaryAccent,
                            elevation = 4.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Text(
                                    "DAILY CHALLENGE SPOTLIGHT",
                                    color = palette.secondaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    letterSpacing = 1.sp
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    dailyGames.forEach { dg ->
                                        val done = (allStats[dg.id]?.dailyCompletedDate == todayKey)
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(GlassTokens.RadiusControl))
                                                .background(palette.chipSurface)
                                                .border(GlassTokens.Hairline, dg.primaryAccent.copy(alpha = 0.34f), RoundedCornerShape(GlassTokens.RadiusControl))
                                                .clickable {
                                                    HapticHelper.click(context)
                                                    onLaunchGame(dg)
                                                }
                                                .padding(11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(dg.title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                                                Text(
                                                    if (done) "Completed ✓" else "Daily Ready",
                                                    color = if (done) palette.textSecondary else palette.secondaryAccent,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Icon(Icons.Default.PlayArrow, contentDescription = "Play ${dg.title}", tint = dg.primaryAccent, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Recently Played Strip
                    if (recentGames.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recentGames.forEach { rg ->
                                GlassActionChip(
                                    label = rg.title,
                                    icon = Icons.Default.PlayArrow,
                                    accent = rg.primaryAccent,
                                    onClick = {
                                        HapticHelper.click(context)
                                        onLaunchGame(rg)
                                    }
                                )
                            }
                        }
                    }

                    // Pin Games Widget CTA
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = GlassTokens.RadiusTile,
                        accentTint = palette.secondaryAccent,
                        elevation = 3.dp,
                        onClick = {
                            HapticHelper.click(context)
                            onPinGamesWidget()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.SportsEsports, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("Playable Home-Screen Game Widgets", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("Pin Tic-Tac-Toe, Sudoku, Memory, Water Sort & Reaction directly to home screen", color = palette.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Discover", color = palette.secondaryAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            items(displayedGames, key = { it.id }) { game ->
                val stats = allStats[game.id] ?: GameStatsRecord(game.id)
                GameHubCard(
                    game = game,
                    stats = stats,
                    dailyDoneToday = stats.dailyCompletedDate == todayKey,
                    isAquaStyle = game.section == GameSection.AQUA_ARCADE,
                    onPlay = {
                        if (game.section == GameSection.AQUA_ARCADE) HapticHelper.splash(context) else HapticHelper.click(context)
                        onLaunchGame(game)
                    }
                )
            }
        }
    }
}

@Composable
fun AquaArcadeHubScreen(
    onLaunchGame: (GameDefinition) -> Unit,
    onPinAquaWidget: () -> Unit
) {
    ArcadeHubScreen(
        initialSectionFilter = ArcadeHubSectionFilter.AQUA,
        onLaunchGame = onLaunchGame,
        onPinGamesWidget = onPinAquaWidget
    )
}

@Composable
private fun AquaAnimatedBanner(
    gameCount: Int,
    reducedMotion: Boolean = false,
    onPinAquaWidget: () -> Unit
) {
    val palette = rememberGlassUiPalette()
    // Read the wave phase only inside the Canvas draw phase: reading it in
    // composition recomposed this whole banner (and its text) every frame.
    val wavePath = remember { Path() }
    val bannerBrush = remember(palette) {
        Brush.linearGradient(
            if (palette.isDark) listOf(palette.cardSurface, palette.chipSurface, palette.cardSurface)
            else listOf(palette.cardSurface, palette.chipSurface, palette.cardSurface)
        )
    }
    val animState = if (reducedMotion) null else rememberInfiniteTransition(label = "aqua_wave")
        .animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GlassTokens.RadiusShell))
            .background(bannerBrush)
            .border(GlassTokens.ThinStroke, palette.primaryAccent.copy(alpha = 0.40f), RoundedCornerShape(GlassTokens.RadiusShell))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val phase = animState?.value ?: 0.5f
            val path = wavePath.apply { reset() }
            val h = size.height
            val w = size.width
            path.moveTo(0f, h * 0.72f)
            var x = 0f
            while (x <= w) {
                val y = h * 0.72f + sin(phase + (x / w) * 6.5f) * 10f
                path.lineTo(x, y)
                x += 12f
            }
            path.lineTo(w, h)
            path.lineTo(0f, h)
            path.close()
            drawPath(
                path = path,
                color = palette.primaryAccent.copy(alpha = if (palette.isDark) 0.16f else 0.22f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.primaryAccent.copy(alpha = 0.20f))
                            .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.40f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.WaterDrop, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text("Aqua Arcade", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text(
                            "$gameCount Fluid & Water Physics Games",
                            color = palette.textSecondary,
                            style = LocalTextStyle.current.tabular(),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                        .background(palette.primaryAccent.copy(alpha = 0.16f))
                        .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(GlassTokens.RadiusPill))
                        .clickable(onClick = onPinAquaWidget)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Pin Games", color = palette.primaryAccent, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
            }
            Text(
                "Pour, mix, sort layers, draw water channels, and steer buoyant physics spheres with tilt or touch.",
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun GameHubCard(
    game: GameDefinition,
    stats: GameStatsRecord,
    dailyDoneToday: Boolean,
    isAquaStyle: Boolean,
    onPlay: () -> Unit
) {
    val palette = rememberGlassUiPalette()
    AppleGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${game.id}"),
        cornerRadius = GlassTokens.RadiusCard,
        accentTint = game.primaryAccent,
        elevation = 5.dp,
        onClick = onPlay
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                            .background(game.primaryAccent.copy(alpha = 0.18f))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(game.categoryBadge, color = game.primaryAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                    if (game.usesSensors) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                .background(palette.textSecondary.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Default.Sensors, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(11.dp))
                                Text("Tilt", color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (game.supportsDailyChallenge) {
                        val dailyTint = if (dailyDoneToday) palette.textSecondary else palette.secondaryAccent
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                .background(dailyTint.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(
                                    if (dailyDoneToday) Icons.Default.CheckCircle else Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = dailyTint,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    if (dailyDoneToday) "Daily Done" else "Daily",
                                    color = dailyTint,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (stats.bestScore > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(13.dp))
                        Text(
                            "${stats.bestScore}",
                            color = palette.textPrimary,
                            style = LocalTextStyle.current.tabular(),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GameArtEmblem(game = game, isAquaStyle = isAquaStyle)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(game.title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(game.subtitle, color = palette.textSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusText = buildString {
                    if (game.supportsLevels) append("Lvl ${stats.highestLevel}") else append("Played ${stats.gamesPlayed}")
                    if (stats.wins > 0) append(" • ${stats.wins} wins")
                }
                Text(
                    statusText,
                    color = palette.textSecondary,
                    style = LocalTextStyle.current.tabular(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )

                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = game.primaryAccent),
                    shape = RoundedCornerShape(GlassTokens.RadiusPill),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Icon(
                        if (isAquaStyle) Icons.Default.WaterDrop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF070707),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Play", color = Color(0xFF070707), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun GameArtEmblem(game: GameDefinition, isAquaStyle: Boolean) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        game.primaryAccent.copy(alpha = 0.24f),
                        game.secondaryAccent.copy(alpha = 0.14f)
                    )
                )
            )
            .border(GlassTokens.Hairline, game.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(9.dp)) {
            val w = size.width
            val h = size.height
            if (isAquaStyle) {
                // Fluid wave + droplet specular glyph
                val wave = Path().apply {
                    moveTo(0f, h * 0.58f)
                    cubicTo(w * 0.28f, h * 0.36f, w * 0.68f, h * 0.80f, w, h * 0.54f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave, color = game.primaryAccent.copy(alpha = 0.72f))
                drawCircle(
                    color = game.secondaryAccent,
                    radius = w * 0.16f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.32f)
                )
            } else {
                // Geometric puzzle grid motif
                val cell = (w - 4.dp.toPx()) / 2f
                val gap = 4.dp.toPx()
                drawRoundRect(
                    color = game.primaryAccent,
                    topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                    size = androidx.compose.ui.geometry.Size(cell, cell),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                )
                drawRoundRect(
                    color = game.secondaryAccent.copy(alpha = 0.70f),
                    topLeft = androidx.compose.ui.geometry.Offset(cell + gap, 0f),
                    size = androidx.compose.ui.geometry.Size(cell, cell),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                )
                drawRoundRect(
                    color = game.primaryAccent.copy(alpha = 0.42f),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, cell + gap),
                    size = androidx.compose.ui.geometry.Size(cell, cell),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                )
                drawRoundRect(
                    color = game.primaryAccent,
                    topLeft = androidx.compose.ui.geometry.Offset(cell + gap, cell + gap),
                    size = androidx.compose.ui.geometry.Size(cell, cell),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun ToggleAudioChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    label: String,
    onClick: () -> Unit
) {
    val palette = rememberGlassUiPalette()
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
            .background(if (active) palette.primaryAccent.copy(alpha = 0.20f) else palette.chipSurface)
            .border(GlassTokens.Hairline, if (active) palette.primaryAccent.copy(alpha = 0.55f) else palette.cardBorder, RoundedCornerShape(GlassTokens.RadiusPill))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) palette.primaryAccent else palette.textSecondary, modifier = Modifier.size(14.dp))
        Text(label, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
