package org.edranor.omnix.feature.inventory.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.feature.catalog.ui.dialogs.BulkAddToInventoryDialog
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class QuickAddLocationDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleLocations =
        listOf(
            LocationModel(id = "loc_1", parentLocationId = null, name = "Album 1", type = "Album"),
            LocationModel(id = "loc_2", parentLocationId = null, name = "Safe", type = "Safe"),
        )

    @Test
    fun quickAddLocationDialogValidatesNameAndSubmitsTrimmedValues() {
        var submittedName: String? = null
        var submittedType: String? = null
        var submittedParentId: String? = "unset"

        composeTestRule.setContent {
            QuickAddLocationDialog(
                showDialog = true,
                availableLocations = sampleLocations,
                onDismiss = {},
                onConfirm = { name, type, parentId ->
                    submittedName = name
                    submittedType = type
                    submittedParentId = parentId
                },
            )
        }

        // Disabled when blank
        composeTestRule.onNodeWithText("Add Location").assertIsNotEnabled()

        // Enter location name with surrounding spaces
        composeTestRule.onNodeWithText("e.g. Album 1, Duplicates Stockbook, Box A").performTextInput("  Duplicates Stockbook  ")
        composeTestRule.onNodeWithText("Add Location").assertIsEnabled()

        // Select Type = Stockbook
        composeTestRule.onNodeWithText("Album").performClick()
        composeTestRule.onNodeWithText("Stockbook").performClick()

        // Select Parent = Safe
        composeTestRule.onNodeWithText("None (Top Level)").performClick()
        composeTestRule.onNodeWithText("Safe").performClick()

        composeTestRule.onNodeWithText("Add Location").performClick()

        assertEquals("Duplicates Stockbook", submittedName)
        assertEquals("Stockbook", submittedType)
        assertEquals("loc_2", submittedParentId)
    }

    @Test
    fun inventoryLocationQuantitySectionShowsInlineAddButtonWhenCallbackProvided() {
        var clicked = false

        composeTestRule.setContent {
            InventoryLocationQuantitySection(
                locations = sampleLocations,
                selectedLocationId = "loc_1",
                onLocationSelected = {},
                isLocationRequired = true,
                isLocationSelected = true,
                quantityStr = "1",
                onQuantityChange = {},
                isQuantityValid = true,
                onAddLocationClick = { clicked = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("New Location").assertIsDisplayed().performClick()
        assertTrue(clicked)
    }

    @Test
    fun bulkAddDialogAllowsInlineLocationCreationAndAutoSelectsIt() {
        var locations by mutableStateOf(sampleLocations)
        var confirmedLocationId: String? = null

        composeTestRule.setContent {
            BulkAddToInventoryDialog(
                showDialog = true,
                totalCount = 5,
                locations = locations,
                onDismissRequest = {},
                onConfirm = { options -> confirmedLocationId = options.locationId },
                onCreateLocation = { name, type, parentId, onCreated ->
                    val created = LocationModel(id = "loc_new", name = name, type = type, parentLocationId = parentId)
                    locations = locations + created
                    onCreated(created.id)
                },
            )
        }

        // Open QuickAddLocationDialog via inline + button
        composeTestRule.onNodeWithContentDescription("New Location").performClick()
        composeTestRule.onNodeWithText("New Storage Location").assertIsDisplayed()

        composeTestRule.onNodeWithText("e.g. Album 1, Duplicates Stockbook, Box A").performTextInput("Mint Stockbook")
        composeTestRule.onNodeWithText("Add Location").performClick()

        composeTestRule.waitForIdle()
        // Newly created location should be auto-selected and submitted on Confirm
        composeTestRule.onNodeWithText("Mint Stockbook").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add").performClick()
        assertEquals("loc_new", confirmedLocationId)
    }
}
