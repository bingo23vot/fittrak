package com.healthcon.di

import android.content.Context
import androidx.room.Room
import com.healthcon.data.dao.ActivityDao
import com.healthcon.data.dao.FavouriteDao
import com.healthcon.data.dao.FoodItemDao
import com.healthcon.data.dao.FoodLogDao
import com.healthcon.data.dao.RecipeDao
import com.healthcon.data.dao.UserDao
import com.healthcon.data.db.HealthconDatabase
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
    fun provideDatabase(@ApplicationContext ctx: Context): HealthconDatabase =
        Room.databaseBuilder(ctx, HealthconDatabase::class.java, HealthconDatabase.NAME)
            // v1 uses JSON seed on first launch (not createFromAsset) — see SeedLoader.
            .addMigrations(HealthconDatabase.MIGRATION_1_2, HealthconDatabase.MIGRATION_2_3)
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides fun foodItemDao(db: HealthconDatabase): FoodItemDao = db.foodItemDao()
    @Provides fun recipeDao(db: HealthconDatabase): RecipeDao = db.recipeDao()
    @Provides fun userDao(db: HealthconDatabase): UserDao = db.userDao()
    @Provides fun foodLogDao(db: HealthconDatabase): FoodLogDao = db.foodLogDao()
    @Provides fun activityDao(db: HealthconDatabase): ActivityDao = db.activityDao()
    @Provides fun favouriteDao(db: HealthconDatabase): FavouriteDao = db.favouriteDao()
}
