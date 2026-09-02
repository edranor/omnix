import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"
with open(filepath, "r") as f:
    content = f.read()

# Replace block:
#  {
#    "name": "Tags",
#    "type": "tags"
#  },
pattern = r'\s*\{\s*"name": "Tags",\s*"type": "tags"\s*\},'
new_content = re.sub(pattern, '', content)

with open(filepath, "w") as f:
    f.write(new_content)
print("Removed Tags from SysCategoryDefaults.kt")
