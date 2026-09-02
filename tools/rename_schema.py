import os
import json

filepath = "tools/bake_layouts.py"
with open(filepath, "r") as f:
    content = f.read()

# Only remove "Tags" from CORE_FIELDS
content = content.replace('publisher", "Tags", "Source', 'publisher", "Source')

# And we rename the fields in ORIGINAL_FIELDS
replacements = {
    '"name": "issued"': '"name": "Issue Date"',
    '"name": "issue_year"': '"name": "Issue Year"',
    '"name": "face_value"': '"name": "Face Value"',
    '"name": "denomination"': '"name": "Denomination"',
    '"name": "country"': '"name": "Country"',
    '"name": "publisher"': '"name": "Publisher"',
    '"name": "source_ref"': '"name": "Source ID"',
    '"name": "title"': '"name": "Title"',
    '"name": "category"': '"name": "Category"',
    '"name": "data_source"': '"name": "Data Source"',
    '"name": "image_gallery"': '"name": "Image Gallery"'
}

for k, v in replacements.items():
    content = content.replace(k, v)
    
# Also rename them in the array definitions at the bottom
array_replacements = {
    '"issued"': '"Issue Date"',
    '"issue_year"': '"Issue Year"',
    '"face_value"': '"Face Value"',
    '"denomination"': '"Denomination"',
    '"country"': '"Country"',
    '"publisher"': '"Publisher"',
    '"source_ref"': '"Source ID"',
    '"title"': '"Title"',
    '"category"': '"Category"',
    '"data_source"': '"Data Source"',
    '"image_gallery"': '"Image Gallery"'
}
for k, v in array_replacements.items():
    # Only replace if surrounded by quotes or spaces to avoid replacing substrings
    content = content.replace(f'"{k.strip(chr(34))}"', f'"{v.strip(chr(34))}"')

# Also delete the Tags field from ORIGINAL_FIELDS entirely to avoid confusion
import re
content = re.sub(r'^[ \t]*\{"name": "Tags".*?\n', '', content, flags=re.MULTILINE)

# Re-enable Themes visibility and move to Reference Information
content = content.replace(
    '{"name": "Themes", "type": "tags", "section": "{catalog_ref} {title}", "scopes": {"detail": {"visible": False}',
    '{"name": "Themes", "type": "tags", "section": "Reference Information", "scopes": {"detail": {"width": "full", "alignment": "start", "wrap": True}'
)

with open(filepath, "w") as f:
    f.write(content)

print("Renamed in bake_layouts.py")
