import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(filepath, "r") as f:
    content = f.read()

# First, remove ALL `scopes = org.edranor.omnix.feature.catalog.domain.FieldScopes(...)` from the file
content = re.sub(
    r"scopes\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldScopes\([^)]+\)",
    r"",
    content
)

# And remove `edit = org.edranor.omnix.feature.catalog.domain.ScopeEdit(...)` which might be left over if it was multi-line
# Actually let's just do a greedy replace for scopes = FieldScopes(...)
content = re.sub(
    r"scopes\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldScopes\([^)]+\([^)]+\)[^)]*\),?",
    r"",
    content, flags=re.DOTALL
)

# Strip out nested scopes
content = re.sub(
    r"scopes\s*=\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldScopes\([^)]+\)\),?",
    r"",
    content, flags=re.DOTALL
)

# Fallback width: just replace `scopes?.detail?.width` with `"medium"`
content = content.replace("field.scopes?.detail?.width ?: \"medium\"", "\"medium\"")
content = content.replace("field.scopes?.detail?.width", "\"medium\"")
content = content.replace("secDef.scopes?.detail?.width", "\"medium\"")

content = content.replace("field.scopes?.detail?.wrap ?: false", "false")
content = content.replace("field.scopes?.detail?.wrap", "false")

content = content.replace("field.scopes?.detail?.alignment ?: \"center\"", "\"center\"")
content = content.replace("field.scopes?.detail?.alignment", "\"center\"")

content = content.replace("field.scopes?.detail?.showIfEmpty ?: false", "false")
content = content.replace("field.scopes?.detail?.showIfEmpty", "false")

# Remove any lingering `scopes = ...` in the loop
content = re.sub(
    r"scopes\s*=\s*field\.scopes\?\.copy[^,]+,",
    r"",
    content, flags=re.DOTALL
)

# Fix visible check
content = content.replace("field.scopes?.detail?.visible != false", "true")

with open(filepath, "w") as f:
    f.write(content)
print("Cleaned RefDetails!")
