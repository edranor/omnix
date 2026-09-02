import re

filepath = "tools/bake_layouts.py"
with open(filepath, "r") as f:
    content = f.read()

# Remove the JSON elements in ORIGINAL_FIELDS
fields_to_remove = ["major_variant", "minor_variant", "overprint", "variant"]

for field in fields_to_remove:
    # Match block like:
    #   {"name": "minor_variant", ...},
    pattern = r'\s*\{"name": "' + field + r'".*?\},?'
    content = re.sub(pattern, '', content)
    
    # Also remove from lists
    content = content.replace('"' + field + '", ', '')

with open(filepath, "w") as f:
    f.write(content)
print("Removed db fields from bake_layouts.py")
