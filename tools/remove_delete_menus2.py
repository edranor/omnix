import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "r") as f:
    content = f.read()

content = content.replace("    onDeleteDatabaseRequested: (() -> Unit)? = null,", "")
content = content.replace("    onDeleteDataFileRequested: (() -> Unit)? = null,", "")

to_remove_data = """                                if (onDeleteDataFileRequested != null) {
                                    NavigationDrawerItem(
                                        label = { Text("Delete Data File...") },
                                        selected = false,
                                        onClick = { onDeleteDataFileRequested() },
                                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    )
                                }"""

to_remove_db = """                                if (onDeleteDatabaseRequested != null) {
                                    NavigationDrawerItem(
                                        label = { Text("Delete Database...") },
                                        selected = false,
                                        onClick = { onDeleteDatabaseRequested() },
                                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    )
                                }"""

content = content.replace(to_remove_data, "")
content = content.replace(to_remove_db, "")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "w") as f:
    f.write(content)
