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

package org.edranor.omnix.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class BulkImportPreviewDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testImportStatusIcon_imported_rendersCheckCircleVectorIcon() {
        composeTestRule.setContent {
            ImportStatusIcon(status = ImportStatus.IMPORTED)
        }

        composeTestRule.onNodeWithContentDescription("Imported").assertIsDisplayed()
        composeTestRule.onNodeWithText("✅").assertDoesNotExist()
    }

    @Test
    fun testImportStatusIcon_updated_rendersSyncVectorIcon() {
        composeTestRule.setContent {
            ImportStatusIcon(status = ImportStatus.UPDATED)
        }

        composeTestRule.onNodeWithContentDescription("Updated").assertIsDisplayed()
        composeTestRule.onNodeWithText("🔄").assertDoesNotExist()
    }

    @Test
    fun testImportStatusIcon_skippedDuplicate_rendersSkipVectorIcon() {
        composeTestRule.setContent {
            ImportStatusIcon(status = ImportStatus.SKIPPED_DUPLICATE)
        }

        composeTestRule.onNodeWithContentDescription("Skipped duplicate").assertIsDisplayed()
        composeTestRule.onNodeWithText("⏭️").assertDoesNotExist()
    }

    @Test
    fun testImportStatusIcon_unmatchedRef_rendersSearchVectorIcon() {
        composeTestRule.setContent {
            ImportStatusIcon(status = ImportStatus.UNMATCHED_REF)
        }

        composeTestRule.onNodeWithContentDescription("Unmatched reference").assertIsDisplayed()
        composeTestRule.onNodeWithText("🔍").assertDoesNotExist()
    }

    @Test
    fun testImportStatusIcon_failed_rendersCancelVectorIcon() {
        composeTestRule.setContent {
            ImportStatusIcon(status = ImportStatus.FAILED)
        }

        composeTestRule.onNodeWithContentDescription("Failed").assertIsDisplayed()
        composeTestRule.onNodeWithText("❌").assertDoesNotExist()
    }
}
