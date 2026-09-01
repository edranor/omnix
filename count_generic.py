import re
import json

with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt', 'r') as f:
    content = f.read()

match = re.search(r'val GENERIC_SCHEMA = """(\[.*?\])"""', content)
if match:
    schema = json.loads(match.group(1))
    print(f"Number of fields in GENERIC_SCHEMA: {len(schema)}")
    for f in schema:
        print(f" - {f.get('name')}")
else:
    print("Could not find GENERIC_SCHEMA")
