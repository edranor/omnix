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
        val item = createItem(faceValue = "5", denomName = "Franc")
        assertEquals("5 Franc", item.displayFaceValue)
    }

    @Test
    fun testDisplayFaceValueBritishPreDecimalStandard() {
        // 1. Pence: 1d
        val penny = createItem(faceValue = "1", symbol = "d")
        assertEquals("1d", penny.displayFaceValue)
        val pennyWithSuffix = createItem(faceValue = "1d", symbol = "d")
        assertEquals("1d", pennyWithSuffix.displayFaceValue)

        // 2. Shillings and pence: 2/6 (normalized from 2/6, 2'6, 2/6s, 2'6s, 2/6d)
        val shPence1 = createItem(faceValue = "2/6", symbol = "s")
        assertEquals("2/6", shPence1.displayFaceValue)
        val shPenceApos = createItem(faceValue = "2'6", symbol = "s")
        assertEquals("2/6", shPenceApos.displayFaceValue)
        val shPenceErrS = createItem(faceValue = "2/6s", symbol = "s")
        assertEquals("2/6", shPenceErrS.displayFaceValue)
        val shPenceErrAposS = createItem(faceValue = "2'6s", symbol = "s")
        assertEquals("2/6", shPenceErrAposS.displayFaceValue)
        val shPenceD = createItem(faceValue = "2/6d", symbol = "s")
        assertEquals("2/6", shPenceD.displayFaceValue)

        // 3. Whole shillings: 10/- (from 10/-, 10s, or 10 under Shilling denomination)
        val shDash = createItem(faceValue = "10/-", symbol = "s")
        assertEquals("10/-", shDash.displayFaceValue)
        val shS = createItem(faceValue = "10s", symbol = "s")
        assertEquals("10/-", shS.displayFaceValue)
        val shPlain = createItem(faceValue = "10", symbol = "s")
        assertEquals("10/-", shPlain.displayFaceValue)

        // 4. Pounds: £1
        val pound = createItem(faceValue = "1", symbol = "£", isPrefix = true)
        assertEquals("£1", pound.displayFaceValue)
        val poundExplicit = createItem(faceValue = "£1", symbol = "£", isPrefix = true)
        assertEquals("£1", poundExplicit.displayFaceValue)

        // 5. Explicit override suffix is respected when provided
        val overrideItem =
            createItem(
                faceValue = "2/6",
                details = mapOf("_override_currency_suffix" to "d"),
            )
        assertEquals("2/6d", overrideItem.displayFaceValue)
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

    @Test
    fun testParseFaceValueNumBritishPreDecimal() {
        // Shillings and pence: 2/6, 2'6, 2/6s, 2/6d under British shilling (baseMultiplier = 12.0)
        assertEquals(30.0, FaceValueFormatter.parseFaceValueNum("2/6", denominationSymbol = "s", baseMultiplier = 12.0))
        assertEquals(30.0, FaceValueFormatter.parseFaceValueNum("2'6", denominationSymbol = "s", baseMultiplier = 12.0))
        assertEquals(30.0, FaceValueFormatter.parseFaceValueNum("2/6s", denominationSymbol = "s", baseMultiplier = 12.0))
        assertEquals(30.0, FaceValueFormatter.parseFaceValueNum("2'6s", denominationSymbol = "s", baseMultiplier = 12.0))
        assertEquals(30.0, FaceValueFormatter.parseFaceValueNum("2/6d", denominationSymbol = "s", baseMultiplier = 12.0))
        assertEquals(30.0, FaceValueFormatter.parseFaceValueNum("2.5", denominationSymbol = "s", baseMultiplier = 12.0))

        // Even whole shillings: 10/-, 10s under British shilling -> 120.0 pence
        assertEquals(120.0, FaceValueFormatter.parseFaceValueNum("10/-", denominationSymbol = "s", baseMultiplier = 12.0))
        assertEquals(120.0, FaceValueFormatter.parseFaceValueNum("10s", denominationSymbol = "s", baseMultiplier = 12.0))
        assertEquals(24.0, FaceValueFormatter.parseFaceValueNum("2/-", denominationSymbol = "s", baseMultiplier = 12.0))

        // Shilling fractions: 1/2 under shilling -> 1s 2d = 14.0 pence
        assertEquals(14.0, FaceValueFormatter.parseFaceValueNum("1/2", denominationSymbol = "s", baseMultiplier = 12.0))

        // Pence: 1/2 under penny (baseMultiplier = 1.0) -> 0.5 pence
        assertEquals(0.5, FaceValueFormatter.parseFaceValueNum("1/2", denominationSymbol = "d", baseMultiplier = 1.0))
        assertEquals(0.5, FaceValueFormatter.parseFaceValueNum("1/2d", denominationSymbol = "d", baseMultiplier = 1.0))
        assertEquals(0.25, FaceValueFormatter.parseFaceValueNum("1/4d", denominationSymbol = "d", baseMultiplier = 1.0))
        assertEquals(1.5, FaceValueFormatter.parseFaceValueNum("1 1/2d", denominationSymbol = "d", baseMultiplier = 1.0))
        assertEquals(6.0, FaceValueFormatter.parseFaceValueNum("6d", denominationSymbol = "d", baseMultiplier = 1.0))

        // Fractional pence with shillings: 2/6½ -> 30.5 pence
        assertEquals(30.5, FaceValueFormatter.parseFaceValueNum("2/6½", denominationSymbol = "s", baseMultiplier = 12.0))

        // Pounds: £1 -> 240.0 pence
        assertEquals(240.0, FaceValueFormatter.parseFaceValueNum("£1", denominationSymbol = "£", baseMultiplier = 240.0))

        // General decimal / fallback currencies
        assertEquals(5.0, FaceValueFormatter.parseFaceValueNum("5", denominationSymbol = "$", baseMultiplier = 1.0))
        assertEquals(0.5, FaceValueFormatter.parseFaceValueNum("1/2", denominationSymbol = "$", baseMultiplier = 1.0))
    }

    @Test
    fun testDisplayFaceValueDoesNotAppendConflictingUnitWhenFaceValueAlreadyHasUnit() {
        val belgianCoin = createItem(faceValue = "10 Francs", denomName = "Franc")
        assertEquals("10 Francs", belgianCoin.displayFaceValue)

        val usDime = createItem(faceValue = "10 Cents", denomName = "Dime")
        assertEquals("10 Cents", usDime.displayFaceValue)

        // Sanitized British Sovereign: faceValue = "£1" with suffix symbol "sovereign" must not render "£1sovereign"
        val sovereign = createItem(faceValue = "£1", symbol = "sovereign", isPrefix = false, denomName = "Sovereign")
        assertEquals("£1", sovereign.displayFaceValue)

        // Face value already containing a unit word with a separate symbol should not append the symbol
        val sovereignWord = createItem(faceValue = "1 Sovereign", symbol = "sovereign", isPrefix = false, denomName = "Sovereign")
        assertEquals("1 Sovereign", sovereignWord.displayFaceValue)
    }

    @Test
    fun testShillingPenceFormattingAndNumericValue() {
        // Direct slash / apostrophe inputs under British shilling denomination
        assertEquals("1/6", createItem(faceValue = "1/6", symbol = "s", denomName = "s - British shilling").displayFaceValue)
        assertEquals("1/6", createItem(faceValue = "1'6", symbol = "s", denomName = "s - British shilling").displayFaceValue)
        assertEquals("1/6", createItem(faceValue = "1/6s", symbol = "s", denomName = "s - British shilling").displayFaceValue)
        assertEquals("1/3", createItem(faceValue = "1/3", symbol = "s", denomName = "s - British shilling").displayFaceValue)
        assertEquals("1/4", createItem(faceValue = "1/4", symbol = "s", denomName = "s - British shilling").displayFaceValue)
        assertEquals("5/6", createItem(faceValue = "5/6", symbol = "s", denomName = "s - British shilling").displayFaceValue)

        // Numeric pence values (shillings * 12 + pence)
        assertEquals(18.0, FaceValueFormatter.parseFaceValueNum("1/6", denominationSymbol = "s", baseMultiplier = 12.0))
        assertEquals(15.0, FaceValueFormatter.parseFaceValueNum("1/3", denominationSymbol = "s", baseMultiplier = 12.0))
        assertEquals(16.0, FaceValueFormatter.parseFaceValueNum("1/4", denominationSymbol = "s", baseMultiplier = 12.0))
        assertEquals(66.0, FaceValueFormatter.parseFaceValueNum("5/6", denominationSymbol = "s", baseMultiplier = 12.0))

        // Fractional pence under penny denomination remains untouched
        assertEquals("½d", createItem(faceValue = "½", symbol = "d", denomName = "d - British penny").displayFaceValue)
        assertEquals(0.5, FaceValueFormatter.parseFaceValueNum("½", denominationSymbol = "d", baseMultiplier = 1.0))
    }
}
