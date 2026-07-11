package com.healthcon.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

/**
 * Daily activity rollup (FR-2.1/2.5). One row per local date; written from the manual-entry dialog.
 */
@Entity(tableName = "activity_daily", indices = [Index(value = ["date"], unique = true)])
data class ActivityDaily(
    @PrimaryKey val date: LocalDate,
    val steps: Int,
    val distanceMeters: Float,
    val activeKcal: Float,
    val source: String,                 // "Manual" for new rows; older rows may carry HealthConnect/StepCounter
    val lastSyncedAt: Instant,
)

@Entity(tableName = "exercise_log", indices = [androidx.room.Index("date")])
data class ExerciseLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val type: String,                   // Walking | Running | Cycling | Yoga | Strength | ...
    val durationMin: Int,
    val intensity: String,              // Light | Moderate | Intense
    val kcalBurned: Float,
    val notes: String? = null,
    val loggedAt: Instant,
)

@Entity(tableName = "weight_log", indices = [Index(value = ["date"], unique = true)])
data class WeightLog(
    @PrimaryKey val date: LocalDate,
    val weightKg: Float,
    val loggedAt: Instant,
)
