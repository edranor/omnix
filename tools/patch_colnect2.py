import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "r") as f:
    content = f.read()

replacement = """                            var catCodeId = parts[0].trim()
                            if (catCodeId.equals("Colnect Codes", ignoreCase = true) || catCodeId.equals("Colnect Code", ignoreCase = true)) {
                                catCodeId = "Col"
                            }
                            val catCodeVal = parts[1].trim()"""

content = content.replace("""                            val catCodeId = parts[0].trim()
                            val catCodeVal = parts[1].trim()""", replacement)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "w") as f:
    f.write(content)
