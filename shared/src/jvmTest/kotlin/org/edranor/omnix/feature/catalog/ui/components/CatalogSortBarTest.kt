package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.domain.query.SortExpr
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CatalogSortBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testCatalogSortBar_VisualChipsRendering() {
        val chips =
            listOf(
                SortExpr("catalog.code", isAscending = true),
                SortExpr("purchase_price", isAscending = false),
            )

        composeTestRule.setContent {
            CatalogSortBar(
                sortQuery = "catalog.code ASC, purchase_price DESC",
                sortChips = chips,
                sortModeRawText = false,
                onSortModeRawTextChange = {},
                onSortQueryChange = {},
                onShowAdvancedSort = {},
            )
        }

        composeTestRule.onNodeWithText("Catalog Code").assertIsDisplayed()
        composeTestRule.onNodeWithText("Purchase Price").assertIsDisplayed()
    }

    @Test
    fun testCatalogSortBar_CloseButtonInvokesCallback() {
        var closed = false

        composeTestRule.setContent {
            CatalogSortBar(
                sortQuery = "catalog.code ASC",
                sortChips = listOf(SortExpr("catalog.code", isAscending = true)),
                sortModeRawText = false,
                onSortModeRawTextChange = {},
                onSortQueryChange = {},
                onShowAdvancedSort = {},
                onClose = { closed = true },
            )
        }

        val closeButton = composeTestRule.onNodeWithContentDescription("Close sort bar")
        closeButton.assertIsDisplayed()
        closeButton.performClick()
        assertTrue(closed)
    }

    @Test
    fun testCatalogSortBar_ClearSortInvokesCallback() {
        var updatedQuery: String? = null

        composeTestRule.setContent {
            CatalogSortBar(
                sortQuery = "catalog.code ASC",
                sortChips = listOf(SortExpr("catalog.code", isAscending = true)),
                sortModeRawText = false,
                onSortModeRawTextChange = {},
                onSortQueryChange = { updatedQuery = it },
                onShowAdvancedSort = {},
                onClose = {},
            )
        }

        val clearButton = composeTestRule.onNodeWithContentDescription("Clear sort")
        clearButton.assertIsDisplayed()
        clearButton.performClick()
        kotlin.test.assertEquals("", updatedQuery)
    }

    @Test
    fun testCatalogSortBar_RawTextModeDisplaysRawQuery() {
        composeTestRule.setContent {
            CatalogSortBar(
                sortQuery = "catalog.code ASC",
                sortChips = emptyList(),
                sortModeRawText = true,
                onSortModeRawTextChange = {},
                onSortQueryChange = {},
                onShowAdvancedSort = {},
            )
        }

        composeTestRule.onNodeWithText("catalog.code ASC").assertIsDisplayed()
    }
}
