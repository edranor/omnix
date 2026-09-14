package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class LazyColumnDescendantFocusTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testWhenChildInLazyColumnIsFocused_pageDownScrollsLazyColumn() {
        lateinit var listState: androidx.compose.foundation.lazy.LazyListState
        val childFocusRequester = FocusRequester()
        var childFocused = false

        composeTestRule.setContent {
            listState = rememberLazyListState()
            MaterialTheme {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.pageUpDownScroll(listState),
                ) {
                    items(50) { index ->
                        Button(
                            onClick = {},
                            modifier =
                                if (index == 0) {
                                    Modifier
                                        .focusRequester(childFocusRequester)
                                        .onFocusChanged { childFocused = it.isFocused }
                                } else {
                                    Modifier
                                },
                        ) {
                            Text("Button $index")
                        }
                    }
                }
            }
        }

        composeTestRule.waitForIdle()

        // Explicitly focus the child inside LazyColumn
        childFocusRequester.requestFocus()
        composeTestRule.waitForIdle()
        assertTrue(childFocused, "Child inside LazyColumn should be focused")

        val initialIndex = listState.firstVisibleItemIndex
        val initialOffset = listState.firstVisibleItemScrollOffset

        // Press PageDown
        composeTestRule.onRoot().performKeyInput {
            pressKey(Key.PageDown)
        }
        composeTestRule.waitForIdle()

        println(
            "Initial: index=$initialIndex, offset=$initialOffset; After: index=${listState.firstVisibleItemIndex}, offset=${listState.firstVisibleItemScrollOffset}",
        )
        assertTrue(listState.firstVisibleItemIndex > initialIndex || listState.firstVisibleItemScrollOffset > initialOffset)
    }
}
