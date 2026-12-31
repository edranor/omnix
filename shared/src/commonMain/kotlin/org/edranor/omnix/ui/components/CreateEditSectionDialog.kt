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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel

private enum class SectionScopeMode(val label: String) {
    ALL_COUNTRIES("All Countries"),
    COUNTRY_GROUP("Country Group"),
    SPECIFIC_COUNTRIES("Countries"),
    UNASSIGNED("Unassigned"),
}

/**
 * Reusable inspector pane for creating or editing a catalog section.
 *
 * @param initialSection Existing section to edit, or null to create a new section.
 * @param categoryId Default category identifier when creating a new section.
 * @param categoryName Display name of the active category (e.g. "Stamps").
 * @param countryId Default country identifier when creating a new section.
 * @param countryGroupId Default country group identifier when creating a new section.
 * @param countries List of available countries for country selection.
 * @param countryGroups List of available country groups (e.g. British Commonwealth).
 * @param categories List of available categories for display name lookup.
 * @param availableSections List of available sections to choose from when assigning a parent section.
 * @param onDismissRequest Callback invoked when the pane is closed or cancelled.
 * @param onSave Callback invoked with the constructed [CatalogSectionModel] when confirmed.
 * @param onSaveWithNewGroup Optional callback to create a new country group from selected countries and save the section scoped to it.
 * @param onDelete Callback invoked to delete the section.
 * @param modifier Modifier for styling.
 */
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
    onSaveWithNewGroup: ((section: CatalogSectionModel, newGroupName: String, memberCountryIds: List<String>) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val availableCountryGroups = countryGroups
    val availableCountries = countries
    var isCreatingCountryOverride by remember(initialSection) { mutableStateOf(false) }
    var overrideSourceGroupId by remember(initialSection) { mutableStateOf<String?>(null) }
    val isCreateMode = initialSection == null || isCreatingCountryOverride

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

    val initialGroupId =
        if (initialSection != null) {
            initialSection.effectiveCountryGroupId
        } else {
            countryGroupId?.takeIf { it.isNotBlank() }
        }
    val initialCountryIds =
        if (initialSection != null) {
            (initialSection.countryIds + listOfNotNull(initialSection.countryId)).filter { it.isNotBlank() }.toSet()
        } else {
            listOfNotNull(countryId.takeIf { it.isNotBlank() }).toSet()
        }

    var scopeMode by remember(initialSection, countryId, countryGroupId) {
        val initialMode =
            when {
                initialSection?.appliesToAllCountries == true -> SectionScopeMode.ALL_COUNTRIES
                initialGroupId != null -> SectionScopeMode.COUNTRY_GROUP
                initialCountryIds.isNotEmpty() -> SectionScopeMode.SPECIFIC_COUNTRIES
                initialSection != null -> SectionScopeMode.UNASSIGNED
                else -> SectionScopeMode.SPECIFIC_COUNTRIES
            }
        mutableStateOf(initialMode)
    }
    var selectedGroupId by remember(initialSection, countryGroupId) {
        mutableStateOf(initialGroupId)
    }
    var selectedCountryIds by remember(initialSection, countryId) {
        mutableStateOf(initialCountryIds)
    }
    var createGroupForMultipleCountries by remember(initialSection) {
        mutableStateOf(onSaveWithNewGroup != null)
    }
    var newGroupName by remember(initialSection) { mutableStateOf("") }
    var showCountryPicker by remember(initialSection, countryId) {
        mutableStateOf(initialCountryIds.isNotEmpty())
    }
    var countryFilterText by remember(initialSection) { mutableStateOf("") }

    val draftScopeModel =
        CatalogSectionModel(
            id = if (isCreateMode) "" else initialSection.id,
            categoryId = targetCatId,
            countryId = if (scopeMode == SectionScopeMode.SPECIFIC_COUNTRIES && selectedCountryIds.size == 1) selectedCountryIds.first() else null,
            countryGroupId = if (scopeMode == SectionScopeMode.COUNTRY_GROUP) selectedGroupId else null,
            name = name,
            appliesToAllCountries = scopeMode == SectionScopeMode.ALL_COUNTRIES,
        )

    val isMultiCountrySelected = scopeMode == SectionScopeMode.SPECIFIC_COUNTRIES && selectedCountryIds.size > 1
    val hasChildSections =
        remember(availableSections, initialSection, isCreateMode) {
            !isCreateMode && availableSections.any { it.parentSectionId == initialSection.id }
        }
    val candidateParentSections =
        remember(
            availableSections,
            initialSection,
            isCreateMode,
            hasChildSections,
            targetCatId,
            scopeMode,
            selectedGroupId,
            selectedCountryIds,
            availableCountryGroups,
        ) {
            if (hasChildSections) {
                emptyList()
            } else {
                val excludedId = if (isCreateMode) null else initialSection.id
                availableSections
                    .filter { sec ->
                        sec.id != excludedId &&
                            sec.parentSectionId.isNullOrBlank() &&
                            (targetCatId.isBlank() || sec.categoryId.isBlank() || sec.categoryId == targetCatId) &&
                            if (isMultiCountrySelected) {
                                sec.appliesToAllCountries || sec.isUnassigned
                            } else {
                                draftScopeModel.canNestUnderParent(sec, availableCountryGroups)
                            }
                    }.sortedWith(org.edranor.omnix.feature.catalog.domain.SectionDateUtils.SECTION_COMPARATOR)
            }
        }
    var selectedParentSectionId by remember(initialSection) {
        mutableStateOf(initialSection?.parentSectionId)
    }
    var parentDropdownExpanded by remember { mutableStateOf(false) }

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
    val startDateNum = parsedStart?.dateNum
    val endDateNum = parsedEnd?.dateNum
    val isDateRangeValid =
        parsedStart == null || parsedEnd == null ||
            (startDateNum != null && endDateNum != null && startDateNum <= endDateNum) ||
            (parsedStart.year <= parsedEnd.year)

    val parsedEffStart = org.edranor.omnix.feature.catalog.domain.SectionDateUtils.parseStart(effectiveStartDateText)
    val parsedEffEnd = org.edranor.omnix.feature.catalog.domain.SectionDateUtils.parseEnd(effectiveEndDateText)
    val isEffStartDateValid = effectiveStartDateText.isBlank() || parsedEffStart != null
    val isEffEndDateValid = effectiveEndDateText.isBlank() || parsedEffEnd != null
    val effStartDateNum = parsedEffStart?.dateNum
    val effEndDateNum = parsedEffEnd?.dateNum
    val isEffDateRangeValid =
        parsedEffStart == null || parsedEffEnd == null ||
            (effStartDateNum != null && effEndDateNum != null && effStartDateNum <= effEndDateNum) ||
            (parsedEffStart.year <= parsedEffEnd.year)

    val willCreateInlineGroup =
        isMultiCountrySelected &&
            onSaveWithNewGroup != null &&
            (createGroupForMultipleCountries || !isCreateMode)
    val trimmedNewGroupName = newGroupName.trim()
    val isDuplicateGroupName =
        willCreateInlineGroup &&
            trimmedNewGroupName.isNotEmpty() &&
            availableCountryGroups.any { it.name.equals(trimmedNewGroupName, ignoreCase = true) }
    val isScopeValid =
        when (scopeMode) {
            SectionScopeMode.ALL_COUNTRIES -> true
            SectionScopeMode.UNASSIGNED -> true
            SectionScopeMode.COUNTRY_GROUP -> !selectedGroupId.isNullOrBlank()
            SectionScopeMode.SPECIFIC_COUNTRIES ->
                when {
                    selectedCountryIds.isEmpty() -> false
                    selectedCountryIds.size == 1 -> true
                    willCreateInlineGroup -> trimmedNewGroupName.isNotEmpty() && !isDuplicateGroupName
                    else -> isCreateMode
                }
        }

    val saveAction: () -> Unit = {
        val targetCategoryId =
            initialSection?.categoryId?.takeIf { it.isNotBlank() } ?: categoryId
        val validParentId =
            selectedParentSectionId?.takeIf { pId ->
                pId.isNotBlank() && candidateParentSections.any { it.id == pId }
            }
        val baseModel =
            CatalogSectionModel(
                id = if (isCreateMode) "" else initialSection.id,
                categoryId = targetCategoryId,
                countryId = null,
                countryGroupId = null,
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
                parentSectionId = validParentId,
                sortOrder = initialSection?.sortOrder ?: 0L,
                sectionType = sectionType,
                description = description.trim().takeIf { it.isNotBlank() },
                appliesToAllCountries = false,
                countryIds = emptyList(),
                countryGroupIds = emptyList(),
                createdAt = if (isCreateMode) null else initialSection.createdAt,
            )

        when (scopeMode) {
            SectionScopeMode.ALL_COUNTRIES -> {
                onSave(baseModel.copy(appliesToAllCountries = true))
            }
            SectionScopeMode.UNASSIGNED -> {
                onSave(baseModel)
            }
            SectionScopeMode.COUNTRY_GROUP -> {
                val gId = selectedGroupId?.takeIf { it.isNotBlank() }
                onSave(
                    baseModel.copy(
                        countryGroupId = gId,
                        countryGroupIds = listOfNotNull(gId),
                    ),
                )
            }
            SectionScopeMode.SPECIFIC_COUNTRIES -> {
                val sortedCountries = selectedCountryIds.filter { it.isNotBlank() }.sorted()
                when {
                    sortedCountries.isEmpty() -> onSave(baseModel)
                    sortedCountries.size == 1 ->
                        onSave(
                            baseModel.copy(
                                countryId = sortedCountries.first(),
                                countryIds = sortedCountries,
                            ),
                        )
                    willCreateInlineGroup -> {
                        onSaveWithNewGroup.invoke(baseModel, trimmedNewGroupName, sortedCountries)
                    }
                    else -> {
                        onSave(
                            baseModel.copy(
                                countryId = sortedCountries.first(),
                                countryIds = sortedCountries,
                            ),
                        )
                    }
                }
            }
        }
    }

    val isSaveEnabled =
        name.isNotBlank() &&
            isStartDateValid && isEndDateValid && isDateRangeValid &&
            isEffStartDateValid && isEffEndDateValid && isEffDateRangeValid &&
            isScopeValid

    val startCountryOverrideAction: () -> Unit = {
        val sourceGroupId = selectedGroupId?.takeIf { it.isNotBlank() } ?: initialSection?.effectiveCountryGroupId
        val sourceGroupMembers =
            sourceGroupId?.let { gId ->
                availableCountryGroups.find { it.id == gId }?.memberCountryIds?.toSet()
            }
        val preselectedCountry =
            countryId.takeIf { cId ->
                cId.isNotBlank() && (sourceGroupMembers == null || cId in sourceGroupMembers)
            }
        overrideSourceGroupId = sourceGroupId
        isCreatingCountryOverride = true
        scopeMode = SectionScopeMode.SPECIFIC_COUNTRIES
        selectedGroupId = null
        selectedCountryIds = listOfNotNull(preselectedCountry).toSet()
        showCountryPicker = true
        countryFilterText = ""
    }

    val saveButtonText =
        when {
            !isCreateMode -> "Save Changes"
            isCreatingCountryOverride && scopeMode == SectionScopeMode.SPECIFIC_COUNTRIES && !isMultiCountrySelected -> "Create Override"
            isMultiCountrySelected && !willCreateInlineGroup -> "Create ${selectedCountryIds.size} Sections"
            else -> "Create Section"
        }

    Column(modifier = modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Sections",
            title =
                when {
                    isCreatingCountryOverride -> "New Country Override"
                    initialSection == null -> "New Section"
                    else -> initialSection.name
                },
            subtitle =
                if (isCreatingCountryOverride && initialSection != null) {
                    "Overriding: ${initialSection.name} ($effectiveCategoryName)"
                } else {
                    "Category: $effectiveCategoryName"
                },
            onClose = onDismissRequest,
        )

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DesktopFormField(
                    label = "Section Name *",
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "e.g. Queen Elizabeth II",
                    modifier = Modifier.weight(1f),
                )
                DesktopFormField(
                    label = "Code (Optional)",
                    value = code,
                    onValueChange = { code = it },
                    placeholder = "e.g. QE2",
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DesktopFormField(
                    label = "Display Name (Optional)",
                    value = displayName,
                    onValueChange = { displayName = it },
                    placeholder = "e.g. QEII",
                    modifier = Modifier.weight(1f),
                )
                DesktopDropdownField(
                    label = "Section Type",
                    value = sectionType,
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = it },
                    modifier = Modifier.weight(1f),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DesktopFormField(
                    label = "Start Date (Optional)",
                    value = startDateText,
                    onValueChange = { startDateText = it },
                    placeholder = "YYYY or YYYY-MM-DD",
                    isError = !isStartDateValid,
                    errorMessage = if (!isStartDateValid) "Invalid date format" else null,
                    modifier = Modifier.weight(1f),
                )
                DesktopFormField(
                    label = "End Date (Optional)",
                    value = endDateText,
                    onValueChange = { endDateText = it },
                    placeholder = "YYYY or YYYY-MM-DD",
                    isError = !isEndDateValid || !isDateRangeValid,
                    errorMessage =
                        when {
                            !isEndDateValid -> "Invalid date format"
                            !isDateRangeValid -> "Must be >= start date"
                            else -> null
                        },
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DesktopFormField(
                    label = "Effective Start Date (Optional)",
                    value = effectiveStartDateText,
                    onValueChange = { effectiveStartDateText = it },
                    placeholder = "YYYY or YYYY-MM-DD",
                    isError = !isEffStartDateValid,
                    errorMessage = if (!isEffStartDateValid) "Invalid date format" else null,
                    helperText = if (isEffStartDateValid) "Overrides start for stamp filtering" else null,
                    modifier = Modifier.weight(1f),
                )
                DesktopFormField(
                    label = "Effective End Date (Optional)",
                    value = effectiveEndDateText,
                    onValueChange = { effectiveEndDateText = it },
                    placeholder = "YYYY or YYYY-MM-DD",
                    isError = !isEffEndDateValid || !isEffDateRangeValid,
                    errorMessage =
                        when {
                            !isEffEndDateValid -> "Invalid date format"
                            !isEffDateRangeValid -> "Must be >= effective start"
                            else -> null
                        },
                    helperText = if (isEffEndDateValid && isEffDateRangeValid) "Overrides end for stamp filtering" else null,
                    modifier = Modifier.weight(1f),
                )
            }

            if (candidateParentSections.isNotEmpty()) {
                fun formatParentSectionLabel(section: CatalogSectionModel): String {
                    val scopeLabel =
                        when {
                            section.appliesToAllCountries -> "All Countries"
                            section.effectiveCountryGroupId != null -> {
                                val group = availableCountryGroups.find { it.id == section.effectiveCountryGroupId }
                                group?.displayName?.takeIf { it.isNotBlank() } ?: group?.name ?: "Country Group"
                            }
                            !section.countryId.isNullOrBlank() -> {
                                availableCountries.find { it.id == section.countryId }?.effectiveDisplayName ?: "Country"
                            }
                            else -> "Unassigned"
                        }
                    return "${section.name} ($scopeLabel)"
                }

                val selectedParent = candidateParentSections.firstOrNull { it.id == selectedParentSectionId }
                val parentLabel = selectedParent?.let(::formatParentSectionLabel) ?: "None (Top-Level Section)"
                DesktopDropdownField(
                    label = "Parent Section (Optional)",
                    value = parentLabel,
                    expanded = parentDropdownExpanded,
                    onExpandedChange = { parentDropdownExpanded = it },
                    helperText = "Nest this section under a parent era or category",
                    modifier = Modifier.fillMaxWidth(),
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
                            text = {
                                Text(
                                    text = formatParentSectionLabel(parentSec),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            onClick = {
                                selectedParentSectionId = parentSec.id
                                parentDropdownExpanded = false
                            },
                        )
                    }
                }
            }

            DesktopFormField(
                label = "Description (Optional)",
                value = description,
                onValueChange = { description = it },
                placeholder = "e.g. Postage stamps issued during the reign...",
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Text(
                text = "Country Scope",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SectionScopeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = scopeMode == mode,
                        onClick = { scopeMode = mode },
                        label = { Text(mode.label) },
                    )
                }
            }

            when (scopeMode) {
                SectionScopeMode.ALL_COUNTRIES -> {
                    Text(
                        text = "Applies to all countries in $effectiveCategoryName.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!isCreateMode && availableCountries.isNotEmpty()) {
                        OutlinedButton(onClick = startCountryOverrideAction) {
                            Text("Create Country Override")
                        }
                    }
                }
                SectionScopeMode.UNASSIGNED -> {
                    Text(
                        text = "Saved without a country scope. You can assign a country, group, or all countries later.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SectionScopeMode.COUNTRY_GROUP -> {
                    if (availableCountryGroups.isNotEmpty()) {
                        Text(
                            text = "Select a Country Group",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            availableCountryGroups.forEach { group ->
                                val isSelected = selectedGroupId == group.id
                                val count = group.memberCountryIds.size
                                val gName = group.displayName?.takeIf { it.isNotBlank() } ?: group.name
                                val label = if (count > 0) "$gName ($count)" else gName
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedGroupId = if (isSelected) null else group.id
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                        if (!selectedGroupId.isNullOrBlank()) {
                            val selectedGroup = availableCountryGroups.find { it.id == selectedGroupId }
                            val groupLabel = selectedGroup?.displayName?.takeIf { it.isNotBlank() } ?: selectedGroup?.name ?: "selected group"
                            Text(
                                text = "Applies to all countries in $groupLabel. Country-specific sections take precedence when both match.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            if (!isCreateMode && availableCountries.isNotEmpty()) {
                                OutlinedButton(onClick = startCountryOverrideAction) {
                                    Text("Create Country Override")
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "No country groups defined yet. Select multiple countries under Countries to create one inline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                SectionScopeMode.SPECIFIC_COUNTRIES -> {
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
                        if (selectedCountryIds.isEmpty()) {
                            Text(
                                text = "Select at least one country, or switch scope to All Countries or Unassigned.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (showCountryPicker) {
                            DesktopFormField(
                                label = "Filter Countries",
                                value = countryFilterText,
                                onValueChange = { countryFilterText = it },
                                placeholder = "Filter countries...",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            val overrideGroupMemberIds =
                                remember(overrideSourceGroupId, availableCountryGroups) {
                                    overrideSourceGroupId?.let { gId ->
                                        availableCountryGroups.find { it.id == gId }?.memberCountryIds?.toSet()
                                    }.orEmpty()
                                }
                            val displayedCountries =
                                remember(availableCountries, countryFilterText, overrideGroupMemberIds) {
                                    val filtered =
                                        if (countryFilterText.isBlank()) {
                                            availableCountries
                                        } else {
                                            val q = countryFilterText.trim().lowercase()
                                            availableCountries.filter {
                                                it.name.lowercase().contains(q) ||
                                                    (it.displayName?.lowercase()?.contains(q) == true) ||
                                                    (it.code?.lowercase()?.contains(q) == true)
                                            }
                                        }
                                    if (overrideGroupMemberIds.isEmpty()) {
                                        filtered.sortedBy { it.effectiveDisplayName }
                                    } else {
                                        filtered.sortedWith(
                                            compareBy<CountryModel> { if (it.id in overrideGroupMemberIds) 0 else 1 }
                                                .thenBy { it.effectiveDisplayName },
                                        )
                                    }
                                }
                            val countryListModifier =
                                if (displayedCountries.size > 6) {
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 160.dp)
                                        .verticalScroll(rememberScrollState())
                                } else {
                                    Modifier.fillMaxWidth()
                                }
                            Column(
                                modifier = countryListModifier,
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

                        if (isMultiCountrySelected) {
                            if (onSaveWithNewGroup != null) {
                                if (isCreateMode) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable { createGroupForMultipleCountries = true },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(
                                            selected = createGroupForMultipleCountries,
                                            onClick = { createGroupForMultipleCountries = true },
                                        )
                                        Text(
                                            text = "Create a Country Group for these ${selectedCountryIds.size} countries",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable { createGroupForMultipleCountries = false },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(
                                            selected = !createGroupForMultipleCountries,
                                            onClick = { createGroupForMultipleCountries = false },
                                        )
                                        Text(
                                            text = "Create ${selectedCountryIds.size} independent sections (one per country)",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "A single section cannot be scoped to multiple individual countries. Create a Country Group for these ${selectedCountryIds.size} countries:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }

                                if (willCreateInlineGroup) {
                                    DesktopFormField(
                                        label = "New Country Group Name *",
                                        value = newGroupName,
                                        onValueChange = { newGroupName = it },
                                        placeholder = "e.g. Australasia",
                                        isError = isDuplicateGroupName,
                                        errorMessage =
                                            if (isDuplicateGroupName) {
                                                "A country group with this name already exists"
                                            } else {
                                                null
                                            },
                                        helperText =
                                            if (!isDuplicateGroupName) {
                                                "Creates a reusable group with ${selectedCountryIds.size} countries and scopes this section to it"
                                            } else {
                                                null
                                            },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            } else if (isCreateMode) {
                                Text(
                                    text = "Creating this section will generate ${selectedCountryIds.size} independent country sections.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        DesktopInspectorFooter(
            onCancel = onDismissRequest,
            onSave = saveAction,
            onDelete = if (isCreateMode) null else onDelete,
            saveEnabled = isSaveEnabled,
            saveText = saveButtonText,
        )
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
 * @param onSaveWithNewGroup Optional callback to create a new country group and save a section scoped to it.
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
    onSaveWithNewGroup: ((section: CatalogSectionModel, newGroupName: String, memberCountryIds: List<String>) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest) {
        OmnixDialogSurface(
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
                onSaveWithNewGroup = onSaveWithNewGroup,
                onDelete = onDelete,
            )
        }
    }
}
