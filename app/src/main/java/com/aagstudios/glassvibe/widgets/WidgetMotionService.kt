package com.aagstudios.glassvibe.widgets

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.view.Surface
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.aagstudios.glassvibe.MainActivity
import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetInstanceConfig
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.physics.SensorCoordinateMath
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.WidgetCapabilitySpec

/**
 * Lightweight, screen-aware foreground service that keeps liquid and tilt
 * home-screen widgets alive without taps. It pauses completely while the screen
 * is off, resumes on screen on, uses a capped frame rate and low-resolution
 * cached layers, and stops itself when no liquid widgets remain on the launcher.
 */
class WidgetMotionService : Service(), SensorEventListener {

    private data class ActiveLiquidWidget(
        val config: WidgetInstanceConfig,
        val widget: WidgetItem,
        val customization: WidgetCustomization,
        val mode: SharedRenderMode
    )

    private lateinit var handlerThread: HandlerThread
    private lateinit var handler: Handler
    private lateinit var powerManager: PowerManager
    private lateinit var sensorManager: SensorManager
    private lateinit var appWidgetManager: AppWidgetManager
    private var rotationSensor: Sensor? = null
    private var accelerometerSensor: Sensor? = null
    private var sensorRegistered = false
    private var screenReceiverRegistered = false

    private var widgets: List<ActiveLiquidWidget> = emptyList()
    private val phases = HashMap<Int, Float>()
    private var lastConfigLoadMs = 0L
    private var lastDataSyncMs = 0L
    private var sysData: RealSystemDataState? = null
    private var lastTickMs = 0L
    private var smoothedTiltDeg = 0f
    private var hasSensorReading = false
    private val rotationMatrix = FloatArray(9)
    private var accelX = 0f
    private var accelY = 0f
    private var accelZ = 0f
    private var accelInitialized = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val interactive = when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> true
                Intent.ACTION_SCREEN_OFF -> false
                else -> return
            }
            handler.post { onScreenInteractiveChanged(interactive) }
        }
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            tick()
        }
    }

    override fun onCreate() {
        super.onCreate()
        appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        handlerThread = HandlerThread("GlassVibeWidgetMotion").apply { start() }
        handler = Handler(handlerThread.looper)
        ensureNotificationChannel()
        registerScreenReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat()
        if (!GlassWidgetStore.hasAnyActiveWidgets(applicationContext)) {
            stopSelf()
            return START_NOT_STICKY
        }
        val interactive = powerManager.isInteractive
        handler.post {
            if (interactive) {
                onScreenInteractiveChanged(true, forceRefresh = true)
            } else {
                loadConfigs(force = true)
                stopTicking()
                unregisterSensors()
                if (widgets.isEmpty()) stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep the service alive after the app is swiped from recents.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        handlerThread.quitSafely()
        if (screenReceiverRegistered) {
            try {
                unregisterReceiver(screenReceiver)
            } catch (_: Exception) {
            }
            screenReceiverRegistered = false
        }
        unregisterSensors()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun onScreenInteractiveChanged(interactive: Boolean, forceRefresh: Boolean = false) {
        if (interactive) {
            if (forceRefresh || widgets.isEmpty()) {
                loadConfigs(force = true)
            } else {
                loadConfigs(force = false)
            }
            if (widgets.isEmpty() || !GlassWidgetStore.hasAnyActiveWidgets(applicationContext)) {
                stopSelf()
                return
            }
            refreshDataIfDue(force = forceRefresh)
            updateSensorRegistration()
            lastTickMs = SystemClock.elapsedRealtime()
            handler.removeCallbacks(tickRunnable)
            handler.post(tickRunnable)
        } else {
            stopTicking()
            unregisterSensors()
        }
    }

    private fun stopTicking() {
        handler.removeCallbacks(tickRunnable)
    }

    private fun tick() {
        val now = SystemClock.elapsedRealtime()
        if (!powerManager.isInteractive) {
            unregisterSensors()
            return
        }
        if (!GlassWidgetStore.hasAnyActiveWidgets(applicationContext)) {
            stopSelf()
            return
        }
        if (WidgetMotionPolicy.nextConfigRefreshDue(now, lastConfigLoadMs)) {
            loadConfigs(force = true)
        }
        if (widgets.isEmpty()) {
            stopSelf()
            return
        }
        refreshDataIfDue(force = false)
        val data = sysData ?: RealSystemDataProvider.snapshotAll(applicationContext).also {
            sysData = it
            lastDataSyncMs = now
        }
        val dt = (now - lastTickMs).coerceIn(1L, 1_000L)
        lastTickMs = now
        val sensorTilt = smoothedTiltDeg

        for (entry in widgets) {
            val appWidgetId = entry.config.appWidgetId
            if (GlassWidgetFlowTicker.isBurstActive(appWidgetId)) continue
            try {
                val currentPhase = phases[appWidgetId] ?: WidgetMotionPolicy.BASE_WAVE_PHASE
                val nextPhase = WidgetMotionPolicy.advancePhase(
                    currentPhase = currentPhase,
                    elapsedMs = dt,
                    viscosity = entry.customization.viscosity
                )
                phases[appWidgetId] = nextPhase
                val tilt = WidgetMotionPolicy.effectiveTransientTiltDeg(
                    entry.customization.useSensorPhysics,
                    sensorTilt
                )
                val composite = GlassWidgetBitmapRenderer.renderCompositeLayer(
                    context = applicationContext,
                    appWidgetId = appWidgetId,
                    widget = entry.widget,
                    customization = entry.customization,
                    widthDp = entry.config.widthDp,
                    heightDp = entry.config.heightDp,
                    mode = entry.mode,
                    sysData = data,
                    wavePhase = nextPhase,
                    amplitudeScale = 1.0f,
                    transientTiltDeg = tilt,
                    bypassCache = true
                )
                val layoutId = HybridWidgetRemoteViewsBinder.layoutForCategory(entry.widget.category)
                val partialViews = android.widget.RemoteViews(applicationContext.packageName, layoutId)
                partialViews.setImageViewBitmap(R.id.widget_glass_bg_image, composite)
                partialViews.setViewVisibility(R.id.widget_liquid_image, View.GONE)
                partialViews.setViewVisibility(R.id.widget_glass_image, View.GONE)
                appWidgetManager.partiallyUpdateAppWidget(appWidgetId, partialViews)
            } catch (e: Exception) {
                GlassWidgetLogger.error(applicationContext, "WidgetMotionService", "Frame update failed", e, appWidgetId)
            }
        }

        handler.postDelayed(tickRunnable, WidgetMotionPolicy.TICK_INTERVAL_MS)
    }

    private fun loadConfigs(force: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (!force && !WidgetMotionPolicy.nextConfigRefreshDue(now, lastConfigLoadMs)) return
        lastConfigLoadMs = now
        val active = try {
            GlassWidgetStore.getAllActiveInstances(applicationContext)
        } catch (_: Exception) {
            emptyList()
        }
        val liquid = ArrayList<ActiveLiquidWidget>()
        for (cfg in active) {
            val item = WidgetCatalogRepository.findById(cfg.widgetId) ?: continue
            if (!WidgetMotionPolicy.isLiquidWidget(item)) continue
            val stamped = try {
                WidgetThemeResolver.stamp(applicationContext, cfg.customization)
            } catch (_: Exception) {
                cfg.customization
            }
            val cap = WidgetCapabilitySpec.forWidget(item)
            val mode = when {
                cap.usesNativeTextClock -> SharedRenderMode.REMOTE_WITH_NATIVE_CLOCK
                cap.usesNativeChronometer -> SharedRenderMode.REMOTE_WITH_NATIVE_CHRONO
                cap.hasInteractiveRemoteControls -> SharedRenderMode.REMOTE_WITH_NATIVE_INTERACTIVE
                else -> SharedRenderMode.REMOTE_FULL_CANVAS
            }
            liquid.add(ActiveLiquidWidget(cfg, item, stamped, mode))
        }
        widgets = liquid
        val validIds = liquid.map { it.config.appWidgetId }.toSet()
        phases.keys.retainAll(validIds)
        if (liquid.isNotEmpty()) {
            updateSensorRegistration()
        } else {
            unregisterSensors()
        }
    }

    private fun refreshDataIfDue(force: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (!force && !WidgetMotionPolicy.nextSyncDue(now, lastDataSyncMs)) return
        sysData = try {
            RealSystemDataProvider.snapshotAll(applicationContext)
        } catch (_: Exception) {
            sysData
        }
        lastDataSyncMs = now
    }

    private fun needsSensor(): Boolean =
        powerManager.isInteractive && widgets.any { it.customization.useSensorPhysics }

    private fun updateSensorRegistration() {
        val needed = needsSensor() && (rotationSensor != null || accelerometerSensor != null)
        if (needed == sensorRegistered) return
        if (!needed) {
            unregisterSensors()
            return
        }
        val sensor = rotationSensor ?: accelerometerSensor ?: return
        try {
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI, handler)
            sensorRegistered = true
        } catch (_: Exception) {
            sensorRegistered = false
        }
    }

    private fun unregisterSensors() {
        if (!sensorRegistered) return
        try {
            sensorManager.unregisterListener(this)
        } catch (_: Exception) {
        }
        sensorRegistered = false
        accelInitialized = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val values = event?.values ?: return
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_GAME_ROTATION_VECTOR -> {
                if (values.size < 3) return
                try {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
                } catch (_: Exception) {
                    return
                }
                val result = SensorCoordinateMath.computeGravityStateFromDeviceUp(
                    devUpX = rotationMatrix[6],
                    devUpY = rotationMatrix[7],
                    devUpZ = rotationMatrix[8],
                    displayRotation = currentDisplayRotation(),
                    previousAngleRad = Math.toRadians(smoothedTiltDeg.toDouble()).toFloat()
                )
                applyGravityResult(result)
            }

            Sensor.TYPE_ACCELEROMETER -> {
                if (values.size < 3) return
                val ax = values[0]
                val ay = values[1]
                val az = values[2]
                val mag = kotlin.math.sqrt(ax * ax + ay * ay + az * az)
                if (mag < 0.5f) return
                if (!accelInitialized) {
                    accelX = ax
                    accelY = ay
                    accelZ = az
                    accelInitialized = true
                } else {
                    val alpha = if (kotlin.math.abs(mag - 9.81f) > 3.5f) 0.08f else 0.24f
                    accelX += (ax - accelX) * alpha
                    accelY += (ay - accelY) * alpha
                    accelZ += (az - accelZ) * alpha
                }
                val result = SensorCoordinateMath.computeGravityStateFromDeviceUp(
                    devUpX = accelX,
                    devUpY = accelY,
                    devUpZ = accelZ,
                    displayRotation = currentDisplayRotation(),
                    previousAngleRad = Math.toRadians(smoothedTiltDeg.toDouble()).toFloat()
                )
                applyGravityResult(result)
            }
        }
    }

    private fun applyGravityResult(result: SensorCoordinateMath.PlanarGravityResult) {
        if (!result.isReliablePlanar) return
        val target = WidgetMotionPolicy.tiltDegFromGravityAngleRad(result.gravityAngleRad)
        smoothedTiltDeg = if (!hasSensorReading) {
            hasSensorReading = true
            target
        } else {
            WidgetMotionPolicy.smoothTiltDeg(smoothedTiltDeg, target)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }

    private fun currentDisplayRotation(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                applicationContext.display?.rotation ?: Surface.ROTATION_0
            } else {
                @Suppress("DEPRECATION")
                val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                @Suppress("DEPRECATION")
                wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
            }
        } catch (_: Exception) {
            Surface.ROTATION_0
        }
    }

    private fun registerScreenReceiver() {
        if (screenReceiverRegistered) return
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(screenReceiver, filter)
            }
            screenReceiverRegistered = true
        } catch (_: Exception) {
            screenReceiverRegistered = false
        }
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                WidgetMotionPolicy.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(WidgetMotionPolicy.NOTIFICATION_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (mgr.getNotificationChannel(WidgetMotionPolicy.CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            WidgetMotionPolicy.CHANNEL_ID,
            "Liquid widget motion",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Keeps home-screen liquid widgets moving while visible."
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        mgr.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            applicationContext,
            2602,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(applicationContext, WidgetMotionPolicy.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Liquid widgets active")
            .setContentText("Liquid motion pauses when the screen is off.")
            .setContentIntent(pending)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        private const val ACTION_PREFIX = "com.aagstudios.glassvibe.widgets."

        fun hasActiveLiquidWidget(context: Context): Boolean {
            return try {
                GlassWidgetStore.getAllActiveInstances(context).any { cfg ->
                    WidgetMotionPolicy.isLiquidWidget(WidgetCatalogRepository.findById(cfg.widgetId))
                }
            } catch (_: Exception) {
                false
            }
        }

        fun ensureRunning(context: Context): Boolean {
            val appContext = context.applicationContext
            val running = WidgetMotionPolicy.shouldEnsureService(
                hasAnyActiveWidgets = GlassWidgetStore.hasAnyActiveWidgets(appContext),
                hasLiquidWidget = hasActiveLiquidWidget(appContext)
            )
            if (!running) {
                stop(context)
                return false
            }
            val intent = Intent(appContext, WidgetMotionService::class.java).apply {
                action = ACTION_PREFIX + "ENSURE_MOTION"
            }
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appContext.startForegroundService(intent)
                } else {
                    appContext.startService(intent)
                }
                true
            } catch (e: Exception) {
                GlassWidgetLogger.warn(appContext, "WidgetMotionService", "Unable to start motion service: ${e.javaClass.simpleName}")
                false
            }
        }

        fun stop(context: Context) {
            try {
                context.applicationContext.stopService(
                    Intent(context.applicationContext, WidgetMotionService::class.java)
                )
            } catch (_: Exception) {
            }
        }

    }
}
