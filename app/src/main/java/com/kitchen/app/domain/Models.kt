package com.kitchen.app.domain

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.Icecream
import androidx.compose.material.icons.outlined.DinnerDining
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.KebabDining
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.ui.graphics.vector.ImageVector
import com.kitchen.app.R

enum class Category(val code: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    AIRFRYER("airfryer", R.string.cat_airfryer, Icons.Outlined.Air),
    MEAT("meat", R.string.cat_meat, Icons.Outlined.KebabDining),
    SOUPS("soups", R.string.cat_soups, Icons.Outlined.SoupKitchen),
    MAINS("mains", R.string.cat_mains, Icons.Outlined.DinnerDining),
    PRESERVES("preserves", R.string.cat_preserves, Icons.Outlined.Inventory2),
    OTHER("other", R.string.cat_other, Icons.Outlined.RestaurantMenu),
    SALADS("salads", R.string.cat_salads, Icons.Outlined.Eco),
    DRINKS("drinks", R.string.cat_drinks, Icons.Outlined.LocalCafe),
    BAKING("baking", R.string.cat_baking, Icons.Outlined.BakeryDining),
    DESSERTS("desserts", R.string.cat_desserts, Icons.Outlined.Icecream);

    companion object {
        fun fromCode(code: String): Category = entries.firstOrNull { it.code == code } ?: OTHER

        /** У рецепта може бути кілька категорій: у БД вони зберігаються кодами через кому. */
        fun parseAll(stored: String): List<Category> =
            stored.split(',').map { it.trim() }.filter { it.isNotEmpty() }.map(::fromCode).distinct().ifEmpty { listOf(OTHER) }

        fun encode(categories: Collection<Category>): String =
            entries.filter { it in categories }.joinToString(",") { it.code }
    }
}

enum class UnitType(
    val code: String,
    @StringRes val labelRes: Int,
    @PluralsRes val pluralRes: Int? = null,
) {
    G("g", R.string.unit_g),
    KG("kg", R.string.unit_kg),
    ML("ml", R.string.unit_ml),
    L("l", R.string.unit_l),
    TBSP("tbsp", R.string.unit_tbsp),
    TSP("tsp", R.string.unit_tsp),
    PCS("pcs", R.string.unit_pcs),
    PINCH("pinch", R.string.unit_pinch, R.plurals.unit_pinch_plural),
    GLASS("glass", R.string.unit_glass, R.plurals.unit_glass_plural),
    CLOVE("clove", R.string.unit_clove, R.plurals.unit_clove_plural),
    TO_TASTE("to_taste", R.string.unit_to_taste),
    NONE("none", R.string.unit_none);

    companion object {
        fun fromCode(code: String): UnitType = entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class TimeFilter(@StringRes val labelRes: Int) {
    ANY(R.string.time_any),
    UNDER_30(R.string.time_under_30),
    UNDER_60(R.string.time_under_60),
    OVER_60(R.string.time_over_60),
}

data class RecipeFilter(
    val categories: Set<Category> = emptySet(),
    val time: TimeFilter = TimeFilter.ANY,
    val favoritesOnly: Boolean = false,
    val cookedOnly: Boolean = false,
) {
    val activeCount: Int
        get() = (if (categories.isNotEmpty()) 1 else 0) +
            (if (time != TimeFilter.ANY) 1 else 0) +
            (if (favoritesOnly) 1 else 0) +
            (if (cookedOnly) 1 else 0)
}

/** Кількість: null — не вказано. Підтримує «1,5», «1.5», «1/2», «1 1/2». */
fun parseQuantity(text: String): Double? {
    val s = text.trim().replace(',', '.')
    if (s.isEmpty()) return null
    val parts = s.split(Regex("\\s+"))
    var total = 0.0
    for (part in parts) {
        val value = if (part.contains('/')) {
            val (a, b) = part.split('/', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
            val n = a.toDoubleOrNull() ?: return null
            val d = b.toDoubleOrNull() ?: return null
            if (d == 0.0) return null
            n / d
        } else {
            part.toDoubleOrNull() ?: return null
        }
        total += value
    }
    return if (total < 0) null else total
}

fun isValidQuantity(text: String): Boolean = text.isBlank() || parseQuantity(text) != null

fun formatQuantity(q: Double): String {
    val r = Math.round(q * 100) / 100.0
    return if (r == r.toLong().toDouble()) {
        r.toLong().toString()
    } else {
        r.toString().trimEnd('0').trimEnd('.').replace('.', ',')
    }
}
