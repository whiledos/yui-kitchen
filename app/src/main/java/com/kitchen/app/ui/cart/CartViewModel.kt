package com.kitchen.app.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kitchen.app.data.CartItemEntity
import com.kitchen.app.data.KitchenRepository
import com.kitchen.app.data.NewCartItem
import com.kitchen.app.domain.UnitType
import com.kitchen.app.domain.parseQuantity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CartGroup(val name: String?, val items: List<CartItemEntity>)

data class CartUiState(val groups: List<CartGroup>, val bought: List<CartItemEntity>) {
    val isEmpty: Boolean get() = groups.isEmpty() && bought.isEmpty()
}

class CartViewModel(private val repository: KitchenRepository) : ViewModel() {
    val state: StateFlow<CartUiState?> = repository.cart
        .map { items ->
            val open = items.filter { !it.checked }
            // Названі групи (з рецептів) — першими, «Інше» (група null) — останньою.
            val grouped = open.groupBy { it.groupName }
            val groups = grouped.entries
                .sortedBy { it.key == null }
                .map { CartGroup(it.key, it.value) }
            CartUiState(groups, items.filter { it.checked })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val uncheckedCount: StateFlow<Int> = repository.cartUncheckedCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _pendingProduct = MutableStateFlow<NewCartItem?>(null)
    val pendingProduct: StateFlow<NewCartItem?> = _pendingProduct.asStateFlow()

    private var lastDeleted: CartItemEntity? = null

    fun addProduct(name: String) {
        val item = NewCartItem(name.trim(), null, UnitType.NONE, null)
        if (item.name.isEmpty()) return
        viewModelScope.launch {
            if (repository.findCartConflicts(listOf(item)).isEmpty()) {
                repository.addToCart(listOf(item), merge = false)
            } else {
                _pendingProduct.value = item
            }
        }
    }

    fun resolvePending(merge: Boolean) {
        val item = _pendingProduct.value ?: return
        _pendingProduct.value = null
        viewModelScope.launch { repository.addToCart(listOf(item), merge) }
    }

    fun dismissPending() {
        _pendingProduct.value = null
    }

    fun setChecked(item: CartItemEntity, checked: Boolean) {
        viewModelScope.launch { repository.setCartChecked(item.id, checked) }
    }

    /** Некоректний ввід ігнорується; порожній — прибирає кількість. */
    fun setQuantity(item: CartItemEntity, text: String) {
        val quantity = parseQuantity(text)
        if (text.isNotBlank() && quantity == null) return
        viewModelScope.launch { repository.setCartAmount(item.id, quantity, UnitType.fromCode(item.unit)) }
    }

    fun delete(item: CartItemEntity) {
        lastDeleted = item
        viewModelScope.launch { repository.deleteCartItem(item.id) }
    }

    fun undoDelete() {
        val item = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch { repository.restoreCartItem(item) }
    }

    fun clear() {
        viewModelScope.launch { repository.clearCart() }
    }
}
