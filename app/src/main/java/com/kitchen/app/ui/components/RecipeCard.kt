package com.kitchen.app.ui.components

import xyz.whiledo.yui.design.components.pressClickable
import xyz.whiledo.yui.design.components.sharedPhoto

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kitchen.app.R
import com.kitchen.app.domain.RecipeRow
import com.kitchen.app.domain.Search
import xyz.whiledo.yui.design.theme.extra
@Composable
fun highlighted(text: String, query: String): AnnotatedString {
    val color = MaterialTheme.colorScheme.primary
    return remember(text, query, color) {
        val ranges = Search.ranges(text, query)
        if (ranges.isEmpty()) {
            AnnotatedString(text)
        } else {
            buildAnnotatedString {
                append(text)
                ranges.forEach { r ->
                    val end = (r.last + 1).coerceAtMost(text.length)
                    if (r.first < end) {
                        addStyle(
                            SpanStyle(background = color.copy(alpha = 0.22f), fontWeight = FontWeight.Bold),
                            r.first,
                            end,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecipeCard(
    row: RecipeRow,
    query: String,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    sharedKeyEnabled: Boolean = true,
) {
    val recipe = row.full.recipe
    Card(
        modifier = modifier.fillMaxWidth().pressClickable(onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(contentColor = MaterialTheme.colorScheme.onSurface, containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, extra.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        // Без IntrinsicSize: фото грузиться через SubcomposeLayout (Coil), який не підтримує
        // intrinsic-виміри — це й валило список. Тому розміри фото задано явно.
        Row(Modifier.padding(10.dp)) {
            RecipeImage(
                photoFile = recipe.photoFile,
                modifier = Modifier
                    .size(width = 112.dp, height = 136.dp)
                    .sharedPhoto("photo-${recipe.id}", enabled = sharedKeyEnabled)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Column(Modifier.weight(1f).heightIn(min = 136.dp).padding(start = 12.dp)) {
                Text(
                    text = highlighted(recipe.title, query),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                val snippet = row.snippet
                if (snippet != null) {
                    val label = stringResource(snippet.labelRes) + ": "
                    val body = highlighted(snippet.text, query)
                    val labelColor = MaterialTheme.colorScheme.primary
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = labelColor)) {
                                append(label)
                            }
                            append(body)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    val preview = recipe.description.ifBlank {
                        row.full.stepsSorted.firstOrNull()?.text.orEmpty()
                    }
                    Text(
                        text = highlighted(preview, query),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeartButton(favorite = recipe.isFavorite, onToggle = onToggleFavorite, modifier = Modifier.padding(end = 4.dp))
                    val minutes = recipe.timeMinutes
                    val degrees = recipe.temperatureCelsius
                    if (minutes != null || degrees != null) {
                        Icon(
                            if (minutes != null) Icons.Outlined.Schedule else Icons.Outlined.Thermostat,
                            null, tint = extra.time, modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        // «25 хв · 180 °C»
                        val label = listOfNotNull(
                            minutes?.let { formatMinutes(it) },
                            degrees?.let { stringResource(R.string.temperature_format, it) },
                        ).joinToString(" · ")
                        Text(label, style = MaterialTheme.typography.labelMedium, color = extra.time, maxLines = 1)
                        Spacer(Modifier.width(10.dp))
                    }
                    if (recipe.cookedCount > 0) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = extra.badge, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            cookedText(recipe.cookedCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = extra.badge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
