package sk.receipttracker.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ExpenseTest {

    @Test
    fun formattedAmount_formatsWithTwoDecimalsAndEuroSymbol() {
        val expense = Expense(title = "Lidl", amount = 12.5, category = "Jedlo")
        assertEquals("12.50 €", expense.formattedAmount())

        val zeroExpense = Expense(title = "Test", amount = 0.0, category = "Iné")
        assertEquals("0.00 €", zeroExpense.formattedAmount())

        val roundedExpense = Expense(title = "Tesco", amount = 99.999, category = "Nákupy")
        assertEquals("100.00 €", roundedExpense.formattedAmount())
    }

    @Test
    fun formattedDate_matchesExpectedDayMonthYearHourMinutePattern() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 15, 9, 5, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val expense = Expense(
            title = "Billa",
            amount = 8.40,
            category = "Jedlo",
            date = cal.timeInMillis
        )
        val expected = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
            .format(cal.time)
        assertEquals(expected, expense.formattedDate())
    }

    @Test
    fun defaultCategories_containsExpectedDefaultsWithIneLast() {
        assertEquals(7, Expense.DEFAULT_CATEGORIES.size)
        assertEquals("Iné", Expense.DEFAULT_CATEGORIES.last())
        assertTrue(Expense.DEFAULT_CATEGORIES.containsAll(listOf("Jedlo", "Doprava", "Bývanie", "Zábava", "Zdravie", "Nákupy", "Iné")))
    }

    @Test
    fun defaultsAndModels_initializeOptionalFieldsProperly() {
        val expense = Expense(title = "Káva", amount = 2.80, category = "Jedlo")
        assertEquals(0L, expense.id)
        assertNull(expense.photoPath)
        assertNull(expense.latitude)
        assertNull(expense.longitude)
        assertEquals("", expense.note)
        assertEquals("", expense.userId)

        val account = UserAccount(id = "u1", displayName = "Ján", email = "jan@example.com")
        assertNull(account.photoUrl)
    }
}
