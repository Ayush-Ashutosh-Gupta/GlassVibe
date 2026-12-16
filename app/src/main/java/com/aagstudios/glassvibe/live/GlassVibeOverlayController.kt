package com.aagstudios.glassvibe.live

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import com.aagstudios.glassvibe.MainActivity
import com.aagstudios.glassvibe.model.PerformanceMode
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.widgets.BaseGlassWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sin

sealed class OverlayStatus {
    data object Idle : OverlayStatus()
    data object Attached : OverlayStatus()
    data object PermissionRequired : OverlayStatus()
    data class Error(val message: String) : OverlayStatus()
}

data class OverlayScreenMetrics(
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val statusBarTopPx: Int,
    val cutoutTopPx: Int,
    val cutoutLeftPx: Int,
    val cutoutRightPx: Int,
    val navBarBottomPx: Int,
    val cutoutCenterBounds: Rect? = null
)

/**
 * Pure geometry calculator for overlay positioning, Samsung/punch-hole cutout avoidance,
 * portrait & landscape clamping, and drag snapping.
 */
object OverlayGeometry {

    fun safeTopClearancePx(metrics: OverlayScreenMetrics, marginPx: Int): Int {
        return maxOf(metrics.statusBarTopPx, metrics.cutoutTopPx) + marginPx
    }

    fun computePositionPx(
        positionPref: LivePositionPref,
        customOffsetX: Int,
        customOffsetY: Int,
        overlayWidthPx: Int,
        overlayHeightPx: Int,
        metrics: OverlayScreenMetrics,
        marginPx: Int
    ): Pair<Int, Int> {
        val minX = metrics.cutoutLeftPx + marginPx
        val maxX = (metrics.screenWidthPx - metrics.cutoutRightPx - marginPx - overlayWidthPx)
            .coerceAtLeast(minX)
        val minY = safeTopClearancePx(metrics, marginPx / 2)
        val maxY = (metrics.screenHeightPx - metrics.navBarBottomPx - marginPx - overlayHeightPx)
            .coerceAtLeast(minY)

        val desiredX: Int
        val desiredY: Int

        when (positionPref) {
            LivePositionPref.TOP_CENTER -> {
                desiredX = (metrics.screenWidthPx - overlayWidthPx) / 2
                desiredY = minY
            }
            LivePositionPref.TOP_LEFT -> {
                val cutoutRight = metrics.cutoutCenterBounds?.left
                desiredX = minX
                desiredY = if (cutoutRight != null && overlayWidthPx <= cutoutRight - minX - marginPx) {
                    (metrics.statusBarTopPx / 2).coerceAtLeast(marginPx / 2)
                } else {
                    minY
                }
            }
            LivePositionPref.TOP_RIGHT -> {
                val cutoutLeft = metrics.cutoutCenterBounds?.right
                desiredX = maxX
                desiredY = if (cutoutLeft != null && overlayWidthPx <= (maxX + overlayWidthPx) - cutoutLeft - marginPx) {
                    (metrics.statusBarTopPx / 2).coerceAtLeast(marginPx / 2)
                } else {
                    minY
                }
            }
            LivePositionPref.CUSTOM -> {
                desiredX = customOffsetX
                desiredY = customOffsetY
            }
        }

        return desiredX.coerceIn(minX, maxX) to desiredY.coerceIn(minY, maxY)
    }

    fun snapAfterDrag(
        rawX: Int,
        rawY: Int,
        overlayWidthPx: Int,
        overlayHeightPx: Int,
        metrics: OverlayScreenMetrics,
        marginPx: Int,
        snapThresholdPx: Int
    ): Triple<LivePositionPref, Int, Int> {
        val minX = metrics.cutoutLeftPx + marginPx
        val maxX = (metrics.screenWidthPx - metrics.cutoutRightPx - marginPx - overlayWidthPx)
            .coerceAtLeast(minX)
        val minY = safeTopClearancePx(metrics, marginPx / 2)
        val maxY = (metrics.screenHeightPx - metrics.navBarBottomPx - marginPx - overlayHeightPx)
            .coerceAtLeast(minY)

        val clampedX = rawX.coerceIn(minX, maxX)
        val clampedY = rawY.coerceIn(minY, maxY)

        val centerX = (metrics.screenWidthPx - overlayWidthPx) / 2
        if (abs(clampedY - minY) <= snapThresholdPx) {
            return when {
                abs(clampedX - centerX) <= snapThresholdPx ->
                    Triple(LivePositionPref.TOP_CENTER, centerX, minY)
                abs(clampedX - minX) <= snapThresholdPx ->
                    Triple(LivePositionPref.TOP_LEFT, minX, minY)
                abs(clampedX - maxX) <= snapThresholdPx ->
                    Triple(LivePositionPref.TOP_RIGHT, maxX, minY)
                else -> Triple(LivePositionPref.CUSTOM, clampedX, clampedY)
            }
        }
        return Triple(LivePositionPref.CUSTOM, clampedX, clampedY)
    }
}

/**
 * Custom Canvas visualizer rendered inside the system-wide overlay capsule.
 */
private class OverlayVisualizerView(context: Context) : View(context) {
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val arcRect = RectF()
    private var kind: LiveActivityKind = LiveActivityKind.IDLE
    private var progress: Float? = null
    private var active: Boolean = false
    private var accentColor: Int = 0xFF8B5CF6.toInt()
    private var phase: Float = 0f

    fun bind(kind: LiveActivityKind, progress: Float?, active: Boolean, accentColor: Int, phase: Float) {
        this.kind = kind
        this.progress = progress
        this.active = active
        this.accentColor = accentColor
        this.phase = phase
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val stroke = (h * 0.14f).coerceIn(2f, 6f)
        trackPaint.strokeWidth = stroke
        trackPaint.color = Color.argb(64, 255, 255, 255)
        accentPaint.strokeWidth = stroke
        accentPaint.color = accentColor
        barPaint.color = accentColor

        when (kind) {
            LiveActivityKind.MUSIC -> {
                val barCount = 4
                val gap = w * 0.10f
                val barW = ((w - gap * (barCount + 1)) / barCount).coerceAtLeast(2f)
                for (i in 0 until barCount) {
                    val norm = if (active) {
                        0.32f + 0.62f * abs(sin(phase + i * 0.9f))
                    } else {
                        0.28f + (i % 2) * 0.14f
                    }
                    val bh = (h * 0.78f * norm).coerceAtLeast(barW)
                    val left = gap + i * (barW + gap)
                    val top = (h - bh) * 0.5f
                    canvas.drawRoundRect(left, top, left + barW, top + bh, barW * 0.5f, barW * 0.5f, barPaint)
                }
            }
            LiveActivityKind.FOCUS, LiveActivityKind.STOPWATCH, LiveActivityKind.CHARGING -> {
                val inset = stroke * 0.8f
                arcRect.set(inset, inset, w - inset, h - inset)
                canvas.drawArc(arcRect, -90f, 360f, false, trackPaint)
                val sweep = ((progress ?: if (active) 0.35f else 0f) * 360f).coerceIn(18f, 360f)
                val startAngle = if (kind == LiveActivityKind.STOPWATCH && active) {
                    -90f + (phase * 57.3f) % 360f
                } else {
                    -90f
                }
                canvas.drawArc(arcRect, startAngle, sweep, false, accentPaint)
            }
            LiveActivityKind.GAME -> {
                val r = minOf(w, h) * (if (active) 0.28f + 0.08f * abs(sin(phase)) else 0.25f)
                canvas.drawCircle(w * 0.5f, h * 0.5f, r, barPaint)
                arcRect.set(stroke, stroke, w - stroke, h - stroke)
                canvas.drawArc(arcRect, 0f, 360f, false, trackPaint)
            }
            LiveActivityKind.IDLE -> {
                canvas.drawCircle(w * 0.5f, h * 0.5f, minOf(w, h) * 0.20f, barPaint)
            }
        }
    }
}

/**
 * Optional, strictly opt-in floating GlassVibe Dynamic Island overlay using SYSTEM_ALERT_WINDOW.
 * Respects DisplayCutout / Samsung punch-hole geometry in portrait & landscape,
 * supports Minimal / Compact / Expanded morphing with interactive controls, drag & snap positioning,
 * and cleans up immediately when disabled or overlay permission is revoked.
 */
object GlassVibeOverlayController {

    private var rootContainer: LinearLayout? = null
    private var compactRow: LinearLayout? = null
    private var expandedPanel: LinearLayout? = null
    private var visualizerView: OverlayVisualizerView? = null
    private var albumArtView: ImageView? = null
    private var compactBadgeView: TextView? = null
    private var compactTitleView: TextView? = null
    private var compactSecondaryView: TextView? = null
    private var expandedHeaderTitle: TextView? = null
    private var expandedSubtitle: TextView? = null
    private var expandedProgressBar: ProgressBar? = null
    private var switcherRow: LinearLayout? = null
    private var actionRow: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val _overlayStatus = MutableStateFlow<OverlayStatus>(OverlayStatus.Idle)
    val overlayStatus: StateFlow<OverlayStatus> = _overlayStatus.asStateFlow()

    private var lastState: LiveActivityState = LiveActivityState()
    private var animPhase: Float = 0f
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun clearAllViewRefs() {
        rootContainer = null
        compactRow = null
        expandedPanel = null
        visualizerView = null
        albumArtView = null
        compactBadgeView = null
        compactTitleView = null
        compactSecondaryView = null
        expandedHeaderTitle = null
        expandedSubtitle = null
        expandedProgressBar = null
        switcherRow = null
        actionRow = null
        layoutParams = null
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    fun canDrawOverlay(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun isAttached(): Boolean = rootContainer != null

    @VisibleForTesting
    internal fun getAttachedRootViewForTests(): View? = rootContainer

    @VisibleForTesting
    internal fun getLayoutParamsForTests(): WindowManager.LayoutParams? = layoutParams

    fun syncIfEnabled(context: Context, state: LiveActivityState) {
        val appCtx = context.applicationContext ?: context
        val prefs = UserPreferencesRepository.getLivePreferences(appCtx)

        if (!prefs.livePillEnabled || !prefs.liveOverlayOptIn || state.kind == LiveActivityKind.IDLE) {
            dismissWithStatus(appCtx, OverlayStatus.Idle)
            return
        }

        if (!canDrawOverlay(appCtx)) {
            dismissWithStatus(appCtx, OverlayStatus.PermissionRequired)
            return
        }

        runOnMain {
            lastState = state
            animPhase = (animPhase + 0.55f) % 62.8f
            val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            if (wm == null) {
                _overlayStatus.value = OverlayStatus.Error("WindowManager service unavailable.")
                return@runOnMain
            }
            if (rootContainer == null) {
                attach(appCtx, wm, state, prefs)
            } else {
                bindContent(appCtx, wm, state, prefs)
            }
        }
    }

    fun onDisplayChanged(context: Context) {
        val appCtx = context.applicationContext ?: context
        val prefs = UserPreferencesRepository.getLivePreferences(appCtx)
        runOnMain {
            if (rootContainer == null) return@runOnMain
            val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return@runOnMain
            repositionAndClamp(appCtx, wm, lastState, prefs)
        }
    }

    fun dismiss(context: Context) {
        dismissWithStatus(context, OverlayStatus.Idle)
    }

    private fun dismissWithStatus(context: Context, nextStatus: OverlayStatus) {
        val appCtx = context.applicationContext ?: context
        if (Looper.myLooper() != Looper.getMainLooper() && rootContainer == null) {
            _overlayStatus.value = nextStatus
        }
        runOnMain {
            val view = rootContainer
            if (view != null) {
                val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                runCatching { wm?.removeView(view) }
            }
            clearAllViewRefs()
            _overlayStatus.value = nextStatus
        }
    }

    private fun resolveAccentArgb(context: Context, prefs: LivePreferences): Int {
        return prefs.accentArgb?.toInt()
            ?: ThemeManager.activeTheme.value.primaryAccentArgb.toInt()
    }

    private fun resolveSurfaceColors(
        context: Context,
        prefs: LivePreferences,
        accent: Int
    ): Pair<Int, Int> {
        val isDarkTheme = ThemeManager.isDarkMode.value
        val bg = when (prefs.glassAppearance) {
            LiveGlassAppearance.OBSIDIAN -> Color.argb(242, 14, 10, 26)
            LiveGlassAppearance.FROSTED -> if (isDarkTheme) Color.argb(226, 30, 24, 48) else Color.argb(236, 248, 244, 255)
            LiveGlassAppearance.CRYSTAL -> if (isDarkTheme) Color.argb(198, 20, 16, 36) else Color.argb(208, 255, 255, 255)
            LiveGlassAppearance.ADAPTIVE -> if (isDarkTheme) Color.argb(235, 18, 14, 32) else Color.argb(240, 251, 246, 255)
        }
        val textPrimary = if (prefs.glassAppearance == LiveGlassAppearance.OBSIDIAN || isDarkTheme) {
            Color.WHITE
        } else {
            Color.rgb(24, 18, 40)
        }
        return bg to textPrimary
    }

    private fun attach(
        context: Context,
        wm: WindowManager,
        state: LiveActivityState,
        prefs: LivePreferences
    ) {
        val density = context.resources.displayMetrics.density
        val padH = (12 * density).toInt()
        val padV = (7 * density).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, padV)
            clipChildren = true
            clipToPadding = false
        }

        // Compact / Minimal top bar
        val cRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val vizSize = (24 * density).toInt()
        val viz = OverlayVisualizerView(context).apply {
            layoutParams = LinearLayout.LayoutParams(vizSize, vizSize)
        }
        val artView = ImageView(context).apply {
            val sz = (26 * density).toInt()
            layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
                marginEnd = (6 * density).toInt()
            }
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
        }
        val titleTv = TextView(context).apply {
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (8 * density).toInt()
                marginEnd = (8 * density).toInt()
            }
        }
        val badgeTv = TextView(context).apply {
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setPadding((8 * density).toInt(), (3 * density).toInt(), (8 * density).toInt(), (3 * density).toInt())
        }
        val secTv = TextView(context).apply {
            textSize = 11f
            setPadding((6 * density).toInt(), 0, 0, 0)
            visibility = View.GONE
        }

        cRow.addView(artView)
        cRow.addView(viz)
        cRow.addView(titleTv)
        cRow.addView(badgeTv)
        cRow.addView(secTv)
        root.addView(cRow)

        // Expanded panel
        val ePanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, (8 * density).toInt(), 0, (2 * density).toInt())
            visibility = View.GONE
        }

        val eHeader = TextView(context).apply {
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val eSub = TextView(context).apply {
            textSize = 11.5f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, (2 * density).toInt(), 0, (6 * density).toInt())
        }
        val eProg = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (4 * density).toInt()
            ).apply {
                bottomMargin = (8 * density).toInt()
            }
        }
        val sRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START
            setPadding(0, 0, 0, (6 * density).toInt())
            visibility = View.GONE
        }
        val aRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        ePanel.addView(eHeader)
        ePanel.addView(eSub)
        ePanel.addView(eProg)
        ePanel.addView(sRow)
        ePanel.addView(aRow)
        root.addView(ePanel)

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        rootContainer = root
        compactRow = cRow
        expandedPanel = ePanel
        visualizerView = viz
        albumArtView = artView
        compactTitleView = titleTv
        compactBadgeView = badgeTv
        compactSecondaryView = secTv
        expandedHeaderTitle = eHeader
        expandedSubtitle = eSub
        expandedProgressBar = eProg
        switcherRow = sRow
        actionRow = aRow
        layoutParams = params

        installDragTouchListener(context, wm, root, params)

        val attachResult = runCatching {
            wm.addView(root, params)
        }

        if (attachResult.isFailure) {
            clearAllViewRefs()
            val err = attachResult.exceptionOrNull()
            _overlayStatus.value = OverlayStatus.Error(
                err?.message ?: err?.javaClass?.simpleName ?: "Failed to attach floating overlay window."
            )
            return
        }

        _overlayStatus.value = OverlayStatus.Attached
        bindContent(context, wm, state, prefs)
    }

    private fun installDragTouchListener(
        context: Context,
        wm: WindowManager,
        root: View,
        params: WindowManager.LayoutParams
    ) {
        val density = context.resources.displayMetrics.density
        val marginPx = (10 * density).toInt()
        val snapThresholdPx = (24 * density).toInt()
        val slopPx = (8 * density).toInt()

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        root.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (abs(dx) > slopPx || abs(dy) > slopPx) {
                        moved = true
                        val metrics = readScreenMetrics(context, wm, root)
                        val w = root.width.takeIf { it > 0 } ?: expectedWidthPx(context, lastState.presentationMode, metrics)
                        val h = root.height.takeIf { it > 0 } ?: (48 * density).toInt()
                        val minX = metrics.cutoutLeftPx + marginPx
                        val maxX = (metrics.screenWidthPx - metrics.cutoutRightPx - marginPx - w).coerceAtLeast(minX)
                        val minY = OverlayGeometry.safeTopClearancePx(metrics, marginPx / 2)
                        val maxY = (metrics.screenHeightPx - metrics.navBarBottomPx - marginPx - h).coerceAtLeast(minY)
                        params.x = (startX + dx).coerceIn(minX, maxX)
                        params.y = (startY + dy).coerceIn(minY, maxY)
                        runCatching { wm.updateViewLayout(root, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        val metrics = readScreenMetrics(context, wm, root)
                        val w = root.width.takeIf { it > 0 } ?: expectedWidthPx(context, lastState.presentationMode, metrics)
                        val h = root.height.takeIf { it > 0 } ?: (48 * density).toInt()
                        val (snappedPref, sx, sy) = OverlayGeometry.snapAfterDrag(
                            rawX = params.x,
                            rawY = params.y,
                            overlayWidthPx = w,
                            overlayHeightPx = h,
                            metrics = metrics,
                            marginPx = marginPx,
                            snapThresholdPx = snapThresholdPx
                        )
                        params.x = sx
                        params.y = sy
                        runCatching { wm.updateViewLayout(root, params) }
                        val curPrefs = UserPreferencesRepository.getLivePreferences(context)
                        UserPreferencesRepository.saveLivePreferences(
                            context,
                            curPrefs.copy(
                                positionPref = snappedPref,
                                overlayOffsetX = sx,
                                overlayOffsetY = sy
                            )
                        )
                    } else {
                        val curPrefs = UserPreferencesRepository.getLivePreferences(context)
                        if (curPrefs.hapticsEnabled) HapticHelper.tick(context)
                        GlassVibeLiveManager.toggleExpanded(context)
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    moved = false
                    repositionAndClamp(context, wm, lastState, UserPreferencesRepository.getLivePreferences(context))
                    true
                }
                else -> false
            }
        }
    }

    private fun bindContent(
        context: Context,
        wm: WindowManager,
        state: LiveActivityState,
        prefs: LivePreferences
    ) {
        val root = rootContainer ?: return
        val params = layoutParams ?: return
        val density = context.resources.displayMetrics.density
        val perfMode = ThemeManager.performanceMode.value
        val allowMotion = prefs.animationIntensity != LiveAnimationIntensity.REDUCED &&
            perfMode != PerformanceMode.REDUCED_MOTION

        if (allowMotion) {
            val dur = if (prefs.animationIntensity == LiveAnimationIntensity.FULL) 220L else 130L
            runCatching {
                TransitionManager.beginDelayedTransition(root, AutoTransition().setDuration(dur))
            }
        }

        val accent = resolveAccentArgb(context, prefs)
        val (bgColor, textPrimary) = resolveSurfaceColors(context, prefs, accent)
        val textSecondary = if (textPrimary == Color.WHITE) Color.rgb(190, 178, 210) else Color.rgb(92, 78, 120)
        val mode = state.presentationMode

        val metrics = readScreenMetrics(context, wm, root)
        val targetWidth = expectedWidthPx(context, mode, metrics)

        val cornerRadius = when (mode) {
            LivePresentationMode.MINIMAL -> 20f * density
            LivePresentationMode.COMPACT -> 24f * density
            LivePresentationMode.EXPANDED -> 26f * density
        }

        val topShade = Color.argb(
            Color.alpha(bgColor),
            (Color.red(bgColor) + 12).coerceAtMost(255),
            (Color.green(bgColor) + 14).coerceAtMost(255),
            (Color.blue(bgColor) + 18).coerceAtMost(255)
        )
        root.elevation = 10f * density
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(topShade, bgColor)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            this.cornerRadius = cornerRadius
            setStroke(
                (1.1f * density).toInt().coerceAtLeast(1),
                Color.argb(if (state.isActiveSession) 168 else 112, Color.red(accent), Color.green(accent), Color.blue(accent))
            )
        }

        visualizerView?.bind(
            kind = state.kind,
            progress = state.progress,
            active = state.isActiveSession,
            accentColor = accent,
            phase = animPhase
        )

        val showArt = state.kind == LiveActivityKind.MUSIC && state.mediaAlbumArt != null && mode != LivePresentationMode.MINIMAL
        albumArtView?.apply {
            if (showArt) {
                setImageBitmap(state.mediaAlbumArt)
                visibility = View.VISIBLE
            } else {
                setImageDrawable(null)
                visibility = View.GONE
            }
        }

        compactTitleView?.apply {
            text = when {
                mode == LivePresentationMode.MINIMAL -> state.kind.label
                !state.eventBannerText.isNullOrBlank() -> state.eventBannerText
                else -> state.title
            }
            setTextColor(textPrimary)
            visibility = if (mode == LivePresentationMode.MINIMAL) View.GONE else View.VISIBLE
        }

        compactBadgeView?.apply {
            text = state.badge
            setTextColor(accent)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                this.cornerRadius = 14f * density
                setColor(Color.argb(42, Color.red(accent), Color.green(accent), Color.blue(accent)))
                setStroke((0.8f * density).toInt().coerceAtLeast(1), Color.argb(88, Color.red(accent), Color.green(accent), Color.blue(accent)))
            }
        }

        compactSecondaryView?.apply {
            text = if (state.activeKinds.size > 1) "+${state.activeKinds.size - 1}" else ""
            setTextColor(textSecondary)
            visibility = if (mode == LivePresentationMode.COMPACT && state.activeKinds.size > 1) View.VISIBLE else View.GONE
        }

        val ePanel = expandedPanel
        if (mode == LivePresentationMode.EXPANDED && ePanel != null) {
            ePanel.visibility = View.VISIBLE
            expandedHeaderTitle?.apply {
                text = state.title
                setTextColor(textPrimary)
            }
            expandedSubtitle?.apply {
                text = buildString {
                    append(state.subtitle)
                    if (state.kind == LiveActivityKind.CHARGING && state.batteryCurrentMa != null) {
                        append(" • ${state.batteryCurrentMa} mA")
                    }
                }
                setTextColor(textSecondary)
            }
            val frac = state.progress
            expandedProgressBar?.apply {
                if (frac != null) {
                    visibility = View.VISIBLE
                    progress = (frac * 100f).toInt().coerceIn(0, 100)
                } else {
                    visibility = View.GONE
                }
            }
            rebuildSwitcherRow(context, state, accent, textPrimary, textSecondary)
            rebuildActionRow(context, state, accent, textPrimary, textSecondary)
        } else {
            ePanel?.visibility = View.GONE
        }

        params.width = targetWidth
        repositionAndClamp(context, wm, state, prefs)
    }

    private fun rebuildSwitcherRow(
        context: Context,
        state: LiveActivityState,
        accent: Int,
        textPrimary: Int,
        textSecondary: Int
    ) {
        val row = switcherRow ?: return
        row.removeAllViews()
        if (state.activeKinds.size <= 1) {
            row.visibility = View.GONE
            return
        }
        row.visibility = View.VISIBLE
        val density = context.resources.displayMetrics.density
        state.activeKinds.forEach { k ->
            val selected = k == state.kind
            val chip = TextView(context).apply {
                text = k.label
                textSize = 10.5f
                typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (selected) accent else textSecondary)
                setPadding((9 * density).toInt(), (4 * density).toInt(), (9 * density).toInt(), (4 * density).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 12f * density
                    setColor(
                        if (selected) Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent))
                        else Color.argb(26, 190, 178, 210)
                    )
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (6 * density).toInt()
                }
                setOnClickListener {
                    GlassVibeLiveManager.selectActivityKind(context, k)
                }
            }
            row.addView(chip)
        }
    }

    private fun rebuildActionRow(
        context: Context,
        state: LiveActivityState,
        accent: Int,
        textPrimary: Int,
        textSecondary: Int
    ) {
        val row = actionRow ?: return
        row.removeAllViews()

        fun addBtn(label: String, highlight: Boolean = false, onClick: () -> Unit) {
            val density = context.resources.displayMetrics.density
            val btn = TextView(context).apply {
                text = label
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (highlight) accent else textPrimary)
                setPadding((11 * density).toInt(), (8 * density).toInt(), (11 * density).toInt(), (8 * density).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 14f * density
                    setColor(
                        if (highlight) Color.argb(48, Color.red(accent), Color.green(accent), Color.blue(accent))
                        else Color.argb(32, 190, 178, 210)
                    )
                    if (highlight) {
                        setStroke((0.9f * density).toInt().coerceAtLeast(1), Color.argb(115, Color.red(accent), Color.green(accent), Color.blue(accent)))
                    }
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (6 * density).toInt()
                }
                setOnClickListener { onClick() }
            }
            row.addView(btn)
        }

        when (state.kind) {
            LiveActivityKind.FOCUS -> {
                if (state.focusJustCompleted) {
                    addBtn("Next", highlight = true) { GlassVibeLiveManager.toggleFocus(context) }
                    addBtn("Dismiss") { GlassVibeLiveManager.dismissFocusCompletion(context) }
                } else {
                    addBtn(if (state.focusRunning) "Pause" else "Resume", highlight = true) {
                        GlassVibeLiveManager.toggleFocus(context)
                    }
                    addBtn("Reset") { GlassVibeLiveManager.resetFocus(context) }
                }
            }
            LiveActivityKind.STOPWATCH -> {
                addBtn(if (state.stopwatchRunning) "Pause" else "Resume", highlight = true) {
                    GlassVibeLiveManager.toggleStopwatch(context)
                }
                if (state.stopwatchRunning) {
                    addBtn("Lap") { GlassVibeLiveManager.lapStopwatch(context) }
                }
                addBtn("Reset") { GlassVibeLiveManager.resetStopwatch(context) }
            }
            LiveActivityKind.MUSIC -> {
                addBtn("Prev") { GlassVibeLiveManager.mediaPrevious(context) }
                addBtn(if (state.mediaPlaying) "Pause" else "Play", highlight = true) {
                    GlassVibeLiveManager.mediaPlayPause(context)
                }
                addBtn("Next") { GlassVibeLiveManager.mediaNext(context) }
            }
            LiveActivityKind.GAME -> {
                addBtn("Open", highlight = true) {
                    val open = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        state.gameId?.let { putExtra(BaseGlassWidgetProvider.EXTRA_OPEN_GAME_ID, it) }
                    }
                    runCatching { context.startActivity(open) }
                    GlassVibeLiveManager.collapse(context)
                }
                addBtn("End") { GlassVibeLiveManager.endGameSession(context) }
            }
            LiveActivityKind.CHARGING -> {
                addBtn("Ambient", highlight = true) {
                    val open = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra(GlassVibeLiveActionReceiver.EXTRA_OPEN_AMBIENT, true)
                    }
                    runCatching { context.startActivity(open) }
                    GlassVibeLiveManager.collapse(context)
                }
            }
            LiveActivityKind.IDLE -> Unit
        }

        val spacer = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        row.addView(spacer)

        addBtn("▾") { GlassVibeLiveManager.collapse(context) }
        addBtn("✕") {
            UserPreferencesRepository.setLiveOverlayOptIn(context, false)
            dismiss(context)
            GlassVibeLiveManager.refresh(context)
        }
    }

    private fun expectedWidthPx(
        context: Context,
        mode: LivePresentationMode,
        metrics: OverlayScreenMetrics
    ): Int {
        val density = context.resources.displayMetrics.density
        val maxAvail = (metrics.screenWidthPx - (24 * density).toInt()).coerceAtLeast((140 * density).toInt())
        return when (mode) {
            LivePresentationMode.MINIMAL -> minOf((122 * density).toInt(), maxAvail)
            LivePresentationMode.COMPACT -> minOf((244 * density).toInt(), maxAvail)
            LivePresentationMode.EXPANDED -> minOf((344 * density).toInt(), maxAvail)
        }
    }

    private fun repositionAndClamp(
        context: Context,
        wm: WindowManager,
        state: LiveActivityState,
        prefs: LivePreferences
    ) {
        val root = rootContainer ?: return
        val params = layoutParams ?: return
        val density = context.resources.displayMetrics.density
        val marginPx = (10 * density).toInt()
        val metrics = readScreenMetrics(context, wm, root)
        val w = expectedWidthPx(context, state.presentationMode, metrics)
        val h = root.height.takeIf { it > 0 } ?: when (state.presentationMode) {
            LivePresentationMode.MINIMAL -> (38 * density).toInt()
            LivePresentationMode.COMPACT -> (44 * density).toInt()
            LivePresentationMode.EXPANDED -> (176 * density).toInt()
        }
        val (x, y) = OverlayGeometry.computePositionPx(
            positionPref = prefs.positionPref,
            customOffsetX = prefs.overlayOffsetX,
            customOffsetY = prefs.overlayOffsetY,
            overlayWidthPx = w,
            overlayHeightPx = h,
            metrics = metrics,
            marginPx = marginPx
        )
        params.x = x
        params.y = y
        val updateRes = runCatching { wm.updateViewLayout(root, params) }
        if (updateRes.isFailure) {
            val err = updateRes.exceptionOrNull()
            clearAllViewRefs()
            _overlayStatus.value = OverlayStatus.Error(
                err?.message ?: err?.javaClass?.simpleName ?: "Overlay window detached unexpectedly."
            )
        }
    }

    @VisibleForTesting
    internal fun readScreenMetrics(
        context: Context,
        wm: WindowManager,
        attachedView: View? = null
    ): OverlayScreenMetrics {
        val statusBarFallback = runCatching {
            val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
            if (resId > 0) context.resources.getDimensionPixelSize(resId) else (24 * context.resources.displayMetrics.density).toInt()
        }.getOrDefault((24 * context.resources.displayMetrics.density).toInt())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val winMetrics = wm.currentWindowMetrics
            val bounds = winMetrics.bounds
            val insets = winMetrics.windowInsets
            val statusInsets = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
            val navInsets = insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
            val cutout = insets.displayCutout
            return OverlayScreenMetrics(
                screenWidthPx = bounds.width(),
                screenHeightPx = bounds.height(),
                statusBarTopPx = maxOf(statusInsets.top, statusBarFallback),
                cutoutTopPx = cutout?.safeInsetTop ?: 0,
                cutoutLeftPx = cutout?.safeInsetLeft ?: 0,
                cutoutRightPx = cutout?.safeInsetRight ?: 0,
                navBarBottomPx = navInsets.bottom,
                cutoutCenterBounds = cutout?.boundingRectTop
            )
        }

        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay?.getRealMetrics(dm)
        val cutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            attachedView?.rootWindowInsets?.displayCutout
        } else null

        return OverlayScreenMetrics(
            screenWidthPx = dm.widthPixels.takeIf { it > 0 } ?: context.resources.displayMetrics.widthPixels,
            screenHeightPx = dm.heightPixels.takeIf { it > 0 } ?: context.resources.displayMetrics.heightPixels,
            statusBarTopPx = statusBarFallback,
            cutoutTopPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) (cutout?.safeInsetTop ?: 0) else 0,
            cutoutLeftPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) (cutout?.safeInsetLeft ?: 0) else 0,
            cutoutRightPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) (cutout?.safeInsetRight ?: 0) else 0,
            navBarBottomPx = 0,
            cutoutCenterBounds = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) cutout?.boundingRectTop else null
        )
    }
}
