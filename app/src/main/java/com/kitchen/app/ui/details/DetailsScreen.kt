package com.kitchen.app.ui.details

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kitchen.app.R
import com.kitchen.app.data.IngredientEntity
import com.kitchen.app.data.RecipeWithDetails
import com.kitchen.app.domain.Category
import com.kitchen.app.domain.UnitType
import xyz.whiledo.yui.design.components.CompactButton
import xyz.whiledo.yui.design.components.CookieShape
import com.kitchen.app.ui.components.HeartButton
import xyz.whiledo.yui.design.components.PrimaryButton
import com.kitchen.app.ui.components.RecipeImage
import com.kitchen.app.ui.components.amountText
import com.kitchen.app.ui.components.cookedText
import com.kitchen.app.ui.components.formatMinutes
import xyz.whiledo.yui.design.components.sharedPhoto
import xyz.whiledo.yui.design.theme.QuantityStyle
import xyz.whiledo.yui.design.theme.RubikFamily
import xyz.whiledo.yui.design.theme.extra
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    vm: DetailsViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onStartCooking: (Long) -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val pendingCart by vm.pendingCart.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showPdfDialog by rememberSaveable { mutableStateOf(false) }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) vm.savePdf(uri)
    }

    LaunchedEffect(state) {
        if (state is DetailsState.Missing) onBack()
    }
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is DetailsEvent.IngredientsAdded -> snackbar.showSnackbar(
                    context.resources.getQuantityString(R.plurals.ingredients_added, event.count, event.count),
                )
                DetailsEvent.CookedMarked -> snackbar.showSnackbar(context.resources.getString(R.string.cooked_marked))
                DetailsEvent.PdfSaved -> snackbar.showSnackbar(context.resources.getString(R.string.pdf_saved))
                DetailsEvent.PdfFailed -> snackbar.showSnackbar(context.resources.getString(R.string.pdf_failed))
                is DetailsEvent.SharePdf -> {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, context.resources.getString(R.string.pdf_share)))
                }
            }
        }
    }

    val found = state as? DetailsState.Found ?: run {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    val recipe = found.recipe

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Hero(
                recipe = recipe,
                onBack = onBack,
                onToggleFavorite = { vm.toggleFavorite(recipe.recipe.isFavorite) },
                onEdit = { onEdit(recipe.recipe.id) },
                onDelete = { confirmDelete = true },
            )
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                // Під фото: стрілка «почати приготування» ліворуч, маленька PDF — праворуч.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledIconButton(
                        onClick = { onStartCooking(recipe.recipe.id) },
                        modifier = Modifier.size(44.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.start_cooking))
                    }
                    Spacer(Modifier.weight(1f))
                    CompactButton(text = stringResource(R.string.pdf_label), onClick = { showPdfDialog = true })
                }
                Overview(
                    recipe = recipe,
                    onAddToCart = { vm.requestAddToCart(recipe) },
                    onDone = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        vm.markCooked()
                    },
                )
            }
        }
    }

    if (showPdfDialog) {
        AlertDialog(
            onDismissRequest = { showPdfDialog = false },
            icon = { Icon(Icons.Outlined.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(stringResource(R.string.pdf_dialog_title)) },
            text = { Text(stringResource(R.string.pdf_dialog_text)) },
            dismissButton = {
                TextButton(onClick = {
                    showPdfDialog = false
                    vm.sharePdf()
                }) { Text(stringResource(R.string.pdf_share)) }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPdfDialog = false
                    pdfLauncher.launch(vm.suggestedPdfName())
                }) { Text(stringResource(R.string.pdf_save)) }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_recipe_title)) },
            text = { Text(stringResource(R.string.delete_recipe_text, recipe.recipe.title)) },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.delete()
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
    }

    pendingCart?.let { pending ->
        AlertDialog(
            onDismissRequest = vm::dismissCart,
            title = { Text(stringResource(R.string.cart_conflict_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pluralStringResource(R.plurals.cart_conflict_text, pending.conflicts, pending.conflicts))
                    Text(stringResource(R.string.cart_conflict_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.resolveCart(merge = false) }) { Text(stringResource(R.string.keep_separate)) }
            },
            confirmButton = {
                TextButton(onClick = { vm.resolveCart(merge = true) }) { Text(stringResource(R.string.merge_quantity)) }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
    }
}

@Composable
private fun Hero(
    recipe: RecipeWithDetails,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val hasPhoto = recipe.recipe.photoFile != null
    val contentColor = if (hasPhoto) Color.White else MaterialTheme.colorScheme.onSurface
    val buttonBackground = if (hasPhoto) Color.Black.copy(alpha = 0.36f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
    var menuOpen by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxWidth().height(272.dp)) {
        RecipeImage(
            photoFile = recipe.recipe.photoFile,
            modifier = Modifier.fillMaxSize().sharedPhoto("photo-${recipe.recipe.id}", cornerDp = 0),
        )
        if (hasPhoto) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to extra.scrim)),
            )
        }
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OverlayButton(buttonBackground) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = contentColor)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OverlayButton(buttonBackground) {
                    HeartButton(
                        favorite = recipe.recipe.isFavorite,
                        onToggle = onToggleFavorite,
                        modifier = Modifier.size(48.dp),
                        idleTint = contentColor,
                    )
                }
                Box {
                    OverlayButton(buttonBackground) {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, stringResource(R.string.more), tint = contentColor)
                        }
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.edit)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                            onClick = { menuOpen = false; onEdit() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
        }
        Text(
            text = recipe.recipe.title,
            style = MaterialTheme.typography.headlineMedium,
            color = contentColor,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        )
    }
}

@Composable
private fun OverlayButton(background: Color, content: @Composable () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun InfoChip(icon: ImageVector, text: String, tint: Color) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, extra.border),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Уся сторінка рецепта: чіпи, опис, інгредієнти, приготування, нотатки й «Готово!» — в самому низу. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Overview(recipe: RecipeWithDetails, onAddToCart: () -> Unit, onDone: () -> Unit) {
    val r = recipe.recipe
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Category.parseAll(r.category).forEach { category ->
                InfoChip(category.icon, stringResource(category.labelRes), MaterialTheme.colorScheme.primary)
            }
            r.timeMinutes?.let { InfoChip(Icons.Outlined.Schedule, formatMinutes(it), extra.time) }
            r.temperatureCelsius?.let {
                InfoChip(Icons.Outlined.Thermostat, stringResource(R.string.temperature_format, it), extra.time)
            }
            InfoChip(Icons.Outlined.CheckCircle, cookedText(r.cookedCount), extra.badge)
        }

        if (r.description.isNotBlank()) {
            Section(stringResource(R.string.section_description)) {
                Text(r.description, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp))
            }
        }

        val ingredients = recipe.ingredientsSorted
        if (ingredients.isNotEmpty()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.section_ingredients),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    CompactButton(
                        text = stringResource(R.string.add_to_cart),
                        onClick = onAddToCart,
                        icon = Icons.Outlined.ShoppingCart,
                        mini = true,
                    )
                }
                Spacer(Modifier.height(8.dp))
                IngredientsCard(ingredients)
            }
        }

        val steps = recipe.stepsSorted
        if (steps.isNotEmpty()) {
            Section(stringResource(R.string.tab_instructions)) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    steps.forEachIndexed { index, step ->
                        Row {
                            Box(
                                Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    (index + 1).toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                step.text,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 28.sp),
                                modifier = Modifier.weight(1f).padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        if (r.notes.isNotBlank()) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                border = BorderStroke(1.dp, extra.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.section_notes), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(r.notes, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        PrimaryButton(
            text = stringResource(R.string.done),
            onClick = onDone,
            icon = Icons.Outlined.CheckCircle,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.navigationBarsPadding().height(12.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** Компактний список: один рядок на інгредієнт у спільній картці. */
@Composable
private fun IngredientsCard(items: List<IngredientEntity>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(1.dp, extra.border),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            items.forEachIndexed { index, item ->
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(34.dp).clip(CookieShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            item.name.trim().take(1).uppercase(),
                            fontFamily = RubikFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        item.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f),
                    )
                    val amount = amountText(item.quantity, UnitType.fromCode(item.unit))
                    if (amount.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Text(amount, style = QuantityStyle, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (index < items.lastIndex) HorizontalDivider(color = extra.border.copy(alpha = 0.6f))
            }
        }
    }
}
