import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace(
    "import androidx.compose.material.icons.filled.Search",
    "import androidx.compose.material.icons.filled.Search\nimport androidx.compose.material.icons.filled.Lock"
)

content = content.replace(
    "androidx.compose.material.icons.Icons.Default.Lock",
    "Icons.Default.Lock"
)

with open(file_path, "w") as f:
    f.write(content)
