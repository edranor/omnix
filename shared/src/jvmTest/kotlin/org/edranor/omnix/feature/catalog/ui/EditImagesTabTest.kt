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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class EditImagesTabTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun testImage(
        id: String,
        isPrimary: Long = 0L,
        isAltImage: Long = 0L,
    ) = ReferenceItemImageModel(
        id = id,
        referenceItemId = "item1",
        originalFilename = "$id.png",
        imageData = null,
        isPrimary = isPrimary,
        isAltImage = isAltImage,
        sortOrder = 0L,
        createdAt = null,
    )

    @Test
    fun testEditImagesTab_rendersPrimaryCheckboxPerImage() {
        val images =
            listOf(
                testImage("img1", isPrimary = 1L),
                testImage("img2", isPrimary = 0L),
            )

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(800.dp, 600.dp)) {
                    EditImagesTab(
                        itemImages = images,
                        onAddImage = {},
                        onSetPrimaryImage = {},
                        onDeleteImage = {},
                        onReorderImages = {},
                    )
                }
            }
        }

        val primaryCheckboxes =
            composeTestRule.onAllNodes(isToggleable(), useUnmergedTree = true)
        primaryCheckboxes.assertCountEquals(2)

        // First image is primary -> checked
        primaryCheckboxes[0].assertIsOn()

        // Second image is non-primary -> unchecked
        primaryCheckboxes[1].assertIsOff()
    }

    @Test
    fun testEditImagesTab_selectingNonPrimaryCheckboxDesignatesItAsPrimary() {
        val images =
            listOf(
                testImage("img1", isPrimary = 1L),
                testImage("img2", isPrimary = 0L),
            )
        var designatedPrimaryId: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(800.dp, 600.dp)) {
                    EditImagesTab(
                        itemImages = images,
                        onAddImage = {},
                        onSetPrimaryImage = { designatedPrimaryId = it },
                        onDeleteImage = {},
                        onReorderImages = {},
                    )
                }
            }
        }

        val primaryCheckboxes =
            composeTestRule.onAllNodes(isToggleable(), useUnmergedTree = true)

        // Click second checkbox
        primaryCheckboxes[1].performClick()

        // Should invoke callback with img2
        assertEquals("img2", designatedPrimaryId)

        // And in local state, img2 should now be checked and img1 unchecked
        primaryCheckboxes[0].assertIsOff()
        primaryCheckboxes[1].assertIsOn()
    }

    @Test
    fun testEditImagesTab_defaultsToFirstImageWhenNoPrimaryFlagPresent() {
        val images =
            listOf(
                testImage("img1", isPrimary = 0L),
                testImage("img2", isPrimary = 0L),
            )

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(800.dp, 600.dp)) {
                    EditImagesTab(
                        itemImages = images,
                        onAddImage = {},
                        onSetPrimaryImage = {},
                        onDeleteImage = {},
                        onReorderImages = {},
                    )
                }
            }
        }

        val primaryCheckboxes =
            composeTestRule.onAllNodes(isToggleable(), useUnmergedTree = true)
        primaryCheckboxes.assertCountEquals(2)

        // Falls back to first image as primary
        primaryCheckboxes[0].assertIsOn()
        primaryCheckboxes[1].assertIsOff()
    }

    @Test
    fun testEditImagesTab_moveRightPreservesPrimarySelection() {
        val images =
            listOf(
                testImage("img1", isPrimary = 1L),
                testImage("img2", isPrimary = 0L),
            )
        var reorderedIds: List<String>? = null

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(800.dp, 600.dp)) {
                    EditImagesTab(
                        itemImages = images,
                        onAddImage = {},
                        onSetPrimaryImage = {},
                        onDeleteImage = {},
                        onReorderImages = { reorderedIds = it },
                    )
                }
            }
        }

        // Move first image right
        composeTestRule.onNode(
            androidx.compose.ui.test.hasContentDescription("Move Right"),
            useUnmergedTree = true,
        ).performClick()

        assertEquals(listOf("img2", "img1"), reorderedIds)

        // After moving, img1 (now at index 1) is still the primary image
        val primaryCheckboxes =
            composeTestRule.onAllNodes(isToggleable(), useUnmergedTree = true)
        primaryCheckboxes[0].assertIsOff()
        primaryCheckboxes[1].assertIsOn()
    }

    @Test
    fun testEditImagesTab_updatesWhenItemImagesChangesExternally() {
        var images by androidx.compose.runtime.mutableStateOf(
            listOf(
                testImage("img1", isPrimary = 1L),
                testImage("img2", isPrimary = 0L),
            ),
        )

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(800.dp, 600.dp)) {
                    EditImagesTab(
                        itemImages = images,
                        onAddImage = {},
                        onSetPrimaryImage = {},
                        onDeleteImage = {},
                        onReorderImages = {},
                    )
                }
            }
        }

        val primaryCheckboxes =
            composeTestRule.onAllNodes(isToggleable(), useUnmergedTree = true)
        primaryCheckboxes[0].assertIsOn()
        primaryCheckboxes[1].assertIsOff()

        // Externally update primary image to img2
        images =
            listOf(
                testImage("img1", isPrimary = 0L),
                testImage("img2", isPrimary = 1L),
            )
        composeTestRule.waitForIdle()

        primaryCheckboxes[0].assertIsOff()
        primaryCheckboxes[1].assertIsOn()
    }

    @Test
    fun testEditImagesTab_togglingAltImageUpdatesStateOptimistically() {
        val images =
            listOf(
                testImage("img1", isPrimary = 1L, isAltImage = 0L),
            )
        var toggledImageId: String? = null
        var toggledIsAlt: Boolean? = null

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(800.dp, 600.dp)) {
                    EditImagesTab(
                        itemImages = images,
                        onAddImage = {},
                        onSetPrimaryImage = {},
                        onDeleteImage = {},
                        onToggleAltImage = { id, isAlt ->
                            toggledImageId = id
                            toggledIsAlt = isAlt
                        },
                        onReorderImages = {},
                    )
                }
            }
        }

        val checkboxes =
            composeTestRule.onAllNodes(isToggleable(), useUnmergedTree = true)
        checkboxes.assertCountEquals(2)

        // First is Alt (unchecked), Second is Primary (checked)
        checkboxes[0].assertIsOff()
        checkboxes[1].assertIsOn()

        // Toggle Alt
        checkboxes[0].performClick()

        assertEquals("img1", toggledImageId)
        assertEquals(true, toggledIsAlt)

        // Should optimistically be checked immediately
        checkboxes[0].assertIsOn()
    }

    @Test
    fun testEditImagesTab_deletingPrimaryImageUpdatesPrimarySelectionImmediately() {
        val images =
            listOf(
                testImage("img1", isPrimary = 1L),
                testImage("img2", isPrimary = 0L),
            )
        var deletedImageId: String? = null

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(800.dp, 600.dp)) {
                    EditImagesTab(
                        itemImages = images,
                        onAddImage = {},
                        onSetPrimaryImage = {},
                        onDeleteImage = { deletedImageId = it },
                        onReorderImages = {},
                    )
                }
            }
        }

        val primaryCheckboxesBefore =
            composeTestRule.onAllNodes(isToggleable(), useUnmergedTree = true)
        primaryCheckboxesBefore[0].assertIsOn()

        // Delete the first (primary) image
        composeTestRule.onAllNodes(
            androidx.compose.ui.test.hasContentDescription("Delete"),
            useUnmergedTree = true,
        )[0].performClick()

        assertEquals("img1", deletedImageId)

        // Only 1 image remaining, which should now automatically become the primary
        val primaryCheckboxesAfter =
            composeTestRule.onAllNodes(isToggleable(), useUnmergedTree = true)
        primaryCheckboxesAfter.assertCountEquals(1)
        primaryCheckboxesAfter[0].assertIsOn()
    }
}
