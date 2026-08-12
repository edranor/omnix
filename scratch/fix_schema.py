import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/referencedata/ui/SchemaEditorDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# I will replace some of the long lines manually:
replacements = {
    'import_aliases = field.importAliases.split(",").map { it.trim() }.filter { it.isNotBlank() }.takeIf { it.isNotEmpty() },': 'import_aliases = field.importAliases\n    .split(",")\n    .map { it.trim() }\n    .filter { it.isNotBlank() }\n    .takeIf { it.isNotEmpty() },',
    'allowed_values = field.allowedValues.split(",").map { it.trim() }.filter { it.isNotBlank() }.takeIf { it.isNotEmpty() },': 'allowed_values = field.allowedValues\n    .split(",")\n    .map { it.trim() }\n    .filter { it.isNotBlank() }\n    .takeIf { it.isNotEmpty() },',
    'fields = listOf(DynamicFieldModel(name = "New_Field_${fields.size + 1}")) + fields': 'fields = listOf(\n    DynamicFieldModel(name = "New_Field_${fields.size + 1}")\n) + fields',
    'enabled = !field.isIgnored && !org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(field.name),': 'enabled = !field.isIgnored &&\n    !org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(field.name),',
    'if (!field.isIgnored && !org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(field.name)) typeExpanded = it': 'if (!field.isIgnored &&\n    !org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(field.name)\n) {\n    typeExpanded = it\n}',
    'val newFields = fields.toMutableList()\n                                                                                        newFields[index] = field.copy(editorWidth = w)\n                                                                                        fields = newFields\n                                                                                        widthExpanded = false': 'val newFields = fields.toMutableList()\nnewFields[index] = field.copy(editorWidth = w)\nfields = newFields\nwidthExpanded = false',
    'tooltip = "Field cannot be edited by the user, only populated by imports.",': 'tooltip = "Field cannot be edited by the user, "\n    + "only populated by imports.",',
    'val currentFixedFields = fields.filter { org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(it.name) }.map { it.name.lowercase() }': 'val currentFixedFields = fields.filter {\n    org.edranor.timbrix.feature.catalog.domain.FixedFields.isFixedField(it.name)\n}.map { it.name.lowercase() }',
    'val missingFixedFields = org.edranor.timbrix.feature.catalog.domain.FixedFields.core_field_names.filter { it !in currentFixedFields }': 'val missingFixedFields = org.edranor.timbrix.feature.catalog.domain.FixedFields\n    .core_field_names\n    .filter { it !in currentFixedFields }',
}

for k, v in replacements.items():
    content = content.replace(k, v)

with open(file_path, "w") as f:
    f.write(content)
