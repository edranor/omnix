package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.edranor.timbrix.feature.catalog.domain.ValidationRule
import org.edranor.timbrix.theme.Dimens

data class DynamicFieldModel(
    val name: String,
    val type: String = "text",
    val regex: String? = null,
    val allowedValues: String = "", // Comma-separated
    val inAvailable: Boolean = true,
    val inTable: Boolean = false,
    val inCard: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemaEditorDialog(
    initialUiSchema: String,
    initialValidationSchema: String,
    onDismiss: () -> Unit,
    onSave: (uiSchema: String, validationSchema: String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    // JSON Tab State
    var jsonUiSchema by remember { mutableStateOf(if (initialUiSchema.isBlank()) "{}" else initialUiSchema) }
    var jsonValidationSchema by remember { mutableStateOf(if (initialValidationSchema.isBlank()) "{}" else initialValidationSchema) }
    var jsonError by remember { mutableStateOf<String?>(null) }

    // Visual Tab State
    var fields by remember { mutableStateOf<List<DynamicFieldModel>>(emptyList()) }
    var staticAvailable by remember { mutableStateOf<List<String>>(emptyList()) }
    var staticTable by remember { mutableStateOf<List<String>>(emptyList()) }
    var staticCard by remember { mutableStateOf<List<String>>(emptyList()) }
    var jsonToVisualParsed by remember { mutableStateOf(false) }

    // Parse JSON into Visual State
    fun parseJsonToState() {
        try {
            val uiJson = Json.parseToJsonElement(if (jsonUiSchema.isBlank()) "{}" else jsonUiSchema).jsonObject
            val valJson = Json.parseToJsonElement(if (jsonValidationSchema.isBlank()) "{}" else jsonValidationSchema).jsonObject

            val valRules =
                try {
                    Json.decodeFromJsonElement<Map<String, ValidationRule>>(valJson)
                } catch (e: Exception) {
                    emptyMap()
                }

            val avail = uiJson["available_columns"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
            val table = uiJson["default_table_columns"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
            val card = uiJson["default_card_columns"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()

            staticAvailable = avail.filter { !it.startsWith("dyn_") }
            staticTable = table.filter { !it.startsWith("dyn_") }
            staticCard = card.filter { !it.startsWith("dyn_") }

            val dynNames = (avail + table + card).filter { it.startsWith("dyn_") }.map { it.removePrefix("dyn_") }.toSet()
            val allNames = dynNames + valRules.keys

            val parsedFields =
                allNames.map { name ->
                    val rule = valRules[name]
                    DynamicFieldModel(
                        name = name,
                        type = rule?.type ?: "text",
                        regex = rule?.regex,
                        allowedValues = rule?.allowed_values?.joinToString(", ") ?: "",
                        inAvailable = avail.contains("dyn_$name"),
                        inTable = table.contains("dyn_$name"),
                        inCard = card.contains("dyn_$name"),
                    )
                }.sortedBy { it.name }

            fields = parsedFields
            jsonError = null
            jsonToVisualParsed = true
        } catch (e: Exception) {
            jsonError = "Invalid JSON: ${e.message}"
            jsonToVisualParsed = false
        }
    }

    // Apply Visual State to JSON
    fun applyStateToJson() {
        val valRules =
            fields.associate { field ->
                val rule =
                    ValidationRule(
                        type = field.type.takeIf { it != "text" } ?: "text",
                        regex = field.regex?.takeIf { it.isNotBlank() },
                        allowed_values =
                            field.allowedValues.split(
                                ",",
                            ).map { it.trim() }.filter { it.isNotBlank() }.takeIf { it.isNotEmpty() },
                    )
                field.name to rule
            }
        jsonValidationSchema = Json.encodeToString(valRules)

        val avail = staticAvailable + fields.filter { it.inAvailable }.map { "dyn_${it.name}" }
        val table = staticTable + fields.filter { it.inTable }.map { "dyn_${it.name}" }
        val card = staticCard + fields.filter { it.inCard }.map { "dyn_${it.name}" }

        val oldUiJson =
            try {
                Json.parseToJsonElement(if (jsonUiSchema.isBlank()) "{}" else jsonUiSchema).jsonObject
            } catch (e: Exception) {
                buildJsonObject {}
            }

        val newUiJson =
            buildJsonObject {
                oldUiJson.forEach { (k, v) ->
                    if (k !in listOf("available_columns", "default_table_columns", "default_card_columns")) {
                        put(k, v)
                    }
                }
                if (avail.isNotEmpty()) put("available_columns", JsonArray(avail.map { JsonPrimitive(it) }))
                if (table.isNotEmpty()) put("default_table_columns", JsonArray(table.map { JsonPrimitive(it) }))
                if (card.isNotEmpty()) put("default_card_columns", JsonArray(card.map { JsonPrimitive(it) }))
            }

        jsonUiSchema = Json.encodeToString(newUiJson)
    }

    LaunchedEffect(Unit) {
        parseJsonToState()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(0.9f),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge)) {
                Text("Manage Schema", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = {
                            if (selectedTab == 1) parseJsonToState()
                            if (jsonError == null) selectedTab = 0
                        },
                        text = { Text("Visual Builder") },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            if (selectedTab == 0) applyStateToJson()
                            selectedTab = 1
                        },
                        text = { Text("JSON Editor") },
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                if (jsonError != null) {
                    Text(jsonError!!, color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (selectedTab == 0 && jsonToVisualParsed) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                            items(fields.size) { index ->
                                val field = fields[index]
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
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
                                            IconButton(onClick = {
                                                val newFields = fields.toMutableList()
                                                newFields.removeAt(index)
                                                fields = newFields
                                            }) {
                                                Icon(Icons.Default.Delete, "Delete Field")
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                                            var typeExpanded by remember { mutableStateOf(false) }
                                            ExposedDropdownMenuBox(
                                                expanded = typeExpanded,
                                                onExpandedChange = { typeExpanded = it },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                OutlinedTextField(
                                                    value = field.type,
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    label = { Text("Type") },
                                                    modifier = Modifier.menuAnchor(),
                                                )
                                                ExposedDropdownMenu(
                                                    expanded = typeExpanded,
                                                    onDismissRequest = { typeExpanded = false },
                                                ) {
                                                    listOf("text", "number").forEach { t ->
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
                                                modifier = Modifier.weight(1f),
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                        OutlinedTextField(
                                            value = field.allowedValues,
                                            onValueChange = { v ->
                                                val newFields = fields.toMutableList()
                                                newFields[index] = field.copy(allowedValues = v)
                                                fields = newFields
                                            },
                                            label = { Text("Allowed Values (Comma separated, Optional)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )

                                        Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = field.inAvailable,
                                                onCheckedChange = { v ->
                                                    val newFields = fields.toMutableList()
                                                    newFields[index] = field.copy(inAvailable = v)
                                                    fields = newFields
                                                },
                                            )
                                            Text("Available")
                                            Spacer(modifier = Modifier.width(Dimens.paddingMedium))

                                            Checkbox(
                                                checked = field.inTable,
                                                onCheckedChange = { v ->
                                                    val newFields = fields.toMutableList()
                                                    newFields[index] = field.copy(inTable = v)
                                                    fields = newFields
                                                },
                                            )
                                            Text("Table Default")
                                            Spacer(modifier = Modifier.width(Dimens.paddingMedium))

                                            Checkbox(
                                                checked = field.inCard,
                                                onCheckedChange = { v ->
                                                    val newFields = fields.toMutableList()
                                                    newFields[index] = field.copy(inCard = v)
                                                    fields = newFields
                                                },
                                            )
                                            Text("Card Default")
                                        }
                                    }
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
                    } else if (selectedTab == 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                            OutlinedTextField(
                                value = jsonUiSchema,
                                onValueChange = { jsonUiSchema = it },
                                label = { Text("uiSchema (JSON)") },
                                modifier = Modifier.fillMaxWidth().weight(1f),
                            )
                            OutlinedTextField(
                                value = jsonValidationSchema,
                                onValueChange = { jsonValidationSchema = it },
                                label = { Text("validationSchema (JSON)") },
                                modifier = Modifier.fillMaxWidth().weight(1f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.paddingLarge))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(Dimens.paddingMedium))
                    Button(
                        onClick = {
                            if (selectedTab == 0) applyStateToJson()
                            try {
                                Json.parseToJsonElement(if (jsonUiSchema.isBlank()) "{}" else jsonUiSchema)
                                Json.parseToJsonElement(if (jsonValidationSchema.isBlank()) "{}" else jsonValidationSchema)
                                onSave(jsonUiSchema, jsonValidationSchema)
                            } catch (e: Exception) {
                                jsonError = "Cannot save. Invalid JSON: ${e.message}"
                            }
                        },
                        enabled = jsonError == null || selectedTab == 1,
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
