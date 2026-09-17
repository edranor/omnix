@file:Suppress("ktlint:standard:max-line-length")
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

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.edranor.omnix.feature.catalog.domain.CalculatedFieldTransformer
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Result of a CSV import operation.
 *
 * @property importedCount The number of items successfully imported.
 * @property errors A list of error messages for items that failed to import.
 * @property settingsToImport Optional system or catalog settings parsed from import headers.
 */
data class ImportResult(
    val importedCount: Int,
    val errors: List<String>,
    val settingsToImport: Map<String, String>? = null,
)

/**
 * Importer for Colnect CSV data.
 * This class parses CSV exports from Colnect and imports them into the local database,
 * handling data cleansing, mapping to existing categories/countries, and resolving denominations.
 */
class ColnectImporter(
    private val categoriesRepository: CategoriesRepository,
    private val publishersRepository: PublishersRepository,
    private val countriesRepository: CountriesRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val inventoryRepository: org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository? = null,
) {
    companion object {
        private val VARIANT_GROUP_CATEGORIES = setOf("coins", "banknotes", "medals", "tokens")
    }

    private val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    private fun extractColnectId(urlOrId: String?): String? {
        if (urlOrId.isNullOrBlank() || urlOrId == "0") return null
        return Regex("\\d+").find(urlOrId.substringAfterLast("/"))?.value
    }

    @Suppress("CyclomaticComplexMethod")
    internal fun sanitizeValue(input: String): String {
        var cleaned = input
        // Decode common HTML entities first (Colnect uses &amp;, &quot;, &lt;, &gt;)
        cleaned =
            cleaned.replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
        // Replace <br> or <br/> with space
        cleaned = cleaned.replace(Regex("(?i)<br\\s*/?>"), " ")
        // Strip HTML tags
        cleaned = cleaned.replace(Regex("<[^>]*>"), "")
        // Strip BBCode tags but preserve Colnect specific bracketed values like [Up], [Inv], [SR], etc.
        cleaned = cleaned.replace(Regex("(?i)\\[/?(b|i|u|url|img|color|size|font|quote|code|list|\\*)(=[^\\]]+)?\\]"), "")
        // Strip leading % characters used by Colnect for sorting/padding (e.g. %%%8 -> 8, %%17 -> 17)
        cleaned = cleaned.trim().replace(Regex("^%+"), "")
        // Clean up excessive spaces
        cleaned = cleaned.replace(Regex("\\s{2,}"), " ").trim()
        return cleaned
    }

    /**
     * Imports catalog items from a raw Colnect CSV string.
     * This method executes a single SQL transaction for bulk performance.
     * It extracts the category from the header or filename, sanitizes values,
     * resolves countries and denominations, and inserts the records.
     *
     * @param rawContent The raw CSV content string.
     * @param fileName The name of the file being imported (used for category fallback).
     * @param rules The list of transformation rules to apply to the data.
     * @return An [ImportResult] containing the success count and any error messages.
     */
    @OptIn(ExperimentalUuidApi::class)
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    suspend fun importCsv(
        rawContent: String,
        fileName: String,
        rules: List<org.edranor.omnix.feature.catalog.domain.TransformationRule> = emptyList(),
    ): ImportResult {
        val errors = mutableListOf<String>()
        val cleanContent = rawContent.replace("\uFEFF", "")

        val headerStartIndex = cleanContent.indexOf("Name,Country,Series")
        if (headerStartIndex == -1) {
            val msg = "Error: Could not find Colnect CSV header in $fileName"
            return ImportResult(0, listOf(msg))
        }

        val footerStartIndex = cleanContent.indexOf("\"END of Colnect list")

        val validCsvContent =
            if (footerStartIndex != -1) {
                cleanContent.substring(headerStartIndex, footerStartIndex).trim()
            } else {
                cleanContent.substring(headerStartIndex).trim()
            }

        val rows = CsvParser.parseCsvWithHeader(validCsvContent)
        var importedCount = 0

        val firstLine = cleanContent.substringBefore("\n").trim()
        val firstCell = firstLine.substringBefore(",").replace("\"", "").trim()
        val onMatch = Regex("(?i)^(.+?)\\s+on\\s+(.+?)$").find(firstCell)

        val categoryId: String
        val categoryName: String
        val source: String

        if (onMatch != null) {
            val rawCat = onMatch.groupValues[1].trim()
            categoryName =
                rawCat.split(" ").filter { it.isNotBlank() }
                    .joinToString(" ") { it.replaceFirstChar { c -> if (c.isLowerCase()) c.titlecase() else c.toString() } }
            categoryId = categoryName.lowercase().replace(Regex("[^a-z0-9]"), "_")
            source = onMatch.groupValues[2].trim().takeIf { it.isNotBlank() } ?: "Colnect"
        } else {
            // fallbacks if regex doesn't match
            source = "Colnect"
            val fn = fileName.lowercase()
            when {
                fn.contains("comic") -> {
                    categoryId = "comics"
                    categoryName = "Comics"
                }
                fn.contains("coin") -> {
                    categoryId = "coins"
                    categoryName = "Coins"
                }
                fn.contains("banknote") -> {
                    categoryId = "banknotes"
                    categoryName = "Banknotes"
                }
                fn.contains("postcard") -> {
                    categoryId = "postcards"
                    categoryName = "Postcards"
                }
                fn.contains("stamp") -> {
                    categoryId = "stamps"
                    categoryName = "Stamps"
                }
                else -> {
                    var base = fileName.substringBeforeLast(".").substringAfterLast("/").substringAfterLast("\\")
                    base = base.replace(Regex("(?i)^(colnect|omnix)[_-]"), "")
                    base = base.replace(Regex("[_-]\\d{4}.*$"), "")
                    base = base.replace(Regex("[_-]+"), " ").trim()
                    if (base.isNotEmpty()) {
                        categoryName =
                            base.split(" ").filter { it.isNotBlank() }
                                .joinToString(" ") { it.replaceFirstChar { c -> if (c.isLowerCase()) c.titlecase() else c.toString() } }
                        categoryId = categoryName.lowercase().replace(Regex("[^a-z0-9]"), "_")
                    } else {
                        categoryId = "collectibles"
                        categoryName = "Collectibles"
                    }
                }
            }
        }

        val overridesManager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager()
        val defaultOverrides = overridesManager.getOverrides()
        val blueprintsDir = org.edranor.omnix.core.utils.ExternalToolsLauncher().getLayoutsDir()
        val jsonFiles =
            org.edranor.omnix.core.utils.ExternalToolsLauncher().listJsonFiles(blueprintsDir).filter {
                it.endsWith("_reference_data.json")
            }
        val fileOverrides = jsonFiles.map { overridesManager.getOverrides(it) }
        val sourceOverride = overridesManager.getOverrides("colnect_reference_data.json")
        val categoryOverride = overridesManager.getOverrides("${categoryId}_reference_data.json")
        val allOverrides = listOf(defaultOverrides, sourceOverride, categoryOverride) + fileOverrides

        val colnectCatLocations =
            sourceOverride.categories
                .firstOrNull { it.code.equals(categoryId, ignoreCase = true) || it.name.equals(categoryName, ignoreCase = true) }
                ?.locations ?: emptyList()
        val catOverrideLocations =
            categoryOverride.categories
                .firstOrNull { it.code.equals(categoryId, ignoreCase = true) || it.name.equals(categoryName, ignoreCase = true) }
                ?.locations ?: emptyList()
        val colnectLocations = colnectCatLocations + sourceOverride.locations
        val rawSeeds =
            if (colnectLocations.isNotEmpty()) {
                colnectLocations
            } else {
                catOverrideLocations + categoryOverride.locations
            }
        val locationsToSeed =
            rawSeeds
                .filter { it.name.isNotBlank() }
                .distinctBy { it.name.trim() }
                .map { it.copy(categoryId = it.categoryId ?: categoryId) }

        inventoryRepository?.seedLocations(locationsToSeed, categoryId = categoryId)

        val customPublishers = allOverrides.flatMap { it.publishers.entries }.associate { it.key to it.value }
        val customAliases = allOverrides.flatMap { it.catalogAliases.entries }.associate { it.key to it.value }

        val knownCatalogs =
            mapOf(
                "Sg" to "Stanley Gibbons",
                "Sn" to "Scott",
                "Mi" to "Michel",
                "Yt" to "Yvert et Tellier",
                "Un" to "Unificato",
                "Scc" to "Sassone",
                "Afa" to "AFA",
                "Zum" to "Zumstein",
                "Col" to "Colnect",
                "WCC" to "World Coin Catalog",
                "Wor" to "World Coin Encyclopedia",
            ) + customPublishers

        val catalogAliases =
            mapOf(
                "Colnect Codes" to "Col",
                "Colnect Code" to "Col",
            ) + customAliases

        val sourceCode = source.lowercase()
        referenceItemsRepository.ensureDataSourceExists("src_$sourceCode", source, sourceCode)

        val actualCategoryId = categoriesRepository.ensureCategoryExists(categoryId, categoryName)

        // Fetch category schema for derived fields
        val category = categoriesRepository.getCategoryById(actualCategoryId)
        val schemaStr = category?.schemaDefinition
        val schema =
            if (!schemaStr.isNullOrBlank() && schemaStr != "[]") {
                try {
                    jsonParser.decodeFromString<List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>(schemaStr)
                } catch (e: Exception) {
                    emptyList<org.edranor.omnix.feature.catalog.domain.FieldDefinition>()
                }
            } else {
                emptyList<org.edranor.omnix.feature.catalog.domain.FieldDefinition>()
            }

        val dynamicKeysEncountered = mutableSetOf<String>()
        // Wrapping everything in a transaction is CRITICAL for bulk performance
        referenceItemsRepository.transaction {
            referenceItemsRepository.ensureDataSourceExists("src_colnect", "Colnect", "colnect")

            val catalogIdMap = mutableMapOf<String, String>()
            knownCatalogs.forEach { (code, name) ->
                catalogIdMap[code] = publishersRepository.getOrCreatePublisher(code, name)
            }

            for (rowMap in rows) {
                val name = sanitizeValue(rowMap["Name"] ?: "Unknown Item")
                val countryName = sanitizeValue(rowMap["Country"]?.takeIf { it.isNotBlank() } ?: "Unknown Country")
                val countryId = countriesRepository.getOrCreateCountry(countryName)

                val issuedOn = sanitizeValue(rowMap["Issued on"] ?: "")
                var formattedFaceValue = rowMap["FaceValue"]?.replace("*", " x ")
                formattedFaceValue = formattedFaceValue?.replace("+", " + ")

                val rawCurrency = rowMap["Currency"]
                val link = rowMap["Link"] ?: ""

                val faceValue = formattedFaceValue?.takeIf { it.isNotBlank() }
                val denomination = rawCurrency?.takeIf { it.isNotBlank() }

                var finalFaceValue = faceValue
                var finalDenominationId: String? = null

                if (denomination != null) {
                    val rule = countriesRepository.getDenominationImportRule(actualCategoryId, countryId, denomination)
                    if (rule != null) {
                        finalDenominationId = rule.target_denomination_id

                        if (finalFaceValue != null) {
                            val parsedValue = org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(finalFaceValue)
                            if (parsedValue != null) {
                                val newVal = parsedValue * rule.value_multiplier
                                finalFaceValue =
                                    if (rule.as_fraction == 1L) {
                                        org.edranor.omnix.domain.utils.FractionalMath.formatFraction(newVal)
                                    } else {
                                        newVal.toString()
                                    }
                            }
                        }
                    } else {
                        finalDenominationId = countriesRepository.getOrCreateDenomination(countryId, denomination, denomination)
                    }
                }

                val baseMultiplier = finalDenominationId?.let { countriesRepository.getDenominationById(it)?.baseMultiplier } ?: 1.0
                val finalFaceValueNum =
                    finalFaceValue?.let {
                        org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(
                            it,
                        )
                    }?.times(baseMultiplier)

                val issueYear = Regex("\\d{4}").find(issuedOn)?.value?.toLongOrNull()
                var colnectId = extractColnectId(link)

                // Coins and Banknotes group variants under the same Colnect ID URL.
                // We must generate a stable unique source_ref per variant.
                if (colnectId != null && categoryId in VARIANT_GROUP_CATEGORIES) {
                    val nameVal = rowMap["Name"] ?: ""
                    val faceValueVal = rowMap["FaceValue"] ?: ""
                    val variantVal = rowMap["Variant"] ?: ""
                    val issuedOnVal = rowMap["Issued on"] ?: ""
                    val descriptionVal = rowMap["Description"] ?: ""
                    val compositionVal = rowMap["Composition"] ?: ""
                    val catCodes = rowMap["Catalog Codes"] ?: ""
                    val variantYear = rowMap["Variant Year"] ?: ""
                    val variantMintMark = rowMap["Variant Mint Mark"] ?: ""
                    val variantNote = rowMap["Variant Note"] ?: ""
                    val combined = "${nameVal}_${faceValueVal}_${variantVal}_${issuedOnVal}_${descriptionVal}_${compositionVal}_${catCodes}_${variantYear}_${variantMintMark}_$variantNote"
                    val hash = combined.hashCode().toUInt().toString(16)
                    colnectId = "${colnectId}_$hash"
                }

                val rawCatalogCodes = rowMap["Catalog Codes"] ?: ""

                val majorRoot = extractColnectId(rowMap["Variant"])
                val minorRoot = extractColnectId(rowMap["Parent Item"])
                val overprintRoot = extractColnectId(rowMap["Overprint Variant"])

                val detailsJson =
                    buildJsonObject {
                        put("Source", source)

                        // Universally store the raw URL ID to safely group variants later
                        val rawUrlId = extractColnectId(link)
                        if (rawUrlId != null) {
                            put("ColnectGroupId", rawUrlId)
                        }

                        if (minorRoot != null) {
                            put("ColnectVariantGroupId", minorRoot)
                        }
                        if (majorRoot != null) {
                            put("ColnectMajorVariantGroupId", majorRoot)
                        }
                        rowMap.forEach { (key, value) ->
                            val excludedKeys =
                                listOf(
                                    "Name", "Country", "Issued on", "FaceValue", "Currency", "List",
                                    "Quantity", "Condition", "Public Note", "Private Note", "Catalog Codes",
                                )
                            if (key !in excludedKeys) {
                                val sanitized = sanitizeValue(value)
                                if (sanitized.isNotBlank()) {
                                    put(key, sanitized)
                                    dynamicKeysEncountered.add(key)
                                }
                            }
                        }
                    }

                val finalDetailsJson =
                    CalculatedFieldTransformer.applyRules(
                        sourceId = "src_colnect",
                        categoryName = categoryName,
                        details = detailsJson,
                        rules = rules,
                    )
                val nativeFields =
                    mapOf(
                        "Title" to name,
                        "Issue Date" to issuedOn,
                        "Face Value" to (formattedFaceValue ?: ""),
                        "Data Source Item ID" to (colnectId ?: ""),
                        "Source ID" to (colnectId ?: ""),
                        "Data Source" to "Colnect",
                        "Data Source Code" to "colnect",
                    )
                val finalDetailsWithDerivedJson =
                    org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                        finalDetailsJson,
                        schema,
                        nativeFields,
                    )

                val existingId =
                    colnectId?.let {
                        referenceItemsRepository.getReferenceItemIdBySource("src_colnect", it)
                    }
                val modelId = existingId ?: Uuid.random().toString()

                val model =
                    ReferenceItemModel(
                        id = modelId,
                        categoryId = actualCategoryId?.let { org.edranor.omnix.feature.catalog.domain.CategoryId(it) },
                        categoryCode = categoryId,
                        categoryName = categoryName,
                        countryId = countryId?.let { org.edranor.omnix.feature.catalog.domain.CountryId(it) },
                        countryName = countryName,
                        countryShortName = null,
                        title = name,
                        issueYear = issueYear,
                        issueDate = issuedOn,
                        issueDateNum = org.edranor.omnix.feature.catalog.domain.parseDateToNum(issuedOn),
                        faceValue = finalFaceValue,
                        faceValueNum = finalFaceValueNum,
                        denominationId = finalDenominationId?.let { org.edranor.omnix.feature.catalog.domain.DenominationId(it) },
                        denominationName = null,
                        denominationSymbol = null,
                        denominationDisplayName = null,
                        denominationIsSymbolPrefix = false,
                        dataSourceId = org.edranor.omnix.feature.catalog.domain.DataSourceId("src_colnect"),
                        dataSourceItemId = colnectId,
                        majorVariantRootDataSourceId =
                            majorRoot?.let {
                                org.edranor.omnix.feature.catalog.domain.DataSourceId(
                                    "src_colnect",
                                )
                            },
                        majorVariantRootDataSourceItemId = majorRoot,
                        minorVariantRootDataSourceId =
                            minorRoot?.let {
                                org.edranor.omnix.feature.catalog.domain.DataSourceId(
                                    "src_colnect",
                                )
                            },
                        minorVariantRootDataSourceItemId = minorRoot,
                        overprintRootDataSourceId =
                            overprintRoot?.let {
                                org.edranor.omnix.feature.catalog.domain.DataSourceId(
                                    "src_colnect",
                                )
                            },
                        overprintRootDataSourceItemId = overprintRoot,
                        catalogCode = null,
                        defaultCatalogName = null,
                        details =
                            finalDetailsWithDerivedJson.mapValues {
                                val v = it.value
                                if (v is kotlinx.serialization.json.JsonPrimitive) {
                                    v.content
                                } else {
                                    v.toString().replace("\"", "")
                                }
                            },
                    )

                try {
                    referenceItemsRepository.insertReferenceItem(model)

                    if (rawCatalogCodes.isNotBlank()) {
                        for (codePair in rawCatalogCodes.split(",")) {
                            val parts = codePair.split(":")
                            if (parts.size != 2) continue

                            val rawCatCodeId = parts[0].trim()
                            val aliasedCodeId = catalogAliases.entries.find { it.key.equals(rawCatCodeId, ignoreCase = true) }?.value ?: rawCatCodeId
                            val matchedKnown = knownCatalogs.entries.find { it.key.equals(aliasedCodeId, ignoreCase = true) }
                            val catCodeId = matchedKnown?.key ?: aliasedCodeId
                            val catCodeVal = parts[1].trim()

                            val catId =
                                catalogIdMap.getOrPut(catCodeId) {
                                    val fallbackName = matchedKnown?.value ?: catCodeId
                                    publishersRepository.getOrCreatePublisher(catCodeId, fallbackName)
                                }

                            referenceItemsRepository.insertPublisherCode(model.id, catId, catCodeVal)
                        }
                    }

                    importedCount++
                } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    errors.add("Skipping item '$name' (Colnect ID: $colnectId) - ${e.message}")
                }
            }
        }

        referenceItemsRepository.normalizeMinorVariantRoots()
        return ImportResult(importedCount, errors)
    }
}
