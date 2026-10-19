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

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.exporter.OmnixExportData
import org.edranor.omnix.exporter.OmnixExportItem
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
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
    private val eventBus: org.edranor.omnix.core.events.OmnixEventBus? = null,
    private val appEventBus: org.edranor.omnix.core.eventbus.AppEventBus =
        org.edranor.omnix.data.repository.DatabaseSettingsEventBus.defaultInstance,
    collectibleSetRepository: CollectibleSetRepository? = null,
    catalogSectionRepository: CatalogSectionRepository? = null,
    private val transformationRulesManager: org.edranor.omnix.feature.catalog.domain.TransformationRulesManager? = null,
) {
    private val variantsRepository: VariantsRepository? = variantsRepository
    private val imageRepository: ImageRepository? = imageRepository
    private val savedDatasetsRepository: org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository? = savedDatasetsRepository
    private val collectibleSetRepository: CollectibleSetRepository? = collectibleSetRepository
    private val catalogSectionRepository: CatalogSectionRepository? = catalogSectionRepository

    private val jsonParser = AppJson

    /**
     * Parses and imports an Omnix-formatted JSON string into the database.
     *
     * @param jsonContent The raw JSON string containing serialized items and reference data.
     * @param notifyOnCompletion Whether to notify the event bus on completion.
     * @return [ImportResult] containing count of imported items and any diagnostic errors.
     */
    @OptIn(ExperimentalEncodingApi::class)
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    suspend fun importJson(
        jsonContent: String,
        notifyOnCompletion: Boolean = true,
    ): ImportResult {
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
                    OmnixLogger.e("OmnixJsonImporter", "IMPORT ERROR: ${e.message}", e)
                    return ImportResult(0, listOf("Invalid Omnix JSON format: ${e.message}"))
                }
            }

        if (exportData.source != "Omnix" && exportData.source != "OmnixDatasets") {
            return ImportResult(0, listOf("Invalid Omnix JSON format: missing or incorrect Source"))
        }

        return importExportData(exportData, notifyOnCompletion = notifyOnCompletion)
    }

    /**
     * Imports an [OmnixExportData] instance into the database.
     *
     * @param exportData The deserialized export payload.
     * @param notifyOnCompletion Whether to notify appEventBus after import.
     * @return [ImportResult] containing count of imported items and any diagnostic errors.
     */
    @OptIn(ExperimentalEncodingApi::class)
    @Suppress("LongMethod", "CyclomaticComplexMethod", "NestedBlockDepth")
    suspend fun importExportData(
        exportData: OmnixExportData,
        notifyOnCompletion: Boolean = true,
    ): ImportResult {
        var fallbackCategoryId: String? = null

        fun getFallbackCategoryId(): String {
            val existing = fallbackCategoryId
            if (existing != null) return existing
            val categoryId = exportData.categoryName.lowercase().replace(" ", "_")
            val id = categoriesRepository.ensureCategoryExists(categoryId, exportData.categoryName)
            fallbackCategoryId = id
            return id
        }

        val primaryExportCategory = exportData.items.firstNotNullOfOrNull { it.exportCategory }
        val targetCatId =
            if (primaryExportCategory != null) {
                val catModel = primaryExportCategory.category
                primaryExportCategory.defaultCatalog?.let { pub ->
                    publishersRepository.upsertPublisher(pub)
                }
                categoriesRepository.upsertCategory(catModel)
                val existing =
                    catModel.code?.let { categoriesRepository.getCategoryByCodeOrName(it) }
                        ?: categoriesRepository.getCategoryByCodeOrName(catModel.name)
                existing?.id ?: catModel.id
            } else {
                getFallbackCategoryId()
            }

        seedLocationsForExportData(exportData, targetCatId)

        val overridesManager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager(settingsRepository)
        val transformationRules =
            transformationRulesManager?.getRules()
                ?: org.edranor.omnix.feature.catalog.domain.TransformationRulesManager.DEFAULT_RULES
        val allOverrides = overridesManager.getAllOverrides()
        for (override in allOverrides) {
            for (pub in override.publishers) {
                publishersRepository.getOrCreatePublisher(pub.code, pub.name, pub.isPricingCatalog)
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
                        categoryCode = service.categoryCode,
                        websiteUrl = service.websiteUrl,
                        verificationUrlPattern = service.verificationUrlPattern,
                    ),
                )
            }
        }

        var importedCount = 0
        val errors = mutableListOf<String>()
        val schemaCache = mutableMapOf<String, List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>()

        exportData.sections?.forEach { sec ->
            try {
                catalogSectionRepository?.saveSection(sec)
            } catch (e: Exception) {
                OmnixLogger.e("OmnixJsonImporter", "Failed to import section '${sec.name}': ${e.message}", e)
                errors.add("Failed to import section '${sec.name}': ${e.message}")
            }
        }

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

                    var countryIdToUse: String? = exportItem.item.countryId?.value
                    if (exportItem.country != null) {
                        countryIdToUse =
                            countriesRepository.getOrCreateCountry(
                                exportItem.country.name,
                                exportItem.country.code,
                                exportItem.country.displayName,
                                exportItem.country.id,
                            )
                    } else if (!exportItem.item.countryName.isNullOrBlank()) {
                        countryIdToUse =
                            countriesRepository.getOrCreateCountry(
                                exportItem.item.countryName,
                                exportItem.item.countryCode,
                                exportItem.item.countryShortName,
                                exportItem.item.countryId?.value,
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
                                        denominationModel.symbol?.takeIf { it.isNotBlank() } ?: denominationModel.name,
                                    )
                            }
                        } else {
                            countriesRepository.upsertDenomination(denominationModel)
                            finalDenominationId = denominationModel.id
                        }
                    }

                    if (finalFaceValueNum == null && finalFaceValue != null) {
                        val denom = finalDenominationId?.let { countriesRepository.getDenominationById(it) }
                        finalFaceValueNum =
                            org.edranor.omnix.feature.catalog.domain.FaceValueFormatter.parseFaceValueNum(
                                faceValue = finalFaceValue,
                                denominationSymbol = denom?.symbol,
                                denominationDisplayName = denom?.displayName,
                                denominationName = denom?.name,
                                baseMultiplier = denom?.baseMultiplier ?: 1.0,
                            )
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
                            rules = transformationRules,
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
                        val pubOverride = allOverrides.firstNotNullOfOrNull { ov -> ov.publishers.find { it.code == canonicalCode } }
                        val pubName = pubOverride?.name ?: catalog.name
                        val isPricing = pubOverride?.isPricingCatalog ?: true
                        val catId = publishersRepository.getOrCreatePublisher(canonicalCode, pubName, isPricing)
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
                    OmnixLogger.e("OmnixJsonImporter", "Failed to insert item '${exportItem.item.title}': ${e.message}", e)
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
                OmnixLogger.e("OmnixJsonImporter", "Failed to import dataset '${ds.name}': ${e.message}", e)
                errors.add("Failed to import dataset '${ds.name}': ${e.message}")
            }
        }

        exportData.sets?.forEach { setExport ->
            try {
                val existing = collectibleSetRepository?.getSetById(setExport.id)?.firstOrNull()
                val setId =
                    if (existing != null) {
                        existing.id
                    } else {
                        collectibleSetRepository?.saveSet(
                            CollectibleSetModel(
                                id = setExport.id,
                                categoryId = setExport.categoryId,
                                countryId = setExport.countryId,
                                sectionId = setExport.sectionId,
                                parentSetId = setExport.parentSetId,
                                name = setExport.name,
                                code = setExport.code,
                                setType = setExport.setType,
                                description = setExport.description,
                                startYear = setExport.startYear,
                                endYear = setExport.endYear,
                                expectedItemsCount = setExport.expectedItemsCount,
                                isAutoDiscovered = setExport.isAutoDiscovered,
                                isImported = true,
                            ),
                        ) ?: setExport.id
                    }

                setExport.memberItemIds.forEach { member ->
                    try {
                        collectibleSetRepository?.addItemToSet(
                            setId = setId,
                            referenceItemId = member.referenceItemId,
                            sequenceOrder = member.sequenceOrder,
                        )
                    } catch (e: Exception) {
                        // Ignore individual item association errors
                    }
                }
            } catch (e: Exception) {
                OmnixLogger.e("OmnixJsonImporter", "Failed to import set '${setExport.name}': ${e.message}", e)
                errors.add("Failed to import set '${setExport.name}': ${e.message}")
            }
        }

        variantsRepository?.normalizeMinorVariantRoots()
        referenceItemsRepository.backfillSectionIds(null)

        if (importedCount > 0 && notifyOnCompletion) {
            appEventBus.notifyReferenceItemUpdated()
        }

        val finalImportedCount = if (importedCount > 0) importedCount else importedDatasetsCount
        eventBus?.emit(
            org.edranor.omnix.core.events.OmnixEvent.ImportBatchCompleted(
                dataSource = exportData.source,
                itemsImportedCount = finalImportedCount,
                hasErrors = errors.isNotEmpty(),
            ),
        )
        return ImportResult(finalImportedCount, errors, exportData.systemSettings)
    }

    private suspend fun seedLocationsForExportData(
        exportData: OmnixExportData,
        targetCategoryId: String,
    ) {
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
                    .map { it.copy(categoryId = targetCategoryId) }
            } else {
                val specificSeeds = categoryLocations.filter { it.name.isNotBlank() }
                if (specificSeeds.isNotEmpty()) {
                    specificSeeds.distinctBy { it.name.trim() }.map { it.copy(categoryId = targetCategoryId) }
                } else {
                    val defaultOverrides = overridesManager.getOverrides("reference_data.json")
                    defaultOverrides.locations.map { it.copy(categoryId = targetCategoryId) }
                }
            }
        inventoryRepository?.seedLocations(locationsToSeed, categoryId = targetCategoryId)
    }

    private fun resolveExistingReferenceItemId(
        exportItem: OmnixExportItem,
        sourceIdToUse: String,
    ): String? {
        return resolveBySourceRef(exportItem, sourceIdToUse)
            ?: resolveByLocalId(exportItem)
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
}
