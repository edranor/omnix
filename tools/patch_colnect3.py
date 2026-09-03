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
                "WCC" to "World Coin Catalog"
            )

        val catalogAliases =
            mapOf(
                "Colnect Codes" to "Col",
                "Colnect Code" to "Col"
            )"""

content = content.replace("""        val knownCatalogs =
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
                "WCC" to "World Coin Catalog"
            )""", replacement_known)


replacement_logic = """                            val rawCatCodeId = parts[0].trim()
                            val catCodeId = catalogAliases[rawCatCodeId] ?: rawCatCodeId
                            val catCodeVal = parts[1].trim()"""

content = re.sub(r'                            var catCodeId = parts\[0\]\.trim\(\)\s*if \(catCodeId\.equals\("Colnect Codes", ignoreCase = true\) \|\| catCodeId\.equals\("Colnect Code", ignoreCase = true\)\) \{\s*catCodeId = "Col"\s*\}\s*val catCodeVal = parts\[1\]\.trim\(\)', replacement_logic, content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "w") as f:
    f.write(content)
