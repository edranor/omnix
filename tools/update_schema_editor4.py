import os
import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
with open(filepath, "r") as f:
    content = f.read()

# Add import if missing
if "import androidx.compose.material3.PlainTooltip" not in content:
    content = content.replace(
        "import androidx.compose.material3.MaterialTheme",
        "import androidx.compose.material3.MaterialTheme\nimport androidx.compose.material3.PlainTooltip"
    )

with open(filepath, "w") as f:
    f.write(content)
print("Updated SchemaEditorView.kt")
