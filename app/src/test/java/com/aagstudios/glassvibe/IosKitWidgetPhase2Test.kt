package com.aagstudios.glassvibe

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.utils.BatteryInfo
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.utils.SystemHardwareInfo
import com.aagstudios.glassvibe.widgets.IosWidgetUpdateScheduler
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import com.aagstudios.glassvibe.widgets.shared.ios.IosFormat
import com.aagstudios.glassvibe.widgets.shared.ios.IosKit
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetDrawer
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

/**
 * Phase 2 proof for the battery, vitals, system, storage and network widgets:
 * routing and catalog coverage, every-size rendering in light and dark themes with
 * missing and rich data, graceful "--" fallbacks, credit band and refresh cadence.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class IosKitWidgetPhase2Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("glassvibe_game_progress", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private val expectedBattery = listOf(
        "battery_liquid", "battery_circular", "battery_minimal", "battery_health",
        "battery_charging_anim", "battery_stats"
    )
    private val expectedSystem = listOf(
        "sys_ram", "sys_storage", "sys_cpu", "sys_network", "sys_wifi",
        "sys_mobile_data", "sys_device_info", "sys_dashboard"
    )
    private val expectedVitals = listOf("life_fitness_rings", "life_step_counter")
    private val phase2 = expectedBattery + expectedSystem + expectedVitals

    @Test
    fun routingCoversEveryPhase2WidgetAndForcesFullCanvas() {
        assertEquals(expectedBattery.toSet(), IosWidgetRouting.BATTERY_IDS)
        assertEquals(expectedSystem.toSet(), IosWidgetRouting.SYSTEM_IDS)
        assertEquals(expectedVitals.toSet(), IosWidgetRouting.VITALS_IDS)
        assertEquals(100, IosWidgetRouting.ALL_IDS.size)
        assertTrue(IosWidgetRouting.ALL_IDS.containsAll(phase2))
        for (id in phase2) {
            assertTrue("$id missing from catalog", WidgetCatalogRepository.allWidgets.any { it.id == id })
            assertTrue("$id must be a kit widget", IosWidgetRouting.isKitWidget(id))
            assertTrue("$id must force full canvas", IosWidgetRouting.forceFullCanvas(id))
            assertFalse(IosWidgetRouting.isClock(id))
            assertFalse(IosWidgetRouting.isDate(id))
            assertFalse(IosWidgetRouting.isWeather(id))
        }
        assertTrue(IosWidgetRouting.isBattery("battery_liquid"))
        assertTrue(IosWidgetRouting.isSystem("sys_dashboard"))
        assertTrue(IosWidgetRouting.isVitals("life_step_counter"))
        assertFalse(IosWidgetRouting.isBattery("sys_ram"))
        assertFalse(IosWidgetRouting.isSystem("battery_stats"))
        assertFalse(IosWidgetRouting.isVitals("sys_wifi"))
    }

    @Test
    fun everyPhase2WidgetRendersAtDeclaredSizeInLightAndDarkWithAndWithoutData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val empty = RealSystemDataState()
        val rich = RichData.build()
        for (id in phase2) {
            val widget = requireNotNull(widgetById[id]) { "Catalog missing $id" }
            val (w, h) = renderSize(widget.sizeType)
            for (dark in listOf(false, true)) {
                val customization = WidgetCustomization(isDarkGlass = dark)
                assertTrue(
                    "$id blank with empty data (dark=$dark)",
                    bitmapHasVisiblePixels(render(widget, w, h, customization, empty))
                )
                assertTrue(
                    "$id blank with rich data (dark=$dark)",
                    bitmapHasVisiblePixels(render(widget, w, h, customization, rich))
                )
            }
        }
    }

    @Test
    fun everyPhase2WidgetNeverCrashesAtAllSizesWithAnyData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val datasets = listOf(
            RealSystemDataState(),
            RichData.build(),
            RichData.build().copy(
                battery = BatteryInfo(
                    levelPercent = 101, isCharging = true, chargeStatusText = "Charging",
                    temperatureC = 999f, voltageMv = -5, health = "Unknown", powerSource = " ", technology = ""
                ),
                systemHardware = SystemHardwareInfo(
                    ramUsedGb = -3f, ramTotalGb = 0f, ramPercent = 140,
                    storageUsedGb = 500f, storageTotalGb = 100f, storagePercent = -20,
                    cpuCores = 0, primaryAbi = " ", deviceModel = " ", androidVersion = "",
                    uptimeFormatted = "", networkType = "Offline", transportKind = "Offline",
                    linkDownKbps = -1, isOnline = false, ipAddress = "  ", signalBars = 9,
                    externalStorageUsedGb = 5f, externalStorageTotalGb = 0f,
                    cpuUsagePercent = -10, brightnessPercent = 150, dataUsedMb = -4L, appSizeMb = -2f
                ),
                productivity = ProductivitySnapshot(stepCountToday = -50, waterMlToday = -10, waterGoalMl = 0, dailyGoalsTotal = 0)
            )
        )
        for (id in phase2) {
            val widget = requireNotNull(widgetById[id])
            for (size in WidgetSizeType.entries) {
                val (w, h) = renderSize(size)
                for (data in datasets) {
                    for (dark in listOf(false, true)) {
                        val bitmap = render(widget, w, h, WidgetCustomization(isDarkGlass = dark), data)
                        if (size == widget.sizeType) {
                            assertTrue("$id at $size produced no pixels", bitmapHasVisiblePixels(bitmap))
                        }
                    }
                }
            }
        }
    }

    @Test
    fun creditMatchesStudioTextAndDrawsPixels() {
        assertEquals("AAG Studios - AAG AI Maniac Builder", IosKit.CREDIT_TEXT)
        val tokens = WidgetVisualTokens.resolve(context, WidgetCustomization())
        val w = 320
        val h = 320
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        IosKit.drawCredit(Canvas(bitmap), w.toFloat(), h.toFloat(), tokens)
        var painted = 0
        for (y in h - 34 until h) {
            for (x in 0 until w) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 0) painted++
            }
        }
        assertTrue("Credit text drew no pixels", painted > 20)
    }

    @Test
    fun cadencePolicyMatchesPhase2Plan() {
        for (id in expectedBattery) {
            assertEquals("$id cadence", IosWidgetUpdateScheduler.Cadence.QUARTER_HOUR, IosWidgetUpdateScheduler.cadenceFor(id))
        }
        for (id in listOf("sys_network", "sys_wifi", "sys_mobile_data")) {
            assertEquals("$id cadence", IosWidgetUpdateScheduler.Cadence.QUARTER_HOUR, IosWidgetUpdateScheduler.cadenceFor(id))
        }
        for (id in expectedVitals) {
            assertEquals("$id cadence", IosWidgetUpdateScheduler.Cadence.QUARTER_HOUR, IosWidgetUpdateScheduler.cadenceFor(id))
        }
        for (id in listOf("sys_ram", "sys_storage", "sys_cpu", "sys_device_info", "sys_dashboard")) {
            assertEquals("$id cadence", IosWidgetUpdateScheduler.Cadence.HALF_HOUR, IosWidgetUpdateScheduler.cadenceFor(id))
        }
    }

    @Test
    fun quarterHourTriggerLandsOnNextBoundary() {
        val now = 1_800_000_000_000L
        for (offset in listOf(0L, 1_000L, 14 * 60_000L, 15 * 60_000L, 44 * 60_000L + 59_000L)) {
            val at = now + offset
            val trigger = IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.QUARTER_HOUR, at)
            assertTrue(trigger > at)
            assertTrue(trigger - at <= 15 * 60_000L + 1_500L)
            val cal = Calendar.getInstance().apply { timeInMillis = trigger }
            assertTrue(cal.get(Calendar.MINUTE) in setOf(0, 15, 30, 45))
            assertEquals(1, cal.get(Calendar.SECOND))
            assertEquals(500, cal.get(Calendar.MILLISECOND))
        }
    }

    @Test
    fun batteryFormattingIsGracefulWithoutRealData() {
        val unknown = BatteryInfo()
        assertFalse(IosFormat.batteryKnown(unknown))
        assertEquals("--", IosFormat.levelLabel(unknown))
        assertNull(IosFormat.levelFraction(unknown))
        assertEquals("No battery data", IosFormat.statusLabel(unknown))
        assertEquals("--", IosFormat.healthLabel(unknown))
        assertEquals("--", IosFormat.tempLabel(unknown))
        assertEquals("--", IosFormat.voltageLabel(unknown))
        assertEquals("--", IosFormat.currentLabel(unknown))

        assertFalse(IosFormat.batteryKnown(BatteryInfo(levelPercent = 55, chargeStatusText = " ")))
        assertFalse(IosFormat.batteryKnown(BatteryInfo(levelPercent = 101, chargeStatusText = "Discharging")))
        assertFalse(IosFormat.batteryKnown(BatteryInfo(levelPercent = -1, chargeStatusText = "Discharging")))

        val emptyCharge = BatteryInfo(levelPercent = 0, chargeStatusText = "Discharging")
        assertTrue(IosFormat.batteryKnown(emptyCharge))
        assertEquals("0%", IosFormat.levelLabel(emptyCharge))
        assertEquals(0f, IosFormat.levelFraction(emptyCharge)!!)
        assertEquals("Discharging", IosFormat.statusLabel(emptyCharge))
        assertEquals("--", IosFormat.tempLabel(emptyCharge))

        val charging = BatteryInfo(
            levelPercent = 78, isCharging = true, chargeStatusText = "Charging",
            temperatureC = 31.5f, voltageMv = 4180, health = "Good", currentMa = 420
        )
        assertEquals("78%", IosFormat.levelLabel(charging))
        assertEquals("Charging", IosFormat.statusLabel(charging))
        assertEquals("Good", IosFormat.healthLabel(charging))
        assertEquals("31.5°C", IosFormat.tempLabel(charging))
        assertEquals("4180 mV", IosFormat.voltageLabel(charging))
        assertEquals("420 mA", IosFormat.currentLabel(charging))
        assertEquals("--", IosFormat.tempLabel(charging.copy(temperatureC = 0f)))
        assertEquals("--", IosFormat.tempLabel(charging.copy(temperatureC = 150f)))
        assertEquals("--", IosFormat.healthLabel(charging.copy(health = "Unknown")))
        assertEquals("Li-ion", IosFormat.technologyLabel(BatteryInfo()))
        assertEquals("Battery", IosFormat.powerSourceLabel(BatteryInfo()))
        assertEquals("--", IosFormat.powerSourceLabel(BatteryInfo(powerSource = "Unknown")))
    }

    @Test
    fun systemNetworkAndStorageFormattingIsGraceful() {
        assertEquals("--", IosFormat.ratioPct(0f, 0f))
        assertEquals("50%", IosFormat.ratioPct(2f, 4f))
        assertEquals("--", IosFormat.gbRange(0f, 0f))
        assertEquals("3.4 / 8.0 GB", IosFormat.gbRange(3.4f, 8f))
        assertEquals("--", IosFormat.gbLabel(null))
        assertEquals("--", IosFormat.gbLabel(0f))
        assertEquals("128.0 GB", IosFormat.gbLabel(128f))
        assertEquals("--", IosFormat.cpuLabel(null))
        assertEquals("27%", IosFormat.cpuLabel(27))
        assertEquals("100%", IosFormat.cpuLabel(140))
        assertEquals("--", IosFormat.brightnessLabel(null))
        assertEquals("64%", IosFormat.brightnessLabel(64))
        assertEquals("--", IosFormat.ipLabel(null))
        assertEquals("--", IosFormat.ipLabel("   "))
        assertEquals("192.168.1.24", IosFormat.ipLabel(" 192.168.1.24 "))
        assertNull(IosFormat.signalBars(null))
        assertEquals(0, IosFormat.signalBars(-3))
        assertEquals(4, IosFormat.signalBars(9))
        assertEquals("--", IosFormat.signalLabel(null))
        assertEquals("3/4", IosFormat.signalLabel(3))
        assertEquals("--", IosFormat.dataLabel(null))
        assertEquals("--", IosFormat.dataLabel(-4L))
        assertEquals("512 MB", IosFormat.dataLabel(512L))
        assertEquals("2.00 GB", IosFormat.dataLabel(2048L))
        assertEquals("--", IosFormat.appSizeLabel(null))
        assertEquals("42.5 MB", IosFormat.appSizeLabel(42.5f))
        assertEquals("--", IosFormat.uptimeLabel("  "))
        assertEquals("14h 22m", IosFormat.uptimeLabel("14h 22m"))
        assertEquals("--", IosFormat.speedLabel(0))
        assertEquals("500 kbps", IosFormat.speedLabel(500))
        assertEquals("86.0 Mbps", IosFormat.speedLabel(86000))
        assertEquals("Offline", IosFormat.connectionLabel(SystemHardwareInfo()))
        assertEquals("Wi-Fi Connected", IosFormat.connectionLabel(SystemHardwareInfo(isOnline = true, networkType = "Wi-Fi Connected")))
        assertEquals("--", IosFormat.externalLabel(SystemHardwareInfo()))
        assertEquals(
            "12.5 / 32.0 GB",
            IosFormat.externalLabel(SystemHardwareInfo(externalStorageUsedGb = 12.5f, externalStorageTotalGb = 32f))
        )
        assertEquals("--", IosFormat.externalLabel(SystemHardwareInfo(externalStorageUsedGb = 5f, externalStorageTotalGb = 0f)))
        assertEquals("100%", IosFormat.volumeLabel(140))
        assertEquals("50%", IosFormat.volumeLabel(50))
    }

    @Test
    fun vitalsFormattingNeverFakesSteps() {
        val noPermission = ProductivitySnapshot()
        assertNull(noPermission.stepCountToday)
        assertEquals("--", IosFormat.stepsLabel(noPermission))
        assertNull(IosFormat.stepsFraction(noPermission))
        assertEquals("Activity access needed", IosFormat.stepsHint(noPermission))
        assertEquals(0.3f, IosFormat.waterFraction(noPermission), 0.001f)

        val permissionOnly = ProductivitySnapshot(hasActivityPermission = true)
        assertEquals("--", IosFormat.stepsLabel(permissionOnly))
        assertNull(IosFormat.stepsFraction(permissionOnly))
        assertEquals("Open app to sync", IosFormat.stepsHint(permissionOnly))

        val withSteps = ProductivitySnapshot(stepCountToday = 4200, hasActivityPermission = true)
        assertEquals("4,200", IosFormat.stepsLabel(withSteps))
        assertEquals(4200f / 8000f, IosFormat.stepsFraction(withSteps)!!, 0.0001f)
        assertEquals("of 8,000 steps", IosFormat.stepsHint(withSteps))

        val overGoal = ProductivitySnapshot(stepCountToday = 20000, hasActivityPermission = true)
        assertEquals(1f, IosFormat.stepsFraction(overGoal)!!, 0.0001f)

        val zeroWater = ProductivitySnapshot(waterGoalMl = 0, waterMlToday = -5)
        assertEquals(0f, IosFormat.waterFraction(zeroWater), 0.0001f)
    }

    private fun renderSize(size: WidgetSizeType): Pair<Int, Int> = when (size) {
        WidgetSizeType.SMALL_2x2 -> 280 to 280
        WidgetSizeType.PILL_2x1 -> 320 to 160
        WidgetSizeType.MEDIUM_4x2 -> 440 to 220
        WidgetSizeType.WIDE_4x1 -> 480 to 135
        WidgetSizeType.LARGE_4x4 -> 320 to 320
        else -> 320 to 160
    }

    private fun render(
        widget: com.aagstudios.glassvibe.model.WidgetItem,
        width: Int,
        height: Int,
        customization: WidgetCustomization,
        data: RealSystemDataState
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        IosWidgetDrawer.draw(
            context = context,
            canvas = Canvas(bitmap),
            width = width,
            height = height,
            appWidgetId = 1,
            widget = widget,
            customization = customization,
            sysData = data,
            mode = SharedRenderMode.REMOTE_FULL_CANVAS
        )
        return bitmap
    }

    private fun bitmapHasVisiblePixels(bitmap: Bitmap): Boolean {
        var nonEmpty = 0
        val stepX = (bitmap.width / 24).coerceAtLeast(1)
        val stepY = (bitmap.height / 24).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 8) nonEmpty++
                x += stepX
            }
            y += stepY
        }
        return nonEmpty > 12
    }

    private object RichData {
        fun build(): RealSystemDataState {
            val base = RealSystemDataState()
            val battery = base.battery.copy(
                levelPercent = 78,
                isCharging = true,
                chargeStatusText = "Charging",
                temperatureC = 31.5f,
                voltageMv = 4180,
                health = "Good",
                powerSource = "AC",
                technology = "Li-ion",
                currentMa = 420
            )
            val hardware = base.systemHardware.copy(
                ramUsedGb = 3.4f,
                ramTotalGb = 8f,
                ramPercent = 43,
                storageUsedGb = 86.2f,
                storageTotalGb = 128f,
                storagePercent = 67,
                cpuCores = 8,
                primaryAbi = "arm64-v8a",
                deviceModel = "Google Pixel 8",
                androidVersion = "Android 15 (API 35)",
                uptimeFormatted = "14h 22m",
                networkType = "Wi-Fi Connected",
                transportKind = "Wi-Fi",
                linkDownKbps = 86000,
                isOnline = true,
                ipAddress = "192.168.1.24",
                signalBars = 3,
                externalStorageUsedGb = 12.5f,
                externalStorageTotalGb = 32f,
                cpuUsagePercent = 27,
                brightnessPercent = 64,
                dataUsedMb = 1420L,
                appSizeMb = 42.5f
            )
            val productivity = base.productivity.copy(
                stepCountToday = 4200,
                hasActivityPermission = true,
                waterMlToday = 1600,
                waterGoalMl = 2500,
                dailyGoalsCompleted = 3,
                dailyGoalsTotal = 5
            )
            return base.copy(
                battery = battery,
                systemHardware = hardware,
                productivity = productivity,
                media = base.media.copy(isMusicActive = true, volumePercent = 62, outputDeviceName = "Buds")
            )
        }
    }
}
