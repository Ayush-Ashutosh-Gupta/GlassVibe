package com.aagstudios.glassvibe.widgets

import com.aagstudios.glassvibe.widgets.shared.ios.IosGameStore

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.RectF
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.repository.GameProgressRepository
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.SharedWidgetContentRenderer
import com.aagstudios.glassvibe.widgets.shared.SharedWidgetShellRenderer
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import com.aagstudios.glassvibe.widgets.shared.ios.IosCornerPath
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt
import kotlin.math.sqrt

object GlassWidgetBitmapRenderer {

    /**
     * Stamp of the live theme. Blank-palette widgets follow the active palette,
     * so the cache key must change when the palette, mode or custom accents do.
     */
    private fun themeCacheStamp(): String {
        val tm = com.aagstudios.glassvibe.ui.theme.ThemeManager
        val palette = tm.paletteChoice.value.paletteId
        val dark = tm.isDarkMode.value
        val acc = tm.customAccentArgb.value
        val sec = tm.customSecondaryArgb.value
        return "${palette}_${dark}_${acc}_${sec}"
    }


    /**
     * Strict per-layer RemoteViews pixel cap (~340 KB ARGB_8888 per layer) so combined
     * static glass + liquid + shared content layer stays comfortably below Android's
     * 1 MB Binder TransactionTooLargeException limit even on large 4x4/resized widgets.
     */
    const val MAX_REMOTE_BITMAP_PIXELS = 85_000

    /**
     * Animated frames run several times per second, so they use a tighter pixel budget
     * than static layers. The static shell and text layers are cached and only the
     * moving wave frame is rebuilt at this size.
     */
    const val MAX_ANIMATED_BITMAP_PIXELS = 45_000

    private val PHOTO_WIDGET_IDS = setOf("life_photo_frame", "life_photo_spotlight", "deco_transparent_photo")

    private val smoothedLevelMap = ConcurrentHashMap<Int, Float>()

    private val clipPathScratch = ThreadLocal.withInitial { Path() }

    fun clearWidgetState(appWidgetId: Int) {
        smoothedLevelMap.remove(appWidgetId)
    }

    fun hasGraphicOverlay(widgetId: String): Boolean =
        widgetId in GlassWidgetContentDrawers.GRAPHIC_OVERLAY_WIDGET_IDS

    fun resolveLiquidLevel(
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ): Float {
        return when (widget.id) {
            "battery_liquid", "battery_charging_anim", "liquid_battery_cell" ->
                (sysData.battery.levelPercent / 100f).coerceIn(0.10f, 0.92f)
            "liquid_screen_time_beaker" ->
                (sysData.screenTime.totalMinutesToday / 360f).coerceIn(0.15f, 0.90f)
            "life_water_tracker", "liquid_hydro_flask" ->
                (sysData.productivity.waterMl.toFloat() / sysData.productivity.waterGoalMl.coerceAtLeast(1)).coerceIn(0.10f, 0.94f)
            "prod_pomodoro", "liquid_hourglass" ->
                (sysData.productivity.pomodoroSecondsLeft / 1500f).coerceIn(0.10f, 0.92f)
            else -> customization.manualLiquidLevel.coerceIn(0.12f, 0.90f)
        }
    }

    /**
     * Layer 1 (Cached Static Glass Shell): Delegates directly to [SharedWidgetShellRenderer] so
     * preview and home-screen render identical glass gradients, shadows, dual-tint glows, photos,
     * specular meniscus sheen, and neon/frosted rims.
     */
    fun renderStaticBackgroundLayer(
        context: Context,
        appWidgetId: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        widthDp: Int,
        heightDp: Int,
        scaleMultiplier: Float = 1.0f,
        bypassCache: Boolean = false
    ): Bitmap {
        val baseSize = computeRenderPixelSize(widget.sizeType, widthDp, heightDp)
        val clampedMult = scaleMultiplier.coerceIn(0.35f, 1.0f)
        val targetW = (baseSize.first * clampedMult).roundToInt().coerceAtLeast(110)
        val targetH = (baseSize.second * clampedMult).roundToInt().coerceAtLeast(72)

        val photoFile = if (widget.id in PHOTO_WIDGET_IDS) {
            UserPreferencesRepository.getCustomPhotoFile(context)
        } else null
        val photoSig = if (photoFile != null && photoFile.exists()) photoFile.lastModified() else 0L
        val configHash = customization.hashCode()
        val cacheKey = "bg_${appWidgetId}_${widget.id}_${configHash}_${themeCacheStamp()}_${photoSig}_${targetW}x${targetH}"

        if (!bypassCache) {
            WidgetBitmapCache.get(cacheKey)?.let { return it }
        }

        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        SharedWidgetShellRenderer.drawBackgroundShell(
            canvas = canvas,
            width = targetW.toFloat(),
            height = targetH.toFloat(),
            customization = customization,
            photoFile = photoFile,
            includeOuterShadowMargin = true
        )
        SharedWidgetShellRenderer.drawForegroundOverlay(
            canvas = canvas,
            width = targetW.toFloat(),
            height = targetH.toFloat(),
            customization = customization,
            includeOuterShadowMargin = true
        )

        WidgetBitmapCache.put(cacheKey, bitmap)
        return bitmap
    }

    /**
     * Layer 2 (Animated Liquid Wave): Transparent canvas clipped to the card's rounded bounds.
     * Honors [WidgetCustomization.viscosity] and [WidgetCustomization.secondaryTintIndex].
     */
    fun renderLiquidLayer(
        context: Context,
        appWidgetId: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        widthDp: Int,
        heightDp: Int,
        sysData: RealSystemDataState = RealSystemDataProvider.snapshotAll(context),
        wavePhase: Float? = null,
        amplitudeScale: Float = 1.0f,
        transientTiltDeg: Float = 0f,
        bypassCache: Boolean = false,
        scaleMultiplier: Float = 1.0f
    ): Bitmap {
        val baseSize = computeRenderPixelSize(widget.sizeType, widthDp, heightDp)
        val clampedMult = scaleMultiplier.coerceIn(0.35f, 1.0f)
        val targetW = (baseSize.first * clampedMult).roundToInt().coerceAtLeast(110)
        val targetH = (baseSize.second * clampedMult).roundToInt().coerceAtLeast(72)

        val rawLevel = resolveLiquidLevel(widget, customization, sysData)
        val levelPct = (rawLevel * 100f).roundToInt()
        val configHash = customization.hashCode()
        val cacheKey = "liq_${appWidgetId}_${widget.id}_${configHash}_${themeCacheStamp()}_${levelPct}_${targetW}x${targetH}"

        val cacheable = wavePhase == null && transientTiltDeg == 0f
        if (!bypassCache && cacheable) {
            WidgetBitmapCache.get(cacheKey)?.let { return it }
        }

        val smoothedLevel = if (wavePhase == null) {
            val prev = smoothedLevelMap[appWidgetId] ?: rawLevel
            val next = prev + (rawLevel - prev) * 0.55f
            smoothedLevelMap[appWidgetId] = next
            next
        } else {
            smoothedLevelMap[appWidgetId] ?: rawLevel
        }

        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cardRect = SharedWidgetShellRenderer.computeCardRect(targetW.toFloat(), targetH.toFloat(), true)
        val cornerRadius = SharedWidgetShellRenderer.computeCornerRadius(targetW.toFloat(), targetH.toFloat(), customization)
        val clipPath = clipPathScratch.get()!!
        IosCornerPath.addTo(clipPath, cardRect, cornerRadius)

        val tokens = WidgetVisualTokens.resolve(context, customization)
        val effPhase = wavePhase ?: 0.65f
        val effTilt = if (customization.useSensorPhysics) {
            transientTiltDeg
        } else {
            customization.manualTiltAngleDeg + transientTiltDeg
        }

        canvas.save()
        canvas.clipPath(clipPath)
        SharedWidgetShellRenderer.drawDynamicLiquidWave(
            canvas = canvas,
            width = targetW,
            height = targetH,
            level = smoothedLevel,
            primaryLiquid = tokens.liquidPrimary,
            secondaryLiquid = tokens.liquidSecondary,
            wavePhase = effPhase,
            tiltDeg = effTilt,
            amplitudeScale = amplitudeScale,
            viscosity = customization.viscosity
        )
        canvas.restore()

        if (cacheable) {
            WidgetBitmapCache.put(cacheKey, bitmap)
        }
        return bitmap
    }

    /**
     * Layer 3 (Shared Canvas Content Layer): Invokes [SharedWidgetContentRenderer] so every widget
     * on the home screen displays the exact same Apple-luxury geometry, fonts, icons, rings,
     * sparklines, and typography as the Studio/in-app Compose preview.
     */
    fun renderSharedContentLayer(
        context: Context,
        appWidgetId: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        widthDp: Int,
        heightDp: Int,
        sysData: RealSystemDataState = RealSystemDataProvider.snapshotAll(context),
        mode: SharedRenderMode = SharedRenderMode.REMOTE_FULL_CANVAS,
        bypassCache: Boolean = false,
        scaleMultiplier: Float = 1.0f
    ): Bitmap {
        val baseSize = computeRenderPixelSize(widget.sizeType, widthDp, heightDp)
        val clampedMult = scaleMultiplier.coerceIn(0.35f, 1.0f)
        val targetW = (baseSize.first * clampedMult).roundToInt().coerceAtLeast(110)
        val targetH = (baseSize.second * clampedMult).roundToInt().coerceAtLeast(72)

        val sig = buildDataSignature(widget, sysData, UserPreferencesRepository.dataVersion.value, mode != SharedRenderMode.REMOTE_FULL_CANVAS)
        val cacheKey = "sh_${appWidgetId}_${widget.id}_${customization.hashCode()}_${themeCacheStamp()}_${mode.name}_${sig}_${targetW}x${targetH}"

        if (!bypassCache) {
            WidgetBitmapCache.get(cacheKey)?.let { return it }
        }

        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        SharedWidgetContentRenderer.drawContent(
            context = context,
            canvas = canvas,
            width = targetW,
            height = targetH,
            appWidgetId = appWidgetId,
            widget = widget,
            customization = customization,
            sysData = sysData,
            mode = mode
        )

        WidgetBitmapCache.put(cacheKey, bitmap)
        return bitmap
    }

    /**
     * Single composite bitmap for launcher RemoteViews: draws shell, optional liquid wave,
     * shared canvas content in the requested [mode], then the foreground overlay in the same
     * order as the in-app [WidgetRenderer]. One bitmap replaces three separate layers so the
     * binder transaction stays small and every layer shares identical bounds.
     */
    fun renderCompositeLayer(
        context: Context,
        appWidgetId: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        widthDp: Int,
        heightDp: Int,
        mode: SharedRenderMode,
        sysData: RealSystemDataState = RealSystemDataProvider.snapshotAll(context),
        wavePhase: Float? = null,
        amplitudeScale: Float = 1.0f,
        transientTiltDeg: Float = 0f,
        bypassCache: Boolean = false,
        scaleMultiplier: Float = 1.0f
    ): Bitmap {
        // App icon widgets render a transparent square: the real icon clipped to the chosen
        // shape at home-screen icon size, with no shell, panel, credit or animation.
        if (com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting.isShortcut(widget.id)) {
            val mult = scaleMultiplier.coerceIn(0.35f, 1.0f)
            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            val sideDp = minOf(widthDp, heightDp).coerceIn(40, 300)
            var sidePx = (sideDp * density * mult).roundToInt().coerceAtLeast(48)
            if (sidePx * sidePx > MAX_REMOTE_BITMAP_PIXELS) {
                sidePx = sqrt(MAX_REMOTE_BITMAP_PIXELS.toFloat()).roundToInt().coerceAtLeast(48)
            }
            val cfg = com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore.load(context, appWidgetId)
            val cacheKey = "sc_${appWidgetId}_${widget.id}_${customization.hashCode()}_" +
                "${themeCacheStamp()}_${com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore.storeVersion()}_" +
                "${mode.name}_${cfg?.hashCode()}_${sidePx}x${sidePx}"
            if (!bypassCache) {
                WidgetBitmapCache.get(cacheKey)?.let { return it }
            }
            val bitmap = Bitmap.createBitmap(sidePx, sidePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetDrawer.draw(
                context = context,
                canvas = canvas,
                width = sidePx,
                height = sidePx,
                appWidgetId = appWidgetId,
                widget = widget,
                customization = customization,
                sysData = sysData,
                mode = SharedRenderMode.REMOTE_FULL_CANVAS,
                wavePhase = null,
                tiltDeg = 0f
            )
            if (!bypassCache) {
                WidgetBitmapCache.put(cacheKey, bitmap)
            }
            return bitmap
        }

        val baseSize = computeRenderPixelSize(widget.sizeType, widthDp, heightDp)
        val clampedMult = scaleMultiplier.coerceIn(0.35f, 1.0f)
        val targetW = (baseSize.first * clampedMult).roundToInt().coerceAtLeast(110)
        val targetH = (baseSize.second * clampedMult).roundToInt().coerceAtLeast(72)

        val photoFile = if (widget.id in PHOTO_WIDGET_IDS) {
            UserPreferencesRepository.getCustomPhotoFile(context)
        } else null
        val photoSig = if (photoFile != null && photoFile.exists()) photoFile.lastModified() else 0L
        val isLiquidWidget = widget.isLiquid || widget.category == WidgetCategory.LIQUID
        val isDynamicBar = widget.id == "life_dynamic_bar"
        val hasLiquidBody = isLiquidWidget && !isDynamicBar
        val sig = buildDataSignature(
            widget = widget,
            sys = sysData,
            dataVersion = UserPreferencesRepository.dataVersion.value,
            skipOverlayText = mode != SharedRenderMode.REMOTE_FULL_CANVAS
        )
        val liquidKey = if (hasLiquidBody) {
            (resolveLiquidLevel(widget, customization, sysData) * 100f).roundToInt().toString()
        } else ""
        val configHash = customization.hashCode()
        val themeStamp = themeCacheStamp()
        val effTilt = if (customization.useSensorPhysics) {
            transientTiltDeg
        } else {
            customization.manualTiltAngleDeg + transientTiltDeg
        }

        if (wavePhase == null && !isDynamicBar) {
            val cacheKey = "cmp_${appWidgetId}_${widget.id}_${configHash}_${themeStamp}_" +
                "${mode.name}_${sig}_${photoSig}_${liquidKey}_${effTilt.roundToInt()}_${targetW}x${targetH}"

            if (!bypassCache) {
                WidgetBitmapCache.get(cacheKey)?.let { return it }
            }

            val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawCompositeUnderlay(canvas, targetW, targetH, customization, photoFile)
            if (hasLiquidBody) {
                drawCompositeLiquid(
                    context = context,
                    canvas = canvas,
                    appWidgetId = appWidgetId,
                    targetW = targetW,
                    targetH = targetH,
                    widget = widget,
                    customization = customization,
                    sysData = sysData,
                    wavePhase = null,
                    amplitudeScale = amplitudeScale,
                    transientTiltDeg = transientTiltDeg
                )
            }
            drawCompositeOverlay(
                context = context,
                canvas = canvas,
                appWidgetId = appWidgetId,
                targetW = targetW,
                targetH = targetH,
                widget = widget,
                customization = customization,
                sysData = sysData,
                mode = mode
            )
            drawCompositeDynamics(
                context = context,
                canvas = canvas,
                appWidgetId = appWidgetId,
                targetW = targetW,
                targetH = targetH,
                widget = widget,
                customization = customization,
                sysData = sysData,
                wavePhase = wavePhase,
                tiltDeg = effTilt
            )

            if (!bypassCache) {
                WidgetBitmapCache.put(cacheKey, bitmap)
            }
            return bitmap
        }

        // Dynamic Island capsule: drawn fresh per frame so the pill, live state and pulse stay smooth.
        if (isDynamicBar) {
            val underlayKey = "uc_${appWidgetId}_${widget.id}_${configHash}_${themeStamp}_" +
                "${photoSig}_${targetW}x${targetH}"
            val underlay = WidgetBitmapCache.get(underlayKey) ?: Bitmap.createBitmap(
                targetW, targetH, Bitmap.Config.ARGB_8888
            ).also { bmp ->
                drawCompositeUnderlay(Canvas(bmp), targetW, targetH, customization, photoFile)
                WidgetBitmapCache.put(underlayKey, bmp)
            }
            val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawBitmap(underlay, 0f, 0f, null)
            drawCompositeOverlay(
                context = context,
                canvas = canvas,
                appWidgetId = appWidgetId,
                targetW = targetW,
                targetH = targetH,
                widget = widget,
                customization = customization,
                sysData = sysData,
                mode = mode,
                wavePhase = wavePhase ?: 0.65f,
                tiltDeg = effTilt
            )
            return bitmap
        }

        // Animated frame: reuse cached static shell + cached content/foreground layers.
        val frameScale = if (targetW * targetH > MAX_ANIMATED_BITMAP_PIXELS) {
            sqrt(MAX_ANIMATED_BITMAP_PIXELS.toFloat() / (targetW * targetH).toFloat())
        } else 1f
        val frameW = (targetW * frameScale).roundToInt().coerceAtLeast(110)
        val frameH = (targetH * frameScale).roundToInt().coerceAtLeast(72)

        val underlayKey = "uc_${appWidgetId}_${widget.id}_${configHash}_${themeStamp}_" +
            "${photoSig}_${frameW}x${frameH}"
        val overlayKey = "oc_${appWidgetId}_${widget.id}_${configHash}_${themeStamp}_" +
            "${mode.name}_${sig}_${photoSig}_${liquidKey}_${frameW}x${frameH}"

        val underlay = WidgetBitmapCache.get(underlayKey) ?: Bitmap.createBitmap(
            frameW, frameH, Bitmap.Config.ARGB_8888
        ).also { bmp ->
            drawCompositeUnderlay(Canvas(bmp), frameW, frameH, customization, photoFile)
            WidgetBitmapCache.put(underlayKey, bmp)
        }
        val overlay = WidgetBitmapCache.get(overlayKey) ?: Bitmap.createBitmap(
            frameW, frameH, Bitmap.Config.ARGB_8888
        ).also { bmp ->
            drawCompositeOverlay(
                context = context,
                canvas = Canvas(bmp),
                appWidgetId = appWidgetId,
                targetW = frameW,
                targetH = frameH,
                widget = widget,
                customization = customization,
                sysData = sysData,
                mode = mode
            )
            WidgetBitmapCache.put(overlayKey, bmp)
        }

        val bitmap = Bitmap.createBitmap(frameW, frameH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawBitmap(underlay, 0f, 0f, null)
        if (hasLiquidBody) {
            drawCompositeLiquid(
                context = context,
                canvas = canvas,
                appWidgetId = appWidgetId,
                targetW = frameW,
                targetH = frameH,
                widget = widget,
                customization = customization,
                sysData = sysData,
                wavePhase = wavePhase,
                amplitudeScale = amplitudeScale,
                transientTiltDeg = transientTiltDeg
            )
        }
        canvas.drawBitmap(overlay, 0f, 0f, null)
        drawCompositeDynamics(
            context = context,
            canvas = canvas,
            appWidgetId = appWidgetId,
            targetW = frameW,
            targetH = frameH,
            widget = widget,
            customization = customization,
            sysData = sysData,
            wavePhase = wavePhase,
            tiltDeg = effTilt
        )
        return bitmap
    }

    private fun drawCompositeDynamics(
        context: Context,
        canvas: Canvas,
        appWidgetId: Int,
        targetW: Int,
        targetH: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        wavePhase: Float?,
        tiltDeg: Float
    ) {
        if (widget.id == "life_dynamic_bar") return
        SharedWidgetContentRenderer.drawDynamics(
            context = context,
            canvas = canvas,
            width = targetW,
            height = targetH,
            appWidgetId = appWidgetId,
            widget = widget,
            customization = customization,
            sysData = sysData,
            wavePhase = wavePhase ?: 0.65f,
            tiltDeg = tiltDeg
        )
    }

    private fun drawCompositeUnderlay(
        canvas: Canvas,
        width: Int,
        height: Int,
        customization: WidgetCustomization,
        photoFile: java.io.File?
    ) {
        SharedWidgetShellRenderer.drawBackgroundShell(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            customization = customization,
            photoFile = photoFile,
            includeOuterShadowMargin = true
        )
    }

    private fun drawCompositeLiquid(
        context: Context,
        canvas: Canvas,
        appWidgetId: Int,
        targetW: Int,
        targetH: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        wavePhase: Float?,
        amplitudeScale: Float,
        transientTiltDeg: Float
    ) {
        val rawLevel = resolveLiquidLevel(widget, customization, sysData)
        val smoothedLevel = if (wavePhase == null) {
            val prev = smoothedLevelMap[appWidgetId] ?: rawLevel
            val next = prev + (rawLevel - prev) * 0.55f
            smoothedLevelMap[appWidgetId] = next
            next
        } else {
            val prev = smoothedLevelMap[appWidgetId] ?: rawLevel
            val next = prev + (rawLevel - prev) * 0.25f
            smoothedLevelMap[appWidgetId] = next
            next
        }
        val tokens = WidgetVisualTokens.resolve(context, customization)
        val cardRect = SharedWidgetShellRenderer.computeCardRect(targetW.toFloat(), targetH.toFloat(), true)
        val cornerRadius = SharedWidgetShellRenderer.computeCornerRadius(targetW.toFloat(), targetH.toFloat(), customization)
        val clipPath = clipPathScratch.get()!!
        IosCornerPath.addTo(clipPath, cardRect, cornerRadius)
        val effPhase = wavePhase ?: 0.65f
        val effTilt = if (customization.useSensorPhysics) {
            transientTiltDeg
        } else {
            customization.manualTiltAngleDeg + transientTiltDeg
        }
        canvas.save()
        canvas.clipPath(clipPath)
        SharedWidgetShellRenderer.drawDynamicLiquidWave(
            canvas = canvas,
            width = targetW,
            height = targetH,
            level = smoothedLevel,
            primaryLiquid = tokens.liquidPrimary,
            secondaryLiquid = tokens.liquidSecondary,
            wavePhase = effPhase,
            tiltDeg = effTilt,
            amplitudeScale = amplitudeScale,
            viscosity = customization.viscosity
        )
        canvas.restore()
    }

    private fun drawCompositeOverlay(
        context: Context,
        canvas: Canvas,
        appWidgetId: Int,
        targetW: Int,
        targetH: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        mode: SharedRenderMode,
        wavePhase: Float? = null,
        tiltDeg: Float = 0f
    ) {
        SharedWidgetContentRenderer.drawContent(
            context = context,
            canvas = canvas,
            width = targetW,
            height = targetH,
            appWidgetId = appWidgetId,
            widget = widget,
            customization = customization,
            sysData = sysData,
            mode = mode,
            wavePhase = wavePhase,
            tiltDeg = tiltDeg
        )
        SharedWidgetShellRenderer.drawForegroundOverlay(
            canvas = canvas,
            width = targetW.toFloat(),
            height = targetH.toFloat(),
            customization = customization,
            includeOuterShadowMargin = true
        )
    }

    /**
     * Legacy bespoke graphic overlay hook kept backward-compatible with [hasGraphicOverlay] tests.
     */
    fun renderGraphicOverlayLayer(
        context: Context,
        appWidgetId: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        widthDp: Int,
        heightDp: Int,
        sysData: RealSystemDataState = RealSystemDataProvider.snapshotAll(context),
        wavePhase: Float? = null,
        bypassCache: Boolean = false,
        scaleMultiplier: Float = 1.0f
    ): Bitmap? {
        if (!hasGraphicOverlay(widget.id)) return null
        return renderSharedContentLayer(
            context = context,
            appWidgetId = appWidgetId,
            widget = widget,
            customization = customization,
            widthDp = widthDp,
            heightDp = heightDp,
            sysData = sysData,
            mode = SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE,
            bypassCache = bypassCache || wavePhase != null,
            scaleMultiplier = scaleMultiplier
        )
    }

    fun renderInstance(
        context: Context,
        appWidgetId: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        widthDp: Int,
        heightDp: Int,
        wavePhase: Float? = null,
        transientTiltDeg: Float = 0f,
        skipOverlayText: Boolean = false,
        bypassCache: Boolean = false,
        scaleMultiplier: Float = 1.0f
    ): Bitmap {
        val baseSize = computeRenderPixelSize(widget.sizeType, widthDp, heightDp)
        val clampedMult = scaleMultiplier.coerceIn(0.35f, 1.0f)
        val targetW = (baseSize.first * clampedMult).roundToInt().coerceAtLeast(110)
        val targetH = (baseSize.second * clampedMult).roundToInt().coerceAtLeast(72)

        val sysData = RealSystemDataProvider.snapshotAll(context)
        val dataVersion = UserPreferencesRepository.dataVersion.value

        val dataSignature = buildDataSignature(widget, sysData, dataVersion, skipOverlayText)
        val configHash = customization.hashCode()
        val cacheKey = "w_${appWidgetId}_${widget.id}_${configHash}_${themeCacheStamp()}_${targetW}x${targetH}_${dataSignature}"
        val cacheable = wavePhase == null && transientTiltDeg == 0f

        if (!bypassCache && cacheable) {
            WidgetBitmapCache.get(cacheKey)?.let { return it }
        }

        val bitmap = renderFreshBitmap(
            context = context,
            appWidgetId = appWidgetId,
            widget = widget,
            customization = customization,
            width = targetW,
            height = targetH,
            sysData = sysData,
            wavePhase = wavePhase,
            transientTiltDeg = transientTiltDeg,
            skipOverlayText = skipOverlayText
        )

        if (cacheable) {
            WidgetBitmapCache.put(cacheKey, bitmap)
        }
        return bitmap
    }

    fun renderWidget(
        context: Context,
        widget: WidgetItem,
        customization: WidgetCustomization,
        wavePhase: Float? = null,
        transientTiltDeg: Float = 0f
    ): Bitmap {
        return renderInstance(
            context = context,
            appWidgetId = 0,
            widget = widget,
            customization = customization,
            widthDp = (widget.sizeType.targetCols * 76),
            heightDp = (widget.sizeType.targetRows * 76),
            wavePhase = wavePhase,
            transientTiltDeg = transientTiltDeg,
            skipOverlayText = false,
            bypassCache = true
        )
    }

    fun computeRenderPixelSize(
        sizeType: WidgetSizeType,
        widthDp: Int,
        heightDp: Int
    ): Pair<Int, Int> {
        val rawW: Float
        val rawH: Float
        if (widthDp <= 0 || heightDp <= 0) {
            when (sizeType) {
                WidgetSizeType.SMALL_2x2 -> { rawW = 280f; rawH = 280f }
                WidgetSizeType.PILL_2x1 -> { rawW = 320f; rawH = 160f }
                WidgetSizeType.WIDE_4x1 -> { rawW = 480f; rawH = 135f }
                WidgetSizeType.LARGE_4x4 -> { rawW = 320f; rawH = 320f }
                WidgetSizeType.MEDIUM_4x2 -> { rawW = 440f; rawH = 220f }
            }
        } else {
            val safeW = widthDp.coerceIn(100, 620)
            val safeH = heightDp.coerceIn(64, 620)
            rawW = safeW * 1.5f
            rawH = safeH * 1.5f
        }

        val totalPixels = rawW * rawH
        val scaleDown = if (totalPixels > MAX_REMOTE_BITMAP_PIXELS) {
            sqrt(MAX_REMOTE_BITMAP_PIXELS.toFloat() / totalPixels)
        } else {
            1f
        }

        val finalW = (rawW * scaleDown).roundToInt().coerceIn(120, 640)
        val finalH = (rawH * scaleDown).roundToInt().coerceIn(80, 640)
        return finalW to finalH
    }

    private fun buildDataSignature(
        widget: WidgetItem,
        sys: RealSystemDataState,
        dataVersion: Long,
        skipOverlayText: Boolean
    ): String {
        val skip = if (skipOverlayText) "1" else "0"
        return when (widget.category) {
            WidgetCategory.CLOCKS -> buildString {
                val c = sys.clock
                val p = sys.productivity
                append(c.localTime).append('_').append(c.localSeconds).append('_').append(c.localDate)
                append('_').append((c.secondAngle * 10f).toInt()).append('_').append(sys.battery.levelPercent)
                append('_').append(c.amPm).append('_').append(c.tokyoTime).append('_').append(c.londonTime)
                append('_').append(c.newYorkTime).append('_').append(c.sfTime)
                append('_').append(p.countdown.title).append('_').append(p.countdown.daysRemaining())
                append('_').append(sys.calendar.dayOfMonth).append('_').append(sys.calendar.monthTitle)
                append('_').append(dataVersion).append(skip)
            }
            WidgetCategory.WEATHER -> buildString {
                val w = sys.weather
                append(w.cityName).append('_').append(w.temperatureC).append('_').append(w.apparentTempC)
                append('_').append(w.highTempC).append('_').append(w.lowTempC)
                append('_').append(w.conditionText).append('_').append(w.weatherCode)
                append('_').append(w.humidityPercent).append('_').append(w.windSpeedKmh)
                append('_').append(w.uvIndex).append('_').append(w.aqiUs).append('_').append(w.precipitationProb)
                append('_').append(w.sunriseTime).append('_').append(w.sunsetTime)
                append('_').append(w.isConfigured).append('_').append(w.isStaleOrOffline)
                for (h in w.hourly) { append('|').append(h.hourLabel).append(':').append(h.tempC).append(':').append(h.weatherCode) }
                append('#')
                for (d in w.weekly) { append('|').append(d.dayLabel).append(':').append(d.highC).append(':').append(d.lowC).append(':').append(d.weatherCode) }
                append('_').append(dataVersion).append(skip)
            }
            WidgetCategory.BATTERY -> "${sys.battery.levelPercent}_${sys.battery.isCharging}_${sys.battery.chargeStatusText}_${sys.battery.powerSource}_${sys.battery.health}_${sys.battery.technology}_${(sys.battery.temperatureC * 10f).toInt()}_${sys.battery.voltageMv}_${sys.battery.currentMa}_${sys.media.volumePercent}_${dataVersion}"
            WidgetCategory.SYSTEM -> "${sys.systemHardware.ramPercent}_${(sys.systemHardware.ramUsedGb * 10f).toInt()}_${sys.systemHardware.ramTotalGb}_${sys.systemHardware.storagePercent}_${(sys.systemHardware.storageUsedGb * 10f).toInt()}_${sys.systemHardware.storageTotalGb}_${sys.systemHardware.cpuCores}_${sys.systemHardware.uptimeFormatted}_${sys.systemHardware.deviceModel}_${sys.systemHardware.androidVersion}_${sys.systemHardware.networkType}_${sys.systemHardware.linkDownKbps}_${sys.systemHardware.isOnline}_${sys.systemHardware.transportKind}_${sys.systemHardware.primaryAbi}_${sys.systemHardware.ipAddress}_${sys.systemHardware.signalBars}_${(sys.systemHardware.externalStorageUsedGb ?: -1f)}_${(sys.systemHardware.externalStorageTotalGb ?: -1f)}_${sys.systemHardware.cpuUsagePercent}_${sys.systemHardware.brightnessPercent}_${sys.systemHardware.dataUsedMb}_${(sys.systemHardware.appSizeMb ?: -1f)}_${sys.media.volumePercent}_${sys.media.outputDeviceName}_${dataVersion}"
            WidgetCategory.CALENDAR -> buildString {
                val cal = sys.calendar
                val p = sys.productivity
                append(cal.dayOfMonth).append('_').append(cal.title).append('_').append(cal.timeRange)
                append('_').append(cal.monthTitle).append('_').append(cal.daysInMonth).append('_').append(cal.firstDayOffset)
                append('_').append(cal.dayOfWeek).append('_').append(cal.startsInMinutes).append('_').append(cal.hasPermission)
                append('_').append(p.countdown.title).append('_').append(p.countdown.targetEpochMs)
                for (e in cal.upcomingEvents) { append('|').append(e.title).append(':').append(e.timeText).append(':').append(e.startsInMinutes) }
                append('_').append(sys.screenTime.totalMinutesToday).append('_').append(p.pomodoroSecondsLeft / 60)
                append('_').append(dataVersion).append(skip)
            }
            WidgetCategory.MUSIC -> "${sys.media.isMusicActive}_${sys.media.volumePercent}_${sys.media.outputDeviceName}"
            WidgetCategory.LIQUID -> "${sys.battery.levelPercent}_${sys.productivity.waterMl}_${sys.screenTime.totalMinutesToday}_${sys.productivity.pomodoroSecondsLeft / 60}_${sys.media.title}_${sys.media.isPlaying}_${sys.timer.remainingSeconds}_${sys.timer.isRunning}_${sys.timer.isFinished}_${sys.stopwatch.accumulatedMs}_${sys.stopwatch.isRunning}_${sys.productivity.pomodoroRunning}_$dataVersion"
            WidgetCategory.LIFESTYLE -> "${sys.clock.localTime}_${sys.battery.levelPercent}_${sys.weather.tempCelsius.roundToInt()}_${sys.productivity.stepsToday}_${sys.productivity.stepCountToday}_${sys.productivity.hasActivityPermission}_${sys.productivity.stepsGoal}_${sys.productivity.waterMl}_${sys.productivity.waterGoalMl}_${sys.productivity.dailyGoalsCompleted}_${sys.productivity.dailyGoalsTotal}_${sys.crypto.btcUsd.toInt()}_${sys.media.isMusicActive}_${sys.media.title}_${sys.media.isPlaying}_${sys.timer.remainingSeconds}_${sys.timer.isRunning}_${sys.timer.isFinished}_${sys.stopwatch.accumulatedMs}_${sys.stopwatch.isRunning}_${sys.productivity.pomodoroSecondsLeft}_${sys.productivity.pomodoroRunning}_$dataVersion"
            WidgetCategory.DECORATIVE -> "${sys.clock.localTime}_${sys.clock.localDate}_${sys.calendar.dayOfMonth}_$dataVersion"
            WidgetCategory.GAMES -> "${widget.gameId}_${dataVersion}_${GameProgressRepository.progressVersion.value}_${WidgetMiniGameStore.storeVersion}_${IosGameStore.storeVersion()}_${sys.clock.localDate}"
        }
    }

    private fun renderFreshBitmap(
        context: Context,
        appWidgetId: Int,
        widget: WidgetItem,
        customization: WidgetCustomization,
        width: Int,
        height: Int,
        sysData: RealSystemDataState,
        wavePhase: Float?,
        transientTiltDeg: Float,
        skipOverlayText: Boolean
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val photoFile = if (widget.id in PHOTO_WIDGET_IDS) {
            UserPreferencesRepository.getCustomPhotoFile(context)
        } else null

        SharedWidgetShellRenderer.drawBackgroundShell(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            customization = customization,
            photoFile = photoFile,
            includeOuterShadowMargin = true
        )

        val effTilt = if (customization.useSensorPhysics) {
            transientTiltDeg
        } else {
            customization.manualTiltAngleDeg + transientTiltDeg
        }
        val isDynamicBar = widget.id == "life_dynamic_bar"
        if ((widget.isLiquid || widget.category == WidgetCategory.LIQUID) && !isDynamicBar) {
            val rawLevel = resolveLiquidLevel(widget, customization, sysData)
            val prev = smoothedLevelMap[appWidgetId] ?: rawLevel
            val smoothedLevel = prev + (rawLevel - prev) * 0.55f
            smoothedLevelMap[appWidgetId] = smoothedLevel

            val tokens = WidgetVisualTokens.resolve(context, customization)
            val cardRect = SharedWidgetShellRenderer.computeCardRect(width.toFloat(), height.toFloat(), true)
            val cornerRadius = SharedWidgetShellRenderer.computeCornerRadius(width.toFloat(), height.toFloat(), customization)
            val clipPath = clipPathScratch.get()!!
            IosCornerPath.addTo(clipPath, cardRect, cornerRadius)
            val effPhase = wavePhase ?: ((System.currentTimeMillis() % 60_000L) / 1000f * 2.1f)
            canvas.save()
            canvas.clipPath(clipPath)
            SharedWidgetShellRenderer.drawDynamicLiquidWave(
                canvas = canvas,
                width = width,
                height = height,
                level = smoothedLevel,
                primaryLiquid = tokens.liquidPrimary,
                secondaryLiquid = tokens.liquidSecondary,
                wavePhase = effPhase,
                tiltDeg = effTilt,
                viscosity = customization.viscosity
            )
            canvas.restore()
        }

        if (!skipOverlayText) {
            SharedWidgetContentRenderer.drawContent(
                context = context,
                canvas = canvas,
                width = width,
                height = height,
                appWidgetId = appWidgetId,
                widget = widget,
                customization = customization,
                sysData = sysData,
                mode = SharedRenderMode.REMOTE_FULL_CANVAS,
                wavePhase = if (isDynamicBar) (wavePhase ?: 0.65f) else null,
                tiltDeg = effTilt
            )
            if (!isDynamicBar) {
                SharedWidgetContentRenderer.drawDynamics(
                    context = context,
                    canvas = canvas,
                    width = width,
                    height = height,
                    appWidgetId = appWidgetId,
                    widget = widget,
                    customization = customization,
                    sysData = sysData,
                    wavePhase = wavePhase ?: 0.65f,
                    tiltDeg = effTilt
                )
            }
        }

        SharedWidgetShellRenderer.drawForegroundOverlay(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            customization = customization,
            includeOuterShadowMargin = true
        )

        return bitmap
    }
}

fun androidx.compose.ui.graphics.Color.toArgbInt(): Int {
    return Color.argb(
        (alpha * 255).toInt(),
        (red * 255).toInt(),
        (green * 255).toInt(),
        (blue * 255).toInt()
    )
}
