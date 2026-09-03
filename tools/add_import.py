filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogItemImage.kt"
with open(filepath, "r") as f:
    content = f.read()

if "import androidx.compose.material3.LocalContentColor" not in content:
    content = content.replace("import androidx.compose.material3.*", "import androidx.compose.material3.*\nimport androidx.compose.material3.LocalContentColor")

with open(filepath, "w") as f:
    f.write(content)
print("Added LocalContentColor import")
