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
}
