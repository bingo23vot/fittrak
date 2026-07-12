package com.fittrak.data.repository

import com.fittrak.data.dao.FavouriteDao
import com.fittrak.data.entity.Favourite
import com.fittrak.data.entity.FoodItem
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavouriteRepository @Inject constructor(
    private val favouriteDao: FavouriteDao,
) {
    fun isFavourite(foodItemId: Int): Flow<Boolean> = favouriteDao.isFavourite(foodItemId)
    fun favouriteIds(): Flow<List<Int>> = favouriteDao.favouriteIds()
    fun favouriteFoods(): Flow<List<FoodItem>> = favouriteDao.favouriteFoods()

    suspend fun toggle(foodItemId: Int, currentlyFav: Boolean) {
        if (currentlyFav) favouriteDao.remove(foodItemId)
        else favouriteDao.insert(Favourite(food_item_id = foodItemId, addedAt = Instant.now()))
    }
}
