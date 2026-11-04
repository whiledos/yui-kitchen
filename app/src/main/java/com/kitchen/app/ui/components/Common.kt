package com.kitchen.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.kitchen.app.KitchenApp
import com.kitchen.app.R
import com.kitchen.app.domain.UnitType
import com.kitchen.app.domain.amountText
import com.kitchen.app.domain.minutesText
import com.kitchen.app.ui.theme.extra
import java.io.File

// ---------- Кнопки ----------

/** Кнопка-«пілюля», що на натисканні м'яко «квадратиться» — виразна, але стримана анімація форми. */
@Composable
fun rememberMorphingButtonShape(source: MutableInteractionSource): androidx.compose.ui.graphics.Shape {
    val pressed by source.collectIsPressedAsState()
    val radius by animateDpAsState(
        targetValue = if (pressed) 12.dp else 30.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "buttonRadius",
    )
    return RoundedCornerShape(radius)
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val source = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp).pressScale(source, pressedScale = 0.98f),
        enabled = enabled,
        shape = rememberMorphingButtonShape(source),
        interactionSource = source,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val source = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp).pressScale(source, pressedScale = 0.98f),
        shape = rememberMorphingButtonShape(source),
        interactionSource = source,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** Невелика тональна кнопка-пілюля: для другорядних дій (додати рядок, В кошик). */
@Composable
fun CompactButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    /** В 1,5 раза менша за звичайну compact-кнопку (для рядків інгредієнтів). */
    mini: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    androidx.compose.material3.FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = if (mini) 27.dp else 40.dp).pressScale(source, pressedScale = 0.97f),
        shape = rememberMorphingButtonShape(source),
        interactionSource = source,
        contentPadding = if (mini) {
            androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp)
        } else {
            androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp)
        },
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.primary,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (mini) 12.dp else 18.dp))
            Spacer(Modifier.width(if (mini) 4.dp else 6.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontSize = if (mini) 9.sp else 13.sp,
                lineHeight = if (mini) 12.sp else 18.sp,
            ),
            maxLines = 1,
        )
    }
}

// ---------- Поля вводу: білі, заокруглені ----------

@Composable
fun KitchenTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    placeholder: String? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(16.dp),
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = extra.input,
            unfocusedContainerColor = extra.input,
            errorContainerColor = extra.input,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
    )
}

fun numberKeyboard(ime: ImeAction = ImeAction.Next) =
    KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal, imeAction = ime)

// ---------- Серце з «поп»-анімацією ----------

@Composable
fun HeartButton(
    favorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    idleTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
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

// ---------- Порожній стан ----------

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(112.dp).clip(CookieShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
        }
        Spacer(Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.size(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.size(24.dp))
            PrimaryButton(text = actionLabel, onClick = onAction)
        }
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
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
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

@Composable
fun Modifier.dimmed(dim: Boolean): Modifier = this.alpha(if (dim) 0.55f else 1f)
