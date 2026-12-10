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

package org.edranor.omnix.feature.inventory.domain.ezentry

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.edranor.omnix.feature.catalog.domain.ImageRightsStatus
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.CertificationDetails
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel
import org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus
import org.edranor.omnix.feature.storefront.domain.StorefrontPayloadBuilder
import org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel
import org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository
import org.edranor.omnix.feature.storefront.domain.resolveCategoryPrefix

/**
 * Physical specimen photo held in the EZEntry intake buffer prior to submission.
 */
data class SpecimenPhotoDraft(
    val id: String,
    val bytes: ByteArray,
    val filename: String,
    val caption: String? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SpecimenPhotoDraft) return false
        return id == other.id && filename == other.filename && caption == other.caption && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + bytes.contentHashCode()
        result = 31 * result + filename.hashCode()
        result = 31 * result + (caption?.hashCode() ?: 0)
        return result
    }
}

/**
 * Validated user submission payload produced by the EZEntry dialog / ViewModel.
 */
data class EZEntrySubmission(
    val categoryId: String,
    val categoryCode: String?,
    val categoryName: String?,
    val locationId: String? = null,
    val newLocationName: String? = null,
    val lotId: String? = null,
    val currency: String = "EUR",
    val selectedCandidate: IntakeMatchCandidate? = null,
    val resolvedExternalDetails: ResolvedCatalogReference? = null,
    val countryName: String? = null,
    val countryCode: String? = null,
    val issueYear: Long? = null,
    val faceValue: String? = null,
    val faceValueNum: Double? = null,
    val title: String? = null,
    val additionalText: String? = null,
    val catalogNumber: String? = null,
    val catalogPublisher: String? = null,
    val conditionId: Long? = null,
    val conditionCode: String? = null,
    val conditionName: String? = null,
    val certService: String? = null,
    val certNumber: String? = null,
    val certGrade: String? = null,
    val purchasePrice: Double? = null,
    val askingPrice: Double? = null,
    val sellerNotes: String? = null,
    val specimenPhotos: List<SpecimenPhotoDraft> = emptyList(),
    val publishToStorefront: Boolean = false,
)

/**
 * Result returned after committing an EZEntry intake (and optional Storefront Direct publish).
 */
data class EZEntrySubmitResult(
    val referenceItemId: String,
    val inventoryItemId: String,
    val sku: String?,
    val published: Boolean,
    val showcaseUrl: String?,
    val displaySummary: String,
    val warningMessage: String? = null,
)

/**
 * Atomically resolves or creates the catalog [ReferenceItemModel], inserts the physical
 * [InventoryItemModel] + [ImageRightsStatus.OWNED] specimen photos, assigns a sequential SKU,
 * and (when requested) publishes directly to Omnix Storefront (`StorefrontTargetChannel.DIRECT`)
 * after enforcing strict copyright hygiene.
 */
class EZEntrySubmitUseCase(
    private val database: OmnixDatabase,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val publishersRepository: PublishersRepository,
    private val imageRepository: ImageRepository,
    private val inventoryRepository: InventoryRepository,
    private val storefrontRepository: StorefrontRepository,
    private val storefrontApiClient: StorefrontApiClient,
    private val settingsRepository: SettingsRepository,
    private val appEventBus: AppEventBus? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /** Validates the EZEntry intake draft, persists local catalog/inventory/photo records, and optionally publishes DIRECT to Storefront. */
    suspend fun execute(submission: EZEntrySubmission): Result<EZEntrySubmitResult> =
        withContext(dispatcher) {
            try {
                validatePublishPreconditions(submission)?.let { return@withContext Result.failure(it) }

                val (refItemId, referenceItem) = resolveOrCreateReferenceItem(submission)
                val (resolvedLocationId, trimmedNewLoc) = resolveLocationId(submission)
                val (invId, inventoryItem) = persistInventoryAndPhotos(submission, refItemId, resolvedLocationId, trimmedNewLoc)

                val storedImages = database.collectiblesQueries.getImagesForInventoryItem(invId).executeAsList()
                storedImages.mapNotNull { it.image_hash }.forEach { hash ->
                    imageRepository.updateImageRightsStatus(hash, ImageRightsStatus.OWNED)
                }

                val prefix = resolveCategoryPrefix(submission.categoryCode, submission.categoryName)
                val shouldGenerateSku = submission.askingPrice != null || submission.publishToStorefront
                val assignedSku = if (shouldGenerateSku) storefrontRepository.getNextSku(prefix) else null
                val storefrontListing = createStorefrontDraftIfRequested(submission, invId, assignedSku, shouldGenerateSku)

                val (published, showcaseUrl, warningMessage) =
                    publishDirectListingIfRequested(
                        submission = submission,
                        storefrontListing = storefrontListing,
                        storedImages = storedImages.mapNotNull { it.image_hash },
                        referenceItem = referenceItem,
                        inventoryItem = inventoryItem,
                        invId = invId,
                        assignedSku = assignedSku,
                    )

                appEventBus?.let { bus ->
                    bus.notifyReferenceItemUpdated(refItemId)
                    OmnixLogger.i("EZEntrySubmitUseCase", "Created inventory item $invId (ref=$refItemId, sku=$assignedSku)")
                }

                Result.success(
                    EZEntrySubmitResult(
                        referenceItemId = refItemId,
                        inventoryItemId = invId,
                        sku = assignedSku,
                        published = published,
                        showcaseUrl = showcaseUrl,
                        displaySummary = buildDisplaySummary(submission),
                        warningMessage = warningMessage,
                    ),
                )
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (e: Exception) {
                OmnixLogger.e("EZEntrySubmitUseCase", "EZEntry submission failed: ${e.message}", e)
                Result.failure(e)
            }
        }

    private fun validatePublishPreconditions(submission: EZEntrySubmission): IllegalStateException? {
        if (!submission.publishToStorefront) return null
        if (submission.specimenPhotos.isEmpty()) {
            return IllegalStateException(
                "Storefront Direct publishing requires at least one self-captured (OWNED) specimen photo.",
            )
        }
        if ((submission.askingPrice ?: 0.0) <= 0.0) {
            return IllegalStateException("Storefront Direct publishing requires a positive asking price.")
        }
        return null
    }

    private suspend fun resolveLocationId(submission: EZEntrySubmission): Pair<String, String?> {
        val trimmedNewLoc = submission.newLocationName?.trim()?.takeIf { it.isNotEmpty() }
        val resolvedId =
            when {
                trimmedNewLoc != null ->
                    inventoryRepository.ensureLocationExists(
                        name = trimmedNewLoc,
                        type = "Box",
                        categoryId = submission.categoryId,
                    )
                !submission.locationId.isNullOrBlank() -> submission.locationId
                else -> {
                    val defaultName =
                        settingsRepository.defaultAcquisitionLocation.value.ifBlank {
                            SettingsRepository.DEFAULT_ACQUISITION_LOCATION
                        }
                    inventoryRepository.ensureLocationExists(
                        name = defaultName,
                        type = "Box",
                        categoryId = submission.categoryId,
                    )
                }
            }
        return resolvedId to trimmedNewLoc
    }

    private suspend fun persistInventoryAndPhotos(
        submission: EZEntrySubmission,
        refItemId: String,
        resolvedLocationId: String,
        trimmedNewLoc: String?,
    ): Pair<String, InventoryItemModel> {
        val invId = "inv_${generateUuidString()}"
        val certDetails =
            if (!submission.certService.isNullOrBlank() && !submission.certNumber.isNullOrBlank()) {
                CertificationDetails(
                    service = submission.certService.trim(),
                    certNumber = submission.certNumber.trim(),
                    grade = submission.certGrade?.trim()?.takeIf { it.isNotEmpty() } ?: submission.conditionCode,
                )
            } else {
                null
            }

        val customAttrMap =
            buildMap {
                submission.sellerNotes?.trim()?.takeIf { it.isNotEmpty() }?.let { put("Notes", it) }
                submission.additionalText?.trim()?.takeIf { it.isNotEmpty() }?.let { put("Variety", it) }
            }
        val customAttrJson = if (customAttrMap.isEmpty()) "{}" else Json.encodeToString(customAttrMap)
        val initialStatus = if (submission.publishToStorefront) InventoryStatus.FOR_SALE else InventoryStatus.OWNED

        val inventoryItem =
            InventoryItemModel(
                id = invId,
                referenceItemId = refItemId,
                conditionId = submission.conditionId,
                status = initialStatus,
                customAttributes = customAttrJson,
                locationQuantities =
                    listOf(
                        InventoryItemLocationQuantityModel(
                            locationId = resolvedLocationId,
                            locationName = trimmedNewLoc,
                            quantity = 1,
                        ),
                    ),
                conditionName = submission.conditionName,
                conditionCode = submission.conditionCode,
                dispositionNotes = submission.sellerNotes?.trim()?.takeIf { it.isNotEmpty() },
                financialDetails =
                    FinancialDetails(
                        currency = submission.currency.ifBlank { "EUR" },
                        purchasePrice = submission.purchasePrice,
                        currentValue = submission.askingPrice,
                    ),
                certification = certDetails,
                lotId = submission.lotId?.takeIf { it.isNotBlank() },
            )
        inventoryRepository.insertInventoryItem(inventoryItem)

        submission.specimenPhotos.forEachIndexed { index, photo ->
            inventoryRepository.insertInventoryItemImage(
                inventoryItemId = invId,
                imageData = photo.bytes,
                originalFilename = photo.filename,
                caption = photo.caption,
                isPrimary = (index == 0),
            )
        }

        return invId to inventoryItem
    }

    private suspend fun createStorefrontDraftIfRequested(
        submission: EZEntrySubmission,
        invId: String,
        assignedSku: String?,
        shouldGenerateSku: Boolean,
    ): InventoryItemStorefrontModel? {
        if (!shouldGenerateSku) return null
        val draft =
            InventoryItemStorefrontModel(
                inventoryItemId = invId,
                targetChannel = StorefrontTargetChannel.DIRECT,
                sku = assignedSku,
                askingPrice = submission.askingPrice,
                currency = submission.currency.ifBlank { "EUR" },
                listingStatus = StorefrontListingStatus.DRAFT,
                sellerNotes = submission.sellerNotes?.trim()?.takeIf { it.isNotEmpty() },
            )
        storefrontRepository.saveStorefrontListing(draft)
        return draft
    }

    private suspend fun publishDirectListingIfRequested(
        submission: EZEntrySubmission,
        storefrontListing: InventoryItemStorefrontModel?,
        storedImages: List<String>,
        referenceItem: ReferenceItemModel,
        inventoryItem: InventoryItemModel,
        invId: String,
        assignedSku: String?,
    ): Triple<Boolean, String?, String?> {
        if (!submission.publishToStorefront || storefrontListing == null) return Triple(false, null, null)

        val specimenHashes =
            storedImages.filter { hash ->
                imageRepository.getImageRightsStatus(hash) != ImageRightsStatus.THIRD_PARTY_RESTRICTED
            }
        check(specimenHashes.isNotEmpty()) {
            "Copyright gate blocked publishing: no OWNED or PUBLIC_DOMAIN specimen photos found."
        }

        val baseUrl = settingsRepository.storefrontUrl.value.trim()
        val altUrl = settingsRepository.storefrontAlternateUrl.value.trim().takeIf { it.isNotEmpty() }
        val token = settingsRepository.storefrontApiToken.value.trim()

        if (baseUrl.isBlank() && altUrl.isNullOrBlank()) {
            return Triple(false, null, "Saved locally as DRAFT (Storefront URL not configured in Settings).")
        }

        val effectiveUploadBase = baseUrl.ifBlank { altUrl.orEmpty() }
        val missingHashes = storefrontApiClient.checkImages(effectiveUploadBase, token, specimenHashes).getOrElse { specimenHashes }
        for (hash in missingHashes) {
            val blob = database.collectiblesQueries.getImageBlobByHash(hash).executeAsOneOrNull() ?: continue
            storefrontApiClient.uploadImage(effectiveUploadBase, token, hash, blob, "image/jpeg")
        }

        // Strictly pass ONLY specimenHashes; catalogImageHashes stays emptyList()
        val payload =
            StorefrontPayloadBuilder.buildListingPayload(
                referenceItem = referenceItem,
                inventoryItem = inventoryItem,
                storefrontListing = storefrontListing,
                inventoryItemImageHashes = specimenHashes,
                catalogImageHashes = emptyList(),
                categoryCode = submission.categoryCode,
                sectionName = referenceItem.sectionName,
            )

        val publishRes = storefrontApiClient.publishListing(baseUrl, token, payload, altUrl)
        return if (publishRes.isSuccess) {
            val resp = publishRes.getOrThrow()
            storefrontRepository.updateRemoteDetails(
                inventoryItemId = invId,
                storefrontListingId = resp.storefrontListingId,
                externalListingId = resp.channelResult?.externalListingId,
                externalUrl = resp.channelResult?.externalUrl,
                showcaseUrl = resp.showcaseUrl,
                status = StorefrontListingStatus.ACTIVE,
                sku = assignedSku,
                errorMessage = null,
                syncedAt = "Just now",
            )
            Triple(true, resp.showcaseUrl, null)
        } else {
            val err = publishRes.exceptionOrNull()?.message ?: "Publish failed"
            storefrontRepository.updateListingStatus(invId, StorefrontListingStatus.ERROR, err)
            Triple(false, null, "Saved locally, Storefront publish failed: $err")
        }
    }

    private fun buildDisplaySummary(submission: EZEntrySubmission): String =
        listOfNotNull(
            submission.countryName?.takeIf { it.isNotBlank() },
            submission.issueYear?.toString(),
            submission.faceValue?.takeIf { it.isNotBlank() },
            submission.title?.takeIf { it.isNotBlank() },
            submission.conditionCode?.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { "New Inventory Item" }

    private suspend fun resolveOrCreateReferenceItem(submission: EZEntrySubmission): Pair<String, ReferenceItemModel> {
        findExistingReferenceItem(submission)?.let { return it }
        return createNewReferenceItem(submission)
    }

    private suspend fun findExistingReferenceItem(submission: EZEntrySubmission): Pair<String, ReferenceItemModel>? {
        val candidate = submission.selectedCandidate
        val extDetails = submission.resolvedExternalDetails

        val directLocalId = candidate?.existingReferenceItemId?.takeIf { it.isNotBlank() }
        if (directLocalId != null) {
            referenceItemsRepository.getReferenceItemByIdSync(directLocalId)?.let { return directLocalId to it }
        }

        if (extDetails != null) {
            val sourceMatchId = referenceItemsRepository.getReferenceItemIdBySource(extDetails.sourceId, extDetails.sourceItemId)
            if (sourceMatchId != null) {
                referenceItemsRepository.getReferenceItemByIdSync(sourceMatchId)?.let { return sourceMatchId to it }
            }
        }

        val fields = extractEffectiveCatalogFields(submission)
        for ((pubCode, codeVal) in fields.pubPairs) {
            val hitId =
                referenceItemsRepository.getReferenceItemIdByPublisherCode(
                    publisherCode = pubCode,
                    codeValue = codeVal,
                    countryCode = fields.countryCode,
                    countryName = fields.countryName,
                    categoryCode = submission.categoryCode,
                )
            if (hitId != null) {
                referenceItemsRepository.getReferenceItemByIdSync(hitId)?.let { return hitId to it }
            }
        }

        val naturalHitId =
            referenceItemsRepository.findEzEntryReferenceItemId(
                countryCode = fields.countryCode,
                countryName = fields.countryName,
                issueYear = fields.issueYear,
                title = fields.title,
                additionalText = fields.additionalText,
                categoryCode = submission.categoryCode,
                faceValue = fields.faceValue,
                faceValueNum = fields.faceValueNum,
            )
        return naturalHitId?.let { id -> referenceItemsRepository.getReferenceItemByIdSync(id)?.let { id to it } }
    }

    private data class EffectiveCatalogFields(
        val countryName: String?,
        val countryCode: String?,
        val title: String?,
        val additionalText: String?,
        val faceValue: String?,
        val faceValueNum: Double?,
        val issueYear: Long?,
        val pubPairs: List<Pair<String, String>>,
    )

    private fun extractEffectiveCatalogFields(submission: EZEntrySubmission): EffectiveCatalogFields {
        val candidate = submission.selectedCandidate
        val extDetails = submission.resolvedExternalDetails
        val pubPairs =
            buildList {
                if (!submission.catalogNumber.isNullOrBlank() && !submission.catalogPublisher.isNullOrBlank()) {
                    add(submission.catalogPublisher to submission.catalogNumber)
                }
                addAll(extDetails?.publisherCodes.orEmpty())
                addAll(candidate?.publisherCodes.orEmpty())
            }.distinct()

        return EffectiveCatalogFields(
            countryName = submission.countryName?.trim()?.takeIf { it.isNotEmpty() } ?: candidate?.countryName ?: extDetails?.countryName,
            countryCode = submission.countryCode?.trim()?.takeIf { it.isNotEmpty() } ?: candidate?.countryCode ?: extDetails?.countryCode,
            title = submission.title?.trim()?.takeIf { it.isNotEmpty() },
            additionalText = submission.additionalText?.trim()?.takeIf { it.isNotEmpty() },
            faceValue = submission.faceValue?.trim()?.takeIf { it.isNotEmpty() } ?: candidate?.faceValue ?: extDetails?.faceValue,
            faceValueNum = submission.faceValueNum ?: candidate?.faceValueNum ?: extDetails?.faceValueNum,
            issueYear = submission.issueYear ?: candidate?.issueYear ?: extDetails?.minYear,
            pubPairs = pubPairs,
        )
    }

    private suspend fun createNewReferenceItem(submission: EZEntrySubmission): Pair<String, ReferenceItemModel> {
        val candidate = submission.selectedCandidate
        val extDetails = submission.resolvedExternalDetails
        val fields = extractEffectiveCatalogFields(submission)
        val effectiveCountryName = fields.countryName
        val effectiveCountryCode = fields.countryCode
        val effectiveTitle = fields.title
        val effectiveAdditional = fields.additionalText
        val effectiveFaceValue = fields.faceValue
        val effectiveFaceNum = fields.faceValueNum
        val effectiveYear = fields.issueYear
        val pubPairs = fields.pubPairs

        // Create new ReferenceItemModel
        val newRefId = "ref_${generateUuidString()}"
        val countryId = effectiveCountryName?.let { referenceItemsRepository.getOrCreateCountryId(it) }
        val denomId =
            if (effectiveFaceValue != null && countryId != null) {
                referenceItemsRepository.getOrCreateDenominationId(effectiveFaceValue, countryId, null)
            } else {
                null
            }
        val sectionName = extDetails?.sectionName ?: candidate?.sectionName
        val sectionId =
            if (sectionName != null) {
                referenceItemsRepository.getSectionIdByName(sectionName, submission.categoryId, countryId)
            } else {
                null
            } ?: referenceItemsRepository.resolveSectionId(
                categoryId = submission.categoryId,
                countryId = countryId,
                issueDateNum = effectiveYear?.let { it * 10000L + 101L },
                issueYear = effectiveYear,
            )

        val dataSourceId =
            if (extDetails != null) {
                referenceItemsRepository.ensureDataSourceExists(
                    id = extDetails.sourceId,
                    name = extDetails.sourceId.replaceFirstChar { it.uppercase() },
                    code = extDetails.sourceId.uppercase(),
                )
                extDetails.sourceId
            } else {
                null
            }

        val detailsMap =
            buildMap {
                candidate?.composition?.let { put("Composition", it) }
                candidate?.weightG?.let { put("Weight", "$it g") }
                candidate?.diameterMm?.let { put("Diameter", "$it mm") }
                candidate?.edge?.let { put("Edge", it) }
                candidate?.shape?.let { put("Shape", it) }
                extDetails?.specs?.forEach { (k, v) -> put(k, v) }
            }

        val model =
            ReferenceItemModel(
                id = newRefId,
                categoryId = CategoryId(submission.categoryId),
                categoryCode = submission.categoryCode,
                categoryName = submission.categoryName,
                countryId = countryId?.let { CountryId(it) },
                countryName = effectiveCountryName,
                countryCode = effectiveCountryCode,
                sectionId = sectionId,
                sectionName = sectionName,
                title = effectiveTitle,
                issueYear = effectiveYear,
                issueDate = effectiveYear?.toString(),
                issueDateNum = effectiveYear?.let { it * 10000L + 101L },
                faceValue = effectiveFaceValue,
                faceValueNum = effectiveFaceNum,
                additionalText = effectiveAdditional,
                denominationId = denomId?.let { DenominationId(it) },
                dataSourceId = dataSourceId?.let { DataSourceId(it) },
                dataSourceItemId = extDetails?.sourceItemId,
                catalogCode = pubPairs.firstOrNull()?.second,
                details = detailsMap,
            )

        referenceItemsRepository.insertReferenceItem(model)

        pubPairs.forEach { (pubCode, codeVal) ->
            val pubId = publishersRepository.getOrCreatePublisher(pubCode, pubCode, isPricingCatalog = true)
            publishersRepository.insertPublisherCode(newRefId, pubId, codeVal)
        }

        val reloaded = referenceItemsRepository.getReferenceItemByIdSync(newRefId) ?: model
        return newRefId to reloaded
    }
}
