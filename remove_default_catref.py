import json
import re

files = [
    'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt',
    'tools/bake_layouts.py'
]

for file_path in files:
    with open(file_path, 'r') as f:
        content = f.read()
    
    # We need to parse BASE_SCHEMA and rewrite it
    match = re.search(r'val BASE_SCHEMA = """(\[.*?\])"""', content)
    if match:
        schema_str = match.group(1)
        schema = json.loads(schema_str)
        filtered = [f for f in schema if f.get('name') != 'Default CatRef']
        new_schema_str = json.dumps(filtered)
        content = content.replace(f'val BASE_SCHEMA = """{schema_str}"""', f'val BASE_SCHEMA = """{new_schema_str}"""')
    else:
        # For bake_layouts.py it might be BASE_SCHEMA = """[...]"""
        match = re.search(r'BASE_SCHEMA = """(\[.*?\])"""', content)
        if match:
            schema_str = match.group(1)
            schema = json.loads(schema_str)
            filtered = [f for f in schema if f.get('name') != 'Default CatRef']
            new_schema_str = json.dumps(filtered)
            content = content.replace(f'BASE_SCHEMA = """{schema_str}"""', f'BASE_SCHEMA = """{new_schema_str}"""')
            
    with open(file_path, 'w') as f:
        f.write(content)

print("Removed Default CatRef from codebase")
