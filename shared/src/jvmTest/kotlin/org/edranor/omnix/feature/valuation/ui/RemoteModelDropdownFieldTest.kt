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

package org.edranor.omnix.feature.valuation.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class RemoteModelDropdownFieldTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun loadsModelsAndSelectsClickedModel() {
        var selected = ""
        composeTestRule.setContent {
            MaterialTheme {
                RemoteModelDropdownField(
                    value = selected,
                    onValueChange = { selected = it },
                    label = "Model",
                    copy =
                        RemoteModelDropdownCopy(
                            providerName = "OpenCode",
                            placeholder = "e.g. kimi-k2.5",
                        ),
                    reloadKey = "test-key",
                    fetchModels = { Result.success(listOf("glm-5", "kimi-k2.5")) },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Select OpenCode model").performClick()
        composeTestRule.onNodeWithText("kimi-k2.5").assertIsDisplayed().performClick()

        assertEquals("kimi-k2.5", selected)
    }

    @Test
    fun showsUnavailableErrorWhenFetchFails() {
        composeTestRule.setContent {
            MaterialTheme {
                RemoteModelDropdownField(
                    value = "",
                    onValueChange = {},
                    label = "Model",
                    copy =
                        RemoteModelDropdownCopy(
                            providerName = "Ollama",
                            placeholder = "e.g. qwen2.5vl",
                        ),
                    reloadKey = "err-key",
                    fetchModels = { Result.failure(IllegalStateException("Connection refused")) },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Select Ollama model").performClick()
        composeTestRule.onNodeWithText("Ollama unavailable (Connection refused)").assertIsDisplayed()
    }

    @Test
    fun showsCapabilityBadgesAndWarningForTextOnlyModel() {
        var selected = "qwen2.5:32b"
        composeTestRule.setContent {
            MaterialTheme {
                RemoteModelOptionsDropdownField(
                    value = selected,
                    onValueChange = { selected = it },
                    label = "Model",
                    copy =
                        RemoteModelDropdownCopy(
                            providerName = "Ollama",
                            placeholder = "e.g. qwen2.5vl",
                        ),
                    reloadKey = "badge-key",
                    fetchModelOptions = {
                        Result.success(
                            listOf(
                                RemoteModelOption(id = "qwen2.5vl:32b", badge = "Vision", isWarning = false),
                                RemoteModelOption(id = "qwen2.5:32b", badge = "Text-only", isWarning = true),
                            ),
                        )
                    },
                    warningMessage = { current, options ->
                        if (options.firstOrNull { it.id == current }?.isWarning == true) {
                            "Text-only model — image scanning requires a vision model."
                        } else {
                            null
                        }
                    },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule
            .onNodeWithText("Text-only model — image scanning requires a vision model.")
            .assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Select Ollama model").performClick()
        composeTestRule.onNodeWithText("Vision").assertIsDisplayed()
        composeTestRule.onNodeWithText("Text-only").assertIsDisplayed()
        composeTestRule.onNodeWithText("qwen2.5vl:32b").assertIsDisplayed().performClick()

        assertEquals("qwen2.5vl:32b", selected)
    }
}
