import re

file_path = 'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt'
with open(file_path, 'r') as f:
    content = f.read()

# 1. Fix in_details usages
content = content.replace("field.visibility.in_details >= 0", "field.scopes?.detail?.visible != false")
content = content.replace("fieldsBySection[sec]?.sortBy { it.visibility.in_details }", "// No longer sort by in_details")

# 2. Fix field.visibility accesses
content = content.replace("field.visibility.editor_width", "field.scopes?.detail?.width ?: \"medium\"")
content = content.replace("field.visibility.alignment", "field.scopes?.detail?.alignment ?: \"center\"")
content = content.replace("field.visibility.show_if_empty", "field.scopes?.detail?.showIfEmpty ?: false")
content = content.replace("field.wrap", "field.scopes?.detail?.wrap ?: false")

# 3. Fix secDef
content = content.replace("secDef.visibility.editor_width", 'secDef.scopes?.detail?.width ?: if (secName.equals("Images", ignoreCase = true)) "small" else "full"')

# 4. Fix instantiations
def replacer1(m):
    return 'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(visible = true), edit = org.edranor.omnix.feature.catalog.domain.ScopeEdit(visible = true))'
content = re.sub(r'visibility\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\(\s*in_editor\s*=\s*999,\s*in_details\s*=\s*999,\s*in_lists\s*=\s*999,\s*in_inventory_raw\s*=\s*999,\s*\)', replacer1, content)

def replacer2(m):
    return 'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(visible = isPresentInItem), edit = org.edranor.omnix.feature.catalog.domain.ScopeEdit(visible = isPresentInItem))'
content = re.sub(r'visibility\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\(\s*in_editor\s*=\s*if\s*\(isPresentInItem\)\s*999\s*else\s*-1,\s*in_details\s*=\s*if\s*\(isPresentInItem\)\s*999\s*else\s*-1,\s*in_lists\s*=\s*-1,\s*in_inventory_raw\s*=\s*-1,\s*\)', replacer2, content)

def replacer3(m):
    return 'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(visible = true), edit = org.edranor.omnix.feature.catalog.domain.ScopeEdit(visible = true))'
content = re.sub(r'visibility\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\(\s*in_editor\s*=\s*999,\s*in_details\s*=\s*999,\s*in_lists\s*=\s*-1,\s*in_inventory_raw\s*=\s*-1,\s*\)', replacer3, content)

# 5. Fix copy instantiations around 818
def replacer4(m):
    return 'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(width = element.width))'
content = re.sub(r'visibility\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\(editor_width\s*=\s*element\.width\)', replacer4, content)

def replacer5(m):
    return 'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(width = defaultWidth))'
content = re.sub(r'visibility\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\(editor_width\s*=\s*defaultWidth\)', replacer5, content)

# 6. Fix complex copy around 864
old_block = """                                    wrap = element.wrap,
                                    visibility =
                                        field.visibility.copy(
                                            editor_width = newWidth,
                                            alignment = element.alignment,
                                            show_if_empty = element.reserveSpace,
                                        ),"""
new_block = """                                    scopes = field.scopes?.copy(detail = field.scopes.detail?.copy(width = newWidth, alignment = element.alignment, showIfEmpty = element.reserveSpace, wrap = element.wrap) ?: org.edranor.omnix.feature.catalog.domain.ScopeDetail(width = newWidth, alignment = element.alignment, showIfEmpty = element.reserveSpace, wrap = element.wrap)) ?: org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(width = newWidth, alignment = element.alignment, showIfEmpty = element.reserveSpace, wrap = element.wrap)),"""
content = content.replace(old_block, new_block)

with open(file_path, 'w') as f:
    f.write(content)
print("Done!")
