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

package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepositoryImpl
import org.edranor.omnix.feature.catalog.data.TagRepository
import org.edranor.omnix.feature.catalog.data.VariantsRepository
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository as ImageRepositoryInterface
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository as ReferenceItemsRepositoryInterface
import org.edranor.omnix.feature.catalog.domain.repository.TagRepository as TagRepositoryInterface
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository as VariantsRepositoryInterface

/**
 * A decorator that implements ONLY [ReferenceItemsRepositoryInterface], intentionally omitting
 * [ImageRepositoryInterface], [VariantsRepositoryInterface], and [TagRepositoryInterface]
 * to simulate pure segregated consumption.
 */
private class PureReferenceItemsRepository(
    private val delegate: ReferenceItemsRepositoryImpl,
) : ReferenceItemsRepositoryInterface by delegate

class SegregatedRepositoryViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var database: OmnixDatabase
    private lateinit var impl: ReferenceItemsRepositoryImpl
    private lateinit var pureRepo: ReferenceItemsRepositoryInterface
    private lateinit var imageRepo: ImageRepositoryInterface
    private lateinit var variantsRepo: VariantsRepositoryInterface
    private lateinit var tagRepo: TagRepositoryInterface
    private lateinit var categoriesRepo: CategoriesRepository
    private lateinit var dataSourcesRepo: DataSourcesRepository
    private lateinit var settingsRepo: org.edranor.omnix.domain.repository.SettingsRepository
    private lateinit var coreSchemaManager: CoreSchemaManager

    @BeforeTest
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        imageRepo = ImageRepository(database, testDispatcher)
        variantsRepo = VariantsRepository(database, normalizer = org.edranor.omnix.importer.ColnectVariantNormalizer(), dispatcher = testDispatcher)
        tagRepo = TagRepository(database, testDispatcher)
        impl = ReferenceItemsRepository(database, driver, testDispatcher)
        pureRepo = PureReferenceItemsRepository(impl)

        categoriesRepo = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        dataSourcesRepo = DataSourcesRepository(database, testDispatcher)
        settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(MapSettings())
        val dbSettingsRepo = org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher)
        coreSchemaManager = CoreSchemaManager(dbSettingsRepo, settingsRepo)
    }

    @AfterTest
    fun tearDown() {
        testScope.cancel()
    }

    @Test
    fun testPureReferenceItemsRepository_doesNotImplementSubInterfaces() {
        // Confirms that our test double genuinely does not implement segregated interfaces
        assertNull(pureRepo as? ImageRepositoryInterface)
        assertNull(pureRepo as? VariantsRepositoryInterface)
        assertNull(pureRepo as? TagRepositoryInterface)
        assertNull(impl as? ImageRepositoryInterface)
        assertNull(impl as? VariantsRepositoryInterface)
        assertNull(impl as? TagRepositoryInterface)
    }

    @Test
    fun testCatalogViewModel_withSegregatedRepositories_loadsImageBlobAndVariants() =
        testScope.runTest {
            val viewModel =
                CatalogViewModel(
                    repository = pureRepo,
                    categoriesRepository = categoriesRepo,
                    settingsRepository = settingsRepo,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager = coreSchemaManager,
                    variantsRepository = variantsRepo,
                    imageRepository = imageRepo,
                )

            // Seed an image record directly through segregated image repository
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "item1", category_id = "cat1", country_id = null, title = "Stamp 1",
                issue_year = 2020, issue_date = null, issue_date_num = null, face_value = null,
                face_value_num = null, denomination_id = null, data_source_id = "src1",
                data_source_item_id = "ds1", details = "{}",
            )
            imageRepo.insertImage(
                itemId = "item1",
                imageData = byteArrayOf(10, 20, 30),
                isPrimary = true,
                sortOrder = 1,
            )
            val imgRecord = imageRepo.getImagesForReferenceItem("item1").first().first()

            // CatalogViewModel should successfully load the blob via segregated imageRepository
            val loadedBytes = viewModel.loadImageBlob(imgRecord.id)
            assertNotNull(loadedBytes)
            assertEquals(3, loadedBytes.size)
            assertEquals(10.toByte(), loadedBytes[0])

            viewModel.viewModelScope.cancel()
        }

    @Test
    fun testItemDetailsViewModel_withSegregatedRepositories_instantiatesAndLoadsSuccessfully() =
        testScope.runTest {
            val viewModel =
                ItemDetailsViewModel(
                    referenceItemsRepository = pureRepo,
                    categoriesRepository = categoriesRepo,
                    dataSourcesRepository = dataSourcesRepo,
                    coreSchemaManager = coreSchemaManager,
                    imageRepository = imageRepo,
                    tagRepository = tagRepo,
                    variantsRepository = variantsRepo,
                )

            // Initial load intent should run without ClassCastException
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("non_existent"))
            testScheduler.advanceUntilIdle()

            val state = viewModel.state.value
            assertNull(state.item)

            viewModel.viewModelScope.cancel()
        }
}
