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

package org.edranor.omnix.feature.referencedata.domain

import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository

/**
 * Service for importing, seeding, and syncing reference data (locations, categories, countries, denominations)
 * from reference data override files or factory defaults into the database.
 *
 * @param categoriesRepository Optional categories repository.
 * @param countriesRepository Optional countries repository.
 * @param publishersRepository Optional publishers repository.
 * @param inventoryRepository Optional inventory repository.
 * @param settingsRepository Optional settings repository for locating reference data.
 * @param currenciesRepository Optional currencies repository.
 * @param certificationServicesRepository Optional certification services repository.
 * @param countryGroupRepository Optional country group repository.
 */
class ReferenceDataImporter(
    private val categoriesRepository: CategoriesRepository? = null,
    private val countriesRepository: CountriesRepository? = null,
    private val publishersRepository: PublishersRepository? = null,
    private val inventoryRepository: InventoryRepository? = null,
    settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
    private val currenciesRepository: CurrenciesRepository? = null,
    private val certificationServicesRepository: CertificationServicesRepository? = null,
    private val countryGroupRepository: CountryGroupRepository? = null,
) {
    private val overridesManager = ReferenceDataOverridesManager(settingsRepository)
    private val jsonParser = AppJson

    /**
     * Seeds starter locations into the database from reference data files or defaults.
     *
     * @param filename Specific override file to seed from, or null to seed from all available files.
     * @param customPath Optional custom blueprints directory.
     * @param category Optional category name or code to filter seeded locations.
     * @return Number of new locations inserted.
     */
    suspend fun seedLocations(
        filename: String? = null,
        customPath: String? = null,
        category: String? = null,
    ): Int {
        val overridesList =
            if (filename != null) {
                listOf(overridesManager.getOverrides(filename, customPath))
            } else {
                overridesManager.getAllOverrides(customPath)
            }

        var seededCount = 0
        val allLocationSeeds =
            overridesList
                .flatMap { overrides ->
                    val catLocations =
                        if (category != null) {
                            overrides.categories
                                .filter { it.code.equals(category, ignoreCase = true) || it.name.equals(category, ignoreCase = true) }
                                .flatMap { cat ->
                                    val catId = resolveCategoryUuidOrCode(cat.code, cat.name)
                                    cat.locations.map { loc -> loc.copy(categoryId = loc.categoryId ?: catId) }
                                }
                        } else {
                            overrides.categories.flatMap { cat ->
                                val catId = resolveCategoryUuidOrCode(cat.code, cat.name)
                                cat.locations.map { loc -> loc.copy(categoryId = loc.categoryId ?: catId) }
                            }
                        }
                    overrides.locations + catLocations
                }
                .filter { it.name.isNotBlank() }
                .distinctBy { (it.categoryId ?: "") + ":" + it.name.trim() }

        if (inventoryRepository != null) {
            seededCount =
                allLocationSeeds.count { seed ->
                    inventoryRepository.getLocationByNameAndCategory(seed.name.trim(), seed.categoryId) == null
                }
            inventoryRepository.seedLocations(allLocationSeeds)
        }
        return seededCount
    }

    /**
     * Imports reference data overrides (locations, publishers, categories, countries, denominations)
     * into the database.
     *
     * @param overrides The reference data overrides model to import.
     */
    suspend fun importReferenceData(overrides: ReferenceDataOverrides) {
        // Seed publishers
        overrides.publishers.forEach { pub ->
            publishersRepository?.getOrCreatePublisher(pub.code, pub.name, pub.isPricingCatalog)
        }

        // Seed categories
        val categoryIdMap = mutableMapOf<String, String>()
        overrides.categories.forEach { cat ->
            val code = cat.code ?: cat.name.lowercase()
            val createdId = categoriesRepository?.ensureCategoryExists(code, cat.name, cat.defaultCatalog)
            if (createdId != null) {
                categoryIdMap[code.lowercase()] = createdId
                categoryIdMap[cat.name.lowercase()] = createdId
            }
        }

        // Seed locations
        val validLocations =
            (
                overrides.locations +
                    overrides.categories.flatMap { cat ->
                        val code = cat.code ?: cat.name.lowercase()
                        val catId =
                            categoryIdMap[code.lowercase()]
                                ?: categoryIdMap[cat.name.lowercase()]
                                ?: resolveCategoryUuidOrCode(cat.code, cat.name)
                        cat.locations.map { loc ->
                            val resolvedLocCatId =
                                loc.categoryId?.let { explicitCat ->
                                    categoryIdMap[explicitCat.lowercase()]
                                        ?: resolveCategoryUuidOrCode(explicitCat, explicitCat)
                                } ?: catId
                            loc.copy(categoryId = resolvedLocCatId)
                        }
                    }
            )
                .filter { it.name.isNotBlank() }
                .distinctBy { (it.categoryId ?: "") + ":" + it.name.trim() }
        if (inventoryRepository != null) {
            inventoryRepository.seedLocations(validLocations)
        }

        // Seed countries & denominations
        overrides.countries.forEach { country ->
            countriesRepository?.getOrCreateCountry(country.name, country.code, country.effectiveDisplayName)
        }
        overrides.denominations.forEach { denom ->
            val country = countriesRepository?.getCountryByName(denom.countryName)
            if (country != null) {
                countriesRepository?.getOrCreateDenomination(
                    country.id,
                    denom.names.firstOrNull() ?: denom.countryName,
                    denom.symbol,
                )
            }
        }

        // Seed currencies
        overrides.currencies.forEach { curr ->
            currenciesRepository?.upsertCurrency(
                CurrencyModel(
                    code = curr.code,
                    name = curr.name,
                    symbol = curr.symbol,
                    rateToBase = curr.rateToBase,
                    isBase = curr.isBase,
                ),
            )
        }

        // Seed certification services
        if (overrides.certificationServices.isNotEmpty()) {
            overrides.certificationServices.forEach { service ->
                certificationServicesRepository?.upsertCertificationService(
                    CertificationServiceModel(
                        code = service.code,
                        name = service.name,
                        categoryId = service.categoryId,
                        categoryCode = service.categoryCode,
                        websiteUrl = service.websiteUrl,
                        verificationUrlPattern = service.verificationUrlPattern,
                    ),
                )
            }
        } else {
            certificationServicesRepository?.seedDefaultsIfEmpty()
        }

        // Seed country groups
        overrides.countryGroups.forEach { group ->
            val groupId = group.id.ifBlank { generateUuidString() }
            val memberCountryIds =
                group.countries.mapNotNull { countryRef ->
                    countriesRepository?.getCountryByName(countryRef)?.id
                }
            countryGroupRepository?.saveGroup(
                CountryGroupModel(
                    id = groupId,
                    name = group.name,
                    displayName = group.displayName,
                    code = group.code ?: groupId.removePrefix("group_").uppercase(),
                    description = group.description,
                    memberCountryIds = memberCountryIds,
                ),
            )
        }
    }

    private fun resolveCategoryUuidOrCode(
        code: String?,
        name: String?,
    ): String? {
        val catModel =
            code?.let { categoriesRepository?.getCategoryByCodeOrName(it) }
                ?: name?.let { categoriesRepository?.getCategoryByCodeOrName(it) }
        return catModel?.id ?: code ?: name?.lowercase()
    }

    /**
     * Parses and imports reference data from a raw JSON string.
     *
     * @param jsonContent Raw JSON content conforming to [ReferenceDataOverrides].
     */
    suspend fun importReferenceDataJson(jsonContent: String) {
        val overrides = jsonParser.decodeFromString<ReferenceDataOverrides>(jsonContent)
        importReferenceData(overrides)
    }
}
