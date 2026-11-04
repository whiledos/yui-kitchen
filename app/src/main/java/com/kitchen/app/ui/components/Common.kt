package com.kitchen.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.kitchen.app.KitchenApp
import com.kitchen.app.R
import com.kitchen.app.domain.UnitType
import com.kitchen.app.domain.amountText
import com.kitchen.app.domain.minutesText
import xyz.whiledo.yui.design.components.CookieShape
import xyz.whiledo.yui.design.components.shimmer
import xyz.whiledo.yui.design.theme.extra
import java.io.File

// Загальні кнопки, поля вводу, порожній стан, теми й шрифти живуть у бібліотеці yui-design;
// тут лишилося те, що знає про рецепти (фото, серце «улюблене», форматування часу й кількостей).

// ---------- Серце з «поп»-анімацією ----------

@Composable
fun HeartButton(
    favorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    idleTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val haptic = LocalHapticFeedback.current
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(favorite) {
        if (first) {
            first = false
        } else if (favorite) {
            scale.snapTo(0.6f)
            scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 380f))
        }
    }
    IconButton(
        onClick = {
            haptic.performHapticFeedback(if (favorite) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            onToggle()
        },
        modifier = modifier.size(44.dp),
    ) {
        Icon(
            imageVector = if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = stringResource(if (favorite) R.string.cd_remove_favorite else R.string.cd_add_favorite),
            tint = if (favorite) extra.heart else idleTint,
            modifier = Modifier.size(24.dp).scale(scale.value),
        )
    }
}

// ---------- Фото ----------

@Composable
fun rememberPhotoFile(name: String?): File? {
    val context = LocalContext.current
    return remember(name) {
        name?.let { (context.applicationContext as KitchenApp).container.photos.file(it) }
    }
}

/** Ілюстрований плейсхолдер для рецептів без фото: рожевий фон + прибори. */
@Composable
fun PhotoPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(0.62f).clip(CookieShape).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)),
        )
        Icon(
            imageVector = Icons.Outlined.Restaurant,
            contentDescription = stringResource(R.string.cd_no_photo),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
            modifier = Modifier.fillMaxSize(0.34f),
        )
    }
}

@Composable
fun RecipeImage(photoFile: String?, modifier: Modifier = Modifier) {
    val file = rememberPhotoFile(photoFile)
    if (file == null) {
        PhotoPlaceholder(modifier)
    } else {
        SubcomposeAsyncImage(
            model = file,
            contentDescription = stringResource(R.string.cd_recipe_photo),
            modifier = modifier,
            contentScale = ContentScale.Crop,
            loading = { Box(Modifier.fillMaxSize().shimmer()) },
            error = { PhotoPlaceholder(Modifier.fillMaxSize()) },
        )
    }
}

// ---------- Форматування ----------

@Composable
fun formatMinutes(minutes: Int): String = LocalContext.current.resources.minutesText(minutes)

@Composable
fun amountText(quantity: Double?, unit: UnitType): String =
    LocalContext.current.resources.amountText(quantity, unit)

@Composable
fun cookedText(count: Int): String = pluralStringResource(R.plurals.cooked_times, count, count)
