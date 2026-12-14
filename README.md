<div align="center">

# ReceiptTracker

### Scan receipts. Track spending. Map every purchase.

Offline-first personal expense and receipt manager for Android.

Digitize paper receipts with on-device OCR, organize spending by category and date,
visualize store locations on an interactive map, and export PDF/CSV reports.

<br/>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" />
  <img src="https://img.shields.io/badge/Android-Min_SDK_26-3DDC84?style=flat-square&logo=android&logoColor=white" />
  <img src="https://img.shields.io/badge/Room-SQLite-003B57?style=flat-square&logo=sqlite&logoColor=white" />
  <img src="https://img.shields.io/badge/ML_Kit-OCR-FF6F00?style=flat-square&logo=google&logoColor=white" />
  <img src="https://img.shields.io/badge/OpenStreetMap-osmdroid-7EBC6F?style=flat-square&logo=openstreetmap&logoColor=white" />
</p>

</div>

---

## Project documentation

<p align="center">
  <b>Initiative • Epics • User Stories • Acceptance Criteria • Specification • Design</b>
</p>

| Document | Description |
| --- | --- |
| 🧭 [project.md](project.md) | Initiative, epics, user stories, acceptance criteria, MVP, non-goals, and project scope |
| 📋 [SPEC.md](SPEC.md) | Functional & technical specification, data schemas, business rules, and verification criteria |
| 🎨 [DESIGN.md](DESIGN.md) | MVVM architecture, state pipelines, navigation graph, and Material 3 UI/UX design |
| 🧪 [tests/](tests/README.md) | Unit tests, manual test plan, and mapping of every acceptance criterion to its test |

`README.md`, `project.md`, `SPEC.md`, and `DESIGN.md` describe the checked-in implementation in this repository rather than a speculative roadmap.

---

## Key Features

- **Modern Material 3 UI & Bottom Navigation**: Unified emerald fintech theme (Light & Dark modes) with three primary tabs (**Výdavky**, **Štatistiky**, **Mapa**) and edge-to-edge layout.
- **Chronological Expense List & Filtering**: Date-grouped purchase feed (`Dnes`, `Včera`, full dates with daily totals), hero spending summary card, full-text search across titles and notes, custom category chips with consistent icons/colors, monthly/all-time toggle, interactive calendar dialog, and date-range picker.
- **On-Device OCR Receipt Scanning**: Capture receipts with the camera or import from gallery and extract store names, total amounts, and dates via Google ML Kit Text Recognition.
- **Interactive Store Map**: Tag expenses with GPS coordinates and inspect spending aggregated by store (`StoreInsight`) or as individual receipt markers on OpenStreetMap (`osmdroid`).
- **Category Analytics**: Animated donut chart, KPI summary cards, and category breakdown progress bars filterable by **All Time**, **This Month**, or **Specific Month**.
- **Receipt Detail & Fullscreen Preview**: Inspect full expense metadata, notes, map deep-links (`geo:` intent), and zoomable fullscreen receipt images.
- **PDF & CSV Reporting**: Generate multi-page A4 PDF reports with summary tables and embedded receipt photo galleries, or UTF-8 BOM CSV exports ready for Excel and Google Sheets.
- **Google Sign-In & Local Guest Mode**: Choose Google authentication (with device account picker fallback) or local guest mode, with per-user `userId` data isolation in Room.

---

## Development

### Prerequisites

- **JDK**: Java 17 or 21 (Gradle 8.13 + AGP 8.13.2 require JVM 11+; `compileOptions` / `jvmTarget` target Java 17)
- **Android SDK**: `compileSdk 34`, `minSdk 26`, `targetSdk 34`
- **Build tool**: Gradle Wrapper (`./gradlew` / `.\gradlew.bat`)

### Build & Install

Clone the repository and build the debug APK:

```sh
./gradlew assembleDebug
```

On Windows PowerShell (if your default system `JAVA_HOME` is older than JDK 17):

```powershell
$env:JAVA_HOME = "C:\Path\To\jdk-21"
.\gradlew.bat assembleDebug
```

Install directly to a connected Android device or emulator via ADB:

```sh
./gradlew installDebug
```

### Share / Sideload APK on another Device

1. Build or locate the debug APK at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

2. Transfer `app-debug.apk` to the target Android phone (for example via USB, Google Drive, Telegram, or Email).
3. Open the `.apk` file on the device, allow installation from unknown sources if prompted, and tap **Install**.

---

## Android Identity

Current application identity from [`app/build.gradle.kts`](app/build.gradle.kts) and [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml):

```text
ReceiptTracker 1.0
versionCode: 1
applicationId: sk.receipttracker
minSdk: 26 | targetSdk: 34 | compileSdk: 34
```

---

## Project Structure

```text
Mobilne/
│
├── .github/workflows/
│   └── android-ci.yml         # CI: unit tests + debug build on every push / PR
│
├── app/
│   ├── build.gradle.kts       # test sources point to ../tests/unit
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/sk/receipttracker/
│       │   ├── MainActivity.kt
│       │   ├── data/
│       │   │   ├── local/         # AppDatabase (Room v2), ExpenseDao
│       │   │   ├── model/         # Expense, StoreInsight, UserAccount
│       │   │   └── repository/    # ExpenseRepository
│       │   ├── ui/
│       │   │   ├── components/    # ExpenseCalendarDialog, GoogleAccountPickerDialog
│       │   │   ├── screens/       # Auth, ExpenseList, AddEdit, Detail, Analytics, Map
│       │   │   ├── theme/         # Color, Theme, Type, CategoryStyle
│       │   │   └── viewmodel/     # ExpenseViewModel
│       │   └── util/              # OcrHelper, ExportHelper, FileHelper, LocationHelper, GoogleAuthHelper
│       └── res/
│           ├── values/            # colors.xml, strings.xml, themes.xml
│           └── xml/               # file_paths.xml, backup_rules.xml, data_extraction_rules.xml
│
├── tests/
│   ├── README.md              # how to run tests + acceptance criterion → test mapping
│   ├── unit/sk/receipttracker/ # JVM unit tests (JUnit 4), mirror the main packages
│   └── manual/                # manual device test plan (camera, OCR, GPS, map, sign-in, export)
│
├── gradle/
│   └── libs.versions.toml
├── build.gradle.kts
├── gradle.properties
├── CLAUDE.md                  # project rules for Claude Code
├── project.md                 # problem, users, epics, stories, numbered acceptance criteria
├── SPEC.md                    # functional & technical specification
├── DESIGN.md                  # architecture, navigation, DB schema, UI design
└── README.md
```

---

## Security & Data Handling

ReceiptTracker follows local-first privacy and Android storage practices:

- All expense records are stored locally in the app's private SQLite database (`receipt_tracker_db` via Room).
- Records are scoped by `userId` (`""` for Guest mode or the signed-in Google account ID).
- Active Google account metadata is cached in private `SharedPreferences` (`user_prefs`); no passwords are collected or stored by the app.
- Captured receipt photos are saved inside app-private internal storage (`context.filesDir/receipt_images`).
- Camera capture and PDF/CSV file sharing use a scoped `FileProvider` (`sk.receipttracker.fileprovider`) defined in [`file_paths.xml`](app/src/main/res/xml/file_paths.xml) with temporary read/write URI grants.
- Local configuration and build outputs (`local.properties`, `app/build/`, `.gradle/`) are excluded from Git in [`.gitignore`](.gitignore).

---

## External Services & Libraries

### Google ML Kit Text Recognition

Used on-device (`play-services-mlkit-text-recognition:19.0.0`) for:

- Extracting raw receipt text from captured or gallery images
- Matching known Slovak retail/fuel/pharmacy store names or header candidates
- Parsing total amounts (`SPOLU`, `CELKOM`, `K ÚHRADE`, `SUMA`, `TOTAL`, or largest price fallback) and receipt dates

### Google Play Services Location & Auth

Used for:

- On-demand GPS coordinate retrieval (`play-services-location:21.2.0`) when logging purchases
- Google Sign-In (`play-services-auth:21.2.0`, `androidx.credentials`) with a local device Google account picker fallback (`AccountManager`)

### OpenStreetMap (`osmdroid`)

Used for:

- Rendering interactive street map tiles (`TileSourceFactory.MAPNIK`) without requiring a Google Maps API key
- Displaying custom store cluster markers (`count` + total spent) and individual receipt pins

---

## Project Status

### Implemented functionality

ReceiptTracker uses Room (SQLite) as the single local runtime source of truth, exposed reactively via Kotlin `StateFlow` in `ExpenseViewModel`. The UI is localized in Slovak (`sk`) with Light and Dark Material 3 themes.

| Feature | Status |
|---|:---:|
| Expense List & Date Grouping | ✅ |
| Add / Edit / Delete Expenses | ✅ |
| Custom Categories & Category Styles | ✅ |
| Full-Text Search | ✅ |
| Calendar Day & Date Range Filters | ✅ |
| Camera & Gallery Receipt Photos | ✅ |
| ML Kit OCR Receipt Parsing | ✅ |
| Fullscreen Receipt Photo Viewer | ✅ |
| GPS Location Tagging | ✅ |
| OpenStreetMap Store Insights & Pins | ✅ |
| Category Donut Chart & Analytics | ✅ |
| PDF Report (with Photo Gallery) | ✅ |
| CSV Export (UTF-8 BOM) | ✅ |
| Google Sign-In & Guest Mode | ✅ |
| Per-User Database Isolation | ✅ |
| Light & Dark Material 3 Theme | ✅ |

---

## How to Verify

Run the Gradle verification tasks from the project root:

```sh
./gradlew compileDebugKotlin
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

On Windows PowerShell:

```powershell
.\gradlew.bat compileDebugKotlin --offline --no-daemon
.\gradlew.bat assembleDebug --offline --no-daemon
.\gradlew.bat testDebugUnitTest --offline --no-daemon
```

The unit tests live in [`tests/unit/`](tests/unit/sk/receipttracker); after a run the HTML report is at `app/build/reports/tests/testDebugUnitTest/index.html`. [tests/README.md](tests/README.md) shows which test verifies each acceptance criterion.

> **Note**: Camera capture, ML Kit OCR, GPS hardware fixes, Google Sign-In flows, and OpenStreetMap tile loading require testing on a physical Android device or emulator with Google Play Services and internet access (for map tiles). Follow the [manual test plan](tests/manual/manual-test-plan.md).

---

## Known Limitations

- `AppDatabase` currently uses `fallbackToDestructiveMigration()` rather than explicit Room `Migration` scripts.
- Currency formatting is fixed to Euro (`€`) with no multi-currency conversion.
- OCR store and total detection heuristics (`OcrHelper`) are tailored primarily for Slovak receipt layouts.
- PDF photo attachment gallery embeds up to 6 receipt thumbnails per export (`expensesWithPhotos.take(6)`).
- Application data is stored locally on-device with no remote cloud synchronization backend.
- UI copy is currently in Slovak only.

---

## Future Improvements

Potential next steps for future iterations:

- ☁️ Cloud backup and multi-device synchronization
- 💱 Multi-currency support and exchange-rate conversion
- 🗄️ Explicit Room database schema migrations
- 🌍 Multi-language localization (`sk`, `en`, `uk`, `ru`)
- 🧾 Recurring expenses and monthly budget alerts
- 🧪 Expanded unit and Compose UI instrumentation test coverage

---

<div align="center">

### ReceiptTracker

**Scan receipts. Track spending. Map every purchase.**

</div>
