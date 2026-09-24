package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CatalogSearchBarFocusTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testContinuousTypingWithStableFilterKeyMaintainsFocusAcrossMultipleKeystrokes() {
        var searchQuery by mutableStateOf("")
        val showSearchBar = true

        composeTestRule.setContent {
            MaterialTheme {
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.testTag("search_field"),
                    )

                    // Stable filterKey omitting searchQuery prevents destructive recomposition
                    val filterKey = "activeDb__activeCat"
                    key(filterKey) {
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .testTag("lazy_column")
                                    .pageUpDownScroll(listState, autoFocus = !showSearchBar),
                        ) {
                            items(20) { index ->
                                Text("Item $index (Query: $searchQuery)")
                            }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        val textField = composeTestRule.onNode(hasSetTextAction())
        textField.performClick()
        textField.assertIsFocused()

        val queryToType = "GB 463"
        for (char in queryToType) {
            textField.performTextInput(char.toString())
            composeTestRule.waitForIdle()
            composeTestRule.onNode(hasSetTextAction()).assertIsFocused()
        }

        assertEquals("GB 463", searchQuery)
    }

    @Test
    fun testTypingWhenItemsTransitionFromEmptyToPopulatedMaintainsFocus() {
        var searchQuery by mutableStateOf("none")
        var itemsList by mutableStateOf(emptyList<String>())
        val showSearchBar = true

        composeTestRule.setContent {
            MaterialTheme {
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                    )

                    if (itemsList.isEmpty()) {
                        Text("No items found")
                    } else {
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .pageUpDownScroll(listState, autoFocus = !showSearchBar),
                        ) {
                            items(itemsList.size) { index ->
                                Text("Item ${itemsList[index]}")
                            }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        val textField = composeTestRule.onNode(hasSetTextAction())
        textField.performClick()
        textField.assertIsFocused()

        // As user types, items are populated (simulating backend/reactive query results)
        itemsList = listOf("Result 1", "Result 2", "Result 3")
        textField.performTextInput("a")
        composeTestRule.waitForIdle()

        // Focus must remain on the search field rather than being stolen by newly mounted LazyColumn
        composeTestRule.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun testClickingLazyListGainsFocusWhenAutoFocusIsFalse() {
        var searchQuery by mutableStateOf("")
        val showSearchBar = true

        composeTestRule.setContent {
            MaterialTheme {
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                    )

                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .testTag("list_container")
                                .pageUpDownScroll(listState, autoFocus = !showSearchBar),
                    ) {
                        items(10) { index ->
                            Text("Item $index")
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        val textField = composeTestRule.onNode(hasSetTextAction())
        textField.performClick()
        textField.assertIsFocused()

        // Clicking the list container should transfer focus to it for PageUp/PageDown navigation
        composeTestRule.onNodeWithTag("list_container").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("list_container").assertIsFocused()
    }
}
