import sqlite3

conn = sqlite3.connect('/home/robert/Documents/Omnix/Databases/omnix.db')
cursor = conn.cursor()

# Get category
cursor.execute("SELECT id, name FROM category_schema")
print("Categories in category_schema:")
for row in cursor.fetchall():
    print(f"  {row[0]} - {row[1]}")

print("\nCategories in reference_item:")
cursor.execute("SELECT DISTINCT category_id FROM reference_item")
for row in cursor.fetchall():
    print(f"  {row[0]}")

conn.close()
