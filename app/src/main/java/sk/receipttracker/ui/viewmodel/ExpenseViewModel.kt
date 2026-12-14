package sk.receipttracker.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sk.receipttracker.data.local.AppDatabase
import sk.receipttracker.data.model.Expense
import sk.receipttracker.data.model.UserAccount
import sk.receipttracker.data.repository.ExpenseRepository
import sk.receipttracker.util.ExportHelper
import sk.receipttracker.util.FileHelper
import sk.receipttracker.util.GoogleAuthHelper
import sk.receipttracker.util.LocationHelper
import sk.receipttracker.util.OcrHelper
import sk.receipttracker.util.OcrResult
import java.util.Calendar

enum class AnalyticsPeriod(val title: String) {
    ALL_TIME("Všetko"),
    THIS_MONTH("Tento mesiac"),
    SPECIFIC_MONTH("Vybrať mesiac")
}

data class CategoryStat(
    val category: String,
    val total: Double,
    val percentage: Float,
    val count: Int
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ExpenseRepository

    private val _currentUser = MutableStateFlow<UserAccount?>(null)
    val currentUser: StateFlow<UserAccount?> = _currentUser.asStateFlow()

    val allExpenses: StateFlow<List<Expense>>
    val expensesWithLocation: StateFlow<List<Expense>>

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    // Full-text search query (matches title or note)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Date range filter: Pair<startMillis, endMillis>?
    private val _dateRange = MutableStateFlow<Pair<Long, Long>?>(null)
    val dateRange: StateFlow<Pair<Long, Long>?> = _dateRange.asStateFlow()

    // Filter by specific day (epoch millis of start of the day in local timezone, or null for all days)
    private val _selectedDateMillis = MutableStateFlow<Long?>(null)
    val selectedDateMillis: StateFlow<Long?> = _selectedDateMillis.asStateFlow()

    // Mode for main screen: true = current month only (default), false = all time
    private val _isCurrentMonthOnly = MutableStateFlow(true)
    val isCurrentMonthOnly: StateFlow<Boolean> = _isCurrentMonthOnly.asStateFlow()

    // Analytics month: (year, month 0-based). Default to current year & month
    private val _analyticsMonth = MutableStateFlow<Pair<Int, Int>>(
        Pair(
            Calendar.getInstance().get(Calendar.YEAR),
            Calendar.getInstance().get(Calendar.MONTH)
        )
    )
    val analyticsMonth: StateFlow<Pair<Int, Int>> = _analyticsMonth.asStateFlow()

    private val _analyticsPeriod = MutableStateFlow(AnalyticsPeriod.ALL_TIME)
    val analyticsPeriod: StateFlow<AnalyticsPeriod> = _analyticsPeriod.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ExpenseRepository(database.expenseDao())

        // Load logged in Google user if existing safely
        val savedUser = try {
            GoogleAuthHelper.getLastSignedInUser(application) ?: loadSavedUserFromPrefs(application)
        } catch (e: Exception) {
            loadSavedUserFromPrefs(application)
        }
        _currentUser.value = savedUser

        allExpenses = _currentUser.flatMapLatest { user ->
            repository.getExpensesByUser(user?.id ?: "")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        expensesWithLocation = _currentUser.flatMapLatest { user ->
            repository.getExpensesWithLocationByUser(user?.id ?: "")
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun onGoogleSignInSuccess(account: UserAccount) {
        _currentUser.value = account
        saveUserToPrefs(getApplication(), account)
    }

    fun signOut(context: Context) {
        GoogleAuthHelper.signOut(context) {
            _currentUser.value = null
            clearSavedUserFromPrefs(context)
        }
    }

    private fun saveUserToPrefs(context: Context, account: UserAccount) {
        val prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("user_id", account.id)
            .putString("user_name", account.displayName)
            .putString("user_email", account.email)
            .putString("user_photo", account.photoUrl)
            .apply()
    }

    private fun loadSavedUserFromPrefs(context: Context): UserAccount? {
        val prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        val id = prefs.getString("user_id", null) ?: return null
        val name = prefs.getString("user_name", "Používateľ") ?: "Používateľ"
        val email = prefs.getString("user_email", "") ?: ""
        val photo = prefs.getString("user_photo", null)
        return UserAccount(id = id, displayName = name, email = email, photoUrl = photo)
    }

    private fun clearSavedUserFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }

    // Store Insights: Groups expenses with location by store name/title
    val storeInsights: StateFlow<List<sk.receipttracker.data.model.StoreInsight>> = expensesWithLocation.combine(expensesWithLocation) { list, _ ->
        ExpenseLogic.computeStoreInsights(list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Dynamic list of all categories (Default categories + any custom categories, with "Iné" always kept at the end)
    val allCategories: StateFlow<List<String>> = allExpenses.combine(allExpenses) { list, _ ->
        ExpenseLogic.buildAllCategories(list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Expense.DEFAULT_CATEGORIES
    )

    val filteredExpenses: StateFlow<List<Expense>> = combine(
        allExpenses,
        _selectedCategory,
        _searchQuery,
        _dateRange,
        _selectedDateMillis,
        _isCurrentMonthOnly
    ) { args: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val expenses = args[0] as List<Expense>
        val category = args[1] as String?
        val query = args[2] as String
        @Suppress("UNCHECKED_CAST")
        val range = args[3] as Pair<Long, Long>?
        val singleDateMillis = args[4] as Long?
        val currentMonthOnly = args[5] as Boolean

        ExpenseLogic.filterExpenses(
            expenses = expenses,
            category = category,
            query = query,
            dateRange = range,
            selectedDateMillis = singleDateMillis,
            isCurrentMonthOnly = currentMonthOnly
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val totalSpent: StateFlow<Double> = filteredExpenses.combine(filteredExpenses) { list, _ ->
        list.sumOf { it.amount }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0.0
    )

    val periodExpenseCount: StateFlow<Int> = combine(
        allExpenses,
        _analyticsPeriod,
        _analyticsMonth
    ) { expenses, period, (year, month) ->
        ExpenseLogic.filterAnalyticsExpenses(expenses, period, year, month).size
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val categoryStats: StateFlow<List<CategoryStat>> = combine(
        allExpenses,
        _analyticsPeriod,
        _analyticsMonth
    ) { expenses, period, (year, month) ->
        val filtered = ExpenseLogic.filterAnalyticsExpenses(expenses, period, year, month)
        ExpenseLogic.computeCategoryStats(filtered)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val periodTotalSpent: StateFlow<Double> = categoryStats.combine(categoryStats) { stats, _ ->
        stats.sumOf { it.total }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0.0
    )

    fun setAnalyticsPeriod(period: AnalyticsPeriod) {
        _analyticsPeriod.value = period
    }

    fun setAnalyticsMonth(year: Int, month: Int) {
        _analyticsMonth.value = Pair(year, month)
        _analyticsPeriod.value = AnalyticsPeriod.SPECIFIC_MONTH
    }

    fun toggleCurrentMonthOnly() {
        _isCurrentMonthOnly.value = !_isCurrentMonthOnly.value
    }

    fun setCurrentMonthOnly(currentMonthOnly: Boolean) {
        _isCurrentMonthOnly.value = currentMonthOnly
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setDateRange(fromMillis: Long?, toMillis: Long?) {
        if (fromMillis != null && toMillis != null) {
            _dateRange.value = ExpenseLogic.dayRangeBounds(fromMillis, toMillis)
            _selectedDateMillis.value = null
        } else {
            _dateRange.value = null
        }
    }

    fun clearDateRange() {
        _dateRange.value = null
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun selectDate(dateMillis: Long?) {
        _selectedDateMillis.value = dateMillis
        if (dateMillis != null) {
            _dateRange.value = null
        }
    }

    fun saveExpense(
        title: String,
        amount: Double,
        category: String,
        photoPath: String?,
        latitude: Double?,
        longitude: Double?,
        note: String = "",
        date: Long = System.currentTimeMillis(),
        existingId: Long = 0L,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val currentUserId = _currentUser.value?.id ?: ""
            val expense = Expense(
                id = existingId,
                title = title,
                amount = amount,
                category = category,
                date = date,
                photoPath = photoPath,
                latitude = latitude,
                longitude = longitude,
                note = note,
                userId = currentUserId
            )

            if (existingId == 0L) {
                repository.insertExpense(expense)
            } else {
                repository.updateExpense(expense)
            }
            onSuccess()
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            FileHelper.deleteImageFile(expense.photoPath)
            repository.deleteExpense(expense)
        }
    }

    fun getExpense(id: Long) = repository.getExpenseById(id)

    suspend fun getStoreStats(storeName: String): Pair<Double, Int> {
        val currentUserId = _currentUser.value?.id ?: ""
        val total = repository.getStoreTotalSpent(storeName, currentUserId)
        val count = repository.getStoreExpenseCount(storeName, currentUserId)
        return Pair(total, count)
    }

    fun getExpensesByStore(storeName: String) = repository.getExpensesByStore(storeName, _currentUser.value?.id ?: "")

    fun fetchCurrentLocation(context: Context, onResult: (latitude: Double?, longitude: Double?) -> Unit) {
        viewModelScope.launch {
            val location = LocationHelper.getCurrentLocation(context)
            onResult(location?.latitude, location?.longitude)
        }
    }

    fun processReceiptOcr(
        context: Context,
        photoPath: String,
        onResult: (OcrResult) -> Unit,
        onError: (Exception) -> Unit = {}
    ) {
        OcrHelper.processReceipt(context, photoPath, onResult, onError)
    }

    suspend fun exportToCsv(context: Context): Uri = withContext(Dispatchers.IO) {
        ExportHelper.exportToCsv(context, allExpenses.value)
    }

    suspend fun exportToPdf(context: Context): Uri = withContext(Dispatchers.IO) {
        ExportHelper.exportToPdf(context, allExpenses.value)
    }
}
