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

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SectionEditorTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val categories =
        listOf(
            CategoryModel(id = "cat_stamps", name = "Stamps", displayName = "Stamps"),
            CategoryModel(id = "cat_coins", name = "Coins", displayName = "Coins"),
        )

    private val countries =
        listOf(
            CountryModel(id = "co_gb", name = "Great Britain", code = "GB", displayName = "United Kingdom"),
            CountryModel(id = "co_au", name = "Australia", code = "AU", displayName = "Australia"),
        )

    private val countryGroups =
        listOf(
            CountryGroupModel(
                id = "group_commonwealth",
                name = "British Commonwealth",
                displayName = "Commonwealth",
                memberCountryIds = listOf("co_gb", "co_au"),
            ),
        )

    private val sections =
        listOf(
            CatalogSectionModel(
                id = "sec_1",
                categoryId = "cat_stamps",
                countryId = null,
                name = "Universal Era",
                displayName = "Universal",
                appliesToAllCountries = true,
                startYear = 1900,
                endYear = 2000,
            ),
            CatalogSectionModel(
                id = "sec_2",
                categoryId = "cat_stamps",
                countryId = null,
                name = "KGVI Commonwealth",
                countryGroupIds = listOf("group_commonwealth"),
                startYear = 1936,
                endYear = 1952,
            ),
        )

    @Test
    fun testSectionEditor_displaysAddButtonAndAllSectionsInitially() {
        var addClicked = false
        var editTarget: CatalogSectionModel? = null
        var deleteTarget: CatalogSectionModel? = null

        composeTestRule.setContent {
            SectionEditor(
                sections = sections,
                categories = categories,
                countries = countries,
                countryGroups = countryGroups,
                editingSection = null,
                deletingSection = null,
                isAdding = false,
                appError = null,
                selectedCategoryId = null,
                selectedCountryId = null,
                onSelectCategory = {},
                onSelectCountry = {},
                onSetAdding = { addClicked = it },
                onSetEditing = { editTarget = it },
                onAttemptDelete = { deleteTarget = it },
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = {},
                onClearError = {},
            )
        }

        // Title and default filters
        composeTestRule.onNodeWithText("Sections").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Categories").assertIsDisplayed()
        composeTestRule.onAllNodes(hasText("All Countries")).assertCountEquals(2)

        // Add button is visible and clickable
        composeTestRule.onNodeWithContentDescription("Add").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Add").performClick()
        assertTrue(addClicked)

        // Sections and scopes are displayed
        composeTestRule.onNodeWithText("DISPLAY NAME").assertIsDisplayed()
        composeTestRule.onNodeWithText("Universal Era").assertIsDisplayed()
        composeTestRule.onNodeWithText("Universal").assertIsDisplayed()
        composeTestRule.onNodeWithText("KGVI Commonwealth").assertIsDisplayed()
        composeTestRule.onNodeWithText("Commonwealth").assertIsDisplayed()

        // Edit and Delete buttons are visible and functional
        composeTestRule.onAllNodesWithContentDescription("Edit").onFirst().performClick()
        assertEquals("sec_1", editTarget?.id)

        composeTestRule.onAllNodesWithContentDescription("Delete").onFirst().performClick()
        assertEquals("sec_1", deleteTarget?.id)
    }

    @Test
    fun testSectionEditor_showsCountryGroupsInCreateDialog() {
        var isAdding = true
        var savedSection: CatalogSectionModel? = null

        composeTestRule.setContent {
            SectionEditor(
                sections = sections,
                categories = categories,
                countries = countries,
                countryGroups = countryGroups,
                editingSection = null,
                deletingSection = null,
                isAdding = isAdding,
                appError = null,
                selectedCategoryId = "cat_stamps",
                selectedCountryId = null,
                onSelectCategory = {},
                onSelectCountry = {},
                onSetAdding = { isAdding = it },
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = { savedSection = it },
                onClearError = {},
            )
        }

        composeTestRule.onNodeWithText("New Section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Category: Stamps").assertIsDisplayed()
        composeTestRule.onNodeWithText("Section Name *").performTextInput("King George VI")

        // Switch scope mode to Country Group and select Commonwealth
        composeTestRule.onNodeWithText("Country Group").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Commonwealth (2)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Commonwealth (2)").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create Section").performClick()
        composeTestRule.waitForIdle()

        assertEquals("King George VI", savedSection?.name)
        assertEquals("group_commonwealth", savedSection?.countryGroupId)
        assertEquals(listOf("group_commonwealth"), savedSection?.countryGroupIds)
        assertEquals(false, savedSection?.appliesToAllCountries)
        assertEquals(null, savedSection?.countryId)
        assertEquals(emptyList(), savedSection?.countryIds)
    }

    @Test
    fun testSectionEditor_inlineCountryGroupCreationForMultipleCountries() {
        var savedGroupName: String? = null
        var savedMemberIds: List<String>? = null
        var savedSection: CatalogSectionModel? = null

        composeTestRule.setContent {
            SectionEditor(
                sections = sections,
                categories = categories,
                countries = countries,
                countryGroups = countryGroups,
                editingSection = null,
                deletingSection = null,
                isAdding = true,
                appError = null,
                selectedCategoryId = "cat_stamps",
                selectedCountryId = null,
                onSelectCategory = {},
                onSelectCountry = {},
                onSetAdding = {},
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = {},
                onSaveWithNewGroup = { sec, groupName, memberIds ->
                    savedSection = sec
                    savedGroupName = groupName
                    savedMemberIds = memberIds
                },
                onClearError = {},
            )
        }

        composeTestRule.onNodeWithText("Section Name *").performTextInput("Decimal Era")
        composeTestRule.onNodeWithText("Select Countries").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("United Kingdom (GB)").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Australia (AU)").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("New Country Group Name *").performScrollTo().performTextInput("Australasia & UK")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create Section").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Decimal Era", savedSection?.name)
        assertEquals("Australasia & UK", savedGroupName)
        assertEquals(listOf("co_au", "co_gb"), savedMemberIds)
    }

    @Test
    fun testSectionEditor_filtersByCountryGroup() {
        val testSections =
            listOf(
                CatalogSectionModel(
                    id = "sec_1",
                    categoryId = "cat_stamps",
                    countryId = null,
                    name = "Universal Era",
                    displayName = "Universal",
                    appliesToAllCountries = true,
                ),
                CatalogSectionModel(
                    id = "sec_2",
                    categoryId = "cat_stamps",
                    countryId = null,
                    name = "KGVI Commonwealth",
                    displayName = "KGVI",
                    countryGroupIds = listOf("group_commonwealth"),
                ),
                CatalogSectionModel(
                    id = "sec_3",
                    categoryId = "cat_stamps",
                    countryId = "co_fr",
                    name = "French Marianne",
                    displayName = "Marianne",
                ),
            )

        composeTestRule.setContent {
            SectionEditor(
                sections = testSections,
                categories = categories,
                countries = countries,
                countryGroups = countryGroups,
                editingSection = null,
                deletingSection = null,
                isAdding = false,
                appError = null,
                selectedCategoryId = "cat_stamps",
                selectedCountryId = "group:group_commonwealth",
                onSelectCategory = {},
                onSelectCountry = {},
                onSetAdding = {},
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = {},
                onClearError = {},
            )
        }

        // Active country dropdown displays group name, and table row Scope displays group name
        composeTestRule.onAllNodes(hasText("Commonwealth")).assertCountEquals(2)

        // Universal and Commonwealth sections are displayed
        composeTestRule.onNodeWithText("Universal Era").assertIsDisplayed()
        composeTestRule.onNodeWithText("KGVI Commonwealth").assertIsDisplayed()

        // France section is NOT displayed
        composeTestRule.onNodeWithText("French Marianne").assertDoesNotExist()
    }

    @Test
    fun testSectionEditor_selectsCountryGroupFromDropdown() {
        var selectedCountry: String? = null

        composeTestRule.setContent {
            SectionEditor(
                sections = sections,
                categories = categories,
                countries = countries,
                countryGroups = countryGroups,
                editingSection = null,
                deletingSection = null,
                isAdding = false,
                appError = null,
                selectedCategoryId = "cat_stamps",
                selectedCountryId = null,
                onSelectCategory = {},
                onSelectCountry = { selectedCountry = it },
                onSetAdding = {},
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = {},
                onClearError = {},
            )
        }

        // Open Country dropdown
        composeTestRule.onAllNodes(hasText("All Countries")).onFirst().performClick()
        composeTestRule.waitForIdle()

        // Country Groups section header and member count are displayed
        composeTestRule.onNodeWithText("Country Groups").assertIsDisplayed()
        composeTestRule.onAllNodes(hasText("2")).assertCountEquals(2)

        // Click Commonwealth group item in menu
        composeTestRule.onAllNodes(hasText("Commonwealth"))[1].performClick()
        composeTestRule.waitForIdle()

        assertEquals("group:group_commonwealth", selectedCountry)
    }

    @Test
    fun testSectionEditor_defaultsCountryGroupWhenAddingSection() {
        var isAdding = true
        var savedSection: CatalogSectionModel? = null

        composeTestRule.setContent {
            SectionEditor(
                sections = sections,
                categories = categories,
                countries = countries,
                countryGroups = countryGroups,
                editingSection = null,
                deletingSection = null,
                isAdding = isAdding,
                appError = null,
                selectedCategoryId = "cat_stamps",
                selectedCountryId = "group:group_commonwealth",
                onSelectCategory = {},
                onSelectCountry = {},
                onSetAdding = { isAdding = it },
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = { savedSection = it },
                onClearError = {},
            )
        }

        composeTestRule.onNodeWithText("New Section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Section Name *").performTextInput("QEII Omnibus")

        composeTestRule.onNodeWithText("Create Section").performClick()
        composeTestRule.waitForIdle()

        assertEquals("QEII Omnibus", savedSection?.name)
        assertEquals(listOf("group_commonwealth"), savedSection?.countryGroupIds)
        assertEquals(false, savedSection?.appliesToAllCountries)
    }

    @Test
    fun testSectionEditor_createCountryOverrideFromGroupSection() {
        var savedSection: CatalogSectionModel? = null
        val groupSection =
            CatalogSectionModel(
                id = "sec_cw_qeii",
                categoryId = "cat_stamps",
                name = "Queen Elizabeth II",
                displayName = "QEII",
                code = "QE2",
                countryGroupId = "group_commonwealth",
                countryGroupIds = listOf("group_commonwealth"),
                startDate = "1952-02-06",
                endDate = "2022-09-08",
                startYear = 1952L,
                endYear = 2022L,
            )

        composeTestRule.setContent {
            SectionEditor(
                sections = listOf(groupSection),
                categories = categories,
                countries = countries,
                countryGroups = countryGroups,
                editingSection = groupSection,
                deletingSection = null,
                isAdding = false,
                appError = null,
                selectedCategoryId = "cat_stamps",
                selectedCountryId = null,
                onSelectCategory = {},
                onSelectCountry = {},
                onSetAdding = {},
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = { savedSection = it },
                onClearError = {},
            )
        }

        // Click Create Country Override from the group-scoped section inspector
        composeTestRule.onNodeWithText("Create Country Override").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("New Country Override").assertIsDisplayed()
        composeTestRule.onNodeWithText("United Kingdom (GB)").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create Override").performClick()
        composeTestRule.waitForIdle()

        assertEquals("", savedSection?.id, "Country override must create a new section rather than overwriting the group section")
        assertEquals("Queen Elizabeth II", savedSection?.name)
        assertEquals("QEII", savedSection?.displayName)
        assertEquals("QE2", savedSection?.code)
        assertEquals("co_gb", savedSection?.countryId)
        assertEquals(null, savedSection?.countryGroupId)
        assertEquals(false, savedSection?.appliesToAllCountries)
        assertEquals("1952-02-06", savedSection?.startDate)
        assertEquals("2022-09-08", savedSection?.endDate)
    }

    @Test
    fun testSectionEditor_displaysEffectiveDatesSubtitleWhenSet() {
        val gbOverride =
            CatalogSectionModel(
                id = "sec_gb_qeii",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "Queen Elizabeth II",
                displayName = "QEII",
                startDate = "1952-02-06",
                endDate = "2022-09-08",
                effectiveStartDate = "1952-12-05",
                startYear = 1952L,
                endYear = 2022L,
            )

        composeTestRule.setContent {
            SectionEditor(
                sections = listOf(gbOverride),
                categories = categories,
                countries = countries,
                countryGroups = countryGroups,
                editingSection = null,
                deletingSection = null,
                isAdding = false,
                appError = null,
                selectedCategoryId = "cat_stamps",
                selectedCountryId = null,
                onSelectCategory = {},
                onSelectCountry = {},
                onSetAdding = {},
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = {},
                onClearError = {},
            )
        }

        composeTestRule.onNodeWithText("1952-02-06 to 2022-09-08").assertIsDisplayed()
        composeTestRule.onNodeWithText("Effective: 1952-12-05 to 2022-09-08").assertIsDisplayed()
    }

    @Test
    fun testSectionEditor_parentSectionDropdownIncludesScopeToDisambiguateNames() {
        val cwQeii =
            CatalogSectionModel(
                id = "sec_cw_qeii",
                categoryId = "cat_stamps",
                name = "Queen Elizabeth II",
                countryGroupId = "group_commonwealth",
                countryGroupIds = listOf("group_commonwealth"),
                startYear = 1952L,
                endYear = 2022L,
            )
        val gbQeii =
            CatalogSectionModel(
                id = "sec_gb_qeii",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "Queen Elizabeth II",
                startYear = 1952L,
                endYear = 2022L,
            )

        composeTestRule.setContent {
            SectionEditor(
                sections = listOf(cwQeii, gbQeii),
                categories = categories,
                countries = countries,
                countryGroups = countryGroups,
                editingSection = null,
                deletingSection = null,
                isAdding = true,
                appError = null,
                selectedCategoryId = "cat_stamps",
                selectedCountryId = "co_gb",
                onSelectCategory = {},
                onSelectCountry = {},
                onSetAdding = {},
                onSetEditing = {},
                onAttemptDelete = {},
                onConfirmDelete = {},
                onCancelDelete = {},
                onSave = {},
                onClearError = {},
            )
        }

        composeTestRule.onNodeWithText("None (Top-Level Section)").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Queen Elizabeth II (Commonwealth)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Queen Elizabeth II (United Kingdom)").assertIsDisplayed()
    }
}
