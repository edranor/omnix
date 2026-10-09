package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CatalogSearchBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testCatalogSearchBar_CloseButtonInvokesCallback() {
        var closed = false

        composeTestRule.setContent {
            CatalogSearchBar(
                searchQuery = "test query",
                searchChips = emptyList(),
                searchModeRawText = true,
                onSearchModeRawTextChange = {},
                onSearchQueryChange = {},
                onShowAdvancedSearch = {},
                onClose = { closed = true },
            )
        }

        val closeButton = composeTestRule.onNodeWithContentDescription("Close search bar")
        closeButton.assertIsDisplayed()
        closeButton.performClick()
        assertTrue(closed)
    }

    @Test
    fun testCatalogSearchBar_ClearSearchInvokesCallback() {
        var updatedQuery: String? = null

        composeTestRule.setContent {
            CatalogSearchBar(
                searchQuery = "coins",
                searchChips = emptyList(),
                searchModeRawText = true,
                onSearchModeRawTextChange = {},
                onSearchQueryChange = { updatedQuery = it },
                onShowAdvancedSearch = {},
                onClose = {},
            )
        }

        val clearButton = composeTestRule.onNodeWithContentDescription("Clear search")
        clearButton.assertIsDisplayed()
        clearButton.performClick()
        assertEquals("", updatedQuery)
    }

    @Test
    fun testCatalogSearchBar_WhenSearchQueryEmpty_ClearSearchNotDisplayed() {
        composeTestRule.setContent {
            CatalogSearchBar(
                searchQuery = "",
                searchChips = emptyList(),
                searchModeRawText = true,
                onSearchModeRawTextChange = {},
                onSearchQueryChange = {},
                onShowAdvancedSearch = {},
                onClose = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("Clear search").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Close search bar").assertIsDisplayed()
    }

    @Test
    fun testCatalogSearchBar_TypingRetainsFocus() {
        var query by androidx.compose.runtime.mutableStateOf("")

        composeTestRule.setContent {
            CatalogSearchBar(
                searchQuery = query,
                searchChips = emptyList(),
                searchModeRawText = true,
                onSearchModeRawTextChange = {},
                onSearchQueryChange = { query = it },
                onShowAdvancedSearch = {},
                onClose = {},
            )
        }

        val textField = composeTestRule.onNode(hasSetTextAction())
        textField.performClick()
        textField.assertIsFocused()
        textField.performTextInput("a")
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasSetTextAction()).assertIsFocused()
        composeTestRule.onNode(hasSetTextAction()).performTextInput("b")
        composeTestRule.waitForIdle()
        assertEquals("ab", query)
    }

    @Test
    fun testCatalogSearchBar_WhenSearchQueryEmpty_ShortcutBadgeDisplayed() {
        composeTestRule.setContent {
            CatalogSearchBar(
                searchQuery = "",
                searchChips = emptyList(),
                searchModeRawText = true,
                onSearchModeRawTextChange = {},
                onSearchQueryChange = {},
                onShowAdvancedSearch = {},
                onClose = {},
            )
        }

        composeTestRule.onNodeWithText("Ctrl+F").assertIsDisplayed()
    }
}
