import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace(
    "org.edranor.timbrix.theme.Dimens.iconSmall",
    "16.dp"
)

with open(file_path, "w") as f:
    f.write(content)
