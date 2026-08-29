import os

def patch_manager(filepath):
    with open(filepath, "r") as f:
        content = f.read()

    # Detail loading
    old_detail_load = """        val generalFields = layout.properties["generalFields"]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        val specificsFields = layout.properties["specificsFields"]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        val hiddenFields = layout.properties["hiddenFields"]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()

        return DetailLayoutSettings(
            generalFields = generalFields,
            specificsFields = specificsFields,
            hiddenFields = hiddenFields,
            abbreviations = loadAbbreviations(layout),
        )"""
    new_detail_load = """        val layoutElements = layout.properties["layoutElements"]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        
        return DetailLayoutSettings(
            layoutElements = layoutElements,
            abbreviations = loadAbbreviations(layout),
        )"""
    content = content.replace(old_detail_load, new_detail_load)

    # Edit loading
    old_edit_load = """        val visibleFields = layout.properties["visibleFields"]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        return EditLayoutSettings(visibleFields)"""
    new_edit_load = """        val layoutElements = layout.properties["layoutElements"]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        return EditLayoutSettings(layoutElements)"""
    content = content.replace(old_edit_load, new_edit_load)

    # Detail saving
    old_detail_save_sig = """    fun saveDetailSettings(
        categoryId: String?,
        scope: LayoutScope,
        generalFields: List<String>,
        specificsFields: List<String>,
        hiddenFields: List<String>,
        categoryCode: String? = null,
    ) {"""
    new_detail_save_sig = """    fun saveDetailSettings(
        categoryId: String?,
        scope: LayoutScope,
        layoutElements: List<String>,
        categoryCode: String? = null,
    ) {"""
    content = content.replace(old_detail_save_sig, new_detail_save_sig)

    old_detail_save_body = """        val props = layout.properties.toMutableMap()
        props["generalFields"] = generalFields.joinToString(",")
        props["specificsFields"] = specificsFields.joinToString(",")
        props["hiddenFields"] = hiddenFields.joinToString(",")"""
    new_detail_save_body = """        val props = layout.properties.toMutableMap()
        props["layoutElements"] = layoutElements.joinToString(",")"""
    content = content.replace(old_detail_save_body, new_detail_save_body)

    # Edit saving
    old_edit_save_sig = """    fun saveEditSettings(
        categoryId: String?,
        scope: LayoutScope,
        visibleFields: List<String>,
        categoryCode: String? = null,
    ) {"""
    new_edit_save_sig = """    fun saveEditSettings(
        categoryId: String?,
        scope: LayoutScope,
        layoutElements: List<String>,
        categoryCode: String? = null,
    ) {"""
    content = content.replace(old_edit_save_sig, new_edit_save_sig)

    old_edit_save_body = """        val props = layout.properties.toMutableMap()
        props["visibleFields"] = visibleFields.joinToString(",")"""
    new_edit_save_body = """        val props = layout.properties.toMutableMap()
        props["layoutElements"] = layoutElements.joinToString(",")"""
    content = content.replace(old_edit_save_body, new_edit_save_body)

    with open(filepath, "w") as f:
        f.write(content)

patch_manager("shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettingsManager.kt")
