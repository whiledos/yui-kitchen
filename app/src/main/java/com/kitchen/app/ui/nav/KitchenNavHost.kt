package com.kitchen.app.ui.nav

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.kitchen.app.container
import com.kitchen.app.data.SettingsStore
import xyz.whiledo.yui.design.components.LocalAnimatedVisibilityScope
import xyz.whiledo.yui.design.components.LocalSharedTransitionScope
import com.kitchen.app.ui.cooking.CookingScreen
import com.kitchen.app.ui.cooking.CookingViewModel
import com.kitchen.app.ui.details.DetailsScreen
import com.kitchen.app.ui.details.DetailsViewModel
import com.kitchen.app.ui.edit.EditScreen
import com.kitchen.app.ui.edit.EditViewModel
import com.kitchen.app.ui.intro.OnboardingScreen
import com.kitchen.app.ui.intro.SplashScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object Splash
@Serializable data object Onboarding
@Serializable data object Main
@Serializable data class Details(val id: Long)
@Serializable data class Edit(val id: Long = 0L)
@Serializable data class Cooking(val id: Long)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun KitchenNavHost(settings: SettingsStore) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = nav,
                startDestination = Splash,
                enterTransition = { fadeIn(tween(300)) },
                exitTransition = { fadeOut(tween(300)) },
                popEnterTransition = { fadeIn(tween(300)) },
                popExitTransition = { fadeOut(tween(300)) },
            ) {
                composable<Splash> {
                    SplashScreen(onFinished = {
                        scope.launch {
                            val done = settings.onboardingDone.first()
                            nav.navigate(if (done) Main else Onboarding) { popUpTo<Splash> { inclusive = true } }
                        }
                    })
                }
                composable<Onboarding> {
                    OnboardingScreen(onFinished = {
                        scope.launch {
                            settings.setOnboardingDone()
                            nav.navigate(Main) { popUpTo<Onboarding> { inclusive = true } }
                        }
                    })
                }
                composable<Main> {
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        MainScreen(
                            onOpenRecipe = { nav.navigate(Details(it)) },
                            onAddRecipe = { nav.navigate(Edit()) },
                        )
                    }
                }
                // Лише затухання, без зменшення: при жесті «назад» сторінка не стискається,
                // а фото повертається в картку (спільний елемент).
                composable<Details>(
                    enterTransition = { fadeIn(tween(300)) },
                    exitTransition = { fadeOut(tween(250)) },
                    popEnterTransition = { fadeIn(tween(300)) },
                    popExitTransition = { fadeOut(tween(300)) },
                ) { entry ->
                    val route = entry.toRoute<Details>()
                    val vm: DetailsViewModel = viewModel(
                        factory = viewModelFactory { initializer { DetailsViewModel(container().repository, container().pdf, route.id) } },
                    )
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        DetailsScreen(
                            vm = vm,
                            onBack = { nav.popBackStack() },
                            onEdit = { nav.navigate(Edit(it)) },
                            onStartCooking = { nav.navigate(Cooking(it)) },
                        )
                    }
                }
                composable<Edit>(
                    enterTransition = { slideInVertically(tween(350)) { it / 10 } + fadeIn(tween(350)) },
                    exitTransition = { fadeOut(tween(200)) },
                    popEnterTransition = { fadeIn(tween(200)) },
                    popExitTransition = { slideOutVertically(tween(300)) { it / 10 } + fadeOut(tween(300)) },
                ) { entry ->
                    val route = entry.toRoute<Edit>()
                    val vm: EditViewModel = viewModel(
                        factory = viewModelFactory {
                            initializer { EditViewModel(container().repository, container().photos, route.id) }
                        },
                    )
                    EditScreen(
                        vm = vm,
                        onClose = { nav.popBackStack() },
                        onSaved = { id ->
                            if (route.id == 0L) {
                                nav.navigate(Details(id)) { popUpTo<Edit> { inclusive = true } }
                            } else {
                                nav.popBackStack()
                            }
                        },
                    )
                }
                composable<Cooking>(
                    enterTransition = { slideInVertically(tween(350)) { it / 10 } + fadeIn(tween(350)) },
                    popExitTransition = { slideOutVertically(tween(300)) { it / 10 } + fadeOut(tween(300)) },
                ) { entry ->
                    val route = entry.toRoute<Cooking>()
                    val vm: CookingViewModel = viewModel(
                        factory = viewModelFactory { initializer { CookingViewModel(container().repository, route.id) } },
                    )
                    CookingScreen(vm = vm, onClose = { nav.popBackStack() })
                }
            }
        }
    }
}
