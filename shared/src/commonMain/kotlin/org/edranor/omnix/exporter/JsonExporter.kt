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
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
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
 */
@Serializable
data class OmnixExportData(
    val source: String = "Omnix",
    val version: String = "1.0",
    val dbSchemaVersion: Long,
    val categoryName: String,
    val systemSettings: Map<String, String>? = null,
    val items: List<OmnixExportItem>,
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
) {
    private val imageRepository: ImageRepository? =
        imageRepository ?: (referenceItemsRepository as? ImageRepository)

    /**
     * Exports reference items to a JSON string formatted for Omnix import.
     *
     * @param items List of reference items to serialize.
     * @param categoryId Unique identifier of the category being exported.
     * @param includeImages If `true`, encodes and embeds all linked images as Base-64.
     * @return Formatted JSON string representing the export payload.
     */
    @OptIn(ExperimentalEncodingApi::class)
    suspend fun exportJson(
        items: List<ReferenceItemModel>,
        categoryId: String,
        includeImages: Boolean = true,
    ): String {
        val categoryName = categoriesRepository.getAllCategories().first().find { it.id == categoryId }?.name ?: "Unknown"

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

        val exportItems =
            items.map { item ->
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

        val settingsMap = databaseSettingsRepository.getAllSettings()

        val exportData =
            OmnixExportData(
                dbSchemaVersion = org.edranor.omnix.database.OmnixDatabase.Schema.version,
                categoryName = categoryName,
                systemSettings = if (settingsMap.isNotEmpty()) settingsMap else null,
                items = exportItems,
            )

        val json =
            Json {
                prettyPrint = true
                encodeDefaults = true
            }

        return json.encodeToString(exportData)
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
