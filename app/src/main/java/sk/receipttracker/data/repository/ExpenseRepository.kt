package sk.receipttracker.data.repository

import kotlinx.coroutines.flow.Flow
import sk.receipttracker.data.local.ExpenseDao
import sk.receipttracker.data.model.Expense

class ExpenseRepository(private val expenseDao: ExpenseDao) {

    val allExpenses: Flow<List<Expense>> = expenseDao.getAllExpenses()
    val expensesWithLocation: Flow<List<Expense>> = expenseDao.getExpensesWithLocation()

    fun getExpensesByUser(userId: String): Flow<List<Expense>> {
        return expenseDao.getExpensesByUser(userId)
    }

    fun getExpensesWithLocationByUser(userId: String): Flow<List<Expense>> {
        return expenseDao.getExpensesWithLocationByUser(userId)
    }

    fun searchExpenses(
        query: String?,
        category: String?,
        fromMillis: Long?,
        toMillis: Long?,
        userId: String = ""
    ): Flow<List<Expense>> {
        return expenseDao.searchExpenses(query, category, fromMillis, toMillis, userId)
    }

    suspend fun getStoreExpenseCount(storeName: String, userId: String = ""): Int {
        return expenseDao.getStoreExpenseCount(storeName, userId)
    }

    suspend fun getStoreTotalSpent(storeName: String, userId: String = ""): Double {
        return expenseDao.getStoreTotalSpent(storeName, userId)
    }

    fun getExpensesByStore(storeName: String, userId: String = ""): Flow<List<Expense>> {
        return expenseDao.getExpensesByStore(storeName, userId)
    }

    fun getExpenseById(id: Long): Flow<Expense?> {
        return expenseDao.getExpenseById(id)
    }

    suspend fun insertExpense(expense: Expense): Long {
        return expenseDao.insertExpense(expense)
    }

    suspend fun updateExpense(expense: Expense) {
        expenseDao.updateExpense(expense)
    }

    suspend fun deleteExpense(expense: Expense) {
        expenseDao.deleteExpense(expense)
    }
}
