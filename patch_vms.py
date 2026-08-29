import os

def patch_vm(filepath):
    with open(filepath, "r") as f:
        content = f.read()

    # Detail
    old_detail_sig = """    fun updateDetailSettings(generalFields: List<String>, specificsFields: List<String>, hiddenFields: List<String>) {"""
    new_detail_sig = """    fun updateDetailSettings(layoutElements: List<String>) {"""
    content = content.replace(old_detail_sig, new_detail_sig)

    old_detail_body = """            generalFields,
            specificsFields,
            hiddenFields,
            cat,
        )
        _state.update {
            it.copy(detailSettings = it.detailSettings.copy(generalFields = generalFields, specificsFields = specificsFields, hiddenFields = hiddenFields))
        }"""
    new_detail_body = """            layoutElements,
            cat,
        )
        _state.update {
            it.copy(detailSettings = it.detailSettings.copy(layoutElements = layoutElements))
        }"""
    content = content.replace(old_detail_body, new_detail_body)
    
    # Edit
    old_edit_sig = """    fun updateEditSettings(visibleFields: List<String>) {"""
    new_edit_sig = """    fun updateEditSettings(layoutElements: List<String>) {"""
    content = content.replace(old_edit_sig, new_edit_sig)
    
    old_edit_body = """            visibleFields,
            cat,
        )
        _state.update {
            it.copy(editSettings = it.editSettings.copy(visibleFields = visibleFields))
        }"""
    new_edit_body = """            layoutElements,
            cat,
        )
        _state.update {
            it.copy(editSettings = it.editSettings.copy(layoutElements = layoutElements))
        }"""
    content = content.replace(old_edit_body, new_edit_body)
    
    # Detail update in code
    old_detail_in_code = """    fun updateDetailFields(
        general: List<String>,
        specifics: List<String>,
        hidden: List<String>,
    ) {
        _state.update {
            it.copy(detailSettings = it.detailSettings.copy(generalFields = general, specificsFields = specifics, hiddenFields = hidden))
        }
    }"""
    new_detail_in_code = """    fun updateDetailFields(layoutElements: List<String>) {
        _state.update {
            it.copy(detailSettings = it.detailSettings.copy(layoutElements = layoutElements))
        }
    }"""
    content = content.replace(old_detail_in_code, new_detail_in_code)

    # Edit update in code (toggleEditField is now obsolete since we will have a visual builder, but we can fix it)
    old_toggle_edit = """    fun toggleEditField(fieldId: String) {
        val current = _state.value.editSettings.visibleFields
        val updated = if (current.contains(fieldId)) current - fieldId else current + fieldId

        // Ensure they are ordered according to allColumns or simply save the new list
        val ordered =
            _state.value.allColumns.filter { it.id in updated }.map { it.id } +
                updated.filter { id -> _state.value.allColumns.none { col -> col.id == id } }

        _state.update { it.copy(editSettings = it.editSettings.copy(visibleFields = ordered)) }
        // removed saveSetting fallback
    }"""
    new_toggle_edit = """    fun toggleEditField(fieldId: String) {
        val current = _state.value.editSettings.layoutElements
        val updated = if (current.contains(fieldId)) current - fieldId else current + fieldId
        
        val ordered =
            _state.value.allColumns.filter { it.id in updated }.map { it.id } +
                updated.filter { id -> _state.value.allColumns.none { col -> col.id == id } }

        _state.update { it.copy(editSettings = it.editSettings.copy(layoutElements = ordered)) }
    }"""
    content = content.replace(old_toggle_edit, new_toggle_edit)

    with open(filepath, "w") as f:
        f.write(content)

patch_vm("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt")
patch_vm("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt")
