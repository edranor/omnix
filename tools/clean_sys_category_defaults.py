import re
import json

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"
with open(filepath, "r") as f:
    content = f.read()

# First rename the constants
content = content.replace("GENERIC_FORM_LAYOUT_TEMPLATE", "GENERIC_CATEGORY_SCHEMA_DEFAULT")
content = content.replace("BASE_FORM_LAYOUT_TEMPLATE", "BASE_CATEGORY_SCHEMA_DEFAULT")
content = content.replace("STAMP_FORM_LAYOUT_TEMPLATE", "STAMP_CATEGORY_SCHEMA_DEFAULT")
content = content.replace("COIN_FORM_LAYOUT_TEMPLATE", "COIN_CATEGORY_SCHEMA_DEFAULT")
content = content.replace("BANKNOTE_FORM_LAYOUT_TEMPLATE", "BANKNOTE_CATEGORY_SCHEMA_DEFAULT")

# Now we need to parse each JSON block and remove sections/spacers
def clean_json_block(match):
    json_str = match.group(1)
    try:
        data = json.loads(json_str)
        # Filter out sections and spacers
        cleaned = [item for item in data if item.get("type") not in ["section", "spacer"]]
        
        # Ensure we format it nicely
        formatted_json = json.dumps(cleaned, indent=2)
        return '"""\n' + formatted_json + '\n"""'
    except Exception as e:
        print(f"Error parsing JSON: {e}")
        return match.group(0)

# Replace all """ [ ... ] """ blocks that look like lists
content = re.sub(r'"""\s*(\[\s*\{[\s\S]*?\}\s*\])\s*"""', clean_json_block, content)

with open(filepath, "w") as f:
    f.write(content)
print("Cleaned SysCategoryDefaults.kt")
