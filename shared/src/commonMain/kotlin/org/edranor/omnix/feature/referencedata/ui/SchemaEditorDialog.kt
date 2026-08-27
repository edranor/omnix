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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.edranor.omnix.theme.Dimens
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * A dialog component providing a dual-mode (Visual and JSON) interface to edit Category Schemas.
 * The schema defines how the dynamic data for a specific collectible category is validated and rendered.
 *
 * @param initialSchema The starting JSON representation of the schema.
 * @param categoryName The name of the category being edited (used for file exports).
 * @param onDismiss Callback invoked when the user cancels or closes the dialog.
 * @param onSave Callback invoked with the updated JSON schema when the user confirms their changes.
 * @param onDiscoverFields Optional callback invoked to automatically discover and extract new fields from existing catalog items.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemaEditorDialog(
    initialSchema: String,
    categoryName: String = "category",
    onDismiss: () -> Unit,
    onSave: (schema: String) -> Unit,
    onDiscoverFields: (suspend (currentSchema: String) -> String)? = null,
) {
    val viewModel = org.koin.compose.koinInject<org.edranor.omnix.feature.referencedata.presentation.SchemaEditorViewModel>()
    val externalToolsLauncher = remember { org.edranor.omnix.core.utils.ExternalToolsLauncher() }
    val editorPath by viewModel.editorPath.collectAsState(initial = "")
    val templatesPath by viewModel.templatesPath.collectAsState(initial = "")
    val editorDocumentsLocation by viewModel.editorDocumentsLocation.collectAsState(initial = "")

    val dbNameFull by viewModel.activeDatabaseName.collectAsState(initial = "omnix.db")
    val dbName = dbNameFull.removeSuffix(".db")
    val timestamp = org.edranor.omnix.core.utils.getFormattedTimestamp()
    val defaultFileName = "${dbName}_schema_${categoryName.replace(" ", "_")}_$timestamp.json".lowercase()

    var isJsonMode by remember { mutableStateOf(false) }
    var isExternalEditorMode by remember { mutableStateOf(false) }
    val prettyJson = remember { Json { prettyPrint = true } }
    val jsonParser = remember { Json { ignoreUnknownKeys = true } }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // JSON Tab State
    var jsonSchema by remember { mutableStateOf(if (initialSchema.isBlank()) "[]" else initialSchema) }
    var jsonError by remember { mutableStateOf<String?>(null) }

    // Visual Tab State
    var fields by remember { mutableStateOf<List<DynamicFieldModel>>(emptyList()) }
    var staticAvailable by remember { mutableStateOf<List<String>>(emptyList()) }
    var staticTable by remember { mutableStateOf<List<String>>(emptyList()) }
    var staticCard by remember { mutableStateOf<List<String>>(emptyList()) }
    var staticIgnored by remember { mutableStateOf<List<String>>(emptyList()) }
    var staticDetails by remember { mutableStateOf<List<String>?>(null) }
    var staticEditor by remember { mutableStateOf<List<String>?>(null) }
    var jsonToVisualParsed by remember { mutableStateOf(false) }
    var isSortedAlphabetically by remember { mutableStateOf(false) }

    fun updateSections(currentFields: List<DynamicFieldModel>): List<DynamicFieldModel> {
        val newFields = currentFields.toMutableList()
        var currentSection = newFields.firstOrNull { it.type == "section" }?.name ?: "other"
        for (i in newFields.indices) {
            if (newFields[i].type == "section") {
                currentSection = newFields[i].name
            } else if (newFields[i].type != "spacer") {
                if (newFields[i].section != currentSection) {
                    newFields[i] = newFields[i].copy(section = currentSection)
                }
            }
        }
        return newFields
    }

    // Parse JSON into Visual State
    fun parseJsonToState() {
        try {
            val schemaArr = Json.parseToJsonElement(if (jsonSchema.isBlank()) "[]" else jsonSchema).jsonArray

            val parsedFields =
                try {
                    jsonParser.decodeFromJsonElement(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        schemaArr,
                    )
                } catch (e: Exception) {
                    emptyList()
                }

            val mappedFields =
                parsedFields.map { fieldDef ->
                    DynamicFieldModel(
                        name = fieldDef.name,
                        label = fieldDef.label ?: "",
                        type = fieldDef.type,
                        regex = fieldDef.regex,
                        allowedValues = fieldDef.allowed_values?.joinToString(", ") ?: "",
                        importAliases = fieldDef.import_aliases?.joinToString(", ") ?: "",
                        isIgnored = fieldDef.visibility.ignored,
                        inLists = fieldDef.visibility.in_lists,
                        inInventory = fieldDef.visibility.in_inventory,
                        inDetails = fieldDef.visibility.in_details,
                        inEditor = fieldDef.visibility.in_editor,
                        editorWidth = fieldDef.visibility.editor_width,
                        template = fieldDef.template ?: "",
                        autocomplete = fieldDef.autocomplete,
                        readOnly = fieldDef.read_only,
                        required = fieldDef.required,
                        wrap = fieldDef.wrap,
                        section = fieldDef.section ?: "other",
                    )
                }

            fields = updateSections(mappedFields)
            jsonError = null
            jsonToVisualParsed = true
        } catch (e: Exception) {
            jsonError = "Invalid JSON: ${e.message}"
            jsonToVisualParsed = false
        }
    }

    // Apply Visual State to JSON
    fun applyStateToJson(): Boolean {
        // Validate schema: check for duplicate field names
        val names = fields.filter { it.type != "spacer" }.map { it.name.lowercase() }
        if (names.size != names.distinct().size) {
            val duplicates = names.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
            jsonError = "Validation Error: Duplicate field names found: ${duplicates.joinToString(", ")}"
            isJsonMode = false
            return false
        }

        val fieldDefs =
            fields.map { field ->
                org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                    name = field.name,
                    label = field.label.takeIf { it.isNotBlank() },
                    type = field.type,
                    template = field.template.takeIf { it.isNotBlank() },
                    regex = field.regex?.takeIf { it.isNotBlank() },
                    allowed_values =
                        field.allowedValues
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .takeIf { it.isNotEmpty() },
                    autocomplete = field.autocomplete,
                    import_aliases =
                        field.importAliases
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .takeIf { it.isNotEmpty() },
                    read_only = field.readOnly,
                    required = field.required,
                    wrap = field.wrap,
                    visibility =
                        org.edranor.omnix.feature.catalog.domain.FieldVisibility(
                            ignored = field.isIgnored,
                            in_lists = field.inLists,
                            in_inventory_raw = field.inInventory,
                            in_details = field.inDetails,
                            in_editor = field.inEditor,
                            editor_width = field.editorWidth,
                        ),
                    section = if (field.type == "section" || field.type == "spacer") null else field.section,
                )
            }

        jsonSchema =
            prettyJson.encodeToString(kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()), fieldDefs)
        jsonError = null
        return true
    }

    LaunchedEffect(Unit) {
        parseJsonToState()
    }

    var showDiscardPrompt by remember { mutableStateOf(false) }

    fun cleanUpTempFile() {
        val tempDir = editorDocumentsLocation.ifBlank { externalToolsLauncher.getDefaultEditorTempDir() }
        val tempFile = "omnix_temp_schema_${categoryName.replace(" ", "_")}.json"
        externalToolsLauncher.deleteFile(tempDir, tempFile)
    }

    fun handleDismiss() {
        if (!isJsonMode) {
            if (!applyStateToJson()) return
        }
        val original = if (initialSchema.isBlank()) "[]" else initialSchema
        val current = if (jsonSchema.isBlank()) "[]" else jsonSchema

        // Basic naive check (can be improved, but usually enough to catch user typing)
        if (current != original && current != "[]") {
            showDiscardPrompt = true
        } else {
            cleanUpTempFile()
            onDismiss()
        }
    }

    if (showDiscardPrompt) {
        AlertDialog(
            onDismissRequest = { showDiscardPrompt = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes in the schema. Are you sure you want to discard them?") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardPrompt = false
                    cleanUpTempFile()
                    onDismiss()
                }) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardPrompt = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    Dialog(
        onDismissRequest = { handleDismiss() },
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(1f),
            shape = androidx.compose.ui.graphics.RectangleShape,
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Manage Schema", style = MaterialTheme.typography.headlineMedium)
                        val exportSchema =
                            rememberSchemaExportLauncher { success ->
                                scope.launch {
                                    if (success) {
                                        snackbarHostState.showSnackbar("Schema exported successfully")
                                    } else {
                                        snackbarHostState.showSnackbar("Schema export cancelled")
                                    }
                                }
                            }
                        val importSchema =
                            rememberSchemaImportLauncher { content ->
                                if (content != null) {
                                    jsonSchema = content
                                    parseJsonToState()
                                    if (jsonError == null) {
                                        isJsonMode = false
                                        scope.launch { snackbarHostState.showSnackbar("Schema imported successfully") }
                                    } else {
                                        isJsonMode = true
                                        scope.launch { snackbarHostState.showSnackbar("Schema imported with errors") }
                                    }
                                } else {
                                    scope.launch { snackbarHostState.showSnackbar("Schema import cancelled") }
                                }
                            }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!isJsonMode && jsonToVisualParsed) {
                                IconButtonWithTooltip(
                                    onClick = { isSortedAlphabetically = !isSortedAlphabetically },
                                    icon =
                                        if (isSortedAlphabetically) {
                                            androidx.compose.material.icons.Icons.Outlined.FormatListNumbered
                                        } else {
                                            androidx.compose.material.icons.Icons.Outlined.SortByAlpha
                                        },
                                    tooltip = if (isSortedAlphabetically) "Sort by Position (1-9)" else "Sort Alphabetically (A-Z)",
                                    contentDescription = "Toggle Sort Order",
                                )
                            }
                            IconButtonWithTooltip(
                                onClick = {
                                    if (!isJsonMode) {
                                        if (!applyStateToJson()) return@IconButtonWithTooltip
                                    }
                                    exportSchema(jsonSchema, defaultFileName)
                                },
                                icon = Icons.Outlined.Download,
                                tooltip = "Export schema to file",
                                contentDescription = "Export Schema",
                            )
                            IconButtonWithTooltip(
                                onClick = { importSchema() },
                                icon = Icons.Outlined.Upload,
                                tooltip = "Import schema from file",
                                contentDescription = "Import Schema",
                            )
                            IconButtonWithTooltip(
                                onClick = {
                                    if (isExternalEditorMode) {
                                        // Load from external editor, fallback to visual
                                        val tempDir = editorDocumentsLocation.ifBlank { externalToolsLauncher.getDefaultEditorTempDir() }
                                        val tempFile = "omnix_temp_schema_${categoryName.replace(" ", "_")}.json"
                                        val content = externalToolsLauncher.readTextFile(tempDir, tempFile)
                                        if (content != null) {
                                            jsonSchema = content
                                            parseJsonToState()
                                        }
                                        isExternalEditorMode = false
                                    } else if (isJsonMode) {
                                        parseJsonToState()
                                        if (jsonError == null) isJsonMode = false
                                    } else {
                                        if (applyStateToJson()) {
                                            // Try external editor first
                                            if (editorPath.isNotBlank()) {
                                                val tempDir = editorDocumentsLocation.ifBlank { externalToolsLauncher.getDefaultEditorTempDir() }
                                                val tempFile = "omnix_temp_schema_${categoryName.replace(" ", "_")}.json"
                                                externalToolsLauncher.writeTextFile(tempDir, tempFile, jsonSchema)
                                                val fullPath = if (tempDir.endsWith("/") || tempDir.endsWith("\\")) "$tempDir$tempFile" else "$tempDir/$tempFile"
                                                val launched = externalToolsLauncher.launchTextEditor(editorPath, fullPath)
                                                if (launched) {
                                                    isExternalEditorMode = true
                                                } else {
                                                    isJsonMode = true
                                                }
                                            } else {
                                                isJsonMode = true
                                            }
                                        }
                                    }
                                },
                                icon = if (isExternalEditorMode || isJsonMode) Icons.Outlined.Edit else Icons.Outlined.Code,
                                tooltip =
                                    if (isExternalEditorMode) {
                                        "Sync from external editor and return to visual mode"
                                    } else if (isJsonMode) {
                                        "Switch to visual editor"
                                    } else {
                                        "Edit in external/JSON editor"
                                    },
                                contentDescription = "Toggle Mode",
                            )
                            IconButtonWithTooltip(
                                onClick = { handleDismiss() },
                                icon = androidx.compose.material.icons.Icons.Outlined.Close,
                                tooltip = "Close",
                                contentDescription = "Close",
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                    Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                    jsonError?.let { error ->
                        Text(error, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        if (!isJsonMode && jsonToVisualParsed) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                ) {
                                    val listState = rememberLazyListState()
                                    val displayFields =
                                        if (isSortedAlphabetically) {
                                            fields.sortedBy { it.name.lowercase() }
                                        } else {
                                            val activeFields = fields.filter { !it.isIgnored }
                                            val ignored = fields.filter { it.isIgnored }.sortedBy { it.name.lowercase() }
                                            activeFields + ignored
                                        }

                                    val reorderableState =
                                        rememberReorderableLazyListState(listState) { from, to ->
                                            val fromKey = from.key as? Long
                                            val toKey = to.key as? Long
                                            if (fromKey != null && toKey != null) {
                                                val newFields = fields.toMutableList()
                                                val fromIdx = newFields.indexOfFirst { it.id == fromKey }
                                                val toIdx = newFields.indexOfFirst { it.id == toKey }
                                                if (fromIdx != -1 && toIdx != -1) {
                                                    newFields.add(toIdx, newFields.removeAt(fromIdx))
                                                    fields = updateSections(newFields)
                                                }
                                            }
                                        }

                                    val sectionListState = rememberLazyListState()
                                    val sectionReorderableState =
                                        rememberReorderableLazyListState(sectionListState) { from, to ->
                                            val fromKey = from.key as? Long
                                            val toKey = to.key as? Long
                                            if (fromKey != null && toKey != null) {
                                                val newFields = fields.toMutableList()
                                                val fromIdx = newFields.indexOfFirst { it.id == fromKey }
                                                val toIdx = newFields.indexOfFirst { it.id == toKey }
                                                if (fromIdx != -1 && toIdx != -1) {
                                                    newFields.add(toIdx, newFields.removeAt(fromIdx))
                                                    fields = updateSections(newFields)
                                                }
                                            }
                                        }

                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = Dimens.paddingMedium),
                                    ) {
                                        item {
                                            var isPaletteExpanded by remember { mutableStateOf(false) }
                                            var isSectionsExpanded by remember { mutableStateOf(false) }
                                            val missingFixedFields =
                                                org.edranor.omnix.feature.catalog.domain.FixedFields.ALL.filter { fixedName ->
                                                    fields.none { it.name == fixedName }
                                                }

                                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium)) {
                                                @OptIn(ExperimentalLayoutApi::class)
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                                                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            fields =
                                                                updateSections(
                                                                    listOf(
                                                                        DynamicFieldModel(name = "New_Field_${fields.size + 1}"),
                                                                    ) + fields,
                                                                )
                                                        },
                                                    ) {
                                                        Icon(Icons.Outlined.Add, contentDescription = null)
                                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                        Text("Add Dynamic Field")
                                                    }

                                                    OutlinedButton(
                                                        onClick = {
                                                            val spacerCount = fields.count { it.type == "spacer" }
                                                            fields =
                                                                updateSections(
                                                                    listOf(
                                                                        DynamicFieldModel(
                                                                            name = "_spacer_${spacerCount + 1}",
                                                                            type = "spacer",
                                                                            editorWidth = "medium",
                                                                        ),
                                                                    ) + fields,
                                                                )
                                                        },
                                                    ) {
                                                        Icon(Icons.Outlined.Add, contentDescription = null)
                                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                        Text("Add Spacer")
                                                    }

                                                    if (missingFixedFields.isNotEmpty()) {
                                                        OutlinedButton(
                                                            onClick = { isPaletteExpanded = !isPaletteExpanded },
                                                        ) {
                                                            Icon(
                                                                if (isPaletteExpanded) {
                                                                    Icons.Outlined.ExpandLess
                                                                } else {
                                                                    Icons.Outlined.ExpandMore
                                                                },
                                                                contentDescription = null,
                                                            )
                                                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                            Text("Fixed Fields Palette")
                                                        }
                                                    }

                                                    OutlinedButton(
                                                        onClick = {
                                                            fields =
                                                                updateSections(
                                                                    listOf(
                                                                        DynamicFieldModel(
                                                                            name = "New Section",
                                                                            type = "section",
                                                                            editorWidth = "medium",
                                                                        ),
                                                                    ) + fields,
                                                                )
                                                        },
                                                    ) {
                                                        Icon(Icons.Outlined.Add, contentDescription = null)
                                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                        Text("Add Section")
                                                    }
                                                }

                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = isPaletteExpanded && missingFixedFields.isNotEmpty(),
                                                ) {
                                                    Column(modifier = Modifier.fillMaxWidth().padding(top = Dimens.paddingMedium)) {
                                                        Text(
                                                            "Click to add these standard fields to your schema",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                        @OptIn(ExperimentalLayoutApi::class)
                                                        FlowRow(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                                            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                                        ) {
                                                            missingFixedFields.forEach { fixedName ->
                                                                FilterChip(
                                                                    selected = false,
                                                                    onClick = {
                                                                        val newField =
                                                                            DynamicFieldModel(
                                                                                name = fixedName,
                                                                                type =

                                                                                    org.edranor.omnix.feature.catalog.domain.FixedFields.getDefaultType(
                                                                                        fixedName,
                                                                                    ),
                                                                                section = "core",
                                                                            )
                                                                        val lastFixedIndex =
                                                                            fields.indexOfLast {
                                                                                org.edranor.omnix.feature.catalog.domain.FixedFields.isFixedField(
                                                                                    it.name,
                                                                                )
                                                                            }
                                                                        val insertIndex =
                                                                            if (lastFixedIndex == -1) {
                                                                                0
                                                                            } else {
                                                                                lastFixedIndex + 1
                                                                            }
                                                                        val newFields = fields.toMutableList()
                                                                        newFields.add(insertIndex, newField)
                                                                        fields = newFields
                                                                    },
                                                                    label = { Text(fixedName) },
                                                                    leadingIcon = {
                                                                        Icon(
                                                                            Icons.Outlined.Add,
                                                                            contentDescription = "Add",
                                                                        )
                                                                    },
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            HorizontalDivider(modifier = Modifier.padding(bottom = Dimens.paddingMedium))
                                        }
                                        items(displayFields.size, key = { displayFields[it].id }) { i ->
                                            val field = displayFields[i]
                                            val index = fields.indexOf(field)
                                            var isExpanded by remember { mutableStateOf(false) }

                                            ReorderableItem(
                                                reorderableState,
                                                key = field.id,
                                                enabled = !isSortedAlphabetically && !field.isIgnored,
                                            ) { isDragging ->
                                                Card(
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingSmall),
                                                    colors =
                                                        CardDefaults.cardColors(
                                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                        ),
                                                    elevation =
                                                        CardDefaults.cardElevation(
                                                            defaultElevation = if (isDragging) 8.dp else 1.dp,
                                                        ),
                                                ) {
                                                    Column(modifier = Modifier.fillMaxWidth()) {
                                                        val isFixed =
                                                            org.edranor.omnix.feature.catalog.domain.FixedFields.isFixedField(
                                                                field.name,
                                                            )
                                                        Row(
                                                            modifier =
                                                                Modifier.fillMaxWidth().clickable(
                                                                    enabled = !field.isIgnored,
                                                                ) { isExpanded = !isExpanded }.padding(Dimens.paddingSmall),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            if (!isSortedAlphabetically) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.DragIndicator,
                                                                    contentDescription = "Drag to reorder",
                                                                    modifier =
                                                                        Modifier.draggableHandle().padding(
                                                                            end = Dimens.paddingSmall,
                                                                        ),
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                )
                                                            }
                                                            if (field.type != "section") {
                                                                if (!field.isIgnored || field.type == "spacer") {
                                                                    Icon(
                                                                        if (isExpanded) {
                                                                            Icons.Outlined.ExpandLess
                                                                        } else {
                                                                            Icons.Outlined.ExpandMore
                                                                        },
                                                                        contentDescription = "Expand",
                                                                    )
                                                                } else {
                                                                    Spacer(modifier = Modifier.width(24.dp))
                                                                }
                                                            } else {
                                                                Spacer(modifier = Modifier.width(24.dp))
                                                            }
                                                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                            Text(
                                                                text = if (field.type == "spacer") "Spacer" else field.name,
                                                                style = if (field.type == "section") MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                if (field.type != "spacer" && field.type != "section") {
                                                                    IconButtonWithTooltip(
                                                                        onClick = {
                                                                            val v = !field.isIgnored
                                                                            val newFields = fields.toMutableList()
                                                                            newFields[index] =
                                                                                field.copy(
                                                                                    isIgnored = v,
                                                                                    inLists = if (v) -1 else field.inLists,
                                                                                    inDetails = if (v) -1 else field.inDetails,
                                                                                    inEditor = if (v) -1 else field.inEditor,
                                                                                )
                                                                            fields = newFields
                                                                            if (v) isExpanded = false
                                                                        },
                                                                        icon =
                                                                            if (field.isIgnored) {
                                                                                androidx.compose.material.icons.Icons.Outlined.Visibility
                                                                            } else {
                                                                                androidx.compose.material.icons.Icons.Outlined.VisibilityOff
                                                                            },
                                                                        tooltip =
                                                                            if (field.isIgnored) {
                                                                                "Field is hidden. Click to show."
                                                                            } else {
                                                                                "Field is visible. Click to hide."
                                                                            },
                                                                        contentDescription = "Toggle Visibility",
                                                                    )
                                                                }
                                                                IconButtonWithTooltip(
                                                                    onClick = {
                                                                        val newFields = fields.toMutableList()
                                                                        newFields.removeAt(index)
                                                                        fields = updateSections(newFields)
                                                                    },
                                                                    icon = Icons.Outlined.Delete,
                                                                    tooltip = "Delete Field",
                                                                    contentDescription = "Delete Field",
                                                                )
                                                            }
                                                        }

                                                        androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                                            Column(
                                                                modifier =
                                                                    Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(
                                                                            start = 48.dp,
                                                                            end = Dimens.paddingSmall,
                                                                            bottom = Dimens.paddingMedium,
                                                                        )
                                                                        .alpha(if (field.isIgnored) 0.5f else 1f),
                                                            ) {
                                                                if (field.type != "spacer") {
                                                                    OutlinedTextField(
                                                                        value = field.name,
                                                                        onValueChange = { n ->
                                                                            if (!isFixed) {
                                                                                val newFields = fields.toMutableList()
                                                                                newFields[index] = field.copy(name = n)
                                                                                fields = updateSections(newFields)
                                                                            }
                                                                        },
                                                                        label = {
                                                                            Text(
                                                                                if (field.type == "section") "Section Name" else "Field Name",
                                                                            )
                                                                        },
                                                                        singleLine = true,
                                                                        enabled = !field.isIgnored,
                                                                        readOnly = isFixed,
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                    )
                                                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                                    OutlinedTextField(
                                                                        value = field.label,
                                                                        onValueChange = { l ->
                                                                            val newFields = fields.toMutableList()
                                                                            newFields[index] = field.copy(label = l)
                                                                            fields = newFields
                                                                        },
                                                                        label = {
                                                                            Text(
                                                                                if (field.type == "section") "Section Display Label (Optional)" else "Display Label (Optional)",
                                                                            )
                                                                        },
                                                                        singleLine = true,
                                                                        enabled = !field.isIgnored,
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                    )
                                                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                                                                }
                                                                Row(
                                                                    horizontalArrangement =
                                                                        Arrangement.spacedBy(Dimens.paddingMedium),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                ) {
                                                                    if (field.type != "spacer") {
                                                                        var typeExpanded by remember {
                                                                            mutableStateOf(
                                                                                false,
                                                                            )
                                                                        }
                                                                        ExposedDropdownMenuBox(
                                                                            expanded = typeExpanded,
                                                                            onExpandedChange = { if (!field.isIgnored) typeExpanded = it },
                                                                            modifier = Modifier.weight(1f),
                                                                        ) {
                                                                            OutlinedTextField(
                                                                                value = field.type,
                                                                                onValueChange = {},
                                                                                enabled = !field.isIgnored,
                                                                                label = { Text("Type") },
                                                                                modifier =
                                                                                    Modifier.menuAnchor(
                                                                                        type =
                                                                                            androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                                                    ),
                                                                            )
                                                                            ExposedDropdownMenu(
                                                                                expanded = typeExpanded,
                                                                                onDismissRequest = { typeExpanded = false },
                                                                            ) {
                                                                                listOf(
                                                                                    "text",
                                                                                    "number",
                                                                                    "boolean",
                                                                                    "derived",
                                                                                    "tags",
                                                                                    "spacer",
                                                                                ).forEach {
                                                                                        t ->
                                                                                    DropdownMenuItem(
                                                                                        text = { Text(t) },
                                                                                        onClick = {
                                                                                            val newFields = fields.toMutableList()
                                                                                            newFields[index] = field.copy(type = t)
                                                                                            fields = newFields
                                                                                            typeExpanded = false
                                                                                        },
                                                                                    )
                                                                                }
                                                                            }
                                                                        }
                                                                    }

                                                                    var widthExpanded by remember { mutableStateOf(false) }
                                                                    ExposedDropdownMenuBox(
                                                                        expanded = widthExpanded,
                                                                        onExpandedChange = {
                                                                            if (!field.isIgnored) widthExpanded = it
                                                                        },
                                                                        modifier = Modifier.weight(1f),
                                                                    ) {
                                                                        val w = field.editorWidth.lowercase()
                                                                        val label =
                                                                            when (w) {
                                                                                "tiny", "x-small" -> "X-Small (¼)"
                                                                                "small" -> "Small (⅓)"
                                                                                "medium" -> "Medium (½)"
                                                                                "large" -> "Large (⅔)"
                                                                                "x-large" -> "X-Large (¾)"
                                                                                else -> "Full"
                                                                            }
                                                                        OutlinedTextField(
                                                                            value = label,
                                                                            onValueChange = {},
                                                                            readOnly = true,
                                                                            enabled = !field.isIgnored,
                                                                            label = { Text("Width") },
                                                                            modifier =
                                                                                Modifier.menuAnchor(
                                                                                    type =
                                                                                        androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                                                ),
                                                                        )
                                                                        ExposedDropdownMenu(
                                                                            expanded = widthExpanded,
                                                                            onDismissRequest = { widthExpanded = false },
                                                                        ) {
                                                                            listOf(
                                                                                "x-small",
                                                                                "small",
                                                                                "third",
                                                                                "medium",
                                                                                "large",
                                                                                "full",
                                                                            ).forEach {
                                                                                    w ->
                                                                                val dropdownLabel =
                                                                                    when (w) {
                                                                                        "x-small" -> "X-Small"
                                                                                        "small" -> "Small (1/4)"
                                                                                        "third" -> "Third (1/3)"
                                                                                        "medium" -> "Medium (1/2)"
                                                                                        "large" -> "Large (3/4)"
                                                                                        else -> "Full"
                                                                                    }
                                                                                DropdownMenuItem(
                                                                                    text = { Text(dropdownLabel) },
                                                                                    onClick = {
                                                                                        val newFields = fields.toMutableList()
                                                                                        newFields[index] = field.copy(editorWidth = w)
                                                                                        fields = newFields
                                                                                        widthExpanded = false
                                                                                    },
                                                                                )
                                                                            }
                                                                        }
                                                                    }

                                                                    if (field.type != "spacer" && field.type != "section") {
                                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                                            CheckboxWithTooltip(
                                                                                checked = field.readOnly,
                                                                                onCheckedChange = { v ->
                                                                                    val newFields = fields.toMutableList()
                                                                                    newFields[index] = field.copy(readOnly = v)
                                                                                    fields = newFields
                                                                                },
                                                                                label = "Read Only",
                                                                                tooltip =
                                                                                    "Field cannot be edited by the user, " +
                                                                                        "only populated by imports.",
                                                                                enabled = !field.isIgnored,
                                                                            )

                                                                            Spacer(modifier = Modifier.width(Dimens.paddingMedium))

                                                                            CheckboxWithTooltip(
                                                                                checked = field.required,
                                                                                onCheckedChange = { v ->
                                                                                    val newFields = fields.toMutableList()
                                                                                    newFields[index] = field.copy(required = v)
                                                                                    fields = newFields
                                                                                },
                                                                                label = "Required",
                                                                                tooltip = "Field must be populated when editing.",
                                                                                enabled = !field.isIgnored && !field.readOnly,
                                                                            )

                                                                            Spacer(modifier = Modifier.width(Dimens.paddingMedium))

                                                                            CheckboxWithTooltip(
                                                                                checked = field.wrap,
                                                                                onCheckedChange = { v ->
                                                                                    val newFields = fields.toMutableList()
                                                                                    newFields[index] = field.copy(wrap = v)
                                                                                    fields = newFields
                                                                                },
                                                                                label = "Allow Wrap",
                                                                                tooltip = "Allow text to wrap to multiple lines in the editor.",
                                                                                enabled = !field.isIgnored,
                                                                            )
                                                                        }
                                                                    }
                                                                }

                                                                if (field.type != "spacer" && field.type != "section") {
                                                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                                    OutlinedTextField(
                                                                        value = field.regex ?: "",
                                                                        onValueChange = { v ->
                                                                            val newFields = fields.toMutableList()
                                                                            newFields[index] =
                                                                                field.copy(
                                                                                    regex =
                                                                                        v.takeIf {
                                                                                            it.isNotBlank()
                                                                                        },
                                                                                )
                                                                            fields = newFields
                                                                        },
                                                                        label = { Text("Regex Pattern (Optional)") },
                                                                        singleLine = true,
                                                                        enabled = !field.isIgnored && !field.readOnly,
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                    )

                                                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                                    if (field.type == "derived") {
                                                                        OutlinedTextField(
                                                                            value = field.template,
                                                                            onValueChange = { v ->
                                                                                val newFields = fields.toMutableList()
                                                                                newFields[index] = field.copy(template = v)
                                                                                fields = newFields
                                                                            },
                                                                            label = {
                                                                                Text(
                                                                                    "Derived Template (e.g. '{Width} x {Height}')",
                                                                                )
                                                                            },
                                                                            singleLine = true,
                                                                            enabled = !field.isIgnored,
                                                                            modifier = Modifier.fillMaxWidth(),
                                                                        )
                                                                        Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                                                                    }
                                                                    OutlinedTextField(
                                                                        value = field.allowedValues,
                                                                        onValueChange = { v ->
                                                                            val newFields = fields.toMutableList()
                                                                            newFields[index] = field.copy(allowedValues = v)
                                                                            fields = newFields
                                                                        },
                                                                        label = {
                                                                            Text("Allowed Values (Comma separated, Optional)")
                                                                        },
                                                                        singleLine = true,
                                                                        enabled = !field.isIgnored && !field.readOnly,
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                    )

                                                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                                        Checkbox(
                                                                            checked = field.autocomplete,
                                                                            onCheckedChange = { v ->
                                                                                val newFields = fields.toMutableList()
                                                                                newFields[index] = field.copy(autocomplete = v)
                                                                                fields = newFields
                                                                            },
                                                                            enabled = !field.isIgnored && !field.readOnly,
                                                                        )
                                                                        Text("Autocomplete dynamically from Database")
                                                                    }

                                                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                                    OutlinedTextField(
                                                                        value = field.importAliases,
                                                                        onValueChange = { v ->
                                                                            val newFields = fields.toMutableList()
                                                                            newFields[index] = field.copy(importAliases = v)
                                                                            fields = newFields
                                                                        },
                                                                        label = { Text("Import Aliases (Comma separated, Optional)") },
                                                                        singleLine = true,
                                                                        enabled = !field.isIgnored,
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                    )

                                                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                                                                    Text(
                                                                        text = "Catalog Visibility",
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    )

                                                                    @Composable
                                                                    fun PosInput(
                                                                        value: Int,
                                                                        onValueChange: (Int) -> Unit,
                                                                        label: String,
                                                                        enabled: Boolean,
                                                                    ) {
                                                                        OutlinedTextField(
                                                                            value =
                                                                                if (value > 0) {
                                                                                    value.toString()
                                                                                } else if (value == 0) {
                                                                                    "0"
                                                                                } else {
                                                                                    ""
                                                                                },
                                                                            onValueChange = {
                                                                                if (it.isBlank()) {
                                                                                    onValueChange(-1)
                                                                                } else {
                                                                                    it.toIntOrNull()?.let { v -> onValueChange(v) }
                                                                                }
                                                                            },
                                                                            label = { Text(label) },
                                                                            singleLine = true,
                                                                            enabled = enabled,
                                                                            modifier = Modifier.width(100.dp),
                                                                        )
                                                                    }

                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                                                                    ) {
                                                                        PosInput(
                                                                            value = field.inLists,
                                                                            onValueChange = { v ->
                                                                                val newFields = fields.toMutableList()
                                                                                newFields[index] = field.copy(inLists = v)
                                                                                fields = newFields
                                                                            },
                                                                            label = "Lists Pos",
                                                                            enabled = !field.isIgnored,
                                                                        )

                                                                        PosInput(
                                                                            value = field.inDetails,
                                                                            onValueChange = { v ->
                                                                                val newFields = fields.toMutableList()
                                                                                newFields[index] = field.copy(inDetails = v)
                                                                                fields = newFields
                                                                            },
                                                                            label = "Details Pos",
                                                                            enabled = !field.isIgnored,
                                                                        )

                                                                        PosInput(
                                                                            value = field.inEditor,
                                                                            onValueChange = { v ->
                                                                                val newFields = fields.toMutableList()
                                                                                newFields[index] = field.copy(inEditor = v)
                                                                                fields = newFields
                                                                            },
                                                                            label = "Editor Pos",
                                                                            enabled = !field.isIgnored,
                                                                        )
                                                                    }

                                                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                                    Text(
                                                                        text = "Inventory Visibility",
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    )
                                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                                        PosInput(
                                                                            value = field.inInventory,
                                                                            onValueChange = { v ->
                                                                                val newFields = fields.toMutableList()
                                                                                newFields[index] = field.copy(inInventory = v)
                                                                                fields = newFields
                                                                            },
                                                                            label = "Lists Pos",
                                                                            enabled = !field.isIgnored,
                                                                        )
                                                                    }

                                                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement =
                                                                            Arrangement.spacedBy(Dimens.paddingMedium),
                                                                    ) {
                                                                        OutlinedTextField(
                                                                            value = field.section.replaceFirstChar { it.titlecase() },
                                                                            onValueChange = {},
                                                                            readOnly = true,
                                                                            enabled = !field.isIgnored,
                                                                            label = { Text("UI Section (Determined by position)") },
                                                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                                                        )
                                                                    }

                                                                    if (field.type != "section" && field.type != "spacer") {
                                                                        Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                                                                        val pathStr =
                                                                            if (isFixed) {
                                                                                "reference_item.${field.name.lowercase().replace(" ", "_")}"
                                                                            } else {
                                                                                "reference_item.details.${field.name}"
                                                                            }
                                                                        Text(
                                                                            text = pathStr,
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            color =
                                                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                                                    alpha = 0.6f,
                                                                                ),
                                                                            modifier = Modifier.fillMaxWidth(),
                                                                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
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
                                }
                            }
                        } else if (isExternalEditorMode) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                                Text(
                                    "Editing Schema in External Editor",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                                Text(
                                    "The schema JSON has been opened in your configured external text editor.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(Dimens.paddingLarge))
                                Button(onClick = {
                                    val tempFile = "omnix_temp_schema_${categoryName.replace(" ", "_")}.json"
                                    val tempDir = editorDocumentsLocation.ifBlank { externalToolsLauncher.getDefaultEditorTempDir() }
                                    val content = externalToolsLauncher.readTextFile(tempDir, tempFile)
                                    if (content != null) {
                                        jsonSchema = content
                                        parseJsonToState()
                                        if (jsonError != null) {
                                            isJsonMode = true
                                        }
                                    }
                                    isExternalEditorMode = false
                                }) {
                                    Icon(Icons.Outlined.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                    Text("Reload from External Editor")
                                }
                            }
                        } else if (isJsonMode) {
                            OutlinedTextField(
                                value = jsonSchema,
                                onValueChange = { jsonSchema = it },
                                modifier = Modifier.fillMaxSize(),
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.paddingLarge))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (onDiscoverFields != null) {
                            val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
                            var isDiscovering by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                            var discoverFeedback by androidx.compose.runtime.remember {
                                androidx.compose.runtime.mutableStateOf<String?>(
                                    null,
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        coroutineScope.launch {
                                            isDiscovering = true
                                            discoverFeedback = null
                                            if (!isJsonMode) {
                                                if (!applyStateToJson()) return@launch
                                            }
                                            val oldSize = fields.size
                                            jsonSchema = onDiscoverFields(jsonSchema)
                                            parseJsonToState()
                                            val added = fields.size - oldSize
                                            discoverFeedback =
                                                if (added > 0) {
                                                    "Discovered $added new field${if (added == 1) {
                                                        ""
                                                    } else {
                                                        "s"
                                                    }}"
                                                } else {
                                                    "No new fields found"
                                                }
                                            isDiscovering = false
                                        }
                                    },
                                    enabled = !isDiscovering,
                                ) {
                                    if (isDiscovering) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp,
                                        )
                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                    }
                                    Text("Discover Fields")
                                }
                                discoverFeedback?.let { msg ->
                                    Spacer(modifier = Modifier.width(Dimens.paddingMedium))
                                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        Row {
                            TextButton(onClick = { handleDismiss() }) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(Dimens.paddingMedium))
                            Button(
                                onClick = {
                                    if (!isJsonMode) {
                                        if (!applyStateToJson()) return@Button
                                    }
                                    try {
                                        Json.parseToJsonElement(if (jsonSchema.isBlank()) "[]" else jsonSchema)
                                        cleanUpTempFile()
                                        onSave(jsonSchema)
                                    } catch (e: Exception) {
                                        jsonError = "Cannot save. Invalid JSON: ${e.message}"
                                    }
                                },
                                enabled = jsonError == null || isJsonMode,
                            ) {
                                Text("Save")
                            }
                        }
                    }
                } // Close Column

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = Dimens.paddingMedium),
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            } // Close Box
        } // Close Surface
    } // Close Dialog
} // Close SchemaEditorDialog
