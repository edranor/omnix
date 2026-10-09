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
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.feature.referencedata.domain.DenominationModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Root data transfer object representing an exported Omnix JSON catalog archive.
 *
 * @property source Application identifier signature ("Omnix").
 * @property version Data interchange format version.
 * @property dbSchemaVersion Database migration level when exported.
 * @property categoryName Categorization label of exported items.
 * @property systemSettings Optional snapshot of system configuration key-values.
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
    val systemSettings: Map<String, String>? = null,
    val items: List<OmnixExportItem> = emptyList(),
    val datasets: List<SavedDatasetExportModel>? = null,
    val sections: List<CatalogSectionModel>? = null,
    val sets: List<ExportCollectibleSetModel>? = null,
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
 * Enriched catalog item bundle packaged for JSON export.
 *
 * @property item The base collectible reference item model.
 * @property exportCategory Category metadata and schema definition.
 * @property country Linked country reference data.
 * @property denomination Linked denomination reference data.
 * @property source Linked origin data source.
 * @property images Optional list of embedded Base-64 image records.
 */
@Serializable
data class OmnixExportItem(
    val item: ReferenceItemModel,
    val exportCategory: ExportCategoryModel? = null,
    val country: CountryModel? = null,
    val denomination: DenominationModel? = null,
    val source: DataSourceModel? = null,
    val images: List<ExportImageModel>? = null,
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
        onProgress: ((current: Int, total: Int, message: String) -> Unit)? = null,
    ): String {
        val categoryName = categoriesRepository.getAllCategories().first().find { it.id == categoryId }?.name ?: "Unknown"

        val exportItems = buildExportItems(items, includeImages, onProgress)

        val settingsMap = databaseSettingsRepository.getAllSettings()

        val allCategoryDatasets = savedDatasetsRepository?.getDatasetsByCategory(categoryId) ?: emptyList()
        val filteredDatasets =
            if (datasetIds != null) {
                allCategoryDatasets.filter { it.id in datasetIds }
            } else {
                allCategoryDatasets
            }

        val exportDatasets =
            filteredDatasets.map { ds ->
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

        val exportedItemIds = items.map { it.id }.toSet()

        val exportSets =
            if (includeSets && collectibleSetRepository != null) {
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
                                description = set.description,
                                startYear = set.startYear,
                                endYear = set.endYear,
                                expectedItemsCount = set.expectedItemsCount,
                                isAutoDiscovered = set.isAutoDiscovered,
                                memberItemIds =
                                    matchingMembers.map {
                                        ExportCollectibleSetMemberModel(
                                            referenceItemId = it.referenceItemId,
                                            sequenceOrder = it.sequenceOrder,
                                        )
                                    },
                            ),
                        )
                    }
                }
                relevantSets.takeIf { it.isNotEmpty() }
            } else {
                null
            }

        val exportSections =
            if (includeSections && catalogSectionRepository != null) {
                val referencedSectionIds =
                    (items.mapNotNull { it.sectionId } + (exportSets?.mapNotNull { it.sectionId } ?: emptyList())).toSet()
                val allCategorySections = catalogSectionRepository.getSectionsByCategory(categoryId).firstOrNull() ?: emptyList()
                allCategorySections.filter { it.id in referencedSectionIds }.takeIf { it.isNotEmpty() }
            } else {
                null
            }

        val exportData =
            OmnixExportData(
                dbSchemaVersion = org.edranor.omnix.database.OmnixDatabase.Schema.version,
                categoryName = categoryName,
                systemSettings = if (settingsMap.isNotEmpty()) settingsMap else null,
                items = exportItems,
                datasets = exportDatasets,
                sections = exportSections,
                sets = exportSets,
            )

        val json =
            Json {
                prettyPrint = true
                encodeDefaults = true
            }

        onProgress?.invoke(items.size, items.size, "Encoding JSON payload...")
        return json.encodeToString(exportData)
    }

    /**
     * Builds a list of [OmnixExportItem]s enriched with reference data and images.
     *
     * @param items List of reference items to enrich.
     * @param includeImages Whether to embed image records as Base-64.
     * @param onProgress Optional callback to report export item preparation progress.
     * @return List of [OmnixExportItem].
     */
    suspend fun buildExportItems(
        items: List<ReferenceItemModel>,
        includeImages: Boolean = true,
        onProgress: ((current: Int, total: Int, message: String) -> Unit)? = null,
    ): List<OmnixExportItem> {
        val total = items.size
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

        return items.mapIndexed { index, item ->
            onProgress?.invoke(
                index + 1,
                total,
                if (includeImages) "Exporting item ${index + 1} of $total (including images)..." else "Exporting item ${index + 1} of $total...",
            )
            val category = item.categoryId?.value?.let { categoryMap[it] }
            val exportCategory =
                category?.let {
                    ExportCategoryModel(it, it.defaultCatalogId?.let { id -> publisherMap[id] })
                }
            val country = item.countryId?.value?.let { countryMap[it] }
            val denomination = item.denominationId?.value?.let { denominationMap[it] }
            val source = item.dataSourceId?.value?.let { dataSourceMap[it] }

            val exportImages = getExportImages(item, includeImages)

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
