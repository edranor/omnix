import sqlite3
import json
import os

db_path = '/home/robert/Documents/Omnix/Databases/omnix.db'
if not os.path.exists(db_path):
    print(f"DB not found: {db_path}")
    exit(0)

conn = sqlite3.connect(db_path)
cursor = conn.cursor()

# Remove from category schemas
cursor.execute("SELECT id, schema_definition FROM category_schema")
rows = cursor.fetchall()
for row_id, schema_str in rows:
    if schema_str and 'Default CatRef' in schema_str:
        try:
            schema = json.loads(schema_str)
            filtered = [f for f in schema if f.get('name') != 'Default CatRef']
            new_schema_str = json.dumps(filtered)
            cursor.execute("UPDATE category_schema SET schema_definition = ? WHERE id = ?", (new_schema_str, row_id))
        except Exception as e:
            print("Error parsing schema:", e)

# Remove from layouts in system_settings
cursor.execute("SELECT key, value FROM system_settings WHERE key LIKE 'layout_settings_%'")
settings = cursor.fetchall()
for key, val_str in settings:
    if val_str and 'dyn_Default CatRef' in val_str:
        try:
            val = json.loads(val_str)
            if 'visibleColumns' in val:
                val['visibleColumns'] = [c for c in val['visibleColumns'] if c.get('fieldId') != 'dyn_Default CatRef']
            new_val_str = json.dumps(val)
            cursor.execute("UPDATE system_settings SET value = ? WHERE key = ?", (new_val_str, key))
        except Exception as e:
            print("Error parsing layout:", e)

conn.commit()
conn.close()
print("Cleaned up Default CatRef from database.")
