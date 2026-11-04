package com.kitchen.app.ui.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.LocalDining
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import com.kitchen.app.R
import xyz.whiledo.yui.design.components.BloomShape
import xyz.whiledo.yui.design.components.CookieShape
import xyz.whiledo.yui.design.theme.LobsterFamily
import xyz.whiledo.yui.design.theme.extra
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        delay(1500) // час, щоб побачити анімацію борщу
        onFinished()
    }
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = LobsterFamily,
                fontSize = 64.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.alpha(progress.value),
            )
            Spacer(Modifier.height(40.dp))
            AnimatedBorscht(
                Modifier
                    .size(250.dp)
                    .scale(0.85f + 0.15f * progress.value)
                    .alpha(progress.value),
            )
        }
    }
}

private data class OnboardingPage(
    val title: Int,
    val text: Int,
    val icon: ImageVector,
    val satellites: List<ImageVector>,
)

private val pages = listOf(
    OnboardingPage(R.string.onb1_title, R.string.onb1_text, Icons.Outlined.MenuBook, listOf(Icons.Outlined.FavoriteBorder, Icons.Outlined.LocalDining, Icons.Outlined.Kitchen)),
    OnboardingPage(R.string.onb2_title, R.string.onb2_text, Icons.Outlined.SoupKitchen, listOf(Icons.Outlined.Search, Icons.Outlined.Timer, Icons.Outlined.Checklist)),
    OnboardingPage(R.string.onb3_title, R.string.onb3_text, Icons.Outlined.ShoppingCart, listOf(Icons.Outlined.Checklist, Icons.Outlined.LocalDining, Icons.Outlined.FavoriteBorder)),
)

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == pages.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Spacer(Modifier.height(24.dp))
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
            val page = pages[index]
            Column(
                Modifier.fillMaxSize().padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Illustration(page)
                Spacer(Modifier.height(32.dp))
                Text(stringResource(page.title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(page.text),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        DotsIndicator(pagerState, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 16.dp))
        Box(Modifier.fillMaxWidth().height(96.dp).padding(horizontal = 24.dp), contentAlignment = Alignment.TopCenter) {
            if (isLast) {
                Button(
                    onClick = onFinished,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = extra.darkButton, contentColor = extra.onDarkButton),
                ) {
                    Text(stringResource(R.string.onb_start), style = MaterialTheme.typography.labelLarge)
                }
            } else {
                TextButton(
                    onClick = onFinished,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Text(
                        stringResource(R.string.onb_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Illustration(page: OnboardingPage) {
    val accent = MaterialTheme.colorScheme.primary
    Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(250.dp).clip(BloomShape).background(accent.copy(alpha = 0.12f)))
        Box(Modifier.size(170.dp).offset(x = 18.dp, y = 14.dp).clip(CookieShape).background(accent.copy(alpha = 0.14f)))
        Box(
            Modifier
                .size(132.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(page.icon, null, tint = accent, modifier = Modifier.size(76.dp))
        }
        Satellite(page.satellites[0], Modifier.align(Alignment.TopStart).offset(x = 12.dp, y = 28.dp), 52.dp)
        Satellite(page.satellites[1], Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 8.dp), 44.dp)
        Satellite(page.satellites[2], Modifier.align(Alignment.BottomEnd).offset(x = (-14).dp, y = (-18).dp), 56.dp)
    }
}

@Composable
private fun Satellite(icon: ImageVector, modifier: Modifier, size: Dp) {
    Box(
        modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
private fun DotsIndicator(state: PagerState, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(state.pageCount) { index ->
            val selected = state.currentPage == index
            val width by animateDpAsState(if (selected) 26.dp else 8.dp, label = "dotWidth")
            Box(
                Modifier
                    .height(8.dp)
                    .size(width = width, height = 8.dp)
                    .clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}
