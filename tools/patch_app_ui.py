import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "r") as f:
    content = f.read()

replacement1 = """        var showCoreSchemaEditor by remember { mutableStateOf(false) }
        var showImportOverridesEditor by remember { mutableStateOf(false) }"""

content = content.replace("        var showCoreSchemaEditor by remember { mutableStateOf(false) }", replacement1)

replacement2 = """                                NavigationDrawerItem(
                                    label = { Text("Export Data...") },
                                    selected = false,
                                    onClick = { showExportDialog = true },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )
                                NavigationDrawerItem(
                                    label = { Text("Import Overrides (Global)...") },
                                    selected = false,
                                    onClick = {
                                        showImportOverridesEditor = true
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )"""

content = content.replace("""                                NavigationDrawerItem(
                                    label = { Text("Export Data...") },
                                    selected = false,
                                    onClick = { showExportDialog = true },
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                )""", replacement2)

replacement3 = """            if (showCoreSchemaEditor) {
                androidx.compose.ui.window.Dialog(
                    onDismissRequest = { showCoreSchemaEditor = false },
                    properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize()) {
                        org.edranor.omnix.feature.catalog.ui.CoreSchemaEditor(
                            onClose = { showCoreSchemaEditor = false }
                        )
                    }
                }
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

# Find the block
import re
content = re.sub(r'            if \(showCoreSchemaEditor\) \{\s*androidx\.compose\.ui\.window\.Dialog\(\s*onDismissRequest = \{ showCoreSchemaEditor = false \},\s*properties = androidx\.compose\.ui\.window\.DialogProperties\(usePlatformDefaultWidth = false\)\s*\) \{\s*androidx\.compose\.material3\.Surface\(modifier = Modifier\.fillMaxSize\(\)\) \{\s*org\.edranor\.omnix\.feature\.catalog\.ui\.CoreSchemaEditor\(\s*onClose = \{ showCoreSchemaEditor = false \}\s*\)\s*\}\s*\}\s*\}', replacement3, content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/App.kt", "w") as f:
    f.write(content)
