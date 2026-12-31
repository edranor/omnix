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

package org.edranor.omnix.exporter

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.feature.referencedata.domain.DenominationModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Header metadata defining aggregate totals and export provenance for integrity checks and progress estimation.
 */
@Serializable
data class ExportHeaderModel(
    val source: String? = null,
    val category: String? = null,
    val version: String? = null,
    val exportedAt: String? = null,
    val totalItems: Int? = null,
    val activeItems: Int? = null,
    val soldItems: Int? = null,
    val countriesCount: Int? = null,
    val sectionsCount: Int? = null,
    val setsCount: Int? = null,
    val conditionsCount: Int? = null,
    val excludedFields: List<String>? = null,
)

/**
 * Serialized representation of a country reference entity embedded in JSON exports.
 */
@Serializable
data class ExportCountryModel(
    val id: String? = null,
    val name: String,
    val code: String? = null,
    val displayName: String? = null,
    val shortName: String? = null,
)

/**
 * Serialized representation of the complete Omnix export payload.
 *
 * @property source Origin identifier (e.g., "Omnix", "Colnect").
 * @property version Format specification version.
 * @property dbSchemaVersion Target schema version of the producing instance.
 * @property categoryName Canonical name of the exported collectible category.
 * @property header Aggregate metadata and totals for fast progress and validation.
 * @property totalItems Declared total count of items in the export.
 * @property systemSettings Optional map of application settings to restore on import.
 * @property countries Optional list of country reference data definitions.
 * @property items Ordered collection of exported items.
 * @property datasets Optional list of saved dataset queries.
 * @property sections Optional list of catalog section taxonomy definitions.
 * @property sets Optional list of collectible set definitions and member links.
 */
@Serializable
data class OmnixExportData(
    val source: String = "Omnix",
    val version: String = "1.0",
    val dbSchemaVersion: Long,
    val categoryName: String,
    val header: ExportHeaderModel? = null,
    val totalItems: Int? = null,
    val systemSettings: Map<String, String>? = null,
    val countries: List<ExportCountryModel>? = null,
    val countryGroups: List<CountryGroupModel>? = null,
    val items: List<OmnixExportItem> = emptyList(),
    val datasets: List<SavedDatasetExportModel>? = null,
    val sections: List<CatalogSectionModel>? = null,
    val sets: List<ExportCollectibleSetModel>? = null,
    val conditions: List<ExportConditionModel>? = null,
    val defaultCatalogs: Map<String, String>? = null,
    val marketComps: List<org.edranor.omnix.feature.valuation.domain.MarketCompModel>? = null,
    val catalogBaselines: List<org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel>? = null,
    val valuationRules: List<org.edranor.omnix.feature.valuation.domain.ValuationRuleModel>? = null,
    val metalSpotRates: List<org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel>? = null,
)

/**
 * Serialized representation of a condition grade embedded in JSON exports.
 */
@Serializable
data class ExportConditionModel(
    val code: String,
    val name: String? = null,
    val description: String? = null,
    val categoryId: String? = null,
)

/**
 * Serialized representation of a collectible set embedded in JSON exports.
 */
@Serializable
data class ExportCollectibleSetModel(
    val id: String,
    val categoryId: String,
    val countryId: String? = null,
    val sectionId: String? = null,
    val parentSetId: String? = null,
    val name: String,
    val code: String? = null,
    val setType: String = "SERIES",
    val description: String? = null,
    val startYear: Long? = null,
    val endYear: Long? = null,
    val expectedItemsCount: Long? = null,
    val isAutoDiscovered: Boolean = false,
    val memberItemIds: List<ExportCollectibleSetMemberModel> = emptyList(),
)

/**
 * Serialized membership link between a set and a catalog reference item.
 */
@Serializable
data class ExportCollectibleSetMemberModel(
    val referenceItemId: String,
    val sequenceOrder: Long = 0L,
)

/**
 * Serialized representation of a saved dataset filter embedded in JSON exports.
 */
@Serializable
data class SavedDatasetExportModel(
    val id: String,
    val categoryId: String,
    val name: String,
    val queryString: String,
    val sortQuery: String? = null,
    val target: String = "CATALOG",
    val createdAt: String? = null,
)

/**
 * Standalone archive containing only saved dataset query filters.
 */
@Serializable
data class SavedDatasetsExportBundle(
    val source: String = "OmnixDatasets",
    val version: String = "1.0",
    val datasets: List<SavedDatasetExportModel>,
)

/**
 * Serialized representation of a collectible image embedded in JSON exports.
 *
 * @property id Unique identifier of the image.
 * @property isPrimary Whether this is the item's primary thumbnail image.
 * @property createdAt Timestamp when the image record was created.
 * @property base64Data Base-64 encoded byte content of the image.
 */
@Serializable
data class ExportImageModel(
    val id: String,
    val isPrimary: Boolean,
    val createdAt: String?,
    val base64Data: String,
)

/**
 * Serialized representation of physical inventory specimen metadata.
 */
@Serializable
data class ExportInventoryItemModel(
    val status: String = "OWNED",
    val conditionGrade: String? = null,
    val location: String? = null,
    val quantity: Long = 1,
    val acquisitionDate: String? = null,
    val acquiredFrom: String? = null,
    val soldDate: String? = null,
    val soldTo: String? = null,
    val dispositionNotes: String? = null,
    val customAttributes: Map<String, String>? = null,
)

/**
 * Serialized financial tracking metadata associated with an inventory specimen.
 */
@Serializable
data class ExportFinancialModel(
    val purchasePrice: Double? = null,
    val askingPrice: Double? = null,
    val soldPrice: Double? = null,
    val currency: String = "USD",
)

/**
 * Serialized storefront listing metadata associated with an inventory specimen.
 */
@Serializable
data class ExportStorefrontModel(
    val sku: String? = null,
    val storefrontListingId: String? = null,
    val targetChannel: String = "DIRECT",
    val externalListingId: String? = null,
    val listingStatus: String = "DRAFT",
    val askingPrice: Double? = null,
    val currency: String = "GBP",
)

/**
 * Enriched catalog item bundle packaged for JSON export.
 *
 * @property item The base collectible reference item model.
 * @property exportCategory Category metadata and schema definition.
 * @property country Linked country reference data.
 * @property denomination Linked denomination reference data.
 * @property source Linked origin data source.
 * @property images Optional list of embedded Base-64 image records.
 * @property inventoryItem Optional physical inventory specimen metadata.
 * @property financial Optional financial details for the inventory specimen.
 * @property storefront Optional storefront listing metadata for the inventory specimen.
 */
@Serializable
data class OmnixExportItem(
    val item: ReferenceItemModel,
    val exportCategory: ExportCategoryModel? = null,
    val country: CountryModel? = null,
    val denomination: DenominationModel? = null,
    val source: DataSourceModel? = null,
    val images: List<ExportImageModel>? = null,
    val inventoryItem: ExportInventoryItemModel? = null,
    val financial: ExportFinancialModel? = null,
    val storefront: ExportStorefrontModel? = null,
)

/**
 * Handles exporting a list of [ReferenceItemModel]s to a Omnix-formatted JSON string.
 */
class JsonExporter(
    private val categoriesRepository: CategoriesRepository,
    private val countriesRepository: CountriesRepository,
    private val dataSourcesRepository: DataSourcesRepository,
    private val publishersRepository: PublishersRepository,
    private val databaseSettingsRepository: DatabaseSettingsRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    imageRepository: ImageRepository? = null,
    savedDatasetsRepository: org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository? = null,
    collectibleSetRepository: CollectibleSetRepository? = null,
    catalogSectionRepository: CatalogSectionRepository? = null,
    private val valuationRepository: org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository? = null,
    private val countryGroupRepository: CountryGroupRepository? = null,
) {
    private val imageRepository: ImageRepository? = imageRepository
    private val savedDatasetsRepository: org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository? = savedDatasetsRepository
    private val collectibleSetRepository: CollectibleSetRepository? = collectibleSetRepository
    private val catalogSectionRepository: CatalogSectionRepository? = catalogSectionRepository

    /**
     * Exports reference items to a JSON string formatted for Omnix import.
     *
     * @param items List of reference items to serialize.
     * @param categoryId Unique identifier of the category being exported.
     * @param includeImages If `true`, encodes and embeds all linked images as Base-64.
     * @param datasetIds Optional set of dataset IDs to selectively export, or null for all.
     * @param includeSets If `true`, serializes sets containing any of the exported items.
     * @param includeSections If `true`, serializes section taxonomy definitions referenced by exported items or sets.
     * @param redactionOptions Controls exclusion of potentially copyright-sensitive third-party fields.
     * @param onProgress Optional callback to report export preparation progress.
     * @return Formatted JSON string representing the export payload.
     */
    @OptIn(ExperimentalEncodingApi::class)
    suspend fun exportJson(
        items: List<ReferenceItemModel>,
        categoryId: String,
        includeImages: Boolean = true,
        datasetIds: Set<String>? = null,
        includeSets: Boolean = true,
        includeSections: Boolean = true,
        redactionOptions: ExportRedactionOptions = ExportRedactionOptions.INCLUDE_ALL,
        onProgress: ((current: Int, total: Int, message: String) -> Unit)? = null,
    ): String {
        val categoryName = categoriesRepository.getAllCategories().first().find { it.id == categoryId }?.name ?: "Unknown"

        val sanitizedBatch = ExportItemSanitizer.sanitizeBatch(items, redactionOptions, includeImages)
        val exportItems =
            buildExportItemsInternal(
                originalItems = items,
                sanitizedItems = sanitizedBatch.items,
                includeImages = includeImages,
                redactionOptions = redactionOptions,
                onProgress = onProgress,
            )

        val settingsMap = databaseSettingsRepository.getAllSettings()
        val exportDatasets = buildExportDatasets(categoryId, datasetIds)
        val exportedItemIds = items.map { it.id }.toSet()
        val exportSets = buildExportSets(categoryId, exportedItemIds, includeSets, redactionOptions, sanitizedBatch.itemIdRemap)
        val exportSections = buildExportSections(categoryId, items, exportSets, includeSections)
        val exportCountryGroups = buildExportCountryGroups(exportSections)
        val exportCountries = buildExportCountries(items, exportSets, exportSections, exportCountryGroups)
        val valuations = buildExportValuations(categoryId, exportedItemIds, redactionOptions, sanitizedBatch.itemIdRemap)

        val exportData =
            OmnixExportData(
                dbSchemaVersion = org.edranor.omnix.database.OmnixDatabase.Schema.version,
                categoryName = categoryName,
                header =
                    ExportHeaderModel(
                        source = "Omnix",
                        category = categoryName,
                        version = "1.0",
                        totalItems = exportItems.size,
                        countriesCount = exportCountries?.size ?: 0,
                        sectionsCount = exportSections?.size ?: 0,
                        setsCount = exportSets?.size ?: 0,
                        excludedFields = redactionOptions.excludedFieldLabels(includeImages).takeIf { it.isNotEmpty() },
                    ),
                totalItems = exportItems.size,
                systemSettings = if (settingsMap.isNotEmpty()) settingsMap else null,
                countries = exportCountries,
                countryGroups = exportCountryGroups,
                items = exportItems,
                datasets = exportDatasets,
                sections = exportSections,
                sets = exportSets,
                marketComps = valuations.marketComps,
                catalogBaselines = valuations.catalogBaselines,
                valuationRules = valuations.valuationRules,
                metalSpotRates = valuations.metalSpotRates,
            )

        val json =
            Json {
                prettyPrint = true
                encodeDefaults = true
            }

        onProgress?.invoke(items.size, items.size, "Encoding JSON payload...")
        return json.encodeToString(exportData)
    }

    private data class ExportValuationsBundle(
        val marketComps: List<org.edranor.omnix.feature.valuation.domain.MarketCompModel>?,
        val catalogBaselines: List<org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel>?,
        val valuationRules: List<org.edranor.omnix.feature.valuation.domain.ValuationRuleModel>?,
        val metalSpotRates: List<org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel>?,
    )

    private suspend fun buildExportDatasets(
        categoryId: String,
        datasetIds: Set<String>?,
    ): List<SavedDatasetExportModel>? {
        val allCategoryDatasets = savedDatasetsRepository?.getDatasetsByCategory(categoryId) ?: emptyList()
        val filteredDatasets =
            if (datasetIds != null) {
                allCategoryDatasets.filter { it.id in datasetIds }
            } else {
                allCategoryDatasets
            }
        return filteredDatasets.map { ds ->
            SavedDatasetExportModel(
                id = ds.id,
                categoryId = ds.categoryId,
                name = ds.name,
                queryString = ds.queryString,
                sortQuery = ds.sortQuery,
                target = ds.target,
                createdAt = ds.createdAt,
            )
        }.takeIf { it.isNotEmpty() }
    }

    private suspend fun buildExportSets(
        categoryId: String,
        exportedItemIds: Set<String>,
        includeSets: Boolean,
        redactionOptions: ExportRedactionOptions,
        itemIdRemap: Map<String, String>,
    ): List<ExportCollectibleSetModel>? {
        if (!includeSets || collectibleSetRepository == null) return null
        val categorySets = collectibleSetRepository.getSetsByCategory(categoryId).firstOrNull() ?: emptyList()
        val relevantSets = mutableListOf<ExportCollectibleSetModel>()
        for (set in categorySets) {
            val setItems = collectibleSetRepository.getSetItems(set.id).firstOrNull() ?: emptyList()
            val matchingMembers = setItems.filter { it.referenceItemId in exportedItemIds }
            if (matchingMembers.isNotEmpty()) {
                relevantSets.add(
                    ExportCollectibleSetModel(
                        id = set.id,
                        categoryId = set.categoryId,
                        countryId = set.countryId,
                        sectionId = set.sectionId,
                        parentSetId = set.parentSetId,
                        name = set.name,
                        code = set.code,
                        setType = set.setType,
                        description = if (redactionOptions.includeDescriptions) set.description else null,
                        startYear = set.startYear,
                        endYear = set.endYear,
                        expectedItemsCount = set.expectedItemsCount,
                        isAutoDiscovered = set.isAutoDiscovered,
                        memberItemIds =
                            matchingMembers.map {
                                ExportCollectibleSetMemberModel(
                                    referenceItemId = itemIdRemap[it.referenceItemId] ?: it.referenceItemId,
                                    sequenceOrder = it.sequenceOrder,
                                )
                            },
                    ),
                )
            }
        }
        return relevantSets.takeIf { it.isNotEmpty() }
    }

    private suspend fun buildExportSections(
        categoryId: String,
        items: List<ReferenceItemModel>,
        exportSets: List<ExportCollectibleSetModel>?,
        includeSections: Boolean,
    ): List<CatalogSectionModel>? {
        if (!includeSections || catalogSectionRepository == null) return null
        val allCategorySections = catalogSectionRepository.getSectionsByCategory(categoryId).firstOrNull() ?: emptyList()
        val sectionsById = allCategorySections.associateBy { it.id }
        val referencedSectionIds =
            (items.mapNotNull { it.sectionId } + (exportSets?.mapNotNull { it.sectionId } ?: emptyList())).toMutableSet()
        // Include parent sections for any referenced sub-sections so imports preserve hierarchy and FK integrity
        val queue = ArrayDeque(referencedSectionIds)
        while (queue.isNotEmpty()) {
            val currentId = queue.removeFirst()
            val parentId = sectionsById[currentId]?.parentSectionId?.takeIf { it.isNotBlank() }
            if (parentId != null && parentId in sectionsById && referencedSectionIds.add(parentId)) {
                queue.addLast(parentId)
            }
        }
        return allCategorySections
            .filter { it.id in referencedSectionIds }
            .sortedBy { if (it.parentSectionId.isNullOrBlank()) 0 else 1 }
            .takeIf { it.isNotEmpty() }
    }

    private suspend fun buildExportCountryGroups(exportSections: List<CatalogSectionModel>?): List<CountryGroupModel>? {
        if (countryGroupRepository == null || exportSections.isNullOrEmpty()) return null
        val referencedGroupIds = exportSections.mapNotNull { it.effectiveCountryGroupId }.toSet()
        if (referencedGroupIds.isEmpty()) return null
        val allGroups = countryGroupRepository.getAllGroups().firstOrNull() ?: emptyList()
        return allGroups.filter { it.id in referencedGroupIds }.takeIf { it.isNotEmpty() }
    }

    private suspend fun buildExportCountries(
        items: List<ReferenceItemModel>,
        exportSets: List<ExportCollectibleSetModel>?,
        exportSections: List<CatalogSectionModel>?,
        exportCountryGroups: List<CountryGroupModel>? = null,
    ): List<ExportCountryModel>? {
        val referencedCountryIds =
            (
                items.mapNotNull { it.countryId?.value } +
                    (exportSets?.mapNotNull { it.countryId } ?: emptyList()) +
                    (exportSections?.mapNotNull { it.countryId } ?: emptyList()) +
                    (exportCountryGroups?.flatMap { it.memberCountryIds } ?: emptyList())
            ).toSet()
        val allCountries = countriesRepository.getAllCountries().firstOrNull() ?: emptyList()
        return allCountries.filter { it.id in referencedCountryIds }.map {
            ExportCountryModel(
                id = it.id,
                name = it.name,
                code = it.code,
                displayName = it.displayName,
                shortName = it.shortName,
            )
        }.takeIf { it.isNotEmpty() }
    }

    private suspend fun buildExportValuations(
        categoryId: String,
        exportedRefIds: Set<String>,
        redactionOptions: ExportRedactionOptions,
        itemIdRemap: Map<String, String>,
    ): ExportValuationsBundle {
        val exportComps =
            valuationRepository?.getAllMarketComps()?.firstOrNull()
                ?.filter { it.referenceItemId in exportedRefIds }
                ?.map { comp ->
                    val remappedId = itemIdRemap[comp.referenceItemId] ?: comp.referenceItemId
                    if (remappedId != comp.referenceItemId) comp.copy(referenceItemId = remappedId) else comp
                }
                ?.takeIf { it.isNotEmpty() }
        val exportBaselines =
            if (redactionOptions.includeCatalogValuations) {
                valuationRepository?.getAllCatalogBaselines()?.firstOrNull()
                    ?.filter { it.referenceItemId in exportedRefIds }
                    ?.map { baseline ->
                        val remappedId = itemIdRemap[baseline.referenceItemId] ?: baseline.referenceItemId
                        if (remappedId != baseline.referenceItemId) baseline.copy(referenceItemId = remappedId) else baseline
                    }
                    ?.takeIf { it.isNotEmpty() }
            } else {
                null
            }
        val exportRules =
            valuationRepository?.getAllValuationRules()?.firstOrNull()
                ?.filter { it.categoryId == null || it.categoryId == categoryId }
                ?.takeIf { it.isNotEmpty() }
        val exportSpotRates =
            valuationRepository?.getAllMetalSpotRates()?.firstOrNull()
                ?.takeIf { it.isNotEmpty() }
        return ExportValuationsBundle(exportComps, exportBaselines, exportRules, exportSpotRates)
    }

    /**
     * Builds a list of [OmnixExportItem]s enriched with reference data and images.
     *
     * @param items List of reference items to enrich.
     * @param includeImages Whether to embed image records as Base-64.
     * @param redactionOptions Controls exclusion of potentially copyright-sensitive third-party fields.
     * @param onProgress Optional callback to report export item preparation progress.
     * @return List of [OmnixExportItem].
     */
    suspend fun buildExportItems(
        items: List<ReferenceItemModel>,
        includeImages: Boolean = true,
        redactionOptions: ExportRedactionOptions = ExportRedactionOptions.INCLUDE_ALL,
        onProgress: ((current: Int, total: Int, message: String) -> Unit)? = null,
    ): List<OmnixExportItem> {
        val sanitizedBatch = ExportItemSanitizer.sanitizeBatch(items, redactionOptions, includeImages)
        return buildExportItemsInternal(
            originalItems = items,
            sanitizedItems = sanitizedBatch.items,
            includeImages = includeImages,
            redactionOptions = redactionOptions,
            onProgress = onProgress,
        )
    }

    private suspend fun buildExportItemsInternal(
        originalItems: List<ReferenceItemModel>,
        sanitizedItems: List<ReferenceItemModel>,
        includeImages: Boolean,
        redactionOptions: ExportRedactionOptions,
        onProgress: ((current: Int, total: Int, message: String) -> Unit)?,
    ): List<OmnixExportItem> {
        val total = sanitizedItems.size
        onProgress?.invoke(0, total, "Loading reference definitions...")
        val categories = categoriesRepository.getAllCategories().first()
        val categoryMap = categories.associateBy { it.id }

        val countries = countriesRepository.getAllCountries().first()
        val countryMap = countries.associateBy { it.id }

        val denominations = countriesRepository.getAllDenominations().first()
        val denominationMap = denominations.associateBy { it.id }

        val dataSources = dataSourcesRepository.getAllDataSources().first()
        val dataSourceMap = dataSources.associateBy { it.id }

        val publishers = publishersRepository.getAllPublishers().first()
        val publisherMap = publishers.associateBy { it.id }

        return sanitizedItems.mapIndexed { index, item ->
            val originalItem = originalItems[index]
            onProgress?.invoke(
                index + 1,
                total,
                if (includeImages) "Exporting item ${index + 1} of $total (including images)..." else "Exporting item ${index + 1} of $total...",
            )
            val category = item.categoryId?.value?.let { categoryMap[it] }
            val exportCategory =
                category?.let {
                    if (redactionOptions.includeCatalogRefs) {
                        ExportCategoryModel(it, it.defaultCatalogId?.let { id -> publisherMap[id] })
                    } else {
                        ExportCategoryModel(it.copy(defaultCatalogId = null), null)
                    }
                }
            val country = item.countryId?.value?.let { countryMap[it] }
            val denomination = item.denominationId?.value?.let { denominationMap[it] }
            val source =
                if (redactionOptions.includeSourceRefs) {
                    item.dataSourceId?.value?.let { dataSourceMap[it] }
                } else {
                    null
                }

            val exportImages = getExportImages(originalItem, includeImages)

            OmnixExportItem(
                item = item,
                exportCategory = exportCategory,
                country = country,
                denomination = denomination,
                source = source,
                images = exportImages,
            )
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun getExportImages(
        item: ReferenceItemModel,
        includeImages: Boolean,
    ): List<ExportImageModel>? {
        if (!includeImages) return null
        val dbImages = imageRepository?.getAllReferenceItemImages()?.filter { it.referenceItemId == item.id } ?: emptyList()
        return dbImages.mapNotNull { dbImg ->
            val bytes = dbImg.imageData
            if (bytes != null && bytes.isNotEmpty()) {
                ExportImageModel(
                    id = dbImg.id,
                    isPrimary = dbImg.isPrimary == 1L,
                    createdAt = dbImg.createdAt,
                    base64Data = Base64.encode(bytes),
                )
            } else {
                null
            }
        }.takeIf { it.isNotEmpty() }
    }
}
