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
import org.edranor.omnix.feature.referencedata.data.CertificationServicesRepositoryImpl
import org.edranor.omnix.feature.referencedata.data.ConditionsRepository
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

        val certificationServicesRepository = CertificationServicesRepositoryImpl(database, testDispatcher)
        viewModel =
            InventoryAllocationViewModel(
                inventoryRepository = inventoryRepository,
                conditionsRepository = conditionsRepository,
                referenceItemsRepository = referenceItemsRepository,
                categoriesRepository = categoriesRepository,
                certificationServicesRepository = certificationServicesRepository,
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

            // Verify core field Quantity is not duplicated on Details tab
            composeTestRule.onAllNodesWithText("Quantity").assertCountEquals(1)

            // Switch to Financials tab to verify Purchase Price is not duplicated
            composeTestRule.onNodeWithText("Financials").performClick()
            composeTestRule.onAllNodesWithText("Purchase Price ($)").assertCountEquals(1)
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

            // Disposed items don't require location; Save should be enabled on Details tab
            composeTestRule.onAllNodesWithText("Location (Optional)").assertCountEquals(1)
            composeTestRule.onNodeWithText("Save").assertIsEnabled()

            // Switch to Financials tab to see disposition fields
            composeTestRule.onNodeWithText("Financials").performClick()
            composeTestRule.onAllNodesWithText("Sale Disposition").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Sold Price ($)").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Sold Date (YYYY-MM-DD)").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Sold To (Buyer)").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Buyer / Disposition Notes").assertCountEquals(1)
            composeTestRule.onNodeWithText("Save").assertIsEnabled()

            // Switch to TRADED
            composeTestRule.onNodeWithText("Details").performClick()
            composeTestRule.onNodeWithText("Sold").performClick()
            composeTestRule.onNodeWithText("Traded").performClick()

            // Switch back to Financials tab
            composeTestRule.onNodeWithText("Financials").performClick()
            composeTestRule.onAllNodesWithText("Trade Disposition").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Trade Credit / Realized Value ($)").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Trade Date (YYYY-MM-DD)").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Trade Details / Counterparty").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("Trade Notes").assertCountEquals(1)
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

            // Switch to Financials tab and enter purchase price
            composeTestRule.onNodeWithText("Financials").performClick()
            composeTestRule.onNodeWithText("Purchase Price ($)").performTextInput("100")

            // Switch to Valuation tab and enter resale / market value
            composeTestRule.onNodeWithText("Valuation").performClick()
            composeTestRule.onNodeWithText("Resale / Market Value ($)").performTextInput("150")
            composeTestRule.onAllNodesWithText("Replacement / Insurance Override ($)").assertCountEquals(1)

            // Unrealized gain badge should appear (+$50.00)
            composeTestRule.onAllNodesWithText("Unrealized Gain / Loss:").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("+$50.00").assertCountEquals(1)

            // Switch back to Details tab to change status to SOLD
            composeTestRule.onNodeWithText("Details").performClick()
            composeTestRule.onNodeWithText("Owned").performClick()
            composeTestRule.onNodeWithText("Sold").performClick()

            // Switch back to Financials tab
            composeTestRule.onNodeWithText("Financials").performClick()

            // Enter sold price
            composeTestRule.onNodeWithText("Sold Price ($)").performTextInput("180")

            // Realized gain badge should appear (+$80.00)
            composeTestRule.onAllNodesWithText("Realized Gain / Loss:").assertCountEquals(1)
            composeTestRule.onAllNodesWithText("+$80.00").assertCountEquals(1)
        }

    @Test
    fun testInventoryAllocationDialog_tabNavigationAndCertificationFields() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_cert", "CRT", "Cert Cat", "[]", "[]", null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_cert_test",
                    categoryId = CategoryId("cat_cert"),
                    title = "Cert Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_cert_test"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_cert_test",
                        initialStatus = InventoryStatus.WANTED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Tabs should all be displayed
            composeTestRule.onNodeWithText("Details").assertIsDisplayed()
            composeTestRule.onNodeWithText("Financials").assertIsDisplayed()
            composeTestRule.onNodeWithText("Certification").assertIsDisplayed()
            composeTestRule.onNodeWithText("Item Photos (0)").assertIsDisplayed()

            // Navigate to Certification tab
            composeTestRule.onNodeWithText("Certification").performClick()

            // Verify certification section fields
            composeTestRule.onNodeWithText("Certification Service").assertIsDisplayed()
            composeTestRule.onNodeWithText("Cert Number").assertIsDisplayed()
            composeTestRule.onNodeWithText("Grade (e.g. MS 70, Gem Mint 10)").assertIsDisplayed()
            composeTestRule.onNodeWithText("Online Verification URL").assertIsDisplayed()

            database.collectiblesQueries.insertCertificationService(
                "PSA",
                "Professional Sports Authenticator",
                null,
                "https://www.psacard.com",
                "https://www.psacard.com/cert/{certNumber}",
            )
            advanceUntilIdle()

            // Open dropdown and select PSA
            composeTestRule.onNodeWithText("Certification Service").performClick()
            composeTestRule.onNodeWithText("PSA").performClick()
            composeTestRule.onNodeWithText("Cert Number").performTextInput("12345678")
            composeTestRule.onNodeWithText("Grade (e.g. MS 70, Gem Mint 10)").performTextInput("Gem Mint 10")

            // Save should be enabled (since status is WANTED)
            composeTestRule.onNodeWithText("Save").assertIsEnabled()
            composeTestRule.onNodeWithText("Save").performClick()
            advanceUntilIdle()

            // Verify item was inserted with certification details
            val items = database.collectiblesQueries.getInventoryItemsForReferenceItem("ref_cert_test").executeAsList()
            kotlin.test.assertEquals(1, items.size)
            val insertedId = items.first().id
            val certRow = database.collectiblesQueries.getInventoryItemCertification(insertedId).executeAsOneOrNull()
            kotlin.test.assertNotNull(certRow)
            kotlin.test.assertEquals("PSA", certRow.cert_service)
            kotlin.test.assertEquals("12345678", certRow.cert_number)
            kotlin.test.assertEquals("Gem Mint 10", certRow.cert_grade)
        }

    @Test
    fun testInventoryAllocationDialog_editingItem_prepopulatesFinancialsAndCertification() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_edit_test", "EDT", "Edit Cat", "[]", "[]", null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_edit_item",
                    categoryId = CategoryId("cat_edit_test"),
                    title = "Edit Test Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            database.collectiblesQueries.insertLocation("loc_edit", "cat_edit_test", null, "ALBUM", "Album Edit")

            val itemId = "inv_edit_1"
            database.collectiblesQueries.insertInventoryItem(
                id = itemId,
                reference_item_id = "ref_edit_item",
                condition_id = null,
                status = "OWNED",
                custom_attributes = "{}",
                acquisition_date = "2024-04-10",
                acquisition_date_num = 20240410L,
                acquired_from = "Auction House",
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )
            database.collectiblesQueries.insertOrUpdateLocationQuantity(itemId, "loc_edit", 1L)
            database.collectiblesQueries.insertInventoryItemFinancial(
                inventory_item_id = itemId,
                currency = "USD",
                purchase_price = 85.0,
                original_purchase_price = 70.0,
                original_currency = "GBP",
                cost_additional = 12.5,
                current_value = 120.0,
                replacement_value = null,
                sold_price = null,
            )
            database.collectiblesQueries.insertInventoryItemCertification(
                inventory_item_id = itemId,
                cert_service = "PCGS",
                cert_number = "998877",
                cert_grade = "MS 65",
                cert_url = "https://pcgs.com/cert/998877",
            )
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadItemForEditing(itemId))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_edit_item",
                        inventoryItemId = itemId,
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Verify tabs are present when editing existing item
            composeTestRule.onNodeWithText("Details").assertIsDisplayed()
            composeTestRule.onNodeWithText("Financials").assertIsDisplayed()
            composeTestRule.onNodeWithText("Valuation").assertIsDisplayed()
            composeTestRule.onNodeWithText("Certification").assertIsDisplayed()
            composeTestRule.onNodeWithText("Item Photos (0)").assertIsDisplayed()

            // Navigate to Financials tab and verify pre-populated values
            composeTestRule.onNodeWithText("Financials").performClick()
            composeTestRule.onNodeWithText("12.50").assertIsDisplayed()
            composeTestRule.onNodeWithText("70.00").assertIsDisplayed()
            composeTestRule.onNodeWithText("GBP").assertIsDisplayed()
            composeTestRule.onNodeWithText("2024-04-10").assertIsDisplayed()

            // Navigate to Valuation tab and verify pre-populated market value
            composeTestRule.onNodeWithText("Valuation").performClick()
            composeTestRule.onNodeWithText("120.00").assertIsDisplayed()

            // Navigate to Certification tab and verify pre-populated values
            composeTestRule.onNodeWithText("Certification").performClick()
            composeTestRule.onNodeWithText("PCGS").assertIsDisplayed()
            composeTestRule.onNodeWithText("998877").assertIsDisplayed()
            composeTestRule.onNodeWithText("MS 65").assertIsDisplayed()
            composeTestRule.onNodeWithText("https://pcgs.com/cert/998877").assertIsDisplayed()

            // Update grade and save
            composeTestRule.onNodeWithText("MS 65").performTextClearance()
            composeTestRule.onNodeWithText("Grade (e.g. MS 70, Gem Mint 10)").performTextInput("MS 66")

            composeTestRule.onNodeWithText("Save").assertIsEnabled()
            composeTestRule.onNodeWithText("Save").performClick()
            advanceUntilIdle()

            val updatedCert = database.collectiblesQueries.getInventoryItemCertification(itemId).executeAsOneOrNull()
            kotlin.test.assertNotNull(updatedCert)
            kotlin.test.assertEquals("MS 66", updatedCert.cert_grade)
            kotlin.test.assertEquals("PCGS", updatedCert.cert_service)
        }

    @Test
    fun testInventoryAllocationDialog_defaultsCurrencyToPortfolioBaseCurrency() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_curr_test", "CUR", "Currency Cat", "[]", "[]", null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_curr_test",
                    categoryId = CategoryId("cat_curr_test"),
                    title = "Currency Test Item",
                )
            referenceItemsRepository.insertReferenceItem(refItem)

            // Seed currencies: GBP is base (1), USD and EUR are non-base (0)
            database.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.30, 0L)
            database.collectiblesQueries.insertCurrencyRate("GBP", "British Pound", "£", 1.0, 1L)
            database.collectiblesQueries.insertCurrencyRate("EUR", "Euro", "€", 1.15, 0L)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_curr_test"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_curr_test",
                        initialStatus = InventoryStatus.WANTED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Switch to Financials tab
            composeTestRule.onNodeWithText("Financials").performClick()

            // The currency field should default to "GBP" (the active base currency)
            composeTestRule.onNodeWithText("GBP").assertIsDisplayed()

            // Enter a purchase price (Max Price for WANTED)
            composeTestRule.onNodeWithText("Max Price (£)").performTextInput("45.0")

            // Save item
            composeTestRule.onNodeWithText("Save").performClick()
            advanceUntilIdle()

            // Verify item was inserted with currency = "GBP"
            val items = database.collectiblesQueries.getInventoryItemsForReferenceItem("ref_curr_test").executeAsList()
            kotlin.test.assertEquals(1, items.size)
            val insertedId = items.first().id
            val financialRow = database.collectiblesQueries.getInventoryItemFinancial(insertedId).executeAsOneOrNull()
            kotlin.test.assertNotNull(financialRow)
            kotlin.test.assertEquals("GBP", financialRow.currency)
            kotlin.test.assertEquals(45.0, financialRow.purchase_price)
        }

    @Test
    fun testInventoryAllocationDialog_allowsUserToOverrideDefaultCurrency() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_override_test", "OVR", "Override Cat", "[]", "[]", null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_override_test",
                    categoryId = CategoryId("cat_override_test"),
                    title = "Override Currency Item",
                )
            referenceItemsRepository.insertReferenceItem(refItem)

            // Seed currencies: GBP is base (1), USD and EUR are non-base (0)
            database.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.30, 0L)
            database.collectiblesQueries.insertCurrencyRate("GBP", "British Pound", "£", 1.0, 1L)
            database.collectiblesQueries.insertCurrencyRate("EUR", "Euro", "€", 1.15, 0L)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_override_test"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_override_test",
                        initialStatus = InventoryStatus.WANTED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Switch to Financials tab
            composeTestRule.onNodeWithText("Financials").performClick()

            // Initially shows "GBP"
            composeTestRule.onNodeWithText("GBP").assertIsDisplayed()

            // Click currency dropdown and select "USD"
            composeTestRule.onNodeWithText("GBP").performClick()
            composeTestRule.onNodeWithText("USD").performClick()

            // Now shows "USD"
            composeTestRule.onNodeWithText("USD").assertIsDisplayed()

            // Enter a purchase price (Max Price for WANTED)
            composeTestRule.onNodeWithText("Max Price ($)").performTextInput("75.0")

            // Save item
            composeTestRule.onNodeWithText("Save").performClick()
            advanceUntilIdle()

            // Verify item was inserted with currency = "USD"
            val items = database.collectiblesQueries.getInventoryItemsForReferenceItem("ref_override_test").executeAsList()
            kotlin.test.assertEquals(1, items.size)
            val insertedId = items.first().id
            val financialRow = database.collectiblesQueries.getInventoryItemFinancial(insertedId).executeAsOneOrNull()
            kotlin.test.assertNotNull(financialRow)
            kotlin.test.assertEquals("USD", financialRow.currency)
            kotlin.test.assertEquals(75.0, financialRow.purchase_price)
        }

    @Test
    fun testInventoryAllocationDialog_viewInInventory_rendersButtonAndTriggersCallback() =
        runTest {
            var dismissed = false
            var viewedInventoryItemId: String? = null

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_1",
                        inventoryItemId = "inv_existing_1",
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = { dismissed = true },
                        onViewInInventory = { viewedInventoryItemId = it },
                        viewModel = viewModel,
                    )
                }
            }

            composeTestRule.onNodeWithText("View in Inventory").assertIsDisplayed()
            composeTestRule.onNodeWithText("View in Inventory").performClick()

            kotlin.test.assertTrue(dismissed)
            kotlin.test.assertEquals("inv_existing_1", viewedInventoryItemId)
        }

    @Test
    fun testInventoryAllocationDialog_addingItem_showsFourTabsAndStagedPhotosWork() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_staged_test", "STG", "Staged Cat", "[]", "[]", null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_staged_item",
                    categoryId = CategoryId("cat_staged_test"),
                    title = "Staged Photo Test Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_staged_item"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_staged_item",
                        initialStatus = InventoryStatus.WANTED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // All 4 tabs should be visible when adding an item
            composeTestRule.onNodeWithText("Details").assertIsDisplayed()
            composeTestRule.onNodeWithText("Financials").assertIsDisplayed()
            composeTestRule.onNodeWithText("Certification").assertIsDisplayed()
            composeTestRule.onNodeWithText("Item Photos (0)").assertIsDisplayed()

            // Navigate to Item Photos tab
            composeTestRule.onNodeWithText("Item Photos (0)").performClick()
            advanceUntilIdle()

            // Add a staged photo via viewModel
            val dummyImageBytes = byteArrayOf(1, 2, 3, 4)
            viewModel.processIntent(InventoryAllocationIntent.AddImage(dummyImageBytes, "My specimen photo"))
            advanceUntilIdle()

            // Tab title updates with photo count
            composeTestRule.onNodeWithText("Item Photos (1)").assertIsDisplayed()

            // Save button should be available even on Photos tab
            composeTestRule.onNodeWithText("Save").assertIsEnabled()
            composeTestRule.onNodeWithText("Save").performClick()
            advanceUntilIdle()

            // Verify item was created and image was saved in repository
            val items = database.collectiblesQueries.getInventoryItemsForReferenceItem("ref_staged_item").executeAsList()
            kotlin.test.assertEquals(1, items.size)
            val newItemId = items.first().id
            val images = database.collectiblesQueries.getImagesForInventoryItem(newItemId).executeAsList()
            kotlin.test.assertEquals(1, images.size)
            kotlin.test.assertEquals("My specimen photo", images.first().caption)
            kotlin.test.assertEquals(1L, images.first().is_primary)
        }

    @Test
    fun testInventoryAllocationDialog_certificationTab_rendersServicesAndSavesData() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_cert_test", "CRT", "Cert Cat", "[]", "[]", null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_cert_item",
                    categoryId = CategoryId("cat_cert_test"),
                    title = "Certified Stamp Item",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            database.collectiblesQueries.insertCertificationService(
                "ACE",
                "Ace Grading",
                null,
                "https://acegrading.com",
                "https://acegrading.com/lookup/{certNumber}",
            )
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_cert_item"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_cert_item",
                        initialStatus = InventoryStatus.WANTED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Click Certification tab
            composeTestRule.onNodeWithText("Certification").performClick()
            advanceUntilIdle()

            // Certification fields should be displayed
            composeTestRule.onNodeWithText("Certification Service").assertIsDisplayed()
            composeTestRule.onNodeWithText("Cert Number").assertIsDisplayed()
            composeTestRule.onNodeWithText("Grade (e.g. MS 70, Gem Mint 10)").assertIsDisplayed()

            // Select ACE from dropdown
            composeTestRule.onNodeWithText("Certification Service").performClick()
            composeTestRule.onNodeWithText("ACE").performClick()

            // Fill in cert details
            composeTestRule.onNodeWithText("Cert Number").performTextInput("CERT999")
            composeTestRule.onNodeWithText("Grade (e.g. MS 70, Gem Mint 10)").performTextInput("Gem Mint 10")

            // Save item
            composeTestRule.onNodeWithText("Save").performClick()
            advanceUntilIdle()

            // Verify persisted item has certification details
            val items = database.collectiblesQueries.getInventoryItemsForReferenceItem("ref_cert_item").executeAsList()
            kotlin.test.assertEquals(1, items.size)
            kotlin.test.assertEquals("ACE", items.first().cert_service)
            kotlin.test.assertEquals("CERT999", items.first().cert_number)
            kotlin.test.assertEquals("Gem Mint 10", items.first().cert_grade)
        }

    @Test
    fun testInventoryAllocationDialog_validationFeedbackOnNonDetailsTab() =
        runTest {
            val invSchemaJson = "[]"
            database.collectiblesQueries.insertCategory("cat_stamps", "STP", "Stamps", "[]", invSchemaJson, null)
            database.collectiblesQueries.insertLocation("loc_album", "cat_stamps", null, "Album", "Album A")
            val refItem =
                ReferenceItemModel(
                    id = "ref_feedback_item",
                    categoryId = CategoryId("cat_stamps"),
                    title = "Feedback Item",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_feedback_item"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_feedback_item",
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Initially on Details tab with no location: Save disabled
            composeTestRule.onNodeWithText("Save").assertIsNotEnabled()
            composeTestRule.onNodeWithText("Location required for owned items").assertIsDisplayed()
            composeTestRule.onNodeWithText("Required").assertIsDisplayed()

            // Navigate to Financials tab
            composeTestRule.onNodeWithText("Financials").performClick()
            advanceUntilIdle()

            // Verify message now mentions (go to Details) and Required badge is still on Details tab
            composeTestRule.onNodeWithText("Location required for owned items (go to Details)").assertIsDisplayed()
            composeTestRule.onNodeWithText("Required").assertIsDisplayed()
            composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

            // Click the validation hint to jump back to Details tab
            composeTestRule.onNodeWithText("Location required for owned items (go to Details)").performClick()
            advanceUntilIdle()

            // Verify back on Details tab (Location * field is visible)
            composeTestRule.onNodeWithText("Location *").assertIsDisplayed()

            // Select a valid location
            composeTestRule.onNodeWithText("Select Location").performClick()
            composeTestRule.onNodeWithText("Album A").performClick()
            advanceUntilIdle()

            // Save should now be enabled and validation errors cleared
            composeTestRule.onNodeWithText("Save").assertIsEnabled()
            composeTestRule.onAllNodesWithText("Required").assertCountEquals(0)
        }

    @Test
    fun testInventoryAllocationDialog_subtitleRendersCenteringInsteadOfUid() =
        runTest {
            val invSchemaJson =
                """
                [
                    {"name":"Centering","label":"Centering Grade","type":"LIST","allowed_values":["Superb","VF","Fine"]}
                ]
                """.trimIndent()
            database.collectiblesQueries.insertCategory("cat_stamps", "STP", "Stamps", "[]", invSchemaJson, null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_uid_test_12345",
                    categoryId = CategoryId("cat_stamps"),
                    title = "Test Stamp Title",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            database.collectiblesQueries.insertCondition("MNH", "Mint Never Hinged", "cat_stamps")
            val condId = database.collectiblesQueries.getAllConditions(10, 0).executeAsList().first().id
            advanceUntilIdle()

            // 1. Create an existing inventory item with Centering set to "Superb"
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_uid_67890",
                reference_item_id = "ref_uid_test_12345",
                condition_id = condId,
                status = "OWNED",
                custom_attributes = """{"Centering":"Superb"}""",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_uid_test_12345"))
            viewModel.processIntent(InventoryAllocationIntent.LoadItemForEditing("inv_uid_67890"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_uid_test_12345",
                        inventoryItemId = "inv_uid_67890",
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }
            advanceUntilIdle()

            // Subtitle should show Status • Condition • Centering
            composeTestRule.onNodeWithText("Owned • Mint Never Hinged • Superb").assertIsDisplayed()

            // Verify raw referenceItemId and inventoryItemId are NOT displayed anywhere in the UI
            composeTestRule.onAllNodesWithText("ref_uid_test_12345").assertCountEquals(0)
            composeTestRule.onAllNodesWithText("inv_uid_67890").assertCountEquals(0)
        }

    @Test
    fun testInventoryAllocationDialog_soldItem_showsZeroQuantityAndNoneLocation() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_sold_test", "SLD", "Sold Cat", "[]", "[]", null)
            val refItem =
                ReferenceItemModel(
                    id = "ref_sold_item",
                    categoryId = CategoryId("cat_sold_test"),
                    title = "Sold Test Coin",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            database.collectiblesQueries.insertLocation("loc_storage_1", "cat_sold_test", null, "BOX", "Vault Box 1")

            val itemId = "inv_sold_1"
            database.collectiblesQueries.insertInventoryItem(
                id = itemId,
                reference_item_id = "ref_sold_item",
                condition_id = null,
                status = "SOLD",
                custom_attributes = "{}",
                acquisition_date = "2023-01-01",
                acquisition_date_num = 20230101L,
                acquired_from = "Estate",
                sold_date = "2023-06-01",
                sold_date_num = 20230601L,
                sold_to = "Buyer (Order #123)",
                disposition_notes = "Order #123",
            )
            // Notice: no location quantity inserted for this sold item!
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_sold_item"))
            viewModel.processIntent(InventoryAllocationIntent.LoadItemForEditing(itemId))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_sold_item",
                        inventoryItemId = itemId,
                        initialStatus = InventoryStatus.SOLD,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }
            advanceUntilIdle()

            // Verify location shows "None"
            composeTestRule.onNodeWithText("None").assertIsDisplayed()

            // Verify quantity is "0" (not misleading "1")
            composeTestRule.onNodeWithText("0").assertIsDisplayed()

            // Save should be enabled because location is optional for SOLD items
            composeTestRule.onNodeWithText("Save").assertIsEnabled()
        }

    @Test
    fun testInventoryAllocationDialog_valuationTab_separatesAcquisitionFromValuation() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_val_tab", "VTB", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertLocation("loc_val_1", "cat_val_tab", null, "ALBUM", "Album 1")
            val refItem =
                ReferenceItemModel(
                    id = "ref_val_tab",
                    categoryId = CategoryId("cat_val_tab"),
                    title = "Valuation Tab Stamp",
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_val_tab"))
            advanceUntilIdle()

            composeTestRule.setContent {
                MaterialTheme {
                    InventoryAllocationDialog(
                        referenceItemId = "ref_val_tab",
                        initialStatus = InventoryStatus.OWNED,
                        onDismiss = {},
                        viewModel = viewModel,
                    )
                }
            }
            advanceUntilIdle()

            // Financials tab shows Acquisition & Cost fields, not Valuation fields
            composeTestRule.onNodeWithText("Financials").performClick()
            composeTestRule.onNodeWithText("Acquisition & Cost").assertIsDisplayed()
            composeTestRule.onAllNodesWithText("Resale / Market Value ($)").assertCountEquals(0)

            // Valuation tab shows Resale / Market Value and Replacement / Insurance Override
            composeTestRule.onNodeWithText("Valuation").performClick()
            composeTestRule.onNodeWithText("Resale / Market Value ($)").assertIsDisplayed()
            composeTestRule.onNodeWithText("Replacement / Insurance Override ($)").assertIsDisplayed()
            composeTestRule.onAllNodesWithText("Acquisition & Cost").assertCountEquals(0)
        }
}
