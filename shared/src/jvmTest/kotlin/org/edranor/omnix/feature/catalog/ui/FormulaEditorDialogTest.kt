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

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FormulaEditorDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testGenerateFormulaPreview_substitutesTokensCorrectly() {
        val preview1 = generateFormulaPreview("{Title} - {Year}")
        assertEquals("Machin 14p - 2024", preview1)

        val preview2 = generateFormulaPreview("\${Country} • \${Denomination}")
        assertEquals("Great Britain • 14p", preview2)

        val previewBlank = generateFormulaPreview("")
        assertEquals("", previewBlank)

        val previewUnknown = generateFormulaPreview("{CustomUnknownField}")
        assertEquals("[CustomUnknownField]", previewUnknown)
    }

    @Test
    fun testSampleValueForField_coversVariousTokens() {
        assertEquals("2024", sampleValueForField("Issue Year"))
        assertEquals("1982-05-10", sampleValueForField("Release Date"))
        assertEquals("Great Britain", sampleValueForField("Country"))
        assertEquals("SG 123", sampleValueForField("Catalog Code"))
        assertEquals("14p", sampleValueForField("Face Value"))
        assertEquals("OWNED", sampleValueForField("Status"))
        assertEquals("Deep Blue", sampleValueForField("Color"))
        assertEquals("Crown", sampleValueForField("Watermark"))
        assertEquals("14 x 14½", sampleValueForField("Perforation"))
        assertEquals("Machin 14p", sampleValueForField("Title"))
        assertEquals("Type I", sampleValueForField("Variant"))
        assertEquals("[CustomField]", sampleValueForField("CustomField"))
    }

    @Test
    fun testFormulaEditorDialog_displaysContentAndSaves() {
        var savedTemplate: String? = null
        var dismissed = false

        composeTestRule.setContent {
            FormulaEditorDialog(
                initialTemplate = "{Title}",
                availableFields = listOf("Title", "Year", "Country"),
                onDismissRequest = { dismissed = true },
                onSave = { savedTemplate = it },
                title = "Primary Caption Expression Builder",
            )
        }

        // Header and elements check
        composeTestRule.onNodeWithText("Primary Caption Expression Builder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Expression Template").assertIsDisplayed()
        composeTestRule.onNodeWithText("Machin 14p").assertIsDisplayed() // Preview of {Title}

        // Available fields chips displayed
        composeTestRule.onNodeWithText("Year").assertIsDisplayed()
        composeTestRule.onNodeWithText("Country").assertIsDisplayed()

        // Click Year chip to append/insert token
        composeTestRule.onNodeWithText("Year").performClick()

        // Save
        composeTestRule.onNodeWithText("Save").performClick()

        assertEquals("{Title}{Year}", savedTemplate)
    }

    @Test
    fun testFormulaEditorDialog_dismissCallback() {
        var dismissed = false

        composeTestRule.setContent {
            FormulaEditorDialog(
                initialTemplate = "",
                availableFields = listOf("Title"),
                onDismissRequest = { dismissed = true },
                onSave = {},
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun testFormulaEditorDialog_fieldFilterNarrowsChoices() {
        composeTestRule.setContent {
            FormulaEditorDialog(
                initialTemplate = "",
                availableFields = listOf("Denomination", "Country", "Watermark"),
                onDismissRequest = {},
                onSave = {},
            )
        }

        composeTestRule.onNodeWithText("Denomination").assertIsDisplayed()
        composeTestRule.onNodeWithText("Country").assertIsDisplayed()
        composeTestRule.onNodeWithText("Watermark").assertIsDisplayed()

        // Filter fields
        composeTestRule.onNodeWithText("Filter available fields...").performTextInput("water")

        // Watermark should be visible, others should not
        composeTestRule.onNodeWithText("Watermark").assertIsDisplayed()
        composeTestRule.onNodeWithText("Available Fields (1)").assertIsDisplayed()
    }
}
