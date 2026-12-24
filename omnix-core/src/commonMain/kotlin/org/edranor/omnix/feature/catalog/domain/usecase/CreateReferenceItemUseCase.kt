/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Staged image payload attached to a newly created catalog reference item before persistence.
 */
data class DraftCatalogItemImage(
    val id: String,
    val bytes: ByteArray,
    val caption: String? = null,
    val isPrimary: Boolean = false,
    val isAltImage: Boolean = false,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DraftCatalogItemImage) return false
        return id == other.id &&
            bytes.contentEquals(other.bytes) &&
            caption == other.caption &&
            isPrimary == other.isPrimary &&
            isAltImage == other.isAltImage
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + bytes.contentHashCode()
        result = 31 * result + (caption?.hashCode() ?: 0)
        result = 31 * result + isPrimary.hashCode()
        result = 31 * result + isAltImage.hashCode()
        return result
    }
}

/**
 * Parameters required to manually create a new catalog reference item.
 */
data class CreateReferenceItemParams(
    val categoryId: String,
    val validationRules: List<FieldDefinition> = emptyList(),
    val title: String? = null,
    val subject: String? = null,
    val issueDate: String? = null,
    val faceValue: String? = null,
    val faceValueInscription: String? = null,
    val additionalText: String? = null,
    val denominationText: String? = null,
    val countryName: String? = null,
    val detailsMap: Map<String, String> = emptyMap(),
    val catalogs: List<CatalogReference> = emptyList(),
    val majorVariantRootSourceId: String? = null,
    val majorVariantRootSourceRef: String? = null,
    val minorVariantRootSourceId: String? = null,
    val minorVariantRootSourceRef: String? = null,
    val overprintRootSourceId: String? = null,
    val overprintRootSourceRef: String? = null,
    val sectionId: String? = null,
    val draftImages: List<DraftCatalogItemImage> = emptyList(),
)

/**
 * Use case for manually creating a new catalog [ReferenceItemModel], resolving structural
 * references (country, denomination, section), computing derived fields, persisting catalog
 * codes, variants, and any staged images.
 */
class CreateReferenceItemUseCase(
    private val repository: ReferenceItemsRepository,
    private val imageRepository: ImageRepository? = null,
) {
    /**
     * Creates and persists a new catalog reference item and returns the freshly reloaded model.
     */
    suspend fun createReferenceItem(params: CreateReferenceItemParams): ReferenceItemModel? {
        val newId = "ref_${generateUuidString()}"
        val requestedCountryName =
            normalizeCountryName(params.countryName)
                ?: extractRequestedCountryName(params.detailsMap)

        val countryId = requestedCountryName?.let { repository.getOrCreateCountryId(it) }
        val issueYear = parseIssueYear(params.issueDate)
        val issueDateNum =
            params.issueDate?.let { parseDateToNum(it) }?.takeIf { it in 10000101L..99991231L }

        val denominationId =
            params.denominationText?.trim()?.takeIf { it.isNotBlank() }?.let { denom ->
                countryId?.let { cid -> repository.getOrCreateDenominationId(denom, cid) }
            }

        val effectiveSectionId =
            params.sectionId ?: if (issueDateNum != null || issueYear != null) {
                repository.resolveSectionId(
                    categoryId = params.categoryId,
                    countryId = countryId,
                    issueDateNum = issueDateNum,
                    issueYear = issueYear,
                )
            } else {
                null
            }

        val cleanDetails =
            params.detailsMap
                .filterKeys { key -> !key.equals("Country", ignoreCase = true) }
                .filterValues { value -> value.isNotBlank() }

        val itemContext =
            ReferenceItemModel(
                id = newId,
                categoryId = CategoryId(params.categoryId),
                countryId = countryId?.let { CountryId(it) },
                countryName = requestedCountryName,
                countryShortName = requestedCountryName,
                sectionId = effectiveSectionId,
                title = params.title,
                subject = params.subject,
                issueYear = issueYear,
                issueDate = params.issueDate,
                issueDateNum = issueDateNum,
                faceValue = params.faceValue,
                faceValueInscription = params.faceValueInscription,
                additionalText = params.additionalText,
                denominationId = denominationId?.let { DenominationId(it) },
                denominationName = params.denominationText,
                details = cleanDetails,
            )

        val contextJson =
            Json.encodeToJsonElement(
                ReferenceItemModel.serializer(),
                itemContext,
            ) as JsonObject
        val detailsJsonObject = JsonObject(cleanDetails.mapValues { JsonPrimitive(it.value) })
        val finalDetailsWithDerived =
            DerivedFieldsHelper.applyDerivedFields(
                detailsJsonObject,
                params.validationRules,
                itemContext = contextJson,
            )

        repository.insertReferenceItem(itemContext)

        repository.updateReferenceItem(
            id = newId,
            title = params.title,
            subject = params.subject,
            issueYear = issueYear,
            issueDate = params.issueDate,
            issueDateNum = issueDateNum,
            faceValue = params.faceValue,
            faceValueInscription = params.faceValueInscription,
            additionalText = params.additionalText,
            denominationId = denominationId,
            detailsJson = finalDetailsWithDerived.toString(),
            majorVariantRootSourceId = params.majorVariantRootSourceId,
            majorVariantRootSourceRef = params.majorVariantRootSourceRef,
            minorVariantRootSourceId = params.minorVariantRootSourceId,
            minorVariantRootSourceRef = params.minorVariantRootSourceRef,
            overprintRootSourceId = params.overprintRootSourceId,
            overprintRootSourceRef = params.overprintRootSourceRef,
            catalogs = params.catalogs.takeIf { it.isNotEmpty() },
            countryId = countryId,
            sectionId = effectiveSectionId,
            updateSection = true,
        )

        if (imageRepository != null && params.draftImages.isNotEmpty()) {
            val hasExplicitPrimary = params.draftImages.any { it.isPrimary }
            params.draftImages.forEachIndexed { index, draft ->
                imageRepository.insertImage(
                    itemId = newId,
                    imageData = draft.bytes,
                    caption = draft.caption,
                    isPrimary = if (hasExplicitPrimary) draft.isPrimary else index == 0,
                    isAltImage = if (draft.isAltImage) 1L else 0L,
                    sortOrder = (index + 1).toLong(),
                )
            }
        }

        return repository.getReferenceItemById(newId).firstOrNull()
    }

    private fun extractRequestedCountryName(detailsMap: Map<String, String>): String? =
        normalizeCountryName(detailsMap["Country"] ?: detailsMap["country"])

    private fun normalizeCountryName(raw: String?): String? {
        val trimmed = raw?.trim() ?: return null
        val isPlaceholder =
            trimmed.equals("Unknown Country", ignoreCase = true) ||
                trimmed.equals("Unknown", ignoreCase = true)
        return trimmed.takeIf { it.isNotBlank() && !isPlaceholder }
    }

    private fun parseIssueYear(issueDate: String?): Long? =
        issueDate?.let { dateStr ->
            val match = Regex("""\b(1[0-9]{3}|20[0-2][0-9])(?:[a-zA-Z]{1,2})?\b""").find(dateStr)
            match?.groupValues?.get(1)?.toLongOrNull()
                ?: dateStr.trim().take(4).toLongOrNull()?.takeIf { it in 1000L..9999L }
        }
}
