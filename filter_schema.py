import json

with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt', 'r') as f:
    lines = f.readlines()

base_schema_str = None
for line in lines:
    if 'val BASE_SCHEMA =' in line:
        base_schema_str = line.split('val BASE_SCHEMA = """')[1].split('"""')[0]
        break

schema = json.loads(base_schema_str)

exclude_names = [
    "Source Info", "Default CatRef", "Source", "Printers", 
    "Format", "Emission", "Accuracy", "Score", 
    "Ord Sg", "Ord Yt", "Ord Sn", "Ord Mi", 
    "ColnectVariantGroupId", "ColnectMajorVariantGroupId", 
    "Print run", "Data Source Code", "Themes"
]

generic = []
for field in schema:
    if field["name"] not in exclude_names:
        if field["name"] == "Tags":
            field["type"] = "tags"
            field.pop("template", None)
        generic.append(field)

print(json.dumps(generic))
