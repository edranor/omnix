import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "r") as f:
    content = f.read()

replacement = """            if (showCoreSchemaEditor) {
                org.edranor.omnix.feature.settings.ui.CoreSchemaEditorDialog(
                    coreSchemaManager = coreSchemaManager,
                    onSaved = {
                        val resolvedSchema = coreSchemaManager.getCoreSchema()
                        org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns =
                            resolvedSchema.map {
                                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail(it.name, it.label ?: it.name, coreMapping = it.core_mapping)
                            }
                        showCoreSchemaEditor = false
                    },
                    onDismissRequest = { showCoreSchemaEditor = false },
                )
            }
            if (showImportOverridesEditor) {
                androidx.compose.ui.window.Dialog(
                    onDismissRequest = { showImportOverridesEditor = false },
                    properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize()) {
                        org.edranor.omnix.feature.referencedata.ui.ImportOverridesEditor(
                            onClose = { showImportOverridesEditor = false }
                        )
                    }
                }
            }"""

content = re.sub(r'            if \(showCoreSchemaEditor\) \{\s*org\.edranor\.omnix\.feature\.settings\.ui\.CoreSchemaEditorDialog\([\s\S]*?onDismissRequest = \{ showCoreSchemaEditor = false \},\s*\)\s*\}', replacement, content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "w") as f:
    f.write(content)
