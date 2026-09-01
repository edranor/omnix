import re

file_path = 'shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt'
with open(file_path, 'r') as f:
    content = f.read()

content = re.sub(
    r'visibility\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\([^)]*\)', 
    r'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(visible = true), edit = org.edranor.omnix.feature.catalog.domain.ScopeEdit(visible = true), list = org.edranor.omnix.feature.catalog.domain.ScopeList(visible = false))', 
    content
)

with open(file_path, 'w') as f:
    f.write(content)
