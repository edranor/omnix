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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PageEditorToolPaletteTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testAddCatalogItemClick() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = { count++ },
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Add Catalog Item").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testAddTextAreaClick() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = { count++ },
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Add Text Area").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testAddParagraphClick() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = { count++ },
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Add Paragraph").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testAddImageClick() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = { count++ },
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Add Image").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testAddHorizontalSpacerClick() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = { count++ },
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Add Horizontal Spacer (10mm)").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testAddVerticalSpacerClick() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = { count++ },
                    onAddLineBreak = {},
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Add Vertical Spacer (10mm)").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testAddLineBreakClick() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = { count++ },
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Add Line Break (New Row)").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testAutoLayoutClick() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                    onApplyAutoLayout = { count++ },
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Auto-Layout (Arrange Rows)").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testProgressModeToggleClickDisabled() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                    progressModeEnabled = false,
                    onToggleProgressMode = { count++ },
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Show Progress Mode").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testProgressModeToggleClickEnabled() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                    progressModeEnabled = true,
                    onToggleProgressMode = { count++ },
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Hide Progress Mode").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testSpecimenPhotosToggleClickDisabled() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                    showSpecimenPhotos = false,
                    onToggleShowSpecimenPhotos = { count++ },
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Display Specimen Photos").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testSpecimenPhotosToggleClickEnabled() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                    showSpecimenPhotos = true,
                    onToggleShowSpecimenPhotos = { count++ },
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Display Reference Images").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testShowLayoutIndicatorsToggleClickDisabled() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                    showLayoutIndicators = false,
                    onToggleShowLayoutIndicators = { count++ },
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Show Layout Indicators").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testShowLayoutIndicatorsToggleClickEnabled() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                    showLayoutIndicators = true,
                    onToggleShowLayoutIndicators = { count++ },
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Hide Layout Indicators").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testShowElementsDrawerToggleClickDisabled() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                    showElementsDrawer = false,
                    onToggleShowElementsDrawer = { count++ },
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Show Elements List").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }

    @Test
    fun testShowElementsDrawerToggleClickEnabled() {
        var count = 0
        composeTestRule.setContent {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.size(width = 80.dp, height = 600.dp)) {
                PageEditorToolPalette(
                    onAddCatalogItem = {},
                    onAddTextArea = {},
                    onAddParagraph = {},
                    onAddImage = {},
                    onAddHorizontalSpacer = {},
                    onAddVerticalSpacer = {},
                    onAddLineBreak = {},
                    showElementsDrawer = true,
                    onToggleShowElementsDrawer = { count++ },
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Hide Elements List").assertIsDisplayed().performClick()
        assertEquals(1, count)
    }
}
