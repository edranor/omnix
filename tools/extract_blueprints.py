import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"
with open(filepath, "r") as f:
    content = f.read()

# The mapOf starts at `val FACTORY_LAYOUT_BLUEPRINTS = mapOf(`
# We need to extract the strings.
# The structure is:
# "coins" to """{...}""",
# "stamps" to """{...}""",
# "banknotes" to """{...}"""

# Let's find the map
match = re.search(r'val FACTORY_LAYOUT_BLUEPRINTS =\s*mapOf\(([\s\S]*?)\n    \)', content)
if not match:
    print("Could not find FACTORY_LAYOUT_BLUEPRINTS map")
    exit(1)

map_content = match.group(1)

# Extract each blueprint
patterns = [
    (r'"coins"\s*to\s*"""(\{[\s\S]*?\})""",?', "COIN_LAYOUT_BLUEPRINT"),
    (r'"stamps"\s*to\s*"""(\{[\s\S]*?\})""",?', "STAMP_LAYOUT_BLUEPRINT"),
    (r'"banknotes"\s*to\s*"""(\{[\s\S]*?\})"""', "BANKNOTE_LAYOUT_BLUEPRINT")
]

new_constants = []
new_map_entries = []

remaining_map = map_content
for pattern, const_name in patterns:
    m = re.search(pattern, remaining_map)
    if m:
        json_content = m.group(1)
        new_constants.append(f'    val {const_name} = """{json_content}"""')
        new_map_entries.append(f'            "coins" if "{const_name}" == "COIN_LAYOUT_BLUEPRINT" else "stamps" if "{const_name}" == "STAMP_LAYOUT_BLUEPRINT" else "banknotes" to {const_name}')
        # We'll just build the map manually below

new_map_entries = [
    '            "coins" to COIN_LAYOUT_BLUEPRINT,',
    '            "stamps" to STAMP_LAYOUT_BLUEPRINT,',
    '            "banknotes" to BANKNOTE_LAYOUT_BLUEPRINT'
]

new_map_str = "val FACTORY_LAYOUT_BLUEPRINTS =\n        mapOf(\n" + "\n".join(new_map_entries) + "\n        )"

# Replace the old map with the constants and the new map
replacement = "\n\n".join(new_constants) + "\n\n    " + new_map_str

new_content = content[:match.start()] + replacement + content[match.end()+1:]

with open(filepath, "w") as f:
    f.write(new_content)
print(f"Extracted blueprints in {filepath}")
