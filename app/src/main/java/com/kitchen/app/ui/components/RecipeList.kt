package com.kitchen.app.ui.components

import xyz.whiledo.yui.design.components.enterAnimation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kitchen.app.domain.RecipeRow

@Composable
fun RecipeList(
    rows: List<RecipeRow>,
    query: String,
    sharedEnabled: Boolean,
    onOpen: (Long) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    header: (@Composable () -> Unit)? = null,
) {
    LazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (header != null) item(key = "header") { header() }
        itemsIndexed(rows, key = { _, row -> row.full.recipe.id }) { index, row ->
            RecipeCard(
                row = row,
                query = query,
                onClick = { onOpen(row.full.recipe.id) },
                onToggleFavorite = { onToggleFavorite(row.full.recipe.id, !row.full.recipe.isFavorite) },
                sharedKeyEnabled = sharedEnabled,
                modifier = Modifier.enterAnimation(index).padding(0.dp),
            )
        }
    }
}
