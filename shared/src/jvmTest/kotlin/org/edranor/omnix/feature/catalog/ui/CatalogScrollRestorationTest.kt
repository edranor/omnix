package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CatalogScrollRestorationTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun listScrollPositionPreservedOnInitialCompositionAndResetOnQueryChange() {
        var searchQuery by mutableStateOf("")
        var sortQuery by mutableStateOf("year ASC")
        var observedIndex = -1
        var observedOffset = -1

        composeTestRule.setContent {
            val listState =
                rememberLazyListState(
                    initialFirstVisibleItemIndex = 12,
                    initialFirstVisibleItemScrollOffset = 20,
                )
            val gridState = rememberLazyGridState()

            ResetScrollOnQueryChange(
                searchQuery = searchQuery,
                sortQuery = sortQuery,
                isGallery = false,
                listState = listState,
                gridState = gridState,
            )

            observedIndex = listState.firstVisibleItemIndex
            observedOffset = listState.firstVisibleItemScrollOffset

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(50) { index ->
                    Box(modifier = Modifier.height(60.dp)) {
                        Text("Item $index")
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(12, observedIndex)
        assertEquals(20, observedOffset)

        // Changing searchQuery should scroll back to top
        composeTestRule.runOnIdle {
            searchQuery = "1937"
        }
        composeTestRule.waitForIdle()
        assertEquals(0, observedIndex)
        assertEquals(0, observedOffset)
    }

    @Test
    fun galleryScrollPositionPreservedOnInitialCompositionAndResetOnSortChange() {
        var searchQuery by mutableStateOf("")
        var sortQuery by mutableStateOf("year ASC")
        var observedIndex = -1

        composeTestRule.setContent {
            val listState = rememberLazyListState()
            val gridState =
                rememberLazyGridState(
                    initialFirstVisibleItemIndex = 10,
                    initialFirstVisibleItemScrollOffset = 0,
                )

            ResetScrollOnQueryChange(
                searchQuery = searchQuery,
                sortQuery = sortQuery,
                isGallery = true,
                listState = listState,
                gridState = gridState,
            )

            observedIndex = gridState.firstVisibleItemIndex

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(50) { index ->
                    Box(modifier = Modifier.height(100.dp)) {
                        Text("Card $index")
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(10, observedIndex)

        // Changing sortQuery should scroll back to top
        composeTestRule.runOnIdle {
            sortQuery = "year DESC"
        }
        composeTestRule.waitForIdle()
        assertEquals(0, observedIndex)
    }
}
