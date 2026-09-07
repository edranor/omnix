import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogScreen.kt", "r") as f:
    content = f.read()

content = content.replace(
    "val items by viewModel.items.collectAsState(initial = null)",
    "val items = state.items"
)
content = content.replace(
    "val totalCount = viewModel.totalItems.collectAsState(initial = 0L).value",
    "val totalCount = state.totalItems"
)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogScreen.kt", "w") as f:
    f.write(content)
