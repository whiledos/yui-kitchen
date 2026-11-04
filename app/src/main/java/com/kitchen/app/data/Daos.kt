package com.kitchen.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Transaction
    @Query("SELECT * FROM recipes ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<RecipeWithDetails>>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    fun observe(id: Long): Flow<RecipeWithDetails?>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun get(id: Long): RecipeWithDetails?

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY createdAt DESC, id DESC")
    suspend fun getAll(): List<RecipeWithDetails>

    @Query("SELECT uuid FROM recipes")
    suspend fun allUuids(): List<String>

    @Query("SELECT photoFile FROM recipes WHERE photoFile IS NOT NULL")
    suspend fun allPhotoFiles(): List<String>

    @Query("SELECT photoFile FROM recipes WHERE id = :id")
    suspend fun photoOf(id: Long): String?

    @Insert
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Insert
    suspend fun insertIngredients(items: List<IngredientEntity>)

    @Insert
    suspend fun insertSteps(items: List<StepEntity>)

    /** Лічильник приготувань і «улюблене» тут навмисно не чіпаються. */
    @Query(
        "UPDATE recipes SET title = :title, category = :category, description = :description, " +
            "notes = :notes, timeMinutes = :time, temperatureCelsius = :temperature, " +
            "photoFile = :photo, updatedAt = :now WHERE id = :id",
    )
    suspend fun updateCore(
        id: Long,
        title: String,
        category: String,
        description: String,
        notes: String,
        time: Int?,
        temperature: Int?,
        photo: String?,
        now: Long,
    )

    @Query("DELETE FROM ingredients WHERE recipeId = :id")
    suspend fun deleteIngredients(id: Long)

    @Query("DELETE FROM steps WHERE recipeId = :id")
    suspend fun deleteSteps(id: Long)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM recipes")
    suspend fun deleteAll()

    @Query("UPDATE recipes SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE recipes SET isFavorite = 0 WHERE isFavorite = 1")
    suspend fun clearFavorites()

    @Query("UPDATE recipes SET cookedCount = cookedCount + 1 WHERE id = :id")
    suspend fun incrementCooked(id: Long)
}

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items ORDER BY addedAt, id")
    fun observeAll(): Flow<List<CartItemEntity>>

    @Query("SELECT COUNT(*) FROM cart_items WHERE checked = 0")
    fun observeUncheckedCount(): Flow<Int>

    @Query("SELECT * FROM cart_items")
    suspend fun getAll(): List<CartItemEntity>

    @Insert
    suspend fun insert(item: CartItemEntity): Long

    @Insert
    suspend fun insertAll(items: List<CartItemEntity>)

    @Update
    suspend fun update(item: CartItemEntity)

    @Query("UPDATE cart_items SET checked = :checked WHERE id = :id")
    suspend fun setChecked(id: Long, checked: Boolean)

    @Query("UPDATE cart_items SET quantity = :quantity, unit = :unit WHERE id = :id")
    suspend fun setAmount(id: Long, quantity: Double?, unit: String)

    @Query("DELETE FROM cart_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM cart_items")
    suspend fun clear()
}
