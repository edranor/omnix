package org.edranor.omnix.feature.catalog.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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

    @Test
    fun testSchemaEditorView_dualTabsAndContextAwareInitialTab() {
        val catalogSchema =
            listOf(
                FieldDefinition(name = "Format", label = "Catalog Format", type = FieldDataType.TEXT),
            )
        val inventorySchema =
            listOf(
                FieldDefinition(name = "Centering", label = "Stamp Centering", type = FieldDataType.TEXT),
            )

        // 1. Initialized with initialTab = INVENTORY
        composeTestRule.setContent {
            SchemaEditorView(
                schema = catalogSchema,
                inventorySchema = inventorySchema,
                initialTab = SchemaEditorTab.INVENTORY,
                onUpdateSchema = {},
                onUpdateInventorySchema = {},
                onClose = {},
            )
        }

        // Both tabs should be displayed
        composeTestRule.onNodeWithText("Catalog Schema").assertIsDisplayed()
        composeTestRule.onNodeWithText("Inventory Schema").assertIsDisplayed()

        // Inventory field should be displayed because initialTab is INVENTORY
        composeTestRule.onNodeWithText("Centering").assertIsDisplayed()

        // Switch to Catalog Schema tab
        composeTestRule.onNodeWithText("Catalog Schema").performClick()
        composeTestRule.onNodeWithText("Format").assertIsDisplayed()

        // Switch back to Inventory Schema tab
        composeTestRule.onNodeWithText("Inventory Schema").performClick()
        composeTestRule.onNodeWithText("Centering").assertIsDisplayed()
    }

    @Test
    fun testSchemaEditorView_inventorySchemaUpdate() {
        var latestInvSchema: List<FieldDefinition> = emptyList()
        val initialInventorySchema =
            listOf(
                FieldDefinition(name = "Gum", label = "Gum Condition", type = FieldDataType.TEXT),
            )

        composeTestRule.setContent {
            SchemaEditorView(
                schema = emptyList(),
                inventorySchema = initialInventorySchema,
                initialTab = SchemaEditorTab.INVENTORY,
                onUpdateSchema = {},
                onUpdateInventorySchema = { latestInvSchema = it },
                onClose = {},
            )
        }

        // Expand "Gum" field
        composeTestRule.onNodeWithText("Gum").performClick()

        // Verify label field is displayed and edit label
        val labelField = composeTestRule.onNode(hasSetTextAction() and hasText("Gum Condition"))
        labelField.assertIsDisplayed()
        labelField.performTextReplacement("Original Gum Status")

        assertEquals(1, latestInvSchema.size)
        assertEquals("Original Gum Status", latestInvSchema[0].label)
    }

    @Test
    fun testSchemaEditorView_saveAsBlueprint() {
        var catalogBlueprintSaved = false
        var inventoryBlueprintSaved = false
        val catalogSchema = listOf(FieldDefinition(name = "Format", type = FieldDataType.TEXT))
        val inventorySchema = listOf(FieldDefinition(name = "Centering", type = FieldDataType.TEXT))

        composeTestRule.setContent {
            SchemaEditorView(
                schema = catalogSchema,
                inventorySchema = inventorySchema,
                initialTab = SchemaEditorTab.CATALOG,
                onUpdateSchema = {},
                onUpdateInventorySchema = {},
                onSaveAsBlueprint = { _, onSuccess ->
                    catalogBlueprintSaved = true
                    onSuccess()
                },
                onSaveInventorySchemaAsBlueprint = { _, onSuccess ->
                    inventoryBlueprintSaved = true
                    onSuccess()
                },
                onClose = {},
            )
        }

        // On Catalog tab, click Save as Blueprint
        composeTestRule.onNodeWithContentDescription("Save as Category Default").performClick()
        composeTestRule.waitForIdle()
        kotlin.test.assertTrue(catalogBlueprintSaved)

        // Switch to Inventory tab
        composeTestRule.onNodeWithText("Inventory Schema").performClick()
        composeTestRule.waitForIdle()

        // On Inventory tab, click Save as Blueprint
        composeTestRule.onNodeWithContentDescription("Save as Category Default").performClick()
        composeTestRule.waitForIdle()
        kotlin.test.assertTrue(inventoryBlueprintSaved)
    }

    @Test
    fun testSchemaEditorView_saveAsBlueprint_feedbackOnlyOnSuccess() {
        var triggerSuccess: (() -> Unit)? = null
        val catalogSchema = listOf(FieldDefinition(name = "Format", type = FieldDataType.TEXT))

        composeTestRule.setContent {
            SchemaEditorView(
                schema = catalogSchema,
                initialTab = SchemaEditorTab.CATALOG,
                onUpdateSchema = {},
                onSaveAsBlueprint = { _, onSuccess ->
                    triggerSuccess = onSuccess
                },
                onClose = {},
            )
        }

        // Before clicking, Save as Blueprint button exists and Saved as Blueprint does not exist
        composeTestRule.onNodeWithContentDescription("Save as Category Default").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Saved as Category Default").assertDoesNotExist()

        // Click Save as Blueprint (dialog opened in caller, onSuccess not invoked yet)
        composeTestRule.onNodeWithContentDescription("Save as Category Default").performClick()
        composeTestRule.waitForIdle()

        // Saved as Blueprint must NOT appear before onSuccess is invoked
        composeTestRule.onNodeWithContentDescription("Saved as Category Default").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Save as Category Default").assertIsDisplayed()

        // Now trigger success callback
        triggerSuccess?.invoke()
        composeTestRule.waitForIdle()

        // Now the Saved as Blueprint feedback icon must be displayed
        composeTestRule.onNodeWithContentDescription("Saved as Category Default").assertIsDisplayed()
    }

    @Test
    fun testSchemaEditorView_addSuggestedInventoryFieldPrepopulatesListType() {
        var latestInvSchema: List<FieldDefinition> = emptyList()

        composeTestRule.setContent {
            SchemaEditorView(
                schema = emptyList(),
                inventorySchema = emptyList(),
                suggestedInventoryFields = listOf("Gum"),
                initialTab = SchemaEditorTab.INVENTORY,
                onUpdateSchema = {},
                onUpdateInventorySchema = { latestInvSchema = it },
                onClose = {},
            )
        }

        // Open Add Field dialog
        composeTestRule.onNodeWithContentDescription("Add Field").performClick()
        composeTestRule.waitForIdle()

        // Click suggestion chip "Gum"
        composeTestRule.onNodeWithText("Gum").performClick()
        composeTestRule.waitForIdle()

        // Click "Add" button
        composeTestRule.onNodeWithText("Add").performClick()
        composeTestRule.waitForIdle()

        val gumField = latestInvSchema.find { it.name.equals("Gum", ignoreCase = true) }
        kotlin.test.assertNotNull(gumField)
        assertEquals(FieldDataType.LIST, gumField.type)
        kotlin.test.assertTrue(gumField.allowed_values?.contains("Superb") == true)
    }

    @Test
    fun testSchemaEditorView_inventoryConditionCodeAndNameDatabaseMappingDisplay() {
        val inventorySchema =
            listOf(
                FieldDefinition(name = "Condition Code", label = "Condition Code", core_mapping = "condition_code"),
                FieldDefinition(name = "Condition Name", label = "Condition Name", core_mapping = "condition_name"),
            )

        composeTestRule.setContent {
            SchemaEditorView(
                schema = emptyList(),
                inventorySchema = inventorySchema,
                initialTab = SchemaEditorTab.INVENTORY,
                onUpdateSchema = {},
                onUpdateInventorySchema = {},
                onClose = {},
            )
        }

        // Expand "Condition Code"
        composeTestRule.onNode(hasText("Condition Code") and !hasSetTextAction()).performClick()
        composeTestRule.waitForIdle()
        composeTestRule
            .onNodeWithText("Database mapping: inventory_item.condition_id / condition_grade.code")
            .assertIsDisplayed()

        // Expand "Condition Name"
        composeTestRule.onNode(hasText("Condition Name") and !hasSetTextAction()).performClick()
        composeTestRule.waitForIdle()
        composeTestRule
            .onNodeWithText("Database mapping: inventory_item.condition_id / condition_grade.description")
            .assertIsDisplayed()
    }

    @Test
    fun testSchemaEditorView_editingFieldDoesNotCollapseAccordion() {
        val initialSchema =
            listOf(
                FieldDefinition(name = "Format", label = "Format", type = FieldDataType.TEXT),
            )

        composeTestRule.setContent {
            var schemaState by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(initialSchema)
            }
            SchemaEditorView(
                schema = schemaState,
                onUpdateSchema = { schemaState = it },
                onClose = {},
            )
        }

        // Expand "Format" accordion
        composeTestRule.onNodeWithText("Format").performClick()
        composeTestRule.waitForIdle()

        // Field Type button should be displayed showing "text"
        composeTestRule.onNodeWithText("text").assertIsDisplayed()

        // Click to open type dropdown and select "LIST"
        composeTestRule.onNodeWithText("text").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("LIST").performClick()
        composeTestRule.waitForIdle()

        // The accordion item must stay expanded.
        composeTestRule.onNodeWithText("List Source:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Existing Values").assertIsDisplayed()
    }
}
