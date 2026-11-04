package com.kitchen.app.ui.details

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kitchen.app.data.KitchenRepository
import com.kitchen.app.data.NewCartItem
import com.kitchen.app.data.RecipePdfExporter
import com.kitchen.app.data.RecipeWithDetails
import com.kitchen.app.domain.UnitType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailsState {
    data object Loading : DetailsState
    data object Missing : DetailsState
    data class Found(val recipe: RecipeWithDetails) : DetailsState
}

sealed interface DetailsEvent {
    data class IngredientsAdded(val count: Int) : DetailsEvent
    data object CookedMarked : DetailsEvent
    data object PdfSaved : DetailsEvent
    data object PdfFailed : DetailsEvent
    data class SharePdf(val uri: Uri) : DetailsEvent
}

data class PendingCart(val items: List<NewCartItem>, val conflicts: Int)

class DetailsViewModel(
    private val repository: KitchenRepository,
    private val pdf: RecipePdfExporter,
    private val recipeId: Long,
) : ViewModel() {
    val state: StateFlow<DetailsState> = repository.recipe(recipeId)
        .map { if (it == null) DetailsState.Missing else DetailsState.Found(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailsState.Loading)

    private val eventChannel = Channel<DetailsEvent>(Channel.BUFFERED)
    val events: Flow<DetailsEvent> = eventChannel.receiveAsFlow()

    private val _pendingCart = MutableStateFlow<PendingCart?>(null)
    val pendingCart: StateFlow<PendingCart?> = _pendingCart.asStateFlow()

    fun toggleFavorite(current: Boolean) {
        viewModelScope.launch { repository.setFavorite(recipeId, !current) }
    }

    fun delete() {
        viewModelScope.launch { repository.deleteRecipe(recipeId) }
    }

    fun markCooked() {
        viewModelScope.launch {
            repository.markCooked(recipeId)
            eventChannel.send(DetailsEvent.CookedMarked)
        }
    }

    fun requestAddToCart(recipe: RecipeWithDetails) {
        val items = recipe.ingredientsSorted.map {
            NewCartItem(it.name, it.quantity, UnitType.fromCode(it.unit), recipe.recipe.title)
        }
        if (items.isEmpty()) return
        viewModelScope.launch {
            val conflicts = repository.findCartConflicts(items).size
            if (conflicts == 0) {
                repository.addToCart(items, merge = false)
                eventChannel.send(DetailsEvent.IngredientsAdded(items.size))
            } else {
                _pendingCart.value = PendingCart(items, conflicts)
            }
        }
    }

    fun resolveCart(merge: Boolean) {
        val pending = _pendingCart.value ?: return
        _pendingCart.value = null
        viewModelScope.launch {
            repository.addToCart(pending.items, merge)
            eventChannel.send(DetailsEvent.IngredientsAdded(pending.items.size))
        }
    }

    fun dismissCart() {
        _pendingCart.value = null
    }

    fun suggestedPdfName(): String =
        pdf.suggestedFileName((state.value as? DetailsState.Found)?.recipe?.recipe?.title.orEmpty())

    fun savePdf(uri: Uri) {
        val recipe = (state.value as? DetailsState.Found)?.recipe ?: return
        viewModelScope.launch {
            val ok = runCatching { pdf.writeTo(uri, recipe) }.isSuccess
            eventChannel.send(if (ok) DetailsEvent.PdfSaved else DetailsEvent.PdfFailed)
        }
    }

    fun sharePdf() {
        val recipe = (state.value as? DetailsState.Found)?.recipe ?: return
        viewModelScope.launch {
            val uri = runCatching { pdf.createShareUri(recipe) }.getOrNull()
            eventChannel.send(if (uri != null) DetailsEvent.SharePdf(uri) else DetailsEvent.PdfFailed)
        }
    }
}
