import os
import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
with open(filepath, "r") as f:
    content = f.read()

# Replace TooltipArea with TooltipBox

old_tooltip = """
                                                TooltipArea(
                                                    tooltip = {
                                                        Surface(
                                                            modifier = Modifier.padding(8.dp),
                                                            elevation = 4.dp,
                                                            shape = MaterialTheme.shapes.small
                                                        ) {
                                                            Text("Delete from Schema", modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall)
                                                        }
                                                    }
                                                ) {"""

new_tooltip = """
                                                androidx.compose.material3.TooltipBox(
                                                    positionProvider = androidx.compose.material3.TooltipDefaults.rememberTooltipPositionProvider(),
                                                    tooltip = { androidx.compose.material3.PlainTooltip { Text("Delete from Schema") } },
                                                    state = androidx.compose.material3.rememberTooltipState(),
                                                ) {"""
content = content.replace(old_tooltip, new_tooltip)

with open(filepath, "w") as f:
    f.write(content)
print("Updated SchemaEditorView.kt")
