package com.kitchen.app.data

import androidx.room.withTransaction
import com.kitchen.app.domain.Search
import com.kitchen.app.domain.UnitType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class IngredientInput(val name: String, val quantity: Double?, val unit: UnitType)

data class RecipeDraft(
    val title: String,
    val categoryCode: String,
    val description: String,
    val notes: String,
    val timeMinutes: Int?,
    val temperatureCelsius: Int?,
    val photoFile: String?,
    val ingredients: List<IngredientInput>,
    val steps: List<String>,
)

data class NewCartItem(
    val name: String,
    val quantity: Double?,
    val unit: UnitType,
    val group: String?,
)

data class ImportResult(val added: Int, val skipped: Int)

class KitchenRepository(
    private val db: KitchenDatabase,
    private val photos: PhotoStorage,
) {
    private val recipeDao = db.recipeDao()
    private val cartDao = db.cartDao()

    val recipes: Flow<List<RecipeWithDetails>> = recipeDao.observeAll()
    val cart: Flow<List<CartItemEntity>> = cartDao.observeAll()
    val cartUncheckedCount: Flow<Int> = cartDao.observeUncheckedCount()

    fun recipe(id: Long): Flow<RecipeWithDetails?> = recipeDao.observe(id)

    suspend fun getRecipe(id: Long): RecipeWithDetails? = recipeDao.get(id)

    /** id == 0 — створення, інакше оновлення. Лічильник приготувань і «улюблене» зберігаються. */
    suspend fun saveRecipe(id: Long, draft: RecipeDraft): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val recipeId = if (id == 0L) {
            recipeDao.insertRecipe(
                RecipeEntity(
                    uuid = UUID.randomUUID().toString(),
                    title = draft.title,
                    category = draft.categoryCode,
                    description = draft.description,
                    notes = draft.notes,
                    timeMinutes = draft.timeMinutes,
                    temperatureCelsius = draft.temperatureCelsius,
                    photoFile = draft.photoFile,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        } else {
            val oldPhoto = recipeDao.photoOf(id)
            recipeDao.updateCore(
                id, draft.title, draft.categoryCode, draft.description, draft.notes,
                draft.timeMinutes, draft.temperatureCelsius, draft.photoFile, now,
            )
            recipeDao.deleteIngredients(id)
            recipeDao.deleteSteps(id)
            if (oldPhoto != null && oldPhoto != draft.photoFile) photos.delete(oldPhoto)
            id
        }
        recipeDao.insertIngredients(
            draft.ingredients.mapIndexed { index, item ->
                IngredientEntity(
                    recipeId = recipeId, position = index, name = item.name,
                    quantity = item.quantity, unit = item.unit.code,
                )
            },
        )
        recipeDao.insertSteps(
            draft.steps.mapIndexed { index, text ->
                StepEntity(recipeId = recipeId, position = index, text = text)
            },
        )
        recipeId
    }

    suspend fun deleteRecipe(id: Long) {
        val photo = recipeDao.photoOf(id)
        recipeDao.delete(id)
        photos.delete(photo)
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) = recipeDao.setFavorite(id, favorite)

    suspend fun clearFavorites() = recipeDao.clearFavorites()

    suspend fun markCooked(id: Long) = recipeDao.incrementCooked(id)

    // ---- Кошик ----

    private fun sameProduct(item: CartItemEntity, new: NewCartItem): Boolean =
        !item.checked &&
            Search.normalize(item.name.trim()) == Search.normalize(new.name.trim()) &&
            item.unit == new.unit.code

    suspend fun findCartConflicts(items: List<NewCartItem>): List<NewCartItem> {
        val existing = cartDao.getAll()
        return items.filter { new -> existing.any { sameProduct(it, new) } }
    }

    /** merge = true: додає кількість до наявної позиції; false: створює окрему позицію. */
    suspend fun addToCart(items: List<NewCartItem>, merge: Boolean): Int = db.withTransaction {
        val now = System.currentTimeMillis()
        var order = 0L
        items.forEach { new ->
            val existing = if (merge) cartDao.getAll().firstOrNull { sameProduct(it, new) } else null
            if (existing != null) {
                val sum = when {
                    existing.quantity != null && new.quantity != null -> existing.quantity + new.quantity
                    else -> existing.quantity ?: new.quantity
                }
                cartDao.setAmount(existing.id, sum, existing.unit)
            } else {
                cartDao.insert(
                    CartItemEntity(
                        name = new.name.trim(), quantity = new.quantity, unit = new.unit.code,
                        groupName = new.group, addedAt = now + order++,
                    ),
                )
            }
        }
        items.size
    }

    suspend fun setCartChecked(id: Long, checked: Boolean) = cartDao.setChecked(id, checked)

    suspend fun setCartAmount(id: Long, quantity: Double?, unit: UnitType) =
        cartDao.setAmount(id, quantity, unit.code)

    suspend fun deleteCartItem(id: Long) = cartDao.delete(id)

    suspend fun restoreCartItem(item: CartItemEntity) {
        cartDao.insert(item)
    }

    suspend fun clearCart() = cartDao.clear()

    // ---- Експорт / імпорт ----

    suspend fun allRecipes(): List<RecipeWithDetails> = recipeDao.getAll()

    suspend fun referencedPhotos(): Set<String> = recipeDao.allPhotoFiles().toSet()

    suspend fun importRecipes(list: List<RecipeWithDetails>, replace: Boolean): ImportResult =
        db.withTransaction {
            if (replace) recipeDao.deleteAll()
            val known = recipeDao.allUuids().toMutableSet()
            var added = 0
            var skipped = 0
            list.forEach { r ->
                if (!known.add(r.recipe.uuid)) {
                    skipped++
                } else {
                    val id = recipeDao.insertRecipe(r.recipe.copy(id = 0))
                    recipeDao.insertIngredients(r.ingredients.map { it.copy(id = 0, recipeId = id) })
                    recipeDao.insertSteps(r.steps.map { it.copy(id = 0, recipeId = id) })
                    added++
                }
            }
            ImportResult(added, skipped)
        }
}
