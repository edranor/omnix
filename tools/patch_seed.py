import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/domain/ReferenceDataSeed.kt", "r") as f:
    content = f.read()

replacement = """data class ReferenceDataOverrides(
    val categories: List<CategorySeed> = emptyList(),
    val countries: List<CountrySeed> = emptyList(),
    val denominations: List<DenominationSeed> = emptyList(),
    val publishers: Map<String, String> = emptyMap(),
    val catalogAliases: Map<String, String> = emptyMap(),
)"""

content = content.replace("""data class ReferenceDataOverrides(
    val categories: List<CategorySeed> = emptyList(),
    val countries: List<CountrySeed> = emptyList(),
    val denominations: List<DenominationSeed> = emptyList(),
)""", replacement)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/domain/ReferenceDataSeed.kt", "w") as f:
    f.write(content)
