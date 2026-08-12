import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace(
    "androidx.compose.material.icons.outlined.Lock",
    "androidx.compose.material.icons.Icons.Default.Lock"
)
content = content.replace(
    "org.edranor.timbrix.core.ui.Dimens.iconSmall",
    "org.edranor.timbrix.theme.Dimens.iconSmall"
)
content = content.replace(
    "org.edranor.timbrix.core.presentation.ui.Dimens.iconSmall",
    "org.edranor.timbrix.theme.Dimens.iconSmall"
)

with open(file_path, "w") as f:
    f.write(content)
