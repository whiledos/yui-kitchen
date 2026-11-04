package com.kitchen.app.ui.favorites

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kitchen.app.R
import com.kitchen.app.data.KitchenRepository
import com.kitchen.app.domain.RecipeRow
import xyz.whiledo.yui.design.components.EmptyState
import com.kitchen.app.ui.components.RecipeList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoritesViewModel(private val repository: KitchenRepository) : ViewModel() {
    val rows: StateFlow<List<RecipeRow>?> = repository.recipes
        .map { all -> all.filter { it.recipe.isFavorite }.map { RecipeRow(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun toggleFavorite(id: Long, favorite: Boolean) {
        viewModelScope.launch { repository.setFavorite(id, favorite) }
    }

    /** Лише знімає позначку «улюблене» — самі рецепти не видаляються. */
    fun clearAll() {
        viewModelScope.launch { repository.clearFavorites() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    vm: FavoritesViewModel,
    sharedEnabled: Boolean,
    onOpenRecipe: (Long) -> Unit,
    onGoToRecipes: () -> Unit,
) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val clearedMessage = stringResource(R.string.favorites_cleared)
    var showCleared by remember { mutableStateOf(false) }
    LaunchedEffect(showCleared) {
        if (showCleared) {
            snackbar.showSnackbar(clearedMessage)
            showCleared = false
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.favorites_title), style = MaterialTheme.typography.headlineSmall) },
                actions = {
                    if (!rows.isNullOrEmpty()) {
                        IconButton(onClick = { confirmClear = true }) {
                            Icon(Icons.Outlined.DeleteSweep, stringResource(R.string.cd_clear_favorites))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            )
        },
    ) { padding ->
        val list = rows
        when {
            list == null -> Unit
            list.isEmpty() -> EmptyState(
                icon = Icons.Outlined.FavoriteBorder,
                title = stringResource(R.string.empty_favorites_title),
                text = stringResource(R.string.empty_favorites_text),
                actionLabel = stringResource(R.string.empty_favorites_action),
                onAction = onGoToRecipes,
                modifier = Modifier.padding(padding),
            )
            else -> RecipeList(
                rows = list,
                query = "",
                sharedEnabled = sharedEnabled,
                onOpen = onOpenRecipe,
                onToggleFavorite = vm::toggleFavorite,
                modifier = Modifier.padding(padding),
            )
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_favorites_title)) },
            text = { Text(stringResource(R.string.clear_favorites_text)) },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    vm.clearAll()
                    showCleared = true
                }) { Text(stringResource(R.string.delete)) }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
    }
}
