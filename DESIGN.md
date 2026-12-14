# ReceiptTracker — System Architecture & UI/UX Design

This document describes the software architecture, state management pipeline, navigation graph, storage layout, and Material 3 design system of **ReceiptTracker** (`sk.receipttracker`).

For functional specifications and business rules, see [SPEC.md](SPEC.md). For epics, user stories, and acceptance criteria, see [project.md](project.md).

---

## 1. Architecture Overview

ReceiptTracker uses a reactive **MVVM (Model–View–ViewModel) + Repository** architecture built around Jetpack Compose and Kotlin Coroutines / `StateFlow`. Room (SQLite) serves as the single local source of truth.

```mermaid
flowchart TD
    UI["Jetpack Compose Screens & Dialogs\n(Auth, ExpenseList, AddEdit, Detail, Analytics, Map)"]
    VM["ExpenseViewModel\n(StateFlow pipelines, filter state, user session)"]
    Logic["Domain & Pure Helpers\n(Filtering, Analytics, StoreInsights, DayGrouping, Calendar)"]
    Repo["ExpenseRepository"]
    DAO["ExpenseDao (Room Flows & Suspend Queries)"]
    DB[("AppDatabase (SQLite: receipt_tracker_db v2)")]
    Prefs[("SharedPreferences: user_prefs")]
    Files[("App Storage: filesDir/receipt_images & cacheDir/exports")]
    Utils["Platform Helpers\n(OcrHelper, LocationHelper, GoogleAuthHelper, ExportHelper, FileHelper)"]

    UI -->|Observes StateFlow| VM
    UI -->|User Intents| VM
    VM --> Logic
    VM --> Repo
    VM --> Prefs
    VM --> Utils
    Repo --> DAO
    DAO --> DB
    Utils --> Files
```

### Package Organization (`app/src/main/java/sk/receipttracker/`)

| Package | Components | Responsibility |
|---|---|---|
| `sk.receipttracker` | `MainActivity`, `Screen`, `ReceiptTrackerApp` | Edge-to-edge host activity, `NavHost`, bottom navigation bar |
| `data.model` | `Expense`, `StoreInsight`, `UserAccount` | Room entity, derived store aggregate, session identity model |
| `data.local` | `AppDatabase`, `ExpenseDao` | Room singleton (v2) and SQL queries scoped by `userId` |
| `data.repository` | `ExpenseRepository` | Clean abstraction mediating DAO reads and writes |
| `ui.viewmodel` | `ExpenseViewModel`, `AnalyticsPeriod`, `CategoryStat`, pure logic helpers | Reactive state pipelines (`flatMapLatest`, `combine`), CRUD orchestration |
| `ui.theme` | `Color`, `Theme`, `Type`, `CategoryStyle` | Light/Dark Emerald Material 3 palettes, typography scale, category visuals |
| `ui.components` | `ExpenseCalendarDialog`, `GoogleAccountPickerDialog` | Reusable modal components and calendar grid logic |
| `ui.screens` | `AuthScreen`, `ExpenseListScreen`, `AddEditExpenseScreen`, `ExpenseDetailScreen`, `AnalyticsScreen`, `MapScreen` | Screen-level composables and local UI state |
| `util` | `OcrHelper`, `LocationHelper`, `GoogleAuthHelper`, `ExportHelper`, `FileHelper` | Stateless hardware, ML Kit, auth, file I/O, PDF/CSV export helpers |

---

## 2. State Management & Reactive Data Flow

`ExpenseViewModel` extends `AndroidViewModel` and coordinates reactive streams using `SharingStarted.WhileSubscribed(5000)`:

```mermaid
flowchart LR
    User["_currentUser: MutableStateFlow<UserAccount?>"]
    Raw["allExpenses & expensesWithLocation\n(flatMapLatest by userId)"]
    Filters["Filter States\n(_selectedCategory, _searchQuery, _dateRange,\n_selectedDateMillis, _isCurrentMonthOnly)"]
    Period["Analytics States\n(_analyticsPeriod, _analyticsMonth)"]

    User -->|flatMapLatest| Raw
    Raw --> Filters --> Filtered["filteredExpenses & totalSpent"]
    Raw --> Cats["allCategories"]
    Raw --> Insights["storeInsights"]
    Raw --> Period --> Stats["categoryStats, periodTotalSpent, periodExpenseCount"]
```

Key design choices:
- **Dynamic Account Switching**: `_currentUser.flatMapLatest { ... }` guarantees that signing in or signing out immediately re-subscribes `allExpenses` and `expensesWithLocation` to the active `userId` without recreating the `ViewModel` or `NavHost`.
- **Mutual Exclusivity of Day vs Range Filters**: Selecting a specific calendar day clears `_dateRange`; applying a custom date range clears `_selectedDateMillis`. Monthly restriction (`_isCurrentMonthOnly`) is automatically bypassed whenever either explicit date filter is active.
- **Unidirectional Flow**: UI screens collect `StateFlow` via `collectAsState()` and delegate all mutations, OCR calls, GPS fetches, and file exports back to `ExpenseViewModel`.

---

## 3. Navigation Architecture

Navigation is managed by Jetpack Compose Navigation (`rememberNavController()` + `NavHost`) in `MainActivity.kt`.

```mermaid
stateDiagram-v2
    [*] --> Welcome: currentUser == null
    [*] --> ExpenseList: currentUser != null

    Welcome --> ExpenseList: Guest or Google Sign-In\n(popUpTo Welcome inclusive)
    ExpenseList --> Welcome: Sign Out\n(popUpTo ExpenseList inclusive)

    ExpenseList --> AddExpense: FAB / Empty CTA
    ExpenseList --> ExpenseDetail: Tap Expense Card
    ExpenseList --> EditExpense: Card Overflow Menu -> Upraviť
    ExpenseDetail --> EditExpense: TopBar Edit Action

    ExpenseList --> Analytics: Bottom Nav (Štatistiky)
    ExpenseList --> Map: Bottom Nav (Mapa)
    Analytics --> ExpenseList: Bottom Nav (Výdavky)
    Map --> ExpenseList: Bottom Nav (Výdavky)
```

### Routes & Bottom Navigation Behavior

| Route Pattern | Screen | Arguments | Bottom Bar Visible |
|---|---|---|---|
| `welcome` | `AuthScreen` | — | No |
| `expense_list` | `ExpenseListScreen` | — | Yes (`Výdavky`) |
| `analytics` | `AnalyticsScreen` | — | Yes (`Štatistiky`) |
| `map` | `MapScreen` | — | Yes (`Mapa`) |
| `add_expense` | `AddEditExpenseScreen` | — | No |
| `edit_expense/{expenseId}` | `AddEditExpenseScreen` | `expenseId: Long` (`NavType.LongType`) | No |
| `expense_detail/{expenseId}` | `ExpenseDetailScreen` | `expenseId: Long` (`NavType.LongType`) | No |

Bottom navigation items use `popUpTo(Screen.ExpenseList.route) { saveState = true }`, `launchSingleTop = true`, and `restoreState = true` so switching among **Výdavky**, **Štatistiky**, and **Mapa** preserves tab state without duplicating back-stack entries.

---

## 4. Database & Storage Design

### SQLite Schema (`AppDatabase` v2)

```sql
CREATE TABLE expenses (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    title TEXT NOT NULL,
    amount REAL NOT NULL,
    category TEXT NOT NULL,
    date INTEGER NOT NULL,
    photoPath TEXT,
    latitude REAL,
    longitude REAL,
    note TEXT NOT NULL,
    userId TEXT NOT NULL
);
```

- **Guest Scoping Compatibility**: `ExpenseDao.getExpensesByUser` uses `WHERE userId = :userId OR (:userId = '' AND userId IS NULL)` to cleanly cover guest-mode records alongside authenticated accounts.
- **Storage Partitioning**:
  - Receipt images are stored under `context.filesDir/receipt_images/` so they survive cache clears and are deleted explicitly when an expense is removed.
  - Export artifacts (`Vydavky_*.csv`, `Vydavky_Report_*.pdf`) are written under `context.cacheDir/exports/` and shared via temporary URI grants (`FileProvider` `sk.receipttracker.fileprovider`).

---

## 5. UI/UX & Visual Design System

### 5.1 Color Palette (`Color.kt` & `Theme.kt`)

ReceiptTracker uses a unified **Emerald Fintech** Material 3 color system with `dynamicColor = false` so brand identity remains consistent across Android versions, paired with automatic Light/Dark system bar icon contrast via `WindowCompat.getInsetsController`.

| Role | Light Mode Hex | Dark Mode Hex | Usage |
|---|---|---|---|
| `primary` | `#057A55` (`EmeraldPrimary`) | `#34D399` (`DarkPrimary`) | Primary buttons, active filters, FAB, highlights |
| `onPrimary` | `#FFFFFF` | `#003824` | Text/icons on primary containers |
| `primaryContainer` | `#D7F5E9` | `#064E3B` | Badge backgrounds, icon pills, OCR suggestion card |
| `secondary` | `#2B5B6C` (`SlateSecondary`) | `#7DD3FC` (`DarkSecondary`) | Secondary KPI badges, CSV export icon |
| `tertiary` | `#0E7490` (`AmberTertiary`) | `#67E8F9` (`DarkTertiary`) | Tertiary accents |
| `background` | `#F5F7F6` (`LightBackground`) | `#0D1311` (`DarkBackground`) | Screen canvas |
| `surface` | `#FFFFFF` (`LightSurface`) | `#151D1A` (`DarkSurface`) | Cards, dialogs, bottom navigation bar |
| `surfaceVariant` | `#EBF0ED` | `#1F2A26` | Secondary containers, track rings, pills |
| `outlineVariant` | `#E2E8E5` | `#28342F` | Subtle `1.dp` card borders |
| `error` | `#D9383A` | `#F87171` | Destructive actions, weekend calendar headers |
| Hero Gradient | `#046C4E` -> `#059669` | `#046C4E` -> `#059669` | `HeroSpendingCard` & app logo tile |

### 5.2 Typography (`Type.kt`)

Uses `FontFamily.Default` with bold display numerals and high-legibility hierarchy:
- `headlineLarge`: `30.sp` ExtraBold (`-0.5.sp` tracking) — Brand hero title
- `headlineMedium`: `24.sp` Bold (`-0.3.sp` tracking)
- `headlineSmall`: `20.sp` Bold (`-0.2.sp` tracking) — Detail hero title
- `titleLarge`: `20.sp` Bold — TopBar titles, KPI numbers
- `titleMedium`: `16.sp` SemiBold — Card headers, expense amounts
- `titleSmall`: `14.sp` SemiBold — Expense titles, section titles
- `bodyLarge` / `bodyMedium` / `bodySmall`: `16.sp` / `14.sp` / `12.sp` Regular
- `labelMedium` / `labelSmall`: `12.sp` SemiBold / `11.sp` Medium — Filter pills, date headers, metadata

### 5.3 Category Visual System (`CategoryStyle.kt`)

Every category maps deterministically to an icon, foreground accent color, and soft container tint:

| Category | Accent Color | Container Color | Material Rounded Icon |
|---|---|---|---|
| `Jedlo` | `#059669` | `#D1FAE5` | `Icons.Rounded.Restaurant` |
| `Doprava` | `#2563EB` | `#DBEAFE` | `Icons.Rounded.DirectionsCar` |
| `Bývanie` / `Byvanie` | `#D97706` | `#FEF3C7` | `Icons.Rounded.Home` |
| `Zábava` / `Zabava` | `#9333EA` | `#F3E8FF` | `Icons.Rounded.ConfirmationNumber` |
| `Zdravie` | `#DC2626` | `#FEE2E2` | `Icons.Rounded.MedicalServices` |
| `Nákupy` / `Nakupy` | `#DB2777` | `#FCE7F3` | `Icons.Rounded.ShoppingBag` |
| `Iné` / `Ine` | `#475569` | `#E2E8F0` | `Icons.Rounded.MoreHoriz` |
| Custom Categories | Deterministic `fallbackColors[abs(normalized.hashCode()) % 8]` | `color.copy(alpha = 0.14f)` | `Icons.Rounded.Category` |

### 5.4 Screen & Component Layout Design

1. **`AuthScreen`**: Ambient top gradient wash, `88.dp` rounded logo badge, 3 feature mini-badges (`OCR bločkov`, `Štatistiky`, `Mapa nákupov`), and an elevated auth card separating `"Prihlásiť sa cez Google"` and `"Pokračovať bez prihlásenia"`.
2. **`ExpenseListScreen`**:
   - Collapsible inline TopBar search field + Export trigger (`PDF` / `CSV` selector dialog) + user avatar/guest badge modal.
   - `HeroSpendingCard`: Gradient summary card with period toggle (`Tento mesiac ▾` / `Všetko ▾`), large EUR total, receipt count pill, and quick-action filter chips (`Kalendár`, `Obdobie`) that morph into active dismissible white chips when set.
   - Horizontal `CategoryFilterRow` (`Všetky` + dynamic categories).
   - Date-grouped `LazyColumn` (`Dnes`, `Včera`, `d. MMMM yyyy`) with `ExpenseListItem` cards (`48.dp` thumbnail or category badge, metadata dot + time + GPS pin, bold EUR amount, overflow menu).
3. **`AddEditExpenseScreen`**:
   - Three `FormSectionCard` sections (`20.dp` rounded, `1.dp` border): **Pokladničný blok a OCR**, **Údaje o nákupe**, **Poloha a poznámka**.
   - Sticky elevated bottom bar with full-width primary save CTA (`54.dp`).
4. **`ExpenseDetailScreen`**:
   - Centered hero card with `56.dp` category badge, title, category pill, `34.sp` EUR total, and timestamp; optional note card; receipt preview card opening a dark fullscreen modal; optional GPS card with `"Otvoriť v Mapách"`.
5. **`AnalyticsScreen`**:
   - `SingleChoiceSegmentedButtonRow` (`Všetko`, `Tento mesiac`, `Vybrať mesiac`), optional prev/next month bar, 2-column KPI row (`Celkom`, `Nákupy`), animated `DonutChart` (`750ms` sweep animation, `4°` segment gaps, rounded stroke caps, center total), and `CategoryStatItem` cards with `6.dp` linear progress bars.
6. **`MapScreen`**:
   - Full-bleed `osmdroid` `MapView` overlaid with a floating top pill switcher (`Obchody` / `Všetky bločky`), custom circular emerald cluster badges (`132×132` px canvas with outer glow, white stroke, visit count, and rounded EUR sum), and animated bottom `StoreInsightCard`.

---

## 6. Architectural Trade-Offs & Evolution Path

| Decision | Current Implementation | Trade-Off & Future Evolution |
|---|---|---|
| Local-only SQLite + `SharedPreferences` | Fast, offline-first, zero backend cost | `userId` isolation works on-device; cloud sync would require backend auth tokens & sync queue |
| `fallbackToDestructiveMigration()` in Room v2 | Simple development iteration | Production upgrades preserving user history should introduce explicit `Migration(2, 3)` scripts |
| OpenStreetMap (`osmdroid`) | No Google Maps API key or billing required | Requires network for tile downloads (`MAPNIK`); offline tile caching could be pre-bundled |
| Dual Auth (Google Sign-In + `AccountManager`/email fallback) | Works on emulators/devices without Play Services or SHA-1 OAuth client config | Fallback emails create local profile namespaces (`google_<email>`) rather than OAuth-verified sessions |
| Pure helper extraction alongside `object` utilities | Preserves existing lightweight singleton helpers without DI boilerplate | Enables fast JVM unit testing of filtering, analytics, grouping, OCR parsing, and CSV formatting |
