import os
import re

file_path = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

# Add showSchemaEditor state
content = content.replace(
    "var showSettings by remember { mutableStateOf(false) }",
    "var showSettings by remember { mutableStateOf(false) }\n    var showSchemaEditor by remember { mutableStateOf(false) }"
)

# Replace SchemaEditorView instantiation
new_ui = """
                            if (showSchemaEditor) {
                                SchemaEditorView(
                                    schema = fullSchema,
                                    onUpdateSchema = viewModel::updateCategorySchema,
                                    showCatalogsAsTab = showCatalogsAsTab,
                                    onUpdateShowCatalogsAsTab = settingsViewModel::updateShowCatalogsAsTab,
                                    showTagsAsTab = showTagsAsTab,
                                    onUpdateShowTagsAsTab = settingsViewModel::updateShowTagsAsTab,
                                    onToggleSide = { panelOnLeft = !panelOnLeft },
                                    onClose = { showSchemaEditor = false },
                                    onSaveAsBlueprint = { schema, onSuccess -> viewModel.saveCategorySchemaAsBlueprint(schema, onSuccess) },
                                )
                            } else {
                                DetailLayoutSettingsPanel(
                                    allFields = fullSchema.map { it.field },
                                    detailSettings = layoutState.detailSettings,
                                    onUpdateDetailSettings = layoutViewModel::updateDetailSettings,
                                    onOpenSchemaEditor = { showSchemaEditor = true },
                                    onClose = { showSettings = false }
                                )
                            }
"""
content = re.sub(
    r"SchemaEditorView\(\s*schema = fullSchema,.*?onSaveAsBlueprint = .*?\n\s*\)",
    new_ui.strip(),
    content,
    flags=re.DOTALL
)

with open(file_path, "w") as f:
    f.write(content)
