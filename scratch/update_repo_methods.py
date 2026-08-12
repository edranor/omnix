import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/data/ReferenceItemsRepository.kt"
with open(file_path, "r") as f:
    content = f.read()

# Add getDenominationsByCountryId, getDenominationByNameAndCountry, insertCountryDenomination
new_methods = """
    suspend fun getDenominationsByCountryId(countryId: String): List<String> =
        withContext(dispatcher) {
            queries.getCountryDenominations(countryId).executeAsList().mapNotNull { it.name }.sorted()
        }

    suspend fun getOrCreateDenominationId(denom: String, countryId: String): String =
        withContext(dispatcher) {
            val existing = queries.getDenominationByNameAndCountry(denom, countryId).executeAsOneOrNull()
            if (existing != null) {
                existing.id
            } else {
                val newId = "denom_" + kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
                queries.insertCountryDenomination(
                    id = newId,
                    country_id = countryId,
                    name = denom,
                    symbol = denom,
                    display_name = denom,
                    is_symbol_prefix = 0,
                    base_multiplier = 1.0,
                )
                newId
            }
        }
"""

# Insert these methods into ReferenceItemsRepository.kt
# just before updateReferenceItem
content = content.replace("    suspend fun updateReferenceItem(", new_methods + "    suspend fun updateReferenceItem(")

with open(file_path, "w") as f:
    f.write(content)
