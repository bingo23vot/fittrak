package com.healthcon.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.healthcon.data.entity.FoodItem
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodItemDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FoodItem>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: FoodItem): Long

    @Query("SELECT COUNT(*) FROM food_item")
    suspend fun count(): Int

    /** Highest existing custom food id (custom ids start at 10000). */
    @Query("SELECT MAX(id) FROM food_item WHERE id >= 10000")
    suspend fun maxCustomId(): Int?

    @Query("SELECT * FROM food_item WHERE id = :id")
    suspend fun byId(id: Int): FoodItem?

    @Query("SELECT * FROM food_item WHERE is_user_custom = 1")
    suspend fun allCustom(): List<FoodItem>

    @Query("DELETE FROM food_item WHERE is_user_custom = 1")
    suspend fun deleteAllCustom()

    /**
     * Removes restaurant-range rows (ids 20000–29999) that aren't in [keptIds] AND have no
     * FoodLog referencing them. The NOT EXISTS clause respects `onDelete = RESTRICT` so referenced
     * rows linger rather than failing the whole call — that's the tradeoff for preserving history.
     */
    @Query(
        """
        DELETE FROM food_item
        WHERE id BETWEEN 20000 AND 29999
          AND id NOT IN (:keptIds)
          AND NOT EXISTS (SELECT 1 FROM food_log WHERE food_log.food_item_id = food_item.id)
        """
    )
    suspend fun deleteStaleRestaurantRows(keptIds: List<Int>)

    @Query("SELECT * FROM food_item WHERE category = :category ORDER BY name")
    fun byCategory(category: String): Flow<List<FoodItem>>

    @Query("SELECT * FROM food_item WHERE diet IN (:diets) ORDER BY name LIMIT :limit")
    fun byDiet(diets: List<String>, limit: Int): Flow<List<FoodItem>>

    /**
     * FTS-backed search (FR-NFR-1). Caller appends `*` for prefix matches.
     * Example query string: "idli*", "south indian*", "moong*".
     */
    @Query(
        """
        SELECT fi.* FROM food_item AS fi
        JOIN food_item_fts AS fts ON fi.id = fts.rowid
        WHERE food_item_fts MATCH :match
        ORDER BY fi.name
        LIMIT :limit
        """
    )
    suspend fun search(match: String, limit: Int = 50): List<FoodItem>

    // --- Top-N by nutrient queries (FR-6.3 suggestions) ---

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND ironMg IS NOT NULL ORDER BY ironMg DESC LIMIT :limit")
    suspend fun topByIron(diets: List<String>, limit: Int = 5): List<FoodItem>

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND calciumMg IS NOT NULL ORDER BY calciumMg DESC LIMIT :limit")
    suspend fun topByCalcium(diets: List<String>, limit: Int = 5): List<FoodItem>

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND vitAUg IS NOT NULL ORDER BY vitAUg DESC LIMIT :limit")
    suspend fun topByVitA(diets: List<String>, limit: Int = 5): List<FoodItem>

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND vitCMg IS NOT NULL ORDER BY vitCMg DESC LIMIT :limit")
    suspend fun topByVitC(diets: List<String>, limit: Int = 5): List<FoodItem>

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND vitDUg IS NOT NULL ORDER BY vitDUg DESC LIMIT :limit")
    suspend fun topByVitD(diets: List<String>, limit: Int = 5): List<FoodItem>

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND vitB12Ug IS NOT NULL ORDER BY vitB12Ug DESC LIMIT :limit")
    suspend fun topByVitB12(diets: List<String>, limit: Int = 5): List<FoodItem>

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND folateUg IS NOT NULL ORDER BY folateUg DESC LIMIT :limit")
    suspend fun topByFolate(diets: List<String>, limit: Int = 5): List<FoodItem>

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND zincMg IS NOT NULL ORDER BY zincMg DESC LIMIT :limit")
    suspend fun topByZinc(diets: List<String>, limit: Int = 5): List<FoodItem>

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND potassiumMg IS NOT NULL ORDER BY potassiumMg DESC LIMIT :limit")
    suspend fun topByPotassium(diets: List<String>, limit: Int = 5): List<FoodItem>

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND proteinG IS NOT NULL ORDER BY proteinG DESC LIMIT :limit")
    suspend fun topByProtein(diets: List<String>, limit: Int = 5): List<FoodItem>

    @Query("SELECT * FROM food_item WHERE id <= 500 AND diet IN (:diets) AND fiberG IS NOT NULL ORDER BY fiberG DESC LIMIT :limit")
    suspend fun topByFiber(diets: List<String>, limit: Int = 5): List<FoodItem>
}
