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

package org.edranor.timbrix.importer

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.edranor.timbrix.feature.catalog.data.PublishersRepository
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository
import org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository
import org.edranor.timbrix.feature.referencedata.domain.CategoryModel
import org.edranor.timbrix.feature.referencedata.domain.CountryModel
import org.edranor.timbrix.feature.referencedata.domain.DataSourceModel
import org.edranor.timbrix.feature.referencedata.domain.DenominationModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Handles importing Timbrix-formatted CSV files.
 * Validates the metadata headers, resolves or inserts dynamic reference data (Countries,
 * Sources, Denominations), and imports the items.
 * Supports both standard and dynamic JSON properties exported by [org.edranor.timbrix.exporter.CsvExporter].
 */
class TimbrixCsvImporter(
    private val categoriesRepository: CategoriesRepository,
    private val countriesRepository: CountriesRepository,
    private val publishersRepository: PublishersRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val dataSourcesRepository: DataSourcesRepository,
) {
    private val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalUuidApi::class)
    suspend fun importCsv(csvContent: String): ImportResult {
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 3) return ImportResult(0, listOf("Invalid Timbrix CSV format: insufficient lines"))

        if (!lines[0].startsWith("Source:Timbrix")) {
            return ImportResult(0, listOf("Invalid Timbrix CSV format: missing Source header"))
        }

        var categoryName = "Unknown"
        var version = "1.0"
        var headerIndex = 1
        var settingsMap: Map<String, String>? = null

        while (headerIndex < lines.size) {
            val line = lines[headerIndex].trim()
            if (line.startsWith("Category:")) {
                categoryName = line.substringAfter("Category:").trim()
            } else if (line.startsWith("Version:")) {
                version = line.substringAfter("Version:").trim()
            } else if (line.startsWith("SystemSettings:")) {
                try {
                    val settingsJson = line.substringAfter("SystemSettings:").trim()
                    settingsMap = Json.decodeFromString<Map<String, String>>(settingsJson)
                } catch (e: Exception) {
                    println("Warning: Could not parse SystemSettings in CSV header: ${e.message}")
                }
            } else if (line.startsWith("Id,") || line.startsWith("\"Id\"")) {
                break
            }
            headerIndex++
        }

        if (headerIndex >= lines.size) {
            return ImportResult(0, listOf("Invalid Timbrix CSV format: missing CSV headers"))
        }

        val categoryCode = categoryName.lowercase().replace(" ", "_")
        val actualCategoryId = categoriesRepository.ensureCategoryExists(categoryCode, categoryName)

        referenceItemsRepository.ensureDataSourceExists("src_timbrix", "Timbrix Native", "timbrix", "timbrix")

        val headerLine = lines[headerIndex]
        val headers = parseCsvLine(headerLine)

        var importedCount = 0
        val errors = mutableListOf<String>()
        val schemaCache = mutableMapOf<String, List<org.edranor.timbrix.feature.catalog.domain.FieldDefinition>>()

        referenceItemsRepository.transaction {
            for (i in (headerIndex + 1) until lines.size) {
                val row = parseCsvLine(lines[i])
                if (row.size != headers.size) {
                    errors.add("Line $i: Column count mismatch")
                    continue
                }

                val rowData = headers.zip(row).toMap()

                val sourceRef = rowData["Id"] ?: Uuid.random().toString()
                val title = rowData["Title"] ?: "Unknown"
                val countryName = rowData["Country"] ?: ""
                val timbrixCountryJson = rowData["timbrix_country"]?.takeIf { it.isNotBlank() }
                val timbrixCategoryJson = rowData["timbrix_category"]?.takeIf { it.isNotBlank() }
                val timbrixDenominationJson = rowData["timbrix_denomination"]?.takeIf { it.isNotBlank() }
                val timbrixSourceJson = rowData["timbrix_source"]?.takeIf { it.isNotBlank() }

                var countryCode: String? = null
                var countryShortName: String? = null
                var parsedCountryId: String? = null

                if (timbrixCountryJson != null) {
                    try {
                        val countryModel = Json.decodeFromString<CountryModel>(timbrixCountryJson)
                        countryCode = countryModel.code
                        countryShortName = countryModel.shortName
                        parsedCountryId = countryModel.id
                    } catch (e: Exception) {
                        println("Failed to parse timbrix_country: $e")
                    }
                }

                var categoryIdToUse = actualCategoryId
                if (timbrixCategoryJson != null) {
                    try {
                        val exportCategory =
                            try {
                                Json.decodeFromString<org.edranor.timbrix.exporter.ExportCategoryModel>(timbrixCategoryJson)
                            } catch (e: Exception) {
                                null
                            }

                        val categoryModel = exportCategory?.category ?: Json.decodeFromString<CategoryModel>(timbrixCategoryJson)

                        exportCategory?.defaultCatalog?.let { pub ->
                            publishersRepository.upsertPublisher(pub)
                        }
                        categoriesRepository.upsertCategory(categoryModel)
                        categoryIdToUse = categoryModel.id
                    } catch (e: Exception) {
                        println("Failed to parse timbrix_category: $e")
                    }
                }

                var denominationModel: DenominationModel? = null
                if (timbrixDenominationJson != null) {
                    try {
                        denominationModel = Json.decodeFromString<DenominationModel>(timbrixDenominationJson)
                        countriesRepository.upsertDenomination(denominationModel)
                    } catch (e: Exception) {
                        println("Failed to parse timbrix_denomination: $e")
                    }
                }

                var dataSourceModel: DataSourceModel? = null
                if (timbrixSourceJson != null) {
                    try {
                        dataSourceModel = Json.decodeFromString<DataSourceModel>(timbrixSourceJson)
                        dataSourcesRepository.addDataSource(
                            id = dataSourceModel.id,
                            name = dataSourceModel.name,
                            code = dataSourceModel.code,
                            baseUrl = dataSourceModel.baseUrl,
                        )
                    } catch (e: Exception) {
                        println("Failed to parse timbrix_source: $e")
                    }
                }

                val yearStr = rowData["Year"] ?: ""
                val rawCatalogCodes = rowData["Catalog Codes"]?.takeIf { it.isNotBlank() } ?: ""

                val countryId =
                    if (countryName.isNotBlank()) {
                        countriesRepository.getOrCreateCountry(countryName, countryCode, countryShortName, parsedCountryId)
                    } else {
                        null
                    }

                val detailsMap =
                    rowData.filterKeys {
                        it != "Id" && it != "Title" && it != "Category" && it != "Country" && it != "Denomination" && it != "Source" &&
                            it != "timbrix_category" && it != "timbrix_country" && it != "timbrix_denomination" && it != "timbrix_source" &&
                            it != "Year" && it != "Issue Date" && it != "Face Value" && it != "Catalog Codes"
                    }.filterValues { it.isNotBlank() }

                val detailsJson =
                    buildJsonObject {
                        for ((k, v) in detailsMap) {
                            put(k, v)
                        }
                    }

                val schema =
                    schemaCache.getOrPut(categoryIdToUse) {
                        val cat = categoriesRepository.getCategoryById(categoryIdToUse)
                        val schemaStr = cat?.schemaDefinition
                        if (!schemaStr.isNullOrBlank() && schemaStr != "[]") {
                            try {
                                jsonParser.decodeFromString<List<org.edranor.timbrix.feature.catalog.domain.FieldDefinition>>(
                                    schemaStr,
                                )
                            } catch (e: Exception) {
                                emptyList()
                            }
                        } else {
                            emptyList()
                        }
                    }
                val finalDetailsJson =
                    org.edranor.timbrix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                        detailsJson,
                        schema,
                    )

                val existingId = referenceItemsRepository.getReferenceItemIdBySource("src_timbrix", sourceRef)

                val itemModel =
                    ReferenceItemModel(
                        id = existingId ?: Uuid.random().toString(),
                        categoryId = categoryIdToUse,
                            categoryCode = null,
                            categoryName = null,
                        countryId = countryId,
                        countryName = countryName,
                        countryShortName = countryShortName ?: countryName,
                        title = title,
                        issueYear = yearStr.toLongOrNull(),
                        issueDate = rowData["Issue Date"]?.takeIf { it.isNotBlank() },
                        issueDateNum = org.edranor.timbrix.feature.catalog.domain.parseDateToNum(rowData["Issue Date"]),
                        faceValue = rowData["Face Value"]?.takeIf { it.isNotBlank() },
                        faceValueNum =
                            rowData["Face Value"]?.takeIf {
                                it.isNotBlank()
                            }?.let {
                                org.edranor.timbrix.domain.utils.FractionalMath.parseToDouble(
                                    it,
                                )
                            }?.times(denominationModel?.baseMultiplier ?: 1.0),
                        denominationId = denominationModel?.id,
                        denominationName = denominationModel?.name ?: rowData["Denomination"]?.takeIf { it.isNotBlank() },
                        denominationSymbol = denominationModel?.symbol,
                        denominationDisplayName = denominationModel?.displayName,
                        denominationIsSymbolPrefix = denominationModel?.isSymbolPrefix ?: false,
                        sourceId = dataSourceModel?.id ?: "src_timbrix",
                        sourceRef = sourceRef,
                        majorVariantRootSourceId = null,
                        majorVariantRootSourceRef = null,
                        minorVariantRootSourceId = null,
                        minorVariantRootSourceRef = null,
                        overprintRootSourceId = null,
                        overprintRootSourceRef = null,
                        catalogCode = null,
                        defaultCatalogName = null,
                        details = finalDetailsJson,
                    )

                try {
                    referenceItemsRepository.insertReferenceItem(itemModel)

                    if (rawCatalogCodes.isNotBlank()) {
                        for (codePair in rawCatalogCodes.split(",")) {
                            val parts = codePair.split(":")
                            if (parts.size != 2) continue

                            val catCodeId = parts[0].trim()
                            val catCodeVal = parts[1].trim()

                            val catId = publishersRepository.getOrCreatePublisher(catCodeId, catCodeId)
                            referenceItemsRepository.insertPublisherCode(itemModel.id, catId, catCodeVal)
                        }
                    }

                    importedCount++
                } catch (e: Exception) {
                    errors.add("Failed to insert item '$title': ${e.message}")
                }
            }
        }

        return ImportResult(importedCount, errors, settingsMap)
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val char = line[i]
            if (char == '\"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '\"') {
                    current.append('\"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (char == ',' && !inQuotes) {
                result.add(current.toString())
                current = StringBuilder()
            } else {
                current.append(char)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
