import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/DataTableRow.kt"
with open(filepath, "r") as f:
    content = f.read()

# Add the variable declaration inside the loop
content = content.replace(
    'val column = resolved.column',
    '''val column = resolved.column
            val mappingKey = (column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName'''
)

# Replace checks
content = content.replace('column.internalName == "catalog_code"', 'mappingKey == "catalog_code"')
content = content.replace('column.internalName == "source_ref"', 'mappingKey == "source_ref"')
content = content.replace('column.internalName == "image"', 'mappingKey == "image"')
content = content.replace('column.internalName.equals("variant", ignoreCase = true)', 'mappingKey.equals("variant", ignoreCase = true)')
content = content.replace('column.internalName.equals("title", ignoreCase = true)', 'mappingKey.equals("title", ignoreCase = true)') # just in case

# Clean up the previous explicit casts in the else block
content = content.replace(
    'org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(it, (column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName)',
    'org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(it, mappingKey)'
)
content = content.replace(
    'org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getInventoryValue(item, (column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName)',
    'org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getInventoryValue(item, mappingKey)'
)

# And remove the debug println
content = re.sub(r'println\("DEBUG DataTableRow:.*?\n\s*', '', content)


with open(filepath, "w") as f:
    f.write(content)
