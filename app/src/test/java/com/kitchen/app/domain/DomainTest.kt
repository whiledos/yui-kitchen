package com.kitchen.app.domain

import com.kitchen.app.R
import com.kitchen.app.data.IngredientEntity
import com.kitchen.app.data.RecipeEntity
import com.kitchen.app.data.RecipeWithDetails
import com.kitchen.app.data.StepEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainTest {
    private fun recipe(
        id: Long,
        title: String,
        category: Category = Category.OTHER,
        description: String = "",
        notes: String = "",
        time: Int? = null,
        favorite: Boolean = false,
        ingredients: List<String> = emptyList(),
        steps: List<String> = emptyList(),
    ) = RecipeWithDetails(
        recipe = RecipeEntity(
            id = id, uuid = "u$id", title = title, category = category.code,
            description = description, notes = notes, timeMinutes = time,
            isFavorite = favorite, createdAt = 0, updatedAt = 0,
        ),
        ingredients = ingredients.mapIndexed { i, n -> IngredientEntity(i.toLong(), id, i, n, 1.0, "g") },
        steps = steps.mapIndexed { i, t -> StepEntity(i.toLong(), id, i, t) },
    )

    @Test
    fun parseQuantity_handlesDecimalsAndFractions() {
        assertEquals(1.5, parseQuantity("1,5")!!, 0.0001)
        assertEquals(1.5, parseQuantity("1.5")!!, 0.0001)
        assertEquals(0.5, parseQuantity("1/2")!!, 0.0001)
        assertEquals(1.5, parseQuantity("1 1/2")!!, 0.0001)
        assertNull(parseQuantity(""))
        assertNull(parseQuantity("abc"))
        assertNull(parseQuantity("1/0"))
        assertTrue(isValidQuantity(""))
        assertTrue(!isValidQuantity("1,2,3"))
    }

    @Test
    fun formatQuantity_usesCommaAndTrimsZeros() {
        assertEquals("2", formatQuantity(2.0))
        assertEquals("1,5", formatQuantity(1.5))
        assertEquals("0,33", formatQuantity(0.333))
    }

    @Test
    fun normalize_isCaseInsensitiveAndUnifiesApostrophes() {
        assertEquals("м'ясо", Search.normalize("М’ЯСО"))
        assertEquals("м'ясо", Search.normalize("Мʼясо"))
        assertEquals("ґанок їжа єнот", Search.normalize("ҐАНОК ЇЖА ЄНОТ"))
    }

    @Test
    fun search_findsPartialWordsInAllFields() {
        val all = listOf(
            recipe(1, "Борщ", ingredients = listOf("Курка", "Буряк")),
            recipe(2, "Салат", description = "З куркою та сиром"),
            recipe(3, "Деруни", notes = "Подавати зі сметаною"),
            recipe(4, "Пиріг", steps = listOf("Змішайте борошно й розтопіть масло")),
            recipe(5, "Тушковане м'ясо"),
        )
        val none = RecipeFilter()
        assertEquals(listOf(1L, 2L), Search.filterAndSearch(all, "курк", none).map { it.full.recipe.id })
        assertEquals(listOf(3L), Search.filterAndSearch(all, "СМЕТАН", none).map { it.full.recipe.id })
        assertEquals(listOf(4L), Search.filterAndSearch(all, "розтоп", none).map { it.full.recipe.id })
        assertEquals(listOf(5L), Search.filterAndSearch(all, "М’ясо", none).map { it.full.recipe.id })
        assertEquals(5, Search.filterAndSearch(all, "", none).size)
    }

    @Test
    fun search_ingredientMatchProducesSnippet() {
        val all = listOf(recipe(1, "Борщ", ingredients = listOf("Курка", "Буряк")))
        val row = Search.filterAndSearch(all, "курка", RecipeFilter()).single()
        assertNotNull(row.snippet)
        assertEquals(R.string.found_in_ingredients, row.snippet!!.labelRes)
    }

    @Test
    fun ranges_returnsMatchPositions() {
        assertEquals(listOf(0..3), Search.ranges("Курка з рисом", "курк"))
        assertTrue(Search.ranges("Борщ", "").isEmpty())
    }

    @Test
    fun filter_byCategoryTimeAndFavorites() {
        val all = listOf(
            recipe(1, "А", Category.SOUPS, time = 20, favorite = true),
            recipe(2, "Б", Category.MAINS, time = 90),
            recipe(3, "В", Category.SOUPS, time = null),
        )
        val soups = RecipeFilter(categories = setOf(Category.SOUPS))
        assertEquals(listOf(1L, 3L), Search.filterAndSearch(all, "", soups).map { it.full.recipe.id })
        assertEquals(listOf(1L), Search.filterAndSearch(all, "", RecipeFilter(time = TimeFilter.UNDER_30)).map { it.full.recipe.id })
        assertEquals(listOf(2L), Search.filterAndSearch(all, "", RecipeFilter(time = TimeFilter.OVER_60)).map { it.full.recipe.id })
        assertEquals(listOf(1L), Search.filterAndSearch(all, "", RecipeFilter(favoritesOnly = true)).map { it.full.recipe.id })
    }

    @Test
    fun categoriesIncludeBakingAndDesserts() {
        assertEquals(10, Category.entries.size)
        assertTrue(Category.entries.any { it.code == "baking" })
        assertTrue(Category.entries.any { it.code == "desserts" })
    }

    @Test
    fun recipeCanHaveSeveralCategories() {
        val stored = Category.encode(setOf(Category.DESSERTS, Category.BAKING))
        assertEquals(listOf(Category.BAKING, Category.DESSERTS), Category.parseAll(stored))
        assertEquals(listOf(Category.SOUPS), Category.parseAll("soups"))
        assertEquals(listOf(Category.OTHER), Category.parseAll(""))

        val all = listOf(
            recipe(1, "Пиріг", Category.BAKING),
            recipe(2, "Борщ", Category.SOUPS),
        )
        val multi = all[0].copy(recipe = all[0].recipe.copy(category = stored))
        val filter = RecipeFilter(categories = setOf(Category.DESSERTS))
        assertEquals(listOf(1L), Search.filterAndSearch(listOf(multi, all[1]), "", filter).map { it.full.recipe.id })
    }
}
