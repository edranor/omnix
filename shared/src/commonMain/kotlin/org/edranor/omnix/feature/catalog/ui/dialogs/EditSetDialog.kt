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

@file:Suppress("FunctionName", "ktlint:standard:function-naming")

package org.edranor.omnix.feature.catalog.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel

/**
 * Dialog for creating or editing a collectible set definition.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditSetDialog(
    set: CollectibleSetModel,
    categories: List<CategoryModel>,
    countries: List<CountryModel>,
    allSections: List<CatalogSectionModel> = emptyList(),
    allSets: List<CollectibleSetModel> = emptyList(),
    onSave: (CollectibleSetModel, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(set.name) }
    var code by remember { mutableStateOf(set.code ?: "") }
    var selectedCategoryId by remember { mutableStateOf(set.categoryId.ifBlank { categories.firstOrNull()?.id ?: "" }) }
    var selectedCountryId by remember { mutableStateOf(set.countryId ?: "") }
    var selectedSectionId by remember { mutableStateOf(set.sectionId) }
    var selectedParentSetId by remember { mutableStateOf(set.parentSetId) }
    var setType by remember { mutableStateOf(set.setType) }
    var description by remember { mutableStateOf(set.description ?: "") }
    var startYearText by remember { mutableStateOf(set.startYear?.toString() ?: "") }
    var endYearText by remember { mutableStateOf(set.endYear?.toString() ?: "") }
    var expectedCountText by remember { mutableStateOf(set.expectedItemsCount?.toString() ?: "") }

    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var countryDropdownExpanded by remember { mutableStateOf(false) }
    var sectionDropdownExpanded by remember { mutableStateOf(false) }
    var parentSetDropdownExpanded by remember { mutableStateOf(false) }

    val candidateParentSets =
        remember(allSets, set, selectedCategoryId) {
            allSets.filter { s ->
                s.isRoot && s.id != set.id && (selectedCategoryId.isBlank() || s.categoryId == selectedCategoryId)
            }
        }

    val availableSectionsForSet =
        remember(allSections, selectedCountryId, selectedCategoryId) {
            allSections.filter { sec ->
                val matchesCountry =
                    selectedCountryId.isBlank() ||
                        sec.appliesToAllCountries ||
                        sec.countryId.isNullOrBlank() ||
                        sec.countryId == selectedCountryId ||
                        sec.countryIds.contains(selectedCountryId)
                val matchesCategory =
                    selectedCategoryId.isBlank() ||
                        sec.categoryId.isBlank() ||
                        sec.categoryId == selectedCategoryId
                matchesCountry && matchesCategory
            }
        }

    val buildUpdatedSet = {
        set.copy(
            name = name,
            code = code.takeIf { it.isNotBlank() },
            categoryId = selectedCategoryId,
            countryId = selectedCountryId.takeIf { it.isNotBlank() },
            sectionId = selectedSectionId,
            parentSetId = selectedParentSetId,
            setType = setType,
            description = description.takeIf { it.isNotBlank() },
            startYear = startYearText.toLongOrNull(),
            endYear = endYearText.toLongOrNull(),
            expectedItemsCount = expectedCountText.toLongOrNull(),
        )
    }

    val isNew = set.id.isBlank()
    val isSaveEnabled = name.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = 480.dp, max = 560.dp),
        title = { Text(if (isNew) "Create Set" else "Edit Set") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Set Name") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Code / Catalog Ref") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))

                // Category selector
                if (categories.isNotEmpty()) {
                    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
                    ExposedDropdownMenuBox(
                        expanded = categoryDropdownExpanded,
                        onExpandedChange = { categoryDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedCategory?.name ?: "Select Category",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = categoryDropdownExpanded,
                            onDismissRequest = { categoryDropdownExpanded = false },
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        categoryDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Country selector
                val selectedCountry = countries.firstOrNull { it.id == selectedCountryId }
                ExposedDropdownMenuBox(
                    expanded = countryDropdownExpanded,
                    onExpandedChange = { countryDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedCountry?.effectiveDisplayName ?: "None / Unassigned",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Country") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryDropdownExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = countryDropdownExpanded,
                        onDismissRequest = { countryDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("None / Unassigned") },
                            onClick = {
                                selectedCountryId = ""
                                selectedSectionId = null
                                countryDropdownExpanded = false
                            },
                        )
                        countries.sortedBy { it.effectiveDisplayName.lowercase() }.forEach { country ->
                            DropdownMenuItem(
                                text = { Text(country.effectiveDisplayName) },
                                onClick = {
                                    if (selectedCountryId != country.id) {
                                        selectedCountryId = country.id
                                        selectedSectionId = null
                                    }
                                    countryDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                // Section selector
                val selectedSection = availableSectionsForSet.firstOrNull { it.id == selectedSectionId }
                val sectionDisplayTitle =
                    when {
                        selectedSectionId == null -> "Auto-resolve by year"
                        selectedSection != null -> selectedSection.name
                        else -> "Auto-resolve by year"
                    }
                ExposedDropdownMenuBox(
                    expanded = sectionDropdownExpanded,
                    onExpandedChange = { if (selectedCountryId.isNotBlank()) sectionDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = if (selectedCountryId.isBlank()) "Select Country first" else sectionDisplayTitle,
                        onValueChange = {},
                        readOnly = true,
                        enabled = selectedCountryId.isNotBlank(),
                        label = { Text("Catalog Section") },
                        trailingIcon = {
                            if (selectedCountryId.isNotBlank()) {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = sectionDropdownExpanded)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = sectionDropdownExpanded,
                        onDismissRequest = { sectionDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Auto-resolve by year") },
                            onClick = {
                                selectedSectionId = null
                                sectionDropdownExpanded = false
                            },
                        )
                        availableSectionsForSet.forEach { sec ->
                            val range =
                                when {
                                    sec.startYear != null && sec.endYear != null -> " (${sec.startYear} - ${sec.endYear})"
                                    sec.startYear != null -> " (From ${sec.startYear})"
                                    else -> ""
                                }
                            DropdownMenuItem(
                                text = { Text("${sec.name}$range") },
                                onClick = {
                                    selectedSectionId = sec.id
                                    sectionDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                // Parent Set selector
                if (candidateParentSets.isNotEmpty() || selectedParentSetId != null) {
                    val selectedParentSet =
                        candidateParentSets.firstOrNull { it.id == selectedParentSetId }
                            ?: allSets.firstOrNull { it.id == selectedParentSetId }
                    val parentSetDisplayTitle = selectedParentSet?.name ?: "None (Top-Level Set)"

                    ExposedDropdownMenuBox(
                        expanded = parentSetDropdownExpanded,
                        onExpandedChange = { parentSetDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = parentSetDisplayTitle,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Parent Set (Optional)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = parentSetDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = parentSetDropdownExpanded,
                            onDismissRequest = { parentSetDropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None (Top-Level Set)") },
                                onClick = {
                                    selectedParentSetId = null
                                    parentSetDropdownExpanded = false
                                },
                            )
                            candidateParentSets.forEach { parentCandidate ->
                                DropdownMenuItem(
                                    text = { Text(parentCandidate.name) },
                                    onClick = {
                                        selectedParentSetId = parentCandidate.id
                                        if (selectedCountryId.isBlank() && !parentCandidate.countryId.isNullOrBlank()) {
                                            selectedCountryId = parentCandidate.countryId
                                        }
                                        if (selectedSectionId == null && !parentCandidate.sectionId.isNullOrBlank()) {
                                            selectedSectionId = parentCandidate.sectionId
                                        }
                                        parentSetDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = setType,
                    onValueChange = { setType = it },
                    label = { Text("Set Type (SERIES, COMMEMORATIVE, etc.)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = expectedCountText,
                    onValueChange = { expectedCountText = it },
                    label = { Text("Expected Items Count") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startYearText,
                        onValueChange = { startYearText = it },
                        label = { Text("Start Year") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endYearText,
                        onValueChange = { endYearText = it },
                        label = { Text("End Year") },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onSave(buildUpdatedSet(), true) },
                    enabled = isSaveEnabled,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.List,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isNew) "Save & Add Members" else "Save & Open Members")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onSave(buildUpdatedSet(), false) },
                        enabled = isSaveEnabled,
                    ) {
                        Text("Save")
                    }
                }
            }
        },
    )
}
