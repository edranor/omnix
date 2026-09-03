import sqlite3
import json

conn = sqlite3.connect('/home/robert/Documents/Omnix/Databases/omnix.db')
cursor = conn.cursor()

# Get category
cursor.execute("SELECT id, schema_definition FROM category_schema WHERE code = 'paper napkins'")
cat_id, schema_def = cursor.fetchone()

# parse existing keys
schema_json = json.loads(schema_def)
existing_keys = set(f['name'].lower() for f in schema_json)

# get all dynamic keys
cursor.execute("SELECT details FROM reference_item WHERE category_id = ?", (cat_id,))
all_keys = set()
for (details_str,) in cursor.fetchall():
    if details_str:
        details = json.loads(details_str)
        all_keys.update(details.keys())

orphans = [k for k in all_keys if k.lower() not in existing_keys]
print("All Keys:", sorted(list(all_keys)))
print("Existing Keys:", sorted(list(existing_keys)))
print("Orphans:", sorted(orphans))

conn.close()
