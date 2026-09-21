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
}
