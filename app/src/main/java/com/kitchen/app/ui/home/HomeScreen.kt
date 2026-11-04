package com.kitchen.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kitchen.app.R
import com.kitchen.app.domain.Category
import com.kitchen.app.ui.components.EmptyState
import com.kitchen.app.ui.components.KitchenFilterChip
import com.kitchen.app.ui.components.RecipeList
import com.kitchen.app.ui.theme.extra

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: HomeViewModel,
    sharedEnabled: Boolean,
    onOpenRecipe: (Long) -> Unit,
    onAddRecipe: () -> Unit,
) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val total by vm.total.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()

    var searchActive by rememberSaveable { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { !listState.canScrollBackward || listState.lastScrolledBackward } }

    fun closeSearch() {
        searchActive = false
        vm.setQuery("")
    }
    BackHandler(enabled = searchActive) { closeSearch() }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    AnimatedContent(
                        targetState = searchActive,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "searchTitle",
                    ) { active ->
                        if (active) {
                            SearchField(query = query, onChange = vm::setQuery)
                        } else {
                            Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                },
                navigationIcon = {
                    if (searchActive) {
                        IconButton(onClick = ::closeSearch) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back))
                        }
                    }
                },
                actions = {
                    if (!searchActive) {
                        IconButton(onClick = { searchActive = true }) {
                            Icon(Icons.Filled.Search, stringResource(R.string.cd_search))
                        }
                    }
                    IconButton(onClick = { showFilters = true }) {
                        BadgedBox(badge = {
                            if (filter.activeCount > 0) Badge { Text(filter.activeCount.toString()) }
                        }) {
                            Icon(Icons.Outlined.Tune, stringResource(R.string.cd_filters))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        floatingActionButton = {
            if ((total ?: 0) > 0) {
                ExtendedFloatingActionButton(
                    onClick = onAddRecipe,
                    expanded = fabExpanded,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.add_recipe), style = MaterialTheme.typography.labelLarge) },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            val chips: @Composable () -> Unit = {
                CategoryChips(
                    selected = filter.categories,
                    onSelect = { category ->
                        vm.setFilter(filter.copy(categories = if (category == null) emptySet() else setOf(category)))
                    },
                )
            }
            val list = rows
            // Порожні стани: плитки категорій лишаються над ними; зі списком вони прокручуються разом із ним.
            if (list != null && total != null && (total == 0 || list.isEmpty())) {
                Box(Modifier.padding(horizontal = 16.dp)) { chips() }
            }
            when {
                list == null || total == null -> Unit
                total == 0 -> EmptyState(
                    icon = Icons.Outlined.RestaurantMenu,
                    title = stringResource(R.string.empty_recipes_title),
                    text = stringResource(R.string.empty_recipes_text),
                    actionLabel = stringResource(R.string.add_recipe),
                    onAction = onAddRecipe,
                )
                list.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.SearchOff,
                    title = stringResource(R.string.empty_search_title),
                    text = stringResource(R.string.empty_search_text),
                    actionLabel = stringResource(R.string.reset_filters),
                    onAction = {
                        vm.setFilter(com.kitchen.app.domain.RecipeFilter())
                        vm.setQuery("")
                    },
                )
                else -> RecipeList(
                    rows = list,
                    query = query,
                    sharedEnabled = sharedEnabled,
                    onOpen = onOpenRecipe,
                    onToggleFavorite = vm::toggleFavorite,
                    state = listState,
                    header = {
                        Column {
                            chips()
                            if (query.isNotBlank() || filter.activeCount > 0) {
                                Text(
                                    pluralStringResource(R.plurals.found_recipes, list.size, list.size),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                            }
                        }
                    },
                )
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            initial = filter,
            onApply = {
                vm.setFilter(it)
                showFilters = false
            },
            onDismiss = { showFilters = false },
        )
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun CategoryChips(selected: Set<Category>, onSelect: (Category?) -> Unit) {
    // Плитки тих самих розмірів; що не вміщується в рядок — переноситься нижче, без прокрутки вбік.
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        KitchenFilterChip(
            label = stringResource(R.string.all),
            selected = selected.isEmpty(),
            onClick = { onSelect(null) },
        )
        Category.entries.forEach { category ->
            KitchenFilterChip(
                label = stringResource(category.labelRes),
                selected = category in selected,
                icon = category.icon,
                onClick = { onSelect(category) },
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Surface(
        shape = CircleShape,
        color = extra.input,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp)) {
            Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp).focusRequester(focusRequester),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.search_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                        )
                    }
                    inner()
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Filled.Close, stringResource(R.string.cd_clear_search))
                }
            }
        }
    }
}
