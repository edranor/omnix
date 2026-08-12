import sys

file_path = "shared/src/commonMain/sqldelight/org/edranor/timbrix/database/Collectibles.sq"
with open(file_path, "r") as f:
    content = f.read()

old_query = """updateReferenceItem:
UPDATE reference_item 
SET title = ?, issue_year = ?, issue_date = ?, issue_date_num = ?, face_value = ?, details = ?, 
    major_variant_root_source_id = ?, major_variant_root_source_ref = ?,
    minor_variant_root_source_id = ?, minor_variant_root_source_ref = ?,
    overprint_root_source_id = ?, overprint_root_source_ref = ?,
    updated_at = CURRENT_TIMESTAMP
WHERE id = ?;"""

new_query = """updateReferenceItem:
UPDATE reference_item 
SET title = ?, issue_year = ?, issue_date = ?, issue_date_num = ?, face_value = ?, denomination_id = ?, details = ?, 
    major_variant_root_source_id = ?, major_variant_root_source_ref = ?,
    minor_variant_root_source_id = ?, minor_variant_root_source_ref = ?,
    overprint_root_source_id = ?, overprint_root_source_ref = ?,
    updated_at = CURRENT_TIMESTAMP
WHERE id = ?;"""

content = content.replace(old_query, new_query)

# We also need a query to find a denomination by name and country_id
# Let's check if it exists:
# 308: SELECT * FROM country_denomination WHERE name = ? AND country_id = ? LIMIT 1;
# This query is named `getCountryDenominationByNameAndCountry`. Wait, let me just add a specific query if needed.
# Oh, there is already: `getDenominationByNameAndCountry: SELECT * FROM country_denomination WHERE name = ? AND country_id = ? LIMIT 1;`?
# I'll check in python.

with open(file_path, "w") as f:
    f.write(content)
