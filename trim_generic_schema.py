import json
import re

files = [
    'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt',
    'tools/bake_layouts.py'
]

remove_fields = ['face_value', 'denomination', 'variant', 'major_variant', 'minor_variant', 'overprint']

def filter_schema(schema_str):
    try:
        schema = json.loads(schema_str)
        filtered = [f for f in schema if f.get('name') not in remove_fields]
        return json.dumps(filtered)
    except:
        return schema_str

for file_path in files:
    with open(file_path, 'r') as f:
        content = f.read()
    
    # Process GENERIC_SCHEMA
    for match in re.finditer(r'val GENERIC_SCHEMA = """(\[.*?\])"""', content):
        schema_str = match.group(1)
        new_schema_str = filter_schema(schema_str)
        content = content.replace(f'val GENERIC_SCHEMA = """{schema_str}"""', f'val GENERIC_SCHEMA = """{new_schema_str}"""')

    for match in re.finditer(r'GENERIC_SCHEMA = """(\[.*?\])"""', content):
        schema_str = match.group(1)
        new_schema_str = filter_schema(schema_str)
        content = content.replace(f'GENERIC_SCHEMA = """{schema_str}"""', f'GENERIC_SCHEMA = """{new_schema_str}"""')

    with open(file_path, 'w') as f:
        f.write(content)

print("Trimmed GENERIC_SCHEMA!")
