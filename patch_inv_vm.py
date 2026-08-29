import os
import re

file_path = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt"
with open(file_path, "r") as f:
    content = f.read()

new_funcs = """
    fun updateDetailSettings(
        generalFields: List<String>,
        specificsFields: List<String>,
        hiddenFields: List<String>,
    ) {
        val catId = activeCategoryId.value
        val cat = catId?.let { categoriesRepository?.getCategoryById(it)?.code }
        settingsManager.saveDetailSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_DETAILS,
            generalFields,
            specificsFields,
            hiddenFields,
            cat,
        )
        refreshLayouts()
    }
"""
content = content.replace("    fun updateFieldVisibility(", new_funcs + "\n    fun updateFieldVisibility(")

with open(file_path, "w") as f:
    f.write(content)
