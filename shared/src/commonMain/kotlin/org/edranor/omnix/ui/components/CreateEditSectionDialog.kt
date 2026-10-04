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

package org.edranor.omnix.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel

/**
 * Reusable dialog for creating or editing a catalog section.
 *
 * @param initialSection Existing section to edit, or null to create a new section.
 * @param categoryId Default category identifier when creating a new section.
 * @param countryId Default country identifier when creating a new section.
 * @param onDismissRequest Callback invoked when the dialog is dismissed or cancelled.
 * @param onSave Callback invoked with the constructed [CatalogSectionModel] when confirmed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditSectionDialog(
    initialSection: CatalogSectionModel? = null,
    categoryId: String = "",
    countryId: String = "",
    onDismissRequest: () -> Unit,
    onSave: (CatalogSectionModel) -> Unit,
) {
    var name by remember(initialSection) { mutableStateOf(initialSection?.name ?: "") }
    var code by remember(initialSection) { mutableStateOf(initialSection?.code ?: "") }
    var startYear by remember(initialSection) { mutableStateOf(initialSection?.startYear?.toString() ?: "") }
    var endYear by remember(initialSection) { mutableStateOf(initialSection?.endYear?.toString() ?: "") }
    var sectionType by remember(initialSection) {
        mutableStateOf(initialSection?.sectionType ?: CatalogSectionModel.TYPE_TEMPORAL)
    }
    var description by remember(initialSection) { mutableStateOf(initialSection?.description ?: "") }
    var typeExpanded by remember { mutableStateOf(false) }

    val sectionTypes =
        listOf(
            CatalogSectionModel.TYPE_TEMPORAL,
            CatalogSectionModel.TYPE_THEMATIC,
            CatalogSectionModel.TYPE_SPECIALTY,
            CatalogSectionModel.TYPE_CUSTOM,
        )

    val parsedStart = startYear.trim().toLongOrNull()
    val parsedEnd = endYear.trim().toLongOrNull()
    val isYearRangeValid = parsedStart == null || parsedEnd == null || parsedStart <= parsedEnd

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(if (initialSection == null) "New Section" else "Edit Section")
        },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Section Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Code (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = startYear,
                        onValueChange = { text ->
                            if (text.isEmpty() || text == "-" || text.toLongOrNull() != null) {
                                startYear = text
                            }
                        },
                        label = { Text("Start Year") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endYear,
                        onValueChange = { text ->
                            if (text.isEmpty() || text == "-" || text.toLongOrNull() != null) {
                                endYear = text
                            }
                        },
                        label = { Text("End Year") },
                        isError = !isYearRangeValid,
                        supportingText =
                            if (!isYearRangeValid) {
                                { Text("Must be >= start year") }
                            } else {
                                null
                            },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = !typeExpanded },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = sectionType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Section Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier =
                            Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false },
                    ) {
                        sectionTypes.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type) },
                                onClick = {
                                    sectionType = type
                                    typeExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetCategoryId =
                        initialSection?.categoryId?.takeIf { it.isNotBlank() } ?: categoryId
                    val targetCountryId =
                        initialSection?.countryId?.takeIf { it.isNotBlank() } ?: countryId
                    val model =
                        CatalogSectionModel(
                            id = initialSection?.id ?: "",
                            categoryId = targetCategoryId,
                            countryId = targetCountryId,
                            name = name.trim(),
                            code = code.trim().takeIf { it.isNotBlank() },
                            startYear = startYear.toLongOrNull(),
                            endYear = endYear.toLongOrNull(),
                            sortOrder = initialSection?.sortOrder ?: 0L,
                            sectionType = sectionType,
                            description = description.trim().takeIf { it.isNotBlank() },
                            createdAt = initialSection?.createdAt,
                        )
                    onSave(model)
                },
                enabled = name.isNotBlank() && isYearRangeValid,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
    )
}
