package com.healthcon.data.backup

import com.healthcon.data.entity.ActivityDaily
import com.healthcon.data.entity.ExerciseLog
import com.healthcon.data.entity.Favourite
import com.healthcon.data.entity.FoodItem
import com.healthcon.data.entity.FoodLog
import com.healthcon.data.entity.User
import com.healthcon.data.entity.WeightLog
import kotlinx.serialization.Serializable
import java.time.Instant

/**
 * Self-contained, human-readable backup of all user-owned data (FR-8.5).
 * Excludes the bundled food/recipe catalog — that is reseeded from JSON on first launch.
 * Includes user-defined custom foods and favourites.
 */
@Serializable
data class BackupBundle(
    val schemaVersion: Int = SCHEMA_VERSION,
    val createdAtMillis: Long = Instant.now().toEpochMilli(),

    val user: BackupUser?,
    val foodLogs: List<BackupFoodLog>,
    val exerciseLogs: List<BackupExerciseLog>,
    val activityDaily: List<BackupActivityDaily>,
    val weightLogs: List<BackupWeightLog>,
    val customFoods: List<BackupFoodItem>,
    val favourites: List<BackupFavourite>,
) {
    companion object {
        const val SCHEMA_VERSION = 1
    }
}

@Serializable data class BackupUser(
    val name: String, val ageYears: Int, val gender: String,
    val heightCm: Float, val weightKg: Float,
    val activityLevel: String, val dietPreference: String,
    val allergies: String, val goal: String,
    val createdAtMillis: Long, val updatedAtMillis: Long,
)

@Serializable data class BackupFoodLog(
    val dateEpochDay: Long, val meal: String, val foodItemId: Int,
    val quantityGrams: Float,
    val kcal: Float, val proteinG: Float, val carbsG: Float, val fatG: Float, val fiberG: Float,
    val loggedAtMillis: Long,
)

@Serializable data class BackupExerciseLog(
    val dateEpochDay: Long, val type: String, val durationMin: Int,
    val intensity: String, val kcalBurned: Float, val notes: String?,
    val loggedAtMillis: Long,
)

@Serializable data class BackupActivityDaily(
    val dateEpochDay: Long, val steps: Int, val distanceMeters: Float,
    val activeKcal: Float, val source: String, val lastSyncedAtMillis: Long,
)

@Serializable data class BackupWeightLog(
    val dateEpochDay: Long, val weightKg: Float, val loggedAtMillis: Long,
)

@Serializable data class BackupFoodItem(
    val id: Int, val name: String, val category: String, val cuisine: String, val diet: String,
    val unitType: String, val standardServingLabel: String, val standardServingGrams: Float,
    val kcal: Float, val proteinG: Float, val carbsG: Float, val fatG: Float, val fiberG: Float,
    val ironMg: Float?, val calciumMg: Float?, val vitAUg: Float?, val vitCMg: Float?,
    val vitDUg: Float?, val vitB12Ug: Float?, val folateUg: Float?, val zincMg: Float?,
    val potassiumMg: Float?, val sodiumMg: Float?, val allergens: String,
)

@Serializable data class BackupFavourite(val foodItemId: Int, val addedAtMillis: Long)

// --- Converters ---

internal fun User.toBackup() = BackupUser(
    name = name, ageYears = ageYears, gender = gender, heightCm = heightCm, weightKg = weightKg,
    activityLevel = activityLevel, dietPreference = dietPreference, allergies = allergies, goal = goal,
    createdAtMillis = createdAt.toEpochMilli(), updatedAtMillis = updatedAt.toEpochMilli(),
)

internal fun FoodLog.toBackup() = BackupFoodLog(
    dateEpochDay = date.toEpochDay(), meal = meal, foodItemId = food_item_id,
    quantityGrams = quantityGrams,
    kcal = kcal, proteinG = proteinG, carbsG = carbsG, fatG = fatG, fiberG = fiberG,
    loggedAtMillis = loggedAt.toEpochMilli(),
)

internal fun ExerciseLog.toBackup() = BackupExerciseLog(
    dateEpochDay = date.toEpochDay(), type = type, durationMin = durationMin,
    intensity = intensity, kcalBurned = kcalBurned, notes = notes,
    loggedAtMillis = loggedAt.toEpochMilli(),
)

internal fun ActivityDaily.toBackup() = BackupActivityDaily(
    dateEpochDay = date.toEpochDay(), steps = steps, distanceMeters = distanceMeters,
    activeKcal = activeKcal, source = source, lastSyncedAtMillis = lastSyncedAt.toEpochMilli(),
)

internal fun WeightLog.toBackup() = BackupWeightLog(
    dateEpochDay = date.toEpochDay(), weightKg = weightKg, loggedAtMillis = loggedAt.toEpochMilli(),
)

internal fun FoodItem.toBackup() = BackupFoodItem(
    id = id, name = name, category = category, cuisine = cuisine, diet = diet,
    unitType = unitType, standardServingLabel = standardServingLabel,
    standardServingGrams = standardServingGrams,
    kcal = kcal, proteinG = proteinG, carbsG = carbsG, fatG = fatG, fiberG = fiberG,
    ironMg = ironMg, calciumMg = calciumMg, vitAUg = vitAUg, vitCMg = vitCMg,
    vitDUg = vitDUg, vitB12Ug = vitB12Ug, folateUg = folateUg, zincMg = zincMg,
    potassiumMg = potassiumMg, sodiumMg = sodiumMg, allergens = allergens,
)

internal fun Favourite.toBackup() = BackupFavourite(
    foodItemId = food_item_id, addedAtMillis = addedAt.toEpochMilli(),
)
