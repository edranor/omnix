import sys

kotlin_file = 'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt'
python_file = 'tools/bake_layouts.py'

# 1. Read the correct BASE_SCHEMA from kotlin file
with open(kotlin_file, 'r') as f:
    lines = f.readlines()
    
schema_lines = []
in_schema = False
for line in lines:
    if 'val BASE_SCHEMA =' in line:
        schema_lines.append(line.split('val BASE_SCHEMA = ')[1].strip())
        break

new_schema = schema_lines[0]

# 2. Update python file
with open(python_file, 'r') as f:
    py_lines = f.readlines()

for i, line in enumerate(py_lines):
    if line.startswith('BASE_SCHEMA ='):
        py_lines[i] = f"BASE_SCHEMA = {new_schema}\n"
        break

with open(python_file, 'w') as f:
    f.writelines(py_lines)

print("Updated tools/bake_layouts.py")
