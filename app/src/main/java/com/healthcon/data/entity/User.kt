package com.healthcon.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

/**
 * Single-row local profile (FR-1.1). id is always 1.
 */
@Entity(tableName = "user")
data class User(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val ageYears: Int,
    val gender: String,                 // Male | Female | Other
    val heightCm: Float,
    val weightKg: Float,
    val activityLevel: String,          // Sedentary | Light | Moderate | Active | VeryActive
    val dietPreference: String,         // Veg | NonVeg | Vegan | Eggetarian
    val allergies: String,              // CSV
    val goal: String,                   // WeightLoss | WeightGain | Maintenance | MuscleBuilding

    // Computed targets cached here so we don't recompute on every screen.
    // Refresh on any profile change (FR-1.4).
    val targetKcal: Int,
    val targetProteinG: Int,
    val targetCarbsG: Int,
    val targetFatG: Int,
    val targetFiberG: Int,
    val targetIronMg: Float,
    val targetCalciumMg: Float,
    val targetVitAUg: Float,
    val targetVitCMg: Float,
    val targetVitDUg: Float,
    val targetVitB12Ug: Float,
    val targetFolateUg: Float,
    val targetZincMg: Float,
    val targetPotassiumMg: Float,
    val targetSodiumMaxMg: Float,

    val createdAt: Instant,
    val updatedAt: Instant,
)
