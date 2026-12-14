# Tests

All tests for ReceiptTracker live in this folder.

| Folder | What it contains | How it runs |
| --- | --- | --- |
| [`unit/`](unit/sk/receipttracker) | JVM unit tests (JUnit 4 + `kotlinx-coroutines-test`): 8 test classes, 24 tests | `./gradlew testDebugUnitTest` — wired as the `test` source set via `sourceSets` in [`app/build.gradle.kts`](../app/build.gradle.kts) |
| [`manual/`](manual/manual-test-plan.md) | Manual device test plan for what a JVM test cannot reach: camera, ML Kit OCR, GPS, Google Sign-In, OpenStreetMap, ShareSheet export | On a phone or emulator, by hand |

Every acceptance criterion in [`../project.md`](../project.md) has an ID such as `AC-1.1.3`
(User Story 1.1, third criterion). Each unit test is marked with a comment directly above it:

```kotlin
// Verifies: AC-1.1.1 (see project.md)
@Test
fun groupExpensesByDay_labelsTodayYesterdayAndOlderDatesInDescendingOrder() { ... }
```

## Running the tests

```sh
./gradlew testDebugUnitTest   # 24 JVM unit tests
./gradlew assembleDebug       # debug APK
```

On Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

- Needs **JDK 17 or 21**. Gradle 8.13 fails on JDK 25; set `JAVA_HOME` to JDK 17/21 if needed.
- HTML report: `app/build/reports/tests/testDebugUnitTest/index.html`.
- The same commands run in CI on every push and pull request: [`.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml).

## Unit test layout

The test packages mirror the main code in `app/src/main/java/sk/receipttracker/`.

| Test class | Code under test | Criteria |
| --- | --- | --- |
| [`data/model/ExpenseTest`](unit/sk/receipttracker/data/model/ExpenseTest.kt) | `Expense` model (formatting, default categories, defaults) | AC-1.1.2, AC-1.1.4, AC-7.2.1 |
| [`data/repository/ExpenseRepositoryTest`](unit/sk/receipttracker/data/repository/ExpenseRepositoryTest.kt) | `ExpenseRepository` over an in-memory `ExpenseDao` fake | AC-1.1.3, AC-1.1.5, AC-1.3.3, AC-3.2.2, AC-3.2.3, AC-7.2.1, AC-7.2.2 |
| [`ui/components/CalendarGridTest`](unit/sk/receipttracker/ui/components/CalendarGridTest.kt) | Calendar grid generation for `ExpenseCalendarDialog` | AC-5.1.1, AC-5.1.2 |
| [`ui/screens/ExpenseGroupingTest`](unit/sk/receipttracker/ui/screens/ExpenseGroupingTest.kt) | `groupExpensesByDay` | AC-1.1.1 |
| [`ui/viewmodel/ExpenseLogicTest`](unit/sk/receipttracker/ui/viewmodel/ExpenseLogicTest.kt) | `ExpenseLogic.kt` (filtering, categories, analytics, store insights, validation) | AC-1.1.3, AC-1.1.4, AC-1.2.1, AC-1.2.2, AC-1.2.3, AC-1.3.1, AC-3.2.2, AC-4.1.1, AC-4.1.2, AC-4.1.3, AC-4.2.1, AC-4.2.3, AC-5.1.3, AC-5.2.1, AC-5.2.2 |
| [`util/AuthAndThemeTest`](unit/sk/receipttracker/util/AuthAndThemeTest.kt) | `GoogleAuthHelper` fallback user, `CategoryStyle` | AC-1.1.2, AC-7.1.3 |
| [`util/ExportHelperTest`](unit/sk/receipttracker/util/ExportHelperTest.kt) | `ExportHelper` CSV bytes | AC-6.2.2 |
| [`util/OcrHelperTest`](unit/sk/receipttracker/util/OcrHelperTest.kt) | `OcrHelper` receipt text parsing | AC-2.1.2, AC-2.1.3, AC-2.1.4 |

## Acceptance criteria traceability

`–` means the criterion depends on Android UI or hardware and is verified only by the manual plan.

| AC | Short description | Unit test | Manual |
| --- | --- | --- | --- |
| AC-1.1.1 | Expenses grouped by day (`Dnes`, `Včera`, date) with daily sums | ExpenseGroupingTest | M-01 |
| AC-1.1.2 | Expense row: photo or category badge, time, amount `%.2f €`, menu | ExpenseTest, AuthAndThemeTest | M-01 |
| AC-1.1.3 | Case-insensitive search in title and note | ExpenseLogicTest, ExpenseRepositoryTest | M-02 |
| AC-1.1.4 | Category pills filter; custom categories, `Iné` last | ExpenseLogicTest, ExpenseTest | M-02 |
| AC-1.1.5 | Delete removes expense and its photo file | ExpenseRepositoryTest | M-03 |
| AC-1.2.1 | Current month shown by default | ExpenseLogicTest | M-04 |
| AC-1.2.2 | `Tento mesiac` / `Všetko` toggle updates total and count | ExpenseLogicTest | M-04 |
| AC-1.2.3 | Day / range filter hides the period toggle | ExpenseLogicTest | M-04 |
| AC-1.3.1 | Blank title or invalid amount is rejected | ExpenseLogicTest | M-05 |
| AC-1.3.2 | Photo from camera or gallery, preview, remove | – | M-06 |
| AC-1.3.3 | Edit mode pre-fills all fields | ExpenseRepositoryTest | M-07 |
| AC-1.3.4 | Detail screen: badge, amount, note, GPS, photo, delete | – | M-07 |
| AC-2.1.1 | Missing image file calls `onError`, no crash | – | M-08 |
| AC-2.1.2 | Known store or first valid header line detected | OcrHelperTest | M-08 |
| AC-2.1.3 | Total from keyword line, else max price fallback | OcrHelperTest | M-08 |
| AC-2.1.4 | Receipt date detected | OcrHelperTest | M-08 |
| AC-2.2.1 | `ML Kit analyzuje bloček...` progress shown | – | M-08 |
| AC-2.2.2 | Suggestion card with `Použiť údaje` | – | M-08 |
| AC-2.2.3 | `Použiť údaje` fills fields; re-scan available | – | M-08 |
| AC-3.1.1 | Location permissions requested for a new expense | – | M-09 |
| AC-3.1.2 | GPS fix shown with 5 decimals | – | M-09 |
| AC-3.1.3 | Manual GPS refresh; denied GPS does not block saving | – | M-09 |
| AC-3.2.1 | OSM map opens in `Obchody` mode | – | M-10 |
| AC-3.2.2 | Store insights grouped by trimmed name, sorted by total | ExpenseLogicTest, ExpenseRepositoryTest | M-10 |
| AC-3.2.3 | Marker tap shows `StoreInsightCard`; no-location prompt | ExpenseRepositoryTest | M-10 |
| AC-4.1.1 | KPI cards: period total and count | ExpenseLogicTest | M-11 |
| AC-4.1.2 | Category stats with exact percentages, sorted | ExpenseLogicTest | M-11 |
| AC-4.1.3 | Empty state for a period with no spending | ExpenseLogicTest | M-11 |
| AC-4.2.1 | `Všetko` / `Tento mesiac` / `Vybrať mesiac` switch | ExpenseLogicTest | M-11 |
| AC-4.2.2 | Month picker dialog and prev/next month bar | – | M-11 |
| AC-4.2.3 | Stats recalculate on period/month change | ExpenseLogicTest | M-11 |
| AC-5.1.1 | Monday-first calendar grid with month navigation | CalendarGridTest | M-12 |
| AC-5.1.2 | Day dot / receipt icon indicators, today outlined | CalendarGridTest | M-12 |
| AC-5.1.3 | Selecting a day filters the list and shows a chip | ExpenseLogicTest | M-12 |
| AC-5.2.1 | Date range set to start 00:00 – end 23:59:59.999 | ExpenseLogicTest | M-13 |
| AC-5.2.2 | List filtered to the date range | ExpenseLogicTest | M-13 |
| AC-5.2.3 | Range chip `dd.MM.yyyy – dd.MM.yyyy` with clear | – | M-13 |
| AC-6.1.1 | PDF export with no expenses shows a message | – | M-14 |
| AC-6.1.2 | Multi-page A4 PDF with table and up to 6 photos | – | M-14 |
| AC-6.1.3 | PDF shared via FileProvider and ShareSheet | – | M-14 |
| AC-6.2.1 | CSV export with no expenses shows a message | – | M-15 |
| AC-6.2.2 | CSV: UTF-8 BOM, header, sanitized rows, `Locale.US` amounts | ExportHelperTest | M-15 |
| AC-6.2.3 | CSV shared via FileProvider (`text/csv`) | – | M-15 |
| AC-7.1.1 | Start on Welcome without a session, on list with one | – | M-16 |
| AC-7.1.2 | Guest mode opens the list with `userId = ""` | – | M-16 |
| AC-7.1.3 | Google Sign-In with account picker fallback, email check | AuthAndThemeTest | M-16 |
| AC-7.2.1 | Expenses store the active `userId` | ExpenseRepositoryTest, ExpenseTest | M-17 |
| AC-7.2.2 | Queries return only the active user's rows | ExpenseRepositoryTest | M-17 |
| AC-7.2.3 | Switching user reloads all data for that user | – | M-17 |
| AC-7.3.1 | Top bar avatar or guest icon | – | M-18 |
| AC-7.3.2 | Account dialog with sign-in / `Odhlásiť sa` | – | M-18 |
| AC-7.3.3 | Sign-out clears session and returns to Welcome | – | M-18 |

**52 acceptance criteria, 29 covered by unit tests (fully or for their logic), and all 52 covered by the manual plan.**
