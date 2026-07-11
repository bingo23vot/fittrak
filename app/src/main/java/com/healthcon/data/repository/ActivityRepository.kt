package com.healthcon.data.repository

import com.healthcon.data.dao.ActivityDao
import com.healthcon.data.entity.ActivityDaily
import com.healthcon.data.entity.WeightLog
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Activity rollup repository. Activity is entered manually by the user — there is no Health
 * Connect / sensor ingestion any more.
 */
@Singleton
class ActivityRepository @Inject constructor(
    private val activityDao: ActivityDao,
) {

    fun observeDaily(date: LocalDate): Flow<ActivityDaily?> = activityDao.observeDaily(date)
    fun range(from: LocalDate, to: LocalDate): Flow<List<ActivityDaily>> = activityDao.range(from, to)

    /**
     * Upserts today's (or any date's) activity from manual entry. If distance / activeKcal are
     * null, they're estimated from steps × weight using the same constants the old step-counter
     * fallback used (METERS_PER_STEP = 0.762 m, ~0.045 kcal/step at 70 kg).
     */
    suspend fun logActivity(
        steps: Int,
        weightKg: Float,
        date: LocalDate = LocalDate.now(),
        distanceMeters: Float? = null,
        activeKcal: Float? = null,
        now: Instant = Instant.now(),
    ) {
        activityDao.upsertDaily(
            ActivityDaily(
                date = date,
                steps = steps,
                distanceMeters = distanceMeters ?: distanceMetersFromSteps(steps),
                activeKcal = activeKcal ?: activeKcalFromSteps(steps, weightKg),
                source = "Manual",
                lastSyncedAt = now,
            )
        )
    }

    suspend fun logWeight(kg: Float, date: LocalDate = LocalDate.now(), now: Instant = Instant.now()) {
        activityDao.upsertWeight(WeightLog(date = date, weightKg = kg, loggedAt = now))
    }

    fun weightHistory(): Flow<List<WeightLog>> = activityDao.weightHistory()

    companion object {
        private const val METERS_PER_STEP = 0.762f                 // average adult stride
        fun distanceMetersFromSteps(steps: Int): Float = steps * METERS_PER_STEP
        fun activeKcalFromSteps(steps: Int, weightKg: Float): Float =
            steps * 0.045f * (weightKg / 70f)
    }
}
