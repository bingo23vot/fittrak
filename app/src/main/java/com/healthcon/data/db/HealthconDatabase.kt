package com.healthcon.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.healthcon.data.dao.ActivityDao
import com.healthcon.data.dao.FavouriteDao
import com.healthcon.data.dao.FoodItemDao
import com.healthcon.data.dao.FoodLogDao
import com.healthcon.data.dao.RecipeDao
import com.healthcon.data.dao.UserDao
import com.healthcon.data.entity.ActivityDaily
import com.healthcon.data.entity.ExerciseLog
import com.healthcon.data.entity.Favourite
import com.healthcon.data.entity.FoodItem
import com.healthcon.data.entity.FoodItemFts
import com.healthcon.data.entity.FoodLog
import com.healthcon.data.entity.Recipe
import com.healthcon.data.entity.RecipeIngredient
import com.healthcon.data.entity.RecipeStep
import com.healthcon.data.entity.User
import com.healthcon.data.entity.WeightLog

@Database(
    entities = [
        FoodItem::class, FoodItemFts::class,
        Recipe::class, RecipeIngredient::class, RecipeStep::class,
        User::class,
        FoodLog::class,
        ActivityDaily::class, ExerciseLog::class, WeightLog::class,
        Favourite::class,
    ],
    version = 3,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class HealthconDatabase : RoomDatabase() {
    abstract fun foodItemDao(): FoodItemDao
    abstract fun recipeDao(): RecipeDao
    abstract fun userDao(): UserDao
    abstract fun foodLogDao(): FoodLogDao
    abstract fun activityDao(): ActivityDao
    abstract fun favouriteDao(): FavouriteDao

    companion object {
        const val NAME = "healthcon.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS favourite (
                      food_item_id INTEGER NOT NULL PRIMARY KEY,
                      addedAt INTEGER NOT NULL,
                      FOREIGN KEY(food_item_id) REFERENCES food_item(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Adds `aliases` to food_item and includes it in the FTS shadow so regional / synonym
         * searches ("dahi", "bhindi", "ladyfinger") resolve to the right dish.
         *
         * FTS is content-bound to food_item via Room-generated triggers — we drop the old triggers
         * and FTS table, recreate both with the new `aliases` column, then rebuild from content.
         * Trigger SQL mirrors what Room emits for @Fts4(contentEntity = FoodItem::class).
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `food_item` ADD COLUMN `aliases` TEXT NOT NULL DEFAULT ''")

                db.execSQL("DROP TRIGGER IF EXISTS `room_fts_content_sync_food_item_fts_BEFORE_UPDATE`")
                db.execSQL("DROP TRIGGER IF EXISTS `room_fts_content_sync_food_item_fts_BEFORE_DELETE`")
                db.execSQL("DROP TRIGGER IF EXISTS `room_fts_content_sync_food_item_fts_AFTER_UPDATE`")
                db.execSQL("DROP TRIGGER IF EXISTS `room_fts_content_sync_food_item_fts_AFTER_INSERT`")
                db.execSQL("DROP TABLE IF EXISTS `food_item_fts`")

                db.execSQL(
                    "CREATE VIRTUAL TABLE IF NOT EXISTS `food_item_fts` USING FTS4(" +
                        "`name` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`cuisine` TEXT NOT NULL, " +
                        "`aliases` TEXT NOT NULL, " +
                        "content=`food_item`)"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_food_item_fts_BEFORE_UPDATE` " +
                        "BEFORE UPDATE ON `food_item` BEGIN " +
                        "DELETE FROM `food_item_fts` WHERE `docid`=OLD.`rowid`; END"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_food_item_fts_BEFORE_DELETE` " +
                        "BEFORE DELETE ON `food_item` BEGIN " +
                        "DELETE FROM `food_item_fts` WHERE `docid`=OLD.`rowid`; END"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_food_item_fts_AFTER_UPDATE` " +
                        "AFTER UPDATE ON `food_item` BEGIN " +
                        "INSERT INTO `food_item_fts`(`docid`, `name`, `category`, `cuisine`, `aliases`) " +
                        "VALUES (NEW.`rowid`, NEW.`name`, NEW.`category`, NEW.`cuisine`, NEW.`aliases`); END"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_food_item_fts_AFTER_INSERT` " +
                        "AFTER INSERT ON `food_item` BEGIN " +
                        "INSERT INTO `food_item_fts`(`docid`, `name`, `category`, `cuisine`, `aliases`) " +
                        "VALUES (NEW.`rowid`, NEW.`name`, NEW.`category`, NEW.`cuisine`, NEW.`aliases`); END"
                )
                db.execSQL("INSERT INTO `food_item_fts`(`food_item_fts`) VALUES('rebuild')")
            }
        }
    }
}
