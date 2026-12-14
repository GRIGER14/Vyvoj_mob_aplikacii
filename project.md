# ReceiptTracker

ReceiptTracker is a native Android mobile application designed to help users track
personal expenses, digitize paper receipts using on-device OCR text recognition,
visualize purchase locations on an interactive map, analyze spending habits with
category charts, and export financial reports.

## Problem

People often lose paper receipts, struggle to track daily micro-expenses, and
lack clear insights into how much they spend at specific stores or categories
over time.

## Target Users

- Individuals and students managing personal budgets.
- Households seeking to digitize paper receipts and organize expenses.
- Users who want location-based expense tracking on an interactive map.
- Users who need PDF and CSV financial exports for personal accounting.

## Initiative

### Simplify expense tracking and digitize physical receipts

The main initiative of ReceiptTracker is to eliminate tedious manual receipt
logging by combining ML Kit OCR text recognition, GPS location tagging,
interactive OpenStreetMap store insights, and automated category analytics in an
offline-first Material 3 interface.

### Goal

Improve financial awareness, streamline receipt organization, and provide
per-user isolated expense data with optional Google Authentication.

### Related Documentation

- [SPEC.md](SPEC.md) — Functional and technical specification, data schemas, business rules, and verification requirements.
- [DESIGN.md](DESIGN.md) — System architecture, state management, navigation graph, and Material 3 UI/UX design.
- [tests/README.md](tests/README.md) — How to run the tests and which test verifies each acceptance criterion (`AC-x.y.z`).

---

## Epics, User Stories and Tasks

### Epic 1: Expense & Purchase Management

Users can manage their expense entries, browse chronologically grouped
transactions, filter by category or date, and search through purchase records.

#### User Story 1.1

As a user, I want to see all my purchases grouped cleanly by day so that I have
a clear, uncluttered overview of my current spending.

Tasks:
- Create the local `Expense` Room entity and `ExpenseDao`.
- Implement Room Database storage (`AppDatabase`) and `ExpenseRepository`.
- Create `ExpenseListScreen` with date-grouped transaction sections (`Dnes`, `Včera`, full dates with daily totals).
- Implement clean expense cards with receipt photo thumbnails or category icon badges (`CategoryStyle`), overflow menu (`Upraviť` / `Vymazať`), and delete confirmation dialog.
- Add full-text search over store title and notes.
- Add horizontal category filter pills with consistent icons and colors, plus custom category creation.

Acceptance Criteria:
- **AC-1.1.1** Expenses are grouped chronologically in descending date order under `"Dnes"`, `"Včera"`, or `"d. MMMM yyyy"` headers with per-day EUR sums (`groupExpensesByDay`).
- **AC-1.1.2** Each row displays either an existing receipt photo thumbnail or the `CategoryStyle` icon/color badge, category + `HH:mm` time, optional GPS icon, amount (`%.2f €`), and an `Upraviť` / `Vymazať` menu.
- **AC-1.1.3** Typing a search query filters expenses case-insensitively by matching `title` or `note`.
- **AC-1.1.4** Selecting a category pill filters the list to that category; tapping `"Všetky"` or the active pill clears the filter, and custom categories appear dynamically while keeping `"Iné"` last.
- **AC-1.1.5** Confirming deletion in the alert dialog deletes the expense from Room and removes its local photo file (`FileHelper.deleteImageFile`).

#### User Story 1.2

As a user, I want to see spending for the current month by default or switch to
all-time view so that I can control my monthly budget.

Tasks:
- Calculate reactive spending totals and receipt counts via `StateFlow` in `ExpenseViewModel`.
- Implement a period switcher (`Tento mesiac` / `Všetko`) in the hero spending card.
- Display a modern gradient summary card with formatted EUR totals and active filter badges.

Acceptance Criteria:
- **AC-1.2.1** On launch with no active single-day or date-range filter, `isCurrentMonthOnly` defaults to `true` (`Tento mesiac`) and `filteredExpenses` / `totalSpent` include only transactions inside the current calendar month.
- **AC-1.2.2** Tapping the period switcher toggles between `Tento mesiac` and `Všetko`, immediately updating `totalSpent` and the receipt count pill (`1 bloček`, `2–4 bločky`, `5+ bločkov`).
- **AC-1.2.3** When a single-day or date-range filter is active, the period toggle pill is hidden and the hero card reflects the active date filter.

#### User Story 1.3

As a user, I want to add, edit, inspect, and delete purchases so that my expense
records remain accurate and readable.

Tasks:
- Create sectioned `AddEditExpenseScreen` (Receipt & OCR, Purchase Details, Location & Note) with a sticky save action.
- Implement photo attachment from camera or gallery.
- Add input validation for amount and store title.
- Create `ExpenseDetailScreen` with category header, notes, GPS action, and fullscreen zoomable receipt viewer.
- Implement delete action with confirmation dialog and image file cleanup.

Acceptance Criteria:
- **AC-1.3.1** Submitting with a blank `title` or a non-positive/invalid `amount` shows a Slovak validation Toast and does not persist or navigate back.
- **AC-1.3.2** Users can capture a photo with the camera (`CAMERA` permission + `FileProvider`) or pick an image from the gallery (`GetContent`), preview it, and remove it.
- **AC-1.3.3** Opening edit mode (`edit_expense/{expenseId}`) pre-fills existing `title`, `amount`, `category`, `date`, `note`, `photoPath`, and GPS coordinates.
- **AC-1.3.4** `ExpenseDetailScreen` renders category badge, amount, timestamp, optional note, optional GPS card (`Otvoriť v Mapách` via `geo:` URI), fullscreen receipt photo modal, and delete confirmation with file cleanup.

---

### Epic 2: OCR Receipt Scanning

Users can scan physical paper receipts using their device camera or gallery to
automatically extract purchase details.

#### User Story 2.1

As a user, I want to scan a receipt photo so that the store name, date, and
price are recognized automatically.

Tasks:
- Implement `OcrHelper` with Google ML Kit Text Recognition (`TextRecognizerOptions.DEFAULT_OPTIONS`).
- Process receipt images to detect known retail/fuel/pharmacy store titles or header candidates.
- Parse total amount keywords (`spolu`, `celkom`, `k úhrade`, `suma`, `total`) and fallback currency values via regex.
- Detect receipt dates via pattern matching.

Acceptance Criteria:
- **AC-2.1.1** Calling `OcrHelper.processReceipt` on a missing file invokes `onError` with `IllegalArgumentException` instead of crashing.
- **AC-2.1.2** Known store names from `KNOWN_STORES` are matched case-insensitively across receipt lines; otherwise the parser selects the first valid header line (length 3–30) excluding fiscal metadata (`doklad`, `pokladnica`, `ico`/`ičo`, `dic`/`dič`, `dph`, `ekasa`, `faktura`).
- **AC-2.1.3** Amount parsing extracts the first positive decimal (`\d+[.,]\d{2}`) on lines containing total keywords (`spolu`, `celkom`, `úhrada`/`uhrada`, `k úhrade`, `suma`, `total`) and otherwise falls back to the maximum decimal value within `0.5..10000.0`.
- **AC-2.1.4** Date parsing extracts the first date matching `\b(\d{1,2}[./]\d{1,2}[./]\d{2,4})\b`.

#### User Story 2.2

As a user, I want to review and apply recognized OCR data so that I can verify or
correct any detection mistakes before saving.

Tasks:
- Display an OCR suggestion card inside `AddEditExpenseScreen`.
- Allow one-tap application of detected store name and amount.
- Provide manual editable form fields and a re-scan OCR action.

Acceptance Criteria:
- **AC-2.2.1** While ML Kit runs, `AddEditExpenseScreen` displays `"ML Kit analyzuje bloček..."` with a progress indicator.
- **AC-2.2.2** When `detectedStore` or `detectedAmount` is non-null, a suggestion card shows recognized values and a `"Použiť údaje"` button.
- **AC-2.2.3** Tapping `"Použiť údaje"` fills `title` (when blank) and `amountText` (formatted to 2 decimals); users can edit any field manually or re-run OCR via `"Znova naskenovať text (OCR)"`.

---

### Epic 3: GPS & Store Map Insights

Users can record purchase locations and visualize their spending geography on an
interactive map.

#### User Story 3.1

As a user, I want my GPS location automatically recorded when adding a purchase
so that I know where I spent money.

Tasks:
- Implement `LocationHelper` using Google Play Services `FusedLocationProviderClient`.
- Request runtime fine/coarse location permissions.
- Fetch current GPS coordinates (`latitude` / `longitude`) automatically on new expense creation and on demand.

Acceptance Criteria:
- **AC-3.1.1** Creating a new expense (`expenseId == null`) requests `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` permissions on launch.
- **AC-3.1.2** When granted, `LocationHelper.getCurrentLocation` retrieves a high-accuracy fix (falling back to `lastLocation`) and displays coordinates formatted to 5 decimals.
- **AC-3.1.3** Users can manually refresh coordinates with `"Zaznamenať aktuálnu polohu"` / `"Aktualizovať GPS polohu"`; denied permissions or unavailable GPS leave coordinates `null` without blocking expense creation.

#### User Story 3.2

As a user, I want to see my purchases pinned on a map so that I can discover
where I spend the most.

Tasks:
- Integrate OpenStreetMap (`osmdroid`) without requiring a Google Maps API key.
- Create `MapScreen` accessible from bottom navigation with a floating mode switcher (`Obchody` vs `Všetky bločky`).
- Group expenses by store into `StoreInsight` aggregates (total spent, visit count, latest category/date).
- Render custom round store cluster markers showing visit counts and totals.
- Display an animated `StoreInsightCard` overlay when tapping a marker.

Acceptance Criteria:
- **AC-3.2.1** `MapScreen` initializes OpenStreetMap (`TileSourceFactory.MAPNIK`) and defaults to `Obchody` cluster mode.
- **AC-3.2.2** `storeInsights` groups geolocated expenses by trimmed store name, summing amounts, counting visits, retaining the latest category/date, and sorting descending by total amount.
- **AC-3.2.3** Tapping a store cluster marker or individual receipt pin reveals `StoreInsightCard` with total spent, visit count (`Nx`), latest category, and timestamp; when no expenses have coordinates, a bottom prompt guides the user to enable location.

---

### Epic 4: Analytics & Financial Charts

Users can analyze their spending breakdown by category and timeframe.

#### User Story 4.1

As a user, I want to view visual charts of my expenses grouped by category so
that I understand my main spending areas.

Tasks:
- Create scrollable `AnalyticsScreen` accessible from bottom navigation.
- Display KPI summary cards for total amount and purchase count.
- Calculate category totals, percentages, and item counts (`CategoryStat`).
- Render an animated `DonutChart` with segment gaps and consistent `CategoryStyle` colors.
- Render category breakdown cards with linear progress indicators.

Acceptance Criteria:
- **AC-4.1.1** KPI cards display the filtered period total (`periodTotalSpent` in `%.2f €`) and purchase count (`periodExpenseCount`).
- **AC-4.1.2** When total spending > `0.0`, `categoryStats` produces one `CategoryStat` per category with exact percentage share (`(sum / total) * 100`) sorted descending by total, rendered in both `DonutChart` and `CategoryStatItem` rows.
- **AC-4.1.3** When the selected period has zero spending, `categoryStats` is empty and an empty-state card (`"Žiadne dáta pre vybrané obdobie"`) is rendered instead of charts.

#### User Story 4.2

As a user, I want to filter analytics by period so that I can inspect specific
months or all-time statistics.

Tasks:
- Implement `AnalyticsPeriod` enum (`ALL_TIME`, `THIS_MONTH`, `SPECIFIC_MONTH`).
- Create `MonthPickerDialog` with year navigation and 3x4 month grid.
- Add previous/next month quick controls and recalculate stats reactively.

Acceptance Criteria:
- **AC-4.2.1** Segmented buttons switch reactively between `ALL_TIME` (`Všetko`), `THIS_MONTH` (`Tento mesiac`), and `SPECIFIC_MONTH` (`Vybrať mesiac`).
- **AC-4.2.2** Selecting `SPECIFIC_MONTH` opens `MonthPickerDialog` with year increment/decrement controls and a 3×4 month grid, and shows a prev/next month bar on `AnalyticsScreen`.
- **AC-4.2.3** Changing period or month immediately recalculates `categoryStats`, `periodTotalSpent`, and `periodExpenseCount`.

---

### Epic 5: Calendar & Date Range Filtering

Users can inspect spending for specific days or custom date ranges.

#### User Story 5.1

As a user, I want to pick a specific date from a calendar to see purchases made
on that day.

Tasks:
- Create custom `ExpenseCalendarDialog` with European Monday-first grid.
- Precompute daily purchase counts to render day indicator dots and receipt icons.
- Filter the expense list by selected calendar day with a dismissible filter badge.

Acceptance Criteria:
- **AC-5.1.1** `ExpenseCalendarDialog` displays a 7-column Monday-first (`Po`–`Ne`) grid with previous/next month navigation.
- **AC-5.1.2** Days with `1` expense show a dot indicator, days with `>1` expenses show a receipt icon, and the current day is outlined.
- **AC-5.1.3** Confirming a day sets `selectedDateMillis`, clears any active date range, filters `ExpenseListScreen` to matching year and day-of-year, and displays a dismissible date chip in `HeroSpendingCard`.

#### User Story 5.2

As a user, I want to filter purchases by a custom date range (From – To) so
that I can review specific trips or periods.

Tasks:
- Integrate Material 3 `DateRangePicker` inside `DatePickerDialog`.
- Filter expenses between start-of-day and end-of-day timestamps.
- Add an active date-range filter badge with clear action in the hero card.

Acceptance Criteria:
- **AC-5.2.1** Confirming a start and end date in `DateRangePicker` sets `dateRange` to `[start 00:00:00.000, end 23:59:59.999]` and clears `selectedDateMillis`.
- **AC-5.2.2** `filteredExpenses` includes only expenses with `date in start..end` (alongside active search and category filters).
- **AC-5.2.3** `HeroSpendingCard` shows the formatted `dd.MM.yyyy – dd.MM.yyyy` filter chip with a clear (`×`) action that restores the month/all-time filter.

---

### Epic 6: PDF & CSV Exporting

Users can export their purchase data for external record-keeping or spreadsheet
analysis.

#### User Story 6.1

As a user, I want to export my expenses to a PDF report with receipt images so
that I can print or archive my records.

Tasks:
- Implement `ExportHelper.exportToPdf` using Android `PdfDocument`.
- Generate multi-page A4 PDF documents with summary headers and paginated expense tables.
- Embed up to 6 scaled receipt photos into an attachment gallery page.
- Share generated files securely via `FileProvider` and Android ShareSheet.

Acceptance Criteria:
- **AC-6.1.1** Triggering PDF export when `allExpenses` is empty shows `"Nemáte žiadne výdavky na export"` without generating or sharing a file.
- **AC-6.1.2** `ExportHelper.exportToPdf` generates an A4 (`595 × 842` pt) multi-page `PdfDocument` at `cacheDir/exports/Vydavky_Report_<timestamp>.pdf` with summary header, paginated table rows, and up to 6 scaled (`inSampleSize = 4`) existing receipt images.
- **AC-6.1.3** The generated file URI is exposed via `sk.receipttracker.fileprovider` (`FLAG_GRANT_READ_URI_PERMISSION`) and opened in Android ShareSheet (`application/pdf`).

#### User Story 6.2

As a user, I want to export my expenses to CSV format so that I can open my
data in Microsoft Excel or Google Sheets.

Tasks:
- Implement `ExportHelper.exportToCsv` with UTF-8 BOM and semicolon delimiters.
- Store exported files in `context.cacheDir/exports`.
- Share CSV files via Android system share intent.

Acceptance Criteria:
- **AC-6.2.1** Triggering CSV export when `allExpenses` is empty shows `"Nemáte žiadne výdavky na export"` without generating or sharing a file.
- **AC-6.2.2** `ExportHelper.exportToCsv` writes `cacheDir/exports/Vydavky_<timestamp>.csv` starting with UTF-8 BOM (`0xEF 0xBB 0xBF`), semicolon-separated header (`ID;Dátum;Názov;Kategória;Suma (€);GPS Šírka;GPS Dĺžka;Poznámka;Má bloček`), semicolons in `title` and `note` replaced with commas, and amounts formatted with `Locale.US` (`%.2f`).
- **AC-6.2.3** The generated CSV URI is shared via `FileProvider` (`text/csv`) with read permission granted.

---

### Epic 7: User Authentication & Account Isolation

Users can sign in with Google or use the application in local guest mode with
isolated per-account data.

#### User Story 7.1

As a user, I want to choose between Google Sign-In and Guest mode on launch so
that I can decide how my data is stored.

Tasks:
- Create `AuthScreen` welcome view.
- Option 1: "Prihlásiť sa cez Google" (Google Sign-In & Registration).
- Option 2: "Pokračovať bez prihlásenia" (Local Guest mode).
- Integrate Google Sign-In SDK launcher and `GoogleAccountPickerDialog` fallback (device accounts via `AccountManager` or manual Gmail entry).

Acceptance Criteria:
- **AC-7.1.1** When `currentUser == null`, app navigation starts on `Screen.Welcome` (`AuthScreen`); when a persisted session exists, navigation starts directly on `Screen.ExpenseList`.
- **AC-7.1.2** Selecting `"Pokračovať bez prihlásenia"` opens `ExpenseList` in local Guest mode (`userId = ""`) and pops `Welcome` from the back stack.
- **AC-7.1.3** Selecting `"Prihlásiť sa cez Google"` launches Google Sign-In and falls back to `GoogleAccountPickerDialog` if unavailable/cancelled; manual email entry rejects blank emails or inputs missing `@`.

#### User Story 7.2

As a user, I want my purchase records and statistics isolated to my account so
that each user has private data.

Tasks:
- Add `userId` field to `Expense` Room entity.
- Upgrade `AppDatabase` to version 2 with destructive migration fallback.
- Filter `ExpenseDao` queries by `userId`.
- Dynamically switch `ExpenseViewModel` flows via `flatMapLatest` when `currentUser` changes.
- Persist active user session metadata in `SharedPreferences` (`user_prefs`).

Acceptance Criteria:
- **AC-7.2.1** Expenses created while signed in store `userId = currentUser.id`; expenses created in Guest mode store `userId = ""`.
- **AC-7.2.2** `ExpenseDao` queries (`getExpensesByUser`, `getExpensesWithLocationByUser`) return only rows belonging to the active `userId` (including legacy null `userId` rows only for Guest mode).
- **AC-7.2.3** Changing `currentUser` triggers `flatMapLatest` in `ExpenseViewModel`, updating `allExpenses`, `filteredExpenses`, `categoryStats`, and `storeInsights` exclusively for that user, while persisting active user metadata in `user_prefs`.

#### User Story 7.3

As a user, I want to view my account details and sign out so that I can switch
accounts cleanly.

Tasks:
- Display a compact user avatar button in the `ExpenseListScreen` top bar.
- Open an account dialog showing user name, email, and Sign-In / Sign-Out actions.
- Clear saved session on sign-out and navigate back to `AuthScreen`.

Acceptance Criteria:
- **AC-7.3.1** The `ExpenseListScreen` top bar shows the signed-in user's profile photo or initial avatar, or a guest icon when `currentUser == null`.
- **AC-7.3.2** Tapping the avatar opens a modal displaying user display name, email/guest status, and `"Prihlásiť sa cez Google"` (for Guest) or `"Odhlásiť sa"` (for authenticated users).
- **AC-7.3.3** Tapping `"Odhlásiť sa"` calls `GoogleAuthHelper.signOut`, clears `user_prefs`, resets `currentUser = null`, and navigates back to `Screen.Welcome` clearing `ExpenseList` from the back stack.

---

## MVP

The ReceiptTracker MVP includes:

- Expense list management (add, edit, detail view, delete, full-text search).
- Date-grouped transactions, category filtering, and monthly/all-time totals.
- ML Kit OCR receipt scanning from camera and gallery.
- GPS location capture and OpenStreetMap store insight map.
- Category analytics with animated donut chart and period filters.
- Calendar day and date range filtering.
- PDF (with photo gallery) and CSV data export.
- Dual launch flow (Google Sign-In & Guest Mode) with per-user Room isolation.

## Non-Goals

The following features are currently outside the project scope:

- Multi-currency conversion rates.
- Automatic cloud backup or remote REST synchronization server.
- Shared household budgets or group expense splitting.
- Bank account SMS or Open Banking API auto-sync.

---

## Technology

### Mobile Application

- Android SDK (`compileSdk 34`, `minSdk 26`, `targetSdk 34`)
- Kotlin `2.0.21` (JVM target 17)
- Jetpack Compose (Compose BOM `2024.05.00`, Material 3, Edge-to-Edge)
- Compose Navigation (`2.7.7`) with bottom `NavigationBar`
- AndroidX Lifecycle `AndroidViewModel` & Kotlin `StateFlow` / Coroutines

### Local Data

- Room Database (`2.6.1`) backed by SQLite (`receipt_tracker_db`, schema v2)
- `SharedPreferences` (`user_prefs`) for active session metadata
- App-private internal storage (`filesDir/receipt_images`) and `cacheDir/exports` via `FileProvider`

### External Libraries & Device Services

- ML Kit Text Recognition (`play-services-mlkit-text-recognition:19.0.0`)
- Google Play Services Location (`play-services-location:21.2.0`)
- Google Sign-In & Credential Manager (`play-services-auth:21.2.0`, `androidx.credentials:1.3.0`, `googleid:1.1.1`)
- OpenStreetMap (`osmdroid-android:6.1.18`)
- Coil Compose (`2.6.0`) for image loading

---

## Implemented Scope

ReceiptTracker is feature-complete for the planned mobile application scope.

Implemented functionality includes:

- Local Room database (`AppDatabase` v2) with per-user `userId` isolation.
- Full expense CRUD with camera/gallery photo attachments and fullscreen photo viewer.
- On-device ML Kit receipt OCR processing (store name, total amount, and date detection).
- GPS location capture and interactive OpenStreetMap visualization (store clusters & individual pins).
- Scrollable analytics screen with KPI cards, animated donut chart, category breakdown bars, and period/month filters.
- Custom interactive calendar dialog with daily purchase indicators.
- Material 3 `DateRangePicker` integration.
- Multi-page A4 PDF report generation with embedded receipt thumbnails and UTF-8 BOM CSV export.
- Dual launch flow (Google Sign-In / device account picker & Guest mode) and TopBar account modal.
- Unified Light and Dark Material 3 emerald theme (`ReceiptTrackerTheme`) with consistent `CategoryStyle` icons and colors.

---

## Architecture Boundaries

Room (SQLite) is the single local runtime source of truth for all expenses.

- UI screens are stateless/reactive Compose views observing `StateFlow` streams exposed by `ExpenseViewModel`.
- `ExpenseRepository` mediates all database reads and writes through `ExpenseDao`.
- Hardware and platform integrations (`OcrHelper`, `LocationHelper`, `GoogleAuthHelper`, `ExportHelper`, `FileHelper`) are isolated as stateless helper objects in `sk.receipttracker.util`.
- Google Sign-In establishes local session identity (`userId`) for querying Room; there is no remote backend database or cloud sync layer.
- Photos remain stored in app-private internal storage and are only shared externally on explicit user export via scoped `FileProvider` URIs.

---

## Release Status

Current release configuration in `app/build.gradle.kts`:

- Version: `1.0`
- Android `versionCode`: `1`
- Application ID / Namespace: `sk.receipttracker`

Android debug APK artifacts are generated via Gradle:
`app/build/outputs/apk/debug/app-debug.apk`
