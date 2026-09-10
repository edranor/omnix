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

package org.edranor.omnix.importer

import kotlinx.serialization.json.Json
import org.edranor.omnix.exporter.OmnixExportData
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Handles importing Omnix-formatted JSON files.
 * Validates the data, resolves or inserts dynamic reference data (Countries,
 * Sources, Denominations), and imports the items.
 */
class OmnixJsonImporter(
    private val categoriesRepository: CategoriesRepository,
    private val countriesRepository: CountriesRepository,
    private val publishersRepository: PublishersRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val dataSourcesRepository: DataSourcesRepository,
) {
    private val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalEncodingApi::class)
    @Suppress("LongMethod")
    suspend fun importJson(jsonContent: String): ImportResult {
        val exportData =
            try {
                jsonParser.decodeFromString<OmnixExportData>(jsonContent)
            } catch (e: Exception) {
                println("IMPORT ERROR: ${e.message}")
                e.printStackTrace()
                return ImportResult(0, listOf("Invalid Omnix JSON format: ${e.message}"))
            }

        if (exportData.source != "Omnix") {
            return ImportResult(0, listOf("Invalid Omnix JSON format: missing or incorrect Source"))
        }

        val categoryId = exportData.categoryName.lowercase().replace(" ", "_")
        referenceItemsRepository.ensureDataSourceExists("src_omnix", "Omnix Native", "omnix")
        val actualFallbackCategoryId = categoriesRepository.ensureCategoryExists(categoryId, exportData.categoryName)

        var importedCount = 0
        val errors = mutableListOf<String>()
        val schemaCache = mutableMapOf<String, List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>()

        referenceItemsRepository.transaction {
            for (exportItem in exportData.items) {
                try {
                    var categoryIdToUse = actualFallbackCategoryId
                    exportItem.exportCategory?.let { exportCategory ->
                        val categoryModel = exportCategory.category
                        exportCategory.defaultCatalog?.let { pub ->
                            publishersRepository.upsertPublisher(pub)
                        }
                        categoriesRepository.upsertCategory(categoryModel)
                        categoryIdToUse = categoryModel.id
                    }

                    var countryIdToUse: String? = null
                    exportItem.country?.let { countryModel ->
                        countryIdToUse =
                            countriesRepository.getOrCreateCountry(
                                countryModel.name,
                                countryModel.code,
                                countryModel.shortName,
                                countryModel.id,
                            )
                    }

                    exportItem.denomination?.let { denominationModel ->
                        countriesRepository.upsertDenomination(denominationModel)
                    }

                    var sourceIdToUse = "src_omnix"
                    exportItem.source?.let { dataSourceModel ->
                        dataSourcesRepository.addDataSource(
                            id = dataSourceModel.id,
                            name = dataSourceModel.name,
                            code = dataSourceModel.code,
                        )
                        sourceIdToUse = dataSourceModel.id
                    }

                    val schema =
                        schemaCache.getOrPut(categoryIdToUse) {
                            val cat = categoriesRepository.getCategoryById(categoryIdToUse)
                            val schemaStr = cat?.schemaDefinition
                            if (!schemaStr.isNullOrBlank() && schemaStr != "[]") {
                                try {
                                    jsonParser.decodeFromString<List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>(
                                        schemaStr,
                                    )
                                } catch (e: Exception) {
                                    emptyList()
                                }
                            } else {
                                emptyList()
                            }
                        }

                    val detailsJsonObject =
                        kotlinx.serialization.json.JsonObject(
                            exportItem.item.details.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) },
                        )
                    val finalDetailsJson =
                        org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                            detailsJsonObject,
                            schema,
                        )

                    val existingId = referenceItemsRepository.getReferenceItemIdBySource("src_omnix", exportItem.item.sourceRef ?: "")

                    val itemToInsert =
                        exportItem.item.copy(
                            id = existingId ?: exportItem.item.id,
                            categoryId = categoryIdToUse?.let { org.edranor.omnix.feature.catalog.domain.CategoryId(it) },
                            countryId = countryIdToUse?.let { org.edranor.omnix.feature.catalog.domain.CountryId(it) },
                            sourceId = sourceIdToUse?.let { org.edranor.omnix.feature.catalog.domain.SourceId(it) },
                            details =
                                finalDetailsJson.mapValues {
                                    val v = it.value
                                    if (v is kotlinx.serialization.json.JsonPrimitive) {
                                        v.content
                                    } else {
                                        v.toString().replace("\"", "")
                                    }
                                },
                        )

                    referenceItemsRepository.insertReferenceItem(itemToInsert)

                    for (catalog in exportItem.item.allCatalogs) {
                        val catId = publishersRepository.getOrCreatePublisher(catalog.code, catalog.name)
                        referenceItemsRepository.insertPublisherCode(itemToInsert.id, catId, catalog.value)
                    }

                    exportItem.images?.forEach { img ->
                        val bytes = Base64.decode(img.base64Data)
                        referenceItemsRepository.insertImage(
                            itemId = itemToInsert.id,
                            imageData = bytes,
                            // optional: keep the same ID or generate new
                            imageId = img.id,
                            isPrimary = img.isPrimary,
                        )
                    }

                    importedCount++
                } catch (e: Exception) {
                    println("Failed to insert item '${exportItem.item.title}': ${e.message}")
                    errors.add("Failed to insert item '${exportItem.item.title}': ${e.message}")
                }
            }
        }

        return ImportResult(importedCount, errors, exportData.systemSettings)
    }
}
