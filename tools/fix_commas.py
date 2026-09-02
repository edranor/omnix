import re

def fix_commas(filepath):
    with open(filepath, "r") as f:
        content = f.read()

    # Replace `, \n )` or similar with `\n )`
    # FieldDefinition( ... , \n )
    
    content = re.sub(r",(\s*\))", r"\1", content)
    
    # Also handle the missing `section` property in ReferenceItemDetailsScreen line 874:
    # e.g., `schema.firstOrNull { it.type == "section" && it.name.equals(secName, ignoreCase = true) }`
    # Replace `it.section` with `it.name` or remove the check entirely if it's there? Wait, line 874 says:
    # e: Unresolved reference 'section'.
    # Because there is no `it.section`. Let's see what's on line 874.
    content = re.sub(r"it\.section\?\.takeIf \{ it\.isNotBlank\(\) \} \?: defaultSection", "defaultSection", content)
    # What about it.section == ...?
    
    with open(filepath, "w") as f:
        f.write(content)

fix_commas("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt")
fix_commas("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt")

print("Fixed commas!")
