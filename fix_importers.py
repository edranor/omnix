import re

files = [
    'shared/src/commonMain/kotlin/org/edranor/omnix/importer/OmnixCsvImporter.kt',
    'shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt'
]

for file_path in files:
    with open(file_path, 'r') as f:
        content = f.read()

    content = re.sub(
        r'visibility\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\([^)]*\)', 
        r'scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(visible = false), edit = org.edranor.omnix.feature.catalog.domain.ScopeEdit(visible = false), list = org.edranor.omnix.feature.catalog.domain.ScopeList(visible = false))', 
        content
    )

    with open(file_path, 'w') as f:
        f.write(content)
