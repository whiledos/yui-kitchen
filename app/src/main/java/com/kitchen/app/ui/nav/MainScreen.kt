package com.kitchen.app.ui.nav

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kitchen.app.R
import com.kitchen.app.container
import com.kitchen.app.ui.cart.CartScreen
import com.kitchen.app.ui.cart.CartViewModel
import com.kitchen.app.ui.favorites.FavoritesScreen
import com.kitchen.app.ui.favorites.FavoritesViewModel
import com.kitchen.app.ui.home.HomeScreen
import com.kitchen.app.ui.home.HomeViewModel
import com.kitchen.app.ui.settings.SettingsScreen
import com.kitchen.app.ui.settings.SettingsViewModel

enum class MainTab(val labelRes: Int, val icon: ImageVector, val selectedIcon: ImageVector) {
    RECIPES(R.string.tab_recipes, Icons.Outlined.Restaurant, Icons.Filled.Restaurant),
    FAVORITES(R.string.tab_favorites, Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite),
    CART(R.string.tab_cart, Icons.Outlined.ShoppingCart, Icons.Filled.ShoppingCart),
    SETTINGS(R.string.tab_settings, Icons.Outlined.Settings, Icons.Filled.Settings),
}

@Composable
fun MainScreen(onOpenRecipe: (Long) -> Unit, onAddRecipe: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    var tab by rememberSaveable { mutableStateOf(MainTab.RECIPES) }

    val homeVm: HomeViewModel = viewModel(factory = viewModelFactory { initializer { HomeViewModel(container().repository) } })
    val favoritesVm: FavoritesViewModel = viewModel(factory = viewModelFactory { initializer { FavoritesViewModel(container().repository) } })
    val cartVm: CartViewModel = viewModel(factory = viewModelFactory { initializer { CartViewModel(container().repository) } })
    val settingsVm: SettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { SettingsViewModel(container().settings, container().backup) } },
    )
    val cartCount by cartVm.uncheckedCount.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                MainTab.entries.forEach { item ->
                    val selected = tab == item
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (!selected) haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            tab = item
                        },
                        icon = {
                            val icon = if (selected) item.selectedIcon else item.icon
                            if (item == MainTab.CART && cartCount > 0) {
                                BadgedBox(badge = { Badge { Text(cartCount.toString()) } }) { Icon(icon, null) }
                            } else {
                                Icon(icon, null)
                            }
                        },
                        label = {
                            Text(
                                stringResource(item.labelRes),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        // Тільки нижній відступ: верхні панелі екранів самі враховують статус-бар.
        Box(Modifier.padding(bottom = padding.calculateBottomPadding())) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "mainTabs",
            ) { current ->
                // Спільний елемент (фото) має бути лише в активній вкладці, щоб ключі не дублювалися.
                val sharedEnabled = current == tab
                when (current) {
                    MainTab.RECIPES -> HomeScreen(homeVm, sharedEnabled, onOpenRecipe, onAddRecipe)
                    MainTab.FAVORITES -> FavoritesScreen(
                        favoritesVm, sharedEnabled, onOpenRecipe,
                        onGoToRecipes = { tab = MainTab.RECIPES },
                    )
                    MainTab.CART -> CartScreen(cartVm, onGoToRecipes = { tab = MainTab.RECIPES })
                    MainTab.SETTINGS -> SettingsScreen(settingsVm)
                }
            }
        }
    }
}
