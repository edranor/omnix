@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.inventory.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationIntent
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.ConditionsRepository
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryAllocationDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var conditionsRepository: ConditionsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var viewModel: InventoryAllocationViewModel

    @Before
    fun setupStaticColumns() {
        TableColumn.availableStaticColumns =
            listOf(
                TableColumn.CoreDetail("image", "Image"),
                TableColumn.CoreDetail("title", "Title"),
                TableColumn.CoreDetail("country", "Country"),
                TableColumn.CoreDetail("catalog_code", "Catalog"),
            )
    }

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        inventoryRepository = InventoryRepository(database, testDispatcher)
        conditionsRepository = ConditionsRepository(database, testDispatcher)
        categoriesRepository =
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                null,
                testDispatcher,
            )
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)

        viewModel =
            InventoryAllocationViewModel(
                inventoryRepository = inventoryRepository,
                conditionsRepository = conditionsRepository,
                referenceItemsRepository = referenceItemsRepository,
                categoriesRepository = categoriesRepository,
            )
    }

    @After
    fun teardown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInventoryAllocationDialog_filtersCoreFieldsAndRendersCustomFields() =
        runTest {
            // Category with core fields AND custom fields in inventory_schema_definition
            val invSchemaJson =
                """
                [
                    {"name":"Condition","label":"Condition","core_mapping":"condition"},
                    {"name":"Location","label":"Location","core_mapping":"location"},
                    {"name":"Quantity","label":"Quantity","core_mapping":"quantity"},
                    {"name":"Inventory Status","label":"Status","core_mapping":"inventory_status"},
                    {"name":"Purchase Price","label":"Purchase Price","core_mapping":"purchase_price"},
                    {"name":"Acquisition Date","label":"Acquisition Date","core_mapping":"acquisition_date"},
                    {"name":"Notes","label":"Notes","core_mapping":"notes"},
                    {"name":"Centering","label":"Centering Grade"}
                ]
                """.trimIndent()

            database.collectiblesQueries.insertCategory("cat_stamps", "STP", "Stamps", "[]", invSchemaJson, null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_1",
                    categoryId = CategoryId("cat_stamps"),
                    title = "Test Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_1"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_1",
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Custom dynamic field should be displayed
            composeTestRule.onNodeWithText("Centering Grade").assertIsDisplayed()

            // Dynamic "Notes" field should be displayed
            composeTestRule.onNodeWithText("Notes").assertIsDisplayed()

            // Verify core fields like "Purchase Price", "Quantity" are not duplicated
            composeTestRule.onAllNodesWithText("Purchase Price").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Quantity").assertCountEquals(1)
        }

    @Test
    fun testInventoryAllocationDialog_ownedRequiresLocation_disablesSaveInitially() =
        runTest {
            val invSchemaJson = "[]"
            database.collectiblesQueries.insertCategory("cat_stamps", "STP", "Stamps", "[]", invSchemaJson, null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_owned",
                    categoryId = CategoryId("cat_stamps"),
                    title = "Owned Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_owned"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_owned",
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Location is required for OWNED items
            composeTestRule.onNodeWithText("Location *").assertIsDisplayed()
            composeTestRule.onNodeWithText("Location is required").assertIsDisplayed()

            // Save button must be disabled because no location is selected
            composeTestRule.onNodeWithText("Save").assertIsNotEnabled()
        }

    @Test
    fun testInventoryAllocationDialog_wantedDoesNotRequireLocation_saveIsEnabled() =
        runTest {
            val invSchemaJson = "[]"
            database.collectiblesQueries.insertCategory("cat_stamps", "STP", "Stamps", "[]", invSchemaJson, null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_wanted",
                    categoryId = CategoryId("cat_stamps"),
                    title = "Wanted Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_wanted"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_wanted",
                        initialStatus = InventoryStatus.WANTED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Location field should not even be required or shown for WANTED
            composeTestRule.onAllNodesWithText("Location *").assertCountEquals(0)

            // Save button must be enabled
            composeTestRule.onNodeWithText("Save").assertIsEnabled()
        }

    @Test
    fun testInventoryAllocationDialog_invalidQuantity_disablesSave() =
        runTest {
            val invSchemaJson = "[]"
            database.collectiblesQueries.insertCategory("cat_stamps", "STP", "Stamps", "[]", invSchemaJson, null)
            database.collectiblesQueries.insertLocation("loc_album", "cat_stamps", null, "Album", "Album A")
            val refItem =
                ReferenceItemModel(
                    id = "ref_qty",
                    categoryId = CategoryId("cat_stamps"),
                    title = "Stamp with Qty",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_qty"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_qty",
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Select a location first
            composeTestRule.onNodeWithText("Select Location").performClick()
            composeTestRule.onNodeWithText("Album A").performClick()

            // Save should now be enabled with default quantity 1
            composeTestRule.onNodeWithText("Save").assertIsEnabled()

            // Clear quantity and enter 0
            composeTestRule.onNodeWithText("1").performTextClearance()
            composeTestRule.onNodeWithText("Quantity").performTextInput("0")

            // Error message should be shown and Save disabled
            composeTestRule.onNodeWithText("Quantity must be greater than 0").assertIsDisplayed()
            composeTestRule.onNodeWithText("Save").assertIsNotEnabled()
        }

    @Test
    fun testInventoryAllocationDialog_statusSwitchFromWantedToOwned_showsLocationFieldAndDisablesSaveUntilSelected() =
        runTest {
            val invSchemaJson = "[]"
            database.collectiblesQueries.insertCategory("cat_stamps", "STP", "Stamps", "[]", invSchemaJson, null)
            database.collectiblesQueries.insertLocation("loc_album", "cat_stamps", null, "Album", "Album A")
            val refItem =
                ReferenceItemModel(
                    id = "ref_switch_to_owned",
                    categoryId = CategoryId("cat_stamps"),
                    title = "Switch To Owned Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_switch_to_owned"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_switch_to_owned",
                        initialStatus = InventoryStatus.WANTED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Initially WANTED: location not shown, Save enabled
            composeTestRule.onAllNodesWithText("Location *").assertCountEquals(0)
            composeTestRule.onNodeWithText("Save").assertIsEnabled()

            // Switch status to OWNED
            composeTestRule.onNodeWithText("Wanted").performClick()
            composeTestRule.onNodeWithText("Owned").performClick()

            // Now OWNED: location is required and Save is disabled
            composeTestRule.onNodeWithText("Location *").assertIsDisplayed()
            composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

            // Select a location
            composeTestRule.onNodeWithText("Select Location").performClick()
            composeTestRule.onNodeWithText("Album A").performClick()

            // Save should now be enabled
            composeTestRule.onNodeWithText("Save").assertIsEnabled()
        }

    @Test
    fun testInventoryAllocationDialog_statusSwitchFromOwnedToWanted_hidesLocationFieldAndEnablesSave() =
        runTest {
            val invSchemaJson = "[]"
            database.collectiblesQueries.insertCategory("cat_stamps", "STP", "Stamps", "[]", invSchemaJson, null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_switch_to_wanted",
                    categoryId = CategoryId("cat_stamps"),
                    title = "Switch To Wanted Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_switch_to_wanted"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_switch_to_wanted",
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Initially OWNED: location is required and Save is disabled
            composeTestRule.onNodeWithText("Location *").assertIsDisplayed()
            composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

            // Switch status to WANTED
            composeTestRule.onNodeWithText("Owned").performClick()
            composeTestRule.onNodeWithText("Wanted").performClick()

            // Now WANTED: location is hidden and Save is enabled
            composeTestRule.onAllNodesWithText("Location *").assertCountEquals(0)
            composeTestRule.onNodeWithText("Save").assertIsEnabled()
        }

    @Test
    fun testInventoryAllocationDialog_statusSwitchToSoldAndTraded_showsDispositionFieldsAndAllowsSaveWithoutLocation() =
        runTest {
            val invSchemaJson = "[]"
            database.collectiblesQueries.insertCategory("cat_stamps", "STP", "Stamps", "[]", invSchemaJson, null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_switch_to_sold",
                    categoryId = CategoryId("cat_stamps"),
                    title = "Switch To Sold Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_switch_to_sold"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_switch_to_sold",
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Initially OWNED: location is required, Save disabled
            composeTestRule.onNodeWithText("Location *").assertIsDisplayed()
            composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

            // Switch to SOLD
            composeTestRule.onNodeWithText("Owned").performClick()
            composeTestRule.onNodeWithText("Sold").performClick()

            // Disposed items don't require location; Save should be enabled
            composeTestRule.onAllNodesWithText("Location (Optional)").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Sale Disposition").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Sold Price").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Sold Date (YYYY-MM-DD)").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Buyer / Disposition Notes").assertCountEquals(1)
            composeTestRule.onNodeWithText("Save").assertIsEnabled()

            // Switch to TRADED
            composeTestRule.onNodeWithText("Sold").performClick()
            composeTestRule.onNodeWithText("Traded").performClick()

            composeTestRule.onAllNodesWithText("Trade Disposition").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Trade Credit / Realized Value").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Trade Date (YYYY-MM-DD)").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Trade Details / Counterparty").assertCountEquals(1)
            composeTestRule.onNodeWithText("Save").assertIsEnabled()
        }

    @Test
    fun testInventoryAllocationDialog_gainLossBadgesDisplayCorrectly() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_gainloss", "GL", "GainLoss Cat", "[]", "[]", null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_gainloss_test",
                    categoryId = CategoryId("cat_gainloss"),
                    title = "Gain Loss Test Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_gainloss_test"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_gainloss_test",
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Enter purchase price and current value
            composeTestRule.onNodeWithText("Purchase Price").performTextInput("100")
            composeTestRule.onNodeWithText("Current Value").performTextInput("150")

            // Unrealized gain badge should appear (+50.0)
            composeTestRule.onAllNodesWithText("Unrealized Gain / Loss:").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("+50.0").assertCountEquals(1)

            // Switch to SOLD
            composeTestRule.onNodeWithText("Owned").performClick()
            composeTestRule.onNodeWithText("Sold").performClick()

            // Enter sold price
            composeTestRule.onNodeWithText("Sold Price").performTextInput("180")

            // Realized gain badge should appear (+80.0)
            composeTestRule.onAllNodesWithText("Realized Gain / Loss:").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("+80.0").assertCountEquals(1)
        }
}
