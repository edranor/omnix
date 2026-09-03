filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogItemImage.kt"
with open(filepath, "r") as f:
    content = f.read()

import_statement = "import androidx.compose.material3.LocalContentColor\n"
content = content.replace("import androidx.compose.material3.MaterialTheme\n", import_statement + "import androidx.compose.material3.MaterialTheme\n")

with open(filepath, "w") as f:
    f.write(content)
print("Added LocalContentColor import")
