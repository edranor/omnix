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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.feature.referencedata.domain.DenominationModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository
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
    variantsRepository: VariantsRepository? = null,
) {
    private val variantsRepository: VariantsRepository? = variantsRepository

    @Suppress("CyclomaticComplexMethod")
    private val jsonParser = AppJson

    /**
     * Parses and imports an Omnix-formatted CSV string into the database.
     *
     * @param csvContent The raw CSV content string including metadata headers.
     * @param skipExisting Whether existing items in the database should be skipped instead of updated.
     * @param onProgress Optional callback reporting import progress.
     * @return [ImportResult] containing count of imported items and any validation errors.
     */
    @OptIn(ExperimentalUuidApi::class)
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    suspend fun importCsv(
        csvContent: String,
        skipExisting: Boolean = false,
        onProgress: ((imported: Int, total: Int, stage: String) -> Unit)? = null,
    ): ImportResult {
        val cleanContent = csvContent.replace("\uFEFF", "")
        val lines = cleanContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 3) return ImportResult(0, listOf("Invalid Omnix CSV format: insufficient lines"))

        if (!lines[0].startsWith("Source:Omnix")) {
            return ImportResult(0, listOf("Invalid Omnix CSV format: missing Source header"))
        }

        var headerCategoryName: String? = null
        var version = "1.0"
        var headerIndex = 1
        var settingsMap: Map<String, String>? = null

        while (headerIndex < lines.size) {
            val line = lines[headerIndex].trim()
            if (line.startsWith("Category:")) {
                headerCategoryName = line.substringAfter("Category:").trim().takeIf { it.isNotBlank() }
            } else if (line.startsWith("Version:")) {
                version = line.substringAfter("Version:").trim()
            } else if (line.startsWith("SystemSettings:")) {
                try {
                    val settingsJson = line.substringAfter("SystemSettings:").trim()
                    settingsMap = Json.decodeFromString<Map<String, String>>(settingsJson)
                } catch (e: Exception) {
                    OmnixLogger.w("OmnixCsvImporter", "Could not parse SystemSettings in CSV header: ${e.message}", e)
                }
            } else if (line.startsWith("Id,") || line.startsWith("\"Id\"")) {
                break
            }
            headerIndex++
        }

        if (headerIndex >= lines.size) {
            return ImportResult(0, listOf("Invalid Omnix CSV format: missing CSV headers"))
        }

        if (lines.size <= headerIndex + 1) {
            if (headerCategoryName != null && headerCategoryName != "Unknown") {
                val categoryCode = headerCategoryName.lowercase().replace(" ", "_")
                categoriesRepository.ensureCategoryExists(categoryCode, headerCategoryName)
            }
            return ImportResult(0, emptyList(), settingsMap)
        }

        val headerLine = lines[headerIndex]
        val headers = parseCsvLine(headerLine)

        var importedCount = 0
        var skippedCount = 0
        val errors = mutableListOf<String>()
        val schemaCache = mutableMapOf<String, List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>()
        val dynamicKeysPerCategory = mutableMapOf<String, MutableSet<String>>()
        val categoryCodeCache = mutableMapOf<String, String>()

        val totalRows = (lines.size - headerIndex - 1).coerceAtLeast(0)
        onProgress?.invoke(0, totalRows, "Importing CSV records...")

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
                val rowCategoryName = rowData["Category"]?.trim()?.takeIf { it.isNotBlank() }
                val omnixDenominationJson = rowData["omnix_denomination"]?.takeIf { it.isNotBlank() }
                val omnixSourceJson = rowData["omnix_source"]?.takeIf { it.isNotBlank() }

                var countryCode: String? = null
                var countryShortName: String? = null
                var parsedCountryId: String? = null

                if (omnixCountryJson != null) {
                    try {
                        val countryModel = Json.decodeFromString<CountryModel>(omnixCountryJson)
                        countryCode = countryModel.code
                        countryShortName = countryModel.displayName
                        parsedCountryId = countryModel.id
                    } catch (e: Exception) {
                        OmnixLogger.w("OmnixCsvImporter", "Failed to parse omnix_country", e)
                    }
                }

                var categoryIdToUse: String? = null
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
                        OmnixLogger.w("OmnixCsvImporter", "Failed to parse omnix_category", e)
                    }
                }

                if (categoryIdToUse == null) {
                    val catName = rowCategoryName ?: headerCategoryName?.takeIf { it != "Unknown" } ?: "Unknown"
                    val catCode = catName.lowercase().replace(" ", "_")
                    categoryIdToUse =
                        categoryCodeCache.getOrPut(catCode) {
                            categoriesRepository.ensureCategoryExists(catCode, catName)
                        }
                }

                var denominationModel: DenominationModel? = null
                if (omnixDenominationJson != null) {
                    try {
                        denominationModel = Json.decodeFromString<DenominationModel>(omnixDenominationJson)
                        countriesRepository.upsertDenomination(denominationModel)
                    } catch (e: Exception) {
                        OmnixLogger.w("OmnixCsvImporter", "Failed to parse omnix_denomination", e)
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
                        OmnixLogger.w("OmnixCsvImporter", "Failed to parse omnix_source", e)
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

                val explicitSectionId =
                    rowData["Section ID"]?.takeIf { it.isNotBlank() }
                        ?: rowData["section_id"]?.takeIf { it.isNotBlank() }
                val explicitSectionName =
                    rowData["Section"]?.takeIf { it.isNotBlank() }
                        ?: rowData["Section Name"]?.takeIf { it.isNotBlank() }
                val resolvedSectionIdFromCsv =
                    explicitSectionId
                        ?: explicitSectionName?.let { name ->
                            referenceItemsRepository.getSectionIdByName(name, categoryIdToUse, countryId)
                        }

                val detailsMap =
                    rowData.filterKeys {
                        it != "Id" && it != "Title" && it != "Category" && it != "Country" && it != "Denomination" && it != "Source" &&
                            it != "omnix_category" && it != "omnix_country" && it != "omnix_denomination" && it != "omnix_source" &&
                            it != "Year" && it != "Issue Date" && it != "Face Value" && it != "Catalog Codes" &&
                            it != "Section" && it != "Section Name" && it != "Section ID" && it != "section_id"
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

                val sourceIdToUse = dataSourceModel?.id ?: "src_omnix"
                if (dataSourceModel == null) {
                    dataSourcesRepository.addDataSource(
                        id = "src_omnix",
                        name = "Omnix Native",
                        code = "omnix",
                    )
                }

                val existingId = referenceItemsRepository.getReferenceItemIdBySource(sourceIdToUse, sourceRef)
                if (skipExisting && existingId != null) {
                    skippedCount++
                    continue
                }

                val itemModel =
                    ReferenceItemModel(
                        id = existingId ?: Uuid.random().toString(),
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(categoryIdToUse),
                        categoryCode = null,
                        categoryName = null,
                        countryId = countryId?.let { org.edranor.omnix.feature.catalog.domain.CountryId(it) },
                        countryName = countryName,
                        countryShortName = countryShortName ?: countryName,
                        sectionId = resolvedSectionIdFromCsv,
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
                        denominationId = denominationModel?.id?.let { org.edranor.omnix.feature.catalog.domain.DenominationId(it) },
                        denominationName = denominationModel?.name ?: rowData["Denomination"]?.takeIf { it.isNotBlank() },
                        denominationSymbol = denominationModel?.symbol,
                        denominationDisplayName = denominationModel?.displayName,
                        denominationIsSymbolPrefix = denominationModel?.isSymbolPrefix ?: false,
                        dataSourceId = sourceIdToUse.let { org.edranor.omnix.feature.catalog.domain.DataSourceId(it) },
                        dataSourceItemId = sourceRef,
                        majorVariantRootDataSourceId = null,
                        majorVariantRootDataSourceItemId = null,
                        minorVariantRootDataSourceId = null,
                        minorVariantRootDataSourceItemId = null,
                        overprintRootDataSourceId = null,
                        overprintRootDataSourceItemId = null,
                        catalogCode = null,
                        defaultCatalogName = null,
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
                    if (importedCount % 50 == 0 || importedCount == totalRows) {
                        onProgress?.invoke(importedCount, totalRows, "Importing CSV records...")
                    }
                } catch (e: Exception) {
                    errors.add("Failed to insert item '$title': ${e.message}")
                }
            }
        }

        onProgress?.invoke(importedCount, totalRows, "Finalizing import...")

        variantsRepository?.normalizeMinorVariantRoots()
        for (catId in dynamicKeysPerCategory.keys) {
            referenceItemsRepository.backfillSectionIds(catId)
        }

        return ImportResult(importedCount, errors, settingsMap, skippedCount = skippedCount)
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

    companion object {
        /**
         * Checks if the CSV content starts with Omnix format header.
         *
         * @param csvContent Raw CSV text.
         * @return True if Omnix format, false otherwise.
         */
        fun isOmnixFormat(csvContent: String): Boolean {
            return csvContent.replace("\uFEFF", "").trimStart().startsWith("Source:Omnix")
        }
    }
}
