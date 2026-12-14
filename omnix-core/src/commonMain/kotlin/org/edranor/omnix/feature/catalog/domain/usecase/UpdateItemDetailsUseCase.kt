package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Use case managing reference item field updates, derived field computation, and tag assignments.
 *
 * @property repository Repository for querying and updating reference items.
 */
class UpdateItemDetailsUseCase(
    private val repository: ReferenceItemsRepository,
) {
    /**
     * Updates an existing reference item with modified core fields and dynamic details, recalculating derived fields.
     *
     * @param currentItem The item prior to updates.
     * @param validationRules The active schema rules to evaluate and compute derived fields.
     * @param title Updated title string.
     * @param subject Optional subject or depiction string.
     * @param issueDate Optional issue date string.
     * @param faceValue Optional face value string.
     * @param faceValueInscription Optional face value inscription string.
     * @param additionalText Optional additional text string.
     * @param denominationText Optional denomination display name.
     * @param updatedDetailsMap Map of dynamic field key-values.
     * @param majorVariantRootSourceId Optional major variant root source ID.
     * @param majorVariantRootSourceRef Optional major variant root item reference.
     * @param minorVariantRootSourceId Optional minor variant root source ID.
     * @param minorVariantRootSourceRef Optional minor variant root item reference.
     * @param overprintRootSourceId Optional overprint root source ID.
     * @param overprintRootSourceRef Optional overprint root item reference.
     * @param updatedCatalogs Optional updated list of catalog references.
     * @param sectionId Optional section ID override.
     * @param updateSection Whether to update the item's section.
     * @return Freshly reloaded [ReferenceItemModel] from the database or null.
     */
    suspend fun updateItemDetails(
        currentItem: ReferenceItemModel,
        validationRules: List<FieldDefinition>,
        title: String? = null,
        subject: String? = currentItem.subject,
        issueDate: String?,
        faceValue: String?,
        faceValueInscription: String? = null,
        additionalText: String? = null,
        denominationText: String? = null,
        updatedDetailsMap: Map<String, String>,
        majorVariantRootSourceId: String? = null,
        majorVariantRootSourceRef: String? = null,
        minorVariantRootSourceId: String? = null,
        minorVariantRootSourceRef: String? = null,
        overprintRootSourceId: String? = null,
        overprintRootSourceRef: String? = null,
        updatedCatalogs: List<CatalogReference>? = null,
        sectionId: String? = currentItem.sectionId,
        updateSection: Boolean = true,
    ): ReferenceItemModel? {
        val updatedDetails = mergeUpdatedDetails(currentItem, validationRules, updatedDetailsMap)
        val requestedCountryName = extractRequestedCountryName(updatedDetailsMap)
        val assignCountryFromUnknown = currentItem.isCountryUnknown && requestedCountryName != null

        // Country on an existing item is structural and immutable unless the item currently has no country / unknown country.
        val countryId =
            if (assignCountryFromUnknown) {
                repository.getOrCreateCountryId(requestedCountryName)
            } else {
                currentItem.countryId?.value
            }

        val updatedItemContext =
            currentItem.copy(
                title = title,
                subject = subject,
                issueDate = issueDate,
                faceValue = faceValue,
                faceValueInscription = faceValueInscription,
                additionalText = additionalText,
                denominationName = denominationText,
                countryId = countryId?.let { org.edranor.omnix.feature.catalog.domain.CountryId(it) } ?: currentItem.countryId,
                countryName = if (assignCountryFromUnknown) requestedCountryName else currentItem.countryName,
                countryShortName = if (assignCountryFromUnknown) requestedCountryName else currentItem.countryShortName,
            )
        val contextJson =
            Json.encodeToJsonElement(
                ReferenceItemModel.serializer(),
                updatedItemContext,
            ) as JsonObject
        val detailsJsonObject = JsonObject(updatedDetails.mapValues { JsonPrimitive(it.value) })
        val finalDetailsWithDerived =
            DerivedFieldsHelper.applyDerivedFields(
                detailsJsonObject,
                validationRules,
                itemContext = contextJson,
            )

        val issueYear = parseIssueYear(issueDate)
        val issueDateNum = issueDate?.let { parseDateToNum(it) }?.takeIf { it in 10000101L..99991231L }
        val denominationId = resolveEffectiveDenominationId(currentItem, denominationText, countryId)
        val effectiveSectionId = resolveEffectiveSectionId(currentItem, sectionId, countryId, issueDateNum, issueYear)

        repository.updateReferenceItem(
            id = currentItem.id,
            title = title,
            subject = subject,
            issueYear = issueYear,
            issueDate = issueDate,
            issueDateNum = issueDateNum,
            faceValue = faceValue,
            faceValueInscription = faceValueInscription,
            additionalText = additionalText,
            denominationId = denominationId ?: currentItem.denominationId?.value,
            detailsJson = finalDetailsWithDerived.toString(),
            majorVariantRootSourceId = majorVariantRootSourceId,
            majorVariantRootSourceRef = majorVariantRootSourceRef,
            minorVariantRootSourceId = minorVariantRootSourceId,
            minorVariantRootSourceRef = minorVariantRootSourceRef,
            overprintRootSourceId = overprintRootSourceId,
            overprintRootSourceRef = overprintRootSourceRef,
            catalogs = updatedCatalogs,
            countryId = countryId,
            sectionId = effectiveSectionId,
            updateSection = updateSection,
        )

        return repository.getReferenceItemById(currentItem.id).firstOrNull()
    }

    private fun mergeUpdatedDetails(
        currentItem: ReferenceItemModel,
        validationRules: List<FieldDefinition>,
        updatedDetailsMap: Map<String, String>,
    ): Map<String, String> {
        val cleanDetailsMap =
            updatedDetailsMap.filterKeys { key ->
                !key.equals("Country", ignoreCase = true) || currentItem.details.containsKey(key)
            }

        return currentItem.details.toMutableMap().apply {
            val existingUserAddedKeys =
                currentItem.details["_user_added_keys"]?.let {
                    it.split(",").filter { key -> key.isNotBlank() }.toSet()
                }.orEmpty()

            val newlyAddedKeys = cleanDetailsMap.keys.filter { !currentItem.details.containsKey(it) }
            val finalUserAddedKeys = (existingUserAddedKeys + newlyAddedKeys).filter { cleanDetailsMap.containsKey(it) }

            val reverseAliasMap =
                validationRules.flatMap { rule ->
                    rule.import_aliases.orEmpty().map { alias -> alias to rule.name }
                }.toMap()

            val keysToRemove =
                keys.filter { key ->
                    val primaryKey = reverseAliasMap[key] ?: key
                    val wasUserAdded = primaryKey in existingUserAddedKeys || key in existingUserAddedKeys
                    !cleanDetailsMap.containsKey(primaryKey) && wasUserAdded
                }.toList()
            keysToRemove.forEach { remove(it) }

            cleanDetailsMap.forEach { (key, value) ->
                if (value.isNotBlank()) put(key, value)
            }

            if (finalUserAddedKeys.isNotEmpty()) {
                put("_user_added_keys", finalUserAddedKeys.joinToString(","))
            } else {
                remove("_user_added_keys")
            }
        }
    }

    private fun extractRequestedCountryName(updatedDetailsMap: Map<String, String>): String? {
        val raw = (updatedDetailsMap["Country"] ?: updatedDetailsMap["country"])?.trim() ?: return null
        val isPlaceholder =
            raw.equals("Unknown Country", ignoreCase = true) ||
                raw.equals("Unknown", ignoreCase = true)
        return raw.takeIf { it.isNotBlank() && !isPlaceholder }
    }

    private fun parseIssueYear(issueDate: String?): Long? =
        issueDate?.let { dateStr ->
            val match = Regex("""\b(1[0-9]{3}|20[0-2][0-9])(?:[a-zA-Z]{1,2})?\b""").find(dateStr)
            match?.groupValues?.get(1)?.toLongOrNull()
                ?: dateStr.trim().take(4).toLongOrNull()?.takeIf { it in 1000L..9999L }
        }

    private suspend fun resolveEffectiveDenominationId(
        currentItem: ReferenceItemModel,
        denominationText: String?,
        countryId: String?,
    ): String? {
        val countryAssignedFromUnknown =
            currentItem.isCountryUnknown && countryId != null && countryId != currentItem.countryId?.value
        val effectiveDenomText =
            when {
                !denominationText.isNullOrBlank() -> denominationText
                countryAssignedFromUnknown -> currentItem.displayDenominationName ?: currentItem.denominationName
                else -> null
            }
        return effectiveDenomText?.let { denom ->
            countryId?.let { cid ->
                repository.getOrCreateDenominationId(denom, cid)
            }
        } ?: currentItem.denominationId?.value
    }

    private suspend fun resolveEffectiveSectionId(
        currentItem: ReferenceItemModel,
        sectionId: String?,
        countryId: String?,
        issueDateNum: Long?,
        issueYear: Long?,
    ): String? {
        if (sectionId != null) return sectionId
        if (!currentItem.isCountryUnknown || currentItem.sectionId != null) return null
        val categoryId = currentItem.categoryId?.value ?: return null
        if (countryId == null) return null
        if (issueDateNum == null && issueYear == null) return null
        return repository.resolveSectionId(
            categoryId = categoryId,
            countryId = countryId,
            issueDateNum = issueDateNum,
            issueYear = issueYear,
        )
    }

    /**
     * Toggles inclusion of a tag in a comma-separated tag field and saves the item.
     *
     * @param currentItem Reference item to modify.
     * @param validationRules Schema validation rules for derived field recalculation.
     * @param tagsFieldName Field name holding the tags string.
     * @param tag Tag value to add or remove.
     * @param assign True to add tag, false to remove.
     * @return Updated [ReferenceItemModel] or null.
     */
    suspend fun toggleTag(
        currentItem: ReferenceItemModel,
        validationRules: List<FieldDefinition>,
        tagsFieldName: String,
        tag: String,
        assign: Boolean,
    ): ReferenceItemModel? {
        val targetField =
            if (currentItem.details.containsKey(tagsFieldName)) {
                tagsFieldName
            } else if (tagsFieldName.equals("Themes", ignoreCase = true) && currentItem.details.containsKey("Tags")) {
                "Tags"
            } else if (tagsFieldName.equals("Tags", ignoreCase = true) && currentItem.details.containsKey("Themes")) {
                "Themes"
            } else {
                tagsFieldName
            }

        val currentTagsStr =
            currentItem.details[targetField]
                ?: (
                    if (targetField.equals("Themes", ignoreCase = true)) {
                        currentItem.details["Tags"] ?: currentItem.details["tags"]
                    } else if (targetField.equals("Tags", ignoreCase = true)) {
                        currentItem.details["Themes"] ?: currentItem.details["themes"]
                    } else {
                        null
                    }
                )
                ?: ""
        val tagsList = currentTagsStr.split(Regex("[,|]")).map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        if (assign) tagsList.add(tag) else tagsList.remove(tag)

        val updatedDetails =
            currentItem.details.toMutableMap().apply {
                val newThemes = tagsList.joinToString(", ")
                put(targetField, newThemes)
            }

        val contextJson =
            Json.encodeToJsonElement(
                ReferenceItemModel.serializer(),
                currentItem,
            ) as JsonObject
        val detailsJsonObject =
            JsonObject(
                updatedDetails.mapValues { JsonPrimitive(it.value) },
            )
        val finalDetailsWithDerived =
            DerivedFieldsHelper.applyDerivedFields(
                detailsJsonObject,
                validationRules,
                itemContext = contextJson,
            )

        repository.updateReferenceItem(
            id = currentItem.id,
            title = currentItem.title,
            subject = currentItem.subject,
            issueYear = currentItem.issueYear,
            issueDate = currentItem.issueDate,
            issueDateNum = currentItem.issueDateNum,
            faceValue = currentItem.faceValue,
            faceValueInscription = currentItem.faceValueInscription,
            additionalText = currentItem.additionalText,
            denominationId = currentItem.denominationId?.value,
            detailsJson = finalDetailsWithDerived.toString(),
            updateVariants = false,
        )

        return repository.getReferenceItemById(currentItem.id).firstOrNull()
    }
}
