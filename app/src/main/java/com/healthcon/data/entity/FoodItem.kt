package com.healthcon.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Bundled catalog of 500 Indian dishes (FR-4.2). The `id` is the stable 1–500 number from
 * `dish_master_list.md` and is referenced from FoodLog and Recipe.
 */
@Entity(
    tableName = "food_item",
    indices = [Index("category"), Index("diet")],
)
data class FoodItem(
    @PrimaryKey val id: Int,
    val name: String,
    val category: String,
    val cuisine: String,
    val diet: String,                   // Veg / NonVeg / Vegan / Eggetarian
    val unitType: String,               // g | ml | piece
    val standardServingLabel: String,   // "1 katori", "3 idlis"
    val standardServingGrams: Float,    // canonical grams for the serving above

    // Macros per standard serving
    val kcal: Float,
    val proteinG: Float,
    val carbsG: Float,
    val fatG: Float,
    val fiberG: Float,

    // Micros per standard serving (nullable — recipe may not specify all)
    val ironMg: Float? = null,
    val calciumMg: Float? = null,
    val vitAUg: Float? = null,
    val vitCMg: Float? = null,
    val vitDUg: Float? = null,
    val vitB12Ug: Float? = null,
    val folateUg: Float? = null,
    val zincMg: Float? = null,
    val potassiumMg: Float? = null,
    val sodiumMg: Float? = null,

    val allergens: String,              // CSV: "Dairy,Gluten" or "None"
    @ColumnInfo(name = "is_user_custom") val isUserCustom: Boolean = false,

    // Space-separated synonyms / regional names (e.g. "dahi curd yogurt", "bhindi okra ladyfinger").
    // Indexed by FTS so users searching the local name find the dish they actually eat.
    @ColumnInfo(defaultValue = "") val aliases: String = "",
)

/**
 * Full-text search shadow of food_item (FR-NFR-1: search under 300 ms).
 * Indexed columns: name, category, cuisine, aliases. Rowid maps back to food_item.id.
 */
@Fts4(contentEntity = FoodItem::class)
@Entity(tableName = "food_item_fts")
data class FoodItemFts(
    val name: String,
    val category: String,
    val cuisine: String,
    val aliases: String,
)
