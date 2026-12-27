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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.getFormattedTimestamp
import org.edranor.omnix.exporter.ExportRedactionOptions
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.OmnixDialogSurface
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Defines the supported data export formats.
 */
enum class ExportFormat { CSV, JSON }

/**
 * Defines the scope of items to include in a data export.
 */
enum class ExportScope {
    CURRENT_VIEW,
    ALL_ITEMS,
}

/**
 * A dialog allowing users to configure and trigger a data export.
 *
 * @param viewModel The catalog view model to provide items and execute the export.
 * @param datasetsViewModel Optional view model for accessing saved filter definitions during JSON export.
 * @param onDismiss Callback invoked to close the dialog.
 * @param onExportRequested Callback invoked when the export is ready, providing the file content and name.
 */
@Suppress("FunctionName")
@Composable
fun ExportDialog(
    viewModel: CatalogViewModel,
    datasetsViewModel: org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel? = null,
    onDismiss: () -> Unit,
    onExportRequested: (String, String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val categories = state.categories
    val activeCategoryId = state.activeCategoryId

    var selectedScope by remember { mutableStateOf(ExportScope.CURRENT_VIEW) }
    var selectedFormat by remember { mutableStateOf(ExportFormat.CSV) }
    var includeImages by remember { mutableStateOf(true) }
    var includeSavedFilters by remember { mutableStateOf(true) }
    var includeRelevantSets by remember { mutableStateOf(true) }
    var includeSectionDefinitions by remember { mutableStateOf(true) }
    var includeCatalogRefs by remember { mutableStateOf(true) }
    var includeSourceRefs by remember { mutableStateOf(true) }
    var includeDescriptions by remember { mutableStateOf(true) }
    var includeCatalogValuations by remember { mutableStateOf(true) }
    var categoryTotalCount by remember { mutableStateOf<Long?>(null) }

    val redactionOptions =
        ExportRedactionOptions(
            includeCatalogRefs = includeCatalogRefs,
            includeSourceRefs = includeSourceRefs,
            includeDescriptions = includeDescriptions,
            includeCatalogValuations = includeCatalogValuations,
        )
    val isPublicSharePresetActive =
        if (selectedFormat == ExportFormat.JSON) {
            !includeImages &&
                !includeCatalogRefs &&
                !includeSourceRefs &&
                !includeDescriptions &&
                !includeCatalogValuations
        } else {
            !includeCatalogRefs &&
                !includeSourceRefs &&
                !includeDescriptions
        }

    LaunchedEffect(activeCategoryId) {
        categoryTotalCount = viewModel.getCategoryTotalCount()
    }

    val category = categories.find { it.id == activeCategoryId }
    val catName = category?.name ?: "export"
    val currentViewCount = state.totalItems

    val country = state.countries.find { it.id == state.selectedCountryId }
    val section = state.catalogSections.find { it.id == state.selectedSectionId }
    val hasQuery = state.searchQuery.isNotBlank()

    val scopeParts =
        remember(country, section, state.searchQuery) {
            val parts = mutableListOf<String>()
            if (country != null) parts.add(country.name)
            if (section != null) parts.add(section.name)
            if (hasQuery) parts.add("\"${state.searchQuery}\"")
            parts
        }
    val currentViewSubtitle =
        if (scopeParts.isNotEmpty()) {
            scopeParts.joinToString(" • ")
        } else {
            "All in $catName"
        }

    var isExporting by remember { mutableStateOf(false) }
    var exportProgressCurrent by remember { mutableStateOf(0) }
    var exportProgressTotal by remember { mutableStateOf(0) }
    var exportProgressMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = {
            if (!isExporting) onDismiss()
        },
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        OmnixDialogSurface(
            modifier =
                Modifier
                    .width(620.dp)
                    .padding(16.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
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
                            text = "Export Data",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Category: $catName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TooltipIconButton(
                        text = "Close",
                        onClick = { if (!isExporting) onDismiss() },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Content Body
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Export Scope Section
                    Text(
                        text = "Export Scope",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Current View Card
                        val isCurrentView = selectedScope == ExportScope.CURRENT_VIEW
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color =
                                if (isCurrentView) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                            border =
                                BorderStroke(
                                    1.dp,
                                    if (isCurrentView) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    },
                                ),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = isCurrentView,
                                        onClick = { selectedScope = ExportScope.CURRENT_VIEW },
                                        role = Role.RadioButton,
                                        enabled = !isExporting,
                                    ),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = isCurrentView,
                                    onClick = null,
                                    enabled = !isExporting,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Current View ($currentViewCount items)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = currentViewSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        // All Items Card
                        val isAllItems = selectedScope == ExportScope.ALL_ITEMS
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color =
                                if (isAllItems) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                            border =
                                BorderStroke(
                                    1.dp,
                                    if (isAllItems) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    },
                                ),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = isAllItems,
                                        onClick = { selectedScope = ExportScope.ALL_ITEMS },
                                        role = Role.RadioButton,
                                        enabled = !isExporting,
                                    ),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = isAllItems,
                                    onClick = null,
                                    enabled = !isExporting,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    val totalText =
                                        if (categoryTotalCount != null) {
                                            "All Items in $catName ($categoryTotalCount items)"
                                        } else {
                                            "All Items in $catName"
                                        }
                                    Text(
                                        text = totalText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "Exports all records across all countries and sections in $catName",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    // Format Section
                    Text(
                        text = "Format",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        listOf(
                            ExportFormat.CSV to "CSV",
                            ExportFormat.JSON to "JSON",
                        ).forEach { (format, label) ->
                            val isSelected = selectedFormat == format
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color =
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                border =
                                    BorderStroke(
                                        1.dp,
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        },
                                    ),
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .selectable(
                                            selected = isSelected,
                                            onClick = { selectedFormat = format },
                                            role = Role.RadioButton,
                                            enabled = !isExporting,
                                        ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = null,
                                        enabled = !isExporting,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = if (format == ExportFormat.CSV) "Tabular spreadsheet" else "Structured archive",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // JSON Options Section
                    if (selectedFormat == ExportFormat.JSON) {
                        Text(
                            text = "JSON Archive Options",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .toggleable(
                                                value = includeImages,
                                                enabled = !isExporting,
                                                role = Role.Checkbox,
                                                onValueChange = { includeImages = it },
                                            ),
                                ) {
                                    Checkbox(
                                        checked = includeImages,
                                        onCheckedChange = null,
                                        enabled = !isExporting,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Include Images",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = "Embeds specimen photos as Base64. Ensure you have the right to distribute copyrighted images.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .toggleable(
                                                value = includeSavedFilters,
                                                enabled = !isExporting,
                                                role = Role.Checkbox,
                                                onValueChange = { includeSavedFilters = it },
                                            ),
                                ) {
                                    Checkbox(
                                        checked = includeSavedFilters,
                                        onCheckedChange = null,
                                        enabled = !isExporting,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Include Saved Filters",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = "Bundles saved search definitions for this category in the export.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .toggleable(
                                                value = includeRelevantSets,
                                                enabled = !isExporting,
                                                role = Role.Checkbox,
                                                onValueChange = { includeRelevantSets = it },
                                            ),
                                ) {
                                    Checkbox(
                                        checked = includeRelevantSets,
                                        onCheckedChange = null,
                                        enabled = !isExporting,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Include Relevant Sets",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        val setNote =
                                            if (selectedScope == ExportScope.CURRENT_VIEW) {
                                                "Only sets containing items from the current view will be included."
                                            } else {
                                                "All sets containing items in this category will be included with member links."
                                            }
                                        Text(
                                            text = setNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .toggleable(
                                                value = includeSectionDefinitions,
                                                enabled = !isExporting,
                                                role = Role.Checkbox,
                                                onValueChange = { includeSectionDefinitions = it },
                                            ),
                                ) {
                                    Checkbox(
                                        checked = includeSectionDefinitions,
                                        onCheckedChange = null,
                                        enabled = !isExporting,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Include Section Definitions",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = "Bundles taxonomy section definitions referenced by exported items.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Copyright & Third-Party Data Section (applies to both CSV and JSON)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Copyright & Third-Party Data",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        OutlinedButton(
                            onClick = {
                                val nextValue = isPublicSharePresetActive
                                includeImages = nextValue
                                includeCatalogRefs = nextValue
                                includeSourceRefs = nextValue
                                includeDescriptions = nextValue
                                includeCatalogValuations = nextValue
                            },
                            enabled = !isExporting,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = if (isPublicSharePresetActive) "Include All" else "Public Share Preset",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .toggleable(
                                            value = includeCatalogRefs,
                                            enabled = !isExporting,
                                            role = Role.Checkbox,
                                            onValueChange = { includeCatalogRefs = it },
                                        ),
                            ) {
                                Checkbox(
                                    checked = includeCatalogRefs,
                                    onCheckedChange = null,
                                    enabled = !isExporting,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Include Catalog References",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "Exports third-party catalog numbers (Scott, SG, Michel, KM, etc.). Exclude if sharing publicly to avoid publisher copyright issues.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .toggleable(
                                            value = includeSourceRefs,
                                            enabled = !isExporting,
                                            role = Role.Checkbox,
                                            onValueChange = { includeSourceRefs = it },
                                        ),
                            ) {
                                Checkbox(
                                    checked = includeSourceRefs,
                                    onCheckedChange = null,
                                    enabled = !isExporting,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Include External Source References",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "Exports Colnect IDs and external source URLs. When excluded, variant links are remapped to opaque Omnix IDs.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (!includeSourceRefs) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp),
                                ) {
                                    Text(
                                        text = "Re-import note: Variant hierarchies stay intact for exported parents, but importing into a database that already has Colnect items will create duplicates and legacy Colnect-named bulk image matching will not apply.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .toggleable(
                                            value = includeDescriptions,
                                            enabled = !isExporting,
                                            role = Role.Checkbox,
                                            onValueChange = { includeDescriptions = it },
                                        ),
                            ) {
                                Checkbox(
                                    checked = includeDescriptions,
                                    onCheckedChange = null,
                                    enabled = !isExporting,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Include Descriptions & Notes",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "Exports editorial descriptions and notes from third-party sources.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (selectedFormat == ExportFormat.JSON) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .toggleable(
                                                value = includeCatalogValuations,
                                                enabled = !isExporting,
                                                role = Role.Checkbox,
                                                onValueChange = { includeCatalogValuations = it },
                                            ),
                                ) {
                                    Checkbox(
                                        checked = includeCatalogValuations,
                                        onCheckedChange = null,
                                        enabled = !isExporting,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Include Catalog Guide Valuations",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = "Exports third-party catalog price baselines.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Progress Section
                    if (isExporting) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = exportProgressMessage.ifBlank { "Exporting data..." },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (exportProgressTotal > 0) {
                                        val percent =
                                            ((exportProgressCurrent.toFloat() / exportProgressTotal.toFloat()) * 100)
                                                .toInt()
                                                .coerceIn(0, 100)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "$percent% ($exportProgressCurrent / $exportProgressTotal)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                if (exportProgressTotal > 0) {
                                    val progressFraction =
                                        (exportProgressCurrent.toFloat() / exportProgressTotal.toFloat()).coerceIn(0f, 1f)
                                    LinearProgressIndicator(
                                        progress = { progressFraction },
                                        modifier = Modifier.fillMaxWidth().height(6.dp),
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth().height(6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Pinned Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isExporting,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Cancel")
                        }

                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))

                        Button(
                            onClick = {
                                isExporting = true
                                exportProgressCurrent = 0
                                exportProgressTotal = 0
                                exportProgressMessage = "Preparing export..."
                                scope.launch {
                                    val isCurrentView = (selectedScope == ExportScope.CURRENT_VIEW)
                                    val exportQuery = if (isCurrentView) null else ""
                                    val progressCallback: (Int, Int, String) -> Unit = { current, total, message ->
                                        exportProgressCurrent = current
                                        exportProgressTotal = total
                                        exportProgressMessage = message
                                    }

                                    val content =
                                        if (selectedFormat == ExportFormat.JSON) {
                                            val targetDatasetIds =
                                                if (includeSavedFilters && datasetsViewModel != null) {
                                                    datasetsViewModel.savedDatasets.value.map { it.id }.toSet()
                                                } else {
                                                    emptySet()
                                                }
                                            viewModel.exportJson(
                                                includeImages = includeImages,
                                                datasetIds = targetDatasetIds,
                                                query = exportQuery,
                                                includeSets = includeRelevantSets,
                                                includeSections = includeSectionDefinitions,
                                                redactionOptions = redactionOptions,
                                                onProgress = progressCallback,
                                            )
                                        } else {
                                            viewModel.exportCsv(
                                                query = exportQuery,
                                                redactionOptions = redactionOptions,
                                                includeImages = !isPublicSharePresetActive,
                                                onProgress = progressCallback,
                                            )
                                        }

                                    if (content != null) {
                                        val timestamp = getFormattedTimestamp()
                                        val extension = if (selectedFormat == ExportFormat.JSON) "json" else "csv"
                                        val scopeDescriptor =
                                            if (isCurrentView) {
                                                if (scopeParts.isNotEmpty()) {
                                                    scopeParts.joinToString("_")
                                                        .replace(" ", "_")
                                                        .replace("\"", "")
                                                        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                                        .trim('_')
                                                } else {
                                                    "view"
                                                }
                                            } else {
                                                "all"
                                            }
                                        val redactionSuffix =
                                            redactionOptions.filenameSuffix(
                                                isJson = selectedFormat == ExportFormat.JSON,
                                                includeImages = includeImages,
                                            )
                                        val suffixSegment = if (redactionSuffix != null) "_$redactionSuffix" else ""
                                        val fileName = "omnix_${catName.lowercase()}_${scopeDescriptor}${suffixSegment}_$timestamp.$extension"
                                        onExportRequested(content, fileName)
                                    }
                                    isExporting = false
                                    onDismiss()
                                }
                            },
                            enabled = !isExporting,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Exporting...")
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Upload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val countToDisplay =
                                    if (selectedScope == ExportScope.CURRENT_VIEW) {
                                        currentViewCount
                                    } else {
                                        categoryTotalCount
                                    }
                                val buttonText =
                                    if (countToDisplay != null) {
                                        "Export ($countToDisplay)"
                                    } else {
                                        "Export"
                                    }
                                Text(buttonText)
                            }
                        }
                    }
                }
            }
        }
    }
}
