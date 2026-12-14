package sk.receipttracker.ui.viewmodel

import sk.receipttracker.data.model.Expense
import sk.receipttracker.data.model.StoreInsight
import java.util.Calendar
import java.util.TimeZone

internal sealed class ExpenseValidationResult {
    data class Valid(val trimmedTitle: String, val amount: Double) : ExpenseValidationResult()
    data object EmptyTitle : ExpenseValidationResult()
    data object InvalidAmount : ExpenseValidationResult()
}

/**
 * Pure domain logic for filtering, categorizing, validating, and aggregating expenses.
 */
internal object ExpenseLogic {

    fun monthBounds(
        year: Int,
        month: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<Long, Long> {
        val calStart = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val calEnd = (calStart.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return Pair(calStart.timeInMillis, calEnd.timeInMillis)
    }

    fun dayRangeBounds(
        fromMillis: Long,
        toMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<Long, Long> {
        val startOfDay = Calendar.getInstance(timeZone).apply {
            timeInMillis = fromMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val endOfDay = Calendar.getInstance(timeZone).apply {
            timeInMillis = toMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        return Pair(startOfDay, endOfDay)
    }

    fun isSameCalendarDay(
        millis1: Long,
        millis2: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val cal1 = Calendar.getInstance(timeZone).apply { timeInMillis = millis1 }
        val cal2 = Calendar.getInstance(timeZone).apply { timeInMillis = millis2 }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    fun buildAllCategories(expenses: List<Expense>): List<String> {
        val baseWithoutIne = Expense.DEFAULT_CATEGORIES.filter { !it.equals("Iné", ignoreCase = true) }
        val customCats = expenses.map { it.category.trim() }
            .filter { it.isNotBlank() && !it.equals("Iné", ignoreCase = true) }
            .distinct()
        val allOtherCats = (baseWithoutIne + customCats).distinct()
        return allOtherCats + "Iné"
    }

    fun computeStoreInsights(expensesWithLocation: List<Expense>): List<StoreInsight> {
        return expensesWithLocation
            .groupBy { it.title.trim() }
            .mapNotNull { (storeName, storeExpenses) ->
                val firstValidLocation = storeExpenses.firstOrNull {
                    it.latitude != null && it.longitude != null
                } ?: return@mapNotNull null

                val totalAmount = storeExpenses.sumOf { it.amount }
                val latestExpense = storeExpenses.maxByOrNull { it.date } ?: firstValidLocation
                StoreInsight(
                    storeName = storeName,
                    totalAmount = totalAmount,
                    count = storeExpenses.size,
                    latitude = firstValidLocation.latitude!!,
                    longitude = firstValidLocation.longitude!!,
                    latestCategory = latestExpense.category,
                    latestDate = latestExpense.date
                )
            }
            .sortedByDescending { it.totalAmount }
    }

    fun filterExpenses(
        expenses: List<Expense>,
        category: String?,
        query: String,
        dateRange: Pair<Long, Long>?,
        selectedDateMillis: Long?,
        isCurrentMonthOnly: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<Expense> {
        val trimmedQuery = query.trim()
        val currentMonthRange = if (isCurrentMonthOnly && dateRange == null && selectedDateMillis == null) {
            val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
            monthBounds(nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH), timeZone)
        } else {
            null
        }

        return expenses.filter { expense ->
            val matchesQuery = trimmedQuery.isBlank() ||
                expense.title.contains(trimmedQuery, ignoreCase = true) ||
                expense.note.contains(trimmedQuery, ignoreCase = true)

            val matchesCategory = category == null ||
                expense.category.equals(category, ignoreCase = true)

            val matchesRange = dateRange == null ||
                expense.date in dateRange.first..dateRange.second

            val matchesSingleDate = selectedDateMillis == null ||
                isSameCalendarDay(expense.date, selectedDateMillis, timeZone)

            val matchesCurrentMonth = currentMonthRange == null ||
                expense.date in currentMonthRange.first..currentMonthRange.second

            matchesQuery && matchesCategory && matchesRange && matchesSingleDate && matchesCurrentMonth
        }
    }

    fun filterAnalyticsExpenses(
        expenses: List<Expense>,
        period: AnalyticsPeriod,
        selectedYear: Int,
        selectedMonth: Int,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<Expense> {
        return when (period) {
            AnalyticsPeriod.ALL_TIME -> expenses
            AnalyticsPeriod.THIS_MONTH -> {
                val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
                val startOfMonth = monthBounds(
                    nowCal.get(Calendar.YEAR),
                    nowCal.get(Calendar.MONTH),
                    timeZone
                ).first
                expenses.filter { it.date >= startOfMonth }
            }
            AnalyticsPeriod.SPECIFIC_MONTH -> {
                val bounds = monthBounds(selectedYear, selectedMonth, timeZone)
                expenses.filter { it.date in bounds.first..bounds.second }
            }
        }
    }

    fun computeCategoryStats(expenses: List<Expense>): List<CategoryStat> {
        val total = expenses.sumOf { it.amount }
        if (total == 0.0) return emptyList()

        return expenses.groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryStat(
                    category = cat,
                    total = sum,
                    percentage = ((sum / total) * 100).toFloat(),
                    count = list.size
                )
            }
            .sortedByDescending { it.total }
    }

    fun validateExpenseInput(title: String, amountText: String): ExpenseValidationResult {
        if (title.isBlank()) return ExpenseValidationResult.EmptyTitle
        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0.0) return ExpenseValidationResult.InvalidAmount
        return ExpenseValidationResult.Valid(trimmedTitle = title.trim(), amount = amount)
    }
}
