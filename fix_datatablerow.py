import re

file_path = 'shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/DataTableRow.kt'
with open(file_path, 'r') as f:
    content = f.read()

old_block = """                    } else if (column.internalName.equals("variant", ignoreCase = true)) {
                        val fallbackText = if (column is TableColumn.DynamicDetail) {
                            item?.referenceItem?.details?.let { json ->
                                json[column.jsonKey]?.kotlinx.serialization.json.jsonPrimitive?.contentOrNull
                                    ?: column.aliases.firstNotNullOfOrNull { json[it]?.kotlinx.serialization.json.jsonPrimitive?.contentOrNull }
                            }
                        } else null
                        
                        item.referenceItem?.let { refItem ->"""

new_block = """                    } else if (column.internalName.equals("variant", ignoreCase = true)) {
                        val fallbackText = if (column is TableColumn.DynamicDetail) {
                            item?.referenceItem?.details?.let { json ->
                                json[column.jsonKey]?.jsonPrimitive?.contentOrNull
                                    ?: column.aliases.firstNotNullOfOrNull { json[it]?.jsonPrimitive?.contentOrNull }
                            }
                        } else null
                        
                        item.referenceItem?.let { refItem ->"""

content = content.replace(old_block, new_block)

with open(file_path, 'w') as f:
    f.write(content)
