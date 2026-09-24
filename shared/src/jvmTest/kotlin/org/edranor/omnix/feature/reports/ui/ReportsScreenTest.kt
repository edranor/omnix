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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.reports.data.BuiltInReports
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportExecutionResult
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ReportsScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testReportCardDisplaysDetailsAndActions() {
        var runClicked = false
        var editClicked = false
        var cloneClicked = false
        var favoriteClicked = false

        composeTestRule.setContent {
            ReportCard(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                isRunning = false,
                onRun = { runClicked = true },
                onEdit = { editClicked = true },
                onClone = { cloneClicked = true },
                onToggleFavorite = { favoriteClicked = true },
                onDelete = {},
            )
        }

        // Verify title and badges are displayed
        composeTestRule.onNodeWithText("Self-Contained Web Showcase").assertIsDisplayed()
        composeTestRule.onNodeWithText("System").assertIsDisplayed()
        composeTestRule.onNodeWithText("Catalog & Web Showcase").assertIsDisplayed()
        composeTestRule.onNodeWithText("Single File").assertIsDisplayed()
        composeTestRule.onNodeWithText("HTML").assertIsDisplayed()

        // Click Run Report
        composeTestRule.onNodeWithText("Run Report").assertIsDisplayed().performClick()
        assertTrue(runClicked)

        // Click View Template
        composeTestRule.onNodeWithText("View Template").assertIsDisplayed().performClick()
        assertTrue(editClicked)

        // Click Clone
        composeTestRule.onNodeWithContentDescription("Clone as Custom Report").assertIsDisplayed().performClick()
        assertTrue(cloneClicked)

        // Click Favorite
        composeTestRule.onNodeWithContentDescription("Favorite").assertIsDisplayed().performClick()
        assertTrue(favoriteClicked)
    }

    @Test
    fun testReportViewerDialogDisplaysContentAndBrowserAction() {
        var openBrowserClicked = false
        var dismissClicked = false

        val sampleResult =
            ReportExecutionResult(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                renderedContent = "<html><body><h1>Sample Collection</h1></body></html>",
                outputFormat = ReportOutputFormat.HTML,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                generatedFilePath = "/tmp/sample_showcase.html",
                generatedDirectoryPath = null,
                itemCount = 42,
                generatedAt = "2026-09-24 17:30",
            )

        composeTestRule.setContent {
            ReportViewerDialog(
                result = sampleResult,
                onDismiss = { dismissClicked = true },
                onOpenInBrowser = { openBrowserClicked = true },
                onOpenFolder = {},
            )
        }

        // Verify title, item count, and output path
        composeTestRule.onNodeWithText("Self-Contained Web Showcase").assertIsDisplayed()
        composeTestRule.onNodeWithText("42 items").assertIsDisplayed()
        composeTestRule.onNodeWithText("/tmp/sample_showcase.html").assertIsDisplayed()
        composeTestRule.onNodeWithText("Open in Browser").assertIsDisplayed().performClick()
        assertTrue(openBrowserClicked)

        composeTestRule.onNodeWithText("Close").assertIsDisplayed().performClick()
        assertTrue(dismissClicked)
    }

    @Test
    fun testReportViewerDialogSaveAsAction() {
        var saveAsClicked = false

        val sampleResult =
            ReportExecutionResult(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                renderedContent = "<html><body><h1>Sample Collection</h1></body></html>",
                outputFormat = ReportOutputFormat.HTML,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                generatedFilePath = "/tmp/sample_showcase.html",
                generatedDirectoryPath = null,
                itemCount = 10,
                generatedAt = "2026-09-24 17:30",
            )

        composeTestRule.setContent {
            ReportViewerDialog(
                result = sampleResult,
                onDismiss = {},
                onOpenInBrowser = {},
                onOpenFolder = {},
                onSaveAs = { saveAsClicked = true },
            )
        }

        composeTestRule.onNodeWithText("Save As...").assertIsDisplayed().performClick()
        assertTrue(saveAsClicked)
    }

    @Test
    fun testReportEditorDialogSavesUpdatedReport() {
        var savedReport: org.edranor.omnix.feature.reports.domain.ReportDefinitionModel? = null

        composeTestRule.setContent {
            ReportEditorDialog(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                isNew = false,
                categories = emptyList(),
                savedDatasets = emptyList(),
                onSave = { savedReport = it },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Edit Template: Self-Contained Web Showcase").assertIsDisplayed()

        // Modify report name
        composeTestRule.onNodeWithText("Self-Contained Web Showcase")
            .performTextReplacement("My Modified Web Showcase")

        // Save
        composeTestRule.onNodeWithText("Save Changes").performScrollTo().assertIsDisplayed().performClick()

        val resultReport = assertNotNull(savedReport)
        assertEquals("My Modified Web Showcase", resultReport.name)
    }
}
