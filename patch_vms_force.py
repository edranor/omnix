import re

def force_replace(filepath, scope_prefix):
    with open(filepath, "r") as f:
        content = f.read()

    # Find updateDetailSettings
    idx1 = content.find("fun updateDetailSettings(")
    idx2 = content.find("fun updateEditSettings(")
    
    if idx1 == -1 or idx2 == -1:
        print(f"Error in {filepath}")
        return
        
    # Replace from idx1 to the end
    clean_content = content[:idx1]
    
    new_funcs = f"""fun updateDetailSettings(layoutElements: List<String>) {{
        val catId = activeCategoryId.value
        val cat = catId?.let {{ categoriesRepository?.getCategoryById(it)?.code }}
        settingsManager.saveDetailSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.{scope_prefix}_DETAILS,
            layoutElements,
            cat,
        )
        _state.update {{
            it.copy(detailSettings = it.detailSettings.copy(layoutElements = layoutElements))
        }}
    }}

    fun updateEditSettings(layoutElements: List<String>) {{
        val catId = activeCategoryId.value
        val cat = catId?.let {{ categoriesRepository?.getCategoryById(it)?.code }}
        settingsManager.saveEditSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.{scope_prefix}_EDIT,
            layoutElements,
            cat,
        )
        _state.update {{
            it.copy(editSettings = it.editSettings.copy(layoutElements = layoutElements))
        }}
    }}
}}
"""
    with open(filepath, "w") as f:
        f.write(clean_content + new_funcs)

force_replace("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "CATALOG")
force_replace("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt", "INVENTORY")
