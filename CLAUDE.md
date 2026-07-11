# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this repository is

An **offline-first Android health & nutrition tracker** with a bundled 500-dish Indian-cuisine database. Native Kotlin + Jetpack Compose, Room (FTS-backed search), Hilt, Health Connect, WorkManager — no internet permission, no backend, no accounts.

The original markdown content (`requirements.md`, `dish_master_list.md`, `recipes_batch_*.md`) **is still the canonical source for food/recipe data** — the parser at `tools/seed-parser` converts it into `app/src/main/assets/seed/seed_bundle.json`, which `SeedLoader` ingests into Room on first launch.

## Common commands

```powershell
# First-time setup: materialize Gradle wrapper jar (one-off; commit `gradle/wrapper/gradle-wrapper.jar` after).
# Easiest path: open the project in Android Studio — it generates the jar on first sync.
# Alternative if Gradle is installed locally: `gradle wrapper`
#
# JDK 17 is required (project pins `jvmToolchain(17)`). The `org.gradle.toolchains.foojay-resolver-convention`
# plugin in settings.gradle.kts will auto-download an Adoptium JDK 17 the first time, no manual install needed.
# The Gradle daemon itself must also run on JDK 17 — pinned via `org.gradle.java.home` in gradle.properties
# (KSP/Room throws "unexpected jvm signature V" if the daemon is on JDK 21 while compile targets 17).

# Build
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease

# Static analysis & tests
.\gradlew.bat lint
.\gradlew.bat :app:lintDebug
.\gradlew.bat test                       # unit tests (JVM)
.\gradlew.bat :app:testDebugUnitTest --tests "com.healthcon.domain.TargetCalculatorTest"
.\gradlew.bat connectedDebugAndroidTest  # instrumented tests (needs emulator/device)

# Regenerate the bundled food/recipe seed from the markdown source
.\gradlew.bat :tools:seed-parser:buildSeed

# Install on a connected device
.\gradlew.bat installDebug
```

`local.properties` (not committed) must point at the Android SDK, e.g.
`sdk.dir=C\:\\Users\\Admin\\AppData\\Local\\Android\\Sdk`.

## High-level architecture

The app is a **single Gradle module** (`:app`) plus a **JVM tooling module** (`:tools:seed-parser`).

```
:app                              MVVM + Clean Architecture
 ├── data
 │   ├── entity      Room @Entity classes (FoodItem, Recipe + ingredients/steps, User, FoodLog,
 │   │              ActivityDaily, ExerciseLog, WeightLog) + FoodItemFts (FTS4 shadow)
 │   ├── dao         DAOs returning Flow where reactive
 │   ├── db          HealthconDatabase + TypeConverters (LocalDate ↔ epochDay, Instant ↔ millis)
 │   └── seed        SeedLoader (reads assets/seed JSON on first launch) + SeedDto
 ├── domain          Pure-Kotlin business logic — TargetCalculator (BMR → TDEE → ICMR-NIN targets)
 ├── di              Hilt @Module bindings (DatabaseModule, AppModule)
 └── ui              Compose UI. Top-level destinations live under ui/<feature>/ with a single
                     entry-point Composable per feature. HealthconApp.kt hosts the Scaffold +
                     NavigationBar + NavHost.

:tools:seed-parser   Standalone JVM Kotlin app. Parses dish_master_list.md + recipes_batch_*.md
                     into seed_bundle.json. Heuristic parser — see "Seed parser" below.
```

### Data flow

1. **First launch** → `HealthconApplication.onCreate()` kicks off `SeedLoader.loadIfNeeded()` on a background scope.
2. SeedLoader reads `assets/seed/seed_bundle.json` and upserts into Room. Idempotent: short-circuits when the bundled `version` ≤ the installed version stored in DataStore. The FTS shadow updates automatically via Room-generated triggers (since `FoodItemFts.contentEntity = FoodItem`).
3. At runtime, **Room is the single source of truth**. The JSON is only the install/upgrade payload.

### Seed parser (`:tools:seed-parser`)

The markdown was written by humans, not machines. The parser handles two formats:
- **Batch 01** uses a long-form layout (`**Category:** … | **Cuisine:** …` then separate `**Ingredients**` / `**Method**` / `**Nutrition per serving (…):**` sections).
- **Batches 02–17** use a compressed inline layout (`**Cat | Cuisine | Diet | Difficulty | prep | cook | serves | allergens**` then prose mixing ingredients and method).

The parser is **best-effort**: it cleanly extracts id, name, category, cuisine, diet, allergens, macros, and (where present) micronutrients. Ingredients and steps are also extracted for all three markdown formats — batch 01 long-form via `**Ingredients**` / `**Method**` section headers, batches 02–16 via `**Ingredients:**` / `**Method:**` inline prefixes (semicolon-separated ingredients, numbered method steps), and batch 17 by splitting the mid-line `**...**` metadata close from the trailing prose. Batch 01 uses positional 1–20 numbering instead of master-list IDs; the parser remaps each batch-01 header to its master ID via name lookup (logging each remap). All 500 master dishes now resolve to a recipe. If you edit a recipe's nutrition line, metadata header, or ingredients/method prose, re-run `:tools:seed-parser:buildSeed` and commit the regenerated `seed_bundle.json`.

### Single sources of truth

- **Dish IDs (1–500)** in `dish_master_list.md` are stable and become Room primary keys. Never renumber.
- **Per-serving kcal** in a recipe must match the figure in `dish_master_list.md` (FR-5.5).
- **Category counts** (Breakfast 80 / Dal 60 / Sabzi 100 / Rice 50 / Roti 30 / NonVeg 60 / Salad 40 / Soup 30 / Snack 30 / Sweet 20 — total 500) come from FR-4.2.1 and are contractual. Changing them is a requirements change.
- **Standard servings** are defined at the top of `dish_master_list.md` (katori 150 g, rice plate 200 g, soup/beverage 200 ml, etc.). Nutrition is per these unless a recipe explicitly states otherwise.

### Restaurant catalog (separate from the master 500)

`assets/seed/restaurant_nutrition.csv` is a second catalog of **1100 real-world Indian restaurant dishes** spanning ~50 categories across all major regional cuisines (South Indian, North Indian, Bengali, Gujarati, Maharashtrian, Punjabi, Rajasthani, Mughlai, Kashmiri, Goan, Assamese, Bihari, Odia, North-East, Indo-Chinese fusion, Chaat, Combo / Thali plates, etc.) plus everyday consumption items (teas, coffees, milk drinks, biscuits/cookies, breakfast cereals, fruits, snacks). It is ingested by `RestaurantSeedIngester` from `SeedLoader.loadIfNeeded()` with its own `KEY_RESTAURANT_VERSION` DataStore key.

- **ID range**: `20000 + csv_id` (so 20001–21100) to keep them out of the 1–500 master and 10000+ custom ranges.
- **FoodSuggester is scoped to `id <= 500`** at the DAO layer so deficiency recommendations come only from the curated healthy master list, not the restaurant catalog. The two catalogs have distinct roles: master = healthy recommendations / recipes, restaurant catalog = "what users actually eat" / logging-only.
- **FTS search returns both** — restaurant rows are searchable by their pipe-separated `keywords` (stored as space-separated `aliases`), so "vengaya uttapam" or "kori gassi" resolve.
- **Restaurant dishes do not have recipes** — the `recipe` table holds rows for `id < 20000` only.
- **CSV parsing is RFC-4180-aware** (`splitCsvRow` in `RestaurantSeedIngester.kt`) — some dish names contain commas (`"Tea (milk, no sugar)"`); a naive `split(',')` would misalign those rows.
- If you edit the CSV, bump `RESTAURANT_BUNDLE_VERSION` in `SeedLoader.kt` so the ingester re-upserts on next launch.

## Conventions

- **No `INTERNET` permission.** Deliberate — verifiable privacy signal (NFR-2). Anything that needs the network is wrong for v1.
- **Min SDK 26, target SDK 35, JVM target 17.** Compose BOM pins UI versions; bump the BOM, not individual ui-* artifacts.
- **Hilt + KSP** for DI/codegen — no kapt.
- **Snapshotted nutrition in FoodLog.** When the user logs food, snapshot the macros into the log row so later edits to the catalog don't rewrite history.
- **MVVM + Compose.** Each top-level destination owns its ViewModel; pure-domain logic (e.g. `TargetCalculator`) is Android-free so it can be unit-tested without a device.
- **kotlinx.serialization** for JSON; **DataStore** for prefs. No Gson/Moshi/SharedPreferences.
- **FTS search** uses `food_item_fts MATCH :query`. Callers should append `*` for prefix search ("idli*"), not pass raw user input — sanitize at the repository layer.

## Implemented so far

- Data layer (Room + FTS), seed pipeline, `TargetCalculator`, theme, bottom-nav scaffold.
- **Onboarding (FR-1.x):** single-scroll form → TargetCalculator → `User` row. `HealthconAppViewModel` gates: no user → `OnboardingScreen`, otherwise main scaffold.
- **Profile editing (FR-1.4):** `ProfileScreen` + `ProfileViewModel` lets the user edit demographics, activity level, and goal; targets are recomputed via `TargetCalculator` on save.
- **Food logging (FR-4.x):** `TodayFoodScreen` (per-meal grouping, daily totals, delete) → FAB → `FoodSearchScreen` (debounced FTS) → `LogFoodScreen` (quantity + meal chip + nutrition preview) → snapshot into `FoodLog`. Default meal is time-of-day inferred. The Today list uses a joined query (`FoodLogDao.byDateWithName`) so it shows dish names, not IDs.
- **Favourites + custom food (FR-4.5, FR-4.6):** `Favourite` entity + `FavouriteDao`/`FavouriteRepository`; star/unstar from search; `CustomFoodScreen` lets the user create user-scoped `FoodItem` rows.
- **Recipe detail (FR-5.x):** `RecipeDetailScreen` + `RecipeDetailViewModel` shows ingredients, method, and per-serving nutrition; "Log this recipe" jumps into `LogFoodScreen`.
- **Exercise logging (FR-3.x):** `ExerciseScreen` + `ExerciseViewModel` over `ExerciseCatalog` (MET table) → kcal estimated from MET × weight × duration → `ExerciseLog`.
- **Activity entry (FR-2.x):** manual only — user logs steps (+ optional distance / active kcal) via a dialog on the dashboard; `ActivityRepository.logActivity` writes one `ActivityDaily` row per date, auto-estimating distance/kcal from steps × weight when fields are left blank. Health Connect, the step-counter sensor, and the periodic sync worker were removed (requirements.md FR-2.1–2.4 are still in the spec doc but no longer reflect implemented behavior).
- **Reminders (FR-7.x):** `ReminderScheduler` schedules morning/evening/deficiency `AlarmManager` reminders, `BootReceiver` reinstates them on boot, `ReminderReceiver` posts the notifications.
- **Deficiency analysis (FR-6.x):** `DeficiencyAnalyzer` + `FoodSuggester` compute end-of-day shortfalls and propose dishes; surfaced via `DeficiencyScreen`.
- **Dashboard (FR-8.x):** `DashboardScreen` shows weekly kcal/macros/steps/weight using plain Compose drawing (Vico 2.0-beta API is unstable; dep stays in `libs.versions.toml` for later).
- **Local backup/restore (FR-8.5):** `BackupRepository` writes/reads a `BackupBundle` JSON via SAF (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`).

## Still to build

- **SQLCipher encryption at rest (NFR-3)** — deliberately deferred; migrating an existing unencrypted Room DB to a SQLCipher-keyed one is the highest-risk single item. Pick this up only on explicit ask.
- **Instrumented tests** — only JVM unit tests exist for pure-domain logic (`TargetCalculatorTest`). DAO/migration tests against an in-memory Room would harden the data layer.
- **Clock injection for testability** — `LocalDate.now()` / `Instant.now()` are called inline in several ViewModels; an injected `Clock` would make date-bounded logic unit-testable.
