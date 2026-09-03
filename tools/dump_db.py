import sqlite3
import json

conn = sqlite3.connect('/home/robert/Documents/Omnix/Databases/omnix.db')
cursor = conn.cursor()
cursor.execute("SELECT schema_definition FROM category_schema WHERE code = 'paper napkins'")
row = cursor.fetchone()
if row:
    print(row[0])
else:
    print("Not found")
conn.close()
