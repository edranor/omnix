package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import org.junit.Rule
import kotlin.test.Test

class ImageAddIconTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testImageAddIcon_rendersWithContentDescription() {
        val testContentDescription = "Add image"

        composeTestRule.setContent {
            ImageAddIcon(contentDescription = testContentDescription)
        }

        // Verify the icon can be found by its content description and is displayed
        composeTestRule.onNodeWithContentDescription(testContentDescription).assertIsDisplayed()
    }
}
