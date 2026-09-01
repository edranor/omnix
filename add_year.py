import json
import re

files = [
    'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt',
    'tools/bake_layouts.py'
]

def add_issue_year(schema_str):
    try:
        schema = json.loads(schema_str)
        # Check if already there
        if any(f.get('name') == 'issue_year' for f in schema):
            return schema_str
            
        # Find index of 'issued' to insert after
        idx = next((i for i, f in enumerate(schema) if f.get('name') == 'issued'), -1)
        
        issue_year_field = {
            "name": "issue_year",
            "visibility": {
                "in_lists": False,
                "in_inventory": False,
                "editor_width": "x-small",
                "alignment": "start"
            },
            "section": "{catalog_ref} {title}"
        }
        
        if idx != -1:
            schema.insert(idx + 1, issue_year_field)
        else:
            schema.append(issue_year_field)
            
        return json.dumps(schema)
    except Exception as e:
        print(e)
        return schema_str

for file_path in files:
    with open(file_path, 'r') as f:
        content = f.read()
    
    # Process BASE_SCHEMA
    for match in re.finditer(r'val BASE_SCHEMA = """(\[.*?\])"""', content):
        schema_str = match.group(1)
        new_schema_str = add_issue_year(schema_str)
        content = content.replace(f'val BASE_SCHEMA = """{schema_str}"""', f'val BASE_SCHEMA = """{new_schema_str}"""')

    for match in re.finditer(r'BASE_SCHEMA = """(\[.*?\])"""', content):
        schema_str = match.group(1)
        new_schema_str = add_issue_year(schema_str)
        content = content.replace(f'BASE_SCHEMA = """{schema_str}"""', f'BASE_SCHEMA = """{new_schema_str}"""')

    # Process GENERIC_SCHEMA
    for match in re.finditer(r'val GENERIC_SCHEMA = """(\[.*?\])"""', content):
        schema_str = match.group(1)
        new_schema_str = add_issue_year(schema_str)
        content = content.replace(f'val GENERIC_SCHEMA = """{schema_str}"""', f'val GENERIC_SCHEMA = """{new_schema_str}"""')

    for match in re.finditer(r'GENERIC_SCHEMA = """(\[.*?\])"""', content):
        schema_str = match.group(1)
        new_schema_str = add_issue_year(schema_str)
        content = content.replace(f'GENERIC_SCHEMA = """{schema_str}"""', f'GENERIC_SCHEMA = """{new_schema_str}"""')

    with open(file_path, 'w') as f:
        f.write(content)

print("Added issue_year!")
