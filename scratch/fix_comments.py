file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/referencedata/ui/SchemaEditorDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace('val template: String = "", // ignored by default', 'val template: String = "",')
content = content.replace('val importAliases: String = "", // used by imports', 'val importAliases: String = "",')

with open(file_path, "w") as f:
    f.write(content)
