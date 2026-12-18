package com.aagstudios.glassvibe

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.PowerManager
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.model.CountdownTimerState
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.PomodoroState
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.StopwatchState
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.utils.BatteryInfo
import com.aagstudios.glassvibe.utils.LiveClockInfo
import com.aagstudios.glassvibe.utils.MediaStatusInfo
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.utils.ScreenTimeInfo
import com.aagstudios.glassvibe.widgets.AppWidgetPinHelper
import com.aagstudios.glassvibe.widgets.BaseGlassWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassWidgetBitmapRenderer
import com.aagstudios.glassvibe.widgets.GlassWidgetBootReceiver
import com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import com.aagstudios.glassvibe.widgets.HybridWidgetRemoteViewsBinder
import com.aagstudios.glassvibe.widgets.WidgetMotionService
import com.aagstudios.glassvibe.widgets.WidgetThemeResolver
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.SharedWidgetContentRenderer
import com.aagstudios.glassvibe.widgets.shared.SharedWidgetShellRenderer
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import com.aagstudios.glassvibe.widgets.shared.ios.IosCornerPath
import com.aagstudios.glassvibe.widgets.shared.ios.IosLifestyleWidgets
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class Phase5LiquidAndDynamicBarTest {
    private lateinit var context: Context
    private val liquidIds = listOf(
        "liquid_battery_cell", "liquid_screen_time_beaker", "liquid_hydro_flask",
        "liquid_mana_orb", "liquid_mercury_level", "liquid_lava_lamp",
        "liquid_zen_ripple", "liquid_physics_telemetry", "liquid_hourglass",
        "liquid_prism_chamber", "life_water_tracker"
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("glassvibe_theme_studio", Context.MODE_PRIVATE).edit().clear().commit()
        GlassWidgetStore.getAllActiveInstances(context).forEach {
            GlassWidgetStore.deleteInstance(context, it.appWidgetId)
        }
    }

    @After
    fun tearDown() {
        GlassWidgetStore.getAllActiveInstances(context).forEach {
            GlassWidgetStore.deleteInstance(context, it.appWidgetId)
        }
        WidgetMotionService.stop(context)
    }

    private fun fixture(): RealSystemDataState = RealSystemDataState(
        battery = BatteryInfo(levelPercent = 78, isCharging = false, chargeStatusText = "Not charging"),
        screenTime = ScreenTimeInfo(totalMinutesToday = 142, formattedTime = "2h 22m", topAppName = "Music", hasPermission = true),
        media = MediaStatusInfo(isMusicActive = true, isPlaying = true, title = "Midnight City", artist = "M83"),
        clock = LiveClockInfo(localTime = "09:41"),
        productivity = ProductivitySnapshot(
            waterMlToday = 1450,
            waterGoalMl = 2500,
            stepCountToday = 6320,
            pomodoro = PomodoroState(remainingSeconds = 1080, isRunning = true, completedSessionsToday = 2)
        )
    )

    private fun renderFilledBitmap(
        widget: WidgetItem,
        customization: WidgetCustomization,
        sysData: RealSystemDataState,
        wavePhase: Float,
        tilt: Float,
        appWidgetId: Int = 100
    ): Bitmap {
        val wDp = widget.sizeType.targetCols * 76
        val hDp = widget.sizeType.targetRows * 76
        val (width, height) = GlassWidgetBitmapRenderer.computeRenderPixelSize(widget.sizeType, wDp, hDp)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        SharedWidgetShellRenderer.drawBackgroundShell(canvas, width.toFloat(), height.toFloat(), customization, null, true)
        val tokens = WidgetVisualTokens.resolve(context, customization)
        val isDynamicBar = widget.id == "life_dynamic_bar"
        if (!isDynamicBar) {
            val cardRect = SharedWidgetShellRenderer.computeCardRect(width.toFloat(), height.toFloat(), true)
            val cornerRadius = SharedWidgetShellRenderer.computeCornerRadius(width.toFloat(), height.toFloat(), customization)
            val clip = android.graphics.Path()
            IosCornerPath.addTo(clip, cardRect, cornerRadius)
            canvas.save()
            canvas.clipPath(clip)
            SharedWidgetShellRenderer.drawDynamicLiquidWave(
                canvas = canvas, width = width, height = height, level = 0.62f,
                primaryLiquid = tokens.liquidPrimary, secondaryLiquid = tokens.liquidSecondary,
                wavePhase = wavePhase, tiltDeg = tilt, viscosity = customization.viscosity
            )
            canvas.restore()
        }
        SharedWidgetContentRenderer.drawContent(
            context, canvas, width, height, appWidgetId, widget, customization, sysData,
            SharedRenderMode.REMOTE_FULL_CANVAS,
            wavePhase = if (isDynamicBar) wavePhase else null,
            tiltDeg = tilt
        )
        if (!isDynamicBar) {
            SharedWidgetContentRenderer.drawDynamics(
                context, canvas, width, height, appWidgetId, widget, customization, sysData, wavePhase, tilt
            )
        }
        SharedWidgetShellRenderer.drawForegroundOverlay(canvas, width.toFloat(), height.toFloat(), customization, true)
        return bmp
    }

    private fun diffPixels(a: Bitmap, b: Bitmap, channelThreshold: Int = 24): Int {
        assertEquals(a.width, b.width)
        assertEquals(a.height, b.height)
        val pa = IntArray(a.width * a.height)
        val pb = IntArray(b.width * b.height)
        a.getPixels(pa, 0, a.width, 0, 0, a.width, a.height)
        b.getPixels(pb, 0, b.width, 0, 0, b.width, b.height)
        var diff = 0
        for (i in pa.indices) {
            val x = pa[i]
            val y = pb[i]
            val d = abs((x ushr 24 and 0xFF) - (y ushr 24 and 0xFF)) +
                abs((x ushr 16 and 0xFF) - (y ushr 16 and 0xFF)) +
                abs((x ushr 8 and 0xFF) - (y ushr 8 and 0xFF)) +
                abs((x and 0xFF) - (y and 0xFF))
            if (d > channelThreshold) diff++
        }
        return diff
    }

    private fun createWidgetFor(widget: WidgetItem, customization: WidgetCustomization, appWidgetIdHint: Int? = null): Int {
        val mgr = AppWidgetManager.getInstance(context)
        val shadowMgr = shadowOf(mgr)
        val providerClass = AppWidgetPinHelper.getProviderClassForCategory(widget.category)
        val layoutRes = HybridWidgetRemoteViewsBinder.layoutForCategory(widget.category)
        val id = appWidgetIdHint ?: shadowMgr.createWidget(
            providerClass as Class<android.appwidget.AppWidgetProvider>, layoutRes
        )
        GlassWidgetStore.saveInstance(
            context, id, widget.id, customization,
            widget.sizeType.targetCols * 76, widget.sizeType.targetRows * 76, sync = true
        )
        return id
    }

    @Test
    fun `liquid motion advances pixels across all liquid widgets`() {
        val cust = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, isDarkGlass = true, useSensorPhysics = true)
        val sys = fixture()
        val failures = ArrayList<String>()
        for (id in liquidIds) {
            val widget = WidgetCatalogRepository.findById(id)
            if (widget == null) {
                failures.add("$id missing")
                continue
            }
            val a = renderFilledBitmap(widget, cust, sys, wavePhase = 0.3f, tilt = 0f)
            val b = renderFilledBitmap(widget, cust, sys, wavePhase = 2.1f, tilt = 0f)
            val diff = diffPixels(a, b)
            if (diff < 40) failures.add("$id phase diff=$diff")
        }
        assertTrue(failures.joinToString(" | "), failures.isEmpty())
    }

    @Test
    fun `tilt moves liquid and manual tilt is ignored when sensor physics is on`() {
        val sys = fixture()
        val failures = ArrayList<String>()
        for (id in liquidIds) {
            val widget = WidgetCatalogRepository.findById(id) ?: continue
            val cust = WidgetCustomization(glassStyle = GlassStyle.FROSTED, isDarkGlass = false, useSensorPhysics = true)
            val left = renderFilledBitmap(widget, cust, sys, wavePhase = 0.9f, tilt = -18f)
            val right = renderFilledBitmap(widget, cust, sys, wavePhase = 0.9f, tilt = 18f)
            val diff = diffPixels(left, right)
            if (diff < 40) failures.add("$id tilt diff=$diff")
        }
        assertTrue(failures.joinToString(" | "), failures.isEmpty())

        val prism = WidgetCatalogRepository.findById("liquid_prism_chamber")!!
        val manualA = WidgetCustomization(
            glassStyle = GlassStyle.CRYSTAL, isDarkGlass = true,
            useSensorPhysics = false, manualTiltAngleDeg = 0f
        )
        val manualB = manualA.copy(manualTiltAngleDeg = 24f)
        val renderer = GlassWidgetBitmapRenderer
        val a = renderer.renderInstance(
            context = context, appWidgetId = 801, widget = prism, customization = manualA,
            widthDp = prism.sizeType.targetCols * 76, heightDp = prism.sizeType.targetRows * 76,
            wavePhase = 0.8f, transientTiltDeg = 0f, bypassCache = true
        )
        val b = renderer.renderInstance(
            context = context, appWidgetId = 801, widget = prism, customization = manualB,
            widthDp = prism.sizeType.targetCols * 76, heightDp = prism.sizeType.targetRows * 76,
            wavePhase = 0.8f, transientTiltDeg = 0f, bypassCache = true
        )
        assertTrue("manual tilt must change liquid", diffPixels(a, b) > 40)

        val sensorCustom = manualA.copy(useSensorPhysics = true, manualTiltAngleDeg = 0f)
        val sensorCustomMoved = sensorCustom.copy(manualTiltAngleDeg = 24f)
        val s1 = renderer.renderInstance(
            context = context, appWidgetId = 802, widget = prism, customization = sensorCustom,
            widthDp = prism.sizeType.targetCols * 76, heightDp = prism.sizeType.targetRows * 76,
            wavePhase = 0.8f, transientTiltDeg = 6f, bypassCache = true
        )
        val s2 = renderer.renderInstance(
            context = context, appWidgetId = 802, widget = prism, customization = sensorCustomMoved,
            widthDp = prism.sizeType.targetCols * 76, heightDp = prism.sizeType.targetRows * 76,
            wavePhase = 0.8f, transientTiltDeg = 6f, bypassCache = true
        )
        assertEquals("sensor physics must ignore manual tilt", 0, diffPixels(s1, s2))
    }

    @Test
    fun `dynamic island state priority and formatting`() {
        val base = fixture()
        val mediaPlaying = IosLifestyleWidgets.previewBarState(
            701,
            base.copy(
                timer = CountdownTimerState(durationMinutes = 10, remainingSeconds = 252, isRunning = true),
                stopwatch = StopwatchState(accumulatedMs = 125_000L, isRunning = false)
            )
        )
        assertEquals("media", mediaPlaying.mode)
        assertEquals("Midnight City", mediaPlaying.main)
        assertEquals("M83", mediaPlaying.sub)
        assertEquals(1f, mediaPlaying.widthFactor, 0.001f)

        val mediaPaused = IosLifestyleWidgets.previewBarState(
            702,
            RealSystemDataState(
                media = MediaStatusInfo(isMusicActive = true, isPlaying = false, title = "Song", artist = "Artist")
            )
        )
        assertEquals("media", mediaPaused.mode)
        assertEquals("Song", mediaPaused.main)
        assertEquals("Paused", mediaPaused.sub)

        val mediaFallback = IosLifestyleWidgets.previewBarState(
            703,
            RealSystemDataState(media = MediaStatusInfo(isMusicActive = true, isPlaying = true, title = "", artist = ""))
        )
        assertEquals("media", mediaFallback.mode)
        assertEquals("Media", mediaFallback.main)
        assertEquals("Now Playing", mediaFallback.sub)

        val timerRunning = IosLifestyleWidgets.previewBarState(
            704,
            RealSystemDataState(timer = CountdownTimerState(durationMinutes = 10, remainingSeconds = 252, isRunning = true))
        )
        assertEquals("timer", timerRunning.mode)
        assertEquals("04:12", timerRunning.main)
        assertEquals("Timer • Running", timerRunning.sub)

        val timerPaused = IosLifestyleWidgets.previewBarState(
            705,
            RealSystemDataState(timer = CountdownTimerState(durationMinutes = 10, remainingSeconds = 252, isRunning = false))
        )
        assertEquals("timer", timerPaused.mode)
        assertEquals("04:12", timerPaused.main)
        assertEquals("Timer • Paused", timerPaused.sub)

        val timerDone = IosLifestyleWidgets.previewBarState(
            706,
            RealSystemDataState(timer = CountdownTimerState(durationMinutes = 10, remainingSeconds = 0, isFinished = true))
        )
        assertEquals("timer", timerDone.mode)
        assertEquals("Time's up", timerDone.main)
        assertEquals("Timer", timerDone.sub)

        val stopwatch = IosLifestyleWidgets.previewBarState(
            707,
            RealSystemDataState(stopwatch = StopwatchState(accumulatedMs = 125_000L, isRunning = false))
        )
        assertEquals("stopwatch", stopwatch.mode)
        assertEquals("02:05", stopwatch.main)
        assertEquals("Stopwatch • Paused", stopwatch.sub)

        val focusRunning = IosLifestyleWidgets.previewBarState(
            708,
            RealSystemDataState(productivity = ProductivitySnapshot(pomodoro = PomodoroState(remainingSeconds = 1080, isRunning = true)))
        )
        assertEquals("focus", focusRunning.mode)
        assertEquals("18:00", focusRunning.main)
        assertEquals("Focus", focusRunning.sub)

        val focusPaused = IosLifestyleWidgets.previewBarState(
            709,
            RealSystemDataState(productivity = ProductivitySnapshot(pomodoro = PomodoroState(remainingSeconds = 1080, isRunning = false)))
        )
        assertEquals("focus", focusPaused.mode)
        assertEquals("Focus • Paused", focusPaused.sub)

        val clock = IosLifestyleWidgets.previewBarState(
            710,
            RealSystemDataState(
                clock = LiveClockInfo(localTime = "09:41"),
                battery = BatteryInfo(levelPercent = 78),
                productivity = ProductivitySnapshot(stepCountToday = 6320)
            )
        )
        assertEquals("clock", clock.mode)
        assertEquals("09:41", clock.main)
        assertEquals("78% • 6320 steps", clock.sub)
    }

    @Test
    fun `dynamic island renders different frames per state and wave phase`() {
        val widget = WidgetCatalogRepository.findById("life_dynamic_bar")!!
        val cust = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, isDarkGlass = true, useSensorPhysics = true)
        val media = fixture()
        val timer = RealSystemDataState(timer = CountdownTimerState(durationMinutes = 10, remainingSeconds = 252, isRunning = true))
        val stopwatch = RealSystemDataState(stopwatch = StopwatchState(accumulatedMs = 125_000L, isRunning = false))

        val bMedia = renderFilledBitmap(widget, cust, media, 0.9f, 0f, 720)
        val bTimer = renderFilledBitmap(widget, cust, timer, 0.9f, 0f, 721)
        val bStopwatch = renderFilledBitmap(widget, cust, stopwatch, 0.9f, 0f, 722)
        val bMediaPhase = renderFilledBitmap(widget, cust, media, 2.4f, 0f, 720)

        assertTrue("media vs timer must differ", diffPixels(bMedia, bTimer) > 40)
        assertTrue("timer vs stopwatch must differ", diffPixels(bTimer, bStopwatch) > 40)
        assertTrue("wave phase must animate pill", diffPixels(bMedia, bMediaPhase) > 20)

        // Center of pill contains visible content (non-empty) in both dark and light glass.
        for (dark in listOf(true, false)) {
            val c = WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, isDarkGlass = dark, useSensorPhysics = true)
            val bmp = renderFilledBitmap(widget, c, media, 0.9f, 0f, 723)
            val cx = bmp.width / 2
            val cy = bmp.height / 2
            var nonBackground = 0
            val center = bmp.getPixel(cx, cy)
            if (android.graphics.Color.alpha(center) > 200) nonBackground++
            assertTrue("center pixel missing", nonBackground > 0)
            var bright = 0
            val pixels = IntArray(bmp.width * bmp.height)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            for (p in pixels) {
                if (p != 0 && (android.graphics.Color.red(p) > 180 &&
                        android.graphics.Color.green(p) > 180 &&
                        android.graphics.Color.blue(p) > 180)) bright++
            }
            assertTrue("bright pill text missing dark=$dark bright=$bright", bright > 50)
        }
    }

    @Test
    fun `boot and package replace receivers are declared`() {
        val pm = context.packageManager
        val actions = listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED
        )
        for (action in actions) {
            val receivers = pm.queryBroadcastReceivers(Intent(action).setPackage(context.packageName), 0)
            assertTrue(
                "no receiver for $action",
                receivers.any { it.activityInfo.name.contains("GlassWidgetBootReceiver") }
            )
        }
        val configReceivers = pm.queryBroadcastReceivers(
            Intent(Intent.ACTION_CONFIGURATION_CHANGED).setPackage(context.packageName), 0
        )
        assertTrue(
            "no provider handling config change",
            configReceivers.any { it.activityInfo.name.contains("GlassIconsWidgetProvider") }
        )
    }

    @Test
    fun `boot receiver with no widgets stops services and does not crash`() {
        val receiver = GlassWidgetBootReceiver()
        for (action in listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_POWER_CONNECTED)) {
            receiver.onReceive(context, Intent(action))
        }
        assertFalse(GlassWidgetStore.hasAnyActiveWidgets(context))
        assertFalse(WidgetMotionService.hasActiveLiquidWidget(context))
        assertFalse(WidgetMotionService.ensureRunning(context))
    }

    @Test
    fun `launcher and reboot rebuild active widgets and restart motion service`() {
        val prism = WidgetCatalogRepository.findById("liquid_prism_chamber")!!
        val id = createWidgetFor(prism, prism.defaultCustomization)
        val mgr = AppWidgetManager.getInstance(context)
        val shadowMgr = shadowOf(mgr)
        assertTrue(GlassWidgetStore.hasAnyActiveWidgets(context))
        assertTrue(WidgetMotionService.hasActiveLiquidWidget(context))
        assertTrue(WidgetMotionService.ensureRunning(context))

        val updated = runBlocking { GlassWidgetFlowTicker.updateAllWidgetsNow(context) }
        assertTrue("reboot refresh updated $updated", updated >= 1)
        assertNotNull("no RemoteViews after reboot refresh", shadowMgr.getViewFor(id))

        // Launcher restart path: provider onUpdate binds a fresh RemoteViews from persisted config.
        val providerClass = AppWidgetPinHelper.getProviderClassForCategory(prism.category)
        val provider = providerClass.getDeclaredConstructor().newInstance() as BaseGlassWidgetProvider
        provider.onUpdate(context, mgr, intArrayOf(id))
        assertNotNull("no RemoteViews after launcher update", shadowMgr.getViewFor(id))

        // Direct binder call used by updateInstance must work with stored config.
        val cfg = GlassWidgetStore.getInstanceOrNull(context, id)!!
        val rv: RemoteViews? = HybridWidgetRemoteViewsBinder.buildRemoteViews(
            context, id, prism, cfg, fixture(), bypassCache = true
        )
        assertNotNull("binder returned null", rv)

        // Re-launch of the fresh process renders deterministically from persisted config.
        // Clear in-memory level smoothing first: a fresh process starts with no smoothed state.
        fun freshRender(): Bitmap {
            GlassWidgetBitmapRenderer.clearWidgetState(id)
            return GlassWidgetBitmapRenderer.renderInstance(
                context, id, prism, cfg.customization,
                prism.sizeType.targetCols * 76, prism.sizeType.targetRows * 76,
                wavePhase = 0.65f, transientTiltDeg = 4f, bypassCache = true
            )
        }
        assertEquals(0, diffPixels(freshRender(), freshRender()))
    }

    @Test
    fun `theme change restamps widget and refreshes provider views`() {
        val prism = WidgetCatalogRepository.findById("liquid_prism_chamber")!!
        val id = createWidgetFor(
            prism,
            WidgetCustomization(glassStyle = GlassStyle.CRYSTAL, isDarkGlass = true, useSensorPhysics = true)
        )
        val prefs = context.getSharedPreferences("glassvibe_theme_studio", Context.MODE_PRIVATE)
        val base = WidgetCustomization(glassStyle = GlassStyle.FROSTED, isDarkGlass = true)

        prefs.edit().putString("theme_mode", "DARK").putString("palette_id", "violet").commit()
        val dark = WidgetThemeResolver.stamp(context, base)
        assertTrue("dark theme stamp", dark.isDarkGlass)

        prefs.edit().putString("theme_mode", "LIGHT").commit()
        val light = WidgetThemeResolver.stamp(context, base)
        assertFalse("light theme stamp", light.isDarkGlass)
        assertTrue("dark/light theme must render differently", diffPixels(
            renderFilledBitmap(prism, dark, fixture(), 0.9f, 8f, 740),
            renderFilledBitmap(prism, light, fixture(), 0.9f, 8f, 740)
        ) > 100)

        // CONFIGURATION_CHANGED received by provider must re-bind saved widgets.
        val mgr = AppWidgetManager.getInstance(context)
        val shadowMgr = shadowOf(mgr)
        val providerClass = AppWidgetPinHelper.getProviderClassForCategory(prism.category)
        val provider = providerClass.getDeclaredConstructor().newInstance() as BaseGlassWidgetProvider
        provider.onReceive(context, Intent(Intent.ACTION_CONFIGURATION_CHANGED))
        assertNotNull("configuration change did not rebind widget", shadowMgr.getViewFor(id))
    }

    private fun waitForHandler(handler: android.os.Handler) {
        val latch = CountDownLatch(1)
        handler.post { latch.countDown() }
        assertTrue("handler stalled", latch.await(8, TimeUnit.SECONDS))
    }

    @Test
    fun `motion service pauses ticking when screen turns off and resumes on screen on`() {
        val prism = WidgetCatalogRepository.findById("liquid_prism_chamber")!!
        createWidgetFor(
            prism,
            prism.defaultCustomization.copy(useSensorPhysics = false, manualLiquidLevel = 0.55f)
        )
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        shadowOf(power).setIsInteractive(true)

        val controller = Robolectric.buildService(WidgetMotionService::class.java)
        val service = controller.create().get()
        try {
            val handlerField = WidgetMotionService::class.java.getDeclaredField("handler").apply { isAccessible = true }
            val runnableField = WidgetMotionService::class.java.getDeclaredField("tickRunnable").apply { isAccessible = true }
            val handler = handlerField.get(service) as android.os.Handler
            val tickRunnable = runnableField.get(service) as Runnable

            service.onStartCommand(Intent(context, WidgetMotionService::class.java), 0, 1)
            // Wait until the service's startup block and the first tick have been processed.
            waitForHandler(handler)
            val probe = CountDownLatch(1)
            var scheduledOnThread = false
            handler.post {
                scheduledOnThread = handler.hasCallbacks(tickRunnable)
                probe.countDown()
            }
            assertTrue("handler stalled", probe.await(4, TimeUnit.SECONDS))
            assertTrue("tick was not scheduled while interactive", scheduledOnThread)
            assertTrue("tick was not scheduled while interactive", handler.hasCallbacks(tickRunnable))

            shadowOf(power).setIsInteractive(false)
            shadowOf(Looper.getMainLooper()).idle()
            context.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
            shadowOf(Looper.getMainLooper()).idle()
            waitForHandler(handler)
            assertFalse("tick kept running with screen off", handler.hasCallbacks(tickRunnable))

            shadowOf(power).setIsInteractive(true)
            shadowOf(Looper.getMainLooper()).idle()
            context.sendBroadcast(Intent(Intent.ACTION_SCREEN_ON))
            shadowOf(Looper.getMainLooper()).idle()
            waitForHandler(handler)
            val resumeProbe = CountDownLatch(1)
            var resumedOnThread = false
            handler.post {
                resumedOnThread = handler.hasCallbacks(tickRunnable)
                resumeProbe.countDown()
            }
            assertTrue("handler stalled", resumeProbe.await(4, TimeUnit.SECONDS))
            assertTrue("tick did not resume after screen on", resumedOnThread)
            assertTrue("tick did not resume after screen on", handler.hasCallbacks(tickRunnable))
        } finally {
            controller.destroy()
        }
    }
}
