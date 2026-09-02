import re
filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(filepath, "r") as f:
    content = f.read()

# Delete lines containing ScopeDetail
content = re.sub(r".*ScopeDetail.*?\n", "", content)

# Delete lines containing FieldScopes
content = re.sub(r".*FieldScopes.*?\n", "", content)

with open(filepath, "w") as f:
    f.write(content)
