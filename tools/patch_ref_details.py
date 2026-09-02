import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(filepath, "r") as f:
    content = f.read()

# First, let's create a LocalFieldDefinition structure instead of modifying FieldDefinition globally for just this screen,
# OR we can just use the fact that the original schema FieldDefinition doesn't have scopes anymore,
# but the UI logic in ReferenceItemDetailsScreen can just build an internal `data class DetailFieldState` directly!

# What if we just use a tuple or a temporary data class to hold the UI state?
# Let's define it at the top of ReferenceItemDetailsScreen.kt:
new_data_classes = """
data class LocalDetailScope(
    val width: String = "medium",
    val visible: Boolean = true,
    val alignment: String = "start",
    val wrap: Boolean = false,
    val showIfEmpty: Boolean = false
)
data class LocalFieldDef(
    val name: String,
    val type: String = "text",
    val label: String? = null,
    val template: String? = null,
    val import_aliases: List<String>? = null,
    val section: String? = null,
    val detailScope: LocalDetailScope? = null
)
"""

content = content.replace("package org.edranor.omnix.feature.catalog.ui", "package org.edranor.omnix.feature.catalog.ui\n" + new_data_classes)

# Now, we replace usages in this file.
content = content.replace("org.edranor.omnix.feature.catalog.domain.FieldDefinition", "LocalFieldDef")

# Replace FieldScopes(...) with detailScope = LocalDetailScope(...)
content = re.sub(
    r"scopes =\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldScopes\([^)]+\)",
    r"detailScope = LocalDetailScope()",
    content
)

# And replace `field.scopes?.detail?.` with `field.detailScope?.`
content = content.replace("scopes?.detail?", "detailScope?")
content = content.replace("scopes?.detail", "detailScope")

# Remove `edit = ...` and `list = ...`
# (Handled by the regex above)

# Fix where it accesses schema! schema is List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>
# We need to map schema to LocalFieldDef!
content = content.replace("val schema = layoutState.schema", "val schema = layoutState.schema.map { LocalFieldDef(name = it.name, type = it.type, label = it.label, template = it.template, import_aliases = it.import_aliases, section = null, detailScope = LocalDetailScope()) }")

with open(filepath, "w") as f:
    f.write(content)
print("Patched RefDetails!")
