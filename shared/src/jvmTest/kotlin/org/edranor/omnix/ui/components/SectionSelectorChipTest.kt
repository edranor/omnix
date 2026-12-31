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
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class SectionSelectorChipTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val section1 =
        CatalogSectionModel(
            id = "sec-1",
            categoryId = "cat-1",
            countryId = "c1",
            name = "Definitives",
            startYear = 1900,
            endYear = 1950,
        )

    private val section2 =
        CatalogSectionModel(
            id = "sec-2",
            categoryId = "cat-1",
            countryId = "c1",
            name = "Commemoratives",
            startYear = 1951,
            endYear = null,
        )

    private val sections = listOf(section1, section2)

    @Test
    fun testExtractAndRemoveSectionFilter() {
        val query = "type:stamp AND section:\"Definitives\" AND year:1920"
        assertEquals("section:\"Definitives\"", extractSectionToken(query))
        assertEquals("type:stamp AND year:1920", removeSectionFilter(query))

        val idQuery = "section_id:sec-1"
        assertEquals("section_id:sec-1", extractSectionToken(idQuery))
        assertEquals("", removeSectionFilter(idQuery))
    }

    @Test
    fun testFindActiveSection() {
        assertEquals(section1, findActiveSection(sections, "section:\"Definitives\""))
        assertEquals(section2, findActiveSection(sections, "section_id:sec-2"))
        assertNull(findActiveSection(sections, "section:\"Airmail\""))
    }

    @Test
    fun testFormatSectionYears() {
        assertEquals("1900–1950", formatSectionYears(section1))
        assertEquals("1951–present", formatSectionYears(section2))
        assertEquals("", formatSectionYears(CatalogSectionModel("s3", "cat", "c", "General", null, null)))

        val fullDateSection =
            CatalogSectionModel(
                id = "s-edward",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Edward VIII",
                startYear = 1936,
                endYear = 1936,
                startDate = "1936-01-20",
                endDate = "1936-12-11",
            )
        assertEquals("1936-01-20 to 1936-12-11", formatSectionYears(fullDateSection))

        val openEndedDateSection =
            CatalogSectionModel(
                id = "s-liz",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Elizabeth II",
                startYear = 1952,
                endYear = null,
                startDate = "1952-02-06",
                endDate = null,
            )
        assertEquals("1952-02-06 to present", formatSectionYears(openEndedDateSection))

        val untilDateSection =
            CatalogSectionModel(
                id = "s-early",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Early",
                startYear = null,
                endYear = 1901,
                startDate = null,
                endDate = "1901-01-22",
            )
        assertEquals("until 1901-01-22", formatSectionYears(untilDateSection))

        val bceSection =
            CatalogSectionModel(
                id = "s-rome",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Roman Republic",
                startYear = -509,
                endYear = -27,
            )
        assertEquals("-509–-27", formatSectionYears(bceSection))

        val sameYearSection =
            CatalogSectionModel(
                id = "s-1965",
                categoryId = "cat-1",
                countryId = "c1",
                name = "1965 Issues",
                startYear = 1965,
                endYear = 1965,
            )
        assertEquals("1965", formatSectionYears(sameYearSection))
    }

    @Test
    fun testFormatSectionStartYear() {
        assertEquals("1900", formatSectionStartYear(section1))
        assertEquals("1951", formatSectionStartYear(section2))
        assertNull(formatSectionStartYear(CatalogSectionModel("s3", "cat", "c", "General", null, null)))

        val fullDateSection =
            CatalogSectionModel(
                id = "s-edward",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Edward VIII",
                startYear = null,
                endYear = null,
                startDate = "1936-01-20",
                endDate = "1936-12-11",
            )
        assertEquals("1936", formatSectionStartYear(fullDateSection))

        val dateNumSection =
            CatalogSectionModel(
                id = "s-num",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Date Num",
                startDateNum = 19100506L,
            )
        assertEquals("1910", formatSectionStartYear(dateNumSection))

        val bceSection =
            CatalogSectionModel(
                id = "s-rome",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Roman Republic",
                startYear = -509,
                endYear = -27,
            )
        assertEquals("-509", formatSectionStartYear(bceSection))
    }

    @Test
    fun testSectionSelectorChip_noCountrySelected_displaysPromptInDropdown() {
        composeTestRule.setContent {
            SectionSelectorChip(
                catalogSections = emptyList(),
                selectedSectionId = null,
                selectedCountryId = null,
                onSelectSection = {},
            )
        }

        composeTestRule.onNodeWithText("All Sections").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Sections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Select a country to view sections").assertIsDisplayed()
    }

    @Test
    fun testSectionSelectorChip_countrySelected_displaysAllSections() {
        var selectedSection: CatalogSectionModel? = null

        composeTestRule.setContent {
            SectionSelectorChip(
                catalogSections = sections,
                selectedSectionId = null,
                selectedCountryId = "c1",
                onSelectSection = { selectedSection = it },
            )
        }

        composeTestRule.onNodeWithText("All Sections").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Sections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("All Sections").assertCountEquals(2)
        composeTestRule.onNodeWithText("Definitives").assertIsDisplayed()
        composeTestRule.onNodeWithText("Commemoratives").assertIsDisplayed()

        composeTestRule.onNodeWithText("Definitives").performClick()
        composeTestRule.waitForIdle()

        assertEquals("sec-1", selectedSection?.id)
    }

    @Test
    fun testSectionSelectorChip_active_displaysSectionAndNoInlineClear() {
        var cleared = false

        composeTestRule.setContent {
            SectionSelectorChip(
                catalogSections = sections,
                selectedSectionId = "sec-1",
                selectedCountryId = "c1",
                onSelectSection = { if (it == null) cleared = true },
            )
        }

        composeTestRule.onNodeWithText("Definitives").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear section filter").assertDoesNotExist()

        // Clearing is done via dropdown "All Sections"
        composeTestRule.onNodeWithText("Definitives").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("All Sections").performClick()
        composeTestRule.waitForIdle()

        assertEquals(true, cleared)
    }

    @Test
    fun testSectionSelectorChip_usesDisplayNameWhenAvailable() {
        val sectionWithDisplayName = section1.copy(displayName = "Defs")
        composeTestRule.setContent {
            SectionSelectorChip(
                catalogSections = listOf(sectionWithDisplayName),
                selectedSectionId = "sec-1",
                selectedCountryId = "c1",
                onSelectSection = {},
            )
        }

        composeTestRule.onNodeWithText("Defs").assertIsDisplayed()
    }

    @Test
    fun testSectionSelectorChip_addSectionMenuItem_displayedWhenCountryAndCallbackPresent() {
        composeTestRule.setContent {
            SectionSelectorChip(
                catalogSections = sections,
                selectedSectionId = null,
                selectedCountryId = "c1",
                categoryId = "cat-1",
                onSelectSection = {},
                onSaveSection = {},
            )
        }

        composeTestRule.onNodeWithText("All Sections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add Section...").assertIsDisplayed()
    }

    @Test
    fun testSectionSelectorChip_addSectionMenuItem_notDisplayedWhenNoCountry() {
        composeTestRule.setContent {
            SectionSelectorChip(
                catalogSections = emptyList(),
                selectedSectionId = null,
                selectedCountryId = null,
                categoryId = "cat-1",
                onSelectSection = {},
                onSaveSection = {},
            )
        }

        composeTestRule.onNodeWithText("All Sections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add Section...").assertDoesNotExist()
    }

    @Test
    fun testSectionSelectorChip_addSectionDialog_savesNewSection() {
        var savedSection: CatalogSectionModel? = null

        composeTestRule.setContent {
            SectionSelectorChip(
                catalogSections = sections,
                selectedSectionId = null,
                selectedCountryId = "c1",
                categoryId = "cat-1",
                onSelectSection = {},
                onSaveSection = { savedSection = it },
            )
        }

        composeTestRule.onNodeWithText("All Sections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add Section...").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("New Section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Section Name *").performTextInput("Airmail")
        composeTestRule.onNodeWithText("Create Section").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Airmail", savedSection?.name)
        assertEquals("cat-1", savedSection?.categoryId)
        assertEquals("c1", savedSection?.countryId)
    }

    @Test
    fun testSectionSelectorChip_addSectionDialog_validatesYearRange() {
        var savedSection: CatalogSectionModel? = null

        composeTestRule.setContent {
            SectionSelectorChip(
                catalogSections = sections,
                selectedSectionId = null,
                selectedCountryId = "c1",
                categoryId = "cat-1",
                onSelectSection = {},
                onSaveSection = { savedSection = it },
            )
        }

        composeTestRule.onNodeWithText("All Sections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add Section...").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Section Name *").performTextInput("Invalid Range")
        composeTestRule.onNodeWithText("Start Date (Optional)").performTextInput("2000")
        composeTestRule.onNodeWithText("End Date (Optional)").performTextInput("1900")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Must be >= start date").assertIsDisplayed()
        composeTestRule.onNodeWithText("Create Section").assertIsNotEnabled()
        assertNull(savedSection)
    }

    @Test
    fun testSectionSelectorChip_addSectionDialog_supportsBceYears() {
        var savedSection: CatalogSectionModel? = null

        composeTestRule.setContent {
            SectionSelectorChip(
                catalogSections = sections,
                selectedSectionId = null,
                selectedCountryId = "c1",
                categoryId = "cat-1",
                onSelectSection = {},
                onSaveSection = { savedSection = it },
            )
        }

        composeTestRule.onNodeWithText("All Sections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add Section...").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Section Name *").performTextInput("Roman Republic")
        composeTestRule.onNodeWithText("Start Date (Optional)").performTextInput("-509")
        composeTestRule.onNodeWithText("End Date (Optional)").performTextInput("-27")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create Section").assertIsEnabled()
        composeTestRule.onNodeWithText("Create Section").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Roman Republic", savedSection?.name)
        assertEquals(-509L, savedSection?.startYear)
        assertEquals(-27L, savedSection?.endYear)
    }

    @Test
    fun testSectionSelectorChip_addSectionDialog_assignsCountryGroup() {
        var savedSection: CatalogSectionModel? = null
        val groups =
            listOf(
                CountryGroupModel(
                    id = "group-commonwealth",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("c1", "c2"),
                ),
            )

        composeTestRule.setContent {
            SectionSelectorChip(
                catalogSections = sections,
                selectedSectionId = null,
                selectedCountryId = "c1",
                categoryId = "cat-1",
                countryGroups = groups,
                onSelectSection = {},
                onSaveSection = { savedSection = it },
            )
        }

        composeTestRule.onNodeWithText("All Sections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add Section...").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Section Name *").performTextInput("King George VI")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Country Group").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("British Commonwealth (2)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("British Commonwealth (2)").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create Section").performClick()
        composeTestRule.waitForIdle()

        assertEquals("King George VI", savedSection?.name)
        assertEquals("group-commonwealth", savedSection?.countryGroupId)
        assertEquals(listOf("group-commonwealth"), savedSection?.countryGroupIds)
        assertEquals(null, savedSection?.countryId)
        assertEquals(emptyList(), savedSection?.countryIds)
    }
}
