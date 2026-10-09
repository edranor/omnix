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

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.SectionDateUtils
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.CreateEditSectionInspectorPane
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.edranor.omnix.ui.components.formatSectionYears

/**
 * UI for viewing, editing, adding, and managing catalog sections by category and country.
 *
 * @param sections All available catalog sections.
 * @param categories List of available categories.
 * @param countries List of available countries.
 * @param countryGroups List of available country groups.
 * @param editingSection Catalog section currently being edited, or null.
 * @param deletingSection Catalog section staged for deletion, or null.
 * @param isAdding Whether the add section dialog is visible.
 * @param appError Optional error message to display in a dialog.
 * @param selectedCategoryId Currently selected category identifier filter.
 * @param selectedCountryId Currently selected country identifier filter.
 * @param onSelectCategory Callback invoked when the category filter changes.
 * @param onSelectCountry Callback invoked when the country filter changes.
 * @param onSetAdding Callback to toggle the adding state.
 * @param onSetEditing Callback to set or clear the section being edited.
 * @param onAttemptDelete Callback to initiate deletion confirmation.
 * @param onConfirmDelete Callback to execute section deletion.
 * @param onCancelDelete Callback to cancel section deletion.
 * @param onSave Callback to persist a section model.
 * @param onClearError Callback to dismiss the error dialog.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionEditor(
    sections: List<CatalogSectionModel>,
    categories: List<CategoryModel>,
    countries: List<CountryModel>,
    countryGroups: List<CountryGroupModel> = emptyList(),
    editingSection: CatalogSectionModel?,
    deletingSection: CatalogSectionModel?,
    isAdding: Boolean,
    appError: String?,
    selectedCategoryId: String?,
    selectedCountryId: String?,
    onSelectCategory: (String?) -> Unit,
    onSelectCountry: (String?) -> Unit,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (CatalogSectionModel?) -> Unit,
    onAttemptDelete: (CatalogSectionModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (CatalogSectionModel) -> Unit,
    onClearError: () -> Unit,
) {
    val activeCategoryId = selectedCategoryId
    val activeCountryId = selectedCountryId

    val sortedGroups =
        remember(countryGroups) {
            countryGroups.sortedBy { it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name }
        }
    val sortedCountries =
        remember(countries) {
            countries.sortedBy { it.displayName?.takeIf { d -> d.isNotBlank() } ?: it.name }
        }

    val activeGroup =
        remember(countryGroups, activeCountryId) {
            countryGroups.find {
                it.id == activeCountryId ||
                    (activeCountryId?.startsWith("group:") == true && it.id == activeCountryId.removePrefix("group:"))
            }
        }
    val activeGroupId = activeGroup?.id
    val activeSingleCountryId = if (activeGroup == null) activeCountryId else null

    val filteredSections =
        remember(sections, activeCategoryId, activeCountryId, countryGroups) {
            val filtered =
                sections.filter { section ->
                    val matchesCat = activeCategoryId == null || section.categoryId == activeCategoryId
                    val matchesCountry =
                        when {
                            activeGroupId != null -> {
                                section.appliesToAllCountries ||
                                    section.countryId == null ||
                                    section.countryGroupIds.contains(activeGroupId) ||
                                    (section.countryId != null && activeGroup.memberCountryIds.contains(section.countryId)) ||
                                    section.countryIds.any { cId -> activeGroup.memberCountryIds.contains(cId) }
                            }
                            activeSingleCountryId != null -> {
                                section.appliesToAllCountries ||
                                    section.countryId == null ||
                                    section.countryId == activeSingleCountryId ||
                                    section.countryIds.contains(activeSingleCountryId) ||
                                    section.countryGroupIds.any { gId ->
                                        val group = countryGroups.find { it.id == gId }
                                        group?.memberCountryIds?.contains(activeSingleCountryId) == true
                                    }
                            }
                            else -> true
                        }
                    matchesCat && matchesCountry
                }
            SectionDateUtils.buildHierarchicalSectionList(filtered)
        }

    val columns =
        listOf(
            CrudColumn<CatalogSectionModel>("Name", 2.2f) { section ->
                if (!section.parentSectionId.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "↳ ${section.name}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    Text(
                        text = section.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            CrudColumn<CatalogSectionModel>("Display Name", 1.6f) { Text(it.displayName ?: "-") },
            CrudColumn<CatalogSectionModel>("Scope", 2f) { section ->
                val scopeText =
                    when {
                        section.countryGroupIds.isNotEmpty() -> {
                            val names =
                                section.countryGroupIds.mapNotNull { gId ->
                                    val group = countryGroups.find { it.id == gId }
                                    group?.displayName?.takeIf { it.isNotBlank() } ?: group?.name
                                }
                            if (names.isNotEmpty()) names.joinToString(", ") else "Group (${section.countryGroupIds.size})"
                        }
                        section.countryIds.size > 1 -> "${section.countryIds.size} countries"
                        section.countryId != null -> {
                            val c = countries.find { it.id == section.countryId }
                            c?.displayName?.takeIf { it.isNotBlank() } ?: c?.name ?: "-"
                        }
                        section.countryId == null || section.appliesToAllCountries -> "All Countries"
                        else -> {
                            val cId = section.countryIds.firstOrNull()
                            val c = countries.find { it.id == cId }
                            c?.displayName?.takeIf { it.isNotBlank() } ?: c?.name ?: "-"
                        }
                    }
                Text(scopeText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            CrudColumn<CatalogSectionModel>("Dates", 2.2f) { Text(formatSectionYears(it).ifBlank { "-" }) },
            CrudColumn<CatalogSectionModel>("Type", 1.2f) { Text(it.sectionType) },
        )

    CrudListEditor(
        title = "Sections",
        items = filteredSections,
        columns = columns,
        actionsWeight = 1.2f,
        headerContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                var categoryExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded },
                    modifier = Modifier.width(220.dp),
                ) {
                    val activeCat = categories.find { it.id == activeCategoryId }
                    val catName = activeCat?.displayName?.takeIf { it.isNotBlank() } ?: activeCat?.name ?: "All Categories"
                    OutlinedTextField(
                        value = catName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Categories") },
                            onClick = {
                                onSelectCategory(null)
                                categoryExpanded = false
                            },
                        )
                        categories.forEach { cat ->
                            val displayName = cat.displayName?.takeIf { it.isNotBlank() } ?: cat.name
                            DropdownMenuItem(
                                text = { Text(displayName) },
                                onClick = {
                                    onSelectCategory(cat.id)
                                    categoryExpanded = false
                                },
                            )
                        }
                    }
                }

                var countryExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = countryExpanded,
                    onExpandedChange = { countryExpanded = !countryExpanded },
                    modifier = Modifier.width(220.dp),
                ) {
                    val activeCountry = if (activeGroup == null) countries.find { it.id == activeSingleCountryId } else null
                    val countryName =
                        activeGroup?.displayName?.takeIf { it.isNotBlank() } ?: activeGroup?.name
                            ?: activeCountry?.displayName?.takeIf { it.isNotBlank() } ?: activeCountry?.name
                            ?: "All Countries"
                    OutlinedTextField(
                        value = countryName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Country") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = countryExpanded,
                        onDismissRequest = { countryExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Countries") },
                            onClick = {
                                onSelectCountry(null)
                                countryExpanded = false
                            },
                        )
                        if (sortedGroups.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                text = "Country Groups",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                            sortedGroups.forEach { group ->
                                val displayName = group.displayName?.takeIf { it.isNotBlank() } ?: group.name
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = displayName,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    trailingIcon = {
                                        if (group.memberCountryIds.isNotEmpty()) {
                                            Text(
                                                text = "${group.memberCountryIds.size}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSelectCountry("group:${group.id}")
                                        countryExpanded = false
                                    },
                                )
                            }
                        }
                        if (sortedCountries.isNotEmpty()) {
                            HorizontalDivider()
                            if (sortedGroups.isNotEmpty()) {
                                Text(
                                    text = "Countries",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                            sortedCountries.forEach { c ->
                                val displayName = c.displayName?.takeIf { it.isNotBlank() } ?: c.name
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = displayName,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    onClick = {
                                        onSelectCountry(c.id)
                                        countryExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        selectedItem = editingSection,
        onRowClick = { onSetEditing(it) },
        inspectorWidth = 460.dp,
        inspectorContent =
            if (isAdding || editingSection != null) {
                {
                    val activeCat = categories.find { it.id == (editingSection?.categoryId ?: activeCategoryId) }
                    val activeCatName = activeCat?.displayName?.takeIf { it.isNotBlank() } ?: activeCat?.name
                    CreateEditSectionInspectorPane(
                        initialSection = editingSection,
                        categoryId = activeCategoryId ?: categories.firstOrNull()?.id ?: "",
                        categoryName = activeCatName,
                        countryId = activeSingleCountryId ?: "",
                        countryGroupId = activeGroupId,
                        countries = countries,
                        countryGroups = countryGroups,
                        categories = categories,
                        availableSections = sections,
                        onDismissRequest = {
                            onSetAdding(false)
                            onSetEditing(null)
                        },
                        onSave = { saved ->
                            onSave(saved)
                            onSetAdding(false)
                            onSetEditing(null)
                        },
                        onDelete =
                            if (!isAdding && editingSection != null) {
                                { onAttemptDelete(editingSection) }
                            } else {
                                null
                            },
                    )
                }
            } else {
                null
            },
        dialogContent = {
            if (deletingSection != null) {
                val hasChildren = sections.any { it.parentSectionId == deletingSection.id }
                val deleteWarning =
                    if (hasChildren) {
                        "Are you sure you want to delete '${deletingSection.name}'? All sub-sections nested under it will also be deleted."
                    } else {
                        "Are you sure you want to delete '${deletingSection.name}'?"
                    }
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text("Delete Section") },
                    text = { Text(deleteWarning) },
                    confirmButton = {
                        Button(onClick = onConfirmDelete) { Text("Delete") }
                    },
                    dismissButton = {
                        TextButton(onClick = onCancelDelete) { Text("Cancel") }
                    },
                )
            }

            if (appError != null) {
                AlertDialog(
                    onDismissRequest = onClearError,
                    title = { Text("Error") },
                    text = { Text(appError) },
                    confirmButton = {
                        TextButton(onClick = onClearError) { Text("OK") }
                    },
                )
            }
        },
    )
}
