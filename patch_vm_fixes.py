import os

def fix_funcs(filepath):
    with open(filepath, "r") as f:
        content = f.read()
    
    # Remove refreshLayouts() and add state updates
    
    new_funcs = """
    fun updateDetailSettings(generalFields: List<String>, specificsFields: List<String>, hiddenFields: List<String>) {
        val catId = activeCategoryId.value
        val cat = catId?.let { categoriesRepository?.getCategoryById(it)?.code }
        settingsManager.saveDetailSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS,
            generalFields,
            specificsFields,
            hiddenFields,
            cat,
        )
        _state.update {
            it.copy(detailSettings = it.detailSettings.copy(generalFields = generalFields, specificsFields = specificsFields, hiddenFields = hiddenFields))
        }
    }

    fun updateEditSettings(visibleFields: List<String>) {
        val catId = activeCategoryId.value
        val cat = catId?.let { categoriesRepository?.getCategoryById(it)?.code }
        settingsManager.saveEditSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT,
            visibleFields,
            cat,
        )
        _state.update {
            it.copy(editSettings = it.editSettings.copy(visibleFields = visibleFields))
        }
    }
"""
    
    content = content.replace(
        "fun updateDetailSettings(generalFields: List<String>, specificsFields: List<String>, hiddenFields: List<String>) {",
        "// REMOVED old updateDetailSettings\nfun oldUpdateDetailSettings() {"
    )
    content = content.replace(
        "fun updateEditSettings(visibleFields: List<String>) {",
        "// REMOVED old updateEditSettings\nfun oldUpdateEditSettings() {"
    )
    
    last_brace_index = content.rfind('}')
    new_content = content[:last_brace_index] + new_funcs + "\n}\n"
    
    with open(filepath, "w") as f:
        f.write(new_content)

fix_funcs("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt")

def fix_funcs_inv(filepath):
    with open(filepath, "r") as f:
        content = f.read()
    
    new_funcs = """
    fun updateDetailSettings(generalFields: List<String>, specificsFields: List<String>, hiddenFields: List<String>) {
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
        _state.update {
            it.copy(detailSettings = it.detailSettings.copy(generalFields = generalFields, specificsFields = specificsFields, hiddenFields = hiddenFields))
        }
    }

    fun updateEditSettings(visibleFields: List<String>) {
        val catId = activeCategoryId.value
        val cat = catId?.let { categoriesRepository?.getCategoryById(it)?.code }
        settingsManager.saveEditSettings(
            catId,
            org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_EDIT,
            visibleFields,
            cat,
        )
        _state.update {
            it.copy(editSettings = it.editSettings.copy(visibleFields = visibleFields))
        }
    }
"""
    
    content = content.replace(
        "fun updateDetailSettings(generalFields: List<String>, specificsFields: List<String>, hiddenFields: List<String>) {",
        "// REMOVED old updateDetailSettings\nfun oldUpdateDetailSettings() {"
    )
    content = content.replace(
        "fun updateEditSettings(visibleFields: List<String>) {",
        "// REMOVED old updateEditSettings\nfun oldUpdateEditSettings() {"
    )
    
    last_brace_index = content.rfind('}')
    new_content = content[:last_brace_index] + new_funcs + "\n}\n"
    
    with open(filepath, "w") as f:
        f.write(new_content)

fix_funcs_inv("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt")

