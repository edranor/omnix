import os
import re

catalog_file = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/CatalogScreen.kt"
inventory_file = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/inventory/ui/InventoryListScreen.kt"

os.makedirs(os.path.dirname(inventory_file), exist_ok=True)

with open(catalog_file, "r") as f:
    code = f.read()

# Package & Imports
code = code.replace("package org.edranor.timbrix.feature.catalog.ui", "package org.edranor.timbrix.feature.inventory.ui\n\nimport org.edranor.timbrix.feature.catalog.ui.*\nimport org.edranor.timbrix.feature.inventory.domain.InventoryItemDetailsModel")
code = code.replace("org.edranor.timbrix.feature.catalog.presentation.CatalogViewModel", "org.edranor.timbrix.feature.inventory.presentation.InventoryListViewModel")
code = code.replace("org.edranor.timbrix.feature.catalog.presentation.CatalogLayoutViewModel", "org.edranor.timbrix.feature.inventory.presentation.InventoryLayoutViewModel")
code = code.replace("CatalogViewModel", "InventoryListViewModel")
code = code.replace("CatalogLayoutViewModel", "InventoryLayoutViewModel")

# Function name
code = code.replace("fun CatalogScreen(", "fun InventoryListScreen(")

# Remove some unused states/methods in InventoryListViewModel
code = re.sub(r'val databaseTotalItems by viewModel\.databaseTotalItems\.collectAsState\(\)', '', code)
code = re.sub(r'val activeDatabaseName by viewModel\.activeDatabaseName\.collectAsState\(\)', '', code)
code = re.sub(r'val savedDatasets by viewModel\.savedDatasets\.collectAsState\(\)', '', code)

# Remove Save Dataset dialog
code = re.sub(r'if \(showSaveDatasetDialog\).*?\}\n', '', code, flags=re.DOTALL)
code = re.sub(r'var showSaveDatasetDialog by remember \{ mutableStateOf\(false\) \}\n', '', code)
code = re.sub(r'var showBulkDeleteDialog by remember \{ mutableStateOf\(false\) \}\n', '', code)
code = re.sub(r'if \(showBulkDeleteDialog\).*?BulkDeleteDialog.*?\n\s+\}\n', '', code, flags=re.DOTALL)

# Fix items ?.isEmpty() to check for empty
code = code.replace("items?.isEmpty() == true", "items?.isEmpty() == true")

# We can probably leave most of it alone as it relies on the viewmodel which we duplicated exactly.

with open(inventory_file, "w") as f:
    f.write(code)

print(f"Created {inventory_file}")
