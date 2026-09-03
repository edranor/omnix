import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "r") as f:
    content = f.read()

replacement_known = """        val knownCatalogs =
            mapOf(
                "Sg" to "Stanley Gibbons",
                "Sn" to "Scott",
                "Mi" to "Michel",
                "Yt" to "Yvert et Tellier",
                "Un" to "Unificato",
                "Scc" to "Sassone",
                "Afa" to "AFA",
                "Zum" to "Zumstein",
                "Col" to "Colnect",
                "WCC" to "World Coin Catalog",
                "Wor" to "World Coin Encyclopedia"
            )

        val catalogAliases =
            mapOf(
                "Colnect Codes" to "Col",
                "Colnect Code" to "Col"
            )"""

# I will use a regex to match the knownCatalogs block safely
content = re.sub(r'        val knownCatalogs =[\s\S]*?            \)', replacement_known, content, count=1)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "w") as f:
    f.write(content)
