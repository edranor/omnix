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

package org.edranor.omnix.feature.catalog.domain.usecase

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CreateReferenceItemUseCaseTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
    private lateinit var imageRepository: org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
    private lateinit var useCase: CreateReferenceItemUseCase

    @BeforeTest
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        imageRepository = ImageRepository(database, testDispatcher)
        useCase = CreateReferenceItemUseCase(repository, imageRepository)
    }

    @Test
    fun testCreateReferenceItemPersistsCoreFieldsCountryCatalogsAndSection() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "STAMPS", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "United Kingdom", "GB", "Great Britain")
            database.collectiblesQueries.insertPublisher("pub_sg", "SG", "Stanley Gibbons", 1L)
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_kgv",
                category_id = "cat_stamps",
                country_id = "co_gb",
                parent_section_id = null,
                name = "King George V",
                display_name = "King George V (1910-1936)",
                code = "KGV",
                start_year = 1910L,
                end_year = 1936L,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1L,
                section_type = "TEMPORAL",
                description = null,
                country_group_id = null,
                applies_to_all_countries = 0L,
            )

            val created =
                useCase.createReferenceItem(
                    CreateReferenceItemParams(
                        categoryId = "cat_stamps",
                        title = "1936 KGV 1d Scarlet",
                        subject = "King George V",
                        issueDate = "1936-01-20",
                        faceValue = "1",
                        faceValueInscription = "1d",
                        additionalText = "Photogravure",
                        denominationText = "Penny",
                        detailsMap =
                            mapOf(
                                "Country" to "United Kingdom",
                                "Colors" to "Scarlet",
                            ),
                        catalogs =
                            listOf(
                                CatalogReference(code = "pub_sg", name = "Stanley Gibbons", value = "457"),
                            ),
                    ),
                )

            assertNotNull(created)
            assertTrue(created.id.startsWith("ref_"))
            assertEquals(CategoryId("cat_stamps"), created.categoryId)
            assertEquals(CountryId("co_gb"), created.countryId)
            assertEquals("1936 KGV 1d Scarlet", created.title)
            assertEquals("King George V", created.subject)
            assertEquals(1936L, created.issueYear)
            assertEquals("1936-01-20", created.issueDate)
            assertEquals("1", created.faceValue)
            assertEquals("1d", created.faceValueInscription)
            assertEquals("Photogravure", created.additionalText)
            assertEquals("sec_kgv", created.sectionId)
            assertEquals("Scarlet", created.details["Colors"])
            assertNull(created.details["Country"])
            assertEquals(1, created.allCatalogs.size)
            assertEquals("457", created.allCatalogs.first().value)
        }

    @Test
    fun testCreateReferenceItemPersistsStagedImagesWithPrimarySelection() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_coins", "COINS", "Coins", "[]", "[]", null)

            val created =
                useCase.createReferenceItem(
                    CreateReferenceItemParams(
                        categoryId = "cat_coins",
                        title = "1953 Coronation Crown",
                        issueDate = "1953",
                        draftImages =
                            listOf(
                                DraftCatalogItemImage(
                                    id = "draft_1",
                                    bytes = byteArrayOf(1, 2, 3, 4),
                                    caption = "Obverse",
                                    isPrimary = false,
                                    isAltImage = false,
                                ),
                                DraftCatalogItemImage(
                                    id = "draft_2",
                                    bytes = byteArrayOf(5, 6, 7, 8),
                                    caption = "Reverse",
                                    isPrimary = true,
                                    isAltImage = true,
                                ),
                            ),
                    ),
                )

            assertNotNull(created)
            val savedImages = imageRepository.getImagesForReferenceItem(created.id).first()
            assertEquals(2, savedImages.size)
            assertEquals("Obverse", savedImages[0].caption)
            assertEquals(0L, savedImages[0].isPrimary)
            assertEquals(0L, savedImages[0].isAltImage)
            assertEquals("Reverse", savedImages[1].caption)
            assertEquals(1L, savedImages[1].isPrimary)
            assertEquals(1L, savedImages[1].isAltImage)
        }

    @Test
    fun testCreateReferenceItemIgnoresUnknownCountryPlaceholder() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "STAMPS", "Stamps", "[]", "[]", null)

            val created =
                useCase.createReferenceItem(
                    CreateReferenceItemParams(
                        categoryId = "cat_stamps",
                        title = "Unlisted Variety",
                        detailsMap = mapOf("Country" to "Unknown Country"),
                    ),
                )

            assertNotNull(created)
            assertNull(created.countryId)
            assertEquals("Unlisted Variety", created.title)
        }
}
