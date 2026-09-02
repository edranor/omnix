import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogGalleryView.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace("column.internalName", "(column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName")

with open(filepath, "w") as f:
    f.write(content)

print("Fixed gallery view.")
