import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"
with open(filepath, "r") as f:
    content = f.read()

fields_to_remove = ["major_variant", "minor_variant", "overprint", "variant"]

for field in fields_to_remove:
    # Match block like:
    #  {
    #    "name": "major_variant",
    #    "label": "Major Variant"
    #  },
    # or with scopes, etc.
    # We can use a regex that matches from { "name": "field_name" ... up to },
    pattern = r'\s*\{\s*"name":\s*"' + field + r'"[^}]*\},?'
    content = re.sub(pattern, '', content)

with open(filepath, "w") as f:
    f.write(content)
print("Removed db fields from SysCategoryDefaults.kt")
