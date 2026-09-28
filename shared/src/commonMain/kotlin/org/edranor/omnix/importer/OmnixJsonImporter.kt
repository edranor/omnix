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
import org.edranor.omnix.exporter.OmnixExportItem
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository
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
    private val inventoryRepository: org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository? = null,
    variantsRepository: VariantsRepository? = null,
    imageRepository: ImageRepository? = null,
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
    private val currenciesRepository: CurrenciesRepository? = null,
    private val certificationServicesRepository: CertificationServicesRepository? = null,
    savedDatasetsRepository: org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository? = null,
) {
    private val variantsRepository: VariantsRepository? = variantsRepository
    private val imageRepository: ImageRepository? = imageRepository
    private val savedDatasetsRepository: org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository? = savedDatasetsRepository

    private val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    /**
     * Parses and imports an Omnix-formatted JSON string into the database.
     *
     * @param jsonContent The raw JSON string containing serialized items and reference data.
     * @return [ImportResult] containing count of imported items and any diagnostic errors.
     */
    @OptIn(ExperimentalEncodingApi::class)
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    suspend fun importJson(jsonContent: String): ImportResult {
        val cleanContent = jsonContent.replace("\uFEFF", "")
        val (exportData, isBundleOnly) =
            try {
                Pair(jsonParser.decodeFromString<OmnixExportData>(cleanContent), false)
            } catch (e: Exception) {
                try {
                    val bundle = jsonParser.decodeFromString<org.edranor.omnix.exporter.SavedDatasetsExportBundle>(cleanContent)
                    val dummyExportData =
                        OmnixExportData(
                            source = bundle.source,
                            version = bundle.version,
                            dbSchemaVersion = 1L,
                            categoryName = "General",
                            items = emptyList(),
                            datasets = bundle.datasets,
                        )
                    Pair(dummyExportData, true)
                } catch (e2: Exception) {
                    println("IMPORT ERROR: ${e.message}")
                    e.printStackTrace()
                    return ImportResult(0, listOf("Invalid Omnix JSON format: ${e.message}"))
                }
            }

        if (exportData.source != "Omnix" && exportData.source != "OmnixDatasets") {
            return ImportResult(0, listOf("Invalid Omnix JSON format: missing or incorrect Source"))
        }

        return importExportData(exportData)
    }

    /**
     * Imports an [OmnixExportData] instance into the database.
     *
     * @param exportData The deserialized export payload.
     * @return [ImportResult] containing count of imported items and any diagnostic errors.
     */
    @OptIn(ExperimentalEncodingApi::class)
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    suspend fun importExportData(exportData: OmnixExportData): ImportResult {
        var fallbackCategoryId: String? = null

        fun getFallbackCategoryId(): String {
            val existing = fallbackCategoryId
            if (existing != null) return existing
            val categoryId = exportData.categoryName.lowercase().replace(" ", "_")
            val id = categoriesRepository.ensureCategoryExists(categoryId, exportData.categoryName)
            fallbackCategoryId = id
            return id
        }

        if (exportData.items.isEmpty()) {
            getFallbackCategoryId()
        }

        seedLocationsForExportData(exportData)

        val overridesManager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager(settingsRepository)
        val allOverrides = overridesManager.getAllOverrides()
        for (override in allOverrides) {
            for ((code, name) in override.publishers) {
                publishersRepository.getOrCreatePublisher(code, name)
            }
            for (curr in override.currencies) {
                currenciesRepository?.upsertCurrency(
                    org.edranor.omnix.feature.referencedata.domain.CurrencyModel(
                        code = curr.code,
                        name = curr.name,
                        symbol = curr.symbol,
                        rateToBase = curr.rateToBase,
                        isBase = curr.isBase,
                    ),
                )
            }
            for (service in override.certificationServices) {
                certificationServicesRepository?.upsertCertificationService(
                    org.edranor.omnix.feature.referencedata.domain.CertificationServiceModel(
                        code = service.code,
                        name = service.name,
                        categoryId = service.categoryId,
                        websiteUrl = service.websiteUrl,
                        verificationUrlPattern = service.verificationUrlPattern,
                    ),
                )
            }
        }

        var importedCount = 0
        val errors = mutableListOf<String>()
        val schemaCache = mutableMapOf<String, List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>()

        referenceItemsRepository.transaction {
            for (exportItem in exportData.items) {
                try {
                    var categoryIdToUse: String? = null
                    exportItem.exportCategory?.let { exportCategory ->
                        val categoryModel = exportCategory.category
                        exportCategory.defaultCatalog?.let { pub ->
                            publishersRepository.upsertPublisher(pub)
                        }
                        categoriesRepository.upsertCategory(categoryModel)
                        val existing =
                            categoryModel.code?.let { categoriesRepository.getCategoryByCodeOrName(it) }
                                ?: categoriesRepository.getCategoryByCodeOrName(categoryModel.name)
                        categoryIdToUse = existing?.id ?: categoryModel.id
                    }

                    if (categoryIdToUse == null) {
                        categoryIdToUse = getFallbackCategoryId()
                    }

                    var countryIdToUse: String? = null
                    exportItem.country?.let { countryModel ->
                        countryIdToUse =
                            countriesRepository.getOrCreateCountry(
                                countryModel.name,
                                countryModel.code,
                                countryModel.displayName,
                                countryModel.id,
                            )
                    }

                    var finalDenominationId: String? = exportItem.item.denominationId?.value
                    var finalFaceValue: String? = exportItem.item.faceValue
                    var finalFaceValueNum: Double? = exportItem.item.faceValueNum

                    exportItem.denomination?.let { denominationModel ->
                        val isColnect = exportItem.item.sourceId?.value == "src_colnect" || exportItem.source?.id == "src_colnect"
                        val countryId = countryIdToUse
                        if (isColnect && countryId != null) {
                            val rule =
                                countriesRepository.getDenominationImportRule(
                                    categoryIdToUse,
                                    countryId,
                                    denominationModel.name,
                                )
                            if (rule != null) {
                                finalDenominationId = rule.targetDenominationId

                                if (finalFaceValue != null) {
                                    val parsedValue = org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(finalFaceValue)
                                    if (parsedValue != null) {
                                        val newVal = parsedValue * rule.valueMultiplier
                                        finalFaceValue =
                                            if (rule.asFraction) {
                                                org.edranor.omnix.domain.utils.FractionalMath.formatFraction(newVal)
                                            } else {
                                                newVal.toString()
                                            }
                                    }
                                }
                            } else {
                                finalDenominationId =
                                    countriesRepository.getOrCreateDenomination(
                                        countryId,
                                        denominationModel.name,
                                        // Pass name as symbol to match legacy Colnect import behavior
                                        denominationModel.name,
                                    )
                            }

                            val baseMultiplier = countriesRepository.getDenominationById(finalDenominationId)?.baseMultiplier ?: 1.0
                            finalFaceValueNum =
                                finalFaceValue?.let {
                                    org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(it)
                                }?.times(baseMultiplier)
                        } else {
                            countriesRepository.upsertDenomination(denominationModel)
                            finalDenominationId = denominationModel.id
                        }
                    }

                    var sourceIdToUse = exportItem.item.sourceId?.value ?: "src_omnix"
                    if (exportItem.source != null) {
                        val dataSourceModel = exportItem.source
                        dataSourcesRepository.addDataSource(
                            id = dataSourceModel.id,
                            name = dataSourceModel.name,
                            code = dataSourceModel.code,
                        )
                        sourceIdToUse = dataSourceModel.id
                    } else {
                        dataSourcesRepository.addDataSource(
                            id = sourceIdToUse,
                            name = if (sourceIdToUse == "src_omnix") "Omnix Native" else sourceIdToUse,
                            code = if (sourceIdToUse == "src_omnix") "omnix" else sourceIdToUse,
                        )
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
                    val transformedDetails =
                        org.edranor.omnix.feature.catalog.domain.CalculatedFieldTransformer.applyRules(
                            sourceId = sourceIdToUse,
                            categoryName = exportItem.item.categoryName,
                            details = detailsJsonObject,
                        )
                    val finalDetailsJson =
                        org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                            transformedDetails,
                            schema,
                        )

                    val existingId = resolveExistingReferenceItemId(exportItem, sourceIdToUse)

                    val itemToInsert =
                        exportItem.item.copy(
                            id = existingId ?: exportItem.item.id,
                            categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(categoryIdToUse),
                            countryId = countryIdToUse?.let { org.edranor.omnix.feature.catalog.domain.CountryId(it) },
                            dataSourceId = org.edranor.omnix.feature.catalog.domain.DataSourceId(sourceIdToUse),
                            denominationId = finalDenominationId?.let { org.edranor.omnix.feature.catalog.domain.DenominationId(it) },
                            faceValue = finalFaceValue,
                            faceValueNum = finalFaceValueNum,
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
                        val canonicalCode = allOverrides.firstNotNullOfOrNull { it.catalogAliases[catalog.code] } ?: catalog.code
                        val pubName = allOverrides.firstNotNullOfOrNull { it.publishers[canonicalCode] } ?: catalog.name
                        val catId = publishersRepository.getOrCreatePublisher(canonicalCode, pubName)
                        referenceItemsRepository.insertPublisherCode(itemToInsert.id, catId, catalog.value)
                    }

                    exportItem.images?.forEachIndexed { index, img ->
                        val bytes = Base64.decode(img.base64Data)
                        val existingImages = imageRepository?.getImagesListForReferenceItem(itemToInsert.id) ?: emptyList()
                        val hasPrimary = existingImages.any { it.isPrimary == 1L }
                        val shouldBePrimary = img.isPrimary || (!hasPrimary && index == 0)

                        imageRepository?.insertImage(
                            itemId = itemToInsert.id,
                            imageData = bytes,
                            imageId = img.id,
                            isPrimary = shouldBePrimary,
                        )
                    }

                    importedCount++
                } catch (e: Exception) {
                    println("Failed to insert item '${exportItem.item.title}': ${e.message}")
                    errors.add("Failed to insert item '${exportItem.item.title}': ${e.message}")
                }
            }
        }

        var importedDatasetsCount = 0
        exportData.datasets?.forEach { ds ->
            try {
                val catExists = categoriesRepository.getCategoryById(ds.categoryId) != null
                val targetCatId =
                    if (catExists) {
                        ds.categoryId
                    } else {
                        val matchingCat =
                            categoriesRepository.getCategoryByCodeOrName(exportData.categoryName)
                                ?: categoriesRepository.getCategoryByCodeOrName(
                                    exportData.categoryName.lowercase().replace(" ", "_"),
                                )
                        matchingCat?.id ?: getFallbackCategoryId()
                    }
                savedDatasetsRepository?.upsertDataset(
                    id = ds.id,
                    categoryId = targetCatId,
                    name = ds.name,
                    queryString = ds.queryString,
                    sortQuery = ds.sortQuery,
                    target = ds.target,
                    createdAt = ds.createdAt,
                )
                importedDatasetsCount++
            } catch (e: Exception) {
                println("Failed to import dataset '${ds.name}': ${e.message}")
                errors.add("Failed to import dataset '${ds.name}': ${e.message}")
            }
        }

        variantsRepository?.normalizeMinorVariantRoots()

        if (importedCount > 0) {
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.notifyReferenceItemUpdated()
        }

        val finalImportedCount = if (importedCount > 0) importedCount else importedDatasetsCount
        return ImportResult(finalImportedCount, errors, exportData.systemSettings)
    }

    private suspend fun seedLocationsForExportData(exportData: OmnixExportData) {
        val categoryKey = exportData.categoryName.lowercase().replace(" ", "_")
        val overridesManager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager(settingsRepository)
        val categoryOverrides = overridesManager.getOverrides("${categoryKey}_reference_data.json")
        val sourceOverride = overridesManager.getOverrides("colnect_reference_data.json")

        val colnectCatLocations =
            sourceOverride.categories
                .firstOrNull { it.code.equals(categoryKey, ignoreCase = true) || it.name.equals(exportData.categoryName, ignoreCase = true) }
                ?.locations ?: emptyList()
        val catOverrideLocations =
            categoryOverrides.categories
                .firstOrNull { it.code.equals(categoryKey, ignoreCase = true) || it.name.equals(exportData.categoryName, ignoreCase = true) }
                ?.locations ?: emptyList()

        val colnectLocations = colnectCatLocations + sourceOverride.locations
        val categoryLocations = catOverrideLocations + categoryOverrides.locations

        val isColnectImport =
            exportData.items.any {
                it.item.sourceId?.value == "src_colnect" ||
                    it.source?.id == "src_colnect" ||
                    it.source?.name.equals("Colnect", ignoreCase = true)
            }
        val locationsToSeed =
            if (isColnectImport) {
                val seeds = if (colnectLocations.isNotEmpty()) colnectLocations else categoryLocations
                seeds
                    .filter { it.name.isNotBlank() }
                    .distinctBy { it.name.trim() }
                    .map { it.copy(categoryId = it.categoryId ?: categoryKey) }
            } else {
                val specificSeeds = categoryLocations.filter { it.name.isNotBlank() }
                if (specificSeeds.isNotEmpty()) {
                    specificSeeds.distinctBy { it.name.trim() }.map { it.copy(categoryId = it.categoryId ?: categoryKey) }
                } else {
                    val defaultOverrides = overridesManager.getOverrides("reference_data.json")
                    defaultOverrides.locations.map { it.copy(categoryId = it.categoryId ?: categoryKey) }
                }
            }
        inventoryRepository?.seedLocations(locationsToSeed, categoryId = categoryKey)
    }

    private fun resolveExistingReferenceItemId(
        exportItem: OmnixExportItem,
        sourceIdToUse: String,
    ): String? {
        return resolveBySourceRef(exportItem, sourceIdToUse)
            ?: resolveByLocalId(exportItem)
            ?: resolveByCatalogCodes(exportItem)
            ?: resolveByNaturalKey(exportItem)
    }

    private fun resolveBySourceRef(
        exportItem: OmnixExportItem,
        sourceIdToUse: String,
    ): String? {
        val sourceRef = exportItem.item.dataSourceItemId ?: return null
        if (sourceRef.isBlank()) return null

        val sourceIdsToTry =
            listOfNotNull(
                sourceIdToUse.ifBlank { null },
                exportItem.item.sourceId?.value?.ifBlank { null },
                "src_colnect",
                "colnect",
            ).distinct()

        for (sId in sourceIdsToTry) {
            val matchedId = referenceItemsRepository.getReferenceItemIdBySource(sId, sourceRef)
            if (matchedId != null) return matchedId
        }
        return null
    }

    private fun resolveByLocalId(exportItem: OmnixExportItem): String? {
        if (exportItem.item.id.isBlank()) return null
        val existingItem = referenceItemsRepository.getReferenceItemByIdSync(exportItem.item.id) ?: return null

        val titleMatches =
            exportItem.item.title.isBlank() ||
                existingItem.title.trim().equals(exportItem.item.title.trim(), ignoreCase = true)
        val sourceRefMatches =
            exportItem.item.dataSourceItemId.isNullOrBlank() ||
                existingItem.dataSourceItemId.isNullOrBlank() ||
                existingItem.dataSourceItemId == exportItem.item.dataSourceItemId

        return if (titleMatches && sourceRefMatches) existingItem.id else null
    }

    private fun resolveByCatalogCodes(exportItem: OmnixExportItem): String? {
        for (catalog in exportItem.item.allCatalogs) {
            if (catalog.value.isBlank()) continue
            val pubCodesToTry = listOfNotNull(catalog.code.ifBlank { null }, catalog.name.ifBlank { null }).distinct()
            val countryCode = exportItem.country?.code ?: exportItem.item.countryCode
            val countryName = exportItem.country?.name ?: exportItem.item.countryName
            val categoryCode = exportItem.exportCategory?.category?.code ?: exportItem.item.categoryCode

            for (pubCode in pubCodesToTry) {
                val scopedMatch =
                    referenceItemsRepository.getReferenceItemIdByPublisherCode(
                        publisherCode = pubCode,
                        codeValue = catalog.value,
                        countryCode = countryCode,
                        countryName = countryName,
                        categoryCode = categoryCode,
                    )
                if (scopedMatch != null) return scopedMatch

                val relaxedMatch =
                    referenceItemsRepository.getReferenceItemIdByPublisherCode(
                        publisherCode = pubCode,
                        codeValue = catalog.value,
                        countryCode = null,
                        countryName = null,
                        categoryCode = null,
                    )
                if (relaxedMatch != null) return relaxedMatch
            }
        }
        return null
    }

    private fun resolveByNaturalKey(exportItem: OmnixExportItem): String? {
        if (exportItem.item.title.isBlank()) return null
        val countryCode = exportItem.country?.code ?: exportItem.item.countryCode
        val countryName = exportItem.country?.name ?: exportItem.item.countryName
        val categoryCode = exportItem.exportCategory?.category?.code ?: exportItem.item.categoryCode
        val issueYear = exportItem.item.issueYear
        val rawFace = exportItem.item.faceValue?.let { org.edranor.omnix.domain.utils.FractionalMath.extractRawFaceValue(it) }
        val faceNum = exportItem.item.faceValueNum ?: rawFace?.let { org.edranor.omnix.domain.utils.FractionalMath.parseToDouble(it) }

        val exactMatch =
            referenceItemsRepository.getReferenceItemIdByNaturalKey(
                countryCode = countryCode,
                countryName = countryName,
                issueYear = issueYear,
                title = exportItem.item.title,
                categoryCode = categoryCode,
                faceValue = rawFace,
                faceValueNum = faceNum,
            )
        if (exactMatch != null) return exactMatch

        if (issueYear != null) {
            val withoutYear =
                referenceItemsRepository.getReferenceItemIdByNaturalKey(
                    countryCode = countryCode,
                    countryName = countryName,
                    issueYear = null,
                    title = exportItem.item.title,
                    categoryCode = categoryCode,
                    faceValue = rawFace,
                    faceValueNum = faceNum,
                )
            if (withoutYear != null) return withoutYear
        }

        if (categoryCode != null) {
            val withoutCategory =
                referenceItemsRepository.getReferenceItemIdByNaturalKey(
                    countryCode = countryCode,
                    countryName = countryName,
                    issueYear = issueYear,
                    title = exportItem.item.title,
                    categoryCode = null,
                    faceValue = rawFace,
                    faceValueNum = faceNum,
                )
            if (withoutCategory != null) return withoutCategory
        }

        return null
    }
}
