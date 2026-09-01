import re

file_path = 'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt'
with open(file_path, 'r') as f:
    content = f.read()

# Replace FieldVisibility(...) with FieldScopes(...)
def replacer(match):
    # Depending on what it is, just make a FieldScopes object
    # The original looks like:
    # org.edranor.omnix.feature.catalog.domain.FieldVisibility(
    #     in_editor = 999,
    #     in_details = 999,
    #     in_lists = 999,
    #     in_inventory_raw = 999,
    # )
    # If in_details is -1, visible = false.
    content_inside = match.group(0)
    in_details_match = re.search(r'in_details\s*=\s*(.*?),', content_inside)
    in_editor_match = re.search(r'in_editor\s*=\s*(.*?),', content_inside)
    
    det_val = in_details_match.group(1) if in_details_match else "999"
    ed_val = in_editor_match.group(1) if in_editor_match else "999"
    
    det_vis = "false" if "-1" in det_val else "true"
    if "if" in det_val:
        det_vis = det_val.replace("999", "true").replace("-1", "false")
        
    ed_vis = "false" if "-1" in ed_val else "true"
    if "if" in ed_val:
        ed_vis = ed_val.replace("999", "true").replace("-1", "false")
    
    return f'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(visible = {det_vis}), edit = org.edranor.omnix.feature.catalog.domain.ScopeEdit(visible = {ed_vis}))'

content = re.sub(r'visibility\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\([^)]*\)', replacer, content)

# Also fix the editor_width copying logic inside ReferenceItemDetailsScreen.kt
# visibility = field.visibility.copy(editor_width = element.width) -> scopes = field.scopes?.copy(detail = field.scopes?.detail?.copy(width = element.width) ?: ScopeDetail(width = element.width)) ?: FieldScopes(detail = ScopeDetail(width = element.width))
content = re.sub(
    r'visibility\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\(editor_width\s*=\s*element\.width\)', 
    r'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(width = element.width))', 
    content
)

content = re.sub(
    r'visibility\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\(editor_width\s*=\s*defaultWidth\)', 
    r'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(width = defaultWidth))', 
    content
)

# Fix field.visibility.copy block around line 865
copy_block = r"""visibility\s*=\s*field\.visibility\.copy\(\s*editor_width\s*=\s*newWidth,\s*alignment\s*=\s*element\.alignment,\s*show_if_empty\s*=\s*element\.reserveSpace,\s*\)"""
new_block = r"""scopes = field.scopes?.copy(detail = field.scopes.detail?.copy(width = newWidth, alignment = element.alignment, showIfEmpty = element.reserveSpace) ?: org.edranor.omnix.feature.catalog.domain.ScopeDetail(width = newWidth, alignment = element.alignment, showIfEmpty = element.reserveSpace)) ?: org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(width = newWidth, alignment = element.alignment, showIfEmpty = element.reserveSpace))"""
content = re.sub(copy_block, new_block, content, flags=re.MULTILINE|re.DOTALL)

with open(file_path, 'w') as f:
    f.write(content)
