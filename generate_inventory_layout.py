import os

catalog_file = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/presentation/CatalogLayoutViewModel.kt"
inventory_file = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/inventory/presentation/InventoryLayoutViewModel.kt"

os.makedirs(os.path.dirname(inventory_file), exist_ok=True)

with open(catalog_file, "r") as f:
    code = f.read()

# Make the changes
code = code.replace("package org.edranor.timbrix.feature.catalog.presentation", "package org.edranor.timbrix.feature.inventory.presentation\n\nimport org.edranor.timbrix.feature.catalog.presentation.CatalogColumn\nimport org.edranor.timbrix.feature.catalog.presentation.ColumnAlignment")
code = code.replace("CatalogLayoutViewModel", "InventoryLayoutViewModel")
code = code.replace("CatalogColumn.defaultColumns", "(CatalogColumn.defaultColumns + listOf(CatalogColumn.InventoryStatus, CatalogColumn.Location, CatalogColumn.PurchasePrice, CatalogColumn.AcquisitionDate))")
code = code.replace("CatalogColumn.availableStaticColumns", "(CatalogColumn.availableStaticColumns + listOf(CatalogColumn.InventoryStatus, CatalogColumn.Location, CatalogColumn.PurchasePrice, CatalogColumn.AcquisitionDate))")

# Prepend inv_ to all SETTING_ constants
import re
code = re.sub(r'const val SETTING_([A-Z_]+) = "(.*)"', r'const val SETTING_\1 = "inv_\2"', code)

with open(inventory_file, "w") as f:
    f.write(code)

print(f"Created {inventory_file}")
