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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.StarterReportTemplates

/**
 * Dedicated editor dialog for viewing and modifying report templates (Pebble / Jinja markup).
 *
 * @param report The report definition whose template is being viewed or edited.
 * @param onSave Invoked when the user saves changes to the template content.
 * @param onCloneAndEdit Optional callback to clone a system report into an editable custom report.
 * @param onDismiss Invoked when the editor is closed or dismissed.
 * @param externalEditorPath Optional configured path to the external text editor binary.
 * @param onOpenExternalEditor Optional callback to export and launch template in external editor.
 * @param onReloadExternalEditor Optional callback to reload template from the exported external file.
 * @param onExportTemplate Optional custom launcher for exporting templates (defaults to platform file picker).
 * @param onImportTemplate Optional custom launcher for importing templates (defaults to platform file picker).
 * @param modifier Optional Compose layout modifier.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportTemplateEditorDialog(
    report: ReportDefinitionModel,
    onSave: (String) -> Unit,
    onCloneAndEdit: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    externalEditorPath: String? = null,
    onOpenExternalEditor: ((String) -> String?)? = null,
    onReloadExternalEditor: ((String) -> String?)? = null,
    onExportTemplate: ((content: String, defaultName: String) -> Unit)? = null,
    onImportTemplate: (((String?) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var textFieldValue by remember(report) {
        mutableStateOf(
            TextFieldValue(
                text = report.templateContent,
                selection = TextRange(report.templateContent.length),
            ),
        )
    }
    val content = textFieldValue.text
    val isSystem = report.isSystem

    var itemVarsExpanded by remember { mutableStateOf(false) }
    var summaryVarsExpanded by remember { mutableStateOf(false) }
    var logicVarsExpanded by remember { mutableStateOf(false) }
    var externalEditorFilePath by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showBoilerplateConfirm by remember { mutableStateOf(false) }

    val defaultExportLauncher =
        rememberReportTemplateExportLauncher { success, path ->
            if (success && path != null) {
                val fileName = path.substringAfterLast('/').substringAfterLast('\\')
                statusMessage = "Template exported to $fileName"
            }
        }
    val defaultImportLauncher =
        rememberReportTemplateImportLauncher { loadedContent ->
            if (loadedContent != null) {
                textFieldValue =
                    TextFieldValue(
                        text = loadedContent,
                        selection = TextRange(loadedContent.length),
                    )
                statusMessage = "Template imported from file."
            }
        }

    val exportLauncher: (String, String) -> Unit = onExportTemplate ?: defaultExportLauncher
    val importLauncher: () -> Unit =
        onImportTemplate?.let { custom ->
            {
                custom { loadedContent ->
                    if (loadedContent != null) {
                        textFieldValue =
                            TextFieldValue(
                                text = loadedContent,
                                selection = TextRange(loadedContent.length),
                            )
                        statusMessage = "Template imported from file."
                    }
                }
            }
        } ?: defaultImportLauncher

    fun insertAtCursor(snippet: String) {
        if (isSystem) return
        val currentText = textFieldValue.text
        val selection = textFieldValue.selection
        val start = selection.min
        val end = selection.max
        val newText = currentText.replaceRange(start, end, snippet)
        val newCursor = start + snippet.length
        textFieldValue =
            TextFieldValue(
                text = newText,
                selection = TextRange(newCursor),
            )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier =
                modifier
                    .widthIn(min = 700.dp, max = 1300.dp)
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.90f)
                    .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp).fillMaxSize(),
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (isSystem) "View Template: ${report.name}" else "Edit Template: ${report.name}",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BadgeChip(
                                text = report.outputFormat.name,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            BadgeChip(
                                text = report.executionMode.displayName,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (isSystem) {
                                BadgeChip(
                                    text = "System (Built-in)",
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    textColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Template Editor")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isSystem) {
                    Card(
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            ),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "This is a built-in system template. To customize the markup, clone it into your own custom report.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            if (onCloneAndEdit != null) {
                                OutlinedButton(onClick = onCloneAndEdit) {
                                    Icon(
                                        Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Clone & Edit")
                                }
                            }
                        }
                    }
                }

                // Editor Toolbar: Dropdown menus for variables & logic, and external editor integration
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!isSystem) {
                            // 1. Item Variables Dropdown
                            Box {
                                OutlinedButton(
                                    onClick = { itemVarsExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Outlined.DataObject, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Item Variables")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(
                                    expanded = itemVarsExpanded,
                                    onDismissRequest = { itemVarsExpanded = false },
                                    modifier = Modifier.widthIn(min = 260.dp, max = 340.dp).heightIn(max = 480.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    tonalElevation = 1.dp,
                                    shadowElevation = 3.dp,
                                    border = BorderStroke(Dp.Hairline, Color(0xFFbbbbbb)),
                                ) {
                                    Text(
                                        text = "Core Collectible Attributes",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                    val coreVars =
                                        listOf(
                                            "{{ item.acquiredFrom }}" to "Acquired From",
                                            "{{ item.acquisitionDate }}" to "Acquisition Date",
                                            "{{ item.catalogCode }}" to "Catalog Code",
                                            "{{ item.categoryName }}" to "Category Name",
                                            "{{ item.conditionCode }}" to "Condition Code",
                                            "{{ item.conditionName }}" to "Condition Name",
                                            "{{ item.countryName }}" to "Country",
                                            "{{ item.display_face_value }}" to "Display Face Value",
                                            "{{ item.faceValue }}" to "Face Value",
                                            "{{ item.id }}" to "Inventory Item ID",
                                            "{{ item.issueYear }}" to "Issue Year",
                                            "{{ item.quantity }}" to "Quantity",
                                            "{{ item.referenceId }}" to "Reference Item ID",
                                            "{{ item.status }}" to "Status (OWNED/WANTED/etc)",
                                            "{{ item.locationName }}" to "Storage Location",
                                            "{{ item.title }}" to "Title",
                                        )
                                    coreVars.forEach { (snippet, label) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(label, style = MaterialTheme.typography.bodyMedium)
                                            },
                                            onClick = {
                                                insertAtCursor(snippet)
                                                itemVarsExpanded = false
                                            },
                                            modifier = Modifier.height(32.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        )
                                    }

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = "Financial & Valuation",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                    val finVars =
                                        listOf(
                                            "{{ item.costAdditional }}" to "Additional Costs",
                                            "{{ item.currentValue }}" to "Current Value",
                                            "{{ item.purchasePrice }}" to "Purchase Price",
                                            "{{ item.realizedGainLoss }}" to "Realized Gain / Loss",
                                            "{{ item.soldPrice }}" to "Sold Price",
                                            "{{ item.unrealizedGainLoss }}" to "Unrealized Gain / Loss",
                                        )
                                    finVars.forEach { (snippet, label) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(label, style = MaterialTheme.typography.bodyMedium)
                                            },
                                            onClick = {
                                                insertAtCursor(snippet)
                                                itemVarsExpanded = false
                                            },
                                            modifier = Modifier.height(32.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        )
                                    }

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = "Grading, Certifications & Media",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                    val certVars =
                                        listOf(
                                            "{{ item.certNumber }}" to "Cert Number",
                                            "{{ item.certService }}" to "Certification Service",
                                            "{{ item.isCertified }}" to "Certified (isCertified)",
                                            "{{ item.certGrade }}" to "Certified Grade",
                                            "{{ item.imagePath }}" to "Exported Image Path",
                                            "{{ item.imageHash }}" to "Primary Image Hash",
                                            "{{ item.certUrl }}" to "Verification URL",
                                        )
                                    certVars.forEach { (snippet, label) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(label, style = MaterialTheme.typography.bodyMedium)
                                            },
                                            onClick = {
                                                insertAtCursor(snippet)
                                                itemVarsExpanded = false
                                            },
                                            modifier = Modifier.height(32.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        )
                                    }
                                }
                            }

                            // 2. Report & Summary Dropdown
                            Box {
                                OutlinedButton(
                                    onClick = { summaryVarsExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Report & Summary")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(
                                    expanded = summaryVarsExpanded,
                                    onDismissRequest = { summaryVarsExpanded = false },
                                    modifier = Modifier.widthIn(min = 260.dp, max = 340.dp).heightIn(max = 480.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    tonalElevation = 1.dp,
                                    shadowElevation = 3.dp,
                                    border = BorderStroke(Dp.Hairline, Color(0xFFbbbbbb)),
                                ) {
                                    Text(
                                        text = "Report Metadata & Currency",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                    val reportVars =
                                        listOf(
                                            "{{ currency.code }}" to "Currency Code (e.g. USD)",
                                            "{{ currency.symbol }}" to "Currency Symbol (e.g. $)",
                                            "{{ report.description }}" to "Description",
                                            "{{ report.generatedAt }}" to "Generation Timestamp",
                                            "{{ report.name }}" to "Report Name",
                                        )
                                    reportVars.forEach { (snippet, label) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(label, style = MaterialTheme.typography.bodyMedium)
                                            },
                                            onClick = {
                                                insertAtCursor(snippet)
                                                summaryVarsExpanded = false
                                            },
                                            modifier = Modifier.height(32.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        )
                                    }

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = "Aggregated Summary Totals",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                    val sumVars =
                                        listOf(
                                            "{{ summary.ownedCount }}" to "Count of Owned Items",
                                            "{{ summary.soldCount }}" to "Count of Sold Items",
                                            "{{ summary.wantedCount }}" to "Count of Wanted Items",
                                            "{{ summary.totalQuantity }}" to "Total Collectibles Quantity",
                                            "{{ summary.totalItems }}" to "Total Items Count",
                                            "{{ summary.totalCurrentValue }}" to "Total Portfolio Valuation",
                                            "{{ summary.totalPurchaseCost }}" to "Total Purchase Cost",
                                            "{{ summary.totalRealizedGain }}" to "Total Realized Gain",
                                            "{{ summary.totalSoldPrice }}" to "Total Realized Revenue",
                                            "{{ summary.totalUnrealizedGain }}" to "Total Unrealized Gain",
                                        )
                                    sumVars.forEach { (snippet, label) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(label, style = MaterialTheme.typography.bodyMedium)
                                            },
                                            onClick = {
                                                insertAtCursor(snippet)
                                                summaryVarsExpanded = false
                                            },
                                            modifier = Modifier.height(32.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        )
                                    }
                                }
                            }

                            // 3. Template Logic Dropdown
                            Box {
                                OutlinedButton(
                                    onClick = { logicVarsExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Template Logic")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(
                                    expanded = logicVarsExpanded,
                                    onDismissRequest = { logicVarsExpanded = false },
                                    modifier = Modifier.widthIn(min = 260.dp, max = 340.dp).heightIn(max = 480.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    tonalElevation = 1.dp,
                                    shadowElevation = 3.dp,
                                    border = BorderStroke(Dp.Hairline, Color(0xFFbbbbbb)),
                                ) {
                                    Text(
                                        text = "Pebble / Jinja Control Flow",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                    val logicSnippets =
                                        listOf(
                                            "{% for item in items %}\n\n{% endfor %}" to "Loop Items (for item in items)",
                                            "{% if item.status == 'OWNED' %}\n\n{% endif %}" to "Condition (status == 'OWNED')",
                                            "{% if item.isCertified %}\n\n{% endif %}" to "Condition (isCertified)",
                                            "{% if item.currentValue %}\n\n{% endif %}" to "Condition (has currentValue)",
                                            "{% else %}" to "Else block",
                                            "{% endif %}" to "End If tag",
                                            "{% endfor %}" to "End For tag",
                                        )
                                    logicSnippets.forEach { (snippet, label) ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(label, style = MaterialTheme.typography.bodyMedium)
                                            },
                                            onClick = {
                                                insertAtCursor(snippet)
                                                logicVarsExpanded = false
                                            },
                                            modifier = Modifier.height(32.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        )
                                    }
                                }
                            }

                            // 4. Insert Boilerplate Template
                            OutlinedButton(
                                onClick = {
                                    if (content.isBlank()) {
                                        val boilerplate = StarterReportTemplates.getStarterTemplate(report.outputFormat)
                                        textFieldValue = TextFieldValue(boilerplate, TextRange(boilerplate.length))
                                        statusMessage = "Boilerplate template inserted."
                                    } else {
                                        showBoilerplateConfirm = true
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Outlined.PostAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Insert Boilerplate")
                            }
                        }
                    }

                    // External Text Editor integration
                    if (!externalEditorPath.isNullOrBlank() && !isSystem && onOpenExternalEditor != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = {
                                    externalEditorFilePath = onOpenExternalEditor(content)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit in External Editor")
                            }

                            if (externalEditorFilePath != null && onReloadExternalEditor != null) {
                                FilledTonalButton(
                                    onClick = {
                                        val reloaded = onReloadExternalEditor(externalEditorFilePath!!)
                                        if (reloaded != null) {
                                            textFieldValue = TextFieldValue(reloaded, TextRange(reloaded.length))
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reload from File")
                                }
                            }
                        }
                    }
                }

                val isAnyDropdownExpanded = itemVarsExpanded || summaryVarsExpanded || logicVarsExpanded
                val editorScrollState = rememberScrollState()
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    OutlinedTextField(
                        value = textFieldValue,
                        onValueChange = { if (!isSystem) textFieldValue = it },
                        readOnly = isSystem,
                        label = { Text(if (isSystem) "Template Content (Read-Only)" else "Template Markup (Jinja / Pebble)") },
                        placeholder = { Text("Start typing markup, or click 'Insert Boilerplate' above to load a starter template.") },
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(editorScrollState)
                                .alpha(if (isAnyDropdownExpanded) 0.85f else 1f),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    )
                    ReportEditorScrollbar(
                        scrollState = editorScrollState,
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 4.dp, top = 8.dp, bottom = 8.dp),
                    )
                    if (isAnyDropdownExpanded) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.06f),
                                        shape = RoundedCornerShape(4.dp),
                                    ).clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        itemVarsExpanded = false
                                        summaryVarsExpanded = false
                                        logicVarsExpanded = false
                                    },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons (Fixed at the bottom)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left side: File import/export and status message
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val safeName =
                                    report.name.lowercase().replace(
                                        Regex("[^a-z0-9]+"),
                                        "_",
                                    ).trim('_').ifBlank { "report_template" }
                                val defaultFileName = "${safeName}_template${report.outputFormat.extension}"
                                exportLauncher(content, defaultFileName)
                            },
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export Template...")
                        }

                        if (!isSystem) {
                            OutlinedButton(
                                onClick = {
                                    importLauncher()
                                },
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import Template...")
                            }
                        }

                        if (statusMessage != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(start = 4.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = statusMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Right side: Close/Cancel & Save Template
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(onClick = onDismiss) {
                            Text(if (isSystem) "Close" else "Cancel")
                        }
                        if (!isSystem) {
                            val hasChanges = content != report.templateContent
                            Button(
                                onClick = { onSave(content) },
                                enabled = content.isNotBlank() && hasChanges,
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Template")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBoilerplateConfirm) {
        AlertDialog(
            onDismissRequest = { showBoilerplateConfirm = false },
            title = { Text("Insert Boilerplate Template?") },
            text = {
                Text(
                    "This will replace the current template content with the default ${report.outputFormat.name} boilerplate. Are you sure?",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val boilerplate = StarterReportTemplates.getStarterTemplate(report.outputFormat)
                        textFieldValue = TextFieldValue(boilerplate, TextRange(boilerplate.length))
                        statusMessage = "Boilerplate template inserted."
                        showBoilerplateConfirm = false
                    },
                ) {
                    Text("Replace")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBoilerplateConfirm = false }) {
                    Text("Keep Current")
                }
            },
        )
    }
}
