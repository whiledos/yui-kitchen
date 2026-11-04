package com.kitchen.app.ui.edit

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.kitchen.app.R
import com.kitchen.app.domain.Category
import com.kitchen.app.domain.UnitType
import com.kitchen.app.ui.components.CompactButton
import com.kitchen.app.ui.components.KitchenFilterChip
import com.kitchen.app.ui.components.KitchenTextField
import com.kitchen.app.ui.components.PrimaryButton
import com.kitchen.app.ui.components.RecipeImage
import com.kitchen.app.ui.components.SecondaryButton
import com.kitchen.app.ui.theme.extra
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditScreen(
    vm: EditViewModel,
    onClose: () -> Unit,
    onSaved: (Long) -> Unit,
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setPhoto(uri)
    }
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = vm.steps.indexOfFirst { "step-${it.key}" == from.key }
        val toIndex = vm.steps.indexOfFirst { "step-${it.key}" == to.key }
        if (fromIndex >= 0 && toIndex >= 0) vm.moveStep(fromIndex, toIndex)
    }

    LaunchedEffect(vm.photoFailed) {
        if (vm.photoFailed) {
            snackbar.showSnackbar(context.resources.getString(R.string.photo_failed))
            vm.photoFailed = false
        }
    }

    fun requestClose() {
        if (vm.dirty) confirmDiscard = true else onClose()
    }
    BackHandler(enabled = vm.dirty) { confirmDiscard = true }

    Scaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(if (vm.isEditing) R.string.edit_recipe else R.string.new_recipe),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = ::requestClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SecondaryButton(
                        text = stringResource(R.string.cancel),
                        onClick = ::requestClose,
                        modifier = Modifier.weight(1f),
                    )
                    PrimaryButton(
                        text = stringResource(if (vm.isEditing) R.string.save_changes else R.string.save),
                        onClick = { vm.save(onSaved) },
                        enabled = !vm.saving,
                        modifier = Modifier.weight(1.4f),
                    )
                }
            }
        },
    ) { padding ->
        if (vm.loading) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "photo") {
                PhotoBlock(
                    photoFile = vm.photoFile,
                    onPick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onRemove = vm::removePhoto,
                )
            }
            item(key = "title") {
                KitchenTextField(
                    value = vm.title,
                    onValueChange = vm::onTitle,
                    label = stringResource(R.string.field_title),
                    error = vm.titleError()?.let { stringResource(it) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                )
            }
            item(key = "category") {
                Column {
                    Text(stringResource(R.string.field_category), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Category.entries.forEach { category ->
                            KitchenFilterChip(
                                label = stringResource(category.labelRes),
                                selected = category in vm.categories,
                                icon = category.icon,
                                onClick = { vm.toggleCategory(category) },
                            )
                        }
                    }
                    vm.categoryError()?.let {
                        Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
                    }
                }
            }
            item(key = "time") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    KitchenTextField(
                        value = vm.time,
                        onValueChange = vm::onTime,
                        label = stringResource(R.string.field_time),
                        error = vm.timeError()?.let { stringResource(it) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    )
                    KitchenTextField(
                        value = vm.temperature,
                        onValueChange = vm::onTemperature,
                        label = stringResource(R.string.field_temperature),
                        error = vm.temperatureError()?.let { stringResource(it) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    )
                }
            }
            item(key = "description") {
                KitchenTextField(
                    value = vm.description,
                    onValueChange = vm::onDescription,
                    label = stringResource(R.string.field_description),
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
            item(key = "notes") {
                KitchenTextField(
                    value = vm.notes,
                    onValueChange = vm::onNotes,
                    label = stringResource(R.string.field_notes),
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }

            item(key = "ingredients-header") {
                SectionHeader(R.string.section_ingredients, vm.ingredientsError())
            }
            itemsIndexed(vm.ingredients, key = { _, item -> "ing-${item.key}" }) { index, draft ->
                IngredientCard(
                    draft = draft,
                    nameError = vm.ingredientNameError(draft),
                    quantityError = vm.ingredientQuantityError(draft),
                    onChange = { vm.updateIngredient(index, it) },
                    onRemove = { vm.removeIngredient(index) },
                )
            }
            item(key = "add-ingredient") {
                CompactButton(
                    text = stringResource(R.string.add_ingredient),
                    onClick = vm::addIngredient,
                    icon = Icons.Filled.Add,
                    mini = true,
                )
            }

            item(key = "steps-header") {
                SectionHeader(R.string.section_steps, vm.stepsError())
            }
            itemsIndexed(vm.steps, key = { _, step -> "step-${step.key}" }) { index, step ->
                ReorderableItem(reorderState, key = "step-${step.key}") { isDragging ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(if (isDragging) 8.dp else 0.dp, MaterialTheme.shapes.large),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(contentColor = MaterialTheme.colorScheme.onSurface, containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, extra.border),
                    ) {
                        Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
                            IconButton(onClick = {}, modifier = Modifier.draggableHandle()) {
                                Icon(Icons.Filled.DragHandle, stringResource(R.string.cd_drag_handle))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.step_number, index + 1),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                                )
                                KitchenTextField(
                                    value = step.text,
                                    onValueChange = { vm.updateStep(index, it) },
                                    label = stringResource(R.string.step_hint),
                                    singleLine = false,
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth(),
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                )
                            }
                            IconButton(onClick = { vm.removeStep(index) }) {
                                Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.remove_step))
                            }
                        }
                    }
                }
            }
            item(key = "add-step") {
                CompactButton(
                    text = stringResource(R.string.add_step),
                    onClick = vm::addStep,
                    icon = Icons.Filled.Add,
                )
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_text)) },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.keep_editing)) } },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    onClose()
                }) { Text(stringResource(R.string.discard_confirm), color = MaterialTheme.colorScheme.error) }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
    }
}

@Composable
private fun SectionHeader(titleRes: Int, error: Int?) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(stringResource(titleRes), style = MaterialTheme.typography.titleLarge)
        if (error != null) {
            Text(stringResource(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PhotoBlock(photoFile: String?, onPick: () -> Unit, onRemove: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onPick),
    ) {
        if (photoFile == null) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.photo_add), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        } else {
            RecipeImage(photoFile, Modifier.fillMaxSize())
            Row(Modifier.align(Alignment.TopEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallRoundButton(Icons.Outlined.Edit, stringResource(R.string.photo_change), onPick)
                SmallRoundButton(Icons.Outlined.Close, stringResource(R.string.photo_remove), onRemove)
            }
        }
    }
}

@Composable
private fun SmallRoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
        IconButton(onClick = onClick) { Icon(icon, description, tint = Color.White) }
    }
}

@Composable
private fun IngredientCard(
    draft: IngredientDraft,
    nameError: Int?,
    quantityError: Int?,
    onChange: (IngredientDraft) -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(contentColor = MaterialTheme.colorScheme.onSurface, containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, extra.border),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                KitchenTextField(
                    value = draft.name,
                    onValueChange = { onChange(draft.copy(name = it)) },
                    label = stringResource(R.string.ingredient_name),
                    error = nameError?.let { stringResource(it) },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                )
                IconButton(onClick = onRemove, modifier = Modifier.padding(top = 8.dp).size(32.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.remove_ingredient), modifier = Modifier.size(18.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                KitchenTextField(
                    value = if (draft.unit == UnitType.TO_TASTE) "" else draft.quantity,
                    onValueChange = { onChange(draft.copy(quantity = it)) },
                    label = stringResource(R.string.ingredient_quantity),
                    error = quantityError?.let { stringResource(it) },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                )
                UnitPicker(
                    selected = draft.unit,
                    onSelect = { onChange(draft.copy(unit = it)) },
                    modifier = Modifier.weight(1f).padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun UnitPicker(selected: UnitType, onSelect: (UnitType) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Surface(
            onClick = { open = true },
            shape = MaterialTheme.shapes.medium,
            color = extra.input,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Row(
                Modifier.padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(selected.labelRes),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                Icon(Icons.Filled.ArrowDropDown, null)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            UnitType.entries.forEach { unit ->
                DropdownMenuItem(
                    text = { Text(stringResource(unit.labelRes)) },
                    onClick = {
                        open = false
                        onSelect(unit)
                    },
                )
            }
        }
    }
}
