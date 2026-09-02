import os
import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace("androidx.compose.material3.TooltipBox", "TooltipBox")
content = content.replace("androidx.compose.material3.TooltipDefaults.rememberTooltipPositionProvider()", "TooltipDefaults.rememberTooltipPositionProvider()")
content = content.replace("androidx.compose.material3.PlainTooltip", "PlainTooltip")
content = content.replace("androidx.compose.material3.rememberTooltipState()", "rememberTooltipState()")

with open(filepath, "w") as f:
    f.write(content)
print("Updated SchemaEditorView.kt")
