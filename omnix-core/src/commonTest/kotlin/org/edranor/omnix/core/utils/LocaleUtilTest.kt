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

package org.edranor.omnix.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class LocaleUtilTest {
    @Test
    fun formatTwoDecimalsAlwaysIncludesTwoDecimalPlaces() {
        assertEquals("0.00", formatTwoDecimals(0.0))
        assertEquals("0.10", formatTwoDecimals(0.1))
        assertEquals("1.50", formatTwoDecimals(1.5))
        assertEquals("12.00", formatTwoDecimals(12.0))
        assertEquals("3.33", formatTwoDecimals(3.333))
        assertEquals("-0.10", formatTwoDecimals(-0.1))
    }

    @Test
    fun getCurrencySymbolResolvesCommonCurrencies() {
        assertEquals("£", getCurrencySymbol("GBP"))
        assertEquals("$", getCurrencySymbol("USD"))
        assertEquals("€", getCurrencySymbol("EUR"))
        assertEquals("Fr", getCurrencySymbol("CHF"))
    }
}
