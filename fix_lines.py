import re

file_path = 'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt'
with open(file_path, 'r') as f:
    content = f.read()

# Fix the broken scopes injections
content = re.sub(
    r'scopes = org\.edranor\.omnix\.feature\.catalog\.domain\.FieldScopes\(detail = org\.edranor\.omnix\.feature\.catalog\.domain\.ScopeDetail\(visible = true\), edit = org\.edranor\.omnix\.feature\.catalog\.domain\.ScopeEdit\(visible = true\)\) 999 else -1,[^)]*\),',
    r'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(visible = isPresentInItem), edit = org.edranor.omnix.feature.catalog.domain.ScopeEdit(visible = isPresentInItem))',
    content
)

# And another one around line 208
content = re.sub(
    r'scopes = org\.edranor\.omnix\.feature\.catalog\.domain\.FieldScopes\(detail = org\.edranor\.omnix\.feature\.catalog\.domain\.ScopeDetail\(visible = true\), edit = org\.edranor\.omnix\.feature\.catalog\.domain\.ScopeEdit\(visible = true\)\)[^)]*\),',
    r'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(visible = true), edit = org.edranor.omnix.feature.catalog.domain.ScopeEdit(visible = true))',
    content
)

with open(file_path, 'w') as f:
    f.write(content)
