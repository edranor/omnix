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
    conditionsRepository: org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository? = null,
    private val storefrontRepository: org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository? = null,
    private val valuationRepository: org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository? = null,
    private val countryGroupRepository: org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository? = null,
) {
    private val variantsRepository: VariantsRepository? = variantsRepository
    private val imageRepository: ImageRepository? = imageRepository
    private val savedDatasetsRepository: org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository? = savedDatasetsRepository
    private val collectibleSetRepository: CollectibleSetRepository? = collectibleSetRepository
    private val catalogSectionRepository: CatalogSectionRepository? = catalogSectionRepository
    private val conditionsRepository: org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository? = conditionsRepository

    private val jsonParser = AppJson
    private var cachedConditions: MutableList<org.edranor.omnix.feature.referencedata.domain.ConditionModel>? = null

    private suspend fun resolveConditionId(
        grade: String?,
        categoryId: String?,
    ): Long? {
        if (grade.isNullOrBlank() || conditionsRepository == null) return null
        if (cachedConditions == null) {
            cachedConditions = conditionsRepository.getAllConditions(limit = 1000L).firstOrNull()?.toMutableList() ?: mutableListOf()
        }
        val cleanGrade = grade.trim()
        val match =
            cachedConditions?.find {
                (it.categoryId == null || it.categoryId == categoryId) &&
                    (it.code.equals(cleanGrade, ignoreCase = true) || it.description?.equals(cleanGrade, ignoreCase = true) == true)
            } ?: cachedConditions?.find {
                it.code.equals(cleanGrade, ignoreCase = true) || it.description?.equals(cleanGrade, ignoreCase = true) == true
            }
        return match?.id
    }

    private fun isPseudoCountry(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val upper = name.trim().uppercase()
        return upper == "BULK COLLECTIONS" ||
            upper == "BULK LOTS" ||
            upper == "COIN SETS / CASED ITEMS" ||
            upper == "COIN SETS" ||
            upper == "CASED ITEMS" ||
            upper == "COIN SETS/CASED ITEMS" ||
            upper.contains("BULK COLLECTION") ||
            upper.contains("BULK LOT") ||
            upper.contains("COIN SET")
    }

    /**
     * Parses and imports an Omnix-formatted JSON string into the database.
     *
     * @param jsonContent The raw JSON string containing serialized items and reference data.
     * @param notifyOnCompletion Whether to notify the event bus on completion.
     * @param skipExisting Whether existing items in the database should be skipped instead of updated.
     * @param onProgress Optional callback reporting import progress.
     * @return [ImportResult] containing count of imported items and any diagnostic errors.
     */
    @OptIn(ExperimentalEncodingApi::class)
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    suspend fun importJson(
        jsonContent: String,
        notifyOnCompletion: Boolean = true,
        skipExisting: Boolean = false,
        onProgress: ((imported: Int, total: Int, stage: String) -> Unit)? = null,
    ): ImportResult {
        onProgress?.invoke(0, 0, "Parsing JSON data...")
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

        return importExportData(
            exportData,
            notifyOnCompletion = notifyOnCompletion,
            skipExisting = skipExisting,
            onProgress = onProgress,
        )
    }

    /**
     * Imports an [OmnixExportData] instance into the database.
     *
     * @param exportData The deserialized export payload.
     * @param notifyOnCompletion Whether to notify appEventBus after import.
     * @param skipExisting Whether existing items in the database should be skipped instead of updated.
     * @param onProgress Optional callback receiving count of imported items, total items, and stage description.
     * @return [ImportResult] containing count of imported items and any diagnostic errors.
     */
    @OptIn(ExperimentalEncodingApi::class)
    @Suppress("LongMethod", "CyclomaticComplexMethod", "NestedBlockDepth")
    suspend fun importExportData(
        exportData: OmnixExportData,
        notifyOnCompletion: Boolean = true,
        skipExisting: Boolean = false,
        onProgress: ((imported: Int, total: Int, stage: String) -> Unit)? = null,
    ): ImportResult {
        val declaredTotal = exportData.header?.totalItems ?: exportData.totalItems
        val totalItems = declaredTotal ?: exportData.items.size
        onProgress?.invoke(0, totalItems, if (totalItems > 0) "Preparing reference data..." else "Parsing data...")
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
        var skippedCount = 0
        val errors = mutableListOf<String>()
        val schemaCache = mutableMapOf<String, List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>()

        // Pre-seed countries so sections and sets have valid country foreign keys
        val countryIdMap = mutableMapOf<String, String>()
        val countryMetaMap = mutableMapOf<String, Pair<String, String?>>()

        // 1. If explicit top-level countries are provided in the archive, pre-seed from them first
        if (!exportData.countries.isNullOrEmpty()) {
            for (c in exportData.countries) {
                if (isPseudoCountry(c.name)) continue
                val key = c.name.lowercase()
                if (countryIdMap.containsKey(key)) continue

                val resolvedId =
                    countriesRepository.getOrCreateCountry(
                        c.name,
                        c.code,
                        c.displayName ?: c.shortName,
                        c.id,
                    )
                countryIdMap[resolvedId] = resolvedId
                c.id?.let { countryIdMap[it] = resolvedId }
                countryIdMap[key] = resolvedId
                countryMetaMap[resolvedId] = Pair(c.name, c.code)
            }
        }

        // 2. Discover/seed any additional countries from items, leveraging the cache to avoid redundant DB hits
        for (exportItem in exportData.items) {
            val rawName = exportItem.country?.name ?: exportItem.item.countryName
            if (rawName.isNullOrBlank() || isPseudoCountry(rawName)) {
                continue
            }
            val key = rawName.lowercase()
            if (countryIdMap.containsKey(key)) {
                val resolvedId = countryIdMap[key]!!
                val itemId = exportItem.country?.id ?: exportItem.item.countryId?.value
                if (itemId != null && !countryIdMap.containsKey(itemId)) {
                    countryIdMap[itemId] = resolvedId
                }
                continue
            }

            if (exportItem.country != null) {
                val resolvedId =
                    countriesRepository.getOrCreateCountry(
                        exportItem.country.name,
                        exportItem.country.code,
                        exportItem.country.displayName,
                        exportItem.country.id,
                    )
                countryIdMap[resolvedId] = resolvedId
                countryIdMap[exportItem.country.id] = resolvedId
                countryIdMap[key] = resolvedId
                countryMetaMap[resolvedId] = Pair(exportItem.country.name, exportItem.country.code)
            } else if (!exportItem.item.countryName.isNullOrBlank()) {
                val resolvedId =
                    countriesRepository.getOrCreateCountry(
                        exportItem.item.countryName,
                        exportItem.item.countryCode,
                        exportItem.item.countryShortName,
                        exportItem.item.countryId?.value,
                    )
                countryIdMap[resolvedId] = resolvedId
                exportItem.item.countryId?.value?.let { countryIdMap[it] = resolvedId }
                countryIdMap[key] = resolvedId
                countryMetaMap[resolvedId] = Pair(exportItem.item.countryName, exportItem.item.countryCode)
            }
        }

        // Ensure default catalog publishers are assigned for all countries in the imported category
        val targetCategory = categoriesRepository.getCategoryById(targetCatId)
        val targetCatCode = (targetCategory?.code ?: exportData.categoryName).lowercase()
        val defaultCatalogsByKey =
            exportData.defaultCatalogs?.entries?.associate { (k, v) -> k.trim().lowercase() to v.trim() }.orEmpty()
        for ((cId, meta) in countryMetaMap) {
            val existingPublishers = countriesRepository.getCountryDefaultPublishers(cId)
            val (cName, cCode) = meta
            val isBritish =
                cName.equals("Great Britain", ignoreCase = true) ||
                    cName.equals("United Kingdom", ignoreCase = true) ||
                    cName.equals("UK", ignoreCase = true) ||
                    cName.equals("England", ignoreCase = true) ||
                    cCode?.equals("GB", ignoreCase = true) == true

            val explicitCode =
                defaultCatalogsByKey[cName.trim().lowercase()]
                    ?: cCode?.trim()?.lowercase()?.let { defaultCatalogsByKey[it] }
                    ?: defaultCatalogsByKey["default"]

            val currentPubId = existingPublishers[targetCatId]
            val publisherPair =
                if (!explicitCode.isNullOrBlank()) {
                    resolvePublisherDisplayName(explicitCode)
                } else {
                    when {
                        targetCatCode.contains("coin") ->
                            if (isBritish) {
                                Pair("SPINK", "Spink Standard Catalogue of British Coins")
                            } else {
                                Pair("KM", "Krause-Mishler Standard Catalog of World Coins")
                            }
                        targetCatCode.contains("banknote") || targetCatCode.contains("note") ->
                            Pair("P", "Pick Standard Catalog of World Paper Money")
                        targetCatCode.contains("stamp") ->
                            if (isBritish) Pair("SG", "Stanley Gibbons") else Pair("Sn", "Scott")
                        else -> null
                    }
                } ?: continue

            val (defaultPubCode, defaultPubName) = publisherPair
            val expectedPubId = publishersRepository.getOrCreatePublisher(defaultPubCode, defaultPubName, true)
            if (currentPubId == null || (isBritish && targetCatCode.contains("coin") && currentPubId != expectedPubId)) {
                countriesRepository.setCountryDefaultPublisher(cId, targetCatId, expectedPubId)
            }
        }

        var existingCountriesLoaded = false
        val dbCountryLookup = mutableMapOf<String, String>()

        suspend fun resolveCountryReference(rawRef: String?): String? {
            if (rawRef.isNullOrBlank()) return null
            val trimmed = rawRef.trim()
            countryIdMap[trimmed]?.let { return it }
            countryIdMap[trimmed.lowercase()]?.let { return it }
            countriesRepository.getCountryByName(trimmed)?.let { found ->
                countryIdMap[trimmed] = found.id
                countryIdMap[trimmed.lowercase()] = found.id
                countryIdMap[found.id] = found.id
                countryIdMap[found.name.lowercase()] = found.id
                return found.id
            }
            if (!existingCountriesLoaded) {
                existingCountriesLoaded = true
                val allExisting = countriesRepository.getAllCountries(limit = 5000L).firstOrNull().orEmpty()
                for (c in allExisting) {
                    dbCountryLookup[c.id] = c.id
                    dbCountryLookup[c.id.lowercase()] = c.id
                    dbCountryLookup[c.name.lowercase()] = c.id
                    c.displayName?.takeIf { it.isNotBlank() }?.let { dbCountryLookup[it.lowercase()] = c.id }
                    c.code?.takeIf { it.isNotBlank() }?.let { dbCountryLookup[it.lowercase()] = c.id }
                }
            }
            val matched = dbCountryLookup[trimmed] ?: dbCountryLookup[trimmed.lowercase()]
            if (matched != null) {
                countryIdMap[trimmed] = matched
                countryIdMap[trimmed.lowercase()] = matched
            }
            return matched
        }

        val allowedCategorySlugs = mutableSetOf<String>()
        val allowedCategoryIds = mutableSetOf<String>()
        val primaryArchiveCategory =
            exportData.header?.category?.takeIf { it.isNotBlank() }
                ?: exportData.categoryName.takeIf { it.isNotBlank() }
        primaryArchiveCategory?.let { allowedCategorySlugs.add(normalizeCategorySlug(it)) }
        if (targetCatId.isNotBlank()) {
            allowedCategoryIds.add(targetCatId)
            allowedCategorySlugs.add(normalizeCategorySlug(targetCatId))
        }
        exportData.items.forEach { exportItem ->
            exportItem.exportCategory?.category?.let { cat ->
                allowedCategoryIds.add(cat.id)
                allowedCategorySlugs.add(normalizeCategorySlug(cat.id))
                allowedCategorySlugs.add(normalizeCategorySlug(cat.name))
                cat.code?.takeIf { it.isNotBlank() }?.let { allowedCategorySlugs.add(normalizeCategorySlug(it)) }
            }
            exportItem.item.categoryId?.value?.takeIf { it.isNotBlank() }?.let {
                allowedCategoryIds.add(it)
                allowedCategorySlugs.add(normalizeCategorySlug(it))
            }
            exportItem.item.categoryCode?.takeIf { it.isNotBlank() }?.let {
                allowedCategorySlugs.add(normalizeCategorySlug(it))
            }
            exportItem.item.categoryName?.takeIf { it.isNotBlank() }?.let {
                allowedCategorySlugs.add(normalizeCategorySlug(it))
            }
        }

        val resolvedCategoryCache = mutableMapOf<String, String>()

        suspend fun resolveEntityCategoryId(rawCatId: String): String {
            resolvedCategoryCache[rawCatId]?.let { return it }
            val resolved =
                categoriesRepository.getCategoryById(rawCatId)?.id
                    ?: categoriesRepository.getCategoryByCodeOrName(rawCatId)?.id
                    ?: targetCatId
            resolvedCategoryCache[rawCatId] = resolved
            return resolved
        }

        fun isAllowedEntityCategory(
            rawCatId: String,
            resolvedCatId: String,
        ): Boolean {
            if (allowedCategorySlugs.isEmpty() && allowedCategoryIds.isEmpty()) return true
            if (rawCatId.isBlank()) return true
            val slug = normalizeCategorySlug(rawCatId)
            return slug in allowedCategorySlugs ||
                resolvedCatId in allowedCategoryIds ||
                normalizeCategorySlug(resolvedCatId) in allowedCategorySlugs
        }

        val countryGroupIdRemap = mutableMapOf<String, String>()
        val existingGroupsByName = mutableMapOf<String, String>()
        val existingGroupIds = mutableSetOf<String>()
        if (countryGroupRepository != null) {
            countryGroupRepository.getAllGroups().firstOrNull().orEmpty().forEach { existing ->
                existingGroupIds.add(existing.id)
                existingGroupsByName[existing.name.trim().lowercase()] = existing.id
            }
            exportData.countryGroups?.forEach { grp ->
                try {
                    val key = grp.name.trim().lowercase()
                    val canonicalGroupId =
                        when {
                            grp.id in existingGroupIds -> grp.id
                            key in existingGroupsByName -> existingGroupsByName.getValue(key)
                            else -> grp.id
                        }
                    if (canonicalGroupId != grp.id) {
                        countryGroupIdRemap[grp.id] = canonicalGroupId
                    }
                    val resolvedMembers =
                        grp.memberCountryIds.mapNotNull { rawMember ->
                            resolveCountryReference(rawMember)
                        }.distinct()
                    if (canonicalGroupId !in existingGroupIds) {
                        val savedGroupId =
                            countryGroupRepository.saveGroup(
                                grp.copy(
                                    id = canonicalGroupId,
                                    memberCountryIds = resolvedMembers,
                                ),
                            )
                        existingGroupIds.add(savedGroupId)
                        existingGroupsByName[key] = savedGroupId
                        if (savedGroupId != grp.id) {
                            countryGroupIdRemap[grp.id] = savedGroupId
                        }
                    } else if (resolvedMembers.isNotEmpty()) {
                        val existing = countryGroupRepository.getGroupById(canonicalGroupId).firstOrNull()
                        if (existing != null) {
                            val mergedMembers = (existing.memberCountryIds + resolvedMembers).distinct()
                            if (mergedMembers.size != existing.memberCountryIds.size) {
                                countryGroupRepository.setGroupMembers(canonicalGroupId, mergedMembers)
                            }
                        }
                    }
                } catch (e: Exception) {
                    OmnixLogger.e("OmnixJsonImporter", "Failed to import country group '${grp.name}': ${e.message}", e)
                    errors.add("Failed to import country group '${grp.name}': ${e.message}")
                }
            }
        }

        val sectionIdRemap = mutableMapOf<String, String>()
        val existingSectionsByKey = mutableMapOf<Triple<String, String, String>, String>()
        val knownSectionIds = mutableSetOf<String>()
        val loadedSectionCategories = mutableSetOf<String>()

        val orderedExportSections =
            exportData.sections?.sortedBy { if (it.parentSectionId.isNullOrBlank()) 0 else 1 }

        orderedExportSections?.forEach { sec ->
            try {
                val rawCatId = sec.categoryId.trim()
                val validCatId =
                    if (rawCatId.isNotEmpty()) {
                        resolveEntityCategoryId(rawCatId)
                    } else {
                        targetCatId
                    }
                if (!isAllowedEntityCategory(rawCatId, validCatId)) {
                    errors.add("Section '${sec.name}' (${sec.id}) has mismatched category '$rawCatId'")
                    return@forEach
                }

                val rawGroupId = sec.effectiveCountryGroupId
                val validGroupId =
                    if (sec.appliesToAllCountries || rawGroupId == null) {
                        null
                    } else {
                        val mapped = countryGroupIdRemap[rawGroupId] ?: rawGroupId
                        if (countryGroupRepository != null && mapped in existingGroupIds) {
                            mapped
                        } else {
                            null
                        }
                    }

                val validCountryId =
                    if (sec.appliesToAllCountries || validGroupId != null || sec.countryId.isNullOrBlank()) {
                        null
                    } else {
                        resolveCountryReference(sec.countryId)
                            ?: catalogSectionRepository?.getSectionById(sec.id)?.firstOrNull()?.countryId
                            ?: run {
                                errors.add("Section '${sec.name}' (${sec.id}) references unknown country '${sec.countryId}'")
                                return@forEach
                            }
                    }

                val effectiveAllCountries = sec.appliesToAllCountries && validCountryId == null && validGroupId == null

                if (validCatId !in loadedSectionCategories) {
                    loadedSectionCategories.add(validCatId)
                    catalogSectionRepository?.getSectionsByCategory(validCatId)?.firstOrNull().orEmpty().forEach { existing ->
                        knownSectionIds.add(existing.id)
                        val baseScope =
                            when {
                                !existing.countryId.isNullOrBlank() -> "country:${existing.countryId}"
                                existing.effectiveCountryGroupId != null -> "group:${existing.effectiveCountryGroupId}"
                                existing.appliesToAllCountries -> "ALL"
                                else -> "UNASSIGNED"
                            }
                        val scopeKey = "$baseScope|parent:${existing.parentSectionId.orEmpty()}"
                        val key = Triple(validCatId, scopeKey, existing.name.trim().lowercase())
                        existingSectionsByKey.getOrPut(key) { existing.id }
                    }
                }

                val rawParentId = sec.parentSectionId?.takeIf { it.isNotBlank() }
                val mappedParentId = rawParentId?.let { sectionIdRemap[it] ?: it }
                val validParentId =
                    mappedParentId?.takeIf { pId ->
                        pId != sec.id && pId in knownSectionIds
                    }

                val baseScope =
                    when {
                        validCountryId != null -> "country:$validCountryId"
                        validGroupId != null -> "group:$validGroupId"
                        effectiveAllCountries -> "ALL"
                        else -> "UNASSIGNED"
                    }
                val scopeKey = "$baseScope|parent:${validParentId.orEmpty()}"
                val dedupeKey = Triple(validCatId, scopeKey, sec.name.trim().lowercase())
                val existingCanonicalId = existingSectionsByKey[dedupeKey]
                val canonicalSecId =
                    if (existingCanonicalId != null && existingCanonicalId != sec.id) {
                        sectionIdRemap[sec.id] = existingCanonicalId
                        existingCanonicalId
                    } else {
                        sec.id
                    }
                existingSectionsByKey.getOrPut(dedupeKey) { canonicalSecId }

                val finalParentId = validParentId?.takeIf { it != canonicalSecId }
                val savedSecId =
                    catalogSectionRepository?.saveSection(
                        sec.copy(
                            id = canonicalSecId,
                            categoryId = validCatId,
                            countryId = validCountryId,
                            countryGroupId = validGroupId,
                            parentSectionId = finalParentId,
                            appliesToAllCountries = effectiveAllCountries,
                            countryIds = listOfNotNull(validCountryId),
                            countryGroupIds = listOfNotNull(validGroupId),
                        ),
                    )
                if (savedSecId != null) {
                    knownSectionIds.add(savedSecId)
                    if (sec.id.isNotBlank() && savedSecId != sec.id) {
                        sectionIdRemap[sec.id] = savedSecId
                    }
                }
            } catch (e: Exception) {
                OmnixLogger.e("OmnixJsonImporter", "Failed to import section '${sec.name}': ${e.message}", e)
                errors.add("Failed to import section '${sec.name}': ${e.message}")
            }
        }

        val archiveUsesImages =
            exportData.items.any {
                !it.images.isNullOrEmpty() ||
                    it.item.images.isNotEmpty() ||
                    !it.item.primaryImage.isNullOrBlank() ||
                    !it.item.details["Images"].isNullOrBlank()
            }

        if (conditionsRepository != null) {
            if (!exportData.conditions.isNullOrEmpty()) {
                val conditionsByCategory =
                    exportData.conditions.groupBy { cond ->
                        cond.categoryId?.let { cid ->
                            categoriesRepository.getCategoryById(cid)?.id
                                ?: categoriesRepository.getCategoryByCodeOrName(cid)?.id
                        } ?: targetCatId
                    }

                for ((catId, condList) in conditionsByCategory) {
                    try {
                        val existingConditions =
                            conditionsRepository.getAllConditions(limit = 1000L)
                                .firstOrNull()
                                ?.filter { it.categoryId == catId } ?: emptyList()

                        val totalReferencedItems =
                            existingConditions.sumOf { cond ->
                                conditionsRepository.countConditionItems(cond.id)
                            }

                        if (totalReferencedItems == 0L) {
                            // Clean slate: 0 inventory items reference this category's conditions.
                            // Wipe default/unused conditions so the incoming OCF conditions completely overwrite them.
                            existingConditions.forEach { existing ->
                                conditionsRepository.deleteCondition(existing.id)
                            }
                        } else {
                            // Existing category with active inventory items:
                            // Prune unused conditions not present in the incoming OCF condition list.
                            val ocfCodes = condList.map { it.code.trim().uppercase() }.toSet()
                            existingConditions.forEach { existing ->
                                if (existing.code.trim().uppercase() !in ocfCodes) {
                                    val inUseCount = conditionsRepository.countConditionItems(existing.id)
                                    if (inUseCount == 0L) {
                                        conditionsRepository.deleteCondition(existing.id)
                                    }
                                }
                            }
                        }

                        // Insert/upsert the incoming OCF conditions
                        condList.forEach { cond ->
                            val desc =
                                cond.name?.takeIf { it.isNotBlank() }
                                    ?: cond.description?.takeIf { it.isNotBlank() }
                                    ?: cond.code
                            conditionsRepository.addOrUpdateCondition(cond.code, desc, catId)
                        }
                    } catch (e: Exception) {
                        OmnixLogger.e("OmnixJsonImporter", "Failed to synchronize conditions for category '$catId': ${e.message}", e)
                        errors.add("Failed to synchronize conditions for category '$catId': ${e.message}")
                    }
                }
            }

            // Refresh condition cache with clean synchronized records
            cachedConditions =
                conditionsRepository.getAllConditions(limit = 1000L)
                    .firstOrNull()?.toMutableList() ?: mutableListOf()
        }

        val chunkSize = 250
        exportData.items.chunked(chunkSize).forEach { chunk ->
            val chunkInventoryItems = mutableListOf<org.edranor.omnix.feature.inventory.domain.InventoryItemModel>()
            val chunkStorefrontListings = mutableListOf<org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel>()

            // Pre-resolve condition grades and locations for this chunk outside the transaction
            val preResolvedLocations = mutableMapOf<String, String>()
            if (inventoryRepository != null) {
                for (exportItem in chunk) {
                    val grade = exportItem.inventoryItem?.conditionGrade
                    if (!grade.isNullOrBlank() && conditionsRepository != null) {
                        resolveConditionId(grade, targetCatId)
                    }
                    val loc = exportItem.inventoryItem?.location?.trim()
                    if (!loc.isNullOrBlank() && !preResolvedLocations.containsKey(loc)) {
                        val locId =
                            inventoryRepository.ensureLocationExists(
                                name = loc,
                                categoryId = targetCatId,
                                type = "Box",
                            )
                        preResolvedLocations[loc] = locId
                    }
                }
            }

            referenceItemsRepository.transaction {
                for (exportItem in chunk) {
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
                        val rawCountry = exportItem.country
                        val rawCountryName = rawCountry?.name ?: exportItem.item.countryName

                        if (isPseudoCountry(rawCountryName)) {
                            countryIdToUse = null
                        } else if (rawCountry != null) {
                            countryIdToUse =
                                countriesRepository.getOrCreateCountry(
                                    rawCountry.name,
                                    rawCountry.code,
                                    rawCountry.displayName,
                                    rawCountry.id,
                                )
                        } else if (!exportItem.item.countryName.isNullOrBlank()) {
                            countryIdToUse =
                                countriesRepository.getOrCreateCountry(
                                    exportItem.item.countryName,
                                    exportItem.item.countryCode,
                                    exportItem.item.countryShortName,
                                    exportItem.item.countryId?.value,
                                )
                        } else if (!countryIdToUse.isNullOrBlank()) {
                            countryIdToUse =
                                countryIdMap[countryIdToUse]
                                    ?: countryIdMap[countryIdToUse.lowercase()]
                                    ?: countryIdToUse
                        }

                        var finalDenominationId: String? = exportItem.item.denominationId?.value
                        val isShillingDenom =
                            org.edranor.omnix.feature.catalog.domain.FaceValueFormatter.isShillingDenomination(
                                denominationSymbol = exportItem.denomination?.symbol ?: exportItem.item.denominationSymbol,
                                denominationName = exportItem.denomination?.name ?: exportItem.item.denominationName,
                                denominationDisplayName =
                                    exportItem.denomination?.displayName ?: exportItem.item.denominationDisplayName,
                            )
                        var finalFaceValue: String? =
                            exportItem.item.faceValue?.let { rawFv ->
                                if (isShillingDenom &&
                                    org.edranor.omnix.feature.catalog.domain.FaceValueFormatter.isShillingPenceNotation(rawFv)
                                ) {
                                    rawFv.trim()
                                } else {
                                    org.edranor.omnix.domain.utils.FractionalMath.replaceFractionsWithUnicode(rawFv)
                                }
                            }
                        var finalFaceValueNum: Double? = exportItem.item.faceValueNum

                        exportItem.denomination?.let { denominationModel ->
                            val isColnect = exportItem.item.sourceId?.value == "src_colnect" || exportItem.source?.id == "src_colnect"
                            val countryId = countryIdToUse
                            if (countryId != null) {
                                if (isColnect) {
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
                                    countriesRepository.upsertDenomination(denominationModel.copy(countryId = countryId))
                                    finalDenominationId = denominationModel.id
                                }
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
                        if (skipExisting && existingId != null) {
                            skippedCount++
                            continue
                        }

                        val safeTitle = exportItem.item.title?.trim()?.takeIf { it.isNotBlank() }
                        val safeSubject = exportItem.item.subject?.trim()?.takeIf { it.isNotBlank() }
                        val safeYear = exportItem.item.issueYear?.takeIf { it in 1000L..9999L }
                        val safeIssueDate = exportItem.item.issueDate?.trim()?.ifBlank { null } ?: safeYear?.toString()
                        val safeDateNum =
                            exportItem.item.issueDateNum?.takeIf { it in 10000101L..99991231L }
                                ?: safeYear?.let { it * 10000L + 101L }
                        val safeFaceValueNum = exportItem.item.faceValueNum?.takeIf { it >= 0 }
                        val denomModelForInscription = finalDenominationId?.let { countriesRepository.getDenominationById(it) }
                        val resolvedFaceValueInscription =
                            exportItem.item.faceValueInscription?.trim()?.takeIf { it.isNotBlank() }
                                ?: org.edranor.omnix.feature.catalog.domain.FaceValueFormatter.formatFaceValueInscription(
                                    faceValue = finalFaceValue,
                                    denominationName = denomModelForInscription?.name ?: exportItem.item.denominationName,
                                    denominationDisplayName = denomModelForInscription?.displayName ?: exportItem.item.denominationDisplayName,
                                    denominationSymbol = denomModelForInscription?.symbol ?: exportItem.item.denominationSymbol,
                                    denominationIsSymbolPrefix = denomModelForInscription?.isSymbolPrefix ?: exportItem.item.denominationIsSymbolPrefix,
                                )

                        val itemToInsert =
                            exportItem.item.copy(
                                id = existingId ?: exportItem.item.id,
                                categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(categoryIdToUse),
                                countryId = countryIdToUse?.let { org.edranor.omnix.feature.catalog.domain.CountryId(it) },
                                sectionId = exportItem.item.sectionId?.let { sectionIdRemap[it] ?: it },
                                dataSourceId = org.edranor.omnix.feature.catalog.domain.DataSourceId(sourceIdToUse),
                                denominationId = finalDenominationId?.let { org.edranor.omnix.feature.catalog.domain.DenominationId(it) },
                                title = safeTitle,
                                subject = safeSubject,
                                issueYear = safeYear,
                                issueDate = safeIssueDate,
                                issueDateNum = safeDateNum,
                                faceValue = finalFaceValue,
                                faceValueNum = finalFaceValueNum?.takeIf { it >= 0 } ?: safeFaceValueNum,
                                faceValueInscription = resolvedFaceValueInscription,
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

                        if (exportItem.inventoryItem != null && inventoryRepository != null) {
                            try {
                                val invExport = exportItem.inventoryItem
                                val finExport = exportItem.financial
                                val invId = "inv_${itemToInsert.id}"

                                val rawStatusStr = invExport.status.trim().uppercase()
                                val declaredStatus =
                                    if (rawStatusStr == "FOR_SALE_VALIDATION") {
                                        org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE_INVALID
                                    } else {
                                        runCatching {
                                            org.edranor.omnix.feature.inventory.domain.InventoryStatus.valueOf(rawStatusStr)
                                        }.getOrNull()
                                    }
                                if (declaredStatus == null) {
                                    errors.add("Invalid inventory status '$rawStatusStr' on item '${itemToInsert.id}'")
                                    continue
                                }

                                val cleanGrade = invExport.conditionGrade?.trim()
                                val conditionId =
                                    if (!cleanGrade.isNullOrBlank()) {
                                        cachedConditions?.find {
                                            (it.categoryId == null || it.categoryId == categoryIdToUse) &&
                                                (it.code.equals(cleanGrade, ignoreCase = true) || it.description?.equals(cleanGrade, ignoreCase = true) == true)
                                        }?.id ?: cachedConditions?.find {
                                            it.code.equals(cleanGrade, ignoreCase = true) || it.description?.equals(cleanGrade, ignoreCase = true) == true
                                        }?.id
                                    } else {
                                        null
                                    }

                                val customAttrsJson =
                                    if (!invExport.customAttributes.isNullOrEmpty()) {
                                        kotlinx.serialization.json.JsonObject(
                                            invExport.customAttributes.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) },
                                        ).toString()
                                    } else {
                                        "{}"
                                    }

                                val askingPrice = finExport?.askingPrice
                                val soldPrice = finExport?.soldPrice
                                val currency = finExport?.currency?.ifBlank { null } ?: "GBP"

                                val hasEmbeddedOrReferencedImage =
                                    !exportItem.images.isNullOrEmpty() ||
                                        exportItem.item.images.isNotEmpty() ||
                                        !exportItem.item.primaryImage.isNullOrBlank() ||
                                        !itemToInsert.details["Images"].isNullOrBlank()
                                val sectionText = itemToInsert.sectionName ?: itemToInsert.details["Section"] ?: ""
                                val isSpecialtySetOrLot =
                                    sectionText.contains("Set", ignoreCase = true) ||
                                        sectionText.contains("Proof", ignoreCase = true) ||
                                        sectionText.contains("Bulk", ignoreCase = true) ||
                                        sectionText.contains("Lot", ignoreCase = true) ||
                                        invExport.customAttributes?.get("is_lot") == "true"
                                val hasDenomOrTitle =
                                    !itemToInsert.faceValue.isNullOrBlank() ||
                                        itemToInsert.denominationId != null ||
                                        !itemToInsert.title.isNullOrBlank()
                                val isUntitled = itemToInsert.title?.trim()?.equals("Untitled Item", ignoreCase = true) == true
                                val hasYearOrSet =
                                    itemToInsert.issueYear != null ||
                                        isSpecialtySetOrLot ||
                                        (itemToInsert.title?.contains(Regex("\\b(?:1\\d{3}|2\\d{3})\\b")) == true)
                                val resolvedCountryName = itemToInsert.countryName?.trim().orEmpty()
                                val requiresCountry =
                                    !itemToInsert.faceValue.isNullOrBlank() ||
                                        itemToInsert.sourceId?.value == "src_drupal" ||
                                        itemToInsert.details.containsKey("Drupal NID") ||
                                        itemToInsert.details.containsKey("Source")
                                val missingOrUnknownCountry =
                                    requiresCountry &&
                                        (
                                            itemToInsert.countryId == null ||
                                                resolvedCountryName.isBlank() ||
                                                resolvedCountryName.equals("Unknown Country", ignoreCase = true) ||
                                                resolvedCountryName.equals("Unknown", ignoreCase = true)
                                        )
                                val countryAndYearOnly =
                                    listOfNotNull(
                                        resolvedCountryName.takeIf { it.isNotBlank() },
                                        itemToInsert.issueYear?.toString(),
                                    ).joinToString(" ")
                                val missingDenomWhenCountryYearOnly =
                                    itemToInsert.faceValue.isNullOrBlank() &&
                                        itemToInsert.denominationId == null &&
                                        countryAndYearOnly.isNotBlank() &&
                                        itemToInsert.title?.trim()?.equals(countryAndYearOnly, ignoreCase = true) == true

                                val isColnectItem =
                                    exportItem.source?.id == "src_colnect" ||
                                        exportItem.item.sourceId?.value == "src_colnect" ||
                                        exportItem.source?.name.equals("Colnect", ignoreCase = true)

                                // If on migration an item has zero or missing price, it must not be given FOR_SALE status.
                                // If it is priced FOR_SALE but missing vital catalog fields or required media, hold it in FOR_SALE_INVALID.
                                val isForSaleCandidate =
                                    declaredStatus == org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE ||
                                        declaredStatus == org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE_INVALID
                                val hasMissingOrZeroPrice = askingPrice == null || askingPrice <= 0.0
                                val missingMedia = !isColnectItem && archiveUsesImages && !hasEmbeddedOrReferencedImage
                                val missingRequiredSaleFields =
                                    !hasYearOrSet ||
                                        !hasDenomOrTitle ||
                                        isUntitled ||
                                        missingOrUnknownCountry ||
                                        missingDenomWhenCountryYearOnly ||
                                        missingMedia
                                val status =
                                    if (isForSaleCandidate && !isColnectItem && hasMissingOrZeroPrice) {
                                        org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED
                                    } else if (
                                        declaredStatus == org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE &&
                                        missingRequiredSaleFields
                                    ) {
                                        org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE_INVALID
                                    } else {
                                        declaredStatus
                                    }

                                val finDetails =
                                    if (askingPrice != null || soldPrice != null || finExport?.purchasePrice != null) {
                                        org.edranor.omnix.feature.inventory.domain.FinancialDetails(
                                            purchasePrice = finExport?.purchasePrice,
                                            currentValue = askingPrice,
                                            soldPrice = soldPrice,
                                            currency = currency,
                                        )
                                    } else {
                                        null
                                    }

                                val locQuantities =
                                    if (!invExport.location.isNullOrBlank()) {
                                        val locName = invExport.location.trim()
                                        val locId = preResolvedLocations[locName]
                                        if (locId != null) {
                                            listOf(
                                                org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel(
                                                    locationId = locId,
                                                    locationName = locName,
                                                    quantity = if (invExport.quantity > 0) invExport.quantity.toInt() else 1,
                                                ),
                                            )
                                        } else {
                                            emptyList()
                                        }
                                    } else {
                                        emptyList()
                                    }

                                val cleanAcquisitionDate = invExport.acquisitionDate?.trim()?.takeIf { it.isNotBlank() }
                                val cleanAcquiredFrom = invExport.acquiredFrom?.trim()?.takeIf { it.isNotBlank() }
                                val cleanSoldDate = invExport.soldDate?.trim()?.takeIf { it.isNotBlank() }

                                val invModel =
                                    org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                                        id = invId,
                                        referenceItemId = itemToInsert.id,
                                        conditionId = conditionId,
                                        status = status,
                                        locationQuantities = locQuantities,
                                        customAttributes = customAttrsJson,
                                        acquisitionDate = cleanAcquisitionDate,
                                        acquisitionDateNum = cleanAcquisitionDate?.replace("-", "")?.toLongOrNull(),
                                        acquiredFrom = cleanAcquiredFrom,
                                        soldDate = cleanSoldDate,
                                        soldDateNum = cleanSoldDate?.replace("-", "")?.toLongOrNull(),
                                        soldTo = invExport.soldTo,
                                        dispositionNotes = invExport.dispositionNotes,
                                        financialDetails = finDetails,
                                    )

                                chunkInventoryItems.add(invModel)

                                val sfExport = exportItem.storefront
                                if (sfExport != null && storefrontRepository != null) {
                                    val parsedListingStatus =
                                        runCatching {
                                            org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus.valueOf(
                                                sfExport.listingStatus.trim().uppercase(),
                                            )
                                        }.getOrElse {
                                            if (status == org.edranor.omnix.feature.inventory.domain.InventoryStatus.SOLD) {
                                                org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus.SOLD
                                            } else {
                                                org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus.DRAFT
                                            }
                                        }
                                    val rawChannel = sfExport.targetChannel.trim().uppercase()
                                    val (parsedChannel, customChannelName) =
                                        when (rawChannel) {
                                            "", "DIRECT", "SHOWCASE" ->
                                                org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel.DIRECT to null
                                            "EBAY" ->
                                                org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel.EBAY to null
                                            "COLNECT" ->
                                                org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel.COLNECT to null
                                            else ->
                                                org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel.DIRECT to rawChannel
                                        }
                                    val cleanSku = sfExport.sku?.trim()?.takeIf { it.isNotBlank() }
                                    val cleanListingId = sfExport.storefrontListingId?.trim()?.takeIf { it.isNotBlank() }
                                    val cleanAskingPrice = sfExport.askingPrice?.takeIf { it >= 0.0 }
                                    if (cleanSku != null || cleanListingId != null) {
                                        chunkStorefrontListings.add(
                                            org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel(
                                                inventoryItemId = invId,
                                                storefrontListingId = cleanListingId,
                                                targetChannel = parsedChannel,
                                                channelCustomName = customChannelName,
                                                externalListingId = sfExport.externalListingId?.trim()?.takeIf { it.isNotBlank() },
                                                listingStatus = parsedListingStatus,
                                                sku = cleanSku,
                                                askingPrice = cleanAskingPrice,
                                                currency = sfExport.currency.ifBlank { currency },
                                            ),
                                        )
                                    }
                                }
                            } catch (invEx: Exception) {
                                OmnixLogger.w(
                                    "OmnixJsonImporter",
                                    "Failed to build inventory record for '${itemToInsert.id}': ${invEx.message}",
                                )
                            }
                        }

                        importedCount++
                    } catch (e: Exception) {
                        OmnixLogger.e("OmnixJsonImporter", "Failed to insert item '${exportItem.item.title}': ${e.message}", e)
                        errors.add("Failed to insert item '${exportItem.item.title}': ${e.message}")
                    }
                }
            }

            var inventoryChunkSucceeded = true
            if (chunkInventoryItems.isNotEmpty() && inventoryRepository != null) {
                try {
                    inventoryRepository.upsertInventoryItems(chunkInventoryItems)
                } catch (invEx: Exception) {
                    inventoryChunkSucceeded = false
                    val msg = "Failed to insert batch of ${chunkInventoryItems.size} inventory records: ${invEx.message}"
                    OmnixLogger.w("OmnixJsonImporter", msg)
                    errors.add(msg)
                }
            }
            if (inventoryChunkSucceeded && chunkStorefrontListings.isNotEmpty() && storefrontRepository != null) {
                try {
                    storefrontRepository.saveStorefrontListings(chunkStorefrontListings)
                } catch (sfBatchEx: Exception) {
                    val isConstraintFailure = isStorefrontConstraintViolation(sfBatchEx)
                    if (isConstraintFailure && chunkStorefrontListings.size > 1) {
                        var perItemErrors = 0
                        for (sfListing in chunkStorefrontListings) {
                            try {
                                storefrontRepository.saveStorefrontListing(sfListing)
                            } catch (sfEx: Exception) {
                                perItemErrors++
                                val msg =
                                    "Failed to save storefront record for '${sfListing.inventoryItemId}' " +
                                        "(sku=${sfListing.sku}): ${sfEx.message}"
                                OmnixLogger.w("OmnixJsonImporter", msg)
                                errors.add(msg)
                            }
                        }
                        if (perItemErrors == 0) {
                            val msg =
                                "Failed to save batch of ${chunkStorefrontListings.size} storefront records: " +
                                    "${sfBatchEx.message}"
                            OmnixLogger.w("OmnixJsonImporter", msg)
                            errors.add(msg)
                        }
                    } else if (chunkStorefrontListings.size == 1) {
                        val sfListing = chunkStorefrontListings.single()
                        val msg =
                            "Failed to save storefront record for '${sfListing.inventoryItemId}' " +
                                "(sku=${sfListing.sku}): ${sfBatchEx.message}"
                        OmnixLogger.w("OmnixJsonImporter", msg)
                        errors.add(msg)
                    } else {
                        val msg =
                            "Failed to save batch of ${chunkStorefrontListings.size} storefront records: " +
                                "${sfBatchEx.message}"
                        OmnixLogger.w("OmnixJsonImporter", msg)
                        errors.add(msg)
                    }
                }
            }
            onProgress?.invoke(importedCount, totalItems, "Importing items...")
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
                val rawSetCatId = setExport.categoryId.trim()
                val validCatId =
                    if (rawSetCatId.isNotEmpty()) {
                        resolveEntityCategoryId(rawSetCatId)
                    } else {
                        targetCatId
                    }
                if (!isAllowedEntityCategory(rawSetCatId, validCatId)) {
                    errors.add("Set '${setExport.name}' (${setExport.id}) has mismatched category '$rawSetCatId'")
                    return@forEach
                }
                val existing = collectibleSetRepository?.getSetById(setExport.id)?.firstOrNull()
                val setId =
                    if (existing != null) {
                        existing.id
                    } else {
                        val validCountryId = resolveCountryReference(setExport.countryId)
                        collectibleSetRepository?.saveSet(
                            CollectibleSetModel(
                                id = setExport.id,
                                categoryId = validCatId,
                                countryId = validCountryId,
                                sectionId = setExport.sectionId?.let { sectionIdRemap[it] ?: it },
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
                        OmnixLogger.w(
                            "OmnixJsonImporter",
                            "Failed to associate item '${member.referenceItemId}' to set '${setExport.name}': ${e.message}",
                        )
                        errors.add("Failed to associate item '${member.referenceItemId}' to set '${setExport.name}': ${e.message}")
                    }
                }
            } catch (e: Exception) {
                OmnixLogger.e("OmnixJsonImporter", "Failed to import set '${setExport.name}': ${e.message}", e)
                errors.add("Failed to import set '${setExport.name}': ${e.message}")
            }
        }

        val valRepo = valuationRepository
        if (valRepo != null) {
            exportData.metalSpotRates?.forEach { rate ->
                runValuationImportStep("metal spot rate '${rate.metalCode}'") { valRepo.saveMetalSpotRate(rate) }
            }
            exportData.valuationRules?.forEach { rule ->
                runValuationImportStep("valuation rule '${rule.name}'") { valRepo.saveValuationRule(rule) }
            }
            exportData.catalogBaselines?.forEach { baseline ->
                runValuationImportStep("catalog baseline '${baseline.id}'") { valRepo.saveCatalogBaseline(baseline) }
            }
            exportData.marketComps?.forEach { comp ->
                runValuationImportStep("market comp '${comp.id}'") { valRepo.saveMarketComp(comp) }
            }
        }

        variantsRepository?.normalizeMinorVariantRoots()
        referenceItemsRepository.backfillSectionIds(null)

        if (importedCount > 0 && notifyOnCompletion) {
            appEventBus.notifyReferenceItemUpdated()
        }

        val finalImportedCount = if (importedCount > 0) importedCount else importedDatasetsCount
        if (declaredTotal != null && declaredTotal > 0 && (finalImportedCount + skippedCount) != declaredTotal) {
            val msg = "Integrity check mismatch: expected $declaredTotal items from file header, but imported $finalImportedCount"
            OmnixLogger.w("OmnixJsonImporter", msg)
            errors.add(msg)
        }
        onProgress?.invoke(finalImportedCount, totalItems, "Finalizing import...")
        eventBus?.emit(
            org.edranor.omnix.core.events.OmnixEvent.ImportBatchCompleted(
                dataSource = exportData.source,
                itemsImportedCount = finalImportedCount,
                hasErrors = errors.isNotEmpty(),
            ),
        )
        return ImportResult(finalImportedCount, errors, exportData.systemSettings, declaredTotal, skippedCount)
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

        val exportTitle = exportItem.item.title?.trim()
        val existingTitle = existingItem.title?.trim()
        val titleMatches =
            exportTitle.isNullOrBlank() ||
                existingTitle.isNullOrBlank() ||
                existingTitle.equals(exportTitle, ignoreCase = true) ||
                existingItem.displayTitle.trim().equals(exportTitle, ignoreCase = true)
        val sourceRefMatches =
            exportItem.item.dataSourceItemId.isNullOrBlank() ||
                existingItem.dataSourceItemId.isNullOrBlank() ||
                existingItem.dataSourceItemId == exportItem.item.dataSourceItemId

        return if (titleMatches && sourceRefMatches) existingItem.id else null
    }

    private fun normalizeCategorySlug(rawCategory: String): String = rawCategory.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

    private fun isStorefrontConstraintViolation(error: Throwable): Boolean {
        val constraintTokens = listOf("CONSTRAINT", "UNIQUE", "FOREIGN KEY", "CHECK CONSTRAINT", "NOT NULL")
        var current: Throwable? = error
        while (current != null) {
            val msg = current.message?.uppercase().orEmpty()
            if (constraintTokens.any { token -> msg.contains(token) }) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private suspend inline fun runValuationImportStep(
        label: String,
        block: suspend () -> Unit,
    ) {
        try {
            block()
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            OmnixLogger.w("OmnixJsonImporter", "Failed to import $label: ${e.message}")
        }
    }

    private fun resolvePublisherDisplayName(code: String): Pair<String, String> =
        when (code.uppercase()) {
            "SPINK" -> Pair("SPINK", "Spink Standard Catalogue of British Coins")
            "KM" -> Pair("KM", "Krause-Mishler Standard Catalog of World Coins")
            "P", "PICK" -> Pair("P", "Pick Standard Catalog of World Paper Money")
            "SG" -> Pair("SG", "Stanley Gibbons")
            "SN", "SCOTT" -> Pair("Sn", "Scott")
            else -> Pair(code, code)
        }
}
