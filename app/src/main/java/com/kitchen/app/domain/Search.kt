package com.kitchen.app.domain

import androidx.annotation.StringRes
import com.kitchen.app.R
import com.kitchen.app.data.RecipeWithDetails
import java.util.Locale

data class Snippet(@StringRes val labelRes: Int, val text: String)

data class RecipeRow(val full: RecipeWithDetails, val snippet: Snippet? = null)

object Search {
    private val uk: Locale = Locale.forLanguageTag("uk")
    private val apostrophes = Regex("[\\u2019\\u02BC\\u2018`\\u00B4]")

    /** Нижній регістр за правилами української + єдиний апостроф. Довжина рядка зберігається. */
    fun normalize(text: String): String = text.lowercase(uk).replace(apostrophes, "'")

    fun tokens(query: String): List<String> =
        normalize(query.trim()).split(Regex("\\s+")).filter { it.isNotEmpty() }

    fun filterAndSearch(
        all: List<RecipeWithDetails>,
        query: String,
        filter: RecipeFilter,
    ): List<RecipeRow> {
        val tokens = tokens(query)
        return all.asSequence()
            .filter { matchesFilter(it, filter) }
            .mapNotNull { recipe ->
                if (tokens.isEmpty()) RecipeRow(recipe) else matchQuery(recipe, tokens)
            }
            .toList()
    }

    private fun matchesFilter(r: RecipeWithDetails, f: RecipeFilter): Boolean {
        val rec = r.recipe
        if (f.categories.isNotEmpty() && Category.parseAll(rec.category).none { it in f.categories }) return false
        if (f.favoritesOnly && !rec.isFavorite) return false
        if (f.cookedOnly && rec.cookedCount == 0) return false
        val t = rec.timeMinutes
        return when (f.time) {
            TimeFilter.ANY -> true
            TimeFilter.UNDER_30 -> t != null && t <= 30
            TimeFilter.UNDER_60 -> t != null && t <= 60
            TimeFilter.OVER_60 -> t != null && t > 60
        }
    }

    private fun matchQuery(r: RecipeWithDetails, tokens: List<String>): RecipeRow? {
        val title = normalize(r.recipe.title)
        val description = normalize(r.recipe.description)
        val notes = normalize(r.recipe.notes)
        val ingredients = r.ingredientsSorted.map { it.name to normalize(it.name) }
        val steps = r.stepsSorted.map { it.text to normalize(it.text) }

        val haystack = buildString {
            append(title).append('\n').append(description).append('\n').append(notes)
            ingredients.forEach { append('\n').append(it.second) }
            steps.forEach { append('\n').append(it.second) }
        }
        if (!tokens.all { haystack.contains(it) }) return null

        fun has(s: String) = tokens.any { s.contains(it) }
        val snippet = when {
            has(title) -> null
            has(description) -> null
            ingredients.any { has(it.second) } -> Snippet(
                R.string.found_in_ingredients,
                ingredients.filter { has(it.second) }.take(3).joinToString(", ") { it.first },
            )
            has(notes) -> Snippet(R.string.found_in_notes, window(r.recipe.notes, notes, tokens))
            else -> {
                val step = steps.firstOrNull { has(it.second) }
                step?.let { Snippet(R.string.found_in_steps, window(it.first, it.second, tokens)) }
            }
        }
        return RecipeRow(r, snippet)
    }

    private fun window(original: String, normalized: String, tokens: List<String>): String {
        val index = tokens.map { normalized.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: return original.take(120)
        val start = (index - 30).coerceAtLeast(0)
        val end = (index + 90).coerceAtMost(original.length)
        return (if (start > 0) "…" else "") + original.substring(start, end).trim() + if (end < original.length) "…" else ""
    }

    /** Діапазони збігів у тексті для підсвічування. */
    fun ranges(text: String, query: String): List<IntRange> {
        val tokens = tokens(query)
        if (tokens.isEmpty() || text.isEmpty()) return emptyList()
        val normalized = normalize(text)
        val found = mutableListOf<IntRange>()
        for (token in tokens) {
            var from = 0
            while (true) {
                val i = normalized.indexOf(token, from)
                if (i < 0) break
                found += i until (i + token.length)
                from = i + token.length
            }
        }
        return found.sortedBy { it.first }
    }
}
