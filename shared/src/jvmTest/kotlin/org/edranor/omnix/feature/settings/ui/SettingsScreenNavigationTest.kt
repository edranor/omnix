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

package org.edranor.omnix.feature.settings.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.settings.presentation.DefaultGradingViewModel
import org.edranor.omnix.feature.settings.presentation.SettingsViewModel
import org.edranor.omnix.feature.valuation.data.ValuationRepositoryImpl
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertTrue

class SettingsScreenNavigationTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var settingsViewModel: SettingsViewModel
    private lateinit var gradingViewModel: DefaultGradingViewModel
    private lateinit var transformationRulesViewModel: org.edranor.omnix.feature.catalog.presentation.TransformationRulesViewModel
    private lateinit var valuationViewModel: ValuationWorkbenchViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        val database = OmnixDatabase(driver)

        val repository = ReferenceItemsRepository(database, driver, testDispatcher)
        val settingsRepository = SettingsRepository(MapSettings())
        val databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        val rulesManager = org.edranor.omnix.feature.catalog.domain.TransformationRulesManager(databaseSettingsRepository)

        settingsViewModel = SettingsViewModel(settingsRepository, repository, rulesManager, testDispatcher)
        val gradingDefaultsManager = CategoryGradingDefaultsManager(databaseSettingsRepository)
        gradingViewModel = DefaultGradingViewModel(gradingDefaultsManager)

        val transformationRulesRepository =
            org.edranor.omnix.feature.catalog.data.TransformationRulesRepositoryImpl(database, databaseSettingsRepository, testDispatcher)
        val categoriesRepository =
            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                database,
                gradingDefaultsManager,
                null,
                testDispatcher,
            )
        val dataSourcesRepository = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database, testDispatcher)

        transformationRulesViewModel =
            org.edranor.omnix.feature.catalog.presentation.TransformationRulesViewModel(
                rulesManager = rulesManager,
                dataSourcesRepository = dataSourcesRepository,
                categoriesRepository = categoriesRepository,
                transformationRulesRepository = transformationRulesRepository,
            )

        val valuationRepository = ValuationRepositoryImpl(database, testDispatcher)
        valuationViewModel =
            ValuationWorkbenchViewModel(
                valuationRepository = valuationRepository,
                settingsRepository = settingsRepository,
                databaseSettingsRepository = databaseSettingsRepository,
            )
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testSettingsScreen_topBarBackNavigation_noDuplicateRailBack() {
        var backClicked = false
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = { backClicked = true },
                    onOpenDrawer = null,
                    backLabel = "Return",
                    viewModel = settingsViewModel,
                    transformationRulesViewModel = transformationRulesViewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        // TopAppBar back icon is present and handles navigation
        val topBarBack = composeTestRule.onNodeWithContentDescription("Return")
        topBarBack.assertIsDisplayed()
        topBarBack.performClick()
        assertTrue(backClicked)

        // No duplicate "Return" text item exists in the sidebar rail
        composeTestRule.onAllNodesWithText("Return").assertCountEquals(0)

        // Sidebar rail starts cleanly with categories
        composeTestRule.onAllNodesWithText("General")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Tools & Plugins")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Transformation Rules")[0].assertIsDisplayed()

        // Select Transformation Rules
        composeTestRule.onAllNodesWithText("Transformation Rules")[0].performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Transformation Rules")[1].assertIsDisplayed()
    }

    @Test
    fun testSettingsScreen_drawerMode_hasMainMenuAndBackInTopBar_noRailBack() {
        var drawerClicked = false
        var backClicked = false
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = { backClicked = true },
                    onOpenDrawer = { drawerClicked = true },
                    backLabel = "Back",
                    viewModel = settingsViewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        // TopAppBar renders both hamburger menu and back button
        val menuIcon = composeTestRule.onNodeWithContentDescription("Main Menu")
        menuIcon.assertIsDisplayed()
        menuIcon.performClick()
        assertTrue(drawerClicked)

        val backIcon = composeTestRule.onNodeWithContentDescription("Back")
        backIcon.assertIsDisplayed()
        backIcon.performClick()
        assertTrue(backClicked)

        // No "Back" text button rendered in the rail
        composeTestRule.onAllNodesWithText("Back").assertCountEquals(0)
    }

    @Test
    fun testDefaultGradingScreen_drawerMode_hasMainMenuAndBackInTopBar() {
        var drawerClicked = false
        var backClicked = false
        composeTestRule.setContent {
            MaterialTheme {
                DefaultGradingScreen(
                    onNavigateBack = { backClicked = true },
                    onOpenDrawer = { drawerClicked = true },
                    backLabel = "Back",
                    viewModel = gradingViewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        val menuIcon = composeTestRule.onNodeWithContentDescription("Main Menu")
        menuIcon.assertIsDisplayed()
        menuIcon.performClick()
        assertTrue(drawerClicked)

        val backIcon = composeTestRule.onNodeWithContentDescription("Back")
        backIcon.assertIsDisplayed()
        backIcon.performClick()
        assertTrue(backClicked)
    }

    @Test
    fun testDefaultGradingScreen_topBarBackNavigation_noDuplicateRailBack() {
        var backClicked = false
        composeTestRule.setContent {
            MaterialTheme {
                DefaultGradingScreen(
                    onNavigateBack = { backClicked = true },
                    onOpenDrawer = null,
                    backLabel = "Return",
                    viewModel = gradingViewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        // TopAppBar back icon is present and handles navigation
        val topBarBack = composeTestRule.onNodeWithContentDescription("Return")
        topBarBack.assertIsDisplayed()
        topBarBack.performClick()
        assertTrue(backClicked)

        // No duplicate "Return" text item exists in the sidebar rail
        composeTestRule.onAllNodesWithText("Return").assertCountEquals(0)

        // Sidebar rail starts cleanly with CATEGORIES section header
        composeTestRule.onNodeWithText("CATEGORIES").assertIsDisplayed()
    }

    @Test
    fun testSettingsScreen_whenSupportsApisFalse_hidesApisCategory() {
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = {},
                    viewModel = settingsViewModel,
                    supportsApis = false,
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("APIs").assertCountEquals(0)
    }

    @Test
    fun testSettingsScreen_whenSupportsApisTrue_showsApisCategory() {
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = {},
                    viewModel = settingsViewModel,
                    supportsApis = true,
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("APIs").assertIsDisplayed()
    }

    @Test
    fun testSettingsScreen_selectReportsCategory_showsReportsTabContent() {
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = {},
                    viewModel = settingsViewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        // Reports category item in navigation drawer
        composeTestRule.onAllNodesWithText("Reports")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Reports")[0].performClick()
        composeTestRule.waitForIdle()

        // Displays Reports tab content
        composeTestRule.onNodeWithText("Report Themes & Styling").assertIsDisplayed()
        composeTestRule.onNodeWithText("Default Report Theme").assertIsDisplayed()
        composeTestRule.onNodeWithText("Safety & Performance").assertExists()
        composeTestRule.onNodeWithText("Warn on Large Reports").assertExists()
        composeTestRule.onNodeWithText("Large Report Item Threshold").assertExists()
    }

    @Test
    fun testSettingsScreen_selectFinancialsCategory_showsFinancialsTabOnly() {
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = {},
                    viewModel = settingsViewModel,
                    valuationViewModel = valuationViewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        // Financials category item in navigation drawer
        composeTestRule.onAllNodesWithText("Financials")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Financials")[0].performClick()
        composeTestRule.waitForIdle()

        // Displays Financials tab content
        composeTestRule.onNodeWithText("Currency Preferences").assertIsDisplayed()
        composeTestRule.onNodeWithText("Default Currency").assertIsDisplayed()
        composeTestRule.onNodeWithText("Online Exchange Rate Sources").assertExists()
        composeTestRule.onNodeWithText("Multi-Currency & Exchange Rates").assertExists()

        // Valuation cards live on the separate Valuation tab, not Financials
        composeTestRule.onAllNodesWithText("Replacement / Insurance Valuation Defaults (App-Wide)").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Precious Metal Spot Rates (per Troy Oz)").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Marketplace Research Links").assertCountEquals(0)
    }

    @Test
    fun testSettingsScreen_selectValuationCategory_showsValuationTabOnly() {
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = {},
                    viewModel = settingsViewModel,
                    valuationViewModel = valuationViewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        // Valuation category item in navigation drawer
        composeTestRule.onAllNodesWithText("Valuation")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Valuation")[0].performClick()
        composeTestRule.waitForIdle()

        // Displays Valuation tab content
        composeTestRule.onNodeWithText("Replacement / Insurance Valuation Defaults (App-Wide)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Precious Metal Spot Rates (per Troy Oz)").assertExists()
        composeTestRule.onNodeWithText("Marketplace Research Links").assertExists()

        // Financials cards live on the separate Financials tab, not Valuation
        composeTestRule.onAllNodesWithText("Currency Preferences").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Online Exchange Rate Sources").assertCountEquals(0)
    }

    @Test
    fun testSettingsScreen_selectLocationsCategory_showsCatalogScansLocation() {
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = {},
                    onSelectDirectory = { _, _, _ -> },
                    viewModel = settingsViewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("Locations")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Locations")[0].performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Incoming Imports Location").assertIsDisplayed()
        composeTestRule.onNodeWithText("Workflow Overrides").assertIsDisplayed()
        composeTestRule.onNodeWithText("Workflow Overrides").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Catalog Scans Location").assertIsDisplayed()
        composeTestRule.onNodeWithText("Market Comps / Downloads Location").assertIsDisplayed()
    }
}
