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

package org.edranor.omnix.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.ToolHook
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class ValuationCompsMenuItemTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun whenCallbackProvided_rendersItemAndInvokesDismissBeforeOpen() {
        val events = mutableListOf<String>()

        composeTestRule.setContent {
            MaterialTheme {
                Column {
                    ValuationCompsMenuItem(
                        onOpenValuationComps = { events.add("open") },
                        onDismissMenu = { events.add("dismiss") },
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(VALUATION_COMPS_MENU_LABEL).performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf("dismiss", "open"), events)
    }

    @Test
    fun whenCallbackNull_doesNotRenderMenuItem() {
        composeTestRule.setContent {
            MaterialTheme {
                Column {
                    ValuationCompsMenuItem(
                        onOpenValuationComps = null,
                        onDismissMenu = {},
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(VALUATION_COMPS_MENU_LABEL).assertDoesNotExist()
    }

    @Test
    fun overflowPluginsMenuSection_hidesWhenNoTableContextPluginsInstalled() {
        val nonTablePlugin =
            CustomTool(
                id = "t-1",
                name = "OMC Converter",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "python3",
                arguments = "ebay_to_omc.py --ipc",
                hook = ToolHook.OMC_EXTRACTOR,
                showInTableContext = false,
            )

        composeTestRule.setContent {
            MaterialTheme {
                Column {
                    OverflowPluginsMenuSection(
                        tools = listOf(nonTablePlugin),
                        onDismissMenu = {},
                        onExecuteTool = {},
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("PLUGINS").assertDoesNotExist()
        composeTestRule.onNodeWithText("OMC Converter").assertDoesNotExist()
    }

    @Test
    fun overflowPluginsMenuSection_rendersHeaderAndTriggersDismissBeforeExecute() {
        val events = mutableListOf<String>()
        val tablePlugin =
            CustomTool(
                id = "builtin_ebay_sold_search",
                name = "eBay Multi-Item Sold Search",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "python3",
                arguments = "ebay_sold_search.py",
                hook = ToolHook.MANUAL,
                showInTableContext = true,
            )

        composeTestRule.setContent {
            MaterialTheme {
                Column {
                    OverflowPluginsMenuSection(
                        tools = listOf(tablePlugin),
                        onDismissMenu = { events.add("dismiss") },
                        onExecuteTool = { events.add("run:${it.id}") },
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("PLUGINS").assertIsDisplayed()
        composeTestRule.onNodeWithText("eBay Multi-Item Sold Search").performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf("dismiss", "run:builtin_ebay_sold_search"), events)
    }
}
