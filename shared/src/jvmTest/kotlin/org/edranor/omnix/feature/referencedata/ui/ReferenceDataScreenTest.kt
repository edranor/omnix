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

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.di.appModule
import org.edranor.omnix.di.repositoryModule
import org.edranor.omnix.feature.catalog.domain.JvmPerceptualHashCalculator
import org.edranor.omnix.feature.catalog.domain.PerceptualHashCalculator
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ReferenceDataScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var driver: JdbcSqliteDriver

    @Before
    fun setUp() {
        stopKoin()
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        val database = OmnixDatabase(driver)
        val settings: Settings = MapSettings()

        val testPlatformModule =
            module {
                single<SqlDriver> { driver }
                single { database }
                single<Settings> { settings }
                single<PerceptualHashCalculator> { JvmPerceptualHashCalculator() }
            }

        startKoin {
            modules(testPlatformModule, repositoryModule, appModule)
        }

        val countriesRepo = GlobalContext.get().get<CountriesRepository>()
        countriesRepo.addCountry("United Kingdom", "GB", "Great Britain", "DIRECT")
        countriesRepo.addCountry("Southern Rhodesia", "RH", "Southern Rhodesia", "DIRECT")
    }

    @After
    fun tearDown() {
        stopKoin()
        driver.close()
    }

    private fun waitForCountriesList() {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("United Kingdom").fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("Southern Rhodesia").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun testCountriesInspectorResetsWhenSwitchingTables() {
        composeTestRule.setContent {
            ReferenceDataScreen(onBack = {})
        }

        // Open Countries and verify both countries are listed
        composeTestRule.onNodeWithText("Countries").performClick()
        waitForCountriesList()

        // Drill into United Kingdom detail inspector
        composeTestRule.onNodeWithText("United Kingdom").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Save Changes").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Save Changes").assertIsDisplayed()

        // Switch away to Country Groups, then back to Countries
        composeTestRule.onNodeWithText("Country Groups").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Countries").performClick()
        waitForCountriesList()

        // Detail inspector must be closed and both countries must be visible
        composeTestRule.onNodeWithText("Save Changes").assertDoesNotExist()
        composeTestRule.onNodeWithText("United Kingdom").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Southern Rhodesia").onFirst().assertIsDisplayed()
    }

    @Test
    fun testCountriesInspectorResetsWhenReclickingActiveTab() {
        composeTestRule.setContent {
            ReferenceDataScreen(onBack = {})
        }

        composeTestRule.onNodeWithText("Countries").performClick()
        waitForCountriesList()

        // Drill into United Kingdom detail inspector
        composeTestRule.onNodeWithText("United Kingdom").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Save Changes").fetchSemanticsNodes().isNotEmpty()
        }

        // Re-click Countries in the left rail (first match is the NavigationDrawerItem)
        composeTestRule.onAllNodesWithText("Countries").onFirst().performClick()
        waitForCountriesList()

        composeTestRule.onNodeWithText("Save Changes").assertDoesNotExist()
        composeTestRule.onNodeWithText("United Kingdom").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Southern Rhodesia").onFirst().assertIsDisplayed()
    }

    @Test
    fun testCountriesInspectorResetsWhenLeavingAndReenteringScreen() {
        var showReferenceData by mutableStateOf(true)

        composeTestRule.setContent {
            if (showReferenceData) {
                ReferenceDataScreen(onBack = { showReferenceData = false })
            }
        }

        composeTestRule.onNodeWithText("Countries").performClick()
        waitForCountriesList()

        // Drill into United Kingdom detail inspector
        composeTestRule.onNodeWithText("United Kingdom").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Save Changes").fetchSemanticsNodes().isNotEmpty()
        }

        // Leave ReferenceDataScreen and re-enter (root ViewModelStoreOwner stays alive)
        showReferenceData = false
        composeTestRule.waitForIdle()
        showReferenceData = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Countries").performClick()
        waitForCountriesList()

        composeTestRule.onNodeWithText("Save Changes").assertDoesNotExist()
        composeTestRule.onNodeWithText("United Kingdom").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Southern Rhodesia").onFirst().assertIsDisplayed()
    }
}
