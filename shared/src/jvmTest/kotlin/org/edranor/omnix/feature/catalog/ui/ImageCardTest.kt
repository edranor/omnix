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
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class ImageCardTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun testImage(
        id: String = "img1",
        isPrimary: Long = 0L,
    ) = ReferenceItemImageModel(
        id = id,
        referenceItemId = "item1",
        originalFilename = "test.png",
        imageData = null,
        isPrimary = isPrimary,
        isAltImage = 0L,
        sortOrder = 0L,
        createdAt = null,
    )

    @Test
    fun testImageCard_primaryCheckboxCheckedWhenPrimary() {
        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(260.dp, 260.dp)) {
                    ImageCard(
                        image = testImage(isPrimary = 1L),
                        isPrimary = true,
                        onSetPrimary = {},
                        onDelete = {},
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Primary").assertIsDisplayed()
        composeTestRule.onNode(isToggleable(), useUnmergedTree = true)
            .assertIsOn()
    }

    @Test
    fun testImageCard_primaryCheckboxUncheckedWhenNotPrimary() {
        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(260.dp, 260.dp)) {
                    ImageCard(
                        image = testImage(isPrimary = 0L),
                        isPrimary = false,
                        onSetPrimary = {},
                        onDelete = {},
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Primary").assertIsDisplayed()
        composeTestRule.onNode(isToggleable(), useUnmergedTree = true)
            .assertIsOff()
    }

    @Test
    fun testImageCard_clickingUncheckedCheckboxCallsOnSetPrimary() {
        var setPrimaryCalled = 0

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(260.dp, 260.dp)) {
                    ImageCard(
                        image = testImage(isPrimary = 0L),
                        isPrimary = false,
                        onSetPrimary = { setPrimaryCalled++ },
                        onDelete = {},
                    )
                }
            }
        }

        composeTestRule.onNode(isToggleable(), useUnmergedTree = true)
            .performClick()

        assertEquals(1, setPrimaryCalled)
    }

    @Test
    fun testImageCard_clickingCheckedCheckboxDoesNotCallOnSetPrimary() {
        var setPrimaryCalled = 0

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(260.dp, 260.dp)) {
                    ImageCard(
                        image = testImage(isPrimary = 1L),
                        isPrimary = true,
                        onSetPrimary = { setPrimaryCalled++ },
                        onDelete = {},
                    )
                }
            }
        }

        composeTestRule.onNode(isToggleable(), useUnmergedTree = true)
            .performClick()

        // As a radio button, clicking an already selected primary image does nothing
        assertEquals(0, setPrimaryCalled)
    }

    @Test
    fun testImageCard_clickingPrimaryTextLabelCallsOnSetPrimaryWhenUnchecked() {
        var setPrimaryCalled = 0

        composeTestRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.size(260.dp, 260.dp)) {
                    ImageCard(
                        image = testImage(isPrimary = 0L),
                        isPrimary = false,
                        onSetPrimary = { setPrimaryCalled++ },
                        onDelete = {},
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Primary").performClick()

        assertEquals(1, setPrimaryCalled)
    }
}
