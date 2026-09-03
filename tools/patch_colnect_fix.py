import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "r") as f:
    content = f.read()

# Let's just find the start: "val overridesManager"
start_idx = content.find("val overridesManager =")
# Let's find the end: "val sourceCode = source.lowercase()"
end_idx = content.find("val sourceCode = source.lowercase()")

if start_idx != -1 and end_idx != -1:
    correct_code = """val overridesManager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager()
        val defaultOverrides = overridesManager.getOverrides()
        val blueprintsDir = org.edranor.omnix.core.utils.ExternalToolsLauncher().getLayoutsDir()
        val jsonFiles = org.edranor.omnix.core.utils.ExternalToolsLauncher().listJsonFiles(blueprintsDir).filter { it.endsWith("_reference_data.json") }
        val fileOverrides = jsonFiles.map { overridesManager.getOverrides(it) }
        val allOverrides = listOf(defaultOverrides) + fileOverrides
        
        val customPublishers = allOverrides.flatMap { it.publishers.entries }.associate { it.key to it.value }
        val customAliases = allOverrides.flatMap { it.catalogAliases.entries }.associate { it.key to it.value }

        val knownCatalogs =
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
            ) + customPublishers

        val catalogAliases =
            mapOf(
                "Colnect Codes" to "Col",
                "Colnect Code" to "Col"
            ) + customAliases

        """
    content = content[:start_idx] + correct_code + content[end_idx:]

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "w") as f:
    f.write(content)
