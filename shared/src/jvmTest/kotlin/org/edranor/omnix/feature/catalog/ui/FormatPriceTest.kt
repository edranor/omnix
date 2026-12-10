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

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatPriceTest {
    @Test
    fun formatsUsdExplicitly() {
        assertEquals("USD $12.50", formatPrice(12.5, "USD"))
        assertEquals("USD $0.00", formatPrice(0.0, "USD"))
        assertEquals("USD $100.99", formatPrice(100.99, "USD"))
    }

    @Test
    fun formatsFallbackWithSystemLocale() {
        val expectedCode = org.edranor.omnix.core.utils.getDefaultSystemCurrency()
        val formatted = formatPrice(12.5)
        kotlin.test.assertTrue(formatted.contains("12.50"))
        val hasExpectedSymbolOrCode =
            formatted.contains(expectedCode) ||
                formatted.contains("$") ||
                formatted.contains("£") ||
                formatted.contains("€")
        kotlin.test.assertTrue(hasExpectedSymbolOrCode)
    }

    @Test
    fun formatsOtherCurrencies() {
        assertEquals("GBP £25.00", formatPrice(25.0, "GBP"))
        assertEquals("EUR €15.75", formatPrice(15.75, "EUR"))
    }

    @Test
    fun formatsCurrencySymbolsDirectly() {
        assertEquals("$12.50", formatPrice(12.5, "$"))
        assertEquals("-$5.00", formatPrice(-5.0, "$"))
        assertEquals("£9.99", formatPrice(9.99, "£"))
    }

    @Test
    fun formatsNegativeNumbers() {
        assertEquals("USD $-10.00", formatPrice(-10.0, "USD"))
        assertEquals("-$10.00", formatPrice(-10.0, "$"))
    }

    @Test
    fun formatsCatalogPricesViaSharedCurrencySymbol() {
        assertEquals("£0.10", org.edranor.omnix.feature.catalog.ui.tabs.formatCatalogPrice(0.1, "GBP"))
        assertEquals("$12.50", org.edranor.omnix.feature.catalog.ui.tabs.formatCatalogPrice(12.5, "USD"))
        assertEquals("€15.75", org.edranor.omnix.feature.catalog.ui.tabs.formatCatalogPrice(15.75, "EUR"))
        assertEquals("SEK 20.00", org.edranor.omnix.feature.catalog.ui.tabs.formatCatalogPrice(20.0, "SEK"))
    }
}
