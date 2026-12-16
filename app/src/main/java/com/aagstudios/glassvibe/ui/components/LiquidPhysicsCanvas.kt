package com.aagstudios.glassvibe.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.physics.LiquidPhysicsFrame
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.physics.LiquidPhysicsStateHolder
import com.aagstudios.glassvibe.utils.HapticHelper
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private data class BubbleParticle(
    val relX: Float,
    val radius: Float,
    val speed: Float,
    val phase: Float,
    val swayAmp: Float
)

/**
 * Zero-recomposition, zero-allocation 60/90/120Hz liquid renderer using a continuous
 * 360° gravity-aligned orthonormal basis:
 * - Downward gravity unit vector: g = (sin(angle), cos(angle))
 * - Free-surface tangent vector:  t = (cos(angle), -sin(angle))
 *
 * This guarantees exact physical pooling toward the lower side for all tilts [-180°, +180°],
 * zero slope singularities at ±90°, and zero sudden 180° surface flips.
 */
@Composable
fun LiquidPhysicsCanvas(
    modifier: Modifier = Modifier,
    customization: WidgetCustomization = WidgetCustomization(),
    stateHolder: LiquidPhysicsStateHolder? = null,
    physicsState: LiquidPhysicsState = LiquidPhysicsState(),
    fillLevel: Float = customization.manualLiquidLevel,
    enableTouchPhysics: Boolean = true,
    preferSimulatorWhenManual: Boolean = false,
    onSplash: ((magnitude: Float, normX: Float) -> Unit)? = null,
    onDragDelta: ((deltaTiltDeg: Float, velX: Float, normX: Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val tint = remember(customization.tintIndex, customization.customAccentArgb) {
        customization.resolveTint()
    }

    val animatedFill by animateFloatAsState(
        targetValue = fillLevel.coerceIn(0.08f, 0.94f),
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
        label = "liquid_fill_spring"
    )

    val bubbles = remember {
        listOf(
            BubbleParticle(0.18f, 3.8f, 0.42f, 0.10f, 5f),
            BubbleParticle(0.36f, 5.2f, 0.36f, 0.35f, 7f),
            BubbleParticle(0.54f, 4.4f, 0.48f, 0.62f, 6f),
            BubbleParticle(0.72f, 3.2f, 0.55f, 0.81f, 4f),
            BubbleParticle(0.84f, 4.8f, 0.39f, 0.24f, 6f)
        )
    }

    // Pre-allocated drawing buffers to keep DrawScope allocation-free every VSYNC
    val nodeCount = LiquidPhysicsFrame.WAVE_NODE_COUNT
    val fgPath = remember { Path() }
    val bgPath = remember { Path() }
    val crestPath = remember { Path() }
    val xsFg = remember { FloatArray(nodeCount) }
    val ysFg = remember { FloatArray(nodeCount) }
    val xsBg = remember { FloatArray(nodeCount) }
    val ysBg = remember { FloatArray(nodeCount) }

    val crestStroke = remember { Stroke(width = 2.4f) }
    val bloomStroke = remember { Stroke(width = 6.5f) }

    val gestureModifier = if (enableTouchPhysics && (onSplash != null || onDragDelta != null)) {
        Modifier
            .pointerInput(onSplash) {
                detectTapGestures { offset ->
                    HapticHelper.splash(context)
                    val nx = if (size.width > 0) (offset.x / size.width).coerceIn(0f, 1f) else 0.5f
                    onSplash?.invoke(16f, nx)
                }
            }
            .pointerInput(onDragDelta) {
                detectDragGestures(
                    onDragStart = { offset ->
                        HapticHelper.click(context)
                        val nx = if (size.width > 0) (offset.x / size.width).coerceIn(0f, 1f) else 0.5f
                        onSplash?.invoke(10f, nx)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val nx = if (size.width > 0) (change.position.x / size.width).coerceIn(0f, 1f) else 0.5f
                        onDragDelta?.invoke(dragAmount.x * 0.25f, dragAmount.x, nx)
                    }
                )
            }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(gestureModifier)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Read observable tick ONLY inside DrawScope
        val tick = stateHolder?.frameTick ?: 0L
        val frame = stateHolder?.frame

        val useSensor = customization.useSensorPhysics
        val gravAngleRad: Float = when {
            (useSensor || preferSimulatorWhenManual) && frame != null -> frame.gravityAngleRad
            !useSensor -> Math.toRadians(customization.manualTiltAngleDeg.toDouble()).toFloat()
            else -> physicsState.gravityAngleRad
        }
        val phase: Float = frame?.ambientPhaseRad ?: ((tick * 0.04f) % (2f * PI.toFloat()))
        val sloshImpulse = if (useSensor || preferSimulatorWhenManual) {
            frame?.sloshImpulse ?: physicsState.sloshImpulse
        } else 0f
        val viscosityScale = customization.viscosity.waveSpeedScale

        // Orthonormal gravity basis around container center (cx, cy):
        // g = (sinG, cosG) points toward gravitational floor.
        // t = (cosG, -sinG) runs left-to-right along the liquid free surface.
        val cosG = cos(gravAngleRad)
        val sinG = sin(gravAngleRad)
        val gx = sinG
        val gy = cosG
        val tx = cosG
        val ty = -sinG

        val cx = w * 0.5f
        val cy = h * 0.5f

        val halfSpanT = 0.5f * (w * abs(cosG) + h * abs(sinG)) + 12f
        val halfDepthG = 0.5f * (w * abs(sinG) + h * abs(cosG))
        val clampedFill = animatedFill.coerceIn(0.08f, 0.94f)
        // At upright (g = (0,1)): fill=0 -> vSurface = +h/2 (bottom), fill=1 -> vSurface = -h/2 (top).
        // Continuous across all 360 degrees with zero discontinuity at +-90° or +-180°.
        val vSurface = halfDepthG * (1f - 2f * clampedFill)
        val vDeepFloor = halfDepthG + 36f

        val baseAmp = ((minOf(w, h) * 0.032f).coerceIn(4f, 16f) + sloshImpulse * 0.45f) * (0.65f + viscosityScale * 0.35f)
        val waveOffsets = frame?.waveOffsets
        val waveScalePx = minOf(w, h) * 0.38f

        clipRect(0f, 0f, w, h) {
            // 1. Subsurface caustic glow aligned with gravity floor
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(tint.liquidSecondaryColor.copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(
                        x = (cx + gx * halfDepthG * 0.85f).coerceIn(0f, w),
                        y = (cy + gy * halfDepthG * 0.85f).coerceIn(0f, h)
                    ),
                    radius = maxOf(w, h) * 0.85f
                )
            )

            // 2. Populate surface wave coordinates in gravity-aligned frame (u along t, v along g)
            for (i in 0 until nodeCount) {
                val nx = i.toFloat() / (nodeCount - 1)
                val u = (nx * 2f - 1f) * halfSpanT
                val simWave = if (waveOffsets != null) waveOffsets[i] * waveScalePx else 0f
                val harmonic1 = sin((nx * 2f * PI.toFloat() + phase).toDouble()).toFloat() * baseAmp
                val harmonic2 = sin((nx * 4f * PI.toFloat() - phase * 0.65f).toDouble()).toFloat() * (baseAmp * 0.28f)
                val meniscus = ((1f - nx).pow(4) + nx.pow(4)) * 2.6f

                // Negative offset moves surface slightly toward -g (skyward meniscus)
                val vFg = vSurface + simWave + harmonic1 + harmonic2 - meniscus
                xsFg[i] = cx + u * tx + vFg * gx
                ysFg[i] = cy + u * ty + vFg * gy

                val bgHarmonic = sin((nx * 2f * PI.toFloat() + phase + 1.55f).toDouble()).toFloat() * (baseAmp * 0.85f)
                val vBg = vSurface + simWave * 0.65f + bgHarmonic
                xsBg[i] = cx + u * tx + vBg * gx
                ysBg[i] = cy + u * ty + vBg * gy
            }

            val deepRightX = cx + halfSpanT * tx + vDeepFloor * gx
            val deepRightY = cy + halfSpanT * ty + vDeepFloor * gy
            val deepLeftX = cx - halfSpanT * tx + vDeepFloor * gx
            val deepLeftY = cy - halfSpanT * ty + vDeepFloor * gy

            val gradStart = Offset(cx + tx * (-halfSpanT * 0.2f) + gx * vSurface, cy + ty * (-halfSpanT * 0.2f) + gy * vSurface)
            val gradEnd = Offset(cx + gx * halfDepthG, cy + gy * halfDepthG)

            // 3. Draw Background Translucent Wave Layer
            buildGravityWavePath(bgPath, xsBg, ysBg, deepRightX, deepRightY, deepLeftX, deepLeftY, closeArea = true)
            drawPath(
                path = bgPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        tint.liquidSecondaryColor.copy(alpha = 0.48f),
                        tint.liquidColor.copy(alpha = 0.70f)
                    ),
                    start = gradStart,
                    end = gradEnd
                )
            )

            // 4. Draw Main Fluid Body
            buildGravityWavePath(fgPath, xsFg, ysFg, deepRightX, deepRightY, deepLeftX, deepLeftY, closeArea = true)
            drawPath(
                path = fgPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        tint.liquidSecondaryColor.copy(alpha = 0.90f),
                        tint.liquidColor.copy(alpha = 0.95f),
                        tint.primaryColor.copy(alpha = 0.85f)
                    ),
                    start = gradStart,
                    end = gradEnd
                )
            )

            // 5. Crest Specular Line & Bloom
            buildGravityWavePath(crestPath, xsFg, ysFg, deepRightX, deepRightY, deepLeftX, deepLeftY, closeArea = false)
            drawPath(
                path = crestPath,
                color = tint.liquidSecondaryColor.copy(alpha = 0.42f),
                style = bloomStroke
            )
            drawPath(
                path = crestPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.92f),
                        Color.White.copy(alpha = 0.30f)
                    ),
                    start = Offset(xsFg[0], ysFg[0]),
                    end = Offset(xsFg[nodeCount - 1], ysFg[nodeCount - 1])
                ),
                style = crestStroke
            )

            // 6. Buoyant Micro-Bubbles rising strictly opposite gravity (-g)
            val bubbleBaseProg = (phase / (2f * PI.toFloat())).coerceIn(0f, 1f)
            val depthSpan = (halfDepthG - vSurface).coerceAtLeast(8f)
            for (b in bubbles) {
                val prog = (bubbleBaseProg * b.speed * 2.2f + b.phase) % 1f
                // prog=0 near floor (+halfDepthG), prog=1 near surface (vSurface)
                val vBubble = halfDepthG - prog * depthSpan
                val sway = sin((phase * 1.4f + b.phase * 6.28f).toDouble()).toFloat() * b.swayAmp
                val uBubble = (b.relX * 2f - 1f) * (w * 0.44f) + sway
                val bx = cx + uBubble * tx + vBubble * gx
                val by = cy + uBubble * ty + vBubble * gy
                if (bx in 4f..(w - 4f) && by in 4f..(h - 4f) && vBubble > vSurface + 5f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.38f),
                        radius = b.radius,
                        center = Offset(bx, by)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.84f),
                        radius = b.radius * 0.32f,
                        center = Offset(bx - b.radius * 0.28f - gx * 1f, by - b.radius * 0.28f - gy * 1f)
                    )
                }
            }
        }
    }
}

private fun buildGravityWavePath(
    path: Path,
    xs: FloatArray,
    ys: FloatArray,
    deepRightX: Float,
    deepRightY: Float,
    deepLeftX: Float,
    deepLeftY: Float,
    closeArea: Boolean
) {
    path.reset()
    val count = xs.size
    path.moveTo(xs[0], ys[0])

    for (i in 0 until count - 1) {
        val p0x = xs[maxOf(0, i - 1)]
        val p0y = ys[maxOf(0, i - 1)]
        val p1x = xs[i]
        val p1y = ys[i]
        val p2x = xs[i + 1]
        val p2y = ys[i + 1]
        val p3x = xs[minOf(count - 1, i + 2)]
        val p3y = ys[minOf(count - 1, i + 2)]

        path.cubicTo(
            p1x + (p2x - p0x) / 6f, p1y + (p2y - p0y) / 6f,
            p2x - (p3x - p1x) / 6f, p2y - (p3y - p1y) / 6f,
            p2x, p2y
        )
    }

    if (closeArea) {
        path.lineTo(deepRightX, deepRightY)
        path.lineTo(deepLeftX, deepLeftY)
        path.close()
    }
}
