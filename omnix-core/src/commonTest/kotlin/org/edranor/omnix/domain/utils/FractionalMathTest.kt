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

package org.edranor.omnix.domain.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FractionalMathTest {
    @Test
    fun testParseToDouble_validDecimals() {
        assertEquals(1.5, FractionalMath.parseToDouble("1.5"))
        assertEquals(2.75, FractionalMath.parseToDouble("2,75"))
        assertEquals(0.0, FractionalMath.parseToDouble("0.0"))
        assertEquals(-1.5, FractionalMath.parseToDouble("-1.5"))
    }

    @Test
    fun testParseToDouble_unicodeFractions() {
        assertEquals(0.25, FractionalMath.parseToDouble("¼"))
        assertEquals(0.5, FractionalMath.parseToDouble("½"))
        assertEquals(0.75, FractionalMath.parseToDouble("¾"))

        // Use a small epsilon for floating point comparison for repeating decimals
        val oneThird = assertNotNull(FractionalMath.parseToDouble("⅓"))
        assertEquals(0.333333, oneThird, 0.000001)
    }

    @Test
    fun testParseToDouble_mixedFractions() {
        assertEquals(1.5, FractionalMath.parseToDouble("1 ½"))
        assertEquals(2.25, FractionalMath.parseToDouble("2 ¼"))
        assertEquals(1.5, FractionalMath.parseToDouble("1 1/2"))
        assertEquals(3.75, FractionalMath.parseToDouble("3 3/4"))
    }

    @Test
    fun testParseToDouble_strictFractions() {
        assertEquals(0.5, FractionalMath.parseToDouble("1/2"))
        assertEquals(0.75, FractionalMath.parseToDouble("3/4"))
    }

    @Test
    fun testParseToDouble_invalidFormats() {
        assertNull(FractionalMath.parseToDouble("abc"))
        assertNull(FractionalMath.parseToDouble("1/0"))
        assertNull(FractionalMath.parseToDouble("1 1/0"))
        assertNull(FractionalMath.parseToDouble("1 2 3/4"))
    }

    @Test
    fun testParseToDouble_blocks() {
        assertEquals(40.0, FractionalMath.parseToDouble("4 x 10"))
        assertEquals(40.0, FractionalMath.parseToDouble("4 X 10"))
        assertEquals(40.0, FractionalMath.parseToDouble("4 * 10"))
        assertEquals(40.0, FractionalMath.parseToDouble("4*10"))
        assertEquals(15.0, FractionalMath.parseToDouble("10 + 5"))
        assertEquals(15.0, FractionalMath.parseToDouble("10+5"))
    }

    @Test
    fun testFormatFraction() {
        assertEquals("1 1/2", FractionalMath.formatFraction(1.5))
        assertEquals("1/4", FractionalMath.formatFraction(0.25))
        assertEquals("2 3/4", FractionalMath.formatFraction(2.75))

        // Values that don't match exactly 25, 50, 75
        assertEquals("1.33", FractionalMath.formatFraction(1.33))
        assertEquals("2", FractionalMath.formatFraction(2.0))
        assertEquals("0.1", FractionalMath.formatFraction(0.1))
    }

    @Test
    fun testReplaceFractionsWithUnicode() {
        assertEquals("½d", FractionalMath.replaceFractionsWithUnicode("1/2d"))
        assertEquals("½ Farthing", FractionalMath.replaceFractionsWithUnicode("1/2 Farthing"))
        assertEquals("¼ Farthing", FractionalMath.replaceFractionsWithUnicode("1/4 Farthing"))
        assertEquals("⅓ Farthing", FractionalMath.replaceFractionsWithUnicode("1/3 Farthing"))
        assertEquals("½p", FractionalMath.replaceFractionsWithUnicode("1/2p"))
        assertEquals("½ Rupee", FractionalMath.replaceFractionsWithUnicode("1/2 Rupee"))
        assertEquals("2½ Cents", FractionalMath.replaceFractionsWithUnicode("2 1/2 Cents"))
        assertEquals("2½ Escudos", FractionalMath.replaceFractionsWithUnicode("2 1/2 Escudos"))
        assertEquals("2/6", FractionalMath.replaceFractionsWithUnicode("2/6"))
        assertEquals("1/-", FractionalMath.replaceFractionsWithUnicode("1/-"))
    }
}
