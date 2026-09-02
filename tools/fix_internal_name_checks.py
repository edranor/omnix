import os
import re

def fix_file(filepath):
    with open(filepath, "r") as f:
        content = f.read()

    # We want to replace `<var>.internalName == "<string>"` 
    # with `((<var> as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: <var>.internalName) == "<string>"`
    # But wait, what if it's `?.internalName`?
    
    # Generic regex for `.internalName == "..."`
    # Match `(\w+)\.internalName == "([^"]+)"`
    content = re.sub(
        r'(\w+)\.internalName == "([^"]+)"',
        r'(((\1 as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: \1.internalName) == "\2")',
        content
    )
    
    content = re.sub(
        r'(\w+)\?\.internalName == "([^"]+)"',
        r'(((\1 as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: \1?.internalName) == "\2")',
        content
    )
    
    with open(filepath, "w") as f:
        f.write(content)

fix_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogGalleryView.kt")
fix_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemCard.kt")
fix_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditDetailsTab.kt")
fix_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt")

print("Fixed internalName checks")
