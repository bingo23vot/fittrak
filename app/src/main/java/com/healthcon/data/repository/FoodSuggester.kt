package com.healthcon.data.repository

import com.healthcon.data.dao.FoodItemDao
import com.healthcon.data.entity.FoodItem
import com.healthcon.data.entity.User
import com.healthcon.domain.Nutrient
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Suggests catalog dishes rich in a target nutrient (FR-6.3), respecting the user's diet
 * preference and allergies.
 */
@Singleton
class FoodSuggester @Inject constructor(
    private val foodItemDao: FoodItemDao,
) {

    suspend fun suggest(user: User, nutrient: Nutrient, limit: Int = 5): List<FoodItem> {
        val diets = compatibleDiets(user.dietPreference)
        val allergies = user.allergies
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()

        val raw = when (nutrient) {
            Nutrient.Iron -> foodItemDao.topByIron(diets, limit * 2)
            Nutrient.Calcium -> foodItemDao.topByCalcium(diets, limit * 2)
            Nutrient.VitA -> foodItemDao.topByVitA(diets, limit * 2)
            Nutrient.VitC -> foodItemDao.topByVitC(diets, limit * 2)
            Nutrient.VitD -> foodItemDao.topByVitD(diets, limit * 2)
            Nutrient.VitB12 -> foodItemDao.topByVitB12(diets, limit * 2)
            Nutrient.Folate -> foodItemDao.topByFolate(diets, limit * 2)
            Nutrient.Zinc -> foodItemDao.topByZinc(diets, limit * 2)
            Nutrient.Potassium -> foodItemDao.topByPotassium(diets, limit * 2)
            Nutrient.Protein -> foodItemDao.topByProtein(diets, limit * 2)
            Nutrient.Fiber -> foodItemDao.topByFiber(diets, limit * 2)
        }

        return raw
            .filter { allergiesCompatible(it.allergens, allergies) }
            .take(limit)
    }

    private fun compatibleDiets(pref: String): List<String> = when (pref.lowercase()) {
        "nonveg" -> listOf("Veg", "NonVeg", "Vegan", "Eggetarian")
        "eggetarian" -> listOf("Veg", "Vegan", "Eggetarian")
        "vegan" -> listOf("Vegan")
        else -> listOf("Veg", "Vegan")        // Veg user
    }

    private fun allergiesCompatible(itemAllergens: String, userAllergies: Set<String>): Boolean {
        if (userAllergies.isEmpty() || itemAllergens.equals("None", ignoreCase = true)) return true
        val itemSet = itemAllergens.split(",").map { it.trim().lowercase() }.toSet()
        return itemSet.intersect(userAllergies).isEmpty()
    }
}
