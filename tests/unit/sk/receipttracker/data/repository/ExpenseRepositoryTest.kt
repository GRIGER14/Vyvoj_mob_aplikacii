package sk.receipttracker.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import sk.receipttracker.data.local.ExpenseDao
import sk.receipttracker.data.model.Expense

private class FakeExpenseDao : ExpenseDao {
    private val items = MutableStateFlow<List<Expense>>(emptyList())
    private var nextId = 1L

    override fun getAllExpenses(): Flow<List<Expense>> =
        items.map { list -> list.sortedByDescending { it.date } }

    override fun getExpensesByUser(userId: String): Flow<List<Expense>> =
        items.map { list -> list.filter { it.userId == userId }.sortedByDescending { it.date } }

    override fun getExpenseById(id: Long): Flow<Expense?> =
        items.map { list -> list.find { it.id == id } }

    override fun getExpensesWithLocation(): Flow<List<Expense>> =
        items.map { list ->
            list.filter { it.latitude != null && it.longitude != null }
                .sortedByDescending { it.date }
        }

    override fun getExpensesWithLocationByUser(userId: String): Flow<List<Expense>> =
        items.map { list ->
            list.filter { it.userId == userId && it.latitude != null && it.longitude != null }
                .sortedByDescending { it.date }
        }

    override fun searchExpenses(
        query: String?,
        category: String?,
        fromMillis: Long?,
        toMillis: Long?,
        userId: String
    ): Flow<List<Expense>> = items.map { list ->
        list.filter { e ->
            (userId == "" || e.userId == userId) &&
                (query.isNullOrEmpty() || e.title.contains(query, ignoreCase = true) || e.note.contains(query, ignoreCase = true)) &&
                (category == null || e.category == category) &&
                (fromMillis == null || e.date >= fromMillis) &&
                (toMillis == null || e.date <= toMillis)
        }.sortedByDescending { it.date }
    }

    override suspend fun getStoreExpenseCount(storeName: String, userId: String): Int =
        items.value.count { it.title == storeName && (userId == "" || it.userId == userId) }

    override suspend fun getStoreTotalSpent(storeName: String, userId: String): Double =
        items.value.filter { it.title == storeName && (userId == "" || it.userId == userId) }
            .sumOf { it.amount }

    override fun getExpensesByStore(storeName: String, userId: String): Flow<List<Expense>> =
        items.map { list ->
            list.filter { it.title == storeName && (userId == "" || it.userId == userId) }
                .sortedByDescending { it.date }
        }

    override suspend fun insertExpense(expense: Expense): Long {
        val assigned = if (expense.id == 0L) expense.copy(id = nextId++) else expense
        items.value = items.value.filterNot { it.id == assigned.id } + assigned
        return assigned.id
    }

    override suspend fun updateExpense(expense: Expense) {
        items.value = items.value.map { if (it.id == expense.id) expense else it }
    }

    override suspend fun deleteExpense(expense: Expense) {
        items.value = items.value.filterNot { it.id == expense.id }
    }

    override suspend fun deleteById(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }
}

class ExpenseRepositoryTest {

    private lateinit var repository: ExpenseRepository

    @Before
    fun setUp() {
        repository = ExpenseRepository(FakeExpenseDao())
    }

    // Verifies: AC-1.1.5, AC-1.3.3 (see project.md)
    @Test
    fun insertUpdateDeleteAndGetById_performFullCrudLifecycle() = runTest {
        val insertedId = repository.insertExpense(
            Expense(title = "Billa", amount = 15.20, category = "Jedlo", date = 1000L, userId = "u1")
        )
        assertEquals(1L, insertedId)

        val fetched = repository.getExpenseById(insertedId).first()
        assertEquals("Billa", fetched?.title)

        repository.updateExpense(fetched!!.copy(amount = 19.99, note = "Opravené"))
        val updated = repository.getExpenseById(insertedId).first()
        assertEquals(19.99, updated?.amount ?: 0.0, 0.001)
        assertEquals("Opravené", updated?.note)

        repository.deleteExpense(updated!!)
        assertNull(repository.getExpenseById(insertedId).first())
    }

    // Verifies: AC-7.2.1, AC-7.2.2 (see project.md)
    @Test
    fun getExpensesByUser_isolatesGuestAndGoogleAccounts() = runTest {
        repository.insertExpense(Expense(title = "Guest Item", amount = 5.0, category = "Jedlo", date = 100L, userId = ""))
        repository.insertExpense(Expense(title = "User A Item", amount = 12.0, category = "Doprava", date = 200L, userId = "google_a"))
        repository.insertExpense(Expense(title = "User B Item", amount = 25.0, category = "Nákupy", date = 300L, userId = "google_b"))

        val guestItems = repository.getExpensesByUser("").first()
        assertEquals(1, guestItems.size)
        assertEquals("Guest Item", guestItems.first().title)

        val userAItems = repository.getExpensesByUser("google_a").first()
        assertEquals(1, userAItems.size)
        assertEquals("User A Item", userAItems.first().title)
    }

    // Verifies: AC-7.2.2, AC-3.2.2 (see project.md)
    @Test
    fun getExpensesWithLocationByUser_returnsOnlyGeolocatedRecordsForUser() = runTest {
        repository.insertExpense(Expense(title = "Lidl", amount = 10.0, category = "Jedlo", date = 100L, latitude = 48.1, longitude = 17.1, userId = "u1"))
        repository.insertExpense(Expense(title = "NoGPS", amount = 10.0, category = "Jedlo", date = 200L, latitude = null, longitude = null, userId = "u1"))
        repository.insertExpense(Expense(title = "OtherUser", amount = 20.0, category = "Jedlo", date = 300L, latitude = 48.2, longitude = 17.2, userId = "u2"))

        val located = repository.getExpensesWithLocationByUser("u1").first()
        assertEquals(1, located.size)
        assertEquals("Lidl", located.first().title)
    }

    // Verifies: AC-1.1.3, AC-3.2.3 (see project.md)
    @Test
    fun storeStatsAndSearch_aggregateAccuratelyForUser() = runTest {
        repository.insertExpense(Expense(title = "Tesco", amount = 10.5, category = "Jedlo", note = "pečivo", date = 100L, userId = "u1"))
        repository.insertExpense(Expense(title = "Tesco", amount = 20.0, category = "Nákupy", note = "drogéria", date = 200L, userId = "u1"))
        repository.insertExpense(Expense(title = "Tesco", amount = 99.0, category = "Jedlo", note = "other", date = 300L, userId = "u2"))

        assertEquals(2, repository.getStoreExpenseCount("Tesco", "u1"))
        assertEquals(30.5, repository.getStoreTotalSpent("Tesco", "u1"), 0.001)
        assertEquals(2, repository.getExpensesByStore("Tesco", "u1").first().size)

        val searchResult = repository.searchExpenses("pečivo", "Jedlo", 50L, 150L, "u1").first()
        assertEquals(1, searchResult.size)
        assertEquals(10.5, searchResult.first().amount, 0.001)
    }
}
