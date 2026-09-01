import re

files = [
    'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt',
    'tools/bake_layouts.py'
]

for file_path in files:
    with open(file_path, 'r') as f:
        content = f.read()
    
    content = content.replace("Images_5ba552", "secondary_images")
    
    with open(file_path, 'w') as f:
        f.write(content)

print("Renamed Images_5ba552 to secondary_images")
