package com.healthcon.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.healthcon.data.entity.ActivityDaily
import com.healthcon.data.entity.ExerciseLog
import com.healthcon.data.entity.WeightLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface ActivityDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDaily(daily: ActivityDaily)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllDaily(rows: List<ActivityDaily>)

    @Query("SELECT * FROM activity_daily WHERE date = :date LIMIT 1")
    fun observeDaily(date: LocalDate): Flow<ActivityDaily?>

    @Query("SELECT * FROM activity_daily WHERE date BETWEEN :from AND :to ORDER BY date")
    fun range(from: LocalDate, to: LocalDate): Flow<List<ActivityDaily>>

    @Query("SELECT * FROM activity_daily")
    suspend fun allDaily(): List<ActivityDaily>

    @Query("DELETE FROM activity_daily")
    suspend fun deleteAllDaily()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExercise(log: ExerciseLog): Long

    @Update
    suspend fun updateExercise(log: ExerciseLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllExercise(logs: List<ExerciseLog>)

    @Query("DELETE FROM exercise_log WHERE id = :id")
    suspend fun deleteExercise(id: Long)

    @Query("SELECT * FROM exercise_log WHERE date = :date ORDER BY loggedAt")
    fun exercisesByDate(date: LocalDate): Flow<List<ExerciseLog>>

    @Query("SELECT * FROM exercise_log")
    suspend fun allExercise(): List<ExerciseLog>

    @Query("DELETE FROM exercise_log")
    suspend fun deleteAllExercise()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeight(log: WeightLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllWeight(rows: List<WeightLog>)

    @Query("SELECT * FROM weight_log ORDER BY date")
    fun weightHistory(): Flow<List<WeightLog>>

    @Query("SELECT * FROM weight_log")
    suspend fun allWeight(): List<WeightLog>

    @Query("DELETE FROM weight_log")
    suspend fun deleteAllWeight()
}
