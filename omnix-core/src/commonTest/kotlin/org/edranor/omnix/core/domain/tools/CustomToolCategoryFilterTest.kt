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

package org.edranor.omnix.core.domain.tools

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CustomToolCategoryFilterTest {
    @Test
    fun `empty categories applies to all collectible categories`() {
        val universalTool =
            CustomTool(
                id = "tool_any",
                name = "Universal",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "python3",
                arguments = "sample.py",
                categories = emptyList(),
            )

        assertTrue(universalTool.appliesToCategory("cat_coins", "COINS", "Coins"))
        assertTrue(universalTool.appliesToCategory("cat_stamps", "STAMPS", "Stamps"))
        assertTrue(universalTool.appliesToCategory(null))
    }

    @Test
    fun `coin sanitizer tool applies only to coins, medals, and tokens`() {
        val coinTool =
            CustomTool(
                id = "builtin_coin_sanitizer",
                name = "Coin Data Sanitizer",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "python3",
                arguments = "coin_sanitizer_plugin.py",
                categories = listOf("coins", "medals", "tokens"),
            )

        assertTrue(coinTool.appliesToCategory("cat_coins", "COINS", "Coins"))
        assertTrue(coinTool.appliesToCategory("cat_medals", "MEDALS", "Medals & Tokens"))
        assertFalse(coinTool.appliesToCategory("cat_stamps", "STAMPS", "Stamps"))
        assertFalse(coinTool.appliesToCategory("cat_banknotes", "BANKNOTES", "Banknotes"))
    }

    @Test
    fun `stamp sanitizer tool applies only to stamps`() {
        val stampTool =
            CustomTool(
                id = "builtin_stamp_sanitizer",
                name = "Stamp Data Sanitizer",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "python3",
                arguments = "stamp_sanitizer_plugin.py",
                categories = listOf("stamps"),
            )

        assertTrue(stampTool.appliesToCategory("cat_stamps", "STAMPS", "Stamps"))
        assertTrue(stampTool.appliesToCategory("Postage Stamp"))
        assertFalse(stampTool.appliesToCategory("cat_coins", "COINS", "Coins"))
        assertFalse(stampTool.appliesToCategory("cat_banknotes", "BANKNOTES", "Banknotes"))
        assertFalse(stampTool.appliesToCategory("s"))
    }
}
