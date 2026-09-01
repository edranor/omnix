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

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.feature.referencedata.domain.DenominationModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Handles importing Omnix-formatted CSV files.
 * Validates the metadata headers, resolves or inserts dynamic reference data (Countries,
 * Sources, Denominations), and imports the items.
 * Supports both standard and dynamic JSON properties exported by [org.edranor.omnix.exporter.CsvExporter].
 */
class OmnixCsvImporter(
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
        if (lines.size < 3) return ImportResult(0, listOf("Invalid Omnix CSV format: insufficient lines"))

        if (!lines[0].startsWith("Source:Omnix")) {
            return ImportResult(0, listOf("Invalid Omnix CSV format: missing Source header"))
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
            return ImportResult(0, listOf("Invalid Omnix CSV format: missing CSV headers"))
        }

        val categoryCode = categoryName.lowercase().replace(" ", "_")
        val actualCategoryId = categoriesRepository.ensureCategoryExists(categoryCode, categoryName)

        referenceItemsRepository.ensureDataSourceExists("src_omnix", "Omnix Native", "omnix")

        val headerLine = lines[headerIndex]
        val headers = parseCsvLine(headerLine)

        var importedCount = 0
        val errors = mutableListOf<String>()
        val schemaCache = mutableMapOf<String, List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>()
        val dynamicKeysPerCategory = mutableMapOf<String, MutableSet<String>>()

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
                val omnixCountryJson = rowData["omnix_country"]?.takeIf { it.isNotBlank() }
                val omnixCategoryJson = rowData["omnix_category"]?.takeIf { it.isNotBlank() }
                val omnixDenominationJson = rowData["omnix_denomination"]?.takeIf { it.isNotBlank() }
                val omnixSourceJson = rowData["omnix_source"]?.takeIf { it.isNotBlank() }

                var countryCode: String? = null
                var countryShortName: String? = null
                var parsedCountryId: String? = null

                if (omnixCountryJson != null) {
                    try {
                        val countryModel = Json.decodeFromString<CountryModel>(omnixCountryJson)
                        countryCode = countryModel.code
                        countryShortName = countryModel.shortName
                        parsedCountryId = countryModel.id
                    } catch (e: Exception) {
                        println("Failed to parse omnix_country: $e")
                    }
                }

                var categoryIdToUse = actualCategoryId
                if (omnixCategoryJson != null) {
                    try {
                        val exportCategory =
                            try {
                                Json.decodeFromString<org.edranor.omnix.exporter.ExportCategoryModel>(omnixCategoryJson)
                            } catch (e: Exception) {
                                null
                            }

                        val categoryModel = exportCategory?.category ?: Json.decodeFromString<CategoryModel>(omnixCategoryJson)

                        exportCategory?.defaultCatalog?.let { pub ->
                            publishersRepository.upsertPublisher(pub)
                        }
                        categoriesRepository.upsertCategory(categoryModel)
                        categoryIdToUse = categoryModel.id
                    } catch (e: Exception) {
                        println("Failed to parse omnix_category: $e")
                    }
                }

                var denominationModel: DenominationModel? = null
                if (omnixDenominationJson != null) {
                    try {
                        denominationModel = Json.decodeFromString<DenominationModel>(omnixDenominationJson)
                        countriesRepository.upsertDenomination(denominationModel)
                    } catch (e: Exception) {
                        println("Failed to parse omnix_denomination: $e")
                    }
                }

                var dataSourceModel: DataSourceModel? = null
                if (omnixSourceJson != null) {
                    try {
                        dataSourceModel = Json.decodeFromString<DataSourceModel>(omnixSourceJson)
                        dataSourcesRepository.addDataSource(
                            id = dataSourceModel.id,
                            name = dataSourceModel.name,
                            code = dataSourceModel.code,
                        )
                    } catch (e: Exception) {
                        println("Failed to parse omnix_source: $e")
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
                            it != "omnix_category" && it != "omnix_country" && it != "omnix_denomination" && it != "omnix_source" &&
                            it != "Year" && it != "Issue Date" && it != "Face Value" && it != "Catalog Codes"
                    }.filterValues { it.isNotBlank() }

                val detailsJson =
                    buildJsonObject {
                        for ((k, v) in detailsMap) {
                            put(k, v)
                        }
                    }

                dynamicKeysPerCategory.getOrPut(categoryIdToUse) { mutableSetOf() }.addAll(detailsMap.keys)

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
                val finalDetailsJson =
                    org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                        detailsJson,
                        schema,
                    )

                val existingId = referenceItemsRepository.getReferenceItemIdBySource("src_omnix", sourceRef)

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
                        issueDateNum = org.edranor.omnix.feature.catalog.domain.parseDateToNum(rowData["Issue Date"]),
                        faceValue = rowData["Face Value"]?.takeIf { it.isNotBlank() },
                        faceValueNum =
                            rowData["Face Value"]?.takeIf {
                                it.isNotBlank()
                            }?.let {
                                org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(
                                    it,
                                )
                            }?.times(denominationModel?.baseMultiplier ?: 1.0),
                        denominationId = denominationModel?.id,
                        denominationName = denominationModel?.name ?: rowData["Denomination"]?.takeIf { it.isNotBlank() },
                        denominationSymbol = denominationModel?.symbol,
                        denominationDisplayName = denominationModel?.displayName,
                        denominationIsSymbolPrefix = denominationModel?.isSymbolPrefix ?: false,
                        sourceId = dataSourceModel?.id ?: "src_omnix",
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

        // --- Update schema definition for each category with newly discovered dynamic fields ---
        dynamicKeysPerCategory.forEach { (catId, keys) ->
            val category = categoriesRepository.getCategoryById(catId)
            val schemaStr = category?.schemaDefinition
            val schema =
                if (!schemaStr.isNullOrBlank() && schemaStr != "[]") {
                    try {
                        jsonParser.decodeFromString<List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>(schemaStr)
                    } catch (e: Exception) {
                        emptyList()
                    }
                } else {
                    emptyList()
                }

            val existingNames = schema.map { it.name }.toSet()
            val existingAliases = schema.flatMap { it.import_aliases ?: emptyList() }.toSet()

            val newFields =
                keys.filter { key ->
                    key !in existingNames && key !in existingAliases
                }.map { key ->
                    org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                        name = key,
                        label = key,
                        scopes =
                            org.edranor.omnix.feature.catalog.domain.FieldScopes(
                                detail = org.edranor.omnix.feature.catalog.domain.ScopeDetail(visible = false),
                                edit = org.edranor.omnix.feature.catalog.domain.ScopeEdit(visible = false),
                                list = org.edranor.omnix.feature.catalog.domain.ScopeList(visible = false),
                            ),
                    )
                }

            if (newFields.isNotEmpty()) {
                val updatedSchema = schema + newFields
                val updatedSchemaStr = jsonParser.encodeToString(updatedSchema)
                category?.copy(schemaDefinition = updatedSchemaStr)?.let {
                    categoriesRepository.upsertCategory(it)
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
