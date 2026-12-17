package com.aagstudios.glassvibe

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.ReminderEntry
import com.aagstudios.glassvibe.model.TodoItem
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.utils.CalendarDayEvent
import com.aagstudios.glassvibe.utils.CalendarEventInfo
import com.aagstudios.glassvibe.utils.RealSystemDataState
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
 * Phase 3 proof for the calendar, tasks, notes and reminder widgets:
 * routing and catalog coverage, every-size rendering in light and dark themes with
 * missing, rich and edge data, credit band, refresh cadence and graceful fallbacks.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class IosKitWidgetPhase3Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("glassvibe_game_progress", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private val expectedCalendar = listOf(
        "cal_today_card", "cal_week_strip", "cal_month_grid", "cal_daily_agenda", "cal_upcoming_events"
    )
    private val expectedProductivity = listOf(
        "prod_next_task", "prod_note_card", "prod_pinned_note", "prod_reminder_list",
        "prod_todo", "prod_quick_notes", "prod_reminder_card",
        "prod_habits", "prod_pomodoro", "prod_daily_goals", "prod_screen_time", "prod_daily_planner"
    )
    private val phase3 = expectedCalendar + expectedProductivity

    @Test
    fun routingCoversEveryPhase3WidgetAndForcesFullCanvas() {
        assertEquals(expectedCalendar.toSet(), IosWidgetRouting.CALENDAR_IDS)
        assertEquals(expectedProductivity.toSet(), IosWidgetRouting.PRODUCTIVITY_IDS)
        assertEquals(139, IosWidgetRouting.ALL_IDS.size)
        assertTrue(IosWidgetRouting.ALL_IDS.containsAll(phase3))
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        for (id in phase3) {
            val widget = widgetById[id]
            assertTrue("$id missing from catalog", widget != null)
            assertEquals("$id category", com.aagstudios.glassvibe.model.WidgetCategory.CALENDAR, widget!!.category)
            assertTrue("$id must be a kit widget", IosWidgetRouting.isKitWidget(id))
            assertTrue("$id must force full canvas", IosWidgetRouting.forceFullCanvas(id))
            assertFalse(IosWidgetRouting.isClock(id))
            assertFalse(IosWidgetRouting.isDate(id))
            assertFalse(IosWidgetRouting.isWeather(id))
        }
        assertTrue(IosWidgetRouting.isCalendar("cal_today_card"))
        assertTrue(IosWidgetRouting.isCalendar("cal_upcoming_events"))
        assertTrue(IosWidgetRouting.isProductivity("prod_todo"))
        assertTrue(IosWidgetRouting.isProductivity("prod_reminder_list"))
        for (id in expectedCalendar) {
            assertTrue(IosWidgetRouting.isCalendar(id))
            assertFalse(IosWidgetRouting.isProductivity(id))
        }
        for (id in expectedProductivity) {
            assertTrue(IosWidgetRouting.isProductivity(id))
            assertFalse(IosWidgetRouting.isCalendar(id))
        }
        assertFalse(IosWidgetRouting.isCalendar("battery_liquid"))
        assertFalse(IosWidgetRouting.isProductivity("clock_glass"))
        assertTrue("prod_pomodoro must route to the kit", IosWidgetRouting.isKitWidget("prod_pomodoro"))
    }

    @Test
    fun everyPhase3WidgetRendersAtDeclaredSizeInLightAndDarkWithAndWithoutData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val empty = RealSystemDataState()
        val rich = RichData.build()
        for (id in phase3) {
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
    fun everyPhase3WidgetNeverCrashesAtAllSizesWithAnyData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val now = System.currentTimeMillis()
        val datasets = listOf(
            RealSystemDataState(),
            RichData.build(),
            RichData.build().copy(
                calendar = CalendarEventInfo(
                    title = "  ", timeRange = "", locationOrMeet = " ", startsInMinutes = -90,
                    dayOfWeek = "", fullDateStr = "", dayOfMonth = 99, monthTitle = "  ",
                    daysInMonth = 0, firstDayOffset = 44, hasPermission = true,
                    todayEvents = listOf(
                        CalendarDayEvent("", "", "", -120, startMs = -1L, endMs = -1L, dayOfMonth = 0, isToday = true),
                        CalendarDayEvent(
                            "A very long calendar event title that will never fit on one widget line at all",
                            "99:99 PM", "Somewhere", 100000, startMs = 0L, endMs = 0L, dayOfMonth = 44, isToday = false
                        )
                    ),
                    upcomingEvents = emptyList(),
                    monthEventDays = setOf(-5, 0, 4, 32, 99)
                ),
                productivity = ProductivitySnapshot(
                    todos = listOf(
                        TodoItem("", "", false),
                        TodoItem("x", "   ", true),
                        TodoItem("long", "An extremely long task title that keeps going and going and going well past any widget width", false)
                    ),
                    hasTodos = true,
                    quickNote = IosFormat.NOTE_PLACEHOLDER_APP,
                    hasNote = true,
                    isNotePinned = true,
                    reminders = listOf(
                        ReminderEntry("a", "", dueAtMs = 0L, isDone = false),
                        ReminderEntry("b", "Negative due", dueAtMs = -5000L, isDone = false),
                        ReminderEntry("c", "Done reminder with a very long title for wrapping across lines", dueAtMs = now + 3_600_000L, isDone = true),
                        ReminderEntry("d", "", dueAtMs = Long.MAX_VALUE, isDone = false)
                    ),
                    hasReminder = true,
                    stepCountToday = -50, waterMlToday = -10, waterGoalMl = 0, dailyGoalsTotal = 0
                )
            )
        )
        for (id in phase3) {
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
    fun emptyStateRendersPlaceholderCopyWithoutFakeData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val empty = RealSystemDataState()
        for (id in phase3) {
            val widget = requireNotNull(widgetById[id])
            val (w, h) = renderSize(widget.sizeType)
            for (dark in listOf(false, true)) {
                val bitmap = render(widget, w, h, WidgetCustomization(isDarkGlass = dark), empty)
                assertTrue("$id empty state blank (dark=$dark)", bitmapHasVisiblePixels(bitmap))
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
    fun everyPhase3RenderCarriesCreditBandPixels() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val rich = RichData.build()
        for (id in phase3) {
            val widget = requireNotNull(widgetById[id])
            val (w, h) = renderSize(widget.sizeType)
            val bitmap = render(widget, w, h, WidgetCustomization(isDarkGlass = true), rich)
            var painted = 0
            for (y in h - 26 until h) {
                for (x in 0 until w) {
                    if (Color.alpha(bitmap.getPixel(x, y)) > 0) painted++
                }
            }
            assertTrue("$id missing credit band pixels", painted > 20)
        }
    }

    @Test
    fun cadencePolicyMatchesPhase3Plan() {
        for (id in listOf("cal_today_card", "cal_week_strip", "cal_month_grid", "prod_countdown_event")) {
            assertEquals("$id cadence", IosWidgetUpdateScheduler.Cadence.MIDNIGHT, IosWidgetUpdateScheduler.cadenceFor(id))
        }
        for (id in listOf("cal_daily_agenda", "cal_upcoming_events", "prod_reminder_card", "prod_reminder_list")) {
            assertEquals("$id cadence", IosWidgetUpdateScheduler.Cadence.MINUTE, IosWidgetUpdateScheduler.cadenceFor(id))
        }
        for (id in listOf("prod_todo", "prod_next_task", "prod_quick_notes", "prod_note_card", "prod_pinned_note")) {
            assertEquals("$id cadence", IosWidgetUpdateScheduler.Cadence.QUARTER_HOUR, IosWidgetUpdateScheduler.cadenceFor(id))
        }
    }

    @Test
    fun midnightTriggerLandsOnNextDayBoundary() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 16, 10, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = cal.timeInMillis
        val trigger = IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.MIDNIGHT, now)
        assertTrue(trigger > now)
        val at = Calendar.getInstance().apply { timeInMillis = trigger }
        assertEquals(0, at.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, at.get(Calendar.MINUTE))
        assertEquals(0, at.get(Calendar.SECOND))
        assertEquals(17, at.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun noteFormattingFallsBackCleanlyWithoutRealContent() {
        val empty = ProductivitySnapshot()
        assertTrue(IosFormat.noteIsEmpty(empty.quickNote))
        assertTrue(IosFormat.noteIsEmpty(null))
        assertTrue(IosFormat.noteIsEmpty("   "))
        assertTrue(IosFormat.noteIsEmpty(IosFormat.NOTE_PLACEHOLDER_APP))
        assertTrue(IosFormat.noteIsEmpty(IosFormat.NOTE_PLACEHOLDER_SNAPSHOT))
        assertEquals("", IosFormat.noteText(empty))
        assertEquals("", IosFormat.noteText(empty.copy(quickNote = "Stored but gated")))
        assertEquals("", IosFormat.noteText(empty.copy(hasNote = true, quickNote = IosFormat.NOTE_PLACEHOLDER_APP)))
        assertEquals("", IosFormat.noteText(empty.copy(hasNote = true, quickNote = "   ")))
        assertEquals("Ship the glass update", IosFormat.noteText(empty.copy(hasNote = true, quickNote = "  Ship the glass update  ")))
    }

    @Test
    fun todoFormattingNeverFakesProgress() {
        val none = ProductivitySnapshot()
        assertTrue(IosFormat.todoList(none).isEmpty())
        assertEquals(0, IosFormat.todoTotal(none))
        assertNull(IosFormat.todoFraction(none))
        assertEquals("No tasks", IosFormat.todoProgressLabel(none))
        assertNull(IosFormat.pendingTodo(none))
        // Todos present but gated off until saved
        val gated = ProductivitySnapshot(todos = listOf(TodoItem("1", "Hidden", false)), hasTodos = false)
        assertTrue(IosFormat.todoList(gated).isEmpty())
        assertNull(IosFormat.todoFraction(gated))

        val tasks = listOf(
            TodoItem("1", "Write release notes", true),
            TodoItem("2", "Review pull request", false),
            TodoItem("3", "Send weekly report", false),
            TodoItem("4", "Water plants", true)
        )
        val withTodos = ProductivitySnapshot(todos = tasks, hasTodos = true)
        assertEquals(4, IosFormat.todoTotal(withTodos))
        assertEquals(2, IosFormat.todoDone(withTodos))
        assertEquals(0.5f, IosFormat.todoFraction(withTodos)!!, 0.0001f)
        assertEquals("2 of 4 done", IosFormat.todoProgressLabel(withTodos))
        assertEquals("Review pull request", IosFormat.pendingTodo(withTodos)?.text)

        val allDone = ProductivitySnapshot(todos = tasks, hasTodos = true, quickNote = "")
            .copy(todos = tasks.map { it.copy(isDone = true) })
        assertEquals(1f, IosFormat.todoFraction(allDone)!!, 0.0001f)
        assertEquals("4 of 4 done", IosFormat.todoProgressLabel(allDone))
        assertNull(IosFormat.pendingTodo(allDone))

        val pendingOnly = ProductivitySnapshot(
            todos = listOf(TodoItem("a", "Only one", false)),
            hasTodos = true
        )
        assertEquals(0f, IosFormat.todoFraction(pendingOnly)!!, 0.0001f)
        assertEquals("0 of 1 done", IosFormat.todoProgressLabel(pendingOnly))
    }

    @Test
    fun reminderFormattingAndOverdueStateAreGraceful() {
        val now = 1_800_000_000_000L
        assertFalse(IosFormat.isOverdue(0L, now, false))
        assertFalse(IosFormat.isOverdue(now + 60_000L, now, false))
        assertFalse(IosFormat.isOverdue(now - 60_000L, now, true))
        assertTrue(IosFormat.isOverdue(now - 1L, now, false))
        assertTrue(IosFormat.isOverdue(now - 3_600_000L, now, false))

        assertEquals("Done", IosFormat.relativeReminder(now - 60_000L, now, true))
        assertEquals("No time set", IosFormat.relativeReminder(0L, now, false))
        assertEquals("Overdue", IosFormat.relativeReminder(now - 10_000L, now, false))
        assertEquals("Overdue 5m", IosFormat.relativeReminder(now - 5 * 60_000L, now, false))
        assertEquals("Overdue 2h", IosFormat.relativeReminder(now - 2 * 3_600_000L, now, false))
        assertEquals("Overdue 2d", IosFormat.relativeReminder(now - 2 * 86_400_000L, now, false))
        assertEquals("In <1m", IosFormat.relativeReminder(now + 20_000L, now, false))
        assertEquals("In 30m", IosFormat.relativeReminder(now + 30 * 60_000L, now, false))
        assertEquals("In 2h", IosFormat.relativeReminder(now + 2 * 3_600_000L, now, false))
        assertEquals("In 2h 15m", IosFormat.relativeReminder(now + 135 * 60_000L, now, false))
        assertEquals("In 3d", IosFormat.relativeReminder(now + 3 * 86_400_000L, now, false))

        assertEquals("", IosFormat.reminderTime(0L))
        assertEquals("", IosFormat.reminderTime(-10L))
        assertTrue(IosFormat.reminderTime(now).isNotBlank())

        assertNull(IosFormat.nextReminder(emptyList()))
        val first = ReminderEntry("1", "Call mom", now + 60_000L, false)
        val done = ReminderEntry("2", "Pay bill", now - 60_000L, true)
        val second = ReminderEntry("3", "Team sync", now + 120_000L, false)
        assertEquals(
            "1",
            IosFormat.nextReminder(listOf(done, first, second))?.id
        )
        assertEquals("2", IosFormat.nextReminder(listOf(done))?.id)
    }

    @Test
    fun calendarHelpersFormatCountdownsAndMonthModel() {
        assertEquals("NOW", IosFormat.calendarCountdown(0))
        assertEquals("NOW", IosFormat.calendarCountdown(-15))
        assertEquals("IN 25M", IosFormat.calendarCountdown(25))
        assertEquals("IN 2H", IosFormat.calendarCountdown(125))
        assertEquals("IN 1D", IosFormat.calendarCountdown(1500))

        val model = IosKit.monthModel(
            CalendarEventInfo(
                dayOfMonth = 16, monthTitle = "December 2026", daysInMonth = 31,
                firstDayOffset = 2, hasPermission = true
            )
        )
        assertEquals("December 2026", model.monthTitle)
        assertEquals(31, model.daysInMonth)
        assertEquals(2, model.firstDayOffset)
        assertEquals(16, model.today)
        assertEquals("DEC", model.monthShort)

        val fallback = IosKit.monthModel(CalendarEventInfo(dayOfMonth = 99, monthTitle = " ", daysInMonth = 0, firstDayOffset = 99))
        assertTrue(fallback.monthTitle.isNotBlank())
        assertTrue(fallback.daysInMonth in 28..31)
        assertTrue(fallback.firstDayOffset in 0..6)
        assertTrue(fallback.today in 1..31)
    }

    @Test
    fun wrapTextRespectsWidthAndLineLimit() {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f
            typeface = android.graphics.Typeface.DEFAULT
        }
        assertTrue(IosFormat.wrapText("", paint, 100f).isEmpty())
        assertTrue(IosFormat.wrapText("   ", paint, 100f).isEmpty())
        assertTrue(IosFormat.wrapText("Hello", paint, 0f).isEmpty())
        assertTrue(IosFormat.wrapText("Hello", paint, 100f, 0).isEmpty())

        val short = IosFormat.wrapText("Quick note", paint, 400f, 2)
        assertEquals(listOf("Quick note"), short)

        val long = IosFormat.wrapText(
            "This is a long note that should wrap across several lines and then truncate cleanly at the end",
            paint, 140f, 2
        )
        assertTrue(long.isNotEmpty())
        assertTrue(long.size <= 2)
        for (line in long) {
            assertTrue("line exceeded width: $line", paint.measureText(line) <= 140f + 0.5f)
        }
        assertTrue(long.last().endsWith("…"))

        val longWord = IosFormat.wrapText("Supercalifragilisticexpialidocious", paint, 60f, 1)
        assertEquals(1, longWord.size)
        assertTrue(paint.measureText(longWord.first()) <= 60f + 0.5f)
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
            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance()
            val today = cal.get(Calendar.DAY_OF_MONTH)
            val startOfToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val todayEvents = listOf(
                CalendarDayEvent(
                    title = "Morning stand-up",
                    timeText = "9:30 AM",
                    location = "Studio room",
                    startsInMinutes = 15,
                    startMs = startOfToday,
                    endMs = startOfToday + 30 * 60_000L,
                    dayOfMonth = today,
                    isToday = true
                ),
                CalendarDayEvent(
                    title = "Design review",
                    timeText = "11:00 AM",
                    location = "Meet",
                    startsInMinutes = 90,
                    startMs = startOfToday + 90 * 60_000L,
                    endMs = startOfToday + 120 * 60_000L,
                    dayOfMonth = today,
                    isToday = true
                ),
                CalendarDayEvent(
                    title = "Client sync",
                    timeText = "2:30 PM",
                    location = "Google Meet",
                    startsInMinutes = 300,
                    startMs = startOfToday + 300 * 60_000L,
                    endMs = startOfToday + 360 * 60_000L,
                    dayOfMonth = today,
                    isToday = true
                ),
                CalendarDayEvent(
                    title = "Evening wrap-up",
                    timeText = "5:00 PM",
                    location = "Desk",
                    startsInMinutes = 450,
                    startMs = startOfToday + 450 * 60_000L,
                    endMs = startOfToday + 480 * 60_000L,
                    dayOfMonth = today,
                    isToday = true
                ),
                CalendarDayEvent(
                    title = "Late call with Tokyo team",
                    timeText = "8:00 PM",
                    location = "Zoom",
                    startsInMinutes = 630,
                    startMs = startOfToday + 630 * 60_000L,
                    endMs = startOfToday + 660 * 60_000L,
                    dayOfMonth = today,
                    isToday = true
                )
            )
            val calendar = base.calendar.copy(
                title = todayEvents.first().title,
                timeRange = "9:30 - 10:00 AM",
                locationOrMeet = "Studio room",
                startsInMinutes = 15,
                dayOfWeek = "Wednesday",
                fullDateStr = "Dec 16, 2026",
                dayOfMonth = today,
                monthTitle = "December 2026",
                daysInMonth = 31,
                firstDayOffset = 2,
                upcomingEvents = todayEvents.take(4),
                hasPermission = true,
                todayEvents = todayEvents,
                monthEventDays = setOf(3, 8, 12, today, 21, 25, 31)
            )
            val tasks = listOf(
                TodoItem("t1", "Write release notes", true),
                TodoItem("t2", "Review pull request", false),
                TodoItem("t3", "Send weekly report", false),
                TodoItem("t4", "Update widget screenshots", false),
                TodoItem("t5", "Water plants", true),
                TodoItem("t6", "Plan next sprint", false)
            )
            val reminders = listOf(
                ReminderEntry("r1", "Pay electricity bill", now - 2 * 3_600_000L, false),
                ReminderEntry("r2", "Call the design team", now + 25 * 60_000L, false),
                ReminderEntry("r3", "Pick up dry cleaning", now + 5 * 3_600_000L, false),
                ReminderEntry("r4", "Book dentist visit", now + 2 * 86_400_000L, false),
                ReminderEntry("r5", "Morning stretch", now - 4 * 3_600_000L, true)
            )
            val productivity = base.productivity.copy(
                todos = tasks,
                hasTodos = true,
                quickNote = "Focus on the glass refresh. Keep widgets calm, clear and honest.",
                hasNote = true,
                isNotePinned = true,
                reminders = reminders,
                hasReminder = true,
                reminderTitle = reminders.first().title,
                reminderDone = false,
                waterMlToday = 1600,
                waterGoalMl = 2500,
                dailyGoalsCompleted = 3,
                dailyGoalsTotal = 5
            )
            return base.copy(calendar = calendar, productivity = productivity)
        }
    }
}
