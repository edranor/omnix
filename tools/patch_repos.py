import re

def patch_repo(filepath, is_countries=False):
    with open(filepath, "r") as f:
        content = f.read()

    if is_countries:
        new_logic = """    private fun getOverrides(): org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides {
        if (overridesCache == null) {
            val manager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager()
            val defaultOverrides = manager.getOverrides()

            val customPath = databaseSettingsRepository?.getSetting("default_layouts_location")
            val blueprintsDir = if (customPath.isNullOrBlank()) launcher.getLayoutsDir() else customPath
            val jsonFiles = launcher.listJsonFiles(blueprintsDir).filter { it.endsWith("_reference_data.json") }

            val fileOverrides = jsonFiles.map { filename ->
                manager.getOverrides(filename)
            }

            val allOverrides = listOf(defaultOverrides) + fileOverrides

            val allCountries = allOverrides.flatMap { it.countries }
            val allDenoms = allOverrides.flatMap { it.denominations }

            overridesCache =
                org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides(
                    countries = allCountries,
                    denominations = allDenoms,
                )
        }
        return overridesCache!!
    }"""
    else:
        new_logic = """    private fun getOverrides(): org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides {
        if (overridesCache == null) {
            val manager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager()
            val defaultOverrides = manager.getOverrides()

            val customPath = databaseSettingsRepository?.getSetting("default_layouts_location")
            val blueprintsDir = if (customPath.isNullOrBlank()) launcher.getLayoutsDir() else customPath
            val jsonFiles = launcher.listJsonFiles(blueprintsDir).filter { it.endsWith("_reference_data.json") }

            val fileOverrides = jsonFiles.map { filename ->
                manager.getOverrides(filename)
            }

            val allOverrides = listOf(defaultOverrides) + fileOverrides

            val allCategories = allOverrides.flatMap { it.categories }
            overridesCache = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides(allCategories, emptyList(), emptyList())
        }
        return overridesCache!!
    }"""

    pattern = r'    private fun getOverrides\(\): org\.edranor\.omnix\.feature\.referencedata\.domain\.ReferenceDataOverrides \{.*?        return overridesCache!!\n    \}'
    content = re.sub(pattern, new_logic, content, flags=re.DOTALL)

    with open(filepath, "w") as f:
        f.write(content)

patch_repo("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/data/CategoriesRepository.kt", False)
patch_repo("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/data/CountriesRepository.kt", True)
