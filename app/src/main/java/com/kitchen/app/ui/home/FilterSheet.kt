package com.kitchen.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kitchen.app.R
import com.kitchen.app.domain.Category
import com.kitchen.app.domain.RecipeFilter
import com.kitchen.app.domain.TimeFilter
import com.kitchen.app.ui.components.KitchenFilterChip
import com.kitchen.app.ui.components.PrimaryButton
import com.kitchen.app.ui.components.SecondaryButton

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    initial: RecipeFilter,
    onApply: (RecipeFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(initial) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text(stringResource(R.string.filter_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))

            SectionTitle(R.string.filter_category)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Category.entries.forEach { category ->
                    val selected = category in draft.categories
                    KitchenFilterChip(
                        label = stringResource(category.labelRes),
                        selected = selected,
                        icon = category.icon,
                        onClick = {
                            draft = draft.copy(
                                categories = if (selected) draft.categories - category else draft.categories + category,
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            SectionTitle(R.string.filter_time)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TimeFilter.entries.forEach { option ->
                    KitchenFilterChip(
                        label = stringResource(option.labelRes),
                        selected = draft.time == option,
                        onClick = { draft = draft.copy(time = option) },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            SectionTitle(R.string.filter_extra)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KitchenFilterChip(
                    label = stringResource(R.string.only_favorites),
                    selected = draft.favoritesOnly,
                    onClick = { draft = draft.copy(favoritesOnly = !draft.favoritesOnly) },
                )
                KitchenFilterChip(
                    label = stringResource(R.string.only_cooked),
                    selected = draft.cookedOnly,
                    onClick = { draft = draft.copy(cookedOnly = !draft.cookedOnly) },
                )
            }
            Spacer(Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(
                    text = stringResource(R.string.reset),
                    onClick = { onApply(RecipeFilter()) },
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = stringResource(R.string.apply),
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1.4f),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionTitle(res: Int) {
    Text(
        stringResource(res),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}
