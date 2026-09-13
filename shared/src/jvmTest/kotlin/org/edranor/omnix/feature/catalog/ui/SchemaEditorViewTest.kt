package org.edranor.omnix.feature.catalog.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SchemaEditorViewTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSchemaEditorView_listSourceSelectionAndUpdates() {
        var latestSchema: List<FieldDefinition> = emptyList()
        val initialSchema =
            listOf(
                FieldDefinition(
                    name = "Format",
                    label = "Format",
                    type = FieldDataType.LIST,
                ),
            )

        composeTestRule.setContent {
            SchemaEditorView(
                schema = initialSchema,
                onUpdateSchema = { latestSchema = it },
                onClose = {},
            )
        }

        // Initially accordion is collapsed. Click to expand "Format" field
        composeTestRule.onNodeWithText("Format").performClick()

        // List Source header and options should be displayed
        composeTestRule.onNodeWithText("List Source:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Existing Values").assertIsDisplayed()
        composeTestRule.onNodeWithText("Database Table").assertIsDisplayed()
        composeTestRule.onNodeWithText("Fixed Values").assertIsDisplayed()

        // 1. Switch to Database Table
        composeTestRule.onNodeWithText("Database Table").performClick()
        assertEquals(1, latestSchema.size)
        assertEquals("countries", latestSchema[0].select_list)
        assertNull(latestSchema[0].allowed_values)

        // Reference table button should be displayed showing "Countries"
        composeTestRule.onNodeWithText("Countries").assertIsDisplayed()

        // 2. Switch to Fixed Values
        composeTestRule.onNodeWithText("Fixed Values").performClick()
        assertEquals(1, latestSchema.size)
        assertNull(latestSchema[0].select_list)
        assertEquals(emptyList(), latestSchema[0].allowed_values)

        // Allowed Values text field should appear
        composeTestRule.onNodeWithText("Allowed Values (comma separated)").assertIsDisplayed()

        // Enter values
        composeTestRule.onNodeWithText("Allowed Values (comma separated)").performTextInput("Booklet, Sheet, Roll")
        assertEquals(1, latestSchema.size)
        assertNull(latestSchema[0].select_list)
        assertEquals(listOf("Booklet", "Sheet", "Roll"), latestSchema[0].allowed_values)

        // 3. Switch back to Existing Values
        composeTestRule.onNodeWithText("Existing Values").performClick()
        assertEquals(1, latestSchema.size)
        assertNull(latestSchema[0].select_list)
        assertNull(latestSchema[0].allowed_values)
    }

    @Test
    fun testSchemaEditorView_customTableSelectionAndTyping() {
        var latestSchema: List<FieldDefinition> = emptyList()
        val initialSchema =
            listOf(
                FieldDefinition(
                    name = "Currency",
                    label = "Currency",
                    type = FieldDataType.LIST,
                ),
            )

        composeTestRule.setContent {
            SchemaEditorView(
                schema = initialSchema,
                onUpdateSchema = { latestSchema = it },
                onClose = {},
            )
        }

        // Expand "Currency"
        composeTestRule.onNodeWithText("Currency").performClick()

        // Switch to Database Table (defaults to Countries)
        composeTestRule.onNodeWithText("Database Table").performClick()
        assertEquals("countries", latestSchema[0].select_list)

        // Open reference table dropdown and click "Custom..."
        composeTestRule.onNodeWithText("Countries").performClick()
        composeTestRule.onNodeWithText("Custom...").performClick()

        // Custom Table / Source Name text field MUST be displayed (not hidden/disappeared)
        composeTestRule.onNodeWithText("Custom Table / Source Name").assertIsDisplayed()

        // Type custom table name
        composeTestRule.onNodeWithText("Custom Table / Source Name").performTextInput("currencies")
        assertEquals(1, latestSchema.size)
        assertEquals("currencies", latestSchema[0].select_list)
        assertNull(latestSchema[0].allowed_values)

        // Dropdown button should reflect custom table name
        composeTestRule.onNodeWithText("Custom (currencies)").assertIsDisplayed()

        // Open dropdown and switch to "Publishers"
        composeTestRule.onNodeWithText("Custom (currencies)").performClick()
        composeTestRule.onNodeWithText("Publishers").performClick()
        assertEquals("publishers", latestSchema[0].select_list)
        composeTestRule.onNodeWithText("Custom Table / Source Name").assertDoesNotExist()

        // Open dropdown and switch to "Denominations"
        composeTestRule.onNodeWithText("Publishers").performClick()
        composeTestRule.onNodeWithText("Denominations").performClick()
        assertEquals("denominations", latestSchema[0].select_list)
    }

    @Test
    fun testSchemaEditorView_allowedValuesPreservesCommaWhileTyping() {
        var latestSchema: List<FieldDefinition> = emptyList()
        val initialSchema =
            listOf(
                FieldDefinition(
                    name = "Condition",
                    label = "Condition",
                    type = FieldDataType.LIST,
                ),
            )

        composeTestRule.setContent {
            SchemaEditorView(
                schema = initialSchema,
                onUpdateSchema = { latestSchema = it },
                onClose = {},
            )
        }

        composeTestRule.onNodeWithText("Condition").performClick()
        composeTestRule.onNodeWithText("Fixed Values").performClick()

        val inputNode = composeTestRule.onNodeWithText("Allowed Values (comma separated)")
        // Type first item with comma
        inputNode.performTextInput("Mint, ")
        // Comma and space should remain visible in the field
        inputNode.assertTextContains("Mint, ")
        assertEquals(listOf("Mint"), latestSchema[0].allowed_values)

        // Type second item
        inputNode.performTextInput("Used")
        inputNode.assertTextContains("Mint, Used")
        assertEquals(listOf("Mint", "Used"), latestSchema[0].allowed_values)
    }
}
