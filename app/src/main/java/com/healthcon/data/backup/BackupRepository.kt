package com.healthcon.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.healthcon.data.dao.ActivityDao
import com.healthcon.data.dao.FavouriteDao
import com.healthcon.data.dao.FoodItemDao
import com.healthcon.data.dao.FoodLogDao
import com.healthcon.data.dao.UserDao
import com.healthcon.data.db.HealthconDatabase
import com.healthcon.data.entity.ActivityDaily
import com.healthcon.data.entity.ExerciseLog
import com.healthcon.data.entity.Favourite
import com.healthcon.data.entity.FoodItem
import com.healthcon.data.entity.FoodLog
import com.healthcon.data.entity.User
import com.healthcon.data.entity.WeightLog
import com.healthcon.domain.TargetCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exports all user-owned data to a JSON file (FR-8.5) and restores it.
 *
 * Restore replaces existing user-owned tables transactionally. The bundled food/recipe catalog
 * is left intact; only user-created custom foods are wiped and re-inserted.
 */
@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: HealthconDatabase,
    private val userDao: UserDao,
    private val foodLogDao: FoodLogDao,
    private val activityDao: ActivityDao,
    private val foodItemDao: FoodItemDao,
    private val favouriteDao: FavouriteDao,
) {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    suspend fun export(uri: Uri): Result<Int> = runCatching {
        val bundle = BackupBundle(
            user = userDao.get()?.toBackup(),
            foodLogs = foodLogDao.all().map { it.toBackup() },
            exerciseLogs = activityDao.allExercise().map { it.toBackup() },
            activityDaily = activityDao.allDaily().map { it.toBackup() },
            weightLogs = activityDao.allWeight().map { it.toBackup() },
            customFoods = foodItemDao.allCustom().map { it.toBackup() },
            favourites = favouriteDao.all().map { it.toBackup() },
        )
        context.contentResolver.openOutputStream(uri, "w")?.use { os: OutputStream ->
            os.write(json.encodeToString(BackupBundle.serializer(), bundle).toByteArray())
        } ?: error("Unable to open backup URI for writing")
        bundle.foodLogs.size + bundle.exerciseLogs.size + bundle.weightLogs.size +
                bundle.activityDaily.size + bundle.customFoods.size + bundle.favourites.size
    }

    suspend fun restore(uri: Uri): Result<Int> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            ?: error("Unable to open backup URI for reading")
        val bundle = json.decodeFromString(BackupBundle.serializer(), text)

        db.withTransaction {
            foodLogDao.deleteAll()
            activityDao.deleteAllExercise()
            activityDao.deleteAllDaily()
            activityDao.deleteAllWeight()
            favouriteDao.deleteAll()
            foodItemDao.deleteAllCustom()

            bundle.user?.let { u ->
                val recomputed = TargetCalculator.forProfile(
                    name = u.name, ageYears = u.ageYears, gender = u.gender,
                    heightCm = u.heightCm, weightKg = u.weightKg,
                    activityLevel = u.activityLevel, dietPreference = u.dietPreference,
                    allergies = u.allergies, goal = u.goal,
                    now = Instant.ofEpochMilli(u.updatedAtMillis),
                ).copy(createdAt = Instant.ofEpochMilli(u.createdAtMillis))
                userDao.upsert(recomputed)
            }
            if (bundle.customFoods.isNotEmpty()) {
                foodItemDao.upsertAll(
                    bundle.customFoods.map {
                        FoodItem(
                            id = it.id, name = it.name, category = it.category, cuisine = it.cuisine,
                            diet = it.diet, unitType = it.unitType,
                            standardServingLabel = it.standardServingLabel,
                            standardServingGrams = it.standardServingGrams,
                            kcal = it.kcal, proteinG = it.proteinG, carbsG = it.carbsG,
                            fatG = it.fatG, fiberG = it.fiberG,
                            ironMg = it.ironMg, calciumMg = it.calciumMg, vitAUg = it.vitAUg,
                            vitCMg = it.vitCMg, vitDUg = it.vitDUg, vitB12Ug = it.vitB12Ug,
                            folateUg = it.folateUg, zincMg = it.zincMg,
                            potassiumMg = it.potassiumMg, sodiumMg = it.sodiumMg,
                            allergens = it.allergens, isUserCustom = true,
                        )
                    }
                )
            }
            foodLogDao.insertAll(bundle.foodLogs.map {
                FoodLog(
                    date = LocalDate.ofEpochDay(it.dateEpochDay),
                    meal = it.meal, food_item_id = it.foodItemId, quantityGrams = it.quantityGrams,
                    kcal = it.kcal, proteinG = it.proteinG, carbsG = it.carbsG, fatG = it.fatG, fiberG = it.fiberG,
                    loggedAt = Instant.ofEpochMilli(it.loggedAtMillis),
                )
            })
            activityDao.insertAllExercise(bundle.exerciseLogs.map {
                ExerciseLog(
                    date = LocalDate.ofEpochDay(it.dateEpochDay),
                    type = it.type, durationMin = it.durationMin, intensity = it.intensity,
                    kcalBurned = it.kcalBurned, notes = it.notes,
                    loggedAt = Instant.ofEpochMilli(it.loggedAtMillis),
                )
            })
            activityDao.upsertAllDaily(bundle.activityDaily.map {
                ActivityDaily(
                    date = LocalDate.ofEpochDay(it.dateEpochDay),
                    steps = it.steps, distanceMeters = it.distanceMeters,
                    activeKcal = it.activeKcal, source = it.source,
                    lastSyncedAt = Instant.ofEpochMilli(it.lastSyncedAtMillis),
                )
            })
            activityDao.upsertAllWeight(bundle.weightLogs.map {
                WeightLog(
                    date = LocalDate.ofEpochDay(it.dateEpochDay),
                    weightKg = it.weightKg,
                    loggedAt = Instant.ofEpochMilli(it.loggedAtMillis),
                )
            })
            favouriteDao.insertAll(bundle.favourites.map {
                Favourite(food_item_id = it.foodItemId, addedAt = Instant.ofEpochMilli(it.addedAtMillis))
            })
        }
        bundle.foodLogs.size + bundle.exerciseLogs.size + bundle.weightLogs.size +
                bundle.activityDaily.size + bundle.customFoods.size + bundle.favourites.size
    }
}
