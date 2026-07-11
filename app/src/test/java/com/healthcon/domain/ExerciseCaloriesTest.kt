package com.healthcon.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseCaloriesTest {

    /**
     * Reference: standard Compendium-of-Physical-Activities formula
     *   kcal = MET × 3.5 × weightKg / 200 × minutes
     * Source values:
     *   Running baseMet = 8.0f, Moderate intensity multiplier = 1.0f.
     * 70 kg × 8 MET × 30 min  →  8 × 3.5 × 70 / 200 × 30 = 294 kcal.
     */
    @Test
    fun moderate_running_30min_70kg_equals_294_kcal() {
        val kcal = ExerciseCalories.forSession(ExerciseType.Running, Intensity.Moderate, 30, 70f)
        assertEquals(294f, kcal, 0.01f)
    }

    @Test
    fun light_walking_60min_60kg() {
        // Walking MET 3.5 × Light 0.8 = 2.8 effective MET.
        // 2.8 × 3.5 × 60 / 200 × 60 = 176.4 kcal
        val kcal = ExerciseCalories.forSession(ExerciseType.Walking, Intensity.Light, 60, 60f)
        assertEquals(176.4f, kcal, 0.01f)
    }

    @Test
    fun intense_skipping_15min_72kg() {
        // Skipping MET 11.0 × Intense 1.3 = 14.3 effective MET.
        // 14.3 × 3.5 × 72 / 200 × 15 = 270.27 kcal
        val kcal = ExerciseCalories.forSession(ExerciseType.Skipping, Intensity.Intense, 15, 72f)
        assertEquals(270.27f, kcal, 0.05f)
    }

    @Test
    fun zero_duration_returns_zero() {
        val kcal = ExerciseCalories.forSession(ExerciseType.Yoga, Intensity.Moderate, 0, 70f)
        assertEquals(0f, kcal, 0.001f)
    }

    @Test
    fun zero_weight_returns_zero() {
        val kcal = ExerciseCalories.forSession(ExerciseType.Yoga, Intensity.Moderate, 30, 0f)
        assertEquals(0f, kcal, 0.001f)
    }
}
