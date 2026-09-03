import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "r") as f:
    app_kt = f.read()

app_kt = app_kt.replace(" * @param onDeleteDataFileRequested Callback invoked to delete an exported data file.\n", "")
app_kt = app_kt.replace("    onDeleteDataFileRequested: (() -> Unit)? = null,\n", "")

to_remove_data = """                                if (onDeleteDataFileRequested != null) {
                                    NavigationDrawerItem(
                                        label = { Text("Delete Data File...") },
                                        selected = false,
                                        onClick = { onDeleteDataFileRequested() },
                                        modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    )
                                }"""
app_kt = app_kt.replace(to_remove_data, "")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "w") as f:
    f.write(app_kt)


with open("desktopApp/src/main/kotlin/org/edranor/omnix/Main.kt", "r") as f:
    main_kt = f.read()

main_kt = main_kt.replace("var showDeleteDataFileDialog by remember { mutableStateOf(false) }", "")
main_kt = main_kt.replace("""                        onDeleteDataFileRequested = {
                            showDeleteDataFileDialog = true
                        },""", "")

dialog_block = """                        if (showDeleteDataFileDialog) {
                            val transferDir = getTransferLocation(appSettingsPrefs)
                            val files =
                                remember(fileRefreshTrigger) {
                                    File(transferDir).listFiles { f ->
                                        f.extension == "csv" || f.extension == "json"
                                    }?.map { it.name } ?: emptyList()
                                }

                            org.edranor.omnix.ui.DeleteDataFileDialog(
                                availableFiles = files,
                                onDismiss = { showDeleteDataFileDialog = false },
                                onFileDeleted = { file ->
                                    val targetFile = File(transferDir, file)
                                    if (targetFile.exists()) {
                                        targetFile.delete()
                                        fileRefreshTrigger++
                                    }
                                },
                            )
                        }"""
main_kt = main_kt.replace(dialog_block, "")

with open("desktopApp/src/main/kotlin/org/edranor/omnix/Main.kt", "w") as f:
    f.write(main_kt)
