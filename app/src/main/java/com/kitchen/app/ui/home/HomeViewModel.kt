package com.kitchen.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kitchen.app.data.KitchenRepository
import com.kitchen.app.domain.RecipeFilter
import com.kitchen.app.domain.RecipeRow
import com.kitchen.app.domain.Search
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: KitchenRepository) : ViewModel() {
    private val orderSeed: Long = kotlin.random.Random.nextLong()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filter = MutableStateFlow(RecipeFilter())
    val filter: StateFlow<RecipeFilter> = _filter.asStateFlow()

    /** null — ще вантажиться. */
    val rows: StateFlow<List<RecipeRow>?> =
        combine(repository.recipes, _query, _filter) { all, q, f ->
            // Випадковий порядок: стабільний, поки відкритий застосунок (не стрибає при лайках чи пошуку),
            // але інший при кожному новому запуску.
            Search.filterAndSearch(all, q, f).sortedBy { (it.full.recipe.id xor orderSeed) * -0x61c8864680b583ebL }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val total: StateFlow<Int?> = repository.recipes.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setQuery(value: String) {
        _query.value = value
    }

    fun setFilter(value: RecipeFilter) {
        _filter.value = value
    }

    fun toggleFavorite(id: Long, favorite: Boolean) {
        viewModelScope.launch { repository.setFavorite(id, favorite) }
    }
}
