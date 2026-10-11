package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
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

/**
 * Tab displaying assigned tags and available unassigned tags for a reference item.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun TagsTab(
    item: ReferenceItemModel,
    allTags: List<String> = emptyList(),
    onToggleTag: ((String, Boolean) -> Unit)? = null,
    tagsFieldName: String,
    aliases: List<String> = emptyList(),
    showUnassigned: Boolean = true,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        TagsSection(
            item = item,
            allTags = allTags,
            onToggleTag = onToggleTag,
            tagsFieldName = tagsFieldName,
            aliases = aliases,
            showUnassigned = showUnassigned,
        )
    }
}

/**
 * Section displaying assigned tags and unassigned tag suggestion chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun TagsSection(
    item: ReferenceItemModel,
    allTags: List<String> = emptyList(),
    onToggleTag: ((String, Boolean) -> Unit)? = null,
    tagsFieldName: String,
    aliases: List<String> = emptyList(),
    showUnassigned: Boolean = true,
) {
    val assignedThemesStr =
        item.details[tagsFieldName]
            ?: aliases.firstNotNullOfOrNull { alias -> item.details[alias] }
            ?: (
                if (tagsFieldName.equals("Tags", ignoreCase = true)) {
                    item.details["Themes"] ?: item.details["themes"]
                } else if (tagsFieldName.equals("Themes", ignoreCase = true)) {
                    item.details["Tags"] ?: item.details["tags"]
                } else {
                    item.details["Tags"] ?: item.details["tags"] ?: item.details["Themes"] ?: item.details["themes"]
                }
            )
            ?: ""
    val assignedTags = assignedThemesStr.split(Regex("[,|]")).map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val availableTags = if (showUnassigned) allTags.filter { it !in assignedTags } else emptyList()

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
                        if (onToggleTag != null) {
                            InputChip(
                                selected = true,
                                onClick = {},
                                label = { Text(tag) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { onToggleTag.invoke(tag, false) },
                                        modifier = Modifier.size(18.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Remove tag",
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                },
                            )
                        } else {
                            SuggestionChip(
                                onClick = {},
                                label = { Text(tag) },
                            )
                        }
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
                        SuggestionChip(
                            onClick = { onToggleTag?.invoke(tag, true) },
                            label = { Text(tag) },
                            icon =
                                if (onToggleTag != null) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = "Add tag",
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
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
