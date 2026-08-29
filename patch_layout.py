import os

def patch_layout_settings(filepath):
    with open(filepath, "r") as f:
        content = f.read()

    # DetailLayoutSettings
    old_detail = """data class DetailLayoutSettings(
    val generalFields: List<String>,
    val specificsFields: List<String>,
    val hiddenFields: List<String>,
    val abbreviations: Map<String, String>,
)"""
    new_detail = """data class DetailLayoutSettings(
    val layoutElements: List<String>,
    val abbreviations: Map<String, String>,
)"""
    
    content = content.replace(old_detail, new_detail)

    # EditLayoutSettings
    old_edit = """data class EditLayoutSettings(
    val visibleFields: List<String> = emptyList(),
)"""
    new_edit = """data class EditLayoutSettings(
    val layoutElements: List<String> = emptyList(),
)"""
    
    content = content.replace(old_edit, new_edit)

    # LayoutState defaults
    old_default = """val detailSettings: DetailLayoutSettings = DetailLayoutSettings(emptyList(), emptyList(), emptyList(), emptyMap()),"""
    new_default = """val detailSettings: DetailLayoutSettings = DetailLayoutSettings(emptyList(), emptyMap()),"""
    
    content = content.replace(old_default, new_default)

    with open(filepath, "w") as f:
        f.write(content)

patch_layout_settings("shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettings.kt")
