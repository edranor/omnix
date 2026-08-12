import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/referencedata/ui/SchemaEditorDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# 1. Update parseJsonToState
old_parse = """                buildList {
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

new_parse = """                parsedFields.map { fieldDef ->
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
content = content.replace(old_parse, new_parse)

# 2. Update applyStateToJson
old_apply = """        var currentSection = "Other"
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
                            .filter { it.isNotBlank() },
                    autocomplete = field.autocomplete,
                    import_aliases =
                        field.importAliases
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotBlank() },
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
        }"""

new_apply = """        val fieldDefs = fields.map { field ->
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
        }"""
content = content.replace(old_apply, new_apply)
# wait, taking care of `.takeIf { it.isNotEmpty() }` which I broke in my manual transcription of old_apply

# 3. Update Dropdown logic
old_dropdown = """                                                                        ExposedDropdownMenu(
                                                                            expanded = sectionExpanded,
                                                                            onDismissRequest = { sectionExpanded = false },
                                                                        ) {
                                                                            listOf("core", "details", "other").forEach { s ->"""

new_dropdown = """                                                                        ExposedDropdownMenu(
                                                                            expanded = sectionExpanded,
                                                                            onDismissRequest = { sectionExpanded = false },
                                                                        ) {
                                                                            val dynamicSections = fields.filter { it.type == "section" }.map { it.name }
                                                                            val choices = if (dynamicSections.isNotEmpty()) dynamicSections else listOf("core", "details", "other")
                                                                            choices.forEach { s ->"""
content = content.replace(old_dropdown, new_dropdown)

# 4. Filter sections out of `displayFields` completely and render them independently?
# Wait, if they are rendered independently, we have to change the UI layout heavily.
# Instead, let's keep them in the same list, but they are just part of the same `fields` list. 
# They CAN drag them! But maybe dragging them interleaves them.
# What if we sort them so sections are ALWAYS at the top?
old_displayFields = """                                        val displayFields =
                                            if (isSortedAlphabetically) {
                                                fields.sortedBy { it.name }
                                            } else {
                                                fields
                                            }"""
new_displayFields = """                                        val displayFields =
                                            if (isSortedAlphabetically) {
                                                fields.sortedWith(compareBy({ it.type != "section" }, { it.name }))
                                            } else {
                                                fields.sortedBy { it.type != "section" }
                                            }"""
content = content.replace(old_displayFields, new_displayFields)


with open(file_path, "w") as f:
    f.write(content)
