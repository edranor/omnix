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

package org.edranor.omnix.feature.valuation.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ValuationPreferencesStoreTest {
    @Test
    fun testResolveDefaultEditionYearCascadePrecedence() {
        val pubSg = PublisherModel(id = "pub_sg", code = "SG", name = "Stanley Gibbons", defaultEditionYear = 2024)
        val pubKm = PublisherModel(id = "pub_km", code = "KM", name = "Krause", defaultEditionYear = 2021)
        val pubNoYear = PublisherModel(id = "pub_ny", code = "NY", name = "Unset Year", defaultEditionYear = null)
        val publishers = listOf(pubSg, pubKm, pubNoYear)

        val catStamps =
            CategoryModel(
                id = "cat_stamps",
                code = "stamps",
                name = "Stamps",
                defaultCatalogId = "pub_sg",
                defaultEditionYear = 2025,
            )
        val catCoins =
            CategoryModel(
                id = "cat_coins",
                code = "coins",
                name = "Coins",
                defaultCatalogId = "pub_km",
                defaultEditionYear = null,
            )
        val categories = listOf(catStamps, catCoins)

        val countryDefaults =
            listOf(
                CountryDefaultCatalog(
                    countryId = "country_gb",
                    categoryId = "cat_stamps",
                    publisherId = "pub_sg",
                    defaultEditionYear = 2026,
                ),
            )

        // 1. Country + Category override wins when publisher matches
        assertEquals(
            2026,
            ValuationPreferencesStore.resolveDefaultEditionYear(
                publisherId = "pub_sg",
                categoryId = "cat_stamps",
                countryId = "country_gb",
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
                settingsDefaultYear = 2022,
                fallbackYear = 2020,
            ),
        )

        // 2. Category default wins when no country override exists
        assertEquals(
            2025,
            ValuationPreferencesStore.resolveDefaultEditionYear(
                publisherId = "pub_sg",
                categoryId = "cat_stamps",
                countryId = "country_us",
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
                settingsDefaultYear = 2022,
                fallbackYear = 2020,
            ),
        )

        // 3. Publisher default wins when category has no year (or user switched to a different publisher)
        assertEquals(
            2021,
            ValuationPreferencesStore.resolveDefaultEditionYear(
                publisherId = "pub_km",
                categoryId = "cat_stamps",
                countryId = "country_gb",
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
                settingsDefaultYear = 2022,
                fallbackYear = 2020,
            ),
        )

        // 4. Settings app-wide default wins when publisher has no year
        assertEquals(
            2022,
            ValuationPreferencesStore.resolveDefaultEditionYear(
                publisherId = "pub_ny",
                categoryId = "cat_coins",
                countryId = null,
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
                settingsDefaultYear = 2022,
                fallbackYear = 2020,
            ),
        )

        // 5. Fallback calendar year when Settings default is null
        assertEquals(
            2020,
            ValuationPreferencesStore.resolveDefaultEditionYear(
                publisherId = "pub_ny",
                categoryId = "cat_coins",
                countryId = null,
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
                settingsDefaultYear = null,
                fallbackYear = 2020,
            ),
        )
    }

    @Test
    fun testDefaultEditionYearPersistsAcrossPublisherCategoryAndCountryRepositories() =
        runBlocking {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            DatabaseMigrationManager().migrateIfNeeded(driver)
            val db = OmnixDatabase(driver)

            val pubRepo = PublishersRepository(db)
            val catRepo =
                CategoriesRepository(
                    db,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val countryRepo = CountriesRepository(db)

            // Publisher default edition year
            pubRepo.addPublisher(code = "SG", name = "Stanley Gibbons", isPricingCatalog = true, defaultEditionYear = 2025)
            val pub = pubRepo.getAllPublishers().first().first { it.code == "SG" }
            assertEquals(2025, pub.defaultEditionYear)

            pubRepo.updatePublisher(pub.id, pub.code, pub.name, true, 2026)
            val updatedPub = pubRepo.getAllPublishers().first().first { it.id == pub.id }
            assertEquals(2026, updatedPub.defaultEditionYear)

            // Category default edition year
            catRepo.addCategory(
                code = "stamps",
                name = "Stamps",
                defaultCatalogId = pub.id,
                defaultEditionYear = 2024,
            )
            val cat = catRepo.getAllCategories().first().first { it.code == "stamps" }
            assertEquals(2024, cat.defaultEditionYear)

            // Clearing defaultCatalogId also clears defaultEditionYear
            catRepo.updateCategory(
                id = cat.id,
                code = cat.code,
                name = cat.name,
                schemaDefinition = cat.schemaDefinition,
                defaultCatalogId = null,
                defaultEditionYear = 2024,
            )
            val clearedCat = catRepo.getAllCategories().first().first { it.id == cat.id }
            assertNull(clearedCat.defaultEditionYear)

            // Country + Category default edition year
            val countryId = countryRepo.addCountry(name = "Great Britain", code = "GB", displayName = "GB")
            countryRepo.setCountryDefaultPublisher(countryId, cat.id, pub.id, defaultEditionYear = 2027)
            assertEquals(2027, countryRepo.getCountryDefaultPublisherYears(countryId)[cat.id])
            val allCountryDefaults = countryRepo.getAllCountryDefaultCatalogs()
            assertEquals(1, allCountryDefaults.size)
            assertEquals(2027, allCountryDefaults.first().defaultEditionYear)

            driver.close()
        }

    @Test
    fun testResolveDefaultPublisherIdCascadePrecedence() {
        val pubSg = PublisherModel(id = "pub_sg", code = "SG", name = "Stanley Gibbons")
        val pubScott = PublisherModel(id = "pub_scott", code = "SC", name = "Scott")
        val pubKm = PublisherModel(id = "pub_km", code = "KM", name = "Krause")
        val publishers = listOf(pubKm, pubScott, pubSg)

        val catStamps = CategoryModel(id = "cat_stamps", code = "stamps", name = "Stamps", defaultCatalogId = "pub_scott")
        val catPostcards = CategoryModel(id = "cat_postcards", code = "postcards", name = "Postcards", defaultCatalogId = null)
        val categories = listOf(catStamps, catPostcards)

        val countryDefaults =
            listOf(
                CountryDefaultCatalog(
                    countryId = "country_gb",
                    categoryId = "cat_stamps",
                    publisherId = "pub_sg",
                    defaultEditionYear = 2026,
                ),
            )

        // 1. Country + Category override wins
        assertEquals(
            "pub_sg",
            ValuationPreferencesStore.resolveDefaultPublisherId(
                categoryId = "cat_stamps",
                countryId = "country_gb",
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
            ),
        )

        // 2. Category default wins when no country override exists
        assertEquals(
            "pub_scott",
            ValuationPreferencesStore.resolveDefaultPublisherId(
                categoryId = "cat_stamps",
                countryId = "country_us",
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
            ),
        )

        // 3. Falls back to first available publisher when neither country nor category has a default
        assertEquals(
            "pub_km",
            ValuationPreferencesStore.resolveDefaultPublisherId(
                categoryId = "cat_postcards",
                countryId = "country_us",
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
            ),
        )

        // 4. Returns null when publisher list is empty
        assertNull(
            ValuationPreferencesStore.resolveDefaultPublisherId(
                categoryId = "cat_stamps",
                countryId = "country_gb",
                publishers = emptyList(),
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
            ),
        )
    }

    @Test
    fun resolvePreferredCatalogNamesUsesCountryThenCategoryWithoutArbitraryFallback() {
        val publishers =
            listOf(
                PublisherModel(id = "pub_afa", name = "AFA", code = "AFA", isPricingCatalog = true),
                PublisherModel(id = "pub_sg", name = "Stanley Gibbons", code = "SG", isPricingCatalog = true),
                PublisherModel(id = "pub_sc", name = "Scott", code = "SC", isPricingCatalog = true),
            )
        val categories =
            listOf(
                CategoryModel(id = "cat_stamps", code = "ST", name = "Stamps", defaultCatalogId = "pub_sc"),
                CategoryModel(id = "cat_postcards", code = "PC", name = "Postcards", defaultCatalogId = null),
            )
        val countryDefaults =
            listOf(
                CountryDefaultCatalog(
                    countryId = "country_gb",
                    categoryId = "cat_stamps",
                    publisherId = "pub_sg",
                ),
            )

        // 1. Country+Category override wins (Stanley Gibbons + SG)
        assertEquals(
            listOf("Stanley Gibbons", "SG"),
            ValuationPreferencesStore.resolvePreferredCatalogNames(
                categoryId = "cat_stamps",
                countryId = "country_gb",
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
            ),
        )

        // 2. Category default used when no Country override exists
        assertEquals(
            listOf("Scott", "SC"),
            ValuationPreferencesStore.resolvePreferredCatalogNames(
                categoryId = "cat_stamps",
                countryId = "country_us",
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
            ),
        )

        // 3. Returns empty list when neither default is set (no arbitrary fallback to AFA)
        assertEquals(
            emptyList(),
            ValuationPreferencesStore.resolvePreferredCatalogNames(
                categoryId = "cat_postcards",
                countryId = "country_us",
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaults,
            ),
        )
    }
}
