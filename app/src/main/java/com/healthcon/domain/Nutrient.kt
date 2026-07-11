package com.healthcon.domain

/**
 * Canonical nutrient identifier used by [DeficiencyAnalyzer] and the food suggester.
 */
enum class Nutrient(val displayName: String, val unit: String) {
    Protein("Protein", "g"),
    Fiber("Fiber", "g"),
    Iron("Iron", "mg"),
    Calcium("Calcium", "mg"),
    VitA("Vitamin A", "µg"),
    VitC("Vitamin C", "mg"),
    VitD("Vitamin D", "µg"),
    VitB12("Vitamin B12", "µg"),
    Folate("Folate", "µg"),
    Zinc("Zinc", "mg"),
    Potassium("Potassium", "mg"),
}
