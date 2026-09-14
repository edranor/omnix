package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CatalogCardViewTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createDummyItem(
        id: String,
        title: String,
    ) = ReferenceItemModel(
        id = id,
        categoryId = CategoryId("cat-1"),
        categoryCode = null,
        categoryName = null,
        countryId = CountryId("country-1"),
        countryName = "UK",
        countryShortName = null,
        title = title,
        issueYear = 1840L,
        issueDate = "1840-05-06",
        issueDateNum = null,
        faceValue = "1d",
        faceValueNum = 1.0,
        denominationId = null,
        denominationName = "Penny",
        denominationSymbol = "d",
        denominationDisplayName = "Penny",
        denominationIsSymbolPrefix = false,
        catalogCode = "SG-$id",
        defaultCatalogName = "SG",
        defaultCatalogFullName = null,
        allCatalogs = emptyList(),
        primaryImage = null,
        altImage = null,
        images = emptyList(),
        details = emptyMap(),
    )

    @Test
    fun testCardView_pageDownScrollsWhenClickingCardAfterTextFieldFocused() {
        val items = (1..50).map { createDummyItem("item-$it", "Item #$it") }
        val columns = listOf(TableColumn.CoreDetail("title", "Title"))

        lateinit var state: androidx.compose.foundation.lazy.LazyListState
        var text by mutableStateOf("search")
        val textFieldFocusRequester = FocusRequester()
        var textFieldFocused = false

        composeTestRule.setContent {
            val listState = rememberLazyListState()
            state = listState
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier =
                            Modifier
                                .focusRequester(textFieldFocusRequester)
                                .onFocusChanged { textFieldFocused = it.isFocused },
                    )
                    CatalogCardView(
                        items = items,
                        visibleColumns = columns,
                        onNextPage = {},
                        variantCache = emptyMap(),
                        onLoadMajorVariants = { _, _ -> },
                        onLoadMinorVariants = { _, _ -> },
                        onLoadOverprintVariants = { _, _ -> },
                        cardColumnSpacing = 16f,
                        cardImageSpacing = 16f,
                        cardImageSize = 100f,
                        cardMaxHeight = 100f,
                        cardTitleFieldCount = 1,
                        cardTitleFontSize = 14f,
                        cardTitleSpacing = 8f,
                        cardRepeatedTitleColumnIds = emptySet(),
                        cardShowImages = false,
                        onViewReferenceItem = {},
                        listState = listState,
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Focus the text field
        textFieldFocusRequester.requestFocus()
        composeTestRule.waitForIdle()
        assertTrue(textFieldFocused, "TextField should be focused")

        // User clicks on the card
        composeTestRule.onNodeWithText("Item #1").performClick()
        composeTestRule.waitForIdle()

        val initialIndex = state.firstVisibleItemIndex
        val initialOffset = state.firstVisibleItemScrollOffset

        // User presses PageDown in window
        composeTestRule.onRoot().performKeyInput {
            pressKey(Key.PageDown)
        }
        composeTestRule.waitForIdle()

        println(
            "Initial: index=$initialIndex, offset=$initialOffset; After: index=${state.firstVisibleItemIndex}, offset=${state.firstVisibleItemScrollOffset}",
        )
        assertTrue(
            state.firstVisibleItemIndex > initialIndex || state.firstVisibleItemScrollOffset > initialOffset,
            "Card view should scroll on PageDown after clicking a card",
        )
    }

    @Test
    fun testCardView_initialFocus_pageDownAndPageUpScroll() {
        val items = (1..50).map { createDummyItem("item-$it", "Item #$it") }
        val columns = listOf(TableColumn.CoreDetail("title", "Title"))

        lateinit var state: androidx.compose.foundation.lazy.LazyListState

        composeTestRule.setContent {
            val listState = rememberLazyListState()
            state = listState
            MaterialTheme {
                CatalogCardView(
                    items = items,
                    visibleColumns = columns,
                    onNextPage = {},
                    variantCache = emptyMap(),
                    onLoadMajorVariants = { _, _ -> },
                    onLoadMinorVariants = { _, _ -> },
                    onLoadOverprintVariants = { _, _ -> },
                    cardColumnSpacing = 16f,
                    cardImageSpacing = 16f,
                    cardImageSize = 100f,
                    cardMaxHeight = 100f,
                    cardTitleFieldCount = 1,
                    cardTitleFontSize = 14f,
                    cardTitleSpacing = 8f,
                    cardRepeatedTitleColumnIds = emptySet(),
                    cardShowImages = false,
                    onViewReferenceItem = {},
                    listState = listState,
                )
            }
        }

        composeTestRule.waitForIdle()

        val initialIndex = state.firstVisibleItemIndex
        val initialOffset = state.firstVisibleItemScrollOffset

        // User presses PageDown in window
        composeTestRule.onRoot().performKeyInput {
            pressKey(Key.PageDown)
        }
        composeTestRule.waitForIdle()

        val afterDownIndex = state.firstVisibleItemIndex
        val afterDownOffset = state.firstVisibleItemScrollOffset
        assertTrue(
            afterDownIndex > initialIndex || afterDownOffset > initialOffset,
            "Card view should scroll down on initial PageDown key event",
        )

        // User presses PageUp in window
        composeTestRule.onRoot().performKeyInput {
            pressKey(Key.PageUp)
        }
        composeTestRule.waitForIdle()

        val afterUpIndex = state.firstVisibleItemIndex
        val afterUpOffset = state.firstVisibleItemScrollOffset
        assertTrue(
            afterUpIndex < afterDownIndex || (afterUpIndex == afterDownIndex && afterUpOffset < afterDownOffset),
            "Card view should scroll back up on PageUp key event",
        )
    }

    @Test
    fun testCardView_pageDownScrollsWhenClickingContainerAfterTextFieldFocused() {
        val items = (1..50).map { createDummyItem("item-$it", "Item #$it") }
        val columns = listOf(TableColumn.CoreDetail("title", "Title"))

        lateinit var state: androidx.compose.foundation.lazy.LazyListState
        var text by mutableStateOf("search")
        val textFieldFocusRequester = FocusRequester()
        var textFieldFocused = false

        composeTestRule.setContent {
            val listState = rememberLazyListState()
            state = listState
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier =
                            Modifier
                                .focusRequester(textFieldFocusRequester)
                                .onFocusChanged { textFieldFocused = it.isFocused },
                    )
                    CatalogCardView(
                        items = items,
                        visibleColumns = columns,
                        onNextPage = {},
                        variantCache = emptyMap(),
                        onLoadMajorVariants = { _, _ -> },
                        onLoadMinorVariants = { _, _ -> },
                        onLoadOverprintVariants = { _, _ -> },
                        cardColumnSpacing = 16f,
                        cardImageSpacing = 16f,
                        cardImageSize = 100f,
                        cardMaxHeight = 100f,
                        cardTitleFieldCount = 1,
                        cardTitleFontSize = 14f,
                        cardTitleSpacing = 8f,
                        cardRepeatedTitleColumnIds = emptySet(),
                        cardShowImages = false,
                        onViewReferenceItem = {},
                        listState = listState,
                        modifier = Modifier.testTag("card_container"),
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Focus the text field
        textFieldFocusRequester.requestFocus()
        composeTestRule.waitForIdle()
        assertTrue(textFieldFocused, "TextField should be focused")

        // User clicks on the card view container
        composeTestRule.onNodeWithTag("card_container").performClick()
        composeTestRule.waitForIdle()

        val initialIndex = state.firstVisibleItemIndex
        val initialOffset = state.firstVisibleItemScrollOffset

        // User presses PageDown in window
        composeTestRule.onRoot().performKeyInput {
            pressKey(Key.PageDown)
        }
        composeTestRule.waitForIdle()

        assertTrue(
            state.firstVisibleItemIndex > initialIndex || state.firstVisibleItemScrollOffset > initialOffset,
            "Card view should scroll on PageDown after clicking the container",
        )
    }

    @Test
    fun testCardView_ctrlPageDown_doesNotScroll() {
        val items = (1..50).map { createDummyItem("item-$it", "Item #$it") }
        val columns = listOf(TableColumn.CoreDetail("title", "Title"))

        lateinit var state: androidx.compose.foundation.lazy.LazyListState

        composeTestRule.setContent {
            val listState = rememberLazyListState()
            state = listState
            MaterialTheme {
                CatalogCardView(
                    items = items,
                    visibleColumns = columns,
                    onNextPage = {},
                    variantCache = emptyMap(),
                    onLoadMajorVariants = { _, _ -> },
                    onLoadMinorVariants = { _, _ -> },
                    onLoadOverprintVariants = { _, _ -> },
                    cardColumnSpacing = 16f,
                    cardImageSpacing = 16f,
                    cardImageSize = 100f,
                    cardMaxHeight = 100f,
                    cardTitleFieldCount = 1,
                    cardTitleFontSize = 14f,
                    cardTitleSpacing = 8f,
                    cardRepeatedTitleColumnIds = emptySet(),
                    cardShowImages = false,
                    onViewReferenceItem = {},
                    listState = listState,
                )
            }
        }

        composeTestRule.waitForIdle()

        val initialIndex = state.firstVisibleItemIndex
        val initialOffset = state.firstVisibleItemScrollOffset

        // User presses Ctrl+PageDown in window - should be ignored
        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.CtrlLeft)
            pressKey(Key.PageDown)
            keyUp(Key.CtrlLeft)
        }
        composeTestRule.waitForIdle()

        kotlin.test.assertEquals(
            initialIndex,
            state.firstVisibleItemIndex,
            "Ctrl+PageDown should not scroll the card view",
        )
        kotlin.test.assertEquals(
            initialOffset,
            state.firstVisibleItemScrollOffset,
            "Ctrl+PageDown should not scroll the card view offset",
        )
    }

    @Test
    fun testCardView_readOnlyCards_allowPageDownAfterClick() {
        val items = (1..50).map { createDummyItem("item-$it", "Item #$it") }
        val columns = listOf(TableColumn.CoreDetail("title", "Title"))

        lateinit var state: androidx.compose.foundation.lazy.LazyListState
        var text by mutableStateOf("search")
        val textFieldFocusRequester = FocusRequester()
        var textFieldFocused = false

        composeTestRule.setContent {
            val listState = rememberLazyListState()
            state = listState
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier =
                            Modifier
                                .focusRequester(textFieldFocusRequester)
                                .onFocusChanged { textFieldFocused = it.isFocused },
                    )
                    CatalogCardView(
                        items = items,
                        visibleColumns = columns,
                        onNextPage = {},
                        variantCache = emptyMap(),
                        onLoadMajorVariants = { _, _ -> },
                        onLoadMinorVariants = { _, _ -> },
                        onLoadOverprintVariants = { _, _ -> },
                        cardColumnSpacing = 16f,
                        cardImageSpacing = 16f,
                        cardImageSize = 100f,
                        cardMaxHeight = 100f,
                        cardTitleFieldCount = 1,
                        cardTitleFontSize = 14f,
                        cardTitleSpacing = 8f,
                        cardRepeatedTitleColumnIds = emptySet(),
                        cardShowImages = false,
                        onViewReferenceItem = null,
                        listState = listState,
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Focus the text field
        textFieldFocusRequester.requestFocus()
        composeTestRule.waitForIdle()
        assertTrue(textFieldFocused, "TextField should be focused")

        // User clicks on read-only card
        composeTestRule.onNodeWithText("Item #1").performClick()
        composeTestRule.waitForIdle()

        val initialIndex = state.firstVisibleItemIndex
        val initialOffset = state.firstVisibleItemScrollOffset

        // User presses PageDown in window
        composeTestRule.onRoot().performKeyInput {
            pressKey(Key.PageDown)
        }
        composeTestRule.waitForIdle()

        assertTrue(
            state.firstVisibleItemIndex > initialIndex || state.firstVisibleItemScrollOffset > initialOffset,
            "Card view should scroll on PageDown after clicking a read-only card",
        )
    }
}
