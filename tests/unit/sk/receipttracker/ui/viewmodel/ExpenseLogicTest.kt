package sk.receipttracker.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import sk.receipttracker.data.model.Expense
import java.util.Calendar
import java.util.TimeZone

class ExpenseLogicTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long {
        return Calendar.getInstance(utc).apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // Verifies: AC-1.2.1, AC-1.2.2 (see project.md)
    @Test
    fun filterExpenses_defaultsToCurrentMonthWhenNoExplicitDateFilterIsSet() {
        val now = millis(2026, Calendar.DECEMBER, 14)
        val inCurrentMonth = Expense(id = 1, title = "Lidl", amount = 10.0, category = "Jedlo", date = millis(2026, Calendar.DECEMBER, 1, 0, 1))
        val inPrevMonth = Expense(id = 2, title = "Billa", amount = 20.0, category = "Jedlo", date = millis(2026, Calendar.NOVEMBER, 30, 23, 59))

        val monthlyOnly = ExpenseLogic.filterExpenses(
            expenses = listOf(inCurrentMonth, inPrevMonth),
            category = null,
            query = "",
            dateRange = null,
            selectedDateMillis = null,
            isCurrentMonthOnly = true,
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(listOf(inCurrentMonth), monthlyOnly)

        val allTime = ExpenseLogic.filterExpenses(
            expenses = listOf(inCurrentMonth, inPrevMonth),
            category = null,
            query = "",
            dateRange = null,
            selectedDateMillis = null,
            isCurrentMonthOnly = false,
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(2, allTime.size)
    }

    // Verifies: AC-1.1.3, AC-1.1.4 (see project.md)
    @Test
    fun filterExpenses_matchesQueryInTitleOrNoteAndCategoryCaseInsensitively() {
        val now = millis(2026, Calendar.DECEMBER, 14)
        val e1 = Expense(id = 1, title = "Lidl Bratislava", amount = 12.0, category = "Jedlo", note = "mlieko", date = now)
        val e2 = Expense(id = 2, title = "Shell", amount = 50.0, category = "Doprava", note = "diaľničná známka", date = now)
        val e3 = Expense(id = 3, title = "Alza", amount = 100.0, category = "Nákupy", note = "slúchadlá", date = now)

        val byNote = ExpenseLogic.filterExpenses(
            expenses = listOf(e1, e2, e3),
            category = null,
            query = "  ZNÁMKA ",
            dateRange = null,
            selectedDateMillis = null,
            isCurrentMonthOnly = false,
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(listOf(e2), byNote)

        val byCategoryAndTitle = ExpenseLogic.filterExpenses(
            expenses = listOf(e1, e2, e3),
            category = "jedlo",
            query = "bratislava",
            dateRange = null,
            selectedDateMillis = null,
            isCurrentMonthOnly = false,
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(listOf(e1), byCategoryAndTitle)
    }

    // Verifies: AC-1.2.3, AC-5.1.3, AC-5.2.1, AC-5.2.2 (see project.md)
    @Test
    fun filterExpenses_singleDayAndDateRangeOverrideCurrentMonthRestriction() {
        val now = millis(2026, Calendar.DECEMBER, 14)
        val nov10Morning = Expense(id = 1, title = "Kaufland", amount = 30.0, category = "Jedlo", date = millis(2026, Calendar.NOVEMBER, 10, 8, 15))
        val nov10Night = Expense(id = 2, title = "Lekáreň", amount = 15.0, category = "Zdravie", date = millis(2026, Calendar.NOVEMBER, 10, 23, 45))
        val nov12 = Expense(id = 3, title = "OMV", amount = 45.0, category = "Doprava", date = millis(2026, Calendar.NOVEMBER, 12, 14, 0))

        val singleDayMatches = ExpenseLogic.filterExpenses(
            expenses = listOf(nov10Morning, nov10Night, nov12),
            category = null,
            query = "",
            dateRange = null,
            selectedDateMillis = millis(2026, Calendar.NOVEMBER, 10, 12, 0),
            isCurrentMonthOnly = true,
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(listOf(nov10Morning, nov10Night), singleDayMatches)

        val range = ExpenseLogic.dayRangeBounds(
            fromMillis = millis(2026, Calendar.NOVEMBER, 10, 18, 0),
            toMillis = millis(2026, Calendar.NOVEMBER, 12, 9, 0),
            timeZone = utc
        )
        val rangeMatches = ExpenseLogic.filterExpenses(
            expenses = listOf(nov10Morning, nov10Night, nov12),
            category = null,
            query = "",
            dateRange = range,
            selectedDateMillis = null,
            isCurrentMonthOnly = true,
            nowMillis = now,
            timeZone = utc
        )
        assertEquals(3, rangeMatches.size)
    }

    // Verifies: AC-1.1.4 (see project.md)
    @Test
    fun buildAllCategories_appendsCustomCategoriesAndKeepsIneLast() {
        val expenses = listOf(
            Expense(title = "Starbucks", amount = 4.5, category = " Káva "),
            Expense(title = "Decathlon", amount = 39.0, category = "Šport"),
            Expense(title = "Blank", amount = 1.0, category = "   "),
            Expense(title = "Misc", amount = 2.0, category = "Iné"),
            Expense(title = "Dup", amount = 3.0, category = "Káva")
        )

        val categories = ExpenseLogic.buildAllCategories(expenses)
        assertEquals("Iné", categories.last())
        assertTrue(categories.contains("Káva"))
        assertTrue(categories.contains("Šport"))
        assertEquals(1, categories.count { it == "Káva" })
        assertEquals(1, categories.count { it == "Iné" })
    }

    // Verifies: AC-4.1.1, AC-4.1.2, AC-4.1.3, AC-4.2.1, AC-4.2.3 (see project.md)
    @Test
    fun filterAnalyticsAndComputeStats_calculatesCorrectPeriodTotalsPercentagesAndOrder() {
        val now = millis(2026, Calendar.DECEMBER, 14)
        val dec1 = Expense(id = 1, title = "Lidl", amount = 60.0, category = "Jedlo", date = millis(2026, Calendar.DECEMBER, 2))
        val dec2 = Expense(id = 2, title = "Billa", amount = 15.0, category = "Jedlo", date = millis(2026, Calendar.DECEMBER, 5))
        val dec3 = Expense(id = 3, title = "Shell", amount = 25.0, category = "Doprava", date = millis(2026, Calendar.DECEMBER, 8))
        val febLeap = Expense(id = 4, title = "Ski", amount = 80.0, category = "Zábava", date = millis(2024, Calendar.FEBRUARY, 29, 16, 0))
        val all = listOf(dec1, dec2, dec3, febLeap)

        val thisMonth = ExpenseLogic.filterAnalyticsExpenses(all, AnalyticsPeriod.THIS_MONTH, 2026, Calendar.DECEMBER, now, utc)
        assertEquals(3, thisMonth.size)

        val stats = ExpenseLogic.computeCategoryStats(thisMonth)
        assertEquals(2, stats.size)
        assertEquals("Jedlo", stats[0].category)
        assertEquals(75.0, stats[0].total, 0.001)
        assertEquals(75.0f, stats[0].percentage, 0.01f)
        assertEquals(2, stats[0].count)
        assertEquals("Doprava", stats[1].category)
        assertEquals(25.0f, stats[1].percentage, 0.01f)

        val leapFeb = ExpenseLogic.filterAnalyticsExpenses(all, AnalyticsPeriod.SPECIFIC_MONTH, 2024, Calendar.FEBRUARY, now, utc)
        assertEquals(listOf(febLeap), leapFeb)

        val emptyStats = ExpenseLogic.computeCategoryStats(emptyList())
        assertTrue(emptyStats.isEmpty())
    }

    // Verifies: AC-3.2.2 (see project.md)
    @Test
    fun computeStoreInsights_groupsByTrimmedStoreNameAndSortsByTotalDescending() {
        val expenses = listOf(
            Expense(id = 1, title = " Lidl ", amount = 25.0, category = "Jedlo", date = 2000L, latitude = 48.15, longitude = 17.11),
            Expense(id = 2, title = "Lidl", amount = 15.0, category = "Nákupy", date = 1000L, latitude = 48.14, longitude = 17.10),
            Expense(id = 3, title = "Alza", amount = 120.0, category = "Nákupy", date = 3000L, latitude = 48.16, longitude = 17.12),
            Expense(id = 4, title = "NoCoords", amount = 500.0, category = "Iné", date = 4000L, latitude = null, longitude = null)
        )

        val insights = ExpenseLogic.computeStoreInsights(expenses)
        assertEquals(2, insights.size)
        assertEquals("Alza", insights[0].storeName)
        assertEquals(120.0, insights[0].totalAmount, 0.001)
        assertEquals(1, insights[0].count)

        assertEquals("Lidl", insights[1].storeName)
        assertEquals(40.0, insights[1].totalAmount, 0.001)
        assertEquals(2, insights[1].count)
        assertEquals("Jedlo", insights[1].latestCategory)
        assertEquals(2000L, insights[1].latestDate)
    }

    // Verifies: AC-1.3.1 (see project.md)
    @Test
    fun validateExpenseInput_rejectsBlankTitleAndNonPositiveAmounts() {
        assertEquals(ExpenseValidationResult.EmptyTitle, ExpenseLogic.validateExpenseInput("   ", "10.00"))
        assertEquals(ExpenseValidationResult.InvalidAmount, ExpenseLogic.validateExpenseInput("Lidl", ""))
        assertEquals(ExpenseValidationResult.InvalidAmount, ExpenseLogic.validateExpenseInput("Lidl", "0"))
        assertEquals(ExpenseValidationResult.InvalidAmount, ExpenseLogic.validateExpenseInput("Lidl", "-4.50"))
        assertEquals(ExpenseValidationResult.InvalidAmount, ExpenseLogic.validateExpenseInput("Lidl", "abc"))

        val valid = ExpenseLogic.validateExpenseInput("  Billa  ", "14.95")
        assertEquals(ExpenseValidationResult.Valid("Billa", 14.95), valid)
    }
}
