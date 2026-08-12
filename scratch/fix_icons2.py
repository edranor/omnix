import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# Replace the incorrect import with Icons.Default.Lock
content = content.replace(
    "androidx.compose.material.icons.outlined.Lock",
    "androidx.compose.material.icons.Icons.Default.Lock"
)
content = content.replace(
    "org.edranor.timbrix.core.ui.Dimens.iconSmall",
    "org.edranor.timbrix.core.presentation.ui.Dimens.iconSmall"
) # It seems Dimens was in core.presentation.ui

with open(file_path, "w") as f:
    f.write(content)
