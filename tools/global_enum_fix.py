import re
import glob
import os

files = glob.glob('shared/src/commonMain/kotlin/**/*.kt', recursive=True)

replacements = [
    ('type == "tags"', 'type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
    ('type == "derived"', 'type == org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED'),
    ('type == "image"', 'type == org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE'),
    ('type == "text"', 'type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('type == "number"', 'type == org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER'),
    ('type == "list"', 'type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    ('type == "dropdown"', 'type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    
    ('type != "tags"', 'type != org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
    ('type != "derived"', 'type != org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED'),
    ('type != "image"', 'type != org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE'),
    ('type != "text"', 'type != org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('type != "number"', 'type != org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER'),
    ('type != "list"', 'type != org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    ('type != "dropdown"', 'type != org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    
    ('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
    ('type = "derived"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED'),
    ('type = "image"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE'),
    ('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('type = "number"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER'),
    ('type = "list"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    ('type = "dropdown"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    
    ('it.type != "section" && it.type != "spacer"', 'true'),
    ('it.type != "spacer" && it.type != "section"', 'true'),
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

print("Global fixes applied")
