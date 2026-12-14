package sk.receipttracker.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.android.gms.auth.api.signin.GoogleSignIn
import kotlinx.coroutines.launch
import sk.receipttracker.data.model.Expense
import sk.receipttracker.ui.components.ExpenseCalendarDialog
import sk.receipttracker.ui.components.GoogleAccountPickerDialog
import sk.receipttracker.ui.theme.CategoryStyle
import sk.receipttracker.ui.theme.EmeraldGradientEnd
import sk.receipttracker.ui.theme.EmeraldGradientStart
import sk.receipttracker.ui.viewmodel.ExpenseViewModel
import sk.receipttracker.util.ExportHelper
import sk.receipttracker.util.GoogleAuthHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseListScreen(
    viewModel: ExpenseViewModel,
    onAddExpenseClick: () -> Unit,
    onEditExpenseClick: (Long) -> Unit,
    onExpenseClick: (Long) -> Unit,
    onOpenMapClick: () -> Unit = {},
    onOpenAnalyticsClick: () -> Unit = {},
    onOpenAuthScreen: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val currentUser by viewModel.currentUser.collectAsState()
    val expenses by viewModel.filteredExpenses.collectAsState()
    val allExpenses by viewModel.allExpenses.collectAsState()
    val allCategories by viewModel.allCategories.collectAsState()
    val totalSpent by viewModel.totalSpent.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedDateMillis by viewModel.selectedDateMillis.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val dateRange by viewModel.dateRange.collectAsState()
    val isCurrentMonthOnly by viewModel.isCurrentMonthOnly.collectAsState()

    var isSearchActive by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var showAccountPickerDialog by remember { mutableStateOf(false) }
    var expenseToDelete by remember { mutableStateOf<Expense?>(null) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        val (account, _) = GoogleAuthHelper.handleSignInResult(task)
        if (account != null) {
            viewModel.onGoogleSignInSuccess(account)
            Toast.makeText(context, "Vítajte, ${account.displayName}!", Toast.LENGTH_SHORT).show()
        } else {
            showAccountPickerDialog = true
        }
    }

    if (showAccountPickerDialog) {
        GoogleAccountPickerDialog(
            onAccountSelected = { account ->
                viewModel.onGoogleSignInSuccess(account)
                Toast.makeText(context, "Vítajte, ${account.displayName}!", Toast.LENGTH_SHORT).show()
                showAccountPickerDialog = false
            },
            onDismissRequest = { showAccountPickerDialog = false }
        )
    }

    // Account modal dialog
    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!currentUser?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = currentUser?.photoUrl,
                            contentDescription = "Profilová fotka",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = currentUser?.displayName ?: "Lokálny režim",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentUser?.email ?: "Údaje sú uložené v zariadení",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Text(
                    text = if (currentUser == null) {
                        "Prihláste sa cez Google pre oddelený účet, vlastné výdavky a osobnú štatistiku."
                    } else {
                        "Ste prihlásený pod svojím Google účtom. Všetky vaše bločky sú priradené k tomuto profilu."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                if (currentUser == null) {
                    Button(
                        onClick = {
                            showAccountDialog = false
                            try {
                                val intent = GoogleAuthHelper.getGoogleSignInIntent(context)
                                googleSignInLauncher.launch(intent)
                            } catch (e: Exception) {
                                showAccountPickerDialog = true
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Prihlásiť sa cez Google")
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            showAccountDialog = false
                            viewModel.signOut(context)
                            onOpenAuthScreen()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Odhlásiť sa")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Zavrieť")
                }
            }
        )
    }

    // Delete confirmation dialog
    expenseToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Vymazať výdavok", fontWeight = FontWeight.Bold) },
            text = {
                Text("Naozaj chcete odstrániť záznam \"${target.title}\" (${target.formattedAmount()})?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteExpense(target)
                        expenseToDelete = null
                    }
                ) {
                    Text("Vymazať", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { expenseToDelete = null }) {
                    Text("Zrušiť")
                }
            }
        )
    }

    // Export dialog
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Export výdavkov", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Vyberte formát pre export vašich záznamov:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                showExportDialog = false
                                if (allExpenses.isEmpty()) {
                                    Toast.makeText(context, "Nemáte žiadne výdavky na export", Toast.LENGTH_SHORT).show()
                                    return@clickable
                                }
                                isExporting = true
                                coroutineScope.launch {
                                    try {
                                        val uri = viewModel.exportToPdf(context)
                                        isExporting = false
                                        ExportHelper.shareFile(context, uri, "application/pdf", "Výkaz výdavkov (PDF)")
                                    } catch (e: Exception) {
                                        isExporting = false
                                        Toast.makeText(context, "Chyba pri generovaní PDF", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("PDF Výkaz s bločkami", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Prehľadná tabuľka a galéria fotiek",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                showExportDialog = false
                                if (allExpenses.isEmpty()) {
                                    Toast.makeText(context, "Nemáte žiadne výdavky na export", Toast.LENGTH_SHORT).show()
                                    return@clickable
                                }
                                isExporting = true
                                coroutineScope.launch {
                                    try {
                                        val uri = viewModel.exportToCsv(context)
                                        isExporting = false
                                        ExportHelper.shareFile(context, uri, "text/csv", "Zoznam výdavkov (CSV)")
                                    } catch (e: Exception) {
                                        isExporting = false
                                        Toast.makeText(context, "Chyba pri generovaní CSV", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("CSV pre Excel / Tabuľky", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Štruktúrované dáta s kategóriami a GPS",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Zrušiť")
                }
            }
        )
    }

    if (isExporting) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    Text("Pripravujem export súboru...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        )
    }

    // Group expenses by day label for clean chronological reading
    val groupedExpenses = remember(expenses) {
        groupExpensesByDay(expenses)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchActive) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp)
                        ) {
                            TextField(
                                value = searchQuery,
                                onValueChange = { viewModel.setSearchQuery(it) },
                                placeholder = {
                                    Text(
                                        "Hľadať obchod alebo poznámku...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "Vymazať vyhľadávanie")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Column {
                            Text(
                                text = "Moje výdavky",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = currentUser?.displayName ?: "Lokálny režim",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (isSearchActive) {
                        IconButton(
                            onClick = {
                                isSearchActive = false
                                viewModel.setSearchQuery("")
                            }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Zavrieť vyhľadávanie")
                        }
                    }
                },
                actions = {
                    if (!isSearchActive) {
                        IconButton(onClick = { isSearchActive = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Hľadať výdavky",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(onClick = { showExportDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.IosShare,
                                contentDescription = "Exportovať výdavky",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(onClick = { showAccountDialog = true }) {
                            if (!currentUser?.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentUser?.photoUrl,
                                    contentDescription = "Účet",
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (currentUser != null) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (currentUser != null) {
                                        Text(
                                            text = currentUser!!.displayName.firstOrNull()?.uppercase() ?: "U",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountCircle,
                                            contentDescription = "Účet",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddExpenseClick,
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Pridať výdavok")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Hero Spending Summary Card
            item(key = "summary_card") {
                HeroSpendingCard(
                    totalSpent = totalSpent,
                    expenseCount = expenses.size,
                    isCurrentMonthOnly = isCurrentMonthOnly,
                    dateRange = dateRange,
                    selectedDateMillis = selectedDateMillis,
                    onTogglePeriod = { viewModel.setCurrentMonthOnly(!isCurrentMonthOnly) },
                    onOpenDayPicker = { showDatePicker = true },
                    onOpenRangePicker = { showDateRangePicker = true },
                    onClearDay = { viewModel.selectDate(null) },
                    onClearRange = { viewModel.clearDateRange() },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // 2. Single-purpose Category Filter Row
            item(key = "category_filters") {
                CategoryFilterRow(
                    categories = allCategories,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { viewModel.selectCategory(it) }
                )
            }

            // 3. Empty State or Date-grouped Expense Items
            if (expenses.isEmpty()) {
                item(key = "empty_state") {
                    EmptyExpensesCard(
                        hasActiveFilters = searchQuery.isNotBlank() ||
                            selectedCategory != null ||
                            dateRange != null ||
                            selectedDateMillis != null,
                        searchQuery = searchQuery,
                        onAddClick = onAddExpenseClick,
                        onClearFilters = {
                            viewModel.setSearchQuery("")
                            viewModel.selectCategory(null)
                            viewModel.clearDateRange()
                            viewModel.selectDate(null)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            } else {
                groupedExpenses.forEach { group ->
                    item(key = "header_${group.dateLabel}") {
                        DateGroupHeader(
                            label = group.dateLabel,
                            dayTotal = group.dayTotal,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 2.dp)
                        )
                    }

                    items(group.expenses, key = { it.id }) { expense ->
                        ExpenseListItem(
                            expense = expense,
                            onClick = { onExpenseClick(expense.id) },
                            onEdit = { onEditExpenseClick(expense.id) },
                            onDelete = { expenseToDelete = expense },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        ExpenseCalendarDialog(
            initialDateMillis = selectedDateMillis,
            expenses = allExpenses,
            onDateSelected = { millis ->
                viewModel.selectDate(millis)
                showDatePicker = false
            },
            onClearDate = {
                viewModel.selectDate(null)
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false }
        )
    }

    if (showDateRangePicker) {
        val datePickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val start = datePickerState.selectedStartDateMillis
                        val end = datePickerState.selectedEndDateMillis
                        if (start != null && end != null) {
                            viewModel.setDateRange(start, end)
                        }
                        showDateRangePicker = false
                    }
                ) {
                    Text("Použiť")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.clearDateRange()
                        showDateRangePicker = false
                    }
                ) {
                    Text("Zrušiť filter")
                }
            }
        ) {
            DateRangePicker(
                state = datePickerState,
                title = { Text("Vyberte rozsah dátumov", modifier = Modifier.padding(16.dp)) },
                headline = { Text("Od – Do", modifier = Modifier.padding(horizontal = 16.dp)) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HeroSpendingCard(
    totalSpent: Double,
    expenseCount: Int,
    isCurrentMonthOnly: Boolean,
    dateRange: Pair<Long, Long>?,
    selectedDateMillis: Long?,
    onTogglePeriod: () -> Unit,
    onOpenDayPicker: () -> Unit,
    onOpenRangePicker: () -> Unit,
    onClearDay: () -> Unit,
    onClearRange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentMonthLabel = remember {
        val sdf = SimpleDateFormat("LLLL yyyy", Locale("sk", "SK"))
        val name = sdf.format(Date())
        name.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }

    val summaryTitle = when {
        dateRange != null -> "Výdavky za obdobie"
        selectedDateMillis != null -> "Výdavky za vybraný deň"
        isCurrentMonthOnly -> currentMonthLabel
        else -> "Všetky zaznamenané výdavky"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(EmeraldGradientStart, EmeraldGradientEnd)
                )
            )
    ) {
        // Subtle decorative circles
        Box(
            modifier = Modifier
                .size(140.dp)
                .align(Alignment.TopEnd)
                .offset(x = 36.dp, y = (-40).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
        Box(
            modifier = Modifier
                .size(90.dp)
                .align(Alignment.BottomEnd)
                .offset(x = (-12).dp, y = 32.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Top row: Period title + Period switcher pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summaryTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )

                if (dateRange == null && selectedDateMillis == null) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onTogglePeriod() },
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = if (isCurrentMonthOnly) "Tento mesiac ▾" else "Všetko ▾",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main total + count pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "%.2f €", totalSpent),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = (-0.5).sp
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$expenseCount ${if (expenseCount == 1) "bloček" else if (expenseCount in 2..4) "bločky" else "bločkov"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Date filter quick pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }

                if (selectedDateMillis != null) {
                    ActiveHeroFilterChip(
                        icon = Icons.Rounded.CalendarMonth,
                        text = dateFmt.format(Date(selectedDateMillis)),
                        onClick = onOpenDayPicker,
                        onClear = onClearDay
                    )
                } else {
                    HeroActionPill(
                        icon = Icons.Rounded.CalendarMonth,
                        text = "Kalendár",
                        onClick = onOpenDayPicker
                    )
                }

                if (dateRange != null) {
                    ActiveHeroFilterChip(
                        icon = Icons.Rounded.DateRange,
                        text = "${dateFmt.format(Date(dateRange.first))} – ${dateFmt.format(Date(dateRange.second))}",
                        onClick = onOpenRangePicker,
                        onClear = onClearRange
                    )
                } else {
                    HeroActionPill(
                        icon = Icons.Rounded.DateRange,
                        text = "Obdobie",
                        onClick = onOpenRangePicker
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ActiveHeroFilterChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color.White
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EmeraldGradientStart,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldGradientStart,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Zrušiť filter",
                tint = EmeraldGradientStart,
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .clickable { onClear() }
            )
        }
    }
}

@Composable
private fun CategoryFilterRow(
    categories: List<String>,
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryPill(
            label = "Všetky",
            selected = selectedCategory == null,
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = { onSelectCategory(null) }
        )

        categories.forEach { category ->
            val style = CategoryStyle.get(category)
            CategoryPill(
                label = category,
                selected = selectedCategory == category,
                accentColor = style.color,
                icon = style.icon,
                onClick = {
                    onSelectCategory(if (selectedCategory == category) null else category)
                }
            )
        }
    }
}

@Composable
private fun CategoryPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) contentColor else accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun DateGroupHeader(
    label: String,
    dayTotal: Double,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = String.format(Locale.US, "%.2f €", dayTotal),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ExpenseListItem(
    expense: Expense,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryStyle = remember(expense.category) { CategoryStyle.get(expense.category) }
    val timeText = remember(expense.date) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(expense.date))
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left thumbnail or category icon badge
            if (!expense.photoPath.isNullOrBlank() && File(expense.photoPath).exists()) {
                AsyncImage(
                    model = File(expense.photoPath),
                    contentDescription = "Foto bločku",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(categoryStyle.containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryStyle.icon,
                        contentDescription = null,
                        tint = categoryStyle.color,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Middle: Title & subtle single-line metadata
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(categoryStyle.color)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${expense.category} • $timeText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (expense.latitude != null && expense.longitude != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "GPS zaznamenané",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Amount + overflow menu
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = expense.formattedAmount(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Možnosti",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Upraviť") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Vymazať", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyExpensesCard(
    hasActiveFilters: Boolean,
    searchQuery: String,
    onAddClick: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (searchQuery.isNotBlank()) {
                    "Nenašli sa žiadne výsledky"
                } else if (hasActiveFilters) {
                    "Žiadne výdavky pre vybraný filter"
                } else {
                    "Zatiaľ žiadne výdavky"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (searchQuery.isNotBlank()) {
                    "Skúste upraviť hľadaný výraz \"$searchQuery\" alebo zrušiť filtre."
                } else if (hasActiveFilters) {
                    "Pre zvolenú kategóriu alebo dátum nemáte žiadne nákupy."
                } else {
                    "Odfotografujte prvý pokladničný blok alebo pridajte výdavok manuálne."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (hasActiveFilters) {
                OutlinedButton(
                    onClick = onClearFilters,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Zrušiť všetky filtre")
                }
            } else {
                Button(
                    onClick = onAddClick,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pridať prvý výdavok")
                }
            }
        }
    }
}

internal data class ExpenseDayGroup(
    val dateLabel: String,
    val dayTotal: Double,
    val expenses: List<Expense>
)

internal fun groupExpensesByDay(
    expenses: List<Expense>,
    nowMillis: Long = System.currentTimeMillis()
): List<ExpenseDayGroup> {
    if (expenses.isEmpty()) return emptyList()

    val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val yesterdayCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val fullDateFmt = SimpleDateFormat("d. MMMM yyyy", Locale("sk", "SK"))

    val todayKey = dayKeyFmt.format(todayCal.time)
    val yesterdayKey = dayKeyFmt.format(yesterdayCal.time)

    return expenses
        .sortedByDescending { it.date }
        .groupBy { dayKeyFmt.format(Date(it.date)) }
        .map { (key, dayList) ->
            val label = when (key) {
                todayKey -> "Dnes"
                yesterdayKey -> "Včera"
                else -> fullDateFmt.format(Date(dayList.first().date))
            }
            ExpenseDayGroup(
                dateLabel = label,
                dayTotal = dayList.sumOf { it.amount },
                expenses = dayList
            )
        }
}
