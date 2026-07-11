package com.healthcon.data.repository

import com.healthcon.data.dao.ActivityDao
import com.healthcon.data.entity.ExerciseLog
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExerciseRepository @Inject constructor(
    private val activityDao: ActivityDao,
) {
    fun byDate(date: LocalDate): Flow<List<ExerciseLog>> = activityDao.exercisesByDate(date)

    suspend fun log(
        type: String,
        durationMin: Int,
        intensity: String,
        kcalBurned: Float,
        notes: String?,
        date: LocalDate = LocalDate.now(),
        now: Instant = Instant.now(),
    ): Long = activityDao.insertExercise(
        ExerciseLog(
            date = date,
            type = type,
            durationMin = durationMin,
            intensity = intensity,
            kcalBurned = kcalBurned,
            notes = notes?.ifBlank { null },
            loggedAt = now,
        )
    )

    suspend fun delete(id: Long) = activityDao.deleteExercise(id)

    suspend fun update(log: ExerciseLog) = activityDao.updateExercise(log)
}
