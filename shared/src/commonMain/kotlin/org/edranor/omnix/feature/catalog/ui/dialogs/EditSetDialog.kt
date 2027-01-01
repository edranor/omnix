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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Dialog for creating or editing a collectible set definition.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditSetDialog(
    set: CollectibleSetModel,
    categories: List<CategoryModel>,
    countries: List<CountryModel>,
    countryGroups: List<CountryGroupModel> = emptyList(),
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
    var setType by remember { mutableStateOf(CollectibleSetModel.normalizeSetType(set.setType)) }
    var description by remember { mutableStateOf(set.description ?: "") }
    var startYearText by remember { mutableStateOf(set.startYear?.toString() ?: "") }
    var endYearText by remember { mutableStateOf(set.endYear?.toString() ?: "") }
    var expectedCountText by remember { mutableStateOf(set.expectedItemsCount?.toString() ?: "") }
    var completeSetPremiumText by remember {
        val pct = set.completeSetPremiumPercent
        mutableStateOf(
            when {
                pct == null -> ""
                pct % 1.0 == 0.0 -> pct.toLong().toString()
                else -> pct.toString()
            },
        )
    }

    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var countryDropdownExpanded by remember { mutableStateOf(false) }
    var sectionDropdownExpanded by remember { mutableStateOf(false) }
    var parentSetDropdownExpanded by remember { mutableStateOf(false) }
    var setTypeDropdownExpanded by remember { mutableStateOf(false) }

    val candidateParentSets =
        remember(allSets, set, selectedCategoryId) {
            allSets.filter { s ->
                s.isRoot && s.id != set.id && (selectedCategoryId.isBlank() || s.categoryId == selectedCategoryId)
            }
        }

    val availableSectionsForSet =
        remember(allSections, selectedCountryId, selectedCategoryId, countryGroups) {
            allSections.filter { sec ->
                val matchesCountry =
                    selectedCountryId.isBlank() ||
                        sec.appliesToCountry(selectedCountryId, countryGroups)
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
            completeSetPremiumPercent = completeSetPremiumText.trim().toDoubleOrNull()?.takeIf { it >= 0.0 },
        )
    }

    val isNew = set.id.isBlank()
    val isSaveEnabled = name.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            modifier =
                Modifier
                    .widthIn(min = 640.dp, max = 800.dp)
                    .fillMaxWidth(0.70f)
                    .heightIn(max = 760.dp)
                    .padding(16.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
            ) {
                // Pinned Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isNew) "Create Set" else "Edit Set",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Scrollable Body (2-column layout with Desktop form controls)
                Column(
                    modifier =
                        Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Row 1: Set Name + Code / Catalog Ref
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DesktopFormField(
                            label = "Set Name *",
                            value = name,
                            onValueChange = { name = it },
                            placeholder = "e.g. Birds of North America",
                            modifier = Modifier.weight(2f),
                        )
                        DesktopFormField(
                            label = "Code / Catalog Ref",
                            value = code,
                            onValueChange = { code = it },
                            placeholder = "e.g. BNA-1982",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Row 2: Category + Country
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Category selector
                        val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
                        DesktopDropdownField(
                            label = "Category",
                            value = selectedCategory?.name ?: "Select Category",
                            expanded = categoryDropdownExpanded,
                            onExpandedChange = { categoryDropdownExpanded = it },
                            modifier = Modifier.weight(1f),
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

                        // Country selector
                        val selectedCountry = countries.firstOrNull { it.id == selectedCountryId }
                        DesktopDropdownField(
                            label = "Country",
                            value = selectedCountry?.effectiveDisplayName ?: "None / Unassigned",
                            expanded = countryDropdownExpanded,
                            onExpandedChange = { countryDropdownExpanded = it },
                            modifier = Modifier.weight(1f),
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

                    // Row 3: Catalog Section (full width)
                    val orderedSectionsForSet =
                        remember(availableSectionsForSet) {
                            org.edranor.omnix.feature.catalog.domain.SectionDateUtils.buildHierarchicalSectionList(
                                availableSectionsForSet,
                            )
                        }

                    fun formatSetSectionLabel(sec: CatalogSectionModel): String {
                        val prefix = if (!sec.parentSectionId.isNullOrBlank()) "↳ " else ""
                        val scopeLabel =
                            when {
                                sec.appliesToAllCountries -> "All Countries"
                                sec.effectiveCountryGroupId != null -> {
                                    val g = countryGroups.find { it.id == sec.effectiveCountryGroupId }
                                    g?.displayName?.takeIf { it.isNotBlank() } ?: g?.name ?: "Country Group"
                                }
                                !sec.countryId.isNullOrBlank() -> {
                                    countries.find { it.id == sec.countryId }?.effectiveDisplayName ?: "Country"
                                }
                                else -> "Unassigned"
                            }
                        val range =
                            when {
                                sec.startYear != null && sec.endYear != null -> "${sec.startYear}–${sec.endYear}"
                                sec.startYear != null -> "From ${sec.startYear}"
                                else -> null
                            }
                        val details = listOfNotNull(scopeLabel, range).joinToString(", ")
                        return "$prefix${sec.name} ($details)"
                    }

                    val selectedSection = orderedSectionsForSet.firstOrNull { it.id == selectedSectionId }
                    val sectionDisplayTitle =
                        when {
                            selectedCountryId.isBlank() -> "Select Country first"
                            selectedSectionId == null -> "Auto-resolve by year"
                            selectedSection != null -> formatSetSectionLabel(selectedSection)
                            else -> "Auto-resolve by year"
                        }
                    DesktopDropdownField(
                        label = "Catalog Section",
                        value = sectionDisplayTitle,
                        expanded = sectionDropdownExpanded,
                        onExpandedChange = {
                            if (selectedCountryId.isNotBlank()) sectionDropdownExpanded = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Auto-resolve by year",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            onClick = {
                                selectedSectionId = null
                                sectionDropdownExpanded = false
                            },
                        )
                        orderedSectionsForSet.forEach { sec ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = formatSetSectionLabel(sec),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                onClick = {
                                    selectedSectionId = sec.id
                                    sectionDropdownExpanded = false
                                },
                            )
                        }
                    }

                    // Row 4: Parent Set (full width)
                    val selectedParentSet =
                        candidateParentSets.firstOrNull { it.id == selectedParentSetId }
                            ?: allSets.firstOrNull { it.id == selectedParentSetId }
                    val parentSetDisplayTitle = selectedParentSet?.name ?: "None (Top-Level Set)"

                    DesktopDropdownField(
                        label = "Parent Set (Optional)",
                        value = parentSetDisplayTitle,
                        expanded = parentSetDropdownExpanded,
                        onExpandedChange = { parentSetDropdownExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "None (Top-Level Set)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            onClick = {
                                selectedParentSetId = null
                                parentSetDropdownExpanded = false
                            },
                        )
                        candidateParentSets.forEach { parentCandidate ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = parentCandidate.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                onClick = {
                                    selectedParentSetId = parentCandidate.id
                                    val parentCountryId = parentCandidate.countryId
                                    if (selectedCountryId.isBlank() && !parentCountryId.isNullOrBlank()) {
                                        selectedCountryId = parentCountryId
                                    }
                                    if (selectedSectionId == null && !parentCandidate.sectionId.isNullOrBlank()) {
                                        selectedSectionId = parentCandidate.sectionId
                                    }
                                    parentSetDropdownExpanded = false
                                },
                            )
                        }
                    }

                    // Row 4: Set Type + Expected Items Count
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DesktopDropdownField(
                            label = "Set Type",
                            value = CollectibleSetModel.formatSetTypeLabel(setType),
                            expanded = setTypeDropdownExpanded,
                            onExpandedChange = { setTypeDropdownExpanded = it },
                            modifier = Modifier.weight(1f),
                        ) {
                            CollectibleSetModel.VALID_SET_TYPES.forEach { typeOption ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = CollectibleSetModel.formatSetTypeLabel(typeOption),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    onClick = {
                                        setType = typeOption
                                        setTypeDropdownExpanded = false
                                    },
                                )
                            }
                        }
                        DesktopFormField(
                            label = "Expected Items Count",
                            value = expectedCountText,
                            onValueChange = { expectedCountText = it },
                            placeholder = "e.g. 12",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Row 5: Start Year + End Year
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DesktopFormField(
                            label = "Start Year",
                            value = startYearText,
                            onValueChange = { startYearText = it },
                            placeholder = "YYYY",
                            modifier = Modifier.weight(1f),
                        )
                        DesktopFormField(
                            label = "End Year",
                            value = endYearText,
                            onValueChange = { endYearText = it },
                            placeholder = "YYYY",
                            modifier = Modifier.weight(1f),
                        )
                        DesktopFormField(
                            label = "Complete Set Bonus (%)",
                            value = completeSetPremiumText,
                            onValueChange = { completeSetPremiumText = it },
                            placeholder = "e.g. 15",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Row 6: Description (full width matching DesktopFormField)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Description",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp, max = 96.dp),
                        ) {
                            BasicTextField(
                                value = description,
                                onValueChange = { description = it },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
                                decorationBox = { innerTextField ->
                                    if (description.isEmpty()) {
                                        Text(
                                            text = "Optional description or background notes...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        )
                                    }
                                    innerTextField()
                                },
                            )
                        }
                    }
                }

                // Pinned Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { onSave(buildUpdatedSet(), true) },
                        enabled = isSaveEnabled,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.List,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isNew) "Save & Add Members" else "Save & Open Members",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        ) {
                            Text("Cancel", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = { onSave(buildUpdatedSet(), false) },
                            enabled = isSaveEnabled,
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        ) {
                            Text("Save", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
