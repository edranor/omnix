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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepositoryImpl
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LoadItemVariantsUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepositoryImpl
    private lateinit var variantsRepository: org.edranor.omnix.feature.catalog.data.VariantsRepository
    private lateinit var variantsUseCase: LoadItemVariantsUseCase

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        variantsRepository = org.edranor.omnix.feature.catalog.data.VariantsRepository(database, dispatcher = testDispatcher)
        variantsUseCase = LoadItemVariantsUseCase(variantsRepository)

        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "C1", "Cat 1", "[]", "[]", null)
            val rootItem =
                createItem("item1").copy(
                    dataSourceId = DataSourceId("src1"),
                    dataSourceItemId = "rootRef",
                )
            val variantItem =
                createItem("item2").copy(
                    dataSourceId = DataSourceId("src1"),
                    dataSourceItemId = "varRef",
                    majorVariantRootDataSourceId = DataSourceId("src1"),
                    majorVariantRootDataSourceItemId = "rootRef",
                    minorVariantRootDataSourceId = DataSourceId("src1"),
                    minorVariantRootDataSourceItemId = "rootRef",
                    overprintRootDataSourceId = DataSourceId("src1"),
                    overprintRootDataSourceItemId = "rootRef",
                )
            repository.insertReferenceItem(rootItem)
            repository.insertReferenceItem(variantItem)
        }
    }

    private fun createItem(id: String): ReferenceItemModel =
        ReferenceItemModel(
            id = id,
            categoryId = CategoryId("cat1"),
            categoryCode = null, categoryName = null, countryId = null,
            countryName = null, countryShortName = null, title = "Item $id",
            issueYear = 2020, faceValueNum = null, denominationId = null,
            denominationName = null, denominationSymbol = null,
            denominationDisplayName = null, denominationIsSymbolPrefix = false,
            catalogCode = null, defaultCatalogName = null, details = emptyMap(),
        )

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testGetVariants_returnsNullWhenNoRef() {
        val item = createItem("bare")
        assertNull(variantsUseCase.getMajorVariants(item))
        assertNull(variantsUseCase.getMinorVariants(item))
        assertNull(variantsUseCase.getOverprintVariants(item))
        assertNull(variantsUseCase.getMajorVariants(null))
    }

    @Test
    fun testGetMajorVariants_resolvesRootReference() =
        runTest(testDispatcher) {
            val variant =
                createItem("var").copy(
                    majorVariantRootDataSourceId = DataSourceId("src1"),
                    majorVariantRootDataSourceItemId = "rootRef",
                )
            val flow = variantsUseCase.getMajorVariants(variant)
            assertNotNull(flow)
            val list = flow.first()
            assertEquals(2, list.size)
            assertTrue(list.any { it.id == "item2" })
        }

    @Test
    fun testGetVariants_fallsBackToDataSourceItemId() =
        runTest(testDispatcher) {
            val root =
                createItem("root").copy(
                    dataSourceId = DataSourceId("src1"),
                    dataSourceItemId = "rootRef",
                )
            val majorFlow = variantsUseCase.getMajorVariants(root)
            val minorFlow = variantsUseCase.getMinorVariants(root)
            val overprintFlow = variantsUseCase.getOverprintVariants(root)
            assertNotNull(majorFlow)
            assertNotNull(minorFlow)
            assertNotNull(overprintFlow)
        }

    @Test
    fun testGetVariants_polymorphicVariantType() =
        runTest(testDispatcher) {
            val root =
                createItem("root").copy(
                    dataSourceId = DataSourceId("src1"),
                    dataSourceItemId = "rootRef",
                )
            for (type in org.edranor.omnix.feature.catalog.domain.VariantType.entries) {
                val flow = variantsUseCase.getVariants(type, root)
                assertNotNull(flow, "Flow for $type should not be null")
                val items = flow.first()
                assertEquals(2, items.size)
            }
        }
}
