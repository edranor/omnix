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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.SectionDateUtils
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.dialogKeyboardShortcuts

/**
 * Dialog allowing users to assign one or multiple catalog reference items to a catalog section,
 * or clear their section assignment.
 *
 * @param itemCount Number of reference items being assigned.
 * @param availableSections Candidate catalog sections for assignment.
 * @param countries Available countries used to disambiguate section scope labels.
 * @param countryGroups Available country groups used to disambiguate section scope labels.
 * @param initialSectionId Optional section ID to pre-select (or null for unassigned).
 * @param onDismiss Callback invoked when the user cancels or dismisses the dialog.
 * @param onConfirm Callback invoked when the user confirms, passing the chosen section ID (or null) and display label.
 */
@Composable
fun AssignToSectionDialog(
    itemCount: Int,
    availableSections: List<CatalogSectionModel>,
    countries: List<CountryModel> = emptyList(),
    countryGroups: List<CountryGroupModel> = emptyList(),
    initialSectionId: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (sectionId: String?, sectionLabel: String) -> Unit,
) {
    val orderedSections =
        remember(availableSections) {
            SectionDateUtils.buildHierarchicalSectionList(availableSections)
        }
    var selectedSectionId by remember(initialSectionId) {
        mutableStateOf(
            initialSectionId?.takeIf { id -> orderedSections.any { it.id == id } },
        )
    }
    var dropdownExpanded by remember { mutableStateOf(false) }

    fun formatSectionLabel(section: CatalogSectionModel): String {
        val prefix = if (!section.parentSectionId.isNullOrBlank()) "↳ " else ""
        val scopeLabel =
            when {
                section.appliesToAllCountries -> "All Countries"
                section.effectiveCountryGroupId != null -> {
                    val group = countryGroups.find { it.id == section.effectiveCountryGroupId }
                    group?.displayName?.takeIf { it.isNotBlank() } ?: group?.name ?: "Country Group"
                }
                !section.countryId.isNullOrBlank() -> {
                    countries.find { it.id == section.countryId }?.effectiveDisplayName ?: "Country"
                }
                else -> "Unassigned"
            }
        return "$prefix${section.name} ($scopeLabel)"
    }

    val titleText = if (itemCount > 1) "Assign $itemCount Items to Section" else "Assign Item to Section"
    val selectedSection = orderedSections.find { it.id == selectedSectionId }
    val selectedDisplayText = selectedSection?.let(::formatSectionLabel) ?: "None (No Section)"

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        Surface(
            modifier =
                Modifier
                    .width(520.dp)
                    .heightIn(max = 520.dp)
                    .padding(16.dp)
                    .dialogKeyboardShortcuts(onDismiss = onDismiss),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Move catalog item(s) to a specific section or clear their current section",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (orderedSections.isEmpty()) {
                        Text(
                            text = "No sections available in this category yet. Create a section under Organize → Sections first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        DesktopDropdownField(
                            label = "Catalog Section",
                            value = selectedDisplayText,
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = it },
                            helperText = "Selecting a section overrides automatic date-range matching for these items",
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "None (No Section)",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                onClick = {
                                    selectedSectionId = null
                                    dropdownExpanded = false
                                },
                            )
                            orderedSections.forEach { section ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = formatSectionLabel(section),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    onClick = {
                                        selectedSectionId = section.id
                                        dropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val label = selectedSection?.name ?: "None"
                            onConfirm(selectedSectionId, label)
                        },
                        enabled = orderedSections.isNotEmpty() || initialSectionId != null,
                    ) {
                        Text("Assign")
                    }
                }
            }
        }
    }
}
