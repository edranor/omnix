package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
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
import org.edranor.timbrix.theme.Dimens
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Represents the configuration for a dynamic field within a category's UI schema.
 * This model dictates how the field behaves, validates, and appears in the user interface.
 *
 * @property name The internal identifier or display name for the field.
 * @property type The component type for rendering (e.g., "text", "number", "tags", "enum").
 * @property regex Optional regular expression for validating input data.
 * @property allowedValues A comma-separated string of allowable values (used when type is "enum").
 * @property importAliases A comma-separated string of alternative names used when importing external data.
 * @property template A template string for derived fields that combine other properties.
 * @property isIgnored If true, the field is excluded from being displayed or stored.
 * @property inLists Whether the field should be visible in table/list views.
 * @property inDetails Whether the field should be visible in the item's detail view.
 * @property inEditor Whether the field is editable in the item editor.
 * @property editorWidth The UI span of the field in the editor ("small", "medium", or "full").
 * @property autocomplete Whether the field should provide autocomplete suggestions based on existing catalog data.
 * @property readOnly Whether the field is read-only (often used for templated/derived fields).
 * @property required Whether the field must not be blank before saving.
 * @property wrap Whether the text input should wrap multiple lines instead of being a single line.
 */
data class DynamicFieldModel(
    val name: String,
    val type: String = "text",
    val regex: String? = null,
    val allowedValues: String = "", // Comma-separated
    val importAliases: String = "", // Comma-separated
    val template: String = "",
    val isIgnored: Boolean = false,
    val inLists: Boolean = true,
    val inDetails: Boolean = true,
    val inEditor: Boolean = true,
    val editorWidth: String = "medium",
    val autocomplete: Boolean = false,
    val readOnly: Boolean = false,
    val required: Boolean = false,
    val wrap: Boolean = false,
    val section: String = "other",
    val id: Long = kotlin.random.Random.nextLong(),
)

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
    val settings = org.koin.compose.koinInject<com.russhwolf.settings.Settings>()
    val dbName = settings.getString("active_database_name", "timbrix.db").removeSuffix(".db")
    val timestamp = org.edranor.timbrix.core.utils.getFormattedTimestamp()
    val defaultFileName = "${dbName}_schema_${categoryName.replace(" ", "_")}_$timestamp.json".lowercase()

    var isJsonMode by remember { mutableStateOf(false) }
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

    // Parse JSON into Visual State
    fun parseJsonToState() {
        try {
            val schemaArr = Json.parseToJsonElement(if (jsonSchema.isBlank()) "[]" else jsonSchema).jsonArray

            val parsedFields =
                try {
                    jsonParser.decodeFromJsonElement(
                        kotlinx.serialization.builtins.ListSerializer(
                            org.edranor.timbrix.feature.catalog.domain.FieldDefinition.serializer(),
                        ),
                        schemaArr,
                    )
                } catch (e: Exception) {
                    emptyList()
                }

            fields =
                parsedFields.map { fieldDef ->
                    DynamicFieldModel(
                        name = fieldDef.name,
                        type = fieldDef.type,
                        regex = fieldDef.regex,
                        allowedValues = fieldDef.allowed_values?.joinToString(", ") ?: "",
                        importAliases = fieldDef.import_aliases?.joinToString(", ") ?: "",
                        isIgnored = fieldDef.visibility.ignored,
                        inLists = fieldDef.visibility.in_lists,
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
            jsonError = null
            jsonToVisualParsed = true
        } catch (e: Exception) {
            jsonError = "Invalid JSON: ${e.message}"
            jsonToVisualParsed = false
        }
    }

    // Apply Visual State to JSON
    fun applyStateToJson() {
        val fieldDefs =
            fields.map { field ->
                org.edranor.timbrix.feature.catalog.domain.FieldDefinition(
                    name = field.name,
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
                        org.edranor.timbrix.feature.catalog.domain.FieldVisibility(
                            ignored = field.isIgnored,
                            in_lists = field.inLists,
                            in_details = field.inDetails,
                            in_editor = field.inEditor,
                            editor_width = field.editorWidth,
                        ),
                    section = field.section,
                )
            }

        jsonSchema =
            prettyJson.encodeToString(kotlinx.serialization.builtins.ListSerializer(org.edranor.timbrix.feature.catalog.domain.FieldDefinition.serializer()), fieldDefs)
    }

    LaunchedEffect(Unit) {
        parseJsonToState()
    }

    var showDiscardPrompt by remember { mutableStateOf(false) }

    fun handleDismiss() {
        if (!isJsonMode) applyStateToJson()
        val original = if (initialSchema.isBlank()) "[]" else initialSchema
        val current = if (jsonSchema.isBlank()) "[]" else jsonSchema

        // Basic naive check (can be improved, but usually enough to catch user typing)
        if (current != original && current != "[]") {
            showDiscardPrompt = true
        } else {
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
            modifier = Modifier.fillMaxSize(0.9f),
            shape = MaterialTheme.shapes.large,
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
                                            androidx.compose.material.icons.Icons.Filled.FormatListNumbered
                                        } else {
                                            androidx.compose.material.icons.Icons.Filled.SortByAlpha
                                        },
                                    tooltip = if (isSortedAlphabetically) "Sort by Position (1-9)" else "Sort Alphabetically (A-Z)",
                                    contentDescription = "Toggle Sort Order",
                                )
                            }
                            IconButtonWithTooltip(
                                onClick = {
                                    if (!isJsonMode) applyStateToJson()
                                    exportSchema(jsonSchema, defaultFileName)
                                },
                                icon = Icons.Default.Download,
                                tooltip = "Export schema to file",
                                contentDescription = "Export Schema",
                            )
                            IconButtonWithTooltip(
                                onClick = { importSchema() },
                                icon = Icons.Default.Upload,
                                tooltip = "Import schema from file",
                                contentDescription = "Import Schema",
                            )
                            IconButtonWithTooltip(
                                onClick = {
                                    if (isJsonMode) {
                                        parseJsonToState()
                                        if (jsonError == null) isJsonMode = false
                                    } else {
                                        applyStateToJson()
                                        isJsonMode = true
                                    }
                                },
                                icon = if (isJsonMode) Icons.Default.Edit else Icons.Default.Code,
                                tooltip = if (isJsonMode) "Switch to visual editor" else "Switch to JSON editor",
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

                    if (jsonError != null) {
                        Text(jsonError!!, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        if (!isJsonMode && jsonToVisualParsed) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                ) {
                                    val listState = rememberLazyListState()
                                    val sectionFields = fields.filter { it.type == "section" }
                                    val displayFields =
                                        if (isSortedAlphabetically) {
                                            fields.filter { it.type != "section" }.sortedBy { it.name.lowercase() }
                                        } else {
                                            val activeFields = fields.filter { !it.isIgnored && it.type != "section" }
                                            val ignored = fields.filter { it.isIgnored && it.type != "section" }.sortedBy { it.name.lowercase() }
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
                                                    fields = newFields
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
                                                    fields = newFields
                                                }
                                            }
                                        }

                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = Dimens.paddingMedium),
                                    ) {
                                        item {
                                            var isPaletteExpanded by remember { mutableStateOf(false) }
                                            val missingFixedFields =
                                                org.edranor.timbrix.feature.catalog.domain.FixedFields.ALL.filter { fixedName ->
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
                                                            fields = listOf(
                                                                DynamicFieldModel(name = "New_Field_${fields.size + 1}"),
                                                            ) + fields
                                                        },
                                                    ) {
                                                        Icon(Icons.Outlined.Add, contentDescription = null)
                                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                        Text("Add Dynamic Field")
                                                    }

                                                    OutlinedButton(
                                                        onClick = {
                                                            val spacerCount = fields.count { it.type == "spacer" }
                                                            fields = listOf(
                                                                DynamicFieldModel(
                                                                    name = "_spacer_${spacerCount + 1}",
                                                                    type = "spacer",
                                                                    editorWidth = "medium",
                                                                ),
                                                            ) + fields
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

                                                    var isSectionsExpanded by remember { mutableStateOf(false) }
                                                    OutlinedButton(
                                                        onClick = { isSectionsExpanded = !isSectionsExpanded },
                                                    ) {
                                                        Icon(
                                                            if (isSectionsExpanded) {
                                                                Icons.Outlined.ExpandLess
                                                            } else {
                                                                Icons.Outlined.ExpandMore
                                                            },
                                                            contentDescription = null,
                                                        )
                                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                        Text("Sections Palette")
                                                    }
                                                }

                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = isSectionsExpanded,
                                                ) {
                                                    Column(modifier = Modifier.fillMaxWidth().padding(top = Dimens.paddingMedium)) {
                                                        Text(
                                                            "Define custom sections for the editor layout",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        Spacer(modifier = Modifier.height(Dimens.paddingSmall))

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
                                                                        fields = newFields
                                                                    }
                                                                }
                                                            }

                                                        LazyRow(
                                                            state = sectionListState,
                                                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                                            modifier = Modifier.fillMaxWidth(),
                                                        ) {
                                                            items(sectionFields, key = { it.id }) { sectionField ->
                                                                val indexInFields = fields.indexOf(sectionField)

                                                                ReorderableItem(
                                                                    sectionReorderableState,
                                                                    key = sectionField.id,
                                                                ) { isDragging ->
                                                                    androidx.compose.material3.InputChip(
                                                                        selected = true,
                                                                        onClick = {},
                                                                        modifier = Modifier.draggableHandle(),
                                                                        colors =
                                                                            androidx.compose.material3.InputChipDefaults.inputChipColors(
                                                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                            ),
                                                                        elevation =
                                                                            androidx.compose.material3.InputChipDefaults.inputChipElevation(
                                                                                elevation = if (isDragging) 8.dp else 0.dp,
                                                                            ),
                                                                        label = {
                                                                            androidx.compose.foundation.text.BasicTextField(
                                                                                value = sectionField.name,
                                                                                onValueChange = { n ->
                                                                                    val newFields = fields.toMutableList()
                                                                                    newFields[indexInFields] = sectionField.copy(name = n)
                                                                                    fields = newFields
                                                                                },
                                                                                textStyle =
                                                                                    MaterialTheme.typography.labelLarge.copy(
                                                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                                    ),
                                                                                modifier =
                                                                                    Modifier.width(
                                                                                        IntrinsicSize.Min,
                                                                                    ).defaultMinSize(minWidth = 40.dp),
                                                                            )
                                                                        },
                                                                        trailingIcon = {
                                                                            androidx.compose.material3.IconButton(
                                                                                onClick = {
                                                                                    val newFields = fields.toMutableList()
                                                                                    newFields.removeAt(indexInFields)
                                                                                    fields = newFields
                                                                                },
                                                                                modifier = Modifier.size(24.dp),
                                                                            ) {
                                                                                Icon(
                                                                                    Icons.Outlined.Close,
                                                                                    contentDescription = "Delete Section",
                                                                                )
                                                                            }
                                                                        },
                                                                    )
                                                                }
                                                            }

                                                            item {
                                                                androidx.compose.material3.InputChip(
                                                                    selected = false,
                                                                    onClick = {
                                                                        fields = listOf(
                                                                            DynamicFieldModel(
                                                                                name = "New Section",
                                                                                type = "section",
                                                                                editorWidth = "medium",
                                                                            ),
                                                                        ) + fields
                                                                    },
                                                                    label = {
                                                                        Text(
                                                                            "+ Add Section",
                                                                            style = MaterialTheme.typography.labelLarge,
                                                                        )
                                                                    },
                                                                )
                                                            }
                                                        }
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

                                                                                    org.edranor.timbrix.feature.catalog.domain.FixedFields.getDefaultType(
                                                                                        fixedName,
                                                                                    ),
                                                                                section = "core",
                                                                            )
                                                                        val lastFixedIndex =
                                                                            fields.indexOfLast {
                                                                                org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(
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
                                                            if (field.type != "spacer" && field.type != "section") {
                                                                if (!field.isIgnored) {
                                                                    Icon(
                                                                        if (isExpanded) {
                                                                            Icons.Default.ExpandLess
                                                                        } else {
                                                                            Icons.Default.ExpandMore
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
                                                            val isFixed =
                                                                org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(
                                                                    field.name,
                                                                )
                                                            OutlinedTextField(
                                                                value = if (field.type == "spacer") "Spacer" else field.name,
                                                                onValueChange = { n ->
                                                                    if (!isFixed && field.type != "spacer") {
                                                                        val newFields = fields.toMutableList()
                                                                        newFields[index] = field.copy(name = n)
                                                                        fields = newFields
                                                                    }
                                                                },
                                                                label = {
                                                                    Text(
                                                                        if (field.type == "section") {
                                                                            "Section Name"
                                                                        } else if (field.type == "spacer") {
                                                                            "Layout Element"
                                                                        } else {
                                                                            "Field Name"
                                                                        },
                                                                    )
                                                                },
                                                                enabled = field.type != "spacer",
                                                                textStyle = if (field.type == "section") MaterialTheme.typography.titleMedium else androidx.compose.material3.LocalTextStyle.current,
                                                                singleLine = true,
                                                                readOnly = isFixed,
                                                                modifier = Modifier.weight(1f),
                                                                trailingIcon = {
                                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                                        if (field.type != "spacer" && field.type != "section") {
                                                                            IconButtonWithTooltip(
                                                                                onClick = {
                                                                                    val v = !field.isIgnored
                                                                                    val newFields = fields.toMutableList()
                                                                                    newFields[index] =
                                                                                        field.copy(
                                                                                            isIgnored = v,
                                                                                            inLists = if (v) false else field.inLists,
                                                                                            inDetails = if (v) false else field.inDetails,
                                                                                            inEditor = if (v) false else field.inEditor,
                                                                                        )
                                                                                    fields = newFields
                                                                                    if (v) isExpanded = false
                                                                                },
                                                                                icon =
                                                                                    if (field.isIgnored) {
                                                                                        androidx.compose.material.icons.Icons.Filled.Visibility
                                                                                    } else {
                                                                                        androidx.compose.material.icons.Icons.Filled.VisibilityOff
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
                                                                                fields = newFields
                                                                            },
                                                                            icon = Icons.Outlined.Delete,
                                                                            tooltip = "Delete Field",
                                                                            contentDescription = "Delete Field",
                                                                        )
                                                                    }
                                                                },
                                                            )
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
                                                                Row(
                                                                    horizontalArrangement =
                                                                        Arrangement.spacedBy(Dimens.paddingMedium),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                ) {
                                                                    var typeExpanded by remember {
                                                                        mutableStateOf(
                                                                            false,
                                                                        )
                                                                    }
                                                                    ExposedDropdownMenuBox(
                                                                        expanded = typeExpanded,
                                                                        onExpandedChange = {
                                                                            if (!field.isIgnored &&

                                                                                !org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(field.name)
                                                                            ) {
                                                                                typeExpanded = it
                                                                            }
                                                                        },
                                                                        modifier = Modifier.weight(1f),
                                                                    ) {
                                                                        OutlinedTextField(
                                                                            value = field.type,
                                                                            onValueChange = {},
                                                                            readOnly = true,
                                                                            enabled =
                                                                                !field.isIgnored &&

                                                                                    !org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(field.name),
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

                                                                    var widthExpanded by remember { mutableStateOf(false) }
                                                                    ExposedDropdownMenuBox(
                                                                        expanded = widthExpanded,
                                                                        onExpandedChange = {
                                                                            if (!field.isIgnored) widthExpanded = it
                                                                        },
                                                                        modifier = Modifier.weight(1f),
                                                                    ) {
                                                                        OutlinedTextField(
                                                                            value = field.editorWidth,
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
                                                                            listOf("tiny", "small", "medium", "large").forEach { w ->
                                                                                DropdownMenuItem(
                                                                                    text = { Text(w) },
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
                                                                }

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
                                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                                    CheckboxWithTooltip(
                                                                        checked = field.inLists,
                                                                        onCheckedChange = { v ->
                                                                            val newFields = fields.toMutableList()
                                                                            newFields[index] = field.copy(inLists = v)
                                                                            fields = newFields
                                                                        },
                                                                        label = "Show in Lists",
                                                                        tooltip = "Available for display in Catalog Table and Card views.",
                                                                        enabled = !field.isIgnored,
                                                                    )
                                                                    Spacer(modifier = Modifier.width(Dimens.paddingMedium))

                                                                    CheckboxWithTooltip(
                                                                        checked = field.inDetails,
                                                                        onCheckedChange = { v ->
                                                                            val newFields = fields.toMutableList()
                                                                            newFields[index] = field.copy(inDetails = v)
                                                                            fields = newFields
                                                                        },
                                                                        label = "Show in Details",
                                                                        tooltip = "Display this field when viewing item details.",
                                                                        enabled = !field.isIgnored,
                                                                    )
                                                                    Spacer(modifier = Modifier.width(Dimens.paddingMedium))

                                                                    CheckboxWithTooltip(
                                                                        checked = field.inEditor,
                                                                        onCheckedChange = { v ->
                                                                            val newFields = fields.toMutableList()
                                                                            newFields[index] = field.copy(inEditor = v)
                                                                            fields = newFields
                                                                        },
                                                                        label = "Show in Editor",
                                                                        tooltip = "Allow editing this field in the Item Edit dialog.",
                                                                        enabled = !field.isIgnored,
                                                                    )
                                                                    Spacer(modifier = Modifier.width(Dimens.paddingMedium))

                                                                    CheckboxWithTooltip(
                                                                        checked = field.wrap,
                                                                        onCheckedChange = { v ->
                                                                            val newFields = fields.toMutableList()
                                                                            newFields[index] = field.copy(wrap = v)
                                                                            fields = newFields
                                                                        },
                                                                        label = "Wrap",
                                                                        tooltip = "Allow text to wrap to multiple lines in the editor.",
                                                                        enabled = !field.isIgnored,
                                                                    )
                                                                    Spacer(modifier = Modifier.width(Dimens.paddingMedium))
                                                                }

                                                                Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement =
                                                                        Arrangement.spacedBy(Dimens.paddingMedium),
                                                                ) {
                                                                    var widthExpanded by remember { mutableStateOf(false) }
                                                                    ExposedDropdownMenuBox(
                                                                        expanded = widthExpanded,
                                                                        onExpandedChange = {
                                                                            if (!field.isIgnored) widthExpanded = it
                                                                        },
                                                                        modifier = Modifier.weight(1f),
                                                                    ) {
                                                                        OutlinedTextField(
                                                                            value =
                                                                                field.editorWidth.replaceFirstChar {
                                                                                    it.titlecase()
                                                                                },
                                                                            onValueChange = {},
                                                                            readOnly = true,
                                                                            enabled = !field.isIgnored,
                                                                            label = { Text("Editor Width") },
                                                                            modifier =
                                                                                Modifier.menuAnchor(
                                                                                    type =
                                                                                        androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                                                ).fillMaxWidth(),
                                                                        )
                                                                        ExposedDropdownMenu(
                                                                            expanded = widthExpanded,
                                                                            onDismissRequest = { widthExpanded = false },
                                                                        ) {
                                                                            listOf("tiny", "small", "medium", "large").forEach { w ->
                                                                                DropdownMenuItem(
                                                                                    text = {
                                                                                        Text(
                                                                                            w.replaceFirstChar {
                                                                                                it.titlecase()
                                                                                            },
                                                                                        )
                                                                                    },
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

                                                                    var sectionExpanded by remember { mutableStateOf(false) }
                                                                    ExposedDropdownMenuBox(
                                                                        expanded = sectionExpanded,
                                                                        onExpandedChange = {
                                                                            if (!field.isIgnored) {
                                                                                sectionExpanded =
                                                                                    it
                                                                            }
                                                                        },
                                                                        modifier = Modifier.weight(1f),
                                                                    ) {
                                                                        OutlinedTextField(
                                                                            value = field.section.replaceFirstChar { it.titlecase() },
                                                                            onValueChange = {},
                                                                            readOnly = true,
                                                                            enabled = !field.isIgnored,
                                                                            label = { Text("UI Section") },
                                                                            modifier =
                                                                                Modifier.menuAnchor(
                                                                                    type =
                                                                                        androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                                                ).fillMaxWidth(),
                                                                        )
                                                                        ExposedDropdownMenu(
                                                                            expanded = sectionExpanded,
                                                                            onDismissRequest = { sectionExpanded = false },
                                                                        ) {
                                                                            val dynamicSections = fields.filter { it.type == "section" }.map { it.name }
                                                                            val choices =
                                                                                if (dynamicSections.isNotEmpty()) {
                                                                                    dynamicSections
                                                                                } else {
                                                                                    listOf(
                                                                                        "core",
                                                                                        "details",
                                                                                        "other",
                                                                                    )
                                                                                }
                                                                            choices.forEach { s ->
                                                                                DropdownMenuItem(
                                                                                    text = {
                                                                                        Text(
                                                                                            s.replaceFirstChar {
                                                                                                it.titlecase()
                                                                                            },
                                                                                        )
                                                                                    },
                                                                                    onClick = {
                                                                                        val newFields = fields.toMutableList()
                                                                                        newFields[index] = field.copy(section = s)
                                                                                        fields = newFields
                                                                                        sectionExpanded = false
                                                                                    },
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
                                            if (!isJsonMode) applyStateToJson()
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
                                    if (!isJsonMode) applyStateToJson()
                                    try {
                                        Json.parseToJsonElement(if (jsonSchema.isBlank()) "[]" else jsonSchema)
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
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            } // Close Box
        } // Close Surface
    } // Close Dialog
} // Close SchemaEditorDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckboxWithTooltip(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    tooltip: String,
    enabled: Boolean = true,
) {
    TooltipBox(
        positionProvider =
            TooltipDefaults.rememberTooltipPositionProvider(
                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
            ),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
            Text(label)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IconButtonWithTooltip(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tooltip: String,
    contentDescription: String,
) {
    TooltipBox(
        positionProvider =
            TooltipDefaults.rememberTooltipPositionProvider(
                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
            ),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState(),
    ) {
        IconButton(onClick = onClick) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    }
}
