import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "r") as f:
    content = f.read()

pattern = re.compile(r'// Header \(Styled like EditItemDialog\)\s+Row\(\s+modifier =.*?HorizontalDivider\(\)', re.DOTALL)

replacement = """// Header
                org.edranor.omnix.feature.catalog.ui.components.ItemDetailsHeader(
                    customTools = customTools,
                    onToolClicked = { tool -> viewModel.executeTool(tool, item) },
                    onWishlistClicked = {
                        allocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED
                        showAllocationDialog = true
                    },
                    onEditClicked = {
                        viewModel.loadItem(itemId)
                        showEditDialog = true
                    },
                    onSettingsClicked = { showSettings = !showSettings },
                    onBackClicked = onBack,
                )
                HorizontalDivider()"""

if pattern.search(content):
    content = pattern.sub(replacement, content)
    with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "w") as f:
        f.write(content)
    print("Replaced header")
else:
    print("Header pattern not found")

