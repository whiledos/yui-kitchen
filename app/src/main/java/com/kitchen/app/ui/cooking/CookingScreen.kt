package com.kitchen.app.ui.cooking

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kitchen.app.R
import com.kitchen.app.data.KitchenRepository
import com.kitchen.app.data.RecipeWithDetails
import xyz.whiledo.yui.design.components.PrimaryButton
import xyz.whiledo.yui.design.components.SecondaryButton
import xyz.whiledo.yui.design.components.WavyProgressBar
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CookingViewModel(
    private val repository: KitchenRepository,
    private val recipeId: Long,
) : ViewModel() {
    val recipe: StateFlow<RecipeWithDetails?> = repository.recipe(recipeId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun markCooked(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.markCooked(recipeId)
            onDone()
        }
    }
}

@Composable
fun CookingScreen(vm: CookingViewModel, onClose: () -> Unit) {
    val recipe by vm.recipe.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    // Екран не гасне під час приготування.
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val steps = recipe?.stepsSorted.orEmpty()
    if (steps.isEmpty()) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }

    val pageCount = steps.size + 1 // останній екран — «Страву приготовано!»
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val page = pagerState.currentPage
    val isFinal = page == steps.size
    val progress by animateFloatAsState(
        targetValue = (page + 1).coerceAtMost(steps.size).toFloat() / steps.size,
        label = "cookingProgress",
    )

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, stringResource(R.string.cd_exit_cooking))
            }
            Text(
                text = recipe?.recipe?.title.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(R.string.step_of, (page + 1).coerceAtMost(steps.size), steps.size),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp),
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            WavyProgressBar(
                progress = progress,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { index ->
            if (index < steps.size) {
                Box(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = steps[index].text,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 24.sp, lineHeight = 36.sp),
                    )
                }
            } else {
                FinalPage()
            }
        }
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp) {
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SecondaryButton(
                    text = stringResource(R.string.back),
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    onClick = { scope.launch { pagerState.animateScrollToPage((page - 1).coerceAtLeast(0)) } },
                    modifier = Modifier.weight(1f).height(60.dp),
                )
                if (isFinal) {
                    PrimaryButton(
                        text = stringResource(R.string.done),
                        icon = Icons.Filled.Check,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            vm.markCooked(onClose)
                        },
                        modifier = Modifier.weight(1.3f).height(60.dp),
                    )
                } else {
                    PrimaryButton(
                        text = stringResource(R.string.next),
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = { scope.launch { pagerState.animateScrollToPage(page + 1) } },
                        modifier = Modifier.weight(1.3f).height(60.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FinalPage() {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(120.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(64.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.cooked_title),
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.cooked_text),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 30.sp),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
