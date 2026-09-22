/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.table.EditLayoutSettings
import org.edranor.omnix.ui.components.table.SpacerNode

/**
 * A tab content composable that renders the dynamic and fixed details fields for the item being edited.
 */
@Composable
fun EditDetailsTab(
    title: String,
    onTitleChange: (String) -> Unit,
    issueDate: String,
    onIssueDateChange: (String) -> Unit,
    faceValue: String,
    onFaceValueChange: (String) -> Unit,
    denominationText: String?,
    onDenominationTextChange: (String) -> Unit,
    displayCountry: String,
    onDisplayCountryChange: (String) -> Unit,
    publisherName: String,
    onPublisherNameChange: (String) -> Unit,
    catalogRef: String,
    onCatalogRefChange: (String) -> Unit,
    sourceRef: String,
    item: ReferenceItemModel,
    detailsList: SnapshotStateList<Pair<String, String>>,
    availableDynamicKeys: List<String>,
    validationRules: List<FieldDefinition>,
    editSettings: EditLayoutSettings? = null,
    onUpdateSchema: ((List<FieldDefinition>) -> Unit)? = null,
    autocompleteValues: Map<String, List<String>> = emptyMap(),
    readOnlyKeys: List<String> = emptyList(),
    userAddedKeys: Set<String> = emptySet(),
) {
    val state =
        EditDetailsFormState(
            title = title,
            onTitleChange = onTitleChange,
            issueDate = issueDate,
            onIssueDateChange = onIssueDateChange,
            faceValue = faceValue,
            onFaceValueChange = onFaceValueChange,
            denominationText = denominationText,
            onDenominationTextChange = onDenominationTextChange,
            displayCountry = displayCountry,
            onDisplayCountryChange = onDisplayCountryChange,
            publisherName = publisherName,
            onPublisherNameChange = onPublisherNameChange,
            catalogRef = catalogRef,
            onCatalogRefChange = onCatalogRefChange,
            sourceRef = sourceRef,
            item = item,
            detailsList = detailsList,
            availableDynamicKeys = availableDynamicKeys,
            validationRules = validationRules,
            editSettings = editSettings,
            onUpdateSchema = onUpdateSchema,
            autocompleteValues = autocompleteValues,
            readOnlyKeys = readOnlyKeys,
            userAddedKeys = userAddedKeys,
        )
    EditDetailsTab(state = state)
}

/**
 * Renders the catalog item edit form using an [EditDetailsFormState] model.
 *
 * @param state Form state encapsulating all values, options, and callbacks.
 */
@Composable
fun EditDetailsTab(state: EditDetailsFormState) {
    val layoutSections =
        computeEditLayoutSections(
            validationRules = state.validationRules,
            editSettings = state.editSettings,
            detailsList = state.detailsList.toList(),
        )

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        layoutSections.forEach { layoutSection ->
            EditDetailsSectionCard(
                layoutSection = layoutSection,
                state = state,
            )
        }
    }
}

@Composable
private fun EditDetailsSectionCard(
    layoutSection: EditLayoutSection,
    state: EditDetailsFormState,
) {
    val sectionName = layoutSection.sectionName
    val sectionItems = layoutSection.items

    if (sectionItems.isEmpty()) return
    val hasRenderableFields = sectionItems.any { it !is SpacerNode }
    if (!hasRenderableFields) return

    val sectionRules = sectionItems.filterIsInstance<FieldDefinition>()
    val orphanKeysInDetails = sectionItems.filterIsInstance<String>()
    if (sectionRules.isEmpty() && orphanKeysInDetails.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium)) {
            EditSectionHeader(
                sectionName = sectionName,
                state = state,
            )

            val renderableItems =
                remember(sectionItems) {
                    sectionItems.filter { item ->
                        item !is FieldDefinition || item.type != FieldDataType.IMAGE
                    }
                }
            val rows =
                remember(renderableItems, state.editSettings) {
                    packEditGridRows(renderableItems) { getEditItemSpan(it, state.editSettings) }
                }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                        verticalAlignment = Alignment.Top,
                    ) {
                        row.items.forEach { gridItem ->
                            Box(
                                modifier = Modifier.weight(gridItem.span.toFloat()),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                val itemToRender = gridItem.item
                                if (itemToRender is SpacerNode) {
                                    Spacer(modifier = Modifier.fillMaxWidth().height(0.dp))
                                } else {
                                    val rule = itemToRender as? FieldDefinition
                                    val key = rule?.name ?: (itemToRender as String)
                                    if (isCoreCatalogProperty(key, rule?.core_mapping)) {
                                        FixedFieldEditor(key = key, rule = rule, state = state)
                                    } else {
                                        DynamicFieldEditor(key = key, rule = rule, state = state)
                                    }
                                }
                            }
                        }
                        if (row.remainingSpan > 0) {
                            Spacer(modifier = Modifier.weight(row.remainingSpan.toFloat()))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditSectionHeader(
    sectionName: String,
    state: EditDetailsFormState,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        var sectionLabel = sectionName
        val regex = Regex("\\$?\\{([^}]+)\\}")
        regex.findAll(sectionName).forEach { match ->
            val fieldName = match.groupValues[1].trim()
            val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName
            val value =
                when (cleanFieldName.lowercase()) {
                    "catalog ref" -> state.catalogRef.takeIf { it.isNotBlank() } ?: "n/a"
                    "title" -> state.title.takeIf { it.isNotBlank() } ?: "Untitled"
                    "issue date" -> state.issueDate
                    "face_value" -> state.faceValue
                    "country" -> state.displayCountry
                    "publisher" -> state.publisherName
                    else -> state.detailsList.firstOrNull { it.first.equals(cleanFieldName, ignoreCase = true) }?.second ?: ""
                }
            sectionLabel = sectionLabel.replace(match.value, value)
        }

        Text(
            sectionLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )

        if (sectionName.equals("General Information", ignoreCase = true)) {
            val unusedKeys =
                state.availableDynamicKeys.filter { key ->
                    state.detailsList.none { it.first == key } &&
                        !state.validationRules.any {
                            it.name.equals(key, ignoreCase = true) || it.import_aliases?.any { a ->
                                a.equals(key, ignoreCase = true)
                            } == true
                        }
                }
            if (unusedKeys.isNotEmpty()) {
                TextButton(
                    onClick = { state.detailsList.add(unusedKeys.first() to "") },
                ) { Text("Add Custom Field") }
            } else {
                TextButton(
                    onClick = { state.detailsList.add("Field ${state.detailsList.size + 1}" to "") },
                ) { Text("Add Custom Field") }
            }
        }
    }
}
