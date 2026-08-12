import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/referencedata/ui/SchemaEditorDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# Update 1: Hide expand icon for spacer and section
old_expand_icon = """                                                            if (!field.isIgnored) {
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
                                                            }"""

new_expand_icon = """                                                            if (field.type != "spacer" && field.type != "section") {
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
                                                            }"""

content = content.replace(old_expand_icon, new_expand_icon)

# Update 2: Hide visibility toggle for spacer and section
old_visibility = """                                                                        IconButtonWithTooltip(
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
                                                                        )"""

new_visibility = """                                                                        if (field.type != "spacer" && field.type != "section") {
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
                                                                        }"""

content = content.replace(old_visibility, new_visibility)

# Update 3: Change label of name field based on type
old_label = """                                                            OutlinedTextField(
                                                                value = field.name,
                                                                onValueChange = { n ->
                                                                    if (!isFixed) {
                                                                        val newFields = fields.toMutableList()
                                                                        newFields[index] = field.copy(name = n)
                                                                        fields = newFields
                                                                    }
                                                                },
                                                                label = { Text("Field Name") },"""

new_label = """                                                            OutlinedTextField(
                                                                value = if (field.type == "spacer") "Spacer" else field.name,
                                                                onValueChange = { n ->
                                                                    if (!isFixed && field.type != "spacer") {
                                                                        val newFields = fields.toMutableList()
                                                                        newFields[index] = field.copy(name = n)
                                                                        fields = newFields
                                                                    }
                                                                },
                                                                label = { Text(if (field.type == "section") "Section Name" else if (field.type == "spacer") "Layout Element" else "Field Name") },
                                                                enabled = field.type != "spacer","""
content = content.replace(old_label, new_label)

# Update 4: Change type checks in expanded view
content = content.replace('if (field.type != "spacer") {', 'if (field.type != "spacer" && field.type != "section") {')

# Update 5: Change applyStateToJson to assign sections properly
old_apply = """    // Apply Visual State to JSON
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
    }"""

new_apply = """    // Apply Visual State to JSON
    fun applyStateToJson() {
        var currentSection = "Other"
        val fieldDefs = mutableListOf<org.edranor.timbrix.feature.catalog.domain.FieldDefinition>()
        
        for (field in fields) {
            if (field.type == "section") {
                currentSection = field.name
            }
            
            fieldDefs.add(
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
                    section = currentSection,
                )
            )
        }
        
        jsonSchema =
            prettyJson.encodeToString(kotlinx.serialization.builtins.ListSerializer(org.edranor.timbrix.feature.catalog.domain.FieldDefinition.serializer()), fieldDefs)
    }"""

content = content.replace(old_apply, new_apply)


# Update 6: parseJsonToState to inject missing type=section headers automatically for old schemas
old_parse = """                parsedFields.map { fieldDef ->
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
                }"""

new_parse = """                buildList {
                    var lastSection: String? = null
                    for (fieldDef in parsedFields) {
                        val sec = fieldDef.section ?: "Other"
                        // Inject section header if section changed and it's not explicitly a section header
                        if (sec != lastSection && fieldDef.type != "section") {
                            add(DynamicFieldModel(
                                name = sec,
                                type = "section",
                            ))
                            lastSection = sec
                        } else if (fieldDef.type == "section") {
                            lastSection = fieldDef.name
                        }
                        
                        add(DynamicFieldModel(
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
                            section = sec,
                        ))
                    }
                }"""

content = content.replace(old_parse, new_parse)

with open(file_path, "w") as f:
    f.write(content)
