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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportFormatDescriptor
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportTargetType
import org.edranor.omnix.feature.reports.domain.ReportTriggerEvents
import org.edranor.omnix.feature.reports.domain.ReportType
import org.edranor.omnix.feature.reports.domain.StarterReportTemplates
import org.edranor.omnix.feature.reports.domain.injectSupportedFormatKeys
import org.edranor.omnix.feature.reports.ui.components.CuratedFormatDescriptorChecklist
import org.edranor.omnix.feature.reports.ui.components.CuratedFormatDescriptorDropdown
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.SetPickerDialog
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Dialog for creating or modifying a custom report or static website template.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportEditorDialog(
    report: ReportDefinitionModel,
    isNew: Boolean,
    categories: List<CategoryModel>,
    savedDatasets: List<SavedDatasetModel>,
    onSave: (ReportDefinitionModel) -> Unit,
    onDismiss: () -> Unit,
    existingReports: List<ReportDefinitionModel> = emptyList(),
    collectibleSets: List<CollectibleSetModel> = emptyList(),
    availableExporterPlugins: List<CustomTool> = emptyList(),
    externalEditorPath: String? = null,
    onOpenExternalEditor: ((String) -> String?)? = null,
    onReloadExternalEditor: ((String) -> String?)? = null,
    modifier: Modifier = Modifier,
) {
    val allDescriptors =
        remember(availableExporterPlugins) {
            ReportFormatDescriptor.buildAllAvailable(availableExporterPlugins)
        }
    var defaultDescriptorId by remember(report, allDescriptors) {
        mutableStateOf(
            if (report.outputFormat == ReportOutputFormat.PLUGIN) {
                report.supportedFormatKeys.firstNotNullOfOrNull { key ->
                    allDescriptors.find { it.id == key || it.pluginId == key || "${ReportFormatDescriptor.PLUGIN_PREFIX}${it.pluginId}" == key }?.id
                } ?: allDescriptors.firstOrNull { it.isPlugin }?.id
                    ?: report.outputFormat.name
            } else {
                report.outputFormat.name
            },
        )
    }
    var supportedDescriptorIds by remember(report, availableExporterPlugins, defaultDescriptorId) {
        val keys =
            report.supportedFormatKeys
                .filter { it != ReportOutputFormat.PLUGIN.name }
                .toMutableSet()
        if (defaultDescriptorId.isNotBlank() && defaultDescriptorId != ReportOutputFormat.PLUGIN.name) {
            keys.add(defaultDescriptorId)
        }
        mutableStateOf(keys.toSet())
    }

    var name by remember { mutableStateOf(report.name) }
    var code by remember { mutableStateOf(report.code) }
    var userModifiedCode by remember { mutableStateOf(!isNew && report.code.isNotBlank()) }
    val isDuplicateCode =
        remember(code, existingReports, report.id) {
            val trimmed = code.trim()
            trimmed.isNotEmpty() && existingReports.any { it.id != report.id && it.code.equals(trimmed, ignoreCase = true) }
        }
    var description by remember { mutableStateOf(report.description ?: "") }
    var reportType by remember { mutableStateOf(report.reportType) }
    var executionMode by remember { mutableStateOf(report.executionMode) }
    var outputFormat by remember { mutableStateOf(report.outputFormat) }
    var supportedFormats by remember { mutableStateOf(report.effectiveSupportedFormats.toSet()) }
    var targetType by remember { mutableStateOf(report.targetType) }
    var selectedTargetSetId by remember { mutableStateOf(report.targetSetId) }
    var sortQuery by remember { mutableStateOf(report.sortQuery ?: "") }
    var selectedCategoryId by remember { mutableStateOf(report.categoryId) }
    var selectedDatasetId by remember { mutableStateOf(report.datasetId) }
    var triggerCompletionHooks by remember { mutableStateOf(report.triggerCompletionHooks) }
    var selectedTriggerEvents by remember { mutableStateOf(report.triggerEvents.toSet()) }
    var templateContent by remember { mutableStateOf(report.templateContent) }
    var showTemplateEditor by remember { mutableStateOf(false) }
    var showSortBuilder by remember { mutableStateOf(false) }
    var showSetPicker by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var triggerDelaySeconds by remember { mutableIntStateOf(report.triggerDelaySeconds) }
    var allowPluginTrigger by remember { mutableStateOf(report.allowPluginTrigger) }
    val standardDelays = remember { listOf(0, 2, 5, 10, 30, 60) }
    var isCustomDelay by remember { mutableStateOf(!standardDelays.contains(report.triggerDelaySeconds)) }
    var customDelayText by remember {
        mutableStateOf(
            if (!standardDelays.contains(report.triggerDelaySeconds)) {
                report.triggerDelaySeconds.toString()
            } else {
                "15"
            },
        )
    }
    var delayMenuExpanded by remember { mutableStateOf(false) }

    var typeMenuExpanded by remember { mutableStateOf(false) }
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var formatMenuExpanded by remember { mutableStateOf(false) }
    var targetTypeMenuExpanded by remember { mutableStateOf(false) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var datasetMenuExpanded by remember { mutableStateOf(false) }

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
                modifier
                    .widthIn(min = 720.dp, max = 860.dp)
                    .fillMaxWidth(0.75f)
                    .heightIn(min = 620.dp, max = 820.dp)
                    .fillMaxHeight(0.88f)
                    .padding(8.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp).fillMaxSize(),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isNew) "Create Custom Report" else "Edit Report: ${report.name}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Editor")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(12.dp))

                // Main Body: Sidebar + Content
                Row(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                ) {
                    // Left Navigation Sidebar
                    val triggersTitle =
                        if (selectedTriggerEvents.isNotEmpty()) {
                            "Triggers (${selectedTriggerEvents.size})"
                        } else {
                            "Triggers"
                        }

                    val navItems =
                        listOf(
                            Triple(0, "Basic", Icons.Outlined.Tune),
                            Triple(1, "Supported Formats", Icons.Outlined.Description),
                            Triple(2, "Data", Icons.Outlined.Storage),
                            Triple(3, triggersTitle, Icons.Outlined.Bolt),
                            Triple(4, "Permissions", Icons.Outlined.Security),
                        )

                    Column(
                        modifier =
                            Modifier
                                .width(195.dp)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        navItems.forEach { (index, title, icon) ->
                            val selected = selectedTabIndex == index
                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                selected = selected,
                                onClick = { selectedTabIndex = index },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(40.dp),
                                colors =
                                    NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        unselectedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = 1.dp,
                    )
                    Spacer(modifier = Modifier.width(16.dp))

                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                    ) {
                        key(selectedTabIndex) {
                            val scrollState = rememberScrollState()
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState)
                                        .padding(end = 12.dp),
                            ) {
                                when (selectedTabIndex) {
                                    0 -> {
                                        // Name & Description
                                        DesktopFormField(
                                            label = "Report Name",
                                            value = name,
                                            onValueChange = { newName ->
                                                name = newName
                                                if (isNew && !userModifiedCode) {
                                                    code = newName.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_')
                                                }
                                            },
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        DesktopFormField(
                                            label = "Report Code (Identifier)",
                                            value = code,
                                            onValueChange = {
                                                userModifiedCode = true
                                                code = it.uppercase().replace(Regex("[^A-Z0-9_]"), "")
                                            },
                                            isError = isDuplicateCode,
                                            errorMessage = if (isDuplicateCode) "This report code is already in use." else null,
                                            readOnly = report.isSystem,
                                        )
                                        if (!isDuplicateCode) {
                                            Text(
                                                text = "Unique programmatic code for trigger_reports in plugins and scripts",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.padding(top = 2.dp, start = 2.dp),
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        DesktopFormField(
                                            label = "Description",
                                            value = description,
                                            onValueChange = { description = it },
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Report Type (own row)
                                        DesktopDropdownField(
                                            label = "Report Type",
                                            value = reportType.displayName,
                                            expanded = typeMenuExpanded,
                                            onExpandedChange = { typeMenuExpanded = it },
                                        ) {
                                            ReportType.entries.forEach { type ->
                                                DropdownMenuItem(
                                                    text = { Text(type.displayName, softWrap = false) },
                                                    onClick = {
                                                        reportType = type
                                                        typeMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Execution Mode & Default Format (shared row)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            DesktopDropdownField(
                                                label = "Mode",
                                                value = executionMode.displayName,
                                                expanded = modeMenuExpanded,
                                                onExpandedChange = { modeMenuExpanded = it },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                ReportExecutionMode.entries.forEach { mode ->
                                                    DropdownMenuItem(
                                                        text = { Text(mode.displayName, softWrap = false) },
                                                        onClick = {
                                                            executionMode = mode
                                                            modeMenuExpanded = false
                                                        },
                                                    )
                                                }
                                            }

                                            // Default Format
                                            val currentDefaultDescriptor = allDescriptors.find { it.id == defaultDescriptorId } ?: allDescriptors.first()

                                            CuratedFormatDescriptorDropdown(
                                                label = "Default Format",
                                                selectedDescriptor = currentDefaultDescriptor,
                                                availableDescriptors = allDescriptors,
                                                onDescriptorSelected = { desc ->
                                                    defaultDescriptorId = desc.id
                                                    if (desc.id !in supportedDescriptorIds) {
                                                        supportedDescriptorIds = supportedDescriptorIds + desc.id
                                                    }
                                                    outputFormat = desc.coreFormat ?: ReportOutputFormat.PLUGIN
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${supportedDescriptorIds.size} format${if (supportedDescriptorIds.size != 1) "s" else ""} enabled for runners.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            TextButton(
                                                onClick = { selectedTabIndex = 1 },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            ) {
                                                Text("Curate supported formats...", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }

                                    1 -> {
                                        // Supported Output Formats Checklist
                                        CuratedFormatDescriptorChecklist(
                                            selectedKeys = supportedDescriptorIds,
                                            onKeysChanged = { updated ->
                                                supportedDescriptorIds = updated
                                                if (defaultDescriptorId !in updated && updated.isNotEmpty()) {
                                                    defaultDescriptorId = updated.first()
                                                    val desc = allDescriptors.find { it.id == defaultDescriptorId }
                                                    outputFormat = desc?.coreFormat ?: ReportOutputFormat.PLUGIN
                                                }
                                            },
                                            defaultKey = defaultDescriptorId,
                                            onDefaultKeyChanged = { newDefaultId ->
                                                defaultDescriptorId = newDefaultId
                                                if (newDefaultId !in supportedDescriptorIds) {
                                                    supportedDescriptorIds = supportedDescriptorIds + newDefaultId
                                                }
                                                val desc = allDescriptors.find { it.id == newDefaultId }
                                                outputFormat = desc?.coreFormat ?: ReportOutputFormat.PLUGIN
                                            },
                                            availableDescriptors = allDescriptors,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }

                                    2 -> {
                                        // Category Scope (own row)
                                        val currentCatName = categories.find { it.id == selectedCategoryId }?.name ?: "All Categories (Global)"
                                        DesktopDropdownField(
                                            label = "Category Scope",
                                            value = currentCatName,
                                            expanded = categoryMenuExpanded,
                                            onExpandedChange = { categoryMenuExpanded = it },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("All Categories (Global)") },
                                                onClick = {
                                                    selectedCategoryId = null
                                                    categoryMenuExpanded = false
                                                },
                                            )
                                            categories.forEach { cat ->
                                                DropdownMenuItem(
                                                    text = { Text(cat.name) },
                                                    onClick = {
                                                        selectedCategoryId = cat.id
                                                        categoryMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Target Scope / Data Scope (own row)
                                        DesktopDropdownField(
                                            label = "Data Scope (Target Type)",
                                            value = targetType.displayName,
                                            expanded = targetTypeMenuExpanded,
                                            onExpandedChange = { targetTypeMenuExpanded = it },
                                        ) {
                                            ReportTargetType.entries.forEach { t ->
                                                DropdownMenuItem(
                                                    text = { Text(t.displayName) },
                                                    onClick = {
                                                        targetType = t
                                                        targetTypeMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }

                                        if (targetType == ReportTargetType.SET) {
                                            Spacer(modifier = Modifier.height(12.dp))
                                            val currentSet = collectibleSets.find { it.id == selectedTargetSetId }
                                            val currentSetName =
                                                currentSet?.let { s ->
                                                    val country = s.countryDisplayName?.takeIf { it.isNotBlank() } ?: s.countryName
                                                    if (!country.isNullOrBlank()) "${s.name} ($country)" else s.name
                                                } ?: ""

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Bottom,
                                            ) {
                                                DesktopFormField(
                                                    label = "Target Set",
                                                    value = currentSetName,
                                                    placeholder = "Click Browse to select a set...",
                                                    readOnly = true,
                                                    onValueChange = {},
                                                    modifier = Modifier.weight(1f),
                                                )
                                                OutlinedButton(
                                                    onClick = { showSetPicker = true },
                                                    modifier = Modifier.height(36.dp),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                    shape = RoundedCornerShape(8.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.FolderOpen,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Browse Sets...")
                                                }
                                                if (selectedTargetSetId != null) {
                                                    TextButton(
                                                        onClick = { selectedTargetSetId = null },
                                                        modifier = Modifier.height(36.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    ) {
                                                        Text("Clear")
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Saved Filter (Optional)
                                        val currentDatasetName = savedDatasets.find { it.id == selectedDatasetId }?.name ?: "None (All Items)"
                                        DesktopDropdownField(
                                            label = "Saved Filter (Optional)",
                                            value = currentDatasetName,
                                            expanded = datasetMenuExpanded,
                                            onExpandedChange = { datasetMenuExpanded = it },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("None (All Items)") },
                                                onClick = {
                                                    selectedDatasetId = null
                                                    datasetMenuExpanded = false
                                                },
                                            )
                                            savedDatasets.forEach { ds ->
                                                DropdownMenuItem(
                                                    text = { Text(ds.name) },
                                                    onClick = {
                                                        selectedDatasetId = ds.id
                                                        datasetMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Default Sort Order
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Bottom,
                                        ) {
                                            DesktopFormField(
                                                label = "Default Sort Order (Optional)",
                                                value = sortQuery,
                                                onValueChange = { sortQuery = it },
                                                placeholder = "e.g. location ASC, catalog_code ASC",
                                                modifier = Modifier.weight(1f),
                                            )
                                            OutlinedButton(
                                                onClick = { showSortBuilder = true },
                                                modifier = Modifier.height(36.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            ) {
                                                Text("Sort Builder")
                                            }
                                        }
                                    }

                                    3 -> {
                                        Text(
                                            text = "Automated Triggers (Run on Events)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = "Automatically execute this report in the background when collection events occur.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))

                                        ReportTriggerEvents.ALL.forEach { eventDef ->
                                            val isChecked = selectedTriggerEvents.contains(eventDef.id)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            selectedTriggerEvents =
                                                                if (isChecked) {
                                                                    selectedTriggerEvents - eventDef.id
                                                                } else {
                                                                    selectedTriggerEvents + eventDef.id
                                                                }
                                                        }
                                                        .padding(vertical = 4.dp),
                                            ) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = { checked ->
                                                        selectedTriggerEvents =
                                                            if (checked) {
                                                                selectedTriggerEvents + eventDef.id
                                                            } else {
                                                                selectedTriggerEvents - eventDef.id
                                                            }
                                                    },
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(
                                                        text = eventDef.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                    )
                                                    Text(
                                                        text = eventDef.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(16.dp))

                                        Text(
                                            text = "Trigger Delay",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = "Wait period after collection changes pause before automatically executing.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Bottom,
                                        ) {
                                            val selectedOptionLabel =
                                                when {
                                                    isCustomDelay -> "Custom..."
                                                    triggerDelaySeconds == 0 -> "Immediate (0s)"
                                                    triggerDelaySeconds == 2 -> "2 seconds (Default)"
                                                    triggerDelaySeconds == 5 -> "5 seconds"
                                                    triggerDelaySeconds == 10 -> "10 seconds"
                                                    triggerDelaySeconds == 30 -> "30 seconds"
                                                    triggerDelaySeconds == 60 -> "60 seconds (1 min)"
                                                    else -> "Custom ($triggerDelaySeconds s)"
                                                }

                                            DesktopDropdownField(
                                                label = "Trigger Delay",
                                                value = selectedOptionLabel,
                                                expanded = delayMenuExpanded,
                                                onExpandedChange = { delayMenuExpanded = it },
                                                modifier = Modifier.weight(if (isCustomDelay) 1.2f else 2f),
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Immediate (0s)") },
                                                    onClick = {
                                                        triggerDelaySeconds = 0
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("2 seconds (Default)") },
                                                    onClick = {
                                                        triggerDelaySeconds = 2
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("5 seconds") },
                                                    onClick = {
                                                        triggerDelaySeconds = 5
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("10 seconds") },
                                                    onClick = {
                                                        triggerDelaySeconds = 10
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("30 seconds") },
                                                    onClick = {
                                                        triggerDelaySeconds = 30
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("60 seconds (1 min)") },
                                                    onClick = {
                                                        triggerDelaySeconds = 60
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Custom...") },
                                                    onClick = {
                                                        isCustomDelay = true
                                                        customDelayText.toIntOrNull()?.let { triggerDelaySeconds = it }
                                                        delayMenuExpanded = false
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                )
                                            }

                                            if (isCustomDelay) {
                                                DesktopFormField(
                                                    label = "Seconds",
                                                    value = customDelayText,
                                                    onValueChange = { input ->
                                                        if (input.all { it.isDigit() } && input.length <= 5) {
                                                            customDelayText = input
                                                            input.toIntOrNull()?.let { triggerDelaySeconds = it }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(0.8f),
                                                )
                                            }
                                        }
                                    }

                                    4 -> {
                                        Text(
                                            text = "Execution & Lifecycle Permissions",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = "Configure how external plugins, tools, and scripts interact with this report.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth().clickable { allowPluginTrigger = !allowPluginTrigger },
                                        ) {
                                            Checkbox(
                                                checked = allowPluginTrigger,
                                                onCheckedChange = { allowPluginTrigger = it },
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "Allow execution from plugins and scripts",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                )
                                                Text(
                                                    text = "Permits external plugins and lifecycle hooks to run this report via trigger_reports.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth().clickable { triggerCompletionHooks = !triggerCompletionHooks },
                                        ) {
                                            Checkbox(
                                                checked = triggerCompletionHooks,
                                                onCheckedChange = { triggerCompletionHooks = it },
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "Trigger completion hooks",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                )
                                                Text(
                                                    text = "Fires the \"On Report Completed\" lifecycle hook event for custom tools and plugins.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            ReportEditorScrollbar(
                                scrollState = scrollState,
                                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Buttons: Edit Template on left, Cancel and Save on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { showTemplateEditor = true },
                        modifier = Modifier.height(36.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    ) {
                        Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Template...")
                    }

                    val initialDefaultDescId =
                        if (report.outputFormat == ReportOutputFormat.PLUGIN) {
                            report.supportedFormatKeys.firstNotNullOfOrNull { key ->
                                allDescriptors.find { it.id == key || it.pluginId == key || "${ReportFormatDescriptor.PLUGIN_PREFIX}${it.pluginId}" == key }?.id
                            } ?: allDescriptors.firstOrNull { it.isPlugin }?.id
                                ?: report.outputFormat.name
                        } else {
                            report.outputFormat.name
                        }
                    val initialSupportedKeys =
                        report.supportedFormatKeys
                            .filter { it != ReportOutputFormat.PLUGIN.name }
                            .toSet()
                            .let { keys ->
                                if (initialDefaultDescId.isNotBlank() && initialDefaultDescId != ReportOutputFormat.PLUGIN.name) {
                                    keys + initialDefaultDescId
                                } else {
                                    keys
                                }
                            }

                    val hasChanges =
                        isNew ||
                            name.trim() != report.name ||
                            code.trim() != report.code ||
                            (description.trim().ifBlank { null }) != report.description ||
                            reportType != report.reportType ||
                            executionMode != report.executionMode ||
                            defaultDescriptorId != initialDefaultDescId ||
                            targetType != report.targetType ||
                            selectedTargetSetId != report.targetSetId ||
                            (sortQuery.trim().ifBlank { null }) != report.sortQuery ||
                            selectedCategoryId != report.categoryId ||
                            selectedDatasetId != report.datasetId ||
                            triggerCompletionHooks != report.triggerCompletionHooks ||
                            selectedTriggerEvents != report.triggerEvents.toSet() ||
                            triggerDelaySeconds != report.triggerDelaySeconds ||
                            allowPluginTrigger != report.allowPluginTrigger ||
                            templateContent != report.templateContent ||
                            supportedDescriptorIds != initialSupportedKeys

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.height(36.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (name.isNotBlank() && code.isNotBlank() && !isDuplicateCode) {
                                    val chosenDefault = allDescriptors.find { it.id == defaultDescriptorId } ?: allDescriptors.first()
                                    val finalOutputFormat = chosenDefault.coreFormat ?: ReportOutputFormat.PLUGIN
                                    val chosenDescriptors = allDescriptors.filter { it.id in supportedDescriptorIds || it.id == defaultDescriptorId }
                                    val coreFormats = chosenDescriptors.mapNotNull { it.coreFormat }

                                    // Ensure defaultDescriptorId is the FIRST key in supported format keys
                                    val allSelectedIds =
                                        if (defaultDescriptorId in supportedDescriptorIds) {
                                            listOf(defaultDescriptorId) + (supportedDescriptorIds - defaultDescriptorId)
                                        } else {
                                            listOf(defaultDescriptorId) + supportedDescriptorIds
                                        }
                                    val finalParametersSchema = injectSupportedFormatKeys(report.parametersSchema, allSelectedIds)

                                    val finalContent =
                                        templateContent.ifBlank {
                                            StarterReportTemplates.getStarterTemplate(finalOutputFormat)
                                        }
                                    val finalCode =
                                        code.trim().ifBlank {
                                            name.trim().uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_').ifBlank { report.id }
                                        }
                                    onSave(
                                        report.copy(
                                            name = name.trim(),
                                            code = finalCode,
                                            description = description.trim().ifBlank { null },
                                            reportType = reportType,
                                            executionMode = executionMode,
                                            outputFormat = finalOutputFormat,
                                            supportedFormats = coreFormats,
                                            parametersSchema = finalParametersSchema,
                                            targetType = targetType,
                                            targetSetId = if (targetType == ReportTargetType.SET) selectedTargetSetId else null,
                                            sortQuery = sortQuery.trim().ifBlank { null },
                                            categoryId = selectedCategoryId,
                                            datasetId = selectedDatasetId,
                                            triggerCompletionHooks = triggerCompletionHooks,
                                            triggerEvents = selectedTriggerEvents.toList(),
                                            triggerDelaySeconds = triggerDelaySeconds,
                                            allowPluginTrigger = allowPluginTrigger,
                                            templateContent = finalContent,
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier.height(36.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            enabled = name.isNotBlank() && code.isNotBlank() && !isDuplicateCode && hasChanges,
                        ) {
                            Text(if (isNew) "Create Report" else "Save Changes")
                        }
                    }
                }
            }
        }
    }

    if (showSortBuilder) {
        org.edranor.omnix.feature.catalog.ui.AdvancedSortDialog(
            initialSortQuery = sortQuery,
            onDismissRequest = { showSortBuilder = false },
            onApplySort = { newSort ->
                sortQuery = newSort
                showSortBuilder = false
            },
            showInventoryFields = true,
        )
    }

    if (showSetPicker) {
        val filteredSetsForCategory =
            remember(collectibleSets, selectedCategoryId) {
                if (selectedCategoryId != null) {
                    collectibleSets.filter { it.categoryId == selectedCategoryId }
                } else {
                    collectibleSets
                }
            }

        SetPickerDialog(
            collectibleSets = filteredSetsForCategory,
            selectedSetId = selectedTargetSetId,
            onSelectSet = { set ->
                selectedTargetSetId = set?.id
                showSetPicker = false
            },
            onDismissRequest = { showSetPicker = false },
        )
    }

    if (showTemplateEditor) {
        ReportTemplateEditorDialog(
            report =
                report.copy(
                    name = name.trim().ifBlank { report.name },
                    templateContent = templateContent,
                    outputFormat = outputFormat,
                    executionMode = executionMode,
                    isSystem = false,
                ),
            onSave = { updated ->
                templateContent = updated
                showTemplateEditor = false
            },
            onDismiss = { showTemplateEditor = false },
            externalEditorPath = externalEditorPath,
            onOpenExternalEditor = onOpenExternalEditor,
            onReloadExternalEditor = onReloadExternalEditor,
        )
    }
}
