import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "r") as f:
    content = f.read()

bad_block = """
        val catalogAliases =
            mapOf(
                "Colnect Codes" to "Col",
                "Colnect Code" to "Col"
            )"""

content = content.replace(bad_block, "", 1) # remove the second occurrence

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "w") as f:
    f.write(content)
