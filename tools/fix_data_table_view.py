import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/DataTableView.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace(
    'it.column.internalName == "catalog_code"',
    '((it.column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: it.column.internalName) == "catalog_code"'
)

content = content.replace(
    'it.column.internalName == "source_ref"',
    '((it.column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: it.column.internalName) == "source_ref"'
)

with open(filepath, "w") as f:
    f.write(content)
