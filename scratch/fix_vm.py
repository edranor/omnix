import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/presentation/ItemDetailsViewModel.kt"
with open(file_path, "r") as f:
    content = f.read()

# Fix updateItemDetails block
old_update = """        viewModelScope.launch {
            val denominationId = denominationText?.takeIf { it.isNotBlank() }?.let { denom ->
                currentItem.countryId?.let { countryId ->
                    val existing = org.edranor.timbrix.database.DatabaseHelper.database.collectiblesQueries.getDenominationByNameAndCountry(denom, countryId).executeAsOneOrNull()
                    if (existing != null) {
                        existing.id
                    } else {
                        val newId = "denom_" + kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
                        org.edranor.timbrix.database.DatabaseHelper.database.collectiblesQueries.insertCountryDenomination(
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
            }
            
            referenceItemsRepository.updateReferenceItem("""

new_update = """        viewModelScope.launch {
            val denominationId = denominationText?.takeIf { it.isNotBlank() }?.let { denom ->
                currentItem.countryId?.let { countryId ->
                    referenceItemsRepository.getOrCreateDenominationId(denom, countryId)
                }
            }
            
            referenceItemsRepository.updateReferenceItem("""

content = content.replace(old_update, new_update)

# Fix autocomplete Map block
old_auto = """                            rules.filter { it.autocomplete || it.type == "tags" }.forEach { rule ->
                                if (rule.name.equals(org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION, ignoreCase = true) && item.countryId != null) {
                                    val denoms = org.edranor.timbrix.database.DatabaseHelper.database.collectiblesQueries.getCountryDenominations(item.countryId).executeAsList().map { it.name }.sorted()
                                    autocompleteMap[rule.name] = denoms
                                    return@forEach
                                }"""

new_auto = """                            rules.filter { it.autocomplete || it.type == "tags" }.forEach { rule ->
                                if (rule.name.equals(org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION, ignoreCase = true) && item.countryId != null) {
                                    val denoms = referenceItemsRepository.getDenominationsByCountryId(item.countryId!!)
                                    autocompleteMap[rule.name] = denoms
                                    return@forEach
                                }"""

content = content.replace(old_auto, new_auto)

with open(file_path, "w") as f:
    f.write(content)
