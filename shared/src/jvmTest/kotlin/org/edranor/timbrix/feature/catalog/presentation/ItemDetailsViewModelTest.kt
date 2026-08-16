package org.edranor.timbrix.feature.catalog.presentation

import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailsViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: TimbrixDatabase
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var dataSourcesRepository: DataSourcesRepository
    private lateinit var viewModel: ItemDetailsViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository = CategoriesRepository(database, testDispatcher)
        dataSourcesRepository = DataSourcesRepository(database, testDispatcher)

        viewModel =
            ItemDetailsViewModel(
                referenceItemsRepository = referenceItemsRepository,
                categoriesRepository = categoriesRepository,
                dataSourcesRepository = dataSourcesRepository,
            )
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testLoadItem() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "Category 1", "[]", null)

            val item =
                ReferenceItemModel(
                    id = "item1",
                    categoryId = "cat1",
                    countryId = null,
                    countryName = null,
                    countryShortName = null,
                    title = "Item 1",
                    issueYear = 2020,
                    faceValueNum = null,
                    denominationId = null,
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    sourceId = null,
                    sourceRef = null,
                    majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null,
                    minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null,
                    overprintRootSourceId = null,
                    overprintRootSourceRef = null,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = kotlinx.serialization.json.buildJsonObject {},
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.loadItem("item1")
            advanceUntilIdle()

            val loadedItem = viewModel.item.first { it != null }
            assertNotNull(loadedItem)
            assertEquals("item1", loadedItem.id)
            assertEquals("Item 1", loadedItem.title)
        }

    @Test
    fun testToggleTag() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "Category 1", "[]", null)

            val item =
                ReferenceItemModel(
                    id = "item1",
                    categoryId = "cat1",
                    countryId = null,
                    countryName = null,
                    countryShortName = null,
                    title = "Item 1",
                    issueYear = 2020,
                    faceValueNum = null,
                    denominationId = null,
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    sourceId = null,
                    sourceRef = null,
                    majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null,
                    minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null,
                    overprintRootSourceId = null,
                    overprintRootSourceRef = null,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = kotlinx.serialization.json.buildJsonObject {},
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.loadItem("item1")
            advanceUntilIdle()

            // Toggle to add tag2
            viewModel.toggleTag("tag2", true)
            advanceUntilIdle()

            var updatedItem =
                viewModel.item.first {
                    val tags =
                        it?.details?.get("Themes")?.let {
                                t ->
                            if (t is kotlinx.serialization.json.JsonPrimitive) t.content else t.toString().replace("\"", "")
                        } ?: ""
                    tags.contains("tag2")
                }
            assertNotNull(updatedItem)
            var tagsStr =
                updatedItem.details["Themes"]?.let {
                        t ->
                    if (t is kotlinx.serialization.json.JsonPrimitive) t.content else t.toString().replace("\"", "")
                } ?: ""
            assertTrue(tagsStr.contains("tag2"))

            // Toggle to remove tag2
            viewModel.toggleTag("tag2", false)
            advanceUntilIdle()

            updatedItem =
                viewModel.item.first {
                    val tags =
                        it?.details?.get("Themes")?.let {
                                t ->
                            if (t is kotlinx.serialization.json.JsonPrimitive) t.content else t.toString().replace("\"", "")
                        } ?: ""
                    !tags.contains("tag2")
                }
            assertNotNull(updatedItem)
            tagsStr = updatedItem.details["Themes"]?.let {
                    t ->
                if (t is kotlinx.serialization.json.JsonPrimitive) t.content else t.toString().replace("\"", "")
            } ?: ""
            assertFalse(tagsStr.contains("tag2"))
        }
}
