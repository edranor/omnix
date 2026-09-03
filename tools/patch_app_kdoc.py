import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "r") as f:
    content = f.read()

content = content.replace(" * @param onDeleteDatabaseRequested Callback invoked to delete a database.\n", "")
content = content.replace(" * @param onDeleteDataFileRequested Callback invoked to delete an exported data file.\n", "")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "w") as f:
    f.write(content)
