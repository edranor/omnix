import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/App.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace(
    'org.edranor.omnix.ui.components.table.TableColumn.CoreDetail(it.name, it.label ?: it.name)',
    'org.edranor.omnix.ui.components.table.TableColumn.CoreDetail(it.name, it.label ?: it.name, coreMapping = it.core_mapping)'
)

with open(filepath, "w") as f:
    f.write(content)

