package com.healthcon.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.healthcon.data.entity.FoodLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface FoodLogDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: FoodLog): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<FoodLog>)

    @Update suspend fun update(log: FoodLog)
    @Delete  suspend fun delete(log: FoodLog)

    @Query("SELECT * FROM food_log WHERE id = :id LIMIT 1")
    suspend fun byId(id: Long): FoodLog?

    @Query("SELECT * FROM food_log")
    suspend fun all(): List<FoodLog>

    /** Sums macros per date in a range, for trends. */
    @Query(
        """
        SELECT date,
               COALESCE(SUM(kcal),     0) AS kcal,
               COALESCE(SUM(proteinG), 0) AS proteinG,
               COALESCE(SUM(carbsG),   0) AS carbsG,
               COALESCE(SUM(fatG),     0) AS fatG,
               COALESCE(SUM(fiberG),   0) AS fiberG
        FROM food_log
        WHERE date BETWEEN :from AND :to
        GROUP BY date
        ORDER BY date
        """
    )
    fun dailyMacroRange(from: LocalDate, to: LocalDate): Flow<List<DailyByDate>>

    data class DailyByDate(
        val date: LocalDate,
        val kcal: Float,
        val proteinG: Float,
        val carbsG: Float,
        val fatG: Float,
        val fiberG: Float,
    )

    @Query("DELETE FROM food_log")
    suspend fun deleteAll()

    @Query("SELECT * FROM food_log WHERE date = :date ORDER BY meal, loggedAt")
    fun byDate(date: LocalDate): Flow<List<FoodLog>>

    @Query(
        """
        SELECT fl.id, fl.date, fl.meal, fl.food_item_id, fl.quantityGrams,
               fl.kcal, fl.proteinG, fl.carbsG, fl.fatG, fl.fiberG, fl.loggedAt,
               fi.name AS foodName, fi.standardServingLabel AS servingLabel
        FROM food_log AS fl
        JOIN food_item AS fi ON fi.id = fl.food_item_id
        WHERE fl.date = :date
        ORDER BY fl.meal, fl.loggedAt
        """
    )
    fun byDateWithName(date: LocalDate): Flow<List<LogWithName>>

    data class LogWithName(
        val id: Long,
        val date: LocalDate,
        val meal: String,
        val food_item_id: Int,
        val quantityGrams: Float,
        val kcal: Float,
        val proteinG: Float,
        val carbsG: Float,
        val fatG: Float,
        val fiberG: Float,
        val loggedAt: java.time.Instant,
        val foodName: String,
        val servingLabel: String,
    )

    @Query(
        """
        SELECT
          COALESCE(SUM(kcal),     0) AS kcal,
          COALESCE(SUM(proteinG), 0) AS proteinG,
          COALESCE(SUM(carbsG),   0) AS carbsG,
          COALESCE(SUM(fatG),     0) AS fatG,
          COALESCE(SUM(fiberG),   0) AS fiberG
        FROM food_log
        WHERE date = :date
        """
    )
    fun totalsForDate(date: LocalDate): Flow<DailyTotals>

    data class DailyTotals(
        val kcal: Float,
        val proteinG: Float,
        val carbsG: Float,
        val fatG: Float,
        val fiberG: Float,
    )

    /**
     * Sums micronutrient intake for a date by joining each log row against its FoodItem and
     * scaling by quantityGrams / standardServingGrams. NULL micros are ignored by SUM.
     */
    @Query(
        """
        SELECT
          COALESCE(SUM(fl.quantityGrams / fi.standardServingGrams * fi.ironMg),     0) AS ironMg,
          COALESCE(SUM(fl.quantityGrams / fi.standardServingGrams * fi.calciumMg),  0) AS calciumMg,
          COALESCE(SUM(fl.quantityGrams / fi.standardServingGrams * fi.vitAUg),     0) AS vitAUg,
          COALESCE(SUM(fl.quantityGrams / fi.standardServingGrams * fi.vitCMg),     0) AS vitCMg,
          COALESCE(SUM(fl.quantityGrams / fi.standardServingGrams * fi.vitDUg),     0) AS vitDUg,
          COALESCE(SUM(fl.quantityGrams / fi.standardServingGrams * fi.vitB12Ug),   0) AS vitB12Ug,
          COALESCE(SUM(fl.quantityGrams / fi.standardServingGrams * fi.folateUg),   0) AS folateUg,
          COALESCE(SUM(fl.quantityGrams / fi.standardServingGrams * fi.zincMg),     0) AS zincMg,
          COALESCE(SUM(fl.quantityGrams / fi.standardServingGrams * fi.potassiumMg),0) AS potassiumMg,
          COALESCE(SUM(fl.quantityGrams / fi.standardServingGrams * fi.sodiumMg),   0) AS sodiumMg
        FROM food_log AS fl
        JOIN food_item AS fi ON fi.id = fl.food_item_id
        WHERE fl.date = :date
        """
    )
    suspend fun microTotalsForDate(date: LocalDate): MicroTotals

    data class MicroTotals(
        val ironMg: Float,
        val calciumMg: Float,
        val vitAUg: Float,
        val vitCMg: Float,
        val vitDUg: Float,
        val vitB12Ug: Float,
        val folateUg: Float,
        val zincMg: Float,
        val potassiumMg: Float,
        val sodiumMg: Float,
    )
}
