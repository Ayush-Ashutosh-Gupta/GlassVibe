package com.aagstudios.glassvibe.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.model.PerformanceMode
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.tabular
import com.aagstudios.glassvibe.ui.theme.ColourPalettes
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.RealSystemDataState
import kotlin.math.cos
import kotlin.math.sin

private val ambientAccents: List<Color> =
    ColourPalettes.all.map { it.second.first.accent }

@Composable
fun AmbientScreen(
    liveSystemData: RealSystemDataState,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    val context = LocalContext.current
    val perfMode by ThemeManager.performanceMode.collectAsStateWithLifecycle()
    val liveState by GlassVibeLiveManager.liveState.collectAsStateWithLifecycle()
    var accentIndex by remember {
        mutableIntStateOf(UserPreferencesRepository.getAmbientAccentIndex(context))
    }
    val accent = ambientAccents[accentIndex.coerceIn(ambientAccents.indices)]

    val reducedMotion = perfMode == PerformanceMode.REDUCED_MOTION
    // Read the orb phase only inside the Canvas draw phase so animating it
    // redraws the orb instead of recomposing this whole screen every frame.
    val orbPhaseState: State<Float>? = if (reducedMotion) null else {
        rememberInfiniteTransition(label = "ambient_orb")
            .animateFloat(
                initialValue = 0f,
                targetValue = 6.28318f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "orb_phase"
            )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("ambient_screen")
    ) {
        // Exit button
        IconButton(
            onClick = {
                HapticHelper.click(context)
                onExit()
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(GlassTokens.Hairline, Color.White.copy(alpha = 0.14f), CircleShape)
                .testTag("ambient_exit_button")
        ) {
            Icon(Icons.Default.Close, contentDescription = "Exit Ambient Mode", tint = Color.White.copy(alpha = 0.85f))
        }

        // Center AMOLED Always-On Display
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = liveSystemData.clock.localTime,
                color = Color.White,
                style = LocalTextStyle.current.tabular(),
                fontSize = 68.sp,
                fontWeight = FontWeight.Thin,
                letterSpacing = 1.5.sp
            )
            Text(
                text = "${liveSystemData.calendar.dayOfWeek} • ${liveSystemData.clock.localDate}",
                color = Color.White.copy(alpha = 0.74f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(34.dp))

            // Minimalist Battery & Charging Liquid Orb
            Box(
                modifier = Modifier.size(176.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 7.dp.toPx()
                    val pad = strokeW / 2f + 10.dp.toPx()
                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 0.50f
                        ),
                        radius = size.minDimension * 0.50f
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.10f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    val pct = (liveSystemData.battery.levelPercent / 100f).coerceIn(0.02f, 1f)
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * pct,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    if (liveSystemData.battery.isCharging && orbPhaseState != null) {
                        val pulsePhase = orbPhaseState.value
                        val radius = arcSize.width / 2f
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val ox = cx + radius * cos(pulsePhase)
                        val oy = cy + radius * sin(pulsePhase)
                        drawCircle(color = accent.copy(alpha = 0.35f), radius = 9.dp.toPx(), center = Offset(ox, oy))
                        drawCircle(color = Color.White, radius = 4.dp.toPx(), center = Offset(ox, oy))
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (liveSystemData.battery.isCharging) {
                        Icon(
                            Icons.Default.BatteryChargingFull,
                            contentDescription = "Charging",
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "${liveSystemData.battery.levelPercent}%",
                        color = Color.White,
                        style = LocalTextStyle.current.tabular(),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = liveSystemData.battery.chargeStatusText,
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Active live pill summary
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(GlassTokens.Hairline, accent.copy(alpha = 0.36f), RoundedCornerShape(GlassTokens.RadiusPill))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = liveState.badge,
                        color = accent,
                        style = LocalTextStyle.current.tabular(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = liveState.title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Bottom Accent Switcher for Ambient Clock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "AMBIENT ACCENT",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ambientAccents.forEachIndexed { idx, color ->
                    val selected = idx == accentIndex
                    Box(
                        modifier = Modifier
                            .size(if (selected) 30.dp else 24.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                            .clickable {
                                HapticHelper.click(context)
                                accentIndex = idx
                                UserPreferencesRepository.setAmbientAccentIndex(context, idx)
                            }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
