package com.healthcon.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.time.Instant

/**
 * User-marked favourite (FR-4.5). Keyed by food_item_id so each dish can be favourited once.
 */
@Entity(
    tableName = "favourite",
    foreignKeys = [ForeignKey(
        entity = FoodItem::class,
        parentColumns = ["id"],
        childColumns = ["food_item_id"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class Favourite(
    @PrimaryKey val food_item_id: Int,
    val addedAt: Instant,
)
