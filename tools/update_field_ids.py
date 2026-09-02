import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"
with open(filepath, "r") as f:
    content = f.read()

replacements = {
    r'"fieldId": "fix_image"': r'"fieldId": "fix_Images"',
    r'"fieldId": "fix_catalog"': r'"fieldId": "fix_Catalog Ref"',
    r'"fieldId": "fix_title"': r'"fieldId": "fix_Title"',
    r'"fieldId": "fix_issued"': r'"fieldId": "fix_Issue Date"',
    r'"fieldId": "fix_country"': r'"fieldId": "fix_Country"',
    r'"fieldId": "fix_issue_year"': r'"fieldId": "fix_Issue Year"'
}

for old, new in replacements.items():
    content = re.sub(old, new, content)

with open(filepath, "w") as f:
    f.write(content)

print("Updated fieldIds in SysCategoryDefaults.kt")
