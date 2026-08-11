package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
    val autocomplete: Boolean = false,
    val readOnly: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemaEditorDialog(
    initialSchema: String,
    onDismiss: () -> Unit,
    onSave: (schema: String) -> Unit,
    onDiscoverFields: (suspend (currentSchema: String) -> String)? = null,
) {
    var isJsonMode by remember { mutableStateOf(false) }
    val prettyJson = remember { Json { prettyPrint = true } }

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

    // Parse JSON into Visual State
    fun parseJsonToState() {
        try {
            val schemaArr = Json.parseToJsonElement(if (jsonSchema.isBlank()) "[]" else jsonSchema).jsonArray

            val parsedFields =
                try {
                    Json {
                        ignoreUnknownKeys = true
                    }.decodeFromJsonElement(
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
                        template = fieldDef.template ?: "",
                        autocomplete = fieldDef.autocomplete,
                        readOnly = fieldDef.read_only,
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
                    allowed_values = field.allowedValues.split(",").map { it.trim() }.filter { it.isNotBlank() }.takeIf { it.isNotEmpty() },
                    autocomplete = field.autocomplete,
                    import_aliases = field.importAliases.split(",").map { it.trim() }.filter { it.isNotBlank() }.takeIf { it.isNotEmpty() },
                    read_only = field.readOnly,
                    visibility =
                        org.edranor.timbrix.feature.catalog.domain.FieldVisibility(
                            ignored = field.isIgnored,
                            in_lists = field.inLists,
                            in_details = field.inDetails,
                            in_editor = field.inEditor,
                        ),
                )
            }
        jsonSchema = prettyJson.encodeToString(kotlinx.serialization.builtins.ListSerializer(org.edranor.timbrix.feature.catalog.domain.FieldDefinition.serializer()), fieldDefs)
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
            Column(modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Manage Schema", style = MaterialTheme.typography.headlineMedium)
                    IconButton(onClick = {
                        if (isJsonMode) {
                            parseJsonToState()
                            if (jsonError == null) isJsonMode = false
                        } else {
                            applyStateToJson()
                            isJsonMode = true
                        }
                    }) {
                        Icon(
                            imageVector = if (isJsonMode) Icons.Default.Edit else Icons.Default.Code,
                            contentDescription = "Toggle Mode",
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
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            LazyColumn(modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium)) {
                                items(fields.size) { index ->
                                    val field = fields[index]
                                    var isExpanded by remember { mutableStateOf(false) }

                                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall)) {
                                        Row(
                                            modifier =
                                                Modifier.fillMaxWidth().clickable(
                                                    enabled = !field.isIgnored,
                                                ) { isExpanded = !isExpanded }.padding(Dimens.paddingSmall),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (!field.isIgnored) {
                                                Icon(
                                                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = "Expand",
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.width(24.dp))
                                            }
                                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                            OutlinedTextField(
                                                value = field.name,
                                                onValueChange = { n ->
                                                    val newFields = fields.toMutableList()
                                                    newFields[index] = field.copy(name = n)
                                                    fields = newFields
                                                },
                                                label = { Text("Field Name") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(modifier = Modifier.width(Dimens.paddingMedium))
                                            CheckboxWithTooltip(
                                                checked = field.isIgnored,
                                                onCheckedChange = { v ->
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
                                                label = "Ignore",
                                                tooltip = "Hide field in UI. Used only for imports/exports.",
                                            )
                                            Spacer(modifier = Modifier.width(Dimens.paddingMedium))
                                            IconButton(onClick = {
                                                val newFields = fields.toMutableList()
                                                newFields.removeAt(index)
                                                fields = newFields
                                            }) {
                                                Icon(Icons.Default.Delete, "Delete Field")
                                            }
                                        }

                                        androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                            Column(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 48.dp, end = Dimens.paddingSmall, bottom = Dimens.paddingMedium)
                                                        .alpha(if (field.isIgnored) 0.5f else 1f),
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                                                    var typeExpanded by remember { mutableStateOf(false) }
                                                    ExposedDropdownMenuBox(
                                                        expanded = typeExpanded,
                                                        onExpandedChange = { if (!field.isIgnored) typeExpanded = it },
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        OutlinedTextField(
                                                            value = field.type,
                                                            onValueChange = {},
                                                            readOnly = true,
                                                            enabled = !field.isIgnored,
                                                            label = { Text("Type") },
                                                            modifier = Modifier.menuAnchor(),
                                                        )
                                                        ExposedDropdownMenu(
                                                            expanded = typeExpanded,
                                                            onDismissRequest = { typeExpanded = false },
                                                        ) {
                                                            listOf("text", "number", "boolean", "derived", "tags").forEach { t ->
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

                                                    OutlinedTextField(
                                                        value = field.regex ?: "",
                                                        onValueChange = { v ->
                                                            val newFields = fields.toMutableList()
                                                            newFields[index] = field.copy(regex = v.takeIf { it.isNotBlank() })
                                                            fields = newFields
                                                        },
                                                        label = { Text("Regex Pattern (Optional)") },
                                                        singleLine = true,
                                                        enabled = !field.isIgnored,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                if (field.type == "derived") {
                                                    OutlinedTextField(
                                                        value = field.template,
                                                        onValueChange = { v ->
                                                            val newFields = fields.toMutableList()
                                                            newFields[index] = field.copy(template = v)
                                                            fields = newFields
                                                        },
                                                        label = { Text("Derived Template (e.g. '{Width} x {Height}')") },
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
                                                    label = { Text("Allowed Values (Comma separated, Optional)") },
                                                    singleLine = true,
                                                    enabled = !field.isIgnored,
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
                                                        enabled = !field.isIgnored,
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
                                                        checked = field.readOnly,
                                                        onCheckedChange = { v ->
                                                            val newFields = fields.toMutableList()
                                                            newFields[index] = field.copy(readOnly = v)
                                                            fields = newFields
                                                        },
                                                        label = "Read Only",
                                                        tooltip = "Field cannot be edited by the user, only populated by imports.",
                                                        enabled = !field.isIgnored,
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider()
                                    }
                                }

                                item {
                                    OutlinedButton(
                                        onClick = {
                                            fields = fields + DynamicFieldModel(name = "New_Field_${fields.size + 1}")
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                        Text("Add Field")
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
                        var discoverFeedback by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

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
                                        discoverFeedback = if (added > 0) "Discovered $added new field${if (added == 1) "" else "s"}" else "No new fields found"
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
            }
        }
    }
}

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
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
            Text(label)
        }
    }
}
