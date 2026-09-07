import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogScreen.kt", "r") as f:
    content = f.read()

replacements = [
    (r"viewModel\.setPage", r"viewModel.setPage"),
    (r"viewModel\.loadMajorVariants", r"viewModel.loadMajorVariants"),
    (r"viewModel\.loadMinorVariants", r"viewModel.loadMinorVariants"),
    (r"viewModel\.loadOverprintVariants", r"viewModel.loadOverprintVariants"),
    (r"viewModel\.saveImage", r"viewModel.saveImage"),
    (r"viewModel\.loadImageBlob", r"viewModel.loadImageBlob"),
    (r"viewModel\.deleteReferenceItem", r"viewModel.deleteReferenceItem"),
    (r"viewModel\.executeTool", r"viewModel.executeTool"),
    (r"viewModel\.getOrphanKeys", r"viewModel.getOrphanKeys"),
    (r"viewModel\.getCategorySchema", r"viewModel.getCategorySchema"),
    (r"viewModel\.updateCategorySchema", r"viewModel.updateCategorySchema"),
    (r"viewModel\.saveCategorySchemaAsBlueprint", r"viewModel.saveCategorySchemaAsBlueprint"),
    (r"viewModel\.triggerReapplySchema", r"viewModel.triggerReapplySchema"),
]

for old, new in replacements:
    content = re.sub(old, new, content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogScreen.kt", "w") as f:
    f.write(content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ExportDialog.kt", "r") as f:
    content = f.read()

replacements = [
    (r"viewModel\.setSearchQuery", r"viewModel.setSearchQuery"),
    (r"viewModel\.exportJson", r"viewModel.exportJson"),
    (r"viewModel\.exportCsv", r"viewModel.exportCsv"),
]

for old, new in replacements:
    content = re.sub(old, new, content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ExportDialog.kt", "w") as f:
    f.write(content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/components/CatalogDialogOrchestrator.kt", "r") as f:
    content = f.read()

replacements = [
    (r"viewModel\.setSearchQuery", r"viewModel.setSearchQuery"),
    (r"viewModel\.getFieldSuggestions", r"viewModel.getFieldSuggestions"),
    (r"viewModel\.getMatchCount", r"viewModel.getMatchCount"),
    (r"viewModel\.setSortQuery", r"viewModel.setSortQuery"),
    (r"viewModel\.deleteAllMatchingItems", r"viewModel.deleteAllMatchingItems"),
]

for old, new in replacements:
    content = re.sub(old, new, content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/components/CatalogDialogOrchestrator.kt", "w") as f:
    f.write(content)
