import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"
with open(filepath, "r") as f:
    content = f.read()

# We want to match:
#             "stamps" to """{
#   "layouts": [
# ...
#   ]
# }""",
#
# But wait, stamps is the FIRST one?
# No, looking at lines 500+, the last one is "banknotes"? Actually the snippet above showed "coins" to """{ 
# Wait, no. The end of the file shows:
#     }
#   ]
# }""",
#         )

map_match = re.search(r'    val FACTORY_LAYOUT_BLUEPRINTS =[\s\S]*?\n\s*\)', content)
if not map_match:
    print("Could not find FACTORY_LAYOUT_BLUEPRINTS")
    exit(1)

map_str = map_match.group(0)

# Let's find all pairs of "key" to """..."""
pairs = re.findall(r'(\s*)"([^"]+)"\s*to\s*"""(\{[\s\S]*?\})""",?', map_str)

new_constants = []
new_map_entries = []

for indent, key, json_content in pairs:
    const_name = f"{key.upper()}_LAYOUT_BLUEPRINTS"
    new_constants.append(f'    val {const_name} = """{json_content}"""')
    new_map_entries.append(f'{indent}"{key}" to {const_name},')

new_map_str = "    val FACTORY_LAYOUT_BLUEPRINTS =\n        mapOf(\n" + "\n".join(new_map_entries) + "\n        )"

# Replace in content
new_content = content.replace(map_str, "\n\n".join(new_constants) + "\n\n" + new_map_str)

with open(filepath, "w") as f:
    f.write(new_content)
print(f"Extracted layouts in {filepath}")
