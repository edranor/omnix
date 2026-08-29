def fix(filepath, scope_prefix):
    with open(filepath, "r") as f:
        lines = f.readlines()
    
    # find the line that has "    // removed saveSetting fallback"
    idx = -1
    for i, line in enumerate(lines):
        if "// removed saveSetting fallback" in line:
            idx = i
            break
            
    if idx == -1:
        print(f"Error in {filepath}")
        return
        
    # We keep up to idx + 2 (the closing brace of toggleEditField)
    clean_lines = lines[:idx+2]
    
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
        f.writelines(clean_lines)
        f.write(new_funcs)

fix("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "CATALOG")
fix("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt", "INVENTORY")
