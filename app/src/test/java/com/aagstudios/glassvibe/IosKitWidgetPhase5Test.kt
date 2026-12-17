package com.aagstudios.glassvibe

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.aagstudios.glassvibe.model.BirthdayTarget
import com.aagstudios.glassvibe.model.ExpenseEntry
import com.aagstudios.glassvibe.model.FinanceSnapshot
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.screens.evaluateExpression
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.IosWidgetUpdateScheduler
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import com.aagstudios.glassvibe.widgets.shared.ios.IosFinanceWidgets
import com.aagstudios.glassvibe.widgets.shared.ios.IosHealthWidgets
import com.aagstudios.glassvibe.widgets.shared.ios.IosKit
import com.aagstudios.glassvibe.widgets.shared.ios.IosUtilityWidgets
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetDrawer
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
 * Phase 5 proof for the finance, health and utility widgets:
 * routing and catalog coverage, every-size rendering in light and dark themes with
 * missing, rich and edge data, credit band, refresh cadence, trigger boundaries and fallbacks.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class IosKitWidgetPhase5Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("glassvibe_user_data", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("glassvibe_game_progress", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private val expectedFinance = listOf(
        "fin_budget_ring", "fin_spend_bar", "fin_savings_target", "fin_quick_add"
    )
    private val expectedHealth = listOf("health_water_ring", "health_activity_summary")
    private val expectedUtility = listOf(
        "util_calculator", "util_qr_scanner", "util_torch", "util_birthday_countdown"
    )
    private val phase5 = expectedFinance + expectedHealth + expectedUtility

    @Test
    fun routingCoversEveryPhase5WidgetAndForcesFullCanvas() {
        assertEquals(expectedFinance.toSet(), IosWidgetRouting.FINANCE_IDS)
        assertEquals(expectedHealth.toSet(), IosWidgetRouting.HEALTH_IDS)
        assertEquals(expectedUtility.toSet(), IosWidgetRouting.UTILITY_IDS)
        assertEquals(100, IosWidgetRouting.ALL_IDS.size)
        assertTrue(IosWidgetRouting.ALL_IDS.containsAll(phase5))

        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        for (id in phase5) {
            val widget = widgetById[id]
            assertTrue("$id missing from catalog", widget != null)
            assertEquals("$id category", WidgetCategory.LIFESTYLE, widget!!.category)
            assertTrue("$id must be a kit widget", IosWidgetRouting.isKitWidget(id))
            assertTrue("$id must force full canvas", IosWidgetRouting.forceFullCanvas(id))
        }
        for (id in expectedFinance) {
            assertTrue("$id must be finance", IosWidgetRouting.isFinance(id))
            assertFalse(IosWidgetRouting.isHealth(id))
            assertFalse(IosWidgetRouting.isUtility(id))
        }
        for (id in expectedHealth) {
            assertTrue("$id must be health", IosWidgetRouting.isHealth(id))
            assertFalse(IosWidgetRouting.isFinance(id))
            assertFalse(IosWidgetRouting.isUtility(id))
        }
        for (id in expectedUtility) {
            assertTrue("$id must be utility", IosWidgetRouting.isUtility(id))
            assertFalse(IosWidgetRouting.isFinance(id))
            assertFalse(IosWidgetRouting.isHealth(id))
        }
        assertFalse(IosWidgetRouting.isKitWidget("fin_missing"))
        assertFalse(IosWidgetRouting.isFinance("clock_glass"))
        assertFalse(IosWidgetRouting.isHealth("prod_steps"))
        assertFalse(IosWidgetRouting.isUtility("clock_world"))

        assertEquals(WidgetSizeType.SMALL_2x2, widgetById.getValue("fin_budget_ring").sizeType)
        assertEquals(WidgetSizeType.WIDE_4x1, widgetById.getValue("fin_spend_bar").sizeType)
        assertEquals(WidgetSizeType.MEDIUM_4x2, widgetById.getValue("fin_savings_target").sizeType)
        assertEquals(WidgetSizeType.SMALL_2x2, widgetById.getValue("fin_quick_add").sizeType)
        assertEquals(WidgetSizeType.SMALL_2x2, widgetById.getValue("health_water_ring").sizeType)
        assertEquals(WidgetSizeType.MEDIUM_4x2, widgetById.getValue("health_activity_summary").sizeType)
        assertEquals(WidgetSizeType.SMALL_2x2, widgetById.getValue("util_calculator").sizeType)
        assertEquals(WidgetSizeType.SMALL_2x2, widgetById.getValue("util_qr_scanner").sizeType)
        assertEquals(WidgetSizeType.SMALL_2x2, widgetById.getValue("util_torch").sizeType)
        assertEquals(WidgetSizeType.SMALL_2x2, widgetById.getValue("util_birthday_countdown").sizeType)
    }

    @Test
    fun overlayControlsOnlyOnWidgetsWithRealButtons() {
        val expected = setOf("health_water_ring")
        for (id in phase5) {
            assertEquals("$id overlay", id in expected, IosWidgetDrawer.hasOverlayControls(id))
        }
        for (id in listOf("fin_budget_ring", "fin_spend_bar", "fin_quick_add", "util_torch", "clock_glass")) {
            assertFalse("$id must not have overlay buttons", IosWidgetDrawer.hasOverlayControls(id))
        }
    }

    @Test
    fun everyPhase5WidgetRendersAtDeclaredSizeInLightAndDarkWithAndWithoutData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val empty = RealSystemDataState()
        val rich = RichData.build()
        for (id in phase5) {
            val widget = requireNotNull(widgetById[id]) { "Catalog missing $id" }
            val (w, h) = renderSize(widget.sizeType)
            for (dark in listOf(false, true)) {
                val customization = WidgetCustomization(isDarkGlass = dark)
                assertTrue(
                    "$id no pixels with empty data (dark=$dark)",
                    bitmapHasVisiblePixels(render(widget, w, h, customization, empty))
                )
                assertTrue(
                    "$id no pixels with rich data (dark=$dark)",
                    bitmapHasVisiblePixels(render(widget, w, h, customization, rich))
                )
            }
        }
    }

    @Test
    fun everyPhase5WidgetNeverCrashesAtAllSizesWithAnyData() {
        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val edge = RealSystemDataState(
            finance = FinanceSnapshot(
                monthlyBudget = -100.0,
                expenses = listOf(
                    ExpenseEntry(id = "e1", title = "   ", amount = -50.0, category = "", timestampMs = 0L),
                    ExpenseEntry(id = "e2", title = "Zero", amount = 0.0, category = "Misc", timestampMs = Long.MIN_VALUE)
                ),
                savingsTarget = 0.0,
                savingsCurrent = -20.0,
                currencySymbol = ""
            ),
            productivity = ProductivitySnapshot(
                waterMlToday = -300,
                waterGoalMl = 0,
                stepCountToday = 0,
                hasActivityPermission = false
            ),
            birthday = BirthdayTarget(title = "", dayOfMonth = 31, month = 2, year = 0),
            torchOn = true,
            torchSupported = false
        )
        val longEdge = RealSystemDataState(
            finance = FinanceSnapshot(
                monthlyBudget = Double.MAX_VALUE,
                expenses = listOf(
                    ExpenseEntry(
                        id = "huge",
                        title = "An extremely long expense title that keeps going far beyond any widget width available on any home screen",
                        amount = 1e12,
                        category = "Long"
                    ),
                    ExpenseEntry(id = "nan", title = "NaN", amount = Double.NaN, category = "Odd", timestampMs = System.currentTimeMillis())
                ),
                savingsTarget = 1e12,
                savingsCurrent = 9.99e11,
                currencySymbol = "US$"
            ),
            productivity = ProductivitySnapshot(
                waterMlToday = Int.MAX_VALUE,
                waterGoalMl = 1,
                stepCountToday = Int.MAX_VALUE,
                hasActivityPermission = true
            ),
            birthday = BirthdayTarget(
                title = "An extremely long birthday title that should be truncated and never crash the renderer",
                dayOfMonth = 31,
                month = 12,
                year = 1990
            ),
            torchOn = true,
            torchSupported = true
        )
        val datasets = listOf(RealSystemDataState(), RichData.build(), edge, longEdge)
        for (id in phase5) {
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
    fun creditMatchesStudioTextAndEveryPhase5RenderCarriesCreditBandPixels() {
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

        val widgetById = WidgetCatalogRepository.allWidgets.associateBy { it.id }
        val rich = RichData.build()
        for (id in phase5) {
            val widget = requireNotNull(widgetById[id])
            val (rw, rh) = renderSize(widget.sizeType)
            val rendered = render(widget, rw, rh, WidgetCustomization(isDarkGlass = true), rich)
            var band = 0
            for (y in rh - 26 until rh) {
                for (x in 0 until rw) {
                    if (Color.alpha(rendered.getPixel(x, y)) > 0) band++
                }
            }
            assertTrue("$id missing credit band pixels", band > 20)
        }
    }

    @Test
    fun cadencePolicyMatchesPhase5Plan() {
        for (id in phase5) {
            val expected = if (id == "util_birthday_countdown") {
                IosWidgetUpdateScheduler.Cadence.MIDNIGHT
            } else {
                IosWidgetUpdateScheduler.Cadence.QUARTER_HOUR
            }
            assertEquals("$id base cadence", expected, IosWidgetUpdateScheduler.cadenceFor(id))
            assertEquals("$id idle cadence", expected, IosWidgetUpdateScheduler.cadenceFor(context, id))
        }
        assertNull(IosWidgetUpdateScheduler.cadenceFor("unknown_widget"))
    }

    @Test
    fun triggerBoundariesStayInsideCadenceBounds() {
        val now = 1_800_000_123_000L
        val quarter = IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.QUARTER_HOUR, now)
        assertTrue(quarter > now)
        assertTrue(quarter - now <= 15L * 60_000L + 2_000L)
        val qAt = Calendar.getInstance().apply { timeInMillis = quarter - 1_500L }
        assertEquals(0, qAt.get(Calendar.MINUTE) % 15)
        assertEquals(0, qAt.get(Calendar.SECOND))
        assertEquals(0, qAt.get(Calendar.MILLISECOND))
        // Exactly on a quarter boundary still moves to the next quarter.
        val exactQuarter = 1_800_000_000_000L
        val nextQuarter = IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.QUARTER_HOUR, exactQuarter)
        assertEquals(exactQuarter + 15L * 60_000L + 1_500L, nextQuarter)

        val midnight = IosWidgetUpdateScheduler.nextTriggerAt(IosWidgetUpdateScheduler.Cadence.MIDNIGHT, now)
        assertTrue(midnight > now)
        assertTrue(midnight - now <= 24L * 60L * 60_000L)
        val mAt = Calendar.getInstance().apply { timeInMillis = midnight }
        assertEquals(0, mAt.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, mAt.get(Calendar.MINUTE))
        assertEquals(0, mAt.get(Calendar.SECOND))
        assertEquals(0, mAt.get(Calendar.MILLISECOND))
        assertEquals(1, mAt.get(Calendar.DAY_OF_YEAR) - Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.DAY_OF_YEAR))
    }

    @Test
    fun financeHelpersNeverFakeAmountsAndExplainEmptyStates() {
        val empty = FinanceSnapshot()
        assertEquals("--", IosFinanceWidgets.budgetCenterLabel(empty))
        assertEquals(IosFinanceWidgets.BUDGET_EMPTY_HINT, IosFinanceWidgets.budgetHint(empty))
        assertEquals("--", IosFinanceWidgets.savingsCenterLabel(empty))
        assertEquals(IosFinanceWidgets.SAVINGS_EMPTY_HINT, IosFinanceWidgets.savingsHint(empty))
        assertEquals(IosFinanceWidgets.SPEND_EMPTY_HINT, IosFinanceWidgets.spendHint(empty))
        assertEquals("$0.00", IosFinanceWidgets.money("$", 0.0))
        assertEquals("$12.50", IosFinanceWidgets.money("$", 12.5))
        assertEquals("$0.00", IosFinanceWidgets.money("", Double.NaN))
        assertEquals("$0.00", IosFinanceWidgets.money("$", -40.0))
        assertEquals("€1,234.00", IosFinanceWidgets.money("€", 1234.0))

        val now = System.currentTimeMillis()
        val budgetNoSpend = FinanceSnapshot(
            monthlyBudget = 1000.0,
            expenses = listOf(ExpenseEntry(id = "old", title = "Old", amount = 200.0, timestampMs = 0L))
        )
        assertEquals(0f, budgetNoSpend.spentThisMonth.toFloat(), 0.001f)
        assertEquals("No spend yet this month", IosFinanceWidgets.budgetHint(budgetNoSpend))

        val funded = FinanceSnapshot(
            monthlyBudget = 1000.0,
            expenses = listOf(ExpenseEntry(id = "a", title = "Coffee", amount = 250.0, timestampMs = now)),
            savingsTarget = 500.0,
            savingsCurrent = 125.0
        )
        assertTrue(funded.hasSpend)
        assertEquals("25%", IosFinanceWidgets.budgetCenterLabel(funded))
        assertEquals("$750.00 left", IosFinanceWidgets.budgetHint(funded))
        assertEquals("of $1,000.00", IosFinanceWidgets.spendHint(funded))
        assertEquals("25%", IosFinanceWidgets.savingsCenterLabel(funded))
        assertEquals("$125.00 / $500.00", IosFinanceWidgets.savingsHint(funded))

        val spendOnly = FinanceSnapshot(
            expenses = listOf(ExpenseEntry(id = "b", title = "Bus", amount = 3.0, timestampMs = now))
        )
        assertEquals(IosFinanceWidgets.SPEND_NO_BUDGET_HINT, IosFinanceWidgets.spendHint(spendOnly))
        assertEquals("--", IosFinanceWidgets.budgetCenterLabel(spendOnly))
    }

    @Test
    fun healthHelpersCountGlassesAndReportMissingActivity() {
        assertEquals(0, IosHealthWidgets.glassCount(-500))
        assertEquals(0, IosHealthWidgets.glassCount(249))
        assertEquals(1, IosHealthWidgets.glassCount(250))
        assertEquals(1, IosHealthWidgets.glassCount(499))
        assertEquals(5, IosHealthWidgets.glassCount(1250))
        assertEquals("0 glasses", IosHealthWidgets.glassesLabel(0))
        assertEquals("1 glass", IosHealthWidgets.glassesLabel(250))
        assertEquals("5 glasses", IosHealthWidgets.glassesLabel(1250))

        assertEquals(IosHealthWidgets.WATER_EMPTY_HINT, IosHealthWidgets.waterHint(ProductivitySnapshot(waterMlToday = 0)))
        assertEquals("1250 / 2500 ml", IosHealthWidgets.waterHint(ProductivitySnapshot(waterMlToday = 1250, waterGoalMl = 2500)))
        assertEquals("100 / 1 ml", IosHealthWidgets.waterHint(ProductivitySnapshot(waterMlToday = 100, waterGoalMl = 0)))
        assertEquals("100 / 2500 ml", IosHealthWidgets.waterHint(ProductivitySnapshot(waterMlToday = 100, waterGoalMl = 2500)))

        val noSteps = ProductivitySnapshot(stepCountToday = null, hasActivityPermission = false)
        assertEquals("No steps yet today", IosHealthWidgets.activityHint(noSteps))
        val steps = ProductivitySnapshot(stepCountToday = 6543)
        assertEquals("of 8,000 steps", IosHealthWidgets.activityHint(steps))
        assertEquals("6,543", com.aagstudios.glassvibe.widgets.shared.ios.IosFormat.stepsLabel(steps))
        assertEquals(0.8178f, com.aagstudios.glassvibe.widgets.shared.ios.IosFormat.stepsFraction(steps)!!, 0.001f)
    }

    @Test
    fun utilityHelpersNeverClaimTorchOrDatesThatAreNotThere() {
        assertEquals(IosUtilityWidgets.TORCH_OFF_LABEL, IosUtilityWidgets.torchLabel(true, false))
        assertEquals(IosUtilityWidgets.TORCH_ON_LABEL, IosUtilityWidgets.torchLabel(true, true))
        assertEquals(IosUtilityWidgets.TORCH_UNAVAILABLE_LABEL, IosUtilityWidgets.torchLabel(false, true))
        assertEquals(IosUtilityWidgets.TORCH_HINT, IosUtilityWidgets.torchHint(true))
        assertEquals(IosUtilityWidgets.TORCH_UNAVAILABLE_HINT, IosUtilityWidgets.torchHint(false))

        val unset = BirthdayTarget()
        assertEquals("--", IosUtilityWidgets.birthdayValueLabel(unset, 1_800_000_000_000L))
        assertEquals(IosUtilityWidgets.BIRTHDAY_EMPTY_HINT, IosUtilityWidgets.birthdayHint(unset, 1_800_000_000_000L))
        val invalid = BirthdayTarget(title = "Bad", dayOfMonth = 31, month = 2)
        assertEquals("--", IosUtilityWidgets.birthdayValueLabel(invalid, 1_800_000_000_000L))
        assertEquals(IosUtilityWidgets.BIRTHDAY_EMPTY_HINT, IosUtilityWidgets.birthdayHint(invalid, 1_800_000_000_000L))

        // Fixed local time: 15 June 2027 10:00. A date on 20 June is 5 days away.
        val nowCal = Calendar.getInstance().apply {
            set(2027, Calendar.JUNE, 15, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = nowCal.timeInMillis
        val upcoming = BirthdayTarget(title = "  Mia  ", dayOfMonth = 20, month = 6)
        assertEquals("5", IosUtilityWidgets.birthdayValueLabel(upcoming, now))
        assertTrue(IosUtilityWidgets.birthdayHint(upcoming, now).startsWith("Mia"))
        val today = BirthdayTarget(title = "Sam", dayOfMonth = 15, month = 6)
        assertEquals("Today", IosUtilityWidgets.birthdayValueLabel(today, now))
        assertEquals("Sam is today", IosUtilityWidgets.birthdayHint(today, now))
        val passed = BirthdayTarget(title = "Past", dayOfMonth = 14, month = 6)
        assertNotNull(passed.daysRemaining(now))
        assertTrue((passed.daysRemaining(now) ?: 0) > 300)
        assertEquals("--", IosUtilityWidgets.birthdayValueLabel(passed.copy(month = 13), now))
    }

    @Test
    fun calculatorEvaluatesRealArithmeticAndRejectsBrokenInput() {
        assertEquals(14.0, evaluateExpression("2+3*4")!!, 0.0001)
        assertEquals(2.5, evaluateExpression("10÷4")!!, 0.0001)
        assertEquals(20.0, evaluateExpression("(2+3)×4")!!, 0.0001)
        assertEquals(-2.0, evaluateExpression("-3+1")!!, 0.0001)
        assertEquals(7.0, evaluateExpression(" 7 ")!!, 0.0001)
        assertNull(evaluateExpression(""))
        assertNull(evaluateExpression("2+"))
        assertNull(evaluateExpression("abc"))
        assertNull(evaluateExpression("1/0"))
        assertNull(evaluateExpression("(2+3"))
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
        widget: WidgetItem,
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
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 8) {
                    nonEmpty++
                    if (nonEmpty > 40) return true
                }
            }
        }
        return false
    }

    private object RichData {
        fun build(): RealSystemDataState {
            val now = System.currentTimeMillis()
            return RealSystemDataState(
                finance = FinanceSnapshot(
                    monthlyBudget = 1200.0,
                    expenses = listOf(
                        ExpenseEntry(id = "e1", title = "Groceries", amount = 180.5, category = "Food", timestampMs = now),
                        ExpenseEntry(id = "e2", title = "Coffee", amount = 12.0, category = "Food", timestampMs = now)
                    ),
                    savingsTarget = 2000.0,
                    savingsCurrent = 650.0,
                    currencySymbol = "$"
                ),
                productivity = ProductivitySnapshot(
                    waterMlToday = 1250,
                    waterGoalMl = 2500,
                    stepCountToday = 6543,
                    hasActivityPermission = true
                ),
                birthday = BirthdayTarget(title = "Mia", dayOfMonth = 31, month = 12, year = 1990),
                torchOn = true,
                torchSupported = true
            )
        }
    }
}
