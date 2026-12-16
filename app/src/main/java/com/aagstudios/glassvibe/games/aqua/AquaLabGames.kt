package com.aagstudios.glassvibe.games.aqua

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aagstudios.glassvibe.games.GameCompletionResult
import com.aagstudios.glassvibe.games.GameController
import com.aagstudios.glassvibe.games.GameDifficulty
import com.aagstudios.glassvibe.games.GameHapticType
import com.aagstudios.glassvibe.games.GameSoundEffect
import com.aagstudios.glassvibe.games.rememberGameThemePalette
import com.aagstudios.glassvibe.ui.components.tabular
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

// ============================================================
// PURE KOTLIN ENGINES (JVM Testable)
// ============================================================
data class ColorMixTarget(val cyan: Int, val magenta: Int, val yellow: Int, val white: Int)

object ColorMixEngine {
    fun mixRgb(dropsCyan: Int, dropsMagenta: Int, dropsYellow: Int, dropsWhite: Int): Triple<Int, Int, Int> {
        val total = (dropsCyan + dropsMagenta + dropsYellow + dropsWhite).coerceAtLeast(1).toFloat()
        val cRatio = dropsCyan / total
        val mRatio = dropsMagenta / total
        val yRatio = dropsYellow / total
        val r = ((1f - cRatio * 0.92f) * 255f).toInt().coerceIn(0, 255)
        val g = ((1f - mRatio * 0.92f) * 255f).toInt().coerceIn(0, 255)
        val b = ((1f - yRatio * 0.92f) * 255f).toInt().coerceIn(0, 255)
        return Triple(r, g, b)
    }

    fun similarityPercent(rgbA: Triple<Int, Int, Int>, rgbB: Triple<Int, Int, Int>): Int {
        val dr = rgbA.first - rgbB.first
        val dg = rgbA.second - rgbB.second
        val db = rgbA.third - rgbB.third
        val dist = sqrt((dr * dr + dg * dg + db * db).toDouble())
        val maxDist = sqrt((255 * 255 * 3).toDouble())
        return ((1.0 - dist / maxDist) * 100.0).toInt().coerceIn(0, 100)
    }

    fun generateTarget(level: Int, random: Random = Random(level * 409L + 3)): ColorMixTarget {
        return ColorMixTarget(
            cyan = random.nextInt(1, 5),
            magenta = random.nextInt(1, 5),
            yellow = random.nextInt(1, 5),
            white = random.nextInt(0, 3)
        )
    }
}

object LiquidBalanceEngine {
    fun createPuzzle(level: Int): List<Int> = when ((level - 1) % 8) {
        0 -> listOf(80, 20, 70, 30)
        1 -> listOf(90, 10, 60, 40)
        2 -> listOf(100, 25, 15, 60)
        3 -> listOf(85, 35, 75, 5)
        4 -> listOf(96, 12, 84, 8)
        5 -> listOf(72, 16, 92, 20)
        6 -> listOf(95, 5, 55, 45)
        else -> listOf(100, 10, 80, 10)
    }

    fun equalizeValve(tanks: List<Int>, leftIdx: Int): List<Int> {
        val rightIdx = leftIdx + 1
        if (leftIdx !in 0 until tanks.lastIndex) return tanks
        val sum = tanks[leftIdx] + tanks[rightIdx]
        val avgLeft = sum / 2
        val avgRight = sum - avgLeft
        return tanks.mapIndexed { idx, v ->
            when (idx) {
                leftIdx -> avgLeft
                rightIdx -> avgRight
                else -> v
            }
        }
    }

    fun isBalanced(tanks: List<Int>, tolerance: Int = 4): Boolean {
        val min = tanks.minOrNull() ?: 0
        val max = tanks.maxOrNull() ?: 0
        return (max - min) <= tolerance
    }
}

object RippleGeometry {
    /**
     * Converts normalized [0..1] ripple center (rx, ry) and target (tx, ty) into
     * screen-accurate circular distance normalized by canvas minDimension, matching Canvas.drawCircle.
     */
    fun rippleDistRatio(
        rx: Float,
        ry: Float,
        tx: Float,
        ty: Float,
        widthPx: Float,
        heightPx: Float
    ): Float {
        val minDim = minOf(widthPx, heightPx).coerceAtLeast(1f)
        val dxPx = (rx - tx) * widthPx
        val dyPx = (ry - ty) * heightPx
        return hypot(dxPx.toDouble(), dyPx.toDouble()).toFloat() / minDim
    }
}

// ============================================================
// 4. COLOR MIXING LAB (+/- Steppers, Difficulty Threshold, Zero Clip)
// ============================================================
@Composable
fun ColorMixingLabGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    val requiredMatchPct = when (controller.difficulty) {
        GameDifficulty.EASY -> 84
        GameDifficulty.MEDIUM -> 88
        GameDifficulty.HARD -> 93
    }
    val targetSpec = remember(controller.level, controller.restartToken) {
        ColorMixEngine.generateTarget(controller.level)
    }
    val targetRgb = remember(targetSpec) {
        ColorMixEngine.mixRgb(targetSpec.cyan, targetSpec.magenta, targetSpec.yellow, targetSpec.white)
    }
    var dropsC by remember(controller.level, controller.restartToken) { mutableIntStateOf(0) }
    var dropsM by remember(controller.level, controller.restartToken) { mutableIntStateOf(0) }
    var dropsY by remember(controller.level, controller.restartToken) { mutableIntStateOf(0) }
    var dropsW by remember(controller.level, controller.restartToken) { mutableIntStateOf(1) }
    var feedbackBanner by remember(controller.level, controller.restartToken) {
        mutableStateOf("Adjust drops until match reaches $requiredMatchPct%+")
    }

    val mixedRgb = remember(dropsC, dropsM, dropsY, dropsW) {
        ColorMixEngine.mixRgb(dropsC, dropsM, dropsY, dropsW)
    }
    val matchPct = remember(mixedRgb, targetRgb) {
        ColorMixEngine.similarityPercent(mixedRgb, targetRgb)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Target Match ≥ $requiredMatchPct% • Current: $matchPct%",
                style = MaterialTheme.typography.titleMedium.tabular(),
                fontWeight = FontWeight.Bold,
                color = if (matchPct >= requiredMatchPct) Color(0xFF34D399) else palette.textPrimary
            )
            Text(
                text = feedbackBanner,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f).fillMaxSize(),
                shape = RoundedCornerShape(24.dp),
                color = Color(targetRgb.first, targetRgb.second, targetRgb.third),
                border = BorderStroke(1.5.dp, palette.cellBorder)
            ) {
                Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.padding(12.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color.Black.copy(alpha = 0.55f)) {
                        Text("TARGET", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Surface(
                modifier = Modifier.weight(1f).fillMaxSize(),
                shape = RoundedCornerShape(24.dp),
                color = Color(mixedRgb.first, mixedRgb.second, mixedRgb.third),
                border = BorderStroke(1.5.dp, palette.cellBorder)
            ) {
                Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.padding(12.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color.Black.copy(alpha = 0.55f)) {
                        Text("YOUR MIX ($matchPct%)", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            // 4 compact +/- pipette columns
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                data class DyeControl(
                    val label: String,
                    val count: Int,
                    val tint: Color,
                    val textColor: Color,
                    val onInc: () -> Unit,
                    val onDec: () -> Unit
                )
                val controls = listOf(
                    DyeControl("Cyan", dropsC, Color(0xFF06B6D4), Color.White, { dropsC++ }, { if (dropsC > 0) dropsC-- }),
                    DyeControl("Mag", dropsM, Color(0xFFEC4899), Color.White, { dropsM++ }, { if (dropsM > 0) dropsM-- }),
                    DyeControl("Yel", dropsY, Color(0xFFFACC15), Color.Black, { dropsY++ }, { if (dropsY > 0) dropsY-- }),
                    DyeControl("Clr", dropsW, Color(0xFFA855F7), Color.White, { dropsW++ }, { if (dropsW > 0) dropsW-- })
                )
                controls.forEach { d ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.cellBg,
                        border = BorderStroke(1.dp, palette.cellBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("${d.label}: ${d.count}", style = MaterialTheme.typography.labelMedium.tabular(), fontWeight = FontWeight.Bold, color = palette.textPrimary, maxLines = 1)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { d.onDec(); controller.onPlaySound(GameSoundEffect.TAP) },
                                    enabled = d.count > 0 && !controller.isPaused,
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) { Text("-", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
                                Button(
                                    onClick = { d.onInc(); controller.onPlaySound(GameSoundEffect.SPLASH) },
                                    enabled = !controller.isPaused,
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = d.tint, contentColor = d.textColor)
                                ) { Text("+", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
                            }
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        dropsC = 0; dropsM = 0; dropsY = 0; dropsW = 1
                        feedbackBanner = "Beaker flushed"
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) { Text("Flush Beaker") }
                Button(
                    onClick = {
                        if (matchPct >= requiredMatchPct) {
                            val score = matchPct * 5 + controller.level * 100
                            controller.onScoreUpdate(score)
                            controller.onPlaySound(GameSoundEffect.SUCCESS)
                            controller.onHaptic(GameHapticType.SUCCESS_PULSE)
                            controller.onComplete(
                                GameCompletionResult(score, controller.level, true, "$matchPct% chromatic match!", canAdvanceLevel = true)
                            )
                        } else {
                            feedbackBanner = "Only $matchPct% — need $requiredMatchPct%+ to verify!"
                            controller.onPlaySound(GameSoundEffect.FAIL)
                            controller.onHaptic(GameHapticType.ERROR_BUZZ)
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) { Text("Verify Mix") }
            }
        }
    }
}

// ============================================================
// 5. WATER RIPPLE (Aspect-Corrected Circular Wave Interference)
// ============================================================
private data class ExpandingRipple(val id: Int, val x: Float, val y: Float, val radius: Float, val alpha: Float)
private data class LotusTarget(val id: Int, val x: Float, val y: Float, val hit: Boolean)

@Composable
fun WaterRippleGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    var ripples by remember(controller.restartToken, controller.level) { mutableStateOf<List<ExpandingRipple>>(emptyList()) }
    var targets by remember(controller.restartToken, controller.level) {
        mutableStateOf(
            (0 until (3 + controller.level).coerceAtMost(7)).map { i ->
                LotusTarget(i, Random.nextFloat() * 0.72f + 0.14f, Random.nextFloat() * 0.72f + 0.14f, false)
            }
        )
    }
    var ripplesLeft by remember(controller.restartToken, controller.level) { mutableIntStateOf(6 + controller.level) }
    var score by remember(controller.restartToken, controller.level) { mutableIntStateOf(0) }
    var tick by remember(controller.restartToken, controller.level) { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var settled by remember(controller.restartToken, controller.level) { mutableStateOf(false) }

    val latestPaused by rememberUpdatedState(controller.isPaused)
    val latestRipplesLeft by rememberUpdatedState(ripplesLeft)
    val latestSettled by rememberUpdatedState(settled)

    LaunchedEffect(controller.isPaused, controller.restartToken, controller.level) {
        var lastNs = 0L
        while (!settled) {
            withFrameNanos { ns ->
                if (controller.isPaused || settled) {
                    lastNs = ns
                    return@withFrameNanos
                }
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.04f)
                lastNs = ns
                val updatedRipples = ripples.map { r ->
                    r.copy(radius = r.radius + 0.42f * dt, alpha = (r.alpha - 0.52f * dt).coerceAtLeast(0f))
                }.filter { it.alpha > 0.02f }

                val wPx = canvasSize.width.toFloat().coerceAtLeast(1f)
                val hPx = canvasSize.height.toFloat().coerceAtLeast(1f)
                var newlyHit = 0
                val nextTargets = targets.map { t ->
                    if (t.hit) t else {
                        val touched = updatedRipples.any { rp ->
                            val dist = RippleGeometry.rippleDistRatio(rp.x, rp.y, t.x, t.y, wPx, hPx)
                            abs(dist - rp.radius) < 0.055f
                        }
                        if (touched) {
                            newlyHit++
                            t.copy(hit = true)
                        } else t
                    }
                }
                if (newlyHit > 0) {
                    score += newlyHit * 120
                    controller.onScoreUpdate(score)
                    controller.onPlaySound(GameSoundEffect.MERGE)
                    controller.onHaptic(GameHapticType.MEDIUM_IMPACT)
                }
                ripples = updatedRipples
                targets = nextTargets
                if (nextTargets.all { it.hit }) {
                    settled = true
                    val finalScore = score + ripplesLeft * 60 + controller.level * 100
                    controller.onPlaySound(GameSoundEffect.SUCCESS)
                    controller.onHaptic(GameHapticType.SUCCESS_PULSE)
                    controller.onComplete(
                        GameCompletionResult(finalScore, controller.level, true, "All water lotus nodes resonated!", canAdvanceLevel = true)
                    )
                } else if (ripplesLeft <= 0 && updatedRipples.isEmpty()) {
                    settled = true
                    controller.onPlaySound(GameSoundEffect.FAIL)
                    controller.onHaptic(GameHapticType.ERROR_BUZZ)
                    controller.onComplete(
                        GameCompletionResult(score, controller.level, false, "Out of ripples! Hit ${nextTargets.count { it.hit }}/${nextTargets.size}")
                    )
                }
                tick++
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Text(
            text = "Ripples left: $ripplesLeft • Tap pool to resonate with lotus rings",
            style = MaterialTheme.typography.bodyMedium.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .background(if (palette.isDark) Color(0xFF222222).copy(alpha = 0.65f) else Color(0xFF2F2F2F))
                .border(
                    1.dp,
                    Color(0xFF38BDF8).copy(alpha = if (palette.isDark) 0.28f else 0.36f),
                    RoundedCornerShape(24.dp)
                )
                .onSizeChanged { canvasSize = it }
                .pointerInput(controller.level, controller.restartToken) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        if (latestPaused || latestRipplesLeft <= 0 || latestSettled) return@awaitEachGesture
                        val nx = (down.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val ny = (down.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        ripplesLeft--
                        ripples = ripples + ExpandingRipple(tick + ripplesLeft + Random.nextInt(1000), nx, ny, 0.02f, 0.96f)
                        controller.onPlaySound(GameSoundEffect.SPLASH)
                        controller.onHaptic(GameHapticType.LIGHT_TAP)
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tick
            val scale = size.minDimension
            targets.forEach { t ->
                val center = Offset(t.x * size.width, t.y * size.height)
                val clr = if (t.hit) Color(0xFF34D399) else Color(0xFF38BDF8)
                drawCircle(clr.copy(alpha = 0.35f), radius = 16.dp.toPx(), center = center)
                drawCircle(clr, radius = 16.dp.toPx(), center = center, style = Stroke(3.dp.toPx()))
                drawCircle(Color.White.copy(alpha = 0.7f), radius = 4.dp.toPx(), center = center)
            }
            ripples.forEach { rp ->
                val center = Offset(rp.x * size.width, rp.y * size.height)
                drawCircle(Color(0xFFE0F2FE).copy(alpha = rp.alpha), radius = rp.radius * scale, center = center, style = Stroke(3.5.dp.toPx()))
                drawCircle(Color.White.copy(alpha = rp.alpha * 0.5f), radius = (rp.radius * scale - 10f).coerceAtLeast(1f), center = center, style = Stroke(1.5.dp.toPx()))
            }
        }
    }
}

// ============================================================
// 6. LIQUID BALANCE (Smooth Fluid Columns + 8 Levels + Crisp Valves)
// ============================================================
@Composable
fun LiquidBalanceGame(controller: GameController) {
    val palette = rememberGameThemePalette()
    var tanks by remember(controller.restartToken, controller.level) {
        mutableStateOf(LiquidBalanceEngine.createPuzzle(controller.level))
    }
    var moves by remember(controller.restartToken, controller.level) { mutableIntStateOf(0) }
    val targetAvg = remember(tanks) { tanks.average().toInt() }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Open valves to settle all 4 columns near ${targetAvg}% • Moves: $moves",
            style = MaterialTheme.typography.bodyMedium.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            tanks.forEachIndexed { idx, pct ->
                val inBand = abs(pct - targetAvg) <= 4
                val animatedFraction by animateFloatAsState(
                    targetValue = (pct / 100f).coerceIn(0f, 1f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "balance_tank_$idx"
                )
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = if (inBand) Color(0xFF34D399) else palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.boardBg,
                        border = BorderStroke(1.2.dp, if (inBand) Color(0xFF34D399) else palette.cellBorder)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(animatedFraction)
                                    .align(Alignment.BottomCenter)
                                    .background(if (inBand) Color(0xFF34D399).copy(alpha = 0.82f) else Color(0xFF34D399).copy(alpha = 0.82f))
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 6.dp, top = 10.dp, bottom = 10.dp)
                                    .fillMaxHeight()
                                    .fillMaxWidth(0.14f)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.28f))
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (v in 0..2) {
                Button(
                    onClick = {
                        if (controller.isPaused) return@Button
                        val next = LiquidBalanceEngine.equalizeValve(tanks, v)
                        tanks = next
                        moves++
                        controller.onPlaySound(GameSoundEffect.SPLASH)
                        controller.onHaptic(GameHapticType.MEDIUM_IMPACT)
                        val spread = (next.maxOrNull() ?: 100) - (next.minOrNull() ?: 0)
                        controller.onScoreUpdate((400 - spread * 4 + controller.level * 50).coerceAtLeast(50))
                        if (LiquidBalanceEngine.isBalanced(next)) {
                            val total = (500 + controller.level * 120 - moves * 15).coerceAtLeast(200)
                            controller.onPlaySound(GameSoundEffect.SUCCESS)
                            controller.onHaptic(GameHapticType.SUCCESS_PULSE)
                            controller.onComplete(
                                GameCompletionResult(total, controller.level, true, "Equilibrium reached in $moves valve cycles!", canAdvanceLevel = true)
                            )
                        }
                    },
                    enabled = !controller.isPaused,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("balance_valve_$v"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Text("Valve ${v + 1}↔${v + 2}", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}
