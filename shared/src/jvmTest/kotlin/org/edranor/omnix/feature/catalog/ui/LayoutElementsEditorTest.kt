package org.edranor.omnix.feature.catalog.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.LayoutNode
import org.edranor.omnix.ui.components.table.SectionNode
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LayoutElementsEditorTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    // Removed testLayoutElementsEditor_addSection as Popup dropdowns require specialized multi-window testing in Compose Desktop

    @Test
    fun testLayoutElementsEditor_removeElement() {
        var updatedLayouts: List<LayoutNode> = emptyList()
        val initialLayout =
            listOf(
                SectionNode(id = "sec1", name = "My First Section"),
                FieldNode(id = "title"),
            )

        composeTestRule.setContent {
            LayoutElementsEditor(
                allFields =
                    listOf(
                        FieldDefinition(
                            name = "title",
                            type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                            label = "Title",
                        ),
                    ),
                layoutElements = initialLayout,
                onUpdateLayoutElements = { updatedLayouts = it },
            )
        }

        // Verify it renders
        composeTestRule.onNodeWithText("My First Section").assertIsDisplayed()

        // Click Remove on the Section
        // The TooltipIconButton has text="Remove" and contentDescription="Remove" on its icon.
        // We have two elements, so there are two Remove buttons. We want the first one.
        composeTestRule.onAllNodesWithContentDescription("Remove")[0].performClick()

        // Verify the callback removed the first item
        assertEquals(1, updatedLayouts.size)
        assertTrue(updatedLayouts[0] is FieldNode)
        assertEquals("title", updatedLayouts[0].id)
    }

    @Test
    fun testLayoutElementsEditor_expandAndEditFieldNode() {
        var updatedLayouts: List<LayoutNode> = emptyList()
        val initialLayout =
            listOf(
                FieldNode(id = "author"),
            )

        composeTestRule.setContent {
            LayoutElementsEditor(
                allFields =
                    listOf(
                        FieldDefinition(
                            name = "author",
                            type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                            label = "Author Name",
                        ),
                    ),
                layoutElements = initialLayout,
                onUpdateLayoutElements = { updatedLayouts = it },
            )
        }

        // The field should display its default label
        composeTestRule.onNodeWithText("Author Name").assertIsDisplayed()

        // Click the Expand button
        composeTestRule.onNodeWithContentDescription("Edit").performClick()

        // It should now show the Label Override text field
        composeTestRule.onNodeWithText("Label Override").assertIsDisplayed()

        // Type a new label override
        composeTestRule.onNode(hasSetTextAction()).performTextInput("Writer")

        // Verify the callback received the updated Label Override
        assertEquals(1, updatedLayouts.size)
        val updatedNode = updatedLayouts[0] as FieldNode
        assertEquals("Writer", updatedNode.labelOverride)
    }

    @Test
    fun testResolveFieldDisplayLabel() {
        val fields =
            listOf(
                FieldDefinition(name = "Issue Date", label = "Issue Date", core_mapping = "issued"),
                FieldDefinition(name = "Issue Year", label = "Year", core_mapping = "issue_year"),
                FieldDefinition(name = "Face Value", label = "Face Value", core_mapping = "face_value"),
            )

        // Issued maps to "Issued"
        assertEquals("Issued", org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel(fields, "issued"))
        // Issue Year maps to "Issue Year"
        assertEquals("Issue Year", org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel(fields, "issue_year"))
        // Face value maps to "Face Value"
        assertEquals("Face Value", org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel(fields, "face_value"))
        // Label override takes precedence
        assertEquals("Custom Label", org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel(fields, "issued", "Custom Label"))
    }

    @Test
    fun testLayoutElementsEditor_displaysFormattedFieldLabels() {
        val layout =
            listOf(
                FieldNode(id = "issued"),
                FieldNode(id = "issue_year"),
                FieldNode(id = "face_value"),
            )

        composeTestRule.setContent {
            LayoutElementsEditor(
                allFields =
                    listOf(
                        FieldDefinition(name = "Issue Date", label = "Issue Date", core_mapping = "issued"),
                        FieldDefinition(name = "Issue Year", label = "Year", core_mapping = "issue_year"),
                        FieldDefinition(name = "Face Value", label = "Face Value", core_mapping = "face_value"),
                    ),
                layoutElements = layout,
                onUpdateLayoutElements = {},
            )
        }

        // Verify human-readable labels are rendered instead of raw snake_case IDs
        composeTestRule.onNodeWithText("Issued").assertIsDisplayed()
        composeTestRule.onNodeWithText("Issue Year").assertIsDisplayed()
        composeTestRule.onNodeWithText("Face Value").assertIsDisplayed()
    }

    @Test
    fun testResolveFieldDisplayLabel_itemUuid() {
        val fields =
            listOf(
                FieldDefinition(
                    name = "Item UUID",
                    label = "Item UUID",
                    core_mapping = "id",
                    read_only = true,
                    import_aliases = listOf("id", "uuid", "item_uuid", "item id"),
                ),
            )

        // "id", "uuid", "item_uuid", "item uuid" all resolve to "Item UUID"
        assertEquals("Item UUID", org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel(fields, "id"))
        assertEquals("Item UUID", org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel(fields, "uuid"))
        assertEquals("Item UUID", org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel(fields, "item_uuid"))
        assertEquals("Item UUID", org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel(fields, "Item UUID"))
        // Label override takes precedence
        assertEquals("Custom UUID", org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel(fields, "id", "Custom UUID"))
    }

    @Test
    fun testLayoutElementsEditor_displaysItemUuidAsReadOnly() {
        val layout =
            listOf(
                FieldNode(id = "id", editable = false),
            )

        composeTestRule.setContent {
            LayoutElementsEditor(
                allFields =
                    listOf(
                        FieldDefinition(
                            name = "Item UUID",
                            label = "Item UUID",
                            core_mapping = "id",
                            read_only = true,
                            import_aliases = listOf("id", "uuid", "item_uuid", "item id"),
                        ),
                    ),
                layoutElements = layout,
                onUpdateLayoutElements = {},
            )
        }

        // Verify "Item UUID" label and "Read-Only" indicator are displayed
        composeTestRule.onNodeWithText("Item UUID").assertIsDisplayed()
        composeTestRule.onNodeWithText("Read-Only").assertIsDisplayed()
    }

    @Test
    fun testLayoutElementsEditor_editableCheckboxHiddenByDefault() {
        // The Editable checkbox must NOT appear in detail-layout context (showEditableOption defaults to false)
        val layout = listOf(FieldNode(id = "title", editable = true))

        composeTestRule.setContent {
            LayoutElementsEditor(
                allFields =
                    listOf(
                        FieldDefinition(
                            name = "title",
                            type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                            label = "Title",
                        ),
                    ),
                layoutElements = layout,
                onUpdateLayoutElements = {},
                // showEditableOption not passed → defaults to false
            )
        }

        // Expand the field node options
        composeTestRule.onNodeWithContentDescription("Edit").performClick()

        // "Editable" text must not be visible in detail-layout mode
        composeTestRule.onNodeWithText("Editable").assertDoesNotExist()
        // But Wrap and Reserve Space should still be present
        composeTestRule.onNodeWithText("Wrap").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reserve Space").assertIsDisplayed()
    }

    @Test
    fun testLayoutElementsEditor_editableCheckboxShownInEditMode() {
        // The Editable checkbox MUST appear in edit-layout context (showEditableOption = true)
        var updatedLayouts: List<LayoutNode> = emptyList()
        val layout = listOf(FieldNode(id = "title", editable = true))

        composeTestRule.setContent {
            LayoutElementsEditor(
                allFields =
                    listOf(
                        FieldDefinition(
                            name = "title",
                            type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                            label = "Title",
                        ),
                    ),
                layoutElements = layout,
                onUpdateLayoutElements = { updatedLayouts = it },
                showEditableOption = true,
            )
        }

        // Expand the field node options
        composeTestRule.onNodeWithContentDescription("Edit").performClick()

        // Wrap and Reserve Space appear on the first row
        composeTestRule.onNodeWithText("Wrap").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reserve Space").assertIsDisplayed()

        // Editable checkbox appears on its own row below
        composeTestRule.onNodeWithText("Editable").assertIsDisplayed()

        // Toggle the editable checkbox off
        composeTestRule.onNodeWithText("Editable").performClick()
        assertEquals(1, updatedLayouts.size)
        assertEquals(false, (updatedLayouts[0] as FieldNode).editable)
    }

    @Test
    fun testLayoutElementsEditor_displaysListBadgeWithSourceContext() {
        val fields =
            listOf(
                FieldDefinition(
                    name = "country_field",
                    label = "Country Field",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST,
                    select_list = "countries",
                ),
                FieldDefinition(
                    name = "fixed_field",
                    label = "Fixed Field",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST,
                    allowed_values = listOf("Option A", "Option B", "Option C"),
                ),
            )

        val layout =
            listOf(
                FieldNode(id = "country_field"),
                FieldNode(id = "fixed_field"),
            )

        composeTestRule.setContent {
            LayoutElementsEditor(
                allFields = fields,
                layoutElements = layout,
                onUpdateLayoutElements = {},
            )
        }

        val editButtons = composeTestRule.onAllNodesWithContentDescription("Edit")

        // Expand first field (country_field)
        editButtons[0].performClick()
        composeTestRule.onNodeWithText("List • Countries").assertIsDisplayed()

        // Expand second field (fixed_field)
        editButtons[1].performClick()
        composeTestRule.onNodeWithText("List • 3 values").assertIsDisplayed()
    }

    @Test
    fun testLayoutElementsEditor_displaysListBadgeWithExistingAndCustom() {
        val fields =
            listOf(
                FieldDefinition(
                    name = "existing_field",
                    label = "Existing Field",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST,
                ),
                FieldDefinition(
                    name = "custom_field",
                    label = "Custom Field",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST,
                    select_list = "custom_categories",
                ),
            )

        val layout =
            listOf(
                FieldNode(id = "existing_field"),
                FieldNode(id = "custom_field"),
            )

        composeTestRule.setContent {
            LayoutElementsEditor(
                allFields = fields,
                layoutElements = layout,
                onUpdateLayoutElements = {},
            )
        }

        val editButtons = composeTestRule.onAllNodesWithContentDescription("Edit")

        // Expand existing_field
        editButtons[0].performClick()
        composeTestRule.onNodeWithText("List • Existing Values").assertIsDisplayed()

        // Expand custom_field
        editButtons[1].performClick()
        composeTestRule.onNodeWithText("List • Custom Categories").assertIsDisplayed()
    }

    @Test
    fun testLayoutElementsEditor_displaysExistingValuesWhenEmptyOrBlank() {
        val fields =
            listOf(
                FieldDefinition(
                    name = "empty_allowed_field",
                    label = "Empty Allowed Field",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST,
                    allowed_values = emptyList(),
                ),
                FieldDefinition(
                    name = "blank_select_list_field",
                    label = "Blank Select List Field",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST,
                    select_list = "   ",
                ),
            )

        val layout =
            listOf(
                FieldNode(id = "empty_allowed_field"),
                FieldNode(id = "blank_select_list_field"),
            )

        composeTestRule.setContent {
            LayoutElementsEditor(
                allFields = fields,
                layoutElements = layout,
                onUpdateLayoutElements = {},
            )
        }

        val editButtons = composeTestRule.onAllNodesWithContentDescription("Edit")

        // 1. empty allowed_values should display "List • Existing Values", NOT "List • 0 values"
        editButtons[0].performClick()
        composeTestRule.onNodeWithText("List • Existing Values").assertIsDisplayed()

        // 2. blank select_list should display "List • Existing Values"
        editButtons[1].performClick()
        composeTestRule.onAllNodesWithText("List • Existing Values").assertCountEquals(2)
    }
}
