package com.aagstudios.glassvibe.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import com.aagstudios.glassvibe.ui.theme.icons.ExpandLess
import com.aagstudios.glassvibe.ui.theme.icons.Flag
import com.aagstudios.glassvibe.ui.theme.icons.MusicNote
import com.aagstudios.glassvibe.ui.theme.icons.NightsStay
import com.aagstudios.glassvibe.ui.theme.icons.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import com.aagstudios.glassvibe.ui.theme.icons.SkipNext
import com.aagstudios.glassvibe.ui.theme.icons.SkipPrevious
import com.aagstudios.glassvibe.ui.theme.icons.SportsEsports
import com.aagstudios.glassvibe.ui.theme.icons.Timer
import com.aagstudios.glassvibe.ui.theme.icons.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.live.LiveActivityKind
import com.aagstudios.glassvibe.live.LiveActivityState
import com.aagstudios.glassvibe.live.LiveAnimationIntensity
import com.aagstudios.glassvibe.live.LiveGlassAppearance
import com.aagstudios.glassvibe.live.LivePositionPref
import com.aagstudios.glassvibe.live.LivePresentationMode
import com.aagstudios.glassvibe.model.PerformanceMode
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.screens.rememberGlassUiPalette
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.HapticHelper
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun GlassVibeLivePill(
    onOpenAmbient: () -> Unit,
    onResumeGame: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val state by GlassVibeLiveManager.liveState.collectAsStateWithLifecycle()
    val dataVersion by UserPreferencesRepository.dataVersion.collectAsStateWithLifecycle()
    val perfMode by ThemeManager.performanceMode.collectAsStateWithLifecycle()
    val livePrefs = remember(dataVersion) { UserPreferencesRepository.getLivePreferences(context) }

    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showMediaDisclosure by remember { mutableStateOf(false) }

    if (!state.isPillEnabled) {
        return
    }

    val accent = remember(livePrefs.accentArgb, palette.primaryAccent) {
        livePrefs.accentArgb?.let { Color(it) } ?: palette.primaryAccent
    }
    val secondaryAccent = palette.secondaryAccent

    val useObsidianSurface = livePrefs.glassAppearance == LiveGlassAppearance.OBSIDIAN || palette.isDark
    val islandSurfaceBrush = remember(livePrefs.glassAppearance, palette.isDark) {
        when (livePrefs.glassAppearance) {
            LiveGlassAppearance.OBSIDIAN -> Brush.verticalGradient(
                listOf(Color(0xF50D0D0D), Color(0xFA060606))
            )
            LiveGlassAppearance.FROSTED -> if (palette.isDark) {
                Brush.verticalGradient(listOf(Color(0xE01F1F1F), Color(0xEA121212)))
            } else {
                Brush.verticalGradient(listOf(Color(0xF0FFFFFF), Color(0xE8F0F0F0)))
            }
            LiveGlassAppearance.CRYSTAL -> if (palette.isDark) {
                Brush.verticalGradient(listOf(Color(0xB8191919), Color(0xC80E0E0E)))
            } else {
                Brush.verticalGradient(listOf(Color(0xD8FFFFFF), Color(0xC8F3F3F3)))
            }
            LiveGlassAppearance.ADAPTIVE -> if (palette.isDark) {
                Brush.verticalGradient(listOf(Color(0xEC1A1A1A), Color(0xF20F0F0F)))
            } else {
                Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xECF3F3F3)))
            }
        }
    }
    val islandTextPrimary = if (useObsidianSurface) Color.White else Color(0xFF171717)
    val islandTextSecondary = if (useObsidianSurface) Color(0xFFA99CC4) else Color(0xFF6E6486)
    val chipFill = if (useObsidianSurface) Color.White.copy(alpha = 0.09f) else Color(0xFF171717).copy(alpha = 0.06f)

    val mode = state.presentationMode
    val isReduced = livePrefs.animationIntensity == LiveAnimationIntensity.REDUCED ||
        perfMode == PerformanceMode.REDUCED_MOTION
    val animSpec = if (isReduced) {
        snap<IntSize>()
    } else if (livePrefs.animationIntensity == LiveAnimationIntensity.FULL) {
        spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
    } else {
        tween(durationMillis = 160)
    }

    val animateCanvas = !isReduced && mode != LivePresentationMode.MINIMAL &&
        (state.isActiveSession || state.batteryCharging)
    // Phase is handed to the visualizer as a State and read only inside its
    // Canvas draw, so animating it no longer recomposes the whole pill per frame.
    val pulsePhaseState: State<Float>? = if (animateCanvas) {
        rememberInfiniteTransition(label = "live_island_phase")
            .animateFloat(
                initialValue = 0f,
                targetValue = 6.28318f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "island_wave"
            )
    } else null
    val pulsePhase = pulsePhaseState?.value ?: 0.9f

    val horizontalAlign = when {
        mode == LivePresentationMode.EXPANDED -> Alignment.CenterHorizontally
        livePrefs.positionPref == LivePositionPref.TOP_LEFT -> Alignment.Start
        livePrefs.positionPref == LivePositionPref.TOP_RIGHT -> Alignment.End
        else -> Alignment.CenterHorizontally
    }

    // Lip and border brushes are remembered: they only change when the
    // surface/accent changes, so no gradient is rebuilt per draw.
    val lipBrush = remember(useObsidianSurface) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = if (useObsidianSurface) 0.24f else 0.72f),
                Color.Transparent
            )
        )
    }
    val islandBorderBrush = remember(accent, useObsidianSurface, state.isActiveSession) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (useObsidianSurface) 0.26f else 0.88f),
                accent.copy(alpha = if (state.isActiveSession) 0.58f else 0.30f)
            )
        )
    }

    val islandShape = RoundedCornerShape(
        when (mode) {
            LivePresentationMode.MINIMAL -> 20.dp
            LivePresentationMode.COMPACT -> 24.dp
            LivePresentationMode.EXPANDED -> 28.dp
        }
    )

    val widthMod = when (mode) {
        LivePresentationMode.MINIMAL -> Modifier.widthIn(min = 124.dp, max = 196.dp)
        LivePresentationMode.COMPACT -> Modifier.widthIn(min = 228.dp, max = 348.dp)
        LivePresentationMode.EXPANDED -> Modifier.fillMaxWidth().widthIn(max = 440.dp)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalAlignment = horizontalAlign
    ) {
        Column(
            modifier = widthMod
                .shadow(
                    elevation = if (mode == LivePresentationMode.EXPANDED) 18.dp else 10.dp,
                    shape = islandShape,
                    ambientColor = accent.copy(alpha = 0.24f),
                    spotColor = accent.copy(alpha = 0.26f)
                )
                .clip(islandShape)
                .background(islandSurfaceBrush)
                .drawBehind {
                    drawLine(
                        brush = lipBrush,
                        start = Offset(this.size.width * 0.14f, 1.2f),
                        end = Offset(this.size.width * 0.86f, 1.2f),
                        strokeWidth = 1.4f
                    )
                }
                .border(
                    width = if (mode == LivePresentationMode.EXPANDED) 1.1.dp else 0.85.dp,
                    brush = islandBorderBrush,
                    shape = islandShape
                )
                .animateContentSize(animationSpec = animSpec)
                .clickable {
                    if (livePrefs.hapticsEnabled) HapticHelper.click(context)
                    GlassVibeLiveManager.toggleExpanded(context)
                }
                .padding(
                    horizontal = if (mode == LivePresentationMode.MINIMAL) 10.dp else 14.dp,
                    vertical = when (mode) {
                        LivePresentationMode.MINIMAL -> 5.dp
                        LivePresentationMode.COMPACT -> 7.5.dp
                        LivePresentationMode.EXPANDED -> 13.dp
                    }
                )
                .testTag("glassvibe_live_pill")
        ) {
            // Top / Compact Capsule Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.kind == LiveActivityKind.MUSIC && state.mediaAlbumArt != null && mode != LivePresentationMode.MINIMAL) {
                    Image(
                        bitmap = state.mediaAlbumArt!!.asImageBitmap(),
                        contentDescription = "Album Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (mode == LivePresentationMode.EXPANDED) 36.dp else 26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(GlassTokens.Hairline, accent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    )
                } else {
                    LiveIslandVisualizer(
                        state = state,
                        accent = accent,
                        phaseState = pulsePhaseState,
                        fixedPhase = pulsePhase,
                        size = if (mode == LivePresentationMode.MINIMAL) 20.dp else 28.dp
                    )
                }

                if (mode != LivePresentationMode.MINIMAL) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (!state.eventBannerText.isNullOrBlank()) state.eventBannerText!! else state.title,
                            color = islandTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (mode == LivePresentationMode.EXPANDED) 13.5.sp else 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (mode == LivePresentationMode.EXPANDED || state.kind != LiveActivityKind.IDLE) {
                            Text(
                                text = state.subtitle,
                                color = islandTextSecondary,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Text(
                        text = state.kind.label,
                        color = islandTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                        .background(accent.copy(alpha = 0.18f))
                        .border(GlassTokens.Hairline, accent.copy(alpha = 0.36f), RoundedCornerShape(GlassTokens.RadiusPill))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = state.badge,
                        color = accent,
                        style = LocalTextStyle.current.tabular(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }

                if (state.activeKinds.size > 1 && mode == LivePresentationMode.COMPACT) {
                    Text(
                        text = "+${state.activeKinds.size - 1}",
                        color = islandTextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }

                if (mode == LivePresentationMode.EXPANDED) {
                    IconButton(
                        onClick = { showCustomizeSheet = true },
                        modifier = Modifier.size(30.dp).testTag("live_pill_customize_btn")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "Customize Live Island", tint = islandTextSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { GlassVibeLiveManager.collapse(context) },
                        modifier = Modifier.size(30.dp).testTag("live_pill_collapse_btn")
                    ) {
                        Icon(Icons.Default.ExpandLess, contentDescription = "Collapse Live Island", tint = islandTextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Sleek Compact Progress Bar when progress is present in COMPACT mode
            if (mode == LivePresentationMode.COMPACT && state.progress != null) {
                Spacer(modifier = Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { state.progress!!.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = accent,
                    trackColor = chipFill
                )
            }

            // Expanded Dynamic Activity Panel
            AnimatedVisibility(
                visible = mode == LivePresentationMode.EXPANDED,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // Multi-activity Switcher Bar
                    if (state.activeKinds.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.activeKinds.forEach { actKind ->
                                val selected = actKind == state.kind
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                        .background(if (selected) accent.copy(alpha = 0.22f) else chipFill)
                                        .border(
                                            GlassTokens.Hairline,
                                            if (selected) accent.copy(alpha = 0.6f) else Color.Transparent,
                                            RoundedCornerShape(GlassTokens.RadiusPill)
                                        )
                                        .clickable {
                                            if (livePrefs.hapticsEnabled) HapticHelper.tick(context)
                                            GlassVibeLiveManager.selectActivityKind(context, actKind)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("live_switch_${actKind.name.lowercase()}")
                                ) {
                                    Text(
                                        text = actKind.label,
                                        color = if (selected) accent else islandTextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        }
                    }

                    // Progress indicator & timing details
                    state.progress?.let { frac ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { frac.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = accent,
                                trackColor = chipFill
                            )
                            if (state.kind == LiveActivityKind.MUSIC && state.mediaDurationMs > 0L) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        GlassVibeLiveManager.formatDuration(state.mediaPositionMs),
                                        color = islandTextSecondary,
                                        style = LocalTextStyle.current.tabular(),
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        GlassVibeLiveManager.formatDuration(state.mediaDurationMs),
                                        color = islandTextSecondary,
                                        style = LocalTextStyle.current.tabular(),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    // Stopwatch lap ribbon
                    if (state.kind == LiveActivityKind.STOPWATCH && state.stopwatchLapsMs.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.stopwatchLapsMs.asReversed().take(6).forEachIndexed { idx, lapMs ->
                                val lapNum = state.stopwatchLapsMs.size - idx
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                        .background(chipFill)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        "L$lapNum ${GlassVibeLiveManager.formatDuration(lapMs)}",
                                        color = islandTextSecondary,
                                        style = LocalTextStyle.current.tabular(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Charging live metrics strip
                    if (state.kind == LiveActivityKind.CHARGING) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricMiniChip("Source", state.batteryPowerSource, accent, chipFill, islandTextPrimary, islandTextSecondary, Modifier.weight(1f))
                            MetricMiniChip("Temp", "${state.batteryTempC.toInt()}°C", accent, chipFill, islandTextPrimary, islandTextSecondary, Modifier.weight(1f))
                            val rightLabel = if (state.chargeEtaMinutes != null && state.chargeEtaMinutes!! > 0) "ETA" else "Current"
                            val rightValue = when {
                                state.chargeEtaMinutes != null && state.chargeEtaMinutes!! > 0 -> "~${state.chargeEtaMinutes}m"
                                state.batteryCurrentMa != null -> "${state.batteryCurrentMa}mA"
                                else -> "Active"
                            }
                            MetricMiniChip(rightLabel, rightValue, accent, chipFill, islandTextPrimary, islandTextSecondary, Modifier.weight(1f))
                        }
                    }

                    // Activity-specific Interactive Controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (state.kind) {
                            LiveActivityKind.FOCUS -> {
                                if (state.focusJustCompleted) {
                                    IslandControlButton("Start Next", Icons.Default.PlayArrow, accent, islandTextPrimary, chipFill, true, "live_action_focus_next") {
                                        GlassVibeLiveManager.toggleFocus(context)
                                    }
                                    IslandControlButton("Dismiss", Icons.Default.Close, secondaryAccent, islandTextPrimary, chipFill, false, "live_action_focus_dismiss") {
                                        GlassVibeLiveManager.dismissFocusCompletion(context)
                                    }
                                } else {
                                    IslandControlButton(
                                        if (state.focusRunning) "Pause" else "Resume",
                                        if (state.focusRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        accent, islandTextPrimary, chipFill, true, "live_action_focus_toggle"
                                    ) { GlassVibeLiveManager.toggleFocus(context) }
                                    IslandControlButton("Reset", Icons.Default.Refresh, secondaryAccent, islandTextPrimary, chipFill, false, "live_action_focus_reset") {
                                        GlassVibeLiveManager.resetFocus(context)
                                    }
                                }
                            }

                            LiveActivityKind.STOPWATCH -> {
                                IslandControlButton(
                                    if (state.stopwatchRunning) "Pause" else "Resume",
                                    if (state.stopwatchRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    accent, islandTextPrimary, chipFill, true, "live_action_sw_toggle"
                                ) { GlassVibeLiveManager.toggleStopwatch(context) }
                                if (state.stopwatchRunning) {
                                    IslandControlButton("Lap", Icons.Default.Flag, accent, islandTextPrimary, chipFill, false, "live_action_sw_lap") {
                                        GlassVibeLiveManager.lapStopwatch(context)
                                    }
                                }
                                IslandControlButton("Reset", Icons.Default.Refresh, secondaryAccent, islandTextPrimary, chipFill, false, "live_action_sw_reset") {
                                    GlassVibeLiveManager.resetStopwatch(context)
                                }
                            }

                            LiveActivityKind.GAME -> {
                                state.gameId?.let { gid ->
                                    IslandControlButton("Open Game", Icons.Default.SportsEsports, accent, islandTextPrimary, chipFill, true, "live_action_game_open") {
                                        GlassVibeLiveManager.collapse(context)
                                        onResumeGame(gid)
                                    }
                                }
                                IslandControlButton("End", Icons.Default.Close, Color(0xFFFB7185), islandTextPrimary, chipFill, false, "live_action_game_end") {
                                    GlassVibeLiveManager.endGameSession(context)
                                }
                            }

                            LiveActivityKind.MUSIC -> {
                                IslandControlButton("Prev", Icons.Default.SkipPrevious, accent, islandTextPrimary, chipFill, false, "live_action_media_prev") {
                                    GlassVibeLiveManager.mediaPrevious(context)
                                }
                                IslandControlButton(
                                    if (state.mediaPlaying) "Pause" else "Play",
                                    if (state.mediaPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    accent, islandTextPrimary, chipFill, true, "live_action_media_toggle"
                                ) { GlassVibeLiveManager.mediaPlayPause(context) }
                                IslandControlButton("Next", Icons.Default.SkipNext, accent, islandTextPrimary, chipFill, false, "live_action_media_next") {
                                    GlassVibeLiveManager.mediaNext(context)
                                }
                                if (!state.mediaHasTrackInfo) {
                                    IslandControlButton("Track Details", Icons.Default.MusicNote, secondaryAccent, islandTextPrimary, chipFill, false, "live_action_media_access") {
                                        showMediaDisclosure = true
                                    }
                                }
                            }

                            LiveActivityKind.CHARGING, LiveActivityKind.IDLE -> {
                                IslandControlButton("Focus", Icons.Default.PlayArrow, accent, islandTextPrimary, chipFill, true, "live_action_idle_focus") {
                                    GlassVibeLiveManager.toggleFocus(context)
                                }
                                IslandControlButton("Stopwatch", Icons.Default.Timer, secondaryAccent, islandTextPrimary, chipFill, false, "live_action_idle_sw") {
                                    GlassVibeLiveManager.toggleStopwatch(context)
                                }
                            }
                        }

                        IslandControlButton("Ambient", Icons.Default.NightsStay, accent, islandTextPrimary, chipFill, false, "live_action_ambient") {
                            GlassVibeLiveManager.collapse(context)
                            onOpenAmbient()
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeSheet) {
        GlassVibeLiveCustomizationSheet(
            onDismiss = { showCustomizeSheet = false }
        )
    }

    if (showMediaDisclosure) {
        AlertDialog(
            onDismissRequest = { showMediaDisclosure = false },
            containerColor = if (palette.isDark) GlassTokens.ObsidianElevated else GlassTokens.AlabasterElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Enable Music Track Details?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Grant Notification Access to let GlassVibe read active MediaSession metadata (song title, artist, album art, and progress) locally. " +
                        "Personal notifications are never read or stored."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showMediaDisclosure = false
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMediaDisclosure = false }) {
                    Text("Not Now")
                }
            }
        )
    }
}

@Composable
private fun LiveIslandVisualizer(
    state: LiveActivityState,
    accent: Color,
    phaseState: State<Float>?,
    fixedPhase: Float,
    size: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            // Draw-phase read: animating the phase redraws only this canvas.
            val phase = phaseState?.value ?: fixedPhase
            val w = this.size.width
            val h = this.size.height
            val stroke = (h * 0.11f).coerceIn(1.8f, 3.4f)
            when (state.kind) {
                LiveActivityKind.MUSIC -> {
                    val bars = 4
                    val gap = w * 0.08f
                    val barW = ((w * 0.62f - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                    val startX = (w - (bars * barW + (bars - 1) * gap)) * 0.5f
                    for (i in 0 until bars) {
                        val norm = if (state.mediaPlaying) 0.30f + 0.58f * abs(sin(phase + i * 0.85f)) else 0.30f + (i % 2) * 0.12f
                        val bh = h * 0.56f * norm
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(startX + i * (barW + gap), (h - bh) * 0.5f),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
                        )
                    }
                }
                LiveActivityKind.FOCUS, LiveActivityKind.STOPWATCH, LiveActivityKind.CHARGING -> {
                    val pad = stroke
                    val arcSize = Size(w - pad * 2f, h - pad * 2f)
                    drawArc(
                        color = accent.copy(alpha = 0.25f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    val sweep = ((state.progress ?: 0.35f) * 360f).coerceIn(24f, 360f)
                    val start = if (state.kind == LiveActivityKind.STOPWATCH && state.stopwatchRunning) {
                        -90f + (phase * 57.3f) % 360f
                    } else -90f
                    drawArc(
                        color = accent,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                LiveActivityKind.GAME -> {
                    val pulse = if (!state.gamePaused) 0.26f + 0.07f * abs(sin(phase)) else 0.24f
                    drawCircle(color = accent, radius = w * pulse)
                }
                LiveActivityKind.IDLE -> {
                    drawCircle(color = accent, radius = w * 0.18f)
                }
            }
        }
    }
}

@Composable
private fun MetricMiniChip(
    label: String,
    value: String,
    accent: Color,
    fill: Color,
    textPrimary: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(fill)
            .border(GlassTokens.Hairline, accent.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Text(label, color = textSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
        Text(
            value,
            color = textPrimary,
            style = LocalTextStyle.current.tabular(),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IslandControlButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    textPrimary: Color,
    chipFill: Color,
    highlighted: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
            .background(if (highlighted) accent.copy(alpha = 0.22f) else chipFill)
            .border(
                GlassTokens.Hairline,
                if (highlighted) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f),
                RoundedCornerShape(GlassTokens.RadiusPill)
            )
            .clickable {
                HapticHelper.click(context)
                onClick()
            }
            .padding(horizontal = 11.dp, vertical = 7.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = if (highlighted) accent else textPrimary, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, color = if (highlighted) accent else textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
    }
}
