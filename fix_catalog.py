import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogScreen.kt", "r") as f:
    content = f.read()

replacements = [
    (r"val variantCache by viewModel\.variantCache\.collectAsState\(\)", r"val variantCache = state.variantCache"),
    (r"val customTools by viewModel\.customTools\.collectAsState\(\)", r"val tools = state.customTools"),
    (r"val categories by viewModel\.categories\.collectAsState\(\)", r"val categories = state.categories"),
    (r"val activeCategoryId by viewModel\.activeCategoryId\.collectAsState\(\)", r"val activeCategoryId = state.activeCategoryId"),
    (r"val searchQuery by viewModel\.searchQuery\.collectAsState\(\)", r"val searchQuery = state.searchQuery"),
    (r"val sortQuery by viewModel\.sortQuery\.collectAsState\(\)", r"val sortQuery = state.sortQuery"),
    (r"val currentPage by viewModel\.currentPage\.collectAsState\(\)", r"val currentPage = state.currentPage"),
    (r"val activeDatabaseName by viewModel\.activeDatabaseName\.collectAsState\(\)", r"val activeDatabaseName = state.activeDatabaseName"),
    (r"val databaseTotalItems by viewModel\.databaseTotalItems\.collectAsState\(\)", r"val databaseTotalItems = state.databaseTotalItems"),
]

for old, new in replacements:
    content = re.sub(old, new, content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogScreen.kt", "w") as f:
    f.write(content)
