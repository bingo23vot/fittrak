package com.healthcon.domain

import com.healthcon.data.entity.User
import java.time.Instant
import kotlin.math.roundToInt

/**
 * Computes BMR (Mifflin–St Jeor) → TDEE → macro/micro targets (FR-1.3).
 *
 * Micros use ICMR-NIN 2020 RDA for Indian adults as the default reference. Values are
 * single-point defaults; nutritionist review will refine by age/gender/life-stage.
 *
 * This is a pure function — no Android, no DI. Easy to unit-test.
 */
object TargetCalculator {

    private const val ACTIVITY_SEDENTARY = 1.2f
    private const val ACTIVITY_LIGHT = 1.375f
    private const val ACTIVITY_MODERATE = 1.55f
    private const val ACTIVITY_ACTIVE = 1.725f
    private const val ACTIVITY_VERY_ACTIVE = 1.9f

    fun forProfile(
        name: String,
        ageYears: Int,
        gender: String,
        heightCm: Float,
        weightKg: Float,
        activityLevel: String,
        dietPreference: String,
        allergies: String,
        goal: String,
        now: Instant = Instant.now(),
    ): User {
        val bmr = bmr(gender, weightKg, heightCm, ageYears)
        val tdee = bmr * activityFactor(activityLevel)
        val kcal = adjustForGoal(tdee, goal).roundToInt()

        // Macro split: protein 1.2 g/kg (or 1.6 for muscle building), fat ~25% kcal, carbs fill remainder.
        val proteinG = (proteinPerKg(goal) * weightKg).roundToInt()
        val fatKcal = (kcal * 0.25f)
        val fatG = (fatKcal / 9f).roundToInt()
        val carbsKcal = kcal - (proteinG * 4) - (fatG * 9)
        val carbsG = (carbsKcal / 4f).roundToInt().coerceAtLeast(0)

        val fiberG = (kcal / 1000f * 14f).roundToInt()           // 14 g per 1000 kcal

        val isFemale = gender.equals("Female", ignoreCase = true)
        return User(
            name = name,
            ageYears = ageYears,
            gender = gender,
            heightCm = heightCm,
            weightKg = weightKg,
            activityLevel = activityLevel,
            dietPreference = dietPreference,
            allergies = allergies,
            goal = goal,
            targetKcal = kcal,
            targetProteinG = proteinG,
            targetCarbsG = carbsG,
            targetFatG = fatG,
            targetFiberG = fiberG,
            // ICMR-NIN 2020 RDA defaults (adult, sedentary baseline). Iron differs by sex.
            targetIronMg = if (isFemale) 29f else 19f,
            targetCalciumMg = 1000f,
            targetVitAUg = if (isFemale) 840f else 1000f,
            targetVitCMg = 80f,
            targetVitDUg = 15f,
            targetVitB12Ug = 2.2f,
            targetFolateUg = 300f,
            targetZincMg = if (isFemale) 13.2f else 17f,
            targetPotassiumMg = 3500f,
            targetSodiumMaxMg = 2000f,
            createdAt = now,
            updatedAt = now,
        )
    }

    fun bmi(heightCm: Float, weightKg: Float): Float {
        val m = heightCm / 100f
        return weightKg / (m * m)
    }

    private fun bmr(gender: String, weightKg: Float, heightCm: Float, age: Int): Float {
        val base = 10f * weightKg + 6.25f * heightCm - 5f * age
        return if (gender.equals("Female", ignoreCase = true)) base - 161f else base + 5f
    }

    private fun activityFactor(level: String): Float = when (level.lowercase()) {
        "sedentary" -> ACTIVITY_SEDENTARY
        "light" -> ACTIVITY_LIGHT
        "moderate" -> ACTIVITY_MODERATE
        "active" -> ACTIVITY_ACTIVE
        "veryactive", "very_active", "very active" -> ACTIVITY_VERY_ACTIVE
        else -> ACTIVITY_LIGHT
    }

    private fun adjustForGoal(tdee: Float, goal: String): Float = when (goal.lowercase()) {
        "weightloss", "weight_loss" -> tdee - 500f         // ~0.5 kg/week deficit
        "weightgain", "weight_gain" -> tdee + 300f
        "musclebuilding", "muscle_building" -> tdee + 200f
        else -> tdee
    }

    private fun proteinPerKg(goal: String): Float = when (goal.lowercase()) {
        "musclebuilding", "muscle_building" -> 1.6f
        "weightloss", "weight_loss" -> 1.4f
        else -> 1.2f
    }
}
