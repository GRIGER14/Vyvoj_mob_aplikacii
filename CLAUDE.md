# ReceiptTracker — project rules for Claude Code

Native Android app (Kotlin, Jetpack Compose, Room) for tracking expenses and scanning receipts.

## Documents

| File | What it holds |
| --- | --- |
| [project.md](project.md) | Problem, target users, epics, user stories, numbered acceptance criteria (`AC-x.y.z`), MVP, non-goals |
| [SPEC.md](SPEC.md) | Functional and technical specification, data schemas, business rules |
| [DESIGN.md](DESIGN.md) | Architecture, state management, navigation, database schema, UI design |
| [tests/README.md](tests/README.md) | How to run the tests and which test verifies each acceptance criterion |

## Rules

- Do not change project.md, SPEC.md or DESIGN.md unless asked.
- New behaviour needs an acceptance criterion in project.md, plus a unit test or a manual step in
  [tests/manual/manual-test-plan.md](tests/manual/manual-test-plan.md), and an updated mapping in tests/README.md.

## Code

- Package `sk.receipttracker`. Layers: `data` (model, local Room, repository) → `ui.viewmodel` → `ui.screens` / `ui.components`; platform helpers in `util`.
- Keep logic that should be JVM-testable in pure Kotlin without Android types (like `ui/viewmodel/ExpenseLogic.kt`).
- UI text is in Slovak.
- Amounts are `Double` in EUR; dates are epoch milliseconds (`Long`).
- No network access except Google Sign-In and OpenStreetMap tiles.
- Any Room schema change needs a version bump in `AppDatabase`.

## Tests

- Unit tests are in `tests/unit/`, mirroring the main packages (wired via `sourceSets` in `app/build.gradle.kts`).
- Mark every test with `// Verifies: AC-x.y.z (see project.md)` directly above `@Test`.
- Never skip, disable or delete a failing test to make the build pass; fix the cause.

## Commands

```sh
./gradlew testDebugUnitTest   # unit tests
./gradlew assembleDebug       # debug APK
```

Requires JDK 17 or 21 (Gradle 8.13 does not run on JDK 25).

## Git

- `.idea/`, `.kotlin/`, `build/` and `local.properties` are ignored; do not commit them.
- Work on branches and merge through pull requests; CI (`.github/workflows/android-ci.yml`) must be green.
