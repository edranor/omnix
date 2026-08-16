import os
import glob

# File mappings (source -> destination)
file_moves = {
    "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/domain/CatalogQueryParser.kt": 
    "shared/src/commonMain/kotlin/org/edranor/timbrix/domain/query/QueryParser.kt",
    
    "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/domain/CatalogSortParser.kt": 
    "shared/src/commonMain/kotlin/org/edranor/timbrix/domain/query/SortParser.kt",
    
    "shared/src/commonTest/kotlin/org/edranor/timbrix/feature/catalog/domain/CatalogQueryParserTest.kt": 
    "shared/src/commonTest/kotlin/org/edranor/timbrix/domain/query/QueryParserTest.kt",
    
    "shared/src/commonTest/kotlin/org/edranor/timbrix/feature/catalog/domain/CatalogSortParserTest.kt": 
    "shared/src/commonTest/kotlin/org/edranor/timbrix/domain/query/SortParserTest.kt"
}

# Create target directories
os.makedirs("shared/src/commonMain/kotlin/org/edranor/timbrix/domain/query", exist_ok=True)
os.makedirs("shared/src/commonTest/kotlin/org/edranor/timbrix/domain/query", exist_ok=True)

# Move the files
for src, dst in file_moves.items():
    if os.path.exists(src):
        os.rename(src, dst)
        print(f"Moved: {src} -> {dst}")
    else:
        print(f"File not found: {src}")

# Search and replace mappings
replacements = {
    "org.edranor.timbrix.feature.catalog.domain.CatalogQueryParser": "org.edranor.timbrix.domain.query.QueryParser",
    "org.edranor.timbrix.feature.catalog.domain.CatalogSortParser": "org.edranor.timbrix.domain.query.SortParser",
    "CatalogQueryParser": "QueryParser",
    "CatalogSortParser": "SortParser"
}

# Recursively find all Kotlin files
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

# Update all Kotlin files
for file_path in kt_files:
    with open(file_path, "r", encoding="utf-8") as f:
        content = f.read()

    new_content = content
    
    # If this is one of the moved files, we must update its package declaration too
    if file_path in file_moves.values():
        new_content = new_content.replace(
            "package org.edranor.timbrix.feature.catalog.domain",
            "package org.edranor.timbrix.domain.query"
        )
        
    for old_str, new_str in replacements.items():
        new_content = new_content.replace(old_str, new_str)
        
    if new_content != content:
        with open(file_path, "w", encoding="utf-8") as f:
            f.write(new_content)
        print(f"Updated content in: {file_path}")

print("Refactoring script completed.")
