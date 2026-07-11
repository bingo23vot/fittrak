package com.healthcon.domain

/**
 * Predefined exercise types with base MET (Metabolic Equivalent of Task) values from the
 * Compendium of Physical Activities (Ainsworth et al.).
 *
 * kcal burned = MET * 3.5 * weightKg / 200 * minutes
 */
enum class ExerciseType(val displayName: String, val baseMet: Float) {
    Walking("Walking", 3.5f),
    Running("Running", 8.0f),
    Cycling("Cycling", 6.0f),
    Yoga("Yoga", 3.0f),
    Strength("Strength / Gym", 6.0f),
    Swimming("Swimming", 7.0f),
    Skipping("Skipping", 11.0f),
    Cricket("Cricket", 4.5f),
    Badminton("Badminton", 5.5f),
    Football("Football", 7.0f),
    Dance("Dance", 4.5f),
    Custom("Custom", 4.0f),
}

enum class Intensity(val multiplier: Float) {
    Light(0.8f), Moderate(1.0f), Intense(1.3f),
}

object ExerciseCalories {
    fun forSession(type: ExerciseType, intensity: Intensity, durationMin: Int, weightKg: Float): Float {
        if (durationMin <= 0 || weightKg <= 0f) return 0f
        val met = type.baseMet * intensity.multiplier
        return met * 3.5f * weightKg / 200f * durationMin
    }
}
