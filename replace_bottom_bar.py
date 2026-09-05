import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "r") as f:
    content = f.read()

pattern = re.compile(r'bottomBar = \{.*?androidx\.compose\.material3\.Surface.*?val currentDataset = .*?// RHS.*?\n\s+\}\n\s+\}\n\s+\},', re.DOTALL)

replacement = """bottomBar = {
            val currentDataset = savedDatasets.find { it.queryString == searchQuery && searchQuery.isNotEmpty() }
            val activeCat = categories.find { it.id == activeCategoryId }
            org.edranor.omnix.feature.catalog.ui.components.ItemDetailsBottomAppBar(
                activeDatabaseName = activeDatabaseName,
                activeCategoryName = activeCat?.name,
                currentDatasetName = currentDataset?.name,
                navState = navState,
                totalCount = totalCount,
                databaseTotalItems = databaseTotalItems,
                searchQuery = searchQuery,
                onPrevious = viewModel::navigateToPrevious,
                onNext = viewModel::navigateToNext,
            )
        },"""

if pattern.search(content):
    content = pattern.sub(replacement, content)
    with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "w") as f:
        f.write(content)
    print("Replaced bottom bar")
else:
    print("Pattern not found")

