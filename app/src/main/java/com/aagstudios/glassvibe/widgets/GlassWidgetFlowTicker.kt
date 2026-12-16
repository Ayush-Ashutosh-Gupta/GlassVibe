package com.aagstudios.glassvibe.widgets

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.RemoteViews
import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.WidgetCapabilitySpec
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure Kotlin slosh burst frame specification (testable on pure JVM).
 */
data class SloshFrameState(
    val frameIndex: Int,
    val wavePhaseRad: Float,
    val amplitudeScale: Float,
    val transientTiltDeg: Float,
    val frameDelayMs: Long,
    val isSettlingFrame: Boolean
)

/**
 * Battery-friendly, event-driven widget coordinator.
 */
object GlassWidgetFlowTicker {

    private const val REFRESH_JOB_ID = 44021

    fun isBurstActive(appWidgetId: Int): Boolean {
        return activeBursts.containsKey(appWidgetId)
    }
    private val backgroundScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val activeBursts = ConcurrentHashMap<Int, Job>()
    private val burstGenerations = ConcurrentHashMap<Int, AtomicLong>()

    /**
     * Generates [frameCount] visually distinct damped slosh frames plus 1 final resting settle frame.
     * Wave amplitude and transient tilt decay exponentially scaled by fluid viscosity without jumps.
     */
    fun computeSloshBurstFrames(
        viscosity: FluidViscosity,
        frameCount: Int = 10
    ): List<SloshFrameState> {
        val clampedCount = frameCount.coerceIn(8, 12)
        val frames = ArrayList<SloshFrameState>(clampedCount + 1)
        val initialTilt = when (viscosity) {
            FluidViscosity.MERCURY -> 15f
            FluidViscosity.WATER -> 13f
            FluidViscosity.NEON_GEL -> 10f
            FluidViscosity.HONEY -> 7.5f
        }
        val decayRate = when (viscosity) {
            FluidViscosity.WATER -> 0.24f
            FluidViscosity.MERCURY -> 0.28f
            FluidViscosity.NEON_GEL -> 0.34f
            FluidViscosity.HONEY -> 0.40f
        }
        val baseDelayMs = when (viscosity) {
            FluidViscosity.MERCURY -> 75L
            FluidViscosity.WATER -> 85L
            FluidViscosity.NEON_GEL -> 95L
            FluidViscosity.HONEY -> 110L
        }

        for (i in 0 until clampedCount) {
            val t = i.toFloat() / clampedCount.toFloat()
            val envelope = exp(-decayRate * i.toFloat())
            val wavePhase = 0.65f + (i + 1) * (0.85f * viscosity.waveSpeedScale)
            val amplitudeScale = 1.0f + (1.05f * envelope)
            val tiltOsc = cos((t * 3.0f * PI).toDouble()).toFloat() * initialTilt * envelope
            frames.add(
                SloshFrameState(
                    frameIndex = i,
                    wavePhaseRad = wavePhase,
                    amplitudeScale = amplitudeScale,
                    transientTiltDeg = tiltOsc,
                    frameDelayMs = baseDelayMs + (i * 4L),
                    isSettlingFrame = false
                )
            )
        }

        // Final deterministic settle frame restoring resting surface smoothly
        frames.add(
            SloshFrameState(
                frameIndex = clampedCount,
                wavePhaseRad = 0.65f,
                amplitudeScale = 1.0f,
                transientTiltDeg = 0f,
                frameDelayMs = 0L,
                isSettlingFrame = true
            )
        )
        return frames
    }

    fun ensureRefreshJobScheduled(context: Context) {
        val appContext = context.applicationContext
        if (!GlassWidgetStore.hasAnyActiveWidgets(appContext)) {
            cancelRefreshJob(appContext)
            return
        }
        try {
            val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (scheduler.getPendingJob(REFRESH_JOB_ID) != null) return
            val component = ComponentName(appContext, GlassWidgetRefreshJobService::class.java)
            val builder = JobInfo.Builder(REFRESH_JOB_ID, component)
                .setPeriodic(15 * 60 * 1000L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                builder.setRequiresBatteryNotLow(true)
            }
            val info = builder.build()
            val result = scheduler.schedule(info)
            GlassWidgetLogger.info(appContext, "GlassWidgetFlowTicker", "Scheduled periodic JobScheduler status=$result")
        } catch (e: Exception) {
            GlassWidgetLogger.error(appContext, "GlassWidgetFlowTicker", "Failed to schedule refresh job", e)
        }
    }

    fun cancelRefreshJob(context: Context) {
        try {
            val scheduler = context.applicationContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            scheduler?.cancel(REFRESH_JOB_ID)
        } catch (_: Exception) {
        }
    }

    fun updateSingleWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        wavePhase: Float? = null,
        bypassCache: Boolean = false
    ): Boolean {
        val info = try {
            appWidgetManager.getAppWidgetInfo(appWidgetId)
        } catch (_: Exception) {
            null
        }
        val providerClassName = info?.provider?.className
        val providerSimple = providerClassName?.substringAfterLast('.')
        val category = if (providerSimple != null) {
            AppWidgetPinHelper.getCategoryForProviderName(providerSimple)
        } else {
            val existing = GlassWidgetStore.getInstanceOrNull(context, appWidgetId)
            val item = existing?.let { WidgetCatalogRepository.findById(it.widgetId) }
            item?.category ?: WidgetCategory.CLOCKS
        }
        val resolvedSimple = providerSimple ?: AppWidgetPinHelper.getProviderClassForCategory(category).simpleName
        return BaseGlassWidgetProvider.updateInstance(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetId = appWidgetId,
            providerSimpleName = resolvedSimple,
            fallbackCategory = category,
            wavePhase = wavePhase,
            bypassCache = bypassCache
        )
    }

    fun updateAllWidgets(context: Context, wavePhase: Float? = null) {
        val appContext = context.applicationContext
        backgroundScope.launch {
            updateAllWidgetsNow(appContext, wavePhase)
        }
    }

    suspend fun updateAllWidgetsNow(context: Context, wavePhase: Float? = null): Int {
        val appContext = context.applicationContext
        val appWidgetManager = AppWidgetManager.getInstance(appContext)
        if (appWidgetManager == null) {
            GlassWidgetLogger.warn(appContext, "GlassWidgetFlowTicker", "AppWidgetManager null in updateAllWidgetsNow")
            return 0
        }
        var updatedCount = 0
        AppWidgetPinHelper.allProviderClasses.forEach { providerClass ->
            try {
                val component = ComponentName(appContext, providerClass)
                val ids = appWidgetManager.getAppWidgetIds(component)
                if (ids != null && ids.isNotEmpty()) {
                    val simpleName = providerClass.simpleName
                    val category = AppWidgetPinHelper.getCategoryForProviderName(simpleName)
                    for (id in ids) {
                        val ok = BaseGlassWidgetProvider.updateInstance(
                            context = appContext,
                            appWidgetManager = appWidgetManager,
                            appWidgetId = id,
                            providerSimpleName = simpleName,
                            fallbackCategory = category,
                            wavePhase = wavePhase,
                            bypassCache = false
                        )
                        if (ok) updatedCount++
                    }
                }
            } catch (e: Exception) {
                GlassWidgetLogger.error(appContext, "GlassWidgetFlowTicker", "updateAllWidgetsNow failed for ${providerClass.simpleName}", e)
            }
        }
        if (GlassWidgetStore.hasAnyActiveWidgets(appContext)) {
            WidgetMotionService.ensureRunning(appContext)
        } else {
            WidgetMotionService.stop(appContext)
        }
        return updatedCount
    }

    /**
     * Runs an interactive 10-frame damped slosh burst + resting settle frame (11 total updates)
     * scoped strictly to [appWidgetId]. Uses partiallyUpdateAppWidget() so only the transparent
     * `@id/widget_liquid_image` bitmap is transmitted across Binder while native controls & cached
     * static glass background stay untouched.
     */
    fun triggerSloshBurst(
        context: Context,
        appWidgetId: Int,
        onComplete: (() -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        val genCounter = burstGenerations.computeIfAbsent(appWidgetId) { AtomicLong(0L) }
        val myGeneration = genCounter.incrementAndGet()
        activeBursts[appWidgetId]?.cancel()

        lateinit var job: Job
        job = backgroundScope.launch {
            try {
                val appWidgetManager = AppWidgetManager.getInstance(appContext) ?: return@launch
                val cfg = GlassWidgetStore.getInstanceOrNull(appContext, appWidgetId) ?: return@launch
                val widget = WidgetCatalogRepository.findById(cfg.widgetId) ?: return@launch
                val layoutId = HybridWidgetRemoteViewsBinder.layoutForCategory(widget.category)
                val sysData = RealSystemDataProvider.snapshotAll(appContext)
                val custom = WidgetThemeResolver.stamp(appContext, cfg.customization)
                val frames = computeSloshBurstFrames(custom.viscosity, frameCount = 10)
                val cap = WidgetCapabilitySpec.forWidget(widget)
                val sharedMode = if (IosWidgetRouting.forceFullCanvas(widget.id)) {
                    SharedRenderMode.REMOTE_FULL_CANVAS
                } else when {
                    cap.usesNativeTextClock -> SharedRenderMode.REMOTE_WITH_NATIVE_CLOCK
                    cap.usesNativeChronometer -> SharedRenderMode.REMOTE_WITH_NATIVE_CHRONO
                    cap.hasInteractiveRemoteControls -> SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE
                    else -> SharedRenderMode.REMOTE_FULL_CANVAS
                }

                for (frame in frames) {
                    if (genCounter.get() != myGeneration) return@launch

                    val composite = GlassWidgetBitmapRenderer.renderCompositeLayer(
                        context = appContext,
                        appWidgetId = appWidgetId,
                        widget = widget,
                        customization = custom,
                        widthDp = cfg.widthDp,
                        heightDp = cfg.heightDp,
                        mode = sharedMode,
                        sysData = sysData,
                        wavePhase = if (frame.isSettlingFrame) null else frame.wavePhaseRad,
                        amplitudeScale = frame.amplitudeScale,
                        transientTiltDeg = frame.transientTiltDeg,
                        bypassCache = !frame.isSettlingFrame
                    )

                    val partialViews = RemoteViews(appContext.packageName, layoutId)
                    partialViews.setImageViewBitmap(com.aagstudios.glassvibe.R.id.widget_glass_bg_image, composite)
                    partialViews.setViewVisibility(com.aagstudios.glassvibe.R.id.widget_liquid_image, android.view.View.GONE)
                    partialViews.setViewVisibility(com.aagstudios.glassvibe.R.id.widget_glass_image, android.view.View.GONE)

                    try {
                        appWidgetManager.partiallyUpdateAppWidget(appWidgetId, partialViews)
                    } catch (_: Throwable) {
                        updateSingleWidget(
                            context = appContext,
                            appWidgetManager = appWidgetManager,
                            appWidgetId = appWidgetId,
                            wavePhase = if (frame.isSettlingFrame) null else frame.wavePhaseRad,
                            bypassCache = !frame.isSettlingFrame
                        )
                    }

                    if (frame.frameDelayMs > 0L) {
                        delay(frame.frameDelayMs)
                    }
                }
            } catch (e: Exception) {
                GlassWidgetLogger.error(appContext, "GlassWidgetFlowTicker", "triggerSloshBurst error", e, appWidgetId)
            } finally {
                activeBursts.remove(appWidgetId, job)
                onComplete?.invoke()
            }
        }
        activeBursts[appWidgetId] = job
    }

    /**
     * Triggers slosh bursts on installed battery/liquid widgets upon charger connect/disconnect.
     */
    fun triggerChargingSloshForPowerWidgets(context: Context) {
        val appContext = context.applicationContext
        val instances = GlassWidgetStore.getAllActiveInstances(appContext)
        for (inst in instances) {
            val widget = WidgetCatalogRepository.findById(inst.widgetId) ?: continue
            if (widget.isLiquid && (widget.category == WidgetCategory.BATTERY || widget.id == "liquid_battery_cell" || widget.id == "life_dynamic_bar")) {
                triggerSloshBurst(appContext, inst.appWidgetId)
            }
        }
    }
}
