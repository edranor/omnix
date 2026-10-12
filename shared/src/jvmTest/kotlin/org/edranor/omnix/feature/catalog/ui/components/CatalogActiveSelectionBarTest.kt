package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CatalogActiveSelectionBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testCatalogActiveSelectionBar_doesNotShowWhenNoSelectionAndNoFilter() {
        composeTestRule.setContent {
            CatalogActiveSelectionBar(
                onClearCountry = {},
                onClearCountryGroup = {},
                onClearSection = {},
                onClearSet = {},
                onClearTheme = {},
                onClearAll = {},
            )
        }

        composeTestRule.onNodeWithText("Selection:").assertDoesNotExist()
        composeTestRule.onNodeWithText("Filter:").assertDoesNotExist()
        composeTestRule.onNodeWithText("Active:").assertDoesNotExist()
    }

    @Test
    fun testCatalogActiveSelectionBar_displaysScopeSelectionsAndHandlesDismiss() {
        var countryCleared = false
        var sectionCleared = false
        var allCleared = false

        composeTestRule.setContent {
            CatalogActiveSelectionBar(
                countryName = "GB",
                sectionName = "KGVI",
                onClearCountry = { countryCleared = true },
                onClearCountryGroup = {},
                onClearSection = { sectionCleared = true },
                onClearSet = {},
                onClearTheme = {},
                onClearAll = { allCleared = true },
            )
        }

        composeTestRule.onNodeWithText("Selection:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Country: GB").assertIsDisplayed()
        composeTestRule.onNodeWithText("Section: KGVI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear All").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Remove Country: GB").performClick()
        assertTrue(countryCleared)

        composeTestRule.onNodeWithText("Clear All").performClick()
        assertTrue(allCleared)
    }

    @Test
    fun testCatalogActiveSelectionBar_displaysFilterOnly() {
        var filterCleared = false

        composeTestRule.setContent {
            CatalogActiveSelectionBar(
                filterName = "Missing",
                onClearCountry = {},
                onClearCountryGroup = {},
                onClearSection = {},
                onClearSet = {},
                onClearTheme = {},
                onClearFilter = { filterCleared = true },
                onClearAll = {},
            )
        }

        composeTestRule.onNodeWithText("Filter:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Filter: Missing").assertIsDisplayed()
        // With single item (count == 1), Clear All should not be shown
        composeTestRule.onNodeWithText("Clear All").assertDoesNotExist()

        composeTestRule.onNodeWithContentDescription("Remove Filter: Missing").performClick()
        assertTrue(filterCleared)
    }

    @Test
    fun testCatalogActiveSelectionBar_displaysActiveHeaderWhenBothSelectionAndFilterPresent() {
        var filterCleared = false
        var countryCleared = false
        var allCleared = false

        composeTestRule.setContent {
            CatalogActiveSelectionBar(
                countryName = "France",
                filterName = "Airmail",
                onClearCountry = { countryCleared = true },
                onClearCountryGroup = {},
                onClearSection = {},
                onClearSet = {},
                onClearTheme = {},
                onClearFilter = { filterCleared = true },
                onClearAll = { allCleared = true },
            )
        }

        composeTestRule.onNodeWithText("Active:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Country: France").assertIsDisplayed()
        composeTestRule.onNodeWithText("Filter: Airmail").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear All").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Remove Filter: Airmail").performClick()
        assertTrue(filterCleared)

        composeTestRule.onNodeWithContentDescription("Remove Country: France").performClick()
        assertTrue(countryCleared)

        composeTestRule.onNodeWithText("Clear All").performClick()
        assertTrue(allCleared)
    }
}
