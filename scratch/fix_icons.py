import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# Fix the unresolved references
content = content.replace(
    "androidx.compose.material.icons.Icons.Outlined.Lock",
    "androidx.compose.material.icons.outlined.Lock"
)
content = content.replace(
    "Dimens.iconSmall",
    "org.edranor.timbrix.core.ui.Dimens.iconSmall"
)

with open(file_path, "w") as f:
    f.write(content)
