import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt"
with open(filepath, "r") as f:
    content = f.read()

replacements = {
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
    '"image_gallery"': '"Image Gallery"',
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

# Also, since Tags was a problem, we want to hide Tags, or rather, the user said: "It should be sufficient to just keep Themes - it has type tags so should function as requried"
# So in SysCategoryDefaults, we can delete the Tags field from the schema templates (STAMP, COIN, BANKNOTE, BASE, GENERIC)
# Actually, the user just wants the names consistent. The schemas are already baked.
# Let's remove Tags from the layout elements of coins, stamps, banknotes.
content = content.replace(', {\\"type\\": \\"field\\", \\"id\\": \\"Tags\\", \\"labelOverride\\": null, \\"width\\": \\"full\\", \\"alignment\\": \\"start\\", \\"wrap\\": true, \\"reserveSpace\\": false}', '')
content = content.replace(', {\\"type\\": \\"field\\", \\"id\\": \\"Tags\\", \\"labelOverride\\": null, \\"width\\": \\"full\\", \\"alignment\\": \\"left\\", \\"wrap\\": false, \\"reserveSpace\\": false}', '')

# Enable Themes in layouts!
content = content.replace(
    '{\\"type\\": \\"field\\", \\"id\\": \\"Source\\"',
    '{\\"type\\": \\"field\\", \\"id\\": \\"Themes\\", \\"labelOverride\\": null, \\"width\\": \\"full\\", \\"alignment\\": \\"start\\", \\"wrap\\": true, \\"reserveSpace\\": false}, {\\"type\\": \\"field\\", \\"id\\": \\"Source\\"'
)

with open(filepath, "w") as f:
    f.write(content)
print("Updated SysCategoryDefaults.kt")
