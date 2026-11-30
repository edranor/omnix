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

package org.edranor.omnix.feature.storefront.domain

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.data.isRestrictedCountryJurisdiction
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository

sealed interface BulkPublishChannelMode {
    data object CountryDefault : BulkPublishChannelMode

    data class Override(
        val targetChannel: StorefrontTargetChannel,
        val customChannelName: String? = null,
    ) : BulkPublishChannelMode
}

data class BulkPublishItemCandidate(
    val inventoryItem: InventoryItemModel,
    val referenceItem: ReferenceItemModel,
    val country: CountryModel?,
    val resolvedChannel: StorefrontTargetChannel,
    val resolvedChannelCustomName: String? = null,
    val isRestrictedJurisdiction: Boolean,
    val askingPrice: Double?,
    val currency: String,
    val photoHashes: List<String>,
    val isEligible: Boolean,
    val skipReason: String? = null,
    val hasOnlyCatalogImages: Boolean = false,
    val isCoinOnABudget: Boolean = false,
    val hasCopyrightRestrictedImages: Boolean = false,
) {
    val effectiveChannel: String get() = resolvedChannelCustomName ?: resolvedChannel.name
}

data class BulkPublishPlan(
    val totalSelected: Int,
    val eligibleItems: List<BulkPublishItemCandidate>,
    val skippedItems: List<BulkPublishItemCandidate>,
    val channelCounts: Map<String, Int>,
    val restrictedCountryCount: Int,
    val restrictedCountryNames: List<String>,
    val catalogOnlyImageCount: Int = 0,
    val copyrightRestrictedImageCount: Int = 0,
)

data class BulkPublishProgress(
    val currentIndex: Int,
    val totalCount: Int,
    val currentTitle: String,
    val successCount: Int,
    val failedCount: Int,
    val lastError: String? = null,
)

data class BulkPublishResult(
    val totalProcessed: Int,
    val successCount: Int,
    val failedCount: Int,
    val failureReasons: Map<String, String>,
)

class BulkPublishStorefrontUseCase(
    private val apiClient: StorefrontApiClient,
    private val storefrontRepository: StorefrontRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val inventoryRepository: InventoryRepository,
    private val countriesRepository: CountriesRepository,
    private val settingsRepository: SettingsRepository,
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    /**
     * Builds a pre-flight execution plan analyzing eligible items, channel routing,
     * and restricted country detection based on the user's selected mode.
     */
    suspend fun preparePlan(
        items: List<InventoryItemDetailsModel>,
        channelMode: BulkPublishChannelMode,
        keepRestrictedDirect: Boolean = true,
    ): BulkPublishPlan =
        withContext(dispatcher) {
            val eligible = mutableListOf<BulkPublishItemCandidate>()
            val skipped = mutableListOf<BulkPublishItemCandidate>()

            val countries = countriesRepository.getAllCountries(10000, 0).firstOrNull() ?: emptyList()
            val countryMap = countries.associateBy { it.id }

            for (itemDetails in items) {
                val inv = itemDetails.inventoryItem
                val ref = itemDetails.referenceItem

                if (ref == null) {
                    // Cannot publish without catalog definition
                    continue
                }

                val country =
                    ref.countryId?.let { countryMap[it.value] }
                        ?: countries.find { it.name.equals(ref.countryName, ignoreCase = true) }

                val isRestricted = isRestrictedCountryJurisdiction(country?.name ?: ref.countryName, country?.code)

                val (resolvedChannel, customName) =
                    when (channelMode) {
                        is BulkPublishChannelMode.CountryDefault -> {
                            val defaultStr = country?.defaultChannel ?: "DIRECT"
                            when (defaultStr.uppercase()) {
                                "DIRECT", "SHOWCASE" -> StorefrontTargetChannel.DIRECT to null
                                "COLNECT" -> StorefrontTargetChannel.COLNECT to null
                                "EBAY" -> StorefrontTargetChannel.EBAY to null
                                else -> StorefrontTargetChannel.DIRECT to defaultStr.uppercase()
                            }
                        }
                        is BulkPublishChannelMode.Override -> {
                            if (channelMode.targetChannel == StorefrontTargetChannel.EBAY && isRestricted && keepRestrictedDirect) {
                                StorefrontTargetChannel.DIRECT to null
                            } else {
                                channelMode.targetChannel to channelMode.customChannelName
                            }
                        }
                    }

                val specimenPhotoHashes =
                    database.collectiblesQueries.getImagesForInventoryItem(inv.id)
                        .executeAsList()
                        .mapNotNull { it.image_hash }

                val catalogPhotoHashes =
                    if (specimenPhotoHashes.isEmpty()) {
                        database.collectiblesQueries.getImagesForReferenceItem(ref.id)
                            .executeAsList()
                            .mapNotNull { it.image_hash }
                    } else {
                        emptyList()
                    }

                val effectivePhotoHashes = if (specimenPhotoHashes.isNotEmpty()) specimenPhotoHashes else catalogPhotoHashes
                val hasOnlyCatalogImages = specimenPhotoHashes.isEmpty() && catalogPhotoHashes.isNotEmpty()
                val rightsRows =
                    if (effectivePhotoHashes.isNotEmpty()) {
                        database.collectiblesQueries.getImageRightsStatusesByHashes(effectivePhotoHashes).executeAsList()
                    } else {
                        emptyList()
                    }
                val hasCopyrightRestrictedImages = rightsRows.any { it.rights_status == "THIRD_PARTY_RESTRICTED" }
                val isCoinBudget =
                    isCoinOnABudget(
                        sourceCode = ref.sourceCode,
                        sourceName = ref.sourceFullName,
                        sourceRef = ref.sourceRef,
                        dataSourceId = ref.dataSourceId?.toString(),
                        details = ref.details,
                    )

                val price =
                    inv.financialDetails?.currentValue
                        ?: inv.financialDetails?.purchasePrice
                        ?: inv.financialDetails?.soldPrice
                val currency = inv.financialDetails?.currency?.ifBlank { "GBP" } ?: "GBP"

                val isSold = inv.status == InventoryStatus.SOLD
                val isWanted = inv.status == InventoryStatus.WANTED

                val skipReason =
                    when {
                        isSold -> "Item is marked as SOLD"
                        isWanted -> "Item is marked as WANTED"
                        price == null || price <= 0.0 -> "Missing asking price"
                        effectivePhotoHashes.isEmpty() -> "No photos attached (neither specimen nor catalog)"
                        else -> null
                    }

                val candidate =
                    BulkPublishItemCandidate(
                        inventoryItem = inv,
                        referenceItem = ref,
                        country = country,
                        resolvedChannel = resolvedChannel,
                        resolvedChannelCustomName = customName,
                        isRestrictedJurisdiction = isRestricted,
                        askingPrice = price,
                        currency = currency,
                        photoHashes = effectivePhotoHashes,
                        isEligible = skipReason == null,
                        skipReason = skipReason,
                        hasOnlyCatalogImages = hasOnlyCatalogImages,
                        isCoinOnABudget = isCoinBudget,
                        hasCopyrightRestrictedImages = hasCopyrightRestrictedImages,
                    )

                if (candidate.isEligible) {
                    eligible.add(candidate)
                } else {
                    skipped.add(candidate)
                }
            }

            val channelCounts = eligible.groupingBy { it.effectiveChannel }.eachCount()
            val restrictedCandidates = eligible.filter { it.isRestrictedJurisdiction }
            val restrictedNames = restrictedCandidates.mapNotNull { it.country?.name ?: it.referenceItem.countryName }.distinct()
            val catalogOnlyCount = eligible.count { it.hasOnlyCatalogImages }
            val copyrightRestrictedCount = eligible.count { it.hasCopyrightRestrictedImages }

            BulkPublishPlan(
                totalSelected = items.size,
                eligibleItems = eligible,
                skippedItems = skipped,
                channelCounts = channelCounts,
                restrictedCountryCount = restrictedCandidates.size,
                restrictedCountryNames = restrictedNames,
                catalogOnlyImageCount = catalogOnlyCount,
                copyrightRestrictedImageCount = copyrightRestrictedCount,
            )
        }

    /**
     * Executes bulk publishing of all eligible candidates, reporting progress via callback.
     * Uses atomic batch publishing where available on the server to prevent screen flickering
     * and partial state, falling back gracefully to individual publishing.
     */
    suspend fun executePublish(
        candidates: List<BulkPublishItemCandidate>,
        onProgress: (BulkPublishProgress) -> Unit,
    ): BulkPublishResult =
        withContext(dispatcher) {
            val baseUrl = settingsRepository.storefrontUrl.value
            val token = settingsRepository.storefrontApiToken.value

            if (baseUrl.isBlank() || token.isBlank()) {
                throw IllegalStateException("Storefront Base URL and API Token must be configured in Settings")
            }

            var successCount = 0
            var failedCount = 0
            val failures = mutableMapOf<String, String>()
            val total = candidates.size

            if (total == 0) {
                return@withContext BulkPublishResult(0, 0, 0, emptyMap())
            }

            // 1. Upload missing images across all candidates first
            val allPhotoHashes = candidates.flatMap { it.photoHashes }.distinct()
            if (allPhotoHashes.isNotEmpty()) {
                val checkRes = apiClient.checkImages(baseUrl, token, allPhotoHashes)
                if (checkRes.isSuccess) {
                    val missingHashes = checkRes.getOrThrow()
                    for ((imgIndex, hash) in missingHashes.withIndex()) {
                        onProgress(
                            BulkPublishProgress(
                                currentIndex = 0,
                                totalCount = total,
                                currentTitle = "Uploading image ${imgIndex + 1}/${missingHashes.size}...",
                                successCount = 0,
                                failedCount = 0,
                            ),
                        )
                        val imgBlob = database.collectiblesQueries.getImageBlobByHash(hash).executeAsOneOrNull()
                        if (imgBlob != null) {
                            apiClient.uploadImage(
                                baseUrl = baseUrl,
                                token = token,
                                hash = hash,
                                bytes = imgBlob,
                                mimeType = "image/jpeg",
                            )
                        }
                    }
                }
            }

            // 2. Build Listing Models & Payloads with unique assigned SKUs
            var currentNextNum =
                withContext(dispatcher) {
                    val maxNum = database.storefrontQueries.getMaxSkuNumber().executeAsOneOrNull()?.MAX ?: 10000L
                    maxOf(maxNum, 10000L)
                }

            val preparedListings =
                candidates.map { candidate ->
                    val existingListing = storefrontRepository.getStorefrontListingSync(candidate.inventoryItem.id)
                    val prefix = resolveCategoryPrefix(candidate.referenceItem.categoryCode, candidate.referenceItem.categoryName)
                    val effectiveSku =
                        existingListing?.sku?.takeIf { it.isNotBlank() }
                            ?: candidate.inventoryItem.sku?.takeIf { it.isNotBlank() }
                            ?: run {
                                currentNextNum++
                                generateSku(prefix, currentNextNum)
                            }

                    val listingModel =
                        (existingListing ?: InventoryItemStorefrontModel(inventoryItemId = candidate.inventoryItem.id)).copy(
                            targetChannel = candidate.resolvedChannel,
                            channelCustomName = candidate.resolvedChannelCustomName,
                            askingPrice = candidate.askingPrice,
                            currency = candidate.currency,
                            listingStatus = StorefrontListingStatus.DRAFT,
                            sku = effectiveSku,
                        )
                    storefrontRepository.saveStorefrontListing(listingModel)

                    val payload =
                        StorefrontPayloadBuilder.buildListingPayload(
                            referenceItem = candidate.referenceItem,
                            inventoryItem = candidate.inventoryItem,
                            storefrontListing = listingModel,
                            inventoryItemImageHashes = candidate.photoHashes,
                            categoryCode = candidate.referenceItem.categoryCode,
                            sectionName = candidate.referenceItem.sectionName,
                        )
                    Triple(candidate, listingModel, payload)
                }

            // 3. Attempt Atomic Batch Publish
            onProgress(
                BulkPublishProgress(
                    currentIndex = 0,
                    totalCount = total,
                    currentTitle = "Committing $total listings to storefront...",
                    successCount = 0,
                    failedCount = 0,
                ),
            )

            val batchRes = apiClient.publishListingsBatch(baseUrl, token, preparedListings.map { it.third })
            if (batchRes.isSuccess) {
                val batchData = batchRes.getOrThrow()
                val resultsByInvId = batchData.results.associateBy { it.inventoryItemId }
                val errorsByInvId = batchData.errors.associate { (it.inventoryItemId ?: "") to it.error }

                for ((index, item) in preparedListings.withIndex()) {
                    val (candidate, listingModel, payload) = item
                    val invId = candidate.inventoryItem.id
                    val resItem = resultsByInvId[invId]
                    if (resItem != null) {
                        val savedModel =
                            listingModel.copy(
                                storefrontListingId = resItem.storefrontListingId,
                                showcaseUrl = resItem.showcaseUrl,
                                externalListingId = resItem.channelResult?.externalListingId,
                                externalListingUrl = resItem.channelResult?.externalUrl,
                                listingStatus = StorefrontListingStatus.ACTIVE,
                                lastSyncedAt = "Just now",
                            )
                        storefrontRepository.saveStorefrontListing(savedModel)
                        inventoryRepository.updateInventoryItemsStatus(
                            listOf(invId),
                            org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE,
                        )
                        successCount++
                    } else {
                        val errorMsg = errorsByInvId[invId] ?: "Listing failed"
                        failures[invId] = errorMsg
                        failedCount++
                    }

                    onProgress(
                        BulkPublishProgress(
                            currentIndex = index + 1,
                            totalCount = total,
                            currentTitle = resolveCandidateDisplayTitle(candidate, payload, index + 1),
                            successCount = successCount,
                            failedCount = failedCount,
                        ),
                    )
                }
            } else {
                // Fallback to individual publish if server does not support batch endpoint
                val alternateUrl = settingsRepository.storefrontAlternateUrl.value
                for ((index, item) in preparedListings.withIndex()) {
                    val (candidate, listingModel, payload) = item
                    val title = resolveCandidateDisplayTitle(candidate, payload, index + 1)
                    onProgress(
                        BulkPublishProgress(
                            currentIndex = index + 1,
                            totalCount = total,
                            currentTitle = title,
                            successCount = successCount,
                            failedCount = failedCount,
                        ),
                    )
                    try {
                        val pubRes = apiClient.publishListing(baseUrl, token, payload, alternateUrl)
                        if (pubRes.isSuccess) {
                            val resp = pubRes.getOrThrow()
                            val savedModel =
                                listingModel.copy(
                                    storefrontListingId = resp.storefrontListingId,
                                    showcaseUrl = resp.showcaseUrl,
                                    externalListingId = resp.channelResult?.externalListingId,
                                    externalListingUrl = resp.channelResult?.externalUrl,
                                    listingStatus = StorefrontListingStatus.ACTIVE,
                                    lastSyncedAt = "Just now",
                                )
                            storefrontRepository.saveStorefrontListing(savedModel)
                            inventoryRepository.updateInventoryItemsStatus(
                                listOf(candidate.inventoryItem.id),
                                org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE,
                            )
                            successCount++
                        } else {
                            val errorMsg = pubRes.exceptionOrNull()?.message ?: "Publish failed"
                            failures[candidate.inventoryItem.id] = errorMsg
                            failedCount++
                        }
                    } catch (e: Exception) {
                        failures[candidate.inventoryItem.id] = e.message ?: "Unknown error"
                        failedCount++
                    }
                }
            }

            BulkPublishResult(
                totalProcessed = total,
                successCount = successCount,
                failedCount = failedCount,
                failureReasons = failures,
            )
        }

    private fun resolveCandidateDisplayTitle(
        candidate: BulkPublishItemCandidate,
        payload: ListingPayload,
        itemNumber: Int,
    ): String =
        candidate.referenceItem.title?.takeIf { it.isNotBlank() }
            ?: payload.item.title.takeIf { it.isNotBlank() }
            ?: payload.sku?.takeIf { it.isNotBlank() }
            ?: "Specimen #$itemNumber"
}
