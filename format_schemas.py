import json
import re

file_path = 'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt'
with open(file_path, 'r') as f:
    content = f.read()

def format_match(match):
    prefix = match.group(1)
    schema_str = match.group(2)
    try:
        schema = json.loads(schema_str)
        pretty = json.dumps(schema, indent=2)
        return f'{prefix} = """\n{pretty}\n"""'
    except:
        return match.group(0)

content = re.sub(r'(val GENERIC_SCHEMA) = """(.*?)"""', format_match, content, flags=re.DOTALL)
content = re.sub(r'(val BASE_SCHEMA) = """(.*?)"""', format_match, content, flags=re.DOTALL)

with open(file_path, 'w') as f:
    f.write(content)

print("Formatted successfully")
