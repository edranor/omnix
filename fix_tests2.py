import os

def fix_test_file(path):
    with open(path, 'r') as f:
        content = f.read()
    
    methods = [
        "setLayoutMode",
        "toggleColumn",
        "toggleTableRepeatedTitleColumn",
        "toggleCardRepeatedTitleColumn",
        "setColumnWeight",
        "toggleColumnAlignment",
        "reorderColumn",
        "setColumnAbbreviation",
        "updateDetailSettings",
        "setDetailColumnAbbreviation",
        "setCardColumnSpacing",
        "setCardImageSpacing",
        "setCardImageSize",
        "setCardMaxHeight",
        "setCardTitleFieldCount",
        "setCardTitleFontSize",
        "setCardTitleSpacing",
        "toggleCardShowImages",
        "setTableTitleFieldCount",
        "setTableColumnSpacing",
        "resetTableToBlueprint",
        "resetDetailToBlueprint",
        "resetToBlueprint",
    ]
    
    for method in methods:
        content = content.replace(f"viewModel.{method}(", f"viewModel.layoutManager.{method}(")
        content = content.replace(f"layoutViewModel.{method}(", f"layoutViewModel.layoutManager.{method}(")
        
    with open(path, 'w') as f:
        f.write(content)

test_files = [
    "shared/src/jvmTest/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModelTest.kt",
    "shared/src/jvmTest/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogViewModelTest.kt",
    "shared/src/jvmTest/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModelTest.kt"
]

for file in test_files:
    fix_test_file(file)
    print(f"Fixed {file}")
