package com.fittrak.di

import android.content.Context
import androidx.room.Room
import com.fittrak.data.dao.ActivityDao
import com.fittrak.data.dao.FavouriteDao
import com.fittrak.data.dao.FoodItemDao
import com.fittrak.data.dao.FoodLogDao
import com.fittrak.data.dao.RecipeDao
import com.fittrak.data.dao.UserDao
import com.fittrak.data.db.FittrakDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): FittrakDatabase =
        Room.databaseBuilder(ctx, FittrakDatabase::class.java, FittrakDatabase.NAME)
            // v1 uses JSON seed on first launch (not createFromAsset) — see SeedLoader.
            .addMigrations(FittrakDatabase.MIGRATION_1_2, FittrakDatabase.MIGRATION_2_3)
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides fun foodItemDao(db: FittrakDatabase): FoodItemDao = db.foodItemDao()
    @Provides fun recipeDao(db: FittrakDatabase): RecipeDao = db.recipeDao()
    @Provides fun userDao(db: FittrakDatabase): UserDao = db.userDao()
    @Provides fun foodLogDao(db: FittrakDatabase): FoodLogDao = db.foodLogDao()
    @Provides fun activityDao(db: FittrakDatabase): ActivityDao = db.activityDao()
    @Provides fun favouriteDao(db: FittrakDatabase): FavouriteDao = db.favouriteDao()
}
