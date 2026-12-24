@file:Suppress("ktlint:standard:max-line-length")

/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.SectionNode
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditItemDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val defaultValidationRules =
        listOf(
            FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
        )

    private fun createDummyItem(
        id: String = "1",
        title: String = "Original Title",
        countryName: String = "Country",
        countryShortName: String? = null,
        faceValue: String? = "1",
        dataSourceId: String? = "src_1",
        dataSourceItemId: String? = "ref_$id",
        details: Map<String, String> = emptyMap(),
        allCatalogs: List<CatalogReference> = emptyList(),
    ) = ReferenceItemModel(
        id = id,
        categoryId = CategoryId("category1"),
        categoryCode = null,
        categoryName = null,
        countryId = CountryId("country1"),
        countryName = countryName,
        countryShortName = countryShortName ?: countryName,
        title = title,
        issueYear = 2024L,
        issueDate = "2024-01-01",
        issueDateNum = null,
        faceValue = faceValue,
        faceValueNum = 1.0,
        denominationId = null,
        denominationName = "Cent",
        denominationSymbol = null,
        denominationDisplayName = null,
        denominationIsSymbolPrefix = false,
        dataSourceId = dataSourceId?.let { DataSourceId(it) },
        dataSourceItemId = dataSourceItemId,
        catalogCode = "CC-$id",
        defaultCatalogName = "Default",
        defaultCatalogFullName = null,
        dataSourceCode = "SC-$id",
        dataSource = null,
        allCatalogs = allCatalogs,
        primaryImage = null,
        images = emptyList(),
        details = details,
    )

    @Test
    fun testCancelWithoutChanges_dismissesImmediatelyWithoutConfirmation() {
        var dismissed = false

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(),
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Click Cancel when no changes have been made
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        // Confirmation prompt should NOT appear
        composeTestRule.onAllNodesWithText("Discard changes?").assertCountEquals(0)
        // onDismiss should have been invoked immediately
        assertTrue(dismissed, "onDismiss should be called directly when no changes were made")
    }

    @Test
    fun testCloseButtonWithoutChanges_dismissesImmediatelyWithoutConfirmation() {
        var dismissed = false

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(),
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Click Close (X) icon when no changes have been made
        composeTestRule.onNodeWithContentDescription("Close").performClick()
        composeTestRule.waitForIdle()

        // Confirmation prompt should NOT appear
        composeTestRule.onAllNodesWithText("Discard changes?").assertCountEquals(0)
        assertTrue(dismissed, "onDismiss should be called directly when no changes were made")
    }

    @Test
    fun testCancelWithVariantChanges_showsConfirmationPrompt() {
        var dismissed = false

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(),
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Switch to Variants tab
        composeTestRule.onNodeWithText("Variants").performClick()
        composeTestRule.waitForIdle()

        // Modify major variant reference ID
        composeTestRule.onAllNodesWithText("Reference ID")[0].performTextInput("VAR-123")
        composeTestRule.waitForIdle()

        // Click Cancel
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        // Confirmation prompt SHOULD appear
        composeTestRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        assertFalse(dismissed, "onDismiss should NOT be called yet")

        // Click Keep Editing
        composeTestRule.onNodeWithText("Keep Editing").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Discard changes?").assertCountEquals(0)
        assertFalse(dismissed, "onDismiss should still NOT be called")

        // Click Cancel again, then Discard
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Discard").performClick()
        composeTestRule.waitForIdle()
        assertTrue(dismissed, "onDismiss should be called after confirming Discard")
    }

    @Test
    fun testCancelAfterRevertingVariantChanges_dismissesImmediatelyWithoutConfirmation() {
        var dismissed = false

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(),
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Switch to Variants tab
        composeTestRule.onNodeWithText("Variants").performClick()
        composeTestRule.waitForIdle()

        // Modify variant reference ID, then clear it back to original empty string
        val refInput = composeTestRule.onAllNodesWithText("Reference ID")[0]
        refInput.performTextInput("TEMPORARY")
        composeTestRule.waitForIdle()

        refInput.performTextClearance()
        composeTestRule.waitForIdle()

        // Click Cancel
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        // Confirmation prompt should NOT appear because changes were reverted
        composeTestRule.onAllNodesWithText("Discard changes?").assertCountEquals(0)
        assertTrue(dismissed, "onDismiss should be called directly when changes were reverted")
    }

    @Test
    fun testCancelWithCatalogChanges_showsConfirmationPrompt() {
        var dismissed = false

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(allCatalogs = listOf(CatalogReference(code = "michel", name = "Michel", value = "100"))),
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Switch to Catalogs tab
        composeTestRule.onNodeWithText("Catalogs").performClick()
        composeTestRule.waitForIdle()

        // Modify catalog value
        composeTestRule.onNodeWithText("100").performTextInput("A")
        composeTestRule.waitForIdle()

        // Click Cancel
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        // Confirmation prompt SHOULD appear
        composeTestRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        assertFalse(dismissed, "onDismiss should NOT be called yet")
    }

    @Test
    fun testCancelWithTitleChanges_showsConfirmationPrompt() {
        var dismissed = false

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(title = "Original Title"),
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                editVisibleFields = listOf(SectionNode(id = "sec_1", name = "General Information"), FieldNode(id = "Title")),
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Modify title
        composeTestRule.onNodeWithText("Original Title").performTextInput(" - Updated")
        composeTestRule.waitForIdle()

        // Click Cancel
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        // Confirmation prompt SHOULD appear
        composeTestRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        assertFalse(dismissed, "onDismiss should NOT be called yet")
    }

    @Test
    fun testSourceIdField_isDisplayedWhenInLayoutWithSourceRefId() {
        val dummyItem = createDummyItem(dataSourceItemId = "SOURCE-REF-888")
        val validationRulesWithSourceId =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Source ID", type = FieldDataType.TEXT, core_mapping = "source_ref"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Source ID"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRulesWithSourceId,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        composeTestRule.onNodeWithText("Source ID").assertIsDisplayed()
        composeTestRule.onNodeWithText("SOURCE-REF-888").assertIsDisplayed()
    }

    @Test
    fun testSourceIdField_isDisplayedWhenLayoutUsesLegacySourceRefKey() {
        val dummyItem = createDummyItem(dataSourceItemId = "SOURCE-LEGACY-777")
        val validationRulesWithSourceId =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Source ID", type = FieldDataType.TEXT, core_mapping = "source_ref"),
            )
        // Legacy layout element using "source_ref"
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "source_ref"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRulesWithSourceId,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        composeTestRule.onNodeWithText("Source ID").assertIsDisplayed()
        composeTestRule.onNodeWithText("SOURCE-LEGACY-777").assertIsDisplayed()
    }

    @Test
    fun testSourceIdField_resolvesFromDetailsMapWhenSourceRefPropertyNull() {
        val dummyItem =
            createDummyItem(
                dataSourceItemId = null,
                details = mapOf("source_ref" to "SOURCE-DETAILS-555"),
            )
        val validationRulesWithSourceId =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Source ID", type = FieldDataType.TEXT, core_mapping = "source_ref"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Source ID"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRulesWithSourceId,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        composeTestRule.onNodeWithText("Source ID").assertIsDisplayed()
        composeTestRule.onNodeWithText("SOURCE-DETAILS-555").assertIsDisplayed()
    }

    @Test
    fun testFieldOrderRespectsLayoutElements() {
        val dummyItem = createDummyItem(title = "Original Title").copy(faceValue = "10 USD")
        val validationRules =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Face Value", type = FieldDataType.TEXT, core_mapping = "face_value"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Face Value"),
                FieldNode(id = "Title"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRules,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        val faceValueNode = composeTestRule.onNodeWithText("Face Value")
        val titleNode = composeTestRule.onNodeWithText("Title (Override)")
        faceValueNode.assertIsDisplayed()
        titleNode.assertIsDisplayed()

        val faceValueBounds = faceValueNode.fetchSemanticsNode().boundsInRoot
        val titleBounds = titleNode.fetchSemanticsNode().boundsInRoot
        val isFaceValueFirst =
            faceValueBounds.top < titleBounds.top ||
                (faceValueBounds.top == titleBounds.top && faceValueBounds.left < titleBounds.left)
        assertTrue(isFaceValueFirst, "Face Value should appear before Title based on layout elements order")
    }

    @Test
    fun testSwitchTabsWithoutChanges_dismissesImmediatelyWithoutConfirmation() {
        var dismissed = false

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(),
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Navigate between tabs without making changes
        composeTestRule.onNodeWithText("Variants").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Catalogs").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Details").performClick()
        composeTestRule.waitForIdle()

        // Click Cancel
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        // Confirmation prompt should NOT appear
        composeTestRule.onAllNodesWithText("Discard changes?").assertCountEquals(0)
        assertTrue(dismissed, "onDismiss should be called directly after navigating tabs without changes")
    }

    @Test
    fun testCancelWithDynamicFieldChanges_showsConfirmationPrompt() {
        var dismissed = false
        val validationRules =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Color", type = FieldDataType.TEXT),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Title"),
                FieldNode(id = "Color"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(details = mapOf("Color" to "Blue")),
                itemImages = emptyList(),
                availableDynamicKeys = listOf("Color"),
                validationRules = validationRules,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Modify Color
        composeTestRule.onNodeWithText("Blue").performTextInput(" Red")
        composeTestRule.waitForIdle()

        // Click Cancel
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        // Confirmation prompt SHOULD appear
        composeTestRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        assertFalse(dismissed, "onDismiss should NOT be called yet")
    }

    @Test
    fun testDetailsValueContainingDelimiter_correctlyTracksUnsavedChanges() {
        var dismissed = false
        val validationRules =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Notes", type = FieldDataType.TEXT),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Notes"),
            )
        val complexValue = "key=val, other=123"

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(details = mapOf("Notes" to complexValue)),
                itemImages = emptyList(),
                availableDynamicKeys = listOf("Notes"),
                validationRules = validationRules,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Initial Cancel without edits should dismiss immediately
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Discard changes?").assertCountEquals(0)
        assertTrue(dismissed, "onDismiss should be called directly when complex delimiter value is unmodified")
    }

    @Test
    fun testCountryFieldIsReadOnlyWithLockIcon_andCancelDismissesDirectly() {
        var dismissed = false
        val validationRules =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Country", type = FieldDataType.TEXT, core_mapping = "country"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Country"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(countryName = "United Kingdom", details = emptyMap()),
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRules,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        composeTestRule.onNodeWithText("United Kingdom").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Read Only").assertIsDisplayed()

        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("Discard changes?").assertCountEquals(0)
        assertTrue(dismissed, "onDismiss should be called directly when read-only country is untouched")
    }

    @Test
    fun testCancelWithDenominationChanges_showsConfirmationPrompt() {
        var dismissed = false
        val validationRules =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Denomination", type = FieldDataType.TEXT, core_mapping = "denomination"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Denomination"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = createDummyItem(),
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRules,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = { dismissed = true },
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        composeTestRule.onNodeWithText("Cent").performTextInput("s")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        assertFalse(dismissed, "onDismiss should NOT be called yet")
    }

    @Test
    fun testSourceIdField_isDisplayedWhenLayoutUsesPrefixedFixSourceRef() {
        val dummyItem = createDummyItem(dataSourceItemId = "SOURCE-FIX-999")
        val validationRulesWithSourceId =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Source ID", type = FieldDataType.TEXT, core_mapping = "source_ref"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "fix_source_ref"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRulesWithSourceId,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        composeTestRule.onNodeWithText("Source ID").assertIsDisplayed()
        composeTestRule.onNodeWithText("SOURCE-FIX-999").assertIsDisplayed()
    }

    @Test
    fun testSourceIdField_resolvesFromCamelCaseDetails() {
        val dummyItem =
            createDummyItem(
                dataSourceItemId = null,
                details = mapOf("sourceId" to "CAMEL-VAL-123"),
            )
        val validationRulesWithSourceId =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Source ID", type = FieldDataType.TEXT, core_mapping = "source_ref"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Source ID"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRulesWithSourceId,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        composeTestRule.onNodeWithText("Source ID").assertIsDisplayed()
        composeTestRule.onNodeWithText("CAMEL-VAL-123").assertIsDisplayed()
    }

    @Test
    fun testSourceIdField_resolvesFromTitleCaseDetails() {
        val dummyItem =
            createDummyItem(
                dataSourceItemId = null,
                details = mapOf("Source Id" to "TITLE-VAL-456"),
            )
        val validationRulesWithSourceId =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Source ID", type = FieldDataType.TEXT, core_mapping = "source_ref"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Source ID"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRulesWithSourceId,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        composeTestRule.onNodeWithText("Source ID").assertIsDisplayed()
        composeTestRule.onNodeWithText("TITLE-VAL-456").assertIsDisplayed()
    }

    @Test
    fun testEditItemDialog_selectingPrimaryImagePassesToSaveCallback() {
        val dummyItem = createDummyItem()
        val images =
            listOf(
                ReferenceItemImageModel(
                    id = "img1",
                    referenceItemId = dummyItem.id,
                    originalFilename = "img1.png",
                    imageData = null,
                    isPrimary = 1L,
                    isAltImage = 0L,
                    sortOrder = 0L,
                    createdAt = null,
                ),
                ReferenceItemImageModel(
                    id = "img2",
                    referenceItemId = dummyItem.id,
                    originalFilename = "img2.png",
                    imageData = null,
                    isPrimary = 0L,
                    isAltImage = 0L,
                    sortOrder = 1L,
                    createdAt = null,
                ),
            )
        var savedPrimaryId: String? = null
        var setPrimaryCallbackId: String? = null

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = images,
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                initialTab = "Images",
                onDismiss = {},
                onSave = { payload ->
                    savedPrimaryId = payload.primaryImageId
                },
                onAddImage = {},
                onSetPrimaryImage = { setPrimaryCallbackId = it },
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Find primary checkboxes and click the second image's primary button
        val primaryButtons = composeTestRule.onAllNodesWithText("Primary")
        primaryButtons[1].performClick()
        composeTestRule.waitForIdle()

        assertEquals("img2", setPrimaryCallbackId)

        // Click Save button
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertEquals("img2", savedPrimaryId)
    }

    @Test
    fun testEditItemDialog_allImagesNonPrimary_selectingPrimaryImagePreservedOnImagesRecompositionAndPassedToSave() {
        val dummyItem = createDummyItem()
        val initialImages =
            listOf(
                ReferenceItemImageModel(
                    id = "img1",
                    referenceItemId = dummyItem.id,
                    originalFilename = "img1.png",
                    imageData = null,
                    isPrimary = 0L,
                    isAltImage = 0L,
                    sortOrder = 0L,
                    createdAt = null,
                ),
                ReferenceItemImageModel(
                    id = "img2",
                    referenceItemId = dummyItem.id,
                    originalFilename = "img2.png",
                    imageData = null,
                    isPrimary = 0L,
                    isAltImage = 0L,
                    sortOrder = 1L,
                    createdAt = null,
                ),
            )
        var imagesState by androidx.compose.runtime.mutableStateOf(initialImages)
        var savedPrimaryId: String? = null

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = imagesState,
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                initialTab = "Images",
                onDismiss = {},
                onSave = { payload ->
                    savedPrimaryId = payload.primaryImageId
                },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Select the second image
        val primaryButtons = composeTestRule.onAllNodesWithText("Primary")
        primaryButtons[1].performClick()
        composeTestRule.waitForIdle()

        // Simulate an external update/recomposition to itemImages with a new list instance where isPrimary is still 0L
        imagesState =
            listOf(
                ReferenceItemImageModel(
                    id = "img1",
                    referenceItemId = dummyItem.id,
                    originalFilename = "img1.png",
                    imageData = null,
                    isPrimary = 0L,
                    isAltImage = 0L,
                    sortOrder = 0L,
                    createdAt = null,
                ),
                ReferenceItemImageModel(
                    id = "img2",
                    referenceItemId = dummyItem.id,
                    originalFilename = "img2.png",
                    imageData = null,
                    isPrimary = 0L,
                    isAltImage = 0L,
                    sortOrder = 1L,
                    createdAt = null,
                ),
            )
        composeTestRule.waitForIdle()

        // Click Save button
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        // img2 should STILL be preserved and passed to onSave
        assertEquals("img2", savedPrimaryId)
    }

    @Test
    fun testEditItemDialog_fallbackWhenSelectedPrimaryImageDeleted() {
        val dummyItem = createDummyItem()
        val initialImages =
            listOf(
                ReferenceItemImageModel(
                    id = "img1",
                    referenceItemId = dummyItem.id,
                    originalFilename = "img1.png",
                    imageData = null,
                    isPrimary = 0L,
                    isAltImage = 0L,
                    sortOrder = 0L,
                    createdAt = null,
                ),
                ReferenceItemImageModel(
                    id = "img2",
                    referenceItemId = dummyItem.id,
                    originalFilename = "img2.png",
                    imageData = null,
                    isPrimary = 0L,
                    isAltImage = 0L,
                    sortOrder = 1L,
                    createdAt = null,
                ),
            )
        var imagesState by androidx.compose.runtime.mutableStateOf(initialImages)
        var savedPrimaryId: String? = null

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = imagesState,
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                initialTab = "Images",
                onDismiss = {},
                onSave = { payload ->
                    savedPrimaryId = payload.primaryImageId
                },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }

        // Select the second image
        val primaryButtons = composeTestRule.onAllNodesWithText("Primary")
        primaryButtons[1].performClick()
        composeTestRule.waitForIdle()

        // Delete img2 by updating imagesState to only contain img1
        imagesState = listOf(initialImages[0])
        composeTestRule.waitForIdle()

        // Click Save button
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        // Falls back to remaining image img1
        assertEquals("img1", savedPrimaryId)
    }

    @Test
    fun testDenominationListField_showsDropdownListAndSelectsOption() {
        val dummyItem = createDummyItem()
        val validationRules =
            listOf(
                FieldDefinition(
                    name = "Denomination",
                    type = FieldDataType.LIST,
                    select_list = "denominations",
                    core_mapping = "denomination",
                ),
            )
        val autocompleteValues =
            mapOf(
                "Denomination" to listOf("Cent", "Dollar", "Pence"),
                "denomination" to listOf("Cent", "Dollar", "Pence"),
            )
        var savedDenominationText: String? = null

        composeTestRule.setContent {
            EditItemDialog(
                item = dummyItem,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                initialTab = "Details",
                autocompleteValues = autocompleteValues,
                onDismiss = {},
                onSave = { payload ->
                    savedDenominationText = payload.denominationText
                },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }
        composeTestRule.waitForIdle()

        // Denomination field with type = LIST should be rendered and clickable
        composeTestRule.onNodeWithText("Denomination").performClick()
        composeTestRule.waitForIdle()

        // Dropdown menu options should be displayed
        composeTestRule.onNodeWithText("Dollar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pence").assertIsDisplayed()

        // Clicking Dollar should select it
        composeTestRule.onNodeWithText("Dollar").performClick()
        composeTestRule.waitForIdle()

        // Click Save
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Dollar", savedDenominationText)
    }

    @Test
    fun testCountryFieldIsEditableWhenCountryIsNull_andSavesEnteredCountry() {
        val itemWithoutCountry =
            createDummyItem().copy(
                countryId = null,
                countryName = null,
                countryShortName = null,
            )
        val validationRules =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Country", type = FieldDataType.TEXT, core_mapping = "country"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Title", editable = true),
                FieldNode(id = "Country", editable = false),
            )
        var savedDetails: Map<String, String>? = null

        composeTestRule.setContent {
            EditItemDialog(
                item = itemWithoutCountry,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRules,
                editVisibleFields = editLayout,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { payload ->
                    savedDetails = payload.updatedDetails
                },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }
        composeTestRule.waitForIdle()

        // Lock icon must not be shown when country is unknown
        composeTestRule.onAllNodesWithText("Country").assertCountEquals(1)
        composeTestRule.onNodeWithText("Country").performTextInput("France")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertEquals("France", savedDetails?.get("Country"))
    }

    @Test
    fun testCountryFieldIsEditableWhenUnknownCountryPlaceholder_andSelectsFromDropdown() {
        val itemWithUnknownCountry =
            createDummyItem(
                countryName = "Unknown Country",
                countryShortName = "Unknown Country",
            )
        val validationRules =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Country", type = FieldDataType.TEXT, core_mapping = "country"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Title", editable = true),
                FieldNode(id = "Country", editable = false),
            )
        val autocompleteValues =
            mapOf(
                "Country" to listOf("Unknown Country", "France", "United Kingdom"),
                "country" to listOf("Unknown Country", "France", "United Kingdom"),
            )
        var savedDetails: Map<String, String>? = null

        composeTestRule.setContent {
            EditItemDialog(
                item = itemWithUnknownCountry,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRules,
                editVisibleFields = editLayout,
                autocompleteValues = autocompleteValues,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { payload ->
                    savedDetails = payload.updatedDetails
                },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Expand countries").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("United Kingdom").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertEquals("United Kingdom", savedDetails?.get("Country"))
    }

    @Test
    fun testSectionsDropdownDisabledWhenCountryNotSet_andEnabledWhenCountrySet() {
        val itemWithoutCountry =
            createDummyItem().copy(
                countryId = null,
                countryName = null,
                countryShortName = null,
            )
        val ukCountry =
            CountryModel(
                id = "c_uk",
                name = "United Kingdom",
                code = "GB",
                displayName = "United Kingdom",
            )
        val germanyCountry =
            CountryModel(
                id = "c_de",
                name = "Germany",
                code = "DE",
                displayName = "Germany",
            )
        val ukSection =
            CatalogSectionModel(
                id = "sec_uk",
                categoryId = "category1",
                countryId = "c_uk",
                name = "UK Definitives",
                sortOrder = 1,
            )
        val deSection =
            CatalogSectionModel(
                id = "sec_de",
                categoryId = "category1",
                countryId = "c_de",
                name = "Germany Airmail",
                sortOrder = 2,
            )

        val validationRules =
            listOf(
                FieldDefinition(name = "Title", type = FieldDataType.TEXT, core_mapping = "title"),
                FieldDefinition(name = "Country", type = FieldDataType.TEXT, core_mapping = "country"),
                FieldDefinition(name = "Section", type = FieldDataType.TEXT, core_mapping = "section"),
            )
        val editLayout =
            listOf(
                SectionNode(id = "sec_1", name = "General Information"),
                FieldNode(id = "Title", editable = true),
                FieldNode(id = "Country", editable = true),
                FieldNode(id = "Section", editable = true),
            )
        val autocompleteValues =
            mapOf(
                "Country" to listOf("United Kingdom", "Germany"),
            )

        composeTestRule.setContent {
            EditItemDialog(
                item = itemWithoutCountry,
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = validationRules,
                editVisibleFields = editLayout,
                autocompleteValues = autocompleteValues,
                countries = listOf(ukCountry, germanyCountry),
                availableSections = listOf(ukSection, deSection),
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
            )
        }
        composeTestRule.waitForIdle()

        // When country is not set:
        // Helper text "Select country first" is displayed
        composeTestRule.onNodeWithText("Select country first").assertIsDisplayed()

        // Clicking Section dropdown should NOT expand and should not display any section options
        composeTestRule.onNodeWithText("None").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("UK Definitives").assertDoesNotExist()
        composeTestRule.onNodeWithText("Germany Airmail").assertDoesNotExist()

        // Now select a country: United Kingdom
        composeTestRule.onNodeWithContentDescription("Expand countries").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("United Kingdom").performClick()
        composeTestRule.waitForIdle()

        // "Select country first" helper text is now gone
        composeTestRule.onNodeWithText("Select country first").assertDoesNotExist()

        // Clicking Section dropdown should now be enabled and open menu
        composeTestRule.onNodeWithText("None").performClick()
        composeTestRule.waitForIdle()

        // It should display UK Definitives, but NOT Germany Airmail!
        composeTestRule.onNodeWithText("UK Definitives").assertIsDisplayed()
        composeTestRule.onNodeWithText("Germany Airmail").assertDoesNotExist()
    }

    @Test
    fun testCreateMode_allowsBlankTitleAsOptionalOverride() {
        var savedPayload: EditItemSavePayload? = null

        composeTestRule.setContent {
            EditItemDialog(
                item =
                    ReferenceItemModel(
                        id = "",
                        categoryId = CategoryId("category1"),
                        categoryName = "Stamps",
                        title = null,
                        issueDate = null,
                        faceValue = null,
                        details = emptyMap(),
                    ),
                itemImages = emptyList(),
                availableDynamicKeys = emptyList(),
                validationRules = defaultValidationRules,
                allTags = emptyList(),
                publishers = emptyList(),
                dataSources = emptyList(),
                onDismiss = {},
                onSave = { savedPayload = it },
                onAddImage = {},
                onSetPrimaryImage = {},
                onDeleteImage = {},
                onToggleAltImage = { _, _ -> },
                onReorderImages = {},
                isCreateMode = true,
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("Title cannot be empty.").assertCountEquals(0)
        composeTestRule.onNodeWithText("Add Item").performClick()
        composeTestRule.waitForIdle()

        assertTrue(savedPayload != null, "Create mode should allow saving with blank title")
        assertEquals(null, savedPayload?.title)
    }
}
