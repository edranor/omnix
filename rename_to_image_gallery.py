import re

files = [
    'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt',
    'tools/bake_layouts.py'
]

for file_path in files:
    with open(file_path, 'r') as f:
        content = f.read()
    
    content = content.replace("secondary_images", "image_gallery")
    
    with open(file_path, 'w') as f:
        f.write(content)

print("Renamed secondary_images to image_gallery")
