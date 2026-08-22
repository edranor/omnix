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
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.feature.referencedata.domain.DenominationModel
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@Serializable
data class OmnixExportData(
    val source: String = "Omnix",
    val version: String = "1.0",
    val dbSchemaVersion: Long,
    val categoryName: String,
    val systemSettings: Map<String, String>? = null,
    val items: List<OmnixExportItem>,
)

@Serializable
data class ExportImageModel(
    val id: String,
    val isPrimary: Boolean,
    val createdAt: String?,
    val base64Data: String,
)

@Serializable
data class OmnixExportItem(
    val item: ReferenceItemModel,
    val exportCategory: ExportCategoryModel?,
    val country: CountryModel?,
    val denomination: DenominationModel?,
    val source: DataSourceModel?,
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
    private val databaseSettingsRepository: org.edranor.omnix.data.repository.DatabaseSettingsRepository,
    private val referenceItemsRepository: org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository,
) {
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
                val category = categoryMap[item.categoryId]
                val exportCategory =
                    category?.let {
                        ExportCategoryModel(it, it.defaultCatalogId?.let { id -> publisherMap[id] })
                    }
                val country = countryMap[item.countryId]
                val denomination = denominationMap[item.denominationId]
                val source = dataSourceMap[item.sourceId]

                val exportImages =
                    if (includeImages) {
                        val dbImages = referenceItemsRepository.getAllReferenceItemImages().filter { it.reference_item_id == item.id }
                        dbImages.mapNotNull { dbImg ->
                            val bytes = dbImg.image_data
                            if (bytes != null && bytes.isNotEmpty()) {
                                ExportImageModel(
                                    id = dbImg.id,
                                    isPrimary = dbImg.is_primary == 1L,
                                    createdAt = dbImg.created_at,
                                    base64Data = Base64.encode(bytes),
                                )
                            } else {
                                null
                            }
                        }.takeIf { it.isNotEmpty() }
                    } else {
                        null
                    }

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
}
