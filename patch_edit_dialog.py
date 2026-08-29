import os
import re

file_path = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace("var isSchemaEditMode by remember { mutableStateOf(false) }", "var isSchemaEditMode by remember { mutableStateOf(false) }\n    var showGlobalSchemaEditor by remember { mutableStateOf(false) }")

new_ui = """
                        VerticalDivider()
                        Surface(
                            modifier =
                                Modifier.width(
                                    360.dp,
                                ).fillMaxHeight(),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            shadowElevation = 8.dp,
                        ) {
                            if (showGlobalSchemaEditor) {
                                SchemaEditorView(
                                    schema = validationRules,
                                    onUpdateSchema = { onUpdateSchema?.invoke(it) },
                                    onClose = { showGlobalSchemaEditor = false },
                                )
                            } else {
                                EditLayoutSettingsPanel(
                                    allFields = validationRules,
                                    editSettings = org.edranor.omnix.ui.components.table.EditLayoutSettings(editVisibleFields),
                                    onUpdateEditSettings = { onUpdateEditSettings?.invoke(it) },
                                    onOpenSchemaEditor = { showGlobalSchemaEditor = true },
                                    onClose = { isSchemaEditMode = false },
                                )
                            }
                        }
"""
content = re.sub(
    r"VerticalDivider\(\)\s*Surface\(\s*modifier =\s*Modifier\.width\([^)]+\)\.fillMaxHeight\(\),\s*color = MaterialTheme\.colorScheme\.surface,\s*tonalElevation = 2\.dp,\s*shadowElevation = 8\.dp,\s*\)\s*\{\s*SchemaEditorView[^}]+\}\s*\}",
    new_ui.strip() + "\n                    }",
    content,
    flags=re.DOTALL
)

with open(file_path, "w") as f:
    f.write(content)
