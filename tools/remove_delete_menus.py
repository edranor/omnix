import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "r") as f:
    content = f.read()

content = re.sub(r'\s*if\s*\(onDeleteDataFileRequested\s*!=\s*null\)\s*\{[^{}]*NavigationDrawerItem\([^{}]*label\s*=\s*\{\s*Text\("Delete Data File\.\.\."\)\s*\}[^{}]*\)[^{}]*\}', '', content)
content = re.sub(r'\s*if\s*\(onDeleteDatabaseRequested\s*!=\s*null\)\s*\{[^{}]*NavigationDrawerItem\([^{}]*label\s*=\s*\{\s*Text\("Delete Database\.\.\."\)\s*\}[^{}]*\)[^{}]*\}', '', content)

content = re.sub(r'\s*onDeleteDatabaseRequested:\s*\(\(\)\s*->\s*Unit\)\?\s*=\s*null,', '', content)
content = re.sub(r'\s*onDeleteDataFileRequested:\s*\(\(\)\s*->\s*Unit\)\?\s*=\s*null,', '', content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "w") as f:
    f.write(content)
