package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.LifecycleHookRegistry
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.feature.reports.data.ReportsRepository
import org.edranor.omnix.feature.settings.presentation.CustomToolsIntent
import org.edranor.omnix.feature.settings.presentation.CustomToolsViewModel
import org.edranor.omnix.ui.components.TooltipIconButton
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
                        Icon(Icons.Outlined.Extension, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Plugin Library")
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = "No tools configured.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    tools.forEachIndexed { index, tool ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                thickness = 1.dp,
                            )
                        }
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = tool.name, style = MaterialTheme.typography.titleSmall)
                                val contexts =
                                    buildList {
                                        if (tool.showInTableContext) add("Table")
                                        if (tool.showInRowMenu) add("Row")
                                        if (tool.showInDetailContext) add("Detail")
                                    }
                                val contextText =
                                    if (contexts.isNotEmpty()) {
                                        "Contexts: ${contexts.joinToString(", ")}"
                                    } else {
                                        "No contexts active"
                                    }
                                Text(
                                    text = "${tool.type}: ${tool.path} • Hook: ${LifecycleHookRegistry.getDisplayName(
                                        tool.hook,
                                    )} • $contextText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TooltipIconButton(
                                    text = "Edit tool",
                                    onClick = {
                                        editingTool = tool
                                        isEditing = true
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                                }
                                TooltipIconButton(
                                    text = "Delete tool",
                                    onClick = { viewModel.processIntent(CustomToolsIntent.RemoveTool(tool.id)) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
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
    var showInTableContext by remember { mutableStateOf(tool.showInTableContext) }
    var showInRowMenu by remember { mutableStateOf(tool.showInRowMenu) }
    var showInDetailContext by remember { mutableStateOf(tool.showInDetailContext) }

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

                Text(
                    text = "Visibility Contexts",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { showInTableContext = !showInTableContext },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = showInTableContext,
                        onCheckedChange = { showInTableContext = it },
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Table / List Context")
                }

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { showInRowMenu = !showInRowMenu },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = showInRowMenu,
                        onCheckedChange = { showInRowMenu = it },
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Row Context")
                }

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { showInDetailContext = !showInDetailContext },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = showInDetailContext,
                        onCheckedChange = { showInDetailContext = it },
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Detail Context")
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
                        TooltipIconButton(
                            text = "Insert placeholder variable",
                            onClick = { placeholdersMenuExpanded = true },
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Insert placeholder variable",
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
                            showInTableContext = showInTableContext,
                            showInDetailContext = showInDetailContext,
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
 * @param modifier The layout modifier for this section.
 * @param reportsRepository Injected repository for querying and associating report triggers.
 */
@Composable
fun AutomatedReportTriggersSection(
    modifier: Modifier = Modifier,
    reportsRepository: ReportsRepository = koinInject(),
) {
    org.edranor.omnix.feature.settings.ui.tabs.SettingsReportTriggersTab(
        modifier = modifier,
        reportsRepository = reportsRepository,
    )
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
        title = { Text("Bundled Plugin Library") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Official plugins bundled with Omnix. Click Enable to activate a plugin in your tools menu.",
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
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    Button(
                                        onClick = { onInstall(plugin) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    ) {
                                        Text("Enable")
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
                Text("Restore Default Files")
            }
        },
    )
}
