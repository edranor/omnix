package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.LifecycleHookRegistry
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.core.utils.supportsLocalPlugins
import org.edranor.omnix.feature.reports.data.ReportsRepository
import org.edranor.omnix.feature.settings.presentation.CustomToolsIntent
import org.edranor.omnix.feature.settings.presentation.CustomToolsViewModel
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.uuid.ExperimentalUuidApi

internal fun resolveStandalonePluginDefaultDir(
    hook: ToolHook,
    defaultDir: String,
    compsDownloadsDir: String,
): String =
    if (hook == ToolHook.OMC_EXTRACTOR) {
        compsDownloadsDir.trim().ifEmpty { defaultDir.trim() }
    } else {
        defaultDir.trim()
    }

/**
 * Settings panel for managing external custom tools and built-in plugins.
 *
 * @param viewModel ViewModel orchestrating custom tools state.
 * @param onSelectFile Optional callback to open a native file picker when launching standalone plugins.
 * @param onSelectDirectory Optional callback to open a native directory picker when launching standalone plugins.
 * @param defaultDir Optional default directory seeded into standalone plugin file pickers.
 * @param compsDownloadsDir Optional default directory seeded into OMC converter plugin file pickers.
 */
@OptIn(ExperimentalUuidApi::class)
@Composable
fun CustomToolsSettingsPanel(
    viewModel: CustomToolsViewModel = koinViewModel(),
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    defaultDir: String = "",
    compsDownloadsDir: String = "",
) {
    val state = viewModel.state.collectAsState()
    val tools = state.value.tools
    var editingTool by remember { mutableStateOf<CustomTool?>(null) }
    var isEditing by remember { mutableStateOf(false) }
    var runningTool by remember { mutableStateOf<CustomTool?>(null) }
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
                FilledTonalButton(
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
            text =
                if (supportsLocalPlugins) {
                    "Configure external applications or websites that can be launched from item details."
                } else {
                    "Configure web search and URL links that can be launched from item details."
                },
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
                                val isStandalone = viewModel.isStandaloneRunnable(tool)
                                val contexts =
                                    buildList {
                                        if (tool.supportsItemContext && tool.showInTableContext) add("Table")
                                        if (tool.supportsItemContext && tool.showInRowMenu) add("Row")
                                        if (tool.supportsItemContext && tool.showInDetailContext) add("Detail")
                                    }
                                val contextText =
                                    when {
                                        isStandalone -> "Standalone (Run here)"
                                        !tool.supportsItemContext -> "Specialized hook"
                                        contexts.isNotEmpty() -> "Contexts: ${contexts.joinToString(", ")}"
                                        else -> "No contexts active"
                                    }
                                val categorySuffix =
                                    if (tool.categories.isNotEmpty()) {
                                        val labels =
                                            tool.categories.map { code ->
                                                state.value.availableCategories.find { it.code.equals(code, ignoreCase = true) }?.label ?: code
                                            }
                                        " • Categories: ${labels.joinToString(", ")}"
                                    } else {
                                        ""
                                    }
                                val shortcutSuffix =
                                    tool.shortcut?.takeIf { it.isNotBlank() }?.let { " • Shortcut: $it" } ?: ""
                                Text(
                                    text = "${tool.type}: ${tool.path} • Hook: ${LifecycleHookRegistry.getDisplayName(
                                        tool.hook,
                                    )} • $contextText$categorySuffix$shortcutSuffix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (supportsLocalPlugins && viewModel.isStandaloneRunnable(tool)) {
                                    FilledTonalButton(
                                        onClick = { runningTool = tool },
                                        modifier = Modifier.height(30.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Run", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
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

    val currentEditingTool = editingTool
    if (isEditing && currentEditingTool != null) {
        CustomToolEditorDialog(
            tool = currentEditingTool,
            availableCategories = state.value.availableCategories,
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

    val activeRunningTool = runningTool
    if (activeRunningTool != null) {
        RunPluginDialog(
            tool = activeRunningTool,
            description = viewModel.descriptionForTool(activeRunningTool),
            defaultDir =
                resolveStandalonePluginDefaultDir(
                    hook = activeRunningTool.hook,
                    defaultDir = defaultDir,
                    compsDownloadsDir = compsDownloadsDir,
                ),
            resolveInputFields = { viewModel.resolveInputFields(it) },
            onRunPlugin = { targetTool, fields, inputValues, rawJson ->
                viewModel.runStandalonePlugin(targetTool, fields, inputValues, rawJson)
            },
            onSelectFile = onSelectFile,
            onSelectDirectory = onSelectDirectory,
            onDismiss = { runningTool = null },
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

/**
 * Desktop dialog for creating or editing a custom external tool configuration.
 *
 * @param tool The custom tool instance being created or edited.
 * @param onDismiss Callback invoked when dismissing or canceling the dialog.
 * @param onSave Callback invoked with the updated tool configuration upon saving.
 * @param supportsPlugins Whether host platform supports local executable plugins.
 * @param availableCategories Category options available in the "Applies to Categories" selector.
 */
@Composable
fun CustomToolEditorDialog(
    tool: CustomTool,
    onDismiss: () -> Unit,
    onSave: (CustomTool) -> Unit,
    supportsPlugins: Boolean = supportsLocalPlugins,
    availableCategories: List<org.edranor.omnix.feature.settings.presentation.ToolCategoryOption> =
        org.edranor.omnix.feature.settings.presentation.DEFAULT_TOOL_CATEGORY_OPTIONS,
) {
    val isNew = tool.name == "New Tool"
    val allowedTypes =
        remember(tool.type, supportsPlugins) {
            if (supportsPlugins) {
                CustomToolType.entries
            } else {
                listOf(tool.type, CustomToolType.WEB_URL).distinct()
            }
        }

    var name by remember { mutableStateOf(tool.name) }
    var type by remember {
        mutableStateOf(
            if (!supportsPlugins && isNew) CustomToolType.WEB_URL else tool.type,
        )
    }
    var hook by remember { mutableStateOf(tool.hook) }
    var path by remember { mutableStateOf(tool.path) }
    var arguments by remember { mutableStateOf(TextFieldValue(tool.arguments)) }
    var showInTableContext by remember { mutableStateOf(tool.showInTableContext) }
    var showInRowMenu by remember { mutableStateOf(tool.showInRowMenu) }
    var showInDetailContext by remember { mutableStateOf(tool.showInDetailContext) }
    var selectedCategories by remember {
        mutableStateOf(
            tool.categories.map { it.trim().lowercase().removePrefix("cat_") }.filter { it.isNotEmpty() }.toSet(),
        )
    }
    var shortcutText by remember { mutableStateOf(tool.shortcut.orEmpty()) }

    var expanded by remember { mutableStateOf(false) }
    var hookExpanded by remember { mutableStateOf(false) }
    var categoriesExpanded by remember { mutableStateOf(false) }

    val categoryOptions =
        remember(availableCategories, selectedCategories) {
            val map = LinkedHashMap<String, org.edranor.omnix.feature.settings.presentation.ToolCategoryOption>()
            availableCategories.forEach { map[it.code] = it }
            selectedCategories.forEach { code ->
                if (code !in map) {
                    map[code] =
                        org.edranor.omnix.feature.settings.presentation.ToolCategoryOption(
                            code = code,
                            label = code.replaceFirstChar { it.uppercase() },
                        )
                }
            }
            map.values.toList()
        }
    val categoriesSummary =
        remember(selectedCategories, categoryOptions) {
            if (selectedCategories.isEmpty()) {
                "All Categories"
            } else {
                categoryOptions
                    .filter { it.code in selectedCategories }
                    .joinToString(", ") { it.label }
            }
        }

    val showItemContexts =
        hook != ToolHook.OMC_EXTRACTOR &&
            hook != ToolHook.REPORT_EXPORTER &&
            hook != ToolHook.BASELINE_EXTRACTOR
    val normalizedShortcut =
        remember(shortcutText) {
            org.edranor.omnix.ui.navigation.ToolShortcutParser.normalize(shortcutText)
        }
    val shortcutConflictWarning =
        remember(normalizedShortcut) {
            org.edranor.omnix.ui.navigation.ToolShortcutParser.conflictWarning(normalizedShortcut)
        }
    val isShortcutInvalid = showItemContexts && shortcutText.isNotBlank() && normalizedShortcut == null
    val isSaveEnabled = name.isNotBlank() && path.isNotBlank() && !isShortcutInvalid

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
                    .widthIn(min = 600.dp, max = 740.dp)
                    .fillMaxWidth(0.65f)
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
                        text = if (isNew) "Add Tool" else "Edit Tool",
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
                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable Body
                Column(
                    modifier =
                        Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DesktopFormField(
                        label = "Name",
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "e.g. Google Search",
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            DesktopDropdownField(
                                label = "Tool Type",
                                value = type.name,
                                expanded = expanded,
                                onExpandedChange = { expanded = it },
                            ) {
                                allowedTypes.forEach { t ->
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

                        Box(modifier = Modifier.weight(1f)) {
                            DesktopDropdownField(
                                label = "Lifecycle Hook",
                                value = LifecycleHookRegistry.getDisplayName(hook),
                                expanded = hookExpanded,
                                onExpandedChange = { hookExpanded = it },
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
                    }

                    val hookDesc = LifecycleHookRegistry.getDescription(hook)
                    if (!hookDesc.isNullOrBlank() && hook != ToolHook.MANUAL) {
                        Text(
                            text = hookDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp),
                        )
                    }

                    DesktopFormField(
                        label = if (type == CustomToolType.WEB_URL) "Base URL" else "Executable Path",
                        value = path,
                        onValueChange = { path = it },
                        placeholder = if (type == CustomToolType.WEB_URL) "https://www.google.com/search" else "/usr/bin/tool",
                    )

                    if (type == CustomToolType.LOCAL_PLUGIN) {
                        Text(
                            text = "Relative paths automatically resolve to Documents/Omnix/Config/Plugins/",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp),
                        )
                    }

                    DesktopFormField(
                        label = if (type == CustomToolType.WEB_URL) "Query String / Suffix" else "Arguments",
                        value = arguments,
                        onValueChange = { arguments = it },
                        placeholder = if (type == CustomToolType.WEB_URL) "?q={reference_item.title}" else "--input {reference_item.id}",
                    )

                    // Insert Placeholder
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
                        OutlinedButton(
                            onClick = { placeholdersMenuExpanded = true },
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Insert Placeholder", style = MaterialTheme.typography.labelSmall)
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
                                        val newText =
                                            currentText.substring(0, cursorPosition) + p + currentText.substring(cursorPosition)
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

                    // Visibility Contexts (only for tools operating on catalog/inventory items)
                    val hookSupportsItemContext =
                        hook != ToolHook.OMC_EXTRACTOR &&
                            hook != ToolHook.REPORT_EXPORTER &&
                            hook != ToolHook.BASELINE_EXTRACTOR
                    if (hookSupportsItemContext) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Visibility Contexts",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier =
                                        Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { showInTableContext = !showInTableContext }
                                            .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = showInTableContext,
                                        onCheckedChange = { showInTableContext = it },
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Table / List Context", style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(
                                    modifier =
                                        Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { showInRowMenu = !showInRowMenu }
                                            .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = showInRowMenu,
                                        onCheckedChange = { showInRowMenu = it },
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Row Context", style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(
                                    modifier =
                                        Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { showInDetailContext = !showInDetailContext }
                                            .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = showInDetailContext,
                                        onCheckedChange = { showInDetailContext = it },
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Detail Context", style = MaterialTheme.typography.bodyMedium)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            DesktopDropdownField(
                                label = "Applies to Categories",
                                value = categoriesSummary,
                                expanded = categoriesExpanded,
                                onExpandedChange = { categoriesExpanded = it },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = selectedCategories.isEmpty(),
                                                onCheckedChange = null,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("All Categories")
                                        }
                                    },
                                    onClick = {
                                        selectedCategories = emptySet()
                                    },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                categoryOptions.forEach { option ->
                                    val isChecked = option.code in selectedCategories
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = null,
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(option.label)
                                            }
                                        },
                                        onClick = {
                                            selectedCategories =
                                                if (isChecked) {
                                                    selectedCategories - option.code
                                                } else {
                                                    selectedCategories + option.code
                                                }
                                        },
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            DesktopFormField(
                                label = "Keyboard Shortcut (Optional)",
                                value = shortcutText,
                                onValueChange = { shortcutText = it },
                                placeholder = "e.g. Alt+B, Ctrl+Shift+G, F8 (Alt+O is Open in Browser)",
                            )
                            if (isShortcutInvalid) {
                                Text(
                                    text = "Use a modifier + key (e.g. Alt+B, Ctrl+Shift+G) or a function key (F1–F12).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            } else if (shortcutConflictWarning != null) {
                                Text(
                                    text = shortcutConflictWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            } else if (normalizedShortcut != null) {
                                Text(
                                    text = "Triggers with: $normalizedShortcut",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    } else {
                        Text(
                            text =
                                if (hook == ToolHook.OMC_EXTRACTOR) {
                                    "This plugin runs standalone via the Run button in Settings > Tools (not from item context menus)."
                                } else {
                                    "This plugin is invoked automatically by its specialized hook (not from item context menus)."
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(16.dp))

                // Pinned Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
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
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val saveItemContexts =
                                hook != ToolHook.OMC_EXTRACTOR &&
                                    hook != ToolHook.REPORT_EXPORTER &&
                                    hook != ToolHook.BASELINE_EXTRACTOR
                            onSave(
                                tool.copy(
                                    name = name,
                                    type = type,
                                    path = path,
                                    arguments = arguments.text,
                                    showInRowMenu = if (saveItemContexts) showInRowMenu else false,
                                    showInTableContext = if (saveItemContexts) showInTableContext else false,
                                    showInDetailContext = if (saveItemContexts) showInDetailContext else false,
                                    hook = hook,
                                    categories = if (saveItemContexts) selectedCategories.sorted() else emptyList(),
                                    shortcut = if (saveItemContexts) normalizedShortcut else null,
                                ),
                            )
                        },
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
                    .widthIn(min = 600.dp, max = 740.dp)
                    .fillMaxWidth(0.65f)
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
                        text = "Bundled Plugin Library",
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
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Official plugins bundled with Omnix. Click Enable to activate a plugin in your tools menu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Body
                Column(
                    modifier =
                        Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                        },
                                ),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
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
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (isInstalled) {
                                        Text(
                                            text = "Active",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    } else {
                                        Button(
                                            onClick = { onInstall(plugin) },
                                            modifier = Modifier.height(30.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        ) {
                                            Text("Enable", style = MaterialTheme.typography.labelSmall)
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

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(16.dp))

                // Pinned Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onRestoreFiles,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    ) {
                        Text("Restore Default Files", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    ) {
                        Text("Close", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
