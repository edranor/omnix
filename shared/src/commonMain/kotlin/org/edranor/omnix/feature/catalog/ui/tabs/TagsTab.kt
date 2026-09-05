package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.*
import org.edranor.omnix.feature.catalog.ui.components.*
import org.edranor.omnix.theme.Dimens

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun TagsTab(
    item: ReferenceItemModel,
    allTags: List<String>,
    onToggleTag: (String, Boolean) -> Unit,
    tagsFieldName: String,
    aliases: List<String> = emptyList(),
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        TagsSection(item, allTags, onToggleTag, tagsFieldName, aliases)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun TagsSection(
    item: ReferenceItemModel,
    allTags: List<String>,
    onToggleTag: ((String, Boolean) -> Unit)? = null,
    tagsFieldName: String,
    aliases: List<String> = emptyList(),
    showUnassigned: Boolean = true,
) {
    val assignedThemesStr =
        item.details[tagsFieldName]?.let {
            if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString().replace("\"", "")
        } ?: aliases.firstNotNullOfOrNull { alias ->
            item.details[alias]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString().replace("\"", "")
            }
        } ?: ""
    val assignedTags = assignedThemesStr.split(Regex("[,|]")).map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val availableTags = allTags.filter { it !in assignedTags }

    if (assignedTags.isNotEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text(
                    text = "ASSIGNED TAGS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    assignedTags.forEach { tag ->
                        androidx.compose.material3.FilterChip(
                            selected = true,
                            onClick = { onToggleTag?.invoke(tag, false) },
                            label = { Text(tag) },
                        )
                    }
                }
            }
        }
    }

    if (showUnassigned && availableTags.isNotEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text(
                    text = "UNASSIGNED TAGS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    availableTags.forEach { tag ->
                        androidx.compose.material3.FilterChip(
                            selected = false,
                            onClick = { /* Future edit functionality */ },
                            label = { Text(tag) },
                        )
                    }
                }
            }
        }
    }

    if (assignedTags.isEmpty() && availableTags.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge), contentAlignment = Alignment.Center) {
            Text("No tags available", style = MaterialTheme.typography.bodyLarge)
        }
    }
}
