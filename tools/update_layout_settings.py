import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettings.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace('"fix_catalog_code"', '"fix_Catalog Ref"')

with open(filepath, "w") as f:
    f.write(content)

print("Updated LayoutSettings.kt")
