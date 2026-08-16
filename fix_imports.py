import os

replacements = {
    "org.edranor.timbrix.feature.catalog.domain.QueryExpr": "org.edranor.timbrix.domain.query.QueryExpr",
    "org.edranor.timbrix.feature.catalog.domain.SortExpr": "org.edranor.timbrix.domain.query.SortExpr",
    "org.edranor.timbrix.feature.catalog.domain.SortDirection": "org.edranor.timbrix.domain.query.SortDirection",
    "org.edranor.timbrix.feature.catalog.domain.SortQueryState": "org.edranor.timbrix.domain.query.SortQueryState",
    "org.edranor.timbrix.feature.catalog.domain.Token": "org.edranor.timbrix.domain.query.Token",
    "org.edranor.timbrix.feature.catalog.domain.TokenType": "org.edranor.timbrix.domain.query.TokenType"
}

kt_files = []
for root, _, files in os.walk("shared/src"):
    for file in files:
        if file.endswith(".kt"):
            kt_files.append(os.path.join(root, file))

for root, _, files in os.walk("androidApp/src"):
    for file in files:
        if file.endswith(".kt"):
            kt_files.append(os.path.join(root, file))

for root, _, files in os.walk("desktopApp/src"):
    for file in files:
        if file.endswith(".kt"):
            kt_files.append(os.path.join(root, file))

for file_path in kt_files:
    with open(file_path, "r", encoding="utf-8") as f:
        content = f.read()

    new_content = content
    for old_str, new_str in replacements.items():
        new_content = new_content.replace(old_str, new_str)
        
    if new_content != content:
        with open(file_path, "w", encoding="utf-8") as f:
            f.write(new_content)
        print(f"Updated content in: {file_path}")
