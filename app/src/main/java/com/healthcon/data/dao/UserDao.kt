package com.healthcon.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.healthcon.data.entity.User
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: User)

    @Query("SELECT * FROM user WHERE id = 1 LIMIT 1")
    fun observe(): Flow<User?>

    @Query("SELECT * FROM user WHERE id = 1 LIMIT 1")
    suspend fun get(): User?
}
