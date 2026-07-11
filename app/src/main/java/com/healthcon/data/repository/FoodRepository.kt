package com.healthcon.data.repository

import com.healthcon.data.dao.FoodItemDao
import com.healthcon.data.entity.FoodItem
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FoodRepository @Inject constructor(
    private val foodItemDao: FoodItemDao,
) {
    suspend fun byId(id: Int): FoodItem? = foodItemDao.byId(id)

    /**
     * Wraps the FTS MATCH query — sanitizes user input and appends a prefix wildcard.
     * Returns empty for blank / too-short queries to avoid table scans.
     */
    suspend fun search(rawQuery: String, limit: Int = 50): List<FoodItem> {
        val sanitized = sanitizeForFts(rawQuery)
        if (sanitized.length < 2) return emptyList()
        return foodItemDao.search("$sanitized*", limit = limit)
    }

    /**
     * Creates a user-defined food entry (FR-4.6). Custom IDs start at 10000 to avoid colliding
     * with seed catalog IDs (1–500) and leave headroom for future seed growth.
     */
    suspend fun createCustom(item: FoodItem): Int {
        val nextId = (foodItemDao.maxCustomId() ?: 9999) + 1
        val toInsert = item.copy(id = nextId, isUserCustom = true)
        foodItemDao.insert(toInsert)
        return nextId
    }

    private fun sanitizeForFts(input: String): String =
        input.trim().replace(Regex("[^\\p{L}\\p{Nd} ]"), "").take(80)
}
