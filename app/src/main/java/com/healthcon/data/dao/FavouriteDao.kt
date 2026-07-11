package com.healthcon.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.healthcon.data.entity.Favourite
import com.healthcon.data.entity.FoodItem
import kotlinx.coroutines.flow.Flow

@Dao
interface FavouriteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(fav: Favourite)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(favs: List<Favourite>)

    @Query("DELETE FROM favourite WHERE food_item_id = :foodItemId")
    suspend fun remove(foodItemId: Int)

    @Query("SELECT * FROM favourite")
    suspend fun all(): List<Favourite>

    @Query("DELETE FROM favourite")
    suspend fun deleteAll()

    @Query("SELECT EXISTS(SELECT 1 FROM favourite WHERE food_item_id = :foodItemId)")
    fun isFavourite(foodItemId: Int): Flow<Boolean>

    @Query("SELECT food_item_id FROM favourite")
    fun favouriteIds(): Flow<List<Int>>

    @Query(
        """
        SELECT fi.* FROM food_item AS fi
        JOIN favourite AS fav ON fav.food_item_id = fi.id
        ORDER BY fav.addedAt DESC
        """
    )
    fun favouriteFoods(): Flow<List<FoodItem>>
}
