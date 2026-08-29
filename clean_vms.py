import os
import re

def clean_vm(filepath):
    with open(filepath, "r") as f:
        content = f.read()

    # Find the very last occurrence of updateDetailSettings and updateEditSettings
    # Let's just remove all occurrences of oldUpdateDetailSettings, updateDetailSettings, oldUpdateEditSettings, updateEditSettings
    # And insert the final correct version at the bottom.
    
    # We can use regex to remove everything from `// REMOVED old` to the end of the file, or just manually clean it up.
    
    # Actually, let's just strip everything after the first `fun updateDetailFields` which is the last original function.
    idx = content.find("fun updateDetailFields")
    if idx == -1:
        print(f"Error in {filepath}")
        return

    # find the end of updateDetailFields
    idx2 = content.find("fun saveDetailFieldsAsDefault()", idx)
    # The file ends at toggleEditField. Let's find toggleEditField
    idx3 = content.find("fun toggleEditField(fieldId: String)")
    if idx3 != -1:
        # find the end of toggleEditField
        idx4 = content.find("}", content.find("}", idx3) + 1) + 1
        # Everything after idx4 is what we appended. Let's remove it.
        content = content[:idx4] + "\n}\n"

    # Now append the correct ones
    new_funcs = """
    fun updateDetailSettings(generalFields: List<String>, specificsFields: List<String>, hiddenFields: List<String>) {
        val catId = activeCategoryId.value
        val cat = catId?.let { categoriesRepository?.getCategoryById(it)?.code }
        settingsManager.saveDetailSettings(
            catId,
            if (this is org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel) org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_DETAILS else org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_DETAILS,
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
            if (this is org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel) org.edranor.omnix.feature.catalog.domain.LayoutScope.CATALOG_EDIT else org.edranor.omnix.feature.catalog.domain.LayoutScope.INVENTORY_EDIT,
            visibleFields,
            cat,
        )
        _state.update {
            it.copy(editSettings = it.editSettings.copy(visibleFields = visibleFields))
        }
    }
"""
    last_brace = content.rfind("}")
    content = content[:last_brace] + new_funcs + "\n}\n"
    
    with open(filepath, "w") as f:
        f.write(content)

clean_vm("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt")
clean_vm("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt")
