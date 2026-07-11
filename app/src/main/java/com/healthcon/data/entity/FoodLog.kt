package com.healthcon.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "food_log",
    foreignKeys = [ForeignKey(
        entity = FoodItem::class,
        parentColumns = ["id"],
        childColumns = ["food_item_id"],
        onDelete = ForeignKey.RESTRICT,
    )],
    indices = [Index("date"), Index("food_item_id"), Index(value = ["date", "meal"])],
)
data class FoodLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val meal: String,                   // Breakfast | Lunch | Snacks | Dinner | Other
    val food_item_id: Int,
    val quantityGrams: Float,           // canonical — UI may show "1 katori" but we store grams

    // Snapshotted nutrition at time of logging (so edits to the catalog don't rewrite history)
    val kcal: Float,
    val proteinG: Float,
    val carbsG: Float,
    val fatG: Float,
    val fiberG: Float,

    val loggedAt: Instant,
)
