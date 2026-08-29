import os
import re

def patch(file_path, scope):
    with open(file_path, "r") as f:
        content = f.read()

    new_funcs = f"""
    fun updateEditSettings(
        visibleFields: List<String>,
    ) {{
        val catId = activeCategoryId.value
        val cat = catId?.let {{ categoriesRepository?.getCategoryById(it)?.code }}
        settingsManager.saveEditSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.{scope},
            visibleFields,
            cat,
        )
        refreshLayouts()
    }}
"""
    content = content.replace("    fun updateDetailSettings(", new_funcs + "\n    fun updateDetailSettings(")
    with open(file_path, "w") as f:
        f.write(content)

patch("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "CATALOG_EDIT")
patch("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt", "INVENTORY_EDIT")
