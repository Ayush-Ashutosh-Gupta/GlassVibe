package com.aagstudios.glassvibe

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.model.CountdownTarget
import com.aagstudios.glassvibe.model.WeatherForecastDay
import com.aagstudios.glassvibe.model.WeatherForecastHour
import com.aagstudios.glassvibe.utils.CalendarDayEvent
import com.aagstudios.glassvibe.utils.LiveClockInfo
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.IosWidgetUpdateScheduler
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import com.aagstudios.glassvibe.widgets.shared.ios.IosCornerPath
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
 * Phase 1 proof for the shared iOS-style widget kit:
 * routing coverage, per-size rendering with and without data, studio credit,
 * squircle geometry, readout fallbacks and the per-widget refresh cadence.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class IosKitWidgetPhase1Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("glassvibe_game_progress", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private val expectedClocks = listOf(
        "clock_minimal_digital", "clock_large_typo", "clock_analog_glass", "clock_liquid",
        "clock_world", "clock_multi_tz", "clock_flip", "clock_neon", "clock_date_time",
        "clock_countdown", "clock_editorial", "clock_minimal_calendar"
    )
    private val expectedDates = listOf(
        "prod_countdown_event"
    )
    private val expectedWeather = listOf(
        "weather_minimal", "weather_detailed", "weather_hourly", "weather_weekly",
        "weather_temp_card", "weather_animated_cond", "weather_sun_cycle", "weather_uv_aqi",
        "weather_uv_index", "weather_air_quality", "weather_conditions"
    )

    @Test
    fun routingCoversEveryPhase1WidgetAndForcesFullCanvas() {
        assertEquals(expectedClocks.toSet(), IosWidgetRouting.CLOCK_IDS)
        assertEquals(expectedDates.toSet(), IosWidgetRouting.DATE_IDS)
        assertEquals(expectedWeather.toSet(), IosWidgetRouting.WEATHER_IDS)
        val all = expectedClocks + expectedDates + expectedWeather
        assertEquals(24, all.toSet().size)
        val phase2 = IosWidgetRouting.BATTERY_IDS + IosWidgetRouting.SYSTEM_IDS + IosWidgetRouting.VITALS_IDS
        assertEquals(16, phase2.size)
        val phase3 = IosWidgetRouting.CALENDAR_IDS + IosWidgetRouting.PRODUCTIVITY_IDS
        assertEquals(17, phase3.size)
        val phase4 = IosWidgetRouting.MUSIC_IDS + IosWidgetRouting.TIMER_IDS +
            IosWidgetRouting.STOPWATCH_IDS + IosWidgetRouting.FOCUS_IDS
        assertEquals(16, phase4.size)
        val phase5 = IosWidgetRouting.FINANCE_IDS + IosWidgetRouting.HEALTH_IDS + IosWidgetRouting.UTILITY_IDS
        assertEquals(10, phase5.size)
        val phase6 = IosWidgetRouting.GAME_IDS
        assertEquals(22, phase6.size)
        val phase8 = IosWidgetRouting.LIQUID_IDS + IosWidgetRouting.LIFESTYLE_IDS + IosWidgetRouting.DECORATIVE_IDS
        assertEquals(34, phase8.size)
        assertTrue(IosWidgetRouting.LIQUID_IDS.size == 10)
        assertTrue(IosWidgetRouting.LIFESTYLE_IDS.size == 14)
        assertTrue(IosWidgetRouting.DECORATIVE_IDS.size == 10)
        val phase7 = IosWidgetRouting.SHORTCUT_IDS
        assertEquals(1, phase7.size)
        val union = all.toSet() + phase2 + phase3 + phase4 + phase5 + phase6 + phase7 + phase8
        assertEquals("ALL_IDS must equal the union of every phase set", union, IosWidgetRouting.ALL_IDS)
        val catalogIds = WidgetCatalogRepository.allWidgets.map { it.id }.toSet()
        assertEquals("Every catalog widget must route to the kit", catalogIds, IosWidgetRouting.ALL_IDS)
        assertEquals(139, IosWidgetRouting.ALL_IDS.size)
        for (id in all) {
            assertTrue("$id missing from catalog", WidgetCatalogRepository.allWidgets.any { it.id == id })
            assertTrue("$id must force full canvas", IosWidgetRouting.forceFullCanvas(id))
        }
        assertTrue(IosWidgetRouting.isKitWidget("prod_pomodoro"))
        assertTrue(IosWidgetRouting.forceFullCanvas("prod_pomodoro"))
    }

    @Test
    fun everyWidgetRendersNonBlankAtDeclaredSizeAndNeverCrashesAtAllSizes() {
        val sizes = WidgetSizeType.entries
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val emptyData = RealSystemDataState()
        for (id in IosWidgetRouting.ALL_IDS) {
            val widget = requireNotNull(widgetById[id]) { "Catalog missing $id" }
            for (size in sizes) {
                val (w, h) = renderSize(size)
                val bitmap = render(widget, w, h, WidgetCustomization(), emptyData)
                if (size == widget.sizeType) {
                    assertTrue("$id at $size produced no pixels", bitmapHasVisiblePixels(bitmap))
                }
            }
            val (dw, dh) = renderSize(widget.sizeType)
            assertTrue("$id at declared size produced no pixels", bitmapHasVisiblePixels(render(widget, dw, dh, WidgetCustomization(), emptyData)))
        }
    }

    @Test
    fun everyWidgetRendersWithLiveClockWeatherAndCalendarData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val rich = RichData.build()
        for (id in IosWidgetRouting.ALL_IDS) {
            val widget = requireNotNull(widgetById[id])
            val (w, h) = renderSize(widget.sizeType)
            val bitmap = render(widget, w, h, WidgetCustomization(), rich)
            assertTrue("$id rendered blank with live data", bitmapHasVisiblePixels(bitmap))
        }
    }

    @Test
    fun creditIsDrawnInBottomBandOnTransparentCanvas() {
        assertEquals("AAG Studios - AAG AI Maniac Builder", IosKit.CREDIT_TEXT)
        val tokens = WidgetVisualTokens.resolve(context, WidgetCustomization())
        val w = 440
        val h = 220
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        IosKit.drawCredit(canvas, w.toFloat(), h.toFloat(), tokens)
        val bandTop = h - 34
        var painted = 0
        for (y in bandTop until h) {
            for (x in 0 until w) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 0) painted++
            }
        }
        assertTrue("Credit text drew no pixels", painted > 20)
    }

    @Test
    fun squirclePathStaysInsideBoundsAndRoundsCorners() {
        val rect = RectF(10f, 20f, 330f, 340f)
        val path = IosCornerPath.build(rect, 48f)
        val bounds = RectF()
        path.computeBounds(bounds, true)
        assertTrue(bounds.left >= rect.left - 0.5f)
        assertTrue(bounds.top >= rect.top - 0.5f)
        assertTrue(bounds.right <= rect.right + 0.5f)
        assertTrue(bounds.bottom <= rect.bottom + 0.5f)
        val src = Path().apply { addRect(rect, Path.Direction.CW) }
        val diff = Path().apply { op(src, path, Path.Op.DIFFERENCE) }
        val diffBounds = RectF()
        diff.computeBounds(diffBounds, true)
        assertTrue("Corner radius was not applied", diffBounds.width() > 1f && diffBounds.height() > 1f)
    }

    @Test
    fun weatherGlyphMappingAndMissingDataFallback() {
        assertEquals(SharedGlyph.SUN, IosKit.weatherGlyph(0, true))
        assertEquals(SharedGlyph.CLOUD, IosKit.weatherGlyph(3, true))
        assertEquals(SharedGlyph.RAIN, IosKit.weatherGlyph(61, true))
        assertEquals(SharedGlyph.STORM, IosKit.weatherGlyph(95, true))
        assertEquals(SharedGlyph.CLOUD, IosKit.weatherGlyph(0, false))
        assertEquals("--°", IosKit.formatTemp(null))
        assertEquals("12°", IosKit.formatTemp(12))
        assertEquals("All day", IosKit.formatTimeRange("   "))
        assertEquals("Fallback", IosKit.sanitizeLabel("  ", "Fallback"))
        assertFalse(IosKit.weatherHasData(RealSystemDataState().weather))
    }

    @Test
    fun clockAndMonthFallbacksSurviveBlankInput() {
        val readout = IosKit.readClock(LiveClockInfo())
        assertTrue(readout.hour24 in 0..23)
        assertTrue(readout.minute in 0..59)
        assertTrue(readout.hhmm.contains(":"))
        assertTrue(readout.amPm == "AM" || readout.amPm == "PM")

        val parsed = IosKit.readClock(LiveClockInfo(localTime = "09:05", localSeconds = "07"))
        assertEquals(9, parsed.hour24)
        assertEquals(5, parsed.minute)
        assertEquals(7, parsed.second)
        assertEquals("09:05", parsed.hhmm)

        val model = IosKit.monthModel(RealSystemDataState().calendar)
        assertTrue(model.daysInMonth in 28..31)
        assertTrue(model.today in 1..31)
        assertTrue(model.firstDayOffset in 0..6)
        assertTrue(IosKit.isoWeekNumber() in 1..53)
        assertTrue(IosKit.dayOfYear() in 1..366)
    }

    @Test
    fun cadencePolicyMatchesBatteryPlan() {
        assertEquals(IosWidgetUpdateScheduler.Cadence.SECONDS_1, IosWidgetUpdateScheduler.cadenceFor("clock_analog_glass"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.MIDNIGHT, IosWidgetUpdateScheduler.cadenceFor("clock_countdown"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.MIDNIGHT, IosWidgetUpdateScheduler.cadenceFor("prod_countdown_event"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.MIDNIGHT, IosWidgetUpdateScheduler.cadenceFor("cal_month_grid"))
        for (w in expectedWeather) {
            assertEquals("$w weather cadence", IosWidgetUpdateScheduler.Cadence.HALF_HOUR, IosWidgetUpdateScheduler.cadenceFor(w))
        }
        for (id in expectedClocks + expectedDates) {
            if (id in setOf("clock_analog_glass", "clock_countdown", "prod_countdown_event")) continue
            assertEquals("$id cadence", IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor(id))
        }
        assertEquals(IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor("prod_pomodoro"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.QUARTER_HOUR, IosWidgetUpdateScheduler.cadenceFor("liquid_mercury_level"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor("deco_crystal_clock"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.MIDNIGHT, IosWidgetUpdateScheduler.cadenceFor("deco_aurora_glass"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor("life_dynamic_bar"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.QUARTER_HOUR, IosWidgetUpdateScheduler.cadenceFor("life_water_tracker"))
        assertEquals(IosWidgetUpdateScheduler.Cadence.HALF_HOUR, IosWidgetUpdateScheduler.cadenceFor("life_daily_progress"))
        assertNull(IosWidgetUpdateScheduler.cadenceFor("game_2048_play"))
        assertNull(IosWidgetUpdateScheduler.cadenceFor("clock"))
    }

    @Test
    fun nextTriggerRespectsCadenceBoundaries() {
        val now = 1_800_000_000_000L
        assertEquals(now + 1000L, IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.SECONDS_1, now))
        val minute = IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.MINUTE, now + 17_000L)
        assertTrue(minute > now + 17_000L)
        assertTrue(minute <= now + 77_000L)
        assertTrue(minute % 60_000L == 0L)
        val half = IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.HALF_HOUR, now)
        val halfCal = Calendar.getInstance().apply { timeInMillis = half }
        assertEquals(30, halfCal.get(Calendar.MINUTE))
        assertEquals(1, halfCal.get(Calendar.SECOND))
        val midnight = IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.MIDNIGHT, now)
        assertTrue(midnight > now)
        val midCal = Calendar.getInstance().apply { timeInMillis = midnight }
        assertEquals(0, midCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, midCal.get(Calendar.MINUTE))
    }

    @Test
    fun tokensResolveForLightAndDarkThemes() {
        val dark = WidgetVisualTokens.resolve(context, WidgetCustomization(isDarkGlass = true))
        val light = WidgetVisualTokens.resolve(context, WidgetCustomization(isDarkGlass = false))
        assertTrue(dark.isDark)
        assertFalse(light.isDark)
        val widget = WidgetCatalogRepository.allWidgets.first { it.id == "clock_analog_glass" }
        assertTrue(bitmapHasVisiblePixels(render(widget, 280, 280, WidgetCustomization(isDarkGlass = true), RealSystemDataState())))
        assertTrue(bitmapHasVisiblePixels(render(widget, 280, 280, WidgetCustomization(isDarkGlass = false), RealSystemDataState())))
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
        val canvas = Canvas(bitmap)
        IosWidgetDrawer.draw(
            context = context,
            canvas = canvas,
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
            val weather = base.weather.copy(
                cityName = "Bengaluru",
                temperatureC = 27,
                apparentTempC = 29,
                highTempC = 31,
                lowTempC = 21,
                humidityPercent = 62,
                windSpeedKmh = 11,
                pressureHpa = 1012,
                uvIndex = 6f,
                aqiUs = 74,
                precipitationProb = 20,
                weatherCode = 2,
                conditionLabel = "Partly cloudy",
                sunriseTime = "06:12",
                sunsetTime = "18:04",
                hourly = (0..7).map { WeatherForecastHour("%02d:00".format((14 + it) % 24), 22 + it, it % 4) },
                weekly = listOf("Mon", "Tue", "Wed", "Thu", "Fri").mapIndexed { i, d -> WeatherForecastDay(d, 30 + i, 20 + i, i) },
                lastUpdatedMs = System.currentTimeMillis(),
                isConfigured = true
            )
            val calendar = base.calendar.copy(
                title = "Design review",
                timeRange = "14:00 - 15:00",
                locationOrMeet = "Meet",
                startsInMinutes = 35,
                dayOfWeek = "Wednesday",
                fullDateStr = "Wed, Dec 16",
                dayOfMonth = 16,
                monthTitle = "December",
                daysInMonth = 31,
                firstDayOffset = 2,
                upcomingEvents = listOf(
                    CalendarDayEvent("Standup", "09:30", "Room A", 0),
                    CalendarDayEvent("Design review", "14:00", "Meet", 35),
                    CalendarDayEvent("Dinner", "19:00", "Home", 300)
                ),
                hasPermission = true
            )
            val clock = base.clock.copy(
                localTime = "13:42",
                localSeconds = "07",
                amPm = "PM",
                localDate = "Wed, Dec 16",
                tokyoTime = "17:12",
                londonTime = "08:12",
                newYorkTime = "03:12",
                sfTime = "00:12",
                hourAngle = 125f,
                minuteAngle = 252f,
                secondAngle = 42f
            )
            val productivity = base.productivity.copy(
                countdown = CountdownTarget("Launch day", System.currentTimeMillis() + 12L * 86_400_000L)
            )
            return base.copy(weather = weather, calendar = calendar, clock = clock, productivity = productivity)
        }
    }
}
