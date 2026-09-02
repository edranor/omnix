import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettingsManager.kt"
with open(filepath, "r") as f:
    content = f.read()

fallback_logic = """
            // Special mappings for old static names
            when (baseName.lowercase()) {
                "image", "image_gallery" -> return allColMap["fix_Images"]
                "catalog", "catalog_code" -> return allColMap["fix_Catalog Ref"] ?: allColMap["dyn_Catalog Ref"]
                "title" -> return allColMap["fix_Title"]
                "issued", "issue_date" -> return allColMap["fix_Issue Date"]
                "issue_year" -> return allColMap["fix_Issue Year"]
                "country" -> return allColMap["fix_Country"]
            }
"""

content = re.sub(r'// Special mappings for old static names[\s\S]*?\}', fallback_logic.strip(), content)

with open(filepath, "w") as f:
    f.write(content)

print("Updated LayoutSettingsManager.kt")
