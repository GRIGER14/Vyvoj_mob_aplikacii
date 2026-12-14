package sk.receipttracker.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import sk.receipttracker.data.model.Expense
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

class CalendarGridTest {

    // Verifies: AC-5.1.1, AC-5.1.2 (see project.md)
    @Test
    fun generateCalendarDays_startsMondayFirstIncludesLeadingDaysAndAggregatesExpenses() {
        // December 2026 starts on Tuesday -> leading Monday is Nov 30
        val monthCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dec14Cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 14, 10, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dec14Expenses = listOf(
            Expense(id = 1, title = "Lidl", amount = 12.0, category = "Jedlo", date = dec14Cal.timeInMillis),
            Expense(id = 2, title = "Billa", amount = 8.5, category = "Jedlo", date = dec14Cal.timeInMillis + 1000)
        )
        val key = SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(Date(dec14Cal.timeInMillis))

        val days = generateCalendarDays(
            monthCalendar = monthCal,
            expensesByDay = mapOf(key to dec14Expenses),
            todayMillis = dec14Cal.timeInMillis
        )

        // First cell should be November 30 (Monday)
        assertEquals(30, days.first().dayNumber)
        assertFalse(days.first().isCurrentMonth)

        // Second cell should be December 1
        assertEquals(1, days[1].dayNumber)
        assertTrue(days[1].isCurrentMonth)

        // Dec 14 should be marked today with 2 expenses summing 20.5
        val todayCell = days.first { it.isCurrentMonth && it.dayNumber == 14 }
        assertTrue(todayCell.isToday)
        assertEquals(2, todayCell.expenseCount)
        assertEquals(20.5, todayCell.totalAmount, 0.001)

        // Grid ends cleanly on Sunday (multiple of 7 cells)
        assertEquals(0, days.size % 7)
    }
}
