import re

with open("desktopApp/src/main/kotlin/org/edranor/omnix/Main.kt", "r") as f:
    content = f.read()

to_remove = """                        onDeleteDatabaseRequested = {
                            showDeleteDatabaseDialog = true
                        },
                        onDeleteDataFileRequested = {
                            showDeleteDataFileDialog = true
                        },"""

content = content.replace(to_remove, "")

with open("desktopApp/src/main/kotlin/org/edranor/omnix/Main.kt", "w") as f:
    f.write(content)
