import os

def insert_funcs(filepath, scope_prefix):
    with open(filepath, "r") as f:
        content = f.read()
    
    funcs = f"""
    fun updateDetailSettings(generalFields: List<String>, specificsFields: List<String>, hiddenFields: List<String>) {{
        val catId = activeCategoryId.value
        val cat = catId?.let {{ categoriesRepository?.getCategoryById(it)?.code }}
        settingsManager.saveDetailSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.{scope_prefix}_DETAILS,
            generalFields,
            specificsFields,
            hiddenFields,
            cat,
        )
        refreshLayouts()
    }}

    fun updateEditSettings(visibleFields: List<String>) {{
        val catId = activeCategoryId.value
        val cat = catId?.let {{ categoriesRepository?.getCategoryById(it)?.code }}
        settingsManager.saveEditSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.{scope_prefix}_EDIT,
            visibleFields,
            cat,
        )
        refreshLayouts()
    }}
"""
    content = content.replace("    fun updateFieldVisibility(", funcs + "\n    fun updateFieldVisibility(")
    with open(filepath, "w") as f:
        f.write(content)

insert_funcs("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "CATALOG")
insert_funcs("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt", "INVENTORY")
