@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.inventory.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryLayoutViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.ConditionsRepository
import org.edranor.omnix.ui.components.table.LayoutMode
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryListScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var coreSchemaManager: CoreSchemaManager
    private lateinit var listViewModel: InventoryListViewModel
    private lateinit var layoutViewModel: InventoryLayoutViewModel

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        settingsRepository = SettingsRepository(MapSettings())
        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        inventoryRepository = InventoryRepository(database, testDispatcher, driver = driver)
        coreSchemaManager = CoreSchemaManager(databaseSettingsRepository, settingsRepository)

        listViewModel =
            InventoryListViewModel(
                repository = inventoryRepository,
                categoriesRepository = categoriesRepository,
                referenceItemsRepository = referenceItemsRepository,
                exporter = null,
                coreSchemaManager = coreSchemaManager,
                settingsRepository = settingsRepository,
            )

        layoutViewModel =
            InventoryLayoutViewModel(
                settingsRepository = settingsRepository,
                databaseSettingsRepository = databaseSettingsRepository,
                repository = referenceItemsRepository,
                categoriesRepository = categoriesRepository,
                coreSchemaManager = coreSchemaManager,
            )
    }

    @After
    fun teardown() {
        listViewModel.viewModelScope.cancel()
        layoutViewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInventoryListScreen_openCategorySchemaEditorFlow() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()

            val cat = categoriesRepository.getAllCategories().first().first()
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            layoutViewModel.setActiveCategory(cat.id)
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }

            // 1. Open table layout settings panel
            composeTestRule.onNodeWithContentDescription("Table Layout Settings").performClick()
            composeTestRule.waitForIdle()

            // 2. Click "<>" ("Open Custom Fields Editor") button
            composeTestRule.onNodeWithContentDescription("Open Custom Fields Editor").performClick()
            composeTestRule.waitForIdle()

            // 3. Verify Schema Editor dialog is displayed
            composeTestRule.onNodeWithText("Custom Fields Editor").assertIsDisplayed()

            // 4. Click "Add Field"
            composeTestRule.onNodeWithContentDescription("Add Field").performClick()
            composeTestRule.waitForIdle()

            // 5. Enter custom field name and click "Add"
            composeTestRule.onNodeWithText("Field Name").performTextInput("Watermark")
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Add").performClick()
            composeTestRule.waitForIdle()

            // 6. Close the Schema Editor dialog
            composeTestRule.onNodeWithContentDescription("Close Schema").performClick()
            composeTestRule.waitForIdle()

            // 7. Verify returned back to column settings panel
            composeTestRule.onNodeWithContentDescription("Open Custom Fields Editor").assertIsDisplayed()

            // 8. Verify the new field is now in the layout view model's available columns
            assertTrue(layoutViewModel.state.value.allColumns.any { it.id == "Watermark" || it.id == "watermark" })
        }

    @Test
    fun testInventoryListScreen_clickingItemOpensInventoryAllocationDialog() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()

            val cat = categoriesRepository.getAllCategories().first().first()
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            layoutViewModel.setActiveCategory(cat.id)
            layoutViewModel.layoutManager.setLayoutMode(LayoutMode.GALLERY)
            layoutViewModel.layoutManager.setGalleryCaptionFieldId("Title")
            advanceUntilIdle()

            val refItem =
                ReferenceItemModel(
                    id = "ref_101",
                    categoryId = CategoryId(cat.id),
                    title = "Inverted Jenny",
                    catalogCode = "C3a",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)

            val invItem =
                InventoryItemModel(
                    id = "inv_101",
                    referenceItemId = "ref_101",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    acquisitionDate = "2026-01-01",
                    financialDetails = FinancialDetails(purchasePrice = 12500.0),
                )
            inventoryRepository.insertInventoryItem(invItem)
            listViewModel.processIntent(InventoryListViewModel.Intent.Refresh)
            advanceUntilIdle()

            var viewedCatalogItemId: String? = null

            val conditionsRepository = ConditionsRepository(database, UnconfinedTestDispatcher())
            val allocationViewModel =
                InventoryAllocationViewModel(
                    inventoryRepository = inventoryRepository,
                    conditionsRepository = conditionsRepository,
                    referenceItemsRepository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                )

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = { id -> viewedCatalogItemId = id },
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                        allocationViewModel = allocationViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            // 1. In Gallery mode, clicking the item should open the InventoryAllocationDialog
            composeTestRule.onNodeWithText("Inverted Jenny", useUnmergedTree = true).performClick()
            composeTestRule.mainClock.advanceTimeBy(1000)
            composeTestRule.waitForIdle()

            // 2. Verify "Edit Inventory Item" dialog is shown
            composeTestRule.onNodeWithText("Edit Inventory Item").assertIsDisplayed()

            // 3. Verify "View Catalog Item" button is shown and functional
            composeTestRule.onNodeWithText("View Catalog Item").assertIsDisplayed().performClick()
            composeTestRule.waitForIdle()

            // 4. Verify onViewItem was called with reference item ID
            assertEquals("ref_101", viewedCatalogItemId)
        }

    @Test
    fun testInventoryListScreen_wantedItemHasTransferToOwnedAction() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()

            val cat = categoriesRepository.getAllCategories().first().first()
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            layoutViewModel.setActiveCategory(cat.id)
            layoutViewModel.layoutManager.setLayoutMode(LayoutMode.TABLE)
            advanceUntilIdle()

            val refItem =
                ReferenceItemModel(
                    id = "ref_wanted_item",
                    categoryId = CategoryId(cat.id),
                    title = "Wanted Penny Black",
                    catalogCode = "SG1",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)

            database.collectiblesQueries.insertLocation("loc_album", cat.id, null, "Album", "Main Album")
            val invItem =
                InventoryItemModel(
                    id = "inv_wanted_item",
                    referenceItemId = "ref_wanted_item",
                    conditionId = null,
                    status = InventoryStatus.WANTED,
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(purchasePrice = 500.0),
                )
            inventoryRepository.insertInventoryItem(invItem)
            listViewModel.processIntent(InventoryListViewModel.Intent.Refresh)
            advanceUntilIdle()

            val conditionsRepository = ConditionsRepository(database, UnconfinedTestDispatcher())
            val allocationViewModel =
                InventoryAllocationViewModel(
                    inventoryRepository = inventoryRepository,
                    conditionsRepository = conditionsRepository,
                    referenceItemsRepository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                )

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                        allocationViewModel = allocationViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            // Open the context menu on the row
            composeTestRule.onAllNodesWithContentDescription("More options")[0].performClick()
            composeTestRule.waitForIdle()

            // "Transfer to Owned" should be visible
            composeTestRule.onNodeWithText("Transfer to Owned").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(1000)
            composeTestRule.waitForIdle()

            // Verify dialog opened with status OWNED and location required
            composeTestRule.onNodeWithText("Edit Inventory Item").assertIsDisplayed()
            composeTestRule.onAllNodesWithText("Owned")[1].assertIsDisplayed()
            composeTestRule.onNodeWithText("Location *").assertIsDisplayed()

            // Select a location and save
            composeTestRule.onNodeWithText("Select Location").performClick()
            composeTestRule.onNodeWithText("Main Album").performClick()
            composeTestRule.onNodeWithText("Save").performClick()
            composeTestRule.mainClock.advanceTimeBy(1000)
            composeTestRule.waitForIdle()

            // Verify item was updated to OWNED with location in the repository
            val updatedItem = inventoryRepository.getInventoryItemById("inv_wanted_item").first()
            assertEquals(InventoryStatus.OWNED, updatedItem?.status)
            assertEquals(1, updatedItem?.locationQuantities?.size)
            assertEquals("loc_album", updatedItem?.locationQuantities?.get(0)?.locationId)
        }

    @Test
    fun testInventoryListScreen_displaysStatusBarWithDatabaseAndCounts() =
        runTest {
            settingsRepository.updateActiveDatabaseName("test_db.db")
            categoriesRepository.addCategory(code = "coins", name = "Coins", schemaDefinition = "[]", defaultCatalogId = null)
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = "[]", defaultCatalogId = null)
            advanceUntilIdle()

            val cat = categoriesRepository.getAllCategories().first().first()
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            layoutViewModel.setActiveCategory(cat.id)

            // Add reference item and inventory item
            val refItem =
                ReferenceItemModel(
                    id = "ref_coin_1",
                    title = "Gold Sovereign",
                    categoryId = CategoryId(cat.id),
                    catalogCode = "KM-1",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            val invItem =
                InventoryItemModel(
                    id = "inv_coin_1",
                    referenceItemId = "ref_coin_1",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(invItem)
            listViewModel.processIntent(InventoryListViewModel.Intent.Refresh)
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            // Verify status bar displays the database name and category
            composeTestRule.onNodeWithText("Database:test_db").assertIsDisplayed()
            composeTestRule.onAllNodesWithText("Coins")[1].assertIsDisplayed()
            // Verify total item count in status bar
            composeTestRule.onNodeWithText("Total: 1").assertIsDisplayed()
        }

    @Test
    fun testInventoryListScreen_topBarExtensionMenu_displaysExportAndBulkOptions() =
        runTest {
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = "[]", defaultCatalogId = null)
            advanceUntilIdle()

            val cat = categoriesRepository.getAllCategories().first().first()
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            layoutViewModel.setActiveCategory(cat.id)

            val refItem =
                ReferenceItemModel(
                    id = "ref_bulk_menu_1",
                    title = "Penny Black",
                    categoryId = CategoryId(cat.id),
                    catalogCode = "SG-1",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            val invItem =
                InventoryItemModel(
                    id = "inv_bulk_menu_1",
                    referenceItemId = "ref_bulk_menu_1",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(invItem)
            listViewModel.processIntent(InventoryListViewModel.Intent.Refresh)
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            // Click the top bar "More options" button
            val moreButtons = composeTestRule.onAllNodesWithContentDescription("More options")
            moreButtons[moreButtons.fetchSemanticsNodes().size - 1].performClick()
            composeTestRule.waitForIdle()

            // Verify redundant export options are removed and bulk options are displayed
            composeTestRule.onNodeWithText("Export to CSV").assertDoesNotExist()
            composeTestRule.onNodeWithText("Export to HTML").assertDoesNotExist()
            composeTestRule.onNodeWithText("Export to Markdown").assertDoesNotExist()
            composeTestRule.onNodeWithText("Bulk Change Status...").assertIsDisplayed()
            composeTestRule.onNodeWithText("Bulk Transfer Location...").assertIsDisplayed()
            composeTestRule.onNodeWithText("Bulk Add to Page Set...").assertIsDisplayed()
            composeTestRule.onNodeWithText("Remove All Matching Items...").assertIsDisplayed()
        }

    @Test
    fun testInventoryListScreen_contextMenuDynamicDeleteLabel() =
        runTest {
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = "[]", defaultCatalogId = null)
            advanceUntilIdle()

            val cat = categoriesRepository.getAllCategories().first().first()
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            layoutViewModel.setActiveCategory(cat.id)

            val refItem =
                ReferenceItemModel(
                    id = "ref_del_label_1",
                    title = "Two Pence Blue",
                    categoryId = CategoryId(cat.id),
                    catalogCode = "SG-2",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            val invItem =
                InventoryItemModel(
                    id = "inv_del_label_1",
                    referenceItemId = "ref_del_label_1",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(invItem)
            listViewModel.processIntent(InventoryListViewModel.Intent.Refresh)
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            // Click the row context menu button (index 0)
            composeTestRule.onAllNodesWithContentDescription("More options")[0].performClick()
            composeTestRule.waitForIdle()

            // Verify "Remove from Inventory" is displayed for OWNED item
            composeTestRule.onNodeWithText("Remove from Inventory").assertIsDisplayed()
        }

    @Test
    fun testInventoryListScreen_contextMenuDynamicDeleteLabel_wantedItem_showsRemoveFromWishlist() =
        runTest {
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = "[]", defaultCatalogId = null)
            advanceUntilIdle()

            val cat = categoriesRepository.getAllCategories().first().first()
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            layoutViewModel.setActiveCategory(cat.id)

            val refItem =
                ReferenceItemModel(
                    id = "ref_del_label_wanted",
                    title = "Inverted Jenny",
                    categoryId = CategoryId(cat.id),
                    catalogCode = "C3a",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            val invItem =
                InventoryItemModel(
                    id = "inv_del_label_wanted",
                    referenceItemId = "ref_del_label_wanted",
                    conditionId = null,
                    status = InventoryStatus.WANTED,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(invItem)
            listViewModel.processIntent(InventoryListViewModel.Intent.Refresh)
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            composeTestRule.onAllNodesWithContentDescription("More options")[0].performClick()
            composeTestRule.waitForIdle()

            // Verify "Remove from Wishlist" is displayed for WANTED item
            composeTestRule.onNodeWithText("Remove from Wishlist").assertIsDisplayed()
        }

    @Test
    fun testInventoryListScreen_contextMenuDynamicDeleteLabel_soldItem_showsRemoveFromInventory() =
        runTest {
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = "[]", defaultCatalogId = null)
            advanceUntilIdle()

            val cat = categoriesRepository.getAllCategories().first().first()
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            layoutViewModel.setActiveCategory(cat.id)

            val refItem =
                ReferenceItemModel(
                    id = "ref_del_label_sold",
                    title = "Treskilling Yellow",
                    categoryId = CategoryId(cat.id),
                    catalogCode = "SE-1",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            val invItem =
                InventoryItemModel(
                    id = "inv_del_label_sold",
                    referenceItemId = "ref_del_label_sold",
                    conditionId = null,
                    status = InventoryStatus.SOLD,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(invItem)
            listViewModel.processIntent(InventoryListViewModel.Intent.Refresh)
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            composeTestRule.onAllNodesWithContentDescription("More options")[0].performClick()
            composeTestRule.waitForIdle()

            // Verify "Remove from Inventory" is displayed for SOLD item
            composeTestRule.onNodeWithText("Remove from Inventory").assertIsDisplayed()
        }

    @Test
    fun testInventoryListScreen_initialSearchAndCategoryApplied() =
        runTest {
            categoriesRepository.addCategory("Initial Cat", "[]", null)
            advanceUntilIdle()
            val cat = categoriesRepository.getAllCategories().first().first()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        initialSearchQuery = "test-query-search",
                        initialCategoryId = cat.id,
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            assertEquals("test-query-search", listViewModel.state.value.searchQuery)
            assertEquals(cat.id, listViewModel.state.value.activeCategoryId)
            composeTestRule.onNodeWithContentDescription("Close search bar").assertDoesNotExist()

            // Toggle search bar open via top app bar icon
            composeTestRule.onNodeWithContentDescription("Toggle Search Bar").performClick()
            composeTestRule.waitForIdle()

            // Verify search bar has Clear search (filter off icon) and Close search bar (X icon)
            composeTestRule.onNodeWithContentDescription("Clear search").assertIsDisplayed()
            composeTestRule.onNodeWithContentDescription("Close search bar").assertIsDisplayed()

            // Clicking Close search bar closes the search bar
            composeTestRule.onNodeWithContentDescription("Close search bar").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithContentDescription("Close search bar").assertDoesNotExist()
        }

    @Test
    fun testInventoryListScreen_onBackNull_displaysMenuIcon() =
        runTest {
            var drawerOpened = false
            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = { drawerOpened = true },
                        onViewItem = {},
                        onBack = null,
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithContentDescription("Menu").assertIsDisplayed().performClick()
            composeTestRule.waitForIdle()

            assertTrue(drawerOpened)
        }

    @Test
    fun testInventoryListScreen_onBackProvided_displaysBackIcon() =
        runTest {
            var backClicked = false
            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        onBack = { backClicked = true },
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed().performClick()
            composeTestRule.waitForIdle()

            assertTrue(backClicked)
        }

    @Test
    fun testInventoryListScreen_typingInSearchBarKeepsFocus() =
        runTest {
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = "[]", defaultCatalogId = null)
            advanceUntilIdle()
            val cat = categoriesRepository.getAllCategories().first().first()
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            layoutViewModel.setActiveCategory(cat.id)

            // Add 1 item
            val refItem =
                ReferenceItemModel(
                    id = "ref1",
                    title = "Penny Black",
                    categoryId = CategoryId(cat.id),
                    catalogCode = "SG1",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            val invItem = InventoryItemModel("inv1", "ref1", null, InventoryStatus.OWNED, "{}")
            inventoryRepository.insertInventoryItem(invItem)
            listViewModel.processIntent(InventoryListViewModel.Intent.Refresh)
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()

            // Open search bar
            composeTestRule.onNodeWithContentDescription("Toggle Search Bar").performClick()
            composeTestRule.waitForIdle()

            // Switch to raw text mode
            composeTestRule.onNodeWithContentDescription("Toggle Search Mode").performClick()
            composeTestRule.waitForIdle()

            // Find search text field
            val searchTextFieldMatcher = hasSetTextAction() and !hasText("Filter", substring = true)
            val textField = composeTestRule.onNode(searchTextFieldMatcher)
            textField.performClick()
            textField.assertIsFocused()
            textField.performTextInput("P")
            composeTestRule.waitForIdle()
            // Check focus after first keystroke
            composeTestRule.onNode(searchTextFieldMatcher).assertIsFocused()
            composeTestRule.onNode(searchTextFieldMatcher).performTextInput("e")
            composeTestRule.waitForIdle()
            composeTestRule.onNode(searchTextFieldMatcher).assertIsFocused()
        }

    @Test
    fun testInventoryListScreen_viewInInventoryById_clearsStaleSidebarFiltersAndFindsItem() =
        runTest {
            categoriesRepository.addCategory(code = "coins", name = "Coins", schemaDefinition = "[]", defaultCatalogId = null)
            advanceUntilIdle()
            val cat = categoriesRepository.getAllCategories().first().first()

            database.collectiblesQueries.insertCountry("country_us", "United States", "US", null)
            database.collectiblesQueries.insertCountry("country_bg", "Bulgaria", "BG", null)

            val refItem =
                ReferenceItemModel(
                    id = "ref-bg-1962",
                    title = "1 Stotinka",
                    categoryId = CategoryId(cat.id),
                    countryId = org.edranor.omnix.feature.catalog.domain.CountryId("country_bg"),
                    issueYear = 1962,
                    catalogCode = "WCC: km59",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            val invItem = InventoryItemModel("inv-bg-1962-1", "ref-bg-1962", null, InventoryStatus.OWNED, "{}")
            inventoryRepository.insertInventoryItem(invItem)

            // Simulate user previously browsing a different country in the same category
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            listViewModel.selectCountry(
                org.edranor.omnix.feature.referencedata.domain.CountryModel(
                    id = "country_us",
                    code = "US",
                    name = "United States",
                ),
            )
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        initialSearchQuery = "id:\"inv-bg-1962-1\"",
                        initialCategoryId = cat.id,
                        clearThemeFilter = true,
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()
            advanceUntilIdle()
            composeTestRule.waitForIdle()

            assertEquals("id:\"inv-bg-1962-1\"", listViewModel.state.value.searchQuery)
            assertEquals(null, listViewModel.state.value.selectedCountryId)
            assertEquals(null, listViewModel.state.value.selectedThemeId)
            composeTestRule.onNodeWithText("No inventory items found.").assertDoesNotExist()
            composeTestRule.onNodeWithText("1 Stotinka", substring = true).assertIsDisplayed()
        }

    @Test
    fun testInventoryListScreen_switchingNormallyAfterViewByIdClearsIdFilterAndShowsNewlyAddedItems() =
        runTest {
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = "[]", defaultCatalogId = null)
            advanceUntilIdle()
            val cat = categoriesRepository.getAllCategories().first().first()

            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "ref-gb-461",
                    title = "KGVI Coronation",
                    categoryId = CategoryId(cat.id),
                    catalogCode = "GB 461",
                    details = emptyMap(),
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "ref-gb-462",
                    title = "KGVI Halfpenny",
                    categoryId = CategoryId(cat.id),
                    catalogCode = "GB 462",
                    details = emptyMap(),
                ),
            )
            inventoryRepository.insertInventoryItem(
                InventoryItemModel("inv-gb-461", "ref-gb-461", null, InventoryStatus.OWNED, "{}"),
            )

            // Simulate prior "View in Inventory" jump leaving an exact-ID search filter in the ViewModel
            listViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            layoutViewModel.setActiveCategory(cat.id)
            layoutViewModel.layoutManager.setLayoutMode(LayoutMode.GALLERY)
            layoutViewModel.layoutManager.setGalleryCaptionFieldId("Title")
            listViewModel.processIntent(InventoryListViewModel.Intent.SetSearchQuery("id:\"inv-gb-461\""))
            advanceUntilIdle()

            // Add a second item (as from catalog row menu) while not on Inventory screen
            inventoryRepository.insertInventoryItem(
                InventoryItemModel("inv-gb-462", "ref-gb-462", null, InventoryStatus.OWNED, "{}"),
            )

            // Switch to Inventory normally (initialSearchQuery = null, clearThemeFilter = true)
            composeTestRule.setContent {
                MaterialTheme {
                    InventoryListScreen(
                        onOpenDrawer = {},
                        onViewItem = {},
                        initialSearchQuery = null,
                        clearThemeFilter = true,
                        viewModel = listViewModel,
                        layoutViewModel = layoutViewModel,
                    )
                }
            }
            composeTestRule.waitForIdle()
            advanceUntilIdle()
            composeTestRule.waitForIdle()

            assertEquals("", listViewModel.state.value.searchQuery)
            assertEquals(setOf("inv-gb-461", "inv-gb-462"), listViewModel.items.value.map { it.id }.toSet())
            composeTestRule.onNodeWithText("No inventory items found.").assertDoesNotExist()
            composeTestRule.onNodeWithText("KGVI Coronation", substring = true, useUnmergedTree = true).assertIsDisplayed()
            composeTestRule.onNodeWithText("KGVI Halfpenny", substring = true, useUnmergedTree = true).assertIsDisplayed()
        }
}
