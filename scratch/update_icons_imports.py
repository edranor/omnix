import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/referencedata/ui/SchemaEditorDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace(
    "import androidx.compose.material.icons.Icons",
    "import androidx.compose.material.icons.Icons\nimport androidx.compose.material.icons.outlined.*"
)

with open(file_path, "w") as f:
    f.write(content)
