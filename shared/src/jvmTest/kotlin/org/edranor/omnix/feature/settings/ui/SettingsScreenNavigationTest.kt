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
        composeTestRule.onAllNodesWithText("Tools")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Transformation Rules")[0].assertIsDisplayed()

        // Select Transformation Rules
        composeTestRule.onAllNodesWithText("Transformation Rules")[0].performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Transformation Rules")[1].assertIsDisplayed()
    }

    @Test
    fun testSettingsScreen_drawerMode_hasMainMenuInTopBar_noRailBack() {
        var drawerClicked = false
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = {},
                    onOpenDrawer = { drawerClicked = true },
                    backLabel = "Back",
                    viewModel = settingsViewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        // TopAppBar renders hamburger menu
        val menuIcon = composeTestRule.onNodeWithContentDescription("Main Menu")
        menuIcon.assertIsDisplayed()
        menuIcon.performClick()
        assertTrue(drawerClicked)

        // No "Back" button rendered in the rail
        composeTestRule.onAllNodesWithText("Back").assertCountEquals(0)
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
    fun testSettingsScreen_selectFinancialCategory_showsFinancialTabContent() {
        composeTestRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = {},
                    viewModel = settingsViewModel,
                )
            }
        }
        composeTestRule.waitForIdle()

        // Financial category item in navigation drawer
        composeTestRule.onAllNodesWithText("Financial")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Financial")[0].performClick()
        composeTestRule.waitForIdle()

        // Displays Financial tab content
        composeTestRule.onNodeWithText("Currency Preferences").assertIsDisplayed()
        composeTestRule.onNodeWithText("Default Currency").assertIsDisplayed()
        composeTestRule.onNodeWithText("Multi-Currency & Exchange Rates").assertIsDisplayed()
    }
}
