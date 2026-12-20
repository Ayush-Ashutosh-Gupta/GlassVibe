package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Continuous ("squircle") corner geometry for the iOS-style widget kit.
 * Each corner samples a superellipse (exponent n = 5) and joins the samples with
 * quadratic segments, so curves stay smooth at every widget size.
 */
object IosCornerPath {
    private const val EXPONENT_N = 5.0
    private const val SAMPLES_PER_CORNER = 8
    private val pathPool = ThreadLocal.withInitial { Path() }
    private val pointsX = ThreadLocal.withInitial { FloatArray((SAMPLES_PER_CORNER + 1) * 4) }
    private val pointsY = ThreadLocal.withInitial { FloatArray((SAMPLES_PER_CORNER + 1) * 4) }
    private val CORNER_START_DEG = floatArrayOf(-90f, 0f, 90f, 180f)
    private val CORNER_END_DEG = floatArrayOf(0f, 90f, 180f, 270f)

    fun build(rect: RectF, radius: Float): Path {
        val path = Path()
        addTo(path, rect, radius)
        return path
    }

    fun addTo(path: Path, rect: RectF, radius: Float) {
        path.reset()
        if (rect.width() <= 0f || rect.height() <= 0f) return
        val maxR = minOf(rect.width(), rect.height()) * 0.5f
        val r = radius.coerceIn(0f, maxR)
        if (r <= 0.75f) {
            path.addRect(rect, Path.Direction.CW)
            return
        }
        val ptsX = pointsX.get()!!
        val ptsY = pointsY.get()!!
        val z = 2.0 / EXPONENT_N
        var idx = 0
        for (c in 0 until 4) {
            val from = CORNER_START_DEG[c]
            val span = CORNER_END_DEG[c] - from
            val cx = when (c) {
                0, 1 -> rect.right - r
                else -> rect.left + r
            }
            val cy = when (c) {
                0, 3 -> rect.top + r
                else -> rect.bottom - r
            }
            for (i in 0..SAMPLES_PER_CORNER) {
                val rad = Math.toRadians((from + span * (i.toFloat() / SAMPLES_PER_CORNER)).toDouble())
                val cs = cos(rad)
                val sn = sin(rad)
                val sx = sign(cs) * abs(cs).pow(z)
                val sy = sign(sn) * abs(sn).pow(z)
                ptsX[idx] = (cx + sx * r).toFloat()
                ptsY[idx] = (cy + sy * r).toFloat()
                idx++
            }
        }
        val n = idx
        path.moveTo((ptsX[n - 1] + ptsX[0]) * 0.5f, (ptsY[n - 1] + ptsY[0]) * 0.5f)
        for (i in 0 until n) {
            val j = if (i == n - 1) 0 else i + 1
            path.quadTo(ptsX[i], ptsY[i], (ptsX[i] + ptsX[j]) * 0.5f, (ptsY[i] + ptsY[j]) * 0.5f)
        }
        path.close()
    }

    fun draw(canvas: Canvas, rect: RectF, radius: Float, paint: Paint) {
        val p = pathPool.get() ?: return
        addTo(p, rect, radius)
        canvas.drawPath(p, paint)
    }

    fun clip(canvas: Canvas, rect: RectF, radius: Float) {
        val p = pathPool.get() ?: return
        addTo(p, rect, radius)
        canvas.clipPath(p)
    }

    /** Corner radius ratio (of the shorter side) for the rounded square icon shape. */
    const val ROUNDED_SQUARE_RADIUS_RATIO = 0.18f

    /** Builds [shape] outline into [path] for [rect]. */
    fun addShape(path: Path, rect: RectF, shape: IconShape) {
        if (rect.width() <= 0f || rect.height() <= 0f) {
            path.reset()
            return
        }
        val side = minOf(rect.width(), rect.height())
        when (shape) {
            IconShape.CIRCLE -> {
                path.reset()
                path.addOval(rect, Path.Direction.CW)
            }
            IconShape.SQUIRCLE -> addTo(path, rect, side * IosGlassIconRenderer.SQUIRCLE_RADIUS_RATIO)
            IconShape.ROUNDED_SQUARE -> {
                path.reset()
                val r = side * ROUNDED_SQUARE_RADIUS_RATIO
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
        }
    }

    fun drawShape(canvas: Canvas, rect: RectF, shape: IconShape, paint: Paint) {
        val p = pathPool.get() ?: return
        addShape(p, rect, shape)
        canvas.drawPath(p, paint)
    }

    fun clipShape(canvas: Canvas, rect: RectF, shape: IconShape) {
        val p = pathPool.get() ?: return
        addShape(p, rect, shape)
        canvas.clipPath(p)
    }
}
