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

package org.edranor.omnix.feature.catalog.domain

import org.junit.Test
import kotlin.test.assertEquals

class ReferenceItemModelFaceValueTest {
    private fun createItem(
        faceValue: String? = null,
        symbol: String? = null,
        isPrefix: Boolean = false,
        denomName: String? = null,
        denomDisplayName: String? = null,
        details: Map<String, String> = emptyMap(),
    ): ReferenceItemModel {
        return ReferenceItemModel(
            id = "test_item",
            categoryId = CategoryId("cat_stamps"),
            countryId = CountryId("cnt_uk"),
            title = "Test Stamp",
            faceValue = faceValue,
            denominationSymbol = symbol,
            denominationIsSymbolPrefix = isPrefix,
            denominationName = denomName,
            denominationDisplayName = denomDisplayName,
            details = details,
        )
    }

    @Test
    fun testDisplayFaceValueSuffixSymbol() {
        val item = createItem(faceValue = "5", symbol = "d", isPrefix = false)
        assertEquals("5d", item.displayFaceValue)
        assertEquals("5d", item.display_face_value)
        assertEquals("5", item.rawFaceValue)
        assertEquals("5", item.raw_face_value)
    }

    @Test
    fun testDisplayFaceValuePrefixSymbol() {
        val item = createItem(faceValue = "10", symbol = "£", isPrefix = true)
        assertEquals("£10", item.displayFaceValue)
        assertEquals("£10", item.display_face_value)
        assertEquals("10", item.rawFaceValue)
        assertEquals("10", item.raw_face_value)
    }

    @Test
    fun testDisplayFaceValueAvoidsDoublePrefixOrSuffix() {
        val itemSuffix = createItem(faceValue = "5d", symbol = "d", isPrefix = false)
        assertEquals("5d", itemSuffix.displayFaceValue)

        val itemPrefix = createItem(faceValue = "£10", symbol = "£", isPrefix = true)
        assertEquals("£10", itemPrefix.displayFaceValue)
    }

    @Test
    fun testDisplayFaceValueExplicitOverrides() {
        val itemPrefixOverride =
            createItem(
                faceValue = "20",
                details = mapOf("_override_currency_prefix" to "$"),
            )
        assertEquals("$20", itemPrefixOverride.displayFaceValue)

        val itemSuffixOverride =
            createItem(
                faceValue = "50",
                details = mapOf("_override_currency_suffix" to "c"),
            )
        assertEquals("50c", itemSuffixOverride.displayFaceValue)

        val itemBothOverrides =
            createItem(
                faceValue = "5",
                details = mapOf("_override_currency_prefix" to "pre-", "_override_currency_suffix" to "-post"),
            )
        assertEquals("pre-5-post", itemBothOverrides.displayFaceValue)
    }

    @Test
    fun testDisplayFaceValueFallbackToDenominationNameWhenNoSymbol() {
        val item = createItem(faceValue = "5", denomName = "Shilling")
        assertEquals("5 Shilling", item.displayFaceValue)
    }

    @Test
    fun testDisplayFaceValueOnlySymbolWhenFaceValueBlank() {
        val item = createItem(faceValue = null, symbol = "d")
        assertEquals("d", item.displayFaceValue)
    }

    @Test
    fun testDisplayFaceValueEmptyWhenNone() {
        val item = createItem(faceValue = null, symbol = null)
        assertEquals("Unknown", item.displayFaceValue)
        assertEquals(null, item.rawFaceValue)
    }
}
