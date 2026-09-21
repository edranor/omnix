package org.edranor.omnix.feature.catalog.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.ui.components.table.LayoutMode
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class ColumnSettingsPanelTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testColumnSettingsPanel_cardModeDisplaysWrapAndReserveSpace() {
        val column = TableColumn.CoreDetail("desc", "Description")
        var toggledWrapCol: TableColumn? = null
        var toggledWrapValue: Boolean? = null
        var toggledReserveCol: TableColumn? = null
        var toggledReserveValue: Boolean? = null

        val state =
            ColumnSettingsState(
                visibleColumns = listOf(column),
                availableColumns = listOf(column),
                layoutMode = LayoutMode.CARD,
                columnWraps = mapOf("desc" to false),
                columnReserveSpaces = mapOf("desc" to false),
            )

        val events =
            ColumnSettingsEvents(
                onWrapChange = { col, wrap ->
                    toggledWrapCol = col
                    toggledWrapValue = wrap
                },
                onReserveSpaceChange = { col, rs ->
                    toggledReserveCol = col
                    toggledReserveValue = rs
                },
            )

        composeTestRule.setContent {
            MaterialTheme {
                ColumnSettingsPanel(
                    state = state,
                    events = events,
                )
            }
        }

        // Expand the column row by clicking the column title
        composeTestRule.onNodeWithText("Description").performClick()
        composeTestRule.waitForIdle()

        // Verify Wrap and Reserve Space checkboxes exist and are displayed
        composeTestRule.onNodeWithText("Wrap").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reserve Space").assertIsDisplayed()

        // Toggle Wrap
        composeTestRule.onNodeWithText("Wrap").performClick()
        assertEquals(column, toggledWrapCol)
        assertEquals(true, toggledWrapValue)

        // Toggle Reserve Space
        composeTestRule.onNodeWithText("Reserve Space").performClick()
        assertEquals(column, toggledReserveCol)
        assertEquals(true, toggledReserveValue)
    }

    @Test
    fun testColumnSettingsPanel_openSchemaEditorCallsCallback() {
        var schemaEditorOpened = false
        val column = TableColumn.CoreDetail("desc", "Description")
        val state =
            ColumnSettingsState(
                visibleColumns = listOf(column),
                availableColumns = listOf(column),
            )
        val events =
            ColumnSettingsEvents(
                onOpenSchemaEditor = { schemaEditorOpened = true },
            )

        composeTestRule.setContent {
            MaterialTheme {
                ColumnSettingsPanel(
                    state = state,
                    events = events,
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Open Custom Fields Editor").performClick()
        kotlin.test.assertTrue(schemaEditorOpened)
    }

    @Test
    fun testColumnSettingsPanel_galleryMode_doesNotRenderForceSquareOrShowImages() {
        var toggledBreakRow: Boolean? = null
        val column = TableColumn.CoreDetail("desc", "Description")
        val state =
            ColumnSettingsState(
                visibleColumns = listOf(column),
                availableColumns = listOf(column),
                layoutMode = LayoutMode.GALLERY,
                galleryBreakRowOnShapeChange = false,
                galleryItemSize = 120f,
                galleryRowSpacing = 12f,
                galleryColumnSpacing = 12f,
            )
        val events =
            ColumnSettingsEvents(
                onGalleryBreakRowOnShapeChange = { toggledBreakRow = it },
            )

        composeTestRule.setContent {
            MaterialTheme {
                ColumnSettingsPanel(
                    state = state,
                    events = events,
                )
            }
        }

        // Verify redundant options are removed
        composeTestRule.onNodeWithText("Force Square Aspect").assertDoesNotExist()
        composeTestRule.onNodeWithText("Show Images").assertDoesNotExist()

        // Verify remaining gallery options are present
        composeTestRule.onNodeWithText("Item Size: 120 dp").assertIsDisplayed()
        composeTestRule.onNodeWithText("Row Spacing: 12 dp").assertIsDisplayed()
        composeTestRule.onNodeWithText("Column Spacing: 12 dp").assertIsDisplayed()
        composeTestRule.onNodeWithText("Break Rows on Shape Change").assertIsDisplayed()

        // Toggle Break Rows on Shape Change
        composeTestRule.onNodeWithText("Break Rows on Shape Change").performClick()
        assertEquals(true, toggledBreakRow)
    }

    @Test
    fun testColumnSettingsPanel_cardMode_displaysLabelWidthAndShowImagesCheckbox() {
        val column = TableColumn.CoreDetail("desc", "Description")
        var toggledShowImages = false
        val state =
            ColumnSettingsState(
                visibleColumns = listOf(column),
                availableColumns = listOf(column),
                layoutMode = LayoutMode.CARD,
                cardColumnWidth = 230f,
                cardLabelWidth = 80f,
                cardColumnSpacing = 32f,
                cardShowImages = true,
            )
        val events =
            ColumnSettingsEvents(
                onToggleCardShowImages = { toggledShowImages = true },
            )

        composeTestRule.setContent {
            MaterialTheme {
                ColumnSettingsPanel(
                    state = state,
                    events = events,
                )
            }
        }

        // Expand "Card Layout Options"
        composeTestRule.onNodeWithText("Card Layout Options").performClick()
        composeTestRule.waitForIdle()

        // Verify "Label Width: 80 dp" is displayed and "Label Column Width" does not exist
        composeTestRule.onNodeWithText("Column Width: 230 dp").assertIsDisplayed()
        composeTestRule.onNodeWithText("Label Width: 80 dp").assertIsDisplayed()
        composeTestRule.onNodeWithText("Label Column Width: 80 dp").assertDoesNotExist()

        // Verify Show Images checkbox is displayed and toggleable
        composeTestRule.onNodeWithText("Show Images").assertIsDisplayed()
        composeTestRule.onNodeWithText("Show Images").performClick()
        kotlin.test.assertTrue(toggledShowImages)
    }
}
