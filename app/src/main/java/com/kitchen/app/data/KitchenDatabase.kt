package com.kitchen.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RecipeEntity::class,
        IngredientEntity::class,
        StepEntity::class,
        CartItemEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class KitchenDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun cartDao(): CartDao

    companion object {
        /**
         * Сюди додаються міграції при зміні схеми (див. app/schemas).
         * fallbackToDestructiveMigration не використовується — дані користувача не втрачаються.
         */
        /** v1 → v2: необов'язкова температура приготування. Існуючі рецепти отримують NULL. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN temperatureCelsius INTEGER")
            }
        }

        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        fun build(context: Context): KitchenDatabase =
            Room.databaseBuilder(context, KitchenDatabase::class.java, "kitchen.db")
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
