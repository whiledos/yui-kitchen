package com.kitchen.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "recipes",
    indices = [Index(value = ["uuid"], unique = true), Index("category")],
)
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val title: String,
    val category: String,
    val description: String = "",
    val notes: String = "",
    val timeMinutes: Int? = null,
    /** Температура приготування, °C (необов'язково): «15 хв на 180». Додано в схемі v2. */
    val temperatureCelsius: Int? = null,
    /** Лише ім'я файлу в каталозі photos — щоб перенос на інший телефон працював. */
    val photoFile: String? = null,
    val isFavorite: Boolean = false,
    val cookedCount: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "ingredients",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recipeId")],
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val position: Int,
    val name: String,
    val quantity: Double?,
    val unit: String,
)

@Entity(
    tableName = "steps",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recipeId")],
)
data class StepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val position: Int,
    val text: String,
)

/** Кошик не пов'язаний із рецептами (немає зовнішнього ключа): видалення рецепта його не чіпає. */
@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: Double?,
    val unit: String,
    val checked: Boolean = false,
    val groupName: String? = null,
    val addedAt: Long,
)

data class RecipeWithDetails(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumn = "id", entityColumn = "recipeId")
    val ingredients: List<IngredientEntity>,
    @Relation(parentColumn = "id", entityColumn = "recipeId")
    val steps: List<StepEntity>,
) {
    val ingredientsSorted: List<IngredientEntity> get() = ingredients.sortedBy { it.position }
    val stepsSorted: List<StepEntity> get() = steps.sortedBy { it.position }
}
