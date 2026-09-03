import re
import glob

files = glob.glob('shared/src/jvmTest/**/*.kt', recursive=True)

replacements = [
    ('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('type = "number"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER'),
    ('type = "image"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE'),
    ('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
    ('type = "list"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    ('type = "derived"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED'),
    ('type == "section"', 'type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'), # Fallback logic in test
    ('field.type', 'field.type.name.lowercase()'), # In ParseJsonToStateTest
]

for filepath in files:
    with open(filepath, "r") as f:
        content = f.read()
    new_content = content
    for old, new in replacements:
        new_content = new_content.replace(old, new)
    if new_content != content:
        with open(filepath, "w") as f:
            f.write(new_content)

print("Fixed jvmTests")
