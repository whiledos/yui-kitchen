package com.kitchen.app.ui.cart

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kitchen.app.R
import com.kitchen.app.data.CartItemEntity
import com.kitchen.app.domain.UnitType
import com.kitchen.app.domain.formatQuantity
import xyz.whiledo.yui.design.components.EmptyState
import xyz.whiledo.yui.design.components.YuiTextField
import xyz.whiledo.yui.design.components.SecondaryButton
import com.kitchen.app.ui.components.amountText
import xyz.whiledo.yui.design.components.dimmed
import xyz.whiledo.yui.design.components.enterAnimation
import xyz.whiledo.yui.design.theme.QuantityStyle
import xyz.whiledo.yui.design.theme.extra
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(vm: CartViewModel, onGoToRecipes: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val pending by vm.pendingProduct.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var newProduct by rememberSaveable { mutableStateOf("") }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val deletedMessage = stringResource(R.string.cart_item_deleted)
    val undoLabel = stringResource(R.string.undo)
    val otherGroup = stringResource(R.string.cart_other_group)

    fun submitProduct() {
        if (newProduct.isNotBlank()) {
            vm.addProduct(newProduct)
            newProduct = ""
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cart_title), style = MaterialTheme.typography.headlineSmall) },
                actions = {
                    if (state?.isEmpty == false) {
                        IconButton(onClick = { confirmClear = true }) {
                            Icon(Icons.Outlined.DeleteSweep, stringResource(R.string.clear_cart))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                YuiTextField(
                    value = newProduct,
                    onValueChange = { newProduct = it },
                    label = stringResource(R.string.add_product),
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
                FilledIconButton(
                    onClick = ::submitProduct,
                    modifier = Modifier.padding(top = 4.dp).size(52.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) { Icon(Icons.Filled.Add, stringResource(R.string.add)) }
            }

            val current = state
            when {
                current == null -> Unit
                current.isEmpty -> EmptyState(
                    icon = Icons.Outlined.ShoppingCart,
                    title = stringResource(R.string.cart_empty_title),
                    text = stringResource(R.string.cart_empty_text),
                    actionLabel = stringResource(R.string.tab_recipes),
                    onAction = onGoToRecipes,
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    current.groups.forEach { group ->
                        item(key = "g-${group.name}") {
                            SectionHeader(group.name ?: otherGroup)
                        }
                        items(group.items, key = { "i-${it.id}" }) { item ->
                            CartRow(
                                item = item,
                                editing = editingId == item.id,
                                onStartEdit = { editingId = item.id },
                                onCommitEdit = { text ->
                                    vm.setQuantity(item, text)
                                    editingId = null
                                },
                                onChecked = { checked ->
                                    haptic.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                                    vm.setChecked(item, checked)
                                },
                                onDelete = {
                                    vm.delete(item)
                                    scope.launch {
                                        snackbar.currentSnackbarData?.dismiss()
                                        val result = snackbar.showSnackbar(deletedMessage, actionLabel = undoLabel)
                                        if (result == SnackbarResult.ActionPerformed) vm.undoDelete()
                                    }
                                },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                    if (current.bought.isNotEmpty()) {
                        item(key = "g-bought") { SectionHeader(stringResource(R.string.bought)) }
                        items(current.bought, key = { "i-${it.id}" }) { item ->
                            CartRow(
                                item = item,
                                editing = false,
                                onStartEdit = {},
                                onCommitEdit = {},
                                onChecked = { checked ->
                                    haptic.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                                    vm.setChecked(item, checked)
                                },
                                onDelete = {
                                    vm.delete(item)
                                    scope.launch {
                                        snackbar.currentSnackbarData?.dismiss()
                                        val result = snackbar.showSnackbar(deletedMessage, actionLabel = undoLabel)
                                        if (result == SnackbarResult.ActionPerformed) vm.undoDelete()
                                    }
                                },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                    item(key = "clear") {
                        SecondaryButton(
                            text = stringResource(R.string.clear_cart),
                            onClick = { confirmClear = true },
                            icon = Icons.Outlined.DeleteSweep,
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        )
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_cart_title)) },
            text = { Text(stringResource(R.string.clear_cart_text)) },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    vm.clear()
                }) { Text(stringResource(R.string.clear)) }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
    }

    pending?.let { product ->
        AlertDialog(
            onDismissRequest = vm::dismissPending,
            title = { Text(stringResource(R.string.cart_exists_title)) },
            text = { Text(stringResource(R.string.cart_exists_text, product.name)) },
            dismissButton = {
                TextButton(onClick = { vm.resolvePending(merge = false) }) { Text(stringResource(R.string.keep_separate)) }
            },
            confirmButton = {
                TextButton(onClick = { vm.resolvePending(merge = true) }) { Text(stringResource(R.string.merge_quantity)) }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CartRow(
    item: CartItemEntity,
    editing: Boolean,
    onStartEdit: () -> Unit,
    onCommitEdit: (String) -> Unit,
    onChecked: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swipe = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = swipe,
        modifier = modifier.clip(MaterialTheme.shapes.large),
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        },
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(contentColor = MaterialTheme.colorScheme.onSurface, containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, extra.border),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { onChecked(!item.checked) }
                    .padding(start = 4.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = item.checked,
                    onCheckedChange = onChecked,
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        uncheckedColor = MaterialTheme.colorScheme.outline,
                    ),
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).dimmed(item.checked),
                )
                Spacer(Modifier.width(8.dp))
                val unit = UnitType.fromCode(item.unit)
                if (editing && unit != UnitType.TO_TASTE) {
                    QuantityEditor(item.quantity, onCommitEdit)
                } else {
                    val amount = amountText(item.quantity, unit)
                    Text(
                        text = amount.ifEmpty { "—" },
                        style = QuantityStyle,
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !item.checked && unit != UnitType.TO_TASTE, onClickLabel = stringResource(R.string.cd_edit_quantity)) { onStartEdit() }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .dimmed(item.checked),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuantityEditor(initial: Double?, onCommit: (String) -> Unit) {
    var text by remember { mutableStateOf(initial?.let(::formatQuantity).orEmpty()) }
    Box(
        Modifier
            .width(84.dp)
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(extra.input)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            textStyle = QuantityStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onCommit(text) }),
        )
    }
}
