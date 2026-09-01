import json
import re

files = [
    'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt',
    'tools/bake_layouts.py'
]

def remove_label_from_variant(schema_str):
    try:
        schema = json.loads(schema_str)
        for field in schema:
            if field.get('name') == 'variant' and 'label' in field:
                del field['label']
        return json.dumps(schema)
    except:
        return schema_str

for file_path in files:
    with open(file_path, 'r') as f:
        content = f.read()
    
    # Process BASE_SCHEMA
    for match in re.finditer(r'val BASE_SCHEMA = """(\[.*?\])"""', content):
        schema_str = match.group(1)
        new_schema_str = remove_label_from_variant(schema_str)
        content = content.replace(f'val BASE_SCHEMA = """{schema_str}"""', f'val BASE_SCHEMA = """{new_schema_str}"""')

    for match in re.finditer(r'BASE_SCHEMA = """(\[.*?\])"""', content):
        schema_str = match.group(1)
        new_schema_str = remove_label_from_variant(schema_str)
        content = content.replace(f'BASE_SCHEMA = """{schema_str}"""', f'BASE_SCHEMA = """{new_schema_str}"""')

    # Process GENERIC_SCHEMA
    for match in re.finditer(r'val GENERIC_SCHEMA = """(\[.*?\])"""', content):
        schema_str = match.group(1)
        new_schema_str = remove_label_from_variant(schema_str)
        content = content.replace(f'val GENERIC_SCHEMA = """{schema_str}"""', f'val GENERIC_SCHEMA = """{new_schema_str}"""')

    for match in re.finditer(r'GENERIC_SCHEMA = """(\[.*?\])"""', content):
        schema_str = match.group(1)
        new_schema_str = remove_label_from_variant(schema_str)
        content = content.replace(f'GENERIC_SCHEMA = """{schema_str}"""', f'GENERIC_SCHEMA = """{new_schema_str}"""')

    with open(file_path, 'w') as f:
        f.write(content)

print("Dried out variant label!")
