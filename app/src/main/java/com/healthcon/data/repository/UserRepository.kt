package com.healthcon.data.repository

import com.healthcon.data.dao.UserDao
import com.healthcon.data.entity.User
import com.healthcon.domain.TargetCalculator
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val userDao: UserDao,
) {
    fun observe(): Flow<User?> = userDao.observe()

    suspend fun get(): User? = userDao.get()

    /** Compute targets from profile inputs and persist. Idempotent — keyed on User.id = 1. */
    suspend fun saveProfile(
        name: String,
        ageYears: Int,
        gender: String,
        heightCm: Float,
        weightKg: Float,
        activityLevel: String,
        dietPreference: String,
        allergies: String,
        goal: String,
    ): User {
        val user = TargetCalculator.forProfile(
            name = name,
            ageYears = ageYears,
            gender = gender,
            heightCm = heightCm,
            weightKg = weightKg,
            activityLevel = activityLevel,
            dietPreference = dietPreference,
            allergies = allergies,
            goal = goal,
        )
        userDao.upsert(user)
        return user
    }
}
