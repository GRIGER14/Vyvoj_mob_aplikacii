package sk.receipttracker.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.android.gms.auth.api.signin.GoogleSignIn
import kotlinx.coroutines.launch
import sk.receipttracker.data.model.Expense
import sk.receipttracker.ui.components.ExpenseCalendarDialog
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
    onOpenMapClick: () -> Unit,
    onOpenAnalyticsClick: () -> Unit,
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
    var isExporting by remember { mutableStateOf(false) }

    var showAccountPickerDialog by remember { mutableStateOf(false) }

    // Google Sign-In Activity Launcher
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
        sk.receipttracker.ui.components.GoogleAccountPickerDialog(
            onAccountSelected = { account ->
                viewModel.onGoogleSignInSuccess(account)
                Toast.makeText(context, "Vítajte, ${account.displayName}!", Toast.LENGTH_SHORT).show()
                showAccountPickerDialog = false
            },
            onDismissRequest = { showAccountPickerDialog = false }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export výdavkov") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Vyberte formát, do ktorého chcete exportovať záznamy o výdavkoch:")

                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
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
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("PDF Výkaz s bločkami", fontWeight = FontWeight.Bold)
                                Text("Prehľadná tabuľka a galéria odfotených bločkov", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }

                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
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
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("CSV formát pre Excel / Tabuľky", fontWeight = FontWeight.Bold)
                                Text("Štruktúrovaná tabuľka s kategóriami a GPS", fontSize = 12.sp, color = Color.Gray)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchActive) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text("Hľadať obchod, bloček, poznámku...") },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Vymazať vyhľadávanie")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text("Moje Výdavky", fontWeight = FontWeight.Bold)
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
                            Icon(Icons.Default.Close, contentDescription = "Zavrieť vyhľadávanie")
                        }
                    }
                },
                actions = {
                    if (!isSearchActive) {
                        IconButton(onClick = { isSearchActive = true }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Hľadať výdavky"
                            )
                        }
                    }
                    IconButton(onClick = { showDateRangePicker = true }) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Filtrovať podľa obdobia (Od - Do)",
                            tint = if (dateRange != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Filtrovať podľa dňa v kalendári",
                            tint = if (selectedDateMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    IconButton(onClick = onOpenAnalyticsClick) {
                        Icon(
                            imageVector = Icons.Default.PieChart,
                            contentDescription = "Štatistiky a Grafy"
                        )
                    }
                    IconButton(onClick = onOpenMapClick) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = "Mapa výdavkov"
                        )
                    }
                    IconButton(onClick = { showExportDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Exportovať výdavky"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddExpenseClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Pridať výdavok")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Google Account Banner / Profile Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (currentUser != null) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (currentUser == null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Registrácia cez Google", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Prihláste sa pre vlastné nákupy a štatistiku", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                        Button(
                            onClick = {
                                try {
                                    val intent = GoogleAuthHelper.getGoogleSignInIntent(context)
                                    googleSignInLauncher.launch(intent)
                                } catch (e: Exception) {
                                    showAccountPickerDialog = true
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text("Prihlásiť sa", fontSize = 12.sp)
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (!currentUser?.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentUser?.photoUrl,
                                    contentDescription = "Profilová fotka",
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(36.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(currentUser!!.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(currentUser!!.email, fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.signOut(context)
                                onOpenAuthScreen()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text("Odhlásiť sa", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Summary Card (Total amount for the shown period)
            val currentMonthLabel = remember {
                val sdf = SimpleDateFormat("LLLL yyyy", Locale("sk", "SK"))
                val name = sdf.format(Date())
                name.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val summaryTitle = when {
                        dateRange != null -> "Výdavky za vybrané obdobie"
                        selectedDateMillis != null -> "Výdavky za vybraný deň"
                        isCurrentMonthOnly -> "Výdavky za tento mesiac ($currentMonthLabel)"
                        else -> "Celkové výdavky (Všetky nákupy)"
                    }

                    Text(
                        text = summaryTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "%.2f €", totalSpent),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            // Categories and Filters horizontal scroll chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !isCurrentMonthOnly,
                    onClick = { viewModel.toggleCurrentMonthOnly() },
                    label = {
                        Text(if (isCurrentMonthOnly) "Zobraziť všetky nákupy" else "Všetky nákupy (aktívne)")
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )

                if (!isCurrentMonthOnly) {
                    OutlinedButton(
                        onClick = { viewModel.setCurrentMonthOnly(true) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Späť na tento mesiac", fontSize = 12.sp)
                    }
                }

                if (dateRange != null) {
                    val sdf = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }
                    val rangeText = "${sdf.format(Date(dateRange!!.first))} – ${sdf.format(Date(dateRange!!.second))}"
                    InputChip(
                        selected = true,
                        onClick = { showDateRangePicker = true },
                        label = { Text("Obdobie: $rangeText", fontSize = 12.sp) },
                        trailingIcon = {
                            IconButton(
                                onClick = { viewModel.clearDateRange() },
                                modifier = Modifier.size(16.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Zrušiť filter obdobia")
                            }
                        }
                    )
                }

                if (selectedDateMillis != null) {
                    val sdf = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }
                    val singleDateText = sdf.format(Date(selectedDateMillis!!))
                    InputChip(
                        selected = true,
                        onClick = { showDatePicker = true },
                        label = { Text("Deň: $singleDateText", fontSize = 12.sp) },
                        trailingIcon = {
                            IconButton(
                                onClick = { viewModel.selectDate(null) },
                                modifier = Modifier.size(16.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Zrušiť filter dňa")
                            }
                        }
                    )
                }

                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { viewModel.selectCategory(null) },
                    label = { Text("Všetky") }
                )

                allCategories.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { viewModel.selectCategory(category) },
                        label = { Text(category) }
                    )
                }
            }

            // Expense List
            if (expenses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotEmpty()) {
                            "Žiadne výdavky nezodpovedajú vyhľadávaniu \"$searchQuery\"."
                        } else if (currentUser == null) {
                            "Žiadne výdavky. Prihláste sa cez Google alebo pridajte prvý nákup tlačidlom +."
                        } else {
                            "Žiadne výdavky pre tento účet. Pridajte prvý nákup tlačidlom +."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(expenses, key = { it.id }) { expense ->
                        ExpenseListItem(
                            expense = expense,
                            onClick = { onExpenseClick(expense.id) },
                            onEdit = { onEditExpenseClick(expense.id) },
                            onDelete = { viewModel.deleteExpense(expense) }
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
fun ExpenseListItem(
    expense: Expense,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!expense.photoPath.isNullOrBlank()) {
                AsyncImage(
                    model = File(expense.photoPath),
                    contentDescription = "Foto bločku",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Receipt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SuggestionChip(
                        onClick = {},
                        label = { Text(expense.category, fontSize = 11.sp) },
                        modifier = Modifier.height(26.dp)
                    )
                    if (expense.latitude != null && expense.longitude != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "GPS zaznamenané",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = expense.formattedDate(),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = expense.formattedAmount(),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Upraviť",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Zmazať",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
