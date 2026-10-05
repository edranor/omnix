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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel

/**
 * Reusable dialog for creating or editing a catalog section.
 *
 * @param initialSection Existing section to edit, or null to create a new section.
 * @param categoryId Default category identifier when creating a new section.
 * @param categoryName Display name of the active category (e.g. "Stamps").
 * @param countryId Default country identifier when creating a new section.
 * @param countryGroupId Default country group identifier when creating a new section.
 * @param countries List of available countries for multi-country selection.
 * @param countryGroups List of available country groups (e.g. British Commonwealth).
 * @param categories List of available categories for display name lookup.
 * @param onDismissRequest Callback invoked when the dialog is dismissed or cancelled.
 * @param onSave Callback invoked with the constructed [CatalogSectionModel] when confirmed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditSectionDialog(
    initialSection: CatalogSectionModel? = null,
    categoryId: String = "",
    categoryName: String? = null,
    countryId: String = "",
    countryGroupId: String? = null,
    countries: List<CountryModel> = emptyList(),
    countryGroups: List<CountryGroupModel> = emptyList(),
    categories: List<CategoryModel> = emptyList(),
    onDismissRequest: () -> Unit,
    onSave: (CatalogSectionModel) -> Unit,
) {
    val availableCountryGroups = countryGroups
    val availableCountries = countries

    val targetCatId = initialSection?.categoryId?.takeIf { it.isNotBlank() } ?: categoryId
    val matchedCat = categories.find { it.id == targetCatId }
    val effectiveCategoryName =
        categoryName?.takeIf { it.isNotBlank() }
            ?: matchedCat?.displayName?.takeIf { it.isNotBlank() }
            ?: matchedCat?.name?.takeIf { it.isNotBlank() }
            ?: targetCatId.takeIf { it.isNotBlank() }?.let { id ->
                id.removePrefix("cat_")
                    .replace('_', ' ')
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { word ->
                        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                    }
            }
            ?: "Category"

    var name by remember(initialSection) { mutableStateOf(initialSection?.name ?: "") }
    var displayName by remember(initialSection) { mutableStateOf(initialSection?.displayName ?: "") }
    var code by remember(initialSection) { mutableStateOf(initialSection?.code ?: "") }
    var startYear by remember(initialSection) { mutableStateOf(initialSection?.startYear?.toString() ?: "") }
    var endYear by remember(initialSection) { mutableStateOf(initialSection?.endYear?.toString() ?: "") }
    var sectionType by remember(initialSection) {
        mutableStateOf(initialSection?.sectionType ?: CatalogSectionModel.TYPE_TEMPORAL)
    }
    var description by remember(initialSection) { mutableStateOf(initialSection?.description ?: "") }
    var typeExpanded by remember { mutableStateOf(false) }

    var appliesToAllCountries by remember(initialSection) {
        mutableStateOf(initialSection?.appliesToAllCountries ?: false)
    }
    var selectedGroupIds by remember(initialSection, countryGroupId) {
        val initialIds =
            if (initialSection != null) {
                initialSection.countryGroupIds
            } else {
                listOfNotNull(countryGroupId?.takeIf { it.isNotBlank() })
            }
        mutableStateOf(initialIds.toSet())
    }
    var selectedCountryIds by remember(initialSection, countryId) {
        val initialIds =
            if (initialSection != null) {
                (initialSection.countryIds + listOfNotNull(initialSection.countryId)).filter { it.isNotBlank() }
            } else {
                listOfNotNull(countryId.takeIf { it.isNotBlank() })
            }
        mutableStateOf(initialIds.toSet())
    }
    var showCountryPicker by remember { mutableStateOf(false) }
    var countryFilterText by remember { mutableStateOf("") }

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
                Text(
                    text = "Category: $effectiveCategoryName",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 2.dp),
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Section Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name (Short Name)") },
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

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "Country Scope",
                    style = MaterialTheme.typography.titleSmall,
                )

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { appliesToAllCountries = !appliesToAllCountries }
                            .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = appliesToAllCountries,
                        onCheckedChange = { appliesToAllCountries = it },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Applies to ALL countries in $effectiveCategoryName",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                if (!appliesToAllCountries) {
                    if (availableCountryGroups.isNotEmpty()) {
                        Text(
                            text = "Country Groups (e.g. British Commonwealth)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            availableCountryGroups.forEach { group ->
                                val isSelected = selectedGroupIds.contains(group.id)
                                val count = group.memberCountryIds.size
                                val gName = group.displayName?.takeIf { it.isNotBlank() } ?: group.name
                                val label = if (count > 0) "$gName ($count)" else gName
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedGroupIds =
                                            if (isSelected) {
                                                selectedGroupIds - group.id
                                            } else {
                                                selectedGroupIds + group.id
                                            }
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }

                    if (availableCountries.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Specific Countries (${selectedCountryIds.size} selected)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { showCountryPicker = !showCountryPicker }) {
                                Text(if (showCountryPicker) "Hide Country List" else "Select Countries")
                            }
                        }

                        if (showCountryPicker) {
                            OutlinedTextField(
                                value = countryFilterText,
                                onValueChange = { countryFilterText = it },
                                placeholder = { Text("Filter countries...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            val displayedCountries =
                                remember(availableCountries, countryFilterText) {
                                    if (countryFilterText.isBlank()) {
                                        availableCountries.sortedBy { it.displayName ?: it.name }
                                    } else {
                                        val q = countryFilterText.trim().lowercase()
                                        availableCountries.filter {
                                            it.name.lowercase().contains(q) ||
                                                (it.displayName?.lowercase()?.contains(q) == true) ||
                                                (it.code?.lowercase()?.contains(q) == true)
                                        }.sortedBy { it.displayName ?: it.name }
                                    }
                                }
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 160.dp)
                                        .verticalScroll(rememberScrollState()),
                            ) {
                                displayedCountries.forEach { country ->
                                    val isSelected = selectedCountryIds.contains(country.id)
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedCountryIds =
                                                        if (isSelected) {
                                                            selectedCountryIds - country.id
                                                        } else {
                                                            selectedCountryIds + country.id
                                                        }
                                                }
                                                .padding(vertical = 2.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                selectedCountryIds =
                                                    if (checked) {
                                                        selectedCountryIds + country.id
                                                    } else {
                                                        selectedCountryIds - country.id
                                                    }
                                            },
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val cLabel = country.displayName?.takeIf { it.isNotBlank() } ?: country.name
                                        Text(
                                            text = if (country.code.isNullOrBlank()) cLabel else "$cLabel (${country.code})",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetCategoryId =
                        initialSection?.categoryId?.takeIf { it.isNotBlank() } ?: categoryId
                    val targetCountryId =
                        if (appliesToAllCountries || selectedGroupIds.isNotEmpty()) {
                            selectedCountryIds.firstOrNull()
                        } else {
                            selectedCountryIds.firstOrNull() ?: initialSection?.countryId?.takeIf { it.isNotBlank() } ?: countryId.takeIf { it.isNotBlank() }
                        }
                    val model =
                        CatalogSectionModel(
                            id = initialSection?.id ?: "",
                            categoryId = targetCategoryId,
                            countryId = targetCountryId,
                            name = name.trim(),
                            displayName = displayName.trim().takeIf { it.isNotBlank() },
                            code = code.trim().takeIf { it.isNotBlank() },
                            startYear = startYear.toLongOrNull(),
                            endYear = endYear.toLongOrNull(),
                            sortOrder = initialSection?.sortOrder ?: 0L,
                            sectionType = sectionType,
                            description = description.trim().takeIf { it.isNotBlank() },
                            appliesToAllCountries = appliesToAllCountries,
                            countryIds = selectedCountryIds.toList().sorted(),
                            countryGroupIds = selectedGroupIds.toList().sorted(),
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
