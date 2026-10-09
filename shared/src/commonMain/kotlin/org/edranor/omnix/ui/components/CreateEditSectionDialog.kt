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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
 * Reusable inspector pane for creating or editing a catalog section.
 *
 * @param initialSection Existing section to edit, or null to create a new section.
 * @param categoryId Default category identifier when creating a new section.
 * @param categoryName Display name of the active category (e.g. "Stamps").
 * @param countryId Default country identifier when creating a new section.
 * @param countryGroupId Default country group identifier when creating a new section.
 * @param countries List of available countries for multi-country selection.
 * @param countryGroups List of available country groups (e.g. British Commonwealth).
 * @param categories List of available categories for display name lookup.
 * @param availableSections List of available sections to choose from when assigning a parent section.
 * @param onDismissRequest Callback invoked when the pane is closed or cancelled.
 * @param onSave Callback invoked with the constructed [CatalogSectionModel] when confirmed.
 * @param onDelete Callback invoked to delete the section.
 * @param modifier Modifier for styling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditSectionInspectorPane(
    initialSection: CatalogSectionModel? = null,
    categoryId: String = "",
    categoryName: String? = null,
    countryId: String = "",
    countryGroupId: String? = null,
    countries: List<CountryModel> = emptyList(),
    countryGroups: List<CountryGroupModel> = emptyList(),
    categories: List<CategoryModel> = emptyList(),
    availableSections: List<CatalogSectionModel> = emptyList(),
    onDismissRequest: () -> Unit,
    onSave: (CatalogSectionModel) -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val availableCountryGroups = countryGroups
    val availableCountries = countries

    val targetCatId = initialSection?.categoryId?.takeIf { it.isNotBlank() } ?: categoryId
    val candidateParentSections =
        remember(availableSections, initialSection, targetCatId) {
            availableSections
                .filter { sec ->
                    sec.id != initialSection?.id &&
                        sec.parentSectionId.isNullOrBlank() &&
                        (targetCatId.isBlank() || sec.categoryId.isBlank() || sec.categoryId == targetCatId)
                }.sortedWith(org.edranor.omnix.feature.catalog.domain.SectionDateUtils.SECTION_COMPARATOR)
        }
    var selectedParentSectionId by remember(initialSection) {
        mutableStateOf(initialSection?.parentSectionId)
    }
    var parentDropdownExpanded by remember { mutableStateOf(false) }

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
    var startDateText by remember(initialSection) {
        mutableStateOf(
            initialSection?.startDate?.takeIf { it.isNotBlank() }
                ?: initialSection?.startYear?.toString()
                ?: "",
        )
    }
    var endDateText by remember(initialSection) {
        mutableStateOf(
            initialSection?.endDate?.takeIf { it.isNotBlank() }
                ?: initialSection?.endYear?.toString()
                ?: "",
        )
    }
    var effectiveStartDateText by remember(initialSection) {
        mutableStateOf(
            initialSection?.effectiveStartDate?.takeIf { it.isNotBlank() }
                ?: "",
        )
    }
    var effectiveEndDateText by remember(initialSection) {
        mutableStateOf(
            initialSection?.effectiveEndDate?.takeIf { it.isNotBlank() }
                ?: "",
        )
    }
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

    val parsedStart = org.edranor.omnix.feature.catalog.domain.SectionDateUtils.parseStart(startDateText)
    val parsedEnd = org.edranor.omnix.feature.catalog.domain.SectionDateUtils.parseEnd(endDateText)
    val isStartDateValid = startDateText.isBlank() || parsedStart != null
    val isEndDateValid = endDateText.isBlank() || parsedEnd != null
    val isDateRangeValid =
        parsedStart == null || parsedEnd == null ||
            (parsedStart.dateNum != null && parsedEnd.dateNum != null && parsedStart.dateNum <= parsedEnd.dateNum) ||
            (parsedStart.year <= parsedEnd.year)

    val parsedEffStart = org.edranor.omnix.feature.catalog.domain.SectionDateUtils.parseStart(effectiveStartDateText)
    val parsedEffEnd = org.edranor.omnix.feature.catalog.domain.SectionDateUtils.parseEnd(effectiveEndDateText)
    val isEffStartDateValid = effectiveStartDateText.isBlank() || parsedEffStart != null
    val isEffEndDateValid = effectiveEndDateText.isBlank() || parsedEffEnd != null
    val isEffDateRangeValid =
        parsedEffStart == null || parsedEffEnd == null ||
            (parsedEffStart.dateNum != null && parsedEffEnd.dateNum != null && parsedEffStart.dateNum <= parsedEffEnd.dateNum) ||
            (parsedEffStart.year <= parsedEffEnd.year)

    val saveAction = {
        val targetCategoryId =
            initialSection?.categoryId?.takeIf { it.isNotBlank() } ?: categoryId
        val groupMemberIds =
            selectedGroupIds.flatMap { gId ->
                countryGroups.find { it.id == gId }?.memberCountryIds.orEmpty()
            }
        val allTargetCountryIds =
            if (appliesToAllCountries) {
                emptyList()
            } else {
                (selectedCountryIds + groupMemberIds).filter { it.isNotBlank() }.distinct()
            }
        val targetCountryId =
            if (appliesToAllCountries) {
                null
            } else {
                allTargetCountryIds.firstOrNull() ?: initialSection?.countryId?.takeIf { it.isNotBlank() } ?: countryId.takeIf { it.isNotBlank() }
            }
        val model =
            CatalogSectionModel(
                id = initialSection?.id ?: "",
                categoryId = targetCategoryId,
                countryId = targetCountryId,
                name = name.trim(),
                displayName = displayName.trim().takeIf { it.isNotBlank() },
                code = code.trim().takeIf { it.isNotBlank() },
                startYear = parsedStart?.year ?: startDateText.trim().toLongOrNull(),
                endYear = parsedEnd?.year ?: endDateText.trim().toLongOrNull(),
                startDate = parsedStart?.rawDate ?: startDateText.trim().takeIf { it.isNotBlank() },
                endDate = parsedEnd?.rawDate ?: endDateText.trim().takeIf { it.isNotBlank() },
                startDateNum = parsedStart?.dateNum,
                endDateNum = parsedEnd?.dateNum,
                effectiveStartDate = parsedEffStart?.rawDate ?: effectiveStartDateText.trim().takeIf { it.isNotBlank() },
                effectiveEndDate = parsedEffEnd?.rawDate ?: effectiveEndDateText.trim().takeIf { it.isNotBlank() },
                effectiveStartDateNum = parsedEffStart?.dateNum,
                effectiveEndDateNum = parsedEffEnd?.dateNum,
                parentSectionId = selectedParentSectionId?.takeIf { it.isNotBlank() },
                sortOrder = initialSection?.sortOrder ?: 0L,
                sectionType = sectionType,
                description = description.trim().takeIf { it.isNotBlank() },
                appliesToAllCountries = appliesToAllCountries,
                countryIds = allTargetCountryIds.sorted(),
                countryGroupIds = selectedGroupIds.toList().sorted(),
                createdAt = initialSection?.createdAt,
            )
        onSave(model)
    }

    val isSaveEnabled =
        name.isNotBlank() &&
            isStartDateValid && isEndDateValid && isDateRangeValid &&
            isEffStartDateValid && isEffEndDateValid && isEffDateRangeValid

    Column(modifier = modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Sections",
            title = if (initialSection == null) "New Section" else initialSection.name,
            subtitle = "Category: $effectiveCategoryName",
            onClose = onDismissRequest,
            onCancel = onDismissRequest,
            onSave = saveAction,
            onDelete = onDelete,
            saveText = if (initialSection == null) "Create Section" else "Save Changes",
            saveEnabled = isSaveEnabled,
        )

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(org.edranor.omnix.theme.Dimens.paddingMedium),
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
                    value = startDateText,
                    onValueChange = { startDateText = it },
                    label = { Text("Start Year") },
                    placeholder = { Text("YYYY or YYYY-MM-DD") },
                    isError = !isStartDateValid,
                    supportingText =
                        if (!isStartDateValid) {
                            { Text("Invalid date format") }
                        } else {
                            null
                        },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = endDateText,
                    onValueChange = { endDateText = it },
                    label = { Text("End Year") },
                    placeholder = { Text("YYYY or YYYY-MM-DD") },
                    isError = !isEndDateValid || !isDateRangeValid,
                    supportingText =
                        when {
                            !isEndDateValid -> {
                                { Text("Invalid date format") }
                            }
                            !isDateRangeValid -> {
                                { Text("Must be >= start year") }
                            }
                            else -> null
                        },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = effectiveStartDateText,
                    onValueChange = { effectiveStartDateText = it },
                    label = { Text("Effective Start Date (Optional)") },
                    placeholder = { Text("YYYY or YYYY-MM-DD") },
                    isError = !isEffStartDateValid,
                    supportingText =
                        if (!isEffStartDateValid) {
                            { Text("Invalid date format") }
                        } else {
                            { Text("Overrides start for stamp filtering") }
                        },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = effectiveEndDateText,
                    onValueChange = { effectiveEndDateText = it },
                    label = { Text("Effective End Date (Optional)") },
                    placeholder = { Text("YYYY or YYYY-MM-DD") },
                    isError = !isEffEndDateValid || !isEffDateRangeValid,
                    supportingText =
                        when {
                            !isEffEndDateValid -> {
                                { Text("Invalid date format") }
                            }
                            !isEffDateRangeValid -> {
                                { Text("Must be >= effective start") }
                            }
                            else -> {
                                { Text("Overrides end for stamp filtering") }
                            }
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

            if (candidateParentSections.isNotEmpty()) {
                val selectedParent = candidateParentSections.firstOrNull { it.id == selectedParentSectionId }
                val parentLabel = selectedParent?.name ?: "None (Top-Level Section)"
                ExposedDropdownMenuBox(
                    expanded = parentDropdownExpanded,
                    onExpandedChange = { parentDropdownExpanded = !parentDropdownExpanded },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = parentLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Parent Section (Optional)") },
                        supportingText = { Text("Nest this section under a parent era or category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = parentDropdownExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier =
                            Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = parentDropdownExpanded,
                        onDismissRequest = { parentDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Top-Level Section)") },
                            onClick = {
                                selectedParentSectionId = null
                                parentDropdownExpanded = false
                            },
                        )
                        candidateParentSections.forEach { parentSec ->
                            DropdownMenuItem(
                                text = { Text(parentSec.name) },
                                onClick = {
                                    selectedParentSectionId = parentSec.id
                                    parentDropdownExpanded = false
                                },
                            )
                        }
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
                    if (selectedGroupIds.isNotEmpty()) {
                        val totalGroupCountries =
                            selectedGroupIds.flatMap { gId ->
                                countryGroups.find { it.id == gId }?.memberCountryIds.orEmpty()
                            }.distinct().size
                        Text(
                            text = "Creating this section will generate independent section entries for $totalGroupCountries countries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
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
                                    availableCountries.sortedBy { it.effectiveDisplayName }
                                } else {
                                    val q = countryFilterText.trim().lowercase()
                                    availableCountries.filter {
                                        it.name.lowercase().contains(q) ||
                                            (it.displayName?.lowercase()?.contains(q) == true) ||
                                            (it.code?.lowercase()?.contains(q) == true)
                                    }.sortedBy { it.effectiveDisplayName }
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
                                    val cLabel = country.effectiveDisplayName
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
    }
}

/**
 * Modal dialog wrapper around [CreateEditSectionInspectorPane] for external screens like SetsScreen.
 *
 * @param initialSection Existing section to edit, or null.
 * @param categoryId Default category ID.
 * @param categoryName Display name of category.
 * @param countryId Default country ID.
 * @param countryGroupId Default country group ID.
 * @param countries List of available countries.
 * @param countryGroups List of available country groups.
 * @param categories List of available categories.
 * @param availableSections List of available sections.
 * @param onDismissRequest Dismiss callback.
 * @param onSave Save callback.
 * @param onDelete Delete callback.
 */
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
    availableSections: List<CatalogSectionModel> = emptyList(),
    onDismissRequest: () -> Unit,
    onSave: (CatalogSectionModel) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest) {
        androidx.compose.material3.Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.width(480.dp).heightIn(max = 680.dp),
        ) {
            CreateEditSectionInspectorPane(
                initialSection = initialSection,
                categoryId = categoryId,
                categoryName = categoryName,
                countryId = countryId,
                countryGroupId = countryGroupId,
                countries = countries,
                countryGroups = countryGroups,
                categories = categories,
                availableSections = availableSections,
                onDismissRequest = onDismissRequest,
                onSave = onSave,
                onDelete = onDelete,
            )
        }
    }
}
