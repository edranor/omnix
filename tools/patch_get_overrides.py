import re

def patch_file(filepath, is_countries=False):
    with open(filepath, "r") as f:
        content = f.read()

    if is_countries:
        new_logic = """    private fun getOverrides(): org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides {
        if (overridesCache == null) {
            val manager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager()
            val defaultOverrides = manager.getOverrides()
            val colnectOverrides = manager.getOverrides("colnect_reference_data.json")
            val omnixOverrides = manager.getOverrides("omnix_reference_data.json")

            val sources = queries.getAllDataSources().executeAsList()
            val dbSourceOverrides =
                sources.mapNotNull { source ->
                    val code = source.code?.lowercase()
                    if (code != null && code != "colnect" && code != "omnix") {
                        manager.getOverrides("${code}_reference_data.json")
                    } else null
                }

            val allOverrides = listOf(defaultOverrides, colnectOverrides, omnixOverrides) + dbSourceOverrides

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
        pattern = r'    private fun getOverrides\(\): org\.edranor\.omnix\.feature\.referencedata\.domain\.ReferenceDataOverrides \{.*?        return overridesCache!!\n    \}'
    else:
        new_logic = """    private fun getOverrides(): org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides {
        if (overridesCache == null) {
            val manager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager()
            val defaultOverrides = manager.getOverrides()
            val colnectOverrides = manager.getOverrides("colnect_reference_data.json")
            val omnixOverrides = manager.getOverrides("omnix_reference_data.json")

            val sources = queries.getAllDataSources().executeAsList()
            val dbSourceOverrides =
                sources.mapNotNull { source ->
                    val code = source.code?.lowercase()
                    if (code != null && code != "colnect" && code != "omnix") {
                        manager.getOverrides("${code}_reference_data.json")
                    } else null
                }

            val allOverrides = listOf(defaultOverrides, colnectOverrides, omnixOverrides) + dbSourceOverrides

            val allCategories = allOverrides.flatMap { it.categories }
            overridesCache = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides(allCategories, emptyList(), emptyList())
        }
        return overridesCache!!
    }"""
        pattern = r'    private fun getOverrides\(\): org\.edranor\.omnix\.feature\.referencedata\.domain\.ReferenceDataOverrides \{.*?        return overridesCache!!\n    \}'

    content = re.sub(pattern, new_logic, content, flags=re.DOTALL)

    with open(filepath, "w") as f:
        f.write(content)

patch_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/data/CategoriesRepository.kt", False)
patch_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/data/CountriesRepository.kt", True)
