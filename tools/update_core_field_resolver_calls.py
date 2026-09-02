import os
import re

def process_file(filepath):
    with open(filepath, "r") as f:
        content = f.read()
    
    # We want to replace `CoreFieldResolver.getReferenceValue(it, column.internalName)`
    # with `CoreFieldResolver.getReferenceValue(it, (column as? TableColumn.CoreDetail)?.coreMapping ?: column.internalName)`
    
    # Look for CoreFieldResolver.getReferenceValue(..., column.internalName)
    content = re.sub(
        r'CoreFieldResolver\.getReferenceValue\(([^,]+),\s*column\.internalName\)',
        r'CoreFieldResolver.getReferenceValue(\1, (column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName)',
        content
    )
    
    content = re.sub(
        r'CoreFieldResolver\.getInventoryValue\(([^,]+),\s*column\.internalName\)',
        r'CoreFieldResolver.getInventoryValue(\1, (column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName)',
        content
    )
    
    with open(filepath, "w") as f:
        f.write(content)

process_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemCard.kt")
process_file("shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/DataTableRow.kt")
process_file("shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/DataTableView.kt")
process_file("shared/src/commonMain/kotlin/org/edranor/omnix/exporter/InventoryExporter.kt")
process_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogGalleryView.kt")

print("Updated CoreFieldResolver calls.")
