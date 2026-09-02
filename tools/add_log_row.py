import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/DataTableRow.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace(
    'val value =',
    '''println("DEBUG DataTableRow: col.id=${column.id}, internalName=${column.internalName}, isCoreDetail=${column is org.edranor.omnix.ui.components.table.TableColumn.CoreDetail}, coreMapping=${(column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping}")
                        val value ='''
)

with open(filepath, "w") as f:
    f.write(content)
