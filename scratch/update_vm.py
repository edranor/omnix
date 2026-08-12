import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/presentation/ItemDetailsViewModel.kt"
with open(file_path, "r") as f:
    content = f.read()

old_fun = """    fun updateItemDetails(
        title: String,
        issueDate: String?,
        faceValue: String?,
        updatedDetailsMap: Map<String, String>,
        majorVariantRootSourceId: String? = null,
        majorVariantRootSourceRef: String? = null,
        minorVariantRootSourceId: String? = null,
        minorVariantRootSourceRef: String? = null,
        overprintRootSourceId: String? = null,
        overprintRootSourceRef: String? = null,
        updatedCatalogs: List<org.edranor.timbrix.feature.catalog.domain.CatalogReference>,
    ) {"""

new_fun = """    fun updateItemDetails(
        title: String,
        issueDate: String?,
        faceValue: String?,
        denominationText: String? = null,
        updatedDetailsMap: Map<String, String>,
        majorVariantRootSourceId: String? = null,
        majorVariantRootSourceRef: String? = null,
        minorVariantRootSourceId: String? = null,
        minorVariantRootSourceRef: String? = null,
        overprintRootSourceId: String? = null,
        overprintRootSourceRef: String? = null,
        updatedCatalogs: List<org.edranor.timbrix.feature.catalog.domain.CatalogReference>,
    ) {"""

content = content.replace(old_fun, new_fun)


old_update = """        val issueYear = issueDate?.take(4)?.toLongOrNull()
        val issueDateNum = issueDate?.let { org.edranor.timbrix.feature.catalog.domain.parseDateToNum(it) }

        viewModelScope.launch {
            referenceItemsRepository.updateReferenceItem(
                id = currentItem.id,
                title = title,
                issueYear = issueYear,
                issueDate = issueDate,
                issueDateNum = issueDateNum,
                faceValue = faceValue,
                detailsJson = finalDetailsWithDerived.toString(),"""

new_update = """        val issueYear = issueDate?.take(4)?.toLongOrNull()
        val issueDateNum = issueDate?.let { org.edranor.timbrix.feature.catalog.domain.parseDateToNum(it) }

        viewModelScope.launch {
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
            
            referenceItemsRepository.updateReferenceItem(
                id = currentItem.id,
                title = title,
                issueYear = issueYear,
                issueDate = issueDate,
                issueDateNum = issueDateNum,
                faceValue = faceValue,
                denominationId = denominationId ?: currentItem.denominationId,
                detailsJson = finalDetailsWithDerived.toString(),"""

content = content.replace(old_update, new_update)


old_auto = """                            val autocompleteMap = mutableMapOf<String, List<String>>()
                            rules.filter { it.autocomplete || it.type == "tags" }.forEach { rule ->"""

new_auto = """                            val autocompleteMap = mutableMapOf<String, List<String>>()
                            rules.filter { it.autocomplete || it.type == "tags" }.forEach { rule ->
                                if (rule.name.equals(org.edranor.timbrix.feature.catalog.domain.FixedFields.DENOMINATION, ignoreCase = true) && item.countryId != null) {
                                    val denoms = org.edranor.timbrix.database.DatabaseHelper.database.collectiblesQueries.getCountryDenominations(item.countryId).executeAsList().map { it.name }.sorted()
                                    autocompleteMap[rule.name] = denoms
                                    return@forEach
                                }"""

content = content.replace(old_auto, new_auto)

with open(file_path, "w") as f:
    f.write(content)
