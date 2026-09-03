import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "r") as f:
    content = f.read()

replacement_known = """        val overridesManager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager()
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
            ) + customAliases"""

content = re.sub(r'        val knownCatalogs =[\s\S]*?            \)', replacement_known, content, count=1)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "w") as f:
    f.write(content)
