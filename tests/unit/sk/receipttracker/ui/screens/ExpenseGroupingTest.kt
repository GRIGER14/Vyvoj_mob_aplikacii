package sk.receipttracker.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import sk.receipttracker.data.model.Expense
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ExpenseGroupingTest {

    // Verifies: AC-1.1.1 (see project.md)
    @Test
    fun groupExpensesByDay_returnsEmptyListForEmptyInput() {
        assertTrue(groupExpensesByDay(emptyList()).isEmpty())
    }

    // Verifies: AC-1.1.1 (see project.md)
    @Test
    fun groupExpensesByDay_labelsTodayYesterdayAndOlderDatesInDescendingOrder() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 14, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayMillis = cal.timeInMillis

        val yesterdayMillis = (cal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 11)
        }.timeInMillis

        val olderMillis = (cal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -4)
            set(Calendar.HOUR_OF_DAY, 9)
        }.timeInMillis

        val eToday1 = Expense(id = 1, title = "Lidl", amount = 10.50, category = "Jedlo", date = todayMillis)
        val eToday2 = Expense(id = 2, title = "Káva", amount = 3.50, category = "Jedlo", date = todayMillis - 3600_000)
        val eYesterday = Expense(id = 3, title = "Shell", amount = 40.00, category = "Doprava", date = yesterdayMillis)
        val eOlder = Expense(id = 4, title = "Alza", amount = 99.00, category = "Nákupy", date = olderMillis)

        val groups = groupExpensesByDay(
            expenses = listOf(eOlder, eToday2, eYesterday, eToday1),
            nowMillis = todayMillis
        )

        assertEquals(3, groups.size)

        assertEquals("Dnes", groups[0].dateLabel)
        assertEquals(14.00, groups[0].dayTotal, 0.001)
        assertEquals(listOf(eToday1, eToday2), groups[0].expenses)

        assertEquals("Včera", groups[1].dateLabel)
        assertEquals(40.00, groups[1].dayTotal, 0.001)

        val expectedOlderLabel = SimpleDateFormat("d. MMMM yyyy", Locale("sk", "SK")).format(Date(olderMillis))
        assertEquals(expectedOlderLabel, groups[2].dateLabel)
        assertEquals(99.00, groups[2].dayTotal, 0.001)
    }
}
