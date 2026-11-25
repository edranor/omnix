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

package org.edranor.omnix.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class CountrySelectorChipTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val country1 = CountryModel(id = "c1", name = "United Kingdom", code = "GB", displayName = "United Kingdom")
    private val country2 = CountryModel(id = "c2", name = "France", code = "FR", displayName = "France")
    private val countries = listOf(country1, country2)

    @Test
    fun testExtractAndRemoveCountryFilter() {
        val query = "type:stamp AND country:\"France\" AND year:1990"
        assertEquals("country:\"France\"", extractCountryToken(query))
        assertEquals("type:stamp AND year:1990", removeCountryFilter(query))

        val idQuery = "country_id:c1"
        assertEquals("country_id:c1", extractCountryToken(idQuery))
        assertEquals("", removeCountryFilter(idQuery))

        val nullCountryQuery = "country_id IS NULL AND year:1980"
        assertEquals("country_id IS NULL", extractCountryToken(nullCountryQuery))
        assertEquals("year:1980", removeCountryFilter(nullCountryQuery))
    }

    @Test
    fun testFindActiveCountry() {
        assertEquals(country2, findActiveCountry(countries, "country:\"France\""))
        assertEquals(country1, findActiveCountry(countries, "country_code:GB"))
        assertNull(findActiveCountry(countries, "country:\"Germany\""))
    }

    @Test
    fun testApplyAndClearCountryFilter() {
        var q = "year:1950"
        applyCountryFilter(q, "France") { q = it }
        assertEquals("year:1950 AND country:\"France\"", q)

        clearCountryFilter(q) { q = it }
        assertEquals("year:1950", q)
    }

    @Test
    fun testCountrySelectorChip_inactive_displaysAllCountries() {
        var selectedCountry: CountryModel? = null

        composeTestRule.setContent {
            CountrySelectorChip(
                countries = countries,
                selectedCountryId = null,
                onSelectCountry = { selectedCountry = it },
            )
        }

        // Chip shows "All Countries"
        composeTestRule.onNodeWithText("All Countries").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear country filter").assertDoesNotExist()

        // Clicking chip opens dropdown
        composeTestRule.onNodeWithText("All Countries").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("France").assertIsDisplayed()
        composeTestRule.onNodeWithText("United Kingdom").assertIsDisplayed()

        composeTestRule.onNodeWithText("France").performClick()
        composeTestRule.waitForIdle()

        assertEquals("c2", selectedCountry?.id)
    }

    @Test
    fun testCountrySelectorChip_active_displaysCountryAndNoInlineClear() {
        var cleared = false

        composeTestRule.setContent {
            CountrySelectorChip(
                countries = countries,
                selectedCountryId = "c2",
                onSelectCountry = { if (it == null) cleared = true },
            )
        }

        composeTestRule.onNodeWithText("France").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear country filter").assertDoesNotExist()

        // Clearing is done via dropdown "All Countries"
        composeTestRule.onNodeWithText("France").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("All Countries").performClick()
        composeTestRule.waitForIdle()

        assertEquals(true, cleared)
    }

    @Test
    fun testCountrySelectorChip_usesShortNameWherePresent() {
        val ukCountry =
            CountryModel(
                id = "c3",
                name = "United Kingdom of Great Britain and Northern Ireland",
                code = "GB",
                displayName = "UK",
            )
        val testCountries = listOf(ukCountry, country2)

        composeTestRule.setContent {
            CountrySelectorChip(
                countries = testCountries,
                selectedCountryId = "c3",
                onSelectCountry = {},
            )
        }

        // Chip shows shortname "UK"
        composeTestRule.onNodeWithText("UK").assertIsDisplayed()

        // Opening dropdown displays "UK"
        composeTestRule.onNodeWithText("UK").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("UK").assertCountEquals(2)
        composeTestRule.onNodeWithText("France").assertIsDisplayed()
    }

    @Test
    fun testCountrySelectorChip_withCountryGroups() {
        val group1 =
            CountryGroupModel(id = "g1", name = "British Commonwealth", displayName = "Commonwealth", memberCountryIds = listOf("c1"))
        var selectedGroup: CountryGroupModel? = null

        composeTestRule.setContent {
            CountrySelectorChip(
                countries = countries,
                countryGroups = listOf(group1),
                selectedCountryId = null,
                selectedCountryGroupId = null,
                onSelectCountry = {},
                onSelectCountryGroup = { selectedGroup = it },
            )
        }

        composeTestRule.onNodeWithText("All Countries").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Country Groups").assertIsDisplayed()
        composeTestRule.onNodeWithText("Commonwealth").assertIsDisplayed()

        composeTestRule.onNodeWithText("Commonwealth").performClick()
        composeTestRule.waitForIdle()

        assertEquals("g1", selectedGroup?.id)
    }

    @Test
    fun testCountrySelectorChip_activeGroup_displaysGroupName() {
        val group1 =
            CountryGroupModel(id = "g1", name = "British Commonwealth", displayName = "Commonwealth", memberCountryIds = listOf("c1"))

        composeTestRule.setContent {
            CountrySelectorChip(
                countries = countries,
                countryGroups = listOf(group1),
                selectedCountryId = null,
                selectedCountryGroupId = "g1",
                onSelectCountry = {},
                onSelectCountryGroup = {},
            )
        }

        composeTestRule.onNodeWithText("Commonwealth").assertIsDisplayed()
    }

    @Test
    fun testFindActiveCountryGroup() {
        val group = CountryGroupModel(id = "g1", name = "Commonwealth", memberCountryIds = listOf("c1"))
        assertEquals(group, findActiveCountryGroup(listOf(group), "country_group:\"Commonwealth\""))
        assertEquals(group, findActiveCountryGroup(listOf(group), "country_group_id:g1"))
        assertNull(findActiveCountryGroup(listOf(group), "country:\"France\""))
    }

    @Test
    fun testFindActiveCountry_withDisplayName() {
        val ukWithShort = CountryModel(id = "c_uk", name = "United Kingdom of Great Britain & Northern Ireland", displayName = "UK")
        assertEquals(ukWithShort, findActiveCountry(listOf(ukWithShort), "country:\"UK\""))
        assertEquals(ukWithShort, findActiveCountry(listOf(ukWithShort), "country:\"United Kingdom of Great Britain & Northern Ireland\""))
    }

    @Test
    fun testCountrySelectorChip_displaysDisplayNameOverName() {
        val ukWithShort = CountryModel(id = "c_uk", name = "United Kingdom of Great Britain & Northern Ireland", displayName = "UK")
        composeTestRule.setContent {
            CountrySelectorChip(
                countries = listOf(ukWithShort),
                selectedCountryId = "c_uk",
                onSelectCountry = {},
            )
        }

        composeTestRule.onNodeWithText("UK").assertIsDisplayed()
        composeTestRule.onNodeWithText("United Kingdom of Great Britain & Northern Ireland").assertDoesNotExist()
    }
}
