import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/presentation/ItemDetailsViewModel.kt"
with open(file_path, "r") as f:
    content = f.read()

old_filter = 'rules.filter { it.autocomplete || it.type == "tags" }.forEach { rule ->'
new_filter = 'rules.filter { it.autocomplete || it.type == "tags" || it.name.equals(org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION, ignoreCase = true) }.forEach { rule ->'
content = content.replace(old_filter, new_filter)

with open(file_path, "w") as f:
    f.write(content)
