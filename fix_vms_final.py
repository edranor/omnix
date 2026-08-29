import os
import re

def fix(filepath, scope_prefix):
    with open(filepath, "r") as f:
        content = f.read()

    # Find the line "fun updateDetailFields("
    idx = content.find("fun updateDetailFields(")
    if idx == -1:
        print(f"NOT FOUND in {filepath}")
        return
        
    # We want to keep everything before `idx`
    clean_content = content[:idx]
    
    new_funcs = f"""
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
        _state.update {{
            it.copy(detailSettings = it.detailSettings.copy(generalFields = generalFields, specificsFields = specificsFields, hiddenFields = hiddenFields))
        }}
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
        _state.update {{
            it.copy(editSettings = it.editSettings.copy(visibleFields = visibleFields))
        }}
    }}
}}
"""
    with open(filepath, "w") as f:
        f.write(clean_content + new_funcs)

fix("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "CATALOG")
fix("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt", "INVENTORY")

