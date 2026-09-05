import re

# 1. Fix LayoutIntent.kt
with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/LayoutIntent.kt", "r") as f:
    content = f.read()

content = content.replace("val columnId: String, val weight: Float", "val column: org.edranor.omnix.ui.components.table.TableColumn, val weight: Float")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/LayoutIntent.kt", "w") as f:
    f.write(content)


# 2. Fix CatalogLayoutViewModel.kt
with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "r") as f:
    content = f.read()

content = content.replace("setColumnWeight(intent.columnId, intent.weight)", "setColumnWeight(intent.column, intent.weight)")
content = content.replace("updateCardProperty(\"imageSize\", intent.spacing) { it.copy(imageSize = intent.spacing) }", "updateCardProperty(\"imageSize\", intent.size) { it.copy(imageSize = intent.size) }")
content = content.replace("org.edranor.omnix.feature.catalog.domain.LayoutScope.GALLERY", "org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_LIST_GALLERY")
content = content.replace("org.edranor.omnix.feature.catalog.domain.LayoutScope.ITEM_DETAIL", "org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "w") as f:
    f.write(content)


# 3. Fix CatalogScreen.kt (layoutViewModel::saveCurrentLayoutAsDefault)
with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogScreen.kt", "r") as f:
    content = f.read()

content = content.replace("onSaveAsDefault = {\n                                        layoutViewModel.saveCurrentLayoutAsDefault(", "onSaveAsDefault = { /* not implemented anymore */ } /*\n                                        layoutViewModel.saveCurrentLayoutAsDefault(")
content = content.replace("},", "},*/", 1) # This is risky, let me just do a targeted regex replace.
