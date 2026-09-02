import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"
with open(filepath, "r") as f:
    content = f.read()

replacements = {
    r'"id": "face_value"': r'"id": "Face Value"',
    r'"id": "issue_year"': r'"id": "Issue Year"',
    r'"id": "issued"': r'"id": "Issue Date"',
    r'"id": "country"': r'"id": "Country"',
    r'"id": "title"': r'"id": "Title"',
    r'"id": "publisher"': r'"id": "Publisher"',
    r'"id": "source_ref"': r'"id": "Source ID"',
    r'"id": "image_gallery"': r'"id": "Images"',
    r'"id": "image"': r'"id": "Images"',
    r'"id": "catalog"': r'"id": "Catalog Ref"',
}

for old, new in replacements.items():
    content = re.sub(old, new, content)

with open(filepath, "w") as f:
    f.write(content)
print("Fixed IDs in SysCategoryDefaults.kt")
