# ReceiptTracker — Technical & Functional Specification

This document specifies the functional requirements, data schemas, business logic, external integrations, non-functional constraints, and verification criteria for **ReceiptTracker** (`sk.receipttracker`), strictly reflecting the implemented Android codebase and test suite.

For product vision, epics, user stories, and acceptance criteria, see [project.md](project.md). For architecture and visual UI/UX design, see [DESIGN.md](DESIGN.md).

---

## 1. System Scope & Application Identity

| Property | Value |
|---|---|
| Application Name | `ReceiptTracker` |
| Package / Namespace / Application ID | `sk.receipttracker` |
| Version | `1.0` (`versionCode = 1`) |
| Android SDK | `minSdk = 26`, `targetSdk = 34`, `compileSdk = 34` |
| Language & Toolchain | Kotlin `2.0.21` (JVM target `17`), AGP `8.13.2`, KSP `2.0.21-1.0.28`, Gradle `8.13` |
| UI Framework | Jetpack Compose (BOM `2024.05.00`), Material 3, Edge-to-Edge |
| Primary Language | Slovak (`sk`) |

### Out-of-Scope Boundaries (Non-Goals)

- Multi-currency conversion rates (all amounts are stored as `Double` and rendered in Euro `€`).
- Remote REST backend or cloud database synchronization (all expenses reside locally in SQLite).
- Shared household ledgers or split-expense workflows.
- Open Banking API or bank SMS ingestion.

---

## 2. Data Model & Persistence Specification

### 2.1 Domain Entities & Value Objects

#### `Expense` (`sk.receipttracker.data.model.Expense`)
Mapped to Room table `expenses`:

| Field | Kotlin Type | SQLite / Constraints | Default | Description |
|---|---|---|---|---|
| `id` | `Long` | `@PrimaryKey(autoGenerate = true)` | `0L` | Unique local expense identifier |
| `title` | `String` | `NOT NULL` | — | Store or purchase name |
| `amount` | `Double` | `NOT NULL` | — | Purchase total in EUR (`> 0.0` enforced by UI form) |
| `category` | `String` | `NOT NULL` | — | Category label (default or custom) |
| `date` | `Long` | `NOT NULL` | `System.currentTimeMillis()` | Purchase timestamp (UTC epoch milliseconds) |
| `photoPath` | `String?` | Nullable | `null` | Absolute path to receipt JPEG in internal storage |
| `latitude` | `Double?` | Nullable | `null` | WGS84 GPS latitude |
| `longitude` | `Double?` | Nullable | `null` | WGS84 GPS longitude |
| `note` | `String` | `NOT NULL` | `""` | Optional free-text note |
| `userId` | `String` | `NOT NULL` | `""` | Owner identifier (`""` for Guest, Google/email ID otherwise) |

Formatting methods:
- `formattedDate()`: formats `date` using `SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())`.
- `formattedAmount()`: formats `amount` using `String.format(Locale.US, "%.2f €", amount)`.
- `Expense.DEFAULT_CATEGORIES`: `["Jedlo", "Doprava", "Bývanie", "Zábava", "Zdravie", "Nákupy", "Iné"]`.

#### `StoreInsight` (`sk.receipttracker.data.model.StoreInsight`)
Derived aggregation for map insights:
- `storeName: String` — Trimmed store title.
- `totalAmount: Double` — Sum of `amount` across geolocated purchases at that store.
- `count: Int` — Visit / purchase count.
- `latitude: Double`, `longitude: Double` — Coordinates taken from the most recent geolocated expense (`expensesWithLocation` ordered descending by `date`).
- `latestCategory: String`, `latestDate: Long` — Category and timestamp of the latest purchase (`maxByOrNull { it.date }`).

#### `UserAccount` (`sk.receipttracker.data.model.UserAccount`)
- `id: String` — Google account ID or `"google_" + email.trim().lowercase()` when created via fallback account picker.
- `displayName: String`
- `email: String`
- `photoUrl: String? = null`

#### `CategoryStat` & `AnalyticsPeriod` (`sk.receipttracker.ui.viewmodel`)
- `AnalyticsPeriod`: `ALL_TIME("Všetko")`, `THIS_MONTH("Tento mesiac")`, `SPECIFIC_MONTH("Vybrať mesiac")`.
- `CategoryStat(category: String, total: Double, percentage: Float, count: Int)`.

#### `OcrResult` (`sk.receipttracker.util.OcrResult`)
- `detectedAmount: Double?`, `detectedStore: String?`, `detectedDate: String?`, `rawText: String`.

### 2.2 Local Storage & File Provider

| Storage Mechanism | Purpose | Location / Configuration |
|---|---|---|
| Room SQLite (`AppDatabase`) | Expense persistence | Database name `receipt_tracker_db`, schema `version = 2`, `exportSchema = false`, `fallbackToDestructiveMigration()` |
| `SharedPreferences` | Active user session | File `"user_prefs"` (`MODE_PRIVATE`), keys: `user_id`, `user_name`, `user_email`, `user_photo` |
| Internal App Files | Captured/imported receipt photos | `context.filesDir/receipt_images/RECEIPT_yyyyMMdd_HHmmss_<id>.jpg` |
| Cache Exports | Generated PDF & CSV files | `context.cacheDir/exports/` |
| `FileProvider` | Scoped URI sharing & camera output | Authority `sk.receipttracker.fileprovider` (`res/xml/file_paths.xml`: `<cache-path name="camera_photos" path="." />`, `<files-path name="receipt_images" path="receipt_images/" />`) |

### 2.3 Data Access Contract (`ExpenseDao` & `ExpenseRepository`)

- `getExpensesByUser(userId: String): Flow<List<Expense>>` — Returns `userId = :userId OR (:userId = '' AND userId IS NULL)` ordered by `date DESC`.
- `getExpensesWithLocationByUser(userId: String): Flow<List<Expense>>` — Same user scoping plus `latitude IS NOT NULL AND longitude IS NOT NULL`, ordered by `date DESC`.
- `getExpenseById(id: Long): Flow<Expense?>`
- `searchExpenses(query, category, fromMillis, toMillis, userId): Flow<List<Expense>>` — Parameterized SQL filtering by optional text query, category, and timestamp bounds.
- `getStoreExpenseCount(storeName, userId): Int`, `getStoreTotalSpent(storeName, userId): Double`, `getExpensesByStore(storeName, userId): Flow<List<Expense>>`.
- Mutations: `insertExpense` (`OnConflictStrategy.REPLACE`), `updateExpense`, `deleteExpense`, `deleteById`.

---

## 3. Functional Specifications & Business Rules

### 3.1 Authentication & Account Isolation (Epic 7 — Stories 7.1–7.3)

1. **Session Restoration**: On `ExpenseViewModel` initialization, the app tries `GoogleAuthHelper.getLastSignedInUser(application)` and falls back to `SharedPreferences("user_prefs")`.
2. **Start Destination**:
   - If `currentUser != null`, start destination is `Screen.ExpenseList` (`expense_list`).
   - If `currentUser == null`, start destination is `Screen.Welcome` (`welcome` -> `AuthScreen`).
3. **Sign-In Flows**:
   - **Google Sign-In**: Launches `GoogleAuthHelper.getGoogleSignInIntent(context)`. If the SDK returns an account with non-blank `id`, persists user session and navigates to `ExpenseList`.
   - **Fallback Account Picker (`GoogleAccountPickerDialog`)**: Triggered if native Google Sign-In throws or returns null. Lists `AccountManager` accounts of type `"com.google"` or accepts manual email + optional display name. Manual submission requires non-blank email containing `@`. Generates `id = "google_" + email.trim().lowercase()`.
   - **Local Guest Mode**: `"Pokračovať bez prihlásenia"` keeps `currentUser = null` (`userId = ""`) and navigates to `ExpenseList`.
4. **Isolation**: `allExpenses` and `expensesWithLocation` use `flatMapLatest` over `_currentUser`, automatically reloading data for `user?.id ?: ""` on sign-in or sign-out.
5. **Sign-Out**: Invokes `GoogleAuthHelper.signOut(context)`, sets `currentUser = null`, clears `"user_prefs"`, and navigates to `Screen.Welcome` popping `ExpenseList`.

### 3.2 Expense List, Filtering & Day Grouping (Epics 1 & 5 — Stories 1.1, 1.2, 5.1, 5.2)

1. **Filter Pipeline (`filteredExpenses`)**:
   - **Search query**: Case-insensitive substring match on `expense.title` OR `expense.note` (blank query matches all).
   - **Category**: Case-insensitive equality (`expense.category.equals(category, ignoreCase = true)`) when `selectedCategory != null`.
   - **Custom Date Range**: Inclusive range `[startOfDay(fromMillis), endOfDay(toMillis)]` (`00:00:00.000` to `23:59:59.999`). Setting a non-null date range clears `selectedDateMillis`.
   - **Single Calendar Day**: Matches same `Calendar.YEAR` and `Calendar.DAY_OF_YEAR`. Setting a non-null day clears `dateRange`.
   - **Monthly vs All-Time Mode**: Active only when `isCurrentMonthOnly == true` AND `dateRange == null` AND `selectedDateMillis == null`. Constrains `expense.date` to the 1st day `00:00:00.000` through last day `23:59:59.999` of the current calendar month. Default is `true` (`Tento mesiac`).
2. **Dynamic Category List (`allCategories`)**:
   - Starts with `Expense.DEFAULT_CATEGORIES` excluding `"Iné"`.
   - Appends distinct trimmed non-blank custom categories from `allExpenses` (excluding `"Iné"`).
   - Deduplicates and appends `"Iné"` at the end.
3. **Chronological Day Grouping (`groupExpensesByDay`)**:
   - Sorts expenses descending by `date`.
   - Groups by `yyyy-MM-dd` in local timezone.
   - Assigns header `"Dnes"` for today, `"Včera"` for yesterday, and `SimpleDateFormat("d. MMMM yyyy", Locale("sk", "SK"))` for older dates, with `dayTotal = dayList.sumOf { it.amount }`.
4. **Calendar Dialog (`ExpenseCalendarDialog`)**:
   - Generates a Monday-first (`Po`, `Ut`, `St`, `Št`, `Pi`, `So`, `Ne`) 7-column grid (up to 6 rows / 42 cells, stopping early once the month ends on a Sunday).
   - Aggregates `expenseCount` and `totalAmount` per `yyyy-MM-dd` key.
   - Displays a dot for `expenseCount == 1` and a receipt icon for `expenseCount > 1`.

### 3.3 Expense Creation, Editing, Detail & Deletion (Epic 1 — Story 1.3)

1. **Form Validation (`AddEditExpenseScreen`)**:
   - `title.isBlank()` -> rejected with Toast `"Zadajte názov výdavku alebo obchodu"`.
   - `amountText.toDoubleOrNull() == null || amount <= 0.0` -> rejected with Toast `"Zadajte platnú sumu výdavku"`.
   - Amount input field accepts regex `^\d*(\.|,)?\d{0,2}$` and normalizes `,` to `.`.
2. **Media Capture & Cleanup**:
   - Camera capture requires `Manifest.permission.CAMERA` and writes to a `FileProvider` URI created by `FileHelper.createTempImageUri`.
   - Gallery import copies stream bytes into a newly created internal file in `filesDir/receipt_images`.
   - Deleting an expense invokes `FileHelper.deleteImageFile(expense.photoPath)` before `repository.deleteExpense(expense)`.
3. **Expense Detail (`ExpenseDetailScreen`)**:
   - Loads `viewModel.getExpense(expenseId)`.
   - Renders receipt image (if file exists) with tap-to-zoom fullscreen modal (`DialogProperties(usePlatformDefaultWidth = false)`).
   - Renders GPS coordinates card (if non-null) with `"Otvoriť v Mapách"` launching `Intent(Intent.ACTION_VIEW, Uri.parse("geo:lat,lon?q=lat,lon(title)"))`.

### 3.4 On-Device OCR Receipt Parsing (Epic 2 — Stories 2.1–2.2)

`OcrHelper` uses `TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)` on `InputImage.fromFilePath(...)`. If the target file does not exist, `onError(IllegalArgumentException)` is invoked immediately.

`parseVisionText(text: String)` applies the following deterministic pipeline across non-blank trimmed lines:
1. **Store Detection**:
   - First checks case-insensitive substring match against `KNOWN_STORES` (`Lidl`, `Billa`, `Kaufland`, `Tesco`, `Coop Jednota`, `DM Drogerie`, `Teta`, `Shell`, `Slovnaft`, `OMV`, `Orlen`, `Alza`, `Nay`, `Datart`, `Ikea`, `Jysk`, `Action`, `Pepco`, `KFC`, `McDonald's`, `Burger King`, `Lekáreň`).
   - Fallback: checks the first 4 lines for a candidate with length in `3..30` containing none of `["doklad", "pokladnica", "ico", "ičo", "dic", "dič", "dph", "ekasa", "faktura"]`.
2. **Total Amount Detection**:
   - Scans lines containing any keyword from `["spolu", "celkom", "úhrada", "uhrada", "k úhrade", "suma", "total"]` and extracts the first price matching `(\d+[.,]\d{2})` with value `> 0.0` (replacing `,` with `.`).
   - Fallback: collects all `(\d+[.,]\d{2})` tokens across all lines within `0.5..10000.0` and selects `maxOrNull()`.
3. **Date Detection**:
   - Finds the first token matching `\b(\d{1,2}[./]\d{1,2}[./]\d{2,4})\b`.
4. **UI Application**:
   - Suggestion card displays recognized store and amount; tapping `"Použiť údaje"` sets `title` only if `title.isBlank()` and updates `amountText` formatted to `%.2f`.

### 3.5 GPS Tagging & Map Insights (Epic 3 — Stories 3.1–3.2)

1. **Location Acquisition (`LocationHelper`)**:
   - Verifies `ACCESS_FINE_LOCATION` or `ACCESS_COARSE_LOCATION`.
   - Requests `Priority.PRIORITY_HIGH_ACCURACY` via `FusedLocationProviderClient.getCurrentLocation`, falling back to `lastLocation`.
   - Automatically triggers on entering `AddEditExpenseScreen` in create mode (`expenseId == null || expenseId == 0L`), and manually via button click.
2. **Map Visualization (`MapScreen`)**:
   - Uses `osmdroid` (`TileSourceFactory.MAPNIK`) with `userAgentValue = context.packageName`.
   - Defaults map center to the first geolocated expense or Bratislava `(48.1486, 17.1077)` at zoom `14.0`.
   - **Cluster Mode (`Obchody`)**: Groups `expensesWithLocation` by `title.trim()` into `StoreInsight` objects sorted descending by `totalAmount`; renders custom circular markers displaying `${count}x` and `${totalAmount.round} €`.
   - **Pin Mode (`Všetky bločky`)**: Renders one marker per geolocated expense with title, amount, category, and timestamp snippet.

### 3.6 Analytics Calculations (Epic 4 — Stories 4.1–4.2)

1. **Period Filtering (`getFilteredAnalyticsExpenses`)**:
   - `ALL_TIME`: all expenses for `currentUser`.
   - `THIS_MONTH`: `expense.date >= startOfCurrentMonth`.
   - `SPECIFIC_MONTH`: `expense.date in [startOfSelectedMonth..endOfSelectedMonth]`.
2. **Category Statistics (`categoryStats`)**:
   - If `filtered.sumOf { it.amount } == 0.0`, emits `emptyList()`.
   - Otherwise groups by `expense.category` (exact key), calculates `percentage = ((sum / total) * 100).toFloat()`, `count = list.size`, and sorts descending by `total`.
   - `periodTotalSpent` sums `categoryStats.total`; `periodExpenseCount` returns `filtered.size`.

### 3.7 PDF & CSV Export (Epic 6 — Stories 6.1–6.2)

1. **Guard**: Exporting is blocked in `ExpenseListScreen` with Toast `"Nemáte žiadne výdavky na export"` when `allExpenses.isEmpty()`. Note: exports export `allExpenses.value` (all records of the active user).
2. **CSV Export (`ExportHelper.exportToCsv`)**:
   - Output file: `cacheDir/exports/Vydavky_yyyyMMdd_HHmmss.csv`.
   - Prepends UTF-8 BOM (`0xEF, 0xBB, 0xBF`).
   - Header: `"ID;Dátum;Názov;Kategória;Suma (€);GPS Šírka;GPS Dĺžka;Poznámka;Má bloček\n"`.
   - Escapes `;` as `,` in `title` and `note`; formats `amount` as `String.format(Locale.US, "%.2f", amount)`; outputs `"Áno"`/`"Nie"` for photo presence.
3. **PDF Export (`ExportHelper.exportToPdf`)**:
   - Output file: `cacheDir/exports/Vydavky_Report_yyyyMMdd_HHmmss.pdf`.
   - Uses Android `PdfDocument` with A4 page dimensions (`595 × 842` points).
   - Renders header (`"Výkaz výdavkov — ReceiptTracker"`, generation timestamp, record count, total EUR), paginated 6-column table (`Dátum`, `Názov / Obchod` truncated at 20 chars + `"..."` if `> 22`, `Kategória`, `Suma`, `GPS`, `Bloček`), and an attachment gallery page embedding up to 6 existing receipt photos decoded with `inSampleSize = 4`.
4. **Sharing**: Both formats share via `Intent.ACTION_SEND` with `FileProvider` URI and `FLAG_GRANT_READ_URI_PERMISSION`.

---

## 4. Permissions & Hardware Dependencies

Declared in `app/src/main/AndroidManifest.xml`:
- `android.permission.CAMERA` (optional hardware feature `android.hardware.camera`, `required="false"`)
- `android.permission.ACCESS_FINE_LOCATION` and `android.permission.ACCESS_COARSE_LOCATION` (optional hardware feature `android.hardware.location.gps`, `required="false"`)
- `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` (for OpenStreetMap tile downloads)

---

## 5. Non-Functional Requirements & Known Constraints

1. **Offline-First Operation**: Expense CRUD, OCR parsing (once ML Kit model is provisioned), analytics, calendar, and PDF/CSV generation work without internet connectivity; only OSM tile loading and online Google Sign-In require network access.
2. **Privacy & Isolation**: All records are isolated by `userId` in Room; receipt photos remain in app-private `filesDir` and are only exposed externally on explicit user share intent via `FileProvider`.
3. **Schema Migration**: `AppDatabase` is at version `2` using `.fallbackToDestructiveMigration()` (future schema changes requiring data retention must add explicit Room `Migration` objects).
4. **Reactive Performance**: All derived `StateFlow` streams share `viewModelScope` with `SharingStarted.WhileSubscribed(5000)`; PDF/CSV generation runs on `Dispatchers.IO`.

---

## 6. Verification & Acceptance Traceability

- **Acceptance criteria IDs**: every acceptance criterion in [project.md](project.md) is numbered `AC-<story>.<n>` (for example `AC-1.1.3`); [tests/README.md](tests/README.md) maps all 52 criteria to the unit tests and manual checks that verify them.
- **Automated Unit Tests (`tests/unit/sk/receipttracker/`, wired in `app/build.gradle.kts` as the `test` source set)**:
  - Domain model formatting (`ExpenseTest`)
  - Expense filtering, dynamic categories, analytics period & `CategoryStat`, and `StoreInsight` aggregation (`ExpenseLogicTest`)
  - Chronological day grouping (`ExpenseGroupingTest`) and Monday-first calendar grid generation (`CalendarGridTest`)
  - OCR text parsing heuristics (`OcrHelperTest`)
  - CSV serialization, BOM, escaping, and formatting (`ExportHelperTest`)
  - Repository CRUD/query delegation (`ExpenseRepositoryTest`)
  - Google fallback account creation & category visual mapping (`AuthAndThemeTest`)
- **Gradle Verification Commands**:
  - `./gradlew compileDebugKotlin`
  - `./gradlew testDebugUnitTest`
  - `./gradlew assembleDebug`
- **Device / Emulator Verification**: Camera capture, ML Kit on-device inference, GPS hardware fix, Google Sign-In Play Services dialog, OpenStreetMap tile rendering, and Android ShareSheet handoff require manual or instrumented testing on an Android device/emulator; the steps are in [tests/manual/manual-test-plan.md](tests/manual/manual-test-plan.md).
