package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.LifecycleHookRegistry
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.feature.reports.data.ReportsRepository
import org.edranor.omnix.feature.reports.domain.ReportTriggerEvents
import org.edranor.omnix.feature.settings.presentation.CustomToolsIntent
import org.edranor.omnix.feature.settings.presentation.CustomToolsViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.uuid.ExperimentalUuidApi

/**
 * Settings panel for managing external custom tools, built-in plugins, and Google Gemini AI integration.
 *
 * @param geminiApiKey Current Google Gemini API key.
 * @param onUpdateGeminiApiKey Callback invoked when the user modifies the Gemini API key.
 * @param viewModel ViewModel orchestrating custom tools state.
 */
@OptIn(ExperimentalUuidApi::class)
@Composable
fun CustomToolsSettingsPanel(
    geminiApiKey: String = "",
    onUpdateGeminiApiKey: (String) -> Unit = {},
    viewModel: CustomToolsViewModel = koinViewModel(),
) {
    val state = viewModel.state.collectAsState()
    val tools = state.value.tools
    var editingTool by remember { mutableStateOf<CustomTool?>(null) }
    var isEditing by remember { mutableStateOf(false) }
    var showBuiltInDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Google Gemini AI Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Google Gemini AI Integration",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                Text(
                    text = "API Key",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
                OutlinedTextField(
                    value = geminiApiKey,
                    onValueChange = onUpdateGeminiApiKey,
                    placeholder = { Text("Enter Google Gemini API Key") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
                Text(
                    text = "Used for stamp identification and catalog lookup. Obtain a free key at https://aistudio.google.com",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "External Tools",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.value.availableBuiltInPlugins.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showBuiltInDialog = true },
                    ) {
                        Text("Install Built-in Plugin")
                    }
                }
                Button(
                    onClick = {
                        editingTool = CustomTool.createNew()
                        isEditing = true
                    },
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Tool")
                }
            }
        }

        state.value.extractionMessage?.let { msg ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { viewModel.processIntent(CustomToolsIntent.ClearExtractionMessage) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Dismiss")
                    }
                }
            }
        }

        Text(
            text = "Configure external applications or websites that can be launched from item details.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (tools.isEmpty()) {
            Text(
                text = "No tools configured.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        } else {
            tools.forEach { tool ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = tool.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${tool.type}: ${tool.path} • Hook: ${LifecycleHookRegistry.getDisplayName(tool.hook)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                editingTool = tool
                                isEditing = true
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { viewModel.processIntent(CustomToolsIntent.RemoveTool(tool.id)) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        AutomatedReportTriggersSection()
    }

    if (isEditing && editingTool != null) {
        CustomToolEditorDialog(
            tool = editingTool!!,
            onDismiss = { isEditing = false },
            onSave = { updatedTool ->
                val exists = tools.any { it.id == updatedTool.id }
                if (exists) {
                    viewModel.processIntent(CustomToolsIntent.UpdateTool(updatedTool))
                } else {
                    viewModel.processIntent(CustomToolsIntent.AddTool(updatedTool))
                }
                isEditing = false
            },
        )
    }

    if (showBuiltInDialog) {
        BuiltInPluginsDialog(
            availablePlugins = state.value.availableBuiltInPlugins,
            configuredTools = state.value.tools,
            onInstall = { plugin ->
                viewModel.processIntent(CustomToolsIntent.InstallBuiltInPlugin(plugin))
            },
            onRestoreFiles = {
                viewModel.processIntent(CustomToolsIntent.ExtractPlugins(overwrite = true))
            },
            onDismiss = { showBuiltInDialog = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomToolEditorDialog(
    tool: CustomTool,
    onDismiss: () -> Unit,
    onSave: (CustomTool) -> Unit,
) {
    var name by remember { mutableStateOf(tool.name) }
    var type by remember { mutableStateOf(tool.type) }
    var hook by remember { mutableStateOf(tool.hook) }
    var path by remember { mutableStateOf(tool.path) }
    var arguments by remember { mutableStateOf(TextFieldValue(tool.arguments)) }
    var showInRowMenu by remember { mutableStateOf(tool.showInRowMenu) }

    var expanded by remember { mutableStateOf(false) }
    var hookExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (tool.name == "New Tool") "Add Tool" else "Edit Tool") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                )

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                ) {
                    OutlinedTextField(
                        value = type.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tool Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        CustomToolType.values().forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.name) },
                                onClick = {
                                    type = t
                                    expanded = false
                                },
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = hookExpanded,
                    onExpandedChange = { hookExpanded = !hookExpanded },
                ) {
                    OutlinedTextField(
                        value = LifecycleHookRegistry.getDisplayName(hook),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Lifecycle Hook") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = hookExpanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = hookExpanded,
                        onDismissRequest = { hookExpanded = false },
                    ) {
                        ToolHook.entries.forEach { h ->
                            DropdownMenuItem(
                                text = { Text(LifecycleHookRegistry.getDisplayName(h)) },
                                onClick = {
                                    hook = h
                                    hookExpanded = false
                                },
                            )
                        }
                    }
                }
                val hookDesc = LifecycleHookRegistry.getDescription(hook)
                if (!hookDesc.isNullOrBlank() && hook != ToolHook.MANUAL) {
                    Text(
                        hookDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 4.dp),
                    )
                }

                OutlinedTextField(
                    value = path,
                    onValueChange = { path = it },
                    label = { Text(if (type == CustomToolType.WEB_URL) "Base URL" else "Executable Path") },
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = arguments,
                    onValueChange = { arguments = it },
                    label = { Text(if (type == CustomToolType.WEB_URL) "Query String / Suffix" else "Arguments") },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (type == CustomToolType.LOCAL_PLUGIN) {
                    Text(
                        "Relative paths automatically resolve to Documents/Omnix/Config/Plugins/",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 8.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = showInRowMenu,
                        onCheckedChange = { showInRowMenu = it },
                    )
                    Text("Show in Row Context Menu")
                }

                var placeholdersMenuExpanded by remember { mutableStateOf(false) }
                val placeholders =
                    listOf(
                        "{reference_item.id}",
                        "{reference_item.title}",
                        "{reference_item.catalog_code}",
                        "{reference_item.issue_year}",
                        "{reference_item.issue_date}",
                        "{reference_item.face_value}",
                        "{country.id}",
                        "{country.code}",
                        "{country.name}",
                        "{country.short_name}",
                        "{country.display_name}",
                        "{category.id}",
                        "{category.code}",
                        "{category.name}",
                        "{denomination.id}",
                        "{denomination.name}",
                        "{denomination.symbol}",
                        "{data_source.id}",
                        "{data_source.code}",
                        "{publisher.code}",
                        "{reference_item.details.KEY}",
                    )

                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Insert Placeholder",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IconButton(onClick = { placeholdersMenuExpanded = true }) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Placeholders",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = placeholdersMenuExpanded,
                        onDismissRequest = { placeholdersMenuExpanded = false },
                    ) {
                        placeholders.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p, style = MaterialTheme.typography.bodyMedium) },
                                onClick = {
                                    val currentText = arguments.text
                                    val cursorPosition = arguments.selection.start
                                    val newText = currentText.substring(0, cursorPosition) + p + currentText.substring(cursorPosition)
                                    arguments =
                                        arguments.copy(
                                            text = newText,
                                            selection = androidx.compose.ui.text.TextRange(cursorPosition + p.length),
                                        )
                                    placeholdersMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        tool.copy(
                            name = name,
                            type = type,
                            path = path,
                            arguments = arguments.text,
                            showInRowMenu = showInRowMenu,
                            hook = hook,
                        ),
                    )
                },
                enabled = name.isNotBlank() && path.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

/**
 * Settings section for managing automated report triggers mapped to application lifecycle events.
 *
 * @param reportsRepository Injected repository for querying and associating report triggers.
 */
@Composable
fun AutomatedReportTriggersSection(reportsRepository: ReportsRepository = koinInject()) {
    val allReports by reportsRepository.getAllReportDefinitions().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var attachingEventId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Automated Report Triggers",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Configure reports to automatically run when domain events occur. Each event can trigger multiple reports.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ReportTriggerEvents.ALL.forEach { eventDef ->
            val matchingReports = allReports.filter { it.triggerEvents.contains(eventDef.id) }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = eventDef.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = eventDef.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = { attachingEventId = eventDef.id },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add Report", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Report", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (matchingReports.isEmpty()) {
                        Text(
                            text = "No reports configured for this event.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    } else {
                        matchingReports.forEach { report ->
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "▶",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = report.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            val newEvents = report.triggerEvents - eventDef.id
                                            reportsRepository.setTriggerEventsForReport(report.id, newEvents)
                                        }
                                    },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Remove from event",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (attachingEventId != null) {
        val targetEventId = attachingEventId!!
        val availableReports = allReports.filter { !it.triggerEvents.contains(targetEventId) }
        AlertDialog(
            onDismissRequest = { attachingEventId = null },
            title = { Text("Select Report to Trigger") },
            text = {
                if (availableReports.isEmpty()) {
                    Text("All reports are already configured for this event.")
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        availableReports.forEach { report ->
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        val newEvents = report.triggerEvents + targetEventId
                                        reportsRepository.setTriggerEventsForReport(report.id, newEvents)
                                        attachingEventId = null
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    report.name,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { attachingEventId = null }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun BuiltInPluginsDialog(
    availablePlugins: List<org.edranor.omnix.core.domain.tools.BuiltInPluginDefinition>,
    configuredTools: List<CustomTool>,
    onInstall: (org.edranor.omnix.core.domain.tools.BuiltInPluginDefinition) -> Unit,
    onRestoreFiles: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Install Built-in Plugins") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "The following core plugins are bundled directly with Omnix. Click Install to activate them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                availablePlugins.forEach { plugin ->
                    val isInstalled =
                        configuredTools.any {
                            it.id == plugin.id || (it.name == plugin.name && it.arguments == plugin.arguments)
                        }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    if (isInstalled) {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                            ),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = plugin.name,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                if (isInstalled) {
                                    Text(
                                        text = "Installed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    Button(
                                        onClick = { onInstall(plugin) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    ) {
                                        Text("Install")
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = plugin.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Hook: ${LifecycleHookRegistry.getDisplayName(plugin.hook)} • Script: ${plugin.arguments}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = {
            TextButton(onClick = onRestoreFiles) {
                Text("Restore Plugin Files")
            }
        },
    )
}
