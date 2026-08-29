import os

def insert_funcs(filepath, scope_prefix):
    with open(filepath, "r") as f:
        content = f.read()
    
    # find the last '}'
    last_brace_index = content.rfind('}')
    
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
    new_content = content[:last_brace_index] + funcs + "\n}\n"
    with open(filepath, "w") as f:
        f.write(new_content)

insert_funcs("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "CATALOG")
insert_funcs("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt", "INVENTORY")
