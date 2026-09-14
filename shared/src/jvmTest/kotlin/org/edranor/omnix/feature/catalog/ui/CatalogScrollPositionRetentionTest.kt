package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.edranor.omnix.feature.catalog.presentation.CatalogScrollPosition
import org.edranor.omnix.ui.components.table.LayoutMode
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CatalogScrollPositionRetentionTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun SimulatedCatalogScreen(
        layoutMode: LayoutMode,
        filterKey: String,
        scrollPositions: MutableMap<LayoutMode, CatalogScrollPosition>,
        onCaptureListState: (LazyListState) -> Unit = {},
        onCaptureGridState: (LazyGridState) -> Unit = {},
    ) {
        key(filterKey, layoutMode) {
            val maxIndex = 99
            val isGallery = layoutMode == LayoutMode.GALLERY

            val listState: LazyListState
            val gridState: LazyGridState

            if (isGallery) {
                val galleryScroll = scrollPositions[LayoutMode.GALLERY] ?: CatalogScrollPosition()
                val initialGalleryIndex = galleryScroll.index.coerceIn(0, maxIndex)
                val initialGalleryOffset =
                    if (initialGalleryIndex == galleryScroll.index) galleryScroll.offset else 0
                gridState =
                    rememberLazyGridState(
                        initialFirstVisibleItemIndex = initialGalleryIndex,
                        initialFirstVisibleItemScrollOffset = initialGalleryOffset,
                    )
                listState = rememberLazyListState()

                LaunchedEffect(gridState) {
                    snapshotFlow {
                        gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
                    }.collect { (index, offset) ->
                        scrollPositions[LayoutMode.GALLERY] = CatalogScrollPosition(index, offset)
                    }
                }

                DisposableEffect(gridState) {
                    onDispose {
                        scrollPositions[LayoutMode.GALLERY] =
                            CatalogScrollPosition(
                                gridState.firstVisibleItemIndex,
                                gridState.firstVisibleItemScrollOffset,
                            )
                    }
                }
            } else {
                val listScroll = scrollPositions[layoutMode] ?: CatalogScrollPosition()
                val initialListIndex = listScroll.index.coerceIn(0, maxIndex)
                val initialListOffset =
                    if (initialListIndex == listScroll.index) listScroll.offset else 0
                listState =
                    rememberLazyListState(
                        initialFirstVisibleItemIndex = initialListIndex,
                        initialFirstVisibleItemScrollOffset = initialListOffset,
                    )
                gridState = rememberLazyGridState()

                LaunchedEffect(listState, layoutMode) {
                    snapshotFlow {
                        listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                    }.collect { (index, offset) ->
                        scrollPositions[layoutMode] = CatalogScrollPosition(index, offset)
                    }
                }

                DisposableEffect(listState, layoutMode) {
                    onDispose {
                        scrollPositions[layoutMode] =
                            CatalogScrollPosition(
                                listState.firstVisibleItemIndex,
                                listState.firstVisibleItemScrollOffset,
                            )
                    }
                }
            }

            onCaptureListState(listState)
            onCaptureGridState(gridState)

            if (isGallery) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = gridState,
                    modifier = Modifier.size(300.dp, 200.dp),
                ) {
                    items(100) { index ->
                        Text("Gallery Item $index", modifier = Modifier.height(50.dp))
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.size(300.dp, 200.dp),
                ) {
                    items(100) { index ->
                        Text("List Item $index", modifier = Modifier.height(50.dp))
                    }
                }
            }
        }
    }

    @Test
    fun testTableScrollPositionRememberedAfterNavigatingToDetailsAndBack() {
        var isDetailsScreen by mutableStateOf(false)
        val scrollPositions = mutableMapOf<LayoutMode, CatalogScrollPosition>()
        lateinit var capturedListState: LazyListState

        composeTestRule.setContent {
            if (!isDetailsScreen) {
                SimulatedCatalogScreen(
                    layoutMode = LayoutMode.TABLE,
                    filterKey = "db__search__cat__sort",
                    scrollPositions = scrollPositions,
                    onCaptureListState = { capturedListState = it },
                )
            } else {
                Text("Details Screen")
            }
        }

        // Scroll to item 25 with offset 30
        composeTestRule.runOnIdle {
            runBlocking {
                capturedListState.scrollToItem(25, 30)
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(25, capturedListState.firstVisibleItemIndex)
        assertEquals(30, capturedListState.firstVisibleItemScrollOffset)

        // Navigate away to details screen
        composeTestRule.runOnIdle {
            isDetailsScreen = true
        }
        composeTestRule.waitForIdle()

        assertEquals(25, scrollPositions[LayoutMode.TABLE]?.index)
        assertEquals(30, scrollPositions[LayoutMode.TABLE]?.offset)

        // Return from details screen
        composeTestRule.runOnIdle {
            isDetailsScreen = false
        }
        composeTestRule.waitForIdle()

        // Verify scroll position was restored
        assertEquals(25, capturedListState.firstVisibleItemIndex)
        assertEquals(30, capturedListState.firstVisibleItemScrollOffset)
    }

    @Test
    fun testCardScrollPositionRememberedAfterNavigatingToDetailsAndBack() {
        var isDetailsScreen by mutableStateOf(false)
        val scrollPositions = mutableMapOf<LayoutMode, CatalogScrollPosition>()
        lateinit var capturedListState: LazyListState

        composeTestRule.setContent {
            if (!isDetailsScreen) {
                SimulatedCatalogScreen(
                    layoutMode = LayoutMode.CARD,
                    filterKey = "db__search__cat__sort",
                    scrollPositions = scrollPositions,
                    onCaptureListState = { capturedListState = it },
                )
            } else {
                Text("Details Screen")
            }
        }

        // Scroll to item 18 with offset 22
        composeTestRule.runOnIdle {
            runBlocking {
                capturedListState.scrollToItem(18, 22)
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(18, capturedListState.firstVisibleItemIndex)
        assertEquals(22, capturedListState.firstVisibleItemScrollOffset)

        // Navigate away to details screen
        composeTestRule.runOnIdle {
            isDetailsScreen = true
        }
        composeTestRule.waitForIdle()

        assertEquals(18, scrollPositions[LayoutMode.CARD]?.index)
        assertEquals(22, scrollPositions[LayoutMode.CARD]?.offset)

        // Return from details screen
        composeTestRule.runOnIdle {
            isDetailsScreen = false
        }
        composeTestRule.waitForIdle()

        // Verify scroll position was restored
        assertEquals(18, capturedListState.firstVisibleItemIndex)
        assertEquals(22, capturedListState.firstVisibleItemScrollOffset)
    }

    @Test
    fun testGalleryScrollPositionRememberedAfterNavigatingToDetailsAndBack() {
        var isDetailsScreen by mutableStateOf(false)
        val scrollPositions = mutableMapOf<LayoutMode, CatalogScrollPosition>()
        lateinit var capturedGridState: LazyGridState

        composeTestRule.setContent {
            if (!isDetailsScreen) {
                SimulatedCatalogScreen(
                    layoutMode = LayoutMode.GALLERY,
                    filterKey = "db__search__cat__sort",
                    scrollPositions = scrollPositions,
                    onCaptureGridState = { capturedGridState = it },
                )
            } else {
                Text("Details Screen")
            }
        }

        // Scroll to item 33 with offset 15
        composeTestRule.runOnIdle {
            runBlocking {
                capturedGridState.scrollToItem(33, 15)
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(33, capturedGridState.firstVisibleItemIndex)
        assertEquals(15, capturedGridState.firstVisibleItemScrollOffset)

        // Navigate away to details screen
        composeTestRule.runOnIdle {
            isDetailsScreen = true
        }
        composeTestRule.waitForIdle()

        // Critical check: grid scroll position was saved and NOT overwritten by dummy listState
        assertEquals(33, scrollPositions[LayoutMode.GALLERY]?.index)
        assertEquals(15, scrollPositions[LayoutMode.GALLERY]?.offset)

        // Return from details screen
        composeTestRule.runOnIdle {
            isDetailsScreen = false
        }
        composeTestRule.waitForIdle()

        // Verify gallery scroll position was restored
        assertEquals(33, capturedGridState.firstVisibleItemIndex)
        assertEquals(15, capturedGridState.firstVisibleItemScrollOffset)
    }

    @Test
    fun testScrollPositionsPreservedAcrossViewSwitching() {
        var activeLayoutMode by mutableStateOf(LayoutMode.TABLE)
        val scrollPositions = mutableMapOf<LayoutMode, CatalogScrollPosition>()
        var capturedListState: LazyListState? = null
        var capturedGridState: LazyGridState? = null

        composeTestRule.setContent {
            SimulatedCatalogScreen(
                layoutMode = activeLayoutMode,
                filterKey = "db__search__cat__sort",
                scrollPositions = scrollPositions,
                onCaptureListState = { capturedListState = it },
                onCaptureGridState = { capturedGridState = it },
            )
        }

        // 1. Scroll TABLE to item 20 with offset 10
        composeTestRule.runOnIdle {
            runBlocking {
                capturedListState?.scrollToItem(20, 10)
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(20, capturedListState?.firstVisibleItemIndex)
        assertEquals(10, capturedListState?.firstVisibleItemScrollOffset)

        // 2. Switch to GALLERY
        composeTestRule.runOnIdle {
            activeLayoutMode = LayoutMode.GALLERY
        }
        composeTestRule.waitForIdle()

        // 3. Scroll GALLERY to item 45 with offset 5
        composeTestRule.runOnIdle {
            runBlocking {
                capturedGridState?.scrollToItem(45, 5)
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(45, capturedGridState?.firstVisibleItemIndex)
        assertEquals(5, capturedGridState?.firstVisibleItemScrollOffset)

        // 4. Switch to CARD
        composeTestRule.runOnIdle {
            activeLayoutMode = LayoutMode.CARD
        }
        composeTestRule.waitForIdle()

        // 5. Scroll CARD to item 60 with offset 12
        composeTestRule.runOnIdle {
            runBlocking {
                capturedListState?.scrollToItem(60, 12)
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(60, capturedListState?.firstVisibleItemIndex)
        assertEquals(12, capturedListState?.firstVisibleItemScrollOffset)

        // 6. Switch back to TABLE -> should restore TABLE's scroll position (20, 10)
        composeTestRule.runOnIdle {
            activeLayoutMode = LayoutMode.TABLE
        }
        composeTestRule.waitForIdle()
        assertEquals(20, capturedListState?.firstVisibleItemIndex)
        assertEquals(10, capturedListState?.firstVisibleItemScrollOffset)

        // 7. Switch back to GALLERY -> should restore GALLERY's scroll position (45, 5)
        composeTestRule.runOnIdle {
            activeLayoutMode = LayoutMode.GALLERY
        }
        composeTestRule.waitForIdle()
        assertEquals(45, capturedGridState?.firstVisibleItemIndex)
        assertEquals(5, capturedGridState?.firstVisibleItemScrollOffset)

        // 8. Switch back to CARD -> should restore CARD's scroll position (60, 12)
        composeTestRule.runOnIdle {
            activeLayoutMode = LayoutMode.CARD
        }
        composeTestRule.waitForIdle()
        assertEquals(60, capturedListState?.firstVisibleItemIndex)
        assertEquals(12, capturedListState?.firstVisibleItemScrollOffset)
    }

    @Test
    fun testFilterKeyChangeResetsScrollPosition() {
        var filterKey by mutableStateOf("db1__query1__cat1__sort1")
        val scrollPositions = mutableMapOf<LayoutMode, CatalogScrollPosition>()
        lateinit var capturedListState: LazyListState

        composeTestRule.setContent {
            SimulatedCatalogScreen(
                layoutMode = LayoutMode.TABLE,
                filterKey = filterKey,
                scrollPositions = scrollPositions,
                onCaptureListState = { capturedListState = it },
            )
        }

        // Scroll to item 25 with offset 30
        composeTestRule.runOnIdle {
            runBlocking {
                capturedListState.scrollToItem(25, 30)
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(25, capturedListState.firstVisibleItemIndex)

        // Change filterKey and clear scroll positions (as ViewModel would do)
        composeTestRule.runOnIdle {
            scrollPositions.clear()
            filterKey = "db1__query2__cat1__sort1"
        }
        composeTestRule.waitForIdle()

        // List state resets to top
        assertEquals(0, capturedListState.firstVisibleItemIndex)
        assertEquals(0, capturedListState.firstVisibleItemScrollOffset)
    }
}
