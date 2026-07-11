# Health & Nutrition Tracker — Requirements Document

**Project:** Full-Featured Android Health Application
**Version:** 1.3 (Draft)
**Date:** June 2026
**Target Platform:** Android (Phone)

---

## 1. Overview

A comprehensive personal health application for Android that automatically tracks physical activity, lets users log exercises and food intake (with a focus on Indian cuisine), calculates calories and nutritional values automatically, identifies daily nutritional deficiencies, and recommends alternative foods to close those gaps. The app keeps users engaged through scheduled morning and evening notifications.

**The app is fully offline-first:** all data is stored locally on the device, no account or internet connection is required, and the comprehensive Indian food and recipe database is bundled with the app. The bundled catalog has two clearly separated roles: a curated **healthy master list (500 dishes with recipes)** used to drive the recipe screens and deficiency-gap recommendations, and a much broader **real-world restaurant/menu catalog (1100 dishes, no recipes required)** used during food logging because users eat what they eat — not just the curated healthy list.

---

## 2. Goals & Objectives

- Give users a single dashboard for activity, exercise, and nutrition.
- Minimize manual effort: pull steps and distance automatically from the device.
- Work entirely offline with full data privacy — no servers, no accounts, no data leaving the device.
- Make food logging fast and accurate using dropdown-based entry with weight/volume inputs.
- Provide India-specific nutrition guidance, food suggestions, and easy recipes.
- Detect end-of-day nutritional deficiencies and suggest corrective foods.

---

## 3. Target Users

- Health-conscious individuals in India (primary).
- Users who want automated activity tracking with minimal manual input.
- Users following Indian diets (vegetarian, non-vegetarian, vegan, regional cuisines).
- Privacy-conscious users who prefer their health data to stay on their own device.

---

## 4. Functional Requirements

### 4.1 User Onboarding & Profile

- **FR-1.1** No registration or login required — a local on-device profile is created on first launch.
- **FR-1.2** Profile setup: name, age, gender, height, weight, activity level, dietary preference (veg / non-veg / vegan / eggetarian), allergies, health goals (weight loss / gain / maintenance / muscle building).
- **FR-1.3** Calculate and display BMI, BMR, and recommended daily calorie and macro/micronutrient targets based on profile (using ICMR-NIN recommended dietary allowances for Indian users).
- **FR-1.4** Profile editing at any time; recalculate targets on change.

### 4.2 Activity Tracking (Manual Entry — v1)

> **v1 scope note:** Automatic step/distance tracking via Health Connect / step-counter sensor was descoped for v1 in favour of a manual-entry model (lower permission surface, smaller attack surface, simpler UX, zero behind-the-back battery cost). Auto-tracking is candidate scope for v2 — see §8 Future Enhancements.

- **FR-2.1** Users can log a day's activity manually from the dashboard: a "Log activity" dialog accepts **steps**, with optional **distance (km)** and **active calories**. One row per date is upserted into `ActivityDaily`.
- **FR-2.2** When distance or active-calories fields are left blank, the app **auto-estimates them from steps × user weight** (avg stride length and a MET-based kcal-per-step factor) so users who only know their step count still see a complete picture.
- **FR-2.3** Display daily, weekly, and monthly trends for steps, distance, and active calories as charts on the dashboard.
- **FR-2.4** *(reserved — was background-sync; removed with auto-tracking).*
- **FR-2.5** Show calories burned from manually-entered steps/distance + any exercises logged via FR-3.x, derived from user weight.

### 4.3 Manual Exercise Logging

- **FR-3.1** Users can log exercises from a predefined list (walking, running, cycling, yoga, gym/strength training, swimming, skipping, sports such as cricket/badminton, etc.).
- **FR-3.2** Each entry captures: exercise type, duration, intensity (light/moderate/intense), and optional notes.
- **FR-3.3** Auto-calculate calories burned per exercise using MET values, duration, and user weight.
- **FR-3.4** Allow users to add custom exercise types.
- **FR-3.5** Edit/delete logged exercises for the current day; view history for past days.

### 4.4 Food Intake Logging

- **FR-4.1** Food entry via **dropdown/searchable list** of foods, organized by meal: Breakfast, Lunch, Snacks, Dinner, Other.
- **FR-4.2** **Bundled Indian food database — v1 scope: 500 high-frequency, healthy Indian dishes (the "master list")**, each with full nutritional data **and its recipe included**. Coverage spans regional cuisines (North Indian, South Indian, Bengali, Gujarati, Maharashtrian, Punjabi, Rajasthani, Kerala, Andhra/Telangana, Tamil, etc.), plus essential raw ingredients (grains, pulses, vegetables, fruits, dairy, eggs/meats, oils, nuts) needed for custom logging. Nutrition data based on **IFCT 2017 (Indian Food Composition Tables, ICMR-NIN)**; cooked-dish values derived from standard recipes using ingredient-level IFCT data. The database is versioned and designed to grow toward 3,000+ items through app updates. The full database ships inside the app — no internet required for search or logging.
- **FR-4.2.1** Indicative category breakdown for the 500 master dishes: breakfast items (idli, dosa, upma, poha, paratha, chilla, etc.) ~80; dals & legume dishes ~60; vegetable sabzis & curries ~100; rice & grain dishes ~50; rotis/breads & millets ~30; non-veg dishes (chicken, fish, egg, mutton — healthy preparations) ~60; salads, sprouts & raitas ~40; soups & beverages ~30; healthy snacks ~30; sweets in moderation (low-sugar/traditional) ~20. Final list to be validated by a nutritionist.
- **FR-4.2.2** **Bundled restaurant/menu catalog (1100 dishes)** in addition to the master 500: real-world Indian restaurant items users commonly order across regional cuisines and modern restaurant menus, plus everyday consumption items (teas, coffees, milk drinks, biscuits/cookies, cereals, fruits, snacks) — South Indian (Tiffin / Meals / Non-Veg / Curry / Chutney / Combo / Beverage), North Indian (Veg & Non-Veg Starter / Veg Sabzi / Veg & Paneer Gravy / Non-Veg Gravy / Dal / Combo / Thali / Beverage), Bengali, Gujarati, Maharashtrian, Punjabi, Rajasthani, Mughlai, Kashmiri, Goan, Assamese, Bihari, Odia, North-East, Indo-Chinese fusion, Chaat, Snack, Dessert, Bread, Rice, Soup, Wrap, Accompaniment, Beverage (Tea / Coffee / Milk / Juice / Shake), Cookie, Egg, Breakfast Cereal, Fruit, Seafood, Non-Veg Offal, and combo plates / thalis. Source file: `indian_restaurant_nutrition_1000.csv`. Each row carries per-serving kcal / carbs / protein / fat / fiber, parsed vitamins & minerals, and **pipe-separated regional aliases** (e.g., "sada dosa", "vengaya uttapam", "kori curry", "anda biryani meal") that are indexed in FTS so users searching local or transliterated names still hit the canonical row. Restaurant catalog rows occupy a separate ID range (offset from master IDs) so the two catalogs never collide. **Restaurant dishes do not ship with recipes** — they are intended for fast logging of food eaten out, not home cooking. The catalog is designed to grow further through app updates without schema changes.
- **FR-4.3** Quantity input by **weight (grams/kg)** for solids and **volume (ml/litres)** for liquids. Provide common household measures as shortcuts (1 katori, 1 roti, 1 cup, 1 glass) mapped to standard weights.
- **FR-4.4** Auto-calculate per entry and per day: calories, protein, carbohydrates, fats, fiber, and key micronutrients (iron, calcium, vitamin A, vitamin C, vitamin D, vitamin B12, folate, zinc, potassium, sodium).
- **FR-4.5** Edit/delete food entries; mark frequently eaten foods as favourites for quicker logging.
- **FR-4.6** Allow custom food creation with user-entered nutrition values.

### 4.5 Nutrition Suggestions & Recipes

- **FR-5.1** Daily Indian food suggestions tailored to the user's dietary preference and goals.
- **FR-5.2** **Every dish in the master food list (FR-4.2) includes its recipe** (bundled offline): ingredients with quantities, step-by-step instructions, prep/cook time, servings, difficulty level, and full nutritional breakdown per serving — viewable directly from the food's detail screen. Dishes from the restaurant catalog (FR-4.2.2) carry nutrition only and do not have recipe screens.
- **FR-5.3** Recipe filtering and browsing by meal type, cuisine/region, prep time, difficulty, and dietary preference.
- **FR-5.4** One-tap "Log this recipe" to add a recipe serving directly to the food diary.
- **FR-5.5** Recipe nutrition stays consistent with the food item's logged values (single source of truth — the recipe defines the dish's nutrition per serving).
- **FR-5.6** Content source documents: the master dish list is maintained in `dish_master_list.md` (500 dishes by category) and detailed recipes in `recipes_batch_XX.md` files (20 recipes per batch, fixed schema); the restaurant catalog is maintained in `indian_restaurant_nutrition_1000.csv`. Together they form the seed data for the bundled Room database.

### 4.6 Nutritional Deficiency Analysis

- **FR-6.1** At end of day (configurable time, default 9:00 PM), compute total intake of calories, macros, and micronutrients versus the user's ICMR-NIN-based daily targets.
- **FR-6.2** Display a deficiency report: nutrients below target, percentage achieved, and severity indicator.
- **FR-6.3** **Suggest alternate/additional Indian food items** rich in each deficient nutrient (e.g., low iron → spinach, ragi, dates, jaggery; low protein → dal, paneer, sprouts, eggs), respecting dietary preference and allergies. **Suggestions are drawn only from the curated healthy master list (FR-4.2)** and never from the restaurant catalog (FR-4.2.2) — restaurant dishes are for logging real consumption, not for nudging users toward them.
- **FR-6.4** Maintain weekly/monthly deficiency trends so users can see recurring gaps.
- **FR-6.5** Flag excess intake too (e.g., sodium, sugar, saturated fat above limits).

### 4.7 Notifications & Reminders

- **FR-7.1** **Morning notification** (default 7:00 AM, configurable): daily greeting, goal summary, and suggested plan for the day.
- **FR-7.2** **Evening reminder** (default 8:00 PM, configurable): prompt to update exercise and food details for the day.
- **FR-7.3** Optional meal-time reminders (breakfast/lunch/dinner) to log food immediately after eating.
- **FR-7.4** End-of-day deficiency report notification once analysis completes.
- **FR-7.5** All reminders user-configurable (enable/disable, time, frequency); implemented with AlarmManager/WorkManager and respecting Android 13+ notification permission (`POST_NOTIFICATIONS`).

### 4.8 Dashboard & Reports

- **FR-8.1** Home dashboard showing today's: steps, distance, calories consumed vs burned, water intake (optional), and nutrient progress rings/bars.
- **FR-8.2** Weekly and monthly reports with charts for activity, calories, and nutrient trends.
- **FR-8.3** Weight tracking: log body weight over time with a trend graph.
- **FR-8.4** Export data (CSV/PDF) for personal records or sharing with a dietician/doctor.
- **FR-8.5** Local backup & restore: export the full database to a backup file on device storage and restore it (important since there is no cloud sync — protects data across phone changes/resets).

---

## 5. Non-Functional Requirements

- **NFR-1 Performance:** App cold start under 3 seconds; food search across the database under 300 ms (indexed Room/FTS search); smooth 60 fps UI.
- **NFR-2 Fully Offline:** 100% of features work without internet. No backend, no account, no network calls. The entire bundled catalog — 500 master dishes + their recipes, plus 1100 restaurant-catalog dishes — ships inside the APK/AAB (target app size under 40 MB; recipe images compressed as WebP).
- **NFR-3 Security & Privacy:** All data stays on-device; database encrypted at rest (SQLCipher or EncryptedFile); no analytics or tracking SDKs that transmit data; option to wipe all data from within the app.
- **NFR-4 Battery Efficiency:** Background work must be battery-friendly (batched via WorkManager, no continuous GPS).
- **NFR-5 Usability:** Simple, clean Material Design 3 UI; logging a meal should take under 30 seconds; support for English initially, with architecture ready for Indian languages (Hindi, Tamil, etc.) later.
- **NFR-6 Compatibility:** Android 8.0 (API 26) and above; Health Connect features for Android 9+ where supported.
- **NFR-7 Maintainability:** Food/recipe database designed so new items can be added via app updates without schema migration pain (versioned seed database).
- **NFR-8 Accessibility:** Support TalkBack, large fonts, and adequate touch targets.

---

## 6. Technical Architecture (Proposed)

| Layer | Technology |
|---|---|
| Mobile App | Kotlin + Jetpack Compose (native Android) |
| Architecture | MVVM + Clean Architecture |
| Local Database | Room (SQLite) with FTS4/FTS5 full-text search — bundled food/recipe DB shipped as a prepackaged Room database, plus user logs |
| Encryption | SQLCipher / Jetpack Security (EncryptedSharedPreferences) |
| Activity Data | Manual entry into Room (v1). Health Connect / `TYPE_STEP_COUNTER` deferred to v2. |
| Background Tasks | WorkManager, AlarmManager (exact reminders) |
| Notifications | Android Notification API (channels per reminder type) |
| Charts | Vico or MPAndroidChart |
| Dependency Injection | Hilt |
| Backup/Restore | Local file export/import (SAF — Storage Access Framework) |

### Required Permissions
- `POST_NOTIFICATIONS` — reminders (Android 13+)
- `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` — precise reminder times
- `RECEIVE_BOOT_COMPLETED` — re-arm reminder alarms after device reboot
- `WAKE_LOCK` — let reminder alarms wake the device

*Note: No `INTERNET` permission required — a strong, verifiable privacy signal for users. v1 also does not declare `ACTIVITY_RECOGNITION` or any Health Connect read permissions, since activity tracking is manual-entry only (see FR-2).*

---

## 7. Data Model (High Level)

- **User**: id, profile details, goals, dietary preference, allergies, targets
- **ActivityRecord**: date, steps, distance, calories burned
- **ExerciseLog**: date, type, duration, intensity, calories
- **FoodItem**: name, category, cuisine/region, unit type (g/ml), nutrition per 100 g/ml and per standard serving, veg/non-veg flag, aliases (space-separated synonyms for FTS), optional link to its Recipe. IDs are partitioned by source: master 1–500, user-created custom 10000+, restaurant-catalog 20000+.
- **FoodLog**: date, meal, food item, quantity, computed nutrition
- **Recipe**: linked food item, ingredients with quantities, steps, prep/cook time, servings, difficulty, nutrition per serving, image
- **DeficiencyReport**: date, nutrient, target, actual, % achieved, suggested foods
- **WeightLog**: date, weight

---

## 8. Future Enhancements (Out of Scope for v1)

- **Automatic step / distance tracking** via Health Connect + `TYPE_STEP_COUNTER` sensor + WorkManager periodic sync (originally FR-2.1 / 2.2 / 2.4 — descoped for v1, see FR-2 v1 scope note)
- Water intake tracking and reminders
- Optional cloud backup/sync (if ever desired later)
- Screen time tracking
- Wearable (smartwatch/band) integration
- Sleep tracking
- AI-based food recognition from photos (on-device ML)
- Barcode scanning for packaged foods
- Multi-language support (Hindi, Tamil, Telugu, etc.)

---

## 9. Assumptions & Constraints

- Step/distance accuracy depends on device sensors; the app is not a medical device, and a disclaimer will be shown.
- Nutrition values are estimates based on standard food composition tables; cooked-food values vary by preparation.
- Bundling the 500-dish database with compressed WebP recipe images keeps app size manageable; nutrition and recipe text data is only a few MB.
- Cooked-dish nutrition values are derived from each dish's standard recipe using ingredient-level IFCT 2017 data; actual values vary by home preparation, and a disclaimer will be shown.
- Curating, writing, and validating 500 recipes with nutrition data is a significant content effort and should run as a parallel workstream alongside development, ideally reviewed by a qualified nutritionist.
- The restaurant catalog (FR-4.2.2) ships pre-parsed at first launch via a separate version key — editing `indian_restaurant_nutrition_1000.csv` requires bumping that version constant so the ingester re-upserts on the next app launch.
- Since there is no cloud sync, data lives only on the device — the local backup/restore feature (FR-8.5) is the user's safeguard against data loss when switching phones.
- v1 targets Android phones only (no tablet/Wear OS optimization).

---

## 10. Success Metrics

- 70%+ of active users log food at least once daily.
- Evening reminder → log conversion rate above 40%.
- Day-7 retention above 30%.
- Crash-free sessions above 99.5%.
