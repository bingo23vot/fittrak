package com.healthcon.data.repository

import com.healthcon.data.dao.FoodLogDao
import com.healthcon.data.entity.FoodItem
import com.healthcon.data.entity.FoodLog
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FoodLogRepository @Inject constructor(
    private val foodLogDao: FoodLogDao,
) {
    fun byDate(date: LocalDate): Flow<List<FoodLog>> = foodLogDao.byDate(date)

    fun byDateWithName(date: LocalDate): Flow<List<FoodLogDao.LogWithName>> =
        foodLogDao.byDateWithName(date)

    fun totalsForDate(date: LocalDate): Flow<FoodLogDao.DailyTotals> = foodLogDao.totalsForDate(date)

    suspend fun microTotalsForDate(date: LocalDate): FoodLogDao.MicroTotals =
        foodLogDao.microTotalsForDate(date)

    suspend fun byId(id: Long): FoodLog? = foodLogDao.byId(id)

    suspend fun log(
        foodItem: FoodItem,
        quantityGrams: Float,
        meal: String,
        date: LocalDate = LocalDate.now(),
        now: Instant = Instant.now(),
    ): Long {
        require(quantityGrams > 0f) { "Quantity must be positive" }
        val factor = factor(quantityGrams, foodItem.standardServingGrams)
        return foodLogDao.insert(
            FoodLog(
                date = date,
                meal = meal,
                food_item_id = foodItem.id,
                quantityGrams = quantityGrams,
                kcal = foodItem.kcal * factor,
                proteinG = foodItem.proteinG * factor,
                carbsG = foodItem.carbsG * factor,
                fatG = foodItem.fatG * factor,
                fiberG = foodItem.fiberG * factor,
                loggedAt = now,
            )
        )
    }

    /** Edit an existing log row — recomputes the macro snapshot from the new quantity. */
    suspend fun edit(existing: FoodLog, foodItem: FoodItem, quantityGrams: Float, meal: String) {
        require(quantityGrams > 0f) { "Quantity must be positive" }
        val factor = factor(quantityGrams, foodItem.standardServingGrams)
        foodLogDao.update(
            existing.copy(
                meal = meal,
                quantityGrams = quantityGrams,
                kcal = foodItem.kcal * factor,
                proteinG = foodItem.proteinG * factor,
                carbsG = foodItem.carbsG * factor,
                fatG = foodItem.fatG * factor,
                fiberG = foodItem.fiberG * factor,
            )
        )
    }

    suspend fun delete(log: FoodLog) = foodLogDao.delete(log)

    fun dailyMacroRange(from: LocalDate, to: LocalDate): Flow<List<FoodLogDao.DailyByDate>> =
        foodLogDao.dailyMacroRange(from, to)

    private fun factor(quantity: Float, serving: Float) = quantity / serving.coerceAtLeast(0.0001f)
}
