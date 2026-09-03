filepath = "shared/src/commonMain/sqldelight/org/edranor/omnix/database/Collectibles.sq"
with open(filepath, "r") as f:
    content = f.read()

query = """
getPublisherById:
SELECT * FROM publisher WHERE id = ?;
"""

if "getPublisherById:" not in content:
    content = content.replace("getPublisherByCode:\nSELECT * FROM publisher WHERE code = ?;", "getPublisherByCode:\nSELECT * FROM publisher WHERE code = ?;\n" + query)
    with open(filepath, "w") as f:
        f.write(content)
    print("Added getPublisherById")
else:
    print("Already exists")
